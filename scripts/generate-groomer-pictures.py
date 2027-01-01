#!/usr/bin/env python3
"""Generates the pictures of the snow groomers which work on the runs at night: the machine and the light of its lamps.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-groomer-pictures.py [--only name[,name]] [--sheet contact-sheet.png] [--out folder]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/groomers/ the pictures below and the provenance.json
of the folder. --only draws some of them (groomer, beam) and leaves the provenance alone, --out writes into another
folder, --sheet also writes a contact sheet, outside the resources: the machines at their size and enlarged over the
snow and over the night, then reduced to 30 and 24 pixels wide, then a machine with its beam over the dark snow.

    groomer.png   8 columns by 2 rows of cells of 96 by 96 pixels, truecolor with straight alpha. A snow groomer seen
                  from a little above (the eye 42 degrees over the horizon): a red body, a cab of dark glass, two wide
                  black tracks with their grey bars, a steel blade in front, a dark tiller and its finisher behind, an
                  amber beacon on the roof, pale lamps. The middle of the ground under the tracks is at (48, 64) of
                  the cell, 7.8 pixels for a metre, the machine 8.1 metres long and 5.3 wide. Column i is the heading
                  of i times 45 degrees on the picture, clockwise from the right: 0 drives to the right, 1 down to
                  the right toward the viewer, 2 toward the viewer, 3 down to the left, 4 to the left, 5 up to the
                  left, 6 away from the viewer, 7 up to the right. The two rows are two pictures of the tracks, their
                  bars half a step further in the second: shown in turn, the tracks run. The light comes from the
                  upper left in every cell. Nothing is painted on the snow but a soft shadow under the machine.
    beam.png      128 by 64 pixels, white with straight alpha: the cone of the lamps on the snow, seen from above. Its
                  source is the middle of the left edge, (0, 32), it spreads to the right and fades to nothing before
                  the three other edges. The game adds it to the picture, turned to the heading and tinted.

The machine is modelled in metres as flat faces (boxes, prisms, cylinders), turned to its heading, projected and
painted with a depth buffer, so that every heading is the same machine. Each part is then ringed by the dark ink of
the vehicles of the road, thicker around the whole silhouette, in the manner of the piste map of the game: bold flat
shapes, no texture. The colours come from scripts/generate-road-pictures.py and the tools of the transparent sheets
from scripts/generate-town-pictures.py, both loaded as libraries. No picture holds a letter, a logo or the livery of a
real maker.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: nothing is random and nothing reads a clock.
"""
import importlib.util
import json
import math
import os
import sys

import numpy
from PIL import Image, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images",
                      "groomers")
SCRIPT = "scripts/generate-groomer-pictures.py"


def library(name, file):
    """Loads a script which stands beside this one as a library."""
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, file))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


R = library("road_pictures", "generate-road-pictures.py")
T = R.T

INK = R.INK
SHADOW = R.SHADOW

CELL = 96
ORIGIN = (48.0, 64.0)
HEADINGS = 8
FRAMES = 2
METRE = 7.8
SCALE = 8
# The height of the eye over the horizon, in degrees.
EYE = 42.0
# Where the light comes from: the left, a little toward the viewer, above.
SUN = (-0.46, 0.34, 0.82)

BODY = (222, 44, 44)
BACK = (104, 112, 134)
COVER = (78, 84, 104)
TRACK = (38, 38, 48)
BAR = (132, 138, 154)
HUB = (150, 156, 172)
FRAME = (56, 60, 76)
GLASS = (40, 60, 94)
GLINT = (128, 172, 214)
STEEL = (150, 160, 180)
LAMP = (255, 240, 170)
AMBER = (255, 170, 24)
RUBBER = (46, 48, 60)

BAR_STEP = 0.5
BAR_WIDE = 0.2

BEAM_SIZE = (128, 64)


class Model:
    """The faces of a machine, in metres: forward, to its left, up. A face is a convex polygon of a part."""

    def __init__(self):
        """Creates an empty model."""
        self.faces = []
        self.parts = {}

    def face(self, points, color, part, plain=False):
        """Adds a face of a part. A plain face takes no light: a lamp."""
        self.faces.append((numpy.array(points, dtype=float), tuple(color), self.parts.setdefault(part, len(self.parts)
                                                                                                + 1), plain))

    def hull(self, low, high, z0, z1, color, part, top=None, sides=None):
        """Adds a box whose top may be smaller than its base: each a rectangle (front, back, left, right)."""
        corners = []
        for (f0, f1, l0, l1), z in ((low, z0), (high, z1)):
            corners.append(((f0, l0, z), (f1, l0, z), (f1, l1, z), (f0, l1, z)))
        bottom, upper = corners
        self.face(upper, top if top is not None else color, part)
        self.face(bottom, color, part)
        for i in range(4):
            j = (i + 1) % 4
            self.face((bottom[i], bottom[j], upper[j], upper[i]), sides if sides is not None else color, part)

    def box(self, f0, f1, l0, l1, z0, z1, color, part, top=None):
        """Adds a box."""
        self.hull((f0, f1, l0, l1), (f0, f1, l0, l1), z0, z1, color, part, top)

    def cylinder(self, f, l, z0, z1, radius, color, part, top=None, sides=12):
        """Adds an upright cylinder."""
        ring = [(f + radius * math.cos(math.tau * i / sides), l + radius * math.sin(math.tau * i / sides))
                for i in range(sides)]
        self.face([(a, b, z1) for a, b in ring], top if top is not None else color, part)
        for i in range(sides):
            (a0, b0), (a1, b1) = ring[i], ring[(i + 1) % sides]
            self.face(((a0, b0, z0), (a1, b1, z0), (a1, b1, z1), (a0, b0, z1)), color, part)

    def window(self, corners, part):
        """Adds a pane of glass just over a face given by its corners: lower two then upper two, and its glint."""
        corners = numpy.array(corners, dtype=float)
        middle = corners.mean(axis=0)
        normal = numpy.cross(corners[1] - corners[0], corners[3] - corners[0])
        normal /= numpy.linalg.norm(normal)
        if numpy.dot(normal, middle - numpy.array((1.0, 0.0, 2.0))) < 0.0:
            normal = -normal
        pane = middle + (corners - middle) * 0.86 + normal * 0.03

        def at(u, v):
            low = pane[0] + (pane[1] - pane[0]) * u
            high = pane[3] + (pane[2] - pane[3]) * u
            return low + (high - low) * v + normal * 0.02
        self.face(pane, GLASS, part)
        self.face((at(0.06, 0.5), at(0.46, 0.5), at(0.3, 0.92), at(0.06, 0.92)), GLINT, part, True)


def rounded(f0, f1, z0, z1, low, high, steps=5):
    """The outline of a track seen from its side: a rectangle whose lower and upper corners are rounded."""
    points = []
    for cf, cz, radius, start in ((f1 - low, z0 + low, low, -90.0), (f1 - high, z1 - high, high, 0.0),
                                  (f0 + high, z1 - high, high, 90.0), (f0 + low, z0 + low, low, 180.0)):
        for i in range(steps + 1):
            angle = math.radians(start + 90.0 * i / steps)
            points.append((cf + radius * math.cos(angle), cz + radius * math.sin(angle)))
    return points


def track(model, side, shift):
    """Adds a track, on the left (1) or on the right (-1), its bars moved by a part of their step."""
    inner, outer = 0.78 * side, 2.12 * side
    outline = rounded(-2.3, 2.3, 0.0, 0.96, 0.5, 0.36)
    part = "track" + str(side)
    along = 0.0
    for i, (a, b) in enumerate(zip(outline, outline[1:] + outline[:1])):
        length = math.hypot(b[0] - a[0], b[1] - a[1])
        # The belt is cut where a bar starts or ends, so that a bar keeps its width around the ends of the track.
        cuts = [0.0, length]
        first = math.floor((along + shift) / BAR_STEP) - 1
        for k in range(first, first + int(length / BAR_STEP) + 4):
            for edge in (k * BAR_STEP - shift, k * BAR_STEP + BAR_WIDE - shift):
                if 0.0 < edge - along < length:
                    cuts.append(edge - along)
        cuts.sort()
        for c0, c1 in zip(cuts, cuts[1:]):
            if c1 - c0 < 1e-9:
                continue
            middle = along + (c0 + c1) / 2.0 + shift
            bar = (middle % BAR_STEP) < BAR_WIDE
            p0 = (a[0] + (b[0] - a[0]) * c0 / length, a[1] + (b[1] - a[1]) * c0 / length)
            p1 = (a[0] + (b[0] - a[0]) * c1 / length, a[1] + (b[1] - a[1]) * c1 / length)
            model.face(((p0[0], inner, p0[1]), (p1[0], inner, p1[1]), (p1[0], outer, p1[1]), (p0[0], outer, p0[1])),
                       BAR if bar else TRACK, part)
        along += length
    for l in (inner, outer):
        model.face([(f, l, z) for f, z in outline], T.shade(TRACK, 1.25), part)
    # The wheels, seen on the outer side.
    out = outer + 0.03 * side
    for f, radius in ((-1.78, 0.36), (-0.9, 0.3), (0.0, 0.3), (0.9, 0.3), (1.78, 0.36)):
        for size, color in ((radius, HUB), (radius * 0.45, TRACK)):
            ring = [(f + size * math.cos(math.tau * k / 14), out, 0.47 + size * math.sin(math.tau * k / 14))
                    for k in range(14)]
            model.face(ring, color, part, True)
            out += 0.01 * side


def blade(model):
    """Adds the blade in front: a curved sheet of steel, grey behind, its two wings and its arms."""
    count = 6
    low, high, half = 0.06, 1.2, 2.5
    front = []
    for i in range(count + 1):
        z = low + (high - low) * i / count
        t = (z - 0.55) / 0.6
        front.append((3.02 + 0.42 * t * t, z))
    for (f0, z0), (f1, z1) in zip(front, front[1:]):
        model.face(((f0, -half, z0), (f0, half, z0), (f1, half, z1), (f1, -half, z1)), STEEL, "blade")
        model.face(((f0 - 0.14, -half, z0), (f0 - 0.14, half, z0), (f1 - 0.14, half, z1), (f1 - 0.14, -half, z1)),
                   BACK, "blade")
        for l in (-half, half):
            model.face(((f0, l, z0), (f1, l, z1), (f1 - 0.14, l, z1), (f0 - 0.14, l, z0)), BACK, "blade")
    top = front[-1]
    model.face(((top[0], -half, top[1]), (top[0], half, top[1]), (top[0] - 0.14, half, top[1]),
                (top[0] - 0.14, -half, top[1])), STEEL, "blade")
    for side in (-1.0, 1.0):
        model.hull((2.95, 3.62, side * half, side * (half + 0.12)), (3.1, 3.74, side * half, side * (half + 0.12)),
                   low, high, STEEL, "blade")
        model.box(1.9, 2.95, side * 0.45 - 0.13, side * 0.45 + 0.13, 0.5, 0.8, FRAME, "arms")
    model.box(2.6, 2.95, -1.5, 1.5, 0.42, 0.88, FRAME, "arms")


def tiller(model):
    """Adds what the machine pulls: the tiller under its dark cover, and the finisher which combs the snow."""
    half = 2.55
    outline = ((-3.2, 0.14), (-3.2, 0.52), (-3.36, 0.74), (-3.74, 0.74), (-3.98, 0.5), (-3.98, 0.14))
    for (f0, z0), (f1, z1) in zip(outline, outline[1:]):
        model.face(((f0, -half, z0), (f0, half, z0), (f1, half, z1), (f1, -half, z1)), COVER, "tiller")
    for l in (-half, half):
        model.face([(f, l, z) for f, z in outline], FRAME, "tiller")
    for side in (-1.0, 1.0):
        model.box(-3.25, -2.3, side * 0.5 - 0.12, side * 0.5 + 0.12, 0.5, 0.78, FRAME, "hitch")
    model.box(-3.3, -3.0, -1.2, 1.2, 0.5, 0.9, FRAME, "hitch")
    # The finisher: a mat of rubber in several flaps, which trails on the snow.
    flaps = 5
    wide = 2.0 * (half + 0.08) / flaps
    for i in range(flaps):
        l0 = -half - 0.08 + i * wide
        model.hull((-4.4, -3.94, l0 + 0.03, l0 + wide - 0.03), (-4.36, -3.94, l0 + 0.03, l0 + wide - 0.03), 0.02,
                   0.16, RUBBER, "finisher", top=T.shade(RUBBER, 1.2))


def groomer(shift):
    """The model of the machine, the bars of its tracks moved by a part of their step."""
    model = Model()
    for side in (-1, 1):
        track(model, side, shift)
    model.box(-2.15, 2.15, -0.8, 0.8, 0.42, 1.02, FRAME, "frame")
    blade(model)
    tiller(model)
    # The deck over the tracks and the cover of the engine behind the cab.
    model.hull((-2.5, 0.1, -1.5, 1.5), (-2.42, 0.1, -1.42, 1.42), 1.0, 1.42, BODY, "deck")
    model.hull((-2.25, -0.1, -1.0, 1.0), (-2.05, -0.1, -0.9, 0.9), 1.42, 1.98, BODY, "engine")
    for i in range(4):
        model.box(-1.86 + i * 0.36, -1.66 + i * 0.36, -0.62, 0.62, 1.98, 2.0, FRAME, "engine")
    model.cylinder(-0.42, -1.18, 1.42, 2.5, 0.12, FRAME, "exhaust", top=(24, 24, 30), sides=8)
    # The cab: red under its glass, the glass leaning in, a red roof which overhangs it.
    model.hull((0.0, 2.1, -1.22, 1.22), (0.0, 2.16, -1.22, 1.22), 1.0, 1.58, BODY, "cab")
    low = (0.04, 2.14, -1.2, 1.2)
    high = (0.2, 1.8, -1.04, 1.04)
    model.hull(low, high, 1.58, 2.56, BODY, "cab")
    for (fa, la), (fb, lb) in (((1, 2), (1, 3)), ((0, 3), (0, 2)), ((0, 2), (1, 2)), ((1, 3), (0, 3))):
        model.window(((low[fa], low[la], 1.58), (low[fb], low[lb], 1.58), (high[fb], high[lb], 2.56),
                      (high[fa], high[la], 2.56)), "glass")
    model.box(0.08, 1.98, -1.18, 1.18, 2.56, 2.74, BODY, "roof", top=T.shade(BODY, 1.08))
    for l in (-0.88, -0.36, 0.36, 0.88):
        model.box(1.98, 2.08, l - 0.17, l + 0.17, 2.5, 2.74, FRAME, "roof")
        model.face(((2.09, l - 0.13, 2.53), (2.09, l + 0.13, 2.53), (2.09, l + 0.13, 2.71), (2.09, l - 0.13, 2.71)),
                   LAMP, "roof", True)
    for l in (-0.7, 0.7):
        model.face(((0.07, l - 0.16, 2.58), (0.07, l + 0.16, 2.58), (0.07, l + 0.16, 2.72), (0.07, l - 0.16, 2.72)),
                   LAMP, "roof", True)
        model.face(((2.18, l - 0.24, 1.14), (2.18, l + 0.24, 1.14), (2.18, l + 0.24, 1.42), (2.18, l - 0.24, 1.42)),
                   LAMP, "cab", True)
    model.cylinder(0.62, 0.6, 2.74, 2.82, 0.26, FRAME, "beacon", sides=10)
    model.cylinder(0.62, 0.6, 2.82, 3.16, 0.21, AMBER, "beacon", top=(255, 214, 110), sides=10)
    return model


def paint(model, heading):
    """Paints a model turned to a heading, in degrees clockwise on the picture from the right: straight RGBA floats."""
    size = CELL * SCALE
    angle = math.radians(heading)
    eye = math.radians(EYE)
    # From the machine to the ground of the picture: x to the right, y toward the viewer, z up.
    turn = numpy.array(((math.cos(angle), math.sin(angle), 0.0), (math.sin(angle), -math.cos(angle), 0.0),
                        (0.0, 0.0, 1.0)))
    sun = numpy.array(SUN) / numpy.linalg.norm(SUN)
    toward = numpy.array((0.0, math.cos(eye), math.sin(eye)))
    depth = numpy.full((size, size), -1e9)
    color = numpy.zeros((size, size, 3))
    part = numpy.zeros((size, size), dtype=numpy.int32)
    ground = numpy.zeros((size, size), dtype=bool)
    unit = METRE * SCALE

    def project(points):
        return numpy.stack((ORIGIN[0] * SCALE + points[:, 0] * unit,
                            ORIGIN[1] * SCALE + (points[:, 1] * math.sin(eye) - points[:, 2] * math.cos(eye)) * unit,
                            points[:, 1] * math.cos(eye) + points[:, 2] * math.sin(eye)), axis=1)

    def triangle(a, b, c, fill, index):
        left = max(0, int(math.floor(min(a[0], b[0], c[0]))))
        right = min(size, int(math.ceil(max(a[0], b[0], c[0]))) + 1)
        top = max(0, int(math.floor(min(a[1], b[1], c[1]))))
        bottom = min(size, int(math.ceil(max(a[1], b[1], c[1]))) + 1)
        area = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1])
        if right <= left or bottom <= top or abs(area) < 1e-9:
            return
        ys, xs = numpy.mgrid[top:bottom, left:right]
        xs = xs + 0.5
        ys = ys + 0.5
        w0 = ((b[0] - xs) * (c[1] - ys) - (c[0] - xs) * (b[1] - ys)) / area
        w1 = ((c[0] - xs) * (a[1] - ys) - (a[0] - xs) * (c[1] - ys)) / area
        w2 = 1.0 - w0 - w1
        inside = (w0 >= 0.0) & (w1 >= 0.0) & (w2 >= 0.0)
        if index is None:
            ground[top:bottom, left:right] |= inside
            return
        far = w0 * a[2] + w1 * b[2] + w2 * c[2]
        seen = inside & (far > depth[top:bottom, left:right])
        depth[top:bottom, left:right][seen] = far[seen]
        color[top:bottom, left:right][seen] = fill
        part[top:bottom, left:right][seen] = index

    for points, tone, index, plain in model.faces:
        world = points @ turn
        normal = numpy.cross(world[1] - world[0], world[2] - world[0])
        length = numpy.linalg.norm(normal)
        if length < 1e-12:
            continue
        normal /= length
        if numpy.dot(normal, toward) < 0.0:
            normal = -normal
        factor = 1.0 if plain else 0.6 + 0.52 * max(0.0, float(numpy.dot(normal, sun)))
        fill = numpy.minimum(255.0, numpy.array(tone) * factor)
        flat = project(world)
        low = world.copy()
        low[:, 2] = 0.0
        under = project(low)
        for i in range(1, len(points) - 1):
            triangle(flat[0], flat[i], flat[i + 1], fill, index)
            triangle(under[0], under[i], under[i + 1], None, None)
    solid = part > 0
    # The ink: a line where two parts meet, a thicker one around the whole machine.
    edge = numpy.zeros((size, size), dtype=bool)
    for axis in (0, 1):
        change = numpy.diff(part, axis=axis) != 0
        if axis == 0:
            edge[1:, :] |= change
            edge[:-1, :] |= change
        else:
            edge[:, 1:] |= change
            edge[:, :-1] |= change
    edge &= solid

    def grown(mask, pixels):
        image = Image.fromarray((mask * 255).astype(numpy.uint8), "L")
        return numpy.asarray(image.filter(ImageFilter.MaxFilter(2 * int(round(pixels * SCALE)) + 1))) > 127

    inner = grown(edge, 0.25) & solid
    outline = grown(solid, 0.75)
    rgba = numpy.zeros((size, size, 4))
    rgba[..., :3] = color
    rgba[solid, 3] = 255.0
    rgba[inner, :3] = rgba[inner, :3] * 0.18 + numpy.array(INK) * 0.82
    ring = outline & ~solid
    rgba[ring, :3] = INK
    rgba[ring, 3] = 255.0
    # The soft shadow under the machine, a little to the right of it.
    soft = Image.fromarray((ground * 255).astype(numpy.uint8), "L").filter(ImageFilter.GaussianBlur(1.2 * SCALE))
    soft = numpy.roll(numpy.asarray(soft, dtype=float), (int(0.8 * SCALE), int(0.8 * SCALE)), axis=(0, 1))
    shadow = numpy.zeros((size, size, 4))
    shadow[..., :3] = SHADOW
    shadow[..., 3] = soft * 0.34
    return T.reduce(T.over(rgba, shadow), SCALE)


def sheet_groomer():
    """The sheet of the machine: a column for each heading, a row for each picture of the tracks."""
    rows = []
    for frame in range(FRAMES):
        model = groomer(frame * BAR_STEP / FRAMES)
        rows.append(numpy.concatenate([paint(model, 360.0 * heading / HEADINGS) for heading in range(HEADINGS)],
                                      axis=1))
    rgba = numpy.concatenate(rows, axis=0)
    for row in range(FRAMES):
        for column in range(HEADINGS):
            cell = rgba[row * CELL:(row + 1) * CELL, column * CELL:(column + 1) * CELL, 3]
            if max(cell[0].max(), cell[-1].max(), cell[:, 0].max(), cell[:, -1].max()) > 0.5:
                raise ValueError("the machine leaves its cell at the heading " + str(column))
    return T.to_image(T.bleed(rgba))


def picture_beam():
    """The light of the lamps on the snow: white, its alpha a soft cone from the middle of the left edge."""
    width, height = BEAM_SIZE
    factor = 4
    ys, xs = numpy.mgrid[0:height * factor, 0:width * factor]
    x = (xs + 0.5) / factor
    y = (ys + 0.5) / factor - height / 2.0
    # The cone has the width of the machine where it starts, then opens and dies away.
    half = 4.5 + 0.215 * x
    across = numpy.abs(y) / half
    cone = numpy.exp(-1.25 * across ** 3.0)
    core = numpy.exp(-(y / (3.0 + 0.08 * x)) ** 2)
    along = T.smooth(124.0, 24.0, x) * T.smooth(-5.0, 7.0, x)
    level = along * (0.6 * cone + 0.3 * core * numpy.exp(-x / 50.0))
    level *= T.smooth(0.0, 8.0, height / 2.0 - numpy.abs(y)) * T.smooth(width - 2.0, width - 20.0, x)
    rgba = numpy.empty((height * factor, width * factor, 4))
    rgba[..., :3] = 255.0
    rgba[..., 3] = numpy.clip(level, 0.0, 1.0) * 255.0
    out = rgba.reshape(height, factor, width, factor, 4).mean(axis=(1, 3))
    if max(out[0, :, 3].max(), out[-1, :, 3].max(), out[:, -1, 3].max()) > 0.5:
        raise ValueError("the beam reaches an edge")
    return T.to_image(out)


PICTURES = (
    ("groomer", "A snow groomer seen from a little above, red with black tracks, a blade, a tiller and an amber "
                "beacon: 8 headings in columns, 45 degrees apart clockwise from the right, two pictures of the "
                "running tracks in rows, cells of 96 by 96 pixels, the ground under the machine at (48, 64)",
     sheet_groomer),
    ("beam", "The cone of light of the lamps of a groomer on the snow, white with alpha, from the middle of the left "
             "edge toward the right, 128 by 64 pixels", picture_beam),
)


def provenance(folder):
    """Writes the provenance record of the folder."""
    files = {}
    for name, comment, _ in PICTURES:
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
    """Writes a contact sheet: the machines over the snow and the night, enlarged and reduced, and a beam at work."""
    snow = (240, 246, 253)
    night = (40, 56, 96)
    panels = []
    if "groomer" in images:
        image = images["groomer"]
        for color in (snow, night):
            panel = Image.new("RGBA", image.size, color + (255,))
            panel.alpha_composite(image)
            panels.append(panel)
        top = image.crop((0, 0, image.width, CELL))
        for color in (snow, night):
            panel = Image.new("RGBA", top.size, color + (255,))
            panel.alpha_composite(top)
            panels.append(panel.resize((top.width * 2, top.height * 2), Image.LANCZOS))
        for wide in (30.0, 24.0):
            factor = wide / 67.0
            size = (int(image.width * factor + 0.5), int(image.height * factor + 0.5))
            small = image.convert("RGBa").resize(size, Image.LANCZOS).convert("RGBA")
            for color in (snow, night):
                panel = Image.new("RGBA", size, color + (255,))
                panel.alpha_composite(small)
                panels.append(panel.resize((size[0] * 3, size[1] * 3), Image.NEAREST))
    if "groomer" in images and "beam" in images:
        panel = Image.new("RGB", (CELL * HEADINGS, 160), night)
        glow = numpy.zeros((panel.height, panel.width, 3))
        for column in range(HEADINGS):
            angle = 360.0 * column / HEADINGS
            beam = images["beam"].resize((96, 48), Image.LANCZOS)
            wide = Image.new("RGBA", (192, 192), (255, 255, 255, 0))
            wide.paste(beam, (96, 72))
            turned = numpy.asarray(wide.rotate(-angle, Image.BICUBIC), dtype=float)[..., 3] / 255.0
            nose = 20.0
            left = int(column * CELL + 48 + nose * math.cos(math.radians(angle))) - 96
            top = int(90 + nose * math.sin(math.radians(angle)) * 0.67) - 96
            for y in range(192):
                for x0, x1 in ((max(0, -left), min(192, panel.width - left)),):
                    if 0 <= top + y < panel.height and x1 > x0:
                        glow[top + y, left + x0:left + x1] += turned[y, x0:x1, None] * numpy.array((255.0, 236.0,
                                                                                                   190.0)) * 0.8
        base = numpy.asarray(panel, dtype=float) + glow
        panel = Image.fromarray(numpy.clip(base, 0, 255).astype(numpy.uint8), "RGB").convert("RGBA")
        dark = numpy.asarray(images["groomer"].crop((0, 0, CELL * HEADINGS, CELL)), dtype=float).copy()
        dark[..., :3] *= numpy.array((120.0, 135.0, 175.0)) / 255.0
        panel.alpha_composite(T.to_image(dark), (0, 26))
        panels.append(panel)
        for color in (snow, night):
            plate = Image.new("RGBA", (BEAM_SIZE[0] * 2, BEAM_SIZE[1] * 2), color + (255,))
            tint = images["beam"].resize(plate.size, Image.LANCZOS)
            if color == snow:
                tint = Image.merge("RGBA", (*Image.new("RGB", plate.size, (255, 150, 30)).split(), tint.split()[3]))
            plate.alpha_composite(tint)
            panels.append(plate)
    elif "beam" in images:
        plate = Image.new("RGBA", (BEAM_SIZE[0] * 2, BEAM_SIZE[1] * 2), night + (255,))
        plate.alpha_composite(images["beam"].resize(plate.size, Image.LANCZOS))
        panels.append(plate)
    width = max(panel.width for panel in panels) + 16
    height = sum(panel.height + 8 for panel in panels) + 8
    board = Image.new("RGB", (width, height), (24, 30, 46))
    top = 8
    for panel in panels:
        board.paste(panel.convert("RGB"), (8, top))
        top += panel.height + 8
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
    names = [name for name, _, _ in PICTURES]
    if only is not None and any(name not in names for name in only):
        print(__doc__)
        return 2
    os.makedirs(folder, exist_ok=True)
    images = {}
    for name, _, build in PICTURES:
        if only is None or name in only:
            images[name] = build()
            images[name].save(os.path.join(folder, name + ".png"), "PNG", optimize=True)
    if only is None:
        provenance(folder)
    if board:
        sheet(board, images)
    return 0


if __name__ == "__main__":
    sys.exit(main())
