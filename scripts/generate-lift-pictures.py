#!/usr/bin/env python3
"""Generates the picture of each type of ski lift, shown beside its data while the player draws a lift.

Usage (from the repository root, Python 3 with Pillow 13.0.0):
    python3 -I scripts/generate-lift-pictures.py [--only name[,name]] [--sheet contact-sheet.png] [--jobs n]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/lifts/ one opaque picture of 640 by 360 pixels for each
lift type (rope-tow, carpet, platter, t-bar, chair-2, chair-3, chair-4, express-4, express-6, egg, gondola, cable-car),
one of the avalanche blasting line (blast) and the provenance.json of the folder. --sheet also writes a contact sheet of the pictures, outside the resources.

The pictures are a series in the manner of the piste map of the game, a painted and printed ski map: luminous snow with
blue shadows that follow the slope, a deep blue sky, far ranges with brown rock, dark green firs, and the hardware of
the lift in dark ink with a few accents of navy, gold and red. The light always comes from the upper left.

Each picture is a small scene in three dimensions, in meters, Z up: a height function gives the ground, painted as a
shaded mesh seen from a camera; the lift (ropes, towers, carriers, people) is built from tubes, plates and rounded
shells placed on that ground, sorted by depth and drawn from the farthest to the nearest. The scene is drawn three times
larger than the picture and reduced, which smooths every edge, and written as an opaque truecolor file. A full run
takes about a minute on four cores.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: every random choice comes from a fixed seed and nothing reads a clock.
"""
import json
import math
import multiprocessing
import os
import random
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "lifts")
SCRIPT = "scripts/generate-lift-pictures.py"

# The picture, and the factor of the larger drawing it is reduced from.
WIDTH, HEIGHT = 640, 360
SCALE = 3
FULL_W, FULL_H = WIDTH * SCALE, HEIGHT * SCALE

# The accents of the game, and the ink of the hardware.
NAVY = (21, 48, 95)
GOLD = (245, 191, 42)
RED = (206, 44, 48)
INK = (22, 28, 46)
WHITE = (255, 255, 255)

# Snow, from the full light to the deep shadow.
SNOW_LIGHT = (255, 255, 255)
SNOW_SOFT = (214, 232, 250)
SNOW_SHADE = (112, 164, 226)
SNOW_DEEP = (58, 108, 190)
# Rock, from the lit ochre to the shaded brown.
ROCK_LIGHT = (222, 178, 124)
ROCK_MID = (164, 122, 92)
ROCK_SHADE = (84, 82, 112)
# Firs.
FIR_DARK = (16, 52, 50)
FIR_MID = (30, 84, 66)
FIR_LIGHT = (66, 128, 92)
# Sky, from the zenith to the horizon.
SKY_TOP = (6, 58, 136)
SKY_MID = (22, 104, 186)
SKY_LOW = (104, 178, 232)
HAZE = (150, 196, 236)
# Steel, wood, glass.
STEEL = (198, 206, 216)
STEEL_DARK = (120, 132, 150)
WOOD = (150, 96, 54)
WOOD_DARK = (104, 62, 38)
SKIN = (236, 184, 150)

JACKETS = (RED, GOLD, NAVY, (28, 142, 150), (236, 120, 40), (186, 52, 120), (244, 244, 248), (122, 186, 62),
           (60, 120, 210), (120, 70, 160))
PANTS = ((30, 36, 54), (44, 52, 70), NAVY, (70, 70, 80), (150, 36, 44), (40, 96, 110), (56, 110, 190), (226, 228, 234),
         (236, 176, 44), (36, 40, 60))


# ----------------------------------------------------------------------------------------------------------------------
# Small mathematics.

def add(a, b):
    """Returns the sum of two vectors."""
    return (a[0] + b[0], a[1] + b[1], a[2] + b[2])


def sub(a, b):
    """Returns the difference of two vectors."""
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def mul(a, k):
    """Returns a vector times a number."""
    return (a[0] * k, a[1] * k, a[2] * k)


def dot(a, b):
    """Returns the scalar product of two vectors."""
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def cross(a, b):
    """Returns the vector product of two vectors."""
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def unit(a):
    """Returns a vector with a length of one."""
    length = math.sqrt(dot(a, a)) or 1.0
    return (a[0] / length, a[1] / length, a[2] / length)


def lerp(a, b, t):
    """Returns the point between two vectors, or two numbers."""
    if isinstance(a, tuple):
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(len(a)))
    return a + (b - a) * t


def clamp(value, low=0.0, high=1.0):
    """Keeps a number between two bounds."""
    return low if value < low else high if value > high else value


def smooth(low, high, value):
    """Returns the smooth step of a value between two bounds."""
    t = clamp((value - low) / (high - low))
    return t * t * (3.0 - 2.0 * t)


def mix(first, second, t):
    """Returns the color between two colors."""
    t = clamp(t)
    return (int(first[0] + (second[0] - first[0]) * t + 0.5), int(first[1] + (second[1] - first[1]) * t + 0.5),
            int(first[2] + (second[2] - first[2]) * t + 0.5))


def tone(color, light):
    """Returns a color lit (above 0) toward white or shaded (below 0) toward the ink."""
    if light >= 0:
        return mix(color, WHITE, light)
    return mix(color, INK, -light)


class Noise:
    """Smooth noise of the plane, from a seed."""

    def __init__(self, seed):
        rng = random.Random(seed)
        self.table = [rng.random() for _ in range(65536)]

    def at(self, x, y):
        """Returns the noise at a point, from 0 to 1."""
        xi = math.floor(x)
        yi = math.floor(y)
        fx = x - xi
        fy = y - yi
        fx = fx * fx * (3.0 - 2.0 * fx)
        fy = fy * fy * (3.0 - 2.0 * fy)
        table = self.table
        i0 = xi & 255
        i1 = (xi + 1) & 255
        j0 = (yi & 255) << 8
        j1 = ((yi + 1) & 255) << 8
        a = table[j0 | i0]
        b = table[j0 | i1]
        c = table[j1 | i0]
        d = table[j1 | i1]
        return a + (b - a) * fx + (c - a + (a - b - c + d) * fx) * fy

    def fbm(self, x, y, octaves=4):
        """Returns the sum of several scales of the noise, from 0 to 1."""
        total = 0.0
        weight = 0.5
        for _ in range(octaves):
            total += weight * self.at(x, y)
            x, y = (x * 0.8 - y * 0.6) * 2.03 + 17.1, (x * 0.6 + y * 0.8) * 2.03 + 9.7
            weight *= 0.5
        return total / (1.0 - weight * 2.0)

    def ridged(self, x, y, octaves=6):
        """Returns a noise with sharp crests, from 0 to 1."""
        total = 0.0
        weight = 0.5
        gain = 1.0
        for _ in range(octaves):
            n = 1.0 - abs(2.0 * self.at(x, y) - 1.0)
            n = n * n * gain
            total += weight * n
            gain = clamp(n * 1.6 + 0.25)
            x, y = (x * 0.8 - y * 0.6) * 2.07 + 31.3, (x * 0.6 + y * 0.8) * 2.07 + 11.9
            weight *= 0.5
        return total


# ----------------------------------------------------------------------------------------------------------------------
# The camera and the scene.

class Camera:
    """A camera: a position, a point looked at and a field of view."""

    def __init__(self, position, target, fov=40.0):
        self.position = position
        self.forward = unit(sub(target, position))
        self.right = unit(cross(self.forward, (0.0, 0.0, 1.0)))
        self.up = cross(self.right, self.forward)
        self.focal = FULL_W / 2.0 / math.tan(math.radians(fov) / 2.0)
        flat_right = self.right
        flat_forward = unit((self.forward[0], self.forward[1], 0.0))
        # The sun is up on the left, a little behind the viewer.
        self.sun = unit(add(add(mul(flat_right, -0.80), mul(flat_forward, 0.12)), (0.0, 0.0, 0.58)))

    def project(self, point):
        """Returns the place of a point in the large picture, and its depth."""
        d = sub(point, self.position)
        depth = dot(d, self.forward)
        if depth < 0.2:
            depth = 0.2
        k = self.focal / depth
        return (FULL_W / 2.0 + dot(d, self.right) * k, FULL_H / 2.0 - dot(d, self.up) * k, depth)

    def horizon(self):
        """Returns the height of the horizon in the large picture."""
        f = self.forward
        return FULL_H / 2.0 + self.focal * f[2] / math.hypot(f[0], f[1])


class Frame:
    """A local frame: an origin and the forward, left and up directions."""

    def __init__(self, origin, forward, up=(0.0, 0.0, 1.0), size=1.0):
        self.origin = origin
        self.up = unit(up)
        self.left = unit(cross(self.up, forward))
        self.forward = cross(self.left, self.up)
        self.size = size

    def at(self, forward, left, up):
        """Returns the point at local coordinates."""
        o = self.origin
        f = self.forward
        s = self.left
        u = self.up
        k = self.size
        forward *= k
        left *= k
        up *= k
        return (o[0] + f[0] * forward + s[0] * left + u[0] * up, o[1] + f[1] * forward + s[1] * left + u[1] * up,
                o[2] + f[2] * forward + s[2] * left + u[2] * up)

    def moved(self, forward, left, up, size=1.0):
        """Returns the same frame at another origin."""
        return Frame(self.at(forward, left, up), self.forward, self.up, self.size * size)

    def turned(self, degrees):
        """Returns the frame turned around its up direction."""
        a = math.radians(degrees)
        f = add(mul(self.forward, math.cos(a)), mul(self.left, math.sin(a)))
        return Frame(self.origin, f, self.up, self.size)


class Scene:
    """A picture being drawn: the ground, then the parts sorted by depth."""

    def __init__(self, name, camera, height, seed):
        self.name = name
        self.camera = camera
        self.height = height
        self.rng = random.Random(seed)
        self.noise = Noise(seed + 101)
        self.image = Image.new("RGB", (FULL_W, FULL_H), SKY_MID)
        self.draw = ImageDraw.Draw(self.image)
        self.shadow = Image.new("L", (FULL_W, FULL_H), 0)
        self.shadow_draw = ImageDraw.Draw(self.shadow)
        self.parts = []
        self.marks = []
        # What the ground is made of.
        self.rock_slope = (0.34, 0.54)
        self.rock_from = -1e9
        self.forest = None
        self.grass = None
        self.haze = 26000.0

    def ground(self, x, y):
        """Returns the point of the ground at a place."""
        return (x, y, self.height(x, y))

    # -- depth queue ---------------------------------------------------------------------------------------------------

    def add(self, depth, function):
        """Queues a part at a depth."""
        self.parts.append((depth, len(self.parts), function))

    def flush(self):
        """Draws the queued parts, from the farthest to the nearest."""
        self.parts.sort(key=lambda part: (-part[0], part[1]))
        parts = self.parts
        self.parts = []
        for _, _, function in parts:
            function()

    def ink(self, ppm):
        """Returns the width of the ink line for a number of pixels a meter."""
        return clamp(ppm * 0.016, 0.0, 3.4)

    # -- primitives ----------------------------------------------------------------------------------------------------

    def tube(self, points, radius, color, ink=True, shine=True, least=1.0, bias=0.0, cap=True):
        """Queues a tube along points."""
        cam = self.camera
        flat = [cam.project(p) for p in points]
        depth = sum(p[2] for p in flat) / len(flat)
        ppm = cam.focal / depth
        width = max(least, 2.0 * radius * ppm)
        line = [(p[0], p[1]) for p in flat]
        edge = self.ink(ppm) if ink else 0.0

        def paint():
            draw = self.draw
            if edge >= 0.7:
                self.stroke(draw, line, width + 2.0 * edge, INK, cap)
            self.stroke(draw, line, width, color, cap)
            if shine and width >= 5.0:
                off = width * 0.2
                self.stroke(draw, [(x - off, y - off) for x, y in line], width * 0.3, tone(color, 0.38), cap)
        self.add(depth + bias, paint)

    @staticmethod
    def stroke(draw, line, width, color, cap=True):
        """Draws a line with round ends."""
        w = max(1, int(round(width)))
        draw.line(line, fill=color, width=w, joint="curve")
        if cap and w >= 3:
            r = w / 2.0
            for x, y in (line[0], line[-1]):
                draw.ellipse((x - r, y - r, x + r, y + r), fill=color)

    def ball(self, center, radius, color, ink=True, shine=True, bias=0.0, squash=1.0):
        """Queues a ball."""
        x, y, depth = self.camera.project(center)
        ppm = self.camera.focal / depth
        r = max(0.6, radius * ppm)
        edge = self.ink(ppm) if ink else 0.0

        def paint():
            draw = self.draw
            ry = r * squash
            if edge >= 0.7:
                draw.ellipse((x - r - edge, y - ry - edge, x + r + edge, y + ry + edge), fill=INK)
            draw.ellipse((x - r, y - ry, x + r, y + ry), fill=color)
            if shine and r >= 4.0:
                draw.ellipse((x - r * 0.62, y - ry * 0.66, x + r * 0.08, y - ry * 0.02), fill=tone(color, 0.36))
        self.add(depth + bias, paint)

    def plate(self, points, color, ink=True, bias=0.0, lit=True, alpha=None):
        """Queues a flat polygon, shaded by its direction; with an alpha, it lets the picture show through."""
        cam = self.camera
        flat = [cam.project(p) for p in points]
        depth = sum(p[2] for p in flat) / len(flat)
        ppm = cam.focal / depth
        poly = [(p[0], p[1]) for p in flat]
        edge = self.ink(ppm) if ink else 0.0
        if lit and len(points) >= 3:
            n = unit(cross(sub(points[1], points[0]), sub(points[2], points[0])))
            center = lerp(points[0], points[2], 0.5)
            if dot(n, sub(cam.position, center)) < 0:
                n = mul(n, -1.0)
            color = tone(color, clamp(dot(n, cam.sun), -0.6, 1.0) * 0.5 - 0.14)

        def paint():
            if alpha is None:
                if edge >= 0.7:
                    self.draw.polygon(poly, fill=color, outline=INK, width=max(1, int(round(edge))))
                    self.stroke(self.draw, poly + [poly[0]], edge, INK, False)
                else:
                    self.draw.polygon(poly, fill=color)
            else:
                self.glaze(poly, color + (alpha,), edge)
        self.add(depth + bias, paint)

    def glaze(self, poly, rgba, edge=0.0):
        """Draws a translucent polygon at once."""
        x0 = max(0, int(min(p[0] for p in poly)) - 4)
        y0 = max(0, int(min(p[1] for p in poly)) - 4)
        x1 = min(FULL_W, int(max(p[0] for p in poly)) + 5)
        y1 = min(FULL_H, int(max(p[1] for p in poly)) + 5)
        if x1 <= x0 or y1 <= y0:
            return
        layer = Image.new("RGBA", (x1 - x0, y1 - y0), (0, 0, 0, 0))
        local = [(x - x0, y - y0) for x, y in poly]
        draw = ImageDraw.Draw(layer)
        draw.polygon(local, fill=rgba)
        if edge >= 0.7:
            draw.line(local + [local[0]], fill=INK + (255,), width=max(1, int(round(edge))), joint="curve")
        self.image.paste(layer, (x0, y0), layer)

    def disc(self, center, axis, radius, color, ink=True, bias=0.0, steps=20):
        """Queues a flat disc around an axis."""
        axis = unit(axis)
        side = unit(cross(axis, (0.3, 0.2, 0.93)))
        other = cross(axis, side)
        points = []
        for i in range(steps):
            a = 2.0 * math.pi * i / steps
            points.append(add(center, add(mul(side, math.cos(a) * radius), mul(other, math.sin(a) * radius))))
        self.plate(points, color, ink, bias, lit=False)

    def box(self, frame, low, high, color, ink=True, bias=0.0, top=None):
        """Queues the faces of a box between two local corners."""
        (f0, l0, u0), (f1, l1, u1) = low, high
        c = [frame.at(f, s, u) for u in (u0, u1) for s in (l0, l1) for f in (f0, f1)]
        faces = ((0, 1, 3, 2), (4, 5, 7, 6), (0, 1, 5, 4), (2, 3, 7, 6), (0, 2, 6, 4), (1, 3, 7, 5))
        center = frame.at((f0 + f1) / 2.0, (l0 + l1) / 2.0, (u0 + u1) / 2.0)
        for index, face in enumerate(faces):
            points = [c[i] for i in face]
            middle = lerp(points[0], points[2], 0.5)
            normal = sub(middle, center)
            if dot(normal, sub(self.camera.position, middle)) <= 0:
                continue
            self.plate(points, top if (index == 1 and top) else color, ink, bias)

    # -- shadows and marks on the ground ---------------------------------------------------------------------------------

    def fall(self, point):
        """Returns where the shadow of a point falls on the ground."""
        sun = self.camera.sun
        x, y, z = point
        for _ in range(40):
            above = z - self.height(x, y)
            if above < 0.05:
                break
            step = max(0.05, above * 0.8) / sun[2]
            x -= sun[0] * step
            y -= sun[1] * step
            z -= sun[2] * step
        return (x, y, self.height(x, y) + 0.02)

    def cast(self, points, strength=255):
        """Draws the shadow of a polygon of points above the ground."""
        flat = [self.camera.project(self.fall(p))[:2] for p in points]
        if len(flat) == 2:
            a = self.camera.project(self.fall(points[0]))
            self.shadow_draw.line(flat, fill=strength, width=max(2, int(0.35 * self.camera.focal / a[2])))
        else:
            self.shadow_draw.polygon(flat, fill=strength)

    def cast_blob(self, center, radius, strength=255, steps=10):
        """Draws the shadow of a round thing above the ground."""
        hit = self.fall(center)
        points = []
        for i in range(steps):
            a = 2.0 * math.pi * i / steps
            x = hit[0] + math.cos(a) * radius
            y = hit[1] + math.sin(a) * radius
            points.append(self.camera.project((x, y, self.height(x, y)))[:2])
        self.shadow_draw.polygon(points, fill=strength)

    def mark(self, points, width, color, alpha=255):
        """Records a line painted on the ground: a track, a path."""
        self.marks.append((points, width, color, alpha))

    # -- rendering -----------------------------------------------------------------------------------------------------

    def sky(self):
        """Paints the sky, deeper at the zenith, with the faint horizontal bands of a print."""
        horizon = self.camera.horizon()
        column = Image.new("RGB", (1, FULL_H))
        for y in range(FULL_H):
            t = clamp((horizon - y) / (FULL_H * 0.95))
            if t < 0.38:
                color = mix(SKY_LOW, SKY_MID, smooth(0.0, 0.38, t))
            else:
                color = mix(SKY_MID, SKY_TOP, smooth(0.38, 1.0, t))
            column.putpixel((0, y), color)
        self.image.paste(column.resize((FULL_W, FULL_H), Image.NEAREST))
        rng = random.Random(self.rng.random())
        bands = Image.frombytes("L", (4, FULL_H // 30), bytes(rng.getrandbits(8) for _ in range(4 * (FULL_H // 30))))
        bands = bands.resize((FULL_W, FULL_H), Image.BICUBIC).point(lambda v: int(v * 0.06))
        self.image.paste(Image.new("RGB", (FULL_W, FULL_H), (150, 205, 245)), (0, 0), bands)

    def terrain(self, near=2.0, far=14000.0, columns=760, spread=1.25):
        """Paints the ground as a shaded mesh, from the farthest row to the nearest."""
        cam = self.camera
        cx, cy, cz = cam.position
        yaw = math.atan2(cam.forward[1], cam.forward[0])
        half = math.atan(FULL_W / 2.0 / cam.focal) * spread / max(0.35, math.hypot(cam.forward[0], cam.forward[1]))
        half = min(half, math.pi)
        height = self.height
        project = cam.project
        grid = []
        d = near
        distances = []
        while d < far:
            distances.append(d)
            d *= 1.012 if d < 900.0 else 1.003
        rows = len(distances) - 1
        cosines = [math.cos(yaw + half - 2.0 * half * i / columns) for i in range(columns + 1)]
        sines = [math.sin(yaw + half - 2.0 * half * i / columns) for i in range(columns + 1)]
        fx, fy, fz = cam.forward
        for d in distances:
            row = []
            for i in range(columns + 1):
                x = cx + d * cosines[i]
                y = cy + d * sines[i]
                z = height(x, y)
                front = (x - cx) * fx + (y - cy) * fy + (z - cz) * fz
                if front > 0.3:
                    sx, sy, _ = project((x, y, z))
                    row.append((x, y, z, sx, sy, d))
                else:
                    row.append((x, y, z, None, None, d))
            grid.append(row)
        draw = self.draw
        sun = cam.sun
        color_of = self.ground_color
        for j in range(rows - 1, -1, -1):
            near_row = grid[j]
            far_row = grid[j + 1]
            for i in range(columns):
                a = near_row[i]
                b = near_row[i + 1]
                c = far_row[i + 1]
                e = far_row[i]
                if a[3] is None or b[3] is None or c[3] is None or e[3] is None:
                    continue
                if max(a[3], b[3], c[3], e[3]) < 0 or min(a[3], b[3], c[3], e[3]) > FULL_W:
                    continue
                if min(a[4], b[4], c[4], e[4]) > FULL_H or max(a[4], b[4], c[4], e[4]) < 0:
                    continue
                ux = c[0] - a[0]
                uy = c[1] - a[1]
                uz = c[2] - a[2]
                vx = e[0] - b[0]
                vy = e[1] - b[1]
                vz = e[2] - b[2]
                nx = uy * vz - uz * vy
                ny = uz * vx - ux * vz
                nz = ux * vy - uy * vx
                if nz < 0:
                    nx, ny, nz = -nx, -ny, -nz
                length = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
                light = (nx * sun[0] + ny * sun[1] + nz * sun[2]) / length
                color = color_of(light, nz / length, a[5], (a[0] + c[0]) * 0.5, (a[1] + c[1]) * 0.5,
                                 (a[2] + c[2]) * 0.5)
                draw.polygon((a[3], a[4], b[3], b[4], c[3], c[4], e[3], e[4]), fill=color)
        # A light blur melts the facets of the mesh into a painted surface.
        self.image = self.image.filter(ImageFilter.GaussianBlur(1.7))
        self.draw = ImageDraw.Draw(self.image)

    def ground_color(self, light, flat, distance, x, y, z):
        """Returns the color of a piece of ground: snow, rock, far forest or grass."""
        noise = self.noise
        # Snow: white in the light, blue in the shadow, the shadow sets in early as on a painted map.
        light /= self.camera.sun[2]
        if light > 0.7:
            color = mix(SNOW_SOFT, SNOW_LIGHT, smooth(0.7, 0.86, light))
        elif light > 0.46:
            color = mix(SNOW_SHADE, SNOW_SOFT, smooth(0.46, 0.7, light))
        else:
            color = mix(SNOW_DEEP, SNOW_SHADE, smooth(-0.1, 0.46, light))
        if distance < 900.0:
            groove = noise.at(y * 0.3 + 5.0, x * 0.012) * 0.6 + noise.at(y * 0.05, x * 0.05 + 3.0) * 0.4
            color = mix(color, SNOW_SOFT, smooth(0.45, 0.85, groove) * 0.8 * (1.0 - distance / 900.0))
        steep = 1.0 - flat
        low, high = self.rock_slope
        if steep > low and z > self.rock_from:
            grain = noise.fbm(x * 0.006 + 1.7, y * 0.006 + 4.2, 2)
            cover = smooth(low, high, steep + (grain - 0.5) * 0.14)
            if cover > 0.02:
                vein = noise.fbm(x * 0.021 + z * 0.013 + 9.0, y * 0.021 + z * 0.017, 2)
                if light > 0.62:
                    rock = mix(ROCK_MID, ROCK_LIGHT, smooth(0.62, 1.15, light) * (0.7 + 0.5 * vein))
                else:
                    rock = mix(ROCK_SHADE, ROCK_MID, smooth(0.05, 0.62, light) * (0.75 + 0.4 * vein))
                color = mix(color, rock, cover)
        if self.grass is not None:
            cover = self.grass(x, y, z)
            if cover > 0.01:
                green = mix((98, 124, 60), (150, 168, 84), noise.fbm(x * 0.01, y * 0.01, 3))
                color = mix(color, tone(green, (light - 0.9) * 0.4), cover)
        if self.forest is not None and distance > 900.0:
            density = self.forest(x, y, z)
            if density > 0.02:
                patch = noise.at(x * 0.02, y * 0.02)
                stipple = noise.at(x * 0.09 + 11.0, y * 0.09) * clamp(1.6 - distance / 2500.0)
                tint = mix((10, 36, 56), (58, 118, 84), clamp(smooth(0.3, 1.2, light) * 0.95 + patch * 0.3 + stipple * 0.5 - 0.35))
                if stipple > 0.7:
                    tint = mix(tint, SNOW_SOFT, (stipple - 0.7) * 1.6)
                cover = smooth(0.3, 0.46, density)
                color = mix(color, tint, cover * smooth(900.0, 1700.0, distance) * 0.95)
        if distance > 1500.0:
            color = mix(color, HAZE, (1.0 - math.exp(-(distance - 1500.0) / self.haze)) * 0.5)
        return color

    def finish_ground(self):
        """Paints the marks, then the shadows cast on the ground."""
        cam = self.camera
        for points, width, color, alpha in self.marks:
            flat = [cam.project(p) for p in points]
            depth = sum(p[2] for p in flat) / len(flat)
            w = max(1, int(round(width * cam.focal / depth)))
            line = [(p[0], p[1]) for p in flat]
            if alpha >= 255:
                self.draw.line(line, fill=color, width=w, joint="curve")
            else:
                layer = Image.new("L", (FULL_W, FULL_H), 0)
                ImageDraw.Draw(layer).line(line, fill=alpha, width=w, joint="curve")
                layer = layer.filter(ImageFilter.GaussianBlur(max(1.0, w * 0.25)))
                self.image.paste(Image.new("RGB", (FULL_W, FULL_H), color), (0, 0), layer)
        mask = self.shadow.filter(ImageFilter.GaussianBlur(3.2)).point(lambda v: int(v * 0.86))
        shaded = ImageChops.multiply(self.image, Image.new("RGB", (FULL_W, FULL_H), (118, 162, 228)))
        self.image.paste(shaded, (0, 0), mask)
        self.shadow = None

    def visible(self, point, steps=14):
        """Tells whether the ground hides a point from the camera."""
        cx, cy, cz = self.camera.position
        px, py, pz = point
        for i in range(1, steps):
            t = i / steps
            if cz + (pz - cz) * t < self.height(cx + (px - cx) * t, cy + (py - cy) * t) - 0.3:
                return False
        return True

    def result(self):
        """Returns the picture at its final size."""
        self.flush()
        return self.image.resize((WIDTH, HEIGHT), Image.BOX)


# ----------------------------------------------------------------------------------------------------------------------
# Trees, houses.

def fir(scene, x, y, tall, shadow=True):
    """Plants a fir: tiers of dark boughs, lit on the left, with snow resting on them."""
    cam = scene.camera
    base = scene.ground(x, y)
    bx, by, depth = cam.project(base)
    size = tall * cam.focal / depth
    if size < 2.0 or bx < -size or bx > FULL_W + size or by < -5 or by - size > FULL_H:
        return
    if shadow and size > 9.0:
        side = cam.right
        w = tall * 0.17
        scene.cast([add(base, mul(side, -w)), add(base, mul(side, w)), (x, y, base[2] + tall * 0.9)], 210)
    seed = scene.rng.random()

    def paint():
        draw = scene.draw
        w = size * 0.36
        top = by - size
        if size < 17.0:
            draw.polygon(((bx - w / 2, by), (bx, top), (bx + w / 2, by)), fill=mix(FIR_DARK, FIR_MID, seed * 0.45))
            draw.polygon(((bx - w / 2, by), (bx, top), (bx - w * 0.08, by)), fill=mix(FIR_MID, FIR_LIGHT, seed * 0.5))
            if size > 11.0:
                draw.line(((bx - w * 0.3, by - size * 0.38), (bx - w * 0.02, top + size * 0.12)),
                          fill=SNOW_SOFT, width=max(1, int(size * 0.07)))
            return
        rng = random.Random(seed)
        tiers = int(clamp(size / 26.0, 4, 15))
        trunk = size * 0.07
        draw.rectangle((bx - trunk * 0.4, by - trunk * 1.6, bx + trunk * 0.4, by), fill=(70, 46, 36))
        for k in range(tiers):
            t0 = k / tiers
            t1 = (k + 1.75) / tiers
            y_low = by - trunk - (size - trunk) * t0 * 0.93
            y_top = max(top, by - trunk - (size - trunk) * min(1.0, t1))
            half = w * 0.5 * (1.0 - t0 * 0.84) * (0.92 + rng.random() * 0.16)
            lean = (rng.random() - 0.5) * half * 0.12
            teeth = 5 if size > 60 else 3
            lower = []
            for i in range(teeth * 2 + 1):
                u = i / (teeth * 2.0)
                drop = (0.0 if i % 2 == 0 else -0.14) * (y_low - y_top) + abs(u - 0.5) * (y_low - y_top) * 0.16
                lower.append((bx - half + 2 * half * u, y_low + drop - (y_low - y_top) * 0.08))
            body = [(bx + lean, y_top)] + lower[::-1]
            draw.polygon(body, fill=FIR_DARK)
            middle = len(lower) // 2
            draw.polygon([(bx + lean, y_top)] + lower[middle - 1::-1] + [(bx - half * 0.1, y_low - (y_low - y_top) * 0.3)],
                         fill=FIR_MID)
            draw.polygon(((bx + lean, y_top), lower[0], (bx - half * 0.55, y_low - (y_low - y_top) * 0.3)),
                         fill=FIR_LIGHT)
            # Snow on the lit boughs.
            thick = (y_low - y_top) * 0.2
            sx = bx - half * (0.84 + rng.random() * 0.1)
            sy = y_low - (y_low - y_top) * 0.14
            draw.polygon(((bx + lean - half * 0.05, y_top + thick * 0.5), (sx, sy - thick * 0.2), (sx + half * 0.2, sy - thick * 1.1),
                          (bx + lean + half * 0.1, y_top + thick * 1.6)), fill=SNOW_LIGHT)
            draw.polygon(((bx + lean + half * 0.2, y_top + thick * 1.5), (bx + half * 0.6, y_low - thick * 1.6),
                          (bx + half * 0.38, y_low - thick * 2.2)), fill=mix(SNOW_SHADE, SNOW_SOFT, 0.35))
    scene.add(depth, paint)


def forest(scene, density, count, reach, tall=(9.0, 17.0), near=16.0, keep=None):
    """Plants firs where a density function allows, inside the view."""
    cam = scene.camera
    rng = random.Random(scene.rng.random())
    cx, cy, _ = cam.position
    yaw = math.atan2(cam.forward[1], cam.forward[0])
    half = math.atan(FULL_W / 2.0 / cam.focal) * 1.3 / max(0.35, math.hypot(cam.forward[0], cam.forward[1]))
    for _ in range(count):
        d = near + (reach - near) * rng.random() ** 0.62
        a = yaw + (rng.random() * 2.0 - 1.0) * half
        x = cx + d * math.cos(a)
        y = cy + d * math.sin(a)
        roll = rng.random()
        size = tall[0] + (tall[1] - tall[0]) * rng.random()
        z = scene.height(x, y)
        if roll > density(x, y, z):
            continue
        if keep is not None and not keep(x, y):
            continue
        if not scene.visible((x, y, z + size * 0.7)):
            continue
        fir(scene, x, y, size, shadow=d < 300.0)


def chalet(scene, x, y, turn, size=1.0, wall=WOOD, roof=SNOW_LIGHT, floors=1):
    """Builds a chalet: wooden walls on a pale base, a balcony, a wide overhanging roof loaded with snow."""
    base = scene.ground(x, y)
    a = math.radians(turn)
    frame = Frame(base, (math.cos(a), math.sin(a), 0.0), size=size)
    lx, ly, lz = 4.6, 3.4, 2.7 * floors + 0.4
    ridge = lz + 2.1
    over = 1.0
    cam = scene.camera
    pane = (52, 66, 96)
    scene.box(frame, (-lx, -ly, -0.5), (lx, ly, 1.1), (228, 222, 208), bias=0.2)
    scene.box(frame, (-lx, -ly, 1.1), (lx, ly, lz), wall, bias=0.1)

    def window(points):
        scene.plate(points, (244, 240, 228), bias=-0.2, lit=False)
        middle = lerp(points[0], points[2], 0.5)
        scene.plate([lerp(middle, point, 0.72) for point in points], pane, bias=-0.25, lit=False, ink=False)

    levels = [1.55 + 2.7 * level for level in range(floors)]
    for sign in (-1, 1):
        gable = [frame.at(sign * lx, -ly, lz), frame.at(sign * lx, ly, lz), frame.at(sign * lx, 0.0, ridge)]
        if dot(mul(frame.forward, sign), sub(cam.position, gable[2])) > 0:
            scene.plate(gable, tone(wall, -0.12), bias=0.05)
            f = sign * (lx + 0.05)
            for low in levels:
                for wy in (-1.7, 1.7):
                    window([frame.at(f, wy - 0.6, low), frame.at(f, wy + 0.6, low), frame.at(f, wy + 0.6, low + 1.15),
                            frame.at(f, wy - 0.6, low + 1.15)])
            window([frame.at(f, -0.45, lz + 0.2), frame.at(f, 0.45, lz + 0.2), frame.at(f, 0.45, lz + 1.0),
                    frame.at(f, -0.45, lz + 1.0)])
    for sign in (-1, 1):
        shown = dot(mul(frame.left, sign), sub(cam.position, frame.at(0, sign * ly, 1.5))) > 0
        if shown:
            s = sign * (ly + 0.05)
            for low in levels:
                for wx in (-2.9, -0.95, 0.95, 2.9):
                    window([frame.at(wx - 0.55, s, low), frame.at(wx + 0.55, s, low), frame.at(wx + 0.55, s, low + 1.15),
                            frame.at(wx - 0.55, s, low + 1.15)])
            # The balcony under the upper windows: a floor, posts and a rail of dark wood.
            deck = levels[-1] - 0.35
            out = sign * (ly + 0.95)
            scene.box(frame, (-lx, min(sign * ly, out), deck - 0.12), (lx, max(sign * ly, out), deck), WOOD_DARK,
                      bias=-0.3)
            scene.plate([frame.at(-lx, out, deck), frame.at(lx, out, deck), frame.at(lx, out, deck + 0.75),
                         frame.at(-lx, out, deck + 0.75)], tone(WOOD_DARK, 0.1), bias=-0.45, lit=False)
            scene.plate([frame.at(-lx, out, deck + 0.75), frame.at(lx, out, deck + 0.75), frame.at(lx, out, deck + 0.95),
                         frame.at(-lx, out, deck + 0.95)], SNOW_LIGHT, bias=-0.5, lit=False, ink=False)
        slope = [frame.at(-lx - over, sign * (ly + over + 0.5), lz - 0.55), frame.at(lx + over, sign * (ly + over + 0.5), lz - 0.55),
                 frame.at(lx + over, 0.0, ridge + 0.45), frame.at(-lx - over, 0.0, ridge + 0.45)]
        scene.plate(slope, roof, bias=-0.6 if shown else 0.0, ink=False)
        drop = mul(frame.up, -0.55 * size)
        edge = [slope[0], slope[1], add(slope[1], drop), add(slope[0], drop)]
        scene.plate(edge, mix(SNOW_SHADE, SNOW_SOFT, 0.45), bias=-0.65, ink=False, lit=False)
        under = [add(slope[0], drop), add(slope[1], drop), add(slope[1], mul(frame.up, -0.75 * size)),
                 add(slope[0], mul(frame.up, -0.75 * size))]
        scene.plate(under, WOOD_DARK, bias=-0.62, ink=False, lit=False)
    for sign in (-1, 1):
        if dot(mul(frame.forward, sign), sub(cam.position, frame.at(sign * lx, 0.0, lz))) > 0:
            f = sign * (lx + over)
            for side in (-1, 1):
                rim = [frame.at(f, side * (ly + over + 0.5), lz - 0.55), frame.at(f, 0.0, ridge + 0.45),
                       frame.at(f, 0.0, ridge - 0.1), frame.at(f, side * (ly + over + 0.5), lz - 1.1)]
                scene.plate(rim, mix(SNOW_SHADE, SNOW_SOFT, 0.6), bias=-0.7, ink=False, lit=False)
    chimney = frame.moved(1.6, 1.2, ridge - 0.5)
    scene.box(chimney, (-0.35, -0.35, 0.0), (0.35, 0.35, 1.3), (150, 140, 132), bias=-0.8)
    scene.box(chimney, (-0.42, -0.42, 1.3), (0.42, 0.42, 1.55), SNOW_LIGHT, bias=-0.85, ink=False)
    scene.cast([frame.at(-lx, -ly, 0), frame.at(lx, -ly, 0), frame.at(lx, ly, 0), frame.at(-lx, ly, 0)])
    scene.cast([frame.at(-lx - over, 0, ridge), frame.at(lx + over, 0, ridge), frame.at(lx + over, ly + over, 0),
                frame.at(-lx - over, -ly - over, 0)])


# ----------------------------------------------------------------------------------------------------------------------
# People.

def outfit(rng, era="modern", size=1.0):
    """Returns the clothes of a skier."""
    jacket = rng.choice(JACKETS)
    pants = rng.choice(PANTS)
    if era == "old":
        jacket = rng.choice(((196, 60, 44), (224, 164, 52), (38, 76, 120), (60, 110, 80), (230, 226, 210), (150, 60, 90)))
        pants = rng.choice(((36, 40, 56), (60, 56, 60), (30, 50, 90)))
    hat = rng.choice([c for c in JACKETS if c != jacket])
    return {"jacket": jacket, "pants": pants, "hat": hat, "helmet": era == "modern", "size": size,
            "skis": rng.choice((RED, GOLD, (240, 240, 244), (40, 150, 200), (30, 34, 50), (110, 190, 70))),
            "lens": rng.choice(((240, 150, 40), (40, 44, 62), (70, 160, 220)))}


def head(scene, frame, look, bias=0.0):
    """Draws a head with its helmet and goggles, or its woollen hat; the frame is at the middle of the head."""
    if look["helmet"]:
        scene.ball(frame.at(-0.012, 0.0, 0.012), 0.122, look["hat"], bias=bias)
        scene.ball(frame.at(0.064, 0.0, -0.05), 0.07, SKIN, shine=False, bias=bias - 0.02)
        scene.tube([frame.at(0.1, -0.052, 0.012), frame.at(0.1, 0.052, 0.012)], 0.037, look["lens"], shine=False,
                   bias=bias - 0.05)
    else:
        scene.ball(frame.at(0.0, 0.0, -0.01), 0.1, SKIN, shine=False, bias=bias + 0.01)
        scene.ball(frame.at(-0.03, 0.0, 0.055), 0.108, look["hat"], bias=bias)
        scene.tube([frame.at(0.05, -0.085, 0.03), frame.at(0.085, 0.0, 0.04), frame.at(0.05, 0.085, 0.03)], 0.03,
                   tone(look["hat"], -0.2), shine=False, bias=bias - 0.02)
        scene.ball(frame.at(-0.04, 0.0, 0.18), 0.046, (244, 244, 248), bias=bias)
        scene.tube([frame.at(0.098, -0.04, -0.012), frame.at(0.098, 0.04, -0.012)], 0.018, (30, 30, 40), ink=False,
                   shine=False, bias=bias - 0.05)


def ski(scene, frame, forward, left, up, color, back=0.75, front=0.95, tilt=0.0):
    """Draws a ski under a boot; the tip turns up."""
    half = 0.05
    points = []
    for f, rise in ((-back, 0.0), (front - 0.15, 0.0), (front, 0.07)):
        points.append((forward + f, up - 0.03 + rise + f * tilt))
    one = [frame.at(f, left - half, u) for f, u in points]
    two = [frame.at(f, left + half, u) for f, u in points]
    scene.plate(one + two[::-1], color, lit=False, bias=0.02)
    scene.tube([frame.at(points[0][0], left, points[0][1] - 0.012), frame.at(points[1][0], left, points[1][1] - 0.012),
                frame.at(points[2][0], left, points[2][1] - 0.012)], 0.016, INK, ink=False, shine=False, least=1.6,
               bias=0.03)


def seated(scene, frame, look, rest=None, arms="lap", poles=False, skis=True):
    """Seats a skier; the frame is on the seat under the hips, forward where the skier looks."""
    frame = Frame(frame.origin, frame.forward, frame.up, frame.size * look["size"])
    jacket = look["jacket"]
    pants = look["pants"]
    for side in (-1, 1):
        hip = frame.at(-0.06, side * 0.1, 0.1)
        knee = frame.at(0.4, side * 0.115, 0.14)
        if rest is None:
            foot = (0.5, -0.3)
        else:
            foot = (rest[0] - 0.02, rest[1] + 0.14)
        ankle = frame.at(foot[0], side * 0.115, foot[1])
        scene.tube([hip, knee, ankle], 0.078, pants)
        scene.tube([frame.at(foot[0] - 0.03, side * 0.115, foot[1] - 0.04),
                    frame.at(foot[0] + 0.19, side * 0.115, foot[1] - 0.07)], 0.07, (52, 56, 70))
        if skis:
            ski(scene, frame, foot[0] + 0.05, side * 0.115, foot[1] - 0.13, look["skis"], tilt=0.0 if rest else -0.1)
        if arms == "bar":
            elbow = frame.at(0.1, side * 0.27, 0.36)
            hand = frame.at(0.4, side * 0.2, 0.45)
        else:
            elbow = frame.at(0.0, side * 0.27, 0.3)
            hand = frame.at(0.24, side * 0.17, 0.24)
        scene.tube([frame.at(-0.13, side * 0.2, 0.56), elbow, hand], 0.057, jacket)
        scene.ball(hand, 0.06, (40, 44, 60))
        if poles and side == 1:
            scene.tube([hand, frame.at(0.95, side * 0.08, -0.3)], 0.012, (60, 64, 80), ink=False, shine=False,
                       least=1.5)
    scene.tube([frame.at(-0.09, 0.0, 0.12), frame.at(-0.13, 0.0, 0.5)], 0.165, jacket)
    scene.tube([frame.at(-0.13, -0.19, 0.57), frame.at(-0.13, 0.19, 0.57)], 0.088, jacket)
    head(scene, frame.moved(-0.1, 0.0, 0.83), look)


def standing(scene, frame, look, hands=None, crouch=0.0, poles="side", ski_tilt=0.0, turn=0.0, skis=True,
             stance=0.13):
    """Stands a skier on the ground; the frame is between the feet, forward where the skis point."""
    frame = Frame(frame.origin, frame.forward, frame.up, frame.size * look["size"])
    jacket = look["jacket"]
    pants = look["pants"]
    c = crouch
    hip_f, hip_u = -0.04 - 0.1 * c, 0.9 - 0.22 * c
    chest_f, chest_u = 0.02 + 0.12 * c, 1.38 - 0.3 * c
    for side in (-1, 1):
        ankle = frame.at(0.0, side * stance, 0.12)
        knee = frame.at(0.12 + 0.1 * c, side * (0.135 + (stance - 0.13) * 0.6), 0.5 - 0.05 * c)
        hip = frame.at(hip_f, side * 0.1, hip_u)
        scene.tube([hip, knee, ankle], 0.08, pants)
        scene.tube([frame.at(-0.06, side * stance, 0.07), frame.at(0.17, side * stance, 0.06)], 0.072, (52, 56, 70))
        if skis:
            ski(scene, frame, 0.0, side * stance, 0.0, look["skis"], tilt=ski_tilt)
        shoulder = frame.at(chest_f, side * 0.2, chest_u + 0.04)
        if hands is not None and hands[0 if side < 0 else 1] is not None:
            hand = frame.at(*hands[0 if side < 0 else 1])
            elbow = lerp(shoulder, hand, 0.5)
            elbow = add(elbow, mul(frame.up, -0.1 * frame.size))
            elbow = add(elbow, mul(frame.left, side * 0.07 * frame.size))
            carries = False
        else:
            elbow = frame.at(chest_f + 0.06, side * 0.28, chest_u - 0.22)
            hand = frame.at(chest_f + 0.28, side * 0.25, chest_u - 0.36)
            carries = True
        scene.tube([shoulder, elbow, hand], 0.057, jacket)
        scene.ball(hand, 0.06, (40, 44, 60))
        if poles == "side" and carries:
            scene.tube([hand, frame.at(-0.35, side * 0.3, 0.05)], 0.012, (60, 64, 80), ink=False, shine=False,
                       least=1.5)
        elif poles == "trail" and carries:
            scene.tube([hand, frame.at(-0.75, side * 0.36, 0.45)], 0.012, (60, 64, 80), ink=False, shine=False,
                       least=1.5)
    scene.tube([frame.at(hip_f, 0.0, hip_u + 0.04), frame.at(chest_f, 0.0, chest_u - 0.08)], 0.16, jacket)
    scene.tube([frame.at(chest_f, -0.19, chest_u + 0.05), frame.at(chest_f, 0.19, chest_u + 0.05)], 0.088, jacket)
    head(scene, frame.moved(chest_f + 0.03, 0.0, chest_u + 0.3).turned(turn), look)
    if skis:
        scene.cast_blob(add(frame.origin, mul(frame.up, 0.9 * frame.size)), 0.35 * frame.size, 200)


def downhill(scene, x, y, heading, look, lean=0.0):
    """Puts a skier carving down the run at a place."""
    base = scene.ground(x, y)
    a = math.radians(heading)
    step = 0.5
    ahead = scene.ground(x + math.cos(a) * step, y + math.sin(a) * step)
    forward = unit(sub(ahead, base))
    side = unit(cross((0.0, 0.0, 1.0), forward))
    up = unit(add((0.0, 0.0, 1.0), mul(side, lean)))
    standing(scene, Frame(base, forward, up), look, crouch=0.85, poles="trail")


# ----------------------------------------------------------------------------------------------------------------------
# Ropes and towers.

class Strand:
    """A rope resting on supports, sagging between them."""

    def __init__(self, supports, sag=0.022, heading=1.0):
        self.supports = supports
        self.sag = sag
        self.heading = heading

    def at(self, x):
        """Returns the point of the rope above a place along the line."""
        supports = self.supports
        index = 0
        while index < len(supports) - 2 and x > supports[index + 1][0]:
            index += 1
        a = supports[index]
        b = supports[index + 1]
        u = (x - a[0]) / (b[0] - a[0])
        span = math.hypot(b[0] - a[0], b[2] - a[2])
        return (x, a[1] + (b[1] - a[1]) * u, a[2] + (b[2] - a[2]) * u - 4.0 * self.sag * span * u * (1.0 - u))

    def frame(self, x):
        """Returns the frame of a carrier hanging at a place: forward along the travel, up to the sky."""
        return Frame(self.at(x), (self.heading, 0.0, 0.0))

    def slope(self, x):
        """Returns the direction of the rope at a place."""
        return unit(sub(self.at(x + 0.5), self.at(x - 0.5)))

    def draw(self, scene, start, end, radius=0.022, color=INK, least=2.0):
        """Draws the rope between two places, in short pieces so that the carriers sort with it."""
        x = start
        while x < end:
            distance = dot(sub(self.at(x), scene.camera.position), scene.camera.forward)
            step = clamp(abs(distance) * 0.12, 1.0, 40.0)
            nxt = min(end, x + step)
            if distance < 0.5 or dot(sub(self.at(nxt), scene.camera.position), scene.camera.forward) < 0.5:
                x = nxt
                continue
            scene.tube([self.at(x), self.at((x + nxt) / 2.0), self.at(nxt)], radius, color, ink=False, shine=False,
                       least=least, cap=False)
            x = nxt


def line(scene, places, heights, gauge, y=0.0, sag=0.022):
    """Returns the two strands of a lift along X: the first climbs, the second comes back."""
    up = []
    down = []
    for x, tall in zip(places, heights):
        z = scene.height(x, y) + tall
        up.append((x, y - gauge / 2.0, z))
        down.append((x, y + gauge / 2.0, z))
    return Strand(up, sag, 1.0), Strand(down, sag, -1.0)


def shaft(scene, base, top, low, high, color, bias=0.0):
    """Draws a tapered round column, lit on the left."""
    cam = scene.camera
    bx, by, bd = cam.project(base)
    tx, ty, td = cam.project(top)
    rb = low * cam.focal / bd
    rt = high * cam.focal / td
    dx, dy = tx - bx, ty - by
    length = math.hypot(dx, dy) or 1.0
    nx, ny = -dy / length, dx / length
    if nx > 0:
        nx, ny = -nx, -ny
    edge = scene.ink(cam.focal / ((bd + td) / 2.0))

    def strip(a, b, tint):
        scene.draw.polygon(((bx + nx * rb * a, by + ny * rb * a), (bx + nx * rb * b, by + ny * rb * b),
                            (tx + nx * rt * b, ty + ny * rt * b), (tx + nx * rt * a, ty + ny * rt * a)), fill=tint)

    def paint():
        if edge >= 0.7:
            body = ((bx + nx * rb, by + ny * rb), (bx - nx * rb, by - ny * rb), (tx - nx * rt, ty - ny * rt),
                    (tx + nx * rt, ty + ny * rt))
            scene.draw.polygon(body, fill=INK)
            scene.stroke(scene.draw, list(body) + [body[0]], edge * 2.0, INK, False)
        strip(1.0, -1.0, color)
        strip(0.75, 0.2, tone(color, 0.42))
        strip(-0.35, -1.0, tone(color, -0.3))
    scene.add((bd + td) / 2.0 + bias, paint)
    scene.cast([base, top], 230)


def sheaves(scene, strand, x, count, radius=0.2, color=STEEL_DARK, above=True):
    """Draws the train of wheels that carries the rope at a tower."""
    slope = strand.slope(x)
    point = strand.at(x)
    drop = -(radius + 0.03) if above else (radius + 0.03)
    span = count * radius * 2.3
    a = add(point, add(mul(slope, -span / 2.0), (0.0, 0.0, drop)))
    b = add(point, add(mul(slope, span / 2.0), (0.0, 0.0, drop)))
    scene.tube([a, b], radius * 0.45, color, bias=0.05)
    for i in range(count):
        center = lerp(a, b, (i + 0.5) / count)
        scene.disc(center, (0.0, 1.0, 0.0), radius, (36, 40, 56), bias=-0.02, steps=14)
        scene.disc(center, (0.0, 1.0, 0.0), radius * 0.5, (190, 196, 206), ink=False, bias=-0.04, steps=10)


def tower(scene, strands, x, y=0.0, color=STEEL, wide=0.42, wheels=4, gantry=False, lean=0.0, arm=None, radius=0.2):
    """Raises a round tower with its cross arm and its wheels under the two strands."""
    up, down = strands
    a = up.at(x)
    b = down.at(x)
    top_z = min(a[2], b[2]) - radius * 2.0 - 0.25
    base = scene.ground(x - lean, y)
    top = (x, y, top_z)
    shaft(scene, base, (x, y, top_z + 0.1), wide, wide * 0.62, color)
    frame = Frame(top, (1.0, 0.0, 0.0))
    reach = abs(a[1] - y) + 0.25
    scene.box(frame, (-0.17, -reach, -0.2), (0.17, reach, 0.14), arm or color, bias=-0.05)
    sheaves(scene, up, x, wheels, radius)
    sheaves(scene, down, x, wheels, radius)
    if gantry:
        for side in (-1, 1):
            scene.tube([frame.at(0.0, side * (reach - 0.1), 0.1), frame.at(0.0, side * (reach - 0.1), 1.5),
                        frame.at(0.0, side * (reach - 1.3), 1.5)], 0.06, color, bias=0.02)
        scene.tube([frame.at(0.0, -reach + 1.3, 1.5), frame.at(0.0, reach - 1.3, 1.5)], 0.06, color)
        scene.tube([frame.at(0.0, 0.0, 0.1), frame.at(0.0, 0.0, 1.5)], 0.05, color)
    return top


def lattice(scene, strands, x, y=0.0, color=(70, 84, 92), wheels=2, foot=1.25, head_width=0.36, radius=0.2):
    """Raises an old lattice tower: four legs laced with braces."""
    up, down = strands
    a = up.at(x)
    b = down.at(x)
    top_z = min(a[2], b[2]) - radius * 2.0 - 0.3
    base_z = scene.height(x, y)
    tall = top_z - base_z
    levels = max(3, int(tall / 2.2))
    corners = ((-1, -1), (1, -1), (1, 1), (-1, 1))

    def corner(index, level):
        t = level / levels
        half = foot + (head_width - foot) * t
        cx, cy = corners[index % 4]
        return (x + cx * half, y + cy * half, base_z + tall * t)

    for i in range(4):
        scene.tube([corner(i, 0), corner(i, levels)], 0.06, color, bias=0.02)
        for level in range(levels):
            scene.tube([corner(i, level), corner(i + 1, level + 1)], 0.032, color, shine=False)
            scene.tube([corner(i + 1, level), corner(i, level + 1)], 0.032, color, shine=False)
            scene.tube([corner(i, level + 1), corner(i + 1, level + 1)], 0.032, color, shine=False)
    frame = Frame((x, y, top_z), (1.0, 0.0, 0.0))
    reach = abs(a[1] - y) + 0.25
    for f in (-0.3, 0.3):
        scene.tube([frame.at(f, -reach, 0.0), frame.at(f, reach, 0.0)], 0.05, color)
        scene.tube([frame.at(f, -reach, 0.0), frame.at(f, 0.0, 0.8), frame.at(f, reach, 0.0)], 0.035, color)
    scene.tube([frame.at(-0.3, 0.0, 0.8), frame.at(0.3, 0.0, 0.8)], 0.035, color)
    sheaves(scene, up, x, wheels, radius)
    sheaves(scene, down, x, wheels, radius)
    scene.cast([(x, y, base_z), (x, y, top_z)], 170)
    scene.cast([(x - foot, y, base_z), (x + foot, y, base_z), (x, y, top_z)], 90)


# ----------------------------------------------------------------------------------------------------------------------
# Chairs.

CHAIRS = {
    # seats, width, modern, bar, bubble, frame color, seat color, back color
    "wood": {"seats": 2, "width": 1.08, "modern": False, "bar": False, "bubble": False, "frame": (62, 70, 82)},
    "three": {"seats": 3, "width": 1.6, "modern": False, "bar": False, "bubble": False, "frame": (176, 184, 194)},
    "four": {"seats": 4, "width": 2.1, "modern": False, "bar": True, "bubble": False, "frame": (188, 196, 206)},
    "express4": {"seats": 4, "width": 2.14, "modern": True, "bar": True, "bubble": False, "frame": (206, 212, 220)},
    "express6": {"seats": 6, "width": 3.16, "modern": True, "bar": True, "bubble": True, "frame": (206, 212, 220)},
}
SEAT_DROP = 2.75
BUBBLE = ((-0.44, 0.02), (-0.56, 0.62), (-0.46, 1.12), (-0.12, 1.44), (0.32, 1.42), (0.68, 1.1), (0.88, 0.58),
          (0.9, 0.12), (0.84, -0.08))


def chair(scene, hang, kind, riders, era="modern", bar_down=True, tint=(250, 170, 40)):
    """Hangs a chair on the rope, with its riders (a look or None for each seat, from left to right)."""
    spec = CHAIRS[kind]
    w = spec["width"] / 2.0
    color = spec["frame"]
    seat = hang.moved(0.0, 0.0, -SEAT_DROP)
    modern = spec["modern"]
    tube = 0.03 if not modern else 0.036
    # Grip and stem.
    if modern:
        scene.box(hang, (-0.34, -0.1, -0.16), (0.34, 0.1, 0.1), (84, 94, 112), bias=-0.03)
        for f in (-0.2, 0.2):
            scene.disc(hang.at(f, -0.11, 0.16), hang.left, 0.085, (30, 34, 50), bias=-0.08, steps=12)
        scene.box(hang, (-0.12, -0.12, -0.3), (0.12, 0.12, -0.14), NAVY, bias=-0.02)
        scene.tube([hang.at(0.0, 0.0, -0.25), hang.at(0.0, 0.0, -0.8), hang.at(-0.44, 0.0, -1.4),
                    hang.at(-0.44, 0.0, -SEAT_DROP + 0.98)], 0.055, color)
        scene.tube([seat.at(-0.44, -w * 0.62, 0.98), seat.at(-0.44, w * 0.62, 0.98)], 0.05, color)
        for side in (-1, 1):
            scene.tube([seat.at(-0.44, side * w * 0.62, 0.98), seat.at(-0.4, side * w * 0.62, 0.3)], 0.04, color)
            scene.tube([seat.at(-0.3, side * w, 0.02), seat.at(0.26, side * w, 0.02), seat.at(0.26, side * w, 0.2),
                        seat.at(-0.3, side * w, 0.24)], 0.028, color)
    else:
        scene.box(hang, (-0.14, -0.06, -0.12), (0.14, 0.06, 0.08), (60, 66, 82), bias=-0.03)
        scene.tube([hang.at(0.0, 0.0, -0.1), hang.at(-0.02, 0.0, -0.6), hang.at(-0.2, 0.0, -1.3)], 0.04, color)
        top = SEAT_DROP - 1.3
        scene.tube([seat.at(-0.3, -w, 0.0), seat.at(-0.26, -w, top - 0.22), seat.at(-0.2, -w + 0.2, top),
                    seat.at(-0.2, 0.0, top)], tube, color)
        scene.tube([seat.at(-0.3, w, 0.0), seat.at(-0.26, w, top - 0.22), seat.at(-0.2, w - 0.2, top),
                    seat.at(-0.2, 0.0, top)], tube, color)
        for side in (-1, 1):
            scene.tube([seat.at(-0.3, side * w, 0.0), seat.at(0.27, side * w, 0.0), seat.at(0.27, side * w, 0.2),
                        seat.at(-0.28, side * w, 0.24)], tube, color)
    # Seat and back.
    if kind == "wood":
        for i in range(4):
            f = -0.26 + i * 0.14
            scene.box(seat, (f, -w, -0.045), (f + 0.11, w, 0.0), WOOD, bias=0.02)
        for i in range(3):
            u = 0.14 + i * 0.16
            scene.box(seat, (-0.33, -w, u), (-0.29, w, u + 0.12), WOOD, bias=0.03)
    elif modern:
        count = spec["seats"]
        for i in range(count):
            y0 = -w + 2.0 * w * i / count + 0.02
            y1 = -w + 2.0 * w * (i + 1) / count - 0.02
            scene.box(seat, (-0.26, y0, -0.1), (0.28, y1, 0.0), (36, 60, 110), bias=0.02)
            scene.box(seat, (-0.38, y0, 0.08), (-0.29, y1, 0.66), (36, 60, 110), bias=0.03)
            scene.box(seat, (-0.385, y0 + 0.08, 0.5), (-0.285, y1 - 0.08, 0.6), GOLD, bias=0.028, ink=False)
    else:
        pad = (52, 50, 58) if kind == "three" else (40, 44, 58)
        scene.box(seat, (-0.26, -w, -0.08), (0.28, w, 0.0), pad, bias=0.02)
        scene.box(seat, (-0.35, -w, 0.14), (-0.29, w, 0.52), pad if kind == "four" else (176, 60, 40), bias=0.03)
    # Safety bar and footrests.
    rest = None
    if spec["bar"]:
        pairs = spec["seats"] // 2
        centers = [-w + 2.0 * w * (2 * i + 1) / (2 * pairs) for i in range(pairs)]
        pivot = 1.0 if modern else SEAT_DROP - 1.55
        if bar_down:
            rest = (0.68, -0.44)
            for side in (-1, 1):
                scene.tube([seat.at(-0.3, side * w, pivot), seat.at(0.2, side * w, 0.76), seat.at(0.46, side * w, 0.44)],
                           tube, color)
            scene.tube([seat.at(0.46, -w, 0.44), seat.at(0.46, w, 0.44)], tube, color, bias=-0.02)
            for c in centers:
                scene.tube([seat.at(0.46, c, 0.44), seat.at(0.6, c, -0.05), seat.at(0.68, c, -0.44)], tube * 0.9,
                           color, bias=-0.02)
                scene.tube([seat.at(0.68, c - 0.38, -0.44), seat.at(0.68, c + 0.38, -0.44)], tube * 0.9,
                           (40, 44, 58), bias=-0.02)
        else:
            for side in (-1, 1):
                scene.tube([seat.at(-0.3, side * w, pivot), seat.at(0.0, side * w, pivot + 0.42),
                            seat.at(0.2, side * w, pivot + 0.62)], tube, color)
            scene.tube([seat.at(0.2, -w, pivot + 0.62), seat.at(0.2, w, pivot + 0.62)], tube, color)
            for c in centers:
                scene.tube([seat.at(0.2, c, pivot + 0.62), seat.at(0.7, c, pivot + 0.86), seat.at(1.08, c, pivot + 1.0)],
                           tube * 0.9, color)
                scene.tube([seat.at(1.08, c - 0.38, pivot + 1.0), seat.at(1.08, c + 0.38, pivot + 1.0)], tube * 0.9,
                           (40, 44, 58))
    # Riders.
    count = spec["seats"]
    for i, look in enumerate(riders):
        if look is None:
            continue
        y = w - 2.0 * w * (i + 0.5) / count
        seated(scene, seat.moved(0.02, y, 0.0), look, rest=rest, arms="bar" if (rest and i % 2 == 0) else "lap",
               poles=(i % 3 == 1))
    # Bubble.
    if spec["bubble"]:
        wide = w + 0.12
        profile = BUBBLE if bar_down else [(-0.44, 0.02), (-0.6, 0.6), (-0.62, 1.1), (-0.45, 1.6), (-0.1, 1.95),
                                           (0.35, 2.1), (0.7, 2.05)]
        for side in (-1, 1):
            scene.tube([seat.at(f, side * wide, u) for f, u in profile], 0.024, NAVY, shine=False,
                       bias=-0.03 * side)
            face = [seat.at(f, side * wide, u) for f, u in profile]
            scene.plate(face, tint, ink=False, alpha=44, lit=False, bias=0.0)
        for (f0, u0), (f1, u1) in zip(profile, profile[1:]):
            strip = [seat.at(f0, -wide, u0), seat.at(f0, wide, u0), seat.at(f1, wide, u1), seat.at(f1, -wide, u1)]
            scene.plate(strip, tint, ink=False, alpha=40 if f0 > 0.2 else 96, lit=False, bias=-0.05 if f0 > 0 else 0.05)
        f0, u0 = profile[-1]
        scene.tube([seat.at(f0, -wide, u0), seat.at(f0, wide, u0)], 0.03, NAVY, shine=False, bias=-0.3)
        f0, u0 = profile[4]
        f1, u1 = profile[5]
        scene.plate([seat.at(f0, -wide * 0.8, u0), seat.at(f0, -wide * 0.2, u0), seat.at(f1, -wide * 0.3, u1),
                     seat.at(f1, -wide * 0.86, u1)], WHITE, ink=False, alpha=70, lit=False, bias=-0.4)
    scene.cast([seat.at(-0.3, -w, 0.0), seat.at(0.5, -w, 0.0), seat.at(0.5, w, 0.0), seat.at(-0.3, w, 0.0)], 215)
    scene.cast([seat.at(-0.3, -w, -0.3), seat.at(-0.3, w, -0.3), seat.at(-0.3, w, 0.9), seat.at(-0.3, -w, 0.9)], 215)
    scene.cast([seat.at(-0.3, 0.0, 0.9), hang.at(0.0, 0.0, 0.0)], 200)


# ----------------------------------------------------------------------------------------------------------------------
# Cabins.

def power(value, exponent):
    """Returns a signed power, the brick of a rounded box."""
    return math.copysign(abs(value) ** exponent, value)


def shell(scene, frame, radii, powers, classify, colors, inside=None, fine=1.0, taper=0.0, alpha=118):
    """Queues a rounded shell (an egg, a rounded box) with panes of glass that show what is inside.

    classify gives the material of a point of the shell, from its coordinates between -1 and 1; colors gives the color
    of each material, "glass" being the panes.
    """
    cam = scene.camera
    center = cam.project(frame.origin)
    ppm = cam.focal / center[2]
    size = max(radii) * ppm * frame.size
    nu = int(clamp(size * 0.5 * fine, 20, 84))
    nv = int(clamp(size * 0.3 * fine, 12, 48))
    a, b, c = radii
    e1, e2 = powers

    def paint():
        grid = []
        for j in range(nv + 1):
            v = -math.pi / 2.0 + math.pi * j / nv
            cv = power(math.cos(v), e1)
            sv = power(math.sin(v), e1)
            row = []
            for i in range(nu + 1):
                u = -math.pi + 2.0 * math.pi * i / nu
                wide = cv * (1.0 + taper * sv)
                local = (wide * power(math.cos(u), e2), wide * power(math.sin(u), e2), sv)
                world = frame.at(local[0] * a, local[1] * b, local[2] * c)
                flat = cam.project(world)
                row.append((local, world, (flat[0], flat[1])))
            grid.append(row)
        quads = []
        for j in range(nv):
            for i in range(nu):
                p00 = grid[j][i]
                p10 = grid[j][i + 1]
                p11 = grid[j + 1][i + 1]
                p01 = grid[j + 1][i]
                middle = lerp(p00[1], p11[1], 0.5)
                normal = cross(sub(p11[1], p00[1]), sub(p01[1], p10[1]))
                if dot(normal, sub(middle, frame.origin)) < 0:
                    normal = mul(normal, -1.0)
                normal = unit(normal)
                local = lerp(p00[0], p11[0], 0.5)
                kind = classify(local[0], local[1], local[2])
                front = dot(normal, sub(cam.position, middle)) > 0
                quads.append((kind, front, normal, (p00[2], p10[2], p11[2], p01[2]), i, j))
        xs = [p[2][0] for row in grid for p in row]
        ys = [p[2][1] for row in grid for p in row]
        edge = scene.ink(ppm)
        pad = int(edge) + 4
        x0 = max(0, int(min(xs)) - pad)
        y0 = max(0, int(min(ys)) - pad)
        x1 = min(FULL_W, int(max(xs)) + pad)
        y1 = min(FULL_H, int(max(ys)) + pad)
        if x1 <= x0 or y1 <= y0:
            return

        def moved(poly):
            return [(x - x0, y - y0) for x, y in poly]

        mask = Image.new("L", (x1 - x0, y1 - y0), 0)
        mask_draw = ImageDraw.Draw(mask)
        for quad in quads:
            mask_draw.polygon(moved(quad[3]), fill=255)
        if edge >= 0.7:
            wide = mask.filter(ImageFilter.MaxFilter(2 * int(round(edge)) + 1))
            scene.image.paste(INK, (x0, y0), wide)
        for kind, front, normal, poly, _, _ in quads:
            if not front:
                scene.draw.polygon(poly, fill=(84, 124, 172) if kind == "glass" else tone(colors[kind], -0.5))
        if inside is not None:
            inside()
            scene.flush()
        layer = Image.new("RGBA", (x1 - x0, y1 - y0), (0, 0, 0, 0))
        draw = ImageDraw.Draw(layer)
        glass = Image.new("L", layer.size, 0)
        panes = ImageDraw.Draw(glass)
        kinds = {}
        for kind, front, normal, poly, i, j in quads:
            if not front:
                continue
            kinds[(i, j)] = kind
            light = dot(normal, cam.sun)
            if kind == "glass":
                sky = clamp(0.1 + 0.5 * normal[2] + 0.3 * light)
                color = mix((24, 56, 100), (170, 212, 246), sky) + (int(min(255, alpha * (0.85 + 0.5 * sky))),)
                panes.polygon(moved(poly), fill=255)
            else:
                color = tone(colors[kind], clamp(light, -0.7, 1.0) * 0.46 - 0.1)
                if light > 0.9:
                    color = tone(color, (light - 0.9) * 4.0)
                color = color + (255,)
            draw.polygon(moved(poly), fill=color)
        if edge >= 0.7:
            w = max(1, int(round(edge * 0.8)))
            for kind, front, normal, poly, i, j in quads:
                if not front:
                    continue
                right = kinds.get(((i + 1) % nu, j))
                above = kinds.get((i, j + 1))
                glassy = kind == "glass"
                if right is not None and (right == "glass") != glassy:
                    draw.line(moved((poly[1], poly[2])), fill=INK + (255,), width=w)
                if above is not None and (above == "glass") != glassy:
                    draw.line(moved((poly[3], poly[2])), fill=INK + (255,), width=w)
        scene.image.paste(layer, (x0, y0), layer)
        # The sky reflected in the panes: two smooth diagonal bands.
        wide, tall = layer.size
        bands = Image.new("L", layer.size, 0)
        band_draw = ImageDraw.Draw(bands)
        for start, width, strength in ((0.02, 0.13, 120), (0.22, 0.04, 90), (0.52, 0.09, 70)):
            left = wide * start
            band_draw.polygon(((left, tall), (left + wide * width, tall), (left + wide * width + tall * 0.55, 0),
                               (left + tall * 0.55, 0)), fill=strength)
        bands = ImageChops.multiply(bands.filter(ImageFilter.GaussianBlur(max(1.5, wide * 0.012))), glass)
        scene.image.paste((236, 246, 255), (x0, y0), bands)
    scene.add(center[2], paint)
    scene.cast_blob(frame.origin, max(a, b) * frame.size, 225)


def skis_outside(scene, frame, forward, left, low, high, color, lean=0.0):
    """Stands a pair of skis in an outside rack."""
    for shift in (-0.05, 0.05):
        scene.tube([frame.at(forward + shift, left, low), frame.at(forward + shift, left + lean, high)], 0.022, color,
                   shine=False, bias=-0.06)


def egg(scene, hang, color, rng, people=4):
    """Hangs a small egg-shaped cabin of the seventies: a bright shell, a band of panes, skis in outside racks."""
    drop = 3.0
    body = hang.moved(0.0, 0.0, -drop)
    a, b, c = 0.98, 0.88, 1.16

    def classify(x, y, z):
        if z > 0.8 or z < 0.02:
            return "band" if -0.1 < z < 0.02 else "shell"
        angle = math.degrees(math.atan2(y, x)) % 90.0
        if abs(angle - 45.0) < 6.5:
            return "shell"
        if abs(x) < 0.035 and abs(y) > 0.5:
            return "shell"
        return "glass"

    looks = [outfit(rng, "old") for _ in range(people)]

    def inside():
        spots = ((0.5, 0.3), (0.5, -0.3), (-0.5, 0.3), (-0.5, -0.3))
        for (f, s), look in zip(spots, looks):
            seated(scene, body.moved(f, s, -0.5).turned(180.0 if f > 0 else 0.0), look, skis=False)

    shell(scene, body, (a, b, c), (0.86, 0.9), classify, {"shell": color, "band": (246, 244, 236)}, inside, taper=0.16)
    scene.tube([hang.at(0.0, 0.0, -0.12), hang.at(0.0, 0.0, -0.9), hang.at(0.0, 0.0, -drop + c - 0.04)], 0.05,
               (70, 78, 94), bias=-0.02)
    scene.box(hang, (-0.2, -0.08, -0.14), (0.2, 0.08, 0.1), (70, 78, 94), bias=-0.03)
    scene.ball(body.at(0.0, 0.0, c), 0.16, (70, 78, 94), bias=-0.01, squash=0.6)
    for side in (-1, 1):
        scene.box(body, (-0.62, side * 0.93 - 0.06, -0.62), (0.62, side * 0.93 + 0.06, -0.5), (60, 66, 82), bias=-0.04)
        for f in (-0.48, -0.26, 0.26, 0.48):
            skis_outside(scene, body, f, side * 0.97, -0.6, 0.5, rng.choice((RED, GOLD, (240, 240, 244), (40, 120, 190))),
                         lean=-side * 0.1)


def gondola(scene, hang, rng, people=7, color=NAVY):
    """Hangs a modern cabin for twelve: panes from the floor to the roof, skis in the racks of the doors."""
    drop = 3.3
    body = hang.moved(0.0, 0.0, -drop)
    a, b, c = 1.42, 1.2, 1.28

    def classify(x, y, z):
        if z > 0.86:
            return "roof"
        if z < -0.74:
            return "skirt"
        if z < -0.64:
            return "line"
        if abs(x) > 0.8 and abs(y) > 0.8:
            return "post"
        if abs(y) > 0.9 and abs(x) < 0.03:
            return "post"
        if abs(x) > 0.9 and abs(y) < 0.03:
            return "post"
        return "glass"

    looks = [outfit(rng) for _ in range(people)]

    def inside():
        spots = ((1.0, 0.6), (1.0, 0.0), (1.0, -0.6), (-1.0, 0.6), (-1.0, 0.0), (-1.0, -0.6))
        for (f, s), look in zip(spots, looks):
            seated(scene, body.moved(f, s, -0.55).turned(180.0 if f > 0 else 0.0), look, skis=False)

    shell(scene, body, (a, b, c), (0.34, 0.4), classify,
          {"roof": (214, 220, 228), "skirt": color, "line": GOLD, "post": (226, 230, 236)}, inside, alpha=100)
    scene.box(hang, (-0.36, -0.11, -0.18), (0.36, 0.11, 0.1), (84, 94, 112), bias=-0.03)
    for f in (-0.22, 0.22):
        scene.disc(hang.at(f, -0.12, 0.17), hang.left, 0.085, (30, 34, 50), bias=-0.08, steps=12)
    scene.tube([hang.at(0.0, 0.0, -0.16), hang.at(0.0, 0.0, -1.1), hang.at(0.0, 0.0, -drop + c + 0.2)], 0.065,
               (206, 212, 220), bias=-0.02)
    scene.box(body, (-0.5, -0.3, c - 0.06), (0.5, 0.3, c + 0.22), (120, 130, 148), bias=-0.02)
    for side in (-1, 1):
        for f in (-0.86, -0.62, 0.62, 0.86):
            skis_outside(scene, body, f, side * (b + 0.07), -0.86, 0.9, rng.choice((RED, GOLD, (240, 240, 244), (40, 150, 200),
                                                                                    (110, 190, 70))))
        scene.box(body, (-1.08, side * (b + 0.07) - 0.07, -0.9), (-0.32, side * (b + 0.07) + 0.07, -0.72), (60, 66, 82),
                  bias=-0.05)
        scene.box(body, (0.32, side * (b + 0.07) - 0.07, -0.9), (1.08, side * (b + 0.07) + 0.07, -0.72), (60, 66, 82),
                  bias=-0.05)


def cable_cabin(scene, tracks, haul, x, rng, color=RED, heading=1.0):
    """Hangs a large cabin under its carriage, which rolls on two track ropes and is pulled by a haul rope."""
    one, two = tracks
    p = lerp(one.at(x), two.at(x), 0.5)
    slope = unit(sub(lerp(one.at(x + 1.0), two.at(x + 1.0), 0.5), lerp(one.at(x - 1.0), two.at(x - 1.0), 0.5)))
    carriage = Frame(p, slope, unit(cross(slope, (0.0, 1.0, 0.0))))
    half = abs(one.at(x)[1] - two.at(x)[1]) / 2.0
    dark = (64, 72, 90)
    for side in (-1, 1):
        scene.tube([carriage.at(-2.3, side * half, -0.3), carriage.at(2.3, side * half, -0.3)], 0.11, dark)
        for f in (-2.0, -1.4, -0.8, 0.8, 1.4, 2.0):
            scene.disc(carriage.at(f, side * half, 0.22), (0.0, 1.0, 0.0), 0.22, (36, 40, 56), bias=-0.03, steps=14)
            scene.disc(carriage.at(f, side * (half + 0.02), 0.22), (0.0, 1.0, 0.0), 0.1, STEEL, ink=False, bias=-0.05,
                       steps=10)
    scene.box(carriage, (-0.9, -half, -0.55), (0.9, half, -0.2), dark, bias=0.02)
    drop = 5.6
    hang = Frame(p, (heading, 0.0, 0.0))
    body = hang.moved(0.0, 0.0, -drop)
    a, b, c = 2.9, 1.55, 1.4
    top = hang.at(0.0, 0.0, -0.5)
    for f in (-1.5, 1.5):
        for side in (-1, 1):
            scene.tube([top, body.at(f, side * 0.8, c - 0.05)], 0.075, STEEL, bias=-0.02)
    scene.tube([body.at(-1.5, 0.0, c + 1.6), body.at(1.5, 0.0, c + 1.6)], 0.05, STEEL)

    def classify(x, y, z):
        if z > 0.8:
            return "roof"
        if z < -0.2:
            return "line" if z > -0.36 else "body"
        if abs(x) > 0.86 and abs(y) > 0.8:
            return "post"
        if abs(y) > 0.9:
            return "post" if abs((x * a + 20.0) % 1.16 - 0.58) > 0.51 else "glass"
        if abs(x) > 0.9 and abs(y) < 0.04:
            return "post"
        return "glass"

    looks = [outfit(rng) for _ in range(14)]

    def inside():
        index = 0
        for f in (-2.1, -1.4, -0.7, 0.0, 0.7, 1.4, 2.1):
            for s in (-0.8, 0.8):
                standing(scene, body.moved(f + (0.2 if s > 0 else 0.0), s, -1.3).turned(90.0 if s > 0 else -90.0),
                         looks[index], skis=False, poles="none")
                index += 1

    shell(scene, body, (a, b, c), (0.26, 0.3), classify,
          {"roof": (232, 236, 242), "body": color, "line": GOLD, "post": (236, 238, 242)}, inside, fine=1.4)
    scene.box(body, (-1.2, -0.7, c - 0.05), (1.2, 0.7, c + 0.16), (150, 158, 172), bias=-0.02)


# ----------------------------------------------------------------------------------------------------------------------
# Surface lifts.

def slope_frame(scene, x, y, back=0.12):
    """Returns the frame of a skier pulled up the slope at a place, leaning back a little."""
    base = scene.ground(x, y)
    forward = unit(sub(scene.ground(x + 0.6, y), base))
    return Frame(base, forward, unit(add((0.0, 0.0, 1.0), mul(forward, -back))))


def t_bar(scene, strand, x, looks, y=None):
    """Hangs a T-bar: a spring box on the rope, a cord, and the bar behind the thighs of two skiers side by side."""
    hang = strand.frame(x)
    scene.box(hang, (-0.3, -0.11, -0.52), (0.3, 0.11, -0.06), GOLD, bias=-0.02)
    scene.tube([hang.at(0.0, 0.0, 0.0), hang.at(0.0, 0.0, -0.1)], 0.05, (60, 66, 82))
    box = hang.at(0.0, 0.0, -0.52)
    if looks is None:
        tip = hang.at(-0.25, 0.0, -1.5)
        low = hang.at(-0.45, 0.0, -2.9)
        scene.tube([box, tip], 0.012, INK, ink=False, shine=False, least=1.6)
        scene.tube([tip, low], 0.03, (60, 66, 82))
        scene.tube([add(low, mul(hang.left, -0.5)), add(low, mul(hang.left, 0.5))], 0.035, (60, 66, 82))
        return
    line_y = hang.origin[1] if y is None else y
    back = 2.7
    bar = add(scene.ground(x - back, line_y), (0.0, 0.0, 0.74))
    toward = unit(sub(box, bar))
    tip = add(bar, mul(toward, 1.55))
    scene.tube([box, tip], 0.012, INK, ink=False, shine=False, least=1.6)
    scene.tube([tip, bar], 0.03, (60, 66, 82))
    scene.tube([add(bar, mul(hang.left, -0.56)), add(bar, mul(hang.left, 0.56))], 0.036, (60, 66, 82), bias=0.02)
    for index, look in enumerate(looks):
        if look is None:
            continue
        side = -1 if index == 0 else 1
        frame = slope_frame(scene, x - back + 0.16, line_y + side * 0.3)
        hands = [None, None]
        hands[1 if side < 0 else 0] = (0.26, -side * 0.24, 1.08)
        standing(scene, frame, look, hands=hands, poles="trail")


def platter(scene, strand, x, look, y=None):
    """Hangs a platter: a pole under a spring box that slides on the rope, a round disc between the legs."""
    hang = strand.frame(x)
    scene.box(hang, (-0.16, -0.07, -0.16), (0.16, 0.07, 0.06), (60, 66, 82), bias=-0.02)
    grip = hang.at(0.0, 0.0, -0.14)
    steel = (70, 78, 94)
    if look is None:
        low = hang.at(-0.3, 0.0, -2.9)
        mid = lerp(grip, low, 0.24)
        scene.tube([grip, mid], 0.05, RED)
        scene.tube([mid, low], 0.024, steel, least=1.8)
        scene.disc(low, sub(grip, low), 0.16, RED, bias=-0.02)
        return
    line_y = hang.origin[1] if y is None else y
    back = 2.0
    ground = scene.ground(x - back, line_y)
    seat = add(ground, (0.0, 0.0, 0.62))
    toward = unit(sub(grip, seat))
    mid = add(grip, mul(toward, -0.75))
    scene.tube([grip, mid], 0.05, RED)
    scene.tube([mid, seat], 0.024, steel, least=1.8)
    scene.disc(add(seat, mul(toward, -0.03)), toward, 0.17, RED, bias=0.05)
    frame = slope_frame(scene, x - back + 0.2, line_y, back=0.2)
    standing(scene, frame, look, hands=[(0.36, 0.03, 1.12), None], poles="trail")


# ----------------------------------------------------------------------------------------------------------------------
# Grounds.

def terraced(h, step, wobble, weight):
    """Returns a height cut into cliffs and ledges: steep steps that show the rock, flats that hold the snow."""
    t = h / step + wobble
    whole = math.floor(t)
    return h + ((whole + smooth(0.2, 0.52, t - whole)) - t) * step * weight


def mountain(seed, slope=0.3, rise=340.0, rough=26.0, peaks=1300.0, away=1500.0, corridor=22.0, floor=0.25):
    """Returns the height function of a mountain side climbing along X, with far ranges around it."""
    noise = Noise(seed)

    def height(x, y):
        base = rise * math.tanh(x * slope / rise)
        r = math.hypot(x, y)
        far = smooth(away, away * 3.0, r)
        calm = 0.3 + 0.7 * smooth(corridor, corridor * 6.0, abs(y))
        rolls = (noise.fbm(x / 240.0, y / 240.0, 3) - 0.5) * rough * 2.0 * calm
        h = base + rolls
        if r < 700.0:
            h += (noise.fbm(x / 28.0 + 7.0, y / 28.0, 2) - 0.5) * rough * 0.1 * calm * (1.0 - smooth(250.0, 700.0, r))
        if far > 0.0:
            crest = peaks * (floor + noise.ridged(x / 2600.0 + 5.3, y / 2600.0 + 2.1))
            crest = terraced(crest, 150.0, noise.fbm(x / 900.0, y / 900.0, 3) * 5.0, 0.22)
            h += far * crest
        return h
    return height


def riders(rng, count, fill=1.0, era="modern"):
    """Returns the looks of the riders of a carrier, some seats left empty."""
    return [outfit(rng, era) if rng.random() < fill else None for _ in range(count)]


# ----------------------------------------------------------------------------------------------------------------------
# The pictures.

def seen(scene, point, margin=900.0):
    """Tells whether a point is in front of the camera and inside the picture, with a margin."""
    d = sub(point, scene.camera.position)
    if dot(d, scene.camera.forward) < 1.0:
        return False
    x, y, _ = scene.camera.project(point)
    return -margin < x < FULL_W + margin and -margin < y < FULL_H + margin * 2.0


def woods(scene, top, band=70.0, scale=260.0, low=0.2, high=0.42):
    """Returns the density of a forest that thins out at an altitude, in patches."""
    noise = scene.noise

    def density(x, y, z):
        edge = (noise.at(x / 150.0, y / 45.0) - 0.5) * band * 2.2 + (noise.at(x / 30.0, y / 30.0) - 0.5) * band * 0.5
        return smooth(top, top - band, z + edge) * (0.25 + 0.75 * smooth(low, high, noise.fbm(x / scale + 3.0,
                                                                                               y / scale + 8.0, 3)))
    return density


def hero_point(height, places, tall, gauge, m, phase, drop):
    """Returns the middle of the carrier the picture is about, under the climbing rope."""
    supports = [(x, -m * gauge / 2.0, height(x, 0.0) + tall) for x in places]
    point = Strand(supports).at(phase)
    return (point[0], point[1], point[2] - drop)


def chair_scene(name, seed, kind, eye, aim, fov=44.0, mirror=False, slope=0.3, peaks=1400.0, away=1500.0,
                places=(-250.0, -170.0, -100.0, -34.0, 42.0), tall=10.0, pylon="tube", color=STEEL, spacing=15.0,
                era="modern", gauge=4.6, tree_line=40.0, trees=2600, rough=26.0, rock=(0.26, 0.46), extras=None,
                tint=(250, 170, 40), fill=0.8, wheels=4, floor=0.25, phase=0.5):
    """Draws a chairlift seen from the front of a chair that climbs toward the viewer."""
    height = mountain(seed, slope=slope, peaks=peaks, away=away, rough=rough, floor=floor)
    m = -1.0 if mirror else 1.0
    hero = hero_point(height, places, tall, gauge, m, phase, 1.7)
    cam = Camera(add(hero, (eye[0], m * eye[1], eye[2])), add(hero, (aim[0], m * aim[1], aim[2])), fov)
    scene = Scene(name, cam, height, seed)
    scene.rock_slope = rock
    scene.forest = woods(scene, tree_line)
    scene.sky()
    scene.terrain()
    heights = [tall] * len(places)
    up, down = line(scene, places, heights, gauge)
    if mirror:
        up, down = Strand(down.supports, down.sag, 1.0), Strand(up.supports, up.sag, -1.0)
    strands = (up, down)
    for x in places[1:-1]:
        if not seen(scene, scene.ground(x, 0.0), 900.0):
            continue
        if pylon == "lattice":
            lattice(scene, strands, x, color=color, wheels=wheels)
        else:
            tower(scene, strands, x, color=color, wheels=wheels, gantry=pylon == "tall",
                  wide=0.5 if pylon == "tall" else 0.4)
    up.draw(scene, places[0], places[-1])
    down.draw(scene, places[0], places[-1])
    rng = scene.rng
    count = CHAIRS[kind]["seats"]
    x = phase
    first = True
    while x > places[0] + 10.0:
        if seen(scene, up.at(x)):
            chair(scene, up.frame(x), kind, riders(rng, count, 1.0 if first else fill, era), era, tint=tint)
        if seen(scene, down.at(x - spacing * 0.45)):
            chair(scene, down.frame(x - spacing * 0.45), kind, [None] * count, era, bar_down=False, tint=tint)
        first = False
        x -= spacing
    forest(scene, scene.forest, trees // 3, 260.0, keep=lambda x, y: abs(y) > 13.0)
    forest(scene, scene.forest, 3600, 4600.0, near=1500.0, tall=(12.0, 19.0))
    forest(scene, scene.forest, trees, 2300.0, near=200.0, keep=lambda x, y: abs(y) > 13.0)
    if extras is not None:
        extras(scene)
    scene.finish_ground()
    return scene.result()


def run_skiers(scene, spots, era="modern"):
    """Puts skiers carving down the run."""
    for x, y, heading, lean in spots:
        downhill(scene, x, y, heading, outfit(scene.rng, era), lean)


def picture_chair_2(name, seed):
    """An old two-seat chair of wooden slats under a lattice tower, in an aisle of the fir forest."""
    return chair_scene(name, seed, "wood", (6.8, -6.8, -0.4), (-0.4, 0.0, -0.2), fov=42.0, mirror=True, slope=0.34,
                       peaks=1300.0, away=1900.0, places=(-240.0, -150.0, -78.0, -10.0, 54.0), tall=8.6, pylon="lattice",
                       spacing=13.0, era="old", gauge=3.4, tree_line=140.0, trees=5200, wheels=2, fill=0.9)


def picture_chair_3(name, seed):
    """A fixed three-seat chair of the eighties above the tree line, green towers in an open bowl."""
    def extras(scene):
        run_skiers(scene, ((-30.0, -22.0, 200.0, -0.3), (-52.0, -30.0, 150.0, 0.3), (-85.0, -16.0, 190.0, -0.2)), "old")
    return chair_scene(name, seed, "three", (8.0, -7.5, 0.4), (-1.2, 0.0, 0.0), fov=44.0, slope=0.26, peaks=1000.0,
                       away=2300.0, places=(-260.0, -176.0, -106.0, -40.0, 36.0), tall=9.5, color=(52, 110, 84),
                       spacing=14.0, era="old", gauge=4.2, tree_line=-90.0, trees=1500, rock=(0.2, 0.4), extras=extras,
                       rough=34.0)


def picture_chair_4(name, seed):
    """A fixed four-seat chair with its safety bar and footrests, above a wide run."""
    def extras(scene):
        run_skiers(scene, ((-26.0, -20.0, 205.0, -0.3), (-60.0, -34.0, 160.0, 0.3)))
    return chair_scene(name, seed, "four", (7.5, -8.0, 1.1), (-1.2, 0.0, -0.1), mirror=True, peaks=1200.0, away=2300.0, trees=1500,
                       extras=extras)


def picture_express_4(name, seed):
    """A detachable four-seat chair, sleek and padded, under a tall tower with its lifting frame."""
    return chair_scene(name, seed, "express4", (7.2, -6.8, 0.7), (-1.6, 0.0, 0.15), fov=50.0, slope=0.3, peaks=1100.0,
                       away=2200.0, places=(-280.0, -190.0, -100.0, -13.0, 72.0), tall=15.0, pylon="tall", spacing=24.0,
                       gauge=5.4, tree_line=-20.0, trees=1800, wheels=6, phase=1.0)


def picture_express_6(name, seed):
    """A detachable six-seat chair under its tinted bubble, wide and modern."""
    def extras(scene):
        run_skiers(scene, ((-34.0, -24.0, 200.0, -0.3), (-70.0, -30.0, 160.0, 0.3)))
    return chair_scene(name, seed, "express6", (10.0, -7.0, 0.4), (-0.5, 0.0, 0.3), fov=46.0, mirror=True, slope=0.28,
                       peaks=1600.0, away=1700.0, places=(-290.0, -200.0, -116.0, -30.0, 58.0), tall=13.0, pylon="tall",
                       spacing=28.0, gauge=6.2, tree_line=-40.0, trees=1600, wheels=6, extras=extras, fill=0.85)


def picture_cabins(name, seed, hang, eye, aim, fov, mirror, slope, peaks, away, places, tall, spacing, gauge,
                   tree_line, trees, wheels, pylon, extras=None, color=STEEL, phase=0.0, floor=0.25):
    """Draws a line of cabins seen from the front of a cabin that climbs toward the viewer."""
    height = mountain(seed, slope=slope, peaks=peaks, away=away, floor=floor)
    m = -1.0 if mirror else 1.0
    hero = hero_point(height, places, tall, gauge, m, phase, 2.4)
    cam = Camera(add(hero, (eye[0], m * eye[1], eye[2])), add(hero, (aim[0], m * aim[1], aim[2])), fov)
    scene = Scene(name, cam, height, seed)
    scene.forest = woods(scene, tree_line)
    scene.sky()
    scene.terrain()
    up, down = line(scene, places, [tall] * len(places), gauge)
    if mirror:
        up, down = Strand(down.supports, down.sag, 1.0), Strand(up.supports, up.sag, -1.0)
    for x in places[1:-1]:
        if seen(scene, scene.ground(x, 0.0), 900.0):
            tower(scene, (up, down), x, color=color, wheels=wheels, gantry=pylon == "tall", wide=0.55)
    up.draw(scene, places[0], places[-1], radius=0.026)
    down.draw(scene, places[0], places[-1], radius=0.026)
    x = phase
    index = 0
    while x > places[0] + 10.0:
        if seen(scene, up.at(x)):
            hang(scene, up.frame(x), index)
        if seen(scene, down.at(x - spacing * 0.5)):
            hang(scene, down.frame(x - spacing * 0.5), index + 3)
        index += 1
        x -= spacing
    forest(scene, scene.forest, trees // 3, 260.0, near=60.0, keep=lambda x, y: abs(y) > 12.0)
    forest(scene, scene.forest, 3600, 4600.0, near=1500.0, tall=(12.0, 19.0))
    forest(scene, scene.forest, trees, 2300.0, near=200.0, keep=lambda x, y: abs(y) > 12.0)
    if extras is not None:
        extras(scene)
    scene.finish_ground()
    return scene.result()


def picture_egg(name, seed):
    """Small egg-shaped cabins of the seventies, bright shells in a string above the forest."""
    shells = ((214, 52, 44), (244, 186, 44), (236, 120, 40), (40, 110, 180))

    def hang(scene, frame, index):
        egg(scene, frame, shells[index % len(shells)], scene.rng)
    return picture_cabins(name, seed, hang, (8.4, -8.0, 0.5), (2.0, 0.0, 0.3), 44.0, False, 0.3, 1400.0, 1700.0,
                          (-270.0, -180.0, -100.0, -30.0, 46.0), 12.0, 17.0, 4.4, 120.0, 4200, 4, "tube",
                          color=(84, 100, 110))


def picture_gondola(name, seed):
    """A modern cabin for twelve, glazed from the floor to the roof, above the valley and its village."""
    def hang(scene, frame, index):
        gondola(scene, frame, scene.rng)

    def extras(scene):
        rng = random.Random(seed)
        for _ in range(26):
            x = -560.0 - rng.random() * 260.0
            y = -260.0 + rng.random() * 420.0
            if seen(scene, scene.ground(x, y), 0.0):
                chalet(scene, x, y, rng.random() * 180.0, 1.0 + rng.random() * 0.5, floors=rng.choice((1, 1, 2)))
    return picture_cabins(name, seed, hang, (9.0, -9.6, -0.8), (0.6, 0.0, 0.5), 46.0, True, 0.34, 1500.0, 2000.0,
                          (-330.0, -230.0, -130.0, -36.0, 60.0), 16.0, 38.0, 6.0, 20.0, 3200, 8, "tall", extras=extras)


def ground_strand(scene, start, end, y, above, step=3.0):
    """Returns a rope that follows the ground at a height."""
    supports = []
    x = start
    while x <= end + 0.01:
        supports.append((x, y, scene.height(x, y) + above))
        x += step
    return Strand(supports, 0.0)


def picture_rope_tow(name, seed):
    """A rope tow on the nursery slope beside the village: beginners hold the moving rope at hand height."""
    height = mountain(seed, slope=0.1, rise=80.0, rough=7.0, peaks=1250.0, away=2100.0, corridor=30.0)
    h0 = height(0.0, 0.0)
    cam = Camera((-3.2, -10.5, h0 + 2.7), (0.4, 0.0, h0 + 2.7), 50.0)
    scene = Scene(name, cam, height, seed)
    noise = scene.noise
    tall_woods = woods(scene, 90.0, band=80.0)
    scene.forest = lambda x, y, z: smooth(120.0, 190.0, y + (noise.at(x / 60.0, y / 60.0) - 0.5) * 60.0) * tall_woods(x, y, z)
    scene.sky()
    scene.terrain()
    rng = scene.rng
    pull = ground_strand(scene, -2.2, 44.0, 0.0, 0.98)
    back = ground_strand(scene, -2.2, 44.0, 1.5, 1.12)
    pull.draw(scene, -2.2, 44.0, radius=0.02, color=(214, 160, 60), least=2.4)
    back.draw(scene, -2.2, 44.0, radius=0.02, color=(214, 160, 60), least=2.4)
    for x in (4.0, 13.0, 22.0, 31.0, 40.0):
        base = scene.ground(x, 1.5)
        scene.tube([base, add(base, (0.0, 0.0, 1.12))], 0.045, (84, 100, 110))
        scene.disc(add(base, (0.0, -0.08, 1.12)), (0.0, 1.0, 0.0), 0.11, (36, 40, 56), bias=-0.05)
        scene.disc(add(base, (0.0, -0.1, 1.12)), (0.0, 1.0, 0.0), 0.045, GOLD, ink=False, bias=-0.08)
        scene.cast([base, add(base, (0.0, 0.0, 1.1))], 200)
    # The drive: a hut, a motor box and the small wheel the rope turns around.
    hut = Frame(scene.ground(-8.6, 2.2), (1.0, 0.0, 0.0))
    scene.box(hut, (-1.5, -1.3, 0.0), (1.2, 1.3, 2.1), WOOD)
    scene.plate([hut.at(-1.9, -1.7, 2.1), hut.at(1.6, -1.7, 2.1), hut.at(1.6, 1.7, 2.7), hut.at(-1.9, 1.7, 2.7)],
                SNOW_LIGHT, bias=-0.5)
    scene.plate([hut.at(-1.9, -1.7, 1.85), hut.at(1.6, -1.7, 1.85), hut.at(1.6, -1.7, 2.1), hut.at(-1.9, -1.7, 2.1)],
                mix(SNOW_SHADE, SNOW_SOFT, 0.5), bias=-0.6, lit=False)
    scene.plate([hut.at(-0.9, -1.32, 0.9), hut.at(0.1, -1.32, 0.9), hut.at(0.1, -1.32, 1.6), hut.at(-0.9, -1.32, 1.6)],
                (58, 70, 96), bias=-0.3, lit=False)
    scene.cast([hut.at(-1.5, -1.3, 0.0), hut.at(1.2, -1.3, 0.0), hut.at(1.6, 1.7, 2.6), hut.at(-1.9, 1.7, 2.6)])
    wheel = add(scene.ground(-2.2, 0.75), (0.0, 0.0, 1.1))
    scene.tube([scene.ground(-2.2, 0.75), wheel], 0.09, (84, 100, 110))
    scene.box(Frame(add(wheel, (-1.0, 0.0, -0.25)), (1.0, 0.0, 0.0)), (-0.6, -0.3, 0.0), (0.9, 0.3, 0.5), RED)
    scene.disc(add(wheel, (0.0, 0.0, 0.02)), (0.0, 0.0, 1.0), 0.76, (36, 40, 56), bias=-0.05)
    scene.disc(add(wheel, (0.0, 0.0, 0.05)), (0.0, 0.0, 1.0), 0.6, GOLD, bias=-0.1)
    scene.disc(add(wheel, (0.0, 0.0, 0.08)), (0.0, 0.0, 1.0), 0.16, (36, 40, 56), bias=-0.15)
    # The beginners, one behind the other, both hands on the rope.
    sizes = (0.72, 0.8, 1.0, 0.7, 0.78, 0.95, 0.74)
    for index, x in enumerate((0.6, 3.3, 6.2, 9.2, 12.4, 16.0, 20.5)):
        look = outfit(rng, "modern", sizes[index])
        k = sizes[index]
        frame = slope_frame(scene, x, -0.3 * k, back=0.1)
        reach = 0.98 / k
        standing(scene, frame, look, hands=[(0.12, 0.3, reach - 0.02), (0.36, 0.3, reach)], poles="none")
    scene.mark([scene.ground(x, -0.42) for x in range(-12, 44, 3)], 0.14, (176, 206, 240), 200)
    scene.mark([scene.ground(x, -0.16) for x in range(-12, 44, 3)], 0.14, (176, 206, 240), 200)
    # The village behind.
    houses = random.Random(seed)
    for row in range(3):
        for column in range(6):
            x = -34.0 + column * 17.0 + houses.random() * 6.0 + row * 5.0
            y = 52.0 + row * 21.0 + houses.random() * 5.0
            chalet(scene, x, y, houses.choice((0.0, 90.0, 20.0, 100.0)) + houses.random() * 14.0,
                   0.9 + houses.random() * 0.4, wall=houses.choice((WOOD, WOOD_DARK, (170, 112, 62))),
                   floors=houses.choice((2, 2, 1)))
    forest(scene, lambda x, y, z: 0.3 * smooth(30.0, 44.0, y) * smooth(0.5, 0.7, noise.at(x / 9.0, y / 9.0)),
           700, 140.0, tall=(7.0, 12.0))
    forest(scene, scene.forest, 2600, 900.0, near=60.0)
    look = outfit(rng, "modern")
    look["jacket"] = RED
    standing(scene, Frame(scene.ground(9.0, -3.6), (-0.5, 1.0, 0.0)), look)
    scene.finish_ground()
    return scene.result()


CARPET_HALF = 1.3
CARPET_TALL = 2.4
CARPET_BELT = 0.52


def carpet_arch(steps=12):
    """Returns the section of the gallery of a moving carpet, from the near foot to the far foot: (left, up)."""
    section = []
    for i in range(steps + 1):
        a = math.pi * i / steps
        section.append((-CARPET_HALF * math.copysign(abs(math.cos(a)) ** 0.8, math.cos(a)),
                        CARPET_TALL * math.sin(a) ** 0.72))
    return section


def ground_patch(scene, points, color):
    """Paints a polygon lying on the ground, under the shadows and under every part."""
    scene.draw.polygon([scene.camera.project(p)[:2] for p in points], fill=color)


def carpet_belt(scene, start, end, tunnel):
    """Paints the moving carpet on the snow: the floor of the gallery, the ribbed rubber belt and its edges."""
    step = 0.25
    count = int(round((end - start) / step))
    lift = 0.03

    def strip(x0, x1, y0, y1, color):
        ground_patch(scene, [add(scene.ground(x0, y0), (0, 0, lift)), add(scene.ground(x1, y0), (0, 0, lift)),
                             add(scene.ground(x1, y1), (0, 0, lift)), add(scene.ground(x0, y1), (0, 0, lift))], color)

    edge = CARPET_BELT + 0.1
    for layer in range(5):
        for i in range(count - 1, -1, -1):
            x0 = start + i * step
            x1 = x0 + step
            if layer == 0 and x0 >= tunnel - 0.01:
                # The floor inside the gallery: boards swept clear of snow on both sides of the belt.
                strip(x0, x1, -CARPET_HALF + 0.06, CARPET_HALF - 0.06, (176, 196, 222) if i % 4 else (150, 174, 206))
            elif layer == 1:
                strip(x0, x1, -edge - 0.04, edge + 0.04, INK)
            elif layer == 2:
                strip(x0, x1, -edge, edge, GOLD)
            elif layer == 3:
                strip(x0, x1, -CARPET_BELT, CARPET_BELT, (40, 44, 58))
            elif layer == 4:
                strip(x0 + step * 0.55, x1, -CARPET_BELT, CARPET_BELT, (72, 80, 100))


def carpet_gallery(scene, start, end, bay=1.6):
    """Builds the gallery of a moving carpet: thin metal hoops and clear curved panels, lighter where the sky shines."""
    section = carpet_arch()
    steps = len(section) - 1
    count = int(round((end - start) / bay))
    metal = (92, 106, 124)
    glass = (150, 196, 236)

    def ring(x):
        base = scene.ground(x, 0.0)
        return [(x, left, base[2] + up) for left, up in section]

    rings = [ring(start + i * bay) for i in range(count + 1)]
    middle = steps // 2
    for i, hoop in enumerate(rings):
        portal = i in (0, count)
        radius = 0.06 if portal else 0.035
        color = NAVY if portal else metal
        scene.tube(hoop[:middle + 1], radius, color, bias=-1.2, least=3.0)
        scene.tube(hoop[middle:], radius, color, bias=1.2, least=3.0)
    for i in range(count):
        one = rings[i]
        two = rings[i + 1]
        scene.cast([one[0], two[0], two[middle], one[middle]], 84)
        scene.cast([one[middle], two[middle], two[steps], one[steps]], 84)
        for k in range(steps):
            near = k < middle + 1
            panel = [one[k], two[k], two[k + 1], one[k + 1]]
            # The panels of the crown mirror the sky, the walls stay clear.
            crown = smooth(0.25, 0.5, k / steps) * (1.0 - smooth(0.6, 0.85, k / steps))
            alpha = int(44 + 56 * crown) if near else 30
            tint = mix(glass, WHITE, 0.75 * crown)
            scene.plate(panel, tint, ink=False, lit=False, alpha=alpha, bias=-1.4 if near else 1.4)
            if k == middle - 2:
                # The long gleam of the sky along the shoulder of the gallery.
                band = [lerp(one[k], one[k + 1], 0.25), lerp(two[k], two[k + 1], 0.25), lerp(two[k], two[k + 1], 0.8),
                        lerp(one[k], one[k + 1], 0.8)]
                scene.plate(band, WHITE, ink=False, lit=False, alpha=105, bias=-1.5)
            if near and k in (1, 2):
                # A slanting gleam across the wall.
                t0, t1 = 0.18 + 0.1 * (k - 1), 0.4 + 0.1 * (k - 1)
                gleam = [lerp(one[k], two[k], t0), lerp(one[k], two[k], t1), lerp(one[k + 1], two[k + 1], t1 + 0.1),
                         lerp(one[k + 1], two[k + 1], t0 + 0.1)]
                scene.plate(gleam, WHITE, ink=False, lit=False, alpha=120, bias=-1.5)
    for k, radius in ((0, 0.05), (steps, 0.05), (middle, 0.025)):
        rail = [hoop[k] for hoop in rings]
        scene.tube(rail, radius, metal, bias=-1.3 if k <= middle else 1.3, least=2.4, shine=False)


def boarding(scene, frame, look, goofy=False):
    """Stands a snowboarder across the board; the frame is under the middle of the board, forward where it slides."""
    frame = Frame(frame.origin, frame.forward, frame.up, frame.size * look["size"])
    half = 0.15
    edge = []
    for sign in (1, -1):
        for f, s in ((0.52, half), (0.7, half * 0.8), (0.78, 0.0), (0.7, -half * 0.8), (0.52, -half)):
            edge.append(frame.at(sign * f, sign * s, 0.035))
    scene.plate(edge, look["skis"], lit=False, bias=0.02)
    scene.tube([frame.at(-0.5, 0.0, 0.02), frame.at(0.5, 0.0, 0.02)], 0.016, INK, ink=False, shine=False, least=1.6,
               bias=0.03)
    body = Frame(frame.at(0.0, 0.0, 0.03), frame.forward, frame.up, frame.size).turned(90.0 if goofy else -90.0)
    plain = dict(look)
    plain["size"] = 1.0
    standing(scene, body, plain, poles="none", skis=False, turn=-62.0 if goofy else 62.0, stance=0.24)
    scene.cast_blob(add(frame.origin, mul(frame.up, 0.9 * frame.size)), 0.38 * frame.size, 200)


def picture_carpet(name, seed):
    """A moving carpet on the nursery slope: beginners stand on the belt inside a gallery of clear panels."""
    height = mountain(seed, slope=0.11, rise=90.0, rough=6.0, peaks=620.0, away=2300.0, corridor=30.0)
    h0 = height(0.0, 0.0)
    cam = Camera((-12.2, -12.6, h0 + 4.6), (3.6, 1.1, h0 + 2.25), 50.0)
    scene = Scene(name, cam, height, seed)
    noise = scene.noise
    scene.forest = woods(scene, 120.0, band=70.0)
    scene.sky()
    scene.terrain()
    rng = scene.rng
    start, tunnel, end = -2.7, 0.0, 28.8
    carpet_belt(scene, start, end + 1.2, tunnel)
    carpet_gallery(scene, tunnel, end)
    # The start: the steel plate the skis slide over, and the drive box beside it.
    lift = (0.0, 0.0, 0.04)
    plate = [add(scene.ground(x, y), lift) for x, y in ((-3.9, -0.8), (start, -0.8), (start, 0.8), (-3.9, 0.8))]
    ground_patch(scene, [add(p, mul(sub(p, lerp(plate[0], plate[2], 0.5)), 0.05)) for p in plate], INK)
    ground_patch(scene, plate, STEEL)
    for x in (-3.6, -3.3, -3.0):
        groove = ((0.0, -0.7), (0.08, -0.7), (0.08, 0.7), (0.0, 0.7))
        ground_patch(scene, [add(scene.ground(x + dx, y), lift) for dx, y in groove], STEEL_DARK)
    drive = Frame(scene.ground(-2.0, 1.55), (1.0, 0.0, 0.0))
    scene.box(drive, (-0.75, -0.4, 0.0), (0.75, 0.4, 0.8), RED, top=tone(RED, 0.25))
    scene.box(drive, (-0.8, -0.45, 0.8), (0.8, 0.45, 0.9), SNOW_LIGHT, ink=False, bias=-0.1)
    scene.cast([drive.at(-0.75, -0.4, 0.0), drive.at(0.75, -0.4, 0.0), drive.at(0.75, 0.4, 0.85),
                drive.at(-0.75, 0.4, 0.85)])
    # The beginners on the belt, standing still: skiers facing up the slope, snowboarders across their board.
    places = ((-1.3, 0.78, "ski"), (4.0, 1.0, "board"), (7.2, 0.8, "goofy"), (10.4, 1.0, "ski"), (14.4, 0.74, "ski"),
              (19.0, 0.96, "ski"), (24.6, 0.76, "ski"))
    for x, size, kind in places:
        look = outfit(rng, "modern", size)
        look["skis"] = rng.choice((RED, (240, 240, 244), (40, 150, 200), (110, 190, 70), (236, 120, 40)))
        frame = slope_frame(scene, x, 0.0, back=0.0)
        frame = Frame(add(frame.origin, (0.0, 0.0, 0.04)), frame.forward, frame.up)
        if kind == "ski":
            standing(scene, frame, look, poles="none")
        else:
            boarding(scene, frame, look, goofy=kind == "goofy")
    # The next one waits in front of the plate.
    standing(scene, slope_frame(scene, -5.0, -0.1, back=0.0), outfit(rng, "modern", 0.98), poles="none")
    # The nursery slope beside the carpet, with its green markers.
    for x, y, heading in ((6.6, -4.9, 200.0), (19.0, 7.5, 170.0)):
        downhill(scene, x, y, heading, outfit(rng, "modern", 0.8))
    for x in (4.0, 16.0, 28.0, 40.0):
        base = scene.ground(x, 12.0)
        scene.tube([base, add(base, (0.0, 0.0, 1.7))], 0.035, (60, 64, 80), least=2.0)
        scene.ball(add(base, (0.0, 0.0, 1.75)), 0.2, (52, 168, 84))
        scene.cast([base, add(base, (0.0, 0.0, 1.7))], 200)
    chalet(scene, 62.0, 44.0, 14.0, 1.2, floors=2)
    chalet(scene, 96.0, 6.0, 96.0, 1.1, wall=WOOD_DARK, floors=1)
    forest(scene, lambda x, y, z: 0.5 * smooth(50.0, 70.0, math.hypot(x, y)) * smooth(0.5, 0.66,
                                                                                       noise.at(x / 20.0, y / 20.0)),
           900, 260.0, tall=(7.0, 13.0), near=40.0)
    forest(scene, scene.forest, 2600, 1400.0, near=200.0)
    scene.finish_ground()
    return scene.result()


def surface_scene(name, seed, slope, peaks, away, places, tall, gauge, eye, aim, fov, tree_line, trees, rock, hero_x,
                  rough=26.0, rise=340.0):
    """Prepares the scene of a surface lift: the ground, the towers and the two strands."""
    height = mountain(seed, slope=slope, peaks=peaks, away=away, rough=rough, corridor=16.0, rise=rise)
    hero = (hero_x, -gauge / 2.0, height(hero_x, -gauge / 2.0) + 1.0)
    cam = Camera(add(hero, eye), add(hero, aim), fov)
    scene = Scene(name, cam, height, seed)
    scene.rock_slope = rock
    scene.forest = woods(scene, tree_line)
    scene.sky()
    scene.terrain()
    strands = line(scene, places, [tall] * len(places), gauge, sag=0.012)
    for x in places[1:-1]:
        if seen(scene, scene.ground(x, 0.0)):
            tower(scene, strands, x, color=(84, 100, 110), wide=0.2, wheels=2, radius=0.16)
    strands[0].draw(scene, places[0], places[-1], radius=0.018)
    strands[1].draw(scene, places[0], places[-1], radius=0.018)
    for lane in (-0.14, 0.14):
        scene.mark([scene.ground(x, -gauge / 2.0 + lane) for x in range(int(places[0]), int(places[-1]), 4)], 0.16,
                   (170, 202, 240), 210)
    forest(scene, scene.forest, trees // 3, 260.0, keep=lambda x, y: abs(y) > 24.0)
    forest(scene, scene.forest, 3600, 4600.0, near=1500.0, tall=(12.0, 19.0))
    forest(scene, scene.forest, trees, 2300.0, near=200.0, keep=lambda x, y: abs(y) > 24.0)
    return scene, strands


def picture_platter(name, seed):
    """A detachable platter lift: each skier alone on the track, a disc between the legs under a sprung pole."""
    places = (-110.0, -62.0, -15.0, 30.0, 76.0)
    scene, (up, down) = surface_scene(name, seed, 0.24, 1250.0, 1900.0, places, 3.9, 2.4, (8.0, -7.6, 1.6),
                                      (-0.2, 0.6, 1.0), 46.0, -30.0, 2600, (0.34, 0.54), 1.2)
    rng = scene.rng
    for index in range(9):
        x = 3.5 - index * 9.5
        if seen(scene, up.at(x)):
            look = outfit(rng)
            platter(scene, up, x, look, y=-1.2)
    for index in range(12):
        x = 9.0 - index * 6.5
        if seen(scene, down.at(x)):
            platter(scene, down, x, None)
    run_skiers(scene, ((-12.0, -14.0, 200.0, -0.3), (-40.0, -22.0, 160.0, 0.3)))
    scene.finish_ground()
    return scene.result()


def picture_t_bar(name, seed):
    """A T-bar toward a high pass: two skiers side by side lean on the same bar."""
    places = (-90.0, -40.0, 13.0, 62.0, 112.0, 164.0, 220.0)
    scene, (up, down) = surface_scene(name, seed, 0.13, 1250.0, 2400.0, places, 6.4, 3.0, (-8.0, -5.2, 1.5),
                                      (4.0, 1.5, 0.95), 46.0, -120.0, 900, (0.2, 0.4), 1.6, rough=30.0, rise=13.0)
    noise = scene.noise
    forest(scene, lambda x, y, z: 0.55 * smooth(20.0, 34.0, abs(y)) * smooth(0.52, 0.66, noise.at(x / 38.0, y / 38.0)),
           1500, 420.0, tall=(8.0, 14.0), near=12.0)
    rng = scene.rng
    for index in range(-1, 12):
        x = 4.5 + index * 11.0
        if seen(scene, up.at(x)):
            pair = [outfit(rng), outfit(rng)]
            if index > 3 and index % 3 == 1:
                pair[1] = None
            t_bar(scene, up, x, pair, y=-1.5)
    for index in range(-1, 14):
        x = 1.0 + index * 11.0
        if seen(scene, down.at(x)):
            t_bar(scene, down, x, None)
    scene.finish_ground()
    return scene.result()


def picture_cable_car(name, seed):
    """An aerial tramway: two large cabins pass each other on their track ropes above a deep valley of rock."""
    noise = Noise(seed)

    def height(x, y):
        wall = -430.0 * smooth(-60.0, 420.0, x) + 1130.0 * smooth(520.0, 1900.0, x)
        crags = noise.ridged(x / 1100.0 + 2.0, y / 1100.0 + 7.0) * 330.0 * (0.25 + smooth(350.0, 1100.0, abs(x - 300.0)))
        side = 800.0 * smooth(1500.0, 5000.0, abs(y)) * (0.25 + noise.ridged(x / 2400.0 + 1.0, y / 2400.0))
        h = wall + crags + side + (noise.fbm(x / 160.0, y / 160.0, 3) - 0.5) * 60.0
        face = smooth(480.0, 760.0, x)
        if face > 0.0:
            # The rock face: buttresses and gullies that run down it, then cliffs and ledges.
            bend = noise.at(x / 500.0 + 4.0, y / 500.0) * 3.0
            pillar = noise.at(y / 170.0 + bend, x / 1300.0 + 2.0)
            gully = 1.0 - abs(2.0 * noise.at(y / 66.0 + bend * 1.7, x / 700.0 + 9.0) - 1.0)
            h += face * ((pillar - 0.5) * 160.0 - gully * gully * gully * 38.0)
            h = terraced(h, 125.0, noise.fbm(x / 300.0 + 1.0, y / 300.0 + 6.0, 3) * 6.0, 0.75 * face)
        return h

    low = (0.0, height(0.0, 0.0) + 9.0)
    high = (1500.0, height(1500.0, 0.0) + 14.0)
    tracks = []
    for y in (-5.6, -4.6, 4.6, 5.6):
        tracks.append(Strand([(low[0], y, low[1]), (high[0], y, high[1])], 0.036))
    hauls = [Strand([(low[0], y, low[1] - 0.5), (high[0], y, high[1] - 0.5)], 0.037) for y in (-5.1, 5.1)]
    hero = lerp(tracks[0].at(600.0), tracks[1].at(600.0), 0.5)
    hero = (hero[0], hero[1], hero[2] - 4.4)
    cam = Camera(add(hero, (2.0, -25.0, 2.5)), add(hero, (5.0, 5.0, 0.6)), 52.0)
    scene = Scene(name, cam, height, seed)
    scene.rock_slope = (0.4, 0.56)
    scene.forest = lambda x, y, z: smooth(-250.0, -330.0, z + (noise.at(x / 140.0, y / 140.0) - 0.5) * 90.0)
    scene.sky()
    scene.terrain(far=12000.0)
    for strand in tracks:
        strand.draw(scene, low[0], high[0], radius=0.035, least=2.4)
    for strand in hauls:
        strand.draw(scene, low[0], high[0], radius=0.02, least=1.5)
    cable_cabin(scene, (tracks[0], tracks[1]), hauls[0], 600.0, scene.rng, RED, 1.0)
    cable_cabin(scene, (tracks[2], tracks[3]), hauls[1], 613.0, scene.rng, RED, -1.0)
    station = Frame((high[0] + 8.0, 0.0, height(high[0] + 8.0, 0.0)), (1.0, 0.0, 0.0))
    scene.box(station, (-9.0, -11.0, -6.0), (9.0, 11.0, 15.0), (150, 156, 168))
    scene.box(station, (-10.0, -12.0, 15.0), (10.0, 12.0, 17.0), SNOW_LIGHT, ink=False)
    forest(scene, scene.forest, 3000, 1500.0, near=150.0)
    scene.finish_ground()
    return scene.result()


# The charge of a blasting line, and the snow it blows.
CHARGE = (238, 92, 38)
CARRIER = (52, 60, 78)


def blast_carrier(scene, strand, x, drop):
    """Hangs the small carrier of a blasting line on its rope, a charge at the end of its cord; returns the charge."""
    frame = strand.frame(x)
    slope = strand.slope(x)
    rolling = Frame(frame.origin, slope, unit(cross(slope, (0.0, 1.0, 0.0))))
    for f in (-0.34, 0.34):
        scene.disc(rolling.at(f, 0.0, 0.17), (0.0, 1.0, 0.0), 0.17, (36, 40, 56), bias=-0.03, steps=14)
        scene.disc(rolling.at(f, -0.02, 0.17), (0.0, 1.0, 0.0), 0.07, STEEL, ink=False, bias=-0.05, steps=10)
        scene.tube([rolling.at(f, 0.0, 0.17), rolling.at(f * 0.6, 0.0, -0.3)], 0.045, CARRIER, bias=-0.01)
    body = Frame(rolling.at(0.0, 0.0, -0.3), (1.0, 0.0, 0.0))
    scene.box(body, (-0.5, -0.2, -0.62), (0.5, 0.2, 0.0), CARRIER, bias=-0.02)
    scene.box(body, (-0.5, -0.21, -0.34), (0.5, 0.21, -0.2), GOLD, bias=-0.04)
    scene.tube([body.at(0.42, 0.0, 0.0), body.at(0.42, 0.0, 0.55)], 0.018, INK, ink=False, shine=False, least=2.0)
    reel = body.at(0.0, 0.0, -0.62)
    charge = (reel[0], reel[1], reel[2] - drop)
    scene.tube([reel, lerp(reel, charge, 0.5), charge], 0.012, INK, ink=False, shine=False, least=2.0, cap=False)
    scene.tube([add(charge, (0.0, 0.0, 0.5)), add(charge, (0.0, 0.0, 0.22))], 0.05, INK, ink=False, shine=False)
    scene.ball(charge, 0.27, CHARGE, bias=-0.02)
    scene.cast_blob(charge, 0.4, 200)
    scene.cast_blob(add(reel, (0.0, 0.0, 0.3)), 0.6, 170)
    return charge


def fall_line(scene, x, y, length, step=2.0):
    """Returns the points of the ground down the steepest slope from a place."""
    points = [scene.ground(x, y)]
    travelled = 0.0
    while travelled < length:
        gx = scene.height(x + 0.5, y) - scene.height(x - 0.5, y)
        gy = scene.height(x, y + 0.5) - scene.height(x, y - 0.5)
        size = math.hypot(gx, gy) or 1.0
        x -= gx / size * step
        y -= gy / size * step
        travelled += step
        points.append(scene.ground(x, y))
    return points


def snow_cloud(scene, center, size, rng, lobes=16):
    """Raises a billowing cloud of blown snow: round lobes, white toward the light and blue underneath."""
    cam = scene.camera
    for index in range(lobes):
        t = index / (lobes - 1.0)
        spread = size * (0.25 + 0.75 * rng.random())
        offset = add(mul(cam.right, (rng.random() - 0.5) * 1.9 * size),
                     (0.0, 0.0, (rng.random() ** 1.4) * 1.25 * size))
        point = add(center, offset)
        radius = spread * (0.42 + 0.3 * rng.random()) * (1.0 - 0.35 * offset[2] / (1.25 * size))
        shade = add(point, add(mul(cam.right, radius * 0.22), (0.0, 0.0, -radius * 0.24)))
        scene.ball(shade, radius, mix(SNOW_SHADE, SNOW_SOFT, 0.35 + 0.4 * t), ink=False, shine=False, bias=0.4 - t)
        scene.ball(point, radius * 0.96, mix(SNOW_SOFT, SNOW_LIGHT, 0.55 + 0.45 * rng.random()), ink=False,
                   shine=False, bias=0.2 - t)
    for _ in range(26):
        angle = rng.random() * math.pi
        reach = size * (1.1 + 1.1 * rng.random())
        point = add(center, add(mul(cam.right, math.cos(angle) * reach), (0.0, 0.0, math.sin(angle) * reach * 1.1)))
        scene.ball(point, size * (0.03 + 0.05 * rng.random()), SNOW_LIGHT, ink=False, shine=False, bias=-1.0)


def snow_slide(scene, x, y, wide, length, rng):
    """Marks a small slide which starts under a place: its crown, the swept streaks, the lumps that run ahead."""
    crown = []
    for index in range(13):
        t = index / 12.0
        bow = 1.0 - (2.0 * t - 1.0) ** 2
        crown.append((x + (t - 0.5) * wide, y - bow * wide * 0.16 + (rng.random() - 0.5) * 0.5))
    for cx, cy in crown[1:-1]:
        reach = length * (0.55 + 0.45 * rng.random()) * (1.0 - 0.5 * abs(cx - x) / (wide / 2.0))
        path = fall_line(scene, cx, cy, reach)
        scene.mark(path, 1.3 + 1.6 * rng.random(), mix(SNOW_SHADE, SNOW_SOFT, 0.1 + 0.5 * rng.random()), 205)
        if rng.random() < 0.8:
            scene.mark(path[len(path) // 3:], 0.5, SNOW_LIGHT, 200)
        for _ in range(5):
            lump = path[-1 - rng.randrange(max(1, len(path) // 2))]
            lump = scene.ground(lump[0] + (rng.random() - 0.5) * 3.0, lump[1] + (rng.random() - 0.5) * 3.0)
            size = 0.14 + 0.3 * rng.random() ** 2
            scene.ball(add(lump, (0.0, 0.0, size * 0.6)), size, SNOW_LIGHT, ink=False, shine=False)
            scene.cast_blob(add(lump, (0.0, 0.0, size * 1.6)), size * 1.3, 170)
    scene.mark([scene.ground(cx, cy) for cx, cy in crown], 0.38, SNOW_DEEP, 235)
    scene.mark([scene.ground(cx, cy + 0.45) for cx, cy in crown], 0.5, SNOW_SHADE, 200)


def picture_blast(name, seed):
    """An avalanche blasting line: a light rope on slim lattice pylons above a steep face, its carrier lowers a charge
    on a cord, and further along a charge has just blown its snow and started a small slide."""
    noise = Noise(seed)

    def height(x, y):
        y = -y
        # A steep face which falls toward +Y under a rounded ridge, a deep valley below, far ranges beyond it.
        face = 0.74 * y if y < 0.0 else 0.74 * 40.0 * math.tanh(y / 40.0) * 0.35
        face = -520.0 * math.tanh(-face / 520.0) if face < 0.0 else face
        h = face + 0.1 * x + (noise.fbm(x / 170.0, y / 170.0, 3) - 0.5) * 34.0 * smooth(6.0, 60.0, abs(y + 10.0))
        h += (noise.fbm(x / 30.0 + 7.0, y / 30.0, 2) - 0.5) * 2.4
        far = smooth(900.0, 3200.0, math.hypot(x, y + 700.0))
        if far > 0.0:
            crest = 560.0 * (0.1 + noise.ridged(x / 2600.0 + 5.3, y / 2600.0 + 2.1))
            h += far * terraced(crest, 150.0, noise.fbm(x / 900.0, y / 900.0, 3) * 5.0, 0.22)
        return h

    line_y = 10.0
    hero = (0.0, line_y, height(0.0, line_y) + 6.0)
    cam = Camera(add(hero, (-27.0, -11.5, 3.6)), add(hero, (8.0, 3.5, -0.5)), 48.0)
    scene = Scene(name, cam, height, seed)
    scene.rock_slope = (0.46, 0.6)
    scene.forest = lambda x, y, z: smooth(-330.0, -420.0, z + (noise.at(x / 140.0, y / 140.0) - 0.5) * 90.0)
    scene.sky()
    scene.terrain()
    places = (-76.0, -30.0, 24.0, 70.0, 118.0, 172.0)
    strands = line(scene, places, [8.0] * len(places), 0.9, y=line_y, sag=0.014)
    for x in places[1:-1]:
        if seen(scene, scene.ground(x, line_y)):
            lattice(scene, strands, x, y=line_y, color=(84, 96, 108), foot=0.62, head_width=0.2, radius=0.14)
    for strand in strands:
        strand.draw(scene, places[0], places[-1], radius=0.014, least=2.0)
    rng = scene.rng
    rope = strands[0].at(-7.0)
    blast_carrier(scene, strands[0], -7.0, rope[2] - height(-7.0, rope[1]) - 3.6)
    burst = scene.ground(16.0, line_y + 3.0)
    snow_slide(scene, burst[0], burst[1] + 2.5, 10.0, 24.0, rng)
    snow_cloud(scene, add(burst, (0.0, 0.0, 0.5)), 2.6, rng)
    blast_carrier(scene, strands[1], 58.0, 1.2)
    forest(scene, scene.forest, 2600, 1900.0, near=250.0)
    scene.finish_ground()
    return scene.result()


PICTURES = (
    ("rope-tow", picture_rope_tow, 101),
    ("carpet", picture_carpet, 131),
    ("platter", picture_platter, 151),
    ("t-bar", picture_t_bar, 171),
    ("chair-2", picture_chair_2, 202),
    ("chair-3", picture_chair_3, 303),
    ("chair-4", picture_chair_4, 404),
    ("express-4", picture_express_4, 504),
    ("express-6", picture_express_6, 606),
    ("egg", picture_egg, 707),
    ("gondola", picture_gondola, 812),
    ("cable-car", picture_cable_car, 911),
    ("blast", picture_blast, 1013),
)

# The comment of the provenance record of a picture which is not one of a lift type.
COMMENTS = {
    "blast": "Picture of the avalanche blasting line shown while the player draws one, a light rope on slim lattice "
             "pylons above a steep face, its carrier lowering a charge on a cord, blown snow and a small slide",
}


def render(job):
    """Draws one picture and returns its name and its bytes."""
    name, function, seed = job
    image = function(name, seed)
    return name, image.tobytes()


def provenance(names):
    """Writes the provenance record of the folder."""
    files = {}
    for name in names:
        files[name + ".png"] = {
            "author": "Byron 3D Games Studio",
            "source": "generated",
            "license": "GPL-3.0-or-later",
            "tools": ["Claude", "Pillow 13.0.0"],
            "comment": COMMENTS.get(name, "Picture of the lift type " + name + " shown while the player draws a lift")
                       + ", drawn by " + SCRIPT,
        }
    record = {"format": "game.provenance", "version": 1, "files": files}
    with open(os.path.join(FOLDER, "provenance.json"), "w", encoding="utf-8", newline="\n") as output:
        json.dump(record, output, indent=2, ensure_ascii=False)
        output.write("\n")


def sheet(path, images):
    """Writes a contact sheet of the pictures."""
    columns = 3
    rows = (len(images) + columns - 1) // columns
    board = Image.new("RGB", (columns * (WIDTH + 8) + 8, rows * (HEIGHT + 8) + 8), (24, 30, 46))
    for index, image in enumerate(images):
        board.paste(image, (8 + (index % columns) * (WIDTH + 8), 8 + (index // columns) * (HEIGHT + 8)))
    board.save(path, "PNG")


def main():
    """Writes every picture and the provenance record."""
    arguments = sys.argv[1:]
    only = None
    board = None
    jobs = min(4, os.cpu_count() or 1)
    while arguments:
        option = arguments.pop(0)
        if option == "--only":
            only = arguments.pop(0).split(",")
        elif option == "--sheet":
            board = arguments.pop(0)
        elif option == "--jobs":
            jobs = int(arguments.pop(0))
        else:
            print(__doc__)
            return 2
    os.makedirs(FOLDER, exist_ok=True)
    todo = [job for job in PICTURES if only is None or job[0] in only]
    if jobs > 1 and len(todo) > 1:
        with multiprocessing.Pool(jobs) as pool:
            done = pool.map(render, todo, 1)
    else:
        done = [render(job) for job in todo]
    images = []
    for name, data in done:
        image = Image.frombytes("RGB", (WIDTH, HEIGHT), data)
        # The last bit of each channel is dropped: nothing shows, and the file is a sixth smaller.
        image = image.point(lambda value: min(254, value + 1) & 254)
        image.save(os.path.join(FOLDER, name + ".png"), "PNG", optimize=True)
        images.append(image)
    if only is None:
        provenance([job[0] for job in PICTURES])
    if board:
        sheet(board, images)
    return 0


if __name__ == "__main__":
    sys.exit(main())
