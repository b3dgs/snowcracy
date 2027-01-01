#!/usr/bin/env python3
"""Generates the lights of an evening on the resort: the glow and the sparks of the fireworks, and the hand torch.

Usage (from the repository root, Python 3 with Pillow 13.0.0 and NumPy 2.5.3):
    python3 -I scripts/generate-evening-pictures.py [--sheet contact-sheet.png]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/evening/:
    glow.png         128 by 128 pixels, a soft round light: a small bright core and a long gentle tail
    star.png         32 by 32 pixels, one spark of a firework: a small bright core in a tight halo
    torch.png        a row of 6 cells of 48 by 64 pixels, a hand torch whose flame flickers, a loop of 6 frames
    provenance.json  the provenance record of the folder
--sheet also writes a contact sheet, outside the resources: the glow and the spark tinted and added over dark blue at
several sizes, a descent of torches each in its glow, and the frames of the torch at 64, 24 and 12 pixels high on dark
blue and on the cream paper of the map.

The glow and the spark are white, and only their alpha tells their light: the game tints them and adds them to the
night, the glow from 6 to 900 pixels wide and the spark from 2 to 14. Their alpha is a function of the distance to the
centre only, which falls without a step and is exactly 0 from a radius on, inside the picture: no edge and no square
shows, however large it is drawn. The long tail of the glow takes few of the 256 values of an alpha over many pixels,
which would draw rings once enlarged: each pixel is rounded up or down by a fixed fine pattern instead, so the rings
break into a grain too faint to see.

The torch is drawn with normal alpha. Its foot is at the bottom centre of its cell. A stick of pale wood, which leans
a little forward, carries a dark wick bound by two turns of cord. The flame is a teardrop which leans back, as that of
a torch carried down a slope: three layers, from orange to amber to pale yellow, each a little shorter than the one
around it. Over the 6 frames a wave climbs the flame once, its height breathes and a small tongue leaves its tip and
fades: the last frame joins the first. The shapes are wide and few, so a torch 12 pixels high is still a stick under
a warm light.

Each picture is truecolor with straight alpha on a transparent ground. Everything is drawn here, without third-party
material and without generative image model. Two runs give the same bytes: the only random values come from a fixed
seed and nothing reads a clock.
"""
import json
import math
import os
import sys

import numpy
from PIL import Image

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "evening")
SCRIPT = "scripts/generate-evening-pictures.py"

# The sizes of the glow and of the spark, and the radius from which each is transparent.
GLOW = 128
GLOW_RADIUS = 62.0
STAR = 32
STAR_RADIUS = 15.0

# The cell of a frame of the torch, its frames, and the factor of the larger drawing.
CELL_WIDTH = 48
CELL_HEIGHT = 64
FRAMES = 6
SCALE = 6

# The stick: its foot, its top, and its half widths at both.
FOOT = (24.0, 63.0)
TOP = (27.0, 33.0)
STICK = (2.6, 3.4)

# The place where the flame is born, its height, its half width and how far its tip leans back.
FIRE = (27.6, 30.0)
FIRE_HEIGHT = 27.0
FIRE_HALF = 10.5
FIRE_LEAN = -6.5

# The colours of the wood, from its lit side to its shadow, of the wick and of its cord.
WOOD_LIGHT = (214, 160, 98)
WOOD_DARK = (118, 72, 40)
WICK_LIGHT = (96, 62, 44)
WICK_DARK = (44, 28, 26)
CORD = (236, 206, 150)

# The layers of the flame, from the outside: colour at its foot, colour at its tip, share of the width and of the
# height of the flame.
LAYERS = (
    ((255, 84, 18), (255, 132, 28), 1.0, 1.0),
    ((255, 156, 30), (255, 184, 48), 0.7, 0.8),
    ((255, 226, 110), (255, 244, 176), 0.42, 0.56),
    ((255, 252, 226), (255, 252, 226), 0.2, 0.3),
)

# The grounds of the contact sheet: the night over the map, and the cream paper of the map.
NIGHT = (10, 18, 44)
PAPER = (244, 234, 208)

# The tints of the contact sheet: a torch, gold, red, green, blue and white sparks.
TINTS = ((255, 170, 70), (255, 214, 120), (255, 80, 90), (110, 255, 150), (110, 170, 255), (255, 255, 255))


def smooth(value):
    """Smooth step of a value between 0 and 1, flat at both ends."""
    value = numpy.clip(value, 0.0, 1.0)
    return value * value * (3.0 - 2.0 * value)


def distances(size):
    """Distance of each pixel of a square picture to its centre, in pixels."""
    axis = numpy.arange(size) + 0.5 - size / 2.0
    return numpy.hypot(axis[None, :], axis[:, None])


def light(alpha, seed):
    """White picture of an alpha between 0 and 1, each pixel rounded up or down by a fixed fine pattern."""
    random = numpy.random.Generator(numpy.random.PCG64(seed))
    grain = random.random(alpha.shape)
    grain = (grain + numpy.roll(grain, 1, 0)[::-1] + numpy.roll(grain, 1, 1)[:, ::-1]) / 3.0
    levels = alpha * 255.0
    values = numpy.floor(levels + numpy.where(levels > 0.0, grain, 0.0))
    picture = numpy.full(alpha.shape + (4,), 255, dtype=numpy.uint8)
    picture[..., 3] = numpy.clip(values, 0, 255).astype(numpy.uint8)
    return Image.fromarray(picture, "RGBA")


def glow():
    """Soft round light: a small bright core, a shoulder and a long tail, closed by a window without a step."""
    place = distances(GLOW) / GLOW_RADIUS
    core = 0.45 * numpy.exp(-(place / 0.085) ** 2)
    shoulder = 0.25 * numpy.exp(-(place / 0.24) ** 2)
    tail = 0.3 / (1.0 + (place / 0.3) ** 2)
    window = numpy.clip(1.0 - place * place, 0.0, 1.0) ** 2
    return light((core + shoulder + tail) * window, 11)


def star():
    """Spark of a firework: a small bright core in a tight halo."""
    place = distances(STAR) / STAR_RADIUS
    core = 0.72 * numpy.exp(-(place / 0.17) ** 2)
    halo = 0.28 * numpy.exp(-(place / 0.42) ** 2)
    window = numpy.clip(1.0 - place * place, 0.0, 1.0) ** 2
    return light(numpy.minimum((core + halo) * window * 1.06, 1.0), 12)


def over(picture, color, cover):
    """Lays a colour over a picture of premultiplied colours and alpha, by a cover between 0 and 1."""
    cover = cover[..., None]
    picture[..., :3] = picture[..., :3] * (1.0 - cover) + numpy.asarray(color, dtype=float) * cover
    picture[..., 3:] = picture[..., 3:] * (1.0 - cover) + cover


def mixed(first, second, amount):
    """Colour between two colours, for an amount given for each pixel."""
    return numpy.asarray(first, dtype=float) * (1.0 - amount[..., None]) + numpy.asarray(second, dtype=float) * amount[
        ..., None]


def stick(picture, x, y):
    """Draws the stick and its wick on a frame: pale wood lit from the flame side, a dark bound head."""
    span = FOOT[1] - TOP[1]
    along = (FOOT[1] - y) / span
    middle = FOOT[0] + (TOP[0] - FOOT[0]) * along
    half = STICK[0] + (STICK[1] - STICK[0]) * numpy.clip(along, 0.0, 1.0)
    across = (x - middle) / half
    edge = 1.0 / (half * SCALE)
    body = smooth((1.0 - numpy.abs(across)) / edge * 0.5 + 0.5) * smooth((along + 0.0) * span * SCALE)
    body = body * smooth((1.0 - along) * span * SCALE + 0.5)
    shade = smooth(0.5 + 0.5 * across) * 0.75 + 0.25 * smooth(1.0 - along * 1.4)
    warm = smooth((along - 0.45) / 0.55)
    wood = mixed(mixed(WOOD_LIGHT, WOOD_DARK, shade), (255, 190, 110), 0.35 * warm * (1.0 - shade))
    picture[..., :3] = picture[..., :3] * (1.0 - body[..., None]) + wood * body[..., None]
    picture[..., 3] = picture[..., 3] * (1.0 - body) + body
    # The wick: a wider dark head around the top of the stick, with two turns of pale cord.
    head_along = (TOP[1] + 5.0 - y) / 9.5
    head_middle = TOP[0] + (TOP[0] - FOOT[0]) / span * (TOP[1] - y) + 0.1
    head_half = 4.6 + 0.9 * numpy.sin(math.pi * numpy.clip(head_along, 0.0, 1.0))
    head_across = (x - head_middle) / head_half
    head = smooth((1.0 - numpy.abs(head_across)) * head_half * SCALE * 0.5 + 0.5)
    head = head * smooth(head_along * 9.5 * SCALE * 0.5) * smooth((1.0 - head_along) * 9.5 * SCALE * 0.5)
    wick = mixed(WICK_LIGHT, WICK_DARK, smooth(0.5 + 0.5 * head_across))
    wick = mixed(wick, (255, 150, 60), 0.5 * smooth((head_along - 0.55) / 0.45))
    picture[..., :3] = picture[..., :3] * (1.0 - head[..., None]) + wick * head[..., None]
    picture[..., 3] = picture[..., 3] * (1.0 - head) + head
    for turn in (0.18, 0.4):
        band = head * smooth(1.0 - numpy.abs(head_along - turn - 0.05 * head_across) / 0.075)
        over(picture, CORD, band * 0.9)


def tongue(x, y, phase, share, rise):
    """Cover of a layer of the flame: a teardrop on a middle line which leans back and waves, 1 inside."""
    height = FIRE_HEIGHT * rise * (1.0 + 0.09 * math.sin(phase) + 0.05 * math.sin(2.0 * phase + 1.0))
    along = (FIRE[1] + 2.5 - y) / height
    inside = numpy.clip(along, 0.0, 1.0)
    wave = 2.3 * numpy.sin(phase - 4.4 * inside) * inside ** 1.2 + 0.8 * numpy.sin(2.0 * phase - 7.0 * inside + 2.0
                                                                                  ) * inside ** 2
    middle = FIRE[0] + FIRE_LEAN * inside ** 1.6 * (1.0 + 0.12 * math.sin(phase + 0.6)) + wave
    belly = inside ** 0.5 * (1.0 - inside) ** 0.78 / 0.533
    half = FIRE_HALF * share * belly * (1.0 + 0.07 * math.sin(phase + 2.0))
    gap = numpy.abs(x - middle) - half
    cover = smooth(0.5 - gap * SCALE / 2.2)
    return cover * (along > 0.0) * (along < 1.0), inside


def ember(x, y, phase):
    """Cover of the small tongue which leaves the tip of the flame, rises and fades, once in the loop."""
    age = (phase / (2.0 * math.pi) + 0.55) % 1.0
    centre_x = FIRE[0] + FIRE_LEAN * (1.0 + 0.45 * age) + 1.5 * math.sin(6.0 * age)
    centre_y = FIRE[1] + 2.5 - FIRE_HEIGHT * (0.97 + 0.15 * age)
    radius_x = 2.0 * (1.0 - age) + 0.3
    radius_y = 3.4 * (1.0 - age) + 0.4
    turned_x = (x - centre_x) + 0.35 * (y - centre_y)
    place = numpy.hypot(turned_x / radius_x, (y - centre_y) / radius_y)
    return smooth((1.0 - place) * 2.0 + 0.5) * smooth((1.0 - age) / 0.15) * smooth(age / 0.12)


def frame(index):
    """One frame of the torch, as a picture of its cell."""
    width = CELL_WIDTH * SCALE
    height = CELL_HEIGHT * SCALE
    x = ((numpy.arange(width) + 0.5) / SCALE)[None, :] * numpy.ones((height, 1))
    y = ((numpy.arange(height) + 0.5) / SCALE)[:, None] * numpy.ones((1, width))
    phase = 2.0 * math.pi * index / FRAMES
    picture = numpy.zeros((height, width, 4))
    stick(picture, x, y)
    # A thin dark red fringe first, so the flame keeps its outline on the pale paper of the map by day.
    fringe, inside = tongue(x, y + 0.9, phase, 1.13, 1.06)
    over(picture, (206, 52, 16), fringe * 0.55)
    for foot, tip, share, rise in LAYERS:
        cover, inside = tongue(x, y, phase, share, rise)
        color = mixed(foot, tip, inside)
        cover = cover[..., None]
        picture[..., :3] = picture[..., :3] * (1.0 - cover) + color * cover
        picture[..., 3:] = picture[..., 3:] * (1.0 - cover) + cover
    spark = ember(x, y, phase)
    over(picture, (255, 140, 30), spark)
    over(picture, (255, 214, 96), smooth(spark * 2.5 - 1.4))
    return reduced_blocks(picture)


def reduced_blocks(picture):
    """Reduces a larger drawing by its factor, the colours weighted by their alpha, to a straight alpha picture."""
    height = picture.shape[0] // SCALE
    width = picture.shape[1] // SCALE
    alpha = picture[..., 3:]
    blocks = numpy.concatenate((picture[..., :3] * alpha, alpha), axis=2)
    blocks = blocks.reshape(height, SCALE, width, SCALE, 4).mean(axis=(1, 3))
    out = numpy.zeros((height, width, 4))
    cover = blocks[..., 3]
    out[..., :3] = numpy.where(cover[..., None] > 0.0, blocks[..., :3] / numpy.maximum(cover[..., None], 1e-9), 0.0)
    out[..., 3] = cover * 255.0
    out[cover < 0.5 / 255.0] = 0.0
    return Image.fromarray(numpy.clip(numpy.rint(out), 0, 255).astype(numpy.uint8), "RGBA")


def torch():
    """Row of the frames of the torch."""
    row = Image.new("RGBA", (FRAMES * CELL_WIDTH, CELL_HEIGHT), (0, 0, 0, 0))
    for index in range(FRAMES):
        row.paste(frame(index), (index * CELL_WIDTH, 0))
    return row


def provenance():
    """Writes the provenance record of the folder."""
    comments = {
        "glow.png": "Soft round white light of 128 pixels, a small bright core and a long gentle tail whose alpha is 0 "
                    "before the edge, tinted and added by the game for the torches, the fireworks and their light on "
                    "the snow",
        "star.png": "White spark of a firework of 32 pixels, a small bright core in a tight halo, tinted and added by "
                    "the game",
        "torch.png": "Hand torch of the torchlight descent on a transparent ground, a row of 6 cells of 48 by 64 "
                     "pixels, its foot at the bottom centre of a cell: a stick of pale wood, a dark bound wick and a "
                     "flame from orange to pale yellow which leans back and flickers, a loop of 6 frames",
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


def added(board, picture, x, y, size, tint, strength=1.0):
    """Adds a white light to a board of float colours, as the game does: scaled to a size, tinted, centred."""
    size = max(int(round(size)), 1)
    scaled = picture.convert("RGBa").resize((size, size), Image.Resampling.BILINEAR)
    alpha = numpy.asarray(scaled, dtype=float)[..., 3] / 255.0 * strength
    left = int(round(x - size / 2.0))
    top = int(round(y - size / 2.0))
    first_x, first_y = max(left, 0), max(top, 0)
    last_x, last_y = min(left + size, board.shape[1]), min(top + size, board.shape[0])
    if last_x <= first_x or last_y <= first_y:
        return
    part = alpha[first_y - top:last_y - top, first_x - left:last_x - left]
    board[first_y:last_y, first_x:last_x] += part[..., None] * numpy.asarray(tint, dtype=float)


def sheet(path, glow_image, star_image, torch_image):
    """Writes the contact sheet: the lights added over the night, and the torch on the night and on paper."""
    width, height = 1400, 900
    board = numpy.zeros((height, width, 3)) + numpy.asarray(NIGHT, dtype=float)
    added(board, glow_image, 1050, 330, 900, (255, 214, 120), 0.8)
    for index, size in enumerate((6, 12, 24, 48, 96, 160, 260)):
        added(board, glow_image, 40 + index * 30 + sum((6, 12, 24, 48, 96, 160, 260)[:index]) * 0.9, 150, size,
              TINTS[index % len(TINTS)])
    for row, tint in enumerate(TINTS):
        for index, size in enumerate((2, 3, 4, 6, 8, 10, 14)):
            added(board, star_image, 40 + index * 34, 330 + row * 26, size, tint)
    # A burst as the game may draw it: sparks on a sphere, each in a small glow.
    random = numpy.random.Generator(numpy.random.PCG64(5))
    for index in range(90):
        angle = random.uniform(0.0, 2.0 * math.pi)
        reach = 150.0 * math.sqrt(random.uniform(0.05, 1.0))
        place_x = 1050 + reach * math.cos(angle)
        place_y = 330 + reach * math.sin(angle) + 0.0009 * reach * reach
        added(board, glow_image, place_x, place_y, 26, (255, 90, 110), 0.35)
        added(board, star_image, place_x, place_y, random.uniform(5.0, 12.0), (255, 150, 160))
    picture = Image.fromarray(numpy.clip(numpy.rint(board), 0, 255).astype(numpy.uint8), "RGB").convert("RGBA")
    picture.paste(Image.new("RGBA", (width // 2, 250), PAPER + (255,)), (0, height - 250))
    cells = [torch_image.crop((index * CELL_WIDTH, 0, (index + 1) * CELL_WIDTH, CELL_HEIGHT))
             for index in range(FRAMES)]
    for side in range(2):
        left = 20 + side * (width // 2)
        for index, cell in enumerate(cells):
            large = cell.resize((CELL_WIDTH * 3, CELL_HEIGHT * 3), Image.Resampling.NEAREST)
            picture.alpha_composite(large, (left + index * 78, height - 240))
            picture.alpha_composite(cell, (left + 480 + index * 34, height - 240))
            for tall, top in ((24, 150), (12, 100)):
                small = cell.convert("RGBa").resize((tall * CELL_WIDTH // CELL_HEIGHT, tall),
                                                    Image.Resampling.BILINEAR).convert("RGBA")
                picture.alpha_composite(small, (left + 490 + index * 30, height - top))
    # A descent: torches 12 and 24 pixels high along a winding line, each in its glow.
    board = numpy.asarray(picture.convert("RGB"), dtype=float).copy()
    places = []
    for index in range(26):
        along = index / 25.0
        place_x = 60 + 560 * along + 60 * math.sin(along * 9.0)
        place_y = 470 + 150 * along
        tall = 12 if index % 2 else 24
        places.append((place_x, place_y, tall, index))
        added(board, glow_image, place_x, place_y - tall * 0.75, tall * 7.0, (255, 150, 60), 0.8)
    picture = Image.fromarray(numpy.clip(numpy.rint(board), 0, 255).astype(numpy.uint8), "RGB").convert("RGBA")
    for place_x, place_y, tall, index in places:
        wide = tall * CELL_WIDTH // CELL_HEIGHT
        small = cells[index % FRAMES].convert("RGBa").resize((wide, tall), Image.Resampling.BILINEAR).convert("RGBA")
        picture.alpha_composite(small, (int(place_x - wide / 2), int(place_y - tall)))
    picture.convert("RGB").save(path, "PNG")


def main():
    """Writes the pictures of the evening and the provenance record."""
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
    glow_image = glow()
    star_image = star()
    torch_image = torch()
    glow_image.save(os.path.join(FOLDER, "glow.png"), "PNG", optimize=True)
    star_image.save(os.path.join(FOLDER, "star.png"), "PNG", optimize=True)
    torch_image.save(os.path.join(FOLDER, "torch.png"), "PNG", optimize=True)
    provenance()
    if board:
        sheet(board, glow_image, star_image, torch_image)
    return 0


if __name__ == "__main__":
    sys.exit(main())
