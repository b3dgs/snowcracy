#!/usr/bin/env python3
"""Generates the picture of each model of snow cannon, shown beside its data while the player places a cannon.

Usage (from the repository root, Python 3 with Pillow 13.0.0):
    python3 -I scripts/generate-cannon-pictures.py [--only name[,name]] [--sheet contact-sheet.png] [--jobs n]
                                                   [--out folder]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/cannons/ one opaque picture of 640 by 360 pixels for
each model (air-water-gun, lance, fan-gun, fan-tower, snow-factory) and the provenance.json of the folder. --out writes
them into another folder, --sheet also writes a contact sheet of the pictures, outside the resources.

The pictures belong to the series of the lift pictures and are drawn with the same tools: this script loads
generate-lift-pictures.py, which stands beside it, as a library, and uses its general parts only (the colors, the
camera, the scene with its ground mesh, sky, shadows, tubes, plates and boxes, the firs, the mountain, the skiers). It
adds what a cannon needs: surfaces of revolution for the barrels, hoses, an autumn meadow, and above all the plume.

The plume is a cloud of puffs thrown from the nozzle, slowed by the air, carried by the wind and pulled down, in
several strands from the heavy grains to the light mist. The puffs are painted by size on soft layers, lit from the
upper left, shaded in blue where the cloud is thick, sprinkled with flakes, and a mound grows on the ground under it.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: every random choice comes from a fixed seed and nothing reads a clock.
"""
import importlib.util
import json
import math
import multiprocessing
import os
import random
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "cannons")
SCRIPT = "scripts/generate-cannon-pictures.py"
LIBRARY = "generate-lift-pictures.py"
# The heaviest file allowed, in bytes.
LIMIT = 150000


def library():
    """Loads the script of the lift pictures as a library."""
    spec = importlib.util.spec_from_file_location("lift_pictures", os.path.join(HERE, LIBRARY))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


L = library()

WIDTH, HEIGHT = L.WIDTH, L.HEIGHT
FULL_W, FULL_H = L.FULL_W, L.FULL_H
NAVY, GOLD, RED, INK, WHITE = L.NAVY, L.GOLD, L.RED, L.INK, L.WHITE
STEEL, STEEL_DARK = L.STEEL, L.STEEL_DARK
add, sub, mul, dot, cross, unit, lerp = L.add, L.sub, L.mul, L.dot, L.cross, L.unit, L.lerp
clamp, smooth, mix, tone = L.clamp, L.smooth, L.mix, L.tone

# The plume: its light, its shade, and the reduction of the layers it is painted on.
PLUME_LIGHT = (255, 255, 255)
PLUME_SHADE = (150, 186, 234)
PLUME_REDUCE = 2
BLUR = 0.3
# The number of columns of the ground mesh.
COLUMNS = 420
# Hardware of the cannons.
RUBBER = (34, 38, 54)
SHELL = (236, 240, 246)
DARK = (40, 50, 74)
# Autumn: grass, straw, earth, larches.
GRASS = (104, 126, 58)
STRAW = (184, 164, 86)
EARTH = (128, 94, 62)
LARCH = ((150, 92, 30), (214, 150, 40), (244, 196, 76))
PINE = (L.FIR_DARK, L.FIR_MID, L.FIR_LIGHT)


# ----------------------------------------------------------------------------------------------------------------------
# The stage: where things stand, seen from the camera.

class Stage:
    """The place of a picture: the hero at the origin, and the directions of the camera on the ground."""

    def __init__(self, look):
        a = math.radians(look)
        self.look = look
        self.away = (math.cos(a), math.sin(a), 0.0)
        self.right = (math.sin(a), -math.cos(a), 0.0)

    def place(self, right, away):
        """Returns the place at a distance to the right of the hero and a distance behind it."""
        return (self.right[0] * right + self.away[0] * away, self.right[1] * right + self.away[1] * away)

    def turn(self, right, away):
        """Returns the heading in degrees of a direction given to the right and away."""
        x, y = self.place(right, away)
        return math.degrees(math.atan2(y, x))

    def eye(self, back, side, up):
        """Returns the offset of a camera standing back from the hero."""
        x, y = self.place(side, -back)
        return (x, y, up)


def heaped(base, mounds):
    """Returns a height function with mounds of fresh snow: (x, y, height, radius) each."""
    def height(x, y):
        h = base(x, y)
        for mx, my, tall, radius in mounds:
            dx = x - mx
            dy = y - my
            if abs(dx) < radius * 3.0 and abs(dy) < radius * 3.0:
                h += tall * math.exp(-(dx * dx + dy * dy) / (radius * radius))
        return h
    return height


def normal(scene, x, y):
    """Returns the direction that leaves the ground at a place."""
    step = 0.6
    dx = (scene.height(x + step, y) - scene.height(x - step, y)) / (2.0 * step)
    dy = (scene.height(x, y + step) - scene.height(x, y - step)) / (2.0 * step)
    return unit((-dx, -dy, 1.0))


def resting(scene, place, turn):
    """Returns the frame of a thing that rests on the ground at a place, turned to a heading."""
    a = math.radians(turn)
    return L.Frame(scene.ground(place[0], place[1]), (math.cos(a), math.sin(a), 0.0), normal(scene, place[0], place[1]))


def aimed(origin, turn, pitch, size=1.0):
    """Returns a frame whose forward direction points to a heading and climbs by a pitch."""
    a = math.radians(turn)
    p = math.radians(pitch)
    forward = (math.cos(p) * math.cos(a), math.cos(p) * math.sin(a), math.sin(p))
    up = (-math.sin(p) * math.cos(a), -math.sin(p) * math.sin(a), math.cos(p))
    return L.Frame(origin, forward, up, size)


def upright(origin, up=(0.0, 0.0, 1.0), side=(1.0, 0.0, 0.0), size=1.0):
    """Returns a frame whose forward direction climbs: the axis of a standing cylinder."""
    return L.Frame(origin, up, side, size)


def curve(points, steps=8):
    """Returns a smooth line through points."""
    result = []
    count = len(points)
    for i in range(count - 1):
        p0 = points[max(0, i - 1)]
        p1 = points[i]
        p2 = points[i + 1]
        p3 = points[min(count - 1, i + 2)]
        for k in range(steps):
            t = k / steps
            t2 = t * t
            t3 = t2 * t
            result.append(tuple(0.5 * (2.0 * p1[n] + (p2[n] - p0[n]) * t + (2.0 * p0[n] - 5.0 * p1[n] + 4.0 * p2[n] - p3[n])
                                       * t2 + (3.0 * p1[n] - p0[n] - 3.0 * p2[n] + p3[n]) * t3) for n in range(3)))
    result.append(points[-1])
    return result


def hull(points):
    """Returns the convex outline of points of the picture."""
    points = sorted(set(points))
    if len(points) < 3:
        return points

    def half(sequence):
        chain = []
        for p in sequence:
            while len(chain) >= 2 and ((chain[-1][0] - chain[-2][0]) * (p[1] - chain[-2][1])
                                       - (chain[-1][1] - chain[-2][1]) * (p[0] - chain[-2][0])) <= 0:
                chain.pop()
            chain.append(p)
        return chain[:-1]
    return half(points) + half(reversed(points))


# ----------------------------------------------------------------------------------------------------------------------
# Parts of the hardware.

def lathe(scene, frame, profile, steps=30, bias=0.0, back=None, front=None, glow=0.0):
    """Queues a surface of revolution around the forward direction of a frame, shaded facet by facet.

    profile gives (forward, radius, color) from the back to the front, the color being the one of the band that
    follows; back and front are the colors of the closing discs, if any.
    """
    cam = scene.camera
    rings = []
    for forward, radius, _ in profile:
        ring = []
        for i in range(steps):
            a = 2.0 * math.pi * i / steps
            ring.append(frame.at(forward, radius * math.cos(a), radius * math.sin(a)))
        rings.append(ring)
    middle = frame.at((profile[0][0] + profile[-1][0]) / 2.0, 0.0, 0.0)
    depth = cam.project(middle)[2]
    edge = scene.ink(cam.focal / depth)
    quads = []
    for k in range(len(profile) - 1):
        f0, r0, color = profile[k]
        f1, r1, _ = profile[k + 1]
        length = math.hypot(f1 - f0, r1 - r0) or 1.0
        along = (f1 - f0) / length
        out = (r0 - r1) / length
        for i in range(steps):
            j = (i + 1) % steps
            a = 2.0 * math.pi * (i + 0.5) / steps
            radial = add(mul(frame.left, math.cos(a)), mul(frame.up, math.sin(a)))
            n = add(mul(radial, along), mul(frame.forward, out))
            points = (rings[k][i], rings[k][j], rings[k + 1][j], rings[k + 1][i])
            center = lerp(points[0], points[2], 0.5)
            if dot(n, sub(cam.position, center)) <= 0:
                continue
            flat = [cam.project(p) for p in points]
            light = clamp(dot(n, cam.sun), -0.6, 1.0) * 0.55 - 0.14 + glow
            quads.append((flat[0][2] + flat[2][2], [(p[0], p[1]) for p in flat], tone(color, light)))
    quads.sort(key=lambda quad: -quad[0])
    outline = hull([cam.project(p)[:2] for ring in rings for p in ring])
    discs = []
    for ring, color, sign in ((rings[0], back, -1.0), (rings[-1], front, 1.0)):
        center = lerp(ring[0], ring[steps // 2], 0.5)
        if color is not None and dot(mul(frame.forward, sign), sub(cam.position, center)) > 0:
            light = clamp(dot(mul(frame.forward, sign), cam.sun), -0.6, 1.0) * 0.4 - 0.1 + glow
            discs.append(([cam.project(p)[:2] for p in ring], tone(color, light)))

    def paint():
        draw = scene.draw
        if edge >= 0.7 and len(outline) >= 3:
            draw.polygon(outline, fill=INK)
            scene.stroke(draw, outline + [outline[0]], edge * 2.0, INK, False)
        for _, poly, color in quads:
            draw.polygon(poly, fill=color)
        for poly, color in discs:
            draw.polygon(poly, fill=color)
            if edge >= 0.7:
                scene.stroke(draw, poly + [poly[0]], edge, INK, False)
    scene.add(depth + bias, paint)


def shade_line(scene, points, width, strength=200):
    """Draws on the ground the shadow of a thin thing that follows points."""
    cam = scene.camera
    flat = [cam.project(scene.fall(p)) for p in points]
    depth = sum(p[2] for p in flat) / len(flat)
    scene.shadow_draw.line([(p[0], p[1]) for p in flat], fill=strength, width=max(2, int(width * cam.focal / depth)),
                           joint="curve")


def hose(scene, points, radius, color, bias=0.4):
    """Lays a hose through points, with its shadow."""
    line = curve(points)
    scene.tube(line, radius, color, bias=bias)
    shade_line(scene, [add(p, (0.0, 0.0, radius)) for p in line], radius * 2.6, 170)


def on_ground(scene, places, above):
    """Returns the points of the ground at places, raised a little."""
    return [add(scene.ground(x, y), (0.0, 0.0, above)) for x, y in places]


def ring_of(frame, forward, radius, count, phase=0.0):
    """Returns points around the forward direction of a frame."""
    points = []
    for i in range(count):
        a = 2.0 * math.pi * (i + phase) / count
        points.append(frame.at(forward, radius * math.cos(a), radius * math.sin(a)))
    return points


def fan(scene, frame, body, band, detail=True):
    """Builds the barrel of a fan gun along the forward direction of a frame; returns the middle of its mouth.

    A turbine in a fat barrel: a domed grille protects the fan behind, a ring of nozzles surrounds the mouth.
    """
    cam = scene.camera
    lathe(scene, frame, ((-0.56, 0.42, body), (-0.5, 0.47, body), (-0.2, 0.47, band), (-0.06, 0.47, body),
                         (0.34, 0.47, STEEL_DARK), (0.36, 0.52, STEEL), (0.54, 0.52, STEEL_DARK), (0.56, 0.47, DARK)),
          back=DARK, front=(26, 32, 52))
    mouth = frame.at(0.56, 0.0, 0.0)
    facing = dot(frame.forward, unit(sub(cam.position, mouth)))
    if facing > 0.05:
        # The mouth: the hub, the blades, and the ring of nozzles on the rim.
        hub = frame.at(0.5, 0.0, 0.0)
        if detail:
            for i in range(9):
                a = 2.0 * math.pi * i / 9
                b = a + 0.5
                scene.plate([frame.at(0.52, 0.1 * math.cos(a), 0.1 * math.sin(a)),
                             frame.at(0.52, 0.42 * math.cos(a), 0.42 * math.sin(a)),
                             frame.at(0.5, 0.42 * math.cos(b), 0.42 * math.sin(b))], (74, 90, 120), ink=False,
                            bias=-0.35, lit=False)
        scene.ball(hub, 0.11 * frame.size, STEEL, bias=-0.4)
        for point in ring_of(frame, 0.57, 0.495, 18 if detail else 9):
            scene.ball(point, 0.03 * frame.size, GOLD, ink=detail, shine=False, bias=-0.45)
    if facing < 0.6:
        # The grille: a dome of wires over the dark motor.
        scene.ball(frame.at(-0.6, 0.0, 0.0), 0.2 * frame.size, DARK, bias=0.05)
        wires = 10 if detail else 6
        for i in range(wires):
            a = 2.0 * math.pi * i / wires
            arc = []
            for k in range(7):
                t = k / 6.0 * math.pi / 2.0
                r = 0.42 * math.cos(t)
                arc.append(frame.at(-0.56 - 0.26 * math.sin(t), r * math.cos(a), r * math.sin(a)))
            scene.tube(arc, 0.012 * frame.size, (58, 68, 92), ink=False, shine=False, least=2.4)
        for t in (0.45, 1.0):
            r = 0.42 * math.cos(t)
            loop = ring_of(frame, -0.56 - 0.26 * math.sin(t), r, 16)
            scene.tube(loop + [loop[0]], 0.012 * frame.size, (58, 68, 92), ink=False, shine=False, least=2.4)
    return mouth


def yoke(scene, frame, foot, color):
    """Holds a barrel between two arms that climb from a foot to its sides."""
    for side in (-1.0, 1.0):
        pivot = frame.at(-0.1, side * 0.56, 0.0)
        low = add(foot, mul(frame.left, side * 0.56 * frame.size))
        scene.tube([low, lerp(low, pivot, 0.5), pivot], 0.055 * frame.size, color)
        scene.ball(pivot, 0.085 * frame.size, STEEL, bias=-0.05)
    scene.tube([add(foot, mul(frame.left, -0.56 * frame.size)), add(foot, mul(frame.left, 0.56 * frame.size))],
               0.06 * frame.size, color)


def wheel(scene, center, axle, radius, wide):
    """Mounts a wheel: a dark tyre around a steel rim."""
    frame = L.Frame(center, axle, (0.0, 0.0, 1.0))
    lathe(scene, frame, ((-wide, radius * 0.8, RUBBER), (-wide * 0.7, radius, RUBBER), (wide * 0.7, radius, RUBBER),
                         (wide, radius * 0.8, RUBBER)), steps=22, back=RUBBER, front=RUBBER)
    for sign in (-1.0, 1.0):
        scene.disc(add(center, mul(axle, sign * (wide + 0.01))), axle, radius * 0.52, STEEL, bias=-0.12, steps=14)
        scene.disc(add(center, mul(axle, sign * (wide + 0.02))), axle, radius * 0.16, NAVY, ink=False, bias=-0.14,
                   steps=8)


def hydrant(scene, place, tall=0.95, cap=RED):
    """Plants a hydrant post: a steel pipe out of the snow with its valve; returns its two outlets."""
    base = scene.ground(place[0], place[1])
    frame = upright(base)
    lathe(scene, frame, ((-0.1, 0.085, NAVY), (tall * 0.62, 0.085, STEEL_DARK), (tall * 0.66, 0.12, NAVY),
                         (tall * 0.9, 0.12, cap), (tall, 0.1, cap), (tall + 0.05, 0.05, cap)), steps=18, front=cap)
    shade_line(scene, [base, add(base, (0.0, 0.0, tall))], 0.2, 220)
    wheel_at = add(base, (0.0, 0.0, tall + 0.12))
    scene.tube([add(base, (0.0, 0.0, tall)), wheel_at], 0.025, STEEL_DARK)
    scene.disc(wheel_at, (0.0, 0.0, 1.0), 0.13, GOLD, bias=-0.05, steps=12)
    return add(base, (0.0, 0.0, tall * 0.78))


def tree(scene, x, y, tall, palette, wide=0.34):
    """Plants a conifer without snow: a pine, or a larch turned to gold by the autumn."""
    cam = scene.camera
    base = scene.ground(x, y)
    bx, by, depth = cam.project(base)
    size = tall * cam.focal / depth
    if size < 2.0 or bx < -size or bx > FULL_W + size or by < -5 or by - size > FULL_H:
        return
    dark, mid, light = palette
    if size > 9.0:
        w = tall * 0.17
        scene.cast([add(base, mul(cam.right, -w)), add(base, mul(cam.right, w)), (x, y, base[2] + tall * 0.9)], 200)
    seed = scene.rng.random()

    def paint():
        draw = scene.draw
        w = size * wide
        top = by - size
        if size < 15.0:
            draw.polygon(((bx - w / 2, by), (bx, top), (bx + w / 2, by)), fill=dark)
            draw.polygon(((bx - w / 2, by), (bx, top), (bx - w * 0.05, by)), fill=mix(mid, light, 0.4))
            return
        rng = random.Random(seed)
        tiers = int(clamp(size / 22.0, 4, 7))
        trunk = size * 0.08
        draw.rectangle((bx - trunk * 0.35, by - trunk * 1.8, bx + trunk * 0.35, by), fill=(74, 50, 38))
        for k in range(tiers):
            t0 = k / tiers
            y_low = by - trunk - (size - trunk) * t0 * 0.93
            y_top = max(top, by - trunk - (size - trunk) * min(1.0, (k + 1.8) / tiers))
            half = w * 0.5 * (1.0 - t0 * 0.84) * (0.9 + rng.random() * 0.2)
            sag = (y_low - y_top) * 0.14
            draw.polygon(((bx, y_top), (bx + half, y_low), (bx + half * 0.5, y_low - sag), (bx, y_low + sag * 0.4),
                          (bx - half * 0.5, y_low - sag), (bx - half, y_low)), fill=dark)
            draw.polygon(((bx, y_top), (bx - half * 0.1, y_low - sag * 1.2), (bx - half * 0.5, y_low - sag),
                          (bx - half, y_low)), fill=mid)
            draw.polygon(((bx, y_top), (bx - half * 0.62, y_low - sag * 1.5), (bx - half, y_low)), fill=light)
    scene.add(depth, paint)


# ----------------------------------------------------------------------------------------------------------------------
# The plume.

def strand(scene, rng, start, velocity, drag, fall, wind, life, mouth, spread, swell, density, fade, grain=4):
    """Returns the puffs of one strand of a plume: (center, radius, strength) each.

    The snow leaves the mouth at a velocity, the air slows it at a rate (drag) toward the wind, it falls (fall), and
    the strand widens with the distance (spread) and with the time (swell) while it thins out (fade).
    """
    puffs = []
    point = start
    travelled = 0.0
    time = 0.0
    while time < life:
        t = time / life
        radius = mouth + spread * travelled + swell * time
        step = clamp(0.36 * radius / (math.sqrt(dot(velocity, velocity)) + 0.01), 0.001, 0.05)
        time += step
        ground = scene.height(point[0], point[1])
        if point[2] < ground + radius * 0.15:
            # The snow lands: a little dust rolls on the ground.
            for _ in range(grain * 2):
                a = rng.random() * 2.0 * math.pi
                d = radius * (0.3 + rng.random() * 1.1)
                x = point[0] + math.cos(a) * d
                y = point[1] + math.sin(a) * d
                puffs.append(((x, y, scene.height(x, y) + radius * 0.3 * rng.random()), radius * (0.3 + rng.random() * 0.3),
                              density * (1.0 - t) ** fade * 0.7))
            break
        strength = density * (1.0 - t) ** fade
        for _ in range(grain):
            offset = unit((rng.gauss(0.0, 1.0), rng.gauss(0.0, 1.0), rng.gauss(0.0, 1.0)))
            reach = radius * 0.52 * rng.random() ** 0.6
            size = radius * (0.5 + rng.random() * 0.4)
            puffs.append((add(point, mul(offset, reach)), size, strength * (0.72 + rng.random() * 0.28)))
        velocity = add(velocity, mul(sub(wind, velocity), drag * step))
        velocity = (velocity[0], velocity[1], velocity[2] - fall * step)
        move = mul(velocity, step)
        travelled += math.sqrt(dot(move, move))
        point = add(point, move)
    return puffs


def plume(scene, start, aim, speed, strands, wind=(0.0, 0.0, 0.0), mouth=0.1, seed=1, flakes=500, shadow=64, bias=0.0,
          power=1.0, shade=1.0, grain=6):
    """Queues the plume of a cannon, thrown from a point in a direction.

    strands gives for each strand (drag, fall, life, spread, swell, density, fade); power thickens the cloud, shade
    deepens the blue of its far side, grain is the number of puffs of each step. Returns the puffs.
    """
    cam = scene.camera
    rng = random.Random(seed)
    aim = unit(aim)
    puffs = []
    for drag, fall, life, spread, swell, density, fade in strands:
        puffs += strand(scene, rng, start, mul(aim, speed), drag, fall, wind, life, mouth, spread, swell, density, fade,
                        grain)
    if shadow:
        for center, radius, strength in puffs[::7]:
            if strength > 0.3 and radius > 0.2:
                scene.cast_blob(center, radius * 1.1, shadow, steps=8)
    depth = cam.project(start)[2]
    edge = FULL_W // PLUME_REDUCE // 16
    wide = FULL_W // PLUME_REDUCE + 2 * edge
    high = FULL_H // PLUME_REDUCE + 2 * edge
    flat = []
    for center, radius, strength in puffs:
        if dot(sub(center, cam.position), cam.forward) < 0.5:
            continue
        x, y, d = cam.project(center)
        flat.append((x / PLUME_REDUCE + edge, y / PLUME_REDUCE + edge, radius * cam.focal / d / PLUME_REDUCE, strength))
    specks = []
    speck_rng = random.Random(seed + 7)
    if puffs:
        for _ in range(flakes):
            center, radius, strength = puffs[int(len(puffs) * speck_rng.random() ** 0.7)]
            offset = unit((speck_rng.gauss(0.0, 1.0), speck_rng.gauss(0.0, 1.0), speck_rng.gauss(0.0, 1.0)))
            point = add(center, mul(offset, radius * (0.9 + speck_rng.random() * 1.6)))
            point = (point[0], point[1], point[2] - radius * 1.5 * speck_rng.random())
            if point[2] < scene.height(point[0], point[1]) or dot(sub(point, cam.position), cam.forward) < 0.5:
                continue
            x, y, d = cam.project(point)
            size = clamp(0.027 * cam.focal / d, 1.1, 3.2) * (0.6 + speck_rng.random() * 0.8)
            specks.append((x, y, size, int(90 + 150 * speck_rng.random())))
    texture_seed = rng.getrandbits(32)

    def paint():
        limits = (3.0, 6.0, 11.0, 20.0, 36.0, 64.0, 110.0, 1e9)
        cloud = Image.new("L", (wide, high), 0)
        for index, limit in enumerate(limits):
            low = limits[index - 1] if index else 0.0
            group = sorted((p for p in flat if low <= p[2] < limit), key=lambda p: p[3])
            if not group:
                continue
            layer = Image.new("L", (wide, high), 0)
            draw = ImageDraw.Draw(layer)
            mean = 0.0
            for x, y, r, strength in group:
                r = max(r, 0.8)
                draw.ellipse((x - r, y - r, x + r, y + r), fill=int(255 * clamp(strength * power)))
                mean += r
            mean /= len(group)
            layer = layer.filter(ImageFilter.GaussianBlur(max(0.6, mean * BLUR)))
            cloud = ImageChops.screen(cloud, layer)
        # Wisps: the cloud is uneven, in two sizes of noise.
        noise_rng = random.Random(texture_seed)
        rough = None
        for cells, weight in ((30, 0.6), (11, 0.4)):
            size = (max(2, wide // cells), max(2, high // cells))
            grain = Image.frombytes("L", size, bytes(noise_rng.getrandbits(8) for _ in range(size[0] * size[1])))
            grain = grain.resize((wide, high), Image.BICUBIC).point(lambda v, k=weight: int(v * k))
            rough = grain if rough is None else ImageChops.add(rough, grain)
        cloud = ImageChops.multiply(cloud, rough.point(lambda v: int(208 + 47 * smooth(40.0, 215.0, v))))
        # The light comes from the upper left: the billows are white where they face it, blue where they turn away.
        relief = None
        for reach in (max(5, wide // 64), max(10, wide // 30), max(20, wide // 14)):
            moved = cloud.copy()
            moved.paste(cloud, (-reach, -int(reach * 0.8)))
            side = ImageChops.subtract(moved, cloud, 1.0, 128)
            relief = side if relief is None else ImageChops.blend(relief, side, 0.5)
        relief = relief.filter(ImageFilter.GaussianBlur(3.0))
        veil = relief.point(lambda v: int(255 * (1.0 - clamp(0.86 + (v - 128) * shade / 52.0))))
        color = Image.composite(Image.new("RGB", (wide, high), PLUME_SHADE), Image.new("RGB", (wide, high), PLUME_LIGHT),
                                veil)
        box = (edge, edge, wide - edge, high - edge)
        color = color.crop(box).resize((FULL_W, FULL_H), Image.BILINEAR)
        mask = cloud.crop(box).point(lambda v: int(250 * (1.0 - math.exp(-v / 190.0)) / (1.0 - math.exp(-255 / 190.0))))
        mask = mask.resize((FULL_W, FULL_H), Image.BILINEAR)
        scene.image.paste(color, (0, 0), mask)
        if specks:
            layer = Image.new("L", (FULL_W, FULL_H), 0)
            draw = ImageDraw.Draw(layer)
            for x, y, size, value in specks:
                draw.ellipse((x - size, y - size, x + size, y + size), fill=value)
            scene.image.paste(Image.new("RGB", (FULL_W, FULL_H), WHITE), (0, 0), layer)
    scene.add(depth + bias, paint)
    return puffs


# ----------------------------------------------------------------------------------------------------------------------
# The pictures.

def open_scene(name, seed, stage, eye, aim, fov, slope, mounds=(), peaks=1300.0, away=1700.0, rough=20.0,
               tree_line=60.0, kind=None, rock=(0.34, 0.54)):
    """Prepares a scene around the hero, which stands at the origin: the ground with its mounds, the sky."""
    base = L.mountain(seed, slope=slope, peaks=peaks, away=away, rough=rough, corridor=30.0)
    height = heaped(base, [(stage.place(m[0], m[1]) + (m[2], m[3])) for m in mounds])
    hero = (0.0, 0.0, base(0.0, 0.0))
    target = stage.place(aim[0], aim[1])
    cam = L.Camera(add(hero, stage.eye(*eye)), add(hero, (target[0], target[1], aim[2])), fov)
    scene = (kind or L.Scene)(name, cam, height, seed)
    scene.rock_slope = rock
    scene.forest = L.woods(scene, tree_line)
    scene.sky()
    return scene


def picture_air_water_gun(name, seed):
    """An old air-water gun: a short pipe on a low tripod, an air hose and a water hose, a fierce narrow jet."""
    stage = Stage(142.0)
    scene = open_scene(name, seed, stage, (7.0, 1.3, 1.6), (0.95, 0.0, 1.15), 46.0, 0.17,
                       mounds=((4.3, 2.2, 0.6, 1.3), (4.9, 2.9, 0.4, 1.9)), peaks=1350.0, away=1800.0)
    scene.terrain(columns=COLUMNS)
    turn = stage.turn(0.9, 0.42)
    gun = stage.place(0.0, 0.0)
    ground = scene.ground(gun[0], gun[1])
    apex = add(ground, (0.0, 0.0, 1.02))
    head = aimed(add(apex, (0.0, 0.0, 0.1)), turn, 17.0)
    # The tripod.
    for swing in (180.0, 62.0, -62.0):
        a = math.radians(turn + swing)
        foot = scene.ground(gun[0] + math.cos(a) * 0.72, gun[1] + math.sin(a) * 0.72)
        scene.tube([add(foot, (0.0, 0.0, -0.03)), apex], 0.026, STEEL_DARK, bias=0.1)
        shade_line(scene, [foot, apex], 0.07, 215)
        scene.disc(add(foot, (0.0, 0.0, 0.02)), (0.0, 0.0, 1.0), 0.07, (70, 80, 100), ink=False, bias=0.15, steps=10)
    scene.ball(apex, 0.075, NAVY, bias=-0.02)
    # The pipe, its nozzle and the block where the hoses come in.
    lathe(scene, head, ((-0.56, 0.058, STEEL), (0.42, 0.058, NAVY), (0.42, 0.085, NAVY), (0.56, 0.085, GOLD),
                        (0.6, 0.07, STEEL_DARK), (0.74, 0.05, STEEL_DARK)), steps=20, bias=-0.05, front=(20, 24, 40))
    scene.box(head, (-0.8, -0.11, -0.1), (-0.54, 0.11, 0.1), NAVY, bias=-0.04)
    scene.tube([head.at(-0.67, 0.0, 0.1), head.at(-0.67, 0.0, 0.2)], 0.02, STEEL_DARK, bias=-0.06)
    scene.disc(head.at(-0.67, 0.0, 0.2), head.up, 0.085, RED, bias=-0.1, steps=12)
    shade_line(scene, [head.at(-0.8, 0.0, 0.0), head.at(0.74, 0.0, 0.0)], 0.16, 215)
    # The hydrant and the two hoses that snake on the snow.
    post = stage.place(-2.2, 2.6)
    outlet = hydrant(scene, post)
    ways = ((-1.0, RED, ((-1.05, -0.2), (-1.6, 0.5), (-0.95, 1.1), (-1.7, 1.7), (-2.2, 2.3))),
            (1.0, RUBBER, ((-0.6, 0.2), (-0.2, 0.9), (-0.8, 1.6), (-1.5, 2.2), (-2.0, 2.55))))
    for side, color, way in ways:
        inlet = head.at(-0.82, side * 0.06, -0.02)
        scene.ball(inlet, 0.045, GOLD, shine=False, bias=-0.03)
        rest = on_ground(scene, [stage.place(right, away) for right, away in way], 0.04)
        droop = lerp(inlet, rest[0], 0.5)
        droop = (droop[0], droop[1], droop[2] - 0.12)
        hose(scene, [inlet, droop] + rest + [add(outlet, mul(stage.right + (0.0,), side * 0.1))], 0.036, color)
    # The jet.
    plume(scene, head.at(0.74, 0.0, 0.0), head.forward, 16.0,
          ((2.5, 7.5, 1.6, 0.04, 0.12, 1.0, 0.4), (3.0, 5.0, 1.7, 0.065, 0.24, 0.6, 0.9),
           (3.6, 2.6, 1.9, 0.085, 0.36, 0.3, 1.5)),
          wind=mul(stage.away + (0.0,), 0.8), mouth=0.045, seed=seed, flakes=240, power=2.4, shade=0.3, grain=8)
    for right, away, tall in ((-4.5, 17.0, 10.0), (-0.5, 24.0, 12.0), (4.5, 20.0, 12.0), (9.5, 24.0, 13.0),
                              (7.0, 31.0, 12.0), (-9.0, 26.0, 11.0), (14.0, 34.0, 14.0), (1.5, 36.0, 13.0)):
        x, y = stage.place(right, away)
        L.fir(scene, x, y, tall)
    L.forest(scene, scene.forest, 900, 1400.0, near=45.0)
    scene.finish_ground()
    return scene.result()


def lance(scene, place, lean, detail=True):
    """Raises a snow lance: a slender pole leaning over the run from a padded foot; returns its head and direction."""
    base = scene.ground(place[0], place[1])
    foot = upright(base)
    slant = math.radians(24.0)
    along = unit((lean[0] * math.sin(slant), lean[1] * math.sin(slant), math.cos(slant)))
    pivot = add(base, (0.0, 0.0, 1.75))
    top = add(pivot, mul(along, 8.0))
    L.shaft(scene, add(base, (0.0, 0.0, -0.2)), pivot, 0.075, 0.075, STEEL_DARK, bias=0.1)
    if detail:
        # The pad around the foot, strapped.
        lathe(scene, foot, ((0.05, 0.3, GOLD), (0.12, 0.34, GOLD), (0.5, 0.34, INK), (0.53, 0.34, GOLD),
                            (1.0, 0.34, INK), (1.03, 0.34, GOLD), (1.42, 0.34, GOLD), (1.5, 0.3, GOLD)), steps=20,
              front=GOLD, glow=0.12)
        scene.cast([add(base, mul(scene.camera.right, -0.34)), add(base, mul(scene.camera.right, 0.34)),
                    add(base, (0.0, 0.0, 1.5))], 225)
        scene.tube([add(base, (0.0, 0.0, 1.55)), add(pivot, mul(along, 1.7))], 0.035, STEEL_DARK, bias=-0.02)
        scene.ball(pivot, 0.11, NAVY, bias=-0.05)
    L.shaft(scene, pivot, top, 0.055, 0.04, (214, 220, 230))
    head = L.Frame(top, along, cross(along, cross((0.0, 0.0, 1.0), along)))
    lathe(scene, head, ((-0.08, 0.05, NAVY), (-0.05, 0.12, NAVY), (0.3, 0.12, GOLD), (0.36, 0.12, NAVY),
                        (0.5, 0.1, NAVY), (0.56, 0.05, NAVY)), steps=16, bias=-0.1, front=NAVY)
    if detail:
        for point in ring_of(head, 0.33, 0.13, 8):
            scene.ball(point, 0.03, STEEL, shine=False, bias=-0.15)
    return head.at(0.4, 0.0, 0.0), along


def picture_lance(name, seed):
    """A snow lance: a slender pole about 9 m high over the edge of the run, a soft plume falling from high up."""
    stage = Stage(-14.0)
    scene = open_scene(name, seed, stage, (22.0, -2.0, 1.7), (3.8, 0.0, 4.5), 50.0, 0.2,
                       mounds=((6.4, 0.6, 1.0, 2.6), (8.4, 1.4, 0.5, 3.4)), peaks=850.0, away=2300.0, tree_line=90.0)
    scene.terrain(columns=COLUMNS)
    lean = unit(stage.place(1.0, 0.12) + (0.0,))
    wind = add(mul(stage.right + (0.0,), 1.1), (-0.5, 0.0, 0.0))
    spots = ((0.0, 0.0, True), stage.place(0.0, 50.0) + (False,), stage.place(0.0, 108.0) + (False,))
    for index, (x, y, detail) in enumerate(spots):
        mouth, along = lance(scene, (x, y), lean, detail)
        throw = unit(add(mul(lean, 0.9), (0.0, 0.0, 0.1)))
        if detail:
            plume(scene, mouth, throw, 11.0,
                  ((1.7, 2.8, 4.4, 0.06, 0.2, 1.0, 0.55), (1.4, 1.9, 5.2, 0.085, 0.3, 0.6, 0.9),
                   (1.1, 1.0, 5.6, 0.11, 0.4, 0.28, 1.5)),
                  wind=wind, mouth=0.1, seed=seed, flakes=380)
        else:
            plume(scene, mouth, throw, 11.0, ((1.6, 2.2, 5.0, 0.08, 0.3, 0.9, 0.9), (1.2, 1.2, 5.4, 0.12, 0.45, 0.4, 1.4)),
                  wind=wind, mouth=0.12, seed=seed + index, flakes=60, shadow=40)
    # The hydrant box and the hoses of the lance.
    box = resting(scene, stage.place(-1.35, -0.5), stage.turn(1.0, 0.25))
    scene.box(box, (-0.42, -0.34, 0.0), (0.42, 0.34, 0.62), NAVY, top=STEEL)
    scene.cast([box.at(-0.42, -0.34, 0.6), box.at(0.42, -0.34, 0.6), box.at(0.42, 0.34, 0.6), box.at(-0.42, 0.34, 0.6)],
               225)
    scene.disc(box.at(0.0, 0.0, 0.66), box.up, 0.12, RED, bias=-0.1, steps=12)
    for side, color in ((-0.14, RED), (0.14, RUBBER)):
        start = box.at(0.44, side, 0.3)
        path = on_ground(scene, [stage.place(-0.55, -0.62 + side * 2.2), stage.place(-0.3, -0.25 + side)], 0.04)
        hose(scene, [start, lerp(start, path[0], 0.5)] + path + [add(scene.ground(0.0, 0.0), (0.0, 0.0, 0.16))], 0.04,
             color, bias=0.3)
    # The forest stands behind the lances; the run opens on the right.
    edge = lambda x, y: dot((x, y, 0.0), stage.right + (0.0,)) < -5.0 - 2.0 * math.sin(x * 0.11)
    far = lambda x, y: dot((x, y, 0.0), stage.right + (0.0,)) > 36.0 + 4.0 * math.sin(x * 0.07)
    L.forest(scene, lambda x, y, z: 0.9, 520, 420.0, near=17.0, tall=(12.0, 20.0),
             keep=lambda x, y: (edge(x, y) and x > -6.0) or far(x, y))
    L.forest(scene, scene.forest, 900, 1500.0, near=300.0, keep=lambda x, y: edge(x, y) or far(x, y))
    for right, away, heading, tilt in ((15.0, 34.0, 205.0, -0.3), (9.0, 82.0, 160.0, 0.3)):
        x, y = stage.place(right, away)
        L.downhill(scene, x, y, heading, L.outfit(scene.rng), tilt)
    scene.finish_ground()
    return scene.result()


def picture_fan_gun(name, seed):
    """A mobile fan gun: a fat barrel on a wheeled carriage with its control box, throwing a wide plume."""
    stage = Stage(-52.0)
    scene = open_scene(name, seed, stage, (8.8, 1.6, 1.5), (1.5, 0.0, 1.95), 50.0, 0.2,
                       mounds=((4.7, -0.2, 0.9, 1.6), (5.4, 0.6, 0.6, 2.2)), peaks=1400.0, away=1400.0,
                       tree_line=140.0)
    scene.terrain(columns=COLUMNS)
    turn = stage.turn(1.0, -0.12)
    car = resting(scene, stage.place(-0.9, 0.0), turn)
    # The carriage: a chassis on two wheels and a front leg, a drawbar.
    scene.box(car, (-1.25, -0.5, 0.36), (0.95, 0.5, 0.56), NAVY, bias=0.15)
    for side in (-1.0, 1.0):
        wheel(scene, car.at(-0.35, side * 0.72, 0.31), car.left, 0.31, 0.11)
    scene.tube([car.at(0.95, 0.0, 0.46), car.at(1.5, 0.0, 0.4), car.at(1.95, 0.0, 0.3)], 0.045, STEEL_DARK)
    scene.tube([car.at(1.5, 0.0, 0.4), car.at(1.55, 0.0, 0.02)], 0.04, STEEL_DARK)
    scene.disc(car.at(1.55, 0.0, 0.03), car.up, 0.14, STEEL_DARK, bias=0.1, steps=12)
    scene.ball(car.at(1.97, 0.0, 0.3), 0.07, RED, bias=-0.05)
    scene.cast([car.at(-1.25, -0.5, 0.5), car.at(0.95, -0.5, 0.5), car.at(0.95, 0.5, 0.5), car.at(-1.25, 0.5, 0.5)], 235)
    for side in (-1.0, 1.0):
        scene.cast_blob(car.at(-0.35, side * 0.72, 0.31), 0.3, 235)
    shade_line(scene, [car.at(0.95, 0.0, 0.46), car.at(1.95, 0.0, 0.3)], 0.12, 220)
    # The turntable, the yoke and the barrel.
    lathe(scene, upright(car.at(0.2, 0.0, 0.56), car.up, car.forward),
          ((0.0, 0.36, STEEL_DARK), (0.1, 0.36, STEEL), (0.12, 0.2, STEEL_DARK), (0.34, 0.2, STEEL_DARK)), steps=20,
          front=STEEL_DARK, bias=0.1)
    barrel = aimed(car.at(0.25, 0.0, 1.62), turn, 17.0, 1.12)
    yoke(scene, barrel, car.at(0.2, 0.0, 0.9), NAVY)
    mouth = fan(scene, barrel, GOLD, NAVY)
    for point in (barrel.at(0.0, 0.0, 0.0), barrel.at(0.5, 0.0, 0.3), barrel.at(-0.6, 0.0, -0.2)):
        scene.cast_blob(point, 0.5, 235)
    # The control box, with its lamp.
    scene.box(car, (-1.2, -0.42, 0.56), (-0.62, 0.42, 1.32), SHELL, bias=0.05)
    scene.plate([car.at(-1.1, -0.43, 0.68), car.at(-0.72, -0.43, 0.68), car.at(-0.72, -0.43, 1.2),
                 car.at(-1.1, -0.43, 1.2)], NAVY, bias=-0.1)
    scene.ball(car.at(-0.82, -0.44, 0.95), 0.035, GOLD, bias=-0.2, shine=False)
    scene.tube([car.at(-0.9, 0.0, 1.32), car.at(-0.9, 0.0, 1.47)], 0.03, STEEL_DARK)
    scene.ball(car.at(-0.9, 0.0, 1.53), 0.075, RED, bias=-0.05)
    for point in (car.at(-0.9, 0.0, 0.9), car.at(-0.9, 0.0, 1.3)):
        scene.cast_blob(point, 0.42, 235)
    # The hose and the cable that leave toward the hydrant, out of the picture.
    for side, color, shift in ((-0.2, RED, 0.0), (0.2, RUBBER, 0.35)):
        start = car.at(-1.26, side, 0.45)
        path = on_ground(scene, [stage.place(-2.75, -0.35 + shift), stage.place(-3.3, -0.95 + shift * 0.5),
                                 stage.place(-4.1, -0.7 + shift), stage.place(-5.6, -1.4 + shift)], 0.045)
        hose(scene, [start, add(lerp(start, path[0], 0.45), (0.0, 0.0, -0.05))] + path, 0.042, color)
    plume(scene, mouth, barrel.forward, 14.0,
          ((2.6, 6.4, 2.4, 0.055, 0.14, 1.0, 0.4), (2.3, 4.4, 2.2, 0.08, 0.2, 0.6, 0.9),
           (2.0, 2.4, 2.2, 0.1, 0.3, 0.28, 1.6)),
          wind=add(mul(stage.away + (0.0,), 1.0), mul(stage.right + (0.0,), 0.3)), mouth=0.36, seed=seed, flakes=420,
          power=1.3)
    clear = lambda x, y: dot((x, y, 0.0), stage.away + (0.0,)) > 20.0 + 5.0 * math.sin(dot((x, y, 0.0), stage.right
                                                                                                + (0.0,)) * 0.09)
    L.forest(scene, lambda x, y, z: 0.85, 520, 300.0, near=20.0, tall=(11.0, 19.0), keep=clear)
    L.forest(scene, scene.forest, 1100, 1500.0, near=250.0, keep=clear)
    scene.finish_ground()
    return scene.result()


def fan_tower(scene, stage, place, turn, pitch, detail=True):
    """Raises an automatic fan gun on its tower, a padded mat around the mast; returns the frame of its barrel."""
    base = scene.ground(place[0], place[1])
    post = L.Frame(base, (math.cos(math.radians(turn)), math.sin(math.radians(turn)), 0.0))
    top = add(base, (0.0, 0.0, 3.75))
    L.shaft(scene, add(base, (0.0, 0.0, -0.3)), top, 0.2, 0.15, STEEL, bias=0.2)
    # The mat.
    scene.box(post, (-0.46, -0.46, 0.0), (0.46, 0.46, 2.0), RED, bias=0.1, ink=detail)
    scene.cast([post.at(-0.46, -0.46, 0.0), post.at(0.46, 0.46, 0.0), post.at(0.46, 0.46, 2.0), post.at(-0.46, -0.46, 2.0)],
               235)
    if detail:
        for up in (0.66, 1.33):
            loop = [post.at(-0.47, -0.47, up), post.at(0.47, -0.47, up), post.at(0.47, 0.47, up), post.at(-0.47, 0.47, up)]
            scene.tube(loop + [loop[0]], 0.014, (120, 20, 30), ink=False, shine=False, least=2.0)
        # The control box on the mast, above the mat.
        scene.box(post, (-0.5, -0.24, 2.3), (-0.16, 0.24, 2.95), SHELL, bias=-0.1)
        scene.ball(post.at(-0.52, 0.0, 2.75), 0.04, GOLD, shine=False, bias=-0.3)
    # The platform, the yoke and the barrel.
    lathe(scene, upright(top), ((-0.1, 0.2, NAVY), (0.0, 0.5, NAVY), (0.12, 0.5, STEEL_DARK), (0.14, 0.24, STEEL_DARK),
                                (0.4, 0.24, STEEL_DARK)), steps=20, front=STEEL_DARK)
    barrel = aimed(add(top, (0.0, 0.0, 1.22)), turn, pitch, 1.2)
    yoke(scene, barrel, add(top, (0.0, 0.0, 0.42)), NAVY)
    fan(scene, barrel, SHELL, NAVY, detail)
    scene.tube([barrel.at(-0.2, 0.0, 0.47), barrel.at(-0.2, 0.0, 0.6)], 0.03, STEEL_DARK)
    scene.ball(barrel.at(-0.2, 0.0, 0.66), 0.07, GOLD, bias=-0.05)
    for point in (barrel.at(0.0, 0.0, 0.0), barrel.at(0.45, 0.0, 0.0), barrel.at(-0.5, 0.0, 0.0)):
        scene.cast_blob(point, 0.55, 230)
    return barrel


def picture_fan_tower(name, seed):
    """A large automatic fan gun on a fixed tower beside a groomed run, a big plume over the run; another far away."""
    stage = Stage(-78.0)
    scene = open_scene(name, seed, stage, (13.0, 2.4, 1.6), (2.0, 0.0, 3.1), 50.0, 0.2,
                       mounds=((9.0, 7.5, 1.2, 3.0), (10.5, 9.5, 0.8, 4.2)), peaks=1000.0, away=2300.0,
                       tree_line=30.0)
    scene.terrain(columns=COLUMNS)
    turn = stage.turn(0.8, 0.6)
    wind = add(mul(stage.away + (0.0,), 2.4), mul(stage.right + (0.0,), 1.0))
    barrel = fan_tower(scene, stage, stage.place(-1.0, 0.0), turn, 11.0)
    plume(scene, barrel.at(0.56, 0.0, 0.0), barrel.forward, 24.0,
          ((2.0, 5.4, 2.8, 0.07, 0.2, 1.0, 0.5), (1.7, 3.4, 2.7, 0.1, 0.3, 0.55, 1.0),
           (1.4, 1.5, 2.8, 0.13, 0.42, 0.26, 1.6)),
          wind=wind, mouth=0.42, seed=seed, flakes=460, power=1.3)
    # The hydrant pit at the foot of the tower.
    pit = resting(scene, stage.place(-2.4, -0.5), turn + 20.0)
    scene.box(pit, (-0.4, -0.4, -0.2), (0.4, 0.4, 0.28), NAVY, top=STEEL)
    scene.cast([pit.at(-0.4, -0.4, 0.28), pit.at(0.4, -0.4, 0.28), pit.at(0.4, 0.4, 0.28), pit.at(-0.4, 0.4, 0.28)], 225)
    hose(scene, [pit.at(0.3, 0.0, 0.2)] + on_ground(scene, [stage.place(-1.85, -0.75), stage.place(-1.4, -0.45)], 0.05)
         + [add(scene.ground(*stage.place(-1.0, -0.47)), (0.0, 0.0, 0.3))], 0.045, RUBBER, bias=0.3)
    # The second gun, far down the run.
    other = stage.place(8.5, 58.0)
    far = fan_tower(scene, stage, other, turn + 14.0, 14.0, False)
    plume(scene, far.at(0.56, 0.0, 0.0), far.forward, 24.0,
          ((2.0, 5.0, 2.8, 0.07, 0.2, 1.0, 0.6), (1.5, 2.2, 3.4, 0.12, 0.36, 0.45, 1.2)),
          wind=wind, mouth=0.5, seed=seed + 3, flakes=90, shadow=44)
    # The run is groomed: the lines of the machine go down along it.
    down = unit(stage.place(0.2, 1.0) + (0.0,))
    across = unit(stage.place(1.0, -0.2) + (0.0,))
    start = stage.place(-0.5, -6.0)
    fresh = stage.place(9.6, 8.3)
    rng = random.Random(seed + 11)
    for lane in range(52):
        shift = 0.8 + lane * 0.5 + rng.random() * 0.08
        points = []
        for k in range(64):
            d = k * 2.5
            x = start[0] + down[0] * d + across[0] * shift
            y = start[1] + down[1] * d + across[1] * shift
            point = add(scene.ground(x, y), (0.0, 0.0, 0.02))
            if dot(sub(point, scene.camera.position), scene.camera.forward) > 9.0 and math.hypot(x - fresh[0], y - fresh[1]) > 7.5:
                points.append(point)
            else:
                if len(points) > 1:
                    scene.mark(points, 0.06, (188, 212, 244), 255)
                points = []
        if len(points) > 1:
            scene.mark(points, 0.06, (188, 212, 244), 255)
    side = lambda x, y: (dot((x, y, 0.0), across) < -7.0 - 3.0 * math.sin(dot((x, y, 0.0), down) * 0.08)
                         or dot((x, y, 0.0), across) > 40.0 + 4.0 * math.sin(dot((x, y, 0.0), down) * 0.06))
    L.forest(scene, lambda x, y, z: 0.8, 420, 330.0, near=14.0, tall=(10.0, 17.0),
             keep=lambda x, y: side(x, y) and dot((x, y, 0.0), stage.away + (0.0,)) > 12.0)
    L.forest(scene, scene.forest, 1000, 1500.0, near=250.0, keep=side)
    L.downhill(scene, start[0] + down[0] * 34.0 + across[0] * 15.0, start[1] + down[1] * 34.0 + across[1] * 15.0,
               math.degrees(math.atan2(down[1], down[0])) + 22.0, L.outfit(scene.rng), -0.3)
    scene.finish_ground()
    return scene.result()


class Autumn(L.Scene):
    """A scene of the mild season: the snow keeps to the heights and to a few patches, the meadow is green and brown."""

    snow_line = 520.0
    heaps = ()

    def ground_color(self, light, flat, distance, x, y, z):
        """Returns the color of a piece of ground: the meadow under the snow line, and what the series paints above."""
        woods = self.forest
        self.forest = None
        color = L.Scene.ground_color(self, light, flat, distance, x, y, z)
        self.forest = woods
        noise = self.noise
        cover = smooth(self.snow_line + 90.0, self.snow_line - 90.0, z + (noise.fbm(x * 0.004, y * 0.004, 2) - 0.5) * 420.0)
        cover *= 1.0 - 0.8 * smooth(0.36, 0.58, 1.0 - flat)
        if distance < 500.0:
            patch = noise.fbm(x / 13.0 + 4.0, y / 9.0 + 1.0, 2)
            cover *= 1.0 - smooth(0.64, 0.7, patch) * 0.94
            for hx, hy, radius in self.heaps:
                cover *= smooth(0.8, 1.25, math.hypot(x - hx, y - hy) / radius + (noise.at(x * 0.9, y * 0.9) - 0.5) * 0.3)
        if cover > 0.01:
            lit = light / self.camera.sun[2]
            grass = mix(GRASS, STRAW, smooth(0.34, 0.66, noise.fbm(x * 0.021 + 2.0, y * 0.021, 2)))
            grass = mix(grass, EARTH, smooth(0.5, 0.74, noise.fbm(x * 0.05 + 9.0, y * 0.034 + 5.0, 2)) * 0.85)
            if distance < 300.0:
                tuft = noise.at(x * 1.9, y * 1.9) * 0.6 + noise.at(x * 0.6 + 4.0, y * 0.6) * 0.4
                grass = tone(grass, (tuft - 0.5) * 0.7 * (1.0 - distance / 300.0))
            grass = tone(grass, clamp((lit - 0.82) * 0.7, -0.42, 0.2))
            if distance > 1500.0:
                grass = mix(grass, L.HAZE, (1.0 - math.exp(-(distance - 1500.0) / self.haze)) * 0.5)
            color = mix(color, grass, cover)
        if woods is not None and distance > 700.0:
            density = woods(x, y, z)
            if density > 0.02:
                tint = mix(L.FIR_DARK, L.FIR_MID, clamp(light * 0.45 + noise.at(x * 0.02, y * 0.02) * 0.5 - 0.2))
                tint = mix(tint, LARCH[1], smooth(0.62, 0.78, noise.at(x * 0.011 + 6.0, y * 0.011)) * 0.7)
                if distance > 1500.0:
                    tint = mix(tint, L.HAZE, (1.0 - math.exp(-(distance - 1500.0) / self.haze)) * 0.4)
                color = mix(color, tint, smooth(0.12, 0.5, density) * smooth(700.0, 1300.0, distance) * 0.95)
        return color


def picture_snow_factory(name, seed):
    """An all-weather snow maker: a white and navy container, fans on its roof, a pipe that spits snow on a heap."""
    stage = Stage(128.0)
    heap = (4.9, 0.4)
    scene = open_scene(name, seed, stage, (20.0, 2.0, 2.7), (1.2, 0.0, 2.9), 48.0, 0.13,
                       mounds=((heap[0], heap[1], 2.3, 2.4), (heap[0] + 1.6, heap[1] + 1.2, 1.0, 2.2),
                               (heap[0] - 1.1, heap[1] + 0.8, 0.7, 1.8)),
                       peaks=1050.0, away=1900.0, rough=16.0, tree_line=170.0, kind=Autumn)
    scene.heaps = ((stage.place(*heap)) + (4.3,), (stage.place(heap[0] + 1.6, heap[1] + 1.5)) + (3.6,))
    scene.terrain(columns=COLUMNS)
    turn = stage.turn(1.0, 0.32)
    box = resting(scene, stage.place(-2.4, 0.3), turn)
    box = L.Frame(add(box.origin, (0.0, 0.0, 0.12)), box.forward)
    lx, ly, lz = 3.05, 1.22, 2.6
    # The container: navy below, white above, on four feet.
    for f in (-lx + 0.3, lx - 0.3):
        for s in (-ly + 0.2, ly - 0.2):
            scene.box(box, (f - 0.2, s - 0.15, -0.5), (f + 0.2, s + 0.15, 0.0), (90, 96, 110), bias=0.3)
    for low, high, wall, end in ((0.0, 1.0, NAVY, tone(NAVY, -0.3)), (1.0, lz, (244, 247, 252), (188, 204, 230))):
        scene.plate([box.at(-lx, -ly, low), box.at(lx, -ly, low), box.at(lx, -ly, high), box.at(-lx, -ly, high)], wall,
                    bias=0.05, lit=False)
        scene.plate([box.at(lx, -ly, low), box.at(lx, ly, low), box.at(lx, ly, high), box.at(lx, -ly, high)], end,
                    bias=0.05, lit=False)
    scene.plate([box.at(-lx, -ly, lz), box.at(lx, -ly, lz), box.at(lx, ly, lz), box.at(-lx, ly, lz)], (214, 224, 240),
                bias=0.0, lit=False)
    scene.cast([box.at(-lx, -ly, 0.0), box.at(lx, -ly, 0.0), box.at(lx, ly, 0.0), box.at(-lx, ly, 0.0)], 240)
    scene.cast([box.at(-lx, -ly, lz), box.at(lx, -ly, lz), box.at(lx, ly, lz), box.at(-lx, ly, lz)], 240)
    scene.cast([box.at(-lx, ly, 0.0), box.at(lx, -ly, 0.0), box.at(lx, -ly, lz), box.at(-lx, ly, lz)], 240)
    near = -ly - 0.02
    # The gold line, the louvres, the doors of the machine room.
    scene.plate([box.at(-lx, near, 1.0), box.at(lx, near, 1.0), box.at(lx, near, 1.12), box.at(-lx, near, 1.12)], GOLD,
                ink=False, bias=-0.2, lit=False)
    for start in (-2.55, -1.2):
        scene.plate([box.at(start, near, 1.38), box.at(start + 1.1, near, 1.38), box.at(start + 1.1, near, 2.32),
                     box.at(start, near, 2.32)], DARK, bias=-0.25, lit=False)
        for k in range(7):
            up = 1.46 + k * 0.125
            scene.plate([box.at(start + 0.05, near - 0.01, up), box.at(start + 1.05, near - 0.01, up),
                         box.at(start + 1.05, near - 0.01, up + 0.05), box.at(start + 0.05, near - 0.01, up + 0.05)],
                        (112, 128, 156), ink=False, bias=-0.3, lit=False)
    for start in (0.55, 1.65):
        scene.plate([box.at(start, near, 0.12), box.at(start + 1.0, near, 0.12), box.at(start + 1.0, near, 2.4),
                     box.at(start, near, 2.4)], SHELL, bias=-0.25, lit=False)
        scene.plate([box.at(start + 0.05, near - 0.01, 0.16), box.at(start + 0.95, near - 0.01, 0.16),
                     box.at(start + 0.95, near - 0.01, 0.98), box.at(start + 0.05, near - 0.01, 0.98)], NAVY,
                    ink=False, bias=-0.3, lit=False)
        scene.tube([box.at(start + 0.5 + (0.38 if start < 1.0 else -0.38), near - 0.03, 1.2),
                    box.at(start + 0.5 + (0.38 if start < 1.0 else -0.38), near - 0.03, 1.6)], 0.022, STEEL_DARK,
                   bias=-0.4)
    scene.plate([box.at(-0.35, near, 1.5), box.at(0.2, near, 1.5), box.at(0.2, near, 2.1), box.at(-0.35, near, 2.1)],
                (212, 218, 228), bias=-0.25, lit=False)
    scene.ball(box.at(-0.2, near - 0.02, 1.92), 0.05, RED, shine=False, bias=-0.4)
    scene.ball(box.at(0.05, near - 0.02, 1.92), 0.05, GOLD, shine=False, bias=-0.4)
    # The end wall toward the heap: ribs.
    for s in (-0.8, -0.4, 0.0, 0.4, 0.8):
        scene.tube([box.at(lx + 0.02, s, 0.15), box.at(lx + 0.02, s, lz - 0.15)], 0.02, (150, 160, 178), ink=False,
                   shine=False, least=2.0, bias=-0.2)
    # The fans on the roof.
    for f in (-1.95, -0.45):
        fan_frame = upright(box.at(f, 0.0, lz), box.up, box.forward)
        lathe(scene, fan_frame, ((0.0, 0.66, STEEL_DARK), (0.1, 0.66, STEEL), (0.42, 0.6, STEEL_DARK), (0.46, 0.52, DARK)),
              steps=24, front=(30, 38, 60), bias=-0.3)
        for i in range(6):
            a = 2.0 * math.pi * i / 6
            scene.plate([fan_frame.at(0.47, 0.06 * math.cos(a), 0.06 * math.sin(a)),
                         fan_frame.at(0.47, 0.48 * math.cos(a), 0.48 * math.sin(a)),
                         fan_frame.at(0.47, 0.48 * math.cos(a + 0.5), 0.48 * math.sin(a + 0.5))], (96, 112, 140), ink=False,
                        bias=-0.6, lit=False)
        scene.ball(fan_frame.at(0.48, 0.0, 0.0), 0.1, STEEL, bias=-0.7)
    # The pipe: out of the roof, over the end wall, down to the heap.
    spout = stage.place(heap[0] - 1.5, heap[1]) + (box.origin[2] + 4.9,)
    out = unit(sub(spout, box.at(lx, 0.0, 3.7)))
    pipe = curve([box.at(1.9, 0.0, lz - 0.1), box.at(1.9, 0.0, lz + 0.8), box.at(2.5, 0.0, lz + 1.25),
                  lerp(box.at(2.5, 0.0, lz + 1.25), spout, 0.6), spout, add(spout, add(mul(out, 0.5), (0.0, 0.0, -0.3)))],
                 6)
    scene.tube(pipe, 0.14, STEEL, bias=-0.4)
    shade_line(scene, pipe, 0.3, 215)
    lathe(scene, upright(box.at(1.9, 0.0, lz), box.up, box.forward), ((0.0, 0.3, NAVY), (0.14, 0.3, NAVY), (0.16, 0.2, NAVY)),
          steps=16, front=NAVY, bias=-0.35)
    mouth = pipe[-1]
    scene.ball(mouth, 0.17, NAVY, bias=-0.45, shine=False)
    prop = box.at(lx + 0.9, 0.0, 0.0)
    scene.tube([scene.ground(prop[0], prop[1]), lerp(box.at(2.5, 0.0, lz + 1.25), spout, 0.42)], 0.04, STEEL_DARK,
               bias=-0.1)
    # The cable and the water hose.
    for side, color, shift in ((-0.25, RUBBER, 0.0), (0.2, RED, 0.5)):
        start = box.at(-lx + 0.5 + shift, -ly - 0.02, 0.3)
        path = on_ground(scene, [stage.place(-5.0 + shift, -1.6 - shift * 0.4), stage.place(-6.3 + shift, -2.6),
                                 stage.place(-7.4, -2.3 - shift), stage.place(-9.5, -3.4 - shift)], 0.05)
        hose(scene, [start, add(lerp(start, path[0], 0.5), (0.0, 0.0, -0.1))] + path, 0.05, color, bias=-0.3)
    # The snow falls in a thick stream, with a little dust.
    throw = unit(add(mul(out, 0.8), (0.0, 0.0, -0.6)))
    plume(scene, add(mouth, mul(throw, 0.1)), throw, 6.5,
          ((0.7, 8.5, 1.5, 0.1, 0.2, 1.0, 0.25), (1.2, 5.0, 1.5, 0.16, 0.4, 0.4, 1.0),
           (1.6, 1.8, 1.8, 0.2, 0.5, 0.16, 1.6)),
          wind=mul(stage.right + (0.0,), 1.0), mouth=0.13, seed=seed, flakes=260, shadow=0, bias=-3.0, power=1.3,
          shade=0.35)
    # Larches in their gold among the pines, away from the machine.
    rng = random.Random(seed + 5)
    density = L.woods(scene, 170.0, scale=180.0, low=0.26, high=0.56)
    cam = scene.camera
    for _ in range(900):
        right = (rng.random() * 2.0 - 1.0) * 190.0
        away = 15.0 + 360.0 * rng.random() ** 0.7
        x, y = stage.place(right, away)
        tall = 9.0 + rng.random() * 8.0
        if (abs(right) < 15.0 + away * 0.08 and away < 60.0) or (-1.0 < right < 13.0 and away < 120.0):
            continue
        if not scene.visible((x, y, scene.height(x, y) + tall * 0.6)):
            continue
        if rng.random() > density(x, y, scene.height(x, y)) * 0.9:
            continue
        if rng.random() < 0.36:
            tree(scene, x, y, tall * 0.9, LARCH, 0.3)
        else:
            tree(scene, x, y, tall, PINE)
    for right, away, tall, palette in ((-8.6, 9.0, 13.0, PINE), (-11.5, 12.0, 11.0, LARCH), (-6.0, 15.0, 12.0, LARCH),
                                       (-3.0, 26.0, 14.0, PINE), (22.0, 34.0, 12.0, LARCH)):
        x, y = stage.place(right, away)
        tree(scene, x, y, tall, palette)
    scene.finish_ground()
    return scene.result()


PICTURES = (
    ("air-water-gun", picture_air_water_gun, 1101),
    ("lance", picture_lance, 1207),
    ("fan-gun", picture_fan_gun, 1303),
    ("fan-tower", picture_fan_tower, 1409),
    ("snow-factory", picture_snow_factory, 1511),
)


def render(job):
    """Draws one picture and returns its name and its bytes."""
    name, function, seed = job
    image = function(name, seed)
    return name, image.tobytes()


def provenance(folder, names):
    """Writes the provenance record of the folder."""
    files = {}
    for name in names:
        files[name + ".png"] = {
            "author": "Byron 3D Games Studio",
            "source": "generated",
            "license": "GPL-3.0-or-later",
            "tools": ["Claude", "Pillow 13.0.0"],
            "comment": "Picture of the snow cannon model " + name + " shown while the player places a cannon, drawn by "
                       + SCRIPT,
        }
    record = {"format": "game.provenance", "version": 1, "files": files}
    with open(os.path.join(folder, "provenance.json"), "w", encoding="utf-8", newline="\n") as output:
        json.dump(record, output, indent=2, ensure_ascii=False)
        output.write("\n")


def save(image, path):
    """Writes a picture with a palette of 256 colors, and returns it as written.

    The palette is chosen on the picture and on its vivid pixels counted many times over, so that the few accents of
    the hardware keep their gold, their red and their navy beside the many blues of the snow.
    """
    vivid = [pixel for pixel in image.get_flattened_data() if max(pixel) - min(pixel) > 96 and pixel[0] > pixel[2]]
    study = Image.new("RGB", (WIDTH, HEIGHT * 2))
    study.paste(image, (0, 0))
    if vivid:
        accents = Image.new("RGB", (WIDTH, HEIGHT))
        accents.putdata([vivid[i % len(vivid)] for i in range(WIDTH * HEIGHT)])
        study.paste(accents.crop((0, 0, WIDTH, HEIGHT // 4)), (0, HEIGHT))
        study = study.crop((0, 0, WIDTH, HEIGHT + HEIGHT // 4))
    else:
        study = image
    palette = study.quantize(256, Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
    reduced = image.quantize(256, palette=palette, dither=Image.Dither.NONE)
    reduced.save(path, "PNG", optimize=True)
    if os.path.getsize(path) > LIMIT:
        raise ValueError(path + " is heavier than " + str(LIMIT) + " bytes")
    return reduced.convert("RGB")


def main():
    """Writes every picture and the provenance record."""
    arguments = sys.argv[1:]
    only = None
    board = None
    folder = FOLDER
    jobs = min(2, os.cpu_count() or 1)
    while arguments:
        option = arguments.pop(0)
        if option == "--only" and arguments:
            only = arguments.pop(0).split(",")
        elif option == "--sheet" and arguments:
            board = arguments.pop(0)
        elif option == "--jobs" and arguments:
            jobs = max(1, min(2, int(arguments.pop(0))))
        elif option == "--out" and arguments:
            folder = arguments.pop(0)
        else:
            print(__doc__)
            return 2
    os.makedirs(folder, exist_ok=True)
    todo = [job for job in PICTURES if only is None or job[0] in only]
    if jobs > 1 and len(todo) > 1:
        with multiprocessing.Pool(jobs) as pool:
            done = pool.map(render, todo, 1)
    else:
        done = [render(job) for job in todo]
    images = []
    for name, data in done:
        image = Image.frombytes("RGB", (WIDTH, HEIGHT), data)
        images.append(save(image, os.path.join(folder, name + ".png")))
    if only is None:
        provenance(folder, [job[0] for job in PICTURES])
    if board:
        L.sheet(board, images)
    return 0


if __name__ == "__main__":
    sys.exit(main())
