#!/usr/bin/env python3
"""Generates the pictures of the snowpark seen in isometric view: its features, its decor, its ground and its riders.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-park-pictures.py [--only name[,name]] [--sheet contact-sheet.png]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/park/ the pictures and the provenance.json of the
folder. --only takes the names of the lists below, "ground" for the two sheets of the ground and "riders" for the
sheet of the riders and their shadow. --sheet also writes a contact sheet of the pictures over the colours of the
snow and of the grass, outside the resources.

The view is the one of the town, sheared by the slope: the manner, the light and the colours are those of
scripts/generate-town-pictures.py, loaded as a library. A cell of the ground is a square of 5 metres of slope, 128
pixels wide. The slope goes down along x. A point x metres down the slope, y metres across it away from the viewer
and z metres above the snow is drawn at

    px = (x + y) * 12.8
    py = (x - y) * 6.4 + x * 3.2 - z * 15.68

so a cell is a parallelogram in a box of 128 by 80 pixels: its left corner at (0, 32), its nearest corner at (64, 80),
its right corner at (128, 48) and its farthest corner at (64, 0). The light comes from the upper left, and a short
soft shadow falls to the right on the snow.

A feature or a piece of decor covers C columns along x and R rows along y, its footprint. Its picture is
(C + R) * 64 pixels wide: the left corner of the footprint is at the left edge, its right corner at the right edge,
and its nearest corner (x = C * 5, y = 0) at the bottom edge, C * 64 pixels from the left. The height is what the
piece needs, a multiple of 16. Nothing leaves the columns of the footprint. The ground shows through where the snow
is untouched, and the edges of the shaped snow fade into it.

The features, whose profiles the game follows with its riders (z above the slope, in metres):

    box 2x1          a snow ramp from x 1 to 2.2 rising to 0.5, then a wide box from x 2.2 to 8.2 at z 0.5, 0.7 metre
                     wide around y 2.5;
    rainbow 2x1      a ramp from x 1 to 2 rising to 0.4, then an arched box from x 2 to 8.5,
                     z = 0.4 + 1.1 * sin(pi * (x - 2) / 6.5);
    rail 3x1         a ramp from x 1 to 2.5 rising to 0.7, then a round rail on posts from x 2.5 to 12.5 at z 0.7;
    kink 3x1         the same ramp, then a rail at z 0.7 to x 5.5, rising to 1.3 at x 8.5 and back to 0.7 at x 12.5;
    jump-small 4x2   a kicker from x 2 to 6, z = 1.2 * ((x - 2) / 4) ** 1.6, a table at z 0.8 to x 10 and a landing
                     down to 0 at x 17, around y 5: the kicker 5 metres wide, the table and the landing 7;
    jump-medium 6x2  a kicker from x 3 to 9 with a lip at 2.2, a table at 1.6 to x 17 and a landing to x 27: the
                     kicker 5 metres wide, the table and the landing 8;
    jump-big 9x3     a kicker from x 4 to 13 with a lip at 3.4, a table at 2.6 to x 26 and a landing to x 42, around
                     y 7.5: the kicker 6 metres wide, the table and the landing 11;
    halfpipe 14x4    a floor from y 5 to 15, two walls as quarter ellipses up to z 4 at y 2.5 and y 17.5, vertical
                     at the lip, decks 0.5 metre wide and outer banks down to z 0 at y 0.3 and y 19.7. The walls
                     rise from x 0 to 4 as 4 * s * s * (3 - 2 * s) with s = x / 4, and are cut at x 69.7.
                     It has two pictures of the same size: halfpipe.png holds everything but the near deck and its
                     outer bank, which are alone in halfpipe-front.png: the game draws it over the riders it hides.

The side of a ramp, of a kicker, of a table or of a landing falls to the snow outside the width given. The lips and
the knuckles carry the lines of blue dye of a real park, and small flags on bamboo sticks mark them. The colours
tell the difficulty: green for the box, blue for the rainbow and the rail, red for the kink, and orange, blue and
red for the three jumps.

The decor: arch 1x4 (an inflatable start arch across the slope), hut 2x2 (the timber cabin of the shapers, its
speakers and its deck chairs), groomer 2x1 (a snow groomer parked, its blade down the slope), fir-1 to fir-4 1x1
(firs of 6 to 11 metres), fence 1x1 (a low orange safety net along x at y 2.5, which joins the one of the next
cell), flag 1x1 (a tall feather banner).

Each name gives two files of the same size: NAME.png in the snow, and NAME-bare.png for the green season, where the
same mounds are grassy earth and the rails and boxes stand without snow (halfpipe-bare.png and
halfpipe-front-bare.png for the pipe).

ground.png and ground-bare.png are two sheets of cells of 128 by 80 pixels, eight in a row. Each cell is painted
over its whole rectangle, not only its parallelogram: the game cuts the exact shape, and what crosses an edge is the
same in any two cells of the same kind, so they join without a seam in any order.

    0-3    groomed snow of the park, with the corduroy of the groomer along x; mown grass in ground-bare.png;
    4-7    natural snow with a soft relief, a few tufts and tracks; alpine meadow in ground-bare.png.

riders.png is a sheet of cells of 64 by 64 pixels, 20 columns and 8 rows, at the same scale: a rider of 1.75 metre
is about 28 pixels tall. The point of the snow under the rider is at (32, 50) of the cell. Rows 0-3 are on twin tip
skis and rows 4-7 on a snowboard, each in its own bright outfit, with a helmet and goggles. No cell holds a shadow.
The columns, the rider moving down the slope (toward +x) unless told:

    0      riding low;
    1, 2   carving to the left of the rider (toward +y), to the right;
    3      crouched on the take-off;
    4-11   in the air, tucked, a hand grabbing the ski or the board, the body turned by (column - 4) * 45 degrees,
           counted from +x toward +y;
    12, 13 sliding sideways on a rail, the arms out, two poses of balance;
    14     landing, the knees bent deep;
    15     going up the far wall of a pipe (toward +y), the body tilted by 45 degrees and the base on the wall;
    16     going up the near wall (toward -y);
    17     fallen, sitting in the snow;
    18     standing, waiting;
    19     the arms raised in joy.

shadow.png is the soft oval shadow of a rider, 64 by 32 pixels, centred, a translucent blue grey.

The pieces are flat illustrated shading, no texture of a photograph, no outline, no letter and no brand. Each
picture is truecolor with straight alpha, drawn four times larger than its size and reduced, the colours weighted by
their alpha, which smooths every edge.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: every choice which looks random comes from a hash of its name, and nothing reads a clock.
"""
import importlib.util
import json
import math
import os
import sys

import numpy
from PIL import Image, ImageChops, ImageDraw, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "park")
SCRIPT = "scripts/generate-park-pictures.py"
LIBRARY = "generate-town-pictures.py"


def library():
    """Loads the script of the town pictures as a library."""
    spec = importlib.util.spec_from_file_location("town_pictures", os.path.join(HERE, LIBRARY))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


T = library()

# The cell of the ground in pixels, and its side in metres.
CELL_W = 128
CELL_H = 80
METRES = 5.0
# Pixels for a metre along x or y, across and down the picture, more down for a metre of slope, and for a metre up.
PX = 12.8
PY = 6.4
SLOPE = 3.2
PZ = 15.68
SCALE = T.SCALE
# The parts of the town drawn here take the scale of the park: this copy of the library is the one of this script.
T.PX, T.PY, T.PZ, T.METRES = PX, PY, PZ, METRES
# The direction toward the viewer, in metres: what lies further along it hides the rest.
VIEW = (1.0, -1.0, (2.0 * PY + SLOPE) / PZ)

shade, mix, light, smooth, chance, between, pick = T.shade, T.mix, T.light, T.smooth, T.chance, T.between, T.pick

# The snow: groomed and flat, in full light, on a slope turned away from the light, in the shade.
SNOW_FLAT = numpy.array((241.0, 247.0, 255.0))
SNOW_LIT = numpy.array((255.0, 255.0, 255.0))
SNOW_AWAY = numpy.array((198.0, 219.0, 245.0))
SNOW_DEEP = numpy.array((146.0, 178.0, 224.0))
CORDUROY = numpy.array((27.0, 19.0, 8.0))
SHADOW_SNOW = numpy.array((58.0, 92.0, 150.0))
SHADOW_BARE = numpy.array((26.0, 38.0, 52.0))
# The green season: mown grass, and the earth of the steep sides.
GRASS = numpy.array((124.0, 156.0, 84.0))
EARTH = numpy.array((160.0, 124.0, 88.0))
# The direction of the light on the shaped snow.
SUN = (-0.55, -0.15, 0.82)
# The colours of a park.
DYE = (44, 118, 216)
BAMBOO = (206, 170, 92)
EASY = (58, 170, 92)
MEDIUM = (40, 112, 204)
HARD = (216, 48, 50)
ORANGE = (244, 132, 36)
STEEL = (188, 198, 212)
STEEL_DARK = (84, 92, 108)
SHEET = (236, 240, 240)
NET = (246, 120, 30)


# --- The scene ------------------------------------------------------------------------------------------------------

class Park(T.Scene):
    """A footprint of the park and what stands on it, in metres: x down the slope, y across it, z above the snow."""

    def __init__(self, cols, rows, mode, headroom=224):
        """Creates the empty scene of a footprint, in the mode "snow" or "bare", with room above it in pixels."""
        self.cols = cols
        self.rows = rows
        self.snow = mode == "snow"
        self.night = False
        self.width = (cols + rows) * CELL_W // 2
        self.height = cols * 48 + rows * 32 + headroom
        size = (self.width * SCALE, self.height * SCALE)
        self.layers = {"ground": Image.new("RGBA", size, (0, 0, 0, 0)), "main": Image.new("RGBA", size, (0, 0, 0, 0))}
        self.draws = {name: ImageDraw.Draw(image) for name, image in self.layers.items()}
        self.shadow = Image.new("L", size, 0)
        self.shadow_draw = ImageDraw.Draw(self.shadow)
        self.glows = []
        self.spots = []
        self.target = "main"
        self.base = 0.0
        self.origin = self.height - cols * 48.0

    def at(self, x, y, z=0.0):
        """The place of a point on the larger drawing."""
        return ((x + y) * PX * SCALE, (self.origin + (x - y) * PY + x * SLOPE - (z + self.base) * PZ) * SCALE)

    def finish(self):
        """The picture before it is cut, as straight RGBA floats."""
        clip = self.diamond()
        ground = self.layers["ground"]
        ground.putalpha(ImageChops.multiply(ground.getchannel("A"), clip))
        dark = ImageChops.multiply(self.shadow.filter(ImageFilter.GaussianBlur(1.6 * SCALE)), clip)
        tone = SHADOW_SNOW if self.snow else SHADOW_BARE
        under = Image.new("RGBA", ground.size, tuple(int(c) for c in tone) + (0,))
        under.putalpha(dark.point([int(round(value * 0.30)) for value in range(256)]))
        ground.alpha_composite(under)
        ground.alpha_composite(self.layers["main"])
        return reduce_image(ground)


def reduce_image(image):
    """Reduces a larger drawing to straight RGBA floats, band after band."""
    bands = []
    step = 64 * SCALE
    for top in range(0, image.height, step):
        band = numpy.asarray(image.crop((0, top, image.width, min(image.height, top + step))), dtype=float)
        bands.append(T.reduce(band, SCALE))
    return numpy.concatenate(bands, axis=0)


# --- The shaped snow ------------------------------------------------------------------------------------------------

def grid(end, step, breaks):
    """The places of the lines of a mesh from 0 to an end: a regular step, and the breaks of the profile."""
    values = set(round(i * step, 6) for i in range(int(round(end / step)) + 1))
    values.update(round(min(end, max(0.0, value)), 6) for value in breaks)
    return numpy.array(sorted(values))


def cast_field(height, cols, rows):
    """The shadow which a relief casts on itself and on the snow, to the right: a function of x and y arrays."""
    step = 0.1
    xs = numpy.arange(0.0, cols * METRES + step / 2.0, step)
    ys = numpy.arange(0.0, rows * METRES + step / 2.0, step)
    gx, gy = numpy.meshgrid(xs, ys, indexing="ij")
    z = height(gx, gy)
    dark = numpy.zeros_like(z)
    reach = int(min(float(z.max()) * 0.3, 3.2) / step) + 2
    for k in range(1, reach):
        moved = numpy.zeros_like(z)
        moved[k:, k:] = z[:-k, :-k]
        dark = numpy.maximum(dark, smooth(0.0, 0.3, moved - z - k * step / 0.3))
    soft = Image.fromarray(numpy.rint(dark * 255.0).astype(numpy.uint8), "L").filter(ImageFilter.GaussianBlur(1.2))
    soft = numpy.asarray(soft, dtype=float) / 255.0

    def read(x, y):
        fx = numpy.clip(x / step, 0.0, soft.shape[0] - 1.001)
        fy = numpy.clip(y / step, 0.0, soft.shape[1] - 1.001)
        ix = fx.astype(int)
        iy = fy.astype(int)
        tx = fx - ix
        ty = fy - iy
        return ((soft[ix, iy] * (1.0 - tx) + soft[ix + 1, iy] * tx) * (1.0 - ty)
                + (soft[ix, iy + 1] * (1.0 - tx) + soft[ix + 1, iy + 1] * tx) * ty)
    return read


def blend(first, second, amount):
    """The colours between two arrays of colours, by an array of amounts."""
    return first + (second - first) * amount[..., None]


def snow_tone(turn, x, y, across, pipe):
    """The colours of shaped snow from how much it turns to the light, with the corduroy of the groomer."""
    up = numpy.clip(turn / 0.16, 0.0, 1.0) ** 0.7
    down = numpy.clip(-turn / 0.85, 0.0, 1.0) ** 0.6
    color = blend(numpy.broadcast_to(SNOW_FLAT, turn.shape + (3,)), SNOW_LIT, up)
    color = blend(color, SNOW_AWAY, numpy.clip(down / 0.45, 0.0, 1.0))
    color = blend(color, SNOW_DEEP, numpy.clip((down - 0.45) / 0.55, 0.0, 1.0))
    furrow = smooth(0.35, 0.95, 0.5 + 0.5 * numpy.sin(y * math.tau * 12.0 / METRES))
    weight = 1.0 - smooth(0.35, 0.9, across)
    if pipe:
        wall = smooth(0.2, 0.7, across)
        furrow = furrow * (1.0 - wall) + smooth(0.35, 0.95, 0.5 + 0.5 * numpy.sin(x * math.tau * 12.0 / METRES)) * wall
        weight = numpy.ones_like(across)
    return color - (furrow * weight * (0.7 - 0.4 * up) * (1.0 - 0.4 * down))[..., None] * CORDUROY


def bare_tone(turn, x, y, steep, crest, earth):
    """The colours of a grassy mound: grass on what is nearly flat, earth on its steep sides and worn crests."""
    grain = T.sample(T.noise(41, 1.5), x / METRES * 1.5, y / METRES * 1.5)
    patch = T.sample(T.noise(42, 2.4), x / METRES * 0.5, y / METRES * 0.5)
    bare = numpy.clip(smooth(0.45, 0.95, steep + patch * 0.12) * earth + crest * 0.8, 0.0, 1.0)
    color = blend(numpy.broadcast_to(GRASS, turn.shape + (3,)) + patch[..., None] * numpy.array((5.0, 5.0, 2.0)),
                  EARTH, bare)
    return color * (1.0 + numpy.clip(turn, -0.75, 0.2) * 0.62)[..., None] + grain[..., None] * 1.6


def terrain(scene, height, breaks_x=(), breaks_y=(), keep=None, cull=False, pipe=False, crests=()):
    """Paints a relief given as a function of x and y arrays, as a mesh drawn from the farthest to the nearest.

    keep tells from x and y which parts of the mesh are painted, cull leaves out what is turned away from the
    viewer, pipe grooms the walls up and down, and crests are the x of the lips, worn to the earth without snow.
    """
    xs = grid(scene.cols * METRES, 0.125 if pipe else 0.0625, breaks_x)
    ys = grid(scene.rows * METRES, 0.078125 if pipe else 0.0625, breaks_y)
    gx, gy = numpy.meshgrid(xs, ys, indexing="ij")
    z = numpy.maximum(height(gx, gy), 0.0)
    cx = (gx[:-1, :-1] + gx[1:, 1:]) / 2.0
    cy = (gy[:-1, :-1] + gy[1:, 1:]) / 2.0
    dx = (xs[1:] - xs[:-1])[:, None]
    dy = (ys[1:] - ys[:-1])[None, :]
    slope_x = (z[1:, :-1] + z[1:, 1:] - z[:-1, :-1] - z[:-1, 1:]) / (2.0 * dx)
    slope_y = (z[:-1, 1:] + z[1:, 1:] - z[:-1, :-1] - z[1:, :-1]) / (2.0 * dy)
    length = numpy.sqrt(slope_x * slope_x + slope_y * slope_y + 1.0)
    norm = math.sqrt(sum(c * c for c in SUN))
    turn = ((-slope_x * SUN[0] - slope_y * SUN[1] + SUN[2]) / length - SUN[2]) / norm
    facing = -slope_x * VIEW[0] - slope_y * VIEW[1] + VIEW[2]
    top = numpy.maximum(numpy.maximum(z[:-1, :-1], z[1:, :-1]), numpy.maximum(z[:-1, 1:], z[1:, 1:]))
    dark = cast_field(height, scene.cols, scene.rows)(cx, cy) * 0.30
    if scene.snow:
        color = snow_tone(turn, cx, cy, numpy.abs(slope_y), pipe)
        shadow = SHADOW_SNOW
    else:
        crest = numpy.zeros_like(cx)
        for place in crests:
            crest = numpy.maximum(crest, smooth(0.7, 0.1, numpy.abs(cx - place + 0.3)) * smooth(0.2, 0.6, top))
        color = bare_tone(turn, cx, cy, numpy.sqrt(slope_x * slope_x + slope_y * slope_y), crest,
                          0.3 if pipe else 0.85)
        shadow = SHADOW_BARE
    color = blend(color, shadow, dark)
    cover = smooth(0.0, 0.1, top)
    alpha = cover + (1.0 - cover) * dark
    color = (color * cover[..., None] + shadow * ((1.0 - cover) * dark)[..., None]) / numpy.maximum(alpha, 1e-6)[..., None]
    seen = alpha > 0.004
    if keep is not None:
        seen &= keep(cx, cy)
    if cull:
        seen &= facing > 0.0
    px = ((gx + gy) * PX * SCALE).tolist()
    py = ((scene.origin + (gx - gy) * PY + gx * SLOPE - z * PZ) * SCALE).tolist()
    inks = numpy.concatenate((numpy.clip(numpy.rint(color), 0, 255), numpy.rint(alpha * 255.0)[..., None]),
                             axis=-1).astype(int).tolist()
    seen = seen.tolist()
    layer = Image.new("RGBA", scene.layers["main"].size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    for j in range(len(ys) - 2, -1, -1):
        for i in range(len(xs) - 1):
            if seen[i][j]:
                draw.polygon(((px[i][j], py[i][j]), (px[i + 1][j], py[i + 1][j]), (px[i + 1][j + 1], py[i + 1][j + 1]),
                              (px[i][j + 1], py[i][j + 1])), fill=tuple(inks[i][j]))
    scene.layers[scene.target].alpha_composite(layer)


def level(height, x, y):
    """The height of a relief at a point."""
    return float(height(numpy.array(float(x)), numpy.array(float(y))))


# --- Parts of the park ----------------------------------------------------------------------------------------------

def stick(scene, x, y, z, color=None, tall=1.5):
    """Paints a bamboo stick planted in the snow, and its small flag in the snow season."""
    scene.line([(x, y, z), (x, y, z + tall)], 1.0, BAMBOO)
    if color is not None and scene.snow:
        scene.sprite((x, y, z + tall), ((0.0, 0.0), (7.5, 2.4), (0.0, 4.8)), color)


def sign(scene, x, y, z, color):
    """Paints the round sign of a difficulty on its post, without a letter."""
    scene.line([(x, y, z), (x, y, z + 1.5)], 1.3, STEEL_DARK)
    T.plaque(scene, (x, y, z + 1.75), 3.6, color)


def dye(scene, points, width=2.1):
    """Paints a line of blue dye on the snow."""
    if scene.snow:
        scene.line(points, width, DYE, 0.9)


def tube(scene, points, width, color, shine=None):
    """Paints a round bar through points in metres: its body, and the light along its top."""
    scene.line(points, width, shade(color, 0.74))
    scene.line([(x, y, z + width * 0.2 / PZ) for x, y, z in points], width * 0.56, color)
    if shine is not None:
        scene.line([(x, y, z + width * 0.34 / PZ) for x, y, z in points], width * 0.24, shine)


def mound(x0, x1, top, middle, half, run=0.7):
    """The relief of a snow ramp which rises along x to a cut end, its sides falling outside its width."""
    def height(x, y):
        rise = numpy.where((x >= x0) & (x <= x1), top * numpy.clip((x - x0) / (x1 - x0), 0.0, 1.0), 0.0)
        return numpy.clip(rise - numpy.maximum(numpy.abs(y - middle) - half, 0.0) / run, 0.0, None)
    return height


def ramp(scene, x0, x1, top, half=0.8):
    """Paints the snow ramp before a rail or a box, around y 2.5."""
    height = mound(x0, x1, top, 2.5, half)
    terrain(scene, height, (x0, x1, x1 + 0.02), (2.5 - half, 2.5 + half), crests=(x1,))
    dye(scene, [(x1 - 0.08, 2.5 - half + 0.12, top), (x1 - 0.08, 2.5 + half - 0.12, top)], 1.8)


def scene_box(scene, part):
    """A wide box after its ramp: the easy feature, green."""
    ramp(scene, 1.0, 2.2, 0.5, 0.75)
    x0, x1, y0, y1, top = 2.2, 8.2, 2.15, 2.85, 0.5
    scene.cast(x0, y0, x1, y1, top)
    scene.box(x0, y0, 0.0, x1, y1, top, EASY, top=SHEET)
    scene.poly([(x0, y0, 0.2), (x1, y0, 0.2), (x1, y0, 0.32), (x0, y0, 0.32)], (240, 244, 240))
    scene.poly([(x1, y0, 0.2), (x1, y1, 0.2), (x1, y1, 0.32), (x1, y0, 0.32)], shade((240, 244, 240), T.EAST))
    for y in (y1 - 0.03, y0 + 0.03):
        tube(scene, [(x0, y, top), (x1, y, top)], 1.5, STEEL, (246, 250, 255))
    stick(scene, 1.6, 1.2, 0.0, EASY)


def scene_rainbow(scene, part):
    """An arched box after its ramp: blue."""
    ramp(scene, 1.0, 2.0, 0.4, 0.75)
    y0, y1, thick, count = 2.15, 2.85, 0.32, 28

    def arc(x):
        return 0.4 + 1.1 * math.sin(math.pi * (x - 2.0) / 6.5)
    xs = [2.0 + 6.5 * i / count for i in range(count + 1)]
    scene.cast(2.0, y0, 8.5, y1, 1.1)
    for x in (2.25, 5.25, 8.25):
        scene.box(x - 0.13, 2.3, 0.0, x + 0.13, 2.7, arc(x) - thick + 0.05, STEEL_DARK)
    for a, b in zip(xs, xs[1:]):
        scene.poly([(a, y0, arc(a) - thick), (b, y0, arc(b) - thick), (b, y0, arc(b)), (a, y0, arc(a))], MEDIUM)
        scene.poly([(a, y0, arc(a) - 0.2), (b, y0, arc(b) - 0.2), (b, y0, arc(b) - 0.11), (a, y0, arc(a) - 0.11)],
                   (240, 244, 248))
    scene.poly([(8.5, y0, arc(8.5) - thick), (8.5, y1, arc(8.5) - thick), (8.5, y1, arc(8.5)), (8.5, y0, arc(8.5))],
               shade(MEDIUM, T.EAST))
    for a, b in zip(xs, xs[1:]):
        scene.poly([(a, y0, arc(a)), (b, y0, arc(b)), (b, y1, arc(b)), (a, y1, arc(a))],
                   shade(SHEET, min(1.06, light(arc(a) - arc(b), 0.0, b - a) + 0.02)))
    for y in (y1 - 0.03, y0 + 0.03):
        tube(scene, [(x, y, arc(x)) for x in xs], 1.5, STEEL, (246, 250, 255))
    stick(scene, 1.5, 1.2, 0.0, MEDIUM)


def rail(scene, profile, color, posts):
    """Paints a round steel rail on its posts, around y 2.5, from the points of its profile as (x, z)."""
    def top(x):
        for (ax, az), (bx, bz) in zip(profile, profile[1:]):
            if ax <= x <= bx:
                return az + (bz - az) * (x - ax) / (bx - ax)
        return profile[-1][1]
    for (ax, az), (bx, bz) in zip(profile, profile[1:]):
        scene.cast(ax, 2.44, bx, 2.56, (az + bz) / 2.0)
    for x in posts:
        if not scene.snow:
            scene.line([(x - 0.32, 2.5, 0.03), (x + 0.32, 2.5, 0.03)], 2.0, STEEL_DARK)
        scene.line([(x, 2.5, 0.0), (x, 2.5, top(x) - 0.05)], 2.4, shade(color, 0.6))
        scene.line([(x, 2.5, top(x) - 0.3), (x, 2.5, top(x) - 0.05)], 2.4, shade(color, 0.82))
    tube(scene, [(x, 2.5, z) for x, z in profile], 3.4, color, (236, 242, 252))
    for x, z in (profile[0], profile[-1]):
        scene.dot((x, 2.5, z + 0.01), 1.9, STEEL)


def scene_rail(scene, part):
    """A straight rail after its ramp: blue."""
    ramp(scene, 1.0, 2.5, 0.7)
    rail(scene, ((2.5, 0.7), (12.5, 0.7)), MEDIUM, (3.0, 6.1, 9.2, 12.2))
    stick(scene, 1.9, 1.1, 0.0, MEDIUM)


def scene_kink(scene, part):
    """A rail with a kink after its ramp: red."""
    ramp(scene, 1.0, 2.5, 0.7)
    rail(scene, ((2.5, 0.7), (5.5, 0.7), (8.5, 1.3), (12.5, 0.7)), HARD, (2.9, 5.5, 8.5, 12.2))
    stick(scene, 1.9, 1.1, 0.0, HARD)


def scene_jump(start, lip_x, lip, table, knuckle, end, kicker, wide, color):
    """The scene of a jump: its kicker, its table and its landing, around the middle of its rows."""
    def build(scene, part):
        middle = scene.rows * METRES / 2.0
        run = min(0.9, (middle - wide / 2.0 - 0.2) / table)

        def height(x, y):
            rise = numpy.where(x <= lip_x, lip * numpy.clip((x - start) / (lip_x - start), 0.0, 1.0) ** 1.6,
                               numpy.where(x <= knuckle, table,
                                           table * numpy.clip((end - x) / (end - knuckle), 0.0, 1.0)))
            half = numpy.where(x <= lip_x, kicker / 2.0, wide / 2.0)
            return numpy.clip(rise - numpy.maximum(numpy.abs(y - middle) - half, 0.0) / run, 0.0, None)
        terrain(scene, height, (start, lip_x, lip_x + 0.02, knuckle, end),
                (middle - kicker / 2.0, middle + kicker / 2.0, middle - wide / 2.0, middle + wide / 2.0),
                crests=(lip_x,))
        low, high = middle - kicker / 2.0, middle + kicker / 2.0
        dye(scene, [(lip_x - 0.07, low + 0.1, lip + 0.01), (lip_x - 0.07, high - 0.1, lip + 0.01)], 2.3)
        low, high = middle - wide / 2.0, middle + wide / 2.0
        dye(scene, [(knuckle, low + 0.15, table + 0.01), (knuckle, high - 0.15, table + 0.01)], 2.3)
        far = [(lip_x - 0.12, middle + kicker / 2.0 - 0.12), (knuckle + 0.1, high - 0.15),
               ((knuckle + end) / 2.0, high - 0.1)]
        near = [(lip_x - 0.12, middle - kicker / 2.0 + 0.12), (knuckle + 0.1, low + 0.15),
                ((knuckle + end) / 2.0, low + 0.1)]
        for x, y in far + near:
            stick(scene, x, y, level(height, x, y), color)
        sign(scene, start - 0.9, middle - kicker / 2.0 - 0.9, 0.0, color)
    return build


PIPE_X = 70.0
PIPE_WALL = 4.0


def pipe_height(x, y):
    """The relief of the halfpipe."""
    away = numpy.abs(y - 10.0)
    wall = PIPE_WALL * (1.0 - numpy.sqrt(numpy.clip(1.0 - ((away - 5.0) / 2.5) ** 2, 0.0, 1.0)))
    shape = numpy.where(away <= 5.0, 0.0, numpy.where(away <= 7.5, wall, numpy.where(
        away <= 8.0, PIPE_WALL, PIPE_WALL * numpy.clip((9.7 - away) / 1.7, 0.0, 1.0))))
    start = numpy.clip(x / 4.0, 0.0, 1.0)
    return shape * start * start * (3.0 - 2.0 * start) * (x <= PIPE_X - 0.3)


def scene_halfpipe(scene, part):
    """The halfpipe: everything but its near deck and bank, or these alone."""
    front = part == "-front"
    breaks = (0.3, 2.0, 2.5, 5.0, 15.0, 17.5, 18.0, 19.7)
    ends = (PIPE_X - 0.3, PIPE_X - 0.28)
    if front:
        terrain(scene, pipe_height, ends, breaks, keep=lambda x, y: y < 2.5, pipe=True)
    else:
        terrain(scene, pipe_height, ends, breaks, keep=lambda x, y: y > 2.5, cull=True, pipe=True)
    edge = 2.5 if front else 17.5
    xs = [0.6 + i * 0.5 for i in range(int((PIPE_X - 0.9) / 0.5) + 1)]
    dye(scene, [(x, edge, level(pipe_height, x, edge) + 0.01) for x in xs], 2.2)
    deck = 2.2 if front else 17.8
    for i in range(7):
        x = 6.0 + i * 10.0
        stick(scene, x, deck, level(pipe_height, x, deck), (ORANGE, MEDIUM)[i % 2])
    if not front:
        sign(scene, 1.2, 19.0, 0.0, HARD)


# --- The decor ------------------------------------------------------------------------------------------------------

def scene_arch(scene, part):
    """An inflatable start arch across the slope, of plain bands, with a string of flags under it."""
    x, far, near, top, bend = 2.5, 16.6, 3.4, 5.6, 1.5
    path = [(far, 0.0), (far, top - bend)]
    path += [(far - bend + bend * math.cos(math.radians(a)), top - bend + bend * math.sin(math.radians(a)))
             for a in range(10, 91, 10)]
    path += [(near + bend - bend * math.sin(math.radians(a)), top - bend + bend * math.cos(math.radians(a)))
             for a in range(0, 91, 10)]
    path += [(near, 0.0)]
    # The same path cut in pieces of one length, each a band of colour.
    pieces = []
    for (ay, az), (by, bz) in zip(path, path[1:]):
        count = max(1, int(round(math.hypot(by - ay, bz - az) / 0.26)))
        pieces += [(ay + (by - ay) * i / count, az + (bz - az) * i / count) for i in range(count)]
    pieces.append(path[-1])
    colors = ((232, 62, 56), (250, 250, 250), (40, 112, 204), (250, 250, 250), (250, 196, 44), (250, 250, 250))
    wide = 19.0
    for y in (far, near):
        scene.cast_round(x, y, 0.9, 5.0)
    scene.cast(x - 0.3, near, x + 0.3, far, 1.2)
    T.bunting(scene, (x, far - 0.4, top - 1.7), (x, near + 0.4, top - 1.7), "arch", 0.7, 12)
    # Each piece is a slice across the tube, lit on its side turned to the upper left.
    for low, high, tone in ((-0.5, 0.5, 0.72), (-0.2, 0.5, 1.0), (0.16, 0.34, 1.22)):
        for i, ((ay, az), (by, bz)) in enumerate(zip(pieces, pieces[1:])):
            color = colors[(i // 5) % len(colors)]
            if tone > 1.0 and color == colors[1]:
                continue
            a, b = scene.at(x, ay, az), scene.at(x, by, bz)
            length = math.hypot(b[0] - a[0], b[1] - a[1])
            ux, uy = (b[0] - a[0]) / length, (b[1] - a[1]) / length
            nx, ny = (uy, -ux) if -uy - ux < 0.0 or (uy - ux) > 0.0 and uy > 0.0 else (-uy, ux)
            if -nx - ny < 0.0:
                nx, ny = -nx, -ny
            reach = wide * SCALE
            a = (a[0] - ux * 2.0, a[1] - uy * 2.0)
            b = (b[0] + ux * 2.0, b[1] + uy * 2.0)
            scene.flat([(a[0] + nx * low * reach, a[1] + ny * low * reach),
                        (b[0] + nx * low * reach, b[1] + ny * low * reach),
                        (b[0] + nx * high * reach, b[1] + ny * high * reach),
                        (a[0] + nx * high * reach, a[1] + ny * high * reach)], shade(color, tone))
    if scene.snow:
        cap = [(x, y, z + wide * 0.44 / PZ) for y, z in pieces if z > top - 0.25]
        scene.line(cap, 4.6, T.SNOW)
        for y in (far, near):
            scene.oval((x, y, 0.0), 14.0, 5.0, T.SNOW_COOL)
            scene.oval((x, y, 0.0), 11.0, 3.6, T.SNOW, dx=-2.0, dy=-1.0)
    else:
        for y in (far, near):
            scene.oval((x, y, 0.0), 12.0, 4.4, (70, 74, 86))
    for y, side in ((far, 1.0), (near, -1.0)):
        scene.line([(x, y, 3.2), (x - 1.6, y + side * 1.9, 0.0)], 0.5, (70, 70, 80), 0.8)
        scene.line([(x, y, 3.2), (x + 1.9, y + side * 1.6, 0.0)], 0.5, (70, 70, 80), 0.8)


def deck_chair(scene, x, y, z, color):
    """Paints a deck chair of striped canvas which faces the lower left."""
    wood = (150, 108, 70)
    scene.line([(x - 0.3, y, z), (x - 0.3, y + 0.95, z + 0.95)], 0.9, wood)
    scene.line([(x + 0.3, y + 0.95, z), (x + 0.3, y + 0.3, z + 0.55)], 0.9, wood)
    for i in range(4):
        a = x - 0.3 + 0.15 * i
        scene.poly([(a, y - 0.1, z + 0.32), (a + 0.15, y - 0.1, z + 0.32), (a + 0.15, y + 0.25, z + 0.2),
                    (a, y + 0.25, z + 0.2)], shade(color if i % 2 else (250, 248, 240), 0.9))
        scene.poly([(a, y + 0.25, z + 0.2), (a + 0.15, y + 0.25, z + 0.2), (a + 0.15, y + 0.95, z + 0.95),
                    (a, y + 0.95, z + 0.95)], color if i % 2 else (250, 248, 240))
    scene.line([(x + 0.3, y, z), (x + 0.3, y + 0.95, z + 0.95)], 0.9, wood)
    scene.line([(x - 0.3, y + 0.95, z + 0.95), (x + 0.3, y + 0.95, z + 0.95)], 0.9, wood)


def speaker(scene, x, y, z):
    """Paints a loudspeaker on its stand, turned to the lower left."""
    for dx, dy in ((-0.35, -0.2), (0.35, -0.2), (0.0, 0.35)):
        scene.line([(x + dx, y + dy, z), (x, y, z + 0.9)], 0.7, (60, 60, 68))
    scene.line([(x, y, z + 0.9), (x, y, z + 1.4)], 1.0, (60, 60, 68))
    scene.box(x - 0.28, y - 0.25, z + 1.4, x + 0.28, y + 0.25, z + 2.3, (44, 44, 52), top=(70, 70, 80))
    scene.dot((x, y - 0.26, z + 1.68), 2.6, (98, 100, 112))
    scene.dot((x, y - 0.26, z + 1.68), 1.2, (40, 40, 48))
    scene.dot((x, y - 0.26, z + 2.08), 1.4, (98, 100, 112))
    if scene.snow:
        scene.line([(x - 0.2, y, z + 2.33), (x + 0.2, y, z + 2.33)], 2.0, T.SNOW)


def scene_hut(scene, part):
    """The timber cabin of the shapers: a deck with chairs, two loudspeakers, boards and tools against the walls."""
    x0, y0, x1, y1, eave = 2.9, 4.6, 7.9, 8.7, 2.5
    wood = T.WOOD[1]
    scene.cast(x0, y0, x1, y1, 3.6)
    scene.cast(1.9, 1.5, 8.6, y0, 0.5)
    scene.box(1.9, 1.5, 0.0, 8.6, y0, 0.3, T.DECK, top=T.SNOW_COOL if scene.snow else shade(T.DECK, 1.08))
    if scene.snow:
        T.Scene.poly(scene, [(2.6, 2.0, 0.31), (8.3, 2.0, 0.31), (8.3, y0, 0.31), (2.6, y0, 0.31)],
                     shade(T.DECK, 1.08))
    for i in range(1, 9):
        scene.line([(1.9 + (0.7 if scene.snow else 0.0), 1.5 + i * 0.34 + (0.2 if scene.snow else 0.0), 0.31),
                    (8.6 - (0.3 if scene.snow else 0.0), 1.5 + i * 0.34 + (0.2 if scene.snow else 0.0), 0.31)],
                   0.5, (110, 76, 50), 0.35)
    scene.box(x0, y0, 0.0, x1, y1, 0.5, T.STONE)
    scene.box(x0, y0, 0.5, x1, y1, eave, wood)
    south = T.Face(scene, x0, y0, 0.0, "south")
    east = T.Face(scene, x1, y0, 0.0, "east")
    south.planks(0.0, 0.5, x1 - x0, eave, 0.4)
    east.planks(0.0, 0.5, y1 - y0, eave, 0.4)
    T.door(south, 1.3, 1.1, 2.0, key="hut-door", lamp=False)
    T.window(south, 3.5, 1.0, 1.5, 1.1, "hut-s", shutters=ORANGE)
    T.window(east, 2.0, 1.0, 1.3, 1.1, "hut-e", shutters=ORANGE)
    # The tools of the shapers and their boards against the walls.
    for i, tool in enumerate(((0.75, 0.8), (0.75, 0.6))):
        px = x1 + 0.35
        py = y0 + 3.3 + i * 0.3
        scene.line([(px, py, 0.0), (px - 0.3, py, 2.0)], 0.9, (176, 136, 90))
        scene.sprite((px - 0.3, py, 2.0), ((-3.0, -1.0), (3.0, 1.0), (2.4, 5.0 * tool[1]), (-3.6, 3.6 * tool[1])),
                     (120, 126, 140) if i else HARD)
    T.skis(scene, x0 + 4.2, y0 - 0.4, "hut-boards", (0.0, 0.3), 3, True)

    def emblem():
        T.plaque(scene, south.at((x1 - x0) / 2.0, eave + 0.55, 0.2), 4.2, MEDIUM)
        scene.dot(south.at((x1 - x0) / 2.0, eave + 0.55, 0.2), 1.6, (250, 250, 250))
    T.gable(scene, x0, y0, x1, y1, eave, 1.6, "y", wall=wood, key="hut", decorate=emblem, over=0.6)
    T.chimney(scene, x0 + 1.2, y1 - 1.2, eave + 0.6, eave + 2.0, 0.5, T.IRON)
    T.bunting(scene, (x0 - 0.5, y0 - 0.5, eave - 0.1), (2.1, 1.7, 2.6), "hut", 0.4, 7)
    scene.line([(2.1, 1.7, 0.3), (2.1, 1.7, 2.6)], 1.1, (150, 108, 70))
    speaker(scene, 7.9, 3.6, 0.3)
    deck_chair(scene, 4.3, 2.6, 0.3, MEDIUM)
    deck_chair(scene, 5.7, 2.4, 0.3, HARD)
    speaker(scene, 2.9, 2.1, 0.3)
    T.bush(scene, 9.0, 8.4, 0.7, "hut-bush")


def scene_groomer(scene, part):
    """A snow groomer parked down the slope: its tracks, its red body, its cab, its tiller behind and its blade."""
    red = (212, 44, 40)
    rubber = (44, 46, 54)
    scene.cast(0.9, 0.5, 8.4, 4.5, 2.4)
    if scene.snow:
        # The corduroy it left behind.
        for i in range(13):
            T.floor_line(scene, [(0.0, 0.6 + i * 0.32), (0.9, 0.6 + i * 0.32)], 1.3, (206, 224, 246), 0.8)
    # The tiller and its flap.
    scene.line([(2.3, 1.6, 0.9), (1.5, 1.6, 0.6)], 1.8, STEEL_DARK)
    scene.line([(2.3, 3.4, 0.9), (1.5, 3.4, 0.6)], 1.8, STEEL_DARK)
    scene.box(1.1, 0.45, 0.15, 2.0, 4.55, 0.7, (70, 74, 86), top=(98, 102, 116))
    scene.box(0.75, 0.45, 0.05, 1.1, 4.55, 0.3, (236, 190, 50))
    # The far track, the body, the cab, the near track.
    scene.box(2.3, 3.5, 0.0, 7.3, 4.45, 0.85, rubber, top=T.SNOW_COOL if scene.snow else (62, 64, 74))
    scene.box(2.5, 1.35, 0.6, 7.1, 3.65, 1.5, red)
    scene.poly([(2.5, 1.35, 1.0), (7.1, 1.35, 1.0), (7.1, 1.35, 1.14), (2.5, 1.35, 1.14)], (250, 250, 250))
    scene.box(2.6, 1.6, 1.5, 4.2, 3.4, 1.85, (58, 60, 70), top=(84, 88, 100))
    glass = (86, 132, 170)
    scene.box(4.4, 1.5, 1.5, 6.7, 3.5, 2.75, red)
    scene.poly([(4.55, 1.5, 1.85), (6.55, 1.5, 1.85), (6.55, 1.5, 2.6), (4.55, 1.5, 2.6)], glass)
    scene.poly([(4.55, 1.5, 2.3), (5.2, 1.5, 2.6), (4.55, 1.5, 2.6)], shade(glass, 1.25))
    scene.poly([(6.7, 1.65, 1.8), (6.7, 3.35, 1.8), (6.7, 3.35, 2.6), (6.7, 1.65, 2.6)], shade(glass, 0.8))
    scene.line([(5.55, 1.5, 1.85), (5.55, 1.5, 2.6)], 1.0, red)
    scene.box(4.3, 1.4, 2.75, 6.8, 3.6, 2.9, shade(red, 0.9), top=T.SNOW if scene.snow else shade(red, 1.1))
    scene.dot((5.0, 2.5, 3.05), 2.0, (255, 170, 40))
    for y in (1.6, 3.4):
        scene.dot((6.72, y, 2.82), 1.3, (250, 244, 200))
    scene.box(2.3, 0.55, 0.0, 7.3, 1.5, 0.85, rubber, top=T.SNOW_COOL if scene.snow else (62, 64, 74))
    for i in range(5):
        scene.dot((2.9 + i * 0.95, 0.54, 0.42), 3.6, (96, 100, 112))
        scene.dot((2.9 + i * 0.95, 0.54, 0.42), 1.5, rubber)
    for i in range(11):
        scene.line([(2.4 + i * 0.48, 0.54, 0.82), (2.4 + i * 0.48, 0.54, 0.03)], 0.5, (20, 20, 26), 0.5)
    # The arms and the blade.
    for y in (1.5, 3.5):
        scene.line([(7.1, y, 0.9), (8.2, y, 0.6)], 2.2, STEEL_DARK)
    scene.box(8.15, 0.35, 0.1, 8.4, 4.65, 1.25, shade(red, 0.9), top=shade(red, 1.15), east=shade(red, 0.82))
    for i in range(1, 6):
        scene.line([(8.41, 0.35 + i * 0.72, 0.2), (8.41, 0.35 + i * 0.72, 1.15)], 0.8, shade(red, 0.62))
    scene.line([(8.42, 0.35, 0.12), (8.42, 4.65, 0.12)], 1.6, STEEL)
    if scene.snow:
        scene.line([(8.75, 0.5, 0.05), (8.75, 4.5, 0.05)], 6.0, T.SNOW)
        scene.line([(8.6, 0.7, 0.22), (8.6, 4.2, 0.22)], 3.6, T.SNOW)


def scene_firs(count):
    """The scene of a group of firs."""
    groups = {1: ((2.5, 2.5, 11.0),),
              2: ((1.9, 3.2, 9.4), (3.3, 1.8, 7.0)),
              3: ((2.0, 3.4, 10.0), (3.5, 2.4, 7.6), (1.7, 1.5, 6.0)),
              4: ((2.9, 2.9, 6.8), (1.8, 1.7, 6.0))}

    def build(scene, part):
        for i, (x, y, height) in enumerate(sorted(groups[count], key=lambda g: g[0] - g[1])):
            T.fir(scene, x, y, height, ("park-fir", count, i))
    return build


def scene_fence(scene, part):
    """A low orange safety net along x, from an edge of its cell to the other, on three sticks."""
    y, low, high = 2.5, 0.12, 1.0
    scene.cast(0.0, y - 0.03, METRES, y + 0.03, high)
    scene.poly([(0.0, y, low), (METRES, y, low), (METRES, y, high), (0.0, y, high)], NET, 0.42)
    for i in range(1, 5):
        z = low + (high - low) * i / 5.0
        scene.line([(0.0, y, z), (METRES, y, z)], 0.6, NET, 0.8)
    for i in range(21):
        x = METRES * i / 20.0
        scene.line([(x, y, low), (x, y, high)], 0.5, NET, 0.7)
    for z in (low, high):
        scene.line([(0.0, y, z), (METRES, y, z)], 1.5, shade(NET, 0.94))
    for x in (0.6, 2.5, 4.4):
        scene.line([(x, y, 0.0), (x, y, 1.25)], 1.5, (250, 204, 60))
        scene.dot((x, y, 1.27), 1.1, (60, 60, 70))


def scene_flag(scene, part):
    """A tall feather banner of plain bands on its bent pole, without a letter."""
    x, y, tall = 2.5, 2.5, 4.4
    scene.cast_round(x, y, 0.25, 2.5)
    if scene.snow:
        scene.oval((x, y, 0.0), 7.0, 2.6, T.SNOW_COOL)
    else:
        scene.oval((x, y, 0.0), 6.0, 2.2, (70, 74, 86))
    high = tall * PZ
    pole = [(0.0, 0.0)] + [(0.0 + 13.0 * (i / 8.0) ** 2.2, -high * (0.72 + 0.28 * math.sin(math.pi / 2.0 * i / 8.0)))
                           for i in range(9)]
    outer = [(13.0, pole[-1][1])] + [(13.0 + 6.0 * math.sin(math.pi * 0.5 * i / 6.0),
                                      pole[-1][1] + (i / 6.0) * high * 0.2) for i in range(1, 7)]
    outer += [(18.0 - 12.0 * (i / 8.0) ** 1.5, pole[-1][1] + high * (0.2 + 0.62 * i / 8.0)) for i in range(1, 9)]
    sail = pole[1:] + outer
    scene.sprite((x, y, 0.0), sail, (36, 170, 180))
    # Plain slanted bands, cut by the outline of the sail.
    bottom = max(p[1] for p in sail)
    top = min(p[1] for p in sail)
    mask = Image.new("L", scene.layers["main"].size, 0)
    ox, oy = scene.at(x, y, 0.0)
    ImageDraw.Draw(mask).polygon([(ox + dx * SCALE, oy + dy * SCALE) for dx, dy in sail], fill=255)
    bands = Image.new("L", mask.size, 0)
    draw = ImageDraw.Draw(bands)
    for i, tone in enumerate((255, 130)):
        level_y = top + (bottom - top) * (0.36 + 0.24 * i)
        draw.polygon([(ox - 4 * SCALE, oy + (level_y + 5.0) * SCALE), (ox + 24 * SCALE, oy + (level_y - 9.0) * SCALE),
                      (ox + 24 * SCALE, oy + (level_y - 1.0) * SCALE), (ox - 4 * SCALE, oy + (level_y + 13.0) * SCALE)],
                     fill=tone)
    for tone, color in ((255, (250, 250, 250)), (130, (250, 196, 44))):
        part_mask = ImageChops.multiply(mask, bands.point([255 if value == tone else 0 for value in range(256)]))
        tile = Image.new("RGBA", mask.size, color + (255,))
        tile.putalpha(part_mask)
        scene.layers["main"].alpha_composite(tile)
    scene.trace((x, y, 0.0), pole, 1.1, (60, 62, 74))


# --- The ground -----------------------------------------------------------------------------------------------------

GROUND_SCALE = 3
GROUND_ROW = 8


def cell_grid(shift=0.0):
    """The cell coordinates of each point of the larger drawing of a cell: u along x, v along y.

    The parallelogram of the cell is 0 to 1 in both, and the corners of the rectangle are beyond it.
    """
    height, width = CELL_H * GROUND_SCALE, CELL_W * GROUND_SCALE
    ys, xs = numpy.mgrid[0:height, 0:width]
    across = ((xs + 0.5) / GROUND_SCALE + shift) / PX
    down = (ys + 0.5) / GROUND_SCALE + shift - 32.0
    x = (down + PY * across) / (2.0 * PY + SLOPE)
    return x / METRES, (across - x) / METRES


def track(u, v, middle, sway, turns, phase, wide):
    """How much a point lies in a track which winds along x across a cell and fades before its edges."""
    line = middle + sway * numpy.sin(u * math.tau * turns + phase)
    return smooth(wide, wide * 0.45, numpy.abs(v - line)) * T.inside(u, v)


def cell_groomed(variant):
    """The larger drawing of a cell of groomed snow: the corduroy of the groomer along x, and a few tracks."""
    u, v = cell_grid()
    furrow = smooth(0.35, 0.95, 0.5 + 0.5 * numpy.sin(v * math.tau * 12.0))
    soft = 0.5 * T.sample(T.noise(19, 2.2), u, v)
    own = T.inside(u, v) * T.sample(T.noise(60 + variant, 2.4), u * 0.5 + 0.17 * variant, v * 0.5)
    amount = furrow * 0.7 + numpy.clip(soft * 0.2 + own * 0.14 + 0.02, -0.1, 0.4)
    color = SNOW_FLAT - amount[..., None] * CORDUROY
    worn = numpy.zeros_like(u)
    if variant == 1:
        worn = numpy.maximum(track(u, v, 0.42, 0.06, 0.8, 0.4, 0.016), track(u, v, 0.47, 0.06, 0.8, 0.4, 0.016))
    elif variant == 2:
        worn = track(u, v, 0.58, 0.07, 0.7, 2.6, 0.034) * 0.8
    elif variant == 3:
        worn = numpy.maximum(track(u, v, 0.3, 0.04, 1.0, 1.2, 0.014), track(u, v, 0.34, 0.04, 1.0, 1.2, 0.014)) * 0.8
    return color + (numpy.array((222.0, 234.0, 250.0)) - color) * (worn * 0.85)[..., None]


def natural(u, v, variant, shift):
    """The colours of natural snow, lit along its soft relief."""
    height = T.relief(u, v, variant)
    du, dv = cell_grid(shift)
    slope = numpy.clip((T.relief(du, dv, variant) - height) * 6.0, -1.0, 1.0)
    tint = numpy.clip(0.5 - height * 0.22, 0.0, 1.0)[..., None]
    base = numpy.array((244.0, 249.0, 255.0)) + (numpy.array((232.0, 242.0, 253.0)) - (244.0, 249.0, 255.0)) * tint
    color = base + (numpy.array((196.0, 218.0, 244.0)) - base) * numpy.clip(-slope, 0.0, 1.0)[..., None] * 0.85
    grain = T.sample(T.noise(13, 1.2), u * 3.0 + v, v * 3.0 - u)
    return color + numpy.clip(slope, 0.0, 1.0)[..., None] * 8.0 + grain[..., None] * 0.8


def scatter(layer, variant, snowy, keep, tufts, flowers, stones=0):
    """Draws tufts, flowers and stones over a cell, well inside its parallelogram, where keep allows."""
    draw = ImageDraw.Draw(layer)
    scale = GROUND_SCALE
    placed = 0
    for i in range(400):
        if placed >= tufts + flowers + stones:
            break
        cu = between(0.12, 0.88, "park-u", variant, snowy, i)
        cv = between(0.12, 0.88, "park-v", variant, snowy, i)
        x = (cu + cv) * METRES * PX * scale
        y = (32.0 + (cu - cv) * METRES * PY + cu * METRES * SLOPE) * scale
        if not keep[min(keep.shape[0] - 1, int(y)), min(keep.shape[1] - 1, int(x))]:
            continue
        if placed < tufts:
            dark = (112, 106, 70) if snowy else (92, 122, 70)
            pale = (150, 142, 96) if snowy else (166, 180, 104)
            for k in range(5):
                lean = (k - 2.0) * 1.3 * scale + between(-0.6, 0.6, "lean", variant, i, k) * scale
                tall = between(2.4, 4.2, "tall", variant, i, k) * scale
                draw.line((x + (k - 2.0) * 0.6 * scale, y, x + lean, y - tall),
                          fill=(pale if k % 2 else dark) + (255,), width=max(1, int(scale * 0.7)))
        elif placed < tufts + flowers:
            tone = pick(((250, 246, 236), (246, 220, 96), (232, 130, 160), (170, 150, 220)), "flower", variant, i)
            for k in range(1 + int(chance("bunch", variant, i) * 3)):
                fx = x + between(-3.0, 3.0, "fx", variant, i, k) * scale
                fy = y + between(-1.5, 1.5, "fy", variant, i, k) * scale
                r = 0.7 * scale
                draw.ellipse((fx - r, fy - r, fx + r, fy + r), fill=tone + (255,))
        else:
            r = between(1.6, 2.6, "stone", variant, i) * scale
            draw.ellipse((x - r, y - r * 0.6, x + r, y + r * 0.6), fill=(150, 142, 132, 255))
            draw.ellipse((x - r * 0.8, y - r * 0.7, x + r * 0.5, y + r * 0.2), fill=(206, 198, 184, 255))
        placed += 1


def cell_natural(variant):
    """The larger drawing of a cell of natural snow: a soft relief, tufts, and tracks in two of the four."""
    u, v = cell_grid()
    color = natural(u, v, variant, 1.2)
    worn = numpy.zeros_like(u)
    if variant == 1:
        worn = numpy.maximum(track(u, v, 0.5, 0.07, 0.9, 0.3, 0.014), track(u, v, 0.545, 0.07, 0.9, 0.3, 0.014))
    elif variant == 3:
        # The steps of an animal.
        steps = smooth(0.6, 0.9, numpy.sin(u * math.tau * 9.0 + v * 4.0))
        worn = track(u, v, 0.4, 0.08, 1.3, 2.0, 0.012) * steps
    color = color + (numpy.array((200.0, 220.0, 244.0)) - color) * (worn * 0.8)[..., None]
    image = T.to_image(numpy.concatenate((color, numpy.full(color.shape[:2] + (1,), 255.0)), axis=-1))
    scatter(image, variant, True, T.inside(u, v) > 0.55, (2, 3, 1, 2)[variant], 0)
    return numpy.asarray(image, dtype=float)[..., :3]


def cell_mown(variant):
    """The larger drawing of a cell of mown grass: the bands of the mower along x."""
    u, v = cell_grid()
    band = smooth(-0.35, 0.35, numpy.sin(v * math.tau * 2.0))
    soft = T.sample(T.noise(43, 2.2), u, v)
    own = T.inside(u, v) * T.sample(T.noise(70 + variant, 2.4), u * 0.5 + 0.19 * variant, v * 0.5)
    grain = T.sample(T.noise(41, 1.5), u * 2.0, v * 2.0)
    color = GRASS + (band - 0.5)[..., None] * numpy.array((5.0, 5.0, 2.0)) \
        + (soft * 0.5 + own)[..., None] * numpy.array((4.0, 4.0, 2.0)) + grain[..., None] * 1.6
    image = T.to_image(numpy.concatenate((color, numpy.full(color.shape[:2] + (1,), 255.0)), axis=-1))
    scatter(image, variant, False, T.inside(u, v) > 0.55, 0, (0, 2, 3, 1)[variant])
    return numpy.asarray(image, dtype=float)[..., :3]


def cell_meadow(variant):
    """The larger drawing of a cell of alpine meadow: its relief, tufts, flowers and a few stones."""
    u, v = cell_grid()
    height = T.relief(u, v, variant)
    grain = T.sample(T.noise(13, 1.2), u * 3.0 + v, v * 3.0 - u)
    color = numpy.array(T.MEADOW, dtype=float) + height[..., None] * numpy.array((8.0, 8.5, 4.0)) \
        + grain[..., None] * numpy.array((3.5, 4.0, 2.5))
    image = T.to_image(numpy.concatenate((color, numpy.full(color.shape[:2] + (1,), 255.0)), axis=-1))
    scatter(image, variant, False, T.inside(u, v) > 0.55, (4, 6, 3, 5)[variant], (4, 2, 5, 3)[variant],
            (0, 1, 0, 2)[variant])
    return numpy.asarray(image, dtype=float)[..., :3]


def picture_ground(snowy):
    """A sheet of the ground."""
    sheet_image = Image.new("RGB", (GROUND_ROW * CELL_W, CELL_H))
    for index in range(GROUND_ROW):
        if snowy:
            color = cell_groomed(index) if index < 4 else cell_natural(index - 4)
        else:
            color = cell_mown(index) if index < 4 else cell_meadow(index - 4)
        cell = numpy.concatenate((color, numpy.full(color.shape[:2] + (1,), 255.0)), axis=-1)
        sheet_image.paste(T.to_image(T.reduce(cell, GROUND_SCALE)).convert("RGB"), (index * CELL_W, 0))
    return sheet_image


# --- The riders -----------------------------------------------------------------------------------------------------

RIDER_CELL = (64, 64, 32, 50)
RIDER_COLUMNS = 20
SKIN = ((240, 200, 168), (206, 150, 112), (232, 184, 148), (246, 210, 184))
BOOT = (46, 44, 52)
# The outfits: jacket, trousers, helmet, lens of the goggles, gloves, skis or board, its second colour.
OUTFITS = (
    ((232, 60, 54), (40, 46, 66), (250, 250, 250), (255, 170, 40), (40, 40, 48), (250, 206, 40), (40, 46, 66)),
    ((40, 150, 220), (244, 190, 40), (40, 46, 66), (120, 230, 240), (250, 250, 250), (236, 70, 130), (250, 250, 250)),
    ((250, 206, 40), (58, 150, 96), (232, 60, 54), (90, 110, 220), (40, 40, 48), (40, 170, 190), (250, 250, 250)),
    ((170, 80, 200), (236, 236, 242), (40, 190, 180), (255, 120, 60), (250, 206, 40), (240, 120, 40), (40, 46, 66)),
    ((244, 128, 36), (54, 62, 84), (40, 46, 66), (140, 240, 180), (250, 250, 250), (60, 190, 110), (250, 250, 250)),
    ((36, 176, 170), (150, 62, 150), (250, 206, 40), (255, 110, 90), (40, 40, 48), (236, 60, 54), (250, 206, 40)),
    ((236, 86, 150), (60, 110, 190), (250, 250, 250), (255, 200, 60), (60, 110, 190), (250, 250, 250), (236, 86, 150)),
    ((120, 190, 60), (86, 62, 50), (244, 128, 36), (120, 220, 250), (250, 250, 250), (60, 80, 200), (250, 206, 40)),
)


class Cell(T.Scene):
    """A cell of the sheet of the riders, drawn larger: a scene whose point on the snow is at a given pixel."""

    def __init__(self, size):
        """Creates the empty cell from its width, its height and the place of its point on the snow."""
        width, height, ax, ay = size
        self.cols = 0
        self.rows = 0
        self.snow = True
        self.night = False
        self.width = width
        self.height = height
        self.anchor = (ax, ay)
        large = (width * SCALE, height * SCALE)
        self.layers = {"main": Image.new("RGBA", large, (0, 0, 0, 0))}
        self.draws = {name: ImageDraw.Draw(image) for name, image in self.layers.items()}
        self.glows = []
        self.spots = []
        self.target = "main"
        self.base = 0.0

    def at(self, x, y, z=0.0):
        """The place of a point in metres from the point on the snow, on the larger drawing."""
        return ((self.anchor[0] + (x + y) * PX) * SCALE,
                (self.anchor[1] + (x - y) * PY + x * SLOPE - z * PZ) * SCALE)

    def finish(self):
        """The cell as straight RGBA floats, its border checked to be clear."""
        rgba = T.reduce(numpy.asarray(self.layers["main"], dtype=float), SCALE)
        edge = max(rgba[0, :, 3].max(), rgba[-1, :, 3].max(), rgba[:, 0, 3].max(), rgba[:, -1, 3].max())
        if edge >= 6.0:
            raise ValueError("a rider touches the border of its cell")
        return rgba


def turned(yaw, lean=0.0):
    """The matrix of a body turned by a yaw from +x toward +y, then tilted around x, in degrees: up goes to -y."""
    a = math.radians(yaw)
    b = math.radians(lean)
    turn = numpy.array(((math.cos(a), -math.sin(a), 0.0), (math.sin(a), math.cos(a), 0.0), (0.0, 0.0, 1.0)))
    tilt = numpy.array(((1.0, 0.0, 0.0), (0.0, math.cos(b), -math.sin(b)), (0.0, math.sin(b), math.cos(b))))
    return tilt @ turn


def bend(start, end, reach, toward):
    """The middle joint of a limb of two equal bones between two points, bent toward a direction."""
    start = numpy.array(start, dtype=float)
    end = numpy.array(end, dtype=float)
    span = end - start
    length = float(numpy.linalg.norm(span))
    out = math.sqrt(max(0.0, reach * reach - length * length / 4.0))
    side = numpy.array(toward, dtype=float)
    if length > 1e-6:
        side = side - span * float(side @ span) / (length * length)
    norm = float(numpy.linalg.norm(side))
    if norm < 1e-6:
        return (start + end) / 2.0
    return (start + end) / 2.0 + side / norm * out


def stance(crouch, board):
    """The joints of a rider who stands on skis or on a board, more or less crouched, in metres.

    u goes to the front of the body, v to its left and w up. A snowboarder stands across the board, which lies
    along v, the left foot ahead.
    """
    hip = (-0.14 * crouch, 0.0, 0.87 - 0.45 * crouch)
    chest = (hip[0] + 0.08 + 0.26 * crouch, 0.0, hip[2] + 0.5 - 0.1 * crouch)
    wide = 0.25 if board else 0.11
    return {"hip": hip, "chest": chest, "head": (chest[0] + 0.04 + 0.07 * crouch, 0.0, chest[2] + 0.24),
            "feet": {"L": (0.0, wide, 0.0), "R": (0.0, -wide, 0.0)},
            "hands": {"L": (hip[0] + 0.3, 0.32, hip[2] + 0.16), "R": (hip[0] + 0.3, -0.32, hip[2] + 0.16)},
            "face": (0.2, 1.0, 0.0) if board else (1.0, 0.0, 0.0), "knee": (1.0, 0.0, 0.25), "yaw": 0.0, "lean": 0.0}


def pose_of(column, board):
    """The pose of a column of the sheet, for a skier or a snowboarder."""
    # A snowboarder who rides down the slope stands across it and faces the viewer.
    down = -90.0 if board else 0.0
    if column == 0:
        pose = stance(0.42, board)
        pose["yaw"] = down
    elif column in (1, 2):
        side = 1.0 if column == 1 else -1.0
        pose = stance(0.45, board)
        pose["yaw"] = down + side * 22.0
        pose["lean"] = -side * 24.0
        pose["hands"] = {"L": (0.2, 0.5, 0.6 + 0.3 * side), "R": (0.2, -0.5, 0.6 - 0.3 * side)}
        if board:
            pose["lean"] = 0.0
            pose["hip"] = (-0.3 * side, 0.0, 0.62)
            pose["chest"] = (-0.3 * side + 0.16 * side + 0.1, 0.0, 1.06)
            pose["head"] = (-0.1 * side + 0.12, 0.03, 1.29)
            pose["deck"] = (0.42 * side, 0.0, 1.0)
            pose["hands"] = {"L": (-0.25 * side + 0.1, 0.55, 0.85), "R": (-0.3 * side + 0.1, -0.5, 0.6)}
    elif column == 3:
        pose = stance(0.8, board)
        pose["yaw"] = down
        pose["hands"] = {"L": (-0.3, 0.3, 0.55), "R": (-0.3, -0.3, 0.55)}
    elif 4 <= column <= 11:
        pose = stance(1.0, board)
        pose["yaw"] = down + (column - 4) * 45.0
        pose["hip"] = (-0.14, 0.0, 0.42)
        pose["chest"] = (0.2, 0.0, 0.74)
        pose["head"] = (0.33, 0.0, 0.95)
        if board:
            pose["hands"] = {"L": (0.1, 0.62, 0.95), "R": (0.16, -0.06, 0.04)}
        else:
            pose["hands"] = {"L": (0.05, 0.6, 0.95), "R": (0.34, -0.16, 0.06)}
            pose["skis"] = {"L": (1.0, -0.14, 0.0), "R": (1.0, 0.14, 0.0)}
    elif column in (12, 13):
        pose = stance(0.3, board)
        pose["yaw"] = 0.0 if board else -90.0
        if column == 12:
            pose["hands"] = {"L": (0.05, 0.66, 1.22), "R": (0.05, -0.66, 1.22)}
        else:
            pose["hands"] = {"L": (0.0, 0.6, 1.5), "R": (0.12, -0.66, 0.92)}
            pose["chest"] = (pose["chest"][0], -0.07, pose["chest"][2])
            pose["head"] = (pose["head"][0], -0.1, pose["head"][2] - 0.01)
        if board:
            pose["face"] = (1.0, 0.3, 0.0)
    elif column == 14:
        pose = stance(0.95, board)
        pose["yaw"] = down
        pose["hands"] = {"L": (0.4, 0.5, 0.7), "R": (0.4, -0.5, 0.7)}
    elif column in (15, 16):
        far = column == 15
        pose = stance(0.4, board)
        pose["lean"] = 45.0 if far else -45.0
        if board:
            pose["yaw"] = 0.0
            pose["face"] = (0.3, 1.0, 0.0) if far else (0.3, -1.0, 0.0)
        else:
            pose["yaw"] = 90.0 if far else -90.0
        pose["hands"] = {"L": (0.2, 0.5, 0.95), "R": (0.2, -0.5, 0.8)}
    elif column == 17:
        pose = stance(0.0, board)
        pose["yaw"] = down - 20.0 if not board else -60.0
        pose["hip"] = (-0.25, 0.0, 0.14)
        pose["chest"] = (-0.5, 0.0, 0.56)
        pose["head"] = (-0.54, 0.0, 0.8)
        pose["knee"] = (0.1, 0.0, 1.0)
        pose["hands"] = {"L": (-0.78, 0.36, 0.03), "R": (-0.76, -0.36, 0.03)}
        if board:
            pose["feet"] = {"L": (0.54, 0.25, 0.1), "R": (0.54, -0.25, 0.1)}
            pose["deck"] = (-0.75, 0.0, 0.66)
            pose["face"] = (1.0, 0.0, 0.0)
        else:
            pose["feet"] = {"L": (0.56, 0.22, 0.02), "R": (0.5, -0.24, 0.02)}
            pose["skis"] = {"L": (0.5, 0.45, 0.75), "R": (0.6, -0.4, 0.7)}
    else:
        pose = stance(0.04, board)
        pose["yaw"] = -90.0 if board else -45.0
        pose["face"] = (1.0, 0.25, 0.0) if board else (1.0, 0.0, 0.0)
        if column == 18:
            pose["hands"] = {"L": (0.06, 0.3, 0.84), "R": (0.16, -0.24, 1.0)}
        else:
            pose["hands"] = {"L": (0.04, 0.44, 1.98), "R": (0.04, -0.44, 1.98)}
            pose["elbows"] = {"L": (0.0, 0.4, 1.62), "R": (0.0, -0.4, 1.62)}
    return pose


def rider(cell, pose, outfit, skin, board):
    """Paints a rider from the joints of a pose and an outfit, the parts painted from the farthest to the nearest."""
    jacket, trousers, helmet, lens, gloves, gear, gear_more = outfit
    matrix = turned(pose["yaw"], pose["lean"])

    def place(point):
        moved = matrix @ numpy.array(point, dtype=float)
        return (float(moved[0]), float(moved[1]), float(moved[2]))

    def near(point):
        x, y, z = place(point)
        return x * VIEW[0] + y * VIEW[1] + z * VIEW[2]

    def lit(side):
        x, y, _ = place((0.0, side, 0.0))
        return -x - y >= 0.0
    parts = []
    hip = numpy.array(pose["hip"])
    chest = numpy.array(pose["chest"])
    for name, side in (("L", 1.0), ("R", -1.0)):
        tone = 1.0 if lit(side) else 0.82
        joint = hip + (0.0, 0.1 * side, 0.0)
        foot = numpy.array(pose["feet"][name])
        ankle = foot + (0.0, 0.0, 0.09)
        knee = bend(joint, ankle, 0.445, pose["knee"])

        def leg(joint=joint, knee=knee, ankle=ankle, foot=foot, tone=tone):
            cell.line([place(knee), place(ankle)], 2.7, shade(trousers, tone))
            cell.line([place(joint), place(knee)], 3.1, shade(trousers, tone))
            cell.line([place(foot + (-0.06, 0.0, 0.06)), place(foot + (0.13, 0.0, 0.05))], 2.7, BOOT)
        parts.append((near(knee) - 0.2, leg))
        shoulder = chest + (0.0, 0.21 * side, -0.02)
        hand = numpy.array(pose["hands"][name])
        elbow = pose.get("elbows", {}).get(name)
        if elbow is None:
            elbow = bend(shoulder, hand, 0.31, (-0.7, 0.5 * side, -0.5))

        def arm(shoulder=shoulder, elbow=numpy.array(elbow), hand=hand, tone=tone):
            cell.line([place(elbow), place(hand)], 2.2, shade(jacket, tone * 0.92))
            cell.line([place(shoulder), place(elbow)], 2.5, shade(jacket, tone * 0.92))
            cell.dot(place(hand), 1.35, gloves)
        parts.append((near(elbow) + (0.15 if near((0.0, side, 0.0)) > 0.0 else -0.15), arm))

    def torso():
        cell.line([place(hip + (0.0, 0.0, -0.06)), place(hip + (0.0, 0.0, 0.05))], 5.4, trousers)
        cell.line([place(hip + (0.0, 0.0, 0.1)), place(chest + (0.0, 0.0, -0.06))], 6.2, jacket)
        cell.line([place(hip * 0.45 + chest * 0.55), place(chest + (0.0, 0.0, -0.06))], 6.2, shade(jacket, 1.1))
    parts.append((near((hip + chest) / 2.0), torso))
    head = numpy.array(pose["head"])
    face = numpy.array(pose["face"], dtype=float)
    face = face / numpy.linalg.norm(face)
    left = numpy.cross((0.0, 0.0, 1.0), face)

    def skull():
        centre = place(head)
        cell.line([place(chest + (0.0, 0.0, 0.04)), centre], 2.4, shade(jacket, 0.8))
        seen = near(face) > 0.25
        if seen:
            cell.dot(place(head + face * 0.035 + (0.0, 0.0, -0.035)), 2.8, skin)
        cell.dot(place(head - face * (0.02 if seen else 0.0) + (0.0, 0.0, 0.03 if seen else 0.0)), 3.2, helmet)
        if seen:
            cell.dot(place(head + face * 0.05 + (0.0, 0.0, -0.065)), 2.3, skin)
            a = place(head + face * 0.105 + left * 0.085 + (0.0, 0.0, 0.0))
            b = place(head + face * 0.105 - left * 0.085 + (0.0, 0.0, 0.0))
            cell.line([a, b], 2.5, (36, 36, 46))
            cell.line([a, b], 1.4, lens)
        else:
            a = place(head + left * 0.12 + (0.0, 0.0, 0.0))
            b = place(head - left * 0.12 + (0.0, 0.0, 0.0))
            cell.line([a, b], 1.0, (36, 36, 46))
        cell.oval(centre, 1.1, 0.9, shade(helmet, 1.2) if sum(helmet) < 600 else (255, 255, 255), dx=-1.1, dy=-1.9)
    parts.append((near(head) + 0.6, skull))
    feet = pose["feet"]
    if board:
        middle = (numpy.array(feet["L"]) + numpy.array(feet["R"])) / 2.0
        along = numpy.array(feet["L"]) - numpy.array(feet["R"])
        along = along / numpy.linalg.norm(along)
        up = numpy.array(pose.get("deck", (0.0, 0.0, 1.0)), dtype=float)
        up = up - along * float(up @ along)
        up = up / numpy.linalg.norm(up)
        across = numpy.cross(up, along)
        half, wide = 0.76, 0.145
        outline = []
        for end in (1.0, -1.0):
            for i in range(9):
                angle = math.pi * (i / 8.0 - 0.5)
                reach = math.cos(angle) * wide
                outline.append(middle + along * end * (half - wide + reach) + across * end * math.sin(angle) * wide
                               + up * (0.05 * max(0.0, math.cos(angle)) ** 2))
        top_seen = near(up) - near((0.0, 0.0, 0.0)) > 0.0

        def deck():
            cell.poly([place(p - up * 0.035) for p in outline], shade(gear, 0.6))
            cell.poly([place(p) for p in outline], gear if top_seen else shade(gear_more, 0.9))
            if top_seen:
                band = [middle + along * a + across * b for a, b in ((-0.1, -wide), (0.1, -wide), (0.1, wide),
                                                                    (-0.1, wide))]
                cell.poly([place(p) for p in band], gear_more)
                for side in (1.0, -1.0):
                    spot = middle + along * side * 0.25
                    cell.line([place(spot - across * 0.11 + up * 0.02), place(spot + across * 0.11 + up * 0.02)],
                              1.5, (36, 36, 46))
        parts.append((near(middle) - 0.45, deck))
    else:
        for name in ("L", "R"):
            foot = numpy.array(feet[name])
            along = numpy.array(pose.get("skis", {}).get(name, (1.0, 0.0, 0.0)), dtype=float)
            along = along / numpy.linalg.norm(along)
            lift = numpy.array((0.0, 0.0, 1.0)) - along * along[2]
            points = [foot + along * -0.72 + lift * 0.08, foot + along * -0.6, foot + along * 0.68,
                      foot + along * 0.82 + lift * 0.1]

            def ski(points=points, foot=foot, along=along):
                cell.line([place(p) for p in points], 2.1, shade(gear, 0.62))
                cell.line([place(p + (0.0, 0.0, 0.02)) for p in points], 1.5, gear)
                cell.line([place(points[2]), place(points[3] + (0.0, 0.0, 0.02))], 1.5, gear_more)
                cell.line([place(points[0] + (0.0, 0.0, 0.02)), place(points[1])], 1.5, gear_more)
            parts.append((near(foot + along * 0.2) - 0.5, ski))
    for _, _, painter in sorted(((key, index, painter) for index, (key, painter) in enumerate(parts)),
                                key=lambda item: item[:2]):
        painter()


def sheet_riders():
    """The sheet of the riders: four skiers and four snowboarders in every pose."""
    width, height = RIDER_CELL[0], RIDER_CELL[1]
    sheet_image = Image.new("RGBA", (width * RIDER_COLUMNS, height * len(OUTFITS)), (0, 0, 0, 0))
    for row, outfit in enumerate(OUTFITS):
        board = row >= 4
        for column in range(RIDER_COLUMNS):
            cell = Cell(RIDER_CELL)
            rider(cell, pose_of(column, board), outfit, SKIN[row % len(SKIN)], board)
            sheet_image.paste(T.to_image(T.bleed(cell.finish())), (column * width, row * height))
    return sheet_image


def picture_shadow():
    """The soft oval shadow of a rider."""
    ys, xs = numpy.mgrid[0:32, 0:64]
    distance = numpy.hypot((xs + 0.5 - 32.0) / 22.0, (ys + 0.5 - 16.0) / 9.5)
    rgba = numpy.empty((32, 64, 4))
    rgba[..., :3] = (46.0, 72.0, 122.0)
    rgba[..., 3] = smooth(1.0, 0.25, distance) * 0.42 * 255.0
    return T.to_image(rgba)


# --- The pictures ---------------------------------------------------------------------------------------------------

# Name, columns, rows, scene, parts, room above the footprint, what it is.
PIECES = (
    ("box", 2, 1, scene_box, ("",), 64, "A wide green box after its snow ramp"),
    ("rainbow", 2, 1, scene_rainbow, ("",), 64, "A blue arched box after its snow ramp"),
    ("rail", 3, 1, scene_rail, ("",), 64, "A blue round rail on posts after its snow ramp"),
    ("kink", 3, 1, scene_kink, ("",), 64, "A red rail with a kink after its snow ramp"),
    ("jump-small", 4, 2, scene_jump(2.0, 6.0, 1.2, 0.8, 10.0, 17.0, 5.0, 7.0, ORANGE), ("",), 64,
     "A small jump marked in orange: kicker, table and landing"),
    ("jump-medium", 6, 2, scene_jump(3.0, 9.0, 2.2, 1.6, 17.0, 27.0, 5.0, 8.0, MEDIUM), ("",), 96,
     "A medium jump marked in blue: kicker, table and landing"),
    ("jump-big", 9, 3, scene_jump(4.0, 13.0, 3.4, 2.6, 26.0, 42.0, 6.0, 11.0, HARD), ("",), 96,
     "A big jump marked in red: kicker, table and landing"),
    ("halfpipe", 14, 4, scene_halfpipe, ("", "-front"), 96, "A halfpipe"),
    ("arch", 1, 4, scene_arch, ("",), 160, "An inflatable start arch of plain bands across the slope"),
    ("hut", 2, 2, scene_hut, ("",), 160, "The timber cabin of the shapers, its loudspeakers and its deck chairs"),
    ("groomer", 2, 1, scene_groomer, ("",), 96, "A red snow groomer parked, its blade down the slope"),
    ("fir-1", 1, 1, scene_firs(1), ("",), 224, "A tall fir"),
    ("fir-2", 1, 1, scene_firs(2), ("",), 224, "Two firs"),
    ("fir-3", 1, 1, scene_firs(3), ("",), 224, "Three firs"),
    ("fir-4", 1, 1, scene_firs(4), ("",), 224, "Two young firs"),
    ("fence", 1, 1, scene_fence, ("",), 64, "A low orange safety net along the slope"),
    ("flag", 1, 1, scene_flag, ("",), 128, "A tall feather banner of plain bands"),
)
PARTS = {"": "", "-front": ", its near deck and outer bank alone, drawn over the riders"}
MODES = (("", "snow", " in the snow"), ("-bare", "bare", " in the green season, without snow"))
GROUNDS = (
    ("ground", True, "The ground of the park, cells of 128 by 80 pixels: four of groomed snow, four of natural snow"),
    ("ground-bare", False, "The ground of the park in the green season, the same cells: mown grass, alpine meadow"),
)
RIDERS = (
    ("riders", "Four skiers on twin tips and four snowboarders in 20 poses of the park, cells of 64 by 64 pixels"),
    ("shadow", "The soft oval shadow of a rider"),
)


def pictures(cols, rows, build, parts, headroom):
    """The pictures of a piece, cut to the same size: each part in the snow, then without snow."""
    drawn = []
    for part in parts:
        for _, mode, _ in MODES:
            scene = Park(cols, rows, mode, headroom)
            build(scene, part)
            drawn.append((part, mode, scene.finish()))
    top = min(int(numpy.argmax((rgba[..., 3] > 0.5).any(axis=1))) for _, _, rgba in drawn)
    top -= (16 - (drawn[0][2].shape[0] - top) % 16) % 16
    if top < 0:
        raise ValueError("a picture needs more room above its footprint")
    images = []
    for part, mode, rgba in drawn:
        cut = rgba[top:]
        if max(cut[:, 0, 3].max(), cut[:, -1, 3].max()) >= 40.0:
            raise ValueError("a picture leaves the columns of its footprint")
        images.append((part + ("" if mode == "snow" else "-bare"), T.to_image(T.bleed(cut))))
    return images


def record(comment):
    """The provenance record of a picture."""
    return {"author": "Byron 3D Games Studio", "source": "generated", "license": "GPL-3.0-or-later",
            "tools": ["Claude", "Pillow 13.0.0", "NumPy 2.5.3"], "comment": comment + ", drawn by " + SCRIPT}


def provenance():
    """Writes the provenance record of the folder."""
    files = {}
    for name, cols, rows, _, parts, _, comment in PIECES:
        for part in parts:
            for suffix, _, more in MODES:
                files[name + part + suffix + ".png"] = record(
                    comment + PARTS[part] + more + ", on a footprint of " + str(cols) + " by " + str(rows)
                    + " cells in isometric view")
    for name, _, comment in GROUNDS:
        files[name + ".png"] = record(comment)
    for name, comment in RIDERS:
        files[name + ".png"] = record(comment)
    with open(os.path.join(FOLDER, "provenance.json"), "w", encoding="utf-8", newline="\n") as output:
        json.dump({"format": "game.provenance", "version": 1, "files": files}, output, indent=2, ensure_ascii=False)
        output.write("\n")


def sheet(path, entries):
    """Writes a contact sheet: each picture over the snow, or over the grass for the green season."""
    snow = tuple(int(c) for c in SNOW_FLAT)
    grass = tuple(int(c) for c in GRASS)
    width = max(image.width for _, image in entries) + 16
    height = sum(image.height + 8 for _, image in entries) + 8
    board = Image.new("RGB", (width, height), snow)
    top = 8
    for name, image in entries:
        board.paste(grass if name.endswith("-bare") else snow, (0, top - 4, width, top + image.height + 4))
        board.paste(image, (8, top), image if image.mode == "RGBA" else None)
        top += image.height + 8
    board.save(path, "PNG")


def main():
    """Writes every picture and the provenance record."""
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
    for name, cols, rows, build, parts, headroom, _ in PIECES:
        if only is None or name in only:
            for suffix, image in pictures(cols, rows, build, parts, headroom):
                image.save(os.path.join(FOLDER, name + suffix + ".png"), "PNG", optimize=True)
                entries.append((name + suffix, image))
    if only is None or "ground" in only:
        for name, snowy, _ in GROUNDS:
            image = picture_ground(snowy)
            image.save(os.path.join(FOLDER, name + ".png"), "PNG", optimize=True)
            entries.append((name, image))
    if only is None or "riders" in only:
        for name, image in (("riders", sheet_riders()), ("shadow", picture_shadow())):
            image.save(os.path.join(FOLDER, name + ".png"), "PNG", optimize=True)
            entries.append((name, image))
    if only is None:
        provenance()
    if board:
        sheet(board, entries)
    return 0


if __name__ == "__main__":
    sys.exit(main())
