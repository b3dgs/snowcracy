#!/usr/bin/env python3
"""Generates the icon of each text button of the screen: tools, settings of a new game, levels of a run, types of lift,
cannons and their modes, the town, the answers to a random event, the sound.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-button-icons.py [--only name[,name]] [--sheet contact-sheet.png]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/buttons/ one picture of 128 by 128 pixels for each
button, named from the key of its text with '.' and '_' as '-' (tool.lift gives tool-lift.png), and the
provenance.json of the folder. --sheet also writes a contact sheet, outside the resources: each icon on the plate of
its button at 128 pixels, then reduced to 30 and 24 pixels, as shown and enlarged four times without smoothing.

The game reduces an icon to about 1.9 times the size of a letter, 24 pixels on a small window and 60 at most, and
draws it left of the text, on the plate of the button: navy, or warning red for a button to press again. So the icons
are one family of flat pictograms made to be read at 24 pixels: bold shapes, main strokes of 9 pixels or more, about
4 pixels of margin, mainly white, a few accents of gold and of light snow blue. Where two shapes overlap, the one in
front is ringed by a transparent gap, which shows the plate.

The four levels of a run are the exception to the white: each shows the sign the map gives its level, told by its
shape and not only by its colour, a disc for green, a square for blue, a triangle pointing up for red and a diamond
for black, filled with the colour of the level inside a white edge.

Each icon is truecolor with straight alpha. A fully transparent pixel is white, so a filter shows no dark fringe. It
is drawn eight times larger than its picture and reduced, the colours weighted by their alpha, which smooths every
edge.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: nothing is random and nothing reads a clock.
"""
import json
import math
import os
import sys

import numpy
from PIL import Image, ImageDraw

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "buttons")
SCRIPT = "scripts/generate-button-icons.py"

# The picture, and the factor of the larger drawing it is reduced from.
SIZE = 128
SCALE = 8

# The colours of the family.
WHITE = (255, 255, 255)
GOLD = (255, 198, 30)
SNOW = (150, 196, 240)
# The gold of the currency, as the data card draws its snowflake.
FLAKE_GOLD = (245, 191, 42)

# The plates of the buttons, for the contact sheet only. An icon is listed with the usual plate of its button: those of
# tool-new and setup-start also show on the warning plate, when the button is to press again.
NAVY = (18, 44, 92)
WARNING = (180, 40, 30)

# The colours of the levels of a run, which fill their signs.
GREEN = (46, 158, 72)
BLUE = (30, 120, 210)
RED = (224, 38, 46)
BLACK = (22, 22, 22)
ROUTE = (255, 210, 30)

# The snowflake of the currency: branches, and where the twigs start along a branch, as the data card.
FLAKE_BRANCHES = 6
FLAKE_TWIG = 0.55


class Canvas:
    """A drawing in the units of the picture, 128 by 128, Y down, kept eight times larger.

    Every shape takes a colour, or None to cut a hole, and an optional halo: a transparent ring of that width cut
    around the shape before it is drawn.
    """

    def __init__(self):
        """Creates a transparent white drawing."""
        self.image = Image.new("RGBA", (SIZE * SCALE, SIZE * SCALE), WHITE + (0,))
        self.draw = ImageDraw.Draw(self.image)

    @staticmethod
    def _ink(color):
        """Returns the pixel of a colour, transparent white for None."""
        return WHITE + (0,) if color is None else tuple(color) + (255,)

    def _disc(self, x, y, radius, ink):
        """Fills a disc with a pixel."""
        self.draw.ellipse(((x - radius) * SCALE, (y - radius) * SCALE, (x + radius) * SCALE, (y + radius) * SCALE),
                          fill=ink)

    def _line(self, points, width, ink, closed):
        """Draws a line with round ends and joints with a pixel."""
        points = list(points)
        if closed:
            points.append(points[0])
        half = width / 2.0
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            length = math.hypot(x1 - x0, y1 - y0)
            if length > 1e-9:
                nx, ny = -(y1 - y0) / length * half, (x1 - x0) / length * half
                quad = ((x0 + nx, y0 + ny), (x1 + nx, y1 + ny), (x1 - nx, y1 - ny), (x0 - nx, y0 - ny))
                self.draw.polygon([(x * SCALE, y * SCALE) for x, y in quad], fill=ink)
        for x, y in points:
            self._disc(x, y, half, ink)

    def _poly(self, points, ink):
        """Fills a polygon with a pixel."""
        self.draw.polygon([(x * SCALE, y * SCALE) for x, y in points], fill=ink)

    def line(self, points, width, color, halo=0.0, closed=False):
        """Draws a line through points, with round ends and joints."""
        if halo:
            self._line(points, width + 2.0 * halo, self._ink(None), closed)
        self._line(points, width, self._ink(color), closed)

    def poly(self, points, color, halo=0.0, round_=0.0):
        """Fills a polygon, its corners rounded by a radius when one is given (the shape grows by that radius)."""
        if halo:
            self._poly(points, self._ink(None))
            self._line(points, 2.0 * (halo + round_), self._ink(None), True)
        self._poly(points, self._ink(color))
        if round_:
            self._line(points, 2.0 * round_, self._ink(color), True)

    def disc(self, x, y, radius, color, halo=0.0):
        """Fills a disc."""
        if halo:
            self._disc(x, y, radius + halo, self._ink(None))
        self._disc(x, y, radius, self._ink(color))

    def oval(self, x0, y0, x1, y1, color, halo=0.0):
        """Fills an ellipse given by its box."""
        if halo:
            self.draw.ellipse(((x0 - halo) * SCALE, (y0 - halo) * SCALE, (x1 + halo) * SCALE, (y1 + halo) * SCALE),
                              fill=self._ink(None))
        self.draw.ellipse((x0 * SCALE, y0 * SCALE, x1 * SCALE, y1 * SCALE), fill=self._ink(color))

    def box(self, x0, y0, x1, y1, radius, color, halo=0.0):
        """Fills a rectangle with rounded corners."""
        if halo:
            self.draw.rounded_rectangle(((x0 - halo) * SCALE, (y0 - halo) * SCALE, (x1 + halo) * SCALE,
                                         (y1 + halo) * SCALE), (radius + halo) * SCALE, fill=self._ink(None))
        self.draw.rounded_rectangle((x0 * SCALE, y0 * SCALE, x1 * SCALE, y1 * SCALE), radius * SCALE,
                                    fill=self._ink(color))

    def arc(self, x, y, radius, start, end, width, color, halo=0.0):
        """Draws an arc of circle from an angle to another, in degrees, clockwise on the picture from the right."""
        self.line(arc_points(x, y, radius, start, end), width, color, halo)

    def clip(self, x0, y0, x1, y1):
        """Clears everything outside a rectangle."""
        ink = self._ink(None)
        full = SIZE * SCALE
        for box in ((0, 0, full, y0 * SCALE - 1), (0, y1 * SCALE, full, full), (0, 0, x0 * SCALE - 1, full),
                    (x1 * SCALE, 0, full, full)):
            if box[2] >= box[0] and box[3] >= box[1]:
                self.draw.rectangle(box, fill=ink)

    def picture(self):
        """Reduces the drawing to the picture, the colours weighted by their alpha."""
        rgba = numpy.asarray(self.image, dtype=float)
        blocks = rgba.reshape(SIZE, SCALE, SIZE, SCALE, 4)
        alpha = blocks[..., 3:4]
        total = alpha.sum(axis=(1, 3))
        weighted = (blocks[..., :3] * alpha).sum(axis=(1, 3))
        rgb = numpy.where(total > 1e-6, weighted / numpy.maximum(total, 1e-6), 255.0)
        out = numpy.concatenate((rgb, total / (SCALE * SCALE)), axis=-1)
        return Image.fromarray(numpy.clip(numpy.rint(out), 0, 255).astype(numpy.uint8), "RGBA")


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


def arrow_head(canvas, x, y, angle, length, half, color, halo=0.0):
    """Draws the head of an arrow: its base is centred on a point, its tip in a direction, in degrees."""
    tip = polar(x, y, length, angle)
    canvas.poly((polar(x, y, half, angle - 90.0), tip, polar(x, y, half, angle + 90.0)), color, halo, 3.0)


def spray(canvas, flakes):
    """Draws blown snow: dots of snow blue, each given by its centre and radius."""
    for x, y, radius in flakes:
        canvas.disc(x, y, radius, SNOW)


def drum(canvas, x, y, angle, length, back, front, color=WHITE):
    """Draws the barrel of a fan gun: centre, direction of its mouth in degrees, length, radius of each end."""
    tail = polar(x, y, -length / 2.0, angle)
    mouth = polar(x, y, length / 2.0, angle)
    canvas.poly((polar(tail[0], tail[1], back, angle - 90.0), polar(mouth[0], mouth[1], front, angle - 90.0),
                 polar(mouth[0], mouth[1], front, angle + 90.0), polar(tail[0], tail[1], back, angle + 90.0)),
                color, 0.0, 3.0)
    # The ring of the mouth, cut from the barrel.
    ring = polar(x, y, length / 2.0 - 11.0, angle)
    reach = back + (front - back) * (1.0 - 11.0 / length) + 4.0
    canvas.line((polar(ring[0], ring[1], reach, angle - 90.0), polar(ring[0], ring[1], reach, angle + 90.0)), 5.0, None)


def mountain(canvas):
    """Draws the mountain of the areas: a white peak with its snow cap."""
    canvas.poly(((8, 118), (52, 10), (96, 118)), WHITE, 0.0, 3.0)
    canvas.line(((28, 58), (41, 46), (52, 58), (63, 46), (78, 58)), 7.0, None)
    canvas.clip(0, 0, 124, 122)


# --- Tools ----------------------------------------------------------------------------------------------------------

def icon_tool_lift(canvas):
    """Draws a skier in gold sitting on a chair seen from the side, which hangs from a climbing cable."""
    canvas.line(((8, 36), (120, 12)), 8.0, SNOW)
    canvas.line(((74, 22), (74, 42), (96, 54), (96, 100), (56, 100)), 10.0, WHITE)
    canvas.box(62, 12, 86, 30, 6.0, WHITE, 4.0)
    canvas.line(((26, 120), (66, 112)), 8.0, GOLD)
    canvas.line(((72, 72), (76, 86), (50, 86), (44, 112)), 13.0, GOLD, 3.0)
    canvas.disc(66, 54, 13.0, GOLD, 3.0)


def run_ribbon(start, end, first, last, sway, turns, phase):
    """Outline of a winding run from the top to the bottom, which widens as it comes nearer."""
    left = []
    right = []
    steps = 80
    for index in range(steps + 1):
        t = index / steps
        y = start[1] + (end[1] - start[1]) * t
        x = start[0] + (end[0] - start[0]) * t + sway * (0.55 + 0.45 * t) * math.sin(math.tau * turns * t + phase)
        ahead = (start[0] + (end[0] - start[0]) * (t + 0.01) + sway * (0.55 + 0.45 * (t + 0.01))
                 * math.sin(math.tau * turns * (t + 0.01) + phase))
        dx, dy = ahead - x, (end[1] - start[1]) * 0.01
        length = math.hypot(dx, dy)
        half = (first + (last - first) * t) / 2.0
        left.append((x - dy / length * half, y + dx / length * half))
        right.append((x + dy / length * half, y - dx / length * half))
    return left + right[::-1]


def icon_tool_run(canvas):
    """Draws a winding run which comes down and widens, with the disc of a piste marker beside it."""
    canvas.poly(run_ribbon((66, 2), (42, 130), 11.0, 36.0, 30.0, 1.0, 0.5), WHITE)
    canvas.clip(0, 5, SIZE, 123)
    canvas.line(((104, 92), (104, 119)), 8.0, GOLD)
    canvas.disc(104, 80, 17.0, GOLD)


def icon_tool_nordic(canvas):
    """Draws a cross-country skier in full stride: a leg and the opposite arm forward, two poles, long gold skis."""
    # The pole planted ahead, and the one which trails behind the hand that has pushed.
    canvas.line(((110, 46), (94, 106)), 6.0, SNOW)
    canvas.line(((32, 50), (6, 84)), 6.0, SNOW)
    # The ski which glides, and the one which has kicked, its tail off the snow.
    canvas.line(((50, 118), (116, 118), (123, 113)), 8.0, GOLD)
    canvas.line(((4, 104), (54, 115)), 8.0, GOLD)
    # The leg which has kicked, the arm behind, the body leaning forward, the leg which glides and the arm ahead.
    canvas.line(((56, 71), (38, 90), (20, 100)), 12.0, WHITE, 3.0)
    canvas.line(((68, 40), (32, 50)), 10.0, WHITE, 3.0)
    canvas.line(((57, 69), (74, 39)), 17.0, WHITE, 3.0)
    canvas.line(((58, 71), (82, 87), (74, 111)), 12.0, WHITE, 3.0)
    canvas.line(((76, 40), (96, 56), (110, 46)), 10.0, WHITE, 3.0)
    canvas.disc(91, 18, 13.0, WHITE)


def icon_tool_cannons(canvas):
    """Draws a snow cannon on its stand, blowing snow."""
    canvas.line(((44, 74), (22, 117)), 10.0, WHITE)
    canvas.line(((44, 74), (66, 117)), 10.0, WHITE)
    drum(canvas, 44, 62, -28.0, 62.0, 19.0, 27.0)
    spray(canvas, ((96, 28, 8.0), (112, 14, 6.0), (114, 42, 7.0), (100, 58, 6.0), (118, 68, 5.0), (104, 82, 5.0)))


def bust(canvas, x, y, radius, color, halo):
    """Draws a person from the shoulders up: the centre and the radius of the head."""
    width = radius * 2.0
    canvas.oval(x - width, y + radius * 1.5, x + width, y + radius * 6.5, color, halo)
    canvas.disc(x, y, radius, color, halo)


def icon_tool_visitors(canvas):
    """Draws two visitors, one behind the other, the nearer one in a gold bobble hat."""
    bust(canvas, 88, 36, 18.0, SNOW, 0.0)
    bust(canvas, 48, 50, 23.0, WHITE, 6.0)
    canvas.clip(0, 0, SIZE, 122)
    canvas.line(arc_points(48, 50, 23.0, 180.0, 360.0), 9.0, GOLD)
    canvas.poly(arc_points(48, 48, 23.0, 180.0, 360.0), GOLD)
    canvas.disc(48, 19, 9.0, GOLD)


def icon_tool_budget(canvas):
    """Draws the snowflake of the currency, with the branches and the twigs of the data card."""
    size = 53.0
    for index in range(FLAKE_BRANCHES):
        angle = 360.0 * index / FLAKE_BRANCHES + 90.0
        canvas.line(((64, 64), polar(64, 64, size, angle)), 10.0, FLAKE_GOLD)
        start = polar(64, 64, size * FLAKE_TWIG, angle)
        for side in (-1.0, 1.0):
            twig = polar(start[0], start[1], size * FLAKE_TWIG, angle + side * 180.0 / FLAKE_BRANCHES)
            canvas.line((start, twig), 10.0, FLAKE_GOLD)


def icon_tool_remove(canvas):
    """Draws a bin."""
    canvas.line(((50, 24), (50, 11), (78, 11), (78, 24)), 9.0, WHITE)
    canvas.line(((14, 30), (114, 30)), 12.0, WHITE)
    canvas.poly(((28, 48), (100, 48), (93, 117), (35, 117)), WHITE, 0.0, 5.0)
    canvas.line(((51, 60), (53, 105)), 9.0, None)
    canvas.line(((77, 60), (75, 105)), 9.0, None)


def icon_tool_undo(canvas):
    """Draws an arrow which curves back to the left."""
    canvas.arc(66, 64, 50.0, -138.0, 110.0, 15.0, WHITE)
    start = polar(66, 64, 50.0, -138.0)
    arrow_head(canvas, start[0], start[1], -138.0 - 90.0, 28.0, 24.0, WHITE)


def icon_tool_new(canvas):
    """Draws the mountain with a gold plus sign: a new game."""
    mountain(canvas)
    for halo in (6.0, 0.0):
        canvas.line(((72, 92), (118, 92)), 14.0, GOLD, halo)
        canvas.line(((95, 69), (95, 115)), 14.0, GOLD, halo)


def icon_tool_exit(canvas):
    """Draws a door with a gold arrow which leaves it."""
    canvas.line(((62, 11), (11, 11), (11, 117), (62, 117)), 13.0, WHITE)
    canvas.line(((44, 64), (100, 64)), 15.0, GOLD)
    arrow_head(canvas, 94, 64, 0.0, 26.0, 27.0, GOLD)


# --- Settings of a new game -----------------------------------------------------------------------------------------

def icon_setup_start(canvas):
    """Draws a gold flag planted on a summit: the game starts."""
    canvas.poly(((2, 132), (52, 62), (102, 132)), WHITE, 0.0, 3.0)
    canvas.clip(0, 0, SIZE, 122)
    canvas.line(((52, 68), (52, 10)), 9.0, WHITE)
    canvas.poly(((62, 11), (112, 26), (62, 41)), GOLD, 0.0, 4.0)


def icon_setup_random(canvas):
    """Draws a die showing five."""
    canvas.box(9, 9, 119, 119, 20.0, WHITE)
    for x, y in ((38, 38), (90, 38), (64, 64), (38, 90), (90, 90)):
        canvas.disc(x, y, 11.0, None)


def icon_setup_reset(canvas):
    """Draws an arrow which turns clockwise almost all the way around a gold dot: back to the start."""
    canvas.arc(64, 66, 48.0, -40.0, -320.0, 15.0, WHITE)
    end = polar(64, 66, 48.0, -40.0)
    arrow_head(canvas, end[0], end[1], -40.0 + 90.0, 26.0, 23.0, WHITE)
    canvas.disc(64, 66, 15.0, GOLD)


def icon_setup_cancel(canvas):
    """Draws a cross."""
    canvas.line(((18, 18), (110, 110)), 18.0, WHITE)
    canvas.line(((110, 18), (18, 110)), 18.0, WHITE)


def icon_setup_relaxed(canvas):
    """Draws a smiling gold sun which rises behind a soft white hill: a gentle game."""
    for angle in (-150.0, -120.0, -90.0, -60.0, -30.0):
        canvas.line((polar(64, 56, 49.0, angle), polar(64, 56, 57.0, angle)), 10.0, GOLD)
    canvas.disc(64, 56, 39.0, GOLD)
    canvas.disc(50, 44, 6.5, None)
    canvas.disc(78, 44, 6.5, None)
    canvas.arc(64, 48, 21.0, 25.0, 155.0, 8.0, None)
    canvas.oval(-30, 86, 158, 190, WHITE, 6.0)
    canvas.clip(0, 0, SIZE, 122)


def icon_setup_balanced(canvas):
    """Draws a balance at rest, its two gold pans level under the beam."""
    canvas.line(((64, 20), (64, 108)), 11.0, WHITE)
    canvas.line(((34, 114), (94, 114)), 13.0, WHITE)
    canvas.line(((16, 26), (112, 26)), 11.0, WHITE)
    canvas.disc(64, 22, 11.0, WHITE)
    for x in (24.0, 104.0):
        canvas.line(((x - 15.0, 72), (x, 28), (x + 15.0, 72)), 5.0, WHITE)
        canvas.oval(x - 21.0, 48, x + 21.0, 90, GOLD, 4.0)
        canvas.clip(0, 0, SIZE, 122)
    # Each pan is the lower half of its disc: the upper half goes, the cords come back over the gap.
    for x in (24.0, 104.0):
        canvas.box(x - 26.0, 40, x + 26.0, 69, 0.0, None)
        canvas.line(((x - 15.0, 68), (x, 28), (x + 15.0, 68)), 5.0, WHITE)
    canvas.line(((16, 26), (112, 26)), 11.0, WHITE)


def icon_setup_realistic(canvas):
    """Draws a steep jagged peak under a storm cloud which throws a gold bolt: hard, as the real mountain."""
    canvas.poly(((2, 124), (26, 58), (40, 84), (56, 18), (70, 62), (82, 44), (118, 124)), WHITE, 0.0, 2.0)
    canvas.clip(0, 0, SIZE, 122)
    canvas.disc(74, 24, 15.0, SNOW, 5.0)
    canvas.disc(96, 20, 17.0, SNOW, 5.0)
    canvas.box(58, 22, 122, 44, 11.0, SNOW, 5.0)
    canvas.disc(74, 24, 15.0, SNOW)
    canvas.disc(96, 20, 17.0, SNOW)
    canvas.poly(((98, 46), (80, 78), (92, 78), (82, 108), (112, 68), (98, 68), (108, 46)), GOLD, 5.0, 1.5)


# The three sliders of all the settings: height of each line and place of its knob.
SLIDERS = ((24.0, 84.0), (64.0, 36.0), (104.0, 70.0))


def slider(canvas, y, knob):
    """Draws the line of a slider with its gold knob."""
    canvas.line(((12, y), (116, y)), 10.0, WHITE)
    canvas.disc(knob, y, 15.0, GOLD, 5.0)


def icon_setup_more(canvas):
    """Draws three sliders with their gold knobs at different places: all the settings."""
    for y, knob in SLIDERS:
        slider(canvas, y, knob)


def icon_setup_fewer(canvas):
    """Draws one slider between two chevrons which fold toward it: the settings back to the short page."""
    slider(canvas, 64.0, 64.0)
    canvas.line(((36, 12), (64, 30), (92, 12)), 11.0, WHITE)
    canvas.line(((36, 116), (64, 98), (92, 116)), 11.0, WHITE)


# --- Levels ---------------------------------------------------------------------------------------------------------

def icon_level_suggested(canvas):
    """Draws a lit light bulb with its rays: the advised choice."""
    canvas.disc(64, 44, 34.0, GOLD)
    canvas.poly(((46, 68), (82, 68), (79, 90), (49, 90)), GOLD)
    canvas.line(((47, 101), (81, 101)), 9.0, WHITE)
    canvas.line(((53, 116), (75, 116)), 9.0, WHITE)
    for angle in (180.0, 222.0, 318.0, 0.0):
        canvas.line((polar(64, 44, 44.0, angle), polar(64, 44, 54.0, angle)), 9.0, WHITE)


# The white edge of the sign of a level, in the units of the picture: two pixels on an icon of 28.
SIGN_EDGE = 10.0


def sign(canvas, points, centre, inner, color):
    """Draws the sign of a level as the map does: a white shape, filled with the colour of the level inside its edge.

    The shape has an inscribed circle, given by its centre and its radius: the fill is the shape reduced towards
    that centre, which leaves an edge of the same width on every side.
    """
    factor = (inner - SIGN_EDGE) / inner
    canvas.poly(points, WHITE, 0.0, 2.0)
    canvas.poly([(centre[0] + (x - centre[0]) * factor, centre[1] + (y - centre[1]) * factor) for x, y in points],
                color)


def icon_grade_green(canvas):
    """Draws the sign of a green run: a disc."""
    canvas.disc(64, 64, 56.0, WHITE)
    canvas.disc(64, 64, 56.0 - SIGN_EDGE, GREEN)


def icon_grade_blue(canvas):
    """Draws the sign of a blue run: a square."""
    sign(canvas, ((14, 14), (114, 14), (114, 114), (14, 114)), (64.0, 64.0), 50.0, BLUE)


def icon_grade_red(canvas):
    """Draws the sign of a red run: a triangle pointing up."""
    points = ((64, 10), (122, 114), (6, 114))
    side = math.hypot(58.0, 104.0)
    inner = 116.0 * 104.0 / (116.0 + 2.0 * side)
    sign(canvas, points, (64.0, 114.0 - inner), inner, RED)


def icon_grade_black(canvas):
    """Draws the sign of a black run: a diamond, a square on its corner."""
    sign(canvas, ((64, 5), (123, 64), (64, 123), (5, 64)), (64.0, 64.0), 59.0 / math.sqrt(2.0), BLACK)


def icon_grade_route(canvas):
    """Draws the sign of a ski route: the yellow pole with dark bands that marks it in the snow."""
    canvas.box(36, 4, 92, 124, 6.0, WHITE)
    canvas.box(44, 12, 84, 116, 2.0, ROUTE)
    for top in (32, 72):
        canvas.box(44, top, 84, top + 22, 0.0, BLACK)


# --- Types of lift --------------------------------------------------------------------------------------------------

def cable(canvas, y=10.0):
    """Draws the cable of a lift across the top."""
    canvas.line(((8, y), (120, y)), 8.0, SNOW)


def grip(canvas, color=WHITE):
    """Draws the grip of a carrier on the cable."""
    canvas.box(51, 4, 77, 20, 6.0, color, 4.0)


def icon_type_rope_tow(canvas):
    """Draws a skier pulled by the low rope he holds."""
    canvas.line(((8, 66), (120, 46)), 8.0, SNOW)
    canvas.line(((14, 118), (104, 108)), 10.0, WHITE)
    canvas.line(((50, 48), (46, 84), (58, 112)), 17.0, WHITE, 4.0)
    canvas.line(((52, 52), (86, 53)), 11.0, WHITE, 4.0)
    canvas.disc(54, 20, 15.0, WHITE)
    canvas.disc(88, 53, 9.0, GOLD, 3.0)


def icon_type_carpet(canvas):
    """Draws a beginner standing on the belt of a moving carpet, under the arch of its clear gallery."""
    canvas.line([(12, 92)] + arc_points(64, 60, 52, 180.0, 360.0) + [(116, 92)], 9.0, SNOW)
    canvas.line(((53, 97), (60, 76), (68, 76), (75, 97)), 11.0, WHITE)
    canvas.line(((44, 78), (50, 58), (78, 58), (84, 78)), 10.0, WHITE)
    canvas.line(((64, 60), (64, 76)), 20.0, WHITE)
    canvas.disc(64, 33, 13.0, WHITE)
    canvas.line(((16, 115), (112, 115)), 14.0, WHITE, 4.0)
    canvas.disc(16, 115, 5.5, GOLD)
    canvas.disc(112, 115, 5.5, GOLD)


def icon_type_platter(canvas):
    """Draws the pole and the round disc of a platter lift."""
    cable(canvas)
    canvas.line(((64, 12), (64, 96)), 10.0, WHITE)
    grip(canvas)
    canvas.oval(30, 92, 98, 124, WHITE)


def icon_type_t_bar(canvas):
    """Draws the pole and the wide bar of a T-bar."""
    cable(canvas)
    canvas.line(((64, 12), (64, 114)), 10.0, WHITE)
    grip(canvas)
    canvas.line(((12, 116), (116, 116)), 15.0, WHITE)


def chair(canvas, seats, radius, width, bubble):
    """Draws a chair seen from the front, a rider on each seat, under the bubble of a detachable one when asked."""
    cable(canvas)
    canvas.line(((64, 12), (64, 40)), 10.0, WHITE)
    left, right = 64.0 - width / 2.0, 64.0 + width / 2.0
    top = 93.0 - 2.0 * radius
    if bubble:
        grip(canvas, GOLD)
        dome = [(64.0 + (width / 2.0 - 2.0) * math.cos(math.radians(angle)),
                 top - 6.0 + (top - 6.0 - 34.0) * math.sin(math.radians(angle))) for angle in range(180, 361, 3)]
        canvas.poly(dome, SNOW, 0.0, 2.0)
    else:
        grip(canvas)
        canvas.line(((left + 5.0, 54.0), (left + 5.0, 40.0), (right - 5.0, 40.0), (right - 5.0, 54.0)), 9.0, WHITE)
    canvas.box(left, 112, right, 123, 5.0, WHITE)
    pitch = (width - 8.0) / seats
    for seat in range(seats):
        x = left + 4.0 + pitch * (seat + 0.5)
        canvas.disc(x, 93.0 - radius, radius, WHITE)
        canvas.box(x - radius, 96, x + radius, 116, radius * 0.6, WHITE)


def icon_type_chair_2(canvas):
    """Draws a chair of two seats."""
    chair(canvas, 2, 17.0, 84.0, False)


def icon_type_chair_3(canvas):
    """Draws a chair of three seats."""
    chair(canvas, 3, 14.0, 104.0, False)


def icon_type_chair_4(canvas):
    """Draws a chair of four seats."""
    chair(canvas, 4, 11.5, 118.0, False)


def icon_type_express_4(canvas):
    """Draws a detachable chair of four seats under its bubble."""
    chair(canvas, 4, 11.5, 118.0, True)


def icon_type_express_6(canvas):
    """Draws a detachable chair of six seats under its bubble."""
    chair(canvas, 6, 7.5, 118.0, True)


def icon_type_egg(canvas):
    """Draws the round cabin of an egg lift, with its band of window."""
    cable(canvas)
    canvas.line(((64, 12), (64, 44)), 10.0, WHITE)
    grip(canvas)
    canvas.oval(24, 38, 104, 124, WHITE)
    canvas.box(36, 58, 92, 84, 12.0, None)


def icon_type_gondola(canvas):
    """Draws the square cabin of a gondola, with its two windows."""
    cable(canvas)
    canvas.line(((64, 12), (64, 44)), 10.0, WHITE)
    grip(canvas)
    canvas.box(16, 40, 112, 122, 12.0, WHITE)
    canvas.box(27, 52, 59, 86, 5.0, None)
    canvas.box(69, 52, 101, 86, 5.0, None)


def icon_type_cable_car(canvas):
    """Draws the large cabin of a cable car, which rolls on two cables."""
    cable(canvas, 8.0)
    cable(canvas, 27.0)
    canvas.line(((64, 18), (64, 56)), 12.0, WHITE, 4.0)
    canvas.line(((42, 17), (86, 17)), 12.0, WHITE, 4.0)
    canvas.line(((64, 18), (64, 56)), 12.0, WHITE)
    canvas.box(5, 52, 123, 123, 10.0, WHITE)
    for index in range(4):
        canvas.box(15 + 26 * index, 63, 35 + 26 * index, 90, 4.0, None)


def icon_type_blast(canvas):
    """Draws the cable of an avalanche blasting line on its slim pylon, a round gold charge hanging from its carrier."""
    cable(canvas)
    canvas.line(((12, 119), (52, 119)), 10.0, WHITE)
    canvas.poly(((23, 116), (29, 20), (35, 20), (41, 116)), WHITE, 0.0, 3.0)
    canvas.line(((17, 11), (47, 11)), 14.0, WHITE, 4.0)
    canvas.line(((88, 14), (88, 70)), 7.0, WHITE)
    canvas.box(74, 3, 102, 21, 6.0, WHITE, 4.0)
    canvas.disc(88, 92, 25.0, GOLD, 4.0)


def burst(x, y, reaches, turn):
    """Points of the star of a burst: its centre, the reach of each ray and of the hollow after it, its turn."""
    count = len(reaches)
    return [polar(x, y, reach, turn + 360.0 * index / count) for index, reach in enumerate(reaches)]


def icon_blast_fire(canvas):
    """Draws the burst of a charge in gold over a snowy slope, snow thrown around it: blast now."""
    canvas.poly(burst(62.0, 62.0, (58, 26, 44, 24, 52, 27, 40, 26, 40, 26, 40, 26, 50, 26, 42, 24), -90.0), GOLD,
                0.0, 2.5)
    canvas.poly(burst(62.0, 62.0, (25, 12, 21, 12, 24, 12, 20, 12, 20, 12, 20, 12, 24, 12, 21, 12), -90.0), WHITE,
                0.0, 2.0)
    canvas.poly(((-8, 86), (136, 110), (136, 136), (-8, 136)), WHITE, 5.0, 4.0)
    spray(canvas, ((108, 22, 7.5), (118, 52, 6.0), (14, 24, 6.5), (8, 56, 5.5), (96, 8, 4.5)))
    canvas.clip(0, 0, 124, 123)


# --- Cannons --------------------------------------------------------------------------------------------------------

def icon_cannon_air_water_gun(canvas):
    """Draws the long tube of an air and water gun on its tripod."""
    canvas.line(((48, 72), (26, 117)), 10.0, WHITE)
    canvas.line(((48, 72), (74, 117)), 10.0, WHITE)
    canvas.line(((16, 88), (86, 44)), 20.0, WHITE, 4.0)
    spray(canvas, ((104, 26, 8.0), (116, 10, 6.0), (116, 44, 7.0), (104, 60, 6.0), (118, 70, 5.0)))


def icon_cannon_lance(canvas):
    """Draws the tall thin mast of a lance, snow falling from its head."""
    canvas.line(((30, 112), (76, 16)), 10.0, WHITE)
    canvas.line(((76, 16), (92, 12)), 14.0, WHITE)
    canvas.box(5, 100, 49, 123, 5.0, GOLD, 4.0)
    spray(canvas, ((108, 28, 8.0), (94, 46, 6.0), (116, 54, 7.0), (100, 72, 6.0), (118, 82, 5.0), (106, 98, 5.0)))


def icon_cannon_fan_gun(canvas):
    """Draws the wide barrel of a fan gun on its two wheels."""
    canvas.line(((50, 70), (50, 94)), 16.0, WHITE)
    canvas.line(((24, 94), (82, 94)), 10.0, WHITE)
    drum(canvas, 48, 46, -18.0, 66.0, 22.0, 30.0)
    for x in (28, 78):
        canvas.disc(x, 107, 16.0, WHITE, 4.0)
        canvas.disc(x, 107, 6.0, None)
    spray(canvas, ((104, 24, 8.0), (118, 42, 6.0), (106, 62, 6.0), (118, 80, 5.0)))


def icon_cannon_fan_tower(canvas):
    """Draws the barrel of a fan gun at the top of its mast."""
    canvas.line(((44, 60), (44, 118)), 12.0, WHITE)
    canvas.line(((18, 118), (70, 118)), 10.0, WHITE)
    drum(canvas, 46, 40, -12.0, 60.0, 20.0, 27.0)
    spray(canvas, ((98, 26, 8.0), (114, 38, 7.0), (100, 56, 6.0), (116, 70, 6.0), (102, 86, 5.0), (118, 100, 5.0)))


def icon_cannon_snow_factory(canvas):
    """Draws the container of a snow factory, its pipe and the heap of snow it makes."""
    canvas.line(((34, 60), (34, 12), (98, 12), (98, 36)), 13.0, WHITE)
    canvas.box(5, 54, 75, 118, 6.0, WHITE)
    canvas.line(((19, 76), (61, 76)), 10.0, None)
    canvas.line(((19, 97), (61, 97)), 10.0, None)
    canvas.disc(98, 56, 7.0, SNOW)
    canvas.poly(((64, 130), (98, 78), (132, 130)), SNOW, 5.0, 7.0)
    canvas.clip(0, 0, 124, 121)


# --- Modes of the cannons -------------------------------------------------------------------------------------------

def icon_cannon_automatic(canvas):
    """Draws two arrows which turn around a gold A."""
    for start in (195.0, 15.0):
        canvas.arc(64, 64, 52.0, start, start + 108.0, 12.0, WHITE)
        end = polar(64, 64, 52.0, start + 108.0)
        arrow_head(canvas, end[0], end[1], start + 108.0 + 90.0, 20.0, 16.0, WHITE)
    canvas.line(((45, 88), (64, 38), (83, 88)), 12.0, GOLD)
    canvas.line(((54, 74), (74, 74)), 9.0, GOLD)


def icon_cannon_full(canvas):
    """Draws a gauge, its needle at the gold end of the dial."""
    canvas.arc(64, 72, 52.0, 140.0, 298.0, 14.0, WHITE)
    canvas.arc(64, 72, 52.0, 324.0, 400.0, 14.0, GOLD)
    canvas.line(((64, 72), polar(64, 72, 36.0, 330.0)), 12.0, WHITE)
    canvas.disc(64, 72, 13.0, WHITE)


def icon_cannon_stopped(canvas):
    """Draws the power sign."""
    canvas.arc(64, 68, 48.0, 307.0, 593.0, 15.0, WHITE)
    canvas.line(((64, 12), (64, 62)), 15.0, WHITE)


# --- Rules of the resort --------------------------------------------------------------------------------------------

def icon_tool_rules(canvas):
    """Draws a list of three lines, each one ticked in gold."""
    for y in (24.0, 64.0, 104.0):
        canvas.line(((10, y), (22, y + 12.0), (44, y - 12.0)), 10.0, GOLD)
        canvas.line(((66, y), (116, y)), 13.0, WHITE)


def check_box(canvas):
    """Draws the empty box of a rule."""
    canvas.box(8, 20, 108, 120, 16.0, WHITE)
    canvas.box(21, 33, 95, 107, 6.0, None)


def icon_rule_on(canvas):
    """Draws the box of a rule with a gold tick which goes over its corner."""
    check_box(canvas)
    canvas.line(((36, 64), (58, 88), (114, 18)), 17.0, GOLD, 7.0)


def icon_rule_off(canvas):
    """Draws the empty box of a rule."""
    check_box(canvas)


# --- Orders of a lift or a run --------------------------------------------------------------------------------------

def icon_order_open(canvas):
    """Draws a barrier with its striped gold boom raised."""
    canvas.box(6, 108, 62, 121, 5.0, WHITE)
    canvas.box(18, 62, 50, 114, 6.0, WHITE)
    canvas.line(((34, 78), polar(34, 78, 96.0, -40.0)), 19.0, GOLD, 6.0)
    for along in (44.0, 72.0):
        x, y = polar(34, 78, along, -40.0)
        canvas.line((polar(x, y, 14.0, -130.0), polar(x, y, 14.0, 50.0)), 9.0, None)
    canvas.disc(34, 78, 5.0, None)


def icon_order_closed(canvas):
    """Draws the no-entry sign: a disc with a bar cut across it."""
    canvas.disc(64, 64, 57.0, WHITE)
    canvas.line(((33, 64), (95, 64)), 19.0, None)


# --- Answers to a random event --------------------------------------------------------------------------------------

def icon_event_act(canvas):
    """Draws a hand with its thumb up, out of a gold cuff: the offer of the event is taken."""
    canvas.box(8, 60, 32, 118, 6.0, GOLD)
    canvas.line(((62, 62), (74, 20)), 24.0, WHITE)
    canvas.box(42, 54, 116, 118, 15.0, WHITE)
    for y in (70.0, 86.0, 102.0):
        canvas.line(((80, y), (120, y)), 5.0, None)
    canvas.clip(0, 0, 117, SIZE)


def icon_event_let(canvas):
    """Draws an open hand held up, two gold arcs of its wave beside it: no thanks, the event is let be."""
    canvas.box(46, 60, 106, 120, 17.0, WHITE)
    for x, top in ((53.0, 30.0), (69.0, 14.0), (85.0, 18.0), (100.0, 34.0)):
        canvas.line(((x, 80), (x, top)), 12.0, WHITE)
    canvas.line(((110, 100), (121, 74)), 13.0, WHITE)
    canvas.arc(74, 62, 50.0, 152.0, 208.0, 8.0, GOLD)
    canvas.arc(74, 62, 66.0, 162.0, 198.0, 8.0, GOLD)


# --- Price of the pass and loans ------------------------------------------------------------------------------------

def price_tag(canvas):
    """Draws the tag of a price, with its hole."""
    canvas.poly(((10, 48), (40, 16), (94, 16), (94, 80), (40, 80)), WHITE, 0.0, 7.0)
    canvas.disc(36, 48, 9.0, None)


def icon_price_lower(canvas):
    """Draws the tag of a price with a gold arrow which goes down."""
    price_tag(canvas)
    canvas.line(((92, 54), (92, 96)), 15.0, GOLD, 6.0)
    arrow_head(canvas, 92, 94, 90.0, 26.0, 24.0, GOLD, 6.0)
    canvas.line(((92, 54), (92, 96)), 15.0, GOLD)


def icon_price_higher(canvas):
    """Draws the tag of a price with a gold arrow which goes up."""
    price_tag(canvas)
    canvas.line(((92, 78), (92, 117)), 15.0, GOLD, 6.0)
    arrow_head(canvas, 92, 80, -90.0, 26.0, 24.0, GOLD, 6.0)
    canvas.line(((92, 78), (92, 117)), 15.0, GOLD)


def gold_arrow(canvas, up):
    """Draws the gold arrow of a setting which goes lower or higher, as beside the tag of a price."""
    shaft = ((92, 78), (92, 117)) if up else ((92, 54), (92, 96))
    canvas.line(shaft, 15.0, GOLD, 6.0)
    arrow_head(canvas, 92, 80 if up else 94, -90.0 if up else 90.0, 26.0, 24.0, GOLD, 6.0)
    canvas.line(shaft, 15.0, GOLD)


def worker(canvas):
    """Draws a seasonal worker from the shoulders up: a bobble hat of snow blue with its rolled brim, a zipped jacket."""
    canvas.oval(4, 84, 80, 180, WHITE)
    canvas.line(((42, 104), (42, 124)), 6.0, None)
    canvas.disc(42, 58, 20.0, WHITE, 6.0)
    canvas.poly(arc_points(42, 46, 17.0, 180.0, 360.0), SNOW)
    canvas.line(arc_points(42, 46, 17.0, 180.0, 360.0), 9.0, SNOW)
    canvas.line(((19, 47), (65, 47)), 12.0, SNOW)
    canvas.disc(42, 17, 8.0, SNOW)
    canvas.clip(0, 0, SIZE, 122)


def icon_staff_lower(canvas):
    """Draws a seasonal worker with a gold arrow which goes down: a lower pay offered."""
    worker(canvas)
    gold_arrow(canvas, False)


def icon_staff_higher(canvas):
    """Draws a seasonal worker with a gold arrow which goes up: a higher pay offered."""
    worker(canvas)
    gold_arrow(canvas, True)


def icon_tool_staff(canvas):
    """Draws a worker of the resort seen from the front: a gold helmet with its brim, a jacket with two gold bands."""
    canvas.oval(10, 76, 118, 190, WHITE)
    canvas.line(((64, 70), (64, 124)), 6.0, None)
    canvas.line(((17, 105), (111, 105)), 10.0, GOLD, 4.0)
    canvas.disc(64, 46, 20.0, WHITE, 6.0)
    canvas.poly(arc_points(64, 37, 23.0, 180.0, 360.0), GOLD, 5.0, 3.0)
    canvas.line(((32, 39), (96, 39)), 11.0, GOLD, 5.0)
    canvas.poly(arc_points(64, 37, 23.0, 180.0, 360.0), GOLD, 0.0, 3.0)
    canvas.line(((64, 11), (64, 25)), 6.0, None)
    canvas.clip(0, 0, SIZE, 122)


def chevron(canvas, left):
    """Draws the chevron of a list which shows the people before, to the left, or the next ones, to the right."""
    tip, back = (30, 98) if left else (98, 30)
    canvas.line(((back, 14), (tip, 64), (back, 114)), 20.0, WHITE)


def icon_staff_before(canvas):
    """Draws a chevron to the left: the people before in the list."""
    chevron(canvas, True)


def icon_staff_next(canvas):
    """Draws a chevron to the right: the next people of the list."""
    chevron(canvas, False)


def icon_tool_sound(canvas):
    """Draws a loudspeaker and two waves of its sound, the far one in gold."""
    canvas.box(8, 44, 40, 84, 6.0, WHITE)
    canvas.poly(((30, 46), (62, 18), (62, 110), (30, 82)), WHITE, 0.0, 6.0)
    canvas.arc(62, 64, 28.0, -42.0, 42.0, 11.0, WHITE)
    canvas.arc(62, 64, 50.0, -46.0, 46.0, 11.0, GOLD)


def music_note(canvas):
    """Draws a quaver: its head, its stem and its flag."""
    canvas.oval(8, 78, 56, 114, WHITE)
    canvas.line(((49, 94), (49, 16)), 12.0, WHITE)
    canvas.poly(((49, 14), (80, 32), (80, 50), (49, 36)), WHITE, 0.0, 5.0)


def icon_sound_music_lower(canvas):
    """Draws a music note with a gold arrow which goes down."""
    music_note(canvas)
    gold_arrow(canvas, False)


def icon_sound_music_higher(canvas):
    """Draws a music note with a gold arrow which goes up."""
    music_note(canvas)
    gold_arrow(canvas, True)


def cow_bell(canvas):
    """Draws a cowbell: its strap loop, its flared body with a band, its clapper under it."""
    canvas.arc(44, 28, 13.0, 180.0, 360.0, 9.0, WHITE)
    canvas.disc(44, 108, 11.0, WHITE)
    canvas.poly(((28, 36), (60, 36), (76, 96), (12, 96)), WHITE, 5.0, 7.0)
    canvas.line(((24, 58), (64, 58)), 6.0, None)


def icon_sound_sounds_lower(canvas):
    """Draws a cowbell with a gold arrow which goes down."""
    cow_bell(canvas)
    gold_arrow(canvas, False)


def icon_sound_sounds_higher(canvas):
    """Draws a cowbell with a gold arrow which goes up."""
    cow_bell(canvas)
    gold_arrow(canvas, True)


def bank(canvas, left):
    """Draws a bank from its left side: a pediment on two columns, its door between them."""
    canvas.poly(((left + 3, 40), (left + 37, 11), (left + 71, 40)), WHITE, 0.0, 3.0)
    for x in (left + 5, left + 53):
        canvas.box(x, 52, x + 16, 102, 3.0, WHITE)
    canvas.box(left, 108, left + 74, 121, 4.0, WHITE)


def icon_loan_borrow(canvas):
    """Draws a bank with a gold arrow which leaves it: the money comes."""
    bank(canvas, 3.0)
    canvas.line(((40, 77), (98, 77)), 15.0, GOLD, 6.0)
    arrow_head(canvas, 96, 77, 0.0, 26.0, 21.0, GOLD, 6.0)
    canvas.line(((40, 77), (98, 77)), 15.0, GOLD)


def icon_loan_repay(canvas):
    """Draws a gold arrow which enters a bank: the money goes back."""
    bank(canvas, 51.0)
    canvas.line(((12, 77), (66, 77)), 15.0, GOLD, 6.0)
    arrow_head(canvas, 62, 77, 0.0, 26.0, 21.0, GOLD, 6.0)
    canvas.line(((12, 77), (66, 77)), 15.0, GOLD)


def icon_sale_buy(canvas):
    """Draws the mountain with a gold key standing beside it: the neighboring resort is bought."""
    mountain(canvas)
    for halo in (6.0, 0.0):
        canvas.disc(98, 36, 22.0, GOLD, halo)
        canvas.line(((98, 56), (98, 112)), 14.0, GOLD, halo)
        canvas.line(((98, 88), (116, 88)), 12.0, GOLD, halo)
        canvas.line(((98, 111), (116, 111)), 12.0, GOLD, halo)
    canvas.disc(98, 33, 9.0, None)


def icon_sale_merge(canvas):
    """Draws a white mountain and a gold one which overlap, each with its snow cap: two resorts become one."""
    canvas.poly(((46, 118), (86, 32), (126, 118)), GOLD, 0.0, 3.0)
    canvas.line(((64, 72), (76, 61), (86, 72), (96, 61), (110, 72)), 7.0, None)
    canvas.poly(((2, 118), (38, 12), (74, 118)), WHITE, 6.0, 3.0)
    canvas.line(((18, 60), (29, 48), (38, 60), (47, 48), (58, 60)), 7.0, None)
    canvas.clip(0, 0, SIZE, 122)


def icon_sale_open(canvas):
    """Draws a bare mountain, only its outline and its snow cap, with a gold flag planted on it: a ski area opens."""
    canvas.line(((8, 115), (48, 17), (88, 115)), 10.0, WHITE, 0.0, True)
    canvas.poly(((48, 12), (29, 55), (37, 47), (48, 59), (59, 47), (67, 55)), WHITE, 0.0, 3.0)
    for halo in (6.0, 0.0):
        canvas.line(((86, 113), (86, 40)), 10.0, GOLD, halo)
        canvas.poly(((90, 43), (122, 43), (111, 58), (122, 73), (90, 73)), GOLD, halo, 3.0)
    canvas.clip(0, 0, SIZE, 122)


def icon_link_build(canvas):
    """Draws two summits, a cable from one to the other and a gold cabin hanging in the middle: a link is built."""
    canvas.poly(((2, 122), (30, 58), (58, 122)), WHITE, 0.0, 3.0)
    canvas.poly(((72, 122), (99, 32), (126, 122)), WHITE, 0.0, 3.0)
    canvas.line(((30, 52), (99, 26)), 8.0, SNOW)
    canvas.disc(30, 52, 7.0, WHITE)
    canvas.disc(99, 26, 7.0, WHITE)
    canvas.line(((64, 39), (64, 64)), 9.0, GOLD, 4.0)
    canvas.box(43, 58, 85, 98, 9.0, GOLD, 5.0)
    canvas.box(51, 67, 77, 80, 4.0, None)
    canvas.clip(0, 0, SIZE, 122)


# --- Town -----------------------------------------------------------------------------------------------------------

def house(canvas, left, right, eave, base, rise, color, halo=0.0):
    """Draws a house seen from the front: its walls and a roof with two slopes which overhangs them."""
    middle = (left + right) / 2.0
    canvas.box(left, eave - 2, right, base, 3.0, color, halo)
    canvas.poly(((left - 7, eave), (middle, eave - rise), (right + 7, eave)), color, halo, 3.0)
    canvas.box(left, eave - 2, right, base, 3.0, color)


def icon_tool_town(canvas):
    """Draws the town: a church with its steeple behind a white house and a gold one."""
    canvas.box(82, 44, 104, 122, 2.0, SNOW)
    canvas.poly(((80, 46), (93, 8), (106, 46)), SNOW, 0.0, 3.0)
    house(canvas, 12, 62, 70, 126, 34, WHITE, 6.0)
    canvas.box(28, 92, 46, 130, 3.0, None)
    house(canvas, 68, 112, 92, 126, 26, GOLD, 6.0)
    canvas.box(82, 104, 98, 130, 3.0, None)
    canvas.clip(0, 0, SIZE, 122)


def icon_tool_road(canvas):
    """Draws a road which runs away, with its gold middle line."""
    canvas.poly(((14, 120), (48, 12), (80, 12), (114, 120)), WHITE, 0.0, 3.0)
    canvas.line(((64, 14), (64, 30)), 7.0, None)
    canvas.line(((64, 14), (64, 28)), 6.0, GOLD, 3.0)
    canvas.line(((64, 46), (64, 70)), 8.0, GOLD, 4.0)
    canvas.line(((64, 90), (64, 118)), 10.0, GOLD, 4.0)
    canvas.clip(0, 8, SIZE, 122)


def icon_tool_mountain(canvas):
    """Draws the mountain and a gold arrow which goes back to it."""
    mountain(canvas)
    canvas.line(((122, 96), (94, 96)), 15.0, GOLD, 5.0)
    arrow_head(canvas, 98, 96, 180.0, 26.0, 25.0, GOLD, 5.0)
    canvas.line(((122, 96), (100, 96)), 15.0, GOLD)


def icon_town_chalets(canvas):
    """Draws a chalet: a wide roof, a chimney, a gold door and a window."""
    canvas.box(84, 20, 98, 52, 2.0, WHITE)
    canvas.poly(((6, 66), (64, 16), (122, 66)), WHITE, 0.0, 4.0)
    canvas.box(20, 60, 108, 122, 3.0, WHITE)
    canvas.line(((14, 68), (114, 68)), 5.0, None)
    canvas.box(34, 84, 56, 126, 3.0, None)
    canvas.box(38, 88, 52, 126, 2.0, GOLD)
    canvas.box(70, 84, 94, 104, 3.0, None)
    canvas.clip(0, 0, SIZE, 122)


def icon_town_residence(canvas):
    """Draws a large block of flats: rows of windows under a low roof, a gold door."""
    canvas.poly(((8, 34), (64, 10), (120, 34)), WHITE, 0.0, 3.0)
    canvas.box(16, 36, 112, 122, 3.0, WHITE)
    canvas.line(((10, 40), (118, 40)), 5.0, None)
    for row in range(3):
        for column in range(4):
            if row == 2 and column in (1, 2):
                continue
            canvas.box(26 + column * 21, 50 + row * 24, 39 + column * 21, 64 + row * 24, 2.0, None)
    canvas.box(52, 96, 76, 126, 3.0, None)
    canvas.box(56, 100, 72, 126, 2.0, GOLD)
    canvas.clip(0, 0, SIZE, 122)


def icon_town_hotel(canvas):
    """Draws a bed under a gold star: the hotel."""
    canvas.line(((12, 52), (12, 118)), 12.0, WHITE)
    canvas.line(((116, 84), (116, 118)), 12.0, WHITE)
    canvas.box(12, 80, 116, 102, 4.0, WHITE)
    canvas.box(24, 60, 58, 82, 8.0, SNOW)
    canvas.box(62, 66, 114, 82, 6.0, WHITE)
    points = []
    for index in range(10):
        points.append(polar(84, 30, 22.0 if index % 2 == 0 else 9.5, -90.0 + index * 36.0))
    canvas.poly(points, GOLD, 0.0, 2.0)


def icon_town_restaurant(canvas):
    """Draws a fork and a knife on each side of a gold plate."""
    canvas.disc(64, 64, 30.0, GOLD)
    canvas.disc(64, 64, 17.0, None)
    canvas.disc(64, 64, 11.0, GOLD)
    for x in (8, 18, 28):
        canvas.line(((x, 12), (x, 44)), 6.0, WHITE)
    canvas.line(((8, 44), (28, 44)), 8.0, WHITE)
    canvas.line(((18, 44), (18, 116)), 10.0, WHITE)
    canvas.poly(((104, 12), (118, 26), (118, 66), (104, 66)), WHITE, 0.0, 3.0)
    canvas.line(((110, 60), (110, 116)), 10.0, WHITE)


def icon_town_bar(canvas):
    """Draws a mug of gold beer under its foam."""
    canvas.arc(86, 76, 22.0, -80.0, 80.0, 11.0, WHITE)
    canvas.box(22, 40, 88, 118, 8.0, WHITE)
    canvas.box(34, 54, 76, 106, 3.0, GOLD)
    canvas.line(((48, 62), (48, 98)), 6.0, WHITE)
    canvas.line(((62, 62), (62, 98)), 6.0, WHITE)
    for x, y, radius in ((30, 32, 15.0), (52, 24, 17.0), (76, 30, 15.0), (64, 38, 14.0), (40, 40, 12.0)):
        canvas.disc(x, y, radius, SNOW)


def icon_town_food_shop(canvas):
    """Draws a shopping trolley with gold goods."""
    canvas.line(((6, 20), (26, 20), (44, 88), (104, 88)), 10.0, WHITE)
    canvas.poly(((36, 42), (116, 42), (106, 74), (44, 74)), WHITE, 0.0, 4.0)
    canvas.line(((62, 40), (64, 76)), 5.0, None)
    canvas.line(((88, 40), (86, 76)), 5.0, None)
    canvas.disc(52, 110, 11.0, WHITE)
    canvas.disc(96, 110, 11.0, WHITE)
    canvas.disc(58, 24, 12.0, GOLD)
    canvas.disc(88, 22, 14.0, GOLD)


def icon_town_ski_rental(canvas):
    """Draws a ski crossed with a snowboard and a gold tag: skis and snowboards to rent."""
    canvas.line(((27, 105), (89, 25)), 28.0, WHITE)
    for along in (0.2, 0.8):
        x, y = 27 + 62 * along, 105 - 80 * along
        canvas.line(((x - 7.6, y - 5.9), (x + 7.6, y + 5.9)), 5.5, None)
    canvas.line(((108, 116), (32, 22), (22, 12)), 11.0, WHITE, 5.0)
    canvas.disc(98, 98, 22.0, GOLD, 6.0)
    canvas.disc(98, 90, 6.0, None)


def icon_town_ski_school(canvas):
    """Draws a ski track which winds between two gold flags: a lesson."""
    canvas.line(((64, 8), (36, 34), (86, 66), (40, 98), (58, 120)), 12.0, SNOW)
    canvas.line(((22, 44), (22, 92)), 9.0, WHITE, 4.0)
    canvas.poly(((27, 46), (56, 56), (27, 68)), GOLD, 4.0, 3.0)
    canvas.line(((96, 14), (96, 62)), 9.0, WHITE, 4.0)
    canvas.poly(((101, 16), (124, 26), (101, 38)), GOLD, 4.0, 3.0)
    canvas.clip(0, 0, SIZE, 124)


def small_car(canvas, left, base, wide, color, halo=0.0):
    """Draws a car seen from the side, on its two wheels."""
    unit = wide / 100.0
    canvas.poly(((left + 22 * unit, base - 46 * unit), (left + 66 * unit, base - 46 * unit),
                 (left + 84 * unit, base - 24 * unit), (left + 12 * unit, base - 24 * unit)), color, halo, 5.0 * unit)
    canvas.box(left, base - 28 * unit, left + wide, base - 6 * unit, 7.0 * unit, color, halo)
    canvas.poly(((left + 22 * unit, base - 46 * unit), (left + 66 * unit, base - 46 * unit),
                 (left + 84 * unit, base - 24 * unit), (left + 12 * unit, base - 24 * unit)), color, 0.0, 5.0 * unit)
    canvas.poly(((left + 29 * unit, base - 41 * unit), (left + 44 * unit, base - 41 * unit),
                 (left + 44 * unit, base - 30 * unit), (left + 24 * unit, base - 30 * unit)), None)
    canvas.poly(((left + 52 * unit, base - 41 * unit), (left + 63 * unit, base - 41 * unit),
                 (left + 72 * unit, base - 30 * unit), (left + 52 * unit, base - 30 * unit)), None)
    for x in (24, 76):
        canvas.disc(left + x * unit, base - 6 * unit, 14.0 * unit, None)
        canvas.disc(left + x * unit, base - 6 * unit, 10.0 * unit, color)


def icon_town_car_park(canvas):
    """Draws a car in its marked bay."""
    canvas.line(((10, 12), (10, 118)), 9.0, GOLD)
    canvas.line(((118, 12), (118, 118)), 9.0, GOLD)
    small_car(canvas, 22, 100, 84.0, WHITE)


def icon_town_garage(canvas):
    """Draws two cars one above the other, each on its deck: a car park of several floors."""
    canvas.line(((8, 60), (120, 60)), 9.0, GOLD)
    canvas.line(((8, 120), (120, 120)), 9.0, GOLD)
    canvas.line(((8, 8), (120, 8)), 9.0, GOLD)
    small_car(canvas, 30, 55, 68.0, WHITE)
    small_car(canvas, 30, 115, 68.0, WHITE)


def snow_groomer(canvas, left, base, wide, color, halo=0.0):
    """Draws a snow groomer seen from the side, driving to the right: a cab on a long track, a blade, a tiller."""
    unit = wide / 100.0

    def at(x, y):
        return (left + x * unit, base - y * unit)
    cab = (at(40, 40), at(40, 72), at(66, 72), at(76, 40))
    for ring in (halo, 0.0):
        if halo and not ring:
            continue
        canvas.box(left + 14 * unit, base - 27 * unit, left + 84 * unit, base, 13.0 * unit, color, ring)
        canvas.box(left + 16 * unit, base - 46 * unit, left + 80 * unit, base - 33 * unit, 3.0 * unit, color, ring)
        canvas.poly(cab, color, ring, 4.0 * unit)
        canvas.line((at(93, 46), at(89, 22), at(96, 3)), 8.0 * unit, color, ring)
        canvas.line((at(80, 36), at(89, 28)), 7.0 * unit, color, ring)
        canvas.line((at(16, 38), at(6, 20)), 7.0 * unit, color, ring)
        canvas.box(left, base - 18 * unit, left + 11 * unit, base - 2 * unit, 4.0 * unit, color, ring)
    canvas.box(left + 14 * unit, base - 27 * unit, left + 84 * unit, base, 13.0 * unit, color)
    canvas.box(left + 16 * unit, base - 46 * unit, left + 80 * unit, base - 33 * unit, 3.0 * unit, color)
    canvas.poly(cab, color, 0.0, 4.0 * unit)
    canvas.line((at(93, 46), at(89, 22), at(96, 3)), 8.0 * unit, color)
    canvas.line((at(80, 36), at(89, 28)), 7.0 * unit, color)
    canvas.line((at(16, 38), at(6, 20)), 7.0 * unit, color)
    canvas.box(left, base - 18 * unit, left + 11 * unit, base - 2 * unit, 4.0 * unit, color)
    canvas.poly((at(47, 48), at(47, 66), at(63, 66), at(69, 48)), None)
    for x in (27, 41, 57, 71):
        canvas.disc(left + x * unit, base - 13.5 * unit, 5.6 * unit, None)
    canvas.box(left + 43 * unit, base - 88 * unit, left + 55 * unit, base - 80 * unit, 3.0 * unit, GOLD)


def icon_town_groomer_garage(canvas):
    """Draws a snow groomer under the wide gold roof of its shed."""
    canvas.line(((8, 46), (64, 12), (120, 46)), 11.0, GOLD)
    canvas.line(((12, 50), (12, 120)), 9.0, GOLD)
    canvas.line(((116, 50), (116, 120)), 9.0, GOLD)
    snow_groomer(canvas, 25, 120, 80.0, WHITE)


def icon_groomer_buy(canvas):
    """Draws a snow groomer with a gold plus sign: one more machine."""
    snow_groomer(canvas, 2, 89, 94.0, WHITE)
    for halo in (6.0, 0.0):
        canvas.line(((74, 98), (118, 98)), 14.0, GOLD, halo)
        canvas.line(((96, 76), (96, 120)), 14.0, GOLD, halo)


def icon_groomer_sell(canvas):
    """Draws a snow groomer with a gold minus sign: one machine less."""
    snow_groomer(canvas, 2, 89, 94.0, WHITE)
    canvas.line(((74, 98), (118, 98)), 14.0, GOLD, 6.0)


def icon_town_bus_station(canvas):
    """Draws a coach seen from the side, with its gold band."""
    canvas.box(6, 26, 122, 100, 10.0, WHITE)
    for index in range(4):
        canvas.box(16 + index * 26, 36, 36 + index * 26, 58, 3.0, None)
    canvas.box(6, 68, 122, 80, 0.0, GOLD)
    for x in (32, 96):
        canvas.disc(x, 100, 17.0, None)
        canvas.disc(x, 100, 12.0, WHITE)


def icon_town_ice_rink(canvas):
    """Draws an ice skate on its gold blade."""
    canvas.poly(((30, 10), (64, 10), (64, 50), (104, 62), (114, 84), (30, 84)), WHITE, 0.0, 5.0)
    canvas.line(((66, 26), (52, 26)), 6.0, None)
    canvas.line(((66, 42), (52, 42)), 6.0, None)
    canvas.line(((42, 90), (42, 106)), 9.0, GOLD)
    canvas.line(((96, 90), (96, 106)), 9.0, GOLD)
    canvas.line(((14, 104), (22, 112), (120, 112)), 10.0, GOLD)


def icon_town_pool(canvas):
    """Draws a swimmer in gold over two waves."""
    canvas.disc(88, 40, 15.0, GOLD)
    canvas.line(((18, 62), (48, 34), (70, 56)), 13.0, GOLD)
    for y in (82, 108):
        points = []
        for index in range(57):
            x = 8.0 + index * 2.0
            points.append((x, y + 7.0 * math.sin((x - 8.0) / 112.0 * math.tau * 2.5)))
        canvas.line(points, 10.0, WHITE if y == 82 else SNOW)


def icon_tool_access(canvas):
    """Draws a car which arrives at the foot of the mountain, on a gold road: the road, the car parks and the shuttles."""
    canvas.poly(((8, 74), (46, 14), (66, 44), (82, 26), (120, 74)), SNOW, 0.0, 4.0)
    small_car(canvas, 14, 108, 100.0, WHITE, 6.0)
    canvas.line(((8, 117), (120, 117)), 9.0, GOLD)


def shuttle(canvas):
    """Draws a small bus seen from the side, with its gold band."""
    canvas.box(4, 24, 92, 84, 9.0, WHITE)
    for index in range(3):
        canvas.box(12 + index * 25, 34, 32 + index * 25, 52, 3.0, None)
    canvas.box(4, 60, 92, 69, 0.0, GOLD)
    for x in (24, 70):
        canvas.disc(x, 86, 15.0, None)
        canvas.disc(x, 86, 10.0, WHITE)


def icon_access_shuttles_less(canvas):
    """Draws a shuttle with a gold arrow which goes down: one less."""
    shuttle(canvas)
    gold_arrow(canvas, False)


def icon_access_shuttles_more(canvas):
    """Draws a shuttle with a gold arrow which goes up: one more."""
    shuttle(canvas)
    gold_arrow(canvas, True)


def park_sign(canvas, x, y):
    """Draws the sign of a car park, the letter cut in a white square of which the middle is given."""
    canvas.box(x - 27, y - 27, x + 27, y + 27, 8.0, WHITE, 6.0)
    canvas.line(((x - 9, y - 15), (x - 9, y + 17)), 9.0, None)
    canvas.arc(x, y - 6, 9.0, -90.0, 90.0, 9.0, None)
    canvas.line(((x - 9, y - 15), (x, y - 15)), 9.0, None)
    canvas.line(((x - 9, y + 3), (x, y + 3)), 9.0, None)


def valley_park(canvas):
    """Draws the sign of a car park at the foot of a mountain."""
    canvas.poly(((14, 70), (58, 14), (102, 70)), SNOW, 0.0, 5.0)
    park_sign(canvas, 36, 90)


def heights_park(canvas):
    """Draws the sign of a car park at the top of a mountain."""
    canvas.poly(((8, 116), (46, 50), (84, 116)), SNOW, 0.0, 5.0)
    park_sign(canvas, 46, 34)


def icon_access_valley_less(canvas):
    """Draws the car park of the valley with a gold arrow which goes down: fewer places."""
    valley_park(canvas)
    gold_arrow(canvas, False)


def icon_access_valley_more(canvas):
    """Draws the car park of the valley with a gold arrow which goes up: more places."""
    valley_park(canvas)
    gold_arrow(canvas, True)


def icon_access_heights_less(canvas):
    """Draws the car park on the heights with a gold arrow which goes down: fewer places."""
    heights_park(canvas)
    gold_arrow(canvas, False)


def icon_access_heights_more(canvas):
    """Draws the car park on the heights with a gold arrow which goes up: more places."""
    heights_park(canvas)
    gold_arrow(canvas, True)


def icon_tool_stamps(canvas):
    """Draws a rubber hand stamp, knob, neck and base, lifted over the gold mark it left."""
    canvas.disc(64, 25, 20.0, WHITE)
    canvas.poly(((55, 40), (73, 40), (76, 58), (88, 70), (40, 70), (52, 58)), WHITE, 0.0, 3.0)
    canvas.box(16, 66, 112, 92, 7.0, WHITE)
    canvas.box(28, 105, 100, 119, 7.0, GOLD)


def icon_tool_school(canvas):
    """Draws an enamel badge, a gold disc in a white ring, pinned in front of two crossed skis: the school."""
    for side in (-1.0, 1.0):
        canvas.line(((64 - side * 38, 122), (64 + side * 24, 30), (64 + side * 40, 8)), 13.0, WHITE,
                    5.0 if side > 0.0 else 0.0)
    canvas.disc(64, 80, 30.0, WHITE, 6.0)
    canvas.disc(64, 80, 21.0, None)
    canvas.disc(64, 80, 15.0, GOLD)


# --- The snowpark ---------------------------------------------------------------------------------------------------

def kicker(canvas, left, right, base, top, color=WHITE, halo=0.0):
    """Draws the kicker of a jump seen from the side: a curve which rises to its lip, cut straight after it."""
    points = [(left + (right - left) * step / 12.0, base - (base - top) * (step / 12.0) ** 1.7) for step in range(13)]
    canvas.poly(points + [(right, base)], color, halo, 3.0)


def icon_tool_snowpark(canvas):
    """Draws a rider crouched on a gold snowboard in the air, over the kicker of a jump."""
    kicker(canvas, 8, 76, 118, 66)
    canvas.line(((58, 50), (114, 34)), 11.0, GOLD)
    canvas.line(((78, 40), (84, 22), (100, 30)), 12.0, WHITE, 4.0)
    canvas.disc(84, 9, 9.0, WHITE)
    for x, y, radius in ((92, 76, 5.0), (106, 90, 4.0), (94, 100, 3.5)):
        canvas.disc(x, y, radius, SNOW)


def icon_tool_park_move(canvas):
    """Draws the kicker of a jump and a gold arrow with four heads: the park is moved."""
    kicker(canvas, 6, 62, 120, 72)
    x, y, arm = 84, 42, 22
    canvas.line(((x - arm, y), (x + arm, y)), 9.0, GOLD)
    canvas.line(((x, y - arm), (x, y + arm)), 9.0, GOLD)
    for angle in (0.0, 90.0, 180.0, 270.0):
        tip = polar(x, y, arm, angle)
        arrow_head(canvas, tip[0], tip[1], angle, 14.0, 12.0, GOLD)


def snow_line(canvas):
    """Draws the snow under a feature of the park."""
    canvas.line(((8, 116), (120, 116)), 8.0, SNOW)


def icon_feature_box(canvas):
    """Draws a wide box on two short legs."""
    snow_line(canvas)
    for x in (30, 98):
        canvas.line(((x, 74), (x, 100)), 12.0, WHITE)
    canvas.box(6, 36, 122, 74, 6.0, WHITE)
    canvas.line(((18, 55), (110, 55)), 7.0, None)


def icon_feature_rainbow(canvas):
    """Draws an arched box, a wide bow which stands on the snow."""
    snow_line(canvas)
    canvas.arc(64, 106, 46, 180.0, 360.0, 20.0, WHITE)
    canvas.clip(0, 0, SIZE, 110)
    snow_line(canvas)


def icon_feature_rail(canvas):
    """Draws a thin straight rail on two posts."""
    snow_line(canvas)
    for x in (30, 98):
        canvas.line(((x, 58), (x, 104)), 8.0, WHITE)
    canvas.line(((10, 52), (118, 52)), 12.0, WHITE)
    canvas.disc(10, 52, 4.0, None)
    canvas.disc(118, 52, 4.0, None)


def icon_feature_kink(canvas):
    """Draws a rail which goes down, flat, then down again, on three posts."""
    snow_line(canvas)
    for x, y in ((22, 34), (64, 58), (106, 82)):
        canvas.line(((x, y), (x, 104)), 8.0, WHITE)
    canvas.line(((8, 22), (40, 54), (84, 54), (118, 88)), 12.0, WHITE)
    canvas.disc(62, 54, 5.0, GOLD)


def jump(canvas, top, dots):
    """Draws a jump seen from the side, kicker, table and landing, and gold dots in the air for its size."""
    points = [(6 + 34 * step / 10.0, 120 - (120 - top) * (step / 10.0) ** 1.7) for step in range(11)]
    canvas.poly(points + [(40, top + (120 - top) * 0.22), (74, top + (120 - top) * 0.22), (122, 120)], WHITE, 0.0, 3.0)
    for index in range(dots):
        angle = math.radians(-125.0 + 35.0 * (index + (3 - dots) / 2.0))
        canvas.disc(74 + 44 * math.cos(angle), top + 30 + 44 * math.sin(angle), 8.5, GOLD)


def icon_feature_jump_small(canvas):
    """Draws a low jump and one gold dot."""
    jump(canvas, 84, 1)


def icon_feature_jump_medium(canvas):
    """Draws a jump of middle height and two gold dots."""
    jump(canvas, 68, 2)


def icon_feature_jump_big(canvas):
    """Draws a high jump and three gold dots."""
    jump(canvas, 52, 3)


def icon_feature_halfpipe(canvas):
    """Draws the cross section of a halfpipe, two walls which curve up from its floor, and a gold rider over a lip."""
    canvas.box(4, 44, 124, 122, 6.0, WHITE)
    canvas.oval(22, -34, 106, 104, None)
    canvas.box(22, 30, 106, 50, 0.0, None)
    canvas.disc(98, 20, 11.0, GOLD)
    canvas.line(((76, 38), (118, 30)), 7.0, GOLD)


# Each icon: name of its file, function which draws it, plate of its button, what it shows.
ICONS = (
    ("tool-lift", icon_tool_lift, NAVY, "a chair hanging from its cable"),
    ("tool-run", icon_tool_run, NAVY, "a winding run and a piste marker"),
    ("tool-nordic", icon_tool_nordic, NAVY, "a cross-country skier in full stride on long gold skis, with two poles"),
    ("tool-cannons", icon_tool_cannons, NAVY, "a snow cannon blowing snow"),
    ("tool-visitors", icon_tool_visitors, NAVY, "two visitors"),
    ("tool-budget", icon_tool_budget, NAVY, "the gold snowflake of the currency"),
    ("tool-remove", icon_tool_remove, NAVY, "a bin"),
    ("tool-undo", icon_tool_undo, NAVY, "an arrow curving back"),
    ("tool-new", icon_tool_new, NAVY, "a mountain and a plus sign, a new game"),
    ("tool-exit", icon_tool_exit, WARNING, "a door and an arrow out"),
    ("setup-start", icon_setup_start, NAVY, "a flag on a summit, the game starts"),
    ("setup-random", icon_setup_random, NAVY, "a die, a random mountain"),
    ("setup-reset", icon_setup_reset, NAVY, "a turning arrow around a dot, back to the usual settings"),
    ("setup-cancel", icon_setup_cancel, NAVY, "a cross, close without starting"),
    ("setup-relaxed", icon_setup_relaxed, NAVY, "a smiling sun rising behind a soft hill, the relaxed settings"),
    ("setup-balanced", icon_setup_balanced, NAVY, "a balance with two level pans, the balanced settings"),
    ("setup-realistic", icon_setup_realistic, NAVY, "a jagged peak under a storm cloud, the realistic settings"),
    ("setup-more", icon_setup_more, NAVY, "three sliders, all the settings"),
    ("setup-fewer", icon_setup_fewer, NAVY, "one slider between folding chevrons, fewer settings"),
    ("level-suggested", icon_level_suggested, NAVY, "a light bulb, the advised choice"),
    ("grade-green", icon_grade_green, NAVY, "the sign of a green run, a green disc edged with white"),
    ("grade-blue", icon_grade_blue, NAVY, "the sign of a blue run, a blue square edged with white"),
    ("grade-red", icon_grade_red, NAVY, "the sign of a red run, a red triangle pointing up edged with white"),
    ("grade-black", icon_grade_black, NAVY, "the sign of a black run, a black diamond edged with white"),
    ("grade-route", icon_grade_route, ROUTE, "the sign of a ski route, a yellow pole with dark bands edged with white"),
    ("type-rope-tow", icon_type_rope_tow, NAVY, "a skier holding a rope tow"),
    ("type-carpet", icon_type_carpet, NAVY, "a beginner on the belt of a moving carpet, under its arch"),
    ("type-platter", icon_type_platter, NAVY, "the pole and disc of a platter lift"),
    ("type-t-bar", icon_type_t_bar, NAVY, "the pole and bar of a T-bar"),
    ("type-chair-2", icon_type_chair_2, NAVY, "a chair of two seats"),
    ("type-chair-3", icon_type_chair_3, NAVY, "a chair of three seats"),
    ("type-chair-4", icon_type_chair_4, NAVY, "a chair of four seats"),
    ("type-express-4", icon_type_express_4, NAVY, "a detachable chair of four seats under its bubble"),
    ("type-express-6", icon_type_express_6, NAVY, "a detachable chair of six seats under its bubble"),
    ("type-egg", icon_type_egg, NAVY, "the round cabin of an egg lift"),
    ("type-gondola", icon_type_gondola, NAVY, "the square cabin of a gondola"),
    ("type-cable-car", icon_type_cable_car, NAVY, "the large cabin of a cable car on two cables"),
    ("type-blast", icon_type_blast, NAVY, "the cable of an avalanche blasting line on a slim pylon, a round charge hanging"),
    ("blast-fire", icon_blast_fire, NAVY, "the burst of a charge over a snowy slope, blast now"),
    ("cannon-air-water-gun", icon_cannon_air_water_gun, NAVY, "an air and water gun on its tripod"),
    ("cannon-lance", icon_cannon_lance, NAVY, "a snow lance"),
    ("cannon-fan-gun", icon_cannon_fan_gun, NAVY, "a fan gun on its trailer"),
    ("cannon-fan-tower", icon_cannon_fan_tower, NAVY, "a fan gun on a tower"),
    ("cannon-snow-factory", icon_cannon_snow_factory, NAVY, "a snow factory and its heap of snow"),
    ("cannon-automatic", icon_cannon_automatic, NAVY, "turning arrows around an A, the automatic mode"),
    ("cannon-full", icon_cannon_full, NAVY, "a gauge at its maximum, the full power"),
    ("cannon-stopped", icon_cannon_stopped, NAVY, "the power sign, the cannons stopped"),
    ("tool-rules", icon_tool_rules, NAVY, "a list of ticked lines, the automatic rules"),
    ("rule-on", icon_rule_on, NAVY, "a ticked box, the rule applied"),
    ("rule-off", icon_rule_off, NAVY, "an empty box, the rule not applied"),
    ("order-open", icon_order_open, NAVY, "a raised barrier, ordered open"),
    ("order-closed", icon_order_closed, NAVY, "the no-entry sign, ordered closed"),
    ("event-act", icon_event_act, NAVY, "a thumb up, the offer of a random event taken"),
    ("event-let", icon_event_let, NAVY, "an open hand waving off, a random event let be"),
    ("price-lower", icon_price_lower, NAVY, "a price tag and an arrow down"),
    ("price-higher", icon_price_higher, NAVY, "a price tag and an arrow up"),
    ("staff-lower", icon_staff_lower, NAVY, "a worker in a bobble hat and an arrow down, the pay offered"),
    ("staff-higher", icon_staff_higher, NAVY, "a worker in a bobble hat and an arrow up, the pay offered"),
    ("tool-staff", icon_tool_staff, NAVY, "a worker of the resort in a helmet and a jacket with a gold band, the staff"),
    ("staff-before", icon_staff_before, NAVY, "a chevron to the left, the people before in a list"),
    ("staff-next", icon_staff_next, NAVY, "a chevron to the right, the next people of a list"),
    ("tool-access", icon_tool_access, NAVY, "a car on a gold road at the foot of the mountain, the road and the car parks"),
    ("access-shuttles-less", icon_access_shuttles_less, NAVY, "a shuttle and an arrow down, one less"),
    ("access-shuttles-more", icon_access_shuttles_more, NAVY, "a shuttle and an arrow up, one more"),
    ("access-valley-less", icon_access_valley_less, NAVY, "a parking sign at the foot of a mountain and an arrow down"),
    ("access-valley-more", icon_access_valley_more, NAVY, "a parking sign at the foot of a mountain and an arrow up"),
    ("access-heights-less", icon_access_heights_less, NAVY, "a parking sign on a mountain and an arrow down"),
    ("access-heights-more", icon_access_heights_more, NAVY, "a parking sign on a mountain and an arrow up"),
    ("loan-borrow", icon_loan_borrow, NAVY, "a bank and an arrow leaving it, money borrowed"),
    ("loan-repay", icon_loan_repay, NAVY, "an arrow entering a bank, money paid back"),
    ("sale-buy", icon_sale_buy, NAVY, "a mountain and a key, a neighboring resort bought"),
    ("sale-merge", icon_sale_merge, NAVY, "a white mountain and a gold one overlapping, two resorts united"),
    ("sale-open", icon_sale_open, NAVY, "a bare mountain and a flag planted on it, a ski area opened"),
    ("link-build", icon_link_build, NAVY, "two summits, a cable and a cabin between them, a link built"),
    ("tool-town", icon_tool_town, NAVY, "the houses and the church of the town"),
    ("tool-road", icon_tool_road, NAVY, "a road with its middle line"),
    ("tool-mountain", icon_tool_mountain, NAVY, "the mountain and an arrow back to it"),
    ("town-chalets", icon_town_chalets, NAVY, "a chalet"),
    ("town-residence", icon_town_residence, NAVY, "a large block of flats"),
    ("town-hotel", icon_town_hotel, NAVY, "a bed under a star, the hotel"),
    ("town-restaurant", icon_town_restaurant, NAVY, "a fork, a plate and a knife"),
    ("town-bar", icon_town_bar, NAVY, "a mug of beer"),
    ("town-food-shop", icon_town_food_shop, NAVY, "a shopping trolley"),
    ("town-ski-rental", icon_town_ski_rental, NAVY, "a ski crossed with a snowboard and a tag"),
    ("town-ski-school", icon_town_ski_school, NAVY, "a track between two flags, a lesson"),
    ("town-car-park", icon_town_car_park, NAVY, "a car in its bay"),
    ("town-garage", icon_town_garage, NAVY, "two cars on two decks"),
    ("town-groomer-garage", icon_town_groomer_garage, NAVY, "a snow groomer under the gold roof of its shed"),
    ("groomer-buy", icon_groomer_buy, NAVY, "a snow groomer and a plus sign, one more machine"),
    ("groomer-sell", icon_groomer_sell, NAVY, "a snow groomer and a minus sign, one machine less"),
    ("town-bus-station", icon_town_bus_station, NAVY, "a coach"),
    ("town-ice-rink", icon_town_ice_rink, NAVY, "an ice skate"),
    ("town-pool", icon_town_pool, NAVY, "a swimmer over waves"),
    ("tool-sound", icon_tool_sound, NAVY, "a loudspeaker and its waves, the sound settings"),
    ("sound-music-lower", icon_sound_music_lower, NAVY, "a music note and an arrow down"),
    ("sound-music-higher", icon_sound_music_higher, NAVY, "a music note and an arrow up"),
    ("sound-sounds-lower", icon_sound_sounds_lower, NAVY, "a cowbell and an arrow down"),
    ("sound-sounds-higher", icon_sound_sounds_higher, NAVY, "a cowbell and an arrow up"),
    ("tool-stamps", icon_tool_stamps, NAVY, "a rubber hand stamp over its gold mark, the booklet of stamps"),
    ("tool-school", icon_tool_school, NAVY, "an enamel badge in front of two crossed skis, the ski and snowboard school"),
    ("tool-snowpark", icon_tool_snowpark, NAVY, "a rider on a gold snowboard in the air over a jump, the snowpark"),
    ("tool-park-move", icon_tool_park_move, NAVY, "a jump and a gold arrow with four heads, the snowpark is moved"),
    ("feature-box", icon_feature_box, NAVY, "a wide box on two legs, a feature of the snowpark"),
    ("feature-rainbow", icon_feature_rainbow, NAVY, "an arched box, a feature of the snowpark"),
    ("feature-rail", icon_feature_rail, NAVY, "a thin straight rail on two posts, a feature of the snowpark"),
    ("feature-kink", icon_feature_kink, NAVY, "a rail with a kink on three posts, a feature of the snowpark"),
    ("feature-jump-small", icon_feature_jump_small, NAVY, "a low jump and one gold dot, the small jump"),
    ("feature-jump-medium", icon_feature_jump_medium, NAVY, "a jump and two gold dots, the medium jump"),
    ("feature-jump-big", icon_feature_jump_big, NAVY, "a high jump and three gold dots, the big jump"),
    ("feature-halfpipe", icon_feature_halfpipe, NAVY, "the cross section of a halfpipe and a gold rider over its lip"),
)


def provenance():
    """Writes the provenance record of the folder."""
    files = {}
    for name, _, _, comment in ICONS:
        files[name + ".png"] = {
            "author": "Byron 3D Games Studio",
            "source": "generated",
            "license": "GPL-3.0-or-later",
            "tools": ["Claude", "Pillow 13.0.0", "NumPy 2.5.3"],
            "comment": "Icon of a button, " + comment + ", drawn by " + SCRIPT,
        }
    record = {"format": "game.provenance", "version": 1, "files": files}
    with open(os.path.join(FOLDER, "provenance.json"), "w", encoding="utf-8", newline="\n") as output:
        json.dump(record, output, indent=2, ensure_ascii=False)
        output.write("\n")


def reduced(image, size):
    """Reduces an icon as the game does, the colours averaged with their alpha."""
    return image.convert("RGBa").resize((size, size), Image.Resampling.BOX).convert("RGBA")


def sheet(path, entries):
    """Writes a contact sheet: each icon on its plate at 128, 30 and 24 pixels, the small ones also enlarged."""
    zoom = 4
    cell_w = 8 + SIZE + 8 + 30 * zoom + 8 + 24 * zoom + 8 + 30 + 8 + 24 + 8
    cell_h = SIZE + 12
    columns = 4
    rows = (len(entries) + columns - 1) // columns
    board = Image.new("RGB", (cell_w * columns, cell_h * rows), (236, 240, 246))
    for index, (image, plate) in enumerate(entries):
        left = (index % columns) * cell_w + 8
        top = (index // columns) * cell_h + 6
        for size, factor in ((SIZE, 1), (30, zoom), (24, zoom), (30, 1), (24, 1)):
            small = image if size == SIZE else reduced(image, size)
            tile = Image.new("RGBA", (size, size), plate + (255,))
            tile.alpha_composite(small)
            tile = tile.resize((size * factor, size * factor), Image.Resampling.NEAREST)
            board.paste(tile, (left, top))
            left += size * factor + 8
    board.save(path, "PNG")


def main():
    """Writes every icon and the provenance record."""
    arguments = sys.argv[1:]
    only = None
    board = None
    while arguments:
        option = arguments.pop(0)
        if option == "--only" and arguments:
            only = arguments.pop(0).split(",")
        elif option == "--sheet" and arguments:
            board = arguments.pop(0)
        else:
            print(__doc__)
            return 2
    os.makedirs(FOLDER, exist_ok=True)
    entries = []
    for name, function, plate, _ in ICONS:
        if only is None or name in only:
            canvas = Canvas()
            function(canvas)
            image = canvas.picture()
            image.save(os.path.join(FOLDER, name + ".png"), "PNG", optimize=True)
            entries.append((image, plate))
    if only is None:
        provenance()
    if board:
        sheet(board, entries)
    return 0


if __name__ == "__main__":
    sys.exit(main())
