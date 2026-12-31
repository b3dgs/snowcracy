#!/usr/bin/env python3
"""Generates the pictures of what moves in the town seen in isometric view: vehicles, people, lights and birds.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-town-life-pictures.py [--sheet contact-sheet.png]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/life/ the sheets below and the provenance.json of the
folder. --sheet also writes a contact sheet of them over the meadow, over the snow, and darkened with the lights,
outside the resources.

The view, the scale, the light and the colours are those of scripts/generate-town-pictures.py, loaded as a library:
x along the columns of the town goes down to the right of the picture, y along its rows goes up to the right, z up,
and a metre is 9.6 pixels across and 4.8 pixels down along x or y. Everything is modelled in metres and projected,
lit from the upper left, with a soft contact shadow on the ground. Each sheet is truecolor with straight alpha,
transparent around its subjects. Each cell is drawn four times larger and reduced, the colours weighted by their
alpha, and nothing touches the border of its cell. No picture holds a letter, a logo or the livery of a real brand.

A vehicle has 16 headings, one per column: column h drives toward the angle h * 22.5 degrees counted from +x toward
+y on the ground (0 toward the lower right of the picture, 4 the upper right, 8 the upper left, 12 the lower left).
Its lamps are pale in front and red behind.

    cars.png    cells of 80 by 64, the middle of the vehicle on the ground at (40, 40). Rows: 0 a red small hatchback,
                1 a blue estate car with skis on its roof rack, 2 a dark off-road car with a roof box, 3 a yellow
                small hatchback, 4 a green saloon, 5 a silver estate car, each 4.0 by 1.8 metres (the hatchbacks 3.7),
                6 a white delivery van of 4.8 by 1.9 metres, 7 a cyclist on a mountain bike.
    large.png   cells of 144 by 128, the middle on the ground at (72, 80). Rows: 0 the shuttle bus of the resort, 7.5
                by 2.3 metres, 1 a coach of 9.5 by 2.4, 2 an orange snow plough truck of 6.5 by 2.3 with its blade, its
                salt spreader and its beacon, 3 a sleigh drawn by a horse, 6 metres in all, 4 a farm tractor and its
                trailer of hay, 6.5 metres.

A person has 4 headings (0 toward the lower right, 1 the upper right, 2 the upper left, 3 the lower left) of 4 frames
each: the column is heading * 4 + frame.

    people.png  cells of 40 by 48, the feet on the ground at (20, 42), an adult 1.72 metre tall. Rows 0-7 walkers in
                winter clothes (4 an older one with a cane, 5 with a rucksack, 6 with a shopping bag), 8-10 children,
                11-15 skiers who carry their skis on the shoulder and their poles, 16 a ski instructor in red, 17-19
                snowboarders, the board under the arm (17 in olive with an orange board, 18 in teal under a pink
                bonnet with a green board, 19 in yellow with a purple board), 20-21 walkers under an umbrella, 22-23
                walkers in summer clothes, 24 a summer hiker with a rucksack and poles, 25 a dog, 26 a small child on
                a wooden sledge which slides (its rope goes 1.1 metre forward and 0.8 up, to the hand which pulls
                it), 27-30 ice skaters. The frames of these rows are a cycle of steps which loops: 0 the left foot
                ahead, 1 the feet pass, 2 the right foot ahead, 3 the feet pass. Rows 31-32 stand in place and 33-34
                are seated, the seat not painted, 0.45 metre high and 0.38 metre behind the feet; their frames are
                small idle moves (31 and 33 drink, 32 chats and stamps the feet, 34 chats and looks around).

    lights.png  cells of 192 by 128, eight in a row, soft light on transparent, to draw with normal alpha over a
                picture already darkened. Rows 0-1: the beams of two headlamps on the ground for the 16 headings (row
                0 the headings 0 to 7, row 1 the others), the middle of the front bumper on the ground at (96, 64),
                the lamps 0.7 metre above it when they are seen. A beam is 8 metres long, less (down to 6.4) toward
                the sides of the picture, where the cell would cut it. Rows 2-3: the two red rear lamps in the same
                order, the middle of the rear bumper on the ground at (96, 64), nothing where the rear is hidden.
                Row 4, centred at (96, 64): 0 the flash of an orange beacon, 1 the halo of a hand lantern, 2 a white
                puff of smoke or steam of 48 pixels (not a light), 3 a small star which sparkles.
    birds.png   cells of 24 by 16, centred at (12, 8), one row: an alpine chough seen from slightly above which
                flies to the right, its wings up, level, down, level.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: every choice which looks random comes from a hash of its name, and nothing reads a clock.
"""
import importlib.util
import json
import math
import os
import sys

import numpy
from PIL import Image, ImageDraw, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "life")
SCRIPT = "scripts/generate-town-life-pictures.py"
LIBRARY = "generate-town-pictures.py"


def library():
    """Loads the script of the town pictures as a library."""
    spec = importlib.util.spec_from_file_location("town_pictures", os.path.join(HERE, LIBRARY))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


T = library()

PX, PY, PZ, SCALE = T.PX, T.PY, T.PZ, T.SCALE
shade, light, chance, between = T.shade, T.light, T.chance, T.between
# The direction toward the viewer, in metres: what lies further along it hides the rest.
VIEW = (1.0, -1.0, 2.0 * PY / PZ)

# The cells of the sheets and the place of the ground point in each.
CAR_CELL = (80, 64, 40, 40)
LARGE_CELL = (144, 128, 72, 80)
PERSON_CELL = (40, 48, 20, 42)
LIGHT_CELL = (192, 128, 96, 64)
BIRD_CELL = (24, 16, 12, 8)
HEADINGS = 16

TYRE = (30, 30, 36)
HUB = (168, 172, 180)
GLASS = (86, 112, 136)
LAMP_FRONT = (250, 240, 200)
LAMP_REAR = (255, 84, 60)
BUMPER = (58, 60, 68)
SHADOW = (28, 42, 66)
SKINS = ((240, 200, 168), (232, 184, 148), (206, 150, 112), (246, 210, 184))
HAIRS = ((92, 58, 36), (226, 180, 96), (44, 38, 40), (170, 84, 44), (190, 190, 196))
BOOT = (48, 44, 50)
HORSE = (140, 88, 54)
HAY = (226, 190, 96)


# --- The cell and its models ----------------------------------------------------------------------------------------

class Cell(T.Scene):
    """A cell of a sheet, drawn larger: a scene whose ground point is at a given pixel."""

    def __init__(self, size):
        """Creates the empty cell from its width, its height and the place of its ground point."""
        width, height, ax, ay = size
        self.cols = 0
        self.rows = 0
        self.snow = False
        self.night = False
        self.width = width
        self.height = height
        self.anchor = (ax, ay)
        large = (width * SCALE, height * SCALE)
        self.layers = {"main": Image.new("RGBA", large, (0, 0, 0, 0))}
        self.draws = {name: ImageDraw.Draw(image) for name, image in self.layers.items()}
        self.shadow = Image.new("L", large, 0)
        self.shadow_draw = ImageDraw.Draw(self.shadow)
        self.glows = []
        self.spots = []
        self.target = "main"
        self.base = 0.0

    def at(self, x, y, z=0.0):
        """The place of a point in metres from the ground point, on the larger drawing."""
        return ((self.anchor[0] + (x + y) * PX) * SCALE, (self.anchor[1] + (x - y) * PY - z * PZ) * SCALE)

    def ground(self, points):
        """Lays a contact shadow on the ground, a polygon in metres, slightly to the right."""
        self.shadow_draw.polygon([self.at(x + 0.1, y + 0.1) for x, y in points], fill=255)

    def finish(self):
        """The cell as straight RGBA floats, its border checked to be clear."""
        blurred = self.shadow.filter(ImageFilter.GaussianBlur(0.9 * SCALE))
        under = numpy.empty((self.height * SCALE, self.width * SCALE, 4))
        under[..., :3] = SHADOW
        under[..., 3] = numpy.asarray(blurred, dtype=float) * 0.34
        rgba = T.reduce(T.over(numpy.asarray(self.layers["main"], dtype=float), under), SCALE)
        return clear_border(rgba)


def clear_border(rgba):
    """Checks that nothing but the faint end of a shadow reaches the border of a cell, and clears it."""
    edge = max(rgba[0, :, 3].max(), rgba[-1, :, 3].max(), rgba[:, 0, 3].max(), rgba[:, -1, 3].max())
    if edge >= 6.0:
        raise ValueError("a picture touches the border of its cell")
    rgba[0, :, 3] = 0.0
    rgba[-1, :, 3] = 0.0
    rgba[:, 0, 3] = 0.0
    rgba[:, -1, 3] = 0.0
    return rgba


class Frame:
    """The place and the heading of a model: u goes forward, v to its left, z up, in metres."""

    def __init__(self, angle, x=0.0, y=0.0, z=0.0):
        """Creates the frame of a heading in degrees, counted from +x toward +y, at a place."""
        self.angle = angle
        self.cos = math.cos(math.radians(angle))
        self.sin = math.sin(math.radians(angle))
        self.x = x
        self.y = y
        self.z = z
        # How much the front and the left side face the viewer, from -1 to 1.
        self.front = (self.cos - self.sin) / math.sqrt(2.0)
        self.left = (-self.sin - self.cos) / math.sqrt(2.0)

    def at(self, u, v=0.0, z=0.0):
        """The point of the scene for a point of the model."""
        return (self.x + u * self.cos - v * self.sin, self.y + u * self.sin + v * self.cos, self.z + z)

    def moved(self, u, v=0.0, z=0.0):
        """The same heading from another point of the model."""
        x, y, height = self.at(u, v, z)
        return Frame(self.angle, x, y, height)

    def near(self, u, v=0.0, z=0.0):
        """How near the viewer a point of the model is: the order in which overlapping parts are painted."""
        x, y, height = self.at(u, v, z)
        return x - y + 0.3 * height

    def lit(self, nu, nv, nz):
        """The light on a face from its normal in the model."""
        return light(nu * self.cos - nv * self.sin, nu * self.sin + nv * self.cos, nz)

    def seen(self, nu, nv, nz):
        """Whether a face is turned to the viewer, from its normal in the model."""
        return ((nu * self.cos - nv * self.sin) * VIEW[0] + (nu * self.sin + nv * self.cos) * VIEW[1]
                + nz * VIEW[2]) > 1e-6


def prism(cell, frame, profile, v0, v1, color, edges=None, caps=None):
    """Paints a convex outline in (u, z) extruded across the model from v0 to v1, each face lit by its slope.

    edges gives the colour of the face after each point, None for the colour of the body; caps the one of both ends.
    """
    area = sum(a[0] * b[1] - b[0] * a[1] for a, b in zip(profile, profile[1:] + profile[:1]))
    turn = 1.0 if area > 0.0 else -1.0
    for index, (a, b) in enumerate(zip(profile, profile[1:] + profile[:1])):
        nu, nz = (b[1] - a[1]) * turn, -(b[0] - a[0]) * turn
        if frame.seen(nu, 0.0, nz):
            tone = edges[index] if edges and edges[index] is not None else color
            cell.poly([frame.at(a[0], v0, a[1]), frame.at(b[0], v0, b[1]), frame.at(b[0], v1, b[1]),
                       frame.at(a[0], v1, a[1])], shade(tone, frame.lit(nu, 0.0, nz)))
    for v, side in ((v0, -1.0), (v1, 1.0)):
        if frame.seen(0.0, side, 0.0):
            cell.poly([frame.at(u, v, z) for u, z in profile], shade(caps or color, frame.lit(0.0, side, 0.0)))


def block(cell, frame, u0, u1, v0, v1, z0, z1, color, top=None, ends=None, sides=None):
    """Paints a box of the model, its top, its two ends and its sides in other colours if given."""
    prism(cell, frame, [(u0, z0), (u1, z0), (u1, z1), (u0, z1)], v0, v1, color, (None, ends, top, ends), sides)


def on_side(cell, frame, side, v, points, color, alpha=1.0):
    """Paints a flat detail in (u, z) on the left (1) or right (-1) side of the model, if that side is seen."""
    if frame.left * side > 0.02:
        cell.poly([frame.at(u, v * side, z) for u, z in points], shade(color, frame.lit(0.0, side, 0.0)), alpha)


def on_end(cell, frame, end, u, points, color, alpha=1.0, plain=False):
    """Paints a flat detail in (v, z) on the front (1) or rear (-1) plane of the model, if it is seen."""
    if frame.front * end > 0.02:
        cell.poly([frame.at(u, v, z) for v, z in points], color if plain else shade(color, frame.lit(end, 0.0, 0.0)),
                  alpha)


def rect(a0, z0, a1, z1):
    """The corners of a rectangle for a flat detail."""
    return [(a0, z0), (a1, z0), (a1, z1), (a0, z1)]


def ring(frame, u, v, z, radius, steps=20):
    """The points of an upright circle in the plane of the length of the model."""
    return [frame.at(u + radius * math.cos(math.tau * i / steps), v, z + radius * math.sin(math.tau * i / steps))
            for i in range(steps)]


def tread(cell, frame, u, v, radius, wide=0.24):
    """Paints the dark mass of a wheel under a body, its outer face at v."""
    inner = v - math.copysign(wide, v)
    block(cell, frame, u - radius * 0.8, u + radius * 0.8, min(v, inner), max(v, inner), 0.0, radius * 1.7, TYRE)


def wheel(cell, frame, u, v, radius, hub=HUB, wide=0.0):
    """Paints the face of a wheel on its side of the model, if that side is seen, over its width if given."""
    side = 1.0 if v > 0.0 else -1.0
    if frame.left * side <= 0.02:
        return
    if wide > 0.0:
        cell.poly(ring(frame, u, v - side * wide, radius, radius), TYRE)
        cell.poly([frame.at(u, v - side * wide, 0.0), frame.at(u, v, 0.0), frame.at(u, v, radius * 2.0),
                   frame.at(u, v - side * wide, radius * 2.0)], TYRE)
    cell.poly(ring(frame, u, v + side * 0.02, radius, radius), TYRE)
    if hub is not None:
        cell.poly(ring(frame, u, v + side * 0.03, radius, radius * 0.5), shade(hub, frame.lit(0.0, side, 0.0)))


def footprint(cell, frame, u0, u1, half):
    """Lays the contact shadow of a body on the ground."""
    cell.ground([frame.at(u, v)[:2] for u, v in ((u0, -half), (u1, -half), (u1, half), (u0, half))])


def in_order(frame, parts):
    """Runs the painters of parts given with a point of the model, from the furthest to the nearest."""
    for _, _, painter in sorted(((frame.near(*point), index, painter)
                                 for index, (point, painter) in enumerate(parts)), key=lambda item: item[:2]):
        painter()


def lamps(cell, frame, u, half, z0, z1, front=True, wide=0.4):
    """Paints the two lamps of an end of a vehicle: pale in front, red behind."""
    for v in (-half, half):
        on_end(cell, frame, 1.0 if front else -1.0, u, rect(v - wide / 2.0, z0, v + wide / 2.0, z1),
               LAMP_FRONT if front else LAMP_REAR, plain=True)


# --- The cars -------------------------------------------------------------------------------------------------------

def car(cell, frame, color, kind, skis=False):
    """Paints a car of 4.0 by 1.8 metres: a hatchback, an estate car, a saloon or an off-road car."""
    half = 0.9
    low, belt, roof, radius, rear, nose = 0.3, 0.92, 1.46, 0.32, -2.0, 2.0
    if kind == "hatchback":
        rear, nose, roof = -1.85, 1.85, 1.5
        cabin = [(rear + 0.12, belt), (0.8, belt), (0.3, roof), (rear + 0.62, roof)]
    elif kind == "estate":
        cabin = [(rear + 0.05, belt), (0.95, belt), (0.45, roof), (rear + 0.18, roof)]
    elif kind == "saloon":
        cabin = [(rear + 0.55, belt), (0.9, belt), (0.4, roof), (rear + 1.0, roof)]
    else:
        low, belt, roof, radius = 0.42, 1.06, 1.74, 0.4
        cabin = [(rear + 0.05, belt), (0.85, belt), (0.5, roof), (rear + 0.12, roof)]
    axle = nose - 0.75
    footprint(cell, frame, rear + 0.05, nose - 0.05, half - 0.05)
    for u in (rear + 0.75, axle):
        for v in (-half, half):
            tread(cell, frame, u, v, radius)
    body = [(rear, low), (nose, low), (nose, belt - 0.2), (nose - 0.12, belt), (rear, belt)]
    prism(cell, frame, body, -half, half, color)
    on_end(cell, frame, 1.0, nose + 0.01, rect(-0.42, low + 0.24, 0.42, low + 0.42), BUMPER)
    lamps(cell, frame, nose + 0.01, 0.6, low + 0.32, low + 0.5)
    on_end(cell, frame, -1.0, rear - 0.01, rect(-0.42, low + 0.3, 0.42, low + 0.44), BUMPER)
    lamps(cell, frame, rear - 0.012, 0.62, low + 0.3, low + 0.5, False)
    inner = half - 0.12
    prism(cell, frame, cabin, -inner, inner, color, (None, GLASS, None, GLASS), GLASS)
    # The pillars between the windows of each side.
    middle = (cabin[0][0] + cabin[1][0]) / 2.0 - 0.1
    for side in (-1.0, 1.0):
        on_side(cell, frame, side, inner + 0.005, rect(middle - 0.06, belt, middle + 0.06, roof), color)
        if kind in ("estate", "offroad"):
            on_side(cell, frame, side, inner + 0.005, rect(rear + 0.7, belt, rear + 0.8, roof), color)
    top = roof + 0.03
    if kind == "estate" and skis:
        # The roof rack and the skis on it.
        for u in (rear + 0.55, rear + 1.75):
            cell.line([frame.at(u, -inner, top), frame.at(u, inner, top)], 1.0, (52, 54, 62))
        skis = [(v, tone) for v, tone in ((-0.42, (214, 52, 48)), (-0.22, (246, 190, 40)), (0.1, (236, 236, 240)),
                                          (0.3, (60, 160, 96)))]
        for v, tone in sorted(skis, key=lambda item: frame.near(0.0, item[0])):
            cell.line([frame.at(rear + 0.25, v, top + 0.05), frame.at(rear + 2.15, v, top + 0.05)], 1.25, tone)
    if kind == "offroad":
        box = [(rear + 0.5, top), (rear + 2.0, top), (rear + 2.2, top + 0.12), (rear + 2.0, top + 0.3),
               (rear + 0.5, top + 0.3), (rear + 0.38, top + 0.14)]
        prism(cell, frame, box, -0.42, 0.42, (206, 210, 216))
        # The spare wheel on the back.
        on_end(cell, frame, -1.0, rear - 0.02, [(0.3 * math.cos(math.tau * i / 14), 0.82 + 0.3
                                                 * math.sin(math.tau * i / 14)) for i in range(14)], TYRE)
    for u in (rear + 0.75, axle):
        for v in (-half, half):
            wheel(cell, frame, u, v, radius)


def van(cell, frame):
    """Paints a white delivery van of 4.8 by 1.9 metres."""
    half, low, roof = 0.95, 0.32, 1.78
    color = (242, 242, 238)
    footprint(cell, frame, -2.35, 2.35, half - 0.05)
    for u in (-1.5, 1.55):
        for v in (-half, half):
            tread(cell, frame, u, v, 0.36)
    body = [(-2.4, low), (2.4, low), (2.4, 0.94), (2.18, 1.06), (1.62, 1.7), (1.4, roof), (-2.4, roof)]
    prism(cell, frame, body, -half, half, color, (None, None, None, GLASS, None, None, None))
    on_end(cell, frame, 1.0, 2.41, rect(-0.5, low + 0.2, 0.5, low + 0.4), BUMPER)
    lamps(cell, frame, 2.41, 0.66, low + 0.36, low + 0.56)
    on_end(cell, frame, -1.0, -2.41, rect(-0.03, low + 0.15, 0.03, roof - 0.1), (196, 198, 200))
    on_end(cell, frame, -1.0, -2.41, rect(-0.75, 1.12, -0.12, 1.6), GLASS)
    on_end(cell, frame, -1.0, -2.41, rect(0.12, 1.12, 0.75, 1.6), GLASS)
    for v in (-0.8, 0.8):
        on_end(cell, frame, -1.0, -2.41, rect(v - 0.1, 0.7, v + 0.1, 1.08), LAMP_REAR, plain=True)
    for side in (-1.0, 1.0):
        on_side(cell, frame, side, half + 0.005, [(0.75, 1.12), (1.98, 1.12), (1.58, 1.6), (0.75, 1.6)], GLASS)
        on_side(cell, frame, side, half + 0.005, rect(-2.4, low, 2.4, low + 0.16), (176, 180, 186))
        on_side(cell, frame, side, half + 0.005, rect(0.6, low + 0.16, 0.64, roof - 0.12), (204, 206, 208))
        on_side(cell, frame, side, half + 0.005, rect(-0.75, low + 0.16, -0.71, roof - 0.12), (204, 206, 208))
    for u in (-1.5, 1.55):
        for v in (-half, half):
            wheel(cell, frame, u, v, 0.36)


def cyclist(cell, frame):
    """Paints a cyclist on a mountain bike."""
    cell.ground([frame.at(u, v)[:2] for u, v in ((-0.8, -0.12), (0.8, -0.12), (0.8, 0.12), (-0.8, 0.12))])
    paint = (40, 150, 180)
    dark = (40, 40, 48)

    def bike():
        for u in (-0.53, 0.53):
            circle = ring(frame, u, 0.0, 0.35, 0.33, 18)
            cell.line(circle + circle[:1], 1.25, dark)
        cell.line([frame.at(-0.53, 0.0, 0.35), frame.at(-0.12, 0.0, 0.9), frame.at(0.36, 0.0, 0.86),
                   frame.at(-0.05, 0.0, 0.32), frame.at(-0.53, 0.0, 0.35)], 1.1, paint)
        cell.line([frame.at(-0.12, 0.0, 0.9), frame.at(-0.05, 0.0, 0.32)], 1.1, paint)
        cell.line([frame.at(0.53, 0.0, 0.35), frame.at(0.36, 0.0, 0.86), frame.at(0.34, 0.0, 1.02)], 1.1,
                  (150, 154, 160))
        cell.line([frame.at(0.36, -0.26, 1.03), frame.at(0.36, 0.26, 1.03)], 1.0, dark)
        cell.line([frame.at(-0.24, 0.0, 0.95), frame.at(-0.02, 0.0, 0.95)], 1.4, dark)
    look = {"jacket": (240, 120, 40), "trousers": (44, 48, 66), "skin": SKINS[0], "hair": HAIRS[0],
            "hat": ("helmet", (236, 236, 240), None), "boots": BOOT, "gloves": dark}
    pose = {"hip": (-0.14, 0.98), "chest": (0.2, 1.4), "head": (0.31, 0.0, 1.62),
            "feet": {"L": (0.08, 0.11, 0.2), "R": (-0.14, -0.11, 0.46)},
            "hands": {"L": (0.36, 0.22, 1.05), "R": (0.36, -0.22, 1.05)}}
    in_order(frame, [((0.0, 0.0, 0.5), bike)])
    figure(cell, frame, pose, look, shadow=False)


CARS = (
    ("hatchback", (196, 44, 42)),
    ("estate-skis", (42, 74, 140)),
    ("offroad", (52, 54, 62)),
    ("hatchback", (222, 170, 60)),
    ("saloon", (64, 132, 96)),
    ("estate", (150, 158, 168)),
)


def sheet_cars():
    """The sheet of the cars, the van and the cyclist."""
    rows = []
    for kind, color in CARS:
        rows.append(lambda cell, frame, kind=kind, color=color: car(cell, frame, color, kind.split("-")[0],
                                                                    kind.endswith("skis")))
    rows.append(van)
    rows.append(cyclist)
    return turning(CAR_CELL, rows)


def turning(size, rows):
    """A sheet of models seen at the 16 headings, one model for each row."""
    width, height = size[0], size[1]
    out = numpy.zeros((len(rows) * height, HEADINGS * width, 4))
    for row, painter in enumerate(rows):
        for heading in range(HEADINGS):
            cell = Cell(size)
            painter(cell, Frame(heading * 360.0 / HEADINGS))
            out[row * height:(row + 1) * height, heading * width:(heading + 1) * width] = T.bleed(cell.finish())
    return out


# --- The large vehicles ---------------------------------------------------------------------------------------------

def coachwork(cell, frame, length, half, low, roof, body, band, trim, top, axles, door, unit=None):
    """Paints a bus or a coach: a long body under a band of windows, a windscreen, a door on its right side."""
    rear, nose = -length / 2.0, length / 2.0
    footprint(cell, frame, rear + 0.05, nose - 0.05, half - 0.05)
    for u in axles:
        for v in (-half, half):
            tread(cell, frame, u, v, 0.46, 0.3)
    sill = low + 0.95
    glass = (52, 62, 84)
    shell = [(rear, low), (nose, low), (nose, sill + 0.15), (nose - 0.22, roof - 0.12), (nose - 0.4, roof),
             (rear + 0.12, roof), (rear, roof - 0.15)]
    prism(cell, frame, shell, -half, half, body, (None, None, None, None, top, None, None))
    for side in (-1.0, 1.0):
        v = half + 0.005
        on_side(cell, frame, side, v, rect(rear, low, nose, low + 0.6), band)
        on_side(cell, frame, side, v, rect(rear, low + 0.6, nose, low + 0.74), trim)
        on_side(cell, frame, side, v, rect(rear + 0.3, sill + 0.2, nose - 0.45, roof - 0.3), glass)
        count = int((length - 1.2) / 1.15)
        for i in range(1, count):
            u = rear + 0.3 + i * (length - 0.75) / count
            on_side(cell, frame, side, v + 0.005, rect(u - 0.05, sill + 0.2, u + 0.05, roof - 0.3), body)
    on_side(cell, frame, -1.0, half + 0.012, rect(door - 0.45, low + 0.12, door + 0.45, roof - 0.3), glass)
    on_side(cell, frame, -1.0, half + 0.016, rect(door - 0.03, low + 0.12, door + 0.03, roof - 0.3), body)
    # The windscreen and the lamps in front, the rear window and the red lamps behind.
    cell_front = [(-half + 0.14, sill - 0.05), (half - 0.14, sill - 0.05), (half - 0.14, roof - 0.42),
                  (-half + 0.14, roof - 0.42)]
    if frame.front > 0.02:
        lean = lambda z: nose + 0.01 - max(0.0, (z - sill - 0.15)) * 0.22 / (roof - 0.12 - sill - 0.15)
        cell.poly([frame.at(lean(z), v, z) for v, z in cell_front], shade((60, 74, 98), frame.lit(1.0, 0.0, 0.2)))
    on_end(cell, frame, 1.0, nose + 0.01, rect(-half, low, half, low + 0.6), band)
    on_end(cell, frame, 1.0, nose + 0.012, rect(-half + 0.1, low + 0.02, half - 0.1, low + 0.2), BUMPER)
    lamps(cell, frame, nose + 0.014, half - 0.42, low + 0.26, low + 0.5, True, 0.44)
    on_end(cell, frame, -1.0, rear - 0.01, rect(-half, low, half, low + 0.6), band)
    on_end(cell, frame, -1.0, rear - 0.01, rect(-half + 0.2, sill + 0.35, half - 0.2, roof - 0.5), glass)
    lamps(cell, frame, rear - 0.014, half - 0.3, low + 0.7, low + 1.05, False, 0.3)
    if unit is not None:
        block(cell, frame, unit[0], unit[1], -half + 0.5, half - 0.5, roof, roof + 0.2, (206, 208, 212))
    for u in axles:
        for v in (-half, half):
            wheel(cell, frame, u, v, 0.46, (196, 198, 204))


def shuttle(cell, frame):
    """Paints the shuttle bus of the resort, 7.5 by 2.3 metres, sunny yellow over teal."""
    coachwork(cell, frame, 7.5, 1.15, 0.4, 2.95, (250, 196, 52), (36, 150, 160), (250, 246, 236), (250, 246, 236),
              (-2.2, 2.3), 2.95)


def coach(cell, frame):
    """Paints a white coach of 9.5 by 2.4 metres with a blue band."""
    coachwork(cell, frame, 9.5, 1.2, 0.45, 3.2, (244, 244, 240), (40, 104, 190), (54, 140, 240), (226, 228, 230),
              (-3.1, -2.1, 2.85), 3.8, (-2.2, 0.4))


def plough(cell, frame):
    """Paints an orange snow plough truck of 6.5 by 2.3 metres: its blade, its cab, its salt spreader, its beacon."""
    orange = (238, 122, 36)
    steel = (128, 134, 144)
    half = 1.15
    footprint(cell, frame, -3.2, 2.5, half - 0.05)
    footprint(cell, frame, 2.6, 3.2, 1.4)
    for u in (-1.5, 1.7):
        for v in (-half, half):
            tread(cell, frame, u, v, 0.5, 0.34)

    def blade():
        block(cell, frame, 2.4, 2.8, -0.45, 0.45, 0.3, 0.75, (60, 62, 70))
        prism(cell, frame, [(2.72, 0.06), (3.05, 0.06), (3.25, 0.5), (3.22, 1.12), (3.02, 1.18)], -1.5, 1.5,
              (244, 200, 60), ((90, 92, 100), None, None, (250, 226, 120), (176, 132, 40)))
        for v in (-1.1, -0.4, 0.4, 1.1):
            on_end(cell, frame, -1.0, 2.86, rect(v - 0.04, 0.2, v + 0.04, 1.0), (120, 96, 40))

    def cab():
        block(cell, frame, 1.05, 2.42, -0.5, 0.5, 0.45, 0.6, (60, 62, 70))
        prism(cell, frame, [(1.05, 0.55), (2.42, 0.55), (2.42, 1.5), (2.22, 2.5), (2.05, 2.58), (1.05, 2.58)],
              -half, half, orange, (None, None, GLASS, None, None, None))
        on_end(cell, frame, 1.0, 2.43, rect(-half, 0.55, half, 0.8), BUMPER)
        on_end(cell, frame, 1.0, 2.43, rect(-0.6, 0.95, 0.6, 1.4), (70, 72, 80))
        lamps(cell, frame, 2.44, 0.82, 1.0, 1.25)
        for side in (-1.0, 1.0):
            on_side(cell, frame, side, half + 0.005, [(1.45, 1.6), (2.3, 1.6), (2.14, 2.38), (1.45, 2.38)], GLASS)
            on_side(cell, frame, side, half + 0.005, rect(1.05, 0.55, 2.42, 0.72), (60, 62, 70))
        cell.cylinder(*frame.at(1.6, 0.0, 2.58), frame.z + 2.86, 0.15, (255, 170, 40), top=(255, 214, 120), steps=8)

    def hopper():
        block(cell, frame, -3.0, 1.0, -0.55, 0.55, 0.5, 0.95, (60, 62, 70))
        block(cell, frame, -2.7, 0.95, -0.9, 0.9, 0.95, 1.5, steel)
        block(cell, frame, -2.7, 0.95, -half, half, 1.5, 2.2, orange, top=(246, 246, 240))
        for side in (-1.0, 1.0):
            for u in (-1.9, -0.9, 0.1):
                on_side(cell, frame, side, half + 0.005, rect(u - 0.05, 1.5, u + 0.05, 2.2), shade(orange, 0.8))
        on_end(cell, frame, -1.0, -2.71, rect(-0.9, 0.95, 0.9, 1.5), steel)

    def spreader():
        block(cell, frame, -3.2, -2.7, -0.3, 0.3, 0.55, 1.35, (86, 90, 100))
        for v in (-0.7, 0.7):
            on_end(cell, frame, -1.0, -2.72, rect(v - 0.14, 0.62, v + 0.14, 0.86), LAMP_REAR, plain=True)
        disc = [frame.at(-2.98 + 0.4 * math.cos(math.tau * i / 16), 0.4 * math.sin(math.tau * i / 16), 0.42)
                for i in range(16)]
        cell.poly(disc, (176, 180, 188))
    in_order(frame, [((-2.95, 0.0, 0.0), spreader), ((-0.9, 0.0, 0.0), hopper), ((1.7, 0.0, 0.0), cab),
                     ((3.0, 0.0, 0.0), blade)])
    for u in (-1.5, 1.7):
        for v in (-half, half):
            wheel(cell, frame, u, v, 0.5, (214, 150, 60))


def horse(cell, frame, stride):
    """Paints a brown horse in harness, its middle at the origin of the frame."""
    dark = (74, 46, 34)
    cell.ground([frame.at(u, v)[:2] for u, v in ((-0.8, -0.22), (0.9, -0.22), (0.9, 0.22), (-0.8, 0.22))])
    legs = []
    for index, (u, v) in enumerate(((-0.6, 0.16), (-0.6, -0.16), (0.6, 0.16), (0.6, -0.16))):
        swing = stride * (0.22 if index in (0, 3) else -0.22)

        def leg(u=u, v=v, swing=swing):
            cell.line([frame.at(u, v, 1.0), frame.at(u + swing * 0.3 + 0.04, v, 0.52), frame.at(u + swing, v, 0.06)],
                      1.7, shade(HORSE, 0.86 if frame.left * v < 0 else 1.0))
            cell.line([frame.at(u + swing * 0.75, v, 0.22), frame.at(u + swing, v, 0.05)], 1.9, dark)
        legs.append(((u, v, 0.0), leg))

    def tail():
        cell.line([frame.at(-0.84, 0.0, 1.5), frame.at(-1.0, 0.0, 1.3), frame.at(-1.05, 0.0, 0.75)], 2.2, dark)

    def body():
        prism(cell, frame, [(-0.82, 0.98), (0.72, 0.95), (0.86, 1.2), (0.74, 1.56), (-0.66, 1.58), (-0.86, 1.36)],
              -0.27, 0.27, HORSE)
        block(cell, frame, -0.3, 0.2, -0.285, 0.285, 1.3, 1.6, (190, 44, 44), top=(206, 52, 50))
        block(cell, frame, 0.52, 0.64, -0.3, 0.3, 1.0, 1.62, (60, 44, 40))
        for side in (-1.0, 1.0):
            for u in (-0.2, -0.05, 0.1):
                if frame.left * side > 0.02:
                    cell.dot(frame.at(u, 0.3 * side, 1.34), 0.6, (250, 214, 90))

    def neck():
        prism(cell, frame, [(0.5, 1.3), (0.86, 1.14), (1.27, 1.84), (1.02, 2.02)], -0.16, 0.16, HORSE)
        cell.line([frame.at(0.6, 0.0, 1.58), frame.at(1.0, 0.0, 2.06)], 1.8, dark)

    def head():
        prism(cell, frame, [(0.96, 1.96), (1.1, 1.72), (1.42, 1.52), (1.56, 1.66), (1.22, 2.08)], -0.12, 0.12,
              shade(HORSE, 1.06))
        for v in (-0.09, 0.09):
            cell.line([frame.at(1.06, v, 2.04), frame.at(1.02, v, 2.2)], 1.1, dark)
        cell.line([frame.at(1.44, -0.125, 1.6), frame.at(1.44, 0.125, 1.6)], 1.0, (60, 44, 40))
    in_order(frame, legs + [((-0.95, 0.0, 0.2), tail), ((0.0, 0.0, 0.3), body), ((0.9, 0.0, 0.5), neck),
                            ((1.3, 0.0, 0.7), head)])


def sleigh(cell, frame):
    """Paints a sleigh drawn by a horse: a coachman, two passengers under a red blanket, 6 metres in all."""
    green = (36, 96, 78)
    trim = (238, 214, 150)
    iron = (58, 52, 58)
    wide = 0.62
    footprint(cell, frame, -2.95, -0.6, wide)

    def runner(v):
        return lambda: cell.line([frame.at(-3.0, v, 0.32), frame.at(-2.9, v, 0.05), frame.at(-0.95, v, 0.05),
                                  frame.at(-0.62, v, 0.3), frame.at(-0.5, v, 0.72)], 1.3, iron)

    def panel(v):
        def paint():
            side = 1.0 if v > 0 else -1.0
            block(cell, frame, -2.9, -0.95, min(v, v - side * 0.06), max(v, v - side * 0.06), 0.28, 0.86, green)
            on_side(cell, frame, side, abs(v) + 0.005, rect(-2.9, 0.78, -0.95, 0.86), trim)
        return paint

    def back():
        block(cell, frame, -2.92, -2.78, -wide, wide, 0.28, 1.36, green, top=trim)

    def rider(u, v, look, hands):
        def paint():
            pose = {"hip": (-0.02, 0.12), "chest": (0.0, 0.62), "head": (0.02, 0.0, 0.86),
                    "feet": {"L": (0.4, 0.09, -0.18), "R": (0.4, -0.09, -0.18)}, "hands": hands}
            figure(cell, frame.moved(u, v, 0.86), pose, look, shadow=False, legs=False)
        return paint

    def blanket():
        prism(cell, frame, [(-2.5, 0.8), (-1.72, 0.8), (-1.72, 1.02), (-1.9, 1.14), (-2.5, 1.1)], -wide + 0.07,
              wide - 0.07, (200, 44, 44))

    def seat():
        block(cell, frame, -1.66, -1.2, -wide, wide, 0.28, 1.0, green, top=shade(green, 0.8))

    def dash():
        prism(cell, frame, [(-1.0, 0.28), (-0.82, 0.28), (-0.7, 0.9), (-0.84, 1.08), (-1.0, 1.0)], -wide, wide, green,
              (None, None, None, trim, None))

    def shaft(v):
        return lambda: cell.line([frame.at(-0.8, v, 0.6), frame.at(0.3, v, 0.95), frame.at(1.9, v, 1.12)], 1.1,
                                 (120, 84, 56))
    looks = (dict(LOOKS[2], hat=("bonnet", (236, 236, 240), (214, 52, 48))), dict(LOOKS[1]),
             dict(LOOKS[3], jacket=(60, 50, 54), hat=("cap", (40, 40, 48), None), scarf=(214, 52, 48)))
    rest = {"L": (0.2, 0.16, 0.3), "R": (0.2, -0.16, 0.3)}
    reins = {"L": (0.34, 0.12, 0.4), "R": (0.34, -0.12, 0.4)}
    riders = [((-2.5, 0.27, 0.6), rider(-2.5, 0.27, looks[0], rest)),
              ((-2.5, -0.27, 0.6), rider(-2.5, -0.27, looks[1], rest)), ((-2.05, 0.0, 0.6), blanket),
              ((-1.45, 0.0, 0.5), seat), ((-1.38, 0.0, 0.7), rider(-1.4, 0.0, looks[2], reins)),
              ((-0.9, 0.0, 0.6), dash)]
    far, near = (wide, -wide) if frame.left < 0 else (-wide, wide)

    def carriage():
        runner(far)()
        block(cell, frame, -2.9, -0.95, -wide, wide, 0.2, 0.3, shade(green, 0.7))
        panel(far)()
        in_order(frame, [((-2.85, 0.0, 0.6), back)] + riders)
        panel(near)()
        runner(near)()

    def team():
        shaft(far * 0.6)()
        horse(cell, frame.moved(1.45), 1.0)
        shaft(near * 0.6)()
        cell.line([frame.at(-1.02, near * 0.2, 1.28), frame.at(0.9, near * 0.3, 1.52),
                   frame.at(2.5, near * 0.14, 1.75)], 0.6, (60, 44, 40))
    in_order(frame, [((-1.8, 0.0, 0.0), carriage), ((1.45, 0.0, 0.0), team)])


def tractor(cell, frame):
    """Paints a farm tractor and its small trailer of hay, 6.5 metres in all."""
    paint = (44, 132, 150)
    cream = (240, 226, 190)
    dark = (56, 58, 66)
    wood = (150, 104, 66)
    footprint(cell, frame, 0.1, 3.2, 0.8)
    footprint(cell, frame, -3.2, -0.7, 0.95)

    def big(v):
        return lambda: (wheel(cell, frame, 0.75, v, 0.78, cream, 0.42) if frame.left * v > 0.02
                        else tread(cell, frame, 0.75, v, 0.78, 0.42))

    def small(v):
        return lambda: (wheel(cell, frame, 2.65, v, 0.45, cream, 0.26) if frame.left * v > 0.02
                        else tread(cell, frame, 2.65, v, 0.45, 0.26))

    def post(u, v):
        return lambda: cell.line([frame.at(u, v, 1.3), frame.at(u, v, 2.5)], 1.2, dark)

    def driver():
        look = dict(LOOKS[5], jacket=(70, 110, 60), hat=("cap", (150, 60, 50), None))
        pose = {"hip": (-0.02, 0.1), "chest": (0.04, 0.6), "head": (0.07, 0.0, 0.84),
                "feet": {"L": (0.45, 0.1, -0.3), "R": (0.45, -0.1, -0.3)},
                "hands": {"L": (0.42, 0.14, 0.42), "R": (0.42, -0.14, 0.42)}}
        figure(cell, frame.moved(0.75, 0.0, 1.38), pose, look, shadow=False)

    def chassis():
        block(cell, frame, 0.3, 3.0, -0.3, 0.3, 0.5, 1.0, dark)
        block(cell, frame, 0.35, 1.3, -0.5, 0.5, 1.0, 1.3, paint)

    def hood():
        prism(cell, frame, [(1.3, 0.95), (3.2, 0.95), (3.2, 1.55), (3.05, 1.68), (1.3, 1.72)], -0.36, 0.36, paint)
        on_end(cell, frame, 1.0, 3.21, rect(-0.24, 1.02, 0.24, 1.5), dark)
        lamps(cell, frame, 3.22, 0.27, 1.34, 1.52, True, 0.14)
        cell.line([frame.at(2.3, -0.2, 1.7), frame.at(2.3, -0.2, 2.4)], 1.3, dark)

    def cab():
        far, near = (0.52, -0.52) if frame.left < 0 else (-0.52, 0.52)
        in_order(frame, [((0.3, far, 1.5), post(0.3, far)), ((1.25, far, 1.5), post(1.25, far)),
                         ((0.75, 0.0, 1.5), driver), ((1.3, 0.0, 1.5),
                                                      lambda: cell.line([frame.at(1.3, 0.0, 1.5),
                                                                         frame.at(1.14, 0.0, 1.86)], 1.2, dark)),
                         ((0.3, near, 1.5), post(0.3, near)), ((1.25, near, 1.5), post(1.25, near))])
        block(cell, frame, 0.15, 1.4, -0.62, 0.62, 2.5, 2.62, cream)
        for v in (-0.5, 0.5):
            on_end(cell, frame, -1.0, 0.29, rect(v - 0.1, 1.05, v + 0.1, 1.25), LAMP_REAR, plain=True)

    def machine():
        far, near = (0.85, -0.85) if frame.left < 0 else (-0.85, 0.85)
        big(far)()
        small(far * 0.82)()
        in_order(frame, [((0.8, 0.0, 0.0), lambda: (chassis(), cab())), ((2.3, 0.0, 0.0), hood)])
        small(near * 0.82)()
        big(near)()

    def trailer():
        far, near = (1.0, -1.0) if frame.left < 0 else (-1.0, 1.0)
        tread(cell, frame, -2.0, far, 0.42, 0.24)
        cell.line([frame.at(-0.7, 0.0, 0.72), frame.at(0.3, 0.0, 0.62)], 1.4, dark)
        block(cell, frame, -3.2, -0.7, -0.95, 0.95, 0.68, 0.84, wood)
        block(cell, frame, -3.2, -0.7, -0.95, 0.95, 0.84, 1.18, shade(wood, 1.1), top=HAY)
        for side in (-1.0, 1.0):
            for u in (-2.6, -1.95, -1.3):
                on_side(cell, frame, side, 0.955, rect(u - 0.04, 0.84, u + 0.04, 1.18), shade(wood, 0.8))
        prism(cell, frame, [(-3.1, 1.18), (-0.8, 1.18), (-0.86, 1.72), (-1.0, 1.84), (-2.9, 1.84), (-3.04, 1.72)],
              -0.86, 0.86, HAY)
        prism(cell, frame, [(-2.7, 1.84), (-1.25, 1.84), (-1.32, 2.2), (-1.45, 2.3), (-2.5, 2.3), (-2.63, 2.2)],
              -0.6, 0.6, shade(HAY, 1.04))
        for index in range(7):
            u = between(-2.9, -1.0, "straw-u", index)
            z = between(1.25, 1.75, "straw-z", index)
            for side in (-1.0, 1.0):
                if frame.left * side > 0.02:
                    cell.line([frame.at(u, 0.865 * side, z), frame.at(u + 0.3, 0.865 * side, z + 0.03)], 0.6,
                              shade(HAY, 0.78))
        wheel(cell, frame, -2.0, near, 0.42, cream, 0.24)
    in_order(frame, [((-1.95, 0.0, 0.0), trailer), ((1.6, 0.0, 0.0), machine)])


def sheet_large():
    """The sheet of the bus, the coach, the snow plough, the sleigh and the tractor."""
    return turning(LARGE_CELL, (shuttle, coach, plough, sleigh, tractor))


# --- The people -----------------------------------------------------------------------------------------------------

def bend(start, end, reach, forward):
    """The middle joint of a limb of two equal bones between two points of (u, v, z), bent forward or backward."""
    mu, mv, mz = (start[0] + end[0]) / 2.0, (start[1] + end[1]) / 2.0, (start[2] + end[2]) / 2.0
    du, dz = end[0] - start[0], end[2] - start[2]
    span = math.hypot(du, dz)
    out = math.sqrt(max(0.0, reach * reach - span * span / 4.0))
    if span < 1e-6:
        return (mu + out * forward, mv, mz)
    # The normal of the limb in the plane of the stride, turned toward the front.
    nu, nz = -dz / span, du / span
    if nu * forward < 0.0:
        nu, nz = -nu, -nz
    return (mu + nu * out, mv, mz + nz * out)


def figure(cell, frame, pose, look, size=1.0, gear=(), shadow=True, legs=True):
    """Paints a person from the joints of a pose, in metres for an adult, and the clothes of a look.

    The pose gives the hip and the chest as (u, z), the head as (u, v, z), the feet and the hands as (u, v, z) for
    "L" and "R". The gear is a list of functions which return more parts, each a point of the body and a painter.
    """
    thick = size ** 0.8

    def place(u, v, z):
        return frame.at(u * size, v * size, z * size)

    def near(u, v, z):
        return frame.near(u * size, v * size, z * size)
    hip_u, hip_z = pose["hip"]
    chest_u, chest_z = pose["chest"]
    parts = []
    if shadow:
        feet = pose["feet"]
        middle = ((feet["L"][0] + feet["R"][0]) / 2.0 * size, 0.0)
        cell.ground([frame.at(middle[0] + 0.26 * size * math.cos(math.tau * i / 12),
                              0.2 * size * math.sin(math.tau * i / 12))[:2] for i in range(12)])
    jacket = look["jacket"]
    trousers = look["trousers"]
    skin = look["skin"]
    for name, side in (("L", 1.0), ("R", -1.0)):
        lit = frame.left * side > 0.0
        # A leg: the thigh, the shin, the boot.
        if legs:
            hip = (hip_u, 0.09 * side, hip_z)
            foot = pose["feet"][name]
            knee = bend(hip, (foot[0], hip[1], foot[2] + 0.06), 0.43, 1.0)
            tone = shade(trousers, 1.0 if lit else 0.84)
            bare = look.get("legs") in ("short", "skirt")

            def leg(hip=hip, knee=knee, foot=foot, tone=tone, bare=bare, lit=lit):
                low = shade(skin, 1.0 if lit else 0.88) if bare else tone
                cell.line([place(*knee), place(foot[0], foot[1], foot[2] + 0.07)], 1.9 * thick, low)
                cell.line([place(*hip), place(*knee)], 2.1 * thick, tone)
                boots = look.get("boots", BOOT)
                cell.line([place(foot[0] - 0.02, foot[1], foot[2] + 0.05), place(foot[0] + 0.12, foot[1],
                                                                                foot[2] + 0.04)],
                          look.get("boot", 1.7) * thick, boots)
                if look.get("skates"):
                    cell.line([place(foot[0] - 0.1, foot[1], foot[2]), place(foot[0] + 0.2, foot[1], foot[2])], 0.7,
                              (226, 232, 240))
            parts.append((near(knee[0], knee[1], 0.3) - 0.35, leg))
        # An arm: the sleeve and the hand.
        shoulder = (chest_u, 0.21 * side, chest_z + 0.02)
        hand = pose["hands"][name]
        elbow = pose.get("elbows", {}).get(name) or bend(shoulder, hand, 0.3, -1.0)
        tone = shade(jacket, 0.9 if lit else 0.76)
        short = look.get("sleeves") == "short"

        def arm(shoulder=shoulder, elbow=elbow, hand=hand, tone=tone, short=short, lit=lit):
            low = shade(skin, 1.0 if lit else 0.88) if short else tone
            cell.line([place(*elbow), place(*hand)], 1.6 * thick, low)
            cell.line([place(*shoulder), place(*elbow)], 1.75 * thick, tone)
            cell.dot(place(*hand), 0.95 * thick, look.get("gloves") or skin)
        parts.append((near(elbow[0], elbow[1], 1.0) + (0.12 if frame.left * side > 0 else -0.12), arm))

    def torso():
        low = hip_z - (0.2 if look.get("coat") else 0.05)
        cell.line([place(hip_u, 0.0, low), place(chest_u, 0.0, chest_z - 0.03)], 4.6 * thick, jacket)
        if look.get("legs") == "skirt":
            cell.line([place(hip_u, 0.0, hip_z - 0.3), place(hip_u, 0.0, hip_z)], 4.4 * thick, trousers)
        if look.get("band"):
            cell.line([place(chest_u, 0.0, chest_z - 0.2), place(chest_u, 0.0, chest_z - 0.02)], 4.7 * thick,
                      look["band"])
    parts.append((near((hip_u + chest_u) / 2.0, 0.0, 1.0), torso))
    head_u, head_v, head_z = pose["head"]
    parts.append((near(head_u, head_v, head_z) + 0.5, lambda: head(cell, frame, place(head_u, head_v, head_z),
                                                                   place(chest_u, 0.0, chest_z + 0.1), look, thick)))
    for item in gear:
        for point, painter in item(cell, frame, pose, place, thick):
            parts.append((near(*point[:3]) + (point[3] if len(point) > 3 else 0.0), painter))
    for _, _, painter in sorted(((key, index, painter) for index, (key, painter) in enumerate(parts)),
                                key=lambda item: item[:2]):
        painter()


def head(cell, frame, point, neck, look, thick):
    """Paints a head: the hair, the face when it is turned to the viewer, a scarf, and a hat of some kind."""
    radius = 2.3 * thick
    # The way the face looks on the picture, in pixels for the radius of the head.
    fx = (frame.cos + frame.sin) * PX * 0.06 * thick
    fy = (frame.cos - frame.sin) * PY * 0.06 * thick
    faced = frame.front > 0.05
    skin = look["skin"]
    hair = look["hair"]
    kind, color, more = look.get("hat", ("none", None, None))
    if look.get("scarf"):
        cell.trace(neck, ((-1.7 * thick, 0.3), (1.7 * thick, 0.3)), 1.7 * thick, look["scarf"])
        if faced:
            cell.trace(neck, ((fx * 1.2, 0.6), (fx * 1.6, 3.4 * thick)), 1.3 * thick, shade(look["scarf"], 0.86))
    if look.get("long"):
        cell.trace(point, ((-fx * 1.2, 0.0), (-fx * 1.6, 3.6 * thick)), 3.0 * thick, hair)
    cell.oval(point, radius, radius, hair, dx=-fx * 0.5, dy=-fy * 0.5)
    if faced:
        cell.oval(point, radius * 0.92, radius * 0.92, skin, dx=fx * 0.5, dy=fy * 0.5 + 0.15)
        for side in (-1.0, 1.0):
            cell.oval(point, 0.36 * thick, 0.42 * thick, (70, 50, 46), 0.75, dx=fx * 1.3 + side * 0.85 * thick
                      * (1.0 if fx * side < 0 else 0.55), dy=fy * 0.5 - 0.1)
    else:
        cell.oval(point, radius * 0.6, radius * 0.45, skin, dy=radius * 0.72)
        cell.oval(point, radius, radius, hair, dy=-0.2)

    def cap(drop, grow=1.1):
        r = radius * grow
        return [(r * math.cos(math.pi + i / 10.0 * math.pi) - fx * 0.3, r * drop + r
                 * math.sin(math.pi + i / 10.0 * math.pi) * (1.0 + drop)) for i in range(11)]
    if kind == "bonnet":
        cell.sprite(point, cap(-0.3 if faced else 0.42), color)
        cell.trace(point, ((-radius * 0.95, radius * (-0.3 if faced else 0.42)),
                           (radius * 0.95, radius * (-0.3 if faced else 0.42))), 0.9 * thick, shade(color, 0.8))
        if more:
            cell.oval(point, 1.05 * thick, 1.05 * thick, more, dy=-radius * 1.15)
    elif kind == "helmet":
        cell.sprite(point, cap(-0.28 if faced else 0.7, 1.16), color)
        if faced:
            cell.trace(point, ((-radius * 0.7 + fx, -radius * 0.08), (radius * 0.7 + fx, -radius * 0.08)),
                       1.3 * thick, more or (60, 50, 70))
        else:
            cell.trace(point, ((-radius * 1.05, radius * 0.2), (radius * 1.05, radius * 0.2)), 0.9 * thick,
                       more or (60, 50, 70))
    elif kind == "cap":
        cell.sprite(point, cap(-0.3 if faced else 0.3), color)
        cell.trace(point, ((fx * 0.5, -radius * 0.35), (fx * 3.4, fy * 2.6 - radius * 0.35)), 1.3 * thick,
                   shade(color, 0.86))
    elif kind == "sunhat":
        cell.oval(point, radius * 1.75, radius * 0.72, shade(color, 0.9), dy=-radius * 0.35)
        cell.sprite(point, [(x, y - radius * 0.4) for x, y in cap(0.0, 0.9)], color)
        if more:
            cell.trace(point, ((-radius * 0.85, -radius * 0.42), (radius * 0.85, -radius * 0.42)), 0.9 * thick, more)
    else:
        cell.sprite(point, cap(-0.4 if faced else 0.5, 1.04), hair)


def walk(frame_index, stride=0.25, swing=0.2, stoop=0.0, bob=0.03):
    """The pose of a step of the walk: 0 the left foot ahead, 1 the feet pass, 2 the right foot ahead, 3 they pass."""
    phase = math.pi / 2.0 * (frame_index + 1)
    left = math.sin(phase)
    rise = bob if frame_index % 2 else -0.012
    feet = {"L": (stride * left, 0.09, 0.08 * max(0.0, math.cos(phase))),
            "R": (-stride * left, -0.09, 0.08 * max(0.0, -math.cos(phase)))}
    hands = {"L": (0.03 - swing * left, 0.25, 0.82 + rise + 0.05 * abs(left)),
             "R": (0.03 + swing * left, -0.25, 0.82 + rise + 0.05 * abs(left))}
    return {"hip": (0.0, 0.83 + rise), "chest": (0.03 + stoop, 1.33 + rise - stoop * 0.3),
            "head": (0.05 + stoop * 1.5, 0.0, 1.57 + rise - stoop * 0.5), "feet": feet, "hands": hands}


def skate(frame_index):
    """The pose of a gliding stride on the ice: a push of the right leg, a glide, a push of the left, a glide.

    The skater leans forward, the leg which pushes goes out behind and the arms swing wide.
    """
    if frame_index % 2:
        pose = walk(1, 0.0, 0.0)
        pose["feet"] = {"L": (0.05, 0.08, 0.0), "R": (-0.05, -0.08, 0.0)}
        pose["hands"] = {"L": (0.0, 0.3, 0.9), "R": (0.0, -0.3, 0.9)}
        pose["hip"] = (0.0, 0.8)
        pose["chest"] = (0.1, 1.29)
        pose["head"] = (0.16, 0.0, 1.52)
        return pose
    side = 1.0 if frame_index == 2 else -1.0
    names = ("L", "R") if side > 0 else ("R", "L")
    feet = {names[0]: (-0.34, 0.3 * side, 0.1), names[1]: (0.12, -0.07 * side, 0.0)}
    hands = {names[0]: (0.3, 0.3 * side, 1.02), names[1]: (-0.26, -0.34 * side, 0.98)}
    return {"hip": (0.0, 0.76), "chest": (0.17, 1.24), "head": (0.26, 0.0, 1.46), "feet": feet, "hands": hands}


def stand(frame_index, move):
    """The pose of someone who stays in place, and a small idle move: "drink" or "chat"."""
    pose = walk(1, 0.0, 0.0, bob=0.0)
    pose["feet"] = {"L": (0.0, 0.1, 0.0), "R": (0.0, -0.1, 0.0)}
    pose["hands"] = {"L": (0.04, 0.26, 0.84), "R": (0.04, -0.26, 0.84)}
    if move == "drink":
        lift = (0.0, 0.45, 1.0, 0.45)[frame_index]
        pose["hands"]["R"] = (0.2 + 0.02 * lift, -0.2 + 0.14 * lift, 1.08 + 0.36 * lift)
        if lift == 1.0:
            pose["head"] = (0.03, 0.0, 1.575)
    elif frame_index == 0:
        pose["hands"]["L"] = (0.3, 0.26, 1.1)
    elif frame_index == 1:
        pose["hands"]["L"] = (0.26, 0.3, 1.3)
        pose["head"] = (0.05, 0.04, 1.575)
    elif frame_index == 2:
        pose["feet"]["L"] = (0.02, 0.1, 0.09)
        pose["hands"] = {"L": (0.14, 0.12, 1.0), "R": (0.14, -0.12, 1.0)}
    else:
        pose["feet"]["R"] = (0.02, -0.1, 0.09)
        pose["hands"] = {"L": (0.14, 0.12, 1.0), "R": (0.14, -0.12, 1.0)}
    return pose


def sit(frame_index, move):
    """The pose of someone seated 0.45 metre high, the feet at the ground point, and a small idle move."""
    back = -0.38
    pose = {"hip": (back, 0.54), "chest": (back + 0.03, 1.03), "head": (back + 0.05, 0.0, 1.27),
            "feet": {"L": (0.0, 0.1, 0.0), "R": (0.0, -0.1, 0.0)},
            "hands": {"L": (back + 0.3, 0.16, 0.62), "R": (back + 0.3, -0.16, 0.62)}}
    if move == "drink":
        lift = (0.0, 0.45, 1.0, 0.45)[frame_index]
        pose["hands"]["R"] = (back + 0.24, -0.2 + 0.14 * lift, 0.78 + 0.36 * lift)
    elif frame_index == 1:
        pose["hands"]["L"] = (back + 0.36, 0.26, 0.9)
    elif frame_index == 2:
        pose["hands"]["L"] = (back + 0.32, 0.3, 1.04)
        pose["head"] = (back + 0.05, 0.05, 1.27)
    elif frame_index == 3:
        pose["head"] = (back + 0.05, -0.05, 1.27)
        pose["feet"]["R"] = (0.08, -0.1, 0.0)
    return pose


def cup(name, color=(250, 246, 236)):
    """The gear of a cup in a hand."""
    def parts(cell, frame, pose, place, thick):
        hand = pose["hands"][name]
        return [((hand[0], hand[1], 1.0, 0.3), lambda: cell.dot(place(hand[0] + 0.02, hand[1], hand[2] + 0.05),
                                                               1.15 * thick, color))]
    return parts


def cane(name):
    """The gear of a cane in a hand."""
    def parts(cell, frame, pose, place, thick):
        hand = pose["hands"][name]
        return [((hand[0], hand[1], 0.5, -0.1), lambda: cell.line([place(*hand), place(hand[0] + 0.14, hand[1], 0.0)],
                                                                 0.9, (96, 62, 44)))]
    return parts


def rucksack(color):
    """The gear of a rucksack on the back."""
    def parts(cell, frame, pose, place, thick):
        u, z = pose["chest"]

        def paint():
            cell.line([place(u - 0.2, 0.0, z - 0.36), place(u - 0.19, 0.0, z - 0.02)], 3.7 * thick, color)
            cell.line([place(u - 0.2, 0.0, z - 0.04), place(u - 0.19, 0.0, z + 0.0)], 3.7 * thick, shade(color, 0.76))
        return [((u - 0.26, 0.0, 1.0), paint)]
    return parts


def bag(name, color):
    """The gear of a shopping bag which hangs from a hand."""
    def parts(cell, frame, pose, place, thick):
        hand = pose["hands"][name]

        def paint():
            point = place(*hand)
            cell.trace(point, ((-0.9, 0.4), (0.0, -0.4), (0.9, 0.4)), 0.6, shade(color, 0.7))
            cell.sprite(point, ((-1.5, 0.6), (1.5, 0.6), (1.8, 4.6), (-1.8, 4.6)), color)
            cell.sprite(point, ((0.4, 0.6), (1.5, 0.6), (1.8, 4.6), (0.6, 4.6)), shade(color, 0.84))
        return [((hand[0], hand[1] * 1.3, 0.6), paint)]
    return parts


def carried_skis(name, color):
    """The gear of a pair of skis on a shoulder, held by the hand of that side."""
    def parts(cell, frame, pose, place, thick):
        side = 1.0 if name == "L" else -1.0
        u, z = pose["chest"]
        pose["hands"][name] = (u + 0.27, 0.2 * side, z - 0.08)
        v = 0.2 * side

        def paint():
            cell.line([place(u + 0.62, v, z - 0.22), place(u - 0.86, v, z + 0.62)], 1.7 * thick, shade(color, 0.72))
            cell.line([place(u + 0.62, v, z - 0.18), place(u - 0.86, v, z + 0.66)], 1.0 * thick, color)
            cell.line([place(u + 0.62, v, z - 0.2), place(u + 0.7, v, z - 0.2)], 1.5 * thick, color)
        return [((u - 0.1, v * 1.4, 1.3, 0.1), paint)]
    return parts


def carried_poles(name):
    """The gear of two ski poles carried in a hand."""
    def parts(cell, frame, pose, place, thick):
        hand = pose["hands"][name]

        def paint():
            cell.line([place(hand[0] - 0.5, hand[1], hand[2] + 0.16), place(hand[0] + 0.55, hand[1], hand[2] - 0.12)],
                      0.8, (60, 64, 80))
            cell.dot(place(hand[0] + 0.48, hand[1], hand[2] - 0.1), 0.8, (230, 230, 236))
        return [((hand[0], hand[1] * 1.3, 0.8), paint)]
    return parts


def board(name, color):
    """The gear of a snowboard under an arm."""
    def parts(cell, frame, pose, place, thick):
        side = 1.0 if name == "L" else -1.0
        v = 0.3 * side
        pose["hands"][name] = (0.06, v + 0.03 * side, 0.9)

        def paint():
            cell.line([place(-0.62, v, 0.7), place(0.66, v, 1.16)], 3.3 * thick, color)
            cell.line([place(-0.2, v, 0.85), place(-0.06, v, 0.9)], 3.3 * thick, shade(color, 0.6))
            cell.line([place(0.24, v, 1.01), place(0.38, v, 1.06)], 3.3 * thick, shade(color, 0.6))
        return [((0.0, v * 0.9, 0.9, -0.02), paint)]
    return parts


def umbrella(name, colors):
    """The gear of an open umbrella over the head, held by a hand."""
    def parts(cell, frame, pose, place, thick):
        side = 1.0 if name == "L" else -1.0
        pose["hands"][name] = (0.16, 0.14 * side, 1.12)
        u, v = 0.08, 0.06 * side
        radius, rim, tip = 0.56, 1.98, 2.22

        def paint():
            cell.line([place(0.16, 0.14 * side, 1.1), place(u, v, tip)], 0.8, (70, 60, 66))
            gores = []
            for i in range(8):
                a0 = math.tau * i / 8.0
                a1 = math.tau * (i + 1) / 8.0
                middle = (a0 + a1) / 2.0
                gores.append((math.cos(middle) - math.sin(middle), a0, a1, middle, colors[i % len(colors)]))
            base = frame.at(0.0, 0.0, 0.0)
            hub = place(u, v, 0.0)
            for _, a0, a1, middle, color in sorted(gores):
                cell.poly([(hub[0] + radius * math.cos(a0), hub[1] + radius * math.sin(a0), base[2] + rim),
                           (hub[0] + radius * math.cos(a1), hub[1] + radius * math.sin(a1), base[2] + rim),
                           (hub[0], hub[1], base[2] + tip)],
                          shade(color, light(math.cos(middle), math.sin(middle), 1.6)))
            cell.dot((hub[0], hub[1], base[2] + tip + 0.03), 0.7, (70, 60, 66))
        return [((0.0, 0.0, 2.0, 3.0), paint)]
    return parts


def hiking_poles():
    """The gear of two walking poles, each planted ahead of its hand."""
    def parts(cell, frame, pose, place, thick):
        out = []
        for name in ("L", "R"):
            hand = pose["hands"][name]
            pose["hands"][name] = (hand[0] + 0.1, hand[1] * 1.15, hand[2] + 0.2)
            grip = pose["hands"][name]
            out.append(((grip[0], grip[1], 0.5, -0.05),
                        lambda grip=grip: cell.line([place(*grip), place(grip[0] + 0.2, grip[1], 0.0)], 0.8,
                                                    (70, 74, 90))))
        return out
    return parts


def winter(jacket, trousers, hat, skin=0, hair=0, scarf=None, **more):
    """The look of someone in winter clothes."""
    look = {"jacket": jacket, "trousers": trousers, "hat": hat, "skin": SKINS[skin], "hair": HAIRS[hair],
            "scarf": scarf, "boots": BOOT, "gloves": (58, 52, 60)}
    look.update(more)
    return look


# The walkers in winter clothes: jacket, trousers, hat, skin, hair, scarf.
LOOKS = (
    winter((214, 52, 48), (50, 54, 70), ("bonnet", (40, 104, 190), (236, 236, 240)), 0, 0, (246, 190, 40)),
    winter((40, 104, 190), (60, 60, 70), ("bonnet", (246, 190, 40), (246, 190, 40)), 1, 2, (236, 236, 240)),
    winter((150, 70, 170), (40, 44, 60), ("bonnet", (236, 236, 240), (150, 70, 170)), 3, 1, (36, 170, 180),
           long=True, coat=True),
    winter((60, 160, 96), (80, 70, 64), ("none", None, None), 0, 3, (214, 52, 48), long=True),
    winter((96, 84, 76), (60, 58, 64), ("cap", (70, 72, 84), None), 1, 4, (150, 40, 44), coat=True),
    winter((240, 120, 40), (40, 70, 120), ("bonnet", (52, 54, 62), None), 2, 2, None),
    winter((36, 170, 180), (70, 50, 60), ("bonnet", (214, 52, 48), (236, 236, 240)), 3, 0, (236, 236, 240),
           coat=True, long=True),
    winter((246, 190, 40), (50, 54, 70), ("bonnet", (60, 160, 96), (236, 236, 240)), 0, 2, (40, 104, 190)),
)
CHILDREN = (
    (winter((214, 52, 48), (40, 70, 120), ("bonnet", (246, 190, 40), (236, 236, 240)), 0, 1, (60, 160, 96)), 0.7),
    (winter((36, 170, 180), (150, 70, 170), ("bonnet", (150, 70, 170), (236, 236, 240)), 3, 0, None, long=True),
     0.74),
    (winter((246, 190, 40), (50, 54, 70), ("bonnet", (214, 52, 48), (214, 52, 48)), 2, 2, (40, 104, 190)), 0.64),
)


def suit(jacket, trousers, helmet, goggles, skin=0, hair=0, bonnet=None, band=None):
    """The look of a skier: a ski suit, heavy boots, a helmet with goggles or a bonnet."""
    hat = ("bonnet", bonnet, (236, 236, 240)) if bonnet else ("helmet", helmet, goggles)
    return {"jacket": jacket, "trousers": trousers, "hat": hat, "skin": SKINS[skin], "hair": HAIRS[hair],
            "boots": (58, 62, 84), "boot": 2.3, "gloves": (40, 40, 52), "band": band}


# The skiers: their look, the colour of their skis.
SKIERS = (
    (suit((40, 104, 190), (36, 44, 72), (236, 236, 240), (240, 150, 40)), (246, 190, 40)),
    (suit((240, 120, 40), (52, 54, 62), (52, 54, 62), (120, 220, 240), 1, 2), (236, 236, 240)),
    (suit((150, 70, 170), (236, 236, 240), None, None, 3, 1, bonnet=(36, 170, 180)), (214, 52, 48)),
    (suit((60, 160, 96), (50, 54, 70), (246, 190, 40), (60, 50, 70), 2, 2), (40, 104, 190)),
    (suit((236, 236, 240), (214, 52, 48), (214, 52, 48), (250, 200, 90), 0, 3), (60, 160, 96)),
)
INSTRUCTOR = suit((206, 40, 40), (206, 40, 40), None, None, 0, 0, bonnet=(236, 236, 240), band=(250, 250, 250))
# The snowboarders: their look, the arm which carries the board, the colour of the board.
BOARDERS = (
    (dict(suit((84, 104, 60), (190, 150, 90), (60, 60, 70), (250, 140, 60), 1, 2), boot=2.5), "R", (250, 140, 60)),
    (dict(suit((36, 170, 180), (52, 54, 62), None, None, 3, 1, bonnet=(226, 60, 132)), boot=2.5), "L",
     (150, 214, 40)),
    (dict(suit((246, 190, 40), (90, 60, 120), (236, 236, 240), (120, 220, 240), 0, 3), boot=2.5), "R",
     (150, 70, 170)),
)
SUMMER = (
    {"jacket": (250, 250, 246), "trousers": (60, 96, 150), "hat": ("sunhat", (236, 214, 160), (214, 52, 48)),
     "skin": SKINS[1], "hair": HAIRS[0], "sleeves": "short", "legs": "skirt", "boots": (214, 180, 140), "boot": 1.4,
     "long": True},
    {"jacket": (246, 190, 40), "trousers": (86, 100, 74), "hat": ("cap", (214, 52, 48), None), "skin": SKINS[2],
     "hair": HAIRS[2], "sleeves": "short", "legs": "short", "boots": (236, 236, 240), "boot": 1.5},
)
HIKER = {"jacket": (214, 70, 50), "trousers": (120, 108, 84), "hat": ("sunhat", (176, 160, 120), None),
         "skin": SKINS[0], "hair": HAIRS[3], "sleeves": "short", "legs": "short", "boots": (96, 70, 50), "boot": 2.0}
SKATERS = (
    winter((214, 52, 48), (40, 44, 60), ("bonnet", (236, 236, 240), (214, 52, 48)), 0, 1, (236, 236, 240),
           long=True, skates=True, boots=(244, 244, 246)),
    winter((40, 104, 190), (52, 54, 62), ("bonnet", (246, 190, 40), None), 1, 2, (246, 190, 40), skates=True,
           boots=(60, 60, 70)),
    winter((246, 190, 40), (70, 50, 60), ("none", None, None), 3, 0, (150, 70, 170), long=True, skates=True,
           boots=(244, 244, 246)),
    winter((60, 160, 96), (40, 70, 120), ("bonnet", (214, 52, 48), (236, 236, 240)), 2, 2, None, skates=True,
           boots=(60, 60, 70)),
)


def dog(cell, frame, frame_index):
    """Paints a small dog which trots."""
    coat = (186, 126, 70)
    dark = (120, 78, 46)
    step = (1.0, 0.0, -1.0, 0.0)[frame_index]
    rise = 0.02 if frame_index % 2 else 0.0
    cell.ground([frame.at(0.3 * math.cos(math.tau * i / 12), 0.12 * math.sin(math.tau * i / 12))[:2]
                 for i in range(12)])
    parts = []
    for index, (u, v) in enumerate(((-0.2, 0.07), (-0.2, -0.07), (0.2, 0.07), (0.2, -0.07))):
        swing = step * (0.1 if index in (0, 3) else -0.1)
        lifted = 0.04 if (swing > 0 or (step == 0.0 and index in ((0, 3) if frame_index == 1 else (1, 2)))) else 0.0
        parts.append(((u, v, 0.0), lambda u=u, v=v, swing=swing, lifted=lifted: cell.line(
            [frame.at(u, v, 0.32 + rise), frame.at(u + swing, v, lifted)], 1.25,
            shade(coat, 0.8 if frame.left * v < 0 else 0.95))))

    def body():
        cell.line([frame.at(-0.22, 0.0, 0.37 + rise), frame.at(0.2, 0.0, 0.39 + rise)], 3.3, coat)
        cell.line([frame.at(0.16, 0.0, 0.33 + rise), frame.at(0.24, 0.0, 0.36 + rise)], 2.2, (244, 236, 220))

    def tail():
        cell.line([frame.at(-0.27, 0.0, 0.42 + rise), frame.at(-0.36, 0.05 * step, 0.6 + rise),
                   frame.at(-0.33, 0.07 * step, 0.68 + rise)], 1.1, dark)

    def muzzle():
        cell.line([frame.at(0.24, 0.0, 0.45 + rise), frame.at(0.36, 0.0, 0.54 + rise)], 2.4, coat)
        cell.dot(frame.at(0.38, 0.0, 0.56 + rise), 1.55, coat)
        cell.line([frame.at(0.4, 0.0, 0.53 + rise), frame.at(0.5, 0.0, 0.5 + rise)], 1.3, (244, 236, 220))
        cell.dot(frame.at(0.52, 0.0, 0.51 + rise), 0.55, (40, 34, 36))
        for v in (-0.06, 0.06):
            cell.line([frame.at(0.33, v, 0.62 + rise), frame.at(0.3, v * 1.6, 0.54 + rise)], 1.1, dark)
    in_order(frame, parts + [((0.0, 0.0, 0.3), body), ((-0.32, 0.0, 0.3), tail), ((0.4, 0.0, 0.4), muzzle)])


def sledge(cell, frame, frame_index):
    """Paints a small child seated on a wooden sledge which slides, its rope pulled forward."""
    wood = (176, 124, 76)
    wobble = (0.0, 0.012, 0.0, -0.012)[frame_index]
    cell.ground([frame.at(u, v)[:2] for u, v in ((-0.45, -0.2), (0.42, -0.2), (0.42, 0.2), (-0.45, 0.2))])

    def runner(v):
        return lambda: cell.line([frame.at(-0.46, v, 0.03), frame.at(0.36, v, 0.03), frame.at(0.5, v, 0.14),
                                  frame.at(0.5, v, 0.24)], 1.0, shade(wood, 0.7))

    def deck():
        for v in (-0.19, 0.19):
            for u in (-0.32, 0.22):
                cell.line([frame.at(u, v, 0.03), frame.at(u, v, 0.2)], 0.9, shade(wood, 0.8))
        cell.poly([frame.at(-0.44, -0.2, 0.21), frame.at(0.34, -0.2, 0.21), frame.at(0.34, 0.2, 0.21),
                   frame.at(-0.44, 0.2, 0.21)], wood)
        for v in (-0.07, 0.07):
            cell.line([frame.at(-0.44, v, 0.215), frame.at(0.34, v, 0.215)], 0.5, shade(wood, 0.8))

    def child():
        look = winter((240, 120, 40), (40, 70, 120), ("bonnet", (36, 170, 180), (236, 236, 240)), 0, 1,
                      (246, 190, 40))
        pose = {"hip": (-0.2, 0.14), "chest": (-0.16 + wobble * 3.0, 0.62), "head": (-0.13 + wobble * 5.0, 0.0, 0.86),
                "feet": {"L": (0.5, 0.1, 0.02), "R": (0.5, -0.1, 0.02)},
                "hands": {"L": (0.12, 0.22, 0.3), "R": (0.12, -0.22, 0.3)}}
        figure(cell, frame.moved(0.0, 0.0, 0.21), pose, look, 0.62, shadow=False)

    def rope():
        cell.line([frame.at(0.5, 0.0, 0.22), frame.at(0.8, 0.0, 0.46 - wobble * 2.0), frame.at(1.1, 0.0, 0.8)], 0.55,
                  (150, 120, 84))
    far, near = (0.2, -0.2) if frame.left < 0 else (-0.2, 0.2)
    runner(far)()
    in_order(frame, [((0.0, 0.0, 0.0), deck), ((-0.1, 0.0, 0.2), child), ((0.8, 0.0, 0.0), rope)])
    runner(near)()


def people():
    """The rows of the sheet of the people, each a painter of a cell for a frame of its heading."""
    rows = []

    def walker(look, size=1.0, gear=(), stoop=0.0, stride=0.25, swing=0.2):
        def paint(cell, frame, index):
            pose = walk(index, stride, swing, stoop)
            figure(cell, frame, pose, look, size, gear)
        return paint
    for index, look in enumerate(LOOKS):
        gear = {4: (cane("R"),), 5: (rucksack((70, 90, 60)),), 6: (bag("L", (250, 246, 236)),)}.get(index, ())
        rows.append(walker(look, gear=gear, stoop=0.07 if index == 4 else 0.0, stride=0.2 if index == 4 else 0.25,
                           swing=0.12 if index in (4, 6) else 0.2))
    for look, size in CHILDREN:
        rows.append(walker(look, size, stride=0.24, swing=0.24))
    for index, (look, color) in enumerate(SKIERS):
        name = "R" if index % 2 == 0 else "L"
        other = "L" if name == "R" else "R"
        rows.append(walker(look, gear=(carried_skis(name, color), carried_poles(other)), stride=0.2, swing=0.08))
    rows.append(walker(INSTRUCTOR, gear=(carried_skis("R", (40, 60, 120)), carried_poles("L")), stride=0.2,
                       swing=0.08))
    for look, name, color in BOARDERS:
        rows.append(walker(look, gear=(board(name, color),), stride=0.22))
    rows.append(walker(LOOKS[1], gear=(umbrella("R", ((214, 52, 48), (236, 80, 70))),), swing=0.1))
    rows.append(walker(LOOKS[2], gear=(umbrella("L", ((40, 104, 190), (250, 246, 236))),), swing=0.1))
    for look in SUMMER:
        rows.append(walker(look, swing=0.22))
    rows.append(walker(HIKER, gear=(rucksack((60, 100, 150)), hiking_poles()), swing=0.24))
    rows.append(dog)
    rows.append(sledge)
    for look in SKATERS:
        rows.append(lambda cell, frame, index, look=look: figure(cell, frame, skate(index), look))
    stands = ((LOOKS[0], "drink"), (LOOKS[6], "chat"))
    for look, move in stands:
        rows.append(lambda cell, frame, index, look=look, move=move: figure(
            cell, frame, stand(index, move), look, gear=(cup("R"),) if move == "drink" else ()))
    seats = ((LOOKS[3], "drink"), (LOOKS[7], "chat"))
    for look, move in seats:
        rows.append(lambda cell, frame, index, look=look, move=move: figure(
            cell, frame, sit(index, move), look, gear=(cup("R"),) if move == "drink" else (), shadow=False))
    return rows


def sheet_people():
    """The sheet of the people: for each row, four headings of four frames."""
    rows = people()
    width, height = PERSON_CELL[0], PERSON_CELL[1]
    out = numpy.zeros((len(rows) * height, 16 * width, 4))
    for row, painter in enumerate(rows):
        for heading in range(4):
            for index in range(4):
                cell = Cell(PERSON_CELL)
                painter(cell, Frame(heading * 90.0), index)
                column = heading * 4 + index
                out[row * height:(row + 1) * height, column * width:(column + 1) * width] = T.bleed(cell.finish())
    return out


# --- The lights -----------------------------------------------------------------------------------------------------

def light_grid():
    """The pixels of a cell of the lights, drawn larger: across and down from its centre, in pixels of the picture."""
    width, height, ax, ay = LIGHT_CELL
    ys, xs = numpy.mgrid[0:height * SCALE, 0:width * SCALE]
    return (xs + 0.5) / SCALE - ax, (ys + 0.5) / SCALE - ay


def light_cell(layers):
    """A cell of the lights from layers of a colour and a level from 0 to 1, laid in order, faded at the border."""
    width, height = LIGHT_CELL[0], LIGHT_CELL[1]
    dx, dy = light_grid()
    rgba = numpy.zeros((height * SCALE, width * SCALE, 4))
    for color, level in layers:
        top = numpy.empty(rgba.shape)
        top[..., :3] = color
        top[..., 3] = numpy.clip(level, 0.0, 1.0) * 255.0
        rgba = T.over(top, rgba)
    edge = numpy.minimum(numpy.minimum(dx + LIGHT_CELL[2], width - LIGHT_CELL[2] - dx),
                         numpy.minimum(dy + LIGHT_CELL[3], height - LIGHT_CELL[3] - dy))
    rgba[..., 3] *= T.smooth(1.5, 14.0, edge)
    rgba[..., 3][rgba[..., 3] < 1.0] = 0.0
    return clear_border(T.reduce(rgba, SCALE))


def blob(dx, dy, x, y, radius):
    """A soft round spot around a point of a cell, 1 at its middle."""
    return numpy.exp(-((dx - x) ** 2 + (dy - y) ** 2) / (radius * radius))


def beams(heading):
    """The beams of two headlamps on the ground ahead of a front bumper, and the lamps when they are seen."""
    frame = Frame(heading * 360.0 / HEADINGS)
    dx, dy = light_grid()
    across, down = dx / PX, dy / PY
    gx, gy = (across + down) / 2.0, (across - down) / 2.0
    u = gx * frame.cos + gy * frame.sin
    v = -gx * frame.sin + gy * frame.cos
    # The beam ends before the border of the cell.
    reach_x = (LIGHT_CELL[2] - 9.0) / max(1e-6, abs(frame.cos + frame.sin) * PX)
    reach_y = (LIGHT_CELL[3] - 9.0) / max(1e-6, abs(frame.cos - frame.sin) * PY)
    length = min(8.0, reach_x, reach_y)
    level = numpy.zeros(dx.shape)
    for lamp in (-0.62, 0.62):
        wide = 0.5 + 0.21 * numpy.clip(u, 0.0, None)
        along = T.smooth(-0.3, 0.7, u) * numpy.clip(1.0 - u / length, 0.0, 1.0) ** 1.35
        level += 0.52 * along * numpy.exp(-((v - lamp * (1.0 + 0.06 * numpy.clip(u, 0.0, None))) / wide) ** 2)
    layers = [((255, 240, 204), numpy.clip(level, 0.0, 0.62))]
    for lamp in seen_lamps(frame, 1.0):
        x, y = lamp_pixel(frame, lamp)
        layers.append(((255, 236, 190), 0.55 * blob(dx, dy, x, y, 4.6)))
        layers.append(((255, 252, 236), 1.25 * blob(dx, dy, x, y, 1.5)))
    return light_cell(layers)


def seen_lamps(frame, end):
    """The lamps of an end of a vehicle (1 its front, -1 its rear) which the viewer sees, by their side."""
    facing = frame.front * end
    if facing > 0.05:
        return (-0.62, 0.62)
    if facing > -0.05:
        return (0.62 if frame.left > 0 else -0.62,)
    return ()


def lamp_pixel(frame, lamp):
    """The pixel of a lamp 0.7 metre over the bumper, from the centre of the cell."""
    x, y = -lamp * frame.sin, lamp * frame.cos
    return (x + y) * PX, (x - y) * PY - 0.7 * PZ


def rear_lamps(heading):
    """The two red rear lamps of a vehicle and their slight glow, when the rear is seen."""
    frame = Frame(heading * 360.0 / HEADINGS)
    dx, dy = light_grid()
    layers = []
    for lamp in seen_lamps(frame, -1.0):
        x, y = lamp_pixel(frame, lamp)
        layers.append(((236, 36, 30), 0.5 * blob(dx, dy, x, y, 4.2)))
        layers.append(((255, 86, 60), 1.2 * blob(dx, dy, x, y, 1.35)))
    return light_cell(layers)


def beacon():
    """The flash of an orange beacon."""
    dx, dy = light_grid()
    return light_cell([((255, 150, 30), 0.5 * blob(dx, dy, 0.0, 0.0, 15.0)),
                       ((255, 176, 60), 0.75 * blob(dx, dy, 0.0, 0.0, 6.0)),
                       ((255, 232, 170), 1.2 * blob(dx, dy, 0.0, 0.0, 2.0))])


def lantern():
    """The small warm halo of a hand lantern."""
    dx, dy = light_grid()
    return light_cell([(T.WARM_DEEP, 0.42 * blob(dx, dy, 0.0, 0.0, 9.5)), (T.WARM, 0.7 * blob(dx, dy, 0.0, 0.0, 3.6)),
                       ((255, 244, 214), 1.1 * blob(dx, dy, 0.0, 0.0, 1.3))])


def puff():
    """A white soft round puff of smoke or steam, 48 pixels across and slightly uneven."""
    dx, dy = light_grid()
    level = 0.8 * blob(dx, dy, 0.0, 0.0, 12.5)
    for index in range(7):
        angle = math.tau * (index + chance("puff-a", index)) / 7.0
        away = between(6.0, 10.0, "puff-d", index)
        level += between(0.25, 0.5, "puff-l", index) * blob(dx, dy, away * math.cos(angle), away * math.sin(angle),
                                                           between(5.5, 8.0, "puff-r", index))
    level = 0.55 * (level / level.max()) ** 0.85 * T.smooth(24.0, 13.0, numpy.hypot(dx, dy))
    return light_cell([((255, 255, 255), level)])


def sparkle():
    """A small soft star which sparkles."""
    dx, dy = light_grid()
    star = numpy.exp(-(numpy.abs(dx) / 3.6 + numpy.abs(dy) / 0.55) ** 1.2) + numpy.exp(
        -(numpy.abs(dy) / 3.6 + numpy.abs(dx) / 0.55) ** 1.2)
    slant = numpy.exp(-(numpy.abs(dx + dy) / 2.2 + numpy.abs(dx - dy) / 0.5) ** 1.2) + numpy.exp(
        -(numpy.abs(dx - dy) / 2.2 + numpy.abs(dx + dy) / 0.5) ** 1.2)
    return light_cell([((255, 246, 214), 0.34 * blob(dx, dy, 0.0, 0.0, 3.4)),
                       ((255, 255, 246), numpy.clip(star + 0.5 * slant, 0.0, 1.0))])


def sheet_lights():
    """The sheet of the lights: the beams, the rear lamps, and a row of small effects."""
    width, height = LIGHT_CELL[0], LIGHT_CELL[1]
    out = numpy.zeros((5 * height, 8 * width, 4))
    for heading in range(HEADINGS):
        row, column = heading // 8, heading % 8
        out[row * height:(row + 1) * height, column * width:(column + 1) * width] = beams(heading)
        out[(row + 2) * height:(row + 3) * height, column * width:(column + 1) * width] = rear_lamps(heading)
    for column, cell in enumerate((beacon(), lantern(), puff(), sparkle())):
        out[4 * height:, column * width:(column + 1) * width] = cell
    return out


# --- The birds ------------------------------------------------------------------------------------------------------

def sheet_birds():
    """The sheet of an alpine chough which flies to the right: its wings up, level, down, level."""
    width, height, ax, ay = BIRD_CELL
    out = numpy.zeros((height, 4 * width, 4))
    black = (30, 30, 40)
    for column, lift in enumerate((1.0, 0.0, -1.0, 0.0)):
        image = Image.new("RGBA", (width * SCALE, height * SCALE), (0, 0, 0, 0))
        draw = ImageDraw.Draw(image)

        def spot(points):
            return [((ax + x) * SCALE, (ay + y) * SCALE) for x, y in points]
        # The wings from slightly above: the far one shorter, both swept back, their tips up or down.
        tip = -2.6 * lift
        draw.polygon(spot(((1.0, -0.6), (-1.8, -0.4), (-3.6, -3.0 + tip * 0.75), (-1.6, -4.3 + tip * 0.75),
                           (0.2, -2.6 + tip * 0.35))), fill=(44, 44, 56, 255))
        draw.polygon(spot(((1.0, 0.4), (-1.8, 0.4), (-4.2, 2.8 + tip), (-2.0, 4.2 + tip), (0.4, 2.8 + tip * 0.45))),
                     fill=black + (255,))
        draw.polygon(spot(((-2.6, -0.5), (-5.6, -1.1), (-5.9, 0.0), (-5.6, 1.1), (-2.6, 0.6))), fill=black + (255,))
        draw.ellipse(spot(((-3.2, -1.25), (2.6, 1.35))), fill=black + (255,))
        draw.ellipse(spot(((1.6, -1.25), (4.0, 1.15))), fill=black + (255,))
        draw.polygon(spot(((3.7, -0.5), (5.0, 0.1), (3.7, 0.55))), fill=(244, 196, 40, 255))
        out[:, column * width:(column + 1) * width] = T.bleed(clear_border(T.reduce(numpy.asarray(image, dtype=float),
                                                                                SCALE)))
    return out


# --- The files ------------------------------------------------------------------------------------------------------

SHEETS = (
    ("cars", sheet_cars, "Six cars, a delivery van and a cyclist seen at 16 headings in isometric view, cells of 80 "
                         "by 64 pixels"),
    ("large", sheet_large, "A shuttle bus, a coach, a snow plough truck, a sleigh drawn by a horse and a tractor with "
                           "its trailer of hay, seen at 16 headings in isometric view, cells of 144 by 128 pixels"),
    ("people", sheet_people, "Walkers, children, skiers, snowboarders, skaters, a dog, a sledge and people who stand "
                             "or sit, 4 headings of 4 frames in isometric view, cells of 40 by 48 pixels"),
    ("lights", sheet_lights, "The beams of headlamps and the rear lamps of a vehicle for 16 headings, a beacon flash, "
                             "a lantern halo, a puff of steam and a sparkle, cells of 192 by 128 pixels"),
    ("birds", sheet_birds, "An alpine chough which flies, four frames in cells of 24 by 16 pixels"),
)
# The length in metres of the vehicles of each row, for the lights of the contact sheet.
LENGTHS = {"cars": (3.7, 4.0, 4.0, 3.7, 4.0, 4.0, 4.8, None), "large": (7.5, 9.5, 6.5, None, 6.5)}


def provenance():
    """Writes the provenance record of the folder."""
    files = {}
    for name, _, comment in SHEETS:
        files[name + ".png"] = {
            "author": "Byron 3D Games Studio",
            "source": "generated",
            "license": "GPL-3.0-or-later",
            "tools": ["Claude", "Pillow 13.0.0", "NumPy 2.5.3"],
            "comment": comment + ", drawn by " + SCRIPT,
        }
    record = {"format": "game.provenance", "version": 1, "files": files}
    with open(os.path.join(FOLDER, "provenance.json"), "w", encoding="utf-8", newline="\n") as output:
        json.dump(record, output, indent=2, ensure_ascii=False)
        output.write("\n")


def sheet(path, images):
    """Writes a contact sheet: every sheet over the meadow and over the snow, then darkened with the lights."""
    night = numpy.array((70.0, 85.0, 130.0)) / 255.0
    lights = images["lights"]
    panels = []
    for name in ("cars", "large", "people", "birds"):
        image = images[name]
        for color in (T.MEADOW, (240, 246, 253)):
            panel = Image.new("RGBA", image.size, tuple(color) + (255,))
            panel.alpha_composite(image)
            panels.append(panel)
    # The vehicles at night, eight headings in a row, with their beams and their rear lamps.
    for name, size in (("cars", CAR_CELL), ("large", LARGE_CELL)):
        image = images[name]
        pitch_x, pitch_y = 208, 136
        rows = image.height // size[1]
        panel = Image.new("RGBA", (8 * pitch_x, rows * 2 * pitch_y), (24, 30, 52, 255))
        for row in range(rows):
            length = LENGTHS[name][row]
            for heading in range(HEADINGS):
                frame = Frame(heading * 360.0 / HEADINGS)
                cx = (heading % 8) * pitch_x + pitch_x // 2
                cy = (row * 2 + heading // 8) * pitch_y + pitch_y // 2 + 10
                tile = numpy.asarray(image.crop((heading * size[0], row * size[1], (heading + 1) * size[0],
                                                 (row + 1) * size[1])), dtype=float)
                tile[..., :3] *= night
                panel.alpha_composite(T.to_image(tile), (cx - size[2], cy - size[3]))
                if length is None:
                    continue
                for end, first in ((1.0, 0), (-1.0, 2)):
                    x, y = frame.at(end * length / 2.0)[:2]
                    glow = lights.crop(((heading % 8) * LIGHT_CELL[0], (first + heading // 8) * LIGHT_CELL[1],
                                        (heading % 8 + 1) * LIGHT_CELL[0], (first + heading // 8 + 1) * LIGHT_CELL[1]))
                    left = int(round(cx + (x + y) * PX)) - LIGHT_CELL[2]
                    top = int(round(cy + (x - y) * PY)) - LIGHT_CELL[3]
                    box = (max(0, -left), max(0, -top), min(glow.width, panel.width - left),
                           min(glow.height, panel.height - top))
                    panel.alpha_composite(glow.crop(box), (left + box[0], top + box[1]))
        panels.append(panel)
    # The people at night, and the small effects.
    image = images["people"]
    tile = numpy.asarray(image, dtype=float)
    tile[..., :3] *= night
    panel = Image.new("RGBA", image.size, (24, 30, 52, 255))
    panel.alpha_composite(T.to_image(tile))
    halo = lights.crop((LIGHT_CELL[0], 4 * LIGHT_CELL[1], 2 * LIGHT_CELL[0], 5 * LIGHT_CELL[1]))
    for row in range(0, image.height // PERSON_CELL[1], 3):
        for column in range(16):
            panel.alpha_composite(halo.crop((66, 34, 126, 94)), (column * PERSON_CELL[0] + PERSON_CELL[2] + 5 - 30,
                                                                 row * PERSON_CELL[1] + 30 - 30))
    panels.append(panel)
    panel = Image.new("RGBA", lights.size, (24, 30, 52, 255))
    panel.alpha_composite(lights)
    panels.append(panel)
    width = max(panel.width for panel in panels) + 16
    height = sum(panel.height + 8 for panel in panels) + 8
    out = Image.new("RGB", (width, height), (40, 40, 44))
    top = 8
    for panel in panels:
        out.paste(panel.convert("RGB"), (8, top))
        top += panel.height + 8
    out.save(path, "PNG")


def main():
    """Writes every sheet and the provenance record."""
    arguments = sys.argv[1:]
    out = None
    while arguments:
        option = arguments.pop(0)
        if option == "--sheet" and arguments:
            out = arguments.pop(0)
        else:
            print(__doc__)
            return 2
    os.makedirs(FOLDER, exist_ok=True)
    images = {}
    for name, build, _ in SHEETS:
        images[name] = T.to_image(build())
        images[name].save(os.path.join(FOLDER, name + ".png"), "PNG", optimize=True)
    provenance()
    if out:
        sheet(out, images)
    return 0


if __name__ == "__main__":
    sys.exit(main())
