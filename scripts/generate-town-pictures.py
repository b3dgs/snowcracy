#!/usr/bin/env python3
"""Generates the pictures of the town seen in isometric view: its buildings, its trees and rocks, and its ground.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-town-pictures.py [--only name[,name]] [--sheet contact-sheet.png]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/town/ the pictures and the provenance.json of the
folder. --only takes the names of the list below, and "ground" for the two sheets of the ground. --sheet also writes
a contact sheet of the pictures over the colours of the meadow, of the snow and of the night, outside the resources.

The view is a true 2:1 isometric one. A cell of the ground is a diamond of 192 by 96 pixels and stands for a square
of 10 metres. The columns of the town go down to the right of the picture, its rows go up to the right. A building
covers some columns and rows, its footprint:

    chalets 1x1, residence 3x2, hotel 2x2, restaurant 1x1, bar 1x1, food-shop 2x1, ski-rental 1x1, ski-school 1x1,
    car-park 2x2, garage 2x2, groomer-garage 2x1, bus-station 2x1, ice-rink 2x2, pool 2x2, church 1x1,
    lift-station 3x2, and the objects of one cell tree-1 to tree-4, rock, street-lamp-1 and street-lamp-2.

The picture of a footprint of W columns and H rows is (W + H) * 96 pixels wide. The left corner of the footprint is
at the left edge, its right corner at the right edge, and its nearest corner at the bottom edge, W * 96 pixels from
the left. The height is what the building needs, an even number. Nothing leaves the columns of the footprint, since
the game cuts a picture in vertical strips, and what touches the ground (a car park, a garden, a terrace, the soft
shadow) stays inside the diamond of the footprint. The ground shows through wherever nothing is paved.

Each name gives three files of the same size:

    NAME.png        without snow;
    NAME-snow.png   the same under fresh snow: thick rounded snow on the roofs with a few icicles, snow on the ground
                    parts, on the cars and on the trees, the walls unchanged;
    NAME-night.png  for the buildings and the street lamps only, transparent but for what gives light at night: lit
                    windows, lamps, string lights and their soft glow. The game draws it over the darkened picture.

Each building is modelled in metres as boxes, roofs, cylinders and flat details on its walls, then projected: the
perspective, the light and the shadows agree in every picture. The light comes from the upper left: a wall which
faces the lower left is lit, one which faces the lower right is in the shade, and a short soft shadow falls on the
ground to the right. Both visible sides have a door, since a road may run along either. No picture holds a letter,
and none holds a person: the game draws the people, who move, over the buildings.

A street lamp stands at the edge of its cell, 4.6 metres high, its lantern hung over the road: street-lamp-1 at x 5.0
and y 8.7 metres for a road along the columns, street-lamp-2 at x 1.3 and y 5.0 for a road along the rows. Its night
picture holds the lit lantern, its halo and a pool of warm light on the road, which fades inside the diamond.

ground.png and ground-snow.png are two sheets of the same layout, cells of 192 by 96 pixels, eight in a row. Each
cell is painted over its whole rectangle, not only its diamond: the game cuts the exact diamond, and what crosses an
edge of the diamond is the same in any two cells which may be neighbours, so they join without a seam.

    0-3    meadow, four variants which join each other in any order;
    4-19   road, 4 + mask of the sides it goes to: 1 north (up to the right), 2 east (down to the right), 4 south
           (down to the left), 8 west (up to the left). Mask 0 is a small round place;
    20     paving of a square;
    21     groomed snow of a piste, with the corduroy of the groomer.

In ground-snow.png the meadow is snow with a soft relief and a few tufts, the roads are cleared between banks of
snow, the paving is partly cleared and the piste is unchanged.

The pieces are in the manner of the piste map of the game, whose colours they take: flat illustrated shading, no
texture of a photograph, no outline. Each picture is truecolor with straight alpha, drawn four times larger than its
size and reduced, the colours weighted by their alpha, which smooths every edge.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: every choice which looks random comes from a hash of its name, and nothing reads a clock.
"""
import hashlib
import json
import math
import os
import sys

import numpy
from PIL import Image, ImageDraw, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "town")
SCRIPT = "scripts/generate-town-pictures.py"

# The cell of the ground in pixels, and its side in metres.
CELL_W = 192
CELL_H = 96
METRES = 10.0
# Pixels for a metre along a column or a row, across and down the picture, and for a metre of height: the true 2:1
# isometric view looks down by 30 degrees.
PX = CELL_W / 2.0 / METRES
PY = CELL_H / 2.0 / METRES
PZ = CELL_W / math.sqrt(2.0) / METRES * math.cos(math.radians(30.0))
# The factor of the larger drawing, and the room above the footprint in the picture before it is cut.
SCALE = 4
HEADROOM = 320

# The light on the two visible walls: the one which faces the lower left, and the one which faces the lower right.
SOUTH = 1.0
EAST = 0.76

# The colours of the houses of the piste map.
WOOD = ((146, 92, 54), (170, 116, 70), (122, 78, 50), (186, 140, 92))
PLASTER = ((238, 226, 204), (228, 208, 176), (244, 238, 226), (222, 196, 168))
GLASS = (58, 58, 74)
FRAME = (242, 234, 220)
TILE = (116, 84, 72)
FASCIA = (196, 160, 124)
CHURCH = (242, 234, 216)
IRON = (70, 60, 66)
STEEPLE = (92, 82, 98)
STONE = (232, 224, 210)
DARK_WOOD = (96, 62, 44)
# The snow, its cool side and its shade.
SNOW = (255, 255, 255)
SNOW_COOL = (220, 236, 250)
SNOW_SHADE = (178, 206, 236)
ICE = (222, 238, 252)
# The firs and the rocks.
TREE = (24, 70, 74)
TREE_LIT = (66, 118, 106)
TREE_DEEP = (16, 52, 60)
TRUNK = (74, 58, 52)
ROCK_LIGHT = (214, 198, 170)
ROCK_DARK = (98, 86, 84)
# The station of the lifts.
STATION_RED = (194, 46, 44)
STATION_GLASS = (74, 122, 156)
STATION_ROOF = (150, 154, 160)
STATION_PANEL = (206, 210, 216)
# The cars of the map, and the bright colours of the skis, the flags and the goods.
CARS = ((196, 44, 42), (42, 74, 140), (240, 240, 240), (52, 54, 62), (150, 158, 168), (222, 170, 60),
        (64, 132, 96), (232, 232, 226))
CLOTHES = ((214, 52, 48), (40, 104, 190), (246, 190, 40), (60, 160, 96), (150, 70, 170), (240, 120, 40),
           (36, 170, 180), (236, 236, 240))
# The ground under the buildings.
ASPHALT = (112, 112, 118)
PAVING = (198, 190, 176)
MEADOW = (134, 152, 88)
DECK = (176, 132, 88)
# The lights of the night.
WARM = (255, 210, 124)
WARM_DEEP = (255, 178, 84)
COOL_LIGHT = (196, 232, 255)
FIRE = (255, 150, 40)


def chance(*key):
    """A number from 0 to 1 which looks random and depends only on its key."""
    digest = hashlib.md5(repr(key).encode("utf-8")).digest()
    return int.from_bytes(digest[:6], "big") / float(1 << 48)


def between(low, high, *key):
    """A number between two bounds which depends only on its key."""
    return low + (high - low) * chance(*key)


def pick(values, *key):
    """One of the values, chosen by the key."""
    return values[int(chance(*key) * len(values)) % len(values)]


def shade(color, factor):
    """A colour made lighter or darker by a factor."""
    return tuple(min(255.0, c * factor) for c in color)


def mix(first, second, amount):
    """The colour between two others."""
    return tuple(a + (b - a) * amount for a, b in zip(first, second))


def light(nx, ny, nz):
    """The light received by a surface from its normal: 1 for the ground and for a wall facing the lower left."""
    length = math.sqrt(nx * nx + ny * ny + nz * nz)
    return 0.87 - 0.13 * ny / length - 0.11 * nx / length + 0.13 * nz / length


def smooth(low, high, value):
    """Smooth step of an array between two edges, which may be given in decreasing order."""
    t = numpy.clip((value - low) / (high - low), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def reduce(rgba, factor):
    """Reduces straight RGBA as floats by a whole factor, the colours weighted by their alpha."""
    height, width = rgba.shape[0] // factor, rgba.shape[1] // factor
    blocks = rgba.reshape(height, factor, width, factor, 4)
    alpha = blocks[..., 3:4]
    total = alpha.sum(axis=(1, 3))
    weighted = (blocks[..., :3] * alpha).sum(axis=(1, 3))
    rgb = numpy.where(total > 1e-6, weighted / numpy.maximum(total, 1e-6), 0.0)
    return numpy.concatenate((rgb, total / (factor * factor)), axis=-1)


def over(top, bottom):
    """Lays straight RGBA floats over others and returns the result."""
    a = top[..., 3:4] / 255.0
    b = bottom[..., 3:4] / 255.0
    alpha = a + b * (1.0 - a)
    rgb = (top[..., :3] * a + bottom[..., :3] * b * (1.0 - a)) / numpy.maximum(alpha, 1e-6)
    return numpy.concatenate((numpy.where(alpha > 1e-6, rgb, 0.0), alpha * 255.0), axis=-1)


def bleed(rgba, passes=2):
    """Gives the transparent pixels next to the picture the colour of their neighbours, against dark fringes."""
    out = rgba.copy()
    known = out[..., 3] > 0.5
    for _ in range(passes):
        total = numpy.zeros_like(out[..., :3])
        count = numpy.zeros(out.shape[:2])
        for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            total += numpy.roll(out[..., :3] * known[..., None], (dy, dx), axis=(0, 1))
            count += numpy.roll(known, (dy, dx), axis=(0, 1))
        grow = ~known & (count > 0)
        out[grow, :3] = total[grow] / count[grow][:, None]
        known = known | grow
    return out


def to_image(rgba):
    """The image of straight RGBA floats."""
    return Image.fromarray(numpy.clip(numpy.rint(rgba), 0, 255).astype(numpy.uint8), "RGBA")


# --- The scene ------------------------------------------------------------------------------------------------------

class Scene:
    """A footprint and what stands on it, in metres: x along the columns, y along the rows, z up."""

    def __init__(self, cols, rows, mode):
        """Creates the empty scene of a footprint, in the mode "plain", "snow" or "night"."""
        self.cols = cols
        self.rows = rows
        self.snow = mode == "snow"
        self.night = mode == "night"
        self.width = (cols + rows) * CELL_W // 2
        self.height = (cols + rows) * CELL_H // 2 + HEADROOM
        size = (self.width * SCALE, self.height * SCALE)
        self.layers = {"ground": Image.new("RGBA", size, (0, 0, 0, 0)), "main": Image.new("RGBA", size, (0, 0, 0, 0))}
        self.draws = {name: ImageDraw.Draw(image) for name, image in self.layers.items()}
        self.shadow = Image.new("L", size, 0)
        self.shadow_draw = ImageDraw.Draw(self.shadow)
        self.glows = []
        self.spots = []
        self.target = "main"
        self.base = 0.0

    def at(self, x, y, z=0.0):
        """The place of a point on the larger drawing."""
        return ((x + y) * PX * SCALE,
                (self.height - self.cols * CELL_H / 2.0 + (x - y) * PY - (z + self.base) * PZ) * SCALE)

    def paint(self, shape, bounds, color, alpha=1.0, emit=None):
        """Paints a shape, given as a function of a drawing, an offset and a fill.

        At night a shape which gives no light hides what is behind it, and one which does is painted in its light.
        """
        image = self.layers[self.target]
        draw = self.draws[self.target]
        if self.night:
            if emit is None:
                if alpha >= 0.7:
                    shape(draw, (0.0, 0.0), (0, 0, 0, 0))
                return
            color = emit[:3]
            alpha = emit[3] if len(emit) > 3 else 1.0
        rgb = tuple(int(max(0, min(255, round(c)))) for c in color[:3])
        if alpha >= 0.999:
            shape(draw, (0.0, 0.0), rgb + (255,))
            return
        left = max(0, int(math.floor(bounds[0])) - 2)
        top = max(0, int(math.floor(bounds[1])) - 2)
        right = min(image.width, int(math.ceil(bounds[2])) + 2)
        bottom = min(image.height, int(math.ceil(bounds[3])) + 2)
        if right <= left or bottom <= top:
            return
        mask = Image.new("L", (right - left, bottom - top), 0)
        shape(ImageDraw.Draw(mask), (left, top), int(round(alpha * 255)))
        tile = Image.new("RGBA", mask.size, rgb + (255,))
        tile.putalpha(mask)
        image.alpha_composite(tile, (left, top))

    def flat(self, points, color, alpha=1.0, emit=None):
        """Paints a polygon given on the larger drawing."""
        if len(points) < 3:
            return
        xs = [p[0] for p in points]
        ys = [p[1] for p in points]

        def shape(draw, offset, fill):
            draw.polygon([(x - offset[0], y - offset[1]) for x, y in points], fill=fill)
        self.paint(shape, (min(xs), min(ys), max(xs), max(ys)), color, alpha, emit)

    def poly(self, points, color, alpha=1.0, emit=None):
        """Paints a polygon given in metres."""
        self.flat([self.at(*p) for p in points], color, alpha, emit)

    def stroke(self, points, width, color, alpha=1.0, emit=None):
        """Paints a line with round ends, given on the larger drawing, its width in pixels of the picture."""
        size = max(1.0, width * SCALE)
        xs = [p[0] for p in points]
        ys = [p[1] for p in points]
        half = size / 2.0

        def shape(draw, offset, fill):
            moved = [(x - offset[0], y - offset[1]) for x, y in points]
            draw.line(moved, fill=fill, width=int(round(size)), joint="curve")
            if size >= 3.0:
                for x, y in (moved[0], moved[-1]):
                    draw.ellipse((x - half, y - half, x + half, y + half), fill=fill)
        self.paint(shape, (min(xs) - half, min(ys) - half, max(xs) + half, max(ys) + half), color, alpha, emit)

    def line(self, points, width, color, alpha=1.0, emit=None):
        """Paints a line with round ends, given in metres, its width in pixels of the picture."""
        self.stroke([self.at(*p) for p in points], width, color, alpha, emit)

    def oval(self, point, rx, ry, color, alpha=1.0, emit=None, dx=0.0, dy=0.0):
        """Paints an ellipse which faces the viewer around a point in metres, its radii and offset in pixels."""
        x, y = self.at(*point)
        x += dx * SCALE
        y += dy * SCALE
        box = (x - rx * SCALE, y - ry * SCALE, x + rx * SCALE, y + ry * SCALE)

        def shape(draw, offset, fill):
            draw.ellipse((box[0] - offset[0], box[1] - offset[1], box[2] - offset[0], box[3] - offset[1]), fill=fill)
        self.paint(shape, box, color, alpha, emit)

    def dot(self, point, radius, color, alpha=1.0, emit=None):
        """Paints a disc which faces the viewer, its radius in pixels of the picture."""
        self.oval(point, radius, radius, color, alpha, emit)

    def sprite(self, point, offsets, color, alpha=1.0, emit=None):
        """Paints a polygon which faces the viewer: offsets in pixels of the picture from a point in metres."""
        x, y = self.at(*point)
        self.flat([(x + dx * SCALE, y + dy * SCALE) for dx, dy in offsets], color, alpha, emit)

    def trace(self, point, offsets, width, color, alpha=1.0, emit=None):
        """Paints a line which faces the viewer: offsets in pixels of the picture from a point in metres."""
        x, y = self.at(*point)
        self.stroke([(x + dx * SCALE, y + dy * SCALE) for dx, dy in offsets], width, color, alpha, emit)

    def disc(self, x, y, z, radius, color, alpha=1.0, emit=None, squash=1.0, sides=40):
        """Paints a horizontal disc, in metres."""
        ring = [(x + radius * math.cos(math.tau * i / sides), y + radius * squash * math.sin(math.tau * i / sides), z)
                for i in range(sides)]
        self.poly(ring, color, alpha, emit)

    def box(self, x0, y0, z0, x1, y1, z1, color, top=None, south=None, east=None, alpha=1.0, emit=None):
        """Paints the three visible faces of a box: its top, the one facing the lower left and the lower right."""
        self.poly([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)],
                  south if south is not None else shade(color, SOUTH), alpha, emit)
        self.poly([(x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1)],
                  east if east is not None else shade(color, EAST), alpha, emit)
        self.poly([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)],
                  top if top is not None else color, alpha, emit)

    def cylinder(self, x, y, z0, z1, radius, color, top=None, steps=12, radius_top=None, alpha=1.0, emit=None):
        """Paints an upright cylinder, or a cone trunk when its top has another radius, shaded around."""
        upper = radius if radius_top is None else radius_top
        for i in range(steps):
            a0 = math.radians(-135.0 + 180.0 * i / steps)
            a1 = math.radians(-135.0 + 180.0 * (i + 1) / steps)
            middle = (a0 + a1) / 2.0
            factor = light(math.cos(middle), math.sin(middle), 0.25 if upper < radius else 0.0)
            self.poly([(x + radius * math.cos(a0), y + radius * math.sin(a0), z0),
                       (x + radius * math.cos(a1), y + radius * math.sin(a1), z0),
                       (x + upper * math.cos(a1), y + upper * math.sin(a1), z1),
                       (x + upper * math.cos(a0), y + upper * math.sin(a0), z1)],
                      shade(color, factor) if emit is None or not self.night else color, alpha, emit)
        if upper > 0.0:
            self.disc(x, y, z1, upper, top if top is not None else color, alpha, emit)

    def cast(self, x0, y0, x1, y1, height):
        """Lays on the ground the shadow of a box, which falls to the right of the picture."""
        if self.base > 0.0:
            return
        reach = min(height * 0.3, 3.2)
        self.shadow_draw.polygon([self.at(*p) for p in ((x0, y0), (x1, y0), (x1 + reach, y0 + reach),
                                                        (x1 + reach, y1 + reach), (x0 + reach, y1 + reach),
                                                        (x0, y1))], fill=255)

    def cast_round(self, x, y, radius, height):
        """Lays on the ground the shadow of something round."""
        if self.base > 0.0:
            return
        reach = min(height * 0.3, 3.2)
        steps = 6
        for i in range(steps + 1):
            cx = x + reach * i / steps
            cy = y + reach * i / steps
            r = radius * (1.0 - 0.45 * i / steps)
            ring = [self.at(cx + r * math.cos(math.tau * k / 24), cy + r * math.sin(math.tau * k / 24))
                    for k in range(24)]
            self.shadow_draw.polygon(ring, fill=255)

    def glow(self, point, radius, color=WARM, strength=0.6):
        """Adds at night a soft halo around a point in metres, its radius in pixels of the picture."""
        if self.night:
            x, y = self.at(*point)
            self.glows.append((x / SCALE, y / SCALE, radius, color, strength))

    def pool(self, x, y, radius, color=WARM, strength=0.3):
        """Adds at night a pool of light on the ground, in metres."""
        if self.night:
            px, py = self.at(x, y)
            self.glows.append((px / SCALE, py / SCALE, radius * PX * 1.3, color, strength, 0.5))

    def spot(self, x, y, radius, color=WARM, strength=0.4):
        """Adds at night a round pool of light on the ground, in metres, which fades before the edges of the cell."""
        if self.night:
            self.spots.append((x, y, radius, color, strength))

    def diamond(self):
        """The mask of the footprint on the larger drawing."""
        mask = Image.new("L", self.shadow.size, 0)
        side_x = self.cols * METRES
        side_y = self.rows * METRES
        ImageDraw.Draw(mask).polygon([self.at(0, 0), self.at(side_x, 0), self.at(side_x, side_y),
                                      self.at(0, side_y)], fill=255)
        return mask

    def finish(self):
        """The picture before it is cut, as straight RGBA floats."""
        clip = numpy.asarray(self.diamond(), dtype=float) / 255.0
        ground = numpy.asarray(self.layers["ground"], dtype=float).copy()
        ground[..., 3] *= clip
        main = numpy.asarray(self.layers["main"], dtype=float)
        if self.night:
            lights = reduce(over(main, ground), SCALE)
            alpha = lights[..., 3:4] / 255.0
            soft = to_image(numpy.concatenate((lights[..., :3] * alpha, lights[..., 3:4]), axis=-1))
            soft = numpy.asarray(soft.filter(ImageFilter.GaussianBlur(4.0)), dtype=float)
            wide = numpy.asarray(to_image(numpy.concatenate((lights[..., :3] * alpha, lights[..., 3:4]), axis=-1))
                                 .filter(ImageFilter.GaussianBlur(11.0)), dtype=float)
            soft = soft * 0.9 + wide * 0.9
            halo_alpha = numpy.clip(soft[..., 3:4], 0.0, 150.0)
            halo = numpy.concatenate((numpy.where(soft[..., 3:4] > 0.5, soft[..., :3] * 255.0
                                                  / numpy.maximum(soft[..., 3:4], 0.5), 0.0), halo_alpha), axis=-1)
            halo[..., :3] = numpy.clip(halo[..., :3], 0.0, 255.0)
            ys, xs = numpy.mgrid[0:self.height, 0:self.width]
            for glow in self.glows:
                x, y, radius, color, strength = glow[:5]
                squash = glow[5] if len(glow) > 5 else 1.0
                distance = numpy.hypot(xs + 0.5 - x, (ys + 0.5 - y) / squash) / radius
                level = strength * numpy.exp(-2.5 * distance * distance)
                level[distance > 1.6] = 0.0
                spot = numpy.empty(halo.shape)
                spot[..., :3] = color
                spot[..., 3] = level * 255.0
                halo = over(spot, halo)
            if self.spots:
                across = (xs + 0.5) / PX
                down = (ys + 0.5 - self.height + self.cols * CELL_H / 2.0) / PY
                gx = (across + down) / 2.0
                gy = (across - down) / 2.0
                edge = numpy.minimum(numpy.minimum(gx, self.cols * METRES - gx),
                                     numpy.minimum(gy, self.rows * METRES - gy))
                for x, y, radius, color, strength in self.spots:
                    distance = numpy.hypot(gx - x, gy - y) / radius
                    level = strength * numpy.exp(-2.5 * distance * distance) * smooth(0.15, 1.6, edge)
                    spot = numpy.empty(halo.shape)
                    spot[..., :3] = color
                    spot[..., 3] = level * 255.0
                    halo = over(spot, halo)
            return over(lights, halo)
        blurred = self.shadow.filter(ImageFilter.GaussianBlur(1.6 * SCALE))
        dark = numpy.asarray(blurred, dtype=float) / 255.0 * clip
        shadow = numpy.empty(ground.shape)
        shadow[..., :3] = (58, 92, 150) if self.snow else (26, 38, 52)
        shadow[..., 3] = dark * (0.30 if self.snow else 0.30) * 255.0
        return reduce(over(main, over(shadow, ground)), SCALE)


class Face:
    """A wall which faces the lower left ("south") or the lower right ("east"): u along it, v up, out of it."""

    def __init__(self, scene, x, y, z, side):
        """Creates the wall from its lower corner on the left of the picture, in metres."""
        self.scene = scene
        self.x = x
        self.y = y
        self.z = z
        self.south = side == "south"
        self.factor = SOUTH if self.south else EAST

    def at(self, u, v, out=0.0):
        """The point of the wall, in metres."""
        if self.south:
            return (self.x + u, self.y - out, self.z + v)
        return (self.x + out, self.y + u, self.z + v)

    def poly(self, points, color, out=0.0, alpha=1.0, emit=None):
        """Paints a polygon on the wall."""
        self.scene.poly([self.at(u, v, out) for u, v in points], shade(color, self.factor), alpha, emit)

    def rect(self, u0, v0, u1, v1, color, out=0.0, alpha=1.0, emit=None):
        """Paints a rectangle on the wall."""
        self.poly(((u0, v0), (u1, v0), (u1, v1), (u0, v1)), color, out, alpha, emit)

    def line(self, points, width, color, out=0.0, alpha=1.0, emit=None):
        """Paints a line on the wall, its width in pixels of the picture."""
        self.scene.line([self.at(u, v, out) for u, v in points], width, shade(color, self.factor), alpha, emit)

    def box(self, u0, v0, u1, v1, depth, color, out=0.0, **more):
        """Paints a box which stands out of the wall."""
        ax, ay, az = self.at(u0, v0, out)
        bx, by, bz = self.at(u1, v1, out + depth)
        self.scene.box(min(ax, bx), min(ay, by), az, max(ax, bx), max(ay, by), bz, color, **more)

    def planks(self, u0, v0, u1, v1, step=0.55, upright=False, alpha=0.16):
        """Paints the joints of the boards of a wooden wall."""
        if self.scene.night:
            return
        count = int(((u1 - u0) if upright else (v1 - v0)) / step)
        for i in range(1, count + 1):
            if upright:
                self.line(((u0 + i * step, v0), (u0 + i * step, v1)), 0.55, (40, 22, 12), 0.0, alpha)
            else:
                self.line(((u0, v0 + i * step), (u1, v0 + i * step)), 0.55, (40, 22, 12), 0.0, alpha)


# --- Parts of the buildings -----------------------------------------------------------------------------------------

def window(face, u, v, width=1.3, height=1.5, key=0, lit=0.55, shutters=None, flowers=False, frame=FRAME,
           glass=GLASS, bars=True, arch=False):
    """Paints a window on a wall, its middle at u and its sill at v. At night it is lit or dark by its key."""
    border = 0.14
    left = u - width / 2.0
    right = u + width / 2.0
    glowing = None
    if chance("lit", key) < lit:
        glowing = mix(WARM, WARM_DEEP, chance("tone", key))
    if shutters is not None:
        face.rect(left - border - 0.5, v - 0.05, left - border, v + height + 0.05, shutters, 0.03)
        face.rect(right + border, v - 0.05, right + border + 0.5, v + height + 0.05, shutters, 0.03)
    if arch:
        points = [(left - border, v - border)]
        points += [(u - (width / 2.0 + border) * math.cos(math.pi * i / 10.0),
                    v + height + (width / 2.0 + border) * math.sin(math.pi * i / 10.0)) for i in range(11)]
        points += [(right + border, v - border)]
        face.poly(points, frame, 0.02)
        points = [(left, v)] + [(u - width / 2.0 * math.cos(math.pi * i / 10.0),
                                 v + height + width / 2.0 * math.sin(math.pi * i / 10.0)) for i in range(11)]
        points += [(right, v)]
        face.poly(points, glass, 0.03, emit=glowing)
    else:
        face.rect(left - border, v - border, right + border, v + height + border, frame, 0.02)
        face.rect(left, v, right, v + height, glass, 0.03, emit=glowing)
    if bars:
        face.rect(u - 0.05, v, u + 0.05, v + height, frame, 0.04)
        face.rect(left, v + height * 0.56, right, v + height * 0.56 + 0.1, frame, 0.04)
    if flowers:
        planter(face, left - 0.1, right + 0.1, v - 0.32, key)


def planter(face, u0, u1, v, key):
    """Paints a flower box on a wall, or its snow."""
    scene = face.scene
    face.box(u0, v, u1, v + 0.26, 0.3, DARK_WOOD, top=SNOW if scene.snow else (70, 120, 60))
    if not scene.snow and not scene.night:
        count = max(2, int((u1 - u0) / 0.28))
        for i in range(count):
            color = pick(((220, 50, 60), (240, 110, 150), (250, 220, 70), (240, 240, 240)), "bloom", key, i)
            scene.dot(face.at(u0 + (i + 0.5) * (u1 - u0) / count, v + 0.36, 0.2), 0.95, color)


def door(face, u, width=1.2, height=2.1, color=DARK_WOOD, key=0, lamp=True, glass=False, step=True):
    """Paints a door on a wall, its middle at u, with its step and its lamp."""
    scene = face.scene
    left = u - width / 2.0
    right = u + width / 2.0
    if step:
        face.box(left - 0.3, -0.02, right + 0.3, 0.16, 0.7, (188, 180, 168), top=SNOW_COOL if scene.snow else None)
    face.rect(left - 0.14, 0.0, right + 0.14, height + 0.14, FRAME, 0.02)
    if glass:
        face.rect(left, 0.0, right, height, GLASS, 0.03, emit=mix(WARM, WARM_DEEP, 0.3))
        face.rect(u - 0.05, 0.0, u + 0.05, height, FRAME, 0.04)
    else:
        face.rect(left, 0.0, right, height, color, 0.03)
        face.rect(left + 0.22, height * 0.58, right - 0.22, height - 0.25, GLASS, 0.04,
                  emit=mix(WARM, WARM_DEEP, 0.5))
        face.rect(right - 0.3, height * 0.42, right - 0.18, height * 0.5, (226, 196, 110), 0.04)
    if lamp:
        spot = face.at(right + 0.5, height + 0.1, 0.25)
        scene.dot(spot, 1.3, (250, 236, 190), emit=(255, 236, 180))
        scene.glow(spot, 13.0, WARM, 0.55)
        ground = face.at(u, 0.0, 1.4)
        scene.pool(ground[0], ground[1], 2.0, WARM, 0.26)


def balcony(face, u0, u1, v, depth=1.1, rail=1.0, color=WOOD[0], key=0, flowers=False, slats=True):
    """Paints a wooden balcony which stands out of a wall, its floor at v."""
    scene = face.scene
    if not scene.night:
        face.rect(u0, v - 0.55, u1, v - 0.12, (20, 14, 20), 0.01, 0.22)
    face.box(u0, v - 0.14, u1, v, depth, DARK_WOOD, top=SNOW if scene.snow else None)
    face.box(u0, v, u1, v + rail, 0.12, color, out=depth - 0.12, top=SNOW if scene.snow else shade(color, 1.18))
    front = Face(scene, *face.at(u0, v, depth), "south" if face.south else "east")
    if slats and not scene.night:
        count = int((u1 - u0) / 0.42)
        for i in range(1, count):
            front.line(((i * (u1 - u0) / count, 0.06), (i * (u1 - u0) / count, rail - 0.12)), 0.6, (50, 28, 16),
                       0.01, 0.32)
    front.rect(0.0, rail - 0.13, u1 - u0, rail, shade(color, 1.2), 0.01)
    if scene.snow:
        scene.line([face.at(u0 + 0.05, v + rail + 0.05, depth - 0.06), face.at(u1 - 0.05, v + rail + 0.05,
                                                                                depth - 0.06)], 1.6, SNOW)
    elif flowers and not scene.night:
        count = int((u1 - u0) / 0.5)
        for i in range(count):
            if chance("geranium", key, i) < 0.7:
                tone = pick(((220, 50, 60), (236, 80, 110), (250, 250, 250)), "petal", key, i)
                scene.dot(face.at(u0 + (i + 0.5) * (u1 - u0) / count, v + rail + 0.08, depth), 1.0, tone)


def gable(scene, x0, y0, x1, y1, eave, rise, axis, wall=None, over=0.7, tile=TILE, edge=FASCIA, thick=0.24,
          far_eave=None, far_ridge=None, key=0, decorate=None, icicles=True, boards=True, snow=0.4):
    """Paints a roof with two slopes over a rectangle of walls, and the visible triangle of wall under it.

    The ridge runs along x and the triangle faces the lower right with the axis "x", along y and the triangle faces
    the lower left with the axis "y". far_eave and far_ridge end the eaves and the ridge elsewhere than at the far
    wall, where the roof runs into another one.
    """
    if axis == "x":
        near, far, front, back, along, across = x1, x0, y0, y1, 1.0, -1.0
        end_light, eave_light = EAST, SOUTH

        def point(a, b, z):
            return (a, b, z)

        def facing(b, z):
            return light(0.0, b, z)
    else:
        near, far, front, back, along, across = y0, y1, x1, x0, -1.0, 1.0
        end_light, eave_light = SOUTH, EAST

        def point(a, b, z):
            return (b, a, z)

        def facing(b, z):
            return light(b, 0.0, z)
    half = abs(back - front) / 2.0
    slope = rise / half
    middle = (front + back) / 2.0
    verge = near + along * over
    end_eave = far - along * over if far_eave is None else far_eave
    end_ridge = far - along * over if far_ridge is None else far_ridge
    low_front = front + across * over
    low_back = back - across * over
    low = eave - over * slope
    top = eave + rise
    lift = snow if scene.snow else 0.0
    inward = 1.0 if middle > front else -1.0
    if wall is not None:
        scene.poly([point(near, front, eave), point(near, back, eave), point(near, middle, top)],
                   shade(wall, end_light))
        if boards and not scene.night:
            count = int(2.0 * half / 0.5)
            for i in range(1, count):
                b = front + inward * i * 0.5
                scene.line([point(near, b, eave), point(near, b, eave + (half - abs(b - middle)) * slope)], 0.55,
                           (40, 22, 12), 0.13)
        if decorate is not None:
            decorate()
        if not scene.night:
            drop = 0.5
            scene.poly([point(near, front, eave), point(near, middle, top), point(near, back, eave),
                        point(near, back - inward * drop / slope, eave), point(near, middle, top - drop),
                        point(near, front + inward * drop / slope, eave)], (20, 14, 20), 0.2)
    front_color = shade(tile, facing(across, 1.0 / slope) * 1.02)
    back_color = shade(tile, facing(-across, 1.0 / slope) * 0.9)
    if scene.snow:
        front_color = mix(SNOW, SNOW_COOL, 0.0 if eave_light == SOUTH else 0.75)
        back_color = mix(SNOW, SNOW_COOL, 0.9 if eave_light == SOUTH else 0.2)
    # The wood under the slopes, seen at the verge and at the eave.
    scene.poly([point(verge, low_front, low), point(verge, middle, top), point(verge, middle, top - thick),
                point(verge, low_front, low - thick)], shade(edge, end_light))
    scene.poly([point(verge, middle, top), point(verge, low_back, low), point(verge, low_back, low - thick),
                point(verge, middle, top - thick)], shade(edge, end_light * 0.92))
    scene.poly([point(end_eave, low_front, low), point(verge, low_front, low), point(verge, low_front, low - thick),
                point(end_eave, low_front, low - thick)], shade(edge, eave_light))
    if scene.snow:
        band = shade(SNOW_SHADE, 1.0 if end_light == SOUTH else 0.94)
        scene.poly([point(verge, low_front, low), point(verge, middle, top), point(verge, middle, top + lift),
                    point(verge, low_front, low + lift)], band)
        scene.poly([point(verge, middle, top), point(verge, low_back, low), point(verge, low_back, low + lift),
                    point(verge, middle, top + lift)], band)
        band = shade(SNOW_SHADE, 1.04 if eave_light == SOUTH else 0.94)
        scene.line([point(end_eave, low_front, low + lift * 0.5), point(verge, low_front, low + lift * 0.5)],
                   lift * PZ * 1.25, band)
    scene.poly([point(end_ridge, middle, top + lift), point(verge, middle, top + lift),
                point(verge, low_back, low + lift), point(end_eave, low_back, low + lift)], back_color)
    scene.poly([point(end_eave, low_front, low + lift), point(verge, low_front, low + lift),
                point(verge, middle, top + lift), point(end_ridge, middle, top + lift)], front_color)
    if scene.snow:
        scene.line([point(end_eave, low_front, low + lift), point(verge, low_front, low + lift)], 1.7, front_color)
        scene.line([point(verge, low_front, low + lift), point(verge, middle, top + lift),
                    point(verge, low_back, low + lift)], 1.5, SNOW)
        if icicles:
            length = abs(verge - end_eave)
            count = int(length / 0.55)
            for i in range(1, count):
                if chance("icicle", key, axis, i) < 0.34:
                    a = end_eave + (verge - end_eave) * i / count
                    drop = between(0.35, 0.95, "drop", key, axis, i)
                    scene.poly([point(a - 0.09, low_front, low - 0.02), point(a + 0.09, low_front, low - 0.02),
                                point(a, low_front, low - drop)], ICE)
    elif not scene.night:
        scene.line([point(end_ridge, middle, top), point(verge, middle, top)], 0.9, shade(tile, 1.22))


def chimney(scene, x, y, z0, z1, size=0.75, color=PLASTER[0]):
    """Paints a chimney through a roof."""
    scene.box(x - size / 2.0, y - size / 2.0, z0, x + size / 2.0, y + size / 2.0, z1, color)
    scene.box(x - size / 2.0 - 0.1, y - size / 2.0 - 0.1, z1, x + size / 2.0 + 0.1, y + size / 2.0 + 0.1, z1 + 0.18,
              IRON, top=SNOW if scene.snow else None)


def fir(scene, x, y, height, key, spread=0.2):
    """Paints a fir as the firs of the piste map, tiers of dark needles lit from the left, and its shadow."""
    radius = height * spread
    wide = radius * PX * math.sqrt(2.0)
    tall = height * PZ
    scene.cast_round(x, y, radius * 0.8, height * 0.55)
    base = (x, y, 0.0)
    scene.sprite(base, ((-wide * 0.09, 0.0), (wide * 0.09, 0.0), (wide * 0.07, -tall * 0.2),
                        (-wide * 0.07, -tall * 0.2)), TRUNK)
    tiers = 5 if height > 6.0 else 4
    for i in range(tiers):
        start = 0.1 + 0.74 * i / tiers
        apex = 1.0 if i == tiers - 1 else min(1.0, start + 0.46)
        reach = wide * (1.0 - 0.8 * i / tiers)
        teeth = 9 if i < tiers - 2 else 7
        arc = []
        for j in range(teeth * 2 + 1):
            angle = math.pi * j / (teeth * 2)
            tooth = 1.0 if j % 2 == 0 else between(0.74, 0.84, "tooth", key, i, j)
            arc.append((reach * tooth * math.cos(angle),
                        -start * tall + reach * 0.5 * math.sin(angle) * tooth - (1.0 - tooth) * tall * 0.05))
        top = (0.0, -apex * tall)
        scene.sprite(base, [top] + arc, TREE)
        scene.sprite(base, [top] + [p for p in arc if p[0] <= -reach * 0.12] + [(-reach * 0.1, arc[teeth][1])],
                     TREE_LIT)
        scene.sprite(base, [top] + [p for p in arc if p[0] >= reach * 0.42] + [(reach * 0.4, arc[teeth // 2][1])],
                     TREE_DEEP)
        if scene.snow:
            cover = 0.66
            cap = [(px * cover, top[1] + (py - top[1]) * cover) for px, py in arc]
            scene.sprite(base, [top] + cap, SNOW_COOL)
            scene.sprite(base, [top] + [p for p in cap if p[0] <= reach * 0.2] + [(reach * 0.2 * cover, cap[teeth][1])],
                         SNOW)


def bush(scene, x, y, size, key, color=(72, 120, 70)):
    """Paints a round bush, or the heap of snow which covers it."""
    scene.cast_round(x, y, size * 0.6, size * 0.6)
    body = SNOW_COOL if scene.snow else color
    bright = SNOW if scene.snow else shade(color, 1.22)
    if scene.snow:
        scene.oval((x, y, 0.1), size * PX * 0.95, size * PX * 0.36, shade(color, 0.8))
    for i, (dx, dz, r) in enumerate(((-0.35, 0.3, 0.55), (0.35, 0.28, 0.5), (0.0, 0.55, 0.6))):
        r *= between(0.9, 1.1, "bush", key, i)
        scene.dot((x + dx * size, y, dz * size + 0.2), r * size * PX, body)
        scene.oval((x + dx * size, y, dz * size + 0.2), r * size * PX * 0.62, r * size * PX * 0.58, bright,
                   dx=-r * size * PX * 0.25, dy=-r * size * PX * 0.25)


def car(scene, x, y, key, along="x", color=None):
    """Paints a small parked car, its middle at x and y, lying along the columns or the rows."""
    color = color or pick(CARS, "car", key)
    length, width = 4.0, 1.8
    nose = 1.0 if chance("nose", key) < 0.5 else -1.0
    white = SNOW if scene.snow else None
    if along == "x":
        x0, x1, y0, y1 = x - length / 2.0, x + length / 2.0, y - width / 2.0, y + width / 2.0
    else:
        x0, x1, y0, y1 = x - width / 2.0, x + width / 2.0, y - length / 2.0, y + length / 2.0
    scene.cast(x0 + 0.1, y0 + 0.1, x1 - 0.1, y1 - 0.1, 1.5)
    dark = (30, 30, 36)
    for spot in (-1.25, 1.25):
        if along == "x":
            scene.oval((x + spot, y0, 0.32), 2.9, 3.2, dark)
        else:
            scene.oval((x1, y + spot, 0.32), 2.9, 3.2, dark)
    scene.box(x0, y0, 0.3, x1, y1, 0.92, color, top=white)
    glass = (86, 112, 136)
    if along == "x":
        back = x0 + (0.45 if nose > 0 else 1.15)
        front = x1 - (1.15 if nose > 0 else 0.45)
        scene.box(back, y0 + 0.12, 0.92, front, y1 - 0.12, 1.46, color, south=glass, east=shade(glass, 0.8),
                  top=white)
        scene.poly([((back + front) / 2.0 - 0.06, y0 + 0.12, 0.92), ((back + front) / 2.0 + 0.06, y0 + 0.12, 0.92),
                    ((back + front) / 2.0 + 0.06, y0 + 0.12, 1.46), ((back + front) / 2.0 - 0.06, y0 + 0.12, 1.46)],
                   color)
        tone = (250, 240, 200) if nose > 0 else (200, 40, 40)
        for spot in (0.3, width - 0.3):
            scene.poly([(x1, y0 + spot - 0.2, 0.62), (x1, y0 + spot + 0.2, 0.62), (x1, y0 + spot + 0.2, 0.8),
                        (x1, y0 + spot - 0.2, 0.8)], tone)
    else:
        back = y0 + (0.45 if nose > 0 else 1.15)
        front = y1 - (1.15 if nose > 0 else 0.45)
        scene.box(x0 + 0.12, back, 0.92, x1 - 0.12, front, 1.46, color, south=glass, east=shade(glass, 0.8),
                  top=white)
        scene.poly([(x1 - 0.12, (back + front) / 2.0 - 0.06, 0.92), (x1 - 0.12, (back + front) / 2.0 + 0.06, 0.92),
                    (x1 - 0.12, (back + front) / 2.0 + 0.06, 1.46), (x1 - 0.12, (back + front) / 2.0 - 0.06, 1.46)],
                   shade(color, EAST))
        tone = (250, 240, 200) if nose < 0 else (200, 40, 40)
        for spot in (0.3, width - 0.3):
            scene.poly([(x0 + spot - 0.2, y0, 0.62), (x0 + spot + 0.2, y0, 0.62), (x0 + spot + 0.2, y0, 0.8),
                        (x0 + spot - 0.2, y0, 0.8)], tone)


def lamp_post(scene, x, y, height=4.2, color=WARM, strength=0.7):
    """Paints a street lamp, which glows at night."""
    scene.line([(x, y, 0.0), (x, y, height)], 1.3, IRON)
    scene.dot((x, y, height + 0.15), 2.4, (250, 240, 204), emit=(255, 240, 196))
    scene.dot((x, y, height + 0.42), 2.0, IRON if not scene.snow else SNOW)
    scene.glow((x, y, height + 0.15), 22.0, color, strength)
    scene.pool(x, y, 3.4, color, 0.34)


def street_lamp(scene, x, y, dx, dy):
    """Paints an alpine street lamp of dark iron: a post, a swan neck toward the road and a hanging warm lantern.

    The lantern hangs 0.8 metre from the post in the direction given. At night it is lit, in its halo, over a pool
    of light on the road.
    """
    tall = 4.0
    reach = 0.8
    scene.cast_round(x, y, 0.2, 2.2)
    scene.cylinder(x, y, 0.0, 0.5, 0.17, IRON, radius_top=0.11, steps=8)
    scene.cylinder(x, y, 0.5, 0.62, 0.15, IRON, steps=8)
    scene.line([(x, y, 0.5), (x, y, tall)], 1.3, IRON)
    scene.dot((x, y, 2.3), 1.0, shade(IRON, 1.25))
    # The swan neck rises over the post and comes down to the lantern, with a small scroll under it.
    neck = []
    for i in range(13):
        angle = math.pi * i / 12.0
        neck.append((x + dx * reach / 2.0 * (1.0 - math.cos(angle)), y + dy * reach / 2.0 * (1.0 - math.cos(angle)),
                     tall + 0.5 * math.sin(angle)))
    scene.line(neck, 1.1, IRON)
    scene.line([(x, y, tall - 0.75), (x + dx * 0.3, y + dy * 0.3, tall - 0.3), (x + dx * 0.12, y + dy * 0.12,
                                                                               tall - 0.08)], 0.8, IRON)
    lx, ly = x + dx * reach, y + dy * reach
    scene.line([(lx, ly, tall), (lx, ly, tall - 0.12)], 0.9, IRON)
    scene.cylinder(lx, ly, tall - 0.2, tall - 0.08, 0.27, IRON, radius_top=0.05, steps=8,
                   top=SNOW if scene.snow else None)
    if scene.snow:
        scene.oval((lx, ly, tall - 0.12), 2.7, 1.5, SNOW)
        scene.oval((x + dx * reach / 2.0, y + dy * reach / 2.0, tall + 0.5), 2.4, 1.0, SNOW, dy=-0.7)
    glass = (250, 236, 190)
    scene.cylinder(lx, ly, tall - 0.62, tall - 0.2, 0.12, glass, radius_top=0.21, steps=8, top=glass,
                   emit=(255, 238, 190))
    scene.line([(lx, ly, tall - 0.62), (lx, ly, tall - 0.7)], 1.0, IRON)
    scene.glow((lx, ly, tall - 0.4), 20.0, WARM, 0.75)
    scene.spot(lx + dx * 1.5, ly + dy * 1.5, 3.3, WARM, 0.5)


def scene_street_lamp(x, y, dx, dy):
    """The scene of a street lamp alone on its cell, at a place and turned toward the road."""
    def build(scene):
        street_lamp(scene, x, y, dx, dy)
    return build


def boulder(scene, x, y, rx, ry, height, key):
    """Paints a boulder as a few flat facets, each lit by its slope."""
    sides = 7
    scene.cast_round(x, y, (rx + ry) * 0.45, height * 0.8)
    low = []
    high = []
    for i in range(sides):
        angle = math.tau * (i + between(-0.2, 0.2, "low", key, i)) / sides
        r = between(0.84, 1.12, "reach", key, i)
        low.append((x + rx * r * math.cos(angle), y + ry * r * math.sin(angle), 0.0))
        angle = math.tau * (i + 0.5 + between(-0.2, 0.2, "high", key, i)) / sides
        r = between(0.5, 0.72, "top", key, i)
        high.append((x + rx * r * math.cos(angle), y + ry * r * math.sin(angle),
                     height * between(0.62, 0.9, "rise", key, i)))
    peak = (x + rx * between(-0.15, 0.15, "px", key), y + ry * between(-0.15, 0.15, "py", key), height)
    faces = []
    for i in range(sides):
        j = (i + 1) % sides
        faces.append((low[i], low[j], high[i]))
        faces.append((low[j], high[j], high[i]))
        faces.append((high[i], high[j], peak))
    drawn = []
    for a, b, c in faces:
        ux, uy, uz = b[0] - a[0], b[1] - a[1], b[2] - a[2]
        vx, vy, vz = c[0] - a[0], c[1] - a[1], c[2] - a[2]
        nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
        if 0.612 * nx - 0.612 * ny + 0.5 * nz <= 0.0:
            continue
        length = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
        depth = sum(p[0] - p[1] + p[2] for p in (a, b, c))
        level = (light(nx, ny, nz) - 0.72) / 0.36
        color = mix(ROCK_DARK, ROCK_LIGHT, max(0.0, min(1.0, level)) ** 0.8)
        if scene.snow and nz / length > 0.62:
            color = mix(SNOW_COOL, SNOW, max(0.0, min(1.0, level)))
        drawn.append((depth, (a, b, c), color))
    for _, points, color in sorted(drawn, key=lambda item: item[0]):
        scene.poly(points, color)


def fence(scene, points, height=0.8, color=(170, 130, 92)):
    """Paints a low wooden fence along a line on the ground."""
    for (ax, ay), (bx, by) in zip(points, points[1:]):
        length = math.hypot(bx - ax, by - ay)
        count = max(1, int(length / 1.1))
        for level in (0.35, 0.68):
            scene.line([(ax, ay, height * level), (bx, by, height * level)], 0.9, color)
        for i in range(count + 1):
            px = ax + (bx - ax) * i / count
            py = ay + (by - ay) * i / count
            scene.line([(px, py, 0.0), (px, py, height)], 1.3, shade(color, 0.86))
            if scene.snow:
                scene.dot((px, py, height + 0.05), 1.3, SNOW)


def stones(scene, points, size=0.42, color=(206, 198, 184)):
    """Paints stepping stones on the ground, or their snow."""
    scene.target = "ground"
    for i, (x, y) in enumerate(points):
        scene.disc(x, y, 0.0, size * (1.0 if i % 2 else 0.86), SNOW_COOL if scene.snow else color,
                   0.9 if scene.snow else 1.0)
    scene.target = "main"


# --- More parts -----------------------------------------------------------------------------------------------------

def floor(scene, points, color, alpha=1.0, emit=None):
    """Paints a polygon flat on the ground, under the shadows."""
    scene.target = "ground"
    scene.poly([(x, y, 0.0) for x, y in points], color, alpha, emit)
    scene.target = "main"


def floor_line(scene, points, width, color, alpha=1.0):
    """Paints a line flat on the ground, under the shadows."""
    scene.target = "ground"
    scene.line([(x, y, 0.0) for x, y in points], width, color, alpha)
    scene.target = "main"


def rounded(x0, y0, x1, y1, radius, steps=6):
    """The outline of a rectangle with round corners, turning from the lower left toward the lower right."""
    points = []
    for cx, cy, start in ((x1 - radius, y0 + radius, -90.0), (x1 - radius, y1 - radius, 0.0),
                          (x0 + radius, y1 - radius, 90.0), (x0 + radius, y0 + radius, 180.0)):
        for i in range(steps + 1):
            angle = math.radians(start + 90.0 * i / steps)
            points.append((cx + radius * math.cos(angle), cy + radius * math.sin(angle)))
    return points


def curtain(scene, points, z0, z1, color, front, alpha=1.0, emit=None):
    """Paints an upright band along a closed outline: its part which faces the viewer, or the inside of the rest."""
    for i, (ax, ay) in enumerate(points):
        bx, by = points[(i + 1) % len(points)]
        nx, ny = by - ay, ax - bx
        if (nx - ny > 0.0) != front:
            continue
        factor = light(nx, ny, 0.0) if front else light(-nx, -ny, 0.0)
        scene.poly([(ax, ay, z0), (bx, by, z0), (bx, by, z1), (ax, ay, z1)], shade(color, factor), alpha, emit)


def storeys(face, places, levels, key, width=1.2, height=1.5, **more):
    """Paints the windows of several floors of a wall."""
    for level, v in enumerate(levels):
        for i, u in enumerate(places):
            window(face, u, v, width, height, (key, level, i), **more)


def awning(face, u0, u1, v, depth, drop, colors, stripes=None):
    """Paints a striped awning over a wall, which slopes down from it."""
    scene = face.scene
    count = stripes or max(2, int((u1 - u0) / 0.6))
    for i in range(count):
        a = u0 + (u1 - u0) * i / count
        b = u0 + (u1 - u0) * (i + 1) / count
        color = SNOW if scene.snow else colors[i % len(colors)]
        scene.poly([face.at(a, v, 0.0), face.at(b, v, 0.0), face.at(b, v - drop, depth), face.at(a, v - drop, depth)],
                   shade(color, 1.0 if face.south else 0.9))
        tone = colors[i % len(colors)]
        scene.poly([face.at(a, v - drop, depth), face.at(b, v - drop, depth), face.at(b, v - drop - 0.3, depth),
                    face.at(a, v - drop - 0.3, depth)], shade(tone, face.factor * 0.92))
    if face.south:
        scene.poly([face.at(u1, v, 0.0), face.at(u1, v - drop, depth), face.at(u1, v - drop - 0.3, depth),
                    face.at(u1, v - 0.3, 0.0)], shade(colors[0], EAST * 0.9))


def garland(scene, start, end, sag=0.6, count=9, colors=None, wire=True):
    """Paints a string of small lights between two points, which glow at night."""
    colors = colors or ((255, 214, 120), (255, 120, 90), (130, 220, 255), (160, 240, 140), (255, 180, 230))
    points = []
    for i in range(count + 1):
        t = i / count
        points.append((start[0] + (end[0] - start[0]) * t, start[1] + (end[1] - start[1]) * t,
                       start[2] + (end[2] - start[2]) * t - sag * 4.0 * t * (1.0 - t)))
    if wire and not scene.night:
        scene.line(points, 0.5, (50, 44, 48))
    for i, point in enumerate(points[1:-1]):
        color = colors[i % len(colors)]
        scene.dot(point, 1.25, color, emit=color)
        scene.glow(point, 6.0, color, 0.5)


def bunting(scene, start, end, key, sag=0.5, count=9):
    """Paints a string of small coloured flags, without a letter."""
    if scene.night:
        return
    points = []
    for i in range(count * 2 + 1):
        t = i / (count * 2.0)
        points.append((start[0] + (end[0] - start[0]) * t, start[1] + (end[1] - start[1]) * t,
                       start[2] + (end[2] - start[2]) * t - sag * 4.0 * t * (1.0 - t)))
    scene.line(points, 0.5, (60, 54, 58))
    for i in range(count):
        a, m, b = points[i * 2], points[i * 2 + 1], points[i * 2 + 2]
        scene.poly([a, b, (m[0], m[1], m[2] - 0.55)], CLOTHES[(i + int(chance(key) * 5)) % 6])


def flag(scene, x, y, z0, z1, bands, wide=10.0, tall=6.5):
    """Paints a flag of plain bands on its pole, without a letter."""
    scene.line([(x, y, z0), (x, y, z1)], 0.9, (230, 226, 220))
    scene.dot((x, y, z1 + 0.05), 1.1, (226, 190, 90))
    if scene.night:
        return
    top = (x, y, z1 - 0.1)
    step = tall / len(bands)
    for i, color in enumerate(bands):
        points = []
        for k in range(7):
            points.append((wide * k / 6.0, i * step + 1.1 * math.sin(k * 1.1) * k / 6.0))
        for k in range(6, -1, -1):
            points.append((wide * k / 6.0, (i + 1) * step + 1.1 * math.sin(k * 1.1) * k / 6.0))
        scene.sprite(top, points, color)


def parasol(scene, x, y, colors=((214, 52, 48), (250, 246, 238))):
    """Paints a parasol over a table, open in the sun, folded under the snow."""
    scene.line([(x, y, 0.0), (x, y, 2.7)], 0.9, (120, 100, 84))
    if scene.snow:
        scene.cylinder(x, y, 1.3, 2.75, 0.2, colors[0], radius_top=0.05)
        scene.dot((x, y, 2.8), 1.2, SNOW)
        return
    radius, rim, tip = 1.45, 2.2, 2.85
    parts = []
    for i in range(8):
        a0 = math.tau * i / 8.0
        a1 = math.tau * (i + 1) / 8.0
        middle = (a0 + a1) / 2.0
        parts.append((math.cos(middle) - math.sin(middle), a0, a1, middle, colors[i % 2]))
    for _, a0, a1, middle, color in sorted(parts):
        scene.poly([(x + radius * math.cos(a0), y + radius * math.sin(a0), rim),
                    (x + radius * math.cos(a1), y + radius * math.sin(a1), rim), (x, y, tip)],
                   shade(color, light(math.cos(middle), math.sin(middle), 1.6)))
    scene.dot((x, y, tip + 0.05), 0.9, (120, 100, 84))


def table(scene, x, y):
    """Paints a round table and its seats."""
    scene.cast_round(x, y, 0.7, 1.0)
    places = ((-0.95, 0.35), (0.95, -0.35), (0.3, 1.0), (-0.3, -1.0))
    order = sorted(range(4), key=lambda i: places[i][0] - places[i][1])
    for i in order[:2]:
        dx, dy = places[i]
        scene.box(x + dx - 0.22, y + dy - 0.22, 0.0, x + dx + 0.22, y + dy + 0.22, 0.45, (150, 110, 76))
    scene.line([(x, y, 0.0), (x, y, 0.72)], 1.3, (110, 90, 76))
    scene.disc(x, y, 0.74, 0.62, SNOW if scene.snow else (226, 214, 196))
    for i in order[2:]:
        dx, dy = places[i]
        scene.box(x + dx - 0.22, y + dy - 0.22, 0.0, x + dx + 0.22, y + dy + 0.22, 0.45, (150, 110, 76),
                  top=SNOW if scene.snow else None)


def barrel(scene, x, y, height=1.0, radius=0.42):
    """Paints an upright barrel."""
    scene.cast_round(x, y, radius, height)
    wood = (150, 104, 62)
    scene.cylinder(x, y, 0.0, height, radius, wood, top=SNOW if scene.snow else (184, 140, 92))
    for level in (0.22, 0.72):
        ring = [(x + (radius + 0.01) * math.cos(math.radians(a)), y + (radius + 0.01) * math.sin(math.radians(a)),
                 height * level) for a in range(-135, 46, 15)]
        scene.line(ring, 0.9, (70, 62, 64))


def crate(scene, x0, y0, x1, y1, z0, key, goods):
    """Paints a crate of fruit or vegetables."""
    scene.box(x0, y0, z0, x1, y1, z0 + 0.35, (190, 150, 100), top=SNOW if scene.snow else shade(goods, 0.8))
    if scene.snow or scene.night:
        return
    nx = max(2, int((x1 - x0) / 0.24))
    ny = max(2, int((y1 - y0) / 0.24))
    for i in range(nx):
        for j in range(ny):
            scene.dot((x0 + (i + 0.5) * (x1 - x0) / nx, y0 + (j + 0.5) * (y1 - y0) / ny, z0 + 0.4), 1.15,
                      shade(goods, between(0.9, 1.12, "fruit", key, i, j)))


def skis(scene, x, y, key, lean=(0.0, 0.35), count=4, boards=False):
    """Paints skis or snowboards which stand against something."""
    for i in range(count):
        color = pick(CLOTHES, "ski", key, i)
        px = x + i * (0.34 if boards else 0.22) * (1.0 if lean[1] else 0.0)
        py = y + i * (0.34 if boards else 0.22) * (1.0 if lean[0] else 0.0)
        tall = between(1.25, 1.5, "board", key, i) if boards else between(1.55, 1.9, "tall", key, i)
        scene.line([(px, py, 0.02), (px + lean[0], py + lean[1], tall)], 2.6 if boards else 1.15, color)
        if not boards:
            scene.line([(px + lean[0], py + lean[1], tall), (px + lean[0] * 1.3, py + lean[1] * 1.3 - 0.05,
                                                            tall + 0.12)], 1.15, color)


def plaque(scene, point, radius, color, rim=(246, 240, 228)):
    """Paints a round sign which faces the viewer, and returns nothing: its pictogram is drawn over it."""
    scene.dot(point, radius + 1.2, rim)
    scene.dot(point, radius, color)


def steam(scene, x, y, z, key, count=7, spread=1.2, rise=3.0, size=7.0):
    """Paints soft puffs of steam which rise."""
    if scene.night:
        return
    for i in range(count):
        t = i / max(1.0, count - 1.0)
        px = x + between(-spread, spread, "sx", key, i) * (0.4 + t)
        py = y + between(-spread, spread, "sy", key, i) * (0.4 + t)
        scene.oval((px, py, z + rise * t), size * (0.6 + 0.7 * t), size * (0.5 + 0.5 * t), (255, 255, 255),
                   0.34 * (1.0 - 0.55 * t))


def coach(scene, x0, y0, stripe, key):
    """Paints a coach which lies along the columns, its front toward the lower right."""
    x1, y1 = x0 + 9.0, y0 + 2.5
    scene.cast(x0, y0, x1, y1, 3.0)
    for spot in (1.6, 2.5, 7.2):
        scene.oval((x0 + spot, y0, 0.45), 4.2, 4.8, (28, 28, 34))
    body = (244, 244, 240)
    scene.box(x0, y0, 0.45, x1, y1, 3.2, body, top=SNOW if scene.snow else (226, 228, 230))
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    south.rect(0.0, 0.45, 9.0, 1.15, stripe, 0.01)
    south.rect(0.0, 1.15, 9.0, 1.3, shade(stripe, 1.35), 0.01)
    lit = (255, 236, 190, 0.85)
    south.rect(0.35, 1.75, 8.7, 2.8, (52, 62, 84), 0.02, emit=lit if chance("coach", key) < 0.5 else None)
    for i in range(1, 7):
        south.rect(0.35 + i * 1.2 - 0.05, 1.75, 0.35 + i * 1.2 + 0.05, 2.8, body, 0.03)
    south.rect(7.75, 0.6, 8.55, 2.75, (52, 62, 84), 0.03)
    east.rect(0.0, 0.45, 2.5, 1.15, stripe, 0.01)
    east.rect(0.15, 1.45, 2.35, 2.9, (60, 74, 98), 0.02)
    for u in (0.4, 2.1):
        east.rect(u - 0.22, 0.7, u + 0.22, 0.95, (252, 244, 200), 0.03, emit=(255, 244, 200))
    if not scene.snow:
        scene.box(x0 + 2.5, y0 + 0.5, 3.2, x0 + 5.0, y1 - 0.5, 3.4, (206, 208, 212))


def gondola_cabin(face, u, v, color, out=0.0, alpha=1.0):
    """Paints the cabin of a gondola lift on the plane of a wall: a round body, its glass, its hanger."""
    wide, tall = 2.3, 2.5
    body = []
    for i in range(24):
        angle = math.tau * i / 24.0
        cx = math.cos(angle)
        sy = math.sin(angle)
        body.append((u + wide / 2.0 * (abs(cx) ** 0.6) * (1 if cx >= 0 else -1),
                     v + tall / 2.0 + tall / 2.0 * (abs(sy) ** 0.6) * (1 if sy >= 0 else -1)))
    face.rect(u - 0.08, v + tall, u + 0.08, v + tall + 1.0, (70, 74, 84), out, alpha)
    face.poly(body, color, out, alpha)
    face.rect(u - wide * 0.38, v + tall * 0.45, u + wide * 0.38, v + tall * 0.84, (150, 196, 222), out + 0.02, alpha,
              emit=(255, 240, 200, 0.9))
    face.rect(u - 0.05, v + tall * 0.45, u + 0.05, v + tall * 0.84, color, out + 0.03, alpha)


# --- The buildings --------------------------------------------------------------------------------------------------

def scene_chalets(scene):
    """A cosy wooden chalet over a stone floor, its balcony, its small garden."""
    x0, y0, x1, y1 = 2.5, 3.3, 8.7, 9.5
    level, eave = 2.6, 5.1
    wood = WOOD[0]
    green = (60, 104, 76)
    scene.cast(x0, y0, x1, y1, 6.0)
    stones(scene, [(4.0, 2.6), (3.9, 1.9), (4.1, 1.2), (3.9, 0.5), (9.4, 8.2), (9.9, 8.3)])
    fir(scene, 1.5, 8.4, 5.4, "chalet-fir")
    scene.box(x0, y0, 0.0, x1, y1, level, STONE)
    scene.box(x0, y0, level, x1, y1, eave, wood)
    east = Face(scene, x1, y0, 0.0, "east")
    south = Face(scene, x0, y0, 0.0, "south")
    east.planks(0.0, level, y1 - y0, eave)
    south.planks(0.0, level, x1 - x0, eave)
    for i, u in enumerate((1.3, 3.1)):
        window(east, u, 0.9, 1.05, 1.3, ("chalet", "e0", i), shutters=green)
    door(east, 4.9, key="chalet-east")
    for i, u in enumerate((1.3, 3.1, 4.9)):
        window(east, u, level + 0.75, 1.05, 1.3, ("chalet", "e1", i), shutters=green, flowers=i != 1)
    door(south, 1.5, key="chalet-south")
    window(south, 4.3, 0.9, 1.4, 1.3, ("chalet", "s0"), shutters=green, flowers=True)
    for i, u in enumerate((1.5, 4.5)):
        window(south, u, level + 0.3, 1.2, 1.85, ("chalet", "s1", i), lit=0.8)
    balcony(south, -0.2, x1 - x0 + 0.2, level + 0.1, key="chalet", flowers=True)

    def attic():
        window(south, (x1 - x0) / 2.0, eave + 0.5, 1.0, 1.0, ("chalet", "attic"), lit=0.4)
    gable(scene, x0, y0, x1, y1, eave, 2.3, "y", wall=wood, key="chalet", decorate=attic, over=0.6)
    chimney(scene, 7.2, 7.4, 5.9, 7.8)
    # The garden: a fence, a bench, a pile of logs, a bush and flowers.
    fence(scene, [(0.8, 2.9), (0.8, 0.6), (3.0, 0.6)])
    fence(scene, [(5.0, 0.6), (9.5, 0.6), (9.5, 2.6)])
    scene.box(5.5, 2.75, 0.0, 7.3, 3.15, 0.45, (150, 104, 66), top=SNOW if scene.snow else None)
    for i in range(6):
        for j in range(3 - i % 2):
            spot = (6.6 + i * 0.36 + (j % 2) * 0.1, 1.3, 0.22 + j * 0.4)
            scene.dot(spot, 2.1, pick(((190, 150, 104), (170, 126, 84), (204, 168, 120)), "log", i, j))
            scene.dot(spot, 0.8, (120, 84, 56))
    if scene.snow:
        scene.line([(6.5, 1.3, 1.28), (8.5, 1.3, 1.28)], 2.4, SNOW)
    bush(scene, 1.9, 1.7, 0.8, "chalet-bush")
    if not scene.snow and not scene.night:
        for i in range(16):
            px = between(1.2, 3.2, "fx", i)
            py = between(0.9, 2.8, "fy", i)
            if math.hypot(px - 1.9, py - 1.7) > 0.8:
                scene.dot((px, py, 0.12), 1.0, pick(((250, 230, 90), (250, 250, 250), (236, 110, 150)), "f", i))


def scene_church(scene):
    """The church of the piste map: a white nave under a brown roof and a tall tower under a grey steeple."""
    cool = (176, 206, 226)
    pale = (200, 196, 190)
    stained = (70, 84, 120)
    x0, y0, x1, y1 = 3.6, 3.9, 8.6, 9.4
    eave = 5.4
    scene.cast(x0, y0, x1, y1, 7.0)
    scene.cast(1.8, 1.5, 4.6, 4.3, 10.0)
    stones(scene, [(3.2, 0.9), (3.2, 0.3), (9.2, 6.65), (9.7, 6.65)])
    scene.box(x0, y0, 0.0, x1, y1, eave, CHURCH, east=cool)
    scene.box(x0, y0, 0.0, x1 + 0.06, y1, 0.7, STONE, east=shade(cool, 0.92), top=CHURCH)
    east = Face(scene, x1, y0, 0.0, "east")
    for i, u in enumerate((1.1, 2.75, 4.4)):
        if i == 1:
            door(east, u, 1.1, 2.0, key="church-side")
        else:
            window(east, u, 1.7, 0.9, 1.9, ("church", i), lit=1.0, arch=True, bars=False, frame=pale, glass=stained)
    south = Face(scene, x0, y0, 0.0, "south")
    window(south, 3.4, 2.2, 0.9, 1.8, ("church", "s"), lit=1.0, arch=True, bars=False, frame=pale, glass=stained)

    def rose():
        spot = (x0 + (x1 - x0) / 2.0 + 0.9, y0 - 0.03, eave + 0.5)
        scene.dot(spot, 4.2, pale)
        scene.dot(spot, 3.1, stained, emit=WARM)
    gable(scene, x0, y0, x1, y1, eave, 3.3, "y", wall=CHURCH, key="church", boards=False, decorate=rose, over=0.5)
    # The tower, in front of the nave.
    tx0, ty0, tx1, ty1 = 1.8, 1.5, 4.6, 4.3
    tall = 13.5
    scene.box(tx0, ty0, 0.0, tx1, ty1, tall, CHURCH, east=cool)
    scene.box(tx0 - 0.08, ty0 - 0.08, 0.0, tx1 + 0.08, ty1 + 0.08, 0.8, STONE, east=shade(cool, 0.92))
    south = Face(scene, tx0, ty0, 0.0, "south")
    east = Face(scene, tx1, ty0, 0.0, "east")
    door(south, 1.4, 1.3, 2.3, key="church-door", color=(110, 72, 50))
    for face, name in ((south, "s"), (east, "e")):
        window(face, 1.4, 5.0, 0.55, 1.3, ("tower", name), lit=0.0, arch=True, bars=False, frame=(206, 200, 192),
               glass=(70, 76, 96))
        # The clock, without numbers.
        spot = face.at(1.4, 8.5, 0.03)
        scene.oval(spot, 5.6, 6.3, (88, 80, 96))
        scene.oval(spot, 4.5, 5.1, (246, 240, 226), emit=(255, 236, 190))
        if not scene.night:
            scene.trace(spot, ((0.0, 0.0), (0.0, -3.6)), 0.9, IRON)
            scene.trace(spot, ((0.0, 0.0), (2.2, 1.0)), 0.9, IRON)
        scene.glow(spot, 10.0, WARM, 0.3)
        # The louvres of the bells.
        face.rect(0.75, 10.5, 2.05, 12.5, (206, 200, 192), 0.02)
        face.rect(0.88, 10.6, 1.92, 12.4, (64, 58, 70), 0.03)
        for row in range(4):
            face.rect(0.88, 10.78 + row * 0.44, 1.92, 10.9 + row * 0.44, (150, 140, 140), 0.04)
    scene.box(tx0 - 0.25, ty0 - 0.25, tall, tx1 + 0.25, ty1 + 0.25, tall + 0.3, (120, 108, 120))
    # The steeple: a tall pyramid, lit on the left.
    cx, cy = (tx0 + tx1) / 2.0, (ty0 + ty1) / 2.0
    low = tall + 0.3
    rise = 9.6
    tip = (cx, cy, low + rise)
    a, b = tx0 - 0.3, tx1 + 0.3
    c, d = ty0 - 0.3, ty1 + 0.3
    scene.poly([(a, c, low), (b, c, low), tip], (140, 124, 132))
    scene.poly([(b, c, low), (b, d, low), tip], STEEPLE)
    if scene.snow:
        part = 0.45
        for (px, py), (qx, qy), color in (((a, c), (b, c), SNOW), ((b, c), (b, d), SNOW_COOL)):
            scene.poly([(px + (cx - px) * part, py + (cy - py) * part, low + rise * part),
                        (qx + (cx - qx) * part, qy + (cy - qy) * part, low + rise * part), tip], color)
        scene.line([(a, c, low + 0.1), (b, c, low + 0.1), (b, d, low + 0.1)], 2.2, SNOW)
    scene.line([tip, (cx, cy, tip[2] + 1.6)], 1.2, IRON)
    scene.line([(cx - 0.3, cy + 0.3, tip[2] + 1.05), (cx + 0.3, cy - 0.3, tip[2] + 1.05)], 1.2, IRON)
    scene.dot((cx, cy, tip[2] + 0.2), 1.5, (226, 190, 90))
    fir(scene, 8.8, 1.9, 5.0, "church-fir")
    bush(scene, 6.4, 2.2, 0.75, "church-bush")


def scene_trees(count):
    """The scene of a group of firs."""
    groups = {1: ((5.0, 5.0, 11.0),),
              2: ((3.8, 6.2, 9.6), (6.8, 3.8, 7.0)),
              3: ((4.4, 6.8, 10.2), (7.2, 4.8, 7.6), (3.4, 3.0, 5.6)),
              4: ((5.6, 5.6, 6.4), (3.4, 3.8, 4.0))}

    def build(scene):
        for i, (x, y, height) in enumerate(sorted(groups[count], key=lambda g: g[0] - g[1])):
            fir(scene, x, y, height, ("tree", count, i))
    return build


def scene_rock(scene):
    """A few boulders."""
    boulder(scene, 4.4, 6.2, 2.6, 2.3, 2.8, "rock-a")
    boulder(scene, 7.0, 3.9, 1.8, 1.6, 1.6, "rock-b")
    boulder(scene, 3.3, 2.8, 1.1, 1.0, 0.9, "rock-c")
    boulder(scene, 8.0, 6.9, 0.8, 0.7, 0.65, "rock-d")


def scene_residence(scene):
    """A large block of holiday flats: five floors, long wooden balconies, a wing under its own gable."""
    x0, y0, x1, y1 = 2.4, 6.6, 27.4, 17.4
    wx0, wy0, wx1 = 15.6, 3.4, 22.6
    base, step = 3.0, 2.8
    eave = base + 4 * step
    plaster = PLASTER[0]
    wood = WOOD[0]
    rail = WOOD[2]
    levels = [base + i * step + 0.75 for i in range(4)]
    scene.cast(x0, y0, x1, y1, 14.0)
    scene.cast(wx0, wy0, wx1, y0, 14.0)
    stones(scene, [(19.1, 2.6), (19.1, 1.9), (19.1, 1.2), (19.1, 0.5), (28.1, 12.0), (28.7, 12.0), (29.3, 12.0)])

    def body(ax, ay, bx, by):
        scene.box(ax, ay, 0.0, bx, by, base, STONE)
        scene.box(ax, ay, base, bx, by, eave - step, plaster)
        scene.box(ax, ay, eave - step, bx, by, eave, wood)
    body(x0, y0, x1, y1)
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    south.planks(0.0, eave - step, x1 - x0, eave)
    east.planks(0.0, eave - step, y1 - y0, eave)
    # The long side, left of the wing.
    left = (1.5, 3.9, 6.3, 8.7, 11.1)
    storeys(south, left, [0.95], "res-l0", 1.3, 1.4)
    for floor_index, v in enumerate(levels):
        storeys(south, left, [v - 0.45], ("res-l", floor_index), 1.2, 1.9, lit=0.6)
        balcony(south, 0.3, 12.6, v - 0.6, color=rail, key=("res", floor_index), flowers=floor_index % 2 == 0)
    # The wing and what is right of it.
    body(wx0, wy0, wx1, y0 + 0.1)
    wing = Face(scene, wx0, wy0, 0.0, "south")
    side = Face(scene, wx1, wy0, 0.0, "east")
    wing.planks(0.0, eave - step, wx1 - wx0, eave)
    side.planks(0.0, eave - step, y0 - wy0, eave)
    right = (22.2, 23.9)
    storeys(south, right, [0.95], "res-r0", 1.1, 1.4)
    for floor_index, v in enumerate(levels):
        storeys(side, [1.6], [v], ("res-w", floor_index), 1.0, 1.4)
        storeys(south, right, [v - 0.45], ("res-r", floor_index), 1.1, 1.9, lit=0.6)
        balcony(south, 20.9, 24.8, v - 0.6, color=rail, key=("res-r", floor_index), flowers=floor_index % 2 == 1)
    storeys(side, [1.6], [0.95], "res-w0", 1.0, 1.4)
    door(wing, 3.5, 2.0, 2.3, key="res-door", glass=True)
    awning(wing, 2.0, 5.0, 2.95, 1.3, 0.35, (WOOD[2], WOOD[2]), 1)
    storeys(wing, (1.0, 6.0), [0.95], "res-g", 1.0, 1.4)
    for floor_index, v in enumerate(levels):
        storeys(wing, (1.8, 5.2), [v - 0.45], ("res-wing", floor_index), 1.3, 1.9, lit=0.65)
        balcony(wing, 0.5, 6.5, v - 0.6, color=rail, key=("res-wing", floor_index), flowers=True)
    # The short side.
    places = (2.2, 5.4, 8.6)
    storeys(east, (2.2, 8.6), [0.95], "res-e0", 1.2, 1.4)
    door(east, 5.4, 1.5, 2.2, key="res-east")
    for floor_index, v in enumerate(levels):
        storeys(east, places, [v - 0.45], ("res-e", floor_index), 1.2, 1.9, lit=0.6)
        balcony(east, 1.0, 9.8, v - 0.6, color=rail, key=("res-e", floor_index), flowers=floor_index % 2 == 0)
    rise = 3.5
    slope = rise / ((y1 - y0) / 2.0)

    def attic():
        window(east, 5.4, eave + 0.6, 1.2, 1.2, ("res", "attic"), lit=0.5)
    gable(scene, x0, y0, x1, y1, eave, rise, "x", wall=wood, key="res", decorate=attic, over=0.8)
    wing_rise = slope * (wx1 - wx0) / 2.0

    def loft():
        window(wing, 3.5, eave + 0.45, 1.1, 1.1, ("res", "loft"), lit=0.5)
    gable(scene, wx0, wy0, wx1, y0, eave, wing_rise, "y", wall=wood, key="res-wing", decorate=loft, over=0.8,
          far_eave=y0 - 0.8, far_ridge=y0 + wing_rise / slope)
    chimney(scene, 8.0, 13.6, eave + 1.6, eave + 4.4, 0.9)
    chimney(scene, 24.0, 13.6, eave + 1.6, eave + 4.4, 0.9)
    bush(scene, 5.0, 4.6, 0.9, "res-bush-a")
    bush(scene, 10.5, 4.8, 0.8, "res-bush-b")
    bush(scene, 25.6, 4.6, 0.9, "res-bush-c")
    fir(scene, 27.6, 3.0, 6.2, "residence-fir-b")
    lamp_post(scene, 13.6, 2.0)
    scene.box(7.0, 3.0, 0.0, 8.8, 3.4, 0.45, (150, 104, 66), top=SNOW if scene.snow else None)


def ring_rect(scene, x, y, radius, angle, wide, z0, z1, color, emit=None):
    """Paints a rectangle on the side of a round tower, around an angle in degrees."""
    half = wide / 2.0 / radius
    steps = 3
    for i in range(steps):
        a0 = math.radians(angle) - half + 2.0 * half * i / steps
        a1 = math.radians(angle) - half + 2.0 * half * (i + 1) / steps
        middle = (a0 + a1) / 2.0
        scene.poly([(x + radius * math.cos(a0), y + radius * math.sin(a0), z0),
                    (x + radius * math.cos(a1), y + radius * math.sin(a1), z0),
                    (x + radius * math.cos(a1), y + radius * math.sin(a1), z1),
                    (x + radius * math.cos(a0), y + radius * math.sin(a0), z1)],
                   shade(color, light(math.cos(middle), math.sin(middle), 0.0)), emit=emit)


def scene_hotel(scene):
    """An elegant mountain hotel: a round turret, awnings, flowered balconies, flags without a letter."""
    x0, y0, x1, y1 = 3.2, 4.6, 15.4, 16.6
    base, step = 3.6, 3.0
    eave = base + 3 * step
    wall = PLASTER[2]
    wood = WOOD[2]
    wine = (150, 36, 52)
    cream = (246, 236, 214)
    slate = (86, 80, 100)
    scene.cast(x0, y0, x1, y1, 13.0)
    floor(scene, [(6.6, 0.0), (9.4, 0.0), (9.4, 4.6), (6.6, 4.6)], SNOW_COOL if scene.snow else wine)
    floor(scene, [(15.4, 9.4), (20.0, 9.4), (20.0, 11.8), (15.4, 11.8)], SNOW_COOL if scene.snow else PAVING)
    fir(scene, 1.9, 14.6, 7.0, "hotel-fir")
    scene.box(x0, y0, 0.0, x1, y1, base, STONE)
    scene.box(x0, y0, base, x1, y1, eave - step, wall)
    scene.box(x0, y0, eave - step, x1, y1, eave, wood)
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    south.planks(0.0, eave - step, x1 - x0, eave)
    east.planks(0.0, eave - step, y1 - y0, eave)
    south.rect(0.0, base - 0.25, x1 - x0, base, (214, 190, 150), 0.02)
    east.rect(0.0, base - 0.25, y1 - y0, base, (214, 190, 150), 0.02)
    # The ground floor: arched windows, two entrances under their awnings.
    for i, u in enumerate((1.4, 8.2)):
        window(south, u, 0.9, 1.3, 1.5, ("hotel-s0", i), lit=0.9, arch=True)
    door(south, 4.8, 2.2, 2.5, key="hotel-door", glass=True)
    for i, u in enumerate((1.6, 4.0, 9.2, 10.9)):
        window(east, u, 0.9, 1.2, 1.5, ("hotel-e0", i), lit=0.9, arch=True)
    door(east, 6.6, 2.0, 2.5, key="hotel-side", glass=True)
    for floor_index in range(3):
        v = base + floor_index * step
        storeys(south, (1.5, 4.8, 8.1), [v + 0.35], ("hotel-s", floor_index), 1.3, 2.0, lit=0.7)
        storeys(east, (1.7, 4.4, 7.1, 9.8), [v + 0.35], ("hotel-e", floor_index), 1.3, 2.0, lit=0.7)
        if floor_index < 2:
            balcony(east, 0.6, 11.0, v + 0.2, 0.9, 0.95, color=(226, 214, 190), key=("hotel-e", floor_index),
                    flowers=True, slats=True)
            balcony(south, 0.5, 9.6, v + 0.2, 0.9, 0.95, color=(226, 214, 190), key=("hotel-s", floor_index),
                    flowers=True, slats=True)
        else:
            balcony(east, 0.6, 11.0, v + 0.2, 0.9, 0.95, color=WOOD[0], key=("hotel-e", floor_index), flowers=True)
            balcony(south, 0.5, 9.6, v + 0.2, 0.9, 0.95, color=WOOD[0], key=("hotel-s", floor_index), flowers=True)
    awning(east, 5.0, 8.2, 3.3, 1.5, 0.5, (wine, cream))
    awning(south, 3.2, 6.4, 3.3, 1.6, 0.5, (wine, cream))

    def attic():
        window(south, 6.1, eave + 0.7, 1.5, 1.6, ("hotel", "attic"), lit=0.8, arch=True)
    gable(scene, x0, y0, x1, y1, eave, 4.2, "y", wall=wood, key="hotel", decorate=attic, over=0.8, tile=(104, 76, 70))
    # Dormers on the slope which faces the lower right.
    for i, y in enumerate((7.6, 11.6)):
        z = eave + 4.2 * (1.0 - 2.6 / 6.1)
        scene.box(12.2, y, z - 0.9, 13.4, y + 1.6, z + 0.9, wood)
        dormer = Face(scene, 13.4, y, z - 0.9, "east")
        window(dormer, 0.8, 0.35, 0.9, 1.0, ("hotel-dormer", i), lit=0.6)
        gable(scene, 11.0, y, 13.4, y + 1.6, z + 0.9, 0.7, "x", wall=wood, key=("dormer", i), over=0.25,
              tile=(104, 76, 70), boards=False, far_eave=12.6, far_ridge=11.4, icicles=False, snow=0.25)
    chimney(scene, 6.0, 13.0, eave + 2.0, eave + 5.2, 0.9)
    # The turret at the nearest corner, under its pointed roof.
    cx, cy, radius = x1 - 0.2, y0 + 0.2, 2.1
    tall = eave + 2.2
    scene.cast_round(cx, cy, radius, 10.0)
    scene.cylinder(cx, cy, 0.0, base, radius, STONE)
    scene.cylinder(cx, cy, base, tall, radius, wall)
    scene.cylinder(cx, cy, base - 0.25, base, radius + 0.03, (214, 190, 150))
    for level in range(5):
        v = 0.9 if level == 0 else base + (level - 1) * step + 0.45
        for k, angle in enumerate((-100.0, -45.0, 10.0)):
            ring_rect(scene, cx, cy, radius + 0.02, angle, 1.05, v - 0.12, v + 1.92, FRAME)
            glowing = mix(WARM, WARM_DEEP, 0.3) if chance("turret", level, k) < 0.75 else None
            ring_rect(scene, cx, cy, radius + 0.04, angle, 0.8, v, v + 1.8, GLASS, emit=glowing)
    scene.cylinder(cx, cy, tall, tall + 0.3, radius + 0.35, (214, 190, 150))
    scene.cylinder(cx, cy, tall + 0.3, tall + 5.6, radius + 0.45, SNOW_COOL if scene.snow else slate, radius_top=0.0)
    if scene.snow:
        scene.cylinder(cx, cy, tall + 3.2, tall + 5.6, (radius + 0.45) * 0.43, slate, radius_top=0.0)
        scene.line([(cx + (radius + 0.45) * math.cos(math.radians(a)), cy + (radius + 0.45) * math.sin(math.radians(a)),
                     tall + 0.35) for a in range(-135, 46, 15)], 2.2, SNOW)
    flag(scene, cx, cy, tall + 5.5, tall + 8.6, ((214, 52, 48), (250, 250, 250), (214, 52, 48)), 15.0, 9.5)
    # Flags over the entrance, lanterns and clipped bushes.
    for _, (u, bands) in enumerate(((2.6, ((40, 104, 190), (246, 204, 60))), (4.8, ((250, 250, 250), (214, 52, 48))),
                                    (7.0, ((60, 160, 96), (250, 250, 250), (214, 52, 48))))):
        spot = south.at(u, base + 0.9, 1.0)
        flag(scene, spot[0], spot[1], spot[2], spot[2] + 3.0, bands, 11.0, 7.0)
    for x, y in ((6.2, 3.9), (9.8, 3.9), (16.2, 9.0), (16.2, 12.2)):
        scene.box(x - 0.4, y - 0.4, 0.0, x + 0.4, y + 0.4, 0.5, (120, 84, 60))
        scene.dot((x, y, 1.0), 4.6, SNOW_COOL if scene.snow else (62, 112, 70))
        scene.oval((x, y, 1.0), 2.8, 2.6, SNOW if scene.snow else (88, 140, 84), dx=-1.2, dy=-1.2)
    lamp_post(scene, 5.4, 1.2, 3.6)
    lamp_post(scene, 10.6, 1.2, 3.6)
    lamp_post(scene, 18.6, 8.8, 3.6)
    bush(scene, 17.4, 15.0, 0.9, "hotel-bush")
    bush(scene, 12.6, 2.4, 0.8, "hotel-bush-b")


def scene_restaurant(scene):
    """A mountain restaurant and its sunny terrace: tables and parasols."""
    x0, y0, x1, y1 = 2.6, 5.4, 9.0, 9.5
    eave = 3.3
    wood = WOOD[1]
    scene.cast(x0, y0, x1, y1, 4.0)
    deck = [(0.7, 0.7), (9.3, 0.7), (9.3, 5.4), (0.7, 5.4)]
    floor(scene, deck, SNOW_COOL if scene.snow else DECK)
    if not scene.snow and not scene.night:
        for i in range(1, 12):
            floor_line(scene, [(0.7, 0.7 + i * 0.39), (9.3, 0.7 + i * 0.39)], 0.5, (120, 84, 52), 0.35)
    scene.box(x0, y0, 0.0, x1, y1, 0.9, STONE)
    scene.box(x0, y0, 0.9, x1, y1, eave, wood)
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    south.planks(0.0, 0.9, x1 - x0, eave)
    east.planks(0.0, 0.9, y1 - y0, eave)
    door(south, 1.3, 1.2, 2.1, key="restaurant-door")
    for i, u in enumerate((3.2, 5.2)):
        window(south, u, 0.9, 1.5, 1.5, ("restaurant-s", i), lit=1.0, flowers=True)
    door(east, 1.2, 1.1, 2.1, key="restaurant-side")
    window(east, 3.0, 0.95, 1.2, 1.4, ("restaurant-e", 0), lit=1.0, shutters=(150, 44, 44))

    def attic():
        window(east, 2.05, eave + 0.35, 0.9, 0.85, ("restaurant", "attic"), lit=0.5)
        spot = east.at(2.05, eave - 0.45, 0.25)
        if not scene.night:
            plaque(scene, spot, 4.2, (150, 44, 44))
            scene.trace(spot, ((-1.4, -2.2), (-1.4, 2.4)), 0.8, (250, 246, 238))
            scene.trace(spot, ((-2.0, -2.2), (-2.0, -0.6), (-0.8, -0.6), (-0.8, -2.2)), 0.6, (250, 246, 238))
            scene.trace(spot, ((1.5, -2.2), (1.5, 2.4)), 0.8, (250, 246, 238))
            scene.oval(spot, 0.8, 1.3, (250, 246, 238), dx=1.5, dy=-1.2)
    gable(scene, x0, y0, x1, y1, eave, 2.0, "x", wall=wood, key="restaurant", decorate=attic, over=0.6)
    chimney(scene, 4.4, 8.4, eave + 0.9, eave + 2.9)
    # The terrace, from the back to the front.
    for x, y in ((0.85, 5.2), (0.85, 0.85), (9.15, 0.85)):
        scene.line([(x, y, 0.0), (x, y, 2.9)], 1.2, (120, 96, 76))
    garland(scene, (0.85, 5.2, 2.9), (x0 + 0.2, y0 - 0.6, eave - 0.3), 0.3, 5,
            ((255, 214, 120),))
    for index, (x, y) in enumerate(sorted(((2.4, 3.6), (5.0, 2.4), (7.6, 3.7), (2.6, 1.6), (7.6, 1.5)),
                                          key=lambda t: t[0] - t[1])):
        table(scene, x, y)
        if index in (0, 2, 3):
            parasol(scene, x, y, ((214, 52, 48), (250, 246, 238)) if index != 2
                    else ((246, 190, 40), (250, 246, 238)))
    garland(scene, (0.85, 0.85, 2.9), (9.15, 0.85, 2.9), 0.45, 12, ((255, 214, 120),))
    garland(scene, (0.85, 5.2, 2.9), (0.85, 0.85, 2.9), 0.4, 7, ((255, 214, 120),))
    for x in (1.6, 3.4, 6.2, 8.0):
        scene.box(x - 0.6, 0.72, 0.0, x + 0.6, 1.05, 0.4, DARK_WOOD, top=SNOW if scene.snow else (70, 120, 60))
        if not scene.snow and not scene.night:
            for k in range(4):
                scene.dot((x - 0.45 + k * 0.3, 0.88, 0.5), 1.0, pick(((220, 50, 60), (250, 220, 70)), "pot", x, k))


def scene_bar(scene):
    """An apres-ski bar: a hut with an open counter, strings of lights, barrels and a bonfire."""
    x0, y0, x1, y1 = 3.4, 5.6, 9.0, 9.3
    eave = 3.0
    wood = WOOD[2]
    scene.cast(x0, y0, x1, y1, 3.6)
    skis(scene, 1.3, 8.4, "bar-skis", (0.0, 0.3), 5)
    scene.box(x0, y0, 0.0, x1, y1, eave, wood)
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    south.planks(0.0, 0.0, x1 - x0, eave)
    east.planks(0.0, 0.0, y1 - y0, eave, upright=True)
    # The open counter, its bottles and its flap.
    south.rect(0.5, 1.1, 4.0, 2.5, (50, 36, 34), 0.02, emit=mix(WARM, WARM_DEEP, 0.4))
    if not scene.night:
        south.rect(0.5, 1.75, 4.0, 1.83, (120, 84, 56), 0.03)
        for i in range(9):
            tone = pick(((90, 150, 90), (200, 160, 60), (180, 70, 60), (230, 230, 220)), "bottle", i)
            south.rect(0.7 + i * 0.37, 1.83, 0.86 + i * 0.37, 2.22, tone, 0.03)
    south.box(0.3, 0.95, 4.2, 1.1, 0.5, (176, 132, 88), top=SNOW if scene.snow else None)
    scene.poly([south.at(0.3, 2.6), south.at(4.2, 2.6), south.at(4.2, 2.95, 1.4), south.at(0.3, 2.95, 1.4)],
               SNOW if scene.snow else (150, 44, 44))
    door(south, 4.9, 0.9, 2.0, key="bar-door", step=False)
    door(east, 1.9, 1.0, 2.0, key="bar-side")
    window(east, 3.0, 1.2, 0.8, 0.9, ("bar", "e"), lit=1.0)

    def emblem():
        spot = east.at(1.85, eave + 0.2, 0.2)
        if not scene.night:
            plaque(scene, spot, 4.0, (40, 60, 90))
            scene.sprite(spot, ((-2.0, -2.2), (2.0, -2.2), (0.3, 0.2), (0.3, 2.0), (1.4, 2.4), (-1.4, 2.4),
                                (-0.3, 2.0), (-0.3, 0.2)), (250, 220, 120))
    gable(scene, x0, y0, x1, y1, eave, 1.8, "x", wall=wood, key="bar", decorate=emblem, over=0.6)
    # The bonfire in its ring of stones.
    fx, fy = 2.6, 2.6
    scene.cast_round(fx, fy, 0.9, 0.5)
    for i in range(10):
        angle = math.tau * i / 10.0
        if math.cos(angle) - math.sin(angle) < 0.0:
            scene.dot((fx + 0.8 * math.cos(angle), fy + 0.8 * math.sin(angle), 0.12), 2.2, (150, 144, 140))
    for _, (dx, tall, wide, color) in enumerate(((-2.0, 12.0, 3.4, (240, 96, 30)), (2.2, 10.0, 3.0, (240, 96, 30)),
                                                 (0.0, 16.0, 4.4, (250, 140, 36)), (-0.6, 10.0, 2.6, (255, 214, 90)),
                                                 (1.0, 7.0, 2.0, (255, 240, 170)))):
        scene.sprite((fx, fy, 0.15), ((dx - wide, 0.0), (dx - wide * 0.7, -tall * 0.45), (dx + wide * 0.2, -tall),
                                      (dx + wide * 0.5, -tall * 0.5), (dx + wide, 0.0)), color, emit=color)
    scene.line([(fx - 0.6, fy - 0.2, 0.15), (fx + 0.6, fy + 0.2, 0.3)], 1.6, (70, 50, 40))
    scene.line([(fx - 0.4, fy + 0.4, 0.3), (fx + 0.5, fy - 0.4, 0.15)], 1.6, (84, 60, 46))
    for i in range(10):
        angle = math.tau * i / 10.0
        if math.cos(angle) - math.sin(angle) >= 0.0:
            scene.dot((fx + 0.8 * math.cos(angle), fy + 0.8 * math.sin(angle), 0.12), 2.2, (176, 170, 164))
    scene.glow((fx, fy, 0.9), 30.0, FIRE, 0.75)
    scene.pool(fx, fy, 4.4, FIRE, 0.5)
    # Barrels as tables.
    poles = ((0.9, 0.9), (9.1, 0.9), (0.9, 5.4))
    scene.line([(0.9, 5.4, 0.0), (0.9, 5.4, 3.2)], 1.2, (120, 96, 76))
    garland(scene, (0.9, 5.4, 3.2), (x0 + 0.2, y0 - 0.6, eave - 0.2), 0.3, 5)
    for x, y in sorted(((5.6, 3.9), (7.9, 2.4), (5.0, 1.5)), key=lambda t: t[0] - t[1]):
        barrel(scene, x, y, 1.1)
        if not scene.night:
            scene.dot((x - 0.12, y, 1.28), 1.0, (250, 220, 120))
            scene.dot((x + 0.15, y + 0.1, 1.28), 1.0, (240, 240, 240))
    for x, y in poles[:2]:
        scene.line([(x, y, 0.0), (x, y, 3.2)], 1.2, (120, 96, 76))
    garland(scene, (0.9, 5.4, 3.2), (0.9, 0.9, 3.2), 0.45, 8)
    garland(scene, (0.9, 0.9, 3.2), (9.1, 0.9, 3.2), 0.5, 13)
    garland(scene, (9.1, 0.9, 3.2), (x1 + 0.5, y0 - 0.5, eave - 0.2), 0.45, 8)


def scene_food_shop(scene):
    """A supermarket: a long glass front under an awning, crates of fruit, a round sign."""
    x0, y0, x1, y1 = 1.8, 3.8, 18.2, 9.2
    eave = 4.3
    wall = PLASTER[1]
    green = (52, 128, 84)
    scene.cast(x0, y0, x1, y1, 5.0)
    floor(scene, [(1.0, 0.6), (19.0, 0.6), (19.0, 3.8), (1.0, 3.8)], SNOW_COOL if scene.snow else PAVING)
    scene.box(x0, y0, 0.0, x1, y1, 0.5, STONE)
    scene.box(x0, y0, 0.5, x1, y1, 3.4, wall)
    scene.box(x0, y0, 3.4, x1, y1, eave, WOOD[0])
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    south.planks(0.0, 3.4, x1 - x0, eave, 0.3)
    east.planks(0.0, 3.4, y1 - y0, eave, 0.3)
    # The glass front and what is seen through it: shelves of goods.
    south.rect(0.8, 0.3, 12.2, 3.1, FRAME, 0.02)
    south.rect(0.95, 0.45, 12.05, 2.95, (84, 110, 130), 0.03, emit=(255, 232, 170))
    if not scene.night:
        for row in range(3):
            south.rect(0.95, 0.9 + row * 0.7, 12.05, 0.98 + row * 0.7, (210, 206, 196), 0.03, 0.8)
            for i in range(36):
                if abs(0.95 + i * 0.3 - 6.6) > 1.1:
                    tone = pick(CLOTHES, "goods", row, i)
                    south.rect(1.0 + i * 0.3, 0.98 + row * 0.7, 1.22 + i * 0.3, 1.34 + row * 0.7, tone, 0.03, 0.75)
        south.rect(0.95, 0.45, 12.05, 2.95, (150, 200, 226), 0.035, 0.22)
    for i in range(1, 6):
        south.rect(0.95 + i * 1.85 - 0.06, 0.45, 0.95 + i * 1.85 + 0.06, 2.95, FRAME, 0.04)
    south.rect(5.55, 0.0, 7.65, 2.95, FRAME, 0.04)
    south.rect(5.7, 0.0, 7.5, 2.8, (70, 96, 118), 0.05, emit=(255, 236, 180))
    south.rect(6.55, 0.0, 6.65, 2.8, FRAME, 0.06)
    window(south, 14.4, 1.3, 1.6, 1.3, ("shop", "s"), lit=1.0)
    door(east, 1.5, 1.2, 2.2, key="shop-side", glass=True)
    window(east, 3.8, 1.2, 1.5, 1.5, ("shop", "e"), lit=1.0)
    awning(east, 0.5, 4.9, 3.3, 1.1, 0.45, (green, (246, 240, 226)))
    awning(south, 0.5, 12.5, 3.35, 1.4, 0.5, (green, (246, 240, 226)), 20)

    def emblem():
        spot = east.at(2.7, eave + 0.25, 0.2)
        if not scene.night:
            plaque(scene, spot, 5.0, green)
            scene.sprite(spot, ((-3.0, -0.6), (3.0, -0.6), (2.1, 2.8), (-2.1, 2.8)), (250, 246, 236))
            scene.trace(spot, ((-2.0, -0.6), (0.0, -3.0), (2.0, -0.6)), 0.8, (250, 246, 236))
    gable(scene, x0, y0, x1, y1, eave, 1.7, "x", wall=WOOD[0], key="shop", decorate=emblem, over=0.7)
    # Crates of fruit and vegetables on their stand, trolleys, a customer.
    goods = ((220, 60, 50), (240, 150, 40), (120, 170, 70), (246, 210, 70), (150, 70, 120), (230, 90, 70))
    for i in range(4):
        scene.box(x0 + 12.9 + i * 0.95, y0 - 0.95, 0.0, x0 + 13.7 + i * 0.95, y0 - 0.1, 0.55, (150, 110, 76))
        crate(scene, x0 + 12.9 + i * 0.95, y0 - 0.95, x0 + 13.7 + i * 0.95, y0 - 0.1, 0.55, ("crate", i), goods[i])
    for i in range(3):
        crate(scene, x0 + 13.4 + i * 0.95, y0 - 1.9, x0 + 14.2 + i * 0.95, y0 - 1.1, 0.0, ("crate-low", i),
              goods[3 + i % 3])
    for i in range(4):
        x = 3.0 + i * 0.45
        scene.box(x, 1.2, 0.35, x + 0.35, 2.0, 0.95, (176, 182, 190), top=SNOW if scene.snow else (140, 146, 156))
        scene.line([(x, 1.2, 0.95), (x - 0.1, 1.0, 1.15)], 0.8, (214, 52, 48))
    lamp_post(scene, 1.6, 1.0, 3.8)
    lamp_post(scene, 18.4, 1.0, 3.8)
    bush(scene, 18.9, 6.4, 0.7, "shop-bush")


def scene_ski_rental(scene):
    """A ski rental shop: a small chalet, skis and boards standing outside on their racks."""
    x0, y0, x1, y1 = 3.0, 4.2, 8.8, 9.3
    eave = 3.4
    wood = WOOD[3]
    blue = (40, 104, 190)
    scene.cast(x0, y0, x1, y1, 4.4)
    floor(scene, [(1.0, 1.0), (9.4, 1.0), (9.4, 4.2), (1.0, 4.2)], SNOW_COOL if scene.snow else PAVING)
    scene.box(x0, y0, 0.0, x1, y1, 0.8, STONE)
    scene.box(x0, y0, 0.8, x1, y1, eave, wood)
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    south.planks(0.0, 0.8, x1 - x0, eave)
    east.planks(0.0, 0.8, y1 - y0, eave)
    door(south, 1.2, 1.2, 2.1, key="rental-door", glass=True)
    south.rect(2.3, 0.75, 5.4, 2.75, FRAME, 0.02)
    south.rect(2.45, 0.9, 5.25, 2.6, (70, 92, 116), 0.03, emit=(255, 232, 170))
    if not scene.night:
        for i in range(7):
            south.line(((2.75 + i * 0.37, 1.0), (2.75 + i * 0.37, 2.4)), 1.2, pick(CLOTHES, "shown", i), 0.04)
    south.rect(3.8, 0.9, 3.9, 2.6, FRAME, 0.05)
    door(east, 3.9, 1.1, 2.1, key="rental-side")
    window(east, 1.6, 1.1, 1.4, 1.4, ("rental", "e"), lit=1.0, shutters=blue)

    def emblem():
        spot = south.at((x1 - x0) / 2.0, eave + 0.55, 0.2)
        if not scene.night:
            plaque(scene, spot, 5.0, blue)
            scene.trace(spot, ((-2.8, 2.8), (2.6, -2.8), (3.2, -2.9)), 1.2, (250, 250, 250))
            scene.trace(spot, ((2.8, 2.8), (-2.6, -2.8), (-3.2, -2.9)), 1.2, (250, 250, 250))
    gable(scene, x0, y0, x1, y1, eave, 2.1, "y", wall=wood, key="rental", decorate=emblem, over=0.6)
    # The racks: skis against the walls, boards on a frame in front.
    skis(scene, x0 + 2.4, y0 - 0.45, "rental-a", (0.0, 0.32), 0)
    skis(scene, x1 + 0.45, y0 + 0.4, "rental-b", (-0.32, 0.0), 7)
    for x, y, key, boards in ((4.6, 2.6, "rack-a", False), (7.0, 2.2, "rack-b", True), (2.0, 2.4, "rack-c", True)):
        scene.cast(x - 0.2, y - 0.1, x + 1.9, y + 0.5, 1.4)
        scene.line([(x - 0.15, y + 0.42, 0.0), (x - 0.15, y + 0.42, 1.35), (x + 1.85, y + 0.42, 1.35),
                    (x + 1.85, y + 0.42, 0.0)], 1.3, (120, 96, 76))
        for i in range(5 if boards else 8):
            color = pick(CLOTHES, key, i)
            px = x + i * (0.4 if boards else 0.24)
            tall = between(1.3, 1.5, key, "t", i) if boards else between(1.6, 1.95, key, "t", i)
            scene.line([(px, y, 0.03), (px, y + 0.4, tall)], 2.7 if boards else 1.2, color)
            if scene.snow:
                scene.dot((px, y + 0.4, tall + 0.03), 1.3 if boards else 0.8, SNOW)
    lamp_post(scene, 1.4, 1.4, 3.4)


def scene_ski_school(scene):
    """A ski school: a small house under strings of flags, a practice carpet, a snowman under the snow."""
    x0, y0, x1, y1 = 4.6, 5.2, 9.0, 9.3
    eave = 3.0
    wall = PLASTER[2]
    red = (206, 48, 46)
    scene.cast(x0, y0, x1, y1, 4.0)
    # The practice carpet, a moving belt between two low sides, and the gates of the children's garden.
    scene.cast(1.0, 2.2, 2.2, 8.6, 0.4)
    scene.box(1.0, 2.2, 0.0, 2.2, 8.6, 0.28, (60, 150, 96), top=SNOW_COOL if scene.snow else (66, 70, 80))
    if not scene.night:
        for i in range(12):
            scene.line([(1.2, 2.5 + i * 0.52, 0.29), (2.0, 2.5 + i * 0.52, 0.29)], 0.5, (120, 126, 136))
    scene.box(0.95, 8.6, 0.0, 2.25, 9.1, 0.55, (246, 190, 40))
    scene.line([(2.9, 9.0, 0.0), (2.9, 9.0, 3.3)], 1.2, (120, 96, 76))
    scene.box(x0, y0, 0.0, x1, y1, eave, wall)
    scene.box(x0, y0, 2.2, x1, y1, eave, WOOD[0])
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    south.planks(0.0, 2.2, x1 - x0, eave, 0.3)
    east.planks(0.0, 2.2, y1 - y0, eave, 0.3)
    south.rect(0.0, 0.0, x1 - x0, 0.6, red, 0.01)
    east.rect(0.0, 0.0, y1 - y0, 0.6, red, 0.01)
    door(south, 1.1, 1.1, 2.0, key="school-door", color=red)
    window(south, 3.0, 0.95, 1.3, 1.2, ("school", "s"), lit=1.0, shutters=red)
    door(east, 3.0, 1.0, 2.0, key="school-side", color=red)
    window(east, 1.3, 0.95, 1.2, 1.2, ("school", "e"), lit=1.0, shutters=red)

    def emblem():
        spot = south.at((x1 - x0) / 2.0, eave + 0.35, 0.2)
        if not scene.night:
            plaque(scene, spot, 4.2, red)
            for dx in (-1.6, 1.6):
                scene.trace(spot, ((dx, -2.6), (dx, 2.6)), 0.9, (250, 250, 250))
            scene.sprite(spot, ((-0.7, -1.4), (0.0, -2.8), (0.7, -1.4), (0.28, -1.4), (0.28, 2.2), (-0.28, 2.2),
                                (-0.28, -1.4)), (250, 250, 250))
    gable(scene, x0, y0, x1, y1, eave, 1.7, "y", wall=WOOD[0], key="school", decorate=emblem, over=0.55)
    bunting(scene, (2.9, 9.0, 3.3), (x0 + 0.2, y0 - 0.55, eave - 0.2), "school-a", 0.3, 6)
    for i, (x, y) in enumerate(((3.6, 4.2), (6.0, 3.3), (4.0, 1.9))):
        color = (CLOTHES[0], CLOTHES[1], CLOTHES[2])[i]
        arch = [(x - 0.7 * math.cos(math.pi * k / 8.0), y, 1.25 * math.sin(math.pi * k / 8.0)) for k in range(9)]
        scene.line(arch, 2.0, color)
    for _, (x, y) in enumerate(((7.6, 3.6), (8.2, 2.6), (7.0, 1.9), (8.4, 1.4))):
        scene.cylinder(x, y, 0.0, 0.55, 0.22, (240, 120, 40), radius_top=0.04)
    if scene.snow:
        sx, sy = 8.6, 4.2
        scene.cast_round(sx, sy, 0.5, 1.0)
        scene.dot((sx, sy, 0.45), 5.6, SNOW_COOL)
        scene.oval((sx, sy, 0.45), 4.6, 4.6, SNOW, dx=-0.8, dy=-0.8)
        scene.dot((sx, sy, 1.15), 4.0, SNOW_COOL)
        scene.oval((sx, sy, 1.15), 3.2, 3.2, SNOW, dx=-0.6, dy=-0.6)
        scene.dot((sx, sy, 1.72), 2.8, SNOW)
        scene.trace((sx, sy, 1.72), ((0.0, 0.2), (2.6, 0.9)), 1.0, (240, 120, 40))
        scene.trace((sx, sy, 2.0), ((-2.4, 0.0), (2.4, 0.0)), 1.4, (50, 50, 60))
        scene.sprite((sx, sy, 2.0), ((-1.6, 0.0), (1.6, 0.0), (1.6, -2.6), (-1.6, -2.6)), (50, 50, 60))
        scene.trace((sx, sy, 1.38), ((-2.4, 0.0), (2.4, 0.0)), 1.3, red)
    for x, y in ((0.8, 0.8), (9.2, 0.8)):
        scene.line([(x, y, 0.0), (x, y, 3.3)], 1.2, (120, 96, 76))
    bunting(scene, (0.8, 0.8, 3.3), (9.2, 0.8, 3.3), "school-b", 0.5, 12)
    bunting(scene, (9.2, 0.8, 3.3), (x1 + 0.45, y0 - 0.4, eave - 0.2), "school-c", 0.4, 7)
    lamp_post(scene, 9.3, 4.6, 3.4)


def bays(scene, x0, x1, y0, y1, count, color=(236, 236, 232)):
    """Paints the lines of a row of parking bays on the ground."""
    for i in range(count + 1):
        x = x0 + (x1 - x0) * i / count
        floor_line(scene, [(x, y0), (x, y1)], 0.9, color, 0.5 if scene.snow else 0.9)


def scene_car_park(scene):
    """An open air car park: asphalt, marked bays, many small cars, lamps."""
    side = 20.0
    floor(scene, [(0.0, 0.0), (side, 0.0), (side, side), (0.0, side)], ASPHALT)
    floor(scene, [(0.0, 0.0), (side, 0.0), (side, 0.35), (0.35, 0.35), (0.35, side), (0.0, side)], (196, 192, 184))
    floor(scene, [(side, side), (0.0, side), (0.0, side - 0.35), (side - 0.35, side - 0.35), (side - 0.35, 0.0),
                  (side, 0.0)], (196, 192, 184))
    rows = ((1.0, 5.4), (10.2, 14.6), (14.6, 19.0))
    if scene.snow:
        floor(scene, [(0.0, 0.0), (side, 0.0), (side, side), (0.0, side)], (240, 245, 252))
        for y in (6.6, 7.4, 8.5, 9.3):
            floor_line(scene, [(0.0, y), (side, y)], 2.6, (150, 152, 160), 0.75)
        floor_line(scene, [(0.0, 7.95), (side, 7.95)], 1.0, (226, 232, 242), 0.9)
    for y0, y1 in rows:
        bays(scene, 1.25, 18.75, y0, y1, 7)
    if not scene.snow:
        floor_line(scene, [(1.25, 14.6), (18.75, 14.6)], 0.9, (236, 236, 232), 0.9)
        floor(scene, [(1.3, 1.05), (3.7, 1.05), (3.7, 5.35), (1.3, 5.35)], (60, 110, 190), 0.75)
        for x in (5.0, 12.0):
            floor(scene, [(x, 7.6), (x + 1.6, 7.6), (x + 1.6, 7.2), (x + 2.5, 7.9), (x + 1.6, 8.6), (x + 1.6, 8.2),
                          (x, 8.2)], (236, 236, 232), 0.9)
    items = []
    for row, (y0, y1) in enumerate(rows):
        for i in range(7):
            if chance("parked", row, i) < 0.8 and not (row == 0 and i == 0):
                items.append(("car", 2.5 + i * 2.5 + between(-0.12, 0.12, "px", row, i),
                              (y0 + y1) / 2.0 + between(-0.15, 0.15, "py", row, i), (row, i)))
    items += [("lamp", 0.9, 14.6, 0), ("lamp", 19.1, 14.6, 0), ("lamp", 0.9, 0.9, 0), ("lamp", 19.1, 0.9, 0),
              ("meter", 19.2, 7.9, 0)]
    for kind, x, y, key in sorted(items, key=lambda t: t[1] - t[2]):
        if kind == "car":
            car(scene, x, y, ("park", key), "y")
        elif kind == "lamp":
            lamp_post(scene, x, y, 5.0, COOL_LIGHT, 0.8)
        else:
            scene.box(x - 0.25, y - 0.25, 0.0, x + 0.25, y + 0.25, 1.5, (60, 110, 190), top=SNOW if scene.snow
                      else None)
            scene.dot((x + 0.25, y, 1.15), 1.0, (240, 240, 240), emit=(190, 230, 255))


def scene_garage(scene):
    """A car park of several floors: four open decks with cars, a stair tower clad in wood."""
    x0, y0, x1, y1 = 1.6, 1.6, 18.4, 18.4
    step = 2.9
    concrete = (212, 208, 200)
    dark = (44, 46, 56)
    top = 3 * step
    scene.cast(x0, y0, x1, y1, 10.0)
    scene.box(x0, y0, 0.0, x1, y1, top, concrete)
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    for face, name in ((south, "s"), (east, "e")):
        for level in range(3):
            low = level * step
            first = 4.4 if face.south else 0.0
            last = 16.8 if face.south else 12.6
            face.rect(first, low + (0.0 if level == 0 else 0.95), last, low + step - 0.45, dark, 0.02,
                      emit=(255, 226, 170, 0.5))
            # Cars seen between the wall and the deck above.
            for i in range(int((last - first) / 2.4)):
                if chance("deck", name, level, i) < 0.72:
                    u = first + 0.4 + i * 2.4
                    tone = shade(pick(CARS, "deck-car", name, level, i), 0.62)
                    if level == 0:
                        if i < 2:
                            continue
                        face.rect(u, 0.3, u + 1.8, 0.95, tone, 0.03)
                    face.rect(u + 0.15, low + 0.95, u + 1.65, low + 1.5, tone, 0.03)
                    face.rect(u + 0.3, low + 1.08, u + 1.5, low + 1.4, (70, 90, 110), 0.04)
            for u in [first + k * 4.2 for k in range(int((last - first) / 4.2) + 1)] + [last]:
                face.rect(u - 0.22, low, u + 0.22, low + step, concrete, 0.04)
            if level > 0:
                face.rect(first, low, last, low + 0.95, concrete, 0.04)
                if not scene.night:
                    count = int((last - first) / 0.5)
                    face.rect(first + 0.3, low + 0.2, last - 0.3, low + 0.78, WOOD[1], 0.05)
                    for i in range(1, count):
                        face.line(((first + 0.3 + i * (last - first - 0.6) / count, low + 0.2),
                                   (first + 0.3 + i * (last - first - 0.6) / count, low + 0.78)), 0.5, (60, 34, 20),
                                  0.05, 0.3)
            face.rect(first, low + step - 0.45, last, low + step, shade(concrete, 0.94), 0.04)
    # The barrier of the entrance, striped.
    for i in range(6):
        south.rect(5.0 + i * 0.5, 0.95, 5.5 + i * 0.5, 1.1, (214, 52, 48) if i % 2 == 0 else (246, 246, 246), 0.3)
    south.box(4.7, 0.0, 5.0, 1.2, 0.3, (240, 190, 40), out=0.15)
    # The sign of the car park: a car on blue, without a letter.
    for face, u in ((south, 10.6), (east, 6.3)):
        face.rect(u - 0.9, top - 0.25, u + 0.9, top + 1.55, (246, 246, 246), 0.06)
        face.rect(u - 0.78, top - 0.13, u + 0.78, top + 1.43, (40, 96, 190), 0.07, emit=(120, 180, 255))
        face.poly(((u - 0.55, top + 0.35), (u + 0.55, top + 0.35), (u + 0.55, top + 0.7), (u + 0.3, top + 0.72),
                   (u + 0.18, top + 1.05), (u - 0.3, top + 1.05), (u - 0.42, top + 0.72), (u - 0.55, top + 0.7)),
                  (250, 250, 250), 0.08)
    # The upper deck, open to the sky, behind its walls.
    scene.base = top
    scene.poly([(x0, y0, 0.0), (x1, y0, 0.0), (x1, y1, 0.0), (x0, y1, 0.0)], (240, 245, 252) if scene.snow else ASPHALT)
    scene.poly([(x0, y1 - 0.3, 0.0), (x1, y1 - 0.3, 0.0), (x1, y1 - 0.3, 1.0), (x0, y1 - 0.3, 1.0)],
               shade(concrete, 0.96))
    scene.poly([(x0 + 0.3, y0, 0.0), (x0 + 0.3, y1, 0.0), (x0 + 0.3, y1, 1.0), (x0 + 0.3, y0, 1.0)],
               shade(concrete, 0.8))
    if not scene.night:
        for row_y in ((y0 + 0.6, y0 + 4.9), (y1 - 4.9, y1 - 0.6)):
            for i in range(7):
                x = x0 + 0.7 + i * 2.5
                if x < 13.6 or row_y[0] > 5.0:
                    scene.line([(x, row_y[0], 0.01), (x, row_y[1], 0.01)], 0.9, (236, 236, 232),
                               0.5 if scene.snow else 0.9)
    items = []
    for row, y in enumerate((y1 - 2.8, y0 + 2.8)):
        for i in range(6):
            x = x0 + 1.95 + i * 2.5
            if chance("roof", row, i) < 0.7 and (row == 0 or x < 12.0):
                items.append((x, y, (row, i)))
    for x, y, key in sorted(items, key=lambda t: t[0] - t[1]):
        car(scene, x, y, ("garage", key), "y")
    lamp_post(scene, x0 + 0.8, y1 - 0.8, 4.0, COOL_LIGHT, 0.7)
    lamp_post(scene, 9.0, 10.0, 4.0, COOL_LIGHT, 0.7)
    scene.box(x0, y0, 0.0, x1, y0 + 0.3, 1.0, concrete, top=SNOW if scene.snow else None)
    scene.box(x1 - 0.3, y0, 0.0, x1, y1, 1.0, concrete, top=SNOW if scene.snow else None)
    scene.base = 0.0
    # The stair tower at the nearest corner.
    tx0, ty0, tx1, ty1 = 14.2, 1.2, 18.8, 5.2
    tall = top + 3.4
    scene.box(tx0, ty0, 0.0, tx1, ty1, tall, WOOD[0])
    south = Face(scene, tx0, ty0, 0.0, "south")
    east = Face(scene, tx1, ty0, 0.0, "east")
    south.planks(0.0, 0.0, tx1 - tx0, tall, upright=True)
    east.planks(0.0, 0.0, ty1 - ty0, tall, upright=True)
    south.rect(0.0, 0.0, tx1 - tx0, 0.7, STONE, 0.01)
    east.rect(0.0, 0.0, ty1 - ty0, 0.7, STONE, 0.01)
    for face, u, name in ((south, 2.3, "s"), (east, 2.0, "e")):
        face.rect(u - 0.75, 2.9, u + 0.75, tall - 0.9, FRAME, 0.02)
        face.rect(u - 0.6, 3.05, u + 0.6, tall - 1.05, (80, 110, 136), 0.03, emit=(255, 232, 170))
        for level in range(1, 4):
            face.rect(u - 0.6, level * step + 0.3, u + 0.6, level * step + 0.42, FRAME, 0.04)
        door(face, u, 1.3, 2.2, key=("garage-door", name), glass=True)
    gable(scene, tx0, ty0, tx1, ty1, tall, 1.3, "x", wall=WOOD[0], key="garage", over=0.5)
    bush(scene, 0.9, 0.9, 0.6, "garage-bush")


def sectional_door(face, u0, u1, height, key, raised=0.0):
    """Paints a wide roll-up door of a workshop between two places of a wall, closed or raised to a height.

    A closed door has a row of small panes, lit at night. A raised one shows the inside, dark by day and lit at night.
    """
    scene = face.scene
    steel = (118, 122, 132)
    panel = (216, 220, 226)
    face.rect(u0 - 0.2, 0.0, u1 + 0.2, height + 0.22, steel, 0.02)
    face.rect(u0, 0.0, u1, height, (36, 38, 50), 0.03, emit=(255, 216, 146))
    if raised > 0.0 and not scene.night:
        # What is seen inside: the far wall, a bench and its shelves.
        face.rect(u0, 0.0, u1, raised, (58, 56, 64), 0.03)
        face.rect(u0, 0.0, u1, 0.5, (48, 48, 58), 0.03)
        face.rect(u0 + 0.2, 1.7, u1 - 0.2, 1.8, (110, 96, 84), 0.03)
        face.rect(u0 + 0.2, 2.4, u1 - 0.2, 2.5, (110, 96, 84), 0.03)
        for i in range(int((u1 - u0 - 0.4) / 0.42)):
            if chance("shelf", key, i) < 0.6:
                tone = pick(((190, 60, 50), (60, 110, 170), (214, 170, 60), (120, 126, 136)), "tin", key, i)
                low = 1.8 if chance("level", key, i) < 0.5 else 2.5
                face.rect(u0 + 0.28 + i * 0.42, low, u0 + 0.56 + i * 0.42, low + between(0.25, 0.42, "tin", key, i),
                          shade(tone, 0.55), 0.03)
    face.rect(u0, raised, u1, height, panel, 0.04)
    count = int(round((height - raised) / 0.5))
    for i in range(1, count):
        v = raised + i * (height - raised) / count
        face.line(((u0 + 0.05, v), (u1 - 0.05, v)), 0.6, (70, 78, 96), 0.05, 0.4)
    face.rect(u0, raised, u1, raised + 0.13, (58, 60, 70), 0.05)
    if raised <= 0.0:
        panes = 5
        wide = (u1 - u0 - 0.6) / panes
        for i in range(panes):
            left = u0 + 0.3 + i * wide
            face.rect(left + 0.08, height - 1.52, left + wide - 0.08, height - 0.98, (84, 92, 108), 0.05)
            face.rect(left + 0.15, height - 1.45, left + wide - 0.15, height - 1.05, (70, 96, 124), 0.06,
                      emit=mix(WARM, WARM_DEEP, chance("pane", key, i) * 0.6) + (0.92,))
        if not scene.night:
            face.rect(u0 + (u1 - u0) / 2.0 - 0.25, 0.75, u0 + (u1 - u0) / 2.0 + 0.25, 0.85, (92, 98, 112), 0.05)
    for u in (u0, u1):
        face.rect(u - 0.09, 0.0, u + 0.09, height, steel, 0.06)
    # The lamp of the bay, over its door.
    spot = face.at((u0 + u1) / 2.0, height + 0.04, 0.12)
    face.rect((u0 + u1) / 2.0 - 0.3, height - 0.02, (u0 + u1) / 2.0 + 0.3, height + 0.12, (250, 240, 204), 0.08,
              emit=(255, 240, 196))
    scene.glow(face.at((u0 + u1) / 2.0, height - 0.5, 0.5), 15.0, WARM, 0.45)
    ground = face.at((u0 + u1) / 2.0, 0.0, 1.8)
    scene.pool(ground[0], ground[1], 2.6, WARM, 0.5 if raised > 0.0 else 0.26)


def groomer_nose(scene, x, y):
    """Paints the front of a snow groomer which comes out of a door of a wall facing the lower left.

    x is the middle of the machine and y the wall: the tracks, the red cab and its lamps, the arms and the blade.
    """
    red = (214, 44, 42)
    rubber = (38, 38, 48)
    frame = (56, 60, 76)
    steel = (156, 166, 186)
    glass = (40, 60, 94)
    lamp = (255, 240, 170)
    scene.cast(x - 2.3, y - 2.3, x + 2.3, y - 2.0, 1.2)
    scene.cast(x - 1.8, y - 1.4, x + 1.8, y, 2.0)
    for side in (-1.0, 1.0):
        left = x + side * 1.32 - 0.5
        scene.box(left, y - 1.45, 0.0, left + 1.0, y, 0.9, rubber, top=shade(rubber, 1.5), east=shade(rubber, 1.2))
        front = Face(scene, left, y - 1.45, 0.0, "south")
        if not scene.night:
            for i in range(5):
                front.rect(0.0, 0.1 + i * 0.17, 1.0, 0.17 + i * 0.17, (150, 156, 172), 0.01)
            for i in range(5):
                scene.poly([(left, y - 1.4 + i * 0.29, 0.91), (left + 1.0, y - 1.4 + i * 0.29, 0.91),
                            (left + 1.0, y - 1.29 + i * 0.29, 0.91), (left, y - 1.29 + i * 0.29, 0.91)],
                           (132, 138, 154))
    scene.box(x - 0.82, y - 1.3, 0.4, x + 0.82, y, 1.0, frame)
    # The cab: red under a wide pane, a roof which overhangs it, four lamps on the roof and two under the pane.
    scene.box(x - 1.22, y - 1.2, 1.0, x + 1.22, y, 2.6, red)
    front = Face(scene, x - 1.22, y - 1.2, 0.0, "south")
    side = Face(scene, x + 1.22, y - 1.2, 0.0, "east")
    front.rect(0.16, 1.62, 2.28, 2.5, glass, 0.01)
    front.poly(((0.28, 2.0), (1.0, 2.0), (0.72, 2.42), (0.28, 2.42)), (110, 150, 196), 0.02)
    front.rect(1.19, 1.62, 1.25, 2.5, red, 0.02)
    side.rect(0.14, 1.62, 1.2, 2.5, glass, 0.01)
    for u in (0.5, 1.94):
        front.rect(u - 0.24, 1.14, u + 0.24, 1.42, lamp, 0.02, emit=(255, 244, 200))
    scene.box(x - 1.3, y - 1.32, 2.6, x + 1.3, y, 2.78, red, top=shade(red, 1.1))
    front = Face(scene, x - 1.3, y - 1.32, 0.0, "south")
    for u in (0.42, 0.98, 1.62, 2.18):
        front.box(u - 0.17, 2.58, u + 0.17, 2.8, 0.1, frame)
        front.rect(u - 0.12, 2.61, u + 0.12, 2.77, lamp, 0.11, emit=(255, 244, 200))
    scene.cylinder(x + 0.55, y - 0.5, 2.78, 2.86, 0.25, frame, steps=8)
    scene.cylinder(x + 0.55, y - 0.5, 2.86, 3.18, 0.2, (255, 170, 24), top=(255, 214, 110), steps=8,
                   emit=(255, 176, 40))
    scene.glow((x + 0.55, y - 0.5, 3.0), 9.0, (255, 170, 40), 0.5)
    scene.glow((x, y - 1.4, 2.7), 12.0, (255, 240, 200), 0.35)
    # The arms and the blade, a curved sheet of steel between two wings.
    for spot in (-0.5, 0.5):
        scene.box(x + spot - 0.13, y - 2.0, 0.45, x + spot + 0.13, y - 1.3, 0.75, frame)
    scene.box(x - 2.3, y - 2.15, 0.06, x + 2.3, y - 2.0, 1.3, steel, top=shade(red, 0.9), east=shade(red, 0.62))
    blade = Face(scene, x - 2.3, y - 2.15, 0.0, "south")
    if not scene.night:
        blade.rect(0.0, 0.06, 4.6, 0.26, shade(steel, 0.72), 0.01)
        blade.rect(0.0, 0.26, 4.6, 0.5, shade(steel, 0.86), 0.01)
        blade.rect(0.0, 1.0, 4.6, 1.18, shade(steel, 1.12), 0.01)
        blade.rect(0.0, 1.18, 4.6, 1.3, shade(steel, 1.25), 0.01)
    for spot in (-2.3, 2.16):
        scene.box(x + spot, y - 2.6, 0.06, x + spot + 0.14, y - 2.15, 1.3, steel, top=shade(red, 0.9))
    if scene.snow:
        for i in range(7):
            scene.oval((x - 1.9 + i * 0.63, y - 2.5, 0.0), 5.0, 2.6, SNOW_SHADE, dy=0.5)
            scene.oval((x - 1.9 + i * 0.63, y - 2.5, 0.12), 4.6, 2.3, SNOW)


def fuel_tank(scene, x, y0, y1, z, radius, color, band):
    """Paints a tank lying along the rows on two cradles, a band of colour around its middle."""
    scene.cast(x - radius, y0, x + radius, y1, z + radius)
    for y in (y0 + 0.45, y1 - 0.75):
        scene.box(x - radius * 0.8, y, 0.0, x + radius * 0.8, y + 0.3, z - radius * 0.55, (150, 150, 156))
    steps = 12
    middle = (y0 + y1) / 2.0
    for start, end, tone in ((middle + 0.28, y1, color), (middle - 0.28, middle + 0.28, band),
                             (y0, middle - 0.28, color)):
        for i in range(steps):
            a0 = math.radians(130.0 - 180.0 * i / steps)
            a1 = math.radians(130.0 - 180.0 * (i + 1) / steps)
            normal = (a0 + a1) / 2.0
            fill = shade(tone, light(math.cos(normal), 0.0, math.sin(normal)) * 1.04)
            if scene.snow and math.degrees(normal) > 52.0:
                fill = mix(SNOW, SNOW_COOL, 0.5 if math.degrees(normal) > 100.0 else 0.0)
            scene.poly([(x + radius * math.cos(a0), start, z + radius * math.sin(a0)),
                        (x + radius * math.cos(a1), start, z + radius * math.sin(a1)),
                        (x + radius * math.cos(a1), end, z + radius * math.sin(a1)),
                        (x + radius * math.cos(a0), end, z + radius * math.sin(a0))], fill)
    cap = [(x + radius * math.cos(math.tau * i / 28), y0, z + radius * math.sin(math.tau * i / 28)) for i in range(28)]
    scene.poly(cap, shade(color, SOUTH))
    rim = [(x + radius * 0.8 * math.cos(math.tau * i / 28), y0, z + radius * 0.8 * math.sin(math.tau * i / 28))
           for i in range(28)]
    scene.poly(rim, shade(color, 0.93))
    scene.cylinder(x, middle + 0.9, z + radius - 0.03, z + radius + 0.22, 0.16, (120, 124, 132), steps=8,
                   top=SNOW if scene.snow else None)


def scene_groomer_garage(scene):
    """The shed of the snow groomers: three wide roll-up doors, one open on a red machine, a fuel tank beside it."""
    x0, y0, x1, y1 = 2.0, 3.9, 17.0, 9.3
    eave = 4.7
    tall = 3.6
    concrete = (208, 204, 196)
    wood = WOOD[1]
    roof = (98, 106, 124)
    bays = (0.75, 5.55, 10.35)
    wide = 3.9
    scene.cast(x0, y0, x1, y1, 5.4)
    # The apron of concrete in front of the doors, with the marks of the tracks.
    floor(scene, [(0.8, 0.5), (19.4, 0.5), (19.4, y0), (0.8, y0)], (240, 245, 252) if scene.snow else (188, 186, 182))
    floor(scene, [(x1, y0), (19.8, y0), (19.8, 9.6), (x1, 9.6)], (240, 245, 252) if scene.snow else (176, 174, 172))
    if not scene.night:
        for index, left in enumerate(bays):
            middle = x0 + left + wide / 2.0
            for side in (-1.32, 1.32):
                for i in range(int((y0 - 0.7) / 0.32)):
                    if scene.snow:
                        floor_line(scene, [(middle + side - 0.48, y0 - 0.2 - i * 0.32),
                                           (middle + side + 0.48, y0 - 0.2 - i * 0.32)], 0.9, SNOW_SHADE,
                                   0.75 if index == 2 else 0.4)
                    elif index == 2 or chance("mark", index, side, i) < 0.5:
                        floor_line(scene, [(middle + side - 0.48, y0 - 0.2 - i * 0.32),
                                           (middle + side + 0.48, y0 - 0.2 - i * 0.32)], 0.8, (120, 120, 126), 0.3)
        if not scene.snow:
            for x in (x0 + bays[1] - 0.45, x0 + bays[2] - 0.45):
                floor_line(scene, [(x, 0.9), (x, y0 - 0.2)], 0.9, (236, 206, 90), 0.75)
    # The rack of the poles which mark the runs, behind the shed.
    scene.line([(1.2, 3.6, 0.0), (1.2, 3.6, 1.25)], 1.3, DARK_WOOD)
    scene.line([(1.2, 3.6, 1.2), (1.2, 1.5, 1.2)], 1.3, DARK_WOOD)
    for i in range(6):
        y = 3.4 - i * 0.34
        tone = ((240, 120, 40), (214, 52, 48), (40, 104, 190))[i % 3]
        scene.line([(1.85, y, 0.02), (1.12, y, 1.95)], 1.1, tone)
        scene.line([(1.21, y, 1.7), (1.12, y, 1.95)], 1.1, (30, 30, 36))
    scene.line([(1.2, 1.5, 0.0), (1.2, 1.5, 1.25)], 1.3, DARK_WOOD)
    # The walls: concrete below, boards above, the three doors on the long side.
    scene.box(x0, y0, 0.0, x1, y1, 1.1, concrete)
    scene.box(x0, y0, 1.1, x1, y1, eave, wood)
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    south.planks(0.0, 1.1, x1 - x0, eave, upright=True)
    east.planks(0.0, 1.1, y1 - y0, eave, upright=True)
    south.rect(0.0, 1.1, x1 - x0, 1.22, shade(concrete, 0.86), 0.01)
    east.rect(0.0, 1.1, y1 - y0, 1.22, shade(concrete, 0.86), 0.01)
    for index, left in enumerate(bays):
        sectional_door(south, left, left + wide, tall, ("groomer-bay", index), 2.95 if index == 2 else 0.0)
    door(east, 1.15, 1.1, 2.15, key="groomer-side", color=(120, 50, 44))
    window(east, 3.55, 1.6, 1.5, 1.3, ("groomer", "e"), lit=1.0)

    def emblem():
        spot = east.at((y1 - y0) / 2.0, eave + 0.1, 0.2)
        if not scene.night:
            plaque(scene, spot, 5.2, (206, 48, 46))
            scene.sprite(spot, ((-3.6, 2.2), (-0.8, -2.6), (0.5, -0.5), (1.5, -1.7), (3.6, 2.2)), (250, 246, 236))
    gable(scene, x0, y0, x1, y1, eave, 1.55, "x", wall=wood, key="groomer-garage", decorate=emblem, over=0.7,
          tile=roof, edge=(176, 146, 114))
    ridge = eave + 1.55
    half = (y1 - y0) / 2.0
    if not scene.snow and not scene.night:
        # The seams of the sheets of the roof.
        for i in range(1, 14):
            x = x0 - 0.7 + i * (x1 - x0 + 1.4) / 14.0
            scene.line([(x, y0 - 0.66, eave - 0.66 * 1.55 / half), (x, y0 + half, ridge)], 0.55, (40, 44, 60), 0.2)
    if not scene.snow:
        # The roof lights of the workshop, lit at night.
        for left in (3.4, 8.2, 13.0):
            corners = [(left + a, y0 + t * half, eave + t * 1.55 + 0.04) for a, t in
                       ((0.0, 0.3), (2.0, 0.3), (2.0, 0.72), (0.0, 0.72))]
            scene.poly(corners, (190, 196, 206))
            inner = [(left + a, y0 + t * half, eave + t * 1.55 + 0.05) for a, t in
                     ((0.12, 0.34), (1.88, 0.34), (1.88, 0.68), (0.12, 0.68))]
            scene.poly(inner, (108, 140, 168), emit=(255, 222, 156, 0.85))
            scene.line([(left + 1.0, y0 + 0.34 * half, eave + 0.34 * 1.55 + 0.06),
                        (left + 1.0, y0 + 0.68 * half, eave + 0.68 * 1.55 + 0.06)], 0.7, (190, 196, 206))
    for x in (5.2, 11.6):
        scene.cylinder(x, (y0 + y1) / 2.0, ridge - 0.2, ridge + 0.75, 0.26, (150, 154, 162), steps=8)
        scene.cylinder(x, (y0 + y1) / 2.0, ridge + 0.75, ridge + 0.9, 0.4, (110, 114, 124), steps=8,
                       top=SNOW if scene.snow else None)
    # The machine in the open bay, and the snow which the shed keeps off the two others.
    groomer_nose(scene, x0 + bays[2] + wide / 2.0, y0)
    scene.pool(x0 + bays[2] + wide / 2.0, y0 - 3.1, 3.0, WARM, 0.42)
    if scene.snow:
        for x, y, size in ((18.4, 1.9, 1.0), (18.9, 1.1, 0.75), (17.6, 1.2, 0.6)):
            scene.oval((x, y, 0.0), 13.0 * size, 7.0 * size, SNOW_SHADE, dy=1.5, dx=1.0)
            scene.oval((x, y, 0.45 * size), 12.0 * size, 7.5 * size, SNOW)
    # The fuel: a tank on its cradles beside the shed, and its pump.
    fuel_tank(scene, 18.5, 6.3, 9.3, 1.45, 0.8, (236, 236, 230), (206, 48, 46))
    scene.cast(18.3, 4.5, 18.9, 5.0, 1.6)
    scene.box(18.3, 4.5, 0.0, 18.9, 5.0, 0.14, (150, 150, 156))
    scene.box(18.36, 4.55, 0.14, 18.84, 4.95, 1.55, (206, 48, 46), top=SNOW if scene.snow else (170, 36, 40))
    pump = Face(scene, 18.36, 4.55, 0.0, "south")
    pump.rect(0.07, 0.95, 0.41, 1.4, (232, 236, 240), 0.01, emit=(190, 230, 255, 0.8))
    scene.line([(18.84, 4.75, 1.2), (19.15, 4.75, 0.6), (19.1, 4.75, 0.25), (18.84, 4.75, 0.75)], 0.8, (30, 30, 36))
    for x, y, tone in ((17.45, 3.5, (40, 104, 190)), (18.15, 3.35, (214, 170, 60))):
        scene.cast_round(x, y, 0.3, 0.9)
        scene.cylinder(x, y, 0.0, 0.9, 0.3, tone, top=SNOW if scene.snow else shade(tone, 1.15), steps=10)
    lamp_post(scene, 1.0, 0.8, 5.0, COOL_LIGHT, 0.8)


def scene_bus_station(scene):
    """A bus station: a shelter under a glass roof, benches, and two coaches behind it."""
    floor(scene, [(0.0, 0.0), (20.0, 0.0), (20.0, 10.0), (0.0, 10.0)], PAVING)
    floor(scene, [(0.0, 5.0), (20.0, 5.0), (20.0, 10.0), (0.0, 10.0)], ASPHALT)
    floor(scene, [(0.0, 4.75), (20.0, 4.75), (20.0, 5.0), (0.0, 5.0)], (236, 232, 222))
    if scene.snow:
        floor(scene, [(0.0, 0.0), (20.0, 0.0), (20.0, 10.0), (0.0, 10.0)], (240, 245, 252), 0.92)
        floor(scene, [(0.0, 5.3), (20.0, 5.3), (20.0, 9.0), (0.0, 9.0)], (150, 152, 160), 0.6)
    else:
        for i in range(8):
            floor_line(scene, [(0.4 + i * 2.6, 9.4), (1.6 + i * 2.6, 9.4)], 0.9, (236, 236, 232), 0.8)
    coach(scene, 0.8, 6.5, (206, 48, 46), "a")
    coach(scene, 10.4, 6.5, (40, 104, 190), "b")
    # The shelter: posts, a back of glass, a roof of glass on white ribs.
    x0, y0, x1, y1 = 3.0, 0.9, 17.0, 3.1
    tall = 2.9
    scene.cast(x0, y0, x1, y1, 1.6)
    steel = (236, 238, 240)
    for i in range(6):
        x = x0 + 0.2 + i * (x1 - x0 - 0.4) / 5.0
        scene.line([(x, y1 - 0.2, 0.0), (x, y1 - 0.2, tall + 0.35)], 1.4, steel)
    scene.poly([(x0 + 0.2, y1 - 0.2, 0.5), (x1 - 0.2, y1 - 0.2, 0.5), (x1 - 0.2, y1 - 0.2, 2.5),
                (x0 + 0.2, y1 - 0.2, 2.5)], (170, 214, 236), 0.3)
    for x in (4.2, 9.4, 13.4):
        scene.box(x, 2.15, 0.0, x + 2.2, 2.6, 0.45, (150, 104, 66), top=SNOW if scene.snow else None)
    for i in range(6):
        x = x0 + 0.2 + i * (x1 - x0 - 0.4) / 5.0
        scene.line([(x, y0 + 0.2, 0.0), (x, y0 + 0.2, tall)], 1.4, steel)
    low, high = tall, tall + 0.4
    scene.poly([(x0, y0, low), (x1, y0, low), (x1, y1, high), (x0, y1, high)],
               (236, 244, 252) if scene.snow else (160, 210, 236), 0.8 if scene.snow else 0.3)
    for i in range(8):
        x = x0 + i * (x1 - x0) / 7.0
        scene.line([(x, y0, low), (x, y1, high)], 1.1, steel)
    scene.line([(x0, y0, low), (x1, y0, low)], 1.6, steel)
    scene.line([(x0, y1, high), (x1, y1, high)], 1.4, steel)
    for i in range(5):
        x = x0 + 1.6 + i * 2.7
        scene.dot((x, y0 + 1.1, tall - 0.1), 1.3, (250, 244, 214), emit=(255, 244, 210))
        scene.glow((x, y0 + 1.1, tall - 0.1), 15.0, COOL_LIGHT, 0.5)
        scene.pool(x, y0 + 1.2, 2.2, COOL_LIGHT, 0.3)
    # The sign of the stop: a coach on blue, without a letter.
    for x in (1.4, 18.6):
        scene.line([(x, 0.7, 0.0), (x, 0.7, 3.0)], 1.2, (120, 124, 132))
        spot = (x, 0.7, 3.3)
        plaque(scene, spot, 4.4, (40, 96, 190))
        if not scene.night:
            scene.sprite(spot, ((-2.8, -1.8), (2.8, -1.8), (2.8, 1.5), (-2.8, 1.5)), (250, 250, 250))
            scene.sprite(spot, ((-2.2, -1.2), (2.2, -1.2), (2.2, 0.1), (-2.2, 0.1)), (40, 96, 190))
            scene.oval(spot, 0.8, 0.8, (250, 250, 250), dx=-1.6, dy=1.9)
            scene.oval(spot, 0.8, 0.8, (250, 250, 250), dx=1.6, dy=1.9)
    lamp_post(scene, 0.8, 4.4, 4.4, COOL_LIGHT, 0.7)
    lamp_post(scene, 19.2, 4.4, 4.4, COOL_LIGHT, 0.7)


def scene_ice_rink(scene):
    """An outdoor ice rink: ice inside white boards, floodlights and a small hut."""
    outline = rounded(1.4, 1.4, 18.6, 13.6, 3.0)
    ice = (216, 236, 248)
    floor(scene, rounded(0.9, 0.9, 19.1, 14.1, 3.4), (240, 245, 252) if scene.snow else PAVING)
    floor(scene, outline, ice, emit=(170, 214, 255, 0.28))
    if not scene.night:
        floor_line(scene, [(10.0, 1.5), (10.0, 13.5)], 1.6, (224, 90, 90), 0.75)
        for x in (5.4, 14.6):
            floor_line(scene, [(x, 1.6), (x, 13.4)], 1.2, (90, 140, 220), 0.6)
        scene.target = "ground"
        ring = [(10.0 + 2.0 * math.cos(math.tau * i / 40.0), 7.5 + 2.0 * math.sin(math.tau * i / 40.0), 0.0)
                for i in range(41)]
        scene.line(ring, 1.1, (90, 140, 220), 0.6)
        for i in range(26):
            cx = between(3.0, 17.0, "mark-x", i)
            cy = between(3.0, 12.0, "mark-y", i)
            radius = between(0.8, 2.2, "mark-r", i)
            start = between(0.0, math.tau, "mark-a", i)
            arc = [(cx + radius * math.cos(start + k * 0.22), cy + radius * math.sin(start + k * 0.22), 0.0)
                   for k in range(7)]
            scene.line(arc, 0.5, (255, 255, 255), 0.75)
        scene.target = "main"
    # The hut of the skates, behind the rink.
    hx0, hy0, hx1, hy1 = 3.0, 15.2, 9.4, 18.9
    scene.cast(hx0, hy0, hx1, hy1, 3.4)
    scene.box(hx0, hy0, 0.0, hx1, hy1, 2.9, WOOD[1])
    south = Face(scene, hx0, hy0, 0.0, "south")
    east = Face(scene, hx1, hy0, 0.0, "east")
    south.planks(0.0, 0.0, hx1 - hx0, 2.9)
    east.planks(0.0, 0.0, hy1 - hy0, 2.9)
    door(south, 1.2, 1.1, 2.0, key="rink-door")
    south.rect(2.4, 1.0, 5.8, 2.3, FRAME, 0.02)
    south.rect(2.55, 1.15, 5.65, 2.15, (60, 50, 50), 0.03, emit=mix(WARM, WARM_DEEP, 0.3))
    if not scene.night:
        for i in range(6):
            south.rect(2.75 + i * 0.5, 1.3, 3.05 + i * 0.5, 1.55, pick(CLOTHES, "skate", i), 0.04)
            south.rect(2.75 + i * 0.5, 1.25, 3.1 + i * 0.5, 1.3, (220, 224, 230), 0.04)
    south.box(2.3, 0.85, 5.9, 1.0, 0.4, (176, 132, 88), top=SNOW if scene.snow else None)
    door(east, 1.9, 1.0, 2.0, key="rink-side")
    gable(scene, hx0, hy0, hx1, hy1, 2.9, 1.7, "x", wall=WOOD[1], key="rink", over=0.6)
    for x in (11.0, 13.4, 15.8):
        scene.box(x, 15.0, 0.0, x + 1.8, 15.45, 0.45, (150, 104, 66), top=SNOW if scene.snow else None)
    fir(scene, 17.6, 17.2, 6.0, "rink-fir")
    fir(scene, 15.6, 18.2, 4.4, "rink-fir-b")
    # The masts at the back, the boards, then the boards in front.
    white = (244, 244, 246)

    def boards(front):
        curtain(scene, outline, 0.0, 1.05, white, front)
        if not scene.night:
            curtain(scene, outline, 0.0, 0.22, (240, 196, 60), front)
            curtain(scene, outline, 0.93, 1.05, (206, 48, 46) if not scene.snow else SNOW, front)

    def mast(x, y):
        scene.line([(x, y, 0.0), (x, y, 6.4)], 1.5, (150, 154, 160))
        scene.box(x - 0.5, y - 0.2, 6.3, x + 0.5, y + 0.2, 6.8, (70, 74, 84), south=(250, 246, 220),
                  top=SNOW if scene.snow else None)
        scene.dot((x, y - 0.2, 6.55), 2.6, (255, 250, 226), emit=(255, 250, 230))
        scene.glow((x, y - 0.2, 6.55), 26.0, COOL_LIGHT, 0.8)
    mast(1.0, 14.2)
    mast(19.0, 14.2)
    boards(False)
    for x, y in ((6.0, 7.6), (14.0, 7.6), (10.0, 4.4), (10.0, 10.6)):
        scene.pool(x, y, 5.6, COOL_LIGHT, 0.3)
    boards(True)
    mast(1.0, 0.9)
    mast(19.0, 0.9)


def vault_point(x, y0, y1, low, rise, angle):
    """A point of a round vault over a hall, which spans the rows: the angle goes from its front to its back."""
    middle = (y0 + y1) / 2.0
    half = (y1 - y0) / 2.0
    return (x, middle - half * math.cos(angle), low + rise * math.sin(angle))


def scene_pool(scene):
    """A spa and swimming pool: a hall under a large vault of glass, a warm pool outside, steam."""
    x0, y0, x1, y1 = 2.2, 5.6, 16.6, 17.6
    low, rise = 2.6, 5.2
    stone = STONE
    water = (60, 186, 212)
    deep = (36, 150, 190)
    steel = (244, 246, 248)
    aqua = (120, 226, 240)
    scene.cast(x0, y0, x1, y1, 6.0)
    floor(scene, [(1.0, 0.8), (13.4, 0.8), (13.4, 5.6), (1.0, 5.6)], (240, 245, 252) if scene.snow else DECK)
    if not scene.snow and not scene.night:
        for i in range(1, 12):
            floor_line(scene, [(1.0, 0.8 + i * 0.4), (13.4, 0.8 + i * 0.4)], 0.5, (120, 84, 52), 0.3)
    basin = rounded(2.4, 1.6, 10.6, 4.8, 1.3)
    floor(scene, rounded(2.1, 1.3, 10.9, 5.1, 1.5), (226, 222, 214))
    floor(scene, basin, water, emit=aqua)
    if not scene.night:
        floor(scene, rounded(2.9, 2.1, 7.4, 3.6, 0.7), (110, 214, 232), 0.7)
        floor_line(scene, [(3.4, 4.2), (5.4, 4.3), (7.0, 4.1)], 0.7, (236, 252, 255), 0.8)
        floor_line(scene, [(6.4, 2.2), (8.6, 2.3), (9.8, 2.6)], 0.7, (236, 252, 255), 0.8)
    scene.pool(6.4, 3.2, 5.6, aqua, 0.42)
    # The hall: its floor and its pool seen through the glass, the back wall, then the walls in front.
    scene.poly([(x0, y0, 0.3), (x1, y0, 0.3), (x1, y1, 0.3), (x0, y1, 0.3)], (226, 222, 214))
    inner = [(x, y, 0.32) for x, y in rounded(x0 + 1.6, y0 + 2.4, x1 - 1.6, y1 - 2.4, 1.4)]
    scene.poly(inner, deep, emit=aqua)
    if not scene.night:
        for k in range(1, 5):
            y = y0 + 2.4 + k * (y1 - y0 - 4.8) / 5.0
            scene.line([(x0 + 2.2, y, 0.33), (x1 - 2.2, y, 0.33)], 0.7, (210, 240, 250), 0.7)
        scene.poly([(x, y, 0.33) for x, y in rounded(x0 + 2.4, y0 + 3.0, x0 + 8.0, y0 + 5.2, 0.9)], water, 0.7)
    # The far end and the far side of the vault, seen from inside.
    steps = 12
    scene.poly([vault_point(x0, y0, y1, low, rise, math.pi * i / 24.0) for i in range(25)] + [(x0, y1, 0.3),
                                                                                             (x0, y0, 0.3)],
               (176, 206, 222), 0.75)
    scene.box(x0, y1 - 0.3, 0.3, x1, y1, low, stone)
    for i in range(steps // 2, steps):
        a0 = math.pi * i / steps
        a1 = math.pi * (i + 1) / steps
        scene.poly([vault_point(x0, y0, y1, low, rise, a0), vault_point(x1, y0, y1, low, rise, a0),
                    vault_point(x1, y0, y1, low, rise, a1), vault_point(x0, y0, y1, low, rise, a1)],
                   (150, 196, 220), 0.5)
    for x, y in ((3.2, 15.8), (4.6, 15.8), (13.6, 15.8), (15.0, 15.8)):
        scene.box(x, y, 0.3, x + 0.8, y + 1.5, 0.6, (250, 246, 236))
    palm = (60, 130, 80)
    for x, y in ((3.4, 7.2), (15.4, 16.2)):
        scene.box(x - 0.3, y - 0.3, 0.3, x + 0.3, y + 0.3, 0.8, (150, 110, 76))
        for k in range(7):
            angle = math.tau * k / 7.0
            scene.line([(x, y, 0.8), (x + 0.5 * math.cos(angle), y + 0.5 * math.sin(angle), 2.2),
                        (x + 1.1 * math.cos(angle), y + 1.1 * math.sin(angle), 1.9)], 1.3, palm)
    # The low walls in front and their doors.
    scene.box(x0, y0, 0.0, x1, y0 + 0.3, low, stone)
    scene.box(x1 - 0.3, y0, 0.0, x1, y1, low, stone)
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    south.rect(0.0, low - 0.5, x1 - x0, low, WOOD[0], 0.01)
    east.rect(0.0, low - 0.5, y1 - y0, low, WOOD[0], 0.01)
    for i in range(6):
        u = 1.3 + i * 2.35
        if i == 1:
            door(south, u, 1.6, 2.0, key="pool-door", glass=True)
        else:
            window(south, u, 0.75, 1.6, 1.2, ("pool-s", i), lit=1.0, glass=(60, 130, 150))
    for i in range(5):
        u = 1.4 + i * 2.3
        if i == 2:
            door(east, u, 1.8, 2.0, key="pool-side", glass=True)
        else:
            window(east, u, 0.75, 1.5, 1.2, ("pool-e", i), lit=1.0, glass=(60, 130, 150))
    # The near end and the near side of the vault, glass on white ribs.
    end = [vault_point(x1, y0, y1, low, rise, math.pi * i / 24.0) for i in range(25)]
    scene.poly(end, (190, 226, 242), 0.42, emit=(150, 232, 244, 0.42))
    for i in range(1, 6):
        angle = math.pi * i / 6.0
        scene.line([((x1), (y0 + y1) / 2.0, low), vault_point(x1, y0, y1, low, rise, angle)], 1.0, steel)
    scene.line(end, 1.8, steel)
    for i in range(steps // 2 + 1):
        a0 = math.pi * i / steps
        a1 = math.pi * (i + 1) / steps
        middle = (a0 + a1) / 2.0
        tone = mix((150, 206, 236), (236, 248, 255), max(0.0, math.sin(middle)) ** 2.0)
        cover = 0.5
        if scene.snow and (i < 2 or i >= steps // 2):
            tone, cover = SNOW, 0.93
        scene.poly([vault_point(x0, y0, y1, low, rise, a0), vault_point(x1, y0, y1, low, rise, a0),
                    vault_point(x1, y0, y1, low, rise, a1), vault_point(x0, y0, y1, low, rise, a1)],
                   tone, cover, emit=(150, 232, 244, 0.34))
    for i in range(steps // 2 + 2):
        angle = math.pi * i / steps
        scene.line([vault_point(x0, y0, y1, low, rise, angle), vault_point(x1, y0, y1, low, rise, angle)],
                   0.8 if i else 1.6, steel)
    for k in range(9):
        x = x0 + (x1 - x0) * k / 8.0
        scene.line([vault_point(x, y0, y1, low, rise, math.pi * i / 24.0) for i in range(15)], 1.1, steel)
    scene.glow((9.4, 11.6, 4.0), 60.0, aqua, 0.34)
    steam(scene, 9.4, 11.6, low + rise, "hall", 6, 1.4, 3.4, 8.0)
    # Around the warm pool: loungers, steam.
    steam(scene, 4.6, 3.2, 0.3, "bath-a", 6, 1.0, 2.8, 6.5)
    steam(scene, 8.4, 3.0, 0.3, "bath-b", 6, 1.0, 3.0, 6.5)
    for x in (11.4, 12.4):
        scene.box(x, 1.6, 0.0, x + 0.7, 3.4, 0.35, (250, 246, 236), top=SNOW if scene.snow else None)
        scene.box(x, 3.4, 0.0, x + 0.7, 3.55, 0.9, (250, 246, 236))
    parasol(scene, 12.3, 4.4, ((40, 150, 180), (250, 246, 238)))
    lamp_post(scene, 1.4, 1.2, 3.4)
    lamp_post(scene, 13.0, 1.2, 3.4)
    fir(scene, 18.2, 14.0, 6.6, "pool-fir")
    bush(scene, 17.8, 7.0, 0.9, "pool-bush")
    bush(scene, 15.6, 2.4, 0.8, "pool-bush-b")


def scene_lift_station(scene):
    """The valley station of the lifts: a red band, glass walls, cabins inside, racks of skis outside."""
    x0, y0, x1, y1 = 3.0, 5.4, 25.0, 16.6
    glass_top, band_top = 5.2, 6.5
    steel = (240, 242, 244)
    scene.cast(x0, y0, x1, y1, 7.0)
    floor(scene, [(1.0, 0.8), (29.0, 0.8), (29.0, 5.4), (1.0, 5.4)], (240, 245, 252) if scene.snow else PAVING)
    floor(scene, [(25.0, 5.4), (29.0, 5.4), (29.0, 17.0), (25.0, 17.0)], (240, 245, 252) if scene.snow else PAVING)
    fir(scene, 1.6, 15.6, 7.0, "station-fir")
    scene.box(x0, y0, 0.0, x1, y1, band_top, STATION_PANEL)
    south = Face(scene, x0, y0, 0.0, "south")
    east = Face(scene, x1, y0, 0.0, "east")
    lit = (255, 222, 156, 0.78)
    # The long wall of glass, and the cabins seen through it.
    south.rect(0.6, 0.5, 21.4, glass_top, (54, 76, 100), 0.01, emit=lit)
    for _, (u, color) in enumerate(((3.0, STATION_RED), (7.4, (40, 104, 190)), (11.8, STATION_RED),
                                    (16.2, (246, 190, 40)))):
        gondola_cabin(south, u, 1.2, color, 0.012)
    if not scene.night:
        south.rect(0.6, 0.5, 21.4, glass_top, STATION_GLASS, 0.02, 0.5)
        south.poly(((0.6, glass_top), (6.0, glass_top), (2.4, 0.5), (0.6, 0.5)), (190, 226, 244), 0.03, 0.16)
        south.poly(((9.0, glass_top), (11.2, glass_top), (7.6, 0.5), (5.4, 0.5)), (190, 226, 244), 0.03, 0.16)
    for i in range(9):
        south.rect(0.6 + i * 2.6 - 0.09, 0.5, 0.6 + i * 2.6 + 0.09, glass_top, steel, 0.04)
    south.rect(0.6, 2.9, 21.4, 3.02, steel, 0.04)
    south.rect(0.0, 0.0, 22.0, 0.5, (150, 154, 160), 0.02)
    south.rect(8.3, 0.0, 11.1, 2.9, steel, 0.05)
    south.rect(8.45, 0.0, 10.95, 2.75, (66, 96, 124), 0.06, emit=(255, 240, 200))
    south.rect(9.65, 0.0, 9.75, 2.75, steel, 0.07)
    # The end: the mouth where the cabins leave, one of them on its way out, and a door.
    east.rect(0.6, 0.5, 4.2, glass_top, (54, 76, 100), 0.01, emit=lit)
    if not scene.night:
        east.rect(0.6, 0.5, 4.2, glass_top, STATION_GLASS, 0.02, 0.5)
    for u in (0.6, 2.4, 4.2):
        east.rect(u - 0.09, 0.5, u + 0.09, glass_top, steel, 0.04)
    east.rect(0.6, 2.9, 4.2, 3.02, steel, 0.04)
    east.rect(0.0, 0.0, 4.6, 0.5, (150, 154, 160), 0.02)
    east.rect(1.5, 0.0, 3.3, 2.75, steel, 0.05)
    east.rect(1.65, 0.0, 3.15, 2.6, (66, 96, 124), 0.06, emit=(255, 240, 200))
    east.rect(5.2, 0.9, 10.6, glass_top + 0.3, (40, 44, 56), 0.01, emit=(255, 226, 170, 0.55))
    if not scene.night:
        east.rect(5.2, 0.9, 10.6, 1.05, (240, 196, 60), 0.02)
        east.line(((7.9, glass_top + 0.3), (7.9, 4.75)), 1.0, (90, 94, 104), 0.02)
        east.rect(6.2, glass_top - 0.35, 9.6, glass_top - 0.1, (110, 114, 124), 0.02)
    gondola_cabin(east, 7.9, 1.5, STATION_RED, 0.6)
    # The red band and the roof.
    scene.box(x0 - 0.15, y0 - 0.15, glass_top, x1 + 0.15, y1 + 0.15, band_top, STATION_RED)
    for face, u in ((south, 11.0), (east, 5.6)):
        spot = face.at(u + 0.15, (glass_top + band_top) / 2.0, 0.2)
        if not scene.night:
            scene.oval(spot, 5.2, 5.6, (250, 250, 250))
            scene.oval(spot, 2.6, 2.4, STATION_RED, dy=0.9)
            scene.trace(spot, ((0.0, -1.4), (0.0, -3.6)), 0.8, STATION_RED)
            scene.trace(spot, ((-3.4, -3.0), (3.4, -4.0)), 0.7, STATION_RED)
    gable(scene, x0, y0, x1, y1, band_top, 1.5, "x", wall=STATION_PANEL, key="station", over=0.9, tile=STATION_ROOF,
          edge=(226, 228, 232), boards=False)
    # The forecourt: racks of skis, the gates.
    for x, key, boards in ((4.0, "station-a", False), (7.2, "station-b", False), (16.4, "station-c", True),
                           (19.6, "station-d", False)):
        y = 3.6
        scene.cast(x - 0.2, y - 0.1, x + 2.3, y + 0.5, 1.4)
        scene.line([(x - 0.15, y + 0.42, 0.0), (x - 0.15, y + 0.42, 1.35), (x + 2.25, y + 0.42, 1.35),
                    (x + 2.25, y + 0.42, 0.0)], 1.3, (120, 124, 132))
        for i in range(5 if boards else 9):
            color = pick(CLOTHES, key, i)
            px = x + i * (0.45 if boards else 0.25)
            tall = between(1.3, 1.5, key, "t", i) if boards else between(1.6, 1.95, key, "t", i)
            scene.line([(px, y, 0.03), (px, y + 0.4, tall)], 2.7 if boards else 1.2, color)
    for i in range(4):
        x = 11.2 + i * 0.9
        scene.box(x, 3.0, 0.0, x + 0.2, 4.4, 1.0, (150, 154, 160), top=SNOW if scene.snow else None)
        scene.dot((x + 0.1, 3.0, 1.1), 1.0, (60, 200, 110), emit=(90, 240, 140))
    lamp_post(scene, 1.6, 1.4, 4.4, COOL_LIGHT, 0.7)
    lamp_post(scene, 28.2, 1.4, 4.4, COOL_LIGHT, 0.7)
    lamp_post(scene, 28.2, 16.2, 4.4, COOL_LIGHT, 0.7)
    bush(scene, 26.6, 3.0, 0.8, "station-bush")


# --- The ground -----------------------------------------------------------------------------------------------------

# The factor of the larger drawing of a cell of the ground, the cells in a row of a sheet and their number.
GROUND_SCALE = 3
GROUND_ROW = 8
GROUND_CELLS = 22
# The road: half the width of its roadway and of the whole with its kerbs, in metres.
ROAD_HALF = 1.9
KERB_HALF = 2.25
ROAD = (190, 182, 168)
KERB = (226, 220, 206)
NOISES = {}


def noise(seed, slope, size=256):
    """A noise of mean 0 and deviation 1 which tiles in both directions, made in the frequency domain."""
    name = (seed, slope, size)
    if name not in NOISES:
        rng = numpy.random.default_rng(seed)
        spectrum = numpy.fft.fft2(rng.standard_normal((size, size)))
        fy = numpy.fft.fftfreq(size)[:, None] * size
        fx = numpy.fft.fftfreq(size)[None, :] * size
        radius = numpy.hypot(fx, fy)
        radius[0, 0] = 1.0
        spectrum *= radius ** -slope * numpy.exp(-(radius / (size * 0.3)) ** 2)
        spectrum[0, 0] = 0.0
        field = numpy.fft.ifft2(spectrum).real
        NOISES[name] = field / field.std()
    return NOISES[name]


def sample(field, u, v):
    """Reads a tiling noise at cell coordinates, one tile for a cell, between its points."""
    size = field.shape[0]
    x = numpy.mod(u, 1.0) * size
    y = numpy.mod(v, 1.0) * size
    x0 = numpy.floor(x).astype(int) % size
    y0 = numpy.floor(y).astype(int) % size
    x1 = (x0 + 1) % size
    y1 = (y0 + 1) % size
    fx = x - numpy.floor(x)
    fy = y - numpy.floor(y)
    return ((field[y0, x0] * (1.0 - fx) + field[y0, x1] * fx) * (1.0 - fy)
            + (field[y1, x0] * (1.0 - fx) + field[y1, x1] * fx) * fy)


def cell_grid(shift=0.0):
    """The cell coordinates of each point of the larger drawing of a cell: u along the columns, v along the rows.

    The diamond of the cell is 0 to 1 in both, and the corners of the rectangle are beyond it.
    """
    height, width = CELL_H * GROUND_SCALE, CELL_W * GROUND_SCALE
    ys, xs = numpy.mgrid[0:height, 0:width]
    a = ((xs + 0.5) / GROUND_SCALE + shift) / CELL_W
    b = ((ys + 0.5) / GROUND_SCALE + shift - CELL_H / 2.0) / CELL_H
    return a + b, a - b


def inside(u, v):
    """How far a point is inside the diamond of its cell: 0 on its edges and beyond, 1 well inside."""
    return smooth(0.02, 0.26, numpy.minimum(numpy.minimum(u, 1.0 - u), numpy.minimum(v, 1.0 - v)))


def relief(u, v, variant):
    """The height of the soft relief of a meadow: the same on the edges of every cell, its own inside."""
    common = 0.34 * sample(noise(11, 2.4), u, v) + 0.16 * sample(noise(12, 2.2), u * 2.0, v * 2.0)
    own = sample(noise(20 + variant, 2.6), u * 0.5 + 0.21 * variant, v * 0.5 + 0.13 * variant)
    return common + inside(u, v) * own * 1.1


def meadow(u, v, variant, snowy):
    """The colours of a meadow, or of its snow."""
    height = relief(u, v, variant)
    grain = sample(noise(13, 1.2), u * 3.0 + v, v * 3.0 - u)
    if snowy:
        du, dv = cell_grid(1.2)
        slope = numpy.clip((relief(du, dv, variant) - height) * 6.0, -1.0, 1.0)
        shadow = numpy.clip(-slope, 0.0, 1.0)[..., None]
        tint = numpy.clip(0.5 - height * 0.22, 0.0, 1.0)[..., None]
        base = numpy.array((244.0, 249.0, 255.0)) + (numpy.array((232.0, 242.0, 253.0)) - (244.0, 249.0, 255.0)) * tint
        color = base + (numpy.array((196.0, 218.0, 244.0)) - base) * shadow * 0.85
        return color + numpy.clip(slope, 0.0, 1.0)[..., None] * 8.0 + grain[..., None] * 0.8
    color = numpy.array(MEADOW, dtype=float) + height[..., None] * numpy.array((8.0, 8.5, 4.0))
    return color + grain[..., None] * numpy.array((3.5, 4.0, 2.5))


def scatter(layer, variant, snowy, keep, tufts, flowers):
    """Draws tufts and flowers over a cell, well inside its diamond, where keep allows: an array of the cell."""
    draw = ImageDraw.Draw(layer)
    scale = GROUND_SCALE
    placed = 0
    for i in range(400):
        if placed >= tufts + flowers:
            break
        cu = between(0.1, 0.9, "tuft-u", variant, i)
        cv = between(0.1, 0.9, "tuft-v", variant, i)
        x = (cu + cv) * CELL_W / 2.0 * scale
        y = (CELL_H / 2.0 + (cu - cv) * CELL_H / 2.0) * scale
        if not keep[min(keep.shape[0] - 1, int(y)), min(keep.shape[1] - 1, int(x))]:
            continue
        if placed < tufts:
            dark = (112, 106, 70) if snowy else (96, 124, 72)
            pale = (150, 142, 96) if snowy else (164, 178, 104)
            for k in range(4):
                lean = (k - 1.5) * 1.5 * scale + between(-0.6, 0.6, "lean", variant, i, k) * scale
                tall = between(2.6, 4.4, "tall", variant, i, k) * scale
                draw.line((x + (k - 1.5) * 0.7 * scale, y, x + lean, y - tall),
                          fill=(pale if k == 1 else dark) + (255,), width=max(1, int(scale * 0.8)))
        elif not snowy:
            tone = pick(((250, 246, 236), (246, 220, 96), (232, 130, 160), (170, 150, 220)), "flower", variant, i)
            for k in range(1 + int(chance("bunch", variant, i) * 3)):
                fx = x + between(-3.0, 3.0, "fx", variant, i, k) * scale
                fy = y + between(-1.5, 1.5, "fy", variant, i, k) * scale
                r = 0.75 * scale
                draw.ellipse((fx - r, fy - r, fx + r, fy + r), fill=tone + (255,))
        placed += 1


def road_distance(u, v, mask):
    """The distance in metres from each point to the middle line of a road, and where its dashes go.

    Beyond an edge of the diamond the road goes on straight where it leaves by this edge, and stops elsewhere, as in
    the neighbour of the cell.
    """
    x = u * METRES
    y = v * METRES
    half = METRES / 2.0
    far = numpy.full(x.shape, 99.0)
    arms = {1: numpy.where(y >= half, numpy.abs(x - half), numpy.hypot(x - half, y - half)),
            2: numpy.where(x >= half, numpy.abs(y - half), numpy.hypot(x - half, y - half)),
            4: numpy.where(y <= half, numpy.abs(x - half), numpy.hypot(x - half, y - half)),
            8: numpy.where(x <= half, numpy.abs(y - half), numpy.hypot(x - half, y - half))}
    along = {1: y - half, 2: x - half, 4: half - y, 8: half - x}
    corners = {3: (METRES, METRES), 6: (METRES, 0.0), 12: (0.0, 0.0), 9: (0.0, METRES)}
    dash = numpy.zeros(x.shape, dtype=bool)
    if mask == 0:
        distance = numpy.hypot(x - half, y - half) - 0.9
    elif mask in corners:
        cx, cy = corners[mask]
        radius = numpy.hypot(x - cx, y - cy)
        distance = numpy.abs(radius - half)
        angle = numpy.arctan2(numpy.abs(y - cy), numpy.abs(x - cx)) / (math.pi / 2.0) * 7.5
        dash = numpy.abs(numpy.mod(angle, 2.5) - 1.25) < 0.5
    else:
        count = bin(mask).count("1")
        rows = numpy.minimum(arms[1] if mask & 1 else far, arms[4] if mask & 4 else far)
        columns = numpy.minimum(arms[2] if mask & 2 else far, arms[8] if mask & 8 else far)
        gap = numpy.maximum(1.6 - numpy.abs(rows - columns), 0.0) / 1.6
        distance = numpy.minimum(rows, columns) - gap * gap * 0.4
        for bit, arm in arms.items():
            if mask & bit:
                start = 0.0 if count <= 2 else 2.5
                dash |= (numpy.abs(numpy.mod(along[bit], 2.5) - 1.25) < 0.5) & (along[bit] > start) & (arm < 1.0)
    # Beyond the edges, the neighbour: a straight road where this one leaves, nothing elsewhere.
    for bit, beyond, across, run in ((1, y > METRES, numpy.abs(x - half), y), (2, x > METRES, numpy.abs(y - half), x),
                                     (4, y < 0.0, numpy.abs(x - half), y), (8, x < 0.0, numpy.abs(y - half), x)):
        distance = numpy.where(beyond, across if mask & bit else far, distance)
        dash = numpy.where(beyond, (numpy.abs(numpy.mod(run, 2.5) - 1.25) < 0.5) if mask & bit else False, dash)
    return distance, dash


def bank(distance, u, v):
    """The height of the banks of snow along a road, uneven along it."""
    lump = 0.75 + 0.25 * sample(noise(15, 1.6), u * 2.0, v * 2.0)
    return numpy.exp(-((distance - KERB_HALF - 0.35) / 0.5) ** 2) * lump


def cell_road(mask, snowy):
    """The larger drawing of a cell of road."""
    u, v = cell_grid()
    variant = mask % 4
    distance, dash = road_distance(u, v, mask)
    color = meadow(u, v, variant, snowy)
    grain = sample(noise(14, 1.4), u * 3.0, v * 3.0)[..., None]
    road = numpy.array(ROAD, dtype=float) + grain * 2.6
    kerb = numpy.array(KERB, dtype=float) + grain * 1.5
    if snowy:
        road = numpy.array((170.0, 170.0, 172.0)) + grain * 2.6
        patch = sample(noise(16, 1.7), u * 3.0, v * 3.0)
        white = smooth(0.0, 0.7, (distance - ROAD_HALF + 0.75) * 1.5 + patch * 0.5)[..., None]
        track = smooth(0.34, 0.1, numpy.abs(distance - 0.85))[..., None]
        road = road - track * 9.0
        road = road + (numpy.array((238.0, 243.0, 250.0)) - road) * white * 0.9
        kerb = numpy.array((240.0, 245.0, 252.0)) + grain
    soft = 0.09
    edge = smooth(KERB_HALF + 0.12 + soft, KERB_HALF + 0.12 - soft, distance)[..., None]
    color = color * (1.0 - 0.16 * edge) if not snowy else color
    color = color + (kerb - color) * smooth(KERB_HALF + soft, KERB_HALF - soft, distance)[..., None]
    line = numpy.array((150.0, 142.0, 130.0)) if not snowy else numpy.array((150.0, 156.0, 170.0))
    color = color + (line - color) * smooth(ROAD_HALF + 0.1 + soft, ROAD_HALF + 0.1 - soft, distance)[..., None] * 0.8
    color = color + (road - color) * smooth(ROAD_HALF + soft, ROAD_HALF - soft, distance)[..., None]
    if mask == 0:
        ring = smooth(0.16, 0.06, numpy.abs(distance + 0.9))[..., None]
        color = color + (kerb - color) * ring * 0.8
    mark = (smooth(0.13, 0.07, distance) * dash)[..., None]
    color = color + (numpy.array((238.0, 232.0, 214.0)) - color) * mark * (0.35 if snowy else 0.8)
    if snowy:
        height = bank(distance, u, v)
        du, dv = cell_grid(1.0)
        moved, _ = road_distance(du, dv, mask)
        slope = numpy.clip((bank(moved, du, dv) - height) * 3.0, -1.0, 1.0)
        cover = smooth(0.12, 0.5, height)[..., None]
        white = numpy.array((250.0, 252.0, 255.0)) + numpy.clip(slope, 0.0, 1.0)[..., None] * 5.0
        white = white + (numpy.array((176.0, 204.0, 238.0)) - white) * numpy.clip(-slope, 0.0, 1.0)[..., None]
        color = color + (white - color) * cover
    layer = to_image(numpy.concatenate((color, numpy.full(color.shape[:2] + (1,), 255.0)), axis=-1))
    scatter(layer, 10 + mask, snowy, (distance > KERB_HALF + 1.3) & (inside(u, v) > 0.6), 2, 0 if snowy else 2)
    return numpy.asarray(layer, dtype=float)


def cell_meadow(variant, snowy):
    """The larger drawing of a cell of meadow."""
    u, v = cell_grid()
    color = meadow(u, v, variant, snowy)
    layer = to_image(numpy.concatenate((color, numpy.full(color.shape[:2] + (1,), 255.0)), axis=-1))
    scatter(layer, variant, snowy, inside(u, v) > 0.55, (3, 5, 2, 4)[variant] - (1 if snowy else 0),
            0 if snowy else (3, 1, 4, 2)[variant])
    return numpy.asarray(layer, dtype=float)


def cell_paving(snowy):
    """The larger drawing of a cell of paving: rows of stones, eight across a cell, which join on every side."""
    u, v = cell_grid()
    rows = 8
    row = numpy.floor(v * rows)
    shifted = u * rows + numpy.mod(row, 2.0) * 0.5
    column = numpy.floor(shifted)
    fu = shifted - column
    fv = v * rows - row
    code = (numpy.mod(column, rows) * 7.0 + numpy.mod(row, rows) * 13.0)
    tone = numpy.mod(numpy.sin(code * 12.9898) * 43758.5453, 1.0)
    grain = sample(noise(14, 1.4), u * 3.0, v * 3.0)
    color = numpy.array(PAVING, dtype=float) + (tone[..., None] - 0.5) * numpy.array((18.0, 17.0, 15.0))
    color = color + grain[..., None] * 2.0
    joint = numpy.minimum(numpy.minimum(fu, 1.0 - fu), numpy.minimum(fv, 1.0 - fv))
    color = color + (numpy.array((150.0, 142.0, 130.0)) - color) * smooth(0.07, 0.03, joint)[..., None] * 0.75
    if snowy:
        height = 0.6 * sample(noise(17, 2.2), u, v) + 0.4 * sample(noise(18, 1.8), u * 2.0, v * 2.0)
        du, dv = cell_grid(1.0)
        moved = 0.6 * sample(noise(17, 2.2), du, dv) + 0.4 * sample(noise(18, 1.8), du * 2.0, dv * 2.0)
        cover = smooth(-0.1, 0.35, height)[..., None]
        slope = numpy.clip((moved - height) * 5.0, -1.0, 1.0)[..., None]
        white = numpy.array((246.0, 250.0, 255.0)) + (numpy.array((190.0, 214.0, 242.0)) - (246.0, 250.0, 255.0)) \
            * numpy.clip(-slope, 0.0, 1.0)
        color = color * 0.9 + (white - color * 0.9) * cover
    return numpy.concatenate((color, numpy.full(color.shape[:2] + (1,), 255.0)), axis=-1)


def cell_piste():
    """The larger drawing of a cell of groomed snow: the corduroy of the groomer along the columns."""
    u, v = cell_grid()
    wave = 0.5 + 0.5 * numpy.sin(v * math.tau * 16.0)
    soft = 0.5 * sample(noise(19, 2.2), u, v)
    color = numpy.array((248.0, 251.0, 255.0)) + (numpy.array((212.0, 228.0, 247.0)) - (248.0, 251.0, 255.0)) \
        * (smooth(0.35, 0.95, wave) * 0.8 + numpy.clip(soft * 0.25 + 0.1, 0.0, 0.4))[..., None]
    return numpy.concatenate((color, numpy.full(color.shape[:2] + (1,), 255.0)), axis=-1)


def picture_ground(snowy):
    """A sheet of the ground."""
    rows = (GROUND_CELLS + GROUND_ROW - 1) // GROUND_ROW
    sheet_image = Image.new("RGB", (GROUND_ROW * CELL_W, rows * CELL_H))
    for index in range(GROUND_ROW * rows):
        if index < 4:
            cell = cell_meadow(index, snowy)
        elif index < 20:
            cell = cell_road(index - 4, snowy)
        elif index == 20:
            cell = cell_paving(snowy)
        elif index == 21:
            cell = cell_piste()
        else:
            cell = cell_meadow(0, snowy)
        image = to_image(reduce(cell, GROUND_SCALE)).convert("RGB")
        sheet_image.paste(image, (index % GROUND_ROW * CELL_W, index // GROUND_ROW * CELL_H))
    return sheet_image


# --- The pictures ---------------------------------------------------------------------------------------------------

# Name, columns, rows, scene, whether it has a picture of the night, what it is.
BUILDINGS = (
    ("chalets", 1, 1, scene_chalets, True, "A wooden chalet and its garden"),
    ("residence", 3, 2, scene_residence, True, "A large block of holiday flats with long wooden balconies"),
    ("hotel", 2, 2, scene_hotel, True, "An elegant mountain hotel with a turret, awnings and flags"),
    ("restaurant", 1, 1, scene_restaurant, True, "A restaurant and its terrace under parasols"),
    ("bar", 1, 1, scene_bar, True, "An apres-ski bar with strings of lights, barrels and a bonfire"),
    ("food-shop", 2, 1, scene_food_shop, True, "A supermarket with a glass front and crates of fruit"),
    ("ski-rental", 1, 1, scene_ski_rental, True, "A ski rental shop with skis and boards outside"),
    ("ski-school", 1, 1, scene_ski_school, True, "A ski school with flags and a practice carpet"),
    ("car-park", 2, 2, scene_car_park, True, "An open air car park with marked bays and cars"),
    ("garage", 2, 2, scene_garage, True, "A car park of four open decks"),
    ("groomer-garage", 2, 1, scene_groomer_garage, True,
     "The shed of the snow groomers, three roll-up doors, one open on a red machine and its blade, a fuel tank"),
    ("bus-station", 2, 1, scene_bus_station, True, "A bus station, a shelter under a glass roof and two coaches"),
    ("ice-rink", 2, 2, scene_ice_rink, True, "An outdoor ice rink with its boards and a hut"),
    ("pool", 2, 2, scene_pool, True, "A spa and swimming pool under a large glass vault"),
    ("church", 1, 1, scene_church, True, "The church, a white nave and a tall grey steeple"),
    ("lift-station", 3, 2, scene_lift_station, True, "The valley station of the lifts, a red band over glass"),
    ("tree-1", 1, 1, scene_trees(1), False, "A tall fir"),
    ("tree-2", 1, 1, scene_trees(2), False, "Two firs"),
    ("tree-3", 1, 1, scene_trees(3), False, "Three firs"),
    ("tree-4", 1, 1, scene_trees(4), False, "Two young firs"),
    ("rock", 1, 1, scene_rock, False, "Boulders"),
    ("street-lamp-1", 1, 1, scene_street_lamp(5.0, 8.7, 0.0, -1.0), True,
     "A street lamp of dark iron with a hanging lantern, beside a road along the columns"),
    ("street-lamp-2", 1, 1, scene_street_lamp(1.3, 5.0, 1.0, 0.0), True,
     "A street lamp of dark iron with a hanging lantern, beside a road along the rows"),
)
GROUNDS = (
    ("ground", False, "The ground of the town, cells of 192 by 96 pixels: meadow, road by its sides, paving, piste"),
    ("ground-snow", True, "The ground of the town under snow, the same cells as ground.png"),
)
VARIANTS = (("", "plain", ""), ("-snow", "snow", " under fresh snow"), ("-night", "night", ", its lights of the night"))


def pictures(cols, rows, build, night):
    """The pictures of a building or of an object, cut to the same size: plain, under snow, and at night."""
    drawn = []
    for _, mode, _ in VARIANTS:
        if mode == "night" and not night:
            continue
        scene = Scene(cols, rows, mode)
        build(scene)
        drawn.append(scene.finish())
    top = min(int(numpy.argmax((rgba[..., 3] > 0.5).any(axis=1))) for rgba in drawn[:2])
    top = max(0, top - (drawn[0].shape[0] - top) % 2)
    images = []
    for index, rgba in enumerate(drawn):
        cut = rgba[top:].copy()
        if index == 2:
            # The glow of the night fades before the edges of the picture, which would cut it.
            ys, xs = numpy.mgrid[0:cut.shape[0], 0:cut.shape[1]]
            fade = numpy.minimum(numpy.minimum(xs + 0.5, cut.shape[1] - xs - 0.5) / 10.0, (ys + 0.5) / 8.0)
            cut[..., 3] *= numpy.clip(fade, 0.0, 1.0)
        images.append(to_image(bleed(cut)))
    return images


def provenance():
    """Writes the provenance record of the folder."""
    files = {}
    for name, cols, rows, _, night, comment in BUILDINGS:
        for suffix, mode, more in VARIANTS:
            if mode == "night" and not night:
                continue
            files[name + suffix + ".png"] = {
                "author": "Byron 3D Games Studio",
                "source": "generated",
                "license": "GPL-3.0-or-later",
                "tools": ["Claude", "Pillow 13.0.0", "NumPy 2.5.3"],
                "comment": comment + more + ", on a footprint of " + str(cols) + " by " + str(rows)
                           + " cells in isometric view, drawn by " + SCRIPT,
            }
    for name, _, comment in GROUNDS:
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


def sheet(path, entries):
    """Writes a contact sheet: each picture over the meadow, its snow picture over snow, its lights over the night."""
    grounds = (MEADOW, (240, 246, 253), (24, 30, 52))
    width = max(images[0].width for _, images in entries) + 16
    height = sum(images[0].height + 8 for _, images in entries) + 8
    board = Image.new("RGB", (width * 3, height))
    top = 8
    for column, color in enumerate(grounds):
        board.paste(color, (column * width, 0, (column + 1) * width, height))
    for _, images in entries:
        for column, image in enumerate(images):
            if column == 2:
                dark = numpy.asarray(images[1], dtype=float)
                dark[..., :3] *= numpy.array((70.0, 85.0, 130.0)) / 255.0
                board.paste(to_image(dark), (column * width + 8, top), to_image(dark))
            board.paste(image, (column * width + 8, top), image if image.mode == "RGBA" else None)
        top += images[0].height + 8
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
    for name, cols, rows, build, night, _ in BUILDINGS:
        if only is None or name in only:
            images = pictures(cols, rows, build, night)
            for image, (suffix, _, _) in zip(images, VARIANTS):
                image.save(os.path.join(FOLDER, name + suffix + ".png"), "PNG", optimize=True)
            entries.append((name, images))
    if only is None or "ground" in only:
        for name, snowy, _ in GROUNDS:
            image = picture_ground(snowy)
            image.save(os.path.join(FOLDER, name + ".png"), "PNG", optimize=True)
            entries.append((name, [image]))
    if only is None:
        provenance()
    if board:
        sheet(board, entries)
    return 0


if __name__ == "__main__":
    sys.exit(main())
