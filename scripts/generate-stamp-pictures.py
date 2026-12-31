#!/usr/bin/env python3
"""Generates the rubber stamps of the booklet of milestones, and the stamp of a bankrupt resort.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-stamp-pictures.py [--sheet contact-sheet.png]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/stamps/:
    stamps.png       a sheet of 4 columns by 3 rows of cells of 192 by 192 pixels, one stamp in each, row by row in
                     the order of STAMPS: runs, drop, colors, types, visitors, crowd, satisfaction, season, profit,
                     beds, resorts, winters
    closed.png       384 by 256 pixels, the heavy rectangular stamp of a bankrupt resort: an empty chair hanging
                     still behind a crossed barrier
    provenance.json  the provenance record of the folder
--sheet also writes a contact sheet, outside the resources: the stamps pressed on the cream paper of the booklet in
the inks of the game, at 192, 100 and 45 pixels.

Each picture is truecolor with straight alpha: every pixel is white and the alpha is the ink, so the game gives the
ink its colour (blue, dark red, gold brown, or a very pale grey for a stamp not earned yet). There is no letter and no
digit: the game is translated, and a stamp is told by its drawing.

The stamps are one family, as collected in different mountain huts: each has a border of its own (ring, oval,
hexagon, scallops, shield, perforated sheet, seal, arch, ticket, octagon), a bold drawing as cut in rubber, and a
tilt of a few degrees. A stamp is drawn as a mask four times larger than its picture, turned, then inked: the edges
are rounded and made uneven by a noise, the pressure varies over the stamp, the middle of a large flat takes less ink
than its edges, and a few specks stay dry. The noises come from a generator seeded by the place of the stamp.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: nothing reads a clock.
"""
import json
import math
import os
import sys

import numpy
from PIL import Image, ImageChops, ImageDraw, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "stamps")
SCRIPT = "scripts/generate-stamp-pictures.py"

# The cell of a stamp of the sheet, the columns of the sheet, and the factor of the larger drawing.
CELL = 192
COLUMNS = 4
SCALE = 4

# The stamp of a bankrupt resort.
CLOSED_WIDTH = 384
CLOSED_HEIGHT = 256

# Ink and no ink, on a mask.
INK = 255
NONE = 0

# The paper of the booklet and the inks of the game, for the contact sheet only.
PAPER = (251, 244, 226)
INKS = ((38, 72, 150), (150, 36, 40), (150, 104, 36), (206, 200, 186))

# The middle of a cell.
MID = CELL / 2.0


class Canvas:
    """The mask of a stamp in the units of its picture, Y down, kept four times larger.

    Every shape takes a value, INK or NONE to cut, and an optional halo: a ring without ink of that width cut around
    the shape before it is drawn.
    """

    def __init__(self, width, height):
        """Creates a mask without ink."""
        self.width = width
        self.height = height
        self.image = Image.new("L", (width * SCALE, height * SCALE), NONE)
        self.draw = ImageDraw.Draw(self.image)

    def _disc(self, x, y, radius, value):
        """Fills a disc with a value."""
        self.draw.ellipse(((x - radius) * SCALE, (y - radius) * SCALE, (x + radius) * SCALE, (y + radius) * SCALE),
                          fill=value)

    def _line(self, points, width, value, closed):
        """Draws a line with round ends and joints with a value."""
        stroke(self.draw, points, width, value, closed)

    def _poly(self, points, value):
        """Fills a polygon with a value."""
        self.draw.polygon([(x * SCALE, y * SCALE) for x, y in points], fill=value)

    def line(self, points, width, value=INK, halo=0.0, closed=False):
        """Draws a line through points, with round ends and joints."""
        if halo:
            self._line(points, width + 2.0 * halo, NONE, closed)
        self._line(points, width, value, closed)

    def poly(self, points, value=INK, halo=0.0, round_=0.0):
        """Fills a polygon, its corners rounded by a radius when one is given (the shape grows by that radius)."""
        if halo:
            self._poly(points, NONE)
            self._line(points, 2.0 * (halo + round_), NONE, True)
        self._poly(points, value)
        if round_:
            self._line(points, 2.0 * round_, value, True)

    def disc(self, x, y, radius, value=INK, halo=0.0):
        """Fills a disc."""
        if halo:
            self._disc(x, y, radius + halo, NONE)
        self._disc(x, y, radius, value)

    def oval(self, x0, y0, x1, y1, value=INK, halo=0.0):
        """Fills an ellipse given by its box."""
        if halo:
            self.draw.ellipse(((x0 - halo) * SCALE, (y0 - halo) * SCALE, (x1 + halo) * SCALE, (y1 + halo) * SCALE),
                              fill=NONE)
        self.draw.ellipse((x0 * SCALE, y0 * SCALE, x1 * SCALE, y1 * SCALE), fill=value)

    def box(self, x0, y0, x1, y1, radius, value=INK, halo=0.0):
        """Fills a rectangle with rounded corners."""
        if halo:
            self.draw.rounded_rectangle(((x0 - halo) * SCALE, (y0 - halo) * SCALE, (x1 + halo) * SCALE,
                                         (y1 + halo) * SCALE), (radius + halo) * SCALE, fill=NONE)
        self.draw.rounded_rectangle((x0 * SCALE, y0 * SCALE, x1 * SCALE, y1 * SCALE), radius * SCALE, fill=value)

    def arc(self, x, y, radius, start, end, width, value=INK, halo=0.0):
        """Draws an arc of circle from an angle to another, in degrees, clockwise on the picture from the right."""
        self.line(arc_points(x, y, radius, start, end), width, value, halo)

    def _inside(self, points, inset):
        """Returns the mask of a closed outline, shrunk by a distance."""
        mask = Image.new("L", self.image.size, NONE)
        draw = ImageDraw.Draw(mask)
        draw.polygon([(x * SCALE, y * SCALE) for x, y in points], fill=INK)
        if inset > 0.0:
            stroke(draw, points, 2.0 * inset, NONE, True)
        return mask

    def zoom(self, factor, x, y):
        """Enlarges the drawing by a factor around a point, which stays in place."""
        inverse = 1.0 / factor
        self.image = self.image.transform(self.image.size, Image.Transform.AFFINE,
                                          (inverse, 0.0, x * SCALE * (1.0 - inverse), 0.0, inverse,
                                           y * SCALE * (1.0 - inverse)), Image.Resampling.BICUBIC)
        self.draw = ImageDraw.Draw(self.image)

    def keep(self, points, inset=0.0):
        """Removes the ink outside a closed outline shrunk by a distance."""
        self.image = ImageChops.multiply(self.image, self._inside(points, inset))
        self.draw = ImageDraw.Draw(self.image)

    def band(self, points, inset, width):
        """Inks a band which follows a closed outline, from a distance inside it and over a width."""
        ring = ImageChops.subtract(self._inside(points, inset), self._inside(points, inset + width))
        self.image = ImageChops.lighter(self.image, ring)
        self.draw = ImageDraw.Draw(self.image)

    def frame(self, points, outer, gap, inner, margin):
        """Ends a stamp: keeps the drawing inside an outline, then inks its border, a wide band and a thin one."""
        self.keep(points, outer + gap + inner + margin)
        self.band(points, 0.0, outer)
        if inner:
            self.band(points, outer + gap, inner)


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


# --- Outlines and shared shapes -------------------------------------------------------------------------------------

def arc_points(x, y, radius, start, end, step=3.0):
    """Points of an arc of circle from an angle to another, in degrees, clockwise on the picture from the right."""
    count = max(2, int(abs(end - start) / step) + 1)
    points = []
    for index in range(count + 1):
        angle = math.radians(start + (end - start) * index / count)
        points.append((x + radius * math.cos(angle), y + radius * math.sin(angle)))
    return points


def polar(x, y, radius, angle):
    """Point at a distance of another in a direction, in degrees, clockwise on the picture from the right."""
    return x + radius * math.cos(math.radians(angle)), y + radius * math.sin(math.radians(angle))


def ellipse(x, y, radius_x, radius_y, count=180):
    """Outline of an ellipse."""
    return [(x + radius_x * math.cos(math.tau * index / count), y + radius_y * math.sin(math.tau * index / count))
            for index in range(count)]


def regular(x, y, radius, sides, turn):
    """Outline of a regular polygon, its first corner in a direction, in degrees."""
    return [polar(x, y, radius, turn + 360.0 * index / sides) for index in range(sides)]


def scallops(x, y, radius, depth, count):
    """Outline of a circle edged by round scallops."""
    points = []
    for index in range(720):
        angle = math.tau * index / 720
        reach = radius + depth * abs(math.sin(count * angle / 2.0))
        points.append((x + reach * math.cos(angle), y + reach * math.sin(angle)))
    return points


def seal(x, y, outer, inner, count):
    """Outline of a seal: a circle edged by teeth."""
    return [polar(x, y, outer if index % 2 == 0 else inner, 180.0 * index / count) for index in range(2 * count)]


def rounded(x0, y0, x1, y1, radius):
    """Outline of a rectangle with rounded corners."""
    points = []
    for centre_x, centre_y, start in ((x1 - radius, y0 + radius, -90.0), (x1 - radius, y1 - radius, 0.0),
                                      (x0 + radius, y1 - radius, 90.0), (x0 + radius, y0 + radius, 180.0)):
        points += arc_points(centre_x, centre_y, radius, start, start + 90.0)
    return points


def ticket(x0, y0, x1, y1, radius):
    """Outline of a ticket: a rectangle whose corners are bitten by a quarter of circle."""
    points = []
    for centre_x, centre_y, start in ((x1, y0, 180.0), (x1, y1, 270.0), (x0, y1, 360.0), (x0, y0, 90.0)):
        points += arc_points(centre_x, centre_y, radius, start, start - 90.0)
    return points


def curve(start, control, end, count=24):
    """Points of a curve from a point to another, pulled by a third."""
    points = []
    for index in range(count + 1):
        t = index / count
        a, b, c = (1.0 - t) * (1.0 - t), 2.0 * t * (1.0 - t), t * t
        points.append((a * start[0] + b * control[0] + c * end[0], a * start[1] + b * control[1] + c * end[1]))
    return points


def shield(x, top, half, side, tip):
    """Outline of a shield: a flat top, straight sides down to a height, then two curves to its tip."""
    points = [(x - half, top), (x + half, top), (x + half, side)]
    points += curve((x + half, side), (x + half, side + (tip - side) * 0.7), (x, tip))[1:]
    points += curve((x, tip), (x - half, side + (tip - side) * 0.7), (x - half, side))[1:]
    return points


def arch(x, top, half, bottom):
    """Outline of an arch: a half circle over straight sides and a flat bottom."""
    return arc_points(x, top + half, half, 180.0, 360.0) + [(x + half, bottom), (x - half, bottom)]


def flake(canvas, x, y, radius, width, value=INK):
    """Draws a snowflake: six branches, each with two twigs."""
    for branch in range(6):
        angle = -90.0 + 60.0 * branch
        canvas.line(((x, y), polar(x, y, radius, angle)), width, value)
        knot = polar(x, y, radius * 0.56, angle)
        for side in (-55.0, 55.0):
            canvas.line((knot, polar(knot[0], knot[1], radius * 0.34, angle + side)), width * 0.85, value)
    canvas.disc(x, y, width * 0.9, value)


def fir(canvas, x, base, height, half, value=INK, halo=0.0):
    """Draws a small fir: three tiers and a trunk."""
    top = base - height
    trunk = height * 0.14
    canvas.line(((x, base - trunk * 1.5), (x, base)), max(3.0, half * 0.3), value, halo)
    for start, end, reach in ((0.0, 0.42, 0.55), (0.22, 0.68, 0.8), (0.46, 0.9, 1.0)):
        canvas.poly(((x, top + height * start), (x + half * reach, top + height * end),
                     (x - half * reach, top + height * end)), value, halo, 1.2)


def run_ribbon(start, end, first, last, sway, turns, phase):
    """Outline of a winding run from the top to the bottom, which widens as it comes nearer."""
    def middle(t):
        """Returns the middle of the run at a part of its way."""
        return (start[0] + (end[0] - start[0]) * t + sway * (0.4 + 0.6 * t) * math.sin(math.tau * turns * t + phase),
                start[1] + (end[1] - start[1]) * t)

    left = []
    right = []
    steps = 90
    for index in range(steps + 1):
        t = index / steps
        x, y = middle(t)
        ahead = middle(t + 0.01)
        dx, dy = ahead[0] - x, ahead[1] - y
        length = math.hypot(dx, dy)
        half = (first + (last - first) * t) / 2.0
        left.append((x - dy / length * half, y + dx / length * half))
        right.append((x + dy / length * half, y - dx / length * half))
    return left + right[::-1]


def pole(canvas, x, y, height, value=INK, halo=0.0):
    """Draws a piste pole: a stick with a disc on its top."""
    canvas.line(((x, y), (x, y - height)), 3.6, value, halo)
    canvas.disc(x, y - height - 3.0, 5.6, value, halo)


def peak(canvas, left, top, right, base, cap):
    """Draws a summit, filled, with the edge of its snow cap cut at a part of its height."""
    canvas.poly(((left, base), top, (right, base)), INK, 0.0, 2.0)
    depth = (base - top[1]) * cap
    west = top[0] + (left - top[0]) * cap
    east = top[0] + (right - top[0]) * cap
    points = []
    for index in range(7):
        t = index / 6.0
        points.append((west + (east - west) * t, top[1] + depth + (-0.22 * depth if index % 2 else 0.12 * depth)))
    canvas.line(points, 4.0, NONE)


# --- The stamps -----------------------------------------------------------------------------------------------------

def stamp_runs(canvas):
    """Draws a winding run which comes down a mountain between piste poles, in a double ring."""
    canvas.line(((14, 104), (58, 66), (74, 80), (106, 34), (138, 72), (152, 60), (184, 94)), 5.5)
    canvas.poly(run_ribbon((106, 40), (84, 176), 9.0, 40.0, 30.0, 1.15, 0.4), INK, 3.5)
    for x, y in ((132, 114), (50, 118), (140, 154)):
        pole(canvas, x, y, 15.0)
    fir(canvas, 160, 116, 26.0, 10.0)
    canvas.frame(ellipse(MID, MID, 89.0, 89.0), 6.5, 3.5, 2.6, 3.0)


def stamp_drop(canvas):
    """Draws a cable which climbs from a house of the valley to a high summit, in a tall oval."""
    flank = curve((78, 142), (104, 118), (118, 36), 30)
    canvas.poly(flank + [(126, 36), (170, 142)], INK, 0.0, 2.0)
    canvas.line(((101, 74), (112, 62), (121, 72), (130, 60), (142, 74)), 4.0, NONE)
    canvas.box(40, 142, 160, 190, 0.0)
    # The house of the valley, its roof and its door.
    canvas.box(50, 122, 74, 144, 1.0)
    canvas.poly(((45, 123), (62, 108), (79, 123)), INK, 0.0, 2.0)
    canvas.box(58, 130, 66, 145, 1.0, NONE)
    # The cable, its pylon, its cabin and the station of the summit.
    canvas.line(((62, 106), (116, 28)), 4.2)
    canvas.line(((98, 54), (98, 96)), 4.5)
    canvas.line(((93, 55), (103, 52)), 4.5)
    canvas.line(((80, 80), (80, 88)), 3.6)
    canvas.box(72, 87, 88, 101, 3.0)
    canvas.box(75, 90, 85, 95, 1.0, NONE)
    canvas.box(110, 22, 128, 36, 2.0)
    canvas.zoom(0.94, MID, 142.0)
    canvas.frame(ellipse(MID, MID, 74.0, 89.0), 6.5, 3.5, 2.6, 3.0)


def stamp_colors(canvas):
    """Draws the four signs of the levels of a run, disc, square, triangle and diamond, in a hexagon."""
    canvas.disc(96, 55, 21.0)
    canvas.disc(96, 55, 15.5, NONE)
    canvas.disc(96, 55, 11.5)
    canvas.box(37, 77, 75, 115, 2.0)
    canvas.box(43, 83, 69, 109, 1.0, NONE)
    canvas.box(47, 87, 65, 105, 1.0)
    canvas.poly(((138, 74), (161, 115), (115, 115)), INK, 0.0, 2.0)
    canvas.poly(((138, 86), (151, 109), (125, 109)), NONE, 0.0, 0.5)
    canvas.poly(((138, 94), (145, 106), (131, 106)), INK, 0.0, 0.5)
    canvas.poly(((96, 113), (119, 138), (96, 163), (73, 138)), INK, 0.0, 2.0)
    canvas.poly(((96, 123), (110, 138), (96, 153), (82, 138)), NONE, 0.0, 0.5)
    canvas.poly(((96, 130), (103.5, 138), (96, 146), (88.5, 138)), INK, 0.0, 0.5)
    canvas.zoom(1.17, MID, MID + 12.0)
    canvas.frame(regular(MID, MID, 91.0, 6, 30.0), 6.5, 3.5, 2.6, 3.0)


def stamp_types(canvas):
    """Draws a chair and a cabin which hang side by side from their cable, in a wide oval."""
    canvas.line(((10, 66), (182, 54)), 4.6)
    # The chair, seen from the side: grip, hanger, back, seat, bar and footrest.
    canvas.box(54, 57, 70, 68, 3.0, INK, 2.0)
    canvas.line(((62, 66), (62, 82), (76, 91), (76, 122)), 6.0)
    canvas.box(71, 93, 81, 124, 4.0)
    canvas.box(42, 117, 81, 128, 4.5)
    canvas.line(((47, 126), (44, 142), (34, 142)), 5.0)
    # The cabin: grip, hanger and its body with two windows.
    canvas.box(120, 52, 136, 63, 3.0, INK, 2.0)
    canvas.line(((128, 60), (128, 82)), 5.6)
    canvas.box(104, 80, 152, 128, 11.0)
    canvas.box(110, 88, 125, 106, 3.0, NONE)
    canvas.box(131, 88, 146, 106, 3.0, NONE)
    canvas.line(((104, 114), (152, 114)), 2.8, NONE)
    # The ridge under them.
    canvas.poly(((10, 160), (10, 142), (34, 136), (56, 146), (84, 138), (106, 147), (140, 137), (166, 146), (186, 138),
                 (186, 160)), INK)
    canvas.frame(ellipse(MID, MID, 91.0, 68.0), 6.5, 3.5, 2.6, 3.0)


def person(canvas, x, ground, height, lean):
    """Draws a visitor standing, seen from the front: helmet with goggles, jacket, legs and boots."""
    top = ground - height
    canvas.line(((x - 6.5, top + 52), (x - 7, ground - 4)), 9.5, INK, 2.5)
    canvas.line(((x + 6.5, top + 52), (x + 7, ground - 4)), 9.5, INK, 2.5)
    canvas.line(((x, top + 58), (x, ground)), 2.6, NONE)
    canvas.box(x - 14, ground - 7, x - 2, ground, 2.5)
    canvas.box(x + 2, ground - 7, x + 14, ground, 2.5)
    canvas.poly(((x - 12, top + 27), (x + 12, top + 27), (x + 10, top + 54), (x - 10, top + 54)), INK, 2.5, 4.0)
    canvas.line(((x + lean * 15, top + 29), (x + lean * 23, top + 47)), 7.5, INK, 2.5)
    canvas.line(((x - lean * 15, top + 29), (x - lean * 19, top + 50)), 7.5, INK, 2.5)
    canvas.disc(x, top + 11, 11.0, INK, 2.5)
    canvas.line(((x - 9, top + 10), (x + 9, top + 10)), 4.6, NONE)
    canvas.line(((x - 5.5, top + 10), (x + 5.5, top + 10)), 2.2)


def stamp_visitors(canvas):
    """Draws a skier who holds her skis and poles and a snowboarder who holds his board, in a rounded square."""
    ground = 150.0
    # The skier, her skis upright with their tips apart, and her pole.
    for x, tip in ((40.0, -3.5), (48.5, 3.5)):
        canvas.line(((x, ground), (x, ground - 88), (x + tip, ground - 96)), 4.8)
    person(canvas, 74.0, ground, 84.0, -1.0)
    canvas.line(((96, ground - 56), (94, ground)), 3.4, INK, 1.5)
    canvas.line(((90, ground - 8), (99, ground - 8)), 3.4)
    canvas.disc(95.8, ground - 57, 3.4)
    # The snowboarder and his board, upright, with its two bindings.
    person(canvas, 122.0, ground, 88.0, 1.0)
    canvas.box(144, ground - 82, 162, ground, 9.0, INK, 2.5)
    canvas.line(((145, ground - 56), (161, ground - 53)), 3.4, NONE)
    canvas.line(((145, ground - 28), (161, ground - 25)), 3.4, NONE)
    # The snow under them.
    canvas.line(((32, ground + 5), (168, ground + 5)), 5.0)
    canvas.zoom(0.97, MID, MID - 30.0)
    canvas.frame(rounded(MID - 84, MID - 84, MID + 84, MID + 84, 20.0), 6.5, 3.5, 2.6, 3.0)


def small_skier(canvas, x, y, size, value):
    """Draws a small skier who comes down to the left: head, body, skis and a pole."""
    canvas.disc(x - 2.6 * size, y - 9.6 * size, 2.6 * size, value)
    canvas.line(((x - 1.4 * size, y - 6.2 * size), (x + 1.6 * size, y - 3.2 * size)), 3.6 * size, value)
    canvas.line(((x + 1.6 * size, y - 3.2 * size), (x - 0.6 * size, y + 0.4 * size)), 3.0 * size, value)
    canvas.line(((x - 6.8 * size, y + 2.9 * size), (x + 6.0 * size, y - 0.9 * size)), 1.9 * size, value)
    canvas.line(((x - 0.4 * size, y - 5.6 * size), (x + 6.0 * size, y - 4.6 * size)), 1.4 * size, value)


def stamp_crowd(canvas):
    """Draws the sun over a slope busy with small skiers, in a scalloped circle."""
    edge = [(20 + 152 * index / 30.0, 112 - 54 * (index / 30.0) ** 0.8) for index in range(31)]
    canvas.poly(edge + [(172, 180), (20, 180)], INK)
    canvas.disc(66, 56, 14.5)
    for ray in range(10):
        canvas.line((polar(66, 56, 20.5, 36.0 * ray), polar(66, 56, 28.5, 36.0 * ray)), 4.4)
    for x, y, size in ((140, 93, 1.9), (108, 105, 2.0), (150, 120, 2.0), (78, 124, 2.1), (120, 135, 2.1),
                       (52, 127, 1.9), (92, 151, 2.2), (130, 154, 2.2)):
        small_skier(canvas, x, y, size, NONE)
    outline = scallops(MID, MID, 84.5, 6.0, 18)
    canvas.keep(ellipse(MID, MID, 70.0, 70.0))
    canvas.line(outline, 5.0, INK, 0.0, True)
    canvas.band(ellipse(MID, MID, 76.5, 76.5), 0.0, 2.6)


def stamp_satisfaction(canvas):
    """Draws a smiling face with ski goggles and a woolly hat, in a shield."""
    x = MID
    # The face, then the hat: dome, ribbed edge and bobble.
    canvas.arc(x, 102, 39.0, -20.0, 200.0, 6.0)
    canvas.poly([(x - 40, 76)] + arc_points(x, 76, 40.0, 180.0, 360.0) + [(x + 40, 76)], INK)
    for offset in (-22.0, 0.0, 22.0):
        canvas.line(((x + offset * 0.5, 41), (x + offset, 70)), 3.0, NONE)
    canvas.box(x - 46, 72, x + 46, 90, 7.0, INK, 3.0)
    for index in range(8):
        canvas.line(((x - 35 + 10 * index, 76), (x - 35 + 10 * index, 86)), 3.2, NONE)
    canvas.disc(x, 34, 10.5, INK, 3.0)
    # The goggles: strap, frame, lenses of ink with a glint, and the notch of the nose.
    canvas.box(x - 42, 100, x + 42, 111, 2.0)
    canvas.box(x - 33, 94, x + 33, 119, 11.0, INK, 3.0)
    canvas.poly(((x - 6, 121), (x, 112), (x + 6, 121)), NONE, 0.0, 1.0)
    canvas.line(((x - 23, 110), (x - 14, 101)), 3.4, NONE)
    canvas.line(((x + 9, 110), (x + 18, 101)), 3.4, NONE)
    # The smile.
    canvas.arc(x, 116, 19.0, 32.0, 148.0, 5.6)
    canvas.zoom(1.12, x, 26.0)
    canvas.frame(shield(x, 10.0, 80.0, 96.0, 186.0), 6.5, 3.5, 2.6, 2.0)


def stamp_season(canvas):
    """Draws a large snowflake on the sheet of a tear-off calendar, in a perforated sheet."""
    # The perforated border: a band bitten by the holes of its edge.
    x0, y0, x1, y1 = 18.0, 12.0, 174.0, 180.0
    canvas.box(x0, y0, x1, y1, 2.0)
    for index in range(12):
        x = x0 + 6.5 + (x1 - x0 - 13.0) * index / 11.0
        canvas.disc(x, y0, 4.3, NONE)
        canvas.disc(x, y1, 4.3, NONE)
    for index in range(13):
        y = y0 + 6.5 + (y1 - y0 - 13.0) * index / 12.0
        canvas.disc(x0, y, 4.3, NONE)
        canvas.disc(x1, y, 4.3, NONE)
    canvas.box(x0 + 10.0, y0 + 10.0, x1 - 10.0, y1 - 10.0, 1.0, NONE)
    # The calendar: its sheet with a corner which lifts, its binding and its two rings.
    canvas.line(((48, 52), (144, 52), (144, 140), (126, 158), (48, 158)), 6.0, INK, 0.0, True)
    canvas.poly(((126, 158), (126, 140), (144, 140)), INK, 0.0, 3.0)
    canvas.box(45, 49, 147, 70, 3.0)
    for x in (72.0, 120.0):
        canvas.line(((x, 40), (x, 59)), 6.0, INK, 3.0)
    flake(canvas, 93.0, 113.0, 32.0, 5.6)


def coin(canvas, x, y, half, flat, thick):
    """Draws a coin lying flat, seen from above its edge: its face, and its ridged rim."""
    canvas.oval(x - half, y - flat + thick, x + half, y + flat + thick, INK, 2.6)
    canvas.box(x - half, y, x + half, y + thick, 0.0)
    canvas.oval(x - half, y - flat, x + half, y + flat, INK)
    canvas.line(ellipse(x, y, half - 0.4, flat - 0.4, 90)[1:45], 2.4, NONE)
    for index in range(1, 8):
        ridge = x - half + 2.0 * half * index / 8.0
        drop = flat * math.sqrt(max(0.0, 1.0 - ((ridge - x) / half) ** 2))
        canvas.line(((ridge, y + drop + 3.2), (ridge, y + drop + thick - 1.2)), 2.2, NONE)


def stamp_profit(canvas):
    """Draws a stack of coins and a coin marked with a snowflake, in a seal."""
    for index in range(5):
        coin(canvas, 68.0 + (1.5 if index % 2 else -1.5), 136.0 - 13.0 * index, 29.0, 9.0, 9.0)
    canvas.disc(120, 92, 37.0, INK, 3.2)
    canvas.disc(120, 92, 30.5, NONE)
    canvas.disc(120, 92, 27.5)
    flake(canvas, 120.0, 92.0, 20.0, 4.6, NONE)
    canvas.keep(ellipse(MID, MID, 70.0, 70.0))
    outline = seal(MID, MID, 91.0, 83.0, 22)
    canvas.band(outline, 0.0, 6.0)
    canvas.band(ellipse(MID, MID, 76.0, 76.0), 0.0, 2.6)


def stamp_beds(canvas):
    """Draws a chalet hotel with lit windows under a moon, in an arch."""
    ground = 152.0
    fir(canvas, 42, ground, 34.0, 11.0)
    fir(canvas, 153, ground, 28.0, 10.0)
    # The chalet: body, gable and its wide roof.
    canvas.box(54, 104, 138, ground, 1.0, INK, 2.5)
    canvas.poly(((54, 105), (96, 76), (138, 105)), INK)
    canvas.line(((44, 108), (96, 70), (148, 108)), 8.0, INK, 3.0)
    canvas.box(116, 70, 126, 90, 1.0, INK, 2.5)
    # The lit windows, without ink, and the door.
    canvas.disc(96, 96, 6.5, NONE)
    for x in (60.0, 79.0, 99.0, 118.0):
        canvas.box(x, 111, x + 14, 125, 1.5, NONE)
    canvas.line(((54, 130.5), (138, 130.5)), 2.8, NONE)
    canvas.box(60, 136, 74, 148, 1.5, NONE)
    canvas.box(118, 136, 132, 148, 1.5, NONE)
    canvas.box(86, 135, 106, ground + 2, 2.0, NONE)
    canvas.box(89.5, 138.5, 102.5, ground + 2, 1.0)
    # The snow of the ground, the moon and three stars.
    canvas.line(((30, ground + 3), (162, ground + 3)), 5.0)
    canvas.disc(128, 44, 14.0)
    canvas.disc(135, 39, 12.0, NONE)
    for x, y, size in ((68, 52, 4.6), (92, 34, 3.8), (52, 82, 3.6)):
        canvas.poly(((x, y - size), (x + size * 0.3, y - size * 0.3), (x + size, y), (x + size * 0.3, y + size * 0.3),
                     (x, y + size), (x - size * 0.3, y + size * 0.3), (x - size, y), (x - size * 0.3, y - size * 0.3)),
                    INK, 0.0, 0.8)
    canvas.frame(arch(MID, 10.0, 80.0, 176.0), 6.5, 3.5, 2.6, 3.0)


def stamp_resorts(canvas):
    """Draws two summits joined by a cable car, in a ticket."""
    peak(canvas, 16.0, (56.0, 78.0), 98.0, 160.0, 0.36)
    peak(canvas, 96.0, (142.0, 68.0), 184.0, 160.0, 0.36)
    # The masts of the summits, the cable which sags between them and its cabin.
    canvas.line(((56, 78), (56, 62)), 5.0)
    canvas.line(((142, 68), (142, 52)), 5.0)
    cable = curve((56, 63), (99, 80), (142, 53))
    canvas.line(cable, 3.8)
    canvas.line(((98, 68), (98, 80)), 4.4)
    canvas.box(85, 78, 111, 99, 5.0, INK, 3.0)
    canvas.box(89, 82, 96.5, 90, 1.5, NONE)
    canvas.box(99.5, 82, 107, 90, 1.5, NONE)
    canvas.frame(ticket(MID - 88, MID - 62, MID + 88, MID + 62, 15.0), 6.5, 3.5, 2.6, 3.0)


def stamp_winters(canvas):
    """Draws a fir under the snow which stands in the middle of tree rings, in an octagon."""
    x = MID
    # The tree rings, as a cut trunk seen from above, under the fir.
    for half, flat, width in ((54.0, 16.0, 4.6), (38.0, 10.5, 4.2), (22.0, 5.5, 4.0)):
        canvas.line(ellipse(x, 134.0, half, flat, 120), width, INK, 0.0, True)
    # The fir, its trunk, then the edge of the snow cut on each tier.
    canvas.line(((x, 120), (x, 135)), 9.0, INK, 3.0)
    tiers = ((27.0, 69.0, 22.0), (51.0, 98.0, 33.0), (78.0, 126.0, 44.0))
    for top, bottom, half in tiers[::-1]:
        canvas.poly(((x, top), (x + half, bottom), (x - half, bottom)), INK, 3.0, 2.5)
    for top, bottom, half in tiers:
        level = top + (bottom - top) * 0.62
        reach = half * 0.62 + 3.0
        points = []
        for index in range(9):
            t = index / 8.0
            points.append((x - reach + 2.0 * reach * t, level + (4.5 if index % 2 else -2.5)))
        canvas.line(points, 3.4, NONE)
    canvas.frame(regular(MID, MID, 92.0, 8, 22.5), 6.5, 3.5, 2.6, 3.0)


def stamp_closed(canvas):
    """Draws an empty chair hanging still behind a crossed barrier, in a heavy rectangle."""
    # The cable and the chair seen from the front: grip, hanger, frame, back, seat and footrest.
    canvas.line(((20, 66), (364, 54)), 5.5)
    canvas.box(180, 50, 204, 68, 4.0, INK, 3.0)
    canvas.line(((192, 66), (192, 86)), 8.0)
    canvas.line(((140, 144), (140, 94), (148, 86), (236, 86), (244, 94), (244, 144)), 7.0)
    canvas.line(((140, 104), (244, 104)), 6.5)
    canvas.line(((140, 119), (244, 119)), 6.5)
    canvas.box(128, 136, 256, 152, 6.5, INK, 3.0)
    canvas.line(((156, 152), (156, 178)), 5.5)
    canvas.line(((228, 152), (228, 178)), 5.5)
    canvas.line(((144, 179), (240, 179)), 6.0)
    # The barrier in front: two posts, two crossed boards with their stripes, and the snow of the ground.
    ground = 214.0
    boards = (((72.0, 160.0), (312.0, 206.0)), ((72.0, 206.0), (312.0, 160.0)))
    for start, end in boards:
        canvas.line((start, end), 19.0, INK, 5.0)
    for start, end in boards:
        length = math.hypot(end[0] - start[0], end[1] - start[1])
        ux, uy = (end[0] - start[0]) / length, (end[1] - start[1]) / length
        for index in range(1, 8):
            if index == 4:
                continue
            at = length * index / 8.0
            x, y = start[0] + ux * at, start[1] + uy * at
            canvas.line(((x - ux * 4 + uy * 12, y - uy * 4 - ux * 12), (x + ux * 4 - uy * 12, y + uy * 4 + ux * 12)),
                        4.4, NONE)
    canvas.disc(192, 183, 5.0, NONE)
    for x in (78.0, 306.0):
        canvas.box(x - 8, 142, x + 8, ground, 3.0, INK, 4.0)
    canvas.line(((44, ground + 2), (340, ground + 2)), 6.5)
    outline = rounded(14.0, 14.0, CLOSED_WIDTH - 14.0, CLOSED_HEIGHT - 14.0, 10.0)
    canvas.frame(outline, 11.0, 4.5, 3.2, 1.0)


# Name, drawing, tilt in degrees and comment of each stamp of the sheet, in the order of its cells.
STAMPS = (
    ("runs", stamp_runs, -4.0, "a winding run between piste poles"),
    ("drop", stamp_drop, 3.0, "a cable climbing from a house of the valley to a summit"),
    ("colors", stamp_colors, -2.0, "the four signs of the levels of a run"),
    ("types", stamp_types, 4.5, "a chair and a cabin on their cable"),
    ("visitors", stamp_visitors, 2.5, "a skier and a snowboarder"),
    ("crowd", stamp_crowd, -5.0, "the sun over a slope busy with skiers"),
    ("satisfaction", stamp_satisfaction, 3.5, "a smiling face with goggles and a woolly hat"),
    ("season", stamp_season, -3.0, "a snowflake on the sheet of a calendar"),
    ("profit", stamp_profit, 4.0, "a stack of coins marked with a snowflake"),
    ("beds", stamp_beds, -1.5, "a chalet hotel with lit windows and a moon"),
    ("resorts", stamp_resorts, 2.0, "two summits joined by a cable car"),
    ("winters", stamp_winters, -3.5, "a fir under the snow on tree rings"),
)

# The tilt of the stamp of a bankrupt resort, in degrees, and the seed of its ink.
CLOSED_TILT = -2.5
CLOSED_SEED = 1900


# --- Ink ------------------------------------------------------------------------------------------------------------

def noise(generator, width, height, grain):
    """Returns a smooth noise between 0 and 1, of a size, whose grains are about a number of pixels wide."""
    columns = max(2, int(round(width / grain)) + 2)
    rows = max(2, int(round(height / grain)) + 2)
    field = Image.fromarray(generator.random((rows, columns)).astype(numpy.float32), "F")
    return numpy.clip(numpy.asarray(field.resize((width, height), Image.Resampling.BICUBIC), dtype=float), 0.0, 1.0)


def pressed(canvas, tilt, seed, weight=1.0):
    """Presses a stamp: turns its mask, inks it unevenly and returns the alpha of its picture, from 0 to 1."""
    generator = numpy.random.default_rng(seed)
    mask = canvas.image.rotate(tilt, Image.Resampling.BICUBIC)
    width, height = mask.size
    # The cut of the rubber rounds the corners; a noise moves the edge of the ink.
    soft = numpy.asarray(mask.filter(ImageFilter.GaussianBlur(0.55 * SCALE)), dtype=float) / 255.0
    edge = noise(generator, width, height, 3.2 * SCALE) - 0.5
    fine = noise(generator, width, height, 1.1 * SCALE) - 0.5
    ink = numpy.clip((soft - 0.5 + 0.2 * edge + 0.14 * fine) * 5.0 + 0.5, 0.0, 1.0)
    # The stamp is pressed harder on one side, and unevenly.
    angle = generator.random() * math.tau
    ys, xs = numpy.mgrid[0:height, 0:width]
    ramp = ((xs - width / 2.0) * math.cos(angle) + (ys - height / 2.0) * math.sin(angle)) / (0.5 * max(width, height))
    pressure = 0.86 + 0.1 * ramp + 0.2 * (noise(generator, width, height, 34.0 * SCALE) - 0.5)
    pressure += 0.12 * (noise(generator, width, height, 9.0 * SCALE) - 0.5)
    # The middle of a large flat takes less ink than its edges.
    deep = numpy.asarray(mask.filter(ImageFilter.GaussianBlur(4.0 * SCALE)), dtype=float) / 255.0
    pressure -= 0.16 * numpy.clip((deep - 0.7) / 0.3, 0.0, 1.0)
    # The grain of the paper, and the specks which stay dry.
    grain = noise(generator, width, height, 0.9 * SCALE)
    pressure -= 0.1 * (grain - 0.5)
    specks = noise(generator, width, height, 1.5 * SCALE)
    patches = noise(generator, width, height, 12.0 * SCALE)
    dry = numpy.clip((specks - (0.88 - 0.14 * patches)) * 14.0, 0.0, 1.0)
    alpha = ink * numpy.clip(pressure * weight, 0.0, 1.0) * (1.0 - 0.75 * dry)
    blocks = alpha.reshape(height // SCALE, SCALE, width // SCALE, SCALE)
    return blocks.mean(axis=(1, 3))


def picture(alpha):
    """Returns the picture of an ink: white, with the ink as its alpha."""
    rgba = numpy.full(alpha.shape + (4,), 255, dtype=numpy.uint8)
    rgba[..., 3] = numpy.clip(numpy.rint(alpha * 255.0), 0, 255).astype(numpy.uint8)
    return Image.fromarray(rgba, "RGBA")


def stamps():
    """Returns the sheet of the stamps."""
    rows = (len(STAMPS) + COLUMNS - 1) // COLUMNS
    alpha = numpy.zeros((rows * CELL, COLUMNS * CELL))
    for index, (_, function, tilt, _) in enumerate(STAMPS):
        canvas = Canvas(CELL, CELL)
        function(canvas)
        left = (index % COLUMNS) * CELL
        top = (index // COLUMNS) * CELL
        alpha[top:top + CELL, left:left + CELL] = pressed(canvas, tilt, 1000 + index)
    return picture(alpha)


def closed():
    """Returns the stamp of a bankrupt resort."""
    canvas = Canvas(CLOSED_WIDTH, CLOSED_HEIGHT)
    stamp_closed(canvas)
    return picture(pressed(canvas, CLOSED_TILT, CLOSED_SEED, 1.06))


def provenance():
    """Writes the provenance record of the folder."""
    order = ", ".join(name for name, _, _, _ in STAMPS)
    motifs = "; ".join(comment for _, _, _, comment in STAMPS)
    comments = {
        "stamps.png": "Rubber stamps of the booklet of milestones, white with the ink as alpha, 4 columns by 3 rows of "
                      + "cells of 192 pixels in the order " + order + ": " + motifs,
        "closed.png": "Rubber stamp of a bankrupt resort, white with the ink as alpha: an empty chair hanging still "
                      + "behind a crossed barrier",
    }
    files = {}
    for name, comment in comments.items():
        files[name] = {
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


def inked(image, color):
    """Returns a picture pressed on the paper of the booklet in an ink."""
    alpha = numpy.asarray(image, dtype=float)[..., 3:4] / 255.0
    paper = numpy.array(PAPER, dtype=float)
    out = paper * (1.0 - alpha) + numpy.array(color, dtype=float) * alpha
    return Image.fromarray(numpy.clip(numpy.rint(out), 0, 255).astype(numpy.uint8), "RGB")


def reduced(image, size):
    """Reduces a picture to a width, as the game does, its height in proportion."""
    return image.resize((size, max(1, round(image.height * size / image.width))), Image.Resampling.LANCZOS)


def sheet(path, sheet_image, closed_image):
    """Writes the contact sheet: the stamps on the paper in the inks of the game, at 192, 100 and 45 pixels."""
    count = len(STAMPS)
    rows = (count + COLUMNS - 1) // COLUMNS
    board = Image.new("RGB", (COLUMNS * CELL + 40, rows * CELL + 4 * 108 + 2 * 52 + CLOSED_HEIGHT + 74), PAPER)
    cells = []
    for index in range(count):
        left = (index % COLUMNS) * CELL
        top = (index // COLUMNS) * CELL
        cells.append(sheet_image.crop((left, top, left + CELL, top + CELL)))
    for index, cell in enumerate(cells):
        board.paste(inked(cell, INKS[index % 3]), (20 + (index % COLUMNS) * CELL, 10 + (index // COLUMNS) * CELL))
    top = 10 + rows * CELL + 16
    for block, colors in enumerate((INKS[:3], INKS[3:])):
        for index, cell in enumerate(cells):
            color = colors[(index + block) % len(colors)]
            board.paste(inked(reduced(cell, 100), color), (20 + (index % 6) * 108, top + (index // 6) * 108))
        top += 2 * 108 + 8
    for row, colors in enumerate((INKS[:3], INKS[3:])):
        for index, cell in enumerate(cells):
            board.paste(inked(reduced(cell, 45), colors[index % len(colors)]), (20 + index * 52, top + row * 52))
    top += 2 * 52 + 12
    board.paste(inked(closed_image, INKS[1]), (20, top))
    board.paste(inked(reduced(closed_image, 192), INKS[1]), (424, top))
    board.paste(inked(reduced(closed_image, 96), INKS[0]), (424, top + 140))
    board.save(path, "PNG")


def main():
    """Writes the two pictures and the provenance record."""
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
    sheet_image = stamps()
    closed_image = closed()
    sheet_image.save(os.path.join(FOLDER, "stamps.png"), "PNG", optimize=True)
    closed_image.save(os.path.join(FOLDER, "closed.png"), "PNG", optimize=True)
    provenance()
    if board:
        sheet(board, sheet_image, closed_image)
    return 0


if __name__ == "__main__":
    sys.exit(main())
