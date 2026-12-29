#!/usr/bin/env python3
"""Generates the pictures of the weather drawn over the piste map: snowflakes, rain, gusts of wind and fog.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-weather-pictures.py [--only name[,name]] [--sheet contact-sheet.png]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/weather/ the four pictures and the provenance.json of
the folder. --sheet also writes a contact sheet of the pictures over snow, meadow and sky colours, outside the
resources.

    flakes.png  256 by 64, four cells of 64 by 64: two nearly round dabs, an irregular clump, a slightly six-pointed
                flake. Each is centred, with at least six empty pixels around.
    rain.png    128 by 128, four cells of 32 by 128: a vertical streak, tapered at both ends, the head at the bottom.
    wind.png    1024 by 512, four cells of 1024 by 128: a gust from left to right, two or three thin waving strokes
                which fade at both ends, some of them ending in an open curl.
    fog.png     512 by 512, opaque noise which tiles in both directions, read by a shader. Red holds large soft
                billows, green finer wisps stretched horizontally, blue a cloud cover with rounded edges.

The pieces are in the manner of the piste map of the game, a painted and printed ski map. White alone vanishes on
snow, so a flake, a streak or a gust has a light core and a soft blue-grey rim, thicker on the lower right since the
light comes from the upper left: it reads on white snow as well as on the green valley or the blue sky. The game
moves, tints and fades them.

The first three are truecolor with straight alpha. A fully transparent pixel keeps the colour of the rim, so a
bilinear filter shows no dark fringe. Each is drawn larger than its picture and reduced, which smooths every edge.
The noise of the fog is made in the frequency domain, which makes it periodic and leaves no grid nor direction.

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
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "weather")
SCRIPT = "scripts/generate-weather-pictures.py"

WHITE = (255, 255, 255)
# Snow: the cool rim and shadow of a flake or a gust, and the shaded side of their white.
SNOW_RIM = (111, 147, 196)
SNOW_SHADE = (198, 216, 242)
# Rain: the body of a streak, its shaded side and its light edge.
RAIN_BODY = (79, 127, 181)
RAIN_DEEP = (58, 100, 158)
RAIN_LIGHT = (226, 238, 252)

# Flakes: cell, factor of the larger drawing, empty margin.
FLAKE_CELL = 64
FLAKE_SCALE = 4
FLAKE_MARGIN = 6
# Rain: cell and factor.
RAIN_CELL = (32, 128)
RAIN_SCALE = 4
# Wind: cell and factor.
WIND_CELL = (1024, 128)
WIND_SCALE = 2
# Fog: side of the tile.
FOG_SIZE = 512


def smooth(low, high, value):
    """Smooth step of an array between two edges, which may be given in decreasing order."""
    t = numpy.clip((value - low) / (high - low), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def grid(width, height):
    """Coordinates of the pixel centers of a picture, as two arrays."""
    ys, xs = numpy.mgrid[0:height, 0:width]
    return xs + 0.5, ys + 0.5


def paint(core, rim, body, rim_color):
    """Lays a core over a rim and returns straight RGBA, the transparent pixels in the colour of the rim.

    core and rim are coverages from 0 to 1, body the colour of the core at each pixel, rim_color one colour.
    """
    alpha = core + rim * (1.0 - core)
    part = numpy.where(alpha > 1e-6, core / numpy.maximum(alpha, 1e-6), 0.0)
    edge = numpy.array(rim_color, dtype=float)
    rgb = edge + (body - edge) * part[..., None]
    return numpy.concatenate((rgb, alpha[..., None] * 255.0), axis=-1)


def gradient(first, second, amount):
    """Colour at each pixel, from the first to the second by an amount from 0 to 1."""
    a = numpy.array(first, dtype=float)
    b = numpy.array(second, dtype=float)
    return a + (b - a) * numpy.clip(amount, 0.0, 1.0)[..., None]


def reduce(rgba, factor):
    """Reduces straight RGBA by a whole factor, the colours weighted by their alpha, and returns the image."""
    height, width = rgba.shape[0] // factor, rgba.shape[1] // factor
    blocks = rgba.reshape(height, factor, width, factor, 4)
    alpha = blocks[..., 3:4]
    total = alpha.sum(axis=(1, 3))
    weighted = (blocks[..., :3] * alpha).sum(axis=(1, 3))
    plain = blocks[..., :3].mean(axis=(1, 3))
    rgb = numpy.where(total > 1e-6, weighted / numpy.maximum(total, 1e-6), plain)
    out = numpy.concatenate((rgb, total / (factor * factor)), axis=-1)
    return Image.fromarray(numpy.clip(numpy.rint(out), 0, 255).astype(numpy.uint8), "RGBA")


# --- Flakes ---------------------------------------------------------------------------------------------------------

def flake_round(seed, squash, turn):
    """Distance function of a nearly round dab: negative inside, in units of its radius."""
    rng = numpy.random.default_rng(seed)
    waves = [(n, rng.uniform(0.012, 0.035), rng.uniform(0.0, math.tau)) for n in (2, 3, 5)]

    def distance(x, y):
        c, s = math.cos(turn), math.sin(turn)
        u, v = (x * c + y * s) / squash, (-x * s + y * c) * squash
        angle = numpy.arctan2(v, u)
        radius = 1.0 + sum(a * numpy.cos(n * angle + p) for n, a, p in waves)
        return numpy.hypot(u, v) - radius
    return distance


def flake_clump(seed):
    """Distance function of an irregular clump, a few dabs which melt into each other."""
    del seed
    dabs = ((-0.30, 0.20, 0.62), (0.34, 0.30, 0.52), (0.10, -0.36, 0.56), (-0.42, -0.30, 0.36), (0.52, -0.14, 0.34))

    def distance(x, y):
        total = 0.0
        for cx, cy, radius in dabs:
            total = total + numpy.exp(-9.0 * (numpy.hypot(x - cx, y - cy) - radius))
        return -numpy.log(total) / 9.0
    return distance


def flake_star(seed):
    """Distance function of a slightly six-pointed flake."""
    rng = numpy.random.default_rng(seed)
    jitter = [rng.uniform(-0.03, 0.03) for _ in range(6)]

    def distance(x, y):
        angle = numpy.arctan2(y, x) + math.pi / 2.0
        lobe = numpy.cos(6.0 * angle) * 0.5 + 0.5
        arm = numpy.floor((angle % math.tau) / (math.tau / 6.0) + 0.5).astype(int) % 6
        radius = 0.70 + (0.34 + numpy.take(jitter, arm)) * lobe ** 1.6
        return numpy.hypot(x, y) - radius
    return distance


def flake(distance, core_radius):
    """Draws one flake in its cell and returns straight RGBA at the larger size."""
    side = FLAKE_CELL * FLAKE_SCALE
    x, y = grid(side, side)
    x, y = x - side / 2.0, y - side / 2.0
    unit = core_radius * FLAKE_SCALE
    soft = 1.6 * FLAKE_SCALE
    width = 3.4 * FLAKE_SCALE
    slip = 2.0 * FLAKE_SCALE
    inside = distance(x / unit, y / unit) * unit
    core = smooth(soft, -soft, inside)
    # The rim, and its thicker part on the lower right, away from the light.
    around = smooth(width + soft, width - 2.0 * soft, inside)
    below = distance((x - slip * 0.75) / unit, (y - slip) / unit) * unit
    cast = smooth(width + soft, width - 2.0 * soft, below)
    rim = numpy.maximum(around * 0.50, cast * 0.95)
    body = gradient(WHITE, SNOW_SHADE, smooth(-0.35, 1.05, (x * 0.6 + y * 0.8) / unit))
    return paint(core, rim, body, SNOW_RIM)


def picture_flakes():
    """Draws the four snowflakes."""
    shapes = (
        (flake_round(11, 1.03, 0.4), 18.6),
        (flake_round(23, 1.09, 2.1), 17.8),
        (flake_clump(31), 19.2),
        (flake_star(47), 18.4),
    )
    return reduce(numpy.concatenate([flake(shape, radius) for shape, radius in shapes], axis=1), FLAKE_SCALE)


# --- Rain -----------------------------------------------------------------------------------------------------------

def streak(top, bottom, half, lean):
    """Draws one streak of rain in its cell and returns straight RGBA at the larger size.

    top and bottom are the ends in pixels of the cell, half the half width at the head, lean where the widest part
    is along the streak, from 0 at the top to 1 at the bottom.
    """
    width, height = RAIN_CELL[0] * RAIN_SCALE, RAIN_CELL[1] * RAIN_SCALE
    x, y = grid(width, height)
    x = (x - width / 2.0) / RAIN_SCALE
    t = numpy.clip((y / RAIN_SCALE - top) / (bottom - top), 0.0, 1.0)
    # Thin tail above, rounded head below.
    rise = smooth(0.0, lean, t) ** 0.8
    fall = numpy.sqrt(numpy.clip(1.0 - ((t - lean) / (1.0 - lean)) ** 2, 0.0, 1.0))
    wide = half * numpy.where(t < lean, 0.30 + 0.70 * rise, fall) * smooth(0.0, 0.05, t)
    ends = ((y / RAIN_SCALE) > top) & ((y / RAIN_SCALE) < bottom)
    soft = 0.9
    core = smooth(soft * 0.5, -soft * 0.5, numpy.abs(x) - wide) * ends
    rim = smooth(soft, -soft * 0.2, numpy.abs(x) - wide - 1.5) * ends
    dense = 0.34 + 0.66 * smooth(0.0, 0.85, t) ** 1.3
    core = core * dense * smooth(0.0, 0.10, t)
    rim = rim * dense * 0.55 * smooth(0.0, 0.14, t) * smooth(0.0, 1.0, wide / 1.2)
    # The light edge on the left, the deeper blue on the right.
    across = x / numpy.maximum(wide, 0.3)
    body = gradient(RAIN_BODY, RAIN_DEEP, smooth(0.1, 1.0, across))
    light = smooth(-0.25, -0.75, across)[..., None]
    body = body + (numpy.array(RAIN_LIGHT, dtype=float) - body) * light * 0.9
    return paint(core, rim, body, RAIN_LIGHT)


def picture_rain():
    """Draws the four streaks of rain."""
    cells = (streak(8.0, 121.0, 5.4, 0.80), streak(26.0, 118.0, 4.8, 0.76), streak(14.0, 122.0, 6.2, 0.84),
             streak(44.0, 116.0, 4.4, 0.72))
    return reduce(numpy.concatenate(cells, axis=1), RAIN_SCALE)


# --- Wind -----------------------------------------------------------------------------------------------------------

def gust_path(start, end, level, wave, length, curl=0.0, turns=1.3, up=True):
    """Points of one stroke of a gust, one per pixel of the larger drawing, in pixels of the cell.

    The stroke waves from start to end at a level, then may end in a curl of the given radius.
    """
    points = []
    step = 1.0 / WIND_SCALE
    count = int((end - start) / step)
    for index in range(count + 1):
        x = start + index * step
        # The wave is flat where the stroke ends, so the curl leaves it without a corner.
        points.append((x, level + wave * (math.cos(math.tau * (x - end) / length) - 1.0)))
    if curl > 0.0:
        sign = -1.0 if up else 1.0
        sweep = math.tau * turns
        angle = 0.0
        x, y = points[-1]
        while angle < sweep:
            radius = curl * (1.0 - 0.72 * (angle / sweep) ** 0.9)
            angle += step / radius
            x += math.cos(angle) * step
            y += sign * math.sin(angle) * step
            points.append((x, y))
    return points


def stamp(mask, x, y, radius, value):
    """Marks a soft disc in a mask, keeping the largest value."""
    reach = int(radius + 2.5)
    x0, y0 = int(x) - reach, int(y) - reach
    x1, y1 = int(x) + reach + 1, int(y) + reach + 1
    if x0 < 0 or y0 < 0 or x1 > mask.shape[1] or y1 > mask.shape[0]:
        raise ValueError("stroke out of its cell")
    ys, xs = numpy.mgrid[y0:y1, x0:x1]
    disc = smooth(radius + 0.9, radius - 0.9, numpy.hypot(xs + 0.5 - x, ys + 0.5 - y)) * value
    numpy.maximum(mask[y0:y1, x0:x1], disc, out=mask[y0:y1, x0:x1])


def gust(strokes, seed):
    """Draws the strokes of one gust in its cell and returns straight RGBA at the larger size."""
    width, height = WIND_CELL[0] * WIND_SCALE, WIND_CELL[1] * WIND_SCALE
    core = numpy.zeros((height, width))
    rim = numpy.zeros((height, width))
    rng = numpy.random.default_rng(seed)
    for points, thick, head in strokes:
        count = len(points)
        # A slow change of pressure along the stroke, as a brush leaves.
        knots = rng.uniform(0.72, 1.0, 12)
        for index, (x, y) in enumerate(points):
            u = index / (count - 1)
            # Thin and faint on the left, full before the end, then tapering to the tip.
            swell = smooth(0.0, head, u) ** 0.75 * smooth(1.0, 0.80, u) ** 0.7
            fade = smooth(0.02, 0.38, u) * smooth(1.0, 0.93, u)
            press = numpy.interp(u * 11.0, numpy.arange(12), knots)
            half = (0.45 + thick * swell) * WIND_SCALE
            px, py = x * WIND_SCALE, y * WIND_SCALE
            stamp(core, px, py, half, fade * press)
            stamp(rim, px + 0.5 * WIND_SCALE, py + 0.9 * WIND_SCALE, half + 1.5 * WIND_SCALE, fade ** 0.7 * 0.95)
    body = numpy.empty((height, width, 3))
    body[...] = WHITE
    return paint(core, rim, body, SNOW_RIM)


def picture_wind():
    """Draws the four gusts."""
    cells = (
        gust((
            (gust_path(250.0, 800.0, 50.0, 4.0, 520.0, curl=17.0), 1.9, 0.6),
            (gust_path(60.0, 930.0, 76.0, 5.0, 610.0), 2.1, 0.55),
            (gust_path(330.0, 700.0, 98.0, 3.0, 430.0, curl=11.0, turns=1.15, up=False), 1.5, 0.6),
        ), 5),
        gust((
            (gust_path(120.0, 900.0, 46.0, 4.5, 640.0), 1.7, 0.5),
            (gust_path(40.0, 840.0, 82.0, 5.5, 560.0, curl=19.0, turns=1.35), 2.2, 0.6),
        ), 7),
        gust((
            (gust_path(300.0, 960.0, 42.0, 3.5, 500.0), 1.5, 0.5),
            (gust_path(90.0, 760.0, 64.0, 5.0, 580.0), 2.0, 0.55),
            (gust_path(200.0, 880.0, 88.0, 4.0, 660.0, curl=14.0, turns=1.2, up=False), 1.8, 0.6),
        ), 9),
        gust((
            (gust_path(150.0, 720.0, 62.0, 4.0, 470.0, curl=15.0, turns=1.3), 1.8, 0.6),
            (gust_path(50.0, 970.0, 86.0, 5.5, 700.0), 2.1, 0.5),
            (gust_path(420.0, 850.0, 106.0, 3.0, 400.0), 1.3, 0.5),
        ), 13),
    )
    return reduce(numpy.concatenate(cells, axis=0), WIND_SCALE)


# --- Fog ------------------------------------------------------------------------------------------------------------

def spectral(seed, scale, slope, stretch=1.0):
    """Periodic smooth noise of the tile: about scale lumps across it, finer detail falling with the slope.

    A stretch above 1 makes the lumps longer horizontally. The values have a zero mean and a unit deviation.
    """
    rng = numpy.random.default_rng(seed)
    white = rng.standard_normal((FOG_SIZE, FOG_SIZE))
    fy = numpy.fft.fftfreq(FOG_SIZE, 1.0 / FOG_SIZE)[:, None]
    fx = numpy.fft.fftfreq(FOG_SIZE, 1.0 / FOG_SIZE)[None, :]
    k = numpy.hypot(fx * stretch, fy) / scale
    k[0, 0] = 1.0
    gain = numpy.where(k < 1.0, k ** 1.5, k ** -slope) * numpy.exp(-(k * scale / 90.0) ** 2)
    gain[0, 0] = 0.0
    field = numpy.fft.ifft2(numpy.fft.fft2(white) * gain).real
    return (field - field.mean()) / field.std()


def spread(field, mean=0.5):
    """Spreads a field over the full range from 0 to 1, with the given mean."""
    low, high = numpy.percentile(field, (0.05, 99.95))
    unit = numpy.clip((field - low) / (high - low), 0.0, 1.0)
    power_low, power_high = 0.2, 5.0
    for _ in range(40):
        power = math.sqrt(power_low * power_high)
        if (unit ** power).mean() > mean:
            power_low = power
        else:
            power_high = power
    return unit ** math.sqrt(power_low * power_high)


def cells_noise(seed, count):
    """Periodic field of rounded lumps: 1 at the centre of a lump, 0 where lumps meet."""
    rng = numpy.random.default_rng(seed)
    x, y = grid(FOG_SIZE, FOG_SIZE)
    reach = FOG_SIZE / math.sqrt(count) * 0.80
    # A smooth minimum of the distances: no crease where two lumps meet.
    total = numpy.zeros((FOG_SIZE, FOG_SIZE))
    for cx, cy, size in zip(rng.uniform(0, FOG_SIZE, count), rng.uniform(0, FOG_SIZE, count),
                            rng.uniform(0.75, 1.35, count)):
        dx = numpy.abs(x - cx)
        dy = numpy.abs(y - cy)
        dx = numpy.minimum(dx, FOG_SIZE - dx)
        dy = numpy.minimum(dy, FOG_SIZE - dy)
        total += numpy.exp(-7.0 * numpy.hypot(dx, dy) / (size * reach))
    nearest = -numpy.log(total) / 7.0 * reach
    lump = numpy.clip(1.0 - nearest / reach, 0.0, 1.0)
    return lump * lump * (3.0 - 2.0 * lump)


def picture_fog():
    """Draws the noise of the fog."""
    # Red: large soft billows.
    red = spread(spectral(101, 3.4, 3.4))
    # Green: finer wisps, twice as long as they are high.
    green = spread(spectral(211, 8.0, 2.9, stretch=2.0) + 0.45 * spectral(213, 4.0, 3.0, stretch=2.0))
    # Blue: an overcast sky, rounded lumps gathered by a broad cover, with soft detail inside.
    cover = spectral(307, 4.2, 3.3)
    lumps = cells_noise(311, 44) + 0.35 * cells_noise(313, 110)
    mass = 0.50 * cover + 1.5 * lumps + 0.06 * spectral(317, 10.0, 3.4)
    blue = spread(smooth(-2.2, 2.2, (mass - mass.mean()) / mass.std()))
    rgb = numpy.stack((red, green, blue), axis=-1) * 255.0
    return Image.fromarray(numpy.clip(numpy.rint(rgb), 0, 255).astype(numpy.uint8), "RGB")


PICTURES = (
    ("flakes", picture_flakes, "Four snowflakes in cells of 64 by 64 pixels, moved by the game as falling snow"),
    ("rain", picture_rain, "Four streaks of rain in cells of 32 by 128 pixels, moved by the game as falling rain"),
    ("wind", picture_wind, "Four gusts of wind in cells of 1024 by 128 pixels, moved by the game across the map"),
    ("fog", picture_fog, "Tiling noise of the fog and of the overcast sky, one layer in each channel, for a shader"),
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
    """Writes a contact sheet of the pictures over the colours of the snow, of the meadow and of the sky."""
    grounds = ((250, 252, 255), (104, 138, 82), (18, 92, 170))
    width = max(image.width for image in images) + 16
    height = sum(image.height + 8 for image in images) + 8
    board = Image.new("RGB", (width * len(grounds), height))
    for column, ground in enumerate(grounds):
        board.paste(ground, (column * width, 0, (column + 1) * width, height))
        top = 8
        for image in images:
            board.paste(image, (column * width + 8, top), image if image.mode == "RGBA" else None)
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
    return 0


if __name__ == "__main__":
    sys.exit(main())
