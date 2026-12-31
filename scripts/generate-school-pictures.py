#!/usr/bin/env python3
"""Generates the enamel badges of the ski and snowboard school, one for each level of a class.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-school-pictures.py [--sheet contact-sheet.png]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/school/:
    badges.png       a sheet of 5 columns by 4 rows of cells of 192 by 192 pixels, one badge in each. A column is a
                     level, from 1 to 5. A row is a class: 0 children on skis, 1 children on a snowboard, 2 adults on
                     skis, 3 adults on a snowboard
    provenance.json  the provenance record of the folder
--sheet also writes a contact sheet, outside the resources: the badges on the cream felt of a collection and on dark
blue, at 192, 72 and 36 pixels.

A badge is an enamel pin of the school of the game, which belongs to no real school: there is no animal, no star, no
snowflake, no arrow, no flag, no letter and no digit on it. A badge is told by its drawing and by its outline.

The children collect "a day in the snow", in round shapes and bright colours: 1 a mitten, 2 a snowball and the track
it rolled, 3 a wooden sledge, 4 a snowman, 5 an igloo lit from inside at dusk. The adults collect "the way to the
summit", landscapes in deeper colours, each in a crest of its own: 1 a wooden signpost with blank arms, 2 a cairn, 3 a
mountain hut, 4 a track winding up to a pass between two mountains, 5 a summit with its bare pole at sunrise.

Both ages share the signs of progress. The enamel band inside the edge has the colour of the runs the class learns
on: green, green, blue, red, black. The metal goes from bronze to copper, silver, gold and bright gold, and the last
badge has a richer edge: beads around the igloo, a laurel of fir branches around the summit.

The two rows of an age show the same drawings: what differs is the gear the badge is pinned on, a pair of crossed
skis whose four ends show at the four corners, or one wide snowboard with round ends laid across, which shows at two
corners only.

A badge is drawn four times larger than its picture, as two plates, the gear and the badge above it. A plate is a
flat map of enamel colours, a mask of the metal which shows (the edge, and the thin walls between two enamels), and
its outline. It is then lit from the upper left: the metal takes its light from the slope of its relief, the edge of
the plate rounded and each wall a ridge; the enamel stays flat and bright, with the shadow of the walls on its upper
left and a soft glint. The badge casts a shadow on its gear, and the pin a small soft shadow inside its cell.

Each picture is truecolor with straight alpha on a transparent ground. Everything is drawn here, without third-party
material and without generative image model. Two runs give the same bytes: nothing is random and nothing reads a
clock.
"""
import json
import math
import os
import sys

import numpy
from PIL import Image, ImageChops, ImageDraw, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "school")
SCRIPT = "scripts/generate-school-pictures.py"

# The cell of a badge of the sheet, the levels of a class, and the factor of the larger drawing.
CELL = 192
LEVELS = 5
SCALE = 4

# The middle of a cell.
MID = CELL / 2.0

# The width of a wall of metal between two enamels, of the edge of a badge and of its band of enamel.
WALL = 2.3
RIM = 5.0
BAND = 8.5

# The grounds of the contact sheet: the cream felt of a collection, and dark blue.
FELT = (251, 244, 226)
NIGHT = (18, 48, 94)

# The colour of the runs a level learns on, for the band of its badge: green, green, blue, red, black.
RUNS = ((40, 168, 84), (40, 168, 84), (30, 118, 220), (226, 40, 48), (30, 30, 36))

# The metal of each level, from its shadow to its glint: bronze, copper, silver, gold and bright gold.
METALS = (
    ((74, 44, 24), (168, 112, 58), (226, 178, 112), (255, 232, 190)),
    ((104, 44, 40), (212, 122, 100), (250, 186, 164), (255, 232, 220)),
    ((84, 94, 114), (178, 190, 206), (232, 238, 246), (255, 255, 255)),
    ((128, 80, 14), (228, 172, 44), (255, 222, 110), (255, 248, 206)),
    ((150, 92, 8), (250, 194, 36), (255, 232, 120), (255, 252, 224)),
)

# The shadow a pin casts.
SHADOW = (8, 18, 46)

# The enamels shared by several badges.
WHITE = (252, 253, 255)
SNOW = (226, 238, 252)
ICE = (188, 216, 246)
COAL = (34, 38, 58)
WOOD = (176, 110, 54)
PLANK = (222, 160, 88)
FIR = (20, 96, 72)


class Plate:
    """One plate of a pin in the units of its picture, Y down, kept four times larger.

    A shape takes an enamel colour, or None for bare metal, and the width of the wall of metal around it. The plate
    keeps the map of the colours, the mask of the metal, the mask of its outline, a relief of the metal above its
    flat, and the lights which glow through its enamels.
    """

    def __init__(self):
        """Creates an empty plate."""
        size = CELL * SCALE
        self.color = Image.new("RGB", (size, size), (0, 0, 0))
        self.metal = Image.new("L", (size, size), 0)
        self.body = Image.new("L", (size, size), 0)
        self.relief = Image.new("L", (size, size), 0)
        self.lights = []
        self._pens()

    def _pens(self):
        """Takes the pens of the pictures of the plate."""
        self.draw_color = ImageDraw.Draw(self.color)
        self.draw_metal = ImageDraw.Draw(self.metal)
        self.draw_body = ImageDraw.Draw(self.body)
        self.draw_relief = ImageDraw.Draw(self.relief)

    def _paint(self, paint, color, wall):
        """Paints a shape, given by a function which fills it on a picture with a value, grown by a width."""
        if wall:
            paint(self.draw_metal, 255, wall)
        paint(self.draw_body, 255, wall)
        if color is None:
            paint(self.draw_metal, 255, 0.0)
        else:
            paint(self.draw_metal, 0, 0.0)
            paint(self.draw_color, tuple(color), 0.0)

    def poly(self, points, color, wall=WALL, round_=0.0):
        """Fills a polygon, its corners rounded by a radius when one is given (the shape grows by that radius)."""
        points = list(points)

        def paint(draw, value, grow):
            """Fills the polygon on a picture."""
            draw.polygon([(x * SCALE, y * SCALE) for x, y in points], fill=value)
            if round_ + grow > 0.0:
                stroke(draw, points, 2.0 * (round_ + grow), value, True)

        self._paint(paint, color, wall)

    def line(self, points, width, color, wall=WALL, closed=False):
        """Draws a line through points, with round ends and joints."""
        points = list(points)
        self._paint(lambda draw, value, grow: stroke(draw, points, width + 2.0 * grow, value, closed), color, wall)

    def disc(self, x, y, radius, color, wall=WALL):
        """Fills a disc."""
        self.line(((x, y),), 2.0 * radius, color, wall)

    def box(self, x0, y0, x1, y1, radius, color, wall=WALL):
        """Fills a rectangle with rounded corners."""
        self.poly(((x0 + radius, y0 + radius), (x1 - radius, y0 + radius), (x1 - radius, y1 - radius),
                   (x0 + radius, y1 - radius)), color, wall, radius)

    def bead(self, x, y, radius):
        """Adds a bead of metal: a disc which stands above the flat of the metal."""
        self.disc(x, y, radius, None, 0.0)
        box = ((x - radius) * SCALE, (y - radius) * SCALE, (x + radius) * SCALE, (y + radius) * SCALE)
        self.draw_relief.ellipse(box, fill=255)

    def light(self, x, y, radius, color, strength):
        """Adds a light which glows through the enamels around a point."""
        self.lights.append((x, y, radius, color, strength))

    def frame(self, outline, band, beads=0.0):
        """Ends a badge: keeps the drawing inside an outline, then lays its band of enamel and its edge of metal."""
        body = inside(outline, 0.0)
        ring = inside(outline, RIM)
        hole = inside(outline, RIM + BAND)
        scene = inside(outline, RIM + BAND + WALL)
        self.color.paste(Image.new("RGB", self.color.size, tuple(band)), (0, 0), ImageChops.invert(scene))
        metal = ImageChops.lighter(ImageChops.subtract(body, ring), ImageChops.subtract(hole, scene))
        self.metal = ImageChops.lighter(ImageChops.multiply(self.metal, scene), metal)
        self.body = body
        self._pens()
        if beads:
            length = sum(math.hypot(x1 - x0, y1 - y0) for (x0, y0), (x1, y1) in zip(outline, outline[1:] + outline[:1]))
            count = int(round(length / (2.0 * beads + 0.9)))
            for x, y in spaced(outline, count):
                self.bead(x, y, beads)


def stroke(draw, points, width, value, closed):
    """Draws on a larger drawing a line with round ends and joints."""
    points = list(points)
    if closed:
        points.append(points[0])
    half = width / 2.0
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        length = math.hypot(x1 - x0, y1 - y0)
        if length > 1e-9:
            nx, ny = -(y1 - y0) / length * half, (x1 - x0) / length * half
            quad = ((x0 + nx, y0 + ny), (x1 + nx, y1 + ny), (x1 - nx, y1 - ny), (x0 - nx, y0 - ny))
            draw.polygon([(x * SCALE, y * SCALE) for x, y in quad], fill=value)
    for x, y in points:
        draw.ellipse(((x - half) * SCALE, (y - half) * SCALE, (x + half) * SCALE, (y + half) * SCALE), fill=value)


def inside(outline, inset):
    """Returns the mask of a closed outline, shrunk by a distance."""
    mask = Image.new("L", (CELL * SCALE, CELL * SCALE), 0)
    draw = ImageDraw.Draw(mask)
    draw.polygon([(x * SCALE, y * SCALE) for x, y in outline], fill=255)
    if inset > 0.0:
        stroke(draw, outline, 2.0 * inset, 0, True)
    return mask


# --- Outlines and shared shapes -------------------------------------------------------------------------------------

def polar(x, y, radius, angle):
    """Point at a distance of another in a direction, in degrees, clockwise on the picture from the right."""
    return x + radius * math.cos(math.radians(angle)), y + radius * math.sin(math.radians(angle))


def arc_points(x, y, radius, start, end, step=3.0):
    """Points of an arc of circle from an angle to another, in degrees, clockwise on the picture from the right."""
    count = max(2, int(abs(end - start) / step) + 1)
    return [polar(x, y, radius, start + (end - start) * index / count) for index in range(count + 1)]


def ellipse(x, y, radius_x, radius_y, turn=0.0, count=120):
    """Outline of an ellipse, turned by an angle in degrees."""
    cos, sin = math.cos(math.radians(turn)), math.sin(math.radians(turn))
    points = []
    for index in range(count):
        a, b = radius_x * math.cos(math.tau * index / count), radius_y * math.sin(math.tau * index / count)
        points.append((x + a * cos - b * sin, y + a * sin + b * cos))
    return points


def curve(start, control, end, count=20):
    """Points of a curve from a point to another, pulled by a third."""
    points = []
    for index in range(count + 1):
        t = index / count
        a, b, c = (1.0 - t) * (1.0 - t), 2.0 * t * (1.0 - t), t * t
        points.append((a * start[0] + b * control[0] + c * end[0], a * start[1] + b * control[1] + c * end[1]))
    return points


def fillet(points, radius):
    """Outline of a polygon whose corners are rounded by a radius."""
    points = list(points)
    out = []
    count = len(points)
    for index in range(count):
        before, corner, after = points[index - 1], points[index], points[(index + 1) % count]
        ends = []
        for other in (before, after):
            length = math.hypot(other[0] - corner[0], other[1] - corner[1])
            reach = min(radius, length / 2.0) / length
            ends.append((corner[0] + (other[0] - corner[0]) * reach, corner[1] + (other[1] - corner[1]) * reach))
        out += curve(ends[0], corner, ends[1], 10)
    return out


def turned(points, x, y, angle):
    """Points turned around another by an angle, in degrees, clockwise on the picture."""
    cos, sin = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    return [(x + (px - x) * cos - (py - y) * sin, y + (px - x) * sin + (py - y) * cos) for px, py in points]


def spaced(outline, count):
    """Points at equal distances along a closed outline."""
    closed = list(outline) + [outline[0]]
    lengths = [math.hypot(x1 - x0, y1 - y0) for (x0, y0), (x1, y1) in zip(closed, closed[1:])]
    total = sum(lengths)
    points = []
    segment = 0
    walked = 0.0
    for index in range(count):
        target = total * index / count
        while walked + lengths[segment] < target:
            walked += lengths[segment]
            segment += 1
        t = (target - walked) / max(lengths[segment], 1e-9)
        (x0, y0), (x1, y1) = closed[segment], closed[segment + 1]
        points.append((x0 + (x1 - x0) * t, y0 + (y1 - y0) * t))
    return points


def ribbon(middle, first, last, steps=60):
    """Outline of a band which follows a line given by a function of 0 to 1, from a width to another."""
    left = []
    right = []
    for index in range(steps + 1):
        t = index / steps
        x, y = middle(t)
        ahead = middle(min(1.0, t + 0.01))
        back = middle(max(0.0, t - 0.01))
        dx, dy = ahead[0] - back[0], ahead[1] - back[1]
        length = math.hypot(dx, dy)
        half = (first + (last - first) * t) / 2.0
        left.append((x - dy / length * half, y + dx / length * half))
        right.append((x + dy / length * half, y - dx / length * half))
    return left + right[::-1]


def scallops(x, y, radius, depth, count):
    """Outline of a circle edged by round scallops."""
    points = []
    for index in range(360):
        angle = math.tau * index / 360
        reach = radius + depth * abs(math.sin(count * angle / 2.0))
        points.append((x + reach * math.cos(angle), y + reach * math.sin(angle)))
    return points


def squircle(x, y, radius, power=4.0, count=160):
    """Outline of a square with full round corners."""
    points = []
    for index in range(count):
        angle = math.tau * index / count
        cos, sin = math.cos(angle), math.sin(angle)
        points.append((x + radius * math.copysign(abs(cos) ** (2.0 / power), cos),
                       y + radius * math.copysign(abs(sin) ** (2.0 / power), sin)))
    return points


def dome(x, top, half, bottom, corner):
    """Outline of a dome: a half circle over short sides and a flat bottom with round corners."""
    points = arc_points(x, top + half, half, 180.0, 360.0)
    points += arc_points(x + half - corner, bottom - corner, corner, 0.0, 90.0)
    points += arc_points(x - half + corner, bottom - corner, corner, 90.0, 180.0)
    return points


def shield(x, top, half, side, tip, corner=9.0):
    """Outline of a shield: a flat top with round corners, straight sides down to a height, then curves to its tip."""
    points = arc_points(x - half + corner, top + corner, corner, 180.0, 270.0)
    points += arc_points(x + half - corner, top + corner, corner, 270.0, 360.0)
    points += curve((x + half, side), (x + half, side + (tip - side) * 0.72), (x, tip))
    points += curve((x, tip), (x - half, side + (tip - side) * 0.72), (x - half, side))[1:]
    return points


def notched(x, top, half, dip, side, tip):
    """Outline of a shield whose top dips between two horns, as a pass between two summits."""
    points = curve((x - half, top), (x, top + 2.0 * dip), (x + half, top), 30)
    points += curve((x + half, top), (x + half + 5.0, (top + side) / 2.0), (x + half - 2.0, side), 12)[1:]
    points += curve((x + half - 2.0, side), (x + half - 6.0, side + (tip - side) * 0.7), (x, tip))[1:]
    points += curve((x, tip), (x - half + 6.0, side + (tip - side) * 0.7), (x - half + 2.0, side))[1:]
    points += curve((x - half + 2.0, side), (x - half - 5.0, (top + side) / 2.0), (x - half, top), 12)[1:-1]
    return points


def spire(x, top, half, shoulder, side, tip):
    """Outline of a crest which ends in a point above, as a summit, and in a round tip below."""
    points = curve((x, top), (x + half * 0.42, shoulder - 4.0), (x + half, shoulder), 14)
    points += curve((x + half, side), (x + half, side + (tip - side) * 0.75), (x, tip))
    points += curve((x, tip), (x - half, side + (tip - side) * 0.75), (x - half, side))[1:]
    points += curve((x - half, shoulder), (x - half * 0.42, shoulder - 4.0), (x, top), 14)[:-1]
    return points


def fir(plate, x, base, height, half, color=FIR):
    """Draws a small fir: three tiers of enamel on a trunk of metal."""
    top = base - height
    plate.line(((x, base - height * 0.2), (x, base)), 2.6, None, 0.0)
    for start, end, reach in ((0.46, 0.92, 1.0), (0.22, 0.66, 0.78), (0.0, 0.4, 0.54)):
        plate.poly(((x, top + height * start), (x + half * reach, top + height * end),
                    (x - half * reach, top + height * end)), color, WALL * 0.8, 0.8)


def peak(plate, left, top, right, base, rock, cap, snow=WHITE):
    """Draws a mountain with its cap of snow, cut by a jagged edge at a part of its height."""
    plate.poly(((left, base), top, (right, base)), rock, WALL, 1.0)
    depth = (base - top[1]) * cap
    west = top[0] + (left - top[0]) * cap
    east = top[0] + (right - top[0]) * cap
    edge = []
    for index in range(5):
        t = index / 4.0
        edge.append((east + (west - east) * t, top[1] + depth + (-0.3 * depth if index % 2 else 0.1 * depth)))
    plate.poly([top] + edge, snow, WALL * 0.8, 0.6)


# --- The gear -------------------------------------------------------------------------------------------------------

def ski(plate, tail, tip, width, color, stripe):
    """Draws a ski from its tail to its round tip, with a stripe of another enamel before the tip."""
    length = math.hypot(tip[0] - tail[0], tip[1] - tail[1])
    ux, uy = (tip[0] - tail[0]) / length, (tip[1] - tail[1]) / length

    def at(along, across):
        """Returns a point of the ski, along it from its tail and across it."""
        return tail[0] + ux * along - uy * across, tail[1] + uy * along + ux * across

    half = width / 2.0
    shape = [at(0.0, -half)]
    shape += [at(length - 20.0 + 20.0 * math.cos(math.radians(angle)), half * math.sin(math.radians(angle)))
              for angle in range(-90, 91, 10)]
    shape += [at(0.0, half)]
    plate.poly(shape, color, WALL, 1.6)
    for start in (length - 44.0, 8.0):
        plate.poly((at(start, -half - 1.6), at(start + 12.0, -half - 1.6), at(start + 12.0, half + 1.6),
                    at(start, half + 1.6)), stripe, WALL * 0.8)


def skis(plate, color, stripe):
    """Draws a pair of crossed skis, whose tips show at the upper corners and whose tails at the lower ones."""
    ski(plate, (173.0, 173.0), (15.0, 13.0), 15.0, color, stripe)
    ski(plate, (19.0, 173.0), (177.0, 13.0), 15.0, color, stripe)


def snowboard(plate, color, stripe):
    """Draws one wide snowboard with round ends, laid across from the lower left to the upper right."""
    tail, nose = (39.0, 153.0), (153.0, 39.0)
    width = 44.0
    plate.line((tail, nose), width, color)
    length = math.hypot(nose[0] - tail[0], nose[1] - tail[1])
    ux, uy = (nose[0] - tail[0]) / length, (nose[1] - tail[1]) / length
    half = width / 2.0
    for start in (-6.0, length - 6.0):
        plate.poly(((tail[0] + ux * start - uy * half, tail[1] + uy * start + ux * half),
                    (tail[0] + ux * (start + 12.0) - uy * half, tail[1] + uy * (start + 12.0) + ux * half),
                    (tail[0] + ux * (start + 12.0) + uy * half, tail[1] + uy * (start + 12.0) - ux * half),
                    (tail[0] + ux * start + uy * half, tail[1] + uy * start - ux * half)), stripe, WALL * 0.8)


def laurel(plate):
    """Draws a laurel of fir branches around the lower half of a badge: two stems of metal and their green twigs."""
    centre = (MID, 100.0)
    for side in (-1.0, 1.0):
        angles = [90.0 + side * (11.0 + 10.8 * index) for index in range(12)]
        stem = [polar(centre[0], centre[1], 77.0, angle) for angle in angles]
        for index, angle in enumerate(angles):
            x, y = polar(centre[0], centre[1], 77.0, angle)
            for lean in (38.0, -38.0):
                tilt = angle + side * (90.0 + lean)
                tip_x, tip_y = polar(x, y, 13.0 if index < 11 else 10.0, tilt)
                middle = ((x + tip_x) / 2.0, (y + tip_y) / 2.0)
                turn = math.degrees(math.atan2(tip_y - y, tip_x - x))
                plate.poly(ellipse(middle[0], middle[1], 7.5, 2.7, turn, 40), (26, 132, 84), WALL * 0.8)
        plate.line(stem, 3.2, None, 0.0)
    plate.bead(centre[0], centre[1] + 79.0, 4.6)


# --- The badges of the children: a day in the snow ------------------------------------------------------------------

def badge_mitten(plate, level):
    """Draws a red mitten with its cuff, in a circle."""
    plate.box(0, 0, CELL, CELL, 0.0, (255, 204, 44), 0.0)
    for x, y in ((56, 70), (140, 92), (62, 128), (128, 48), (146, 132), (84, 44)):
        plate.disc(x, y, 4.2, WHITE, WALL * 0.7)
    x, y = MID + 3.0, MID - 2.0
    red = (232, 44, 58)
    thumb = [(x - 20.0, y + 12.0), (x - 36.0, y - 6.0)]
    body = [(x - 24.0, y + 30.0)] + arc_points(x, y - 14.0, 24.0, 180.0, 360.0) + [(x + 24.0, y + 30.0)]
    stripe = ((x - 24.0, y - 6.0), (x + 24.0, y - 6.0), (x + 24.0, y + 6.0), (x - 24.0, y + 6.0))
    cuff = ((x - 26.0, y + 30.0), (x + 26.0, y + 30.0), (x + 26.0, y + 44.0), (x - 26.0, y + 44.0))
    ribs = [((x + offset, y + 29.0), (x + offset, y + 45.0)) for offset in (-16.0, -5.5, 5.5, 16.0)]
    turn = 12.0
    plate.line(turned(thumb, MID, MID, turn), 19.0, red)
    plate.poly(turned(body, MID, MID, turn), red)
    plate.poly(turned(stripe, MID, MID, turn), WHITE, WALL * 0.9)
    plate.poly(turned(cuff, MID, MID, turn), (38, 186, 204), WALL, 3.5)
    for rib in ribs:
        plate.line(turned(rib, MID, MID, turn), WALL * 0.9, None, 0.0)
    plate.frame(ellipse(MID, MID, 74.0, 74.0), RUNS[level])


def badge_snowball(plate, level):
    """Draws a big snowball at the foot of the track it rolled down a slope, under the sun, in a scalloped circle."""
    plate.box(0, 0, CELL, CELL, 0.0, (40, 150, 240), 0.0)
    plate.disc(92.0, 52.0, 11.0, (255, 214, 60))
    edge = curve((0.0, 60.0), (70.0, 78.0), (CELL, 150.0), 30)
    plate.poly(edge + [(CELL, CELL), (0.0, CELL)], (150, 196, 244))
    plate.poly([(x, y + 13.0) for x, y in edge] + [(CELL, CELL), (0.0, CELL)], (226, 238, 252), WALL * 0.9)
    plate.disc(115.0, 97.0, 28.0, (176, 210, 246))
    plate.disc(110.5, 92.5, 21.5, WHITE, 0.0)
    plate.disc(66.0, 128.0, 9.0, WHITE)
    plate.disc(86.0, 137.0, 6.0, WHITE)
    plate.frame(scallops(MID, MID, 69.0, 6.0, 9), RUNS[level])


def badge_sledge(plate, level):
    """Draws a wooden sledge on the snow, its runners curled up in front, in a rounded square."""
    plate.box(0, 0, CELL, CELL, 0.0, (104, 92, 228), 0.0)
    for x, y in ((54, 56), (88, 46), (132, 54), (112, 70), (70, 72), (146, 76)):
        plate.disc(x, y, 3.8, WHITE, WALL * 0.7)
    ground = curve((0.0, 138.0), (96.0, 126.0), (CELL, 140.0), 24) + [(CELL, CELL), (0.0, CELL)]
    plate.poly(ground, SNOW)
    red = (236, 48, 56)
    runner = [(46.0, 130.0), (124.0, 130.0)] + curve((124.0, 130.0), (153.0, 129.0), (147.0, 98.0), 12)[1:]
    for x in (60.0, 90.0, 120.0):
        plate.line(((x, 106.0), (x, 126.0)), 5.0, (216, 122, 34), WALL * 0.9)
    plate.line(runner, 8.0, red)
    plate.box(44.0, 86.0, 142.0, 104.0, 5.0, (252, 172, 44))
    for x in (68.5, 93.0, 117.5):
        plate.line(((x, 86.5), (x, 103.5)), WALL * 0.8, None, 0.0)
    plate.frame(squircle(MID, MID, 73.0), RUNS[level])


def badge_snowman(plate, level):
    """Draws a snowman with a hat, a scarf and a carrot for a nose, in a tall oval."""
    plate.box(0, 0, CELL, CELL, 0.0, (250, 104, 124), 0.0)
    for x, y in ((62, 62), (132, 56), (56, 100), (140, 96), (70, 36)):
        plate.disc(x, y, 3.8, WHITE, WALL * 0.7)
    ground = curve((0.0, 142.0), (96.0, 132.0), (CELL, 142.0), 20) + [(CELL, CELL), (0.0, CELL)]
    plate.poly(ground, ICE)
    for side in (-1.0, 1.0):
        plate.line(((MID + side * 20.0, 120.0), (MID + side * 40.0, 102.0)), 3.0, None, 0.0)
        plate.line(((MID + side * 33.0, 108.0), (MID + side * 36.0, 98.0)), 2.4, None, 0.0)
    plate.disc(MID, 130.0, 27.0, WHITE)
    plate.disc(MID, 89.0, 19.0, WHITE)
    green = (32, 176, 96)
    plate.line(((MID + 10.0, 108.0), (MID + 15.0, 126.0)), 8.0, green)
    plate.line(((MID - 15.0, 104.0), (MID, 108.0), (MID + 15.0, 104.0)), 8.0, green)
    plate.box(MID - 13.0, 46.0, MID + 13.0, 72.0, 2.0, COAL)
    plate.line(((MID - 21.0, 72.0), (MID + 21.0, 72.0)), 5.5, COAL)
    plate.line(((MID - 12.5, 62.0), (MID + 12.5, 62.0)), 4.0, (250, 204, 60), 0.0)
    plate.poly(((MID + 1.0, 87.0), (MID + 24.0, 92.5), (MID + 1.0, 96.0)), (255, 136, 30), WALL * 0.8, 0.8)
    for x, y in ((MID - 8.0, 84.0), (MID + 7.0, 82.0), (MID, 122.0), (MID, 136.0)):
        plate.disc(x, y, 2.9, COAL, 0.0)
    plate.frame(ellipse(MID, MID, 64.0, 78.0), RUNS[level])


def badge_igloo(plate, level):
    """Draws an igloo lit from inside at dusk, under a moon, in a dome edged by beads."""
    plate.box(0, 0, CELL, CELL, 0.0, (52, 40, 128), 0.0)
    plate.poly(curve((0.0, 78.0), (96.0, 66.0), (CELL, 78.0), 20) + [(CELL, CELL), (0.0, CELL)], (176, 60, 150))
    plate.poly(curve((0.0, 100.0), (96.0, 90.0), (CELL, 100.0), 20) + [(CELL, CELL), (0.0, CELL)], (255, 138, 70))
    moon = arc_points(128.0, 52.0, 12.0, -70.0, 160.0) + arc_points(123.0, 47.0, 10.0, 135.0, -45.0)
    plate.poly(moon, (255, 236, 170), WALL * 0.8)
    plate.poly(curve((0.0, 132.0), (96.0, 126.0), (CELL, 132.0), 20) + [(CELL, CELL), (0.0, CELL)], (150, 164, 236))
    x, base = MID, 136.0
    plate.poly(arc_points(x, base, 42.0, 180.0, 360.0), SNOW)
    for radius in (28.0, 14.0):
        plate.line(arc_points(x, base, radius, 180.0, 360.0), WALL * 0.8, None, 0.0)
    for inner, outer, angles in ((28.0, 42.0, (208.0, 240.0, 270.0, 300.0, 332.0)),
                                 (14.0, 28.0, (222.0, 258.0, 290.0, 318.0)), (0.0, 14.0, (270.0,))):
        for angle in angles:
            plate.line((polar(x, base, inner, angle), polar(x, base, outer, angle)), WALL * 0.8, None, 0.0)
    plate.poly(ellipse(x, base + 9.0, 30.0, 7.0), (255, 214, 130), WALL * 0.8)
    plate.poly([(x - 17.0, base + 2.0)] + arc_points(x, base - 8.0, 17.0, 180.0, 360.0) + [(x + 17.0, base + 2.0)],
               WHITE)
    plate.poly([(x - 9.5, base + 2.0)] + arc_points(x, base - 7.0, 9.5, 180.0, 360.0) + [(x + 9.5, base + 2.0)],
               (255, 196, 40), WALL * 0.9)
    plate.light(x, base - 4.0, 30.0, (255, 190, 70), 0.55)
    plate.frame(dome(MID, 24.0, 70.0, 164.0, 24.0), RUNS[level], 3.3)


# --- The badges of the adults: the way to the summit ----------------------------------------------------------------

def badge_signpost(plate, level):
    """Draws a wooden signpost with two blank arms in front of a valley, in a shield."""
    plate.box(0, 0, CELL, CELL, 0.0, (46, 122, 164), 0.0)
    peak(plate, 14.0, (58.0, 62.0), 108.0, 140.0, (70, 96, 150), 0.34)
    peak(plate, 84.0, (138.0, 54.0), 190.0, 140.0, (52, 76, 130), 0.34)
    plate.poly(curve((0.0, 112.0), (70.0, 96.0), (CELL, 122.0), 24) + [(CELL, CELL), (0.0, CELL)], (22, 92, 74))
    plate.poly(curve((0.0, 140.0), (110.0, 122.0), (CELL, 134.0), 24) + [(CELL, CELL), (0.0, CELL)], SNOW)
    post = MID - 2.0
    plate.line(((post, 164.0), (post, 52.0)), 9.0, (132, 80, 42))
    plate.poly(turned(((post - 8.0, 60.0), (post + 44.0, 60.0), (post + 44.0, 76.0), (post - 8.0, 76.0)), post, 68.0,
                      -5.0), PLANK, WALL, 2.0)
    plate.poly(turned(((post - 46.0, 88.0), (post + 8.0, 88.0), (post + 8.0, 104.0), (post - 46.0, 104.0)), post,
                      96.0, 4.0), (240, 188, 112), WALL, 2.0)
    for y in (68.0, 96.0):
        plate.disc(post, y, 1.9, None, 0.0)
    plate.frame(shield(MID, 22.0, 62.0, 92.0, 174.0), RUNS[level])


def stone(plate, x, y, half, flat, turn, color):
    """Draws a stone of a cairn: a flat pebble, turned by an angle."""
    plate.poly(pebble(x, y, half, flat, turn), color)


def pebble(x, y, half, flat, turn):
    """Outline of a flat pebble: a wide shape between an ellipse and a rectangle."""
    points = []
    for index in range(80):
        angle = math.tau * index / 80
        cos, sin = math.cos(angle), math.sin(angle)
        points.append((x + half * math.copysign(abs(cos) ** 0.72, cos), y + flat * math.copysign(abs(sin) ** 0.8, sin)))
    return turned(points, x, y, turn)


def badge_cairn(plate, level):
    """Draws a cairn, flat stones stacked on a ridge in front of far summits, in a hexagon."""
    plate.box(0, 0, CELL, CELL, 0.0, (16, 92, 124), 0.0)
    plate.poly(curve((0.0, 86.0), (96.0, 70.0), (CELL, 86.0), 20) + [(CELL, CELL), (0.0, CELL)], (250, 190, 120))
    peak(plate, -6.0, (44.0, 74.0), 96.0, 150.0, (40, 66, 120), 0.36)
    peak(plate, 96.0, (150.0, 80.0), 200.0, 150.0, (58, 86, 144), 0.36)
    plate.poly(curve((0.0, 150.0), (96.0, 134.0), (CELL, 150.0), 20) + [(CELL, CELL), (0.0, CELL)], SNOW)
    stones = ((MID, 138.0, 34.0, 10.5, 2.0, (150, 154, 172)), (MID + 3.0, 118.0, 27.0, 9.5, -4.0, (214, 206, 196)),
              (MID - 3.0, 100.0, 21.0, 8.5, 3.0, (164, 168, 186)), (MID + 2.0, 84.0, 15.5, 7.5, -5.0, (228, 220, 208)),
              (MID - 1.0, 70.0, 10.0, 6.5, 4.0, (156, 160, 180)), (MID + 1.0, 58.5, 5.6, 4.8, 0.0, (220, 212, 200)))
    for x, y, half, flat, turn, color in stones:
        stone(plate, x, y, half, flat, turn, color)
    plate.frame(fillet([polar(MID, MID, 80.0, -90.0 + 60.0 * index) for index in range(6)], 12.0), RUNS[level])


def badge_hut(plate, level):
    """Draws a mountain hut under the snow, its window lit, between two firs, in a crest with a gable."""
    plate.box(0, 0, CELL, CELL, 0.0, (28, 60, 132), 0.0)
    peak(plate, 30.0, (112.0, 40.0), 190.0, 140.0, (78, 106, 164), 0.3)
    plate.poly(curve((0.0, 138.0), (96.0, 128.0), (CELL, 138.0), 20) + [(CELL, CELL), (0.0, CELL)], SNOW)
    fir(plate, 50.0, 142.0, 46.0, 13.0)
    fir(plate, 146.0, 140.0, 38.0, 11.0)
    wall = (134, 74, 40)
    plate.box(122.0, 78.0, 133.0, 100.0, 1.0, (116, 122, 144))
    plate.box(120.0, 73.0, 135.0, 79.0, 2.0, WHITE, WALL * 0.8)
    plate.poly(((66.0, 108.0), (96.0, 86.0), (126.0, 108.0), (126.0, 146.0), (66.0, 146.0)), wall)
    plate.poly(((66.0, 134.0), (126.0, 134.0), (126.0, 146.0), (66.0, 146.0)), (150, 154, 170), WALL * 0.8)
    plate.line(((58.0, 110.0), (96.0, 82.0), (134.0, 110.0)), 8.5, WHITE)
    plate.box(73.0, 112.0, 91.0, 128.0, 1.5, (255, 204, 70), WALL * 0.9)
    plate.line(((82.0, 112.0), (82.0, 128.0)), WALL * 0.7, None, 0.0)
    plate.line(((73.0, 120.0), (91.0, 120.0)), WALL * 0.7, None, 0.0)
    plate.box(101.0, 114.0, 117.0, 146.0, 1.5, (84, 44, 30), WALL * 0.9)
    plate.disc(96.0, 99.0, 3.2, (255, 204, 70), WALL * 0.7)
    plate.light(82.0, 120.0, 16.0, (255, 200, 90), 0.35)
    outline = fillet(((MID, 14.0), (166.0, 64.0), (154.0, 170.0), (38.0, 170.0), (26.0, 64.0)), 13.0)
    plate.frame(outline, RUNS[level])


def badge_pass(plate, level):
    """Draws a track which winds up to a pass between two mountains, in a shield whose top dips as the pass."""
    plate.box(0, 0, CELL, CELL, 0.0, (250, 200, 104), 0.0)
    plate.disc(MID + 1.0, 96.0, 13.0, (255, 240, 184), WALL * 0.9)
    peak(plate, 72.0, (146.0, 48.0), 224.0, 152.0, (92, 84, 164), 0.32)
    peak(plate, -14.0, (50.0, 42.0), 120.0, 152.0, (52, 50, 120), 0.32)
    plate.poly(curve((0.0, 130.0), (96.0, 104.0), (CELL, 130.0), 24) + [(CELL, CELL), (0.0, CELL)], SNOW)

    def middle(t):
        """Returns the middle of the track at a part of its way, from the pass down to the front."""
        return 97.0 - 4.0 * t + (3.0 + 19.0 * t) * math.sin(math.tau * 1.1 * t + 0.3), 118.0 + 54.0 * t

    plate.poly(ribbon(middle, 5.0, 24.0), (190, 120, 66), WALL * 0.9)
    fir(plate, 60.0, 146.0, 24.0, 7.5)
    fir(plate, 136.0, 142.0, 22.0, 7.0)
    plate.frame(notched(MID, 22.0, 62.0, 13.0, 98.0, 176.0), RUNS[level])


def badge_summit(plate, level):
    """Draws a summit with its bare pole in the rays of the rising sun, in a pointed crest."""
    sun = (128.0, 100.0)
    plate.box(0, 0, CELL, CELL, 0.0, (255, 180, 56), 0.0)
    for index in range(0, 12, 2):
        start = 150.0 + 20.0 * index
        plate.poly((sun, polar(sun[0], sun[1], 170.0, start), polar(sun[0], sun[1], 170.0, start + 20.0)),
                   (238, 96, 52), WALL * 0.7)
    plate.disc(sun[0], sun[1], 21.0, (255, 238, 150))
    top = (MID - 6.0, 58.0)
    plate.line((top, (top[0], top[1] - 18.0)), 3.4, None, 0.0)
    plate.bead(top[0], top[1] - 20.0, 3.8)
    plate.poly(((22.0, 164.0), top, (172.0, 164.0)), WHITE, WALL, 1.0)
    shade = [top, (top[0] - 5.0, 80.0), (top[0] + 5.0, 92.0), (top[0] - 9.0, 112.0), (top[0] + 3.0, 126.0),
             (top[0] - 8.0, 164.0), (22.0, 164.0)]
    plate.poly(shade, (72, 110, 196), WALL * 0.8, 0.6)
    plate.poly(curve((0.0, 152.0), (56.0, 130.0), (118.0, 160.0), 20) + [(118.0, CELL), (0.0, CELL)], (22, 40, 96))
    plate.poly(curve((70.0, 166.0), (130.0, 140.0), (CELL, 150.0), 20) + [(CELL, CELL), (70.0, CELL)], (40, 66, 136))
    plate.frame(spire(MID, 20.0, 56.0, 66.0, 104.0, 168.0), RUNS[level])


# Name, drawing and comment of the badge of each level, for the children then for the adults.
CHILDREN = (
    ("mitten", badge_mitten, "a mitten"),
    ("snowball", badge_snowball, "a snowball and the track it rolled down a slope"),
    ("sledge", badge_sledge, "a wooden sledge"),
    ("snowman", badge_snowman, "a snowman"),
    ("igloo", badge_igloo, "an igloo lit from inside at dusk, edged by beads"),
)
ADULTS = (
    ("signpost", badge_signpost, "a wooden signpost with blank arms"),
    ("cairn", badge_cairn, "a cairn"),
    ("hut", badge_hut, "a mountain hut"),
    ("pass", badge_pass, "a track winding up to a pass between two mountains"),
    ("summit", badge_summit, "a summit with its bare pole at sunrise, in a laurel of fir branches"),
)

# Each row of the sheet: its badges, whether its gear is a snowboard, the enamel of the gear and of its stripes.
ROWS = (
    (CHILDREN, False, (255, 120, 30), WHITE),
    (CHILDREN, True, (236, 56, 150), (255, 220, 60)),
    (ADULTS, False, (168, 40, 56), (240, 228, 196)),
    (ADULTS, True, (16, 138, 150), (240, 228, 196)),
)


# --- Light ----------------------------------------------------------------------------------------------------------

def values(image):
    """Returns a mask as numbers from 0 to 1."""
    return numpy.asarray(image, dtype=float) / 255.0


def soft(image, radius):
    """Returns a mask blurred by a radius of the picture, as numbers from 0 to 1."""
    return values(image.filter(ImageFilter.GaussianBlur(radius * SCALE)))


def moved(array, right, down):
    """Returns an array moved by a distance of the picture, empty where nothing comes."""
    dx, dy = int(round(right * SCALE)), int(round(down * SCALE))
    out = numpy.zeros_like(array)
    height, width = array.shape[:2]
    out[max(0, dy):height + min(0, dy), max(0, dx):width + min(0, dx)] = \
        array[max(0, -dy):height + min(0, -dy), max(0, -dx):width + min(0, -dx)]
    return out


def ramp(level, stops):
    """Returns the colour of a metal for a light from 0 to 1, through the stops of the metal."""
    stops = numpy.array(stops, dtype=float)
    marks = numpy.array((0.0, 0.48, 0.8, 1.0))
    return numpy.stack([numpy.interp(level, marks, stops[:, channel]) for channel in range(3)], axis=-1)


def lit(plate, metal_stops):
    """Lights a plate from the upper left and returns its colours and its alpha, as numbers, at the larger size."""
    body = values(plate.body)
    metal = values(plate.metal) * body
    color = numpy.asarray(plate.color, dtype=float)
    size = CELL * SCALE
    ys, xs = numpy.mgrid[0:size, 0:size] / float(size)
    # The metal: its relief is the rounded edge of the plate, the ridge of each wall and the beads.
    wall = Image.fromarray(numpy.rint(metal * 255.0).astype(numpy.uint8), "L")
    relief = 3.4 * soft(plate.body, 1.5) + 0.75 * soft(wall, 0.65) + 2.6 * soft(plate.relief, 0.9)
    slope_y, slope_x = numpy.gradient(relief)
    light = 0.52 + 2.6 * (slope_x + slope_y) * SCALE / 1.414
    light += 0.09 * numpy.sin((xs * 0.8 - ys) * 21.0) + 0.08 * (0.5 - ys)
    metal_color = ramp(numpy.clip(light, 0.0, 1.0), metal_stops)
    # The enamel: flat, under the shadow of the walls on its upper left, lighter above than below.
    shadow = numpy.clip(moved(soft(wall, 0.9), 1.3, 1.7) * 1.25, 0.0, 1.0)
    enamel = color * (1.0 - 0.3 * shadow)[..., None] * (1.0 + 0.1 * (0.5 - ys))[..., None]
    for x, y, radius, tint, strength in plate.lights:
        glow = strength * numpy.exp(-((xs * CELL - x) ** 2 + (ys * CELL - y) ** 2) / (2.0 * radius * radius))
        enamel = enamel + (255.0 - enamel) * glow[..., None] * (numpy.array(tint, dtype=float) / 255.0)
    out = enamel * (1.0 - metal[..., None]) + metal_color * metal[..., None]
    # The glint: a soft crescent on the upper left of the plate, inside its edge.
    deep = numpy.clip((soft(plate.body, 4.0) - 0.8) * 9.0, 0.0, 1.0)
    crescent = numpy.clip(deep - moved(deep, 9.0, 12.0), 0.0, 1.0)
    crescent = values(Image.fromarray(numpy.rint(crescent * 255.0).astype(numpy.uint8), "L").filter(
        ImageFilter.GaussianBlur(2.5 * SCALE)))
    glint = crescent * (0.15 - 0.06 * metal)
    out = out + (255.0 - out) * glint[..., None]
    return numpy.clip(out, 0.0, 255.0), body


def reduced_blocks(rgb, alpha):
    """Reduces a larger drawing to its picture, the colours weighted by their alpha."""
    blocks_alpha = alpha.reshape(CELL, SCALE, CELL, SCALE)
    blocks_rgb = (rgb * alpha[..., None]).reshape(CELL, SCALE, CELL, SCALE, 3)
    total = blocks_alpha.sum(axis=(1, 3))
    color = blocks_rgb.sum(axis=(1, 3)) / numpy.maximum(total, 1e-6)[..., None]
    return color, total / (SCALE * SCALE)


def badge(row, level):
    """Returns the picture of a badge: its gear, the badge above it, and their shadow."""
    badges, board, enamel, stripe = ROWS[row]
    stops = METALS[level]
    gear = Plate()
    if board:
        snowboard(gear, enamel, stripe)
    else:
        skis(gear, enamel, stripe)
    if badges is ADULTS and level == LEVELS - 1:
        laurel(gear)
    front = Plate()
    badges[level][1](front, level)
    gear_rgb, gear_alpha = lit(gear, stops)
    front_rgb, front_alpha = lit(front, stops)
    # The badge casts its shadow on the gear.
    cast = 0.5 * moved(soft(front.body, 1.6), 1.6, 2.6)
    gear_rgb = gear_rgb * (1.0 - cast[..., None]) + numpy.array(SHADOW, dtype=float) * cast[..., None]
    alpha = front_alpha + gear_alpha * (1.0 - front_alpha)
    rgb = front_rgb * front_alpha[..., None] + gear_rgb * (1.0 - front_alpha[..., None])
    # The pin casts a small soft shadow.
    whole = Image.fromarray(numpy.rint(alpha * 255.0).astype(numpy.uint8), "L")
    under = 0.46 * moved(soft(whole, 2.2), 1.4, 3.2)
    final_alpha = alpha + under * (1.0 - alpha)
    weight = numpy.where(final_alpha > 1e-6, alpha / numpy.maximum(final_alpha, 1e-6), 0.0)
    final_rgb = rgb * weight[..., None] + numpy.array(SHADOW, dtype=float) * (1.0 - weight[..., None])
    color, small_alpha = reduced_blocks(final_rgb, final_alpha)
    color = numpy.where(small_alpha[..., None] > 1e-6, color, numpy.array(SHADOW, dtype=float))
    rgba = numpy.concatenate((color, small_alpha[..., None] * 255.0), axis=-1)
    return Image.fromarray(numpy.clip(numpy.rint(rgba), 0, 255).astype(numpy.uint8), "RGBA")


def badges():
    """Returns the sheet of the badges."""
    board = Image.new("RGBA", (LEVELS * CELL, len(ROWS) * CELL), SHADOW + (0,))
    for row in range(len(ROWS)):
        for level in range(LEVELS):
            board.paste(badge(row, level), (level * CELL, row * CELL))
    return board


def provenance():
    """Writes the provenance record of the folder."""
    children = ", ".join(comment for _, _, comment in CHILDREN)
    adults = ", ".join(comment for _, _, comment in ADULTS)
    comment = ("Enamel badges of the ski and snowboard school, on a transparent ground, 5 columns by 4 rows of cells "
               "of 192 pixels, a column for each level from 1 to 5, the rows children on skis, children on a "
               "snowboard, adults on skis, adults on a snowboard. The children: " + children + ". The adults: "
               + adults + ". The band of enamel has the colour of the runs of the level, green, green, blue, red, "
               "black, the metal goes from bronze to copper, silver, gold and bright gold, and the badge is pinned on "
               "a pair of crossed skis or on one snowboard laid across")
    files = {
        "badges.png": {
            "author": "Byron 3D Games Studio",
            "source": "generated",
            "license": "GPL-3.0-or-later",
            "tools": ["Claude", "Pillow 13.0.0", "NumPy 2.5.3"],
            "comment": comment + ", drawn by " + SCRIPT,
        },
    }
    record = {"format": "game.provenance", "version": 1, "files": files}
    with open(os.path.join(FOLDER, "provenance.json"), "w", encoding="utf-8", newline="\n") as output:
        json.dump(record, output, indent=2, ensure_ascii=False)
        output.write("\n")


def reduced(image, size):
    """Reduces a picture to a width, as the game does, the colours weighted by their alpha."""
    return image.convert("RGBa").resize((size, size), Image.Resampling.LANCZOS).convert("RGBA")


def sheet(path, sheet_image):
    """Writes the contact sheet: the badges on cream felt and on dark blue, at 192, 72 and 36 pixels."""
    rows = len(ROWS)
    cells = [sheet_image.crop((level * CELL, row * CELL, (level + 1) * CELL, (row + 1) * CELL))
             for row in range(rows) for level in range(LEVELS)]
    margin = 20
    half = LEVELS * CELL + 2 * margin
    height = rows * CELL + rows * 80 + 3 * margin
    board = Image.new("RGBA", (2 * half, height), FELT + (255,))
    board.paste(Image.new("RGBA", (half, height), NIGHT + (255,)), (half, 0))
    for side in range(2):
        left = side * half + margin
        for index, cell in enumerate(cells):
            board.alpha_composite(cell, (left + (index % LEVELS) * CELL, margin + (index // LEVELS) * CELL))
        top = 2 * margin + rows * CELL
        for index, cell in enumerate(cells):
            board.alpha_composite(reduced(cell, 72), (left + (index % LEVELS) * 80, top + (index // LEVELS) * 80))
            board.alpha_composite(reduced(cell, 36), (left + 440 + (index % LEVELS) * 44,
                                                      top + (index // LEVELS) * 44))
    board.convert("RGB").save(path, "PNG")


def main():
    """Writes the sheet of the badges and the provenance record."""
    arguments = sys.argv[1:]
    board = None
    while arguments:
        option = arguments.pop(0)
        if option == "--sheet" and arguments:
            board = arguments.pop(0)
        else:
            print(__doc__)
            return 2
    os.makedirs(FOLDER, exist_ok=True)
    sheet_image = badges()
    sheet_image.save(os.path.join(FOLDER, "badges.png"), "PNG", optimize=True)
    provenance()
    if board:
        sheet(board, sheet_image)
    return 0


if __name__ == "__main__":
    sys.exit(main())
