#!/usr/bin/env python3
"""Generates the pictures of the road access of the resort: the vehicles, the car parks and the road to the valley.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-road-pictures.py [--only name[,name]] [--sheet contact-sheet.png] [--out folder]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/road/ the pictures below and the provenance.json of the
folder. --only draws some of them (vehicles, car-parks, road-clear, road-snow) and leaves the provenance alone, --out
writes into another folder, --sheet also writes a contact sheet, outside the resources: the sheets at their size, then
the vehicles reduced to 14 pixels and the car parks to 60 pixels over the snow and over the grass, then the two roads.

    vehicles.png    2 columns by 9 rows of cells of 96 by 64 pixels, truecolor with straight alpha. Column 0 drives to
                    the left and column 1 is the same vehicle which drives to the right, mirrored, the light from the
                    upper left in both. A side view seen from slightly above: the wheels stand on y = 58 of the cell
                    and the vehicle is centred on x = 48. Rows: 0 a red hatchback, 1 a blue estate car with skis on
                    its roof, 2 a white city car, 3 a grey off-road car with a roof box, 4 a green hatchback, 5 a
                    yellow small van (the cars 52 to 62 pixels long), 6 the shuttle of the resort, white and
                    turquoise with a ski rack at the back (78 pixels), 7 a coach, cream and burgundy (92 pixels), 8 an
                    orange snow plough with its blade in front (88 pixels).
    car-parks.png   4 columns by 2 rows of cells of 192 by 112 pixels, truecolor with straight alpha. An open car
                    park seen from the front and from above, its base on y = 106 of the cell, centred on x = 96, 24
                    bays in three rows. Columns: 0 empty, 1 a third full, 2 two thirds full, 3 full. Row 0 without
                    snow, row 1 with snow around, on the edges and on some cars.
    road-clear.png  960 by 400 pixels, opaque (alpha 255 everywhere): the road which climbs from the valley on the
                    lower left, in a gentle S, to the village in the middle, then in two hairpins to the heights on
                    the upper right, at the foot of a chairlift, under the winter sun, the road dark and clean, a few
                    cars.
    road-snow.png   The same scene, pixel for pixel the same geometry, under a heavy snowfall: the road white with
                    wheel tracks, a dim light, a queue of cars with their lamps between the valley and the village.

The road passes through three flat and empty places, where the game writes a sign and numbers: the valley at
(150, 318), the village at (480, 226) and the heights at (815, 118). Nothing but the road and smooth snow stands
within 80 pixels of each (PLACES, CALM), which the script checks for what it places.

The pictures belong to the series of the event pictures, in the manner of the piste map of the game, a painted and
printed ski map: luminous snow with blue shadows, a deep blue sky, far ranges with brown rock, dark green firs, the
hardware in dark ink. The colours come from scripts/generate-event-pictures.py and the tools of the transparent
sheets (reduction weighted by alpha, colour bled under the transparent border) from scripts/generate-town-pictures.py,
both loaded as libraries. Every sheet is drawn larger and reduced. No picture holds a letter, a logo, the livery of a
real brand or a real place.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: every random choice comes from a fixed seed and nothing reads a clock.
"""
import importlib.util
import json
import math
import os
import random
import sys

import numpy
from PIL import Image, ImageChops, ImageDraw, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "road")
SCRIPT = "scripts/generate-road-pictures.py"
# The heaviest folder allowed, in bytes.
LIMIT = 1200000


def library(name, file):
    """Loads a script which stands beside this one as a library."""
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, file))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


E = library("event_pictures", "generate-event-pictures.py")
T = library("town_pictures", "generate-town-pictures.py")

INK = E.INK
WHITE = E.WHITE
# The factor of the larger drawing of the sheets, and of the roads.
SCALE = 4
ROAD_SCALE = 3

VEHICLE_CELL = (96, 64)
VEHICLE_GROUND = 58.0
PARK_CELL = (192, 112)
PARK_BASE = 106.0
ROAD_SIZE = (960, 400)
# The places of the road where the game writes, and the radius kept calm around each.
PLACES = ((150.0, 318.0), (480.0, 226.0), (815.0, 118.0))
CALM = 80.0

TYRE = (34, 34, 42)
HUB = (196, 202, 212)
GLASS = (44, 66, 100)
GLASS_LIGHT = (176, 214, 240)
LAMP_FRONT = (255, 240, 170)
LAMP_REAR = (238, 52, 44)
SHADOW = (24, 40, 78)
DARK = (48, 52, 66)
ASPHALT = (84, 90, 106)
KERB = (206, 208, 212)

# The paints of the cars.
CAR_RED = (222, 44, 44)
CAR_BLUE = (36, 96, 204)
CAR_WHITE = (244, 246, 250)
CAR_GREY = (128, 138, 156)
CAR_GREEN = (40, 160, 84)
CAR_YELLOW = (250, 200, 36)
TURQUOISE = (22, 176, 186)
CREAM = (250, 236, 200)
BURGUNDY = (136, 28, 52)
ORANGE = (244, 124, 24)
PAINTS = (CAR_RED, CAR_BLUE, CAR_WHITE, CAR_GREEN, CAR_YELLOW, CAR_GREY, (236, 120, 40), (24, 150, 160),
          (120, 70, 160), (40, 46, 64))


def mix(first, second, amount):
    """The colour between two others, as whole numbers."""
    return tuple(int(a + (b - a) * amount + 0.5) for a, b in zip(first, second))


def rounded(points, radius, steps=5):
    """A polygon with its corners rounded; a point may carry its own radius as a third number."""
    out = []
    count = len(points)
    for index, point in enumerate(points):
        r = point[2] if len(point) > 2 else radius
        if r <= 0.0:
            out.append((point[0], point[1]))
            continue
        ends = []
        for other in (points[index - 1], points[(index + 1) % count]):
            dx = other[0] - point[0]
            dy = other[1] - point[1]
            length = math.hypot(dx, dy) or 1.0
            k = min(r, length * 0.5) / length
            ends.append((point[0] + dx * k, point[1] + dy * k))
        for step in range(steps + 1):
            t = step / steps
            out.append(((1 - t) ** 2 * ends[0][0] + 2 * t * (1 - t) * point[0] + t * t * ends[1][0],
                        (1 - t) ** 2 * ends[0][1] + 2 * t * (1 - t) * point[1] + t * t * ends[1][1]))
    return out


def between(points, low, high):
    """The part of a polygon between two vertical lines."""
    for bound, keep in ((low, lambda x, b: x >= b), (high, lambda x, b: x <= b)):
        out = []
        for index, point in enumerate(points):
            last = points[index - 1]
            if keep(point[0], bound) != keep(last[0], bound):
                t = (bound - last[0]) / (point[0] - last[0])
                out.append((bound, last[1] + (point[1] - last[1]) * t))
            if keep(point[0], bound):
                out.append(point)
        points = out
    return points


# --- The cell of a sheet --------------------------------------------------------------------------------------------

class Cell:
    """A cell of a sheet, drawn larger, which may be mirrored: the light stays on the upper left."""

    def __init__(self, size, flip=False):
        """Creates the empty cell from its size in pixels."""
        self.width, self.height = size
        self.flip = flip
        self.large = (self.width * SCALE, self.height * SCALE)
        self.image = Image.new("RGBA", self.large, (0, 0, 0, 0))
        self.draw = ImageDraw.Draw(self.image)
        self.glass = Image.new("L", self.large, 0)
        self.shadow = Image.new("L", self.large, 0)

    def at(self, point):
        """The place of a point of the cell on the larger drawing."""
        x = self.width - point[0] if self.flip else point[0]
        return (x * SCALE, point[1] * SCALE)

    def mask(self, points, radius=0.0):
        """The mask of a polygon."""
        mask = Image.new("L", self.large, 0)
        ImageDraw.Draw(mask).polygon([self.at(p) for p in rounded(points, radius)], fill=255)
        return mask

    def glaze(self, mask, color, alpha):
        """Lays a colour through a mask."""
        layer = Image.new("RGBA", self.large, tuple(color) + (0,))
        layer.putalpha(mask.point(lambda value: int(value * alpha)))
        self.image.alpha_composite(layer)

    def outline(self, points, width=1.1, color=INK, closed=True):
        """Draws the ink line of a shape."""
        path = [self.at(p) for p in points]
        if closed:
            path += path[:2]
        self.draw.line(path, fill=tuple(color) + (255,), width=max(1, int(width * SCALE + 0.5)), joint="curve")

    def poly(self, points, color, radius=0.0, ink=1.1, glass=False):
        """Draws a flat polygon and its ink line."""
        points = rounded(points, radius)
        self.draw.polygon([self.at(p) for p in points], fill=tuple(color) + (255,))
        if glass:
            ImageDraw.Draw(self.glass).polygon([self.at(p) for p in points], fill=255)
        if ink:
            self.outline(points, ink)

    def solid(self, points, color, radius=0.0, ink=1.1, light=0.42, dark=0.3, parts=()):
        """Draws a polygon lit on its upper left and shaded on its lower right, with parts of other colours in it."""
        points = rounded(points, radius)
        mask = self.mask(points)
        self.draw.polygon([self.at(p) for p in points], fill=tuple(color) + (255,))
        for part, paint in parts:
            self.glaze(ImageChops.multiply(mask, self.mask(part)), paint, 1.0)
        lit = ImageChops.subtract(mask, ImageChops.offset(mask, int(1.0 * SCALE), int(2.2 * SCALE)))
        self.glaze(lit, WHITE, light)
        shade = ImageChops.subtract(mask, ImageChops.offset(mask, int(-1.2 * SCALE), int(-3.4 * SCALE)))
        self.glaze(shade, INK, dark)
        if ink:
            self.outline(points, ink)
        return mask

    def line(self, points, color, width):
        """Draws an open line."""
        self.outline(points, width, color, False)

    def oval(self, x, y, rx, ry, color, ink=1.1):
        """Draws an ellipse and its ink line."""
        points = [(x + rx * math.cos(a * math.pi / 18.0), y + ry * math.sin(a * math.pi / 18.0)) for a in range(36)]
        self.poly(points, color, 0.0, ink)

    def cast(self, x0, x1, y, depth=2.2, shift=2.5):
        """Lays the shadow of something long on the ground, slightly to the right."""
        if self.flip:
            x0, x1 = self.width - x1, self.width - x0
        low = max(3.5, x0 + shift)
        high = min(self.width - 3.5, x1 + shift)
        ImageDraw.Draw(self.shadow).ellipse((low * SCALE, (y - depth) * SCALE, high * SCALE,
                                             min(self.height - 3.0, y + depth) * SCALE), fill=255)

    def wheel(self, x, radius, y=VEHICLE_GROUND):
        """Draws a wheel which stands on the ground."""
        self.oval(x, y - radius, radius, radius, TYRE, 0.0)
        self.oval(x, y - radius, radius * 0.52, radius * 0.52, HUB, 0.0)
        self.oval(x, y - radius, radius * 0.16, radius * 0.16, TYRE, 0.0)

    def finish(self, strength=0.36):
        """The cell as straight RGBA floats: the glass lit, the shadow under it, reduced, its border clear."""
        rgba = numpy.asarray(self.image, dtype=float).copy()
        glass = numpy.asarray(self.glass, dtype=float)[..., None] / 255.0
        ys, xs = numpy.mgrid[0:self.large[1], 0:self.large[0]] / float(SCALE)
        band = ((xs + ys * 0.9) % 17.0) < 4.5
        rows = numpy.where(glass[..., 0].any(axis=1))[0]
        top = rows[0] / SCALE if len(rows) else 0.0
        amount = numpy.clip(0.34 - (ys - top) * 0.03, 0.06, 0.34) + band * 0.36
        lit = numpy.asarray(GLASS_LIGHT, dtype=float)
        # The ink of the frames stays: only the glass colour itself is lit.
        pane = glass * (numpy.abs(rgba[..., :3] - numpy.asarray(GLASS, dtype=float)).sum(axis=-1, keepdims=True) < 6)
        rgba[..., :3] += (lit - rgba[..., :3]) * amount[..., None] * pane
        under = numpy.empty_like(rgba)
        under[..., :3] = SHADOW
        blurred = self.shadow.filter(ImageFilter.GaussianBlur(0.8 * SCALE))
        under[..., 3] = numpy.asarray(blurred, dtype=float) * strength
        rgba = T.reduce(T.over(rgba, under), SCALE)
        edge = max(rgba[0, :, 3].max(), rgba[-1, :, 3].max(), rgba[:, 0, 3].max(), rgba[:, -1, 3].max())
        if edge >= 6.0:
            raise ValueError("a picture touches the border of its cell")
        for border in (rgba[0], rgba[-1], rgba[:, 0], rgba[:, -1]):
            border[..., 3] = 0.0
        rgba[rgba[..., 3] < 1.0, 3] = 0.0
        return T.bleed(rgba, 3)


# --- The vehicles ---------------------------------------------------------------------------------------------------

def car(cell, color, length, roof, belt, hood, base, front, rear, tail, radius, bottom=53.5, panes=(0.5,),
        glass_end=None, load=None, boxy=0.0):
    """Draws a car which drives to the left.

    length: of the car; roof, belt, hood: heights of the roof, of the base of the windows and of the nose; base, front:
    where the windscreen starts and ends, from the nose; rear, tail: where the roof and the windows end, from the back;
    panes: where the pillars stand, as shares of the windows; load: what the roof carries.
    """
    x0 = 48.0 - length / 2.0
    x1 = 48.0 + length / 2.0
    ground = VEHICLE_GROUND
    cell.cast(x0 + 1.0, x1, ground)
    axles = (x0 + length * 0.2 + 1.0, x1 - length * 0.2)
    for x in axles:
        cell.wheel(x, radius)
    body = [(x0 + 1.2, bottom, 1.5), (x0, bottom - 6.0, 2.0), (x0 + 0.8, hood, 3.0 - boxy), (x0 + base, belt - 0.6,
            1.5),
            (x0 + front, roof, 3.5 - boxy), (x1 - rear, roof, 3.5 - boxy), (x1 - tail, belt, 2.0),
            (x1, belt + 4.0, 2.0), (x1 - 0.6, bottom, 1.5)]
    arches = [[(x + (radius + 1.6) * math.cos(a * math.pi / 12.0), ground - radius - (radius + 1.6)
                * math.sin(a * math.pi / 12.0)) for a in range(13)] + [(x - radius - 1.6, 70.0), (x + radius + 1.6,
                        70.0)]
              for x in axles]
    sill = [(x0 - 2.0, bottom - 2.6), (x1 + 2.0, bottom - 2.6), (x1 + 2.0, bottom + 2.0), (x0 - 2.0, bottom + 2.0)]
    cell.solid(body, color, 0.0, parts=[(sill, mix(color, INK, 0.55))] + [(arch, TYRE) for arch in arches])
    for x in axles:
        cell.wheel(x, radius)
    # The windows.
    top = roof + 2.4
    green = [(x0 + base + 2.6, belt - 0.4), (x0 + front + 1.4, top), (x1 - rear - 1.2, top), (x1 - tail - 2.6,
            belt - 0.4)]
    low = x0 + base + 2.6
    high = x1 - tail - 2.6 if glass_end is None else x0 + glass_end
    cuts = [low] + [low + (high - low) * share for share in panes] + [high]
    for index in range(len(cuts) - 1):
        pane = between(green, cuts[index] + (0.9 if index else 0.0), cuts[index + 1] - (0.9 if index < len(cuts) - 2
                                                                                         else 0.0))
        if len(pane) > 2:
            cell.poly(pane, GLASS, 0.8, 0.7, glass=True)
    # The lamps and the handle of the door.
    cell.poly([(x0 + 0.3, hood + 1.6), (x0 + 3.4, hood + 1.2), (x0 + 3.4, hood + 4.0), (x0 + 0.2, hood + 4.4)],
              LAMP_FRONT, 0.6, 0.6)
    cell.poly([(x1 - 2.6, belt + 1.4), (x1 - 0.4, belt + 3.6), (x1 - 0.2, belt + 6.6), (x1 - 2.6, belt + 6.0)],
              LAMP_REAR, 0.6, 0.6)
    middle = cuts[1] if len(cuts) > 2 else (low + high) / 2.0
    cell.line([(middle, belt + 0.6), (middle, bottom - 3.4)], mix(color, INK, 0.5), 0.6)
    if load == "skis":
        for x in (x0 + front + 5.0, x1 - rear - 5.0):
            cell.line([(x, roof + 0.4), (x, roof - 2.4)], INK, 1.2)
        for index, paint in enumerate(((250, 210, 40), (240, 60, 60), (240, 244, 250))):
            y = roof - 2.6 - index * 1.5
            cell.line([(x0 + front - 3.0, y - 1.6), (x0 + front - 0.6, y), (x1 - rear + 1.0, y)], INK, 2.2)
            cell.line([(x0 + front - 2.8, y - 1.5), (x0 + front - 0.6, y), (x1 - rear + 0.8, y)], paint, 1.2)
    elif load == "box":
        for x in (x0 + front + 6.0, x1 - rear - 7.0):
            cell.line([(x, roof + 0.4), (x, roof - 1.6)], INK, 1.4)
        cell.solid([(x0 + front - 1.0, roof - 2.6, 2.2), (x0 + front + 5.0, roof - 6.8, 2.4), (x1 - rear - 2.0,
                roof - 6.8,
                                                                                               2.0),
                    (x1 - rear + 0.6, roof - 1.6, 1.4), (x0 + front + 1.0, roof - 1.4, 1.2)], (236, 238, 244), 0.0,
                   light=0.5, dark=0.34)
    elif load == "panel":
        x = x0 + glass_end + 2.0
        cell.line([(x, roof + 2.6), (x, bottom - 3.6)], mix(color, INK, 0.5), 0.7)
        cell.line([(x + 2.0, belt + 2.0), (x1 - 4.0, belt + 2.0)], mix(color, INK, 0.3), 0.7)


def hatchback(cell, color):
    """A hatchback."""
    car(cell, color, 60.0, 28.6, 39.8, 41.0, 15.0, 24.5, 13.5, 3.0, 6.0, panes=(0.52,))


def estate(cell):
    """An estate car with skis on its roof."""
    car(cell, CAR_BLUE, 62.0, 29.6, 40.2, 41.4, 15.0, 24.0, 5.0, 1.4, 6.0, panes=(0.4, 0.74), load="skis")


def city_car(cell):
    """A short and tall city car."""
    car(cell, CAR_WHITE, 52.0, 27.0, 39.6, 41.6, 9.0, 17.5, 8.0, 2.2, 5.8, panes=(0.56,))


def off_road(cell):
    """An off-road car with a roof box."""
    car(cell, CAR_GREY, 62.0, 26.4, 38.0, 38.6, 15.0, 21.0, 4.5, 1.6, 7.4, bottom=51.5, panes=(0.4, 0.74), load="box",
        boxy=1.2)


def fastback(cell):
    """A hatchback with a long sloping back."""
    car(cell, CAR_GREEN, 58.0, 29.6, 40.4, 42.0, 13.0, 23.5, 19.0, 4.0, 5.8, panes=(0.46,))


def small_van(cell):
    """A small van: a short nose and a tall box."""
    car(cell, CAR_YELLOW, 60.0, 22.6, 37.6, 40.6, 8.0, 14.0, 2.4, 0.6, 6.2, panes=(), glass_end=24.0, load="panel",
        boxy=1.0)


def coachwork(cell, x0, x1, top, body, skirt, sweep, glass, panes, axles, radius, roof=None, door=None):
    """Draws the body of a bus which drives to the left: its paint, its band of windows, its wheels."""
    ground = VEHICLE_GROUND
    bottom = 54.0
    cell.cast(x0 + 1.0, x1, ground, 2.6)
    for x in axles:
        cell.wheel(x, radius)
    shape = [(x0 + 1.0, bottom, 1.5), (x0, bottom - 9.0, 2.0), (x0 + 3.6, top + 1.0, 4.0), (x0 + 9.0, top, 2.0),
             (x1 - 0.8, top, 3.0), (x1, bottom, 1.5)]
    arches = [[(x + (radius + 1.5) * math.cos(a * math.pi / 12.0), ground - radius - (radius + 1.5)
                * math.sin(a * math.pi / 12.0)) for a in range(13)] + [(x - radius - 1.5, 70.0), (x + radius + 1.5,
                        70.0)]
              for x in axles]
    parts = [(sweep, skirt)]
    if roof:
        parts.append(([(x0 - 2.0, top - 2.0), (x1 + 2.0, top - 2.0), (x1 + 2.0, top + 2.6), (x0 - 2.0, top + 2.6)],
                roof))
    parts += [([(x0 - 2.0, bottom - 2.4), (x1 + 2.0, bottom - 2.4), (x1 + 2.0, bottom + 2.0), (x0 - 2.0, bottom + 2.0)],
               mix(skirt, INK, 0.6))]
    parts += [(arch, TYRE) for arch in arches]
    cell.solid(shape, body, 0.0, parts=parts, light=0.3)
    for x in axles:
        cell.wheel(x, radius)
    y0, y1 = glass
    # The windscreen seen from the side, then the row of windows.
    cell.poly([(x0 + 1.4, y1 + 4.0), (x0 + 4.4, y0 - 0.6), (x0 + 9.4, y0 - 0.6), (x0 + 9.4, y1 + 4.0)], GLASS, 1.0, 0.7,
              glass=True)
    low = x0 + 11.6
    high = x1 - 3.6
    for index in range(panes):
        a = low + (high - low) * index / panes
        b = low + (high - low) * (index + 1) / panes - 1.5
        cell.poly([(a, y1), (a, y0), (b, y0), (b, y1)], GLASS, 0.8, 0.7, glass=True)
    if door:
        x = x0 + door
        cell.line([(x, y1 + 2.0), (x, bottom - 3.0), (x + 7.0, bottom - 3.0), (x + 7.0, y1 + 2.0)], mix(body, INK,
                0.55),
                  0.7)
    cell.poly([(x0 + 0.2, bottom - 8.0), (x0 + 2.6, bottom - 8.4), (x0 + 2.6, bottom - 5.0), (x0 + 0.4, bottom - 4.6)],
              LAMP_FRONT, 0.6, 0.6)
    cell.poly([(x1 - 2.2, bottom - 9.0), (x1 - 0.2, bottom - 9.0), (x1 - 0.2, bottom - 5.0), (x1 - 2.2, bottom - 5.0)],
              LAMP_REAR, 0.5, 0.6)


def shuttle(cell):
    """The shuttle of the resort: a small white bus with a turquoise skirt and a ski rack at the back."""
    x0, x1 = 9.0, 82.0
    # The rack and its skis, behind the body.
    cell.line([(x1 - 1.0, 46.0), (x1 + 4.6, 46.0), (x1 + 4.6, 30.0), (x1 - 1.0, 30.0)], INK, 1.3)
    for index, paint in enumerate(((240, 60, 60), (250, 210, 40), (60, 120, 220))):
        x = x1 + 1.0 + index * 1.5
        cell.line([(x, 49.5), (x, 26.0 + index * 1.2), (x + 0.8, 24.4 + index * 1.2)], INK, 2.0)
        cell.line([(x, 49.2), (x, 26.2 + index * 1.2)], paint, 1.1)
    cell.line([(x1 + 0.2, 34.0), (x1 + 5.0, 34.0)], INK, 1.2)
    cell.line([(x1 + 0.2, 43.0), (x1 + 5.0, 43.0)], INK, 1.2)
    sweep = [(x0 - 2.0, 44.6), (x0 + 22.0, 44.6), (x0 + 34.0, 40.2), (x1 + 2.0, 40.2), (x1 + 2.0, 60.0), (x0 - 2.0,
            60.0)]
    coachwork(cell, x0, x1, 25.0, CAR_WHITE, TURQUOISE, sweep, (28.4, 38.0), 5, (x0 + 14.0, x1 - 15.0), 6.4,
              roof=TURQUOISE, door=11.6)


def coach(cell):
    """A coach, cream with a burgundy skirt which rises toward the back."""
    x0, x1 = 2.0, 94.0
    sweep = [(x0 - 2.0, 47.6), (x0 + 26.0, 47.6), (x0 + 58.0, 37.6), (x1 + 2.0, 35.6), (x1 + 2.0, 60.0), (x0 - 2.0,
            60.0)]
    coachwork(cell, x0, x1, 19.0, CREAM, BURGUNDY, sweep, (22.4, 33.4), 7, (x0 + 17.0, x1 - 30.0, x1 - 15.0), 6.6,
              roof=BURGUNDY)


def plough(cell):
    """An orange snow plough truck which drives to the left: its blade, its cab, its hopper of salt."""
    ground = VEHICLE_GROUND
    cell.cast(8.0, 92.0, ground, 2.6)
    axles = (30.0, 68.0, 82.0)
    radius = 7.2
    for x in axles:
        cell.wheel(x, radius)
    # The frame, the arm of the blade and the spreader.
    cell.poly([(22.0, 46.0), (90.0, 46.0), (90.0, 51.6), (22.0, 51.6)], DARK, 1.0)
    cell.poly([(10.0, 47.0), (22.0, 45.0), (22.0, 50.0), (10.0, 52.0)], DARK, 0.6)
    cell.poly([(86.0, 50.0), (92.0, 50.0), (91.0, 55.0), (87.0, 55.0)], (150, 158, 172), 0.8)
    # The hopper and its salt.
    cell.poly([(46.0, 27.6), (52.0, 23.6), (66.0, 22.8), (80.0, 24.0), (87.0, 27.6)], (238, 242, 248), 1.6)
    cell.solid([(42.0, 27.0, 1.0), (91.0, 27.0, 1.0), (88.0, 46.4, 1.5), (45.0, 46.4, 1.5)], mix(ORANGE, INK, 0.12),
            0.0,
               parts=[([(40.0, 26.0), (93.0, 26.0), (93.0, 30.0), (40.0, 30.0)], mix(ORANGE, WHITE, 0.25))])
    for x in (54.0, 66.0, 78.0):
        cell.line([(x, 30.4), (x - 0.4 * (66.0 - x) / 12.0, 45.6)], mix(ORANGE, INK, 0.5), 0.8)
    for x in axles[1:]:
        cell.wheel(x, radius)
    # The cab.
    cell.solid([(19.0, 52.4, 1.5), (18.0, 41.0, 2.0), (21.2, 27.0, 3.0), (26.0, 24.6, 2.0), (40.6, 24.6, 2.5),
                (40.6, 52.4, 1.5)], ORANGE, 0.0,
               parts=[([(16.0, 49.4), (42.0, 49.4), (42.0, 54.0), (16.0, 54.0)], mix(ORANGE, INK, 0.55))]
               + [([(x + (radius + 1.5) * math.cos(a * math.pi / 12.0), ground - radius - (radius + 1.5)
                     * math.sin(a * math.pi / 12.0)) for a in range(13)] + [(x - 9.0, 70.0), (x + 9.0, 70.0)], TYRE)
                  for x in axles[:1]])
    cell.wheel(axles[0], radius)
    cell.poly([(20.6, 39.0), (23.0, 27.8), (36.6, 27.8), (36.6, 39.0)], GLASS, 1.0, 0.7, glass=True)
    cell.poly([(18.2, 42.4), (21.0, 42.0), (21.0, 45.4), (18.2, 45.8)], LAMP_FRONT, 0.6, 0.6)
    # The beacon.
    cell.poly([(29.0, 24.4), (29.0, 21.6), (30.4, 20.2), (33.0, 20.2), (34.4, 21.6), (34.4, 24.4)], (255, 196, 30), 0.8,
              0.8)
    # The blade, curved, its edge of steel on the ground.
    blade = [(5.2, 57.8), (3.6, 50.0), (5.0, 41.6), (10.4, 35.4), (13.2, 36.6), (10.0, 42.6), (9.2, 50.0), (13.6, 57.8)]
    cell.solid(blade, (255, 206, 40), 1.2, parts=[([(0.0, 54.2), (20.0, 54.2), (20.0, 60.0), (0.0, 60.0)],
                                                     (120, 128, 144))], light=0.5, dark=0.22)


VEHICLES = (
    ("a red hatchback", lambda cell: hatchback(cell, CAR_RED)),
    ("a blue estate car with skis on its roof", estate),
    ("a white city car", city_car),
    ("a grey off-road car with a roof box", off_road),
    ("a green hatchback", fastback),
    ("a yellow small van", small_van),
    ("the shuttle of the resort", shuttle),
    ("a coach", coach),
    ("a snow plough", plough),
)


def vehicle_cells():
    """The cells of the vehicles as straight RGBA floats: for each vehicle, toward the left then toward the right."""
    cells = []
    for _, build in VEHICLES:
        pair = []
        for flip in (False, True):
            cell = Cell(VEHICLE_CELL, flip)
            build(cell)
            pair.append(cell.finish())
        cells.append(pair)
    return cells


# --- The car parks --------------------------------------------------------------------------------------------------

PARK_ROWS = 3
PARK_BAYS = 8
PARK_BACK = (45.0, 124.0)
PARK_FRONT = (101.0, 162.0)


def park_at(u, v):
    """The place in the cell of a point of the car park: u across from 0 to 1, v from the back to the front."""
    width = PARK_BACK[1] + (PARK_FRONT[1] - PARK_BACK[1]) * v
    return (96.0 + (u - 0.5) * width, PARK_BACK[0] + (PARK_FRONT[0] - PARK_BACK[0]) * v)


def parked(cell, u, v, size, color, away, snow):
    """Draws a parked car seen from the front and from above, or from the back when it faces away."""
    x, y = park_at(u, v)
    w = 6.7 * size
    k = size
    top = y - 14.6 * k
    cell.cast(x - w, x + w, y - 0.4, 1.5, 1.8)
    cell.solid([(x - w, y, 1.6), (x - w, y - 7.6 * k, 1.8), (x - w * 0.78, top, 2.8), (x + w * 0.78, top, 2.8),
                (x + w, y - 7.6 * k, 1.8), (x + w, y, 1.6)], color, 0.0, ink=0.9, light=0.3, dark=0.24,
               parts=[([(x - w - 1.0, y - 1.6 * k), (x + w + 1.0, y - 1.6 * k), (x + w + 1.0, y + 1.0),
                        (x - w - 1.0, y + 1.0)], mix(color, INK, 0.6))])
    # The roof, lighter, then the glass below it: the windscreen, or the smaller rear window of a car which faces away.
    roof = WHITE if snow else mix(color, WHITE, 0.34)
    low = top + (5.4 if away else 4.8) * k
    cell.poly([(x - w * 0.7, top + 0.9 * k), (x + w * 0.7, top + 0.9 * k), (x + w * 0.74, low), (x - w * 0.74, low)],
            roof,
              1.0, 0.0)
    cell.poly([(x - w * 0.72, low), (x + w * 0.72, low), (x + w * 0.82, low + (2.2 if away else 2.9) * k),
               (x - w * 0.82, low + (2.2 if away else 2.9) * k)], GLASS, 0.6, 0.5, glass=True)
    if snow and not away:
        cell.poly([(x - w * 0.8, low + 3.6 * k), (x + w * 0.8, low + 3.6 * k), (x + w * 0.84, low + 5.4 * k),
                   (x - w * 0.84, low + 5.4 * k)], WHITE, 0.6, 0.0)
    lamp = LAMP_REAR if away else LAMP_FRONT
    for side in (-1.0, 1.0):
        cell.poly([(x + side * w * 0.92, y - 4.6 * k), (x + side * w * 0.5, y - 4.6 * k),
                   (x + side * w * 0.5, y - 2.8 * k), (x + side * w * 0.92, y - 2.8 * k)], lamp, 0.0, 0.0)


def post(cell, x, y, snow):
    """Draws a lamp post of the car park."""
    cell.cast(x - 1.0, x + 3.0, y, 0.9, 1.0)
    cell.line([(x, y), (x, y - 25.0)], INK, 1.5)
    cell.poly([(x - 3.4, y - 25.0), (x + 3.4, y - 25.0), (x + 2.2, y - 27.4), (x - 2.2, y - 27.4)], WHITE if snow
              else DARK, 0.6, 0.8)
    cell.poly([(x - 2.4, y - 25.0), (x + 2.4, y - 25.0), (x + 1.8, y - 23.8), (x - 1.8, y - 23.8)], LAMP_FRONT, 0.0,
            0.0)


def car_park(fill, snow):
    """A cell of the car parks: how many of its 24 bays hold a car, and whether the snow lies."""
    cell = Cell(PARK_CELL)
    rng = random.Random(4021)
    order = list(range(PARK_ROWS * PARK_BAYS))
    rng.shuffle(order)
    looks = [(PAINTS[(slot * 3 + slot // 8) % 8], rng.random() < 0.5, 0.93 + 0.07 * rng.random(),
              (rng.random() - 0.5) * 0.01) for slot in order]
    corners = [park_at(-0.035, -0.09), park_at(1.035, -0.09), park_at(1.03, 1.06), park_at(-0.03, 1.06)]
    cell.cast(corners[3][0] + 2.0, corners[2][0] - 2.0, PARK_BASE - 1.0, 3.0, 2.0)
    if snow:
        # The snow around: a soft bank wider than the asphalt, its shadow below.
        bank = []
        for index in range(72):
            t = index / 72.0
            side, s = divmod(t * 4.0, 1.0)
            a = corners[int(side)]
            b = corners[(int(side) + 1) % 4]
            grow = 5.6 + 1.2 * math.sin(index * 0.9) + (1.6 if side == 2 else 0.0)
            px = a[0] + (b[0] - a[0]) * s
            py = a[1] + (b[1] - a[1]) * s
            nx, ny = (b[1] - a[1], a[0] - b[0])
            length = math.hypot(nx, ny)
            bank.append((px + nx / length * grow, min(PARK_BASE + 1.4, py + ny / length * grow * 0.6)))
        cell.solid(bank, (246, 250, 255), 3.0, ink=0.0, light=0.0, dark=0.0)
        mask = cell.mask(bank, 3.0)
        cell.glaze(ImageChops.subtract(mask, ImageChops.offset(mask, int(-1.0 * SCALE), int(-2.6 * SCALE))),
                   E.SNOW_SHADE, 0.6)
    # The kerb, its front face, then the asphalt.
    front = [corners[3], corners[2], (corners[2][0] - 0.4, PARK_BASE), (corners[3][0] + 0.4, PARK_BASE)]
    cell.poly(front, (236, 242, 250) if snow else mix(KERB, INK, 0.38), 0.6, 0.9)
    cell.poly(corners, WHITE if snow else KERB, 1.0, 0.9)
    inner = [park_at(0.0, 0.0), park_at(1.0, 0.0), park_at(1.0, 1.0), park_at(0.0, 1.0)]
    ground = (126, 138, 160) if snow else ASPHALT
    cell.poly(inner, ground, 0.6, 0.0)
    mask = cell.mask(inner, 0.6)
    cell.glaze(ImageChops.subtract(mask, ImageChops.offset(mask, 0, int(16.0 * SCALE))), WHITE, 0.1)
    if snow:
        rng_snow = random.Random(77)
        for _ in range(14):
            u = rng_snow.random()
            v = rng_snow.random()
            x, y = park_at(u, v)
            r = 3.0 + 4.0 * rng_snow.random()
            blob = Image.new("L", cell.large, 0)
            ImageDraw.Draw(blob).ellipse(((x - r * 2.6) * SCALE, (y - r * 0.5) * SCALE, (x + r * 2.6) * SCALE,
                                          (y + r * 0.5) * SCALE), fill=255)
            blob = blob.filter(ImageFilter.GaussianBlur(1.2 * SCALE))
            cell.glaze(ImageChops.multiply(blob, mask), (236, 242, 252), 0.42)
    # The bays: a line across behind each row, and the lines between the cars.
    rows = [(0.05 + 0.33 * row, 0.31 + 0.33 * row) for row in range(PARK_ROWS)]
    paint = (250, 250, 252) if not snow else (236, 242, 250)
    for back, low in rows:
        for bay in range(PARK_BAYS + 1):
            u = 0.04 + 0.92 * bay / PARK_BAYS
            cell.line([park_at(u, back), park_at(u, low)], paint, 0.7)
        cell.line([park_at(0.04, back), park_at(0.96, back)], paint, 0.7)
    cell.outline(inner, 0.6, mix(ground, INK, 0.5))
    posts = [park_at(0.0, -0.05), park_at(1.0, -0.05), park_at(0.5, -0.05)]
    for x, y in posts:
        post(cell, x, y, snow)
    # The cars, from the back row to the front.
    taken = set(order[:fill])
    for row, (back, low) in enumerate(rows):
        for bay in range(PARK_BAYS):
            slot = row * PARK_BAYS + bay
            if slot in taken:
                color, away, size, shift = looks[slot]
                v = low - 0.012
                parked(cell, 0.04 + 0.92 * (bay + 0.5) / PARK_BAYS + shift, v, size * (0.86 + 0.16 * v), color, away,
                       snow and (slot * 7 + 3) % 5 < 3)
    # The low posts of the entrance, in the middle of the front.
    for u in (0.44, 0.56):
        x, y = park_at(u, 1.03)
        cell.poly([(x - 1.1, y + 0.6), (x - 1.1, y - 5.0), (x + 1.1, y - 5.0), (x + 1.1, y + 0.6)], (232, 60, 50),
                0.8, 0.7)
        cell.poly([(x - 1.1, y - 3.4), (x + 1.1, y - 3.4), (x + 1.1, y - 1.8), (x - 1.1, y - 1.8)], WHITE, 0.0, 0.0)
    return cell.finish(0.3)


def sheet_car_parks():
    """The sheet of the car parks."""
    total = PARK_ROWS * PARK_BAYS
    return T.to_image(numpy.concatenate([numpy.concatenate([car_park(total * column // 3, snow) for column in range(4)],
                                                           axis=1) for snow in (False, True)], axis=0))


# --- The road -------------------------------------------------------------------------------------------------------

# The middle of the road, from the valley to the heights.
ROAD = ((-40.0, 360.0), (30.0, 341.0), (95.0, 323.0), (150.0, 318.0), (212.0, 317.0), (270.0, 309.0), (314.0, 290.0),
        (344.0, 264.0), (382.0, 241.0), (430.0, 229.0), (480.0, 226.0), (540.0, 225.0), (620.0, 223.0), (686.0, 216.0),
        (714.0, 199.0), (692.0, 184.0), (640.0, 180.0), (588.0, 175.0), (556.0, 160.0), (574.0, 145.0), (636.0, 137.0),
        (730.0, 123.0), (815.0, 118.0), (872.0, 114.0), (908.0, 113.0))
# The crest of the slope which carries the road, from the left to the right.
CREST = ((-10.0, 262.0), (150.0, 232.0), (300.0, 186.0), (420.0, 128.0), (520.0, 100.0), (620.0, 70.0), (700.0, 26.0),
         (745.0, -30.0), (980.0, -30.0))
# The chalets of the village, around its empty square: x, y of the foot, width, and the church.
CHALETS = ((352.0, 214.0, 25.0), (380.0, 196.0, 22.0), (330.0, 196.0, 21.0), (358.0, 180.0, 20.0), (442.0, 127.0, 20.0),
           (414.0, 141.0, 21.0), (516.0, 117.0, 20.0), (644.0, 108.0, 20.0), (592.0, 254.0, 24.0), (620.0, 268.0, 23.0),
           (572.0, 276.0, 22.0), (604.0, 290.0, 24.0), (436.0, 334.0, 24.0), (470.0, 343.0, 23.0), (510.0, 335.0, 24.0),
           (544.0, 322.0, 22.0), (404.0, 322.0, 22.0), (306.0, 214.0, 20.0))
CHURCH = (482.0, 126.0)
LIFT = (934.0, 110.0)


def lattice(seed):
    """A table of random numbers for the noise."""
    return numpy.random.RandomState(seed).rand(256, 256)


def value(table, x, y):
    """Smooth noise of the plane, from 0 to 1."""
    xi = numpy.floor(x).astype(int)
    yi = numpy.floor(y).astype(int)
    fx = x - xi
    fy = y - yi
    fx = fx * fx * (3.0 - 2.0 * fx)
    fy = fy * fy * (3.0 - 2.0 * fy)
    a = table[yi & 255, xi & 255]
    b = table[yi & 255, (xi + 1) & 255]
    c = table[(yi + 1) & 255, xi & 255]
    d = table[(yi + 1) & 255, (xi + 1) & 255]
    return a + (b - a) * fx + (c - a + (a - b - c + d) * fx) * fy


def fbm(table, x, y, octaves=4, ridged=False):
    """The sum of several scales of the noise, from 0 to 1, with sharp crests when ridged."""
    total = 0.0
    weight = 0.5
    for _ in range(octaves):
        n = value(table, x, y)
        if ridged:
            n = (1.0 - numpy.abs(2.0 * n - 1.0)) ** 2
        total = total + weight * n
        x, y = (x * 0.8 - y * 0.6) * 2.03 + 17.1, (x * 0.6 + y * 0.8) * 2.03 + 9.7
        weight *= 0.5
    return total / (1.0 - weight * 2.0)


def blend(first, second, amount):
    """The colours between two colours, for an array of amounts."""
    amount = numpy.clip(amount, 0.0, 1.0)[..., None]
    return numpy.asarray(first, dtype=float) * (1.0 - amount) + numpy.asarray(second, dtype=float) * amount


def spline(points, steps=24):
    """The smooth line through points, as a list of points."""
    out = []
    count = len(points)
    for index in range(count - 1):
        p0 = points[max(0, index - 1)]
        p1 = points[index]
        p2 = points[index + 1]
        p3 = points[min(count - 1, index + 2)]
        for step in range(steps):
            t = step / steps
            out.append(tuple(0.5 * (2.0 * p1[k] + (p2[k] - p0[k]) * t
                    + (2.0 * p0[k] - 5.0 * p1[k] + 4.0 * p2[k] - p3[k])
                                    * t * t + (3.0 * p1[k] - p0[k] - 3.0 * p2[k] + p3[k]) * t ** 3) for k in (0, 1)))
    out.append(points[-1])
    return out


def calm(x, y):
    """How far a point is from the places where the game writes: 0 near one of them, 1 far from all."""
    out = 1.0
    for px, py in PLACES:
        out = numpy.minimum(out, T.smooth(CALM * 0.8, CALM * 1.9, numpy.hypot(x - px, (y - py) * 1.15)))
    return out


def far_from_places(x, y, reach):
    """Whether something of a given reach around a point stays out of the calm places."""
    return all(math.hypot(x - px, y - py) >= CALM + reach + 2.0 for px, py in PLACES)


class Road:
    """The road picture being drawn, larger: the landscape, then what stands on it."""

    def __init__(self, snow):
        """Paints the landscape, in the sun or under the snowfall."""
        self.snow = snow
        self.k = ROAD_SCALE
        width, height = ROAD_SIZE
        self.size = (width * self.k, height * self.k)
        ys, xs = numpy.mgrid[0:self.size[1], 0:self.size[0]]
        self.x = (xs + 0.5) / self.k
        self.y = (ys + 0.5) / self.k
        self.path = spline(ROAD)
        self.steps = [0.0]
        for index in range(1, len(self.path)):
            self.steps.append(self.steps[-1] + math.hypot(self.path[index][0] - self.path[index - 1][0],
                                                          self.path[index][1] - self.path[index - 1][1]))
        self.image = Image.fromarray(numpy.clip(self.landscape(), 0, 255).astype(numpy.uint8), "RGB").convert("RGBA")
        self.draw = ImageDraw.Draw(self.image)
        self.items = []
        self.glows = []
        self.shades = []

    # -- the landscape -------------------------------------------------------------------------------------------------

    def crest(self, points, seed, rough):
        """The height of a crest for each column of the picture."""
        line = spline(points, 16)
        xs = numpy.asarray([p[0] for p in line])
        ys = numpy.asarray([p[1] for p in line])
        x = self.x[0]
        base = numpy.interp(x, xs, ys)
        table = lattice(seed)
        return base + rough * (fbm(table, x / 60.0, x * 0.0 + 3.3, 4) - 0.5)

    def relief(self, table, x, y, scale, ridged=True):
        """The light on a relief made of noise, from 0 in its shadows to 1 on its faces toward the upper left."""
        here = fbm(table, x / scale, y / (scale * 0.62), 5, ridged)
        there = fbm(table, (x + 5.0) / scale, (y + 4.0) / (scale * 0.62), 5, ridged)
        return here, T.smooth(-0.05, 0.05, there - here)

    def landscape(self):
        """The sky, two far ranges and the slope of the road, as RGB floats."""
        x, y = self.x, self.y
        snow = self.snow
        sky = blend(E.SKY_TOP, E.SKY_MID, y / 110.0)
        sky = numpy.where((y > 110.0)[..., None], blend(E.SKY_MID, E.SKY_LOW, (y - 110.0) / 120.0), sky)
        out = sky
        ranges = (((0.0, 96.0), (130.0, 60.0), (240.0, 104.0), (330.0, 50.0), (450.0, 86.0), (540.0, 44.0), (640.0,
                80.0),
                   (760.0, 30.0), (960.0, 60.0)), 11, 44.0, 150.0, 0.34),\
                 (((0.0, 168.0), (110.0, 150.0), (220.0, 176.0), (330.0, 136.0), (450.0, 150.0), (560.0, 120.0),
                   (700.0, 100.0), (960.0, 80.0)), 23, 30.0, 110.0, 0.12)
        for points, seed, rough, scale, haze in ranges:
            table = lattice(seed)
            top = self.crest(points, seed + 1, rough) + 30.0 * (fbm(table, x[0] / 26.0, x[0] * 0.0 + 1.7, 4,
                    True) - 0.5)
            depth = y - top[None, :]
            # Ribs which run down from the crest: the faces toward the left are lit, the others in blue shadow.
            lean = x + depth * 0.35

            def ground(at):
                crest = numpy.interp(at[0], x[0], top)[None, :] if at.ndim == 2 else numpy.interp(at, x[0], top)
                return fbm(table, at / scale, depth / (scale * 2.6), 5, True) * 1.0 - crest / (scale * 1.5)
            light = T.smooth(-0.035, 0.035, ground(lean + 4.0) - ground(lean))
            color = blend(E.SNOW_SHADE, E.SNOW_LIGHT, light)
            color = blend(color, E.SNOW_DEEP, 0.35 * T.smooth(0.3, 0.0, light))
            rock = T.smooth(0.52, 0.66, fbm(lattice(seed + 2), x / 30.0, depth / 34.0, 4)) * T.smooth(3.0, 12.0, depth)
            color = blend(color, blend(E.ROCK_SHADE, E.ROCK_LIGHT, light * 0.8 + 0.1), rock * 0.85)
            color = blend(color, E.HAZE, haze + 0.25 * T.smooth(30.0, 150.0, depth))
            edge = numpy.clip(depth * self.k * 0.5 + 0.5, 0.0, 1.0)[..., None]
            out = out * (1.0 - edge) + color * edge
        # The slope of the road: smooth snow, calmer near the places where the game writes.
        table = lattice(37)
        self.top = self.crest(CREST, 41, 10.0)
        depth = y - self.top[None, :]
        quiet = calm(x, y)
        height, light = self.relief(table, x, y * 1.5 - 0.35 * x, 170.0, False)
        fine = fbm(lattice(43), x / 26.0, (y + 0.4 * x) / 9.0, 3)
        tone = 0.5 + (light - 0.5) * (0.25 + 0.75 * quiet) + (fine - 0.5) * 0.3 * quiet
        color = blend(E.SNOW_SOFT, E.SNOW_LIGHT, 0.22 + tone * 0.95)
        color = blend(color, E.SNOW_SHADE, 0.62 * T.smooth(0.44, 0.1, tone) * quiet)
        # The light fades down the slope and a rim of light follows its crest.
        color = blend(color, E.SNOW_SOFT, 0.3 * T.smooth(250.0, 400.0, y) * (0.4 + 0.6 * quiet))
        color = blend(color, E.SNOW_LIGHT, 0.6 * T.smooth(7.0, 0.0, depth))
        edge = numpy.clip(depth * self.k * 0.5 + 0.5, 0.0, 1.0)[..., None]
        out = out * (1.0 - edge) + color * edge
        if snow:
            # The dim light of the snowfall: the far ranges fade into the cloud, the snow turns grey blue.
            grey = out.mean(axis=-1, keepdims=True)
            out = (out * 0.45 + grey * 0.55) * numpy.asarray((0.80, 0.84, 0.92))
            cloud = numpy.asarray((176.0, 186.0, 204.0))
            fog = numpy.where(depth < 0.0, 0.86, 0.34 * T.smooth(400.0, 60.0, y))[..., None]
            out = out * (1.0 - fog) + cloud * fog
        return out

    # -- the tools -----------------------------------------------------------------------------------------------------

    def at(self, point):
        """The place of a point of the picture on the larger drawing."""
        return (point[0] * self.k, point[1] * self.k)

    def poly(self, points, color, ink=0.0, line=INK):
        """Draws a flat polygon, and its ink line."""
        path = [self.at(p) for p in points]
        self.draw.polygon(path, fill=tuple(color) + (255,))
        if ink:
            self.draw.line(path + path[:2], fill=tuple(line) + (255,), width=max(1, int(ink * self.k + 0.5)),
                           joint="curve")

    def line(self, points, color, width):
        """Draws a line with round ends."""
        path = [self.at(p) for p in points]
        w = max(1, int(width * self.k + 0.5))
        self.draw.line(path, fill=tuple(color) + (255,), width=w, joint="curve")
        if w > 2:
            for x, y in (path[0], path[-1]):
                self.draw.ellipse((x - w / 2.0, y - w / 2.0, x + w / 2.0, y + w / 2.0), fill=tuple(color) + (255,))

    def veil(self, paint, color, alpha, blur=0.0):
        """Lays a soft colour: paint draws its mask."""
        mask = Image.new("L", self.size, 0)
        paint(ImageDraw.Draw(mask))
        if blur:
            mask = mask.filter(ImageFilter.GaussianBlur(blur * self.k))
        layer = Image.new("RGBA", self.size, tuple(color) + (0,))
        layer.putalpha(mask.point(lambda v: int(v * alpha)))
        self.image.alpha_composite(layer)
        self.draw = ImageDraw.Draw(self.image)

    def tint(self, color):
        """A colour under the light of the picture: dimmer and greyer under the snowfall."""
        if not self.snow:
            return tuple(color)
        grey = sum(color) / 3.0
        return tuple(int((c * 0.6 + grey * 0.4) * f * 0.8 + 176 * 0.2) for c, f in zip(color, (0.84, 0.88, 0.96)))

    def along(self, distance):
        """The point of the road at a distance from its start, and the direction of the road there."""
        index = max(1, min(len(self.steps) - 1, int(numpy.searchsorted(self.steps, distance))))
        a = self.path[index - 1]
        b = self.path[index]
        t = (distance - self.steps[index - 1]) / max(1e-6, self.steps[index] - self.steps[index - 1])
        return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t), (b[0] - a[0], b[1] - a[1])

    def distance_of(self, place):
        """The distance along the road of its point nearest to a place."""
        best = min(range(len(self.path)), key=lambda i: math.hypot(self.path[i][0] - place[0],
                                                                   self.path[i][1] - place[1]))
        return self.steps[best]

    def clear_of_road(self, x, y, half, tall):
        """Whether something which stands at a foot, of a half width and a height, leaves the road alone."""
        for px, py in self.path:
            if abs(px - x) < half + 9.0 and -8.0 < y - py < tall + 7.0:
                return False
        return True

    # -- the road ------------------------------------------------------------------------------------------------------

    def road(self):
        """Draws the ribbon of the road, its flat places and its banks."""
        path = self.path
        total = self.steps[-1]
        snow = self.snow
        widths = [12.5 - 3.5 * s / total for s in self.steps]
        pads = []
        for px, py in PLACES:
            pads.append(rounded([(px - 46.0, py + 9.0), (px - 40.0, py - 9.0), (px + 40.0, py - 9.0), (px + 46.0,
                    py + 9.0)],
                                7.0))

        def ribbon(draw, grow, dx=0.0, dy=0.0, fill=255):
            for index in range(len(path) - 1):
                w = (widths[index] + grow) * self.k
                a = ((path[index][0] + dx) * self.k, (path[index][1] + dy) * self.k)
                b = ((path[index + 1][0] + dx) * self.k, (path[index + 1][1] + dy) * self.k)
                draw.line((a, b), fill=fill, width=int(w + 0.5))
                draw.ellipse((a[0] - w / 2.0, a[1] - w / 2.0, a[0] + w / 2.0, a[1] + w / 2.0), fill=fill)
            for pad in pads:
                g = grow / 2.0
                box = [((x + dx + (g if x > sum(p[0] for p in pad) / len(pad) else -g)) * self.k,
                        (y + dy + (g if y > sum(p[1] for p in pad) / len(pad) else -g)) * self.k) for x, y in pad]
                draw.polygon(box, fill=fill)

        # The shadow of the bank below the road, the bank of snow, then the road itself.
        self.veil(lambda draw: ribbon(draw, 2.0, 1.5, 4.5), self.tint(E.SNOW_SHADE) if not snow else (112, 128, 160),
                  0.62, 1.6)
        mask = Image.new("L", self.size, 0)
        ribbon(ImageDraw.Draw(mask), 3.4)
        edge = Image.new("RGBA", self.size, ((250, 252, 255) if not snow else (206, 214, 228)) + (0,))
        edge.putalpha(mask)
        self.image.alpha_composite(edge)
        mask = Image.new("L", self.size, 0)
        ribbon(ImageDraw.Draw(mask), 1.2)
        edge = Image.new("RGBA", self.size, (E.NAVY if not snow else (78, 92, 126)) + (0,))
        edge.putalpha(mask)
        self.image.alpha_composite(edge)
        mask = Image.new("L", self.size, 0)
        ribbon(ImageDraw.Draw(mask), 0.0)
        surface = Image.new("RGBA", self.size, ((66, 72, 90) if not snow else (204, 212, 228)) + (0,))
        surface.putalpha(mask)
        self.image.alpha_composite(surface)
        self.draw = ImageDraw.Draw(self.image)
        # The lighter upper side of the road, lit, and its marks.
        lit = ImageChops.subtract(mask, ImageChops.offset(mask, int(0.6 * self.k), int(2.2 * self.k)))
        layer = Image.new("RGBA", self.size, ((236, 240, 248) if snow else (128, 138, 160)) + (0,))
        layer.putalpha(lit.point(lambda v: int(v * 0.7)))
        self.image.alpha_composite(layer)
        self.draw = ImageDraw.Draw(self.image)
        quiet = [min(math.hypot(p[0] - px, p[1] - py) for px, py in PLACES) > 50.0 for p in path]
        if snow:
            # Two wheel tracks, grey blue in the white road.
            for side in (-1.0, 1.0):
                track = []
                for index in range(1, len(path) - 1):
                    dx = path[index + 1][0] - path[index - 1][0]
                    dy = path[index + 1][1] - path[index - 1][1]
                    length = math.hypot(dx, dy) or 1.0
                    off = side * widths[index] * 0.2
                    track.append((path[index][0] - dy / length * off, path[index][1] + dx / length * off))
                self.line(track, (132, 144, 172), 1.5)
        else:
            # The dashes of the middle line, away from the places.
            run = []
            for index in range(len(path)):
                if quiet[index] and (self.steps[index] % 15.0) < 7.0:
                    run.append(path[index])
                elif run:
                    if len(run) > 1:
                        self.line(run, (236, 226, 190), 0.9)
                    run = []

    # -- what stands on the slope --------------------------------------------------------------------------------------

    def fir(self, x, y, tall, rng):
        """Queues a fir at its foot."""
        lean = (rng.random() - 0.5) * 0.06
        dark = self.tint(E.FIR_DARK)
        mid = self.tint(E.FIR_MID)
        white = self.tint((244, 248, 255))
        load = 0.62 if self.snow else 0.3
        seeds = [rng.random() for _ in range(4)]

        def paint():
            half = tall * 0.3
            self.line([(x, y), (x, y - tall * 0.2)], self.tint(E.WOOD_DARK), 1.2)
            for tier in range(3):
                base = y - tall * (0.1 + 0.25 * tier)
                tip = y - tall * (0.56 + 0.22 * tier)
                w = half * (1.0 - 0.24 * tier)
                cx = x + lean * tall * tier
                self.poly([(cx - w, base), (cx, tip), (cx + w, base), (cx, base + tall * 0.05)], dark)
                self.poly([(cx - w, base), (cx, tip), (cx - w * 0.1, base + tall * 0.04)], mid)
                if seeds[tier] < load + 0.4:
                    self.poly([(cx - w * 0.92, base - 0.2), (cx - w * 0.1, tip + (base - tip) * 0.16),
                               (cx + w * 0.12, tip + (base - tip) * 0.5), (cx - w * 0.4, base - (base - tip) * 0.22)],
                              white)
        self.items.append((y, paint))
        return (x, y, tall)

    def chalet(self, x, y, wide, rng, church=False):
        """Queues a chalet at the middle of its foot, or the church."""
        wall = self.tint(rng.choice(((150, 96, 54), (132, 82, 48), (168, 112, 66))))
        stone = self.tint((238, 232, 220))
        roof = self.tint((250, 252, 255))
        under = self.tint(E.SNOW_SHADE)
        ink = self.tint(INK)
        pane = (255, 214, 120) if self.snow else self.tint((52, 60, 84))
        tall = wide * (0.5 if not church else 0.62)
        side = wide * 0.34

        def paint():
            x0 = x - wide / 2.0
            x1 = x + wide / 2.0 - side
            top = y - tall
            ridge = top - wide * 0.24
            mid = (x0 + x1) / 2.0
            # The shaded side wall on the right, the gable toward the viewer, the stone base.
            self.poly([(x1, y), (x1 + side, y - side * 0.3), (x1 + side, top - side * 0.3), (x1, top)],
                      mix(wall, ink, 0.42), 0.5, ink)
            self.poly([(x0, y), (x0, top), (mid, ridge), (x1, top), (x1, y)], wall if not church else stone, 0.5, ink)
            if not church:
                self.poly([(x0, y), (x0, y - tall * 0.42), (x1, y - tall * 0.42), (x1, y)], stone, 0.5, ink)
            # The roof under the snow: the lit slope, the slope of the side with its blue shadow.
            self.poly([(mid, ridge), (mid + side, ridge - side * 0.3), (x1 + side + 1.4, top - side * 0.3 + 0.8),
                       (x1 + 1.2, top + 1.2)], mix(roof, under, 0.5), 0.5, ink)
            self.poly([(x0 - 1.8, top + 1.6), (mid, ridge - 1.2), (x1 + 1.8, top + 1.6), (x1 + 1.0, top + 2.6),
                       (mid, ridge + 1.4), (x0 - 1.0, top + 2.6)], roof, 0.5, ink)
            for wx in (x0 + (x1 - x0) * 0.3, x0 + (x1 - x0) * 0.7):
                wy = y - tall * 0.68
                self.poly([(wx - 1.3, wy - 1.4), (wx + 1.3, wy - 1.4), (wx + 1.3, wy + 1.4), (wx - 1.3, wy + 1.4)],
                        pane)
            if church:
                # The tower and its spire.
                tx = x0 + 1.0
                self.poly([(tx - 3.6, y), (tx - 3.6, top - 12.0), (tx + 3.6, top - 12.0), (tx + 3.6, y)], stone, 0.5,
                        ink)
                self.poly([(tx - 4.6, top - 11.4), (tx, top - 25.0), (tx + 4.6, top - 11.4)], self.tint((94, 70, 60)),
                          0.5, ink)
                self.poly([(tx - 4.4, top - 11.6), (tx, top - 24.6), (tx - 0.6, top - 12.0)], roof)
                self.poly([(tx - 1.0, top - 8.0), (tx + 1.0, top - 8.0), (tx + 1.0, top - 4.4), (tx - 1.0, top - 4.4)],
                          pane)
            if self.snow:
                self.glows.append((x, y - tall * 0.68, 7.0, (255, 196, 96), 0.34))
        self.items.append((y, paint))

    def lift(self):
        """Queues the foot of the chairlift: its station, a tower, the cable which leaves the picture and a chair."""
        x, y = LIFT
        ink = self.tint(INK)
        steel = self.tint(E.STEEL)
        dark = self.tint(E.STEEL_DARK)

        def paint():
            # The cable, up to the right, out of the picture; a tower; a chair.
            for dy in (0.0, 3.0):
                self.line([(x - 8.0, y - 19.0 + dy), (x + 40.0, y - 62.0 + dy)], ink, 0.7)
            tx, ty = x + 17.0, y - 9.0
            self.line([(tx, ty + 4.0), (tx - 1.0, ty - 34.0)], dark, 2.4)
            self.line([(tx, ty + 4.0), (tx - 1.0, ty - 34.0)], steel, 1.2)
            self.line([(tx - 6.0, ty - 31.0), (tx + 4.4, ty - 36.6)], ink, 1.6)
            cx, cy = x + 5.0, y - 28.0
            self.line([(cx, cy), (cx, cy + 7.0)], ink, 0.8)
            self.poly([(cx - 3.4, cy + 6.4), (cx + 3.4, cy + 6.4), (cx + 3.4, cy + 10.4), (cx - 3.4, cy + 10.4)],
                      self.tint(E.NAVY))
            # The station: a roof of glass and steel on posts, the gold band of the resort.
            self.poly([(x - 20.0, y), (x - 20.0, y - 9.0), (x + 4.0, y - 9.0), (x + 4.0, y)], self.tint((236, 232,
                    222)),
                      0.5, ink)
            self.poly([(x - 16.0, y - 1.0), (x - 16.0, y - 6.4), (x - 4.0, y - 6.4), (x - 4.0, y - 1.0)],
                      self.tint((52, 60, 84)))
            self.poly([(x - 24.0, y - 9.0), (x - 22.0, y - 22.0), (x + 4.0, y - 24.0), (x + 9.0, y - 18.0),
                       (x + 8.0, y - 9.0)], steel, 0.6, ink)
            self.poly([(x - 23.4, y - 13.0), (x + 8.4, y - 13.0), (x + 8.2, y - 10.0), (x - 23.8, y - 10.0)],
                      self.tint(E.GOLD))
            self.poly([(x - 19.0, y - 20.0), (x - 19.6, y - 15.0), (x + 4.0, y - 15.0), (x + 4.4, y - 21.6)],
                      self.tint((70, 100, 140)))
            self.poly([(x - 23.0, y - 21.4), (x + 4.0, y - 23.6), (x + 5.0, y - 25.6), (x - 22.0, y - 23.4)],
                      self.tint((250, 252, 255)), 0.5, ink)
        self.items.append((y, paint))

    def vehicle(self, sprite, distance, lamps):
        """Queues a vehicle on the road at a distance from its start: it drives up, its wheels on the road."""
        (x, y), (dx, dy) = self.along(distance)
        right = dx >= 0.0
        image = sprite[1 if right else 0]
        angle = math.degrees(math.atan2(-dy, dx)) if right else math.degrees(math.atan2(dy, -dx))
        size = 0.3 * self.k
        small = image.resize((int(image.width * size + 0.5), int(image.height * size + 0.5)), Image.LANCZOS)
        box = small.getbbox()
        length = (box[2] - box[0]) / float(self.k)
        if self.snow:
            data = numpy.asarray(small, dtype=float).copy()
            grey = data[..., :3].mean(axis=-1, keepdims=True)
            data[..., :3] = (data[..., :3] * 0.7 + grey * 0.3) * 0.82
            small = T.to_image(data)
        # The wheels of the sprite stand on y = 58 of 64, in the middle of 96: turn around that point.
        pivot = (small.width / 2.0, small.height * VEHICLE_GROUND / VEHICLE_CELL[1])
        turned = small.convert("RGBa").rotate(angle, Image.BICUBIC, center=pivot).convert("RGBA")
        foot = (x, y + 1.2)

        def paint():
            self.image.alpha_composite(turned, (int(foot[0] * self.k - pivot[0] + 0.5),
                                                int(foot[1] * self.k - pivot[1] + 0.5)))
            self.draw = ImageDraw.Draw(self.image)
        self.items.append((y - 0.01, paint))
        if lamps:
            ux, uy = dx / math.hypot(dx, dy), dy / math.hypot(dx, dy)
            half = length / 2.0
            self.glows.append((x + ux * (half + 1.5), y + uy * (half + 1.5) - 1.6, 5.2, (255, 232, 150), 0.95))
            self.glows.append((x + ux * (half + 6.0), y + uy * (half + 6.0) - 0.6, 7.0, (255, 226, 150), 0.4))
            self.glows.append((x - ux * (half - 0.2), y - uy * (half - 0.2) - 2.2, 2.6, (255, 60, 44), 0.95))

    def forest(self):
        """Queues the firs: woods low on the slope and between the bends, none near the places nor on the road."""
        rng = random.Random(5150)
        table = lattice(59)
        top = self.top
        count = 0
        for row in range(0, 62):
            for column in range(0, 150):
                x = column * 6.6 + (rng.random() - 0.5) * 6.0
                y = 40.0 + row * 6.0 + (rng.random() - 0.5) * 5.0
                tall = 11.0 + 8.0 * rng.random() + 5.0 * T.smooth(180.0, 400.0, y)
                pick = rng.random()
                if not 0.0 <= x < ROAD_SIZE[0] or y > ROAD_SIZE[1] + 12.0:
                    continue
                if y - tall * 0.9 < top[int(x * self.k)] + 6.0:
                    continue
                wood = float(fbm(table, numpy.float64(x / 110.0), numpy.float64(y / 60.0), 3))
                low = float(T.smooth(250.0, 350.0, y + 0.06 * x))
                east = float(T.smooth(540.0, 660.0, x) * T.smooth(215.0, 260.0, y))
                west = float(T.smooth(330.0, 250.0, x) * T.smooth(270.0, 235.0, y) * T.smooth(60.0, 110.0, x)) * 0.7
                want = max(low * 0.95, east * 0.95, west) * (0.12 + 1.1 * float(T.smooth(0.36, 0.58, wood)))
                # The upper right stays bare: the snow fields of the heights.
                want *= float(T.smooth(210.0, 250.0, y + 0.1 * (x - 600.0)) if x > 560.0 else 1.0)
                if pick > want:
                    continue
                if not far_from_places(x, y - tall / 2.0, tall / 2.0) or not self.clear_of_road(x, y, tall * 0.3, tall):
                    continue
                if any(abs(x - cx) < wide * 0.75 and -wide < y - cy < wide * 0.5 + tall for cx, cy, wide in CHALETS):
                    continue
                self.fir(x, y, tall, rng)
                count += 1
        return count

    def finish(self):
        """Draws what was queued from the back to the front, the lights and the snowfall, and reduces the picture."""
        # The shadows first, on the ground.
        shades = list(self.shades)
        if shades:
            def paint(draw):
                for x, y, w, h in shades:
                    draw.ellipse(((x - w * 0.2) * self.k, (y - h) * self.k, (x + w * 1.5) * self.k, (y + h) * self.k),
                                 fill=255)
            self.veil(paint, self.tint(E.SNOW_DEEP) if not self.snow else (96, 110, 144),
                    0.4 if not self.snow else 0.26,
                      1.0)
        for _, paint in sorted(self.items, key=lambda item: item[0]):
            paint()
        if self.snow:
            for x, y, radius, color, alpha in self.glows:
                self.veil(lambda draw: draw.ellipse(((x - radius * 0.5) * self.k, (y - radius * 0.5) * self.k,
                                                     (x + radius * 0.5) * self.k, (y + radius * 0.5) * self.k),
                                                             fill=255),
                          color, alpha, radius * 0.22)
            # The flakes: small and many far away, larger and fewer in front, sparse over the places.
            rng = random.Random(9090)

            def flakes(draw):
                for _ in range(5200):
                    x = rng.random() * ROAD_SIZE[0]
                    y = rng.random() * ROAD_SIZE[1]
                    r = 0.45 + 1.5 * rng.random() ** 3
                    keep = rng.random()
                    near = min(math.hypot(x - px, y - py) for px, py in PLACES)
                    if near < CALM + 8.0 and (keep > 0.3 or r > 0.8):
                        continue
                    draw.ellipse(((x - r) * self.k, (y - r) * self.k, (x + r + 0.5) * self.k, (y + r * 1.3) * self.k),
                                 fill=int(150 + 105 * rng.random()))
            self.veil(flakes, WHITE, 0.9, 0.2)
        return self.image.convert("RGB").resize(ROAD_SIZE, Image.BOX)



def picture_road(snow, sprites):
    """A picture of the road, in the sun or under the snowfall, with the vehicles on it."""
    scene = Road(snow)
    scene.road()
    rng = random.Random(3131)
    for x, y, wide in CHALETS:
        if not far_from_places(x, y - wide * 0.4, wide * 0.62) or not scene.clear_of_road(x, y, wide * 0.5, wide * 0.7):
            raise ValueError("a chalet stands in a calm place or on the road")
        scene.chalet(x, y, wide, rng)
    scene.chalet(CHURCH[0], CHURCH[1], 26.0, rng, True)
    scene.lift()
    scene.forest()
    scene.shades = [(x, y, wide * 0.6, 2.2) for x, y, wide in CHALETS] + [(CHURCH[0], CHURCH[1], 16.0, 2.4),
                                                                       (LIFT[0] - 8.0, LIFT[1], 20.0, 2.6)]
    valley, village, heights = (scene.distance_of(place) for place in PLACES)
    if snow:
        # The queue between the valley and the village, then the snow plough which opens the way higher up.
        kinds = (0, 3, 1, 5, 4, 2, 6, 0, 1, 4, 3, 2, 5)
        low = valley + CALM + 14.0
        high = village - CALM - 12.0
        spot = low
        index = 0
        while spot < high:
            scene.vehicle(sprites[kinds[index % len(kinds)]], spot, True)
            spot += 19.0 if kinds[index % len(kinds)] != 6 else 23.0
            index += 1
        for kind, spot in ((1, valley - CALM - 16.0), (4, valley - CALM - 38.0), (0, valley - CALM - 66.0),
                           (8, village + CALM + 150.0)):
            scene.vehicle(sprites[kind], spot, True)
    else:
        for kind, spot in ((0, valley - CALM - 30.0), (6, valley + CALM + 70.0), (2, village - CALM - 36.0),
                           (4, village + CALM + 92.0), (7, village + CALM + 300.0), (1, heights - CALM - 40.0)):
            scene.vehicle(sprites[kind], spot, False)
    return scene.finish()


# --- The files ------------------------------------------------------------------------------------------------------

def opaque(image):
    """An opaque picture as it is written: the last bit of each channel dropped, for a lighter file."""
    return image.point(lambda value: min(254, value + 1) & 254)


PICTURES = (
    ("vehicles", "Six cars, the shuttle of the resort, a coach and a snow plough seen from the side, toward the left "
                 "then toward the right, cells of 96 by 64 pixels"),
    ("car-parks", "An open car park seen from the front and above, empty, a third full, two thirds full and full, "
                  "without then with snow, cells of 192 by 112 pixels"),
    ("road-clear", "The road from the valley to the village and to the heights "
                  "under the winter sun, 960 by 400 pixels"),
    ("road-snow", "The road from the valley to the village and to the heights under a heavy snowfall, with a queue of "
                  "cars, 960 by 400 pixels"),
)


def provenance(folder):
    """Writes the provenance record of the folder."""
    files = {}
    for name, comment in PICTURES:
        files[name + ".png"] = {
            "author": "Byron 3D Games Studio",
            "source": "generated",
            "license": "GPL-3.0-or-later",
            "tools": ["Claude", "Pillow 13.0.0", "NumPy 2.5.3"],
            "comment": comment + ", drawn by " + SCRIPT,
        }
    record = {"format": "game.provenance", "version": 1, "files": files}
    with open(os.path.join(folder, "provenance.json"), "w", encoding="utf-8", newline="\n") as output:
        json.dump(record, output, indent=2, ensure_ascii=False)
        output.write("\n")


def sheet(path, images):
    """Writes a contact sheet: the sheets at their size and as small as the game shows them, then the roads."""
    grounds = ((240, 246, 253), tuple(int(c) for c in T.MEADOW))
    panels = []
    for name, small in (("vehicles", 14.0 / 60.0), ("car-parks", 60.0 / 180.0)):
        if name not in images:
            continue
        image = images[name]
        for color in grounds:
            panel = Image.new("RGBA", image.size, color + (255,))
            panel.alpha_composite(image)
            panels.append(panel)
        for factor in (small, small * 2.0):
            size = (max(1, int(image.width * factor + 0.5)), max(1, int(image.height * factor + 0.5)))
            reduced = image.resize(size, Image.LANCZOS)
            for color in grounds:
                panel = Image.new("RGBA", size, color + (255,))
                panel.alpha_composite(reduced)
                panels.append(panel.resize((size[0] * 3, size[1] * 3), Image.NEAREST))
    rows = [panels, [images[name].convert("RGBA") for name in ("road-clear", "road-snow") if name in images]]
    rows = [row for row in rows if row]
    width = max(sum(panel.width + 8 for panel in row) for row in rows) + 8
    height = sum(max(panel.height for panel in row) + 8 for row in rows) + 8
    board = Image.new("RGB", (width, height), (24, 30, 46))
    top = 8
    for row in rows:
        left = 8
        for panel in row:
            board.paste(panel.convert("RGB"), (left, top))
            left += panel.width + 8
        top += max(panel.height for panel in row) + 8
    board.save(path, "PNG")


def main():
    """Writes every picture and the provenance record."""
    arguments = sys.argv[1:]
    only = None
    board = None
    folder = FOLDER
    while arguments:
        option = arguments.pop(0)
        if option == "--only" and arguments:
            only = arguments.pop(0).split(",")
        elif option == "--sheet" and arguments:
            board = arguments.pop(0)
        elif option == "--out" and arguments:
            folder = arguments.pop(0)
        else:
            print(__doc__)
            return 2
    names = [name for name, _ in PICTURES]
    if only is not None and any(name not in names for name in only):
        print(__doc__)
        return 2
    os.makedirs(folder, exist_ok=True)
    wanted = [name for name in names if only is None or name in only]
    images = {}
    cells = vehicle_cells()
    sprites = [[T.to_image(cell) for cell in pair] for pair in cells]
    for name in wanted:
        if name == "vehicles":
            images[name] = T.to_image(numpy.concatenate([numpy.concatenate(pair, axis=1) for pair in cells], axis=0))
        elif name == "car-parks":
            images[name] = sheet_car_parks()
        else:
            images[name] = opaque(picture_road(name == "road-snow", sprites)).convert("RGBA")
        images[name].save(os.path.join(folder, name + ".png"), "PNG", optimize=True)
    if only is None:
        provenance(folder)
        total = sum(os.path.getsize(os.path.join(folder, name)) for name in os.listdir(folder))
        if total > LIMIT:
            raise ValueError("the folder is heavier than " + str(LIMIT) + " bytes")
    if board:
        sheet(board, images)
    return 0


if __name__ == "__main__":
    sys.exit(main())
