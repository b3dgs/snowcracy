#!/usr/bin/env python3
"""Generates the pictures of the visitors of the resort: one for each kind of group, and the skiers, snowboarders and
cross-country skiers of the piste map.

Usage (from the repository root, Python 3 with Pillow 13.0.0):
    python3 -I scripts/generate-visitor-pictures.py [--only name[,name]] [--sheet contact-sheet.png] [--jobs n]
                                                    [--out folder]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/visitors/ one opaque picture of 640 by 360 pixels for
each kind of group (family, couple, friends, alone, everyone) and alone-board.png, the visitor alone who rides a
snowboard, shown above the data of the visitors, the sheet skiers.png of the small skiers and snowboarders who move on
the piste map, the sheet nordic.png of the small cross-country skiers who move on its trails, and the provenance.json
of the folder. --out writes them into another folder, --sheet also writes a contact sheet of the pictures, outside the
resources. A portrait weighs 150000 bytes at most, a sheet 200000.

The pictures belong to the series of the lift pictures and are drawn with the same tools: this script loads
generate-lift-pictures.py, which stands beside it, as a library, and uses its general parts only (the colors, the
camera, the scene with its ground mesh, sky and shadows, the firs, the chalets, the mountain, the chairs of a lift).
It adds what a portrait needs: people large enough to be looked at. A skier is a skeleton in three dimensions, in
meters, placed by a pose (hips, feet, hands, pole tips, head), whose knees and elbows are found from the lengths of
the limbs. Its parts are rounded solids of the picture (limbs that taper, a jacket and its yoke, boots, a helmet with
goggles and their strap, a face with its smile), inked, shaded on the lower right and sorted by depth inside the
figure, on skis that follow the snow and cast their shadow on it, or on a snowboard, with its bindings in the portrait
of the rider alone.

skiers.png is a sheet with a transparent background of cells of 64 by 64 pixels, 8 columns by 9 rows. A column is a
pose. The skiers: 0 skiing down to the left, 1 skiing down to the right, 2 standing seen from the front, 3 sitting as
on a chairlift, facing right. The snowboarders, who never hold a pole: 4 riding down to the left, 5 riding down to the
right, sideways on the board, the feet apart, the knees bent and the arms out, 6 standing seen from the front, both
feet on the board lying across, 7 sitting as on a chairlift, facing right, the board hanging under the boots. A row is
an outfit, the rows 6 and 7 being children and the row 8 the instructor of the ski and snowboard school, an adult in
a uniform no visitor wears: a turquoise jacket with a broad bright yellow band across the chest and around the arms,
a yellow helmet and dark trousers. The board has the color of the skis of its row, and is shorter and much wider than
a ski. The figure is centered in its cell, its lowest point 4 pixels above the bottom of the cell, a
standing adult 56 pixels tall, a thin navy line around the whole silhouette. The shapes are bold and flat, to still
read as a skier or as a snowboarder in a cell shrunk to 10 pixels.

nordic.png is a sheet of the same cells, 4 columns by 8 rows, of cross-country skiers in the diagonal stride, on the
flat. A column is a picture of the stride: 0 going right, the near leg gliding ahead and the far arm ahead, 1 going
right, the far leg and the near arm ahead, 2 and 3 the same two going left. Shown in turn, the two pictures of a way
make the stride. A row is an outfit, the same as the row of skiers.png: the rows 0 to 5 are adults, the rows 6 and 7
children, and the instructor has none. The clothes are slim, under a bobble hat in place of the helmet,
the skis long and thin, the poles long: the one of the arm ahead is planted, the other trails behind. The scale, the
light and the line are those of skiers.png, and so is the place of the figure, 4 pixels above the bottom of the cell
and centered, the two pictures of a way as one figure, so that the feet do not move from one to the other.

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

from PIL import Image, ImageDraw, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "visitors")
SCRIPT = "scripts/generate-visitor-pictures.py"
LIBRARY = "generate-lift-pictures.py"
# The heaviest portrait allowed, in bytes, and the heaviest sheet, which keeps every color of its small figures.
LIMIT = 150000
SHEET_LIMIT = 200000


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
add, sub, mul, dot, cross, unit, lerp = L.add, L.sub, L.mul, L.dot, L.cross, L.unit, L.lerp
clamp, smooth, mix, tone = L.clamp, L.smooth, L.mix, L.tone

UP = (0.0, 0.0, 1.0)
# The number of columns of the ground mesh.
COLUMNS = 520
# Skins, hair, and the dark parts of the gear.
SKINS = ((244, 198, 164), (232, 178, 140), (206, 150, 112), (164, 110, 78), (250, 212, 184))
HAIRS = ((92, 58, 36), (232, 186, 92), (40, 34, 36), (176, 84, 40))
BOOT = (48, 54, 74)
GLOVE = (38, 44, 64)
POLE = (64, 72, 92)
MOUTH = (150, 52, 56)
# Colors of the clothes.
TEAL = (22, 150, 158)
ORANGE = (240, 120, 36)
PINK = (226, 60, 132)
LIME = (140, 198, 50)
SKY = (56, 150, 226)
VIOLET = (126, 76, 176)
CREAM = (244, 242, 236)
COAL = (44, 50, 70)

# The lengths of the limbs of an adult, in meters.
THIGH = 0.45
SHIN = 0.43
ARM = 0.3
FOREARM = 0.28
TORSO = 0.52


# ----------------------------------------------------------------------------------------------------------------------
# Small mathematics.

def rotate(vector, axis, degrees):
    """Returns a vector turned around an axis of length one."""
    a = math.radians(degrees)
    c = math.cos(a)
    s = math.sin(a)
    return add(add(mul(vector, c), mul(cross(axis, vector), s)), mul(axis, dot(axis, vector) * (1.0 - c)))


def along(origin, *steps):
    """Returns a point moved from an origin by (direction, distance) steps."""
    point = origin
    for direction, distance in steps:
        point = add(point, mul(direction, distance))
    return point


def joint(start, end, first, second, bend):
    """Returns the knee or the elbow between two ends of a limb, pushed toward a direction."""
    reach = sub(end, start)
    distance = math.sqrt(dot(reach, reach))
    if distance < 1e-6:
        return start
    line = mul(reach, 1.0 / distance)
    distance = min(distance, (first + second) * 0.999)
    foot = (first * first - second * second + distance * distance) / (2.0 * distance)
    rise = math.sqrt(max(0.0, first * first - foot * foot))
    side = unit(sub(bend, mul(line, dot(bend, line))))
    return along(start, (line, foot), (side, rise))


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


RING = tuple((math.cos(2.0 * math.pi * i / 20), math.sin(2.0 * math.pi * i / 20)) for i in range(20))


def lay(draw, circles, color, wrap, grow=0.0):
    """Fills circles of the picture and what joins them: their convex outline, or a chain from one to the next."""
    if wrap:
        points = []
        for x, y, r in circles:
            r += grow
            points.extend((round(x + c * r, 1), round(y + s * r, 1)) for c, s in RING)
        outline = hull(points)
        if len(outline) >= 3:
            draw.polygon(outline, fill=color)
        return
    for x, y, r in circles:
        r += grow
        draw.ellipse((x - r, y - r, x + r, y + r), fill=color)
    for (x0, y0, r0), (x1, y1, r1) in zip(circles, circles[1:]):
        dx = x1 - x0
        dy = y1 - y0
        length = math.hypot(dx, dy)
        if length < 0.5:
            continue
        nx = -dy / length
        ny = dx / length
        r0 += grow
        r1 += grow
        draw.polygon(((x0 + nx * r0, y0 + ny * r0), (x1 + nx * r1, y1 + ny * r1), (x1 - nx * r1, y1 - ny * r1),
                      (x0 - nx * r0, y0 - ny * r0)), fill=color)


def solid(draw, circles, color, wrap, edge, shade=True, dark=-0.26, glint=True):
    """Draws a rounded solid: its ink, its shade on the lower right, its color, a glint on the upper left."""
    if edge >= 0.7:
        lay(draw, circles, INK, wrap, edge)
    largest = max(circle[2] for circle in circles)
    if not shade or largest < 3.0:
        lay(draw, circles, color, wrap)
        return
    lay(draw, circles, tone(color, dark), wrap)
    lay(draw, [(x - r * 0.15, y - r * 0.15, r * 0.78) for x, y, r in circles], color, wrap)
    if glint and largest >= 8.0:
        lay(draw, [(x - r * 0.42, y - r * 0.44, r * 0.3) for x, y, r in circles], tone(color, 0.2), wrap)


# ----------------------------------------------------------------------------------------------------------------------
# A figure: its parts, sorted together.

class Body:
    """The parts of one figure, sorted by depth among themselves and drawn at once at the depth of the figure."""

    def __init__(self, scene, origin):
        self.scene = scene
        self.camera = scene.camera
        self.parts = []
        self.depth = self.camera.project(origin)[2]
        self.edge = clamp(self.camera.focal / self.depth * 0.0125, 0.0, 4.4)

    def queue(self, depth, paint):
        """Queues a part of the figure."""
        self.parts.append((depth, len(self.parts), paint))

    def solid(self, balls, color, wrap=False, bias=0.0, ink=True, shade=True, least=0.0, dark=-0.26):
        """Queues a rounded solid around balls, (center, radius) each: a chain of them, or all of them wrapped."""
        cam = self.camera
        circles = []
        depth = 0.0
        for center, radius in balls:
            x, y, d = cam.project(center)
            circles.append((x, y, max(least, radius * cam.focal / d)))
            depth += d
        edge = self.edge if ink else 0.0
        self.queue(depth / len(balls) + bias, lambda: solid(self.scene.draw, circles, color, wrap, edge, shade, dark))

    def line(self, points, radius, color, bias=0.0, least=1.6, ink=False):
        """Queues a thin line through points."""
        cam = self.camera
        flat = [cam.project(p) for p in points]
        depth = sum(p[2] for p in flat) / len(flat)
        width = max(least, 2.0 * radius * cam.focal / depth)
        path = [(p[0], p[1]) for p in flat]

        def paint():
            if ink and self.edge >= 0.7:
                self.scene.stroke(self.scene.draw, path, width + 2.0 * self.edge, INK)
            self.scene.stroke(self.scene.draw, path, width, color)
        self.queue(depth + bias, paint)

    def plate(self, points, color, depth=None, bias=0.0, ink=True):
        """Queues a flat polygon; its depth is the one of a point when given."""
        cam = self.camera
        flat = [cam.project(p) for p in points]
        if depth is None:
            where = sum(p[2] for p in flat) / len(flat)
        else:
            where = cam.project(depth)[2]
        path = [(p[0], p[1]) for p in flat]
        edge = self.edge if ink else 0.0

        def paint():
            draw = self.scene.draw
            if edge >= 0.7:
                self.scene.stroke(draw, path + [path[0]], 2.0 * edge, INK, False)
            draw.polygon(path, fill=color)
        self.queue(where + bias, paint)

    def done(self, bias=0.0):
        """Hands the figure to the scene."""
        parts = sorted(self.parts, key=lambda part: (-part[0], part[1]))

        def paint():
            for _, _, function in parts:
                function()
        self.scene.add(self.depth + bias, paint)


def shade(scene, start, end, radius, strength=215):
    """Draws on the ground the shadow of a limb between two points."""
    cam = scene.camera
    one = cam.project(scene.fall(start))
    two = cam.project(scene.fall(end))
    width = max(2, int(2.0 * radius * cam.focal / one[2]))
    scene.shadow_draw.line((one[:2], two[:2]), fill=strength, width=width)


def wear(jacket, pants, hat, yoke=None, skis=RED, lens=(240, 150, 40), skin=0, size=1.0, big=1.0, hair=None,
         beanie=False, boots=BOOT, gloves=GLOVE, goggles="on", mouth="smile"):
    """Returns the look of a skier: clothes, gear, size, and the size of the head against the body."""
    return {"jacket": jacket, "pants": pants, "hat": hat, "yoke": yoke, "skis": skis, "lens": lens, "skin": SKINS[skin],
            "size": size, "big": big, "hair": hair, "beanie": beanie, "boots": boots, "gloves": gloves,
            "goggles": goggles, "mouth": mouth}


def face(body, frame, look, shown):
    """Draws a head, the frame at its middle: a helmet or a woollen hat, goggles and their strap, a face."""
    skin = look["skin"]
    hat = look["hat"]
    crown = frame.at(-0.02, 0.0, 0.035)
    body.solid([(crown, 0.133 * frame.size)], hat)
    body.solid([(frame.at(0.032, 0.0, -0.028), 0.104 * frame.size)], skin, dark=-0.14)
    if look["hair"] is not None:
        hair = HAIRS[look["hair"]]
        body.solid([(frame.at(-0.1, 0.0, -0.06), 0.06 * frame.size), (frame.at(-0.15, 0.0, -0.2), 0.05 * frame.size),
                    (frame.at(-0.14, 0.0, -0.33), 0.028 * frame.size)], hair, bias=0.02)
    if look["beanie"]:
        body.solid([(frame.at(-0.03, 0.0, 0.19), 0.055 * frame.size)], CREAM)
        ring = [frame.at(0.01 + 0.118 * math.cos(math.radians(a)), 0.118 * math.sin(math.radians(a)), 0.035)
                for a in range(0, 361, 30)]
        for one, two in zip(ring, ring[1:]):
            body.solid([(one, 0.034 * frame.size), (two, 0.034 * frame.size)], tone(hat, -0.16), ink=False,
                       shade=False, bias=-0.02)
    else:
        for side in (-1.0, 1.0):
            body.solid([(frame.at(-0.022, side * 0.036, 0.0), 0.1 * frame.size)], hat)
    # The goggles, on the eyes or pushed up on the helmet, and their strap around the head.
    up = look["goggles"] == "up"
    level = 0.078 if up else 0.022
    reach = 0.124 if up else 0.1
    middle = -0.014 if up else 0.032
    lens = [frame.at(middle + reach * math.cos(math.radians(a)), reach * math.sin(math.radians(a)), level)
            for a in (-52, -26, 0, 26, 52)]
    body.solid([(point, (0.032 if up else 0.04) * frame.size) for point in lens], look["lens"], bias=-0.03,
               dark=-0.34)
    strap = [frame.at(-0.02 + 0.134 * math.cos(math.radians(a)), 0.134 * math.sin(math.radians(a)), level + 0.01)
             for a in range(60, 301, 20)]
    for one, two in zip(strap, strap[1:]):
        body.solid([(one, 0.021 * frame.size), (two, 0.021 * frame.size)], COAL, ink=False, shade=False, bias=-0.02)
    if shown > 0.1:
        if up:
            for side in (-1.0, 1.0):
                body.solid([(frame.at(0.032 + 0.094, side * 0.042, 0.0), 0.017 * frame.size)], INK, ink=False,
                           shade=False, bias=-0.06)
        body.solid([(frame.at(0.032 + 0.103, 0.0, -0.042), 0.014 * frame.size)], tone(skin, -0.1), ink=False,
                   shade=False, bias=-0.06)
        for side in (-1.0, 1.0):
            body.solid([(frame.at(0.032 + 0.082, side * 0.062, -0.052), 0.02 * frame.size)],
                       mix(skin, (240, 120, 120), 0.3), ink=False, shade=False, bias=-0.055)
        smile = []
        wide = 22.0 if look["mouth"] == "grin" else 28.0
        for a in (-wide, -wide / 2.0, 0.0, wide / 2.0, wide):
            dip = -0.09 + (0.03 if look["mouth"] == "grin" else 0.024) * (a / wide) ** 2
            smile.append(frame.at(0.032 + 0.09 * math.cos(math.radians(a)), 0.09 * math.sin(math.radians(a)), dip))
        if look["mouth"] == "grin":
            body.solid([(point, 0.007 * frame.size) for point in smile], MOUTH, wrap=True, ink=False, shade=False,
                       bias=-0.07)
            body.line([lerp(smile[0], smile[4], 0.22), lerp(smile[0], smile[4], 0.78)], 0.0045 * frame.size, WHITE,
                      bias=-0.08, least=1.0)
        else:
            body.line(smile, 0.009 * frame.size, MOUTH, bias=-0.07)


def ski(body, base, forward, left, up, k, look, cast=True):
    """Draws a ski under a boot: a waisted board, its tip turned up, a stripe, a binding."""
    stations = ((-0.76, 0.03, 0.012), (-0.72, 0.049, 0.0), (-0.2, 0.042, 0.0), (0.45, 0.046, 0.0), (0.7, 0.054, 0.004),
                (0.8, 0.053, 0.025), (0.87, 0.044, 0.055), (0.92, 0.026, 0.085), (0.935, 0.008, 0.095))

    def outline(scale, low, start=-9.0, end=9.0):
        one = []
        two = []
        for t, half, rise in stations:
            if start <= t <= end:
                one.append(along(base, (forward, t * k), (left, half * scale * k), (up, (rise + low) * k)))
                two.append(along(base, (forward, t * k), (left, -half * scale * k), (up, (rise + low) * k)))
        return one + two[::-1]
    color = look["skis"]
    body.plate(outline(1.0, -0.016), INK, depth=base, bias=0.08, ink=False)
    body.plate(outline(1.0, 0.012), color, depth=base, bias=0.07)
    body.plate(outline(0.4, 0.013, -0.6, 0.75), tone(color, 0.34 if sum(color) < 520 else -0.2), depth=base,
               bias=0.065, ink=False)
    plate = [along(base, (forward, t * k), (left, s * 0.04 * k), (up, 0.03 * k))
             for t, s in ((-0.2, 1.0), (0.24, 1.0), (0.24, -1.0), (-0.2, -1.0))]
    body.plate(plate, COAL, depth=base, bias=0.06, ink=False)
    if cast:
        body.scene.cast([along(base, (forward, t * k), (left, s * 0.05 * k), (up, 0.02 * k))
                         for t, s in ((-0.76, 1.0), (0.9, 1.0), (0.9, -1.0), (-0.76, -1.0))], 225)


def board(body, base, across, forward, up, k, look, bindings=None):
    """Draws a snowboard under two boots: a long rounded board lying across the way the rider faces.

    With bindings, the places of the two boots across the board, each boot stands on a dark plate with its straps.
    """
    points = []
    for i in range(24):
        a = 2.0 * math.pi * i / 24
        c = math.cos(a)
        s = math.sin(a)
        reach = 0.62 * c + (0.14 if c > 0 else -0.14) * (1.0 - abs(s) ** 3)
        rise = 0.05 * smooth(0.55, 0.8, abs(reach))
        points.append((reach, 0.14 * s, rise))
    color = look["skis"]
    body.plate([along(base, (across, a * k), (forward, f * k), (up, (u - 0.014) * k)) for a, f, u in points], INK,
               depth=base, bias=0.3, ink=False)
    body.plate([along(base, (across, a * k), (forward, f * k), (up, (u + 0.014) * k)) for a, f, u in points], color,
               depth=base, bias=0.29)
    body.plate([along(base, (across, a * 0.5 * k + 0.02 * k), (forward, f * 0.5 * k), (up, 0.016 * k))
                for a, f, u in points], tone(color, 0.3), depth=base, bias=0.28, ink=False)
    body.scene.cast([along(base, (across, a * k), (forward, f * k), (up, 0.02 * k)) for a, f, u in points], 225)
    for place in bindings or ():
        body.plate([along(base, (across, (place + a) * k), (forward, f * k), (up, 0.022 * k))
                    for a, f in ((-0.1, -0.125), (0.1, -0.125), (0.11, 0.1), (0.06, 0.125), (-0.06, 0.125),
                                 (-0.11, 0.1))], COAL, depth=base, bias=0.27, ink=False)
        body.plate([along(base, (across, (place + a) * k), (forward, f * k), (up, 0.024 * k))
                    for a, f in ((-0.125, -0.135), (0.125, -0.135), (0.125, -0.095), (-0.125, -0.095))],
                   tone(color, -0.45), depth=base, bias=0.265, ink=False)


POSE = {
    # The middle of the hips: forward, left, up.
    "hip": (-0.04, 0.0, 0.9),
    # The torso: leaning forward, bending to the left, the shoulders turned to the left, in degrees.
    "lean": 4.0, "bend": 0.0, "twist": 0.0,
    # The head against the torso: turned to the left, nodding down, tilted to the left; nod None keeps it level.
    "turn": 0.0, "nod": None, "tilt": 0.0,
    # The feet, left then right: forward and left; their heading; whether they follow the snow, or their height.
    "feet": ((0.0, 0.15), (0.0, -0.15)), "ski_turn": (0.0, 0.0), "grounded": True, "foot_up": (0.0, 0.0),
    # The hands, left then right: None for an arm at rest, or forward, left and up.
    "hands": (None, None),
    # The poles, left then right: None, "plant", "trail", or the place of the tip (forward, left; on the snow).
    "poles": ("plant", "plant"),
    # What is under the feet: "skis", "board" or None; whether a board shows its bindings.
    "ride": "skis", "bindings": False,
    # Whether the knees fall inward, and how far the elbows stand out.
    "knees": 0.0, "elbows": 0.6,
    # Whether the legs go "under" the hem of the jacket or "over" it, as the thighs of a deep crouch do.
    "legs": "under",
}


def skier(scene, frame, look, **pose):
    """Puts a skier in the scene; the frame is on the snow between the feet, forward where the skier faces."""
    p = dict(POSE)
    p.update(pose)
    k = frame.size * look["size"]
    f0, l0, u0 = frame.forward, frame.left, frame.up
    cam = scene.camera
    body = Body(scene, frame.origin)

    def at(forward, left, up):
        return along(frame.origin, (f0, forward * k), (l0, left * k), (u0, up * k))

    jacket = look["jacket"]
    pants = look["pants"]
    hips = at(*p["hip"])
    lean = p["lean"]
    tu = rotate(rotate(u0, l0, lean), f0, -p["bend"])
    tf = unit(cross(l0, tu))
    tl = cross(tu, tf)
    sl = rotate(tl, tu, p["twist"])
    cf = cross(sl, tu)
    chest = along(hips, (tu, TORSO * k))
    # The legs, the boots and what they ride.
    for index, side in ((0, 1.0), (1, -1.0)):
        ff, fl = p["feet"][index]
        base = at(ff, fl, 0.0)
        heading = rotate(f0, u0, p["ski_turn"][index])
        if p["grounded"]:
            base = scene.ground(base[0], base[1])
            ahead = scene.ground(base[0] + heading[0] * 0.4, base[1] + heading[1] * 0.4)
            behind = scene.ground(base[0] - heading[0] * 0.4, base[1] - heading[1] * 0.4)
            heading = unit(sub(ahead, behind))
        else:
            base = along(base, (u0, p["foot_up"][index] * k))
        left = unit(cross(u0, heading))
        up = cross(heading, left)
        if p["ride"] == "skis":
            ski(body, base, heading, left, up, k, look)
        ankle = along(base, (up, 0.13 * k))
        socket = along(hips, (tl, side * 0.105 * k))
        knee = joint(socket, ankle, THIGH * k, SHIN * k, along(heading, (left, -side * p["knees"])))
        leg = [(socket, 0.106 * k), (knee, 0.09 * k), (along(ankle, (up, 0.13 * k)), 0.084 * k)]
        if p["legs"] == "under":
            # The legs of somebody who stands go under the hem of the jacket, whatever the knees do.
            body.solid(leg, pants, bias=cam.project(socket)[2] + 0.03 - sum(cam.project(c)[2] for c, _ in leg) / 3.0)
        else:
            body.solid(leg, pants)
        boot = [(along(ankle, (up, 0.1 * k)), 0.08 * k), (along(ankle, (up, -0.01 * k)), 0.082 * k),
                (along(base, (heading, -0.09 * k), (up, 0.07 * k)), 0.068 * k),
                (along(base, (heading, 0.19 * k), (up, 0.066 * k)), 0.064 * k)]
        body.solid(boot, look["boots"], wrap=True, bias=0.01)
        body.solid([(along(ankle, (up, 0.03 * k), (heading, 0.075 * k), (left, s * 0.05 * k)), 0.016 * k)
                    for s in (-1.0, 1.0)], tone(look["boots"], 0.55), ink=False, shade=False, bias=-0.06)
        shade(scene, ankle, knee, 0.085 * k)
        shade(scene, knee, socket, 0.095 * k)
    if p["ride"] == "board":
        middle = at(0.0, 0.0, 0.0)
        if p["grounded"]:
            middle = scene.ground(middle[0], middle[1])
        board(body, middle, l0, f0, u0, k, look, [foot[1] for foot in p["feet"]] if p["bindings"] else None)
    # The jacket: from the hips to the shoulders, a yoke of another color, a collar.
    body.solid([(along(hips, (tl, 0.085 * k), (tu, -0.09 * k)), 0.128 * k),
                (along(hips, (tl, -0.085 * k), (tu, -0.09 * k)), 0.128 * k),
                (along(chest, (sl, 0.15 * k), (tu, -0.05 * k)), 0.112 * k),
                (along(chest, (sl, -0.15 * k), (tu, -0.05 * k)), 0.112 * k)], jacket, wrap=True)
    if look["yoke"] is not None:
        body.solid([(along(chest, (sl, 0.152 * k), (tu, -0.048 * k)), 0.114 * k),
                    (along(chest, (sl, -0.152 * k), (tu, -0.048 * k)), 0.114 * k),
                    (along(chest, (sl, 0.11 * k), (tu, -0.15 * k)), 0.128 * k),
                    (along(chest, (sl, -0.11 * k), (tu, -0.15 * k)), 0.128 * k)], look["yoke"], wrap=True, bias=-0.004,
                   ink=False)
    front = dot(cf, unit(sub(cam.position, chest)))
    if front > 0.25:
        body.line([along(chest, (cf, 0.118 * k), (tu, 0.02 * k)), along(chest, (cf, 0.132 * k), (tu, -0.2 * k)),
                   along(hips, (tf, 0.135 * k), (tu, -0.13 * k))], 0.007 * k, tone(jacket, -0.45), bias=-0.2)
    body.solid([(along(chest, (tu, 0.045 * k), (cf, 0.01 * k)), 0.082 * k)], tone(look["yoke"] or jacket, -0.2),
               bias=-0.01)
    scene.cast_blob(lerp(hips, chest, 0.5), 0.3 * k, 225)
    scene.cast_blob(chest, 0.3 * k, 225)
    # The arms, the gloves and the poles.
    sleeve = look["yoke"] or jacket
    for index, side in ((0, 1.0), (1, -1.0)):
        shoulder = along(chest, (sl, side * 0.2 * k), (tu, -0.03 * k))
        hand = p["hands"][index]
        if hand is None:
            hand = along(shoulder, (tu, -0.5 * k), (cf, 0.14 * k), (sl, side * 0.08 * k))
        else:
            hand = at(*hand)
        reach = sub(hand, shoulder)
        far = math.sqrt(dot(reach, reach))
        if far > (ARM + FOREARM) * k * 0.98:
            hand = along(shoulder, (unit(reach), (ARM + FOREARM) * k * 0.98))
        elbow = joint(shoulder, hand, ARM * k, FOREARM * k,
                      along(mul(cf, -0.5), (sl, side * p["elbows"]), (tu, -0.5)))
        body.solid([(shoulder, 0.074 * k), (elbow, 0.064 * k), (lerp(elbow, hand, 0.86), 0.056 * k)], sleeve)
        grip = unit(sub(hand, elbow))
        body.solid([(hand, 0.062 * k), (along(hand, (grip, 0.045 * k)), 0.054 * k)], look["gloves"], bias=-0.01)
        shade(scene, shoulder, elbow, 0.065 * k)
        shade(scene, elbow, hand, 0.06 * k)
        pole = p["poles"][index]
        if pole is None:
            continue
        if pole == "plant":
            tip = along(hand, (cf, 0.06 * k), (sl, side * 0.14 * k))
            tip = scene.ground(tip[0], tip[1])
        elif pole == "trail":
            tip = along(hand, (f0, -1.0 * k), (l0, side * 0.1 * k), (u0, 0.22 * k))
        elif len(pole) == 3:
            tip = at(*pole)
        else:
            tip = at(pole[0], pole[1], 0.0)
            tip = scene.ground(tip[0], tip[1])
        shaft = unit(sub(tip, hand))
        top = along(hand, (shaft, -0.1 * k))
        body.line([top, tip], 0.011 * k, POLE, bias=0.02, least=2.0, ink=True)
        body.line([top, along(hand, (shaft, 0.06 * k))], 0.02 * k, COAL, bias=0.015, least=2.4)
        body.solid([(along(tip, (shaft, -0.07 * k)), 0.036 * k)], COAL, bias=0.02, shade=False)
        shade(scene, hand, tip, 0.016 * k, 170)
    # The head.
    big = look["big"]
    nod = p["nod"] if p["nod"] is not None else -lean * 0.85
    hf = rotate(cf, tu, p["turn"])
    hl = cross(tu, hf)
    hf = rotate(hf, hl, nod)
    hu = rotate(cross(hf, hl), hf, -p["tilt"])
    center = along(chest, (tu, (0.085 + 0.135 * big) * k), (cf, 0.02 * k))
    head = L.Frame(center, hf, hu, k * big)
    face(body, head, look, dot(head.forward, unit(sub(cam.position, center))))
    scene.cast_blob(center, 0.16 * k * big, 225)
    body.done()
    return body


# ----------------------------------------------------------------------------------------------------------------------
# The stage of a portrait.

def facing(scene, x, y, turn=0.0, size=1.0):
    """Returns the frame of somebody who stands on the snow at a place and faces the camera, turned by an angle."""
    base = scene.ground(x, y)
    cam = scene.camera.position
    toward = unit((cam[0] - x, cam[1] - y, 0.0))
    return L.Frame(base, rotate(toward, UP, turn), UP, size)


def heading(scene, x, y, degrees, lean=0.0, size=1.0):
    """Returns the frame of somebody who skis toward a heading, the body leaning to the left by an angle."""
    base = scene.ground(x, y)
    a = math.radians(degrees)
    ahead = scene.ground(x + math.cos(a) * 0.5, y + math.sin(a) * 0.5)
    forward = unit(sub(ahead, base))
    left = unit(cross(UP, forward))
    up = rotate(cross(forward, left), forward, -lean)
    return L.Frame(base, forward, up, size)


def open_scene(name, seed, eye, aim, fov, slope=0.2, peaks=1350.0, away=1500.0, rough=18.0, tree_line=70.0,
               rise=340.0, shape=None):
    """Prepares a scene around the origin, where the people stand: the mountain, the camera, the sky."""
    height = L.mountain(seed, slope=slope, rise=rise, peaks=peaks, away=away, rough=rough, corridor=30.0)
    if shape is not None:
        height = shape(height)
    h0 = height(0.0, 0.0)
    cam = L.Camera((eye[0], eye[1], h0 + eye[2]), (aim[0], aim[1], h0 + aim[2]), fov)
    scene = L.Scene(name, cam, height, seed)
    scene.forest = L.woods(scene, tree_line)
    scene.sky()
    return scene


def tracks(scene, start, turn, length, gap=0.26, wave=0.0):
    """Marks the two grooves skis left on the snow before a place."""
    a = math.radians(turn)
    for side in (-0.5, 0.5):
        points = []
        for i in range(0, int(length * 2.0) + 1):
            d = i * 0.5
            bend = math.radians(wave) * d * d * 0.02
            x = start[0] - math.cos(a + bend) * d - math.sin(a) * side * gap
            y = start[1] - math.sin(a + bend) * d + math.cos(a) * side * gap
            points.append(scene.ground(x, y))
        scene.mark(points, 0.09, (150, 190, 236), 170)


# ----------------------------------------------------------------------------------------------------------------------
# The pictures.

def glade(scene, clear, count=420, reach=170.0, near=10.0, tall=(7.0, 13.0), far=1400):
    """Plants the firs of a portrait: clumps near the people where a function allows, and the woods of the valley."""
    noise = scene.noise
    L.forest(scene, lambda x, y, z: 0.9 * smooth(0.42, 0.6, noise.fbm(x / 26.0 + 2.0, y / 26.0 + 5.0, 2)), count, reach,
             near=near, tall=tall, keep=clear)
    L.forest(scene, scene.forest, far, 1700.0, near=reach)


def picture_family(name, seed):
    """Two parents and two children in helmets, on skis, side by side on a sunny slope."""
    scene = open_scene(name, seed, (-0.6, -7.6, 1.1), (0.0, 0.0, 1.08), 40.0, slope=0.08, tree_line=110.0, peaks=820.0,
                       away=2300.0, rough=10.0)
    scene.terrain(columns=COLUMNS)
    father = wear(NAVY, (70, 84, 120), RED, yoke=GOLD, skis=RED, lens=(240, 150, 40), skin=1, mouth="grin")
    mother = wear(RED, CREAM, CREAM, skis=SKY, lens=(70, 160, 220), skin=0, hair=1, size=0.94, yoke=CREAM)
    girl = wear(PINK, TEAL, GOLD, skis=LIME, lens=(70, 160, 220), skin=0, size=0.66, big=1.3, hair=1, goggles="up",
                mouth="grin")
    boy = wear(LIME, (40, 84, 170), ORANGE, skis=GOLD, lens=(240, 150, 40), skin=1, size=0.56, big=1.36, goggles="up",
               mouth="grin")
    skier(scene, facing(scene, -1.3, 0.3, -14.0), father, ski_turn=(6.0, -4.0), turn=10.0,
          hands=((0.2, 0.42, 1.0), (0.18, -0.45, 0.82)))
    skier(scene, facing(scene, 1.35, 0.3, 16.0), mother, ski_turn=(4.0, -6.0), turn=-12.0, tilt=-5.0,
          hands=((0.2, 0.45, 0.85), (0.1, -0.42, 1.5)), poles=("plant", None), elbows=0.9)
    skier(scene, facing(scene, -0.3, -0.5, -6.0), girl, ski_turn=(7.0, -7.0), tilt=6.0,
          hands=((0.15, 0.5, 1.45), (0.2, -0.42, 0.85)), poles=(None, "plant"), elbows=0.9)
    skier(scene, facing(scene, 0.6, -0.7, 8.0), boy, ski_turn=(16.0, -16.0), hip=(-0.08, 0.0, 0.84), lean=12.0,
          hands=((0.3, 0.36, 0.8), (0.3, -0.36, 0.8)))
    for x, y in ((-1.3, 0.3), (1.35, 0.3), (-0.3, -0.5), (0.6, -0.7)):
        tracks(scene, (x, y, 0.0), -84.0, 14.0, wave=(x + 1.0) * 3.0)
    glade(scene, lambda x, y: y > 16.0 and abs(x + 2.0 - y * 0.1) > 9.0 + y * 0.12)
    scene.finish_ground()
    return scene.result()


def picture_couple(name, seed):
    """Two skiers close to each other, an arm around a shoulder, the valley behind them."""
    scene = open_scene(name, seed, (0.3, -6.2, 1.1), (0.0, 0.0, 1.0), 40.0, slope=0.1, tree_line=100.0, peaks=900.0,
                       away=2500.0, rough=12.0)
    scene.terrain(columns=COLUMNS)
    one = wear(TEAL, (52, 64, 104), GOLD, yoke=CREAM, skis=ORANGE, lens=(240, 150, 40), skin=2, goggles="up",
               mouth="grin")
    two = wear(ORANGE, (120, 60, 150), CREAM, skis=SKY, lens=(190, 70, 150), skin=0, hair=3, size=0.93, goggles="up",
               mouth="grin")
    skier(scene, facing(scene, -0.4, 0.0, -8.0), one, ski_turn=(8.0, -2.0), turn=6.0, tilt=8.0, bend=3.0,
          hands=((-0.1, 0.74, 1.36), (0.2, -0.46, 0.84)), poles=(None, "plant"), elbows=-0.4)
    skier(scene, facing(scene, 0.4, 0.12, 10.0), two, ski_turn=(2.0, -8.0), turn=-8.0, tilt=-8.0, bend=-3.0,
          hands=((0.16, 0.5, 1.62), (0.16, -0.3, 0.9)), poles=(None, None), elbows=1.0)
    for x in (-0.4, 0.4):
        tracks(scene, (x, 0.0, 0.0), -70.0, 16.0, wave=-5.0)
    glade(scene, lambda x, y: y > 18.0 and (x - 3.0 > 9.0 + y * 0.1 or x + 2.0 < -12.0 - y * 0.2), count=360)
    L.chalet(scene, -30.0, 64.0, 24.0, 1.1, floors=2)
    L.chalet(scene, -50.0, 80.0, 100.0, 1.0, wall=L.WOOD_DARK, floors=2)
    scene.finish_ground()
    return scene.result()


def picture_friends(name, seed):
    """Four friends, lively: poles in the air, a wave, a pointing glove, and one of them on a snowboard."""
    scene = open_scene(name, seed, (0.4, -7.8, 1.1), (0.0, 0.0, 1.2), 40.0, slope=0.07, tree_line=110.0, peaks=780.0,
                       away=2200.0, rough=10.0)
    scene.terrain(columns=COLUMNS)
    cheer = wear(GOLD, (40, 84, 170), SKY, yoke=COAL, skis=PINK, lens=(60, 70, 110), skin=0, mouth="grin")
    rider = wear(VIOLET, (196, 200, 212), LIME, yoke=LIME, skis=ORANGE, lens=(240, 150, 40), skin=3, beanie=True,
                 mouth="grin")
    wave = wear(RED, (52, 64, 104), CREAM, yoke=None, skis=LIME, lens=(70, 160, 220), skin=4, hair=2, size=0.95,
                goggles="up", mouth="grin")
    point = wear(SKY, ORANGE, RED, yoke=NAVY, skis=GOLD, lens=(240, 150, 40), skin=1, goggles="up")
    skier(scene, facing(scene, -1.75, 0.35, -12.0), cheer, ski_turn=(8.0, -6.0), lean=-2.0, tilt=4.0,
          hands=((0.1, 0.5, 1.82), (0.1, -0.5, 1.84)), poles=((0.3, 0.86, 2.7), (0.28, -0.8, 2.72)), elbows=1.2)
    skier(scene, facing(scene, -0.55, -0.1, -4.0), rider, ride="board", feet=((0.0, 0.26), (0.0, -0.26)),
          hip=(-0.06, 0.03, 0.84), lean=8.0, bend=4.0, turn=-6.0, hands=((0.1, 0.6, 1.2), (0.22, -0.48, 1.62)),
          poles=(None, None), knees=-0.5, elbows=1.0)
    skier(scene, facing(scene, 0.62, 0.3, 6.0), wave, ski_turn=(5.0, -5.0), tilt=-6.0, bend=-2.0,
          hands=((0.14, 0.48, 1.7), (0.2, -0.44, 0.84)), poles=(None, "plant"), elbows=1.0)
    skier(scene, facing(scene, 1.8, 0.1, 14.0), point, ski_turn=(4.0, -12.0), turn=16.0, twist=10.0,
          hands=((0.2, 0.56, 1.42), (0.2, -0.44, 0.86)), poles=(None, "plant"), elbows=0.4)
    for x in (-1.75, 0.62, 1.8):
        tracks(scene, (x, 0.3, 0.0), -96.0, 15.0, wave=x * 2.0)
    glade(scene, lambda x, y: y > 15.0 and abs(x - 1.0 + y * 0.08) > 10.0 + y * 0.1)
    scene.finish_ground()
    return scene.result()


def spray(scene, starts, away, back, seed, depth, count=700):
    """Throws the snow a carving ski sprays: puffs that leave the edge, rise, widen and fade, and loose flakes."""
    cam = scene.camera
    rng = random.Random(seed)
    puffs = []
    for _ in range(count):
        start = lerp(starts[0], starts[1], rng.random() ** 1.4)
        t = rng.random() ** 1.6 * 0.6
        velocity = along((0.0, 0.0, 0.0), (away, 1.5 + 4.5 * rng.random()), (UP, 0.8 + 3.4 * rng.random()),
                         (back, 2.0 + 5.0 * rng.random()))
        point = along(start, (velocity, t), (UP, -4.5 * t * t))
        ground = scene.height(point[0], point[1])
        if point[2] < ground:
            point = (point[0], point[1], ground + 0.02)
        x, y, d = cam.project(point)
        radius = (0.04 + 0.42 * t) * (0.6 + 0.8 * rng.random()) * cam.focal / d
        puffs.append((radius, x, y, clamp(1.1 - t * 1.6)))
    puffs.sort(reverse=True)
    flakes = [(lerp(starts[0], starts[1], rng.random()), rng.random() ** 0.7, rng.random(), rng.random(), rng.random(),
               rng.random()) for _ in range(count // 4)]

    def paint():
        white = Image.new("L", (FULL_W, FULL_H), 0)
        shade = Image.new("L", (FULL_W, FULL_H), 0)
        draw_white = ImageDraw.Draw(white)
        draw_shade = ImageDraw.Draw(shade)
        for radius, x, y, strength in puffs:
            level = int(255 * strength)
            draw_shade.ellipse((x - radius, y - radius * 0.8, x + radius, y + radius * 0.8), fill=level)
            lift = radius * 0.3
            draw_white.ellipse((x - lift - radius * 0.82, y - lift - radius * 0.66, x - lift + radius * 0.82,
                                y - lift + radius * 0.66), fill=level)
        shade = shade.filter(ImageFilter.GaussianBlur(5.0)).point(lambda v: int(v * 0.9))
        white = white.filter(ImageFilter.GaussianBlur(3.5))
        scene.image.paste(Image.new("RGB", (FULL_W, FULL_H), (136, 180, 236)), (0, 0), shade)
        scene.image.paste(Image.new("RGB", (FULL_W, FULL_H), WHITE), (0, 0), white)
        scene.draw = ImageDraw.Draw(scene.image)
        for start, t, a, b, c, e in flakes:
            velocity = along((0.0, 0.0, 0.0), (away, 2.0 + 5.0 * a), (UP, 1.5 + 4.5 * b), (back, 2.0 + 6.0 * c))
            point = along(start, (velocity, t), (UP, -4.5 * t * t))
            if point[2] < scene.height(point[0], point[1]):
                continue
            x, y, d = cam.project(point)
            r = (0.012 + 0.02 * e) * cam.focal / d
            scene.draw.ellipse((x - r, y - r, x + r, y + r), fill=WHITE)
    scene.add(depth, paint)


def picture_alone(name, seed):
    """One skier, sure of every turn, carving on the edges with a spray of snow behind."""
    scene = open_scene(name, seed, (-0.5, 5.9, 0.95), (0.3, 0.0, 0.72), 40.0, slope=0.16, tree_line=90.0,
                       peaks=900.0, away=2400.0, rough=10.0)
    scene.terrain(columns=COLUMNS)
    look = wear(RED, (36, 60, 120), CREAM, yoke=CREAM, skis=GOLD, lens=(240, 150, 40), skin=1, mouth="grin")
    turn = 70.0
    frame = heading(scene, 0.0, 0.0, turn, lean=-30.0)
    body = skier(scene, frame, look, feet=((-0.12, 0.26), (0.14, -0.2)), hip=(-0.12, 0.0, 0.7), lean=30.0, bend=-18.0,
                 twist=8.0, turn=4.0, nod=-10.0, tilt=12.0, hands=((0.36, 0.52, 0.98), (0.42, -0.5, 0.7)),
                 poles=((-0.55, 0.8, 0.45), (-0.45, -0.78, 0.2)), elbows=0.9, knees=0.2, legs="over")
    a = math.radians(turn)
    forward = (math.cos(a), math.sin(a), 0.0)
    left = (-math.sin(a), math.cos(a), 0.0)
    # The carved arc behind, and the snow thrown to the outside of the turn.
    for gap in (0.26, -0.2):
        points = []
        for i in range(60):
            d = i * 0.5
            swing = d * d * 0.03
            points.append(scene.ground(-forward[0] * d + left[0] * (gap - swing),
                                       -forward[1] * d + left[1] * (gap - swing)))
        scene.mark(points, 0.12, (140, 184, 236), 215)
    back = mul(forward, -1.0)
    start = scene.ground(left[0] * 0.36 + forward[0] * 0.3, left[1] * 0.36 + forward[1] * 0.3)
    end = scene.ground(left[0] * 0.3 + back[0] * 2.6, left[1] * 0.3 + back[1] * 2.6)
    spray(scene, (start, end), left, back, seed, body.depth + 0.5)
    glade(scene, lambda x, y: y < -24.0 and (x + y * 0.3 > 6.0 or x - y * 0.5 < -30.0), count=420)
    scene.finish_ground()
    return scene.result()


def picture_alone_board(name, seed):
    """One snowboarder, low on the toe edge of a carved turn, a glove near the snow and a spray of snow behind."""
    scene = open_scene(name, seed, (1.0, 6.5, 0.9), (-0.3, 0.0, 0.66), 37.0, slope=0.15, tree_line=90.0,
                       peaks=880.0, away=2400.0, rough=10.0)
    scene.terrain(columns=COLUMNS)
    look = wear(TEAL, (58, 62, 86), PINK, yoke=GOLD, skis=LIME, lens=(190, 70, 150), skin=2, beanie=True,
                mouth="grin")
    # The board points where the rider goes, to the left of the body, which faces the inside of the turn.
    way = math.radians(152.0)
    travel = (math.cos(way), math.sin(way), 0.0)
    toward = (math.sin(way), -math.cos(way), 0.0)
    base = scene.ground(0.0, 0.0)
    ahead = scene.ground(travel[0] * 0.5, travel[1] * 0.5)
    left = unit(sub(ahead, base))
    up = rotate(unit(cross(toward, left)), left, 30.0)
    frame = L.Frame(base, cross(left, up), up)
    body = skier(scene, frame, look, ride="board", bindings=True, grounded=False, feet=((0.0, 0.27), (0.0, -0.27)),
                 ski_turn=(12.0, -8.0), hip=(-0.2, -0.02, 0.64), lean=20.0, bend=-6.0, twist=24.0, turn=36.0,
                 nod=-27.0, tilt=0.0, hands=((0.22, 0.78, 1.0), (0.52, -0.42, 0.5)), poles=(None, None),
                 knees=-0.55, elbows=0.8, legs="over")
    # The carved arc behind: one deep groove, and the snow thrown to the outside of the turn, behind the back.
    back = mul(travel, -1.0)
    away = mul(toward, -1.0)
    points = []
    for i in range(60):
        d = i * 0.5
        swing = d * d * 0.03
        points.append(scene.ground(back[0] * d + toward[0] * (0.1 + swing), back[1] * d + toward[1] * (0.1 + swing)))
    scene.mark(points, 0.3, (140, 184, 236), 215)
    start = scene.ground(travel[0] * 0.5 + away[0] * 0.1, travel[1] * 0.5 + away[1] * 0.1)
    end = scene.ground(back[0] * 2.8 + toward[0] * 0.2, back[1] * 2.8 + toward[1] * 0.2)
    spray(scene, (start, end), away, back, seed, body.depth + 0.5)
    glade(scene, lambda x, y: y < -24.0 and (x - y * 0.3 < -8.0 or x + y * 0.5 > 30.0), count=420)
    scene.finish_ground()
    return scene.result()


def station(scene, x, y):
    """Builds the bottom station of a chairlift: a glazed hall on posts over the wheel, a snowy roof, a cabin."""
    frame = L.Frame(scene.ground(x, y), (1.0, 0.0, 0.0))
    body = (226, 232, 240)
    glass = (56, 84, 130)
    for fx in (-3.2, 3.6):
        for fy in (-3.2, 3.2):
            L.shaft(scene, frame.at(fx, fy, -0.5), frame.at(fx, fy, 4.2), 0.24, 0.2, L.STEEL)
    scene.box(frame, (-4.6, -3.9, 4.2), (5.2, 3.9, 6.3), body, bias=-0.2)
    for side in (-1.0, 1.0):
        scene.plate([frame.at(-4.2, side * 3.95, 4.7), frame.at(4.8, side * 3.95, 4.7), frame.at(4.8, side * 3.95, 5.8),
                     frame.at(-4.2, side * 3.95, 5.8)], glass, bias=-0.4, lit=False)
        scene.plate([frame.at(-4.6, side * 3.97, 4.2), frame.at(5.2, side * 3.97, 4.2), frame.at(5.2, side * 3.97, 4.5),
                     frame.at(-4.6, side * 3.97, 4.5)], GOLD, bias=-0.45, lit=False, ink=False)
    scene.plate([frame.at(-4.65, -3.4, 4.7), frame.at(-4.65, 3.4, 4.7), frame.at(-4.65, 3.4, 5.8),
                 frame.at(-4.65, -3.4, 5.8)], glass, bias=-0.4, lit=False)
    scene.plate([frame.at(-4.67, -3.9, 4.2), frame.at(-4.67, 3.9, 4.2), frame.at(-4.67, 3.9, 4.5),
                 frame.at(-4.67, -3.9, 4.5)], GOLD, bias=-0.45, lit=False, ink=False)
    scene.box(frame, (-5.1, -4.4, 6.3), (5.7, 4.4, 6.9), L.SNOW_LIGHT, bias=-0.5, ink=False)
    scene.disc(frame.at(-1.0, 0.0, 3.9), (0.0, 0.0, 1.0), 2.3, GOLD, bias=0.3)
    L.shaft(scene, frame.at(-1.0, 0.0, 0.0), frame.at(-1.0, 0.0, 3.9), 0.3, 0.26, L.STEEL_DARK)
    cabin = frame.moved(-1.5, 6.6, 0.0)
    scene.box(cabin, (-1.6, -1.5, 0.0), (1.6, 1.5, 2.6), L.WOOD)
    scene.plate([cabin.at(-1.62, -1.0, 1.1), cabin.at(-1.62, 1.0, 1.1), cabin.at(-1.62, 1.0, 2.1),
                 cabin.at(-1.62, -1.0, 2.1)], glass, bias=-0.3, lit=False)
    scene.plate([cabin.at(-1.0, -1.52, 1.1), cabin.at(1.0, -1.52, 1.1), cabin.at(1.0, -1.52, 2.1),
                 cabin.at(-1.0, -1.52, 2.1)], glass, bias=-0.3, lit=False)
    scene.box(cabin, (-2.0, -1.9, 2.6), (2.0, 1.9, 3.0), L.SNOW_LIGHT, bias=-0.4, ink=False)
    scene.cast([frame.at(-5.1, -4.4, 6.5), frame.at(5.7, -4.4, 6.5), frame.at(5.7, 4.4, 6.5), frame.at(-5.1, 4.4, 6.5)])
    scene.cast([cabin.at(-1.6, -1.5, 0.0), cabin.at(1.6, -1.5, 0.0), cabin.at(2.0, 1.9, 2.8), cabin.at(-2.0, 1.9, 2.8)])


def picture_everyone(name, seed):
    """The foot of the resort: the queue of a chairlift, skiers who arrive, the station and the chalets behind."""
    def flat(base):
        level = base(0.0, 0.0)

        def height(x, y):
            keep = max(smooth(26.0, 110.0, x + abs(y) * 0.15), smooth(500.0, 1100.0, math.hypot(x, y)))
            return level + (base(x, y) - level) * keep
        return height
    scene = open_scene(name, seed, (-16.0, -6.5, 1.7), (8.0, -1.0, 3.0), 46.0, slope=0.24, tree_line=120.0,
                       peaks=1300.0, away=2300.0, rough=14.0, shape=flat, rise=60.0)
    scene.terrain(columns=COLUMNS)
    rng = scene.rng
    jackets = (RED, GOLD, NAVY, TEAL, ORANGE, PINK, CREAM, LIME, SKY, VIOLET)
    trousers = ((52, 64, 104), (70, 84, 120), (40, 84, 170), (196, 200, 212), (120, 60, 150), TEAL, (150, 40, 50),
                (90, 96, 110))

    def anyone(child=False):
        jacket = rng.choice(jackets)
        size = 0.6 + 0.12 * rng.random() if child else 0.9 + 0.12 * rng.random()
        return wear(jacket, rng.choice(trousers), rng.choice([c for c in jackets if c != jacket]),
                    yoke=rng.choice((None, None, CREAM, COAL, GOLD)),
                    skis=rng.choice((RED, GOLD, SKY, LIME, ORANGE, CREAM)),
                    lens=rng.choice(((240, 150, 40), (70, 160, 220), (60, 70, 110))), skin=rng.randrange(5), size=size,
                    big=1.3 if child else 1.0, hair=rng.choice((None, None, 0, 1, 2, 3)),
                    goggles=rng.choice(("on", "on", "up")), mouth=rng.choice(("smile", "grin")))

    # The lift: its station, its towers up the slope, its chairs.
    places = (21.0, 56.0, 110.0, 180.0, 270.0)
    up, down = L.line(scene, places, (4.1, 10.5, 12.0, 12.0, 12.0), 4.6)
    strands = (up, down)
    station(scene, 22.0, 0.0)
    for x in places[1:]:
        L.tower(scene, strands, x, wheels=4)
    up.draw(scene, places[0], places[-1])
    down.draw(scene, places[0], places[-1])
    x = 31.0
    while x < 250.0:
        L.chair(scene, up.frame(x), "express4", L.riders(rng, 4, 0.9))
        L.chair(scene, down.frame(x + 9.0), "express4", [None] * 4, bar_down=False)
        x += 19.0
    # The queue: lanes between ropes, people shuffling toward the station.
    for lane in (-3.5, -1.2, 1.1):
        posts = [scene.ground(px, lane) for px in (-2.0, 2.4, 6.8, 11.2, 15.6)]
        for post in posts:
            scene.tube([post, add(post, (0.0, 0.0, 1.0))], 0.05, ORANGE)
            scene.cast([post, add(post, (0.0, 0.0, 1.0))], 150)
        scene.tube([add(post, (0.0, 0.0, 0.92)) for post in posts], 0.02, GOLD, ink=False, shine=False, least=2.4)
    for lane in (-2.35, -0.05):
        x = -1.5 + rng.random()
        while x < 17.0:
            child = rng.random() < 0.22
            frame = L.Frame(scene.ground(x, lane + (rng.random() - 0.5) * 0.5),
                            rotate((1.0, 0.0, 0.0), UP, (rng.random() - 0.5) * 30.0))
            skier(scene, frame, anyone(child), turn=(rng.random() - 0.5) * 120.0, lean=4.0 + 6.0 * rng.random(),
                  ski_turn=(3.0, -3.0))
            x += 1.7 + 1.2 * rng.random()
    # Those who arrive: down the run on the right, and a father and his daughter who reach the queue in front.
    for x, y, turn, lean in ((-4.0, -6.9, 176.0, -14.0), (7.0, -5.8, 198.0, 18.0), (19.0, -8.4, 160.0, -20.0),
                             (36.0, -6.5, 198.0, 18.0), (56.0, -9.5, 165.0, -18.0)):
        skier(scene, heading(scene, x, y, turn, lean), anyone(), hip=(-0.08, 0.0, 0.76), lean=24.0, bend=-lean * 0.5,
              hands=((0.36, 0.4, 0.9), (0.36, -0.4, 0.9)), poles=((-0.5, 0.8, 0.7), (-0.5, -0.8, 0.7)),
              feet=((0.06, 0.18), (-0.06, -0.18)), knees=0.15)
        tracks(scene, (x, y, 0.0), turn, 30.0, wave=lean * 0.25)
    front = wear(GOLD, (40, 84, 170), RED, yoke=NAVY, skis=SKY, lens=(60, 70, 110), skin=1, goggles="up",
                 mouth="grin")
    skier(scene, facing(scene, -5.5, -0.4, 20.0), front, ski_turn=(6.0, -6.0), turn=-20.0,
          hands=((0.16, 0.5, 1.6), (0.2, -0.44, 0.86)), poles=(None, "plant"), elbows=1.0)
    child = wear(PINK, TEAL, LIME, skis=ORANGE, lens=(70, 160, 220), skin=0, size=0.62, big=1.3, hair=1, goggles="up",
                 mouth="grin")
    skier(scene, facing(scene, -5.9, -1.6, 12.0), child, ski_turn=(12.0, -12.0), turn=-14.0, lean=8.0,
          hands=((0.3, 0.36, 0.82), (0.3, -0.36, 0.82)))
    # The village.
    houses = random.Random(seed)
    for row in range(3):
        for column in range(4):
            hx = 10.0 + column * 20.0 + houses.random() * 5.0 + row * 7.0
            hy = 26.0 + row * 18.0 + houses.random() * 4.0
            L.chalet(scene, hx, hy, houses.choice((0.0, 90.0, 15.0, 100.0)) + houses.random() * 12.0,
                     0.95 + houses.random() * 0.3, wall=houses.choice((L.WOOD, L.WOOD_DARK, (170, 112, 62))),
                     floors=houses.choice((2, 2, 1)))
    noise = scene.noise
    L.forest(scene, lambda x, y, z: 0.8 * smooth(0.4, 0.6, noise.fbm(x / 30.0, y / 30.0, 2)), 700, 330.0, near=30.0,
             tall=(8.0, 14.0), keep=lambda x, y: (y < -26.0 - x * 0.1 or y > 84.0 or (y > 14.0 and x > 110.0)))
    L.forest(scene, scene.forest, 1600, 1800.0, near=330.0)
    scene.finish_ground()
    return scene.result()


# ----------------------------------------------------------------------------------------------------------------------
# The sheet of the small skiers and snowboarders of the piste map.

CELL = 64
FINE = 8
ROOM = 96
OUTLINE = (16, 30, 66)
LINE = 1.0
# Jacket, trousers, helmet, lens, skis of each row.
OUTFITS = (
    ((224, 36, 44), (26, 52, 120), (250, 250, 252), (40, 54, 92), (252, 204, 30)),
    ((252, 204, 30), (52, 58, 78), (30, 170, 220), (60, 40, 90), (224, 36, 44)),
    ((36, 110, 230), (246, 132, 26), (252, 216, 44), (40, 54, 92), (150, 214, 40)),
    ((238, 70, 160), (248, 248, 250), (122, 66, 190), (250, 190, 60), (30, 150, 160)),
    ((150, 214, 40), (112, 58, 170), (246, 132, 26), (40, 54, 92), (224, 36, 44)),
    ((248, 122, 28), (16, 134, 142), (160, 28, 60), (250, 220, 120), (30, 40, 70)),
    ((40, 200, 214), (226, 50, 130), (252, 216, 44), (40, 54, 92), (224, 36, 44)),
    ((140, 84, 214), (250, 210, 40), (240, 80, 150), (40, 54, 92), (30, 150, 160)),
)
# The rows of the children, and the outfit of the instructor of the school, the last row, with the band of the jacket.
CHILDREN = (6, 7)
INSTRUCTOR = ((0, 176, 190), (30, 38, 66), (255, 212, 26), (30, 44, 84), (255, 212, 26))
INSTRUCTOR_BAND = (255, 222, 30)
SPRITE_SKIN = (246, 196, 160)


class Sprite:
    """One small skier being drawn, eight times larger than its cell: its colors, and the mask of its outline."""

    def __init__(self, outfit, child, mirror, band=None):
        self.jacket, self.pants, self.helmet, self.lens, self.skis = outfit
        self.band = band
        self.scale = 0.7 if child else 0.93
        self.big = 1.24 if child else 1.0
        self.mirror = -1.0 if mirror else 1.0
        size = ROOM * FINE
        self.color = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        self.ink = Image.new("L", (size, size), 0)
        self.draw_color = ImageDraw.Draw(self.color)
        self.draw_ink = ImageDraw.Draw(self.ink)

    def place(self, x, y):
        """Returns the place in the large drawing of a point given from the feet, x forward and y up, in pixels."""
        return ((ROOM / 2.0 + x * self.mirror * self.scale) * FINE, (ROOM - 16.0 - y * self.scale) * FINE)

    def limb(self, points, radii, color, wrap=False, shade=True, glint=False, grow=LINE):
        """Draws a rounded shape through points, and widens the mask of the outline around it."""
        k = self.scale * FINE
        circles = [self.place(x, y) + (r * k,) for (x, y), r in zip(points, radii)]
        lay(self.draw_ink, circles, 255, wrap, grow * FINE)
        solid(self.draw_color, circles, color + (255,), wrap, 0.0, shade, -0.2, glint)

    def chest(self, start, end):
        """Draws the band of a uniform across the jacket, from a point to another, when the outfit has one."""
        if self.band:
            self.limb([start, end], [2.5, 2.5], self.band, shade=False, grow=0.0)

    def across(self, low, high, part=0.66, half=2.5):
        """Draws the band of a uniform across a jacket seen from the side, at a part of the way up its axis."""
        length = math.hypot(high[0] - low[0], high[1] - low[1])
        nx, ny = -(high[1] - low[1]) / length * half, (high[0] - low[0]) / length * half
        x, y = low[0] + (high[0] - low[0]) * part, low[1] + (high[1] - low[1]) * part
        self.chest((x - nx, y - ny), (x + nx, y + ny))

    def cuff(self, start, end, part=0.5):
        """Draws the band of a uniform around a sleeve, at a part of the way from a point to another."""
        if self.band:
            x, y = start[0] + (end[0] - start[0]) * part, start[1] + (end[1] - start[1]) * part
            self.limb([(x, y)], [2.9], self.band, shade=False, grow=0.0)

    def head(self, x, y, turn):
        """Draws the head above a neck: a helmet, the face and the goggles, seen from the front (0) or the side (1)."""
        k = self.big
        r = 7.4 * k
        cy = y + r * 0.86
        self.limb([(x, cy)], [r], self.helmet, glint=True)
        if turn:
            self.limb([(x + 3.5 * k, cy - 2.4 * k), (x + 4.4 * k, cy - 3.0 * k)], [3.5 * k, 2.6 * k], SPRITE_SKIN,
                      shade=False)
            self.limb([(x - 6.0 * k, cy + 1.6 * k), (x + 2.0 * k, cy + 1.0 * k)], [1.1 * k, 1.1 * k], OUTLINE,
                      shade=False)
            self.limb([(x + 3.0 * k, cy + 1.0 * k), (x + 6.4 * k, cy + 0.2 * k)], [2.5 * k, 2.3 * k], self.lens,
                      shade=False)
            self.limb([(x + 4.0 * k, cy + 1.5 * k)], [0.8 * k], (255, 255, 255), shade=False)
        else:
            self.limb([(x, cy - 2.2 * k)], [4.9 * k], SPRITE_SKIN, shade=False)
            self.limb([(x - 7.0 * k, cy + 0.5 * k), (x + 7.0 * k, cy + 0.5 * k)], [1.1 * k, 1.1 * k], OUTLINE,
                      shade=False)
            self.limb([(x - 3.4 * k, cy + 0.3 * k), (x + 3.4 * k, cy + 0.3 * k)], [2.5 * k, 2.5 * k], self.lens,
                      shade=False)
            self.limb([(x - 3.6 * k, cy + 1.0 * k), (x - 2.0 * k, cy + 1.0 * k)], [0.8 * k, 0.8 * k], (255, 255, 255),
                      shade=False)

    def figure(self):
        """Returns the drawing at the size of the sheet, the outline under the colors, and the box of the figure."""
        size = ROOM * FINE
        large = Image.new("RGBA", (size, size), OUTLINE + (0,))
        large.paste(Image.new("RGBA", (size, size), OUTLINE + (255,)), (0, 0), self.ink)
        large.alpha_composite(self.color)
        small = large.resize((ROOM, ROOM), Image.BOX)
        return small, small.getchannel("A").point(lambda v: 255 if v > 24 else 0).getbbox()

    def result(self, span=None):
        """Returns the cell: the outline under the colors, centered, the lowest point 4 pixels above the bottom.

        A span, the left and the right of a box, is centered in place of the figure: the one shared by the pictures
        of a movement, which then keep the feet at the same place.
        """
        small, box = self.figure()
        if span:
            box = (span[0], box[1], span[1], box[3])
        cell = Image.new("RGBA", (CELL, CELL), (0, 0, 0, 0))
        left = (CELL - (box[2] - box[0])) // 2 - box[0]
        top = CELL - 4 - box[3]
        cell.alpha_composite(small.crop((max(0, -left), max(0, -top), min(ROOM, CELL - left), min(ROOM, CELL - top))),
                             (max(0, left), max(0, top)))
        return cell


def sprite_downhill(sprite, tuck):
    """A skier going down to the right, knees bent, leaning into the slope: upright and open, or tucked for speed."""
    far = tone(sprite.pants, -0.3)
    sleeve = tone(sprite.jacket, -0.22)
    skis = sprite.skis
    if tuck:
        hip, chest, neck = (-3.0, 25.0), (7.5, 35.5), (10.5, 37.5)
        knee, knee_far = (7.5, 18.0), (10.0, 19.0)
        elbow, hand, tip = (8.5, 28.0), (15.0, 31.0), (-11.0, 26.0)
        elbow_far, hand_far, tip_far = (12.0, 30.0), (17.5, 32.5), (-7.0, 29.0)
    else:
        hip, chest, neck = (-1.5, 27.5), (6.0, 39.0), (8.5, 41.5)
        knee, knee_far = (7.0, 19.0), (9.6, 20.0)
        elbow, hand, tip = (7.0, 31.0), (13.0, 29.0), (-13.0, 18.0)
        elbow_far, hand_far, tip_far = (11.0, 33.0), (16.0, 32.0), (-8.0, 22.0)
    # The far side: pole, ski, leg, arm.
    sprite.limb([hand_far, tip_far], [0.6, 0.6], OUTLINE, shade=False, grow=0.35)
    sprite.limb([(-12.6, 6.9), (20.4, 0.6), (22.8, 1.8)], [1.3, 1.3, 1.1], tone(skis, -0.25), shade=False)
    sprite.limb([(hip[0] + 1.0, hip[1] + 0.5), knee_far, (5.0, 10.4)], [3.5, 3.2, 3.0], far)
    sprite.limb([(5.0, 10.4), (5.4, 7.2), (7.8, 6.2)], [2.8, 2.8, 2.2], OUTLINE, shade=False)
    sprite.limb([(chest[0] + 1.2, chest[1] - 0.6), elbow_far, hand_far], [2.9, 2.7, 2.5], sleeve)
    sprite.limb([hand_far], [2.6], OUTLINE, shade=False)
    # The near ski, the near leg and its boot.
    sprite.limb([(-16.0, 7.6), (17.0, 1.3), (19.4, 2.5)], [1.35, 1.35, 1.15], skis, shade=False)
    sprite.limb([hip, knee, (1.5, 10.0)], [3.8, 3.4, 3.1], sprite.pants)
    sprite.limb([(1.4, 9.8), (1.8, 6.6), (4.6, 5.5)], [3.0, 3.0, 2.4], (44, 52, 78), shade=False)
    # The jacket, the head, the near arm and its pole.
    sprite.limb([(hip[0], hip[1] + 1.2), chest], [4.8, 5.0], sprite.jacket, wrap=True)
    sprite.across((hip[0], hip[1] + 1.2), chest)
    sprite.head(neck[0], neck[1], 1)
    sprite.limb([hand, tip], [0.6, 0.6], OUTLINE, shade=False, grow=0.35)
    sprite.limb([(chest[0] - 1.2, chest[1] - 0.6), elbow, hand], [3.2, 2.9, 2.6], sleeve)
    sprite.cuff((chest[0] - 1.2, chest[1] - 0.6), elbow)
    sprite.limb([hand], [2.8], OUTLINE, shade=False)


def sprite_standing(sprite):
    """A skier standing, seen from the front, the poles planted on each side: waiting for a lift."""
    sleeve = tone(sprite.jacket, -0.22)
    for side in (-1.0, 1.0):
        sprite.limb([(side * 11.4, 27.0), (side * 14.0, 0.8)], [0.6, 0.6], OUTLINE, shade=False, grow=0.35)
        sprite.limb([(side * 5.3, 7.0), (side * 7.8, -0.2)], [2.3, 1.7], sprite.skis, shade=False)
        sprite.limb([(side * 3.7, 25.0), (side * 5.0, 9.6)], [4.1, 3.4], sprite.pants)
        sprite.limb([(side * 5.0, 10.0), (side * 5.2, 7.2)], [3.1, 3.1], (44, 52, 78), shade=False)
    sprite.limb([(-3.8, 26.0), (3.8, 26.0), (-5.4, 38.2), (5.4, 38.2)], [5.0, 5.0, 5.0, 5.0], sprite.jacket, wrap=True)
    sprite.chest((-7.0, 33.6), (7.0, 33.6))
    for side in (-1.0, 1.0):
        sprite.limb([(side * 8.9, 38.6), (side * 11.4, 31.5), (side * 11.2, 25.6)], [3.1, 2.8, 2.6], sleeve)
        sprite.cuff((side * 8.9, 38.6), (side * 11.4, 31.5), 0.7)
        sprite.limb([(side * 11.2, 24.6)], [2.8], OUTLINE, shade=False)
    sprite.head(0.0, 42.3, 0)


def sprite_seated(sprite):
    """A skier sitting as on a chairlift, facing right, the skis hanging under the boots."""
    far = tone(sprite.pants, -0.3)
    sleeve = tone(sprite.jacket, -0.22)
    skis = sprite.skis
    sprite.limb([(-5.6, 3.4), (24.4, 6.2), (26.8, 8.0)], [1.3, 1.3, 1.1], tone(skis, -0.25), shade=False)
    sprite.limb([(-3.0, 23.6), (9.4, 24.6), (12.6, 13.4)], [3.6, 3.3, 3.0], far)
    sprite.limb([(12.6, 13.2), (13.0, 10.0), (15.6, 9.2)], [2.8, 2.8, 2.2], OUTLINE, shade=False)
    sprite.limb([(-9.0, 2.6), (21.0, 5.4), (23.4, 7.2)], [1.35, 1.35, 1.15], skis, shade=False)
    sprite.limb([(-4.4, 26.6), (-6.0, 37.6)], [4.9, 5.0], sprite.jacket, wrap=True)
    sprite.across((-4.4, 26.6), (-6.0, 37.6))
    sprite.limb([(-4.0, 22.6), (7.6, 23.2), (9.8, 11.2)], [3.9, 3.5, 3.1], sprite.pants)
    sprite.limb([(9.8, 10.8), (10.2, 7.4), (13.0, 6.6)], [3.0, 3.0, 2.4], (44, 52, 78), shade=False)
    sprite.head(-4.8, 40.4, 1)
    sprite.limb([(-2.0, 32.0), (15.0, 20.0)], [0.6, 0.6], OUTLINE, shade=False, grow=0.35)
    sprite.limb([(-6.0, 37.0), (-2.4, 30.0), (4.2, 27.2)], [3.2, 2.9, 2.6], sleeve)
    sprite.cuff((-6.0, 37.0), (-2.4, 30.0))
    sprite.limb([(4.8, 27.0)], [2.8], OUTLINE, shade=False)


def sprite_board(sprite, points, far=False):
    """Draws a snowboard through points from tail to nose: one wide board, both ends turned up, a pale stripe."""
    color = tone(sprite.skis, -0.25) if far else sprite.skis
    sprite.limb(points, [2.3] * len(points), color, shade=False)
    stripe = tone(color, 0.5 if sum(color) < 520 else -0.28)
    (x0, y0), (x1, y1) = points[1], points[-2]
    sprite.limb([(x0 + (x1 - x0) * 0.42, y0 + (y1 - y0) * 0.42), (x0 + (x1 - x0) * 0.58, y0 + (y1 - y0) * 0.58)],
                [1.0, 1.0], stripe, shade=False, grow=0.0)


def sprite_riding(sprite):
    """A snowboarder going down to the right: sideways on the board, feet apart, knees bent, arms out for balance."""
    far = tone(sprite.pants, -0.3)
    sleeve = tone(sprite.jacket, -0.22)
    boot = (44, 52, 78)
    # The trailing arm, behind the jacket, raised to the back.
    sprite.limb([(-9.4, 34.6), (-15.6, 34.0), (-20.6, 38.0)], [3.0, 2.8, 2.5], sleeve)
    sprite.cuff((-9.4, 34.6), (-15.6, 34.0), 0.9)
    sprite.limb([(-21.4, 38.8)], [2.8], OUTLINE, shade=False)
    # The board under both feet, along the slope.
    sprite_board(sprite, [(-18.4, 9.8), (-15.6, 7.6), (14.4, 1.4), (17.6, 2.4)])
    # The legs, wide apart and bent, the back one darker, and the boots across the board.
    sprite.limb([(-6.4, 22.4), (-13.0, 17.6), (-8.6, 12.4)], [3.9, 3.5, 3.2], far)
    sprite.limb([(-8.6, 12.2), (-8.9, 9.6)], [3.3, 3.4], boot, shade=False)
    sprite.limb([(-0.6, 21.8), (9.4, 16.4), (7.4, 9.2)], [4.0, 3.6, 3.2], sprite.pants)
    sprite.limb([(7.4, 9.0), (7.1, 6.4)], [3.3, 3.4], boot, shade=False)
    # The jacket, open to the viewer and leaning back into the slope, the head turned to the way down, the leading
    # arm low ahead.
    sprite.limb([(-7.0, 23.8), (0.4, 23.0), (-7.4, 35.6), (2.6, 35.0)], [4.8, 4.8, 5.0, 5.0], sprite.jacket, wrap=True)
    sprite.chest((-9.2, 31.4), (4.2, 30.8))
    sprite.head(-0.6, 39.0, 1)
    sprite.limb([(5.4, 33.6), (12.0, 30.2), (18.0, 28.4)], [3.1, 2.8, 2.5], sleeve)
    sprite.cuff((5.4, 33.6), (12.0, 30.2), 0.9)
    sprite.limb([(18.8, 28.0)], [2.8], OUTLINE, shade=False)


def sprite_strapped(sprite):
    """A snowboarder standing, seen from the front, both feet on the board lying across, the hands free."""
    sleeve = tone(sprite.jacket, -0.22)
    sprite_board(sprite, [(-19.0, 3.4), (-16.2, 1.6), (16.2, 1.6), (19.0, 3.4)])
    for side in (-1.0, 1.0):
        sprite.limb([(side * 3.9, 25.0), (side * 8.0, 9.6)], [4.1, 3.4], sprite.pants)
        sprite.limb([(side * 8.0, 9.6), (side * 8.3, 6.0)], [3.2, 3.4], (44, 52, 78), shade=False)
    sprite.limb([(-3.8, 26.0), (3.8, 26.0), (-5.4, 38.2), (5.4, 38.2)], [5.0, 5.0, 5.0, 5.0], sprite.jacket, wrap=True)
    sprite.chest((-7.0, 33.6), (7.0, 33.6))
    for side in (-1.0, 1.0):
        sprite.limb([(side * 8.9, 38.6), (side * 12.6, 32.6), (side * 14.6, 27.4)], [3.1, 2.8, 2.6], sleeve)
        sprite.cuff((side * 8.9, 38.6), (side * 12.6, 32.6), 0.7)
        sprite.limb([(side * 15.0, 26.4)], [2.8], OUTLINE, shade=False)
    sprite.head(0.0, 42.3, 0)


def sprite_lifted(sprite):
    """A snowboarder sitting as on a chairlift, facing right, the board hanging under the boots, the hands free."""
    far = tone(sprite.pants, -0.3)
    sleeve = tone(sprite.jacket, -0.22)
    sprite.limb([(-3.0, 23.6), (9.4, 24.6), (12.6, 13.4)], [3.6, 3.3, 3.0], far)
    sprite.limb([(12.6, 13.2), (13.0, 10.0), (15.6, 9.2)], [2.8, 2.8, 2.2], OUTLINE, shade=False)
    sprite_board(sprite, [(-5.0, -2.6), (-2.4, -1.2), (20.4, 9.4), (22.2, 12.2)])
    sprite.limb([(-4.4, 26.6), (-6.0, 37.6)], [4.9, 5.0], sprite.jacket, wrap=True)
    sprite.across((-4.4, 26.6), (-6.0, 37.6))
    sprite.limb([(-4.0, 22.6), (7.6, 23.2), (9.8, 11.2)], [3.9, 3.5, 3.1], sprite.pants)
    sprite.limb([(9.8, 10.8), (10.2, 7.4), (13.0, 6.6)], [3.0, 3.0, 2.4], (44, 52, 78), shade=False)
    sprite.head(-4.8, 40.4, 1)
    sprite.limb([(-6.0, 37.0), (-3.0, 30.0), (3.4, 26.6)], [3.2, 2.9, 2.6], sleeve)
    sprite.cuff((-6.0, 37.0), (-3.0, 30.0))
    sprite.limb([(4.0, 26.2)], [2.8], OUTLINE, shade=False)


# The poses of the sheet: four of a skier, then four of a snowboarder.
POSES = 8


def picture_skiers(name, seed):
    """The sheet of the skiers and snowboarders of the piste map: four poses of each by eight outfits and a uniform."""
    del name, seed
    outfits = OUTFITS + (INSTRUCTOR,)
    board = Image.new("RGBA", (CELL * POSES, CELL * len(outfits)), (0, 0, 0, 0))
    for row, outfit in enumerate(outfits):
        child = row in CHILDREN
        band = INSTRUCTOR_BAND if outfit is INSTRUCTOR else None
        for column in range(POSES):
            sprite = Sprite(outfit, child, column in (0, 4), band)
            if column < 2:
                sprite_downhill(sprite, column)
            elif column == 2:
                sprite_standing(sprite)
            elif column == 3:
                sprite_seated(sprite)
            elif column < 6:
                sprite_riding(sprite)
            elif column == 6:
                sprite_strapped(sprite)
            else:
                sprite_lifted(sprite)
            board.alpha_composite(sprite.result(), (column * CELL, row * CELL))
    return board


def sprite_stride(sprite, near):
    """A cross-country skier in the diagonal stride, going right on the flat: a leg glides ahead, the other has kicked.

    The arm opposite to the leading leg is ahead, its pole planted, and the other arm has pushed, its pole trailing.
    The near leg leads, or the far one: the two halves of the stride. The clothes are slim, the skis long and thin,
    the poles long, and a bobble hat takes the place of the helmet.
    """
    sleeve = tone(sprite.jacket, -0.22)
    boot = (44, 52, 78)
    hip, chest, neck = (-1.0, 26.6), (6.4, 37.6), (8.8, 40.2)
    # The leg which glides with its ski flat, and the leg which has kicked, the heel up and the tail of the ski off
    # the snow: knee, ankle, boot, ski.
    ahead = ((8.6, 17.0), (7.2, 6.6), ((7.2, 6.4), (7.4, 4.4), (10.2, 3.8)),
             ((-13.0, 1.2), (25.6, 1.2), (28.2, 2.6)))
    behind = ((-7.4, 16.6), (-15.0, 9.6), ((-15.0, 9.4), (-14.2, 6.6), (-11.8, 4.8)),
              ((-29.0, 5.8), (5.0, 1.3), (7.4, 2.2)))
    # The arm ahead and the arm which has pushed: elbow, hand, tip of the pole.
    reach = ((13.6, 32.6), (20.0, 35.0), (13.6, 0.6))
    push = ((-2.6, 32.2), (-10.4, 28.8), (-28.6, 14.4))

    def shift(part):
        """Moves a point, or each point of a part, to the far side of the figure."""
        return (part[0] + 2.0, part[1] + 1.2) if isinstance(part[0], float) else tuple(shift(point) for point in part)

    legs = (ahead, behind) if near else (behind, ahead)
    arms = (push, reach) if near else (reach, push)
    # The far side, a little further and darker: pole, ski, leg, arm.
    knee, ankle, shoe, ski_far = [shift(part) for part in legs[1]]
    elbow, hand, tip = [shift(part) for part in arms[1]]
    sprite.limb([hand, tip], [0.6, 0.6], OUTLINE, shade=False, grow=0.35)
    sprite.limb(ski_far, [0.95, 0.95, 0.8], tone(sprite.skis, -0.25), shade=False)
    sprite.limb([shift(hip), knee, ankle], [2.9, 2.5, 2.2], tone(sprite.pants, -0.38))
    sprite.limb(shoe, [2.2, 2.2, 1.7], OUTLINE, shade=False)
    sprite.limb([(chest[0] + 1.0, chest[1] - 0.4), elbow, hand], [2.4, 2.2, 2.0], tone(sprite.jacket, -0.4))
    sprite.limb([hand], [2.2], OUTLINE, shade=False)
    # The near ski, the near leg and its boot.
    knee, ankle, shoe, ski_near = legs[0]
    sprite.limb(ski_near, [1.0, 1.0, 0.85], sprite.skis, shade=False)
    sprite.limb([hip, knee, ankle], [3.1, 2.7, 2.3], sprite.pants)
    sprite.limb(shoe, [2.4, 2.4, 1.9], boot, shade=False)
    # The jacket, the head under its bobble, the near arm and its pole.
    sprite.limb([(hip[0], hip[1] + 1.0), chest], [3.9, 4.2], sprite.jacket, wrap=True)
    sprite.across((hip[0], hip[1] + 1.0), chest, half=2.0)
    sprite.head(neck[0], neck[1], 1)
    sprite.limb([(neck[0] - 2.2 * sprite.big, neck[1] + 14.4 * sprite.big)], [2.5 * sprite.big],
                tone(sprite.jacket, 0.12), glint=True)
    elbow, hand, tip = arms[0]
    sprite.limb([hand, tip], [0.6, 0.6], OUTLINE, shade=False, grow=0.35)
    sprite.limb([(chest[0] - 1.0, chest[1] - 0.4), elbow, hand], [2.6, 2.4, 2.1], sleeve)
    sprite.cuff((chest[0] - 1.0, chest[1] - 0.4), elbow)
    sprite.limb([hand], [2.3], OUTLINE, shade=False)


# The pictures of the stride of the sheet of the cross-country skiers: its two halves to the right, then to the left.
STRIDES = 4


def picture_nordic(name, seed):
    """The sheet of the cross-country skiers of the piste map: the two halves of the stride, each way, by outfit."""
    del name, seed
    board = Image.new("RGBA", (CELL * STRIDES, CELL * len(OUTFITS)), (0, 0, 0, 0))
    for row, outfit in enumerate(OUTFITS):
        for way in range(2):
            sprites = []
            for half in range(2):
                sprite = Sprite(outfit, row in CHILDREN, way == 1)
                sprite_stride(sprite, half == 0)
                sprites.append(sprite)
            # Both halves are placed as one figure, so that the feet stay where they are from one to the other.
            boxes = [sprite.figure()[1] for sprite in sprites]
            span = (min(box[0] for box in boxes), max(box[2] for box in boxes))
            for half, sprite in enumerate(sprites):
                board.alpha_composite(sprite.result(span), ((way * 2 + half) * CELL, row * CELL))
    return board


PICTURES = (
    ("family", picture_family, 2101),
    ("couple", picture_couple, 2207),
    ("friends", picture_friends, 2303),
    ("alone", picture_alone, 2409),
    ("alone-board", picture_alone_board, 2713),
    ("everyone", picture_everyone, 2511),
    ("skiers", picture_skiers, 2617),
    ("nordic", picture_nordic, 2819),
)


# ----------------------------------------------------------------------------------------------------------------------
# Writing.

def render(job):
    """Draws one picture and returns its name, its mode and its bytes."""
    name, function, seed = job
    image = function(name, seed)
    return name, image.mode, image.size, image.tobytes()


def provenance(folder, names):
    """Writes the provenance record of the folder."""
    files = {}
    for name in names:
        if name == "skiers":
            comment = ("Sprite sheet of the skiers and snowboarders who move on the piste map, cells of 64 by 64 "
                       "pixels, 8 columns of poses by 9 rows of outfits, the last row the instructor of the school in "
                       "a turquoise jacket with a yellow band, drawn by ")
        elif name == "nordic":
            comment = ("Sprite sheet of the cross-country skiers who move on the piste map, cells of 64 by 64 pixels, "
                       "4 columns, the two halves of the diagonal stride going right then the same two going left, "
                       "by 8 rows of outfits, the last two children, drawn by ")
        elif name == "alone-board":
            comment = ("Picture of the visitors of the kind alone who ride a snowboard, shown above their data, "
                       "drawn by ")
        else:
            comment = "Picture of the visitors of the kind " + name + " shown above their data, drawn by "
        files[name + ".png"] = {
            "author": "Byron 3D Games Studio",
            "source": "generated",
            "license": "GPL-3.0-or-later",
            "tools": ["Claude", "Pillow 13.0.0"],
            "comment": comment + SCRIPT,
        }
    record = {"format": "game.provenance", "version": 1, "files": files}
    with open(os.path.join(folder, "provenance.json"), "w", encoding="utf-8", newline="\n") as output:
        json.dump(record, output, indent=2, ensure_ascii=False)
        output.write("\n")


def save(image, path):
    """Writes a picture and returns it as written: a sheet as it is, a portrait with a palette of 256 colors.

    The palette is chosen on the picture and on its vivid pixels counted many times over, so that the clothes keep
    their colors beside the many blues of the snow and of the sky.
    """
    if image.mode == "RGBA":
        image.save(path, "PNG", optimize=True)
    else:
        vivid = [pixel for pixel in image.get_flattened_data() if max(pixel) - min(pixel) > 90 and pixel[0] > pixel[2]]
        study = image
        if vivid:
            accents = Image.new("RGB", (WIDTH, HEIGHT // 3))
            accents.putdata([vivid[i % len(vivid)] for i in range(WIDTH * (HEIGHT // 3))])
            study = Image.new("RGB", (WIDTH, HEIGHT + HEIGHT // 3))
            study.paste(image, (0, 0))
            study.paste(accents, (0, HEIGHT))
        palette = study.quantize(256, Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
        image = image.quantize(256, palette=palette, dither=Image.Dither.NONE)
        image.save(path, "PNG", optimize=True)
        image = image.convert("RGB")
    limit = SHEET_LIMIT if image.mode == "RGBA" else LIMIT
    if os.path.getsize(path) > limit:
        raise ValueError(path + " is heavier than " + str(limit) + " bytes")
    return image


def sheet(path, images):
    """Writes a contact sheet of the pictures, the sheet of the skiers on white snow."""
    columns = 3
    rows = (len(images) + columns - 1) // columns
    board = Image.new("RGB", (columns * (WIDTH + 8) + 8, rows * (HEIGHT + 8) + 8), (24, 30, 46))
    for index, image in enumerate(images):
        place = (8 + (index % columns) * (WIDTH + 8), 8 + (index // columns) * (HEIGHT + 8))
        if image.mode == "RGBA":
            tile = Image.new("RGB", (WIDTH, HEIGHT), (244, 248, 255))
            small = image.resize((image.width * HEIGHT // image.height, HEIGHT), Image.LANCZOS)
            tile.paste(small, ((WIDTH - small.width) // 2, 0), small)
            image = tile
        board.paste(image, place)
    board.save(path, "PNG")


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
            jobs = max(1, min(4, int(arguments.pop(0))))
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
    for name, mode, size, data in done:
        images.append(save(Image.frombytes(mode, size, data), os.path.join(folder, name + ".png")))
    if only is None:
        provenance(folder, [job[0] for job in PICTURES])
    if board:
        sheet(board, images)
    return 0


if __name__ == "__main__":
    sys.exit(main())
