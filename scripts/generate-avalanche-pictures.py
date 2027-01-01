#!/usr/bin/env python3
"""Generates the pictures of an avalanche seen on the piste map: powder cloud, swept track, deposit and fracture line,
and those of the blasting line which releases one: the blast of its charge and its carrier.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-avalanche-pictures.py [--only name[,name]] [--sheet contact-sheet.png]
                                                      [--scene scene.png [--ground map.png]]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/avalanche/ the pictures and the provenance.json
of the folder. --sheet also writes a contact sheet of the pictures over snow, shaded snow and meadow colours, and
--scene avalanches as the game may lay them (crown, track, deposit and sixty puffs which tumble down a slope), one
large, one small and one without its cloud, over a flat snow colour or over the picture given by --ground. Both are
written outside the resources.

    powder.png  512 by 128, four cells of 128 by 128: a billowing puff of the powder cloud, with cauliflower edges,
                lit from the upper left and clearly shaded underneath, so that a pile of them is one rolling cloud.
                The game draws them from 15 to 300 pixels and fades them.
    debris.png  256 by 64, four cells of 64 by 64: a small heap of rounded broken snow blocks on its soft shadow,
                for the deposit at the bottom.
    track.png   256 by 128, four cells of 64 by 128: swept snow, streaks along the vertical, which is the way down.
                Laid end to end every 64 pixels, so with an overlap of one half, and turned along the path, the
                cells make one continuous track.
    crown.png   256 by 64, one cell: the fracture line at the top, a jagged arc a little higher in its middle, a thin
                dark wall under a light upper lip, which thins and fades at both ends.
    blast.png   1024 by 128, eight frames of 128 by 128: a small charge goes off on the snow, seen from a distance,
                centred and standing on the line 100 of its cell. A short yellow-orange flash with a white core, the
                flash in a spray of snow with dark specks, then a plume of snow and a little smoke which rises,
                widens and fades to almost nothing.
    carrier.png 64 by 64, one cell: the carrier of a blasting line, drawn from 12 to 30 pixels. Its two wheels are
                on the cable, which the game draws through their centres on the line 8, under them a dark body with
                a gold band, a cord and a round red-orange charge around the line 54, all ringed with a white edge
                so that it reads on snow and on forest.

The pieces are in the manner of the piste map of the game, a painted and printed ski map. They are painted for midday
and lit from the upper left: the game multiplies them by the light of the hour. White alone vanishes on snow, so every
light part leans on a blue-grey shadow, from (127, 156, 192) to (185, 204, 226), and a wall or a cast shadow goes a
little deeper.

Each picture is truecolor with straight alpha on a transparent ground. Every alpha is exactly 0 before the border of
its cell, so no square nor cut shows however a cell is enlarged or turned, and a transparent pixel keeps the colour of
the shadow next to it, so a bilinear filter shows no dark fringe. Each is drawn larger than its picture and reduced,
which smooths every edge. The track fades along its way as a raised cosine: two cells half a cell apart add up to a
constant.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: every random choice comes from a fixed seed and nothing reads a clock.
"""
import json
import math
import os
import sys

import numpy
from PIL import Image

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images",
                      "avalanche")
SCRIPT = "scripts/generate-avalanche-pictures.py"

# Snow in the light, and its blue-grey shadows from the lightest to the wall of the fracture.
WHITE = (255, 255, 255)
SNOW_LIGHT = (244, 248, 253)
SHADE_LIGHT = (185, 204, 226)
SHADE_DEEP = (127, 156, 192)
SHADE_WALL = (88, 118, 162)

# The light comes from the upper left, towards the viewer. Y grows downwards in a picture.
LIGHT = (-0.52, -0.66, 0.54)

# Powder: cell, factor of the larger drawing, radius from which a puff is transparent.
POWDER_CELL = 128
POWDER_SCALE = 3
POWDER_RADIUS = 61.0
# Debris: cell and factor.
DEBRIS_CELL = 64
DEBRIS_SCALE = 4
# Track: cell and factor.
TRACK_CELL = (64, 128)
TRACK_SCALE = 3
# Crown: cell and factor.
CROWN_CELL = (256, 64)
CROWN_SCALE = 4
# Blast: cell, factor, frames, and the line of the ground in the cell.
BLAST_CELL = 128
BLAST_SCALE = 3
BLAST_FRAMES = 8
BLAST_GROUND = 100.0
# The fire of the flash, the specks thrown with the snow, the smoke.
FIRE_YELLOW = (255, 226, 96)
FIRE_ORANGE = (250, 150, 40)
FIRE_RED = (226, 92, 36)
SPECK = (64, 62, 66)
SMOKE_DARK = (92, 96, 106)
SMOKE_LIGHT = (176, 180, 188)
# Carrier: cell and factor, its colours and those of its charge.
CARRIER_CELL = 64
CARRIER_SCALE = 6
CARRIER_DARK = (34, 40, 56)
CARRIER_LIGHT = (84, 94, 116)
CARRIER_BAND = (245, 191, 42)
CARRIER_HUB = (198, 206, 216)
CHARGE_LIGHT = (250, 124, 50)
CHARGE_DARK = (206, 58, 30)
CHARGE_RIM = (150, 36, 24)


def smooth(low, high, value):
    """Smooth step of an array between two edges, which may be given in decreasing order."""
    t = numpy.clip((value - low) / (high - low), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def grid(width, height, factor):
    """Coordinates of the pixel centers of a larger drawing, in pixels of the picture, from its centre."""
    ys, xs = numpy.mgrid[0:height * factor, 0:width * factor]
    return (xs + 0.5) / factor - width / 2.0, (ys + 0.5) / factor - height / 2.0


def gradient(first, second, amount):
    """Colour at each pixel, from the first to the second by an amount from 0 to 1."""
    a = numpy.array(first, dtype=float)
    b = numpy.array(second, dtype=float)
    return a + (b - a) * numpy.clip(amount, 0.0, 1.0)[..., None]


def snow(light):
    """Colour of snow by its light from 0 to 1: deep shade, light shade, lit snow, white."""
    low = gradient(SHADE_DEEP, SHADE_LIGHT, light / 0.42)
    middle = gradient(SHADE_LIGHT, SNOW_LIGHT, (light - 0.42) / 0.33)
    high = gradient(SNOW_LIGHT, WHITE, (light - 0.75) / 0.25)
    return numpy.where((light < 0.42)[..., None], low, numpy.where((light < 0.75)[..., None], middle, high))


def lambert(height, factor, relief=1.0):
    """Light from 0 to 1 which a surface receives, from its height in pixels of the picture at each pixel."""
    down, right = numpy.gradient(height * relief * factor)
    length = numpy.sqrt(right * right + down * down + 1.0)
    return (-right * LIGHT[0] - down * LIGHT[1] + LIGHT[2]) / length


def over(base, rgb, alpha):
    """Lays a colour with its coverage over straight RGBA with alpha from 0 to 1, in place.

    Where the base is transparent it takes the colour laid on it, whatever its coverage: no fringe.
    """
    under = base[..., 3]
    out = alpha + under * (1.0 - alpha)
    part = numpy.where(out > 1e-6, alpha / numpy.maximum(out, 1e-6), 1.0)
    base[..., :3] += (rgb - base[..., :3]) * part[..., None]
    base[..., 3] = out


def empty(x, colour):
    """Transparent straight RGBA of the shape of a grid, in a colour."""
    out = numpy.zeros(x.shape + (4,))
    out[..., :3] = colour
    return out


def reduce(rgba, factor):
    """Reduces straight RGBA with alpha from 0 to 1 by a whole factor, the colours weighted by their alpha."""
    height, width = rgba.shape[0] // factor, rgba.shape[1] // factor
    blocks = rgba.reshape(height, factor, width, factor, 4)
    alpha = blocks[..., 3:4]
    total = alpha.sum(axis=(1, 3))
    weighted = (blocks[..., :3] * alpha).sum(axis=(1, 3))
    plain = blocks[..., :3].mean(axis=(1, 3))
    rgb = numpy.where(total > 1e-6, weighted / numpy.maximum(total, 1e-6), plain)
    out = numpy.concatenate((rgb, total / (factor * factor) * 255.0), axis=-1)
    return Image.fromarray(numpy.clip(numpy.rint(out), 0, 255).astype(numpy.uint8), "RGBA")


def waves(random, count, shortest, longest):
    """Random smooth curve of one variable, a sum of waves of those lengths: a function with values around 0."""
    parts = [(math.tau / random.uniform(shortest, longest), random.uniform(0.0, math.tau),
              random.uniform(0.5, 1.0)) for _ in range(count)]
    total = math.sqrt(sum(amount * amount for _, _, amount in parts) / 2.0)

    def curve(value):
        return sum(amount * numpy.sin(value * pulse + phase) for pulse, phase, amount in parts) / total
    return curve


# --- Powder ---------------------------------------------------------------------------------------------------------

def puff(seed, wide, lean):
    """Draws one puff of the powder cloud in its cell and returns straight RGBA at the larger size.

    wide stretches the puff horizontally, lean moves its upper lobes sideways.
    """
    random = numpy.random.default_rng(seed)
    x, y = grid(POWDER_CELL, POWDER_CELL, POWDER_SCALE)
    # The balls of the puff: a heart, a ring of large lobes, then small buds on the lobes.
    heart = 25.0
    balls = [(0.0, 3.0, heart, 0.0)]
    count = int(random.integers(7, 10))
    turn = random.uniform(0.0, math.tau)
    for index in range(count):
        angle = turn + math.tau * (index + random.uniform(-0.28, 0.28)) / count
        radius = random.uniform(12.5, 19.5)
        reach = random.uniform(22.0, 33.0)
        # Larger and rounder above, flatter below: a cloud sits on its base.
        up = -math.sin(angle)
        radius *= 1.0 + 0.16 * up
        balls.append((math.cos(angle) * reach * wide + lean * max(up, 0.0), math.sin(angle) * reach * (0.9 + 0.1 * up),
                      radius, heart - radius + random.uniform(-6.0, 3.0)))
    for _ in range(30):
        cx, cy, radius, _ = balls[int(random.integers(1, count + 1))]
        angle = random.uniform(0.0, math.tau)
        reach = radius * random.uniform(0.45, 1.0)
        small = random.uniform(5.0, 9.5)
        balls.append((cx + math.cos(angle) * reach, cy + math.sin(angle) * reach, small,
                      heart - small + random.uniform(-7.0, 1.0)))
    # Buds all over the face of the puff, which break the roundness of its heart.
    for _ in range(16):
        angle = random.uniform(0.0, math.tau)
        reach = 24.0 * math.sqrt(random.uniform(0.0, 1.0))
        small = random.uniform(7.0, 13.0)
        balls.append((math.cos(angle) * reach, 3.0 + math.sin(angle) * reach, small,
                      heart - small + random.uniform(0.5, 5.0)))
    # Each ball stays inside the circle where the puff ends.
    kept = []
    for cx, cy, radius, lift in balls:
        far = math.hypot(cx, cy) + radius
        limit = POWDER_RADIUS - 9.0
        if far > limit:
            cx, cy = cx * (limit - radius) / (far - radius), cy * (limit - radius) / (far - radius)
        kept.append((cx, cy, radius, lift))
    # The outline is a smooth union of the balls, the relief the highest of their domes, with a crease between.
    melt = 0.55
    union = numpy.zeros(x.shape)
    relief = numpy.zeros(x.shape)
    for cx, cy, radius, lift in kept:
        apart = numpy.hypot(x - cx, y - cy)
        union += numpy.exp(-melt * (apart - radius))
        dome = numpy.sqrt(numpy.clip(radius * radius - apart * apart, 0.0, None)) + lift
        relief += numpy.where(apart < radius, numpy.exp(0.8 * dome), 0.0)
    outline = -numpy.log(union) / melt
    relief = numpy.log(relief + 1.0) / 0.8
    light = smooth(-0.18, 0.96, lambert(relief, POWDER_SCALE, 0.62))
    # The underside is in its own shadow, and the heart of the puff is a little greyer than its lit crest.
    base = smooth(-26.0, 44.0, y + 0.35 * x)
    light = light * (1.0 - 0.62 * base) + 0.10 * (1.0 - base)
    # Light which comes back from the snow on the lowest rim.
    light += 0.16 * smooth(-7.0, 0.0, outline) * smooth(10.0, 44.0, y)
    body = snow(numpy.clip(light, 0.0, 1.0))
    # Soft edge, and a thin breath of powder around, all gone before the circle.
    cover = smooth(3.6, -5.6, outline) * 0.96
    breath = smooth(11.0, -3.0, outline) ** 2 * 0.30
    end = smooth(POWDER_RADIUS, POWDER_RADIUS - 8.0, numpy.hypot(x, y))
    out = empty(x, SHADE_LIGHT)
    over(out, gradient(SHADE_LIGHT, SHADE_DEEP, base * 0.6), breath * end)
    over(out, body, cover * end)
    return out


def picture_powder():
    """Draws the four puffs of the powder cloud."""
    cells = (puff(3, 1.0, 0.0), puff(18, 1.1, 4.0), puff(29, 0.94, -4.0), puff(41, 1.06, 2.0))
    return reduce(numpy.concatenate(cells, axis=1), POWDER_SCALE)


# --- Debris ---------------------------------------------------------------------------------------------------------

def block(x, y, place, half, turn, power):
    """Distance, from 0 at the centre to 1 at the edge, and dome of a rounded block, at each pixel."""
    c, s = math.cos(turn), math.sin(turn)
    u = ((x - place[0]) * c + (y - place[1]) * s) / half[0]
    v = (-(x - place[0]) * s + (y - place[1]) * c) / half[1]
    apart = (numpy.abs(u) ** power + numpy.abs(v) ** power) ** (1.0 / power)
    dome = numpy.clip(1.0 - apart ** power, 0.0, None) ** (1.0 / power)
    return apart, dome


def heap(seed, count, spread):
    """Draws one heap of broken snow blocks in its cell and returns straight RGBA at the larger size."""
    random = numpy.random.default_rng(seed)
    x, y = grid(DEBRIS_CELL, DEBRIS_CELL, DEBRIS_SCALE)
    blocks = []
    for index in range(count):
        # Large blocks in the middle and at the back, crumbs around and in front.
        angle = random.uniform(0.0, math.tau)
        reach = math.sqrt(random.uniform(0.0, 1.0)) if index else 0.0
        cx, cy = math.cos(angle) * reach * spread, math.sin(angle) * reach * spread * 0.55 + 2.0
        size = (10.5 - 6.0 * reach) * random.uniform(0.8, 1.15)
        size = max(size, 3.2)
        half = (size, size * random.uniform(0.62, 0.9))
        blocks.append((cx, cy, half, random.uniform(-0.6, 0.6), random.uniform(3.2, 5.5)))
    for _ in range(count):
        angle = random.uniform(0.0, math.tau)
        reach = random.uniform(0.8, 1.12)
        size = random.uniform(1.8, 3.0)
        blocks.append((math.cos(angle) * reach * spread, math.sin(angle) * reach * spread * 0.55 + 4.0,
                       (size, size * 0.8), random.uniform(-0.8, 0.8), 2.4))
    blocks.sort(key=lambda item: item[1] + item[2][1] * 0.5)
    out = empty(x, SHADE_LIGHT)
    # The soft shadow of the whole heap on the snow, towards the lower right.
    ground = numpy.hypot((x - 2.5) / (spread + 9.5), (y - 6.0) / (spread * 0.55 + 8.0))
    over(out, gradient(SHADE_DEEP, SHADE_LIGHT, ground), smooth(1.0, 0.25, ground) * 0.42)
    for cx, cy, half, turn, power in blocks:
        tall = 0.95 * min(half)
        # Its cast shadow, then the block.
        apart, _ = block(x, y, (cx + 0.40 * tall + 0.5, cy + 0.55 * tall + 0.6), (half[0] + 0.8, half[1] + 0.8), turn,
                         power)
        over(out, gradient(SHADE_WALL, SHADE_DEEP, numpy.full(x.shape, 0.55)), smooth(1.12, 0.62, apart) * 0.62)
        apart, dome = block(x, y, (cx, cy), half, turn, power)
        light = smooth(-0.30, 0.90, lambert(dome * tall, DEBRIS_SCALE, 1.25))
        # A flat top catches the whole light, and the foot of the block sinks in shade.
        light = numpy.maximum(light, 0.9 * smooth(0.55, 0.25, apart))
        light *= 1.0 - 0.30 * smooth(-0.2, 1.0, ((y - cy) * 0.8 + (x - cx) * 0.45) / max(half))
        edge = 0.8 / min(half)
        over(out, snow(numpy.clip(light, 0.0, 1.0)), smooth(1.0 + edge * 0.3, 1.0 - edge, apart))
    # Nothing reaches the border of the cell.
    out[..., 3] *= smooth(31.5, 27.5, numpy.maximum(numpy.abs(x), numpy.abs(y)))
    return out


def picture_debris():
    """Draws the four heaps of the deposit."""
    cells = (heap(5, 6, 18.0), heap(13, 8, 19.5), heap(22, 5, 16.5), heap(37, 9, 20.0))
    return reduce(numpy.concatenate(cells, axis=1), DEBRIS_SCALE)


# --- Track ----------------------------------------------------------------------------------------------------------

def sweep(seed):
    """Draws one cell of the swept track and returns straight RGBA at the larger size."""
    random = numpy.random.default_rng(seed)
    width, height = TRACK_CELL
    x, y = grid(width, height, TRACK_SCALE)
    # The streaks follow the way down and sway a little from side to side.
    sway = waves(random, 3, 70.0, 180.0)
    across = x + 1.6 * sway(y) + 0.02 * x * sway(y + 40.0)
    groove = waves(random, 6, 6.0, 22.0)
    fine = waves(random, 5, 2.6, 6.0)
    length = waves(random, 4, 60.0, 150.0)
    depth = groove(across) + 0.35 * fine(across + 0.4 * sway(y * 1.7)) + 0.30 * length(y + 9.0 * groove(across * 0.3))
    furrow = smooth(-1.1, 1.3, depth)
    # A furrow is lit on the side which faces the upper left and shaded on the other.
    step = 0.6
    slope = (groove(across + step) - groove(across - step)) / (2.0 * step)
    light = numpy.clip(0.40 - 0.85 * slope - 0.28 * furrow, 0.0, 1.0)
    body = snow(light)
    # Ragged sides: the width of the track breathes along the way.
    side = 23.0 + 3.0 * sway(y * 1.3 + 50.0)
    sides = smooth(side + 7.5, side - 9.0, numpy.abs(x)) * smooth(30.4, 25.6, numpy.abs(x))
    # A raised cosine along the way: two cells half a cell apart add up to one.
    along = numpy.sin(math.pi * (y + height / 2.0) / height) ** 2
    alpha = (0.34 + 0.40 * furrow) * sides * along
    out = empty(x, SHADE_LIGHT)
    over(out, body, alpha)
    return out


def picture_track():
    """Draws the four cells of the swept track."""
    return reduce(numpy.concatenate([sweep(seed) for seed in (7, 19, 33, 52)], axis=1), TRACK_SCALE)


# --- Crown ----------------------------------------------------------------------------------------------------------

def broken(random, start, end, shortest, longest, height):
    """Broken line of one variable with sharp corners: a function which gives its level."""
    places = [start]
    while places[-1] < end:
        places.append(places[-1] + random.uniform(shortest, longest))
    levels = random.uniform(-height, height, len(places))
    # A few larger steps, as a slab breaks.
    for index in range(2, len(places) - 2, 5):
        levels[index] += random.choice((-1.0, 1.0)) * height * random.uniform(0.8, 1.5)

    def level(value):
        return numpy.interp(value, places, levels)
    return level


def picture_crown():
    """Draws the fracture line."""
    random = numpy.random.default_rng(61)
    width, height = CROWN_CELL
    x, y = grid(width, height, CROWN_SCALE)
    reach = width / 2.0 - 6.0
    jag = broken(random, -width / 2.0, width / 2.0, 5.0, 13.0, 2.6)
    small = broken(random, -width / 2.0, width / 2.0, 2.0, 4.5, 0.8)
    # The arc: its middle the highest, its ends falling faster.
    place = numpy.abs(x) / reach
    line = -16.0 + 21.0 * place ** 1.8 + 3.0 * place ** 5 + jag(x) + small(x)
    # The wall is the thickest in the middle and gone at the ends.
    ends = smooth(1.0, 0.45, place)
    thick = (3.4 + 1.5 * waves(random, 4, 18.0, 60.0)(x)) * (0.25 + 0.75 * ends) + 0.8
    below = y - line
    out = empty(x, SHADE_LIGHT)
    fade = smooth(1.0, 0.62, place)
    # The shade of the wall on the bed where the slab left, which dies out down the slope.
    bed = smooth(thick + 13.0 + 6.0 * ends, thick - 1.0, below) ** 1.6 * smooth(-0.5, 0.5, below)
    over(out, gradient(SHADE_DEEP, SHADE_LIGHT, (below - thick) / 12.0), bed * 0.62 * fade)
    # The wall: the deepest under the lip.
    wall = smooth(-0.35, 0.35, below) * smooth(thick + 0.6, thick - 0.6, below)
    over(out, gradient(SHADE_WALL, SHADE_DEEP, below / numpy.maximum(thick, 0.1) * 0.75), wall * 0.96 * fade)
    # The lip of untouched snow above, in the light.
    lip = 1.5 + 0.5 * ends
    edge = smooth(-lip - 0.5, -lip + 0.5, below) * smooth(0.35, -0.35, below)
    over(out, gradient(WHITE, SNOW_LIGHT, 0.3), edge * 0.95 * fade)
    # A faint shade above the lip sets it off the snow behind.
    above = smooth(-lip - 4.5, -lip, below) * smooth(-lip + 0.5, -lip - 0.5, below)
    over(out, numpy.array(SHADE_LIGHT, dtype=float), above * 0.30 * fade)
    out[..., 3] *= smooth(31.5, 28.0, numpy.abs(y)) * smooth(width / 2.0 - 0.5, width / 2.0 - 5.0, numpy.abs(x))
    return reduce(out, CROWN_SCALE)


# --- Blast ----------------------------------------------------------------------------------------------------------

def billow(x, y, balls, melt=0.55):
    """Outline and relief of a smooth union of balls, each a centre, a radius and the height of its foot."""
    union = numpy.zeros(x.shape)
    relief = numpy.zeros(x.shape)
    for cx, cy, radius, lift in balls:
        apart = numpy.hypot(x - cx, y - cy)
        union += numpy.exp(-melt * (apart - radius))
        dome = numpy.sqrt(numpy.clip(radius * radius - apart * apart, 0.0, None)) + lift
        relief += numpy.where(apart < radius, numpy.exp(0.8 * dome), 0.0)
    return -numpy.log(union + 1e-300) / melt, numpy.log(relief + 1.0) / 0.8


def blast_flash(out, x, y, reach, strength, random):
    """Lays the flash of the charge: a white core in yellow then orange fire, with short uneven rays."""
    angle = numpy.arctan2(-y, x)
    rays = waves(random, 5, 0.5, 1.4)(angle) * 0.5 + waves(random, 4, 0.16, 0.4)(angle) * 0.5
    # The fire is flattened under the ground line: only its glow lies on the snow.
    apart = numpy.hypot(x, numpy.where(y > 0.0, y * 2.6, y)) / (reach * (1.0 + 0.24 * rays))
    colour = gradient(FIRE_ORANGE, FIRE_YELLOW, smooth(0.86, 0.5, apart))
    colour += (numpy.array(WHITE, dtype=float) - colour) * smooth(0.5, 0.2, apart)[..., None]
    over(out, gradient(FIRE_ORANGE, FIRE_RED, smooth(0.9, 1.5, apart)), smooth(1.6, 0.8, apart) ** 2 * 0.5 * strength)
    over(out, colour, smooth(1.0, 0.8, apart) * strength)


def blast_spray(out, x, y, reach, strength, random):
    """Lays the snow thrown up by the charge: a fan of jets from the ground, lit on the left, shaded on the right."""
    angle = numpy.arctan2(-y, x)
    apart = numpy.hypot(x, y)
    jets = smooth(-0.9, 1.1, waves(random, 5, 0.22, 0.6)(angle) * 0.6 + waves(random, 4, 0.08, 0.2)(angle) * 0.4)
    # The jets go up more than sideways, and nothing is thrown under the ground line.
    up = numpy.clip(numpy.sin(angle), 0.0, 1.0)
    length = reach * (0.42 + 0.58 * jets) * (0.5 + 0.5 * up ** 0.6)
    cover = smooth(1.0, 0.4, apart / numpy.maximum(length, 1e-6)) * (0.7 + 0.3 * jets) * smooth(1.5, -2.5, y)
    light = 0.78 - 0.6 * smooth(-0.45 * reach, 0.55 * reach, x + 0.5 * (y + reach * 0.5)) + 0.2 * jets
    over(out, snow(numpy.clip(light, 0.0, 1.0)), numpy.clip(cover * strength, 0.0, 0.97))


def blast_specks(out, x, y, reach, count, strength, random):
    """Lays a few dark specks thrown with the snow: what is left of the charge."""
    for _ in range(count):
        angle = random.uniform(0.18, 0.82) * math.pi
        far = reach * random.uniform(0.55, 1.05)
        size = random.uniform(0.9, 1.6)
        apart = numpy.hypot(x - math.cos(angle) * far, y + math.sin(angle) * far * 0.92)
        over(out, numpy.array(SPECK, dtype=float), smooth(size + 0.5, size - 0.5, apart) * strength)


def blast_plume(out, x, y, age, seed):
    """Lays the plume of snow and the little smoke after the blast, from 0 just risen to 1 almost gone."""
    random = numpy.random.default_rng(seed)
    wide = 19.0 + 27.0 * age ** 0.8
    tall = 17.0 + 19.0 * age ** 0.8
    rise = 16.0 + 35.0 * age ** 0.85
    drift = 5.0 * age
    heart = 0.62 * tall
    balls = [(drift, -rise, heart, 0.0)]
    smoke = []
    for index in range(26):
        angle = random.uniform(0.0, math.tau)
        far = math.sqrt(random.uniform(0.02, 1.0))
        radius = random.uniform(0.26, 0.5) * (1.0 - 0.35 * far) * (wide + tall) / 2.0 * (1.0 - 0.12 * age)
        # The lobes wander a little as the plume ages, so that it rolls and does not only swell.
        sway = random.uniform(-0.12, 0.12) * age
        cx = drift + math.cos(angle + sway * 4.0) * far * (wide - radius * 0.6)
        cy = -rise + math.sin(angle + sway * 4.0) * far * (tall - radius * 0.6)
        balls.append((cx, cy, radius, heart - radius + random.uniform(-3.0, 2.0)))
        if index < 5:
            smoke.append((cx * 0.6 + drift * 0.4, cy * 0.6 - rise * 0.4 - 2.0, radius * 1.2, 0.0))
    # The foot of the plume holds to the ground at first, then lets go.
    foot = 1.0 - smooth(0.25, 0.7, age)
    for index in range(7):
        t = (index + 0.5) / 7.0
        radius = (4.0 + 5.0 * t) * (0.5 + 0.5 * foot) + 1.5 * random.uniform(0.0, 1.0)
        balls.append((drift * t + random.uniform(-2.0, 2.0) * (1.0 + 2.0 * t), -2.0 - (rise - tall * 0.6) * t, radius,
                      heart - radius - 2.0))
    balls = balls[:27] + balls[27:] if foot > 0.02 else balls[:27]
    outline, relief = billow(x, y, balls)
    light = smooth(-0.18, 0.96, lambert(relief, BLAST_SCALE, 0.62))
    base = smooth(-rise - tall * 0.5, -rise + tall * 1.1, y + 0.35 * (x - drift))
    light = light * (1.0 - 0.5 * base) + 0.14 * (1.0 - base)
    body = snow(numpy.clip(light, 0.0, 1.0))
    # The smoke: a grey heart which shows through the snow, thinner as the plume ages.
    grey, _ = billow(x, y, smoke, 0.3)
    tint = smooth(5.0, -9.0, grey) * (0.34 - 0.16 * age)
    body += (gradient(SMOKE_DARK, SMOKE_LIGHT, light) - body) * tint[..., None]
    # It thins from its edges as it fades: the edge softens and the whole goes.
    soft = 1.0 + 2.2 * age
    fade = 0.96 * (1.0 - 0.86 * age ** 1.7)
    cover = smooth(3.6 * soft, -5.6 * soft, outline) * fade
    breath = smooth(10.0 * soft, -3.0, outline) ** 2 * 0.28 * fade
    ground = smooth(1.5, -2.5, y)
    over(out, gradient(SHADE_LIGHT, SHADE_DEEP, base * 0.6), breath * ground)
    over(out, body, cover * ground)


def blast_frame(index):
    """Draws one frame of the blast in its cell, from 0 to 7, and returns straight RGBA at the larger size."""
    x, y = grid(BLAST_CELL, BLAST_CELL, BLAST_SCALE)
    y = y - (BLAST_GROUND - BLAST_CELL / 2.0)
    out = empty(x, SHADE_LIGHT)
    random = numpy.random.default_rng(77)
    if index == 0:
        blast_flash(out, x, y + 5.0, 18.0, 1.0, random)
    elif index == 1:
        blast_spray(out, x, y, 40.0, 0.97, random)
        blast_flash(out, x, y + 8.0, 19.0, 0.95, random)
        blast_specks(out, x, y, 30.0, 7, 0.9, random)
    elif index == 2:
        blast_plume(out, x, y, 0.0, 5)
        blast_spray(out, x, y, 58.0, 0.9, random)
        blast_flash(out, x, y + 9.0, 10.0, 0.75, random)
        blast_specks(out, x, y, 52.0, 9, 0.85, random)
    else:
        age = (index - 3) / 4.0
        if index == 3:
            blast_spray(out, x, y, 64.0, 0.35, random)
            blast_specks(out, x, y, 58.0, 4, 0.5, random)
        blast_plume(out, x, y, 0.12 + 0.88 * age, 5)
    # Nothing reaches the border of the cell.
    cx, cy = grid(BLAST_CELL, BLAST_CELL, BLAST_SCALE)
    out[..., 3] *= smooth(BLAST_CELL / 2.0 - 1.0, BLAST_CELL / 2.0 - 7.0, numpy.maximum(numpy.abs(cx), numpy.abs(cy)))
    return out


def picture_blast():
    """Draws the eight frames of the blast of a small charge."""
    return reduce(numpy.concatenate([blast_frame(index) for index in range(BLAST_FRAMES)], axis=1), BLAST_SCALE)


def picture_carrier():
    """Draws the carrier of a blasting line: two wheels on the cable, a dark body, a cord and its round charge."""
    x, y = grid(CARRIER_CELL, CARRIER_CELL, CARRIER_SCALE)
    y = y + CARRIER_CELL / 2.0

    def disc(cx, cy, radius):
        return numpy.hypot(x - cx, y - cy) - radius

    def box(x0, y0, x1, y1, radius):
        dx = numpy.abs(x - (x0 + x1) / 2.0) - (x1 - x0) / 2.0 + radius
        dy = numpy.abs(y - (y0 + y1) / 2.0) - (y1 - y0) / 2.0 + radius
        return (numpy.hypot(numpy.maximum(dx, 0.0), numpy.maximum(dy, 0.0)) + numpy.minimum(numpy.maximum(dx, dy), 0.0)
                - radius)

    wheels = numpy.minimum(disc(-9.0, 8.0, 4.5), disc(9.0, 8.0, 4.5))
    arms = numpy.minimum(box(-9.0, 6.0, 9.0, 10.0, 1.5), box(-2.5, 8.0, 2.5, 16.0, 1.0))
    body = box(-13.0, 14.0, 13.0, 30.0, 4.0)
    cord = box(-1.3, 27.0, 1.3, 48.0, 1.0)
    charge = disc(0.0, 53.5, 7.0)
    dark = numpy.minimum(numpy.minimum(wheels, arms), numpy.minimum(body, cord))
    whole = numpy.minimum(dark, charge)
    edge = 1.0 / CARRIER_SCALE
    out = empty(x, WHITE)
    over(out, numpy.array(WHITE, dtype=float), smooth(1.9 + edge, 1.9 - edge, whole) * 0.96)
    over(out, gradient(CARRIER_DARK, CARRIER_LIGHT, smooth(8.0, -14.0, x + 1.4 * (y - 21.0)) * smooth(0.0, -3.0, body)),
         smooth(edge, -edge, dark))
    over(out, numpy.array(CARRIER_BAND, dtype=float), smooth(edge, -edge, box(-13.0, 20.0, 13.0, 24.0, 0.0))
         * smooth(edge, -edge, body))
    hubs = numpy.minimum(disc(-9.0, 8.0, 1.5), disc(9.0, 8.0, 1.5))
    over(out, numpy.array(CARRIER_HUB, dtype=float), smooth(edge, -edge, hubs))
    shade = smooth(-6.0, 7.0, 0.62 * x + 0.78 * (y - 53.5))
    over(out, gradient(CHARGE_LIGHT, CHARGE_DARK, shade), smooth(edge, -edge, charge))
    over(out, numpy.array(CHARGE_RIM, dtype=float), smooth(edge, -edge, numpy.abs(charge + 0.6) - 0.6) * 0.8)
    over(out, numpy.array(WHITE, dtype=float), smooth(2.0, 0.6, numpy.hypot(x + 2.5, y - 50.8)) * 0.7)
    over(out, numpy.array(CARRIER_DARK, dtype=float), smooth(edge, -edge, box(-2.2, 44.5, 2.2, 48.0, 0.8)))
    return reduce(out, CARRIER_SCALE)


PICTURES = (
    ("powder", picture_powder,
     "Four billowing puffs of the powder cloud of an avalanche in cells of 128 by 128 pixels, lit from the upper left "
     "and shaded underneath, piled, enlarged and faded by the game"),
    ("debris", picture_debris,
     "Four small heaps of rounded broken snow blocks on their shadow in cells of 64 by 64 pixels, for the deposit of "
     "an avalanche"),
    ("track", picture_track,
     "Four cells of 64 by 128 pixels of swept snow, blue-grey streaks along the vertical which fade on all sides, "
     "laid every 64 pixels along the path of an avalanche"),
    ("crown", picture_crown,
     "Fracture line of an avalanche in one cell of 256 by 64 pixels, a jagged arc higher in its middle, a thin dark "
     "wall under a light lip, fading at both ends"),
    ("blast", picture_blast,
     "Eight frames in cells of 128 by 128 pixels of the blast of a small charge on snow, on the line 100 of the cell: "
     "a yellow-orange flash with a white core, a spray of snow with dark specks, then a plume of snow and a little "
     "smoke which rises, widens and fades, lit from the upper left"),
    ("carrier", picture_carrier,
     "Carrier of an avalanche blasting line in one cell of 64 by 64 pixels, two wheels on the cable, a dark body, a "
     "cord and a round red-orange charge, ringed with a thin white edge"),
)


def provenance():
    """Writes the provenance record of the folder."""
    files = {}
    for name, _, comment in PICTURES:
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
    """Writes a contact sheet of the pictures over the colours of the snow, of shaded snow and of the meadow."""
    grounds = ((250, 252, 255), (205, 224, 244), (104, 138, 82))
    width = max(image.width for image in images) + 16
    height = sum(image.height + 8 for image in images) + 8
    board = Image.new("RGB", (width * len(grounds), height))
    for column, ground in enumerate(grounds):
        board.paste(ground, (column * width, 0, (column + 1) * width, height))
        top = 8
        for image in images:
            board.paste(image, (column * width + 8, top), image)
            top += image.height + 8
    board.save(path, "PNG")


# --- Scene ----------------------------------------------------------------------------------------------------------

def cells_of(image, count):
    """Cells of a row of a picture, with premultiplied alpha, which is what a resize or a turn needs."""
    wide = image.width // count
    return [image.crop((index * wide, 0, (index + 1) * wide, image.height)).convert("RGBa") for index in range(count)]


def lay(board, cell, place, wide, turn=0.0, alpha=1.0):
    """Lays a cell on a board, centred at a place, so many pixels wide, turned by degrees and faded."""
    tall = max(1, round(wide * cell.height / cell.width))
    piece = cell.resize((max(1, round(wide)), tall), Image.Resampling.BILINEAR)
    if turn:
        piece = piece.rotate(turn, Image.Resampling.BICUBIC, expand=True)
    if alpha < 1.0:
        piece = Image.fromarray(numpy.rint(numpy.asarray(piece, dtype=float) * alpha).astype(numpy.uint8), "RGBa")
    board.alpha_composite(piece.convert("RGBA"), (round(place[0] - piece.width / 2.0),
                                                   round(place[1] - piece.height / 2.0)))


def avalanche(board, images, start, size, seed, cloud=True):
    """Draws an avalanche on a board from its crown, its path of that length down to the lower right.

    Without its cloud it is what stays once the powder has settled.
    """
    random = numpy.random.Generator(numpy.random.PCG64(seed))
    powder, debris, track, crown = (cells_of(images[0], 4), cells_of(images[1], 4), cells_of(images[2], 4),
                                    cells_of(images[3], 1))
    unit = size / 520.0

    def path(along):
        """Place and heading in degrees of the path, from 0 at the crown to 1 at the end of the deposit."""
        px = start[0] + size * (0.42 * along + 0.10 * math.sin(along * 2.6))
        py = start[1] + size * (0.92 * along - 0.06 * math.sin(along * 3.0))
        dx = 0.42 + 0.26 * math.cos(along * 2.6)
        dy = 0.92 - 0.18 * math.cos(along * 3.0)
        return (px, py), math.degrees(math.atan2(dx, dy))

    # The track, a cell every half of its height, wider as it goes down.
    along = 0.02
    index = 0
    while along < 0.86:
        place, heading = path(along)
        wide = (70.0 + 80.0 * along) * unit
        lay(board, track[index % 4], place, wide, heading)
        along += wide * 2.0 * 0.5 / (size * 0.96)
        index += 1
    # The crown, across the top of the track.
    place, heading = path(0.0)
    lay(board, crown[0], (place[0], place[1] + 4.0 * unit), 150.0 * unit, heading)
    # The deposit, a fan of heaps at the bottom, the nearest last.
    heaps = []
    for _ in range(34):
        along = random.uniform(0.80, 1.0)
        place, heading = path(along)
        side = random.normal(0.0, 1.0) * (30.0 + 170.0 * (along - 0.80)) * unit
        turn = math.radians(heading)
        heaps.append((place[0] + side * math.cos(turn), place[1] - side * math.sin(turn) * 0.6,
                      random.uniform(30.0, 54.0) * unit, int(random.integers(0, 4))))
    for px, py, wide, which in sorted(heaps, key=lambda item: item[1]):
        lay(board, debris[which], (px, py), wide)
    if not cloud:
        return
    # The powder cloud: sixty puffs, small and dense behind the front, large and faded above and behind it.
    puffs = []
    for index in range(60):
        age = (index + random.uniform(0.0, 1.0)) / 60.0
        along = 0.74 - 0.40 * age ** 1.25 + random.uniform(-0.02, 0.02)
        place, heading = path(along)
        wide = (34.0 + 150.0 * age ** 0.8) * unit * random.uniform(0.8, 1.2)
        side = random.normal(0.0, 1.0) * (16.0 + 34.0 * age) * unit
        rise = (10.0 + 80.0 * age) * unit * random.uniform(0.3, 1.0)
        puffs.append((place[0] + side, place[1] - rise, wide, int(random.integers(0, 4)),
                      min(1.0, 1.25 - 0.95 * age), random.uniform(-25.0, 25.0), age))
    # The oldest and highest are behind, the front is drawn last.
    for px, py, wide, which, alpha, turn, _ in sorted(puffs, key=lambda item: -item[6]):
        lay(board, powder[which], (px, py), wide, turn, alpha)


def scene(path, images, ground):
    """Writes three avalanches, one of them small and one settled, over a flat snow colour or over a given picture."""
    if ground:
        board = Image.open(ground).convert("RGBA")
    else:
        board = Image.new("RGBA", (1100, 640), (246, 250, 255, 255))
    avalanche(board, images, (board.width * 0.18, board.height * 0.08), board.height * 0.84, 8)
    avalanche(board, images, (board.width * 0.50, board.height * 0.05), board.height * 0.26, 9)
    avalanche(board, images, (board.width * 0.68, board.height * 0.06), board.height * 0.60, 10, cloud=False)
    board.convert("RGB").save(path, "PNG")


def main():
    """Writes every picture and the provenance record."""
    arguments = sys.argv[1:]
    only = None
    board = None
    view = None
    ground = None
    while arguments:
        option = arguments.pop(0)
        if option == "--only" and arguments:
            only = arguments.pop(0).split(",")
        elif option == "--sheet" and arguments:
            board = arguments.pop(0)
        elif option == "--scene" and arguments:
            view = arguments.pop(0)
        elif option == "--ground" and arguments:
            ground = arguments.pop(0)
        else:
            print(__doc__)
            return 2
    if view and only is not None:
        print("--scene needs every picture")
        return 2
    os.makedirs(FOLDER, exist_ok=True)
    images = []
    for name, function, _ in PICTURES:
        if only is None or name in only:
            image = function()
            image.save(os.path.join(FOLDER, name + ".png"), "PNG", optimize=True)
            images.append(image)
    if only is None:
        provenance()
    if board:
        sheet(board, images)
    if view:
        scene(view, images, ground)
    return 0


if __name__ == "__main__":
    sys.exit(main())
