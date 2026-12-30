#!/usr/bin/env python3
"""Generates the pictures of the random events of the game, the picture side of the postcard that tells each event.

Usage (from the repository root, Python 3 with Pillow 13.0.0):
    python3 -I scripts/generate-event-pictures.py [--only name[,name]] [--sheet contact-sheet.png] [--jobs n]
                                                  [--out folder]

Writes into game/src/main/resources/com/b3dgs/snowcracy/images/events/ one opaque truecolor picture of 640 by 360
pixels for each event (rockfall, avalanche, power-cut, strike, flu, energy, video, grant, press, race, film, concert,
classes) and the provenance.json of the folder. --out writes them into another folder, --sheet also writes a contact
sheet, outside the resources: the pictures at their size, then reduced to 170 by 96 pixels, the smallest size the game
shows them at.

The pictures belong to the series of the lift pictures and of the visitor pictures, in the manner of the piste map of
the game, a painted and printed ski map: luminous snow with blue shadows that follow the slope, a deep blue sky, far
ranges with brown rock, dark green firs, and the hardware in dark ink with a few accents of navy, gold and red. The
light comes from the upper left. A picture has one subject, large enough to be read on a small postcard, and carries
no text, no letter and no logo.

The script stands alone. Its first two parts are the tools of generate-lift-pictures.py (the camera, the scene with
its ground mesh, sky and shadows, the firs, the chalets, the towers and chairs of a lift, the mountain) and of
generate-visitor-pictures.py (the people: a skeleton in three dimensions placed by a pose, dressed with rounded
solids, inked and shaded), kept the same so that the three series look alike. The third part adds what the events
need: boulders, vehicles, masts, a stage, the light of dusk and of night, a brush for the flat drawings laid over a
scene, and the thirteen pictures. Each scene is drawn three times larger than the picture and reduced.

Everything is drawn here, without third-party material and without generative image model. Two runs give the same
bytes: every random choice comes from a fixed seed and nothing reads a clock. A full run takes about a minute with
three jobs.
"""
import json
import math
import multiprocessing
import os
import random
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "images", "events")
SCRIPT = "scripts/generate-event-pictures.py"
# The heaviest file allowed, in bytes.
LIMIT = 400000


# ----------------------------------------------------------------------------------------------------------------------
# First part: the tools of the lift pictures.

# The picture, and the factor of the larger drawing it is reduced from.
WIDTH, HEIGHT = 640, 360
SCALE = 3
FULL_W, FULL_H = WIDTH * SCALE, HEIGHT * SCALE

# The accents of the game, and the ink of the hardware.
NAVY = (21, 48, 95)
GOLD = (245, 191, 42)
RED = (206, 44, 48)
INK = (22, 28, 46)
WHITE = (255, 255, 255)

# Snow, from the full light to the deep shadow.
SNOW_LIGHT = (255, 255, 255)
SNOW_SOFT = (214, 232, 250)
SNOW_SHADE = (112, 164, 226)
SNOW_DEEP = (58, 108, 190)
# Rock, from the lit ochre to the shaded brown.
ROCK_LIGHT = (222, 178, 124)
ROCK_MID = (164, 122, 92)
ROCK_SHADE = (84, 82, 112)
# Firs.
FIR_DARK = (16, 52, 50)
FIR_MID = (30, 84, 66)
FIR_LIGHT = (66, 128, 92)
# Sky, from the zenith to the horizon.
SKY_TOP = (6, 58, 136)
SKY_MID = (22, 104, 186)
SKY_LOW = (104, 178, 232)
HAZE = (150, 196, 236)
# Steel, wood, glass.
STEEL = (198, 206, 216)
STEEL_DARK = (120, 132, 150)
WOOD = (150, 96, 54)
WOOD_DARK = (104, 62, 38)
SKIN = (236, 184, 150)

JACKETS = (RED, GOLD, NAVY, (28, 142, 150), (236, 120, 40), (186, 52, 120), (244, 244, 248), (122, 186, 62),
           (60, 120, 210), (120, 70, 160))
PANTS = ((30, 36, 54), (44, 52, 70), NAVY, (70, 70, 80), (150, 36, 44), (40, 96, 110), (56, 110, 190), (226, 228, 234),
         (236, 176, 44), (36, 40, 60))


# ----------------------------------------------------------------------------------------------------------------------
# Small mathematics.

def add(a, b):
    """Returns the sum of two vectors."""
    return (a[0] + b[0], a[1] + b[1], a[2] + b[2])


def sub(a, b):
    """Returns the difference of two vectors."""
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def mul(a, k):
    """Returns a vector times a number."""
    return (a[0] * k, a[1] * k, a[2] * k)


def dot(a, b):
    """Returns the scalar product of two vectors."""
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def cross(a, b):
    """Returns the vector product of two vectors."""
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def unit(a):
    """Returns a vector with a length of one."""
    length = math.sqrt(dot(a, a)) or 1.0
    return (a[0] / length, a[1] / length, a[2] / length)


def lerp(a, b, t):
    """Returns the point between two vectors, or two numbers."""
    if isinstance(a, tuple):
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(len(a)))
    return a + (b - a) * t


def clamp(value, low=0.0, high=1.0):
    """Keeps a number between two bounds."""
    return low if value < low else high if value > high else value


def smooth(low, high, value):
    """Returns the smooth step of a value between two bounds."""
    t = clamp((value - low) / (high - low))
    return t * t * (3.0 - 2.0 * t)


def mix(first, second, t):
    """Returns the color between two colors."""
    t = clamp(t)
    return (int(first[0] + (second[0] - first[0]) * t + 0.5), int(first[1] + (second[1] - first[1]) * t + 0.5),
            int(first[2] + (second[2] - first[2]) * t + 0.5))


def tone(color, light):
    """Returns a color lit (above 0) toward white or shaded (below 0) toward the ink."""
    if light >= 0:
        return mix(color, WHITE, light)
    return mix(color, INK, -light)


class Noise:
    """Smooth noise of the plane, from a seed."""

    def __init__(self, seed):
        rng = random.Random(seed)
        self.table = [rng.random() for _ in range(65536)]

    def at(self, x, y):
        """Returns the noise at a point, from 0 to 1."""
        xi = math.floor(x)
        yi = math.floor(y)
        fx = x - xi
        fy = y - yi
        fx = fx * fx * (3.0 - 2.0 * fx)
        fy = fy * fy * (3.0 - 2.0 * fy)
        table = self.table
        i0 = xi & 255
        i1 = (xi + 1) & 255
        j0 = (yi & 255) << 8
        j1 = ((yi + 1) & 255) << 8
        a = table[j0 | i0]
        b = table[j0 | i1]
        c = table[j1 | i0]
        d = table[j1 | i1]
        return a + (b - a) * fx + (c - a + (a - b - c + d) * fx) * fy

    def fbm(self, x, y, octaves=4):
        """Returns the sum of several scales of the noise, from 0 to 1."""
        total = 0.0
        weight = 0.5
        for _ in range(octaves):
            total += weight * self.at(x, y)
            x, y = (x * 0.8 - y * 0.6) * 2.03 + 17.1, (x * 0.6 + y * 0.8) * 2.03 + 9.7
            weight *= 0.5
        return total / (1.0 - weight * 2.0)

    def ridged(self, x, y, octaves=6):
        """Returns a noise with sharp crests, from 0 to 1."""
        total = 0.0
        weight = 0.5
        gain = 1.0
        for _ in range(octaves):
            n = 1.0 - abs(2.0 * self.at(x, y) - 1.0)
            n = n * n * gain
            total += weight * n
            gain = clamp(n * 1.6 + 0.25)
            x, y = (x * 0.8 - y * 0.6) * 2.07 + 31.3, (x * 0.6 + y * 0.8) * 2.07 + 11.9
            weight *= 0.5
        return total


# ----------------------------------------------------------------------------------------------------------------------
# The camera and the scene.

class Camera:
    """A camera: a position, a point looked at and a field of view."""

    def __init__(self, position, target, fov=40.0):
        self.position = position
        self.forward = unit(sub(target, position))
        self.right = unit(cross(self.forward, (0.0, 0.0, 1.0)))
        self.up = cross(self.right, self.forward)
        self.focal = FULL_W / 2.0 / math.tan(math.radians(fov) / 2.0)
        flat_right = self.right
        flat_forward = unit((self.forward[0], self.forward[1], 0.0))
        # The sun is up on the left, a little behind the viewer.
        self.sun = unit(add(add(mul(flat_right, -0.80), mul(flat_forward, 0.12)), (0.0, 0.0, 0.58)))

    def project(self, point):
        """Returns the place of a point in the large picture, and its depth."""
        d = sub(point, self.position)
        depth = dot(d, self.forward)
        if depth < 0.2:
            depth = 0.2
        k = self.focal / depth
        return (FULL_W / 2.0 + dot(d, self.right) * k, FULL_H / 2.0 - dot(d, self.up) * k, depth)

    def horizon(self):
        """Returns the height of the horizon in the large picture."""
        f = self.forward
        return FULL_H / 2.0 + self.focal * f[2] / math.hypot(f[0], f[1])


class Frame:
    """A local frame: an origin and the forward, left and up directions."""

    def __init__(self, origin, forward, up=(0.0, 0.0, 1.0), size=1.0):
        self.origin = origin
        self.up = unit(up)
        self.left = unit(cross(self.up, forward))
        self.forward = cross(self.left, self.up)
        self.size = size

    def at(self, forward, left, up):
        """Returns the point at local coordinates."""
        o = self.origin
        f = self.forward
        s = self.left
        u = self.up
        k = self.size
        forward *= k
        left *= k
        up *= k
        return (o[0] + f[0] * forward + s[0] * left + u[0] * up, o[1] + f[1] * forward + s[1] * left + u[1] * up,
                o[2] + f[2] * forward + s[2] * left + u[2] * up)

    def moved(self, forward, left, up, size=1.0):
        """Returns the same frame at another origin."""
        return Frame(self.at(forward, left, up), self.forward, self.up, self.size * size)

    def turned(self, degrees):
        """Returns the frame turned around its up direction."""
        a = math.radians(degrees)
        f = add(mul(self.forward, math.cos(a)), mul(self.left, math.sin(a)))
        return Frame(self.origin, f, self.up, self.size)


class Scene:
    """A picture being drawn: the ground, then the parts sorted by depth."""

    def __init__(self, name, camera, height, seed):
        self.name = name
        self.camera = camera
        self.height = height
        self.rng = random.Random(seed)
        self.noise = Noise(seed + 101)
        self.image = Image.new("RGB", (FULL_W, FULL_H), SKY_MID)
        self.draw = ImageDraw.Draw(self.image)
        self.shadow = Image.new("L", (FULL_W, FULL_H), 0)
        self.shadow_draw = ImageDraw.Draw(self.shadow)
        self.parts = []
        self.marks = []
        # What the ground is made of.
        self.rock_slope = (0.34, 0.54)
        self.rock_from = -1e9
        self.forest = None
        self.grass = None
        self.haze = 26000.0

    def ground(self, x, y):
        """Returns the point of the ground at a place."""
        return (x, y, self.height(x, y))

    # -- depth queue ---------------------------------------------------------------------------------------------------

    def add(self, depth, function):
        """Queues a part at a depth."""
        self.parts.append((depth, len(self.parts), function))

    def flush(self):
        """Draws the queued parts, from the farthest to the nearest."""
        self.parts.sort(key=lambda part: (-part[0], part[1]))
        parts = self.parts
        self.parts = []
        for _, _, function in parts:
            function()

    def ink(self, ppm):
        """Returns the width of the ink line for a number of pixels a meter."""
        return clamp(ppm * 0.016, 0.0, 3.4)

    # -- primitives ----------------------------------------------------------------------------------------------------

    def tube(self, points, radius, color, ink=True, shine=True, least=1.0, bias=0.0, cap=True):
        """Queues a tube along points."""
        cam = self.camera
        flat = [cam.project(p) for p in points]
        depth = sum(p[2] for p in flat) / len(flat)
        ppm = cam.focal / depth
        width = max(least, 2.0 * radius * ppm)
        line = [(p[0], p[1]) for p in flat]
        edge = self.ink(ppm) if ink else 0.0

        def paint():
            draw = self.draw
            if edge >= 0.7:
                self.stroke(draw, line, width + 2.0 * edge, INK, cap)
            self.stroke(draw, line, width, color, cap)
            if shine and width >= 5.0:
                off = width * 0.2
                self.stroke(draw, [(x - off, y - off) for x, y in line], width * 0.3, tone(color, 0.38), cap)
        self.add(depth + bias, paint)

    @staticmethod
    def stroke(draw, line, width, color, cap=True):
        """Draws a line with round ends."""
        w = max(1, int(round(width)))
        draw.line(line, fill=color, width=w, joint="curve")
        if cap and w >= 3:
            r = w / 2.0
            for x, y in (line[0], line[-1]):
                draw.ellipse((x - r, y - r, x + r, y + r), fill=color)

    def ball(self, center, radius, color, ink=True, shine=True, bias=0.0, squash=1.0):
        """Queues a ball."""
        x, y, depth = self.camera.project(center)
        ppm = self.camera.focal / depth
        r = max(0.6, radius * ppm)
        edge = self.ink(ppm) if ink else 0.0

        def paint():
            draw = self.draw
            ry = r * squash
            if edge >= 0.7:
                draw.ellipse((x - r - edge, y - ry - edge, x + r + edge, y + ry + edge), fill=INK)
            draw.ellipse((x - r, y - ry, x + r, y + ry), fill=color)
            if shine and r >= 4.0:
                draw.ellipse((x - r * 0.62, y - ry * 0.66, x + r * 0.08, y - ry * 0.02), fill=tone(color, 0.36))
        self.add(depth + bias, paint)

    def plate(self, points, color, ink=True, bias=0.0, lit=True, alpha=None):
        """Queues a flat polygon, shaded by its direction; with an alpha, it lets the picture show through."""
        cam = self.camera
        flat = [cam.project(p) for p in points]
        depth = sum(p[2] for p in flat) / len(flat)
        ppm = cam.focal / depth
        poly = [(p[0], p[1]) for p in flat]
        edge = self.ink(ppm) if ink else 0.0
        if lit and len(points) >= 3:
            n = unit(cross(sub(points[1], points[0]), sub(points[2], points[0])))
            center = lerp(points[0], points[2], 0.5)
            if dot(n, sub(cam.position, center)) < 0:
                n = mul(n, -1.0)
            color = tone(color, clamp(dot(n, cam.sun), -0.6, 1.0) * 0.5 - 0.14)

        def paint():
            if alpha is None:
                if edge >= 0.7:
                    self.draw.polygon(poly, fill=color, outline=INK, width=max(1, int(round(edge))))
                    self.stroke(self.draw, poly + [poly[0]], edge, INK, False)
                else:
                    self.draw.polygon(poly, fill=color)
            else:
                self.glaze(poly, color + (alpha,), edge)
        self.add(depth + bias, paint)

    def glaze(self, poly, rgba, edge=0.0):
        """Draws a translucent polygon at once."""
        x0 = max(0, int(min(p[0] for p in poly)) - 4)
        y0 = max(0, int(min(p[1] for p in poly)) - 4)
        x1 = min(FULL_W, int(max(p[0] for p in poly)) + 5)
        y1 = min(FULL_H, int(max(p[1] for p in poly)) + 5)
        if x1 <= x0 or y1 <= y0:
            return
        layer = Image.new("RGBA", (x1 - x0, y1 - y0), (0, 0, 0, 0))
        local = [(x - x0, y - y0) for x, y in poly]
        draw = ImageDraw.Draw(layer)
        draw.polygon(local, fill=rgba)
        if edge >= 0.7:
            draw.line(local + [local[0]], fill=INK + (255,), width=max(1, int(round(edge))), joint="curve")
        self.image.paste(layer, (x0, y0), layer)

    def disc(self, center, axis, radius, color, ink=True, bias=0.0, steps=20):
        """Queues a flat disc around an axis."""
        axis = unit(axis)
        side = unit(cross(axis, (0.3, 0.2, 0.93)))
        other = cross(axis, side)
        points = []
        for i in range(steps):
            a = 2.0 * math.pi * i / steps
            points.append(add(center, add(mul(side, math.cos(a) * radius), mul(other, math.sin(a) * radius))))
        self.plate(points, color, ink, bias, lit=False)

    def box(self, frame, low, high, color, ink=True, bias=0.0, top=None):
        """Queues the faces of a box between two local corners."""
        (f0, l0, u0), (f1, l1, u1) = low, high
        c = [frame.at(f, s, u) for u in (u0, u1) for s in (l0, l1) for f in (f0, f1)]
        faces = ((0, 1, 3, 2), (4, 5, 7, 6), (0, 1, 5, 4), (2, 3, 7, 6), (0, 2, 6, 4), (1, 3, 7, 5))
        center = frame.at((f0 + f1) / 2.0, (l0 + l1) / 2.0, (u0 + u1) / 2.0)
        for index, face in enumerate(faces):
            points = [c[i] for i in face]
            middle = lerp(points[0], points[2], 0.5)
            normal = sub(middle, center)
            if dot(normal, sub(self.camera.position, middle)) <= 0:
                continue
            self.plate(points, top if (index == 1 and top) else color, ink, bias)

    # -- shadows and marks on the ground ---------------------------------------------------------------------------------

    def fall(self, point):
        """Returns where the shadow of a point falls on the ground."""
        sun = self.camera.sun
        x, y, z = point
        for _ in range(40):
            above = z - self.height(x, y)
            if above < 0.05:
                break
            step = max(0.05, above * 0.8) / sun[2]
            x -= sun[0] * step
            y -= sun[1] * step
            z -= sun[2] * step
        return (x, y, self.height(x, y) + 0.02)

    def cast(self, points, strength=255):
        """Draws the shadow of a polygon of points above the ground."""
        flat = [self.camera.project(self.fall(p))[:2] for p in points]
        if len(flat) == 2:
            a = self.camera.project(self.fall(points[0]))
            self.shadow_draw.line(flat, fill=strength, width=max(2, int(0.35 * self.camera.focal / a[2])))
        else:
            self.shadow_draw.polygon(flat, fill=strength)

    def cast_blob(self, center, radius, strength=255, steps=10):
        """Draws the shadow of a round thing above the ground."""
        hit = self.fall(center)
        points = []
        for i in range(steps):
            a = 2.0 * math.pi * i / steps
            x = hit[0] + math.cos(a) * radius
            y = hit[1] + math.sin(a) * radius
            points.append(self.camera.project((x, y, self.height(x, y)))[:2])
        self.shadow_draw.polygon(points, fill=strength)

    def mark(self, points, width, color, alpha=255):
        """Records a line painted on the ground: a track, a path."""
        self.marks.append((points, width, color, alpha))

    # -- rendering -----------------------------------------------------------------------------------------------------

    def sky(self):
        """Paints the sky, deeper at the zenith, with the faint horizontal bands of a print."""
        horizon = self.camera.horizon()
        column = Image.new("RGB", (1, FULL_H))
        for y in range(FULL_H):
            t = clamp((horizon - y) / (FULL_H * 0.95))
            if t < 0.38:
                color = mix(SKY_LOW, SKY_MID, smooth(0.0, 0.38, t))
            else:
                color = mix(SKY_MID, SKY_TOP, smooth(0.38, 1.0, t))
            column.putpixel((0, y), color)
        self.image.paste(column.resize((FULL_W, FULL_H), Image.NEAREST))
        rng = random.Random(self.rng.random())
        bands = Image.frombytes("L", (4, FULL_H // 30), bytes(rng.getrandbits(8) for _ in range(4 * (FULL_H // 30))))
        bands = bands.resize((FULL_W, FULL_H), Image.BICUBIC).point(lambda v: int(v * 0.06))
        self.image.paste(Image.new("RGB", (FULL_W, FULL_H), (150, 205, 245)), (0, 0), bands)

    def terrain(self, near=2.0, far=14000.0, columns=760, spread=1.25, step=1.012):
        """Paints the ground as a shaded mesh, from the farthest row to the nearest."""
        cam = self.camera
        cx, cy, cz = cam.position
        yaw = math.atan2(cam.forward[1], cam.forward[0])
        half = math.atan(FULL_W / 2.0 / cam.focal) * spread / max(0.35, math.hypot(cam.forward[0], cam.forward[1]))
        half = min(half, math.pi)
        height = self.height
        project = cam.project
        grid = []
        d = near
        distances = []
        while d < far:
            distances.append(d)
            d *= step if d < 900.0 else 1.003
        rows = len(distances) - 1
        cosines = [math.cos(yaw + half - 2.0 * half * i / columns) for i in range(columns + 1)]
        sines = [math.sin(yaw + half - 2.0 * half * i / columns) for i in range(columns + 1)]
        fx, fy, fz = cam.forward
        for d in distances:
            row = []
            for i in range(columns + 1):
                x = cx + d * cosines[i]
                y = cy + d * sines[i]
                z = height(x, y)
                front = (x - cx) * fx + (y - cy) * fy + (z - cz) * fz
                if front > 0.3:
                    sx, sy, _ = project((x, y, z))
                    row.append((x, y, z, sx, sy, d))
                else:
                    row.append((x, y, z, None, None, d))
            grid.append(row)
        draw = self.draw
        sun = cam.sun
        color_of = self.ground_color
        for j in range(rows - 1, -1, -1):
            near_row = grid[j]
            far_row = grid[j + 1]
            for i in range(columns):
                a = near_row[i]
                b = near_row[i + 1]
                c = far_row[i + 1]
                e = far_row[i]
                if a[3] is None or b[3] is None or c[3] is None or e[3] is None:
                    continue
                if max(a[3], b[3], c[3], e[3]) < 0 or min(a[3], b[3], c[3], e[3]) > FULL_W:
                    continue
                if min(a[4], b[4], c[4], e[4]) > FULL_H or max(a[4], b[4], c[4], e[4]) < 0:
                    continue
                ux = c[0] - a[0]
                uy = c[1] - a[1]
                uz = c[2] - a[2]
                vx = e[0] - b[0]
                vy = e[1] - b[1]
                vz = e[2] - b[2]
                nx = uy * vz - uz * vy
                ny = uz * vx - ux * vz
                nz = ux * vy - uy * vx
                if nz < 0:
                    nx, ny, nz = -nx, -ny, -nz
                length = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
                light = (nx * sun[0] + ny * sun[1] + nz * sun[2]) / length
                color = color_of(light, nz / length, a[5], (a[0] + c[0]) * 0.5, (a[1] + c[1]) * 0.5,
                                 (a[2] + c[2]) * 0.5)
                draw.polygon((a[3], a[4], b[3], b[4], c[3], c[4], e[3], e[4]), fill=color)
        # A light blur melts the facets of the mesh into a painted surface.
        self.image = self.image.filter(ImageFilter.GaussianBlur(1.7))
        self.draw = ImageDraw.Draw(self.image)

    def ground_color(self, light, flat, distance, x, y, z):
        """Returns the color of a piece of ground: snow, rock, far forest or grass."""
        noise = self.noise
        # Snow: white in the light, blue in the shadow, the shadow sets in early as on a painted map.
        light /= self.camera.sun[2]
        if light > 0.7:
            color = mix(SNOW_SOFT, SNOW_LIGHT, smooth(0.7, 0.86, light))
        elif light > 0.46:
            color = mix(SNOW_SHADE, SNOW_SOFT, smooth(0.46, 0.7, light))
        else:
            color = mix(SNOW_DEEP, SNOW_SHADE, smooth(-0.1, 0.46, light))
        if distance < 900.0:
            groove = noise.at(y * 0.3 + 5.0, x * 0.012) * 0.6 + noise.at(y * 0.05, x * 0.05 + 3.0) * 0.4
            color = mix(color, SNOW_SOFT, smooth(0.45, 0.85, groove) * 0.8 * (1.0 - distance / 900.0))
        steep = 1.0 - flat
        low, high = self.rock_slope
        if steep > low and z > self.rock_from:
            grain = noise.fbm(x * 0.006 + 1.7, y * 0.006 + 4.2, 2)
            cover = smooth(low, high, steep + (grain - 0.5) * 0.14)
            if cover > 0.02:
                vein = noise.fbm(x * 0.021 + z * 0.013 + 9.0, y * 0.021 + z * 0.017, 2)
                if light > 0.62:
                    rock = mix(ROCK_MID, ROCK_LIGHT, smooth(0.62, 1.15, light) * (0.7 + 0.5 * vein))
                else:
                    rock = mix(ROCK_SHADE, ROCK_MID, smooth(0.05, 0.62, light) * (0.75 + 0.4 * vein))
                color = mix(color, rock, cover)
        if self.grass is not None:
            cover = self.grass(x, y, z)
            if cover > 0.01:
                green = mix((98, 124, 60), (150, 168, 84), noise.fbm(x * 0.01, y * 0.01, 3))
                color = mix(color, tone(green, (light - 0.9) * 0.4), cover)
        if self.forest is not None and distance > 900.0:
            density = self.forest(x, y, z)
            if density > 0.02:
                patch = noise.at(x * 0.02, y * 0.02)
                stipple = noise.at(x * 0.09 + 11.0, y * 0.09) * clamp(1.6 - distance / 2500.0)
                tint = mix((10, 36, 56), (58, 118, 84), clamp(smooth(0.3, 1.2, light) * 0.95 + patch * 0.3 + stipple * 0.5 - 0.35))
                if stipple > 0.7:
                    tint = mix(tint, SNOW_SOFT, (stipple - 0.7) * 1.6)
                cover = smooth(0.3, 0.46, density)
                color = mix(color, tint, cover * smooth(900.0, 1700.0, distance) * 0.95)
        if distance > 1500.0:
            color = mix(color, HAZE, (1.0 - math.exp(-(distance - 1500.0) / self.haze)) * 0.5)
        return color

    def finish_ground(self):
        """Paints the marks, then the shadows cast on the ground."""
        cam = self.camera
        for points, width, color, alpha in self.marks:
            flat = [cam.project(p) for p in points]
            depth = sum(p[2] for p in flat) / len(flat)
            w = max(1, int(round(width * cam.focal / depth)))
            line = [(p[0], p[1]) for p in flat]
            if alpha >= 255:
                self.draw.line(line, fill=color, width=w, joint="curve")
            else:
                layer = Image.new("L", (FULL_W, FULL_H), 0)
                ImageDraw.Draw(layer).line(line, fill=alpha, width=w, joint="curve")
                layer = layer.filter(ImageFilter.GaussianBlur(max(1.0, w * 0.25)))
                self.image.paste(Image.new("RGB", (FULL_W, FULL_H), color), (0, 0), layer)
        mask = self.shadow.filter(ImageFilter.GaussianBlur(3.2)).point(lambda v: int(v * 0.86))
        shaded = ImageChops.multiply(self.image, Image.new("RGB", (FULL_W, FULL_H), (118, 162, 228)))
        self.image.paste(shaded, (0, 0), mask)
        self.shadow = None

    def visible(self, point, steps=14):
        """Tells whether the ground hides a point from the camera."""
        cx, cy, cz = self.camera.position
        px, py, pz = point
        for i in range(1, steps):
            t = i / steps
            if cz + (pz - cz) * t < self.height(cx + (px - cx) * t, cy + (py - cy) * t) - 0.3:
                return False
        return True

    def result(self):
        """Returns the picture at its final size."""
        self.flush()
        return self.image.resize((WIDTH, HEIGHT), Image.BOX)


# ----------------------------------------------------------------------------------------------------------------------
# Trees, houses.

def fir(scene, x, y, tall, shadow=True):
    """Plants a fir: tiers of dark boughs, lit on the left, with snow resting on them."""
    cam = scene.camera
    base = scene.ground(x, y)
    bx, by, depth = cam.project(base)
    size = tall * cam.focal / depth
    if size < 2.0 or bx < -size or bx > FULL_W + size or by < -5 or by - size > FULL_H:
        return
    if shadow and size > 9.0:
        side = cam.right
        w = tall * 0.17
        scene.cast([add(base, mul(side, -w)), add(base, mul(side, w)), (x, y, base[2] + tall * 0.9)], 210)
    seed = scene.rng.random()

    def paint():
        draw = scene.draw
        w = size * 0.36
        top = by - size
        if size < 17.0:
            draw.polygon(((bx - w / 2, by), (bx, top), (bx + w / 2, by)), fill=mix(FIR_DARK, FIR_MID, seed * 0.45))
            draw.polygon(((bx - w / 2, by), (bx, top), (bx - w * 0.08, by)), fill=mix(FIR_MID, FIR_LIGHT, seed * 0.5))
            if size > 11.0:
                draw.line(((bx - w * 0.3, by - size * 0.38), (bx - w * 0.02, top + size * 0.12)),
                          fill=SNOW_SOFT, width=max(1, int(size * 0.07)))
            return
        rng = random.Random(seed)
        tiers = int(clamp(size / 26.0, 4, 15))
        trunk = size * 0.07
        draw.rectangle((bx - trunk * 0.4, by - trunk * 1.6, bx + trunk * 0.4, by), fill=(70, 46, 36))
        for k in range(tiers):
            t0 = k / tiers
            t1 = (k + 1.75) / tiers
            y_low = by - trunk - (size - trunk) * t0 * 0.93
            y_top = max(top, by - trunk - (size - trunk) * min(1.0, t1))
            half = w * 0.5 * (1.0 - t0 * 0.84) * (0.92 + rng.random() * 0.16)
            lean = (rng.random() - 0.5) * half * 0.12
            teeth = 5 if size > 60 else 3
            lower = []
            for i in range(teeth * 2 + 1):
                u = i / (teeth * 2.0)
                drop = (0.0 if i % 2 == 0 else -0.14) * (y_low - y_top) + abs(u - 0.5) * (y_low - y_top) * 0.16
                lower.append((bx - half + 2 * half * u, y_low + drop - (y_low - y_top) * 0.08))
            body = [(bx + lean, y_top)] + lower[::-1]
            draw.polygon(body, fill=FIR_DARK)
            middle = len(lower) // 2
            draw.polygon([(bx + lean, y_top)] + lower[middle - 1::-1] + [(bx - half * 0.1, y_low - (y_low - y_top) * 0.3)],
                         fill=FIR_MID)
            draw.polygon(((bx + lean, y_top), lower[0], (bx - half * 0.55, y_low - (y_low - y_top) * 0.3)),
                         fill=FIR_LIGHT)
            # Snow on the lit boughs.
            thick = (y_low - y_top) * 0.2
            sx = bx - half * (0.84 + rng.random() * 0.1)
            sy = y_low - (y_low - y_top) * 0.14
            draw.polygon(((bx + lean - half * 0.05, y_top + thick * 0.5), (sx, sy - thick * 0.2), (sx + half * 0.2, sy - thick * 1.1),
                          (bx + lean + half * 0.1, y_top + thick * 1.6)), fill=SNOW_LIGHT)
            draw.polygon(((bx + lean + half * 0.2, y_top + thick * 1.5), (bx + half * 0.6, y_low - thick * 1.6),
                          (bx + half * 0.38, y_low - thick * 2.2)), fill=mix(SNOW_SHADE, SNOW_SOFT, 0.35))
    scene.add(depth, paint)


def forest(scene, density, count, reach, tall=(9.0, 17.0), near=16.0, keep=None):
    """Plants firs where a density function allows, inside the view."""
    cam = scene.camera
    rng = random.Random(scene.rng.random())
    cx, cy, _ = cam.position
    yaw = math.atan2(cam.forward[1], cam.forward[0])
    half = math.atan(FULL_W / 2.0 / cam.focal) * 1.3 / max(0.35, math.hypot(cam.forward[0], cam.forward[1]))
    for _ in range(count):
        d = near + (reach - near) * rng.random() ** 0.62
        a = yaw + (rng.random() * 2.0 - 1.0) * half
        x = cx + d * math.cos(a)
        y = cy + d * math.sin(a)
        roll = rng.random()
        size = tall[0] + (tall[1] - tall[0]) * rng.random()
        z = scene.height(x, y)
        if roll > density(x, y, z):
            continue
        if keep is not None and not keep(x, y):
            continue
        if not scene.visible((x, y, z + size * 0.7)):
            continue
        fir(scene, x, y, size, shadow=d < 300.0)


def chalet(scene, x, y, turn, size=1.0, wall=WOOD, roof=SNOW_LIGHT, floors=1):
    """Builds a chalet: wooden walls on a pale base, a balcony, a wide overhanging roof loaded with snow."""
    base = scene.ground(x, y)
    a = math.radians(turn)
    frame = Frame(base, (math.cos(a), math.sin(a), 0.0), size=size)
    lx, ly, lz = 4.6, 3.4, 2.7 * floors + 0.4
    ridge = lz + 2.1
    over = 1.0
    cam = scene.camera
    pane = (52, 66, 96)
    scene.box(frame, (-lx, -ly, -0.5), (lx, ly, 1.1), (228, 222, 208), bias=0.2)
    scene.box(frame, (-lx, -ly, 1.1), (lx, ly, lz), wall, bias=0.1)

    def window(points):
        scene.plate(points, (244, 240, 228), bias=-0.2, lit=False)
        middle = lerp(points[0], points[2], 0.5)
        scene.plate([lerp(middle, point, 0.72) for point in points], pane, bias=-0.25, lit=False, ink=False)

    levels = [1.55 + 2.7 * level for level in range(floors)]
    for sign in (-1, 1):
        gable = [frame.at(sign * lx, -ly, lz), frame.at(sign * lx, ly, lz), frame.at(sign * lx, 0.0, ridge)]
        if dot(mul(frame.forward, sign), sub(cam.position, gable[2])) > 0:
            scene.plate(gable, tone(wall, -0.12), bias=0.05)
            f = sign * (lx + 0.05)
            for low in levels:
                for wy in (-1.7, 1.7):
                    window([frame.at(f, wy - 0.6, low), frame.at(f, wy + 0.6, low), frame.at(f, wy + 0.6, low + 1.15),
                            frame.at(f, wy - 0.6, low + 1.15)])
            window([frame.at(f, -0.45, lz + 0.2), frame.at(f, 0.45, lz + 0.2), frame.at(f, 0.45, lz + 1.0),
                    frame.at(f, -0.45, lz + 1.0)])
    for sign in (-1, 1):
        shown = dot(mul(frame.left, sign), sub(cam.position, frame.at(0, sign * ly, 1.5))) > 0
        if shown:
            s = sign * (ly + 0.05)
            for low in levels:
                for wx in (-2.9, -0.95, 0.95, 2.9):
                    window([frame.at(wx - 0.55, s, low), frame.at(wx + 0.55, s, low), frame.at(wx + 0.55, s, low + 1.15),
                            frame.at(wx - 0.55, s, low + 1.15)])
            # The balcony under the upper windows: a floor, posts and a rail of dark wood.
            deck = levels[-1] - 0.35
            out = sign * (ly + 0.95)
            scene.box(frame, (-lx, min(sign * ly, out), deck - 0.12), (lx, max(sign * ly, out), deck), WOOD_DARK,
                      bias=-0.3)
            scene.plate([frame.at(-lx, out, deck), frame.at(lx, out, deck), frame.at(lx, out, deck + 0.75),
                         frame.at(-lx, out, deck + 0.75)], tone(WOOD_DARK, 0.1), bias=-0.45, lit=False)
            scene.plate([frame.at(-lx, out, deck + 0.75), frame.at(lx, out, deck + 0.75), frame.at(lx, out, deck + 0.95),
                         frame.at(-lx, out, deck + 0.95)], SNOW_LIGHT, bias=-0.5, lit=False, ink=False)
        slope = [frame.at(-lx - over, sign * (ly + over + 0.5), lz - 0.55), frame.at(lx + over, sign * (ly + over + 0.5), lz - 0.55),
                 frame.at(lx + over, 0.0, ridge + 0.45), frame.at(-lx - over, 0.0, ridge + 0.45)]
        scene.plate(slope, roof, bias=-0.6 if shown else 0.0, ink=False)
        drop = mul(frame.up, -0.55 * size)
        edge = [slope[0], slope[1], add(slope[1], drop), add(slope[0], drop)]
        scene.plate(edge, mix(SNOW_SHADE, SNOW_SOFT, 0.45), bias=-0.65, ink=False, lit=False)
        under = [add(slope[0], drop), add(slope[1], drop), add(slope[1], mul(frame.up, -0.75 * size)),
                 add(slope[0], mul(frame.up, -0.75 * size))]
        scene.plate(under, WOOD_DARK, bias=-0.62, ink=False, lit=False)
    for sign in (-1, 1):
        if dot(mul(frame.forward, sign), sub(cam.position, frame.at(sign * lx, 0.0, lz))) > 0:
            f = sign * (lx + over)
            for side in (-1, 1):
                rim = [frame.at(f, side * (ly + over + 0.5), lz - 0.55), frame.at(f, 0.0, ridge + 0.45),
                       frame.at(f, 0.0, ridge - 0.1), frame.at(f, side * (ly + over + 0.5), lz - 1.1)]
                scene.plate(rim, mix(SNOW_SHADE, SNOW_SOFT, 0.6), bias=-0.7, ink=False, lit=False)
    chimney = frame.moved(1.6, 1.2, ridge - 0.5)
    scene.box(chimney, (-0.35, -0.35, 0.0), (0.35, 0.35, 1.3), (150, 140, 132), bias=-0.8)
    scene.box(chimney, (-0.42, -0.42, 1.3), (0.42, 0.42, 1.55), SNOW_LIGHT, bias=-0.85, ink=False)
    scene.cast([frame.at(-lx, -ly, 0), frame.at(lx, -ly, 0), frame.at(lx, ly, 0), frame.at(-lx, ly, 0)])
    scene.cast([frame.at(-lx - over, 0, ridge), frame.at(lx + over, 0, ridge), frame.at(lx + over, ly + over, 0),
                frame.at(-lx - over, -ly - over, 0)])


# ----------------------------------------------------------------------------------------------------------------------
# People.

def outfit(rng, era="modern", size=1.0):
    """Returns the clothes of a skier."""
    jacket = rng.choice(JACKETS)
    pants = rng.choice(PANTS)
    if era == "old":
        jacket = rng.choice(((196, 60, 44), (224, 164, 52), (38, 76, 120), (60, 110, 80), (230, 226, 210), (150, 60, 90)))
        pants = rng.choice(((36, 40, 56), (60, 56, 60), (30, 50, 90)))
    hat = rng.choice([c for c in JACKETS if c != jacket])
    return {"jacket": jacket, "pants": pants, "hat": hat, "helmet": era == "modern", "size": size,
            "skis": rng.choice((RED, GOLD, (240, 240, 244), (40, 150, 200), (30, 34, 50), (110, 190, 70))),
            "lens": rng.choice(((240, 150, 40), (40, 44, 62), (70, 160, 220)))}


def rider_head(scene, frame, look, bias=0.0):
    """Draws a head with its helmet and goggles, or its woollen hat; the frame is at the middle of the head."""
    if look["helmet"]:
        scene.ball(frame.at(-0.012, 0.0, 0.012), 0.122, look["hat"], bias=bias)
        scene.ball(frame.at(0.064, 0.0, -0.05), 0.07, SKIN, shine=False, bias=bias - 0.02)
        scene.tube([frame.at(0.1, -0.052, 0.012), frame.at(0.1, 0.052, 0.012)], 0.037, look["lens"], shine=False,
                   bias=bias - 0.05)
    else:
        scene.ball(frame.at(0.0, 0.0, -0.01), 0.1, SKIN, shine=False, bias=bias + 0.01)
        scene.ball(frame.at(-0.03, 0.0, 0.055), 0.108, look["hat"], bias=bias)
        scene.tube([frame.at(0.05, -0.085, 0.03), frame.at(0.085, 0.0, 0.04), frame.at(0.05, 0.085, 0.03)], 0.03,
                   tone(look["hat"], -0.2), shine=False, bias=bias - 0.02)
        scene.ball(frame.at(-0.04, 0.0, 0.18), 0.046, (244, 244, 248), bias=bias)
        scene.tube([frame.at(0.098, -0.04, -0.012), frame.at(0.098, 0.04, -0.012)], 0.018, (30, 30, 40), ink=False,
                   shine=False, bias=bias - 0.05)


def plank(scene, frame, forward, left, up, color, back=0.75, front=0.95, tilt=0.0):
    """Draws a ski under a boot; the tip turns up."""
    half = 0.05
    points = []
    for f, rise in ((-back, 0.0), (front - 0.15, 0.0), (front, 0.07)):
        points.append((forward + f, up - 0.03 + rise + f * tilt))
    one = [frame.at(f, left - half, u) for f, u in points]
    two = [frame.at(f, left + half, u) for f, u in points]
    scene.plate(one + two[::-1], color, lit=False, bias=0.02)
    scene.tube([frame.at(points[0][0], left, points[0][1] - 0.012), frame.at(points[1][0], left, points[1][1] - 0.012),
                frame.at(points[2][0], left, points[2][1] - 0.012)], 0.016, INK, ink=False, shine=False, least=1.6,
               bias=0.03)


def seated(scene, frame, look, rest=None, arms="lap", poles=False, skis=True):
    """Seats a skier; the frame is on the seat under the hips, forward where the skier looks."""
    frame = Frame(frame.origin, frame.forward, frame.up, frame.size * look["size"])
    jacket = look["jacket"]
    pants = look["pants"]
    for side in (-1, 1):
        hip = frame.at(-0.06, side * 0.1, 0.1)
        knee = frame.at(0.4, side * 0.115, 0.14)
        if rest is None:
            foot = (0.5, -0.3)
        else:
            foot = (rest[0] - 0.02, rest[1] + 0.14)
        ankle = frame.at(foot[0], side * 0.115, foot[1])
        scene.tube([hip, knee, ankle], 0.078, pants)
        scene.tube([frame.at(foot[0] - 0.03, side * 0.115, foot[1] - 0.04),
                    frame.at(foot[0] + 0.19, side * 0.115, foot[1] - 0.07)], 0.07, (52, 56, 70))
        if skis:
            plank(scene, frame, foot[0] + 0.05, side * 0.115, foot[1] - 0.13, look["skis"], tilt=0.0 if rest else -0.1)
        if arms == "bar":
            elbow = frame.at(0.1, side * 0.27, 0.36)
            hand = frame.at(0.4, side * 0.2, 0.45)
        else:
            elbow = frame.at(0.0, side * 0.27, 0.3)
            hand = frame.at(0.24, side * 0.17, 0.24)
        scene.tube([frame.at(-0.13, side * 0.2, 0.56), elbow, hand], 0.057, jacket)
        scene.ball(hand, 0.06, (40, 44, 60))
        if poles and side == 1:
            scene.tube([hand, frame.at(0.95, side * 0.08, -0.3)], 0.012, (60, 64, 80), ink=False, shine=False,
                       least=1.5)
    scene.tube([frame.at(-0.09, 0.0, 0.12), frame.at(-0.13, 0.0, 0.5)], 0.165, jacket)
    scene.tube([frame.at(-0.13, -0.19, 0.57), frame.at(-0.13, 0.19, 0.57)], 0.088, jacket)
    rider_head(scene, frame.moved(-0.1, 0.0, 0.83), look)


def standing(scene, frame, look, hands=None, crouch=0.0, poles="side", ski_tilt=0.0, turn=0.0, skis=True):
    """Stands a skier on the ground; the frame is between the feet, forward where the skis point."""
    frame = Frame(frame.origin, frame.forward, frame.up, frame.size * look["size"])
    jacket = look["jacket"]
    pants = look["pants"]
    c = crouch
    hip_f, hip_u = -0.04 - 0.1 * c, 0.9 - 0.22 * c
    chest_f, chest_u = 0.02 + 0.12 * c, 1.38 - 0.3 * c
    for side in (-1, 1):
        ankle = frame.at(0.0, side * 0.13, 0.12)
        knee = frame.at(0.12 + 0.1 * c, side * 0.135, 0.5 - 0.05 * c)
        hip = frame.at(hip_f, side * 0.1, hip_u)
        scene.tube([hip, knee, ankle], 0.08, pants)
        scene.tube([frame.at(-0.06, side * 0.13, 0.07), frame.at(0.17, side * 0.13, 0.06)], 0.072, (52, 56, 70))
        if skis:
            plank(scene, frame, 0.0, side * 0.13, 0.0, look["skis"], tilt=ski_tilt)
        shoulder = frame.at(chest_f, side * 0.2, chest_u + 0.04)
        if hands is not None and hands[0 if side < 0 else 1] is not None:
            hand = frame.at(*hands[0 if side < 0 else 1])
            elbow = lerp(shoulder, hand, 0.5)
            elbow = add(elbow, mul(frame.up, -0.1 * frame.size))
            elbow = add(elbow, mul(frame.left, side * 0.07 * frame.size))
            carries = False
        else:
            elbow = frame.at(chest_f + 0.06, side * 0.28, chest_u - 0.22)
            hand = frame.at(chest_f + 0.28, side * 0.25, chest_u - 0.36)
            carries = True
        scene.tube([shoulder, elbow, hand], 0.057, jacket)
        scene.ball(hand, 0.06, (40, 44, 60))
        if poles == "side" and carries:
            scene.tube([hand, frame.at(-0.35, side * 0.3, 0.05)], 0.012, (60, 64, 80), ink=False, shine=False,
                       least=1.5)
        elif poles == "trail" and carries:
            scene.tube([hand, frame.at(-0.75, side * 0.36, 0.45)], 0.012, (60, 64, 80), ink=False, shine=False,
                       least=1.5)
    scene.tube([frame.at(hip_f, 0.0, hip_u + 0.04), frame.at(chest_f, 0.0, chest_u - 0.08)], 0.16, jacket)
    scene.tube([frame.at(chest_f, -0.19, chest_u + 0.05), frame.at(chest_f, 0.19, chest_u + 0.05)], 0.088, jacket)
    rider_head(scene, frame.moved(chest_f + 0.03, 0.0, chest_u + 0.3).turned(turn), look)
    if skis:
        scene.cast_blob(add(frame.origin, mul(frame.up, 0.9 * frame.size)), 0.35 * frame.size, 200)


def downhill(scene, x, y, heading, look, lean=0.0):
    """Puts a skier carving down the run at a place."""
    base = scene.ground(x, y)
    a = math.radians(heading)
    step = 0.5
    ahead = scene.ground(x + math.cos(a) * step, y + math.sin(a) * step)
    forward = unit(sub(ahead, base))
    side = unit(cross((0.0, 0.0, 1.0), forward))
    up = unit(add((0.0, 0.0, 1.0), mul(side, lean)))
    standing(scene, Frame(base, forward, up), look, crouch=0.85, poles="trail")


# ----------------------------------------------------------------------------------------------------------------------
# Ropes and towers.

class Strand:
    """A rope resting on supports, sagging between them."""

    def __init__(self, supports, sag=0.022, heading=1.0):
        self.supports = supports
        self.sag = sag
        self.heading = heading

    def at(self, x):
        """Returns the point of the rope above a place along the line."""
        supports = self.supports
        index = 0
        while index < len(supports) - 2 and x > supports[index + 1][0]:
            index += 1
        a = supports[index]
        b = supports[index + 1]
        u = (x - a[0]) / (b[0] - a[0])
        span = math.hypot(b[0] - a[0], b[2] - a[2])
        return (x, a[1] + (b[1] - a[1]) * u, a[2] + (b[2] - a[2]) * u - 4.0 * self.sag * span * u * (1.0 - u))

    def frame(self, x):
        """Returns the frame of a carrier hanging at a place: forward along the travel, up to the sky."""
        return Frame(self.at(x), (self.heading, 0.0, 0.0))

    def slope(self, x):
        """Returns the direction of the rope at a place."""
        return unit(sub(self.at(x + 0.5), self.at(x - 0.5)))

    def draw(self, scene, start, end, radius=0.022, color=INK, least=2.0):
        """Draws the rope between two places, in short pieces so that the carriers sort with it."""
        x = start
        while x < end:
            distance = dot(sub(self.at(x), scene.camera.position), scene.camera.forward)
            step = clamp(abs(distance) * 0.12, 1.0, 40.0)
            nxt = min(end, x + step)
            if distance < 0.5 or dot(sub(self.at(nxt), scene.camera.position), scene.camera.forward) < 0.5:
                x = nxt
                continue
            scene.tube([self.at(x), self.at((x + nxt) / 2.0), self.at(nxt)], radius, color, ink=False, shine=False,
                       least=least, cap=False)
            x = nxt


def line(scene, places, heights, gauge, y=0.0, sag=0.022):
    """Returns the two strands of a lift along X: the first climbs, the second comes back."""
    up = []
    down = []
    for x, tall in zip(places, heights):
        z = scene.height(x, y) + tall
        up.append((x, y - gauge / 2.0, z))
        down.append((x, y + gauge / 2.0, z))
    return Strand(up, sag, 1.0), Strand(down, sag, -1.0)


def shaft(scene, base, top, low, high, color, bias=0.0):
    """Draws a tapered round column, lit on the left."""
    cam = scene.camera
    bx, by, bd = cam.project(base)
    tx, ty, td = cam.project(top)
    rb = low * cam.focal / bd
    rt = high * cam.focal / td
    dx, dy = tx - bx, ty - by
    length = math.hypot(dx, dy) or 1.0
    nx, ny = -dy / length, dx / length
    if nx > 0:
        nx, ny = -nx, -ny
    edge = scene.ink(cam.focal / ((bd + td) / 2.0))

    def strip(a, b, tint):
        scene.draw.polygon(((bx + nx * rb * a, by + ny * rb * a), (bx + nx * rb * b, by + ny * rb * b),
                            (tx + nx * rt * b, ty + ny * rt * b), (tx + nx * rt * a, ty + ny * rt * a)), fill=tint)

    def paint():
        if edge >= 0.7:
            body = ((bx + nx * rb, by + ny * rb), (bx - nx * rb, by - ny * rb), (tx - nx * rt, ty - ny * rt),
                    (tx + nx * rt, ty + ny * rt))
            scene.draw.polygon(body, fill=INK)
            scene.stroke(scene.draw, list(body) + [body[0]], edge * 2.0, INK, False)
        strip(1.0, -1.0, color)
        strip(0.75, 0.2, tone(color, 0.42))
        strip(-0.35, -1.0, tone(color, -0.3))
    scene.add((bd + td) / 2.0 + bias, paint)
    scene.cast([base, top], 230)


def sheaves(scene, strand, x, count, radius=0.2, color=STEEL_DARK, above=True):
    """Draws the train of wheels that carries the rope at a tower."""
    slope = strand.slope(x)
    point = strand.at(x)
    drop = -(radius + 0.03) if above else (radius + 0.03)
    span = count * radius * 2.3
    a = add(point, add(mul(slope, -span / 2.0), (0.0, 0.0, drop)))
    b = add(point, add(mul(slope, span / 2.0), (0.0, 0.0, drop)))
    scene.tube([a, b], radius * 0.45, color, bias=0.05)
    for i in range(count):
        center = lerp(a, b, (i + 0.5) / count)
        scene.disc(center, (0.0, 1.0, 0.0), radius, (36, 40, 56), bias=-0.02, steps=14)
        scene.disc(center, (0.0, 1.0, 0.0), radius * 0.5, (190, 196, 206), ink=False, bias=-0.04, steps=10)


def tower(scene, strands, x, y=0.0, color=STEEL, wide=0.42, wheels=4, gantry=False, lean=0.0, arm=None, radius=0.2):
    """Raises a round tower with its cross arm and its wheels under the two strands."""
    up, down = strands
    a = up.at(x)
    b = down.at(x)
    top_z = min(a[2], b[2]) - radius * 2.0 - 0.25
    base = scene.ground(x - lean, y)
    top = (x, y, top_z)
    shaft(scene, base, (x, y, top_z + 0.1), wide, wide * 0.62, color)
    frame = Frame(top, (1.0, 0.0, 0.0))
    reach = abs(a[1] - y) + 0.25
    scene.box(frame, (-0.17, -reach, -0.2), (0.17, reach, 0.14), arm or color, bias=-0.05)
    sheaves(scene, up, x, wheels, radius)
    sheaves(scene, down, x, wheels, radius)
    if gantry:
        for side in (-1, 1):
            scene.tube([frame.at(0.0, side * (reach - 0.1), 0.1), frame.at(0.0, side * (reach - 0.1), 1.5),
                        frame.at(0.0, side * (reach - 1.3), 1.5)], 0.06, color, bias=0.02)
        scene.tube([frame.at(0.0, -reach + 1.3, 1.5), frame.at(0.0, reach - 1.3, 1.5)], 0.06, color)
        scene.tube([frame.at(0.0, 0.0, 0.1), frame.at(0.0, 0.0, 1.5)], 0.05, color)
    return top


def lattice(scene, strands, x, y=0.0, color=(70, 84, 92), wheels=2, foot=1.25, head_width=0.36, radius=0.2):
    """Raises an old lattice tower: four legs laced with braces."""
    up, down = strands
    a = up.at(x)
    b = down.at(x)
    top_z = min(a[2], b[2]) - radius * 2.0 - 0.3
    base_z = scene.height(x, y)
    tall = top_z - base_z
    levels = max(3, int(tall / 2.2))
    corners = ((-1, -1), (1, -1), (1, 1), (-1, 1))

    def corner(index, level):
        t = level / levels
        half = foot + (head_width - foot) * t
        cx, cy = corners[index % 4]
        return (x + cx * half, y + cy * half, base_z + tall * t)

    for i in range(4):
        scene.tube([corner(i, 0), corner(i, levels)], 0.06, color, bias=0.02)
        for level in range(levels):
            scene.tube([corner(i, level), corner(i + 1, level + 1)], 0.032, color, shine=False)
            scene.tube([corner(i + 1, level), corner(i, level + 1)], 0.032, color, shine=False)
            scene.tube([corner(i, level + 1), corner(i + 1, level + 1)], 0.032, color, shine=False)
    frame = Frame((x, y, top_z), (1.0, 0.0, 0.0))
    reach = abs(a[1] - y) + 0.25
    for f in (-0.3, 0.3):
        scene.tube([frame.at(f, -reach, 0.0), frame.at(f, reach, 0.0)], 0.05, color)
        scene.tube([frame.at(f, -reach, 0.0), frame.at(f, 0.0, 0.8), frame.at(f, reach, 0.0)], 0.035, color)
    scene.tube([frame.at(-0.3, 0.0, 0.8), frame.at(0.3, 0.0, 0.8)], 0.035, color)
    sheaves(scene, up, x, wheels, radius)
    sheaves(scene, down, x, wheels, radius)
    scene.cast([(x, y, base_z), (x, y, top_z)], 170)
    scene.cast([(x - foot, y, base_z), (x + foot, y, base_z), (x, y, top_z)], 90)


# ----------------------------------------------------------------------------------------------------------------------
# Chairs.

CHAIRS = {
    # seats, width, modern, bar, bubble, frame color, seat color, back color
    "wood": {"seats": 2, "width": 1.08, "modern": False, "bar": False, "bubble": False, "frame": (62, 70, 82)},
    "three": {"seats": 3, "width": 1.6, "modern": False, "bar": False, "bubble": False, "frame": (176, 184, 194)},
    "four": {"seats": 4, "width": 2.1, "modern": False, "bar": True, "bubble": False, "frame": (188, 196, 206)},
    "express4": {"seats": 4, "width": 2.14, "modern": True, "bar": True, "bubble": False, "frame": (206, 212, 220)},
    "express6": {"seats": 6, "width": 3.16, "modern": True, "bar": True, "bubble": True, "frame": (206, 212, 220)},
}
SEAT_DROP = 2.75
BUBBLE = ((-0.44, 0.02), (-0.56, 0.62), (-0.46, 1.12), (-0.12, 1.44), (0.32, 1.42), (0.68, 1.1), (0.88, 0.58),
          (0.9, 0.12), (0.84, -0.08))


def chair(scene, hang, kind, riders, era="modern", bar_down=True, tint=(250, 170, 40)):
    """Hangs a chair on the rope, with its riders (a look or None for each seat, from left to right)."""
    spec = CHAIRS[kind]
    w = spec["width"] / 2.0
    color = spec["frame"]
    seat = hang.moved(0.0, 0.0, -SEAT_DROP)
    modern = spec["modern"]
    tube = 0.03 if not modern else 0.036
    # Grip and stem.
    if modern:
        scene.box(hang, (-0.34, -0.1, -0.16), (0.34, 0.1, 0.1), (84, 94, 112), bias=-0.03)
        for f in (-0.2, 0.2):
            scene.disc(hang.at(f, -0.11, 0.16), hang.left, 0.085, (30, 34, 50), bias=-0.08, steps=12)
        scene.box(hang, (-0.12, -0.12, -0.3), (0.12, 0.12, -0.14), NAVY, bias=-0.02)
        scene.tube([hang.at(0.0, 0.0, -0.25), hang.at(0.0, 0.0, -0.8), hang.at(-0.44, 0.0, -1.4),
                    hang.at(-0.44, 0.0, -SEAT_DROP + 0.98)], 0.055, color)
        scene.tube([seat.at(-0.44, -w * 0.62, 0.98), seat.at(-0.44, w * 0.62, 0.98)], 0.05, color)
        for side in (-1, 1):
            scene.tube([seat.at(-0.44, side * w * 0.62, 0.98), seat.at(-0.4, side * w * 0.62, 0.3)], 0.04, color)
            scene.tube([seat.at(-0.3, side * w, 0.02), seat.at(0.26, side * w, 0.02), seat.at(0.26, side * w, 0.2),
                        seat.at(-0.3, side * w, 0.24)], 0.028, color)
    else:
        scene.box(hang, (-0.14, -0.06, -0.12), (0.14, 0.06, 0.08), (60, 66, 82), bias=-0.03)
        scene.tube([hang.at(0.0, 0.0, -0.1), hang.at(-0.02, 0.0, -0.6), hang.at(-0.2, 0.0, -1.3)], 0.04, color)
        top = SEAT_DROP - 1.3
        scene.tube([seat.at(-0.3, -w, 0.0), seat.at(-0.26, -w, top - 0.22), seat.at(-0.2, -w + 0.2, top),
                    seat.at(-0.2, 0.0, top)], tube, color)
        scene.tube([seat.at(-0.3, w, 0.0), seat.at(-0.26, w, top - 0.22), seat.at(-0.2, w - 0.2, top),
                    seat.at(-0.2, 0.0, top)], tube, color)
        for side in (-1, 1):
            scene.tube([seat.at(-0.3, side * w, 0.0), seat.at(0.27, side * w, 0.0), seat.at(0.27, side * w, 0.2),
                        seat.at(-0.28, side * w, 0.24)], tube, color)
    # Seat and back.
    if kind == "wood":
        for i in range(4):
            f = -0.26 + i * 0.14
            scene.box(seat, (f, -w, -0.045), (f + 0.11, w, 0.0), WOOD, bias=0.02)
        for i in range(3):
            u = 0.14 + i * 0.16
            scene.box(seat, (-0.33, -w, u), (-0.29, w, u + 0.12), WOOD, bias=0.03)
    elif modern:
        count = spec["seats"]
        for i in range(count):
            y0 = -w + 2.0 * w * i / count + 0.02
            y1 = -w + 2.0 * w * (i + 1) / count - 0.02
            scene.box(seat, (-0.26, y0, -0.1), (0.28, y1, 0.0), (36, 60, 110), bias=0.02)
            scene.box(seat, (-0.38, y0, 0.08), (-0.29, y1, 0.66), (36, 60, 110), bias=0.03)
            scene.box(seat, (-0.385, y0 + 0.08, 0.5), (-0.285, y1 - 0.08, 0.6), GOLD, bias=0.028, ink=False)
    else:
        pad = (52, 50, 58) if kind == "three" else (40, 44, 58)
        scene.box(seat, (-0.26, -w, -0.08), (0.28, w, 0.0), pad, bias=0.02)
        scene.box(seat, (-0.35, -w, 0.14), (-0.29, w, 0.52), pad if kind == "four" else (176, 60, 40), bias=0.03)
    # Safety bar and footrests.
    rest = None
    if spec["bar"]:
        pairs = spec["seats"] // 2
        centers = [-w + 2.0 * w * (2 * i + 1) / (2 * pairs) for i in range(pairs)]
        pivot = 1.0 if modern else SEAT_DROP - 1.55
        if bar_down:
            rest = (0.68, -0.44)
            for side in (-1, 1):
                scene.tube([seat.at(-0.3, side * w, pivot), seat.at(0.2, side * w, 0.76), seat.at(0.46, side * w, 0.44)],
                           tube, color)
            scene.tube([seat.at(0.46, -w, 0.44), seat.at(0.46, w, 0.44)], tube, color, bias=-0.02)
            for c in centers:
                scene.tube([seat.at(0.46, c, 0.44), seat.at(0.6, c, -0.05), seat.at(0.68, c, -0.44)], tube * 0.9,
                           color, bias=-0.02)
                scene.tube([seat.at(0.68, c - 0.38, -0.44), seat.at(0.68, c + 0.38, -0.44)], tube * 0.9,
                           (40, 44, 58), bias=-0.02)
        else:
            for side in (-1, 1):
                scene.tube([seat.at(-0.3, side * w, pivot), seat.at(0.0, side * w, pivot + 0.42),
                            seat.at(0.2, side * w, pivot + 0.62)], tube, color)
            scene.tube([seat.at(0.2, -w, pivot + 0.62), seat.at(0.2, w, pivot + 0.62)], tube, color)
            for c in centers:
                scene.tube([seat.at(0.2, c, pivot + 0.62), seat.at(0.7, c, pivot + 0.86), seat.at(1.08, c, pivot + 1.0)],
                           tube * 0.9, color)
                scene.tube([seat.at(1.08, c - 0.38, pivot + 1.0), seat.at(1.08, c + 0.38, pivot + 1.0)], tube * 0.9,
                           (40, 44, 58))
    # Riders.
    count = spec["seats"]
    for i, look in enumerate(riders):
        if look is None:
            continue
        y = w - 2.0 * w * (i + 0.5) / count
        seated(scene, seat.moved(0.02, y, 0.0), look, rest=rest, arms="bar" if (rest and i % 2 == 0) else "lap",
               poles=(i % 3 == 1))
    # Bubble.
    if spec["bubble"]:
        wide = w + 0.12
        profile = BUBBLE if bar_down else [(-0.44, 0.02), (-0.6, 0.6), (-0.62, 1.1), (-0.45, 1.6), (-0.1, 1.95),
                                           (0.35, 2.1), (0.7, 2.05)]
        for side in (-1, 1):
            scene.tube([seat.at(f, side * wide, u) for f, u in profile], 0.024, NAVY, shine=False,
                       bias=-0.03 * side)
            face = [seat.at(f, side * wide, u) for f, u in profile]
            scene.plate(face, tint, ink=False, alpha=44, lit=False, bias=0.0)
        for (f0, u0), (f1, u1) in zip(profile, profile[1:]):
            strip = [seat.at(f0, -wide, u0), seat.at(f0, wide, u0), seat.at(f1, wide, u1), seat.at(f1, -wide, u1)]
            scene.plate(strip, tint, ink=False, alpha=40 if f0 > 0.2 else 96, lit=False, bias=-0.05 if f0 > 0 else 0.05)
        f0, u0 = profile[-1]
        scene.tube([seat.at(f0, -wide, u0), seat.at(f0, wide, u0)], 0.03, NAVY, shine=False, bias=-0.3)
        f0, u0 = profile[4]
        f1, u1 = profile[5]
        scene.plate([seat.at(f0, -wide * 0.8, u0), seat.at(f0, -wide * 0.2, u0), seat.at(f1, -wide * 0.3, u1),
                     seat.at(f1, -wide * 0.86, u1)], WHITE, ink=False, alpha=70, lit=False, bias=-0.4)
    scene.cast([seat.at(-0.3, -w, 0.0), seat.at(0.5, -w, 0.0), seat.at(0.5, w, 0.0), seat.at(-0.3, w, 0.0)], 215)
    scene.cast([seat.at(-0.3, -w, -0.3), seat.at(-0.3, w, -0.3), seat.at(-0.3, w, 0.9), seat.at(-0.3, -w, 0.9)], 215)
    scene.cast([seat.at(-0.3, 0.0, 0.9), hang.at(0.0, 0.0, 0.0)], 200)


# ----------------------------------------------------------------------------------------------------------------------
# Cabins.


def terraced(h, step, wobble, weight):
    """Returns a height cut into cliffs and ledges: steep steps that show the rock, flats that hold the snow."""
    t = h / step + wobble
    whole = math.floor(t)
    return h + ((whole + smooth(0.2, 0.52, t - whole)) - t) * step * weight


def mountain(seed, slope=0.3, rise=340.0, rough=26.0, peaks=1300.0, away=1500.0, corridor=22.0, floor=0.25):
    """Returns the height function of a mountain side climbing along X, with far ranges around it."""
    noise = Noise(seed)

    def height(x, y):
        base = rise * math.tanh(x * slope / rise)
        r = math.hypot(x, y)
        far = smooth(away, away * 3.0, r)
        calm = 0.3 + 0.7 * smooth(corridor, corridor * 6.0, abs(y))
        rolls = (noise.fbm(x / 240.0, y / 240.0, 3) - 0.5) * rough * 2.0 * calm
        h = base + rolls
        if r < 700.0:
            h += (noise.fbm(x / 28.0 + 7.0, y / 28.0, 2) - 0.5) * rough * 0.1 * calm * (1.0 - smooth(250.0, 700.0, r))
        if far > 0.0:
            crest = peaks * (floor + noise.ridged(x / 2600.0 + 5.3, y / 2600.0 + 2.1))
            crest = terraced(crest, 150.0, noise.fbm(x / 900.0, y / 900.0, 3) * 5.0, 0.22)
            h += far * crest
        return h
    return height


def riders(rng, count, fill=1.0, era="modern"):
    """Returns the looks of the riders of a carrier, some seats left empty."""
    return [outfit(rng, era) if rng.random() < fill else None for _ in range(count)]


# ----------------------------------------------------------------------------------------------------------------------
# The pictures.

def seen(scene, point, margin=900.0):
    """Tells whether a point is in front of the camera and inside the picture, with a margin."""
    d = sub(point, scene.camera.position)
    if dot(d, scene.camera.forward) < 1.0:
        return False
    x, y, _ = scene.camera.project(point)
    return -margin < x < FULL_W + margin and -margin < y < FULL_H + margin * 2.0


def woods(scene, top, band=70.0, scale=260.0, low=0.2, high=0.42):
    """Returns the density of a forest that thins out at an altitude, in patches."""
    noise = scene.noise

    def density(x, y, z):
        edge = (noise.at(x / 150.0, y / 45.0) - 0.5) * band * 2.2 + (noise.at(x / 30.0, y / 30.0) - 0.5) * band * 0.5
        return smooth(top, top - band, z + edge) * (0.25 + 0.75 * smooth(low, high, noise.fbm(x / scale + 3.0,
                                                                                               y / scale + 8.0, 3)))
    return density



# ----------------------------------------------------------------------------------------------------------------------
# Second part: the tools of the visitor pictures.

UP = (0.0, 0.0, 1.0)
# The number of columns of the ground mesh.
COLUMNS = 520
# Skins, hair, and the dark parts of the gear.
SKINS = ((244, 198, 164), (232, 178, 140), (206, 150, 112), (164, 110, 78), (250, 212, 184))
HAIRS = ((92, 58, 36), (232, 186, 92), (40, 34, 36), (176, 84, 40))
BOOT = (48, 54, 74)
GLOVE = (38, 44, 64)
POLE = (64, 72, 92)
MOUTH = (150, 52, 56)
# How far the corners of each mouth rise.
CURVE = {"smile": 0.024, "grin": 0.03, "flat": 0.003, "sad": -0.016}
# Colors of the clothes.
TEAL = (22, 150, 158)
ORANGE = (240, 120, 36)
PINK = (226, 60, 132)
LIME = (140, 198, 50)
SKY = (56, 150, 226)
VIOLET = (126, 76, 176)
CREAM = (244, 242, 236)
COAL = (44, 50, 70)

# The lengths of the limbs of an adult, in meters.
THIGH = 0.45
SHIN = 0.43
ARM = 0.3
FOREARM = 0.28
TORSO = 0.52


# ----------------------------------------------------------------------------------------------------------------------
# Small mathematics.

def rotate(vector, axis, degrees):
    """Returns a vector turned around an axis of length one."""
    a = math.radians(degrees)
    c = math.cos(a)
    s = math.sin(a)
    return add(add(mul(vector, c), mul(cross(axis, vector), s)), mul(axis, dot(axis, vector) * (1.0 - c)))


def along(origin, *steps):
    """Returns a point moved from an origin by (direction, distance) steps."""
    point = origin
    for direction, distance in steps:
        point = add(point, mul(direction, distance))
    return point


def joint(start, end, first, second, bend):
    """Returns the knee or the elbow between two ends of a limb, pushed toward a direction."""
    reach = sub(end, start)
    distance = math.sqrt(dot(reach, reach))
    if distance < 1e-6:
        return start
    line = mul(reach, 1.0 / distance)
    distance = min(distance, (first + second) * 0.999)
    foot = (first * first - second * second + distance * distance) / (2.0 * distance)
    rise = math.sqrt(max(0.0, first * first - foot * foot))
    side = unit(sub(bend, mul(line, dot(bend, line))))
    return along(start, (line, foot), (side, rise))


def hull(points):
    """Returns the convex outline of points of the picture."""
    points = sorted(set(points))
    if len(points) < 3:
        return points

    def half(sequence):
        chain = []
        for p in sequence:
            while len(chain) >= 2 and ((chain[-1][0] - chain[-2][0]) * (p[1] - chain[-2][1])
                                       - (chain[-1][1] - chain[-2][1]) * (p[0] - chain[-2][0])) <= 0:
                chain.pop()
            chain.append(p)
        return chain[:-1]
    return half(points) + half(reversed(points))


RING = tuple((math.cos(2.0 * math.pi * i / 20), math.sin(2.0 * math.pi * i / 20)) for i in range(20))


def lay(draw, circles, color, wrap, grow=0.0):
    """Fills circles of the picture and what joins them: their convex outline, or a chain from one to the next."""
    if wrap:
        points = []
        for x, y, r in circles:
            r += grow
            points.extend((round(x + c * r, 1), round(y + s * r, 1)) for c, s in RING)
        outline = hull(points)
        if len(outline) >= 3:
            draw.polygon(outline, fill=color)
        return
    for x, y, r in circles:
        r += grow
        draw.ellipse((x - r, y - r, x + r, y + r), fill=color)
    for (x0, y0, r0), (x1, y1, r1) in zip(circles, circles[1:]):
        dx = x1 - x0
        dy = y1 - y0
        length = math.hypot(dx, dy)
        if length < 0.5:
            continue
        nx = -dy / length
        ny = dx / length
        r0 += grow
        r1 += grow
        draw.polygon(((x0 + nx * r0, y0 + ny * r0), (x1 + nx * r1, y1 + ny * r1), (x1 - nx * r1, y1 - ny * r1),
                      (x0 - nx * r0, y0 - ny * r0)), fill=color)


def solid(draw, circles, color, wrap, edge, shade=True, dark=-0.26, glint=True):
    """Draws a rounded solid: its ink, its shade on the lower right, its color, a glint on the upper left."""
    if edge >= 0.7:
        lay(draw, circles, INK, wrap, edge)
    largest = max(circle[2] for circle in circles)
    if not shade or largest < 3.0:
        lay(draw, circles, color, wrap)
        return
    lay(draw, circles, tone(color, dark), wrap)
    lay(draw, [(x - r * 0.15, y - r * 0.15, r * 0.78) for x, y, r in circles], color, wrap)
    if glint and largest >= 8.0:
        lay(draw, [(x - r * 0.42, y - r * 0.44, r * 0.3) for x, y, r in circles], tone(color, 0.2), wrap)


# ----------------------------------------------------------------------------------------------------------------------
# A figure: its parts, sorted together.

class Body:
    """The parts of one figure, sorted by depth among themselves and drawn at once at the depth of the figure."""

    def __init__(self, scene, origin):
        self.scene = scene
        self.camera = scene.camera
        self.parts = []
        self.depth = self.camera.project(origin)[2]
        self.edge = clamp(self.camera.focal / self.depth * 0.0125, 0.0, 4.4)

    def queue(self, depth, paint):
        """Queues a part of the figure."""
        self.parts.append((depth, len(self.parts), paint))

    def solid(self, balls, color, wrap=False, bias=0.0, ink=True, shade=True, least=0.0, dark=-0.26):
        """Queues a rounded solid around balls, (center, radius) each: a chain of them, or all of them wrapped."""
        cam = self.camera
        circles = []
        depth = 0.0
        for center, radius in balls:
            x, y, d = cam.project(center)
            circles.append((x, y, max(least, radius * cam.focal / d)))
            depth += d
        edge = self.edge if ink else 0.0
        self.queue(depth / len(balls) + bias, lambda: solid(self.scene.draw, circles, color, wrap, edge, shade, dark))

    def line(self, points, radius, color, bias=0.0, least=1.6, ink=False):
        """Queues a thin line through points."""
        cam = self.camera
        flat = [cam.project(p) for p in points]
        depth = sum(p[2] for p in flat) / len(flat)
        width = max(least, 2.0 * radius * cam.focal / depth)
        path = [(p[0], p[1]) for p in flat]

        def paint():
            if ink and self.edge >= 0.7:
                self.scene.stroke(self.scene.draw, path, width + 2.0 * self.edge, INK)
            self.scene.stroke(self.scene.draw, path, width, color)
        self.queue(depth + bias, paint)

    def plate(self, points, color, depth=None, bias=0.0, ink=True):
        """Queues a flat polygon; its depth is the one of a point when given."""
        cam = self.camera
        flat = [cam.project(p) for p in points]
        if depth is None:
            where = sum(p[2] for p in flat) / len(flat)
        else:
            where = cam.project(depth)[2]
        path = [(p[0], p[1]) for p in flat]
        edge = self.edge if ink else 0.0

        def paint():
            draw = self.scene.draw
            if edge >= 0.7:
                self.scene.stroke(draw, path + [path[0]], 2.0 * edge, INK, False)
            draw.polygon(path, fill=color)
        self.queue(where + bias, paint)

    def done(self, bias=0.0):
        """Hands the figure to the scene."""
        parts = sorted(self.parts, key=lambda part: (-part[0], part[1]))

        def paint():
            for _, _, function in parts:
                function()
        self.scene.add(self.depth + bias, paint)


def shade(scene, start, end, radius, strength=215):
    """Draws on the ground the shadow of a limb between two points."""
    cam = scene.camera
    one = cam.project(scene.fall(start))
    two = cam.project(scene.fall(end))
    width = max(2, int(2.0 * radius * cam.focal / one[2]))
    scene.shadow_draw.line((one[:2], two[:2]), fill=strength, width=width)


def wear(jacket, pants, hat, yoke=None, skis=RED, lens=(240, 150, 40), skin=0, size=1.0, big=1.0, hair=None,
         beanie=False, boots=BOOT, gloves=GLOVE, goggles="on", mouth="smile"):
    """Returns the look of a skier: clothes, gear, size, and the size of the head against the body."""
    return {"jacket": jacket, "pants": pants, "hat": hat, "yoke": yoke, "skis": skis, "lens": lens, "skin": SKINS[skin],
            "size": size, "big": big, "hair": hair, "beanie": beanie, "boots": boots, "gloves": gloves,
            "goggles": goggles, "mouth": mouth}


def face(body, frame, look, shown):
    """Draws a head, the frame at its middle: a helmet or a woollen hat, goggles and their strap, a face."""
    skin = look["skin"]
    hat = look["hat"]
    crown = frame.at(-0.02, 0.0, 0.035)
    body.solid([(crown, 0.133 * frame.size)], hat)
    body.solid([(frame.at(0.032, 0.0, -0.028), 0.104 * frame.size)], skin, dark=-0.14)
    if look["hair"] is not None:
        hair = HAIRS[look["hair"]]
        body.solid([(frame.at(-0.1, 0.0, -0.06), 0.06 * frame.size), (frame.at(-0.15, 0.0, -0.2), 0.05 * frame.size),
                    (frame.at(-0.14, 0.0, -0.33), 0.028 * frame.size)], hair, bias=0.02)
    if look["beanie"]:
        body.solid([(frame.at(-0.03, 0.0, 0.19), 0.055 * frame.size)], CREAM)
        ring = [frame.at(0.01 + 0.118 * math.cos(math.radians(a)), 0.118 * math.sin(math.radians(a)), 0.035)
                for a in range(0, 361, 30)]
        for one, two in zip(ring, ring[1:]):
            body.solid([(one, 0.034 * frame.size), (two, 0.034 * frame.size)], tone(hat, -0.16), ink=False,
                       shade=False, bias=-0.02)
    else:
        for side in (-1.0, 1.0):
            body.solid([(frame.at(-0.022, side * 0.036, 0.0), 0.1 * frame.size)], hat)
    # The goggles, on the eyes or pushed up on the helmet, and their strap around the head; None for no goggles.
    up = look["goggles"] != "on"
    if look["goggles"] is not None:
        level = 0.078 if up else 0.022
        reach = 0.124 if up else 0.1
        middle = -0.014 if up else 0.032
        lens = [frame.at(middle + reach * math.cos(math.radians(a)), reach * math.sin(math.radians(a)), level)
                for a in (-52, -26, 0, 26, 52)]
        body.solid([(point, (0.032 if up else 0.04) * frame.size) for point in lens], look["lens"], bias=-0.03,
                   dark=-0.34)
        strap = [frame.at(-0.02 + 0.134 * math.cos(math.radians(a)), 0.134 * math.sin(math.radians(a)), level + 0.01)
                 for a in range(60, 301, 20)]
        for one, two in zip(strap, strap[1:]):
            body.solid([(one, 0.021 * frame.size), (two, 0.021 * frame.size)], COAL, ink=False, shade=False, bias=-0.02)
    if shown > 0.1:
        if up:
            for side in (-1.0, 1.0):
                body.solid([(frame.at(0.032 + 0.094, side * 0.042, 0.0), 0.017 * frame.size)], INK, ink=False,
                           shade=False, bias=-0.06)
        body.solid([(frame.at(0.032 + 0.103, 0.0, -0.042), 0.014 * frame.size)], tone(skin, -0.1), ink=False,
                   shade=False, bias=-0.06)
        for side in (-1.0, 1.0):
            body.solid([(frame.at(0.032 + 0.082, side * 0.062, -0.052), 0.02 * frame.size)],
                       mix(skin, (240, 120, 120), 0.3), ink=False, shade=False, bias=-0.055)
        smile = []
        wide = 22.0 if look["mouth"] == "grin" else 28.0
        for a in (-wide, -wide / 2.0, 0.0, wide / 2.0, wide):
            dip = -0.09 + CURVE[look["mouth"]] * (a / wide) ** 2
            smile.append(frame.at(0.032 + 0.09 * math.cos(math.radians(a)), 0.09 * math.sin(math.radians(a)), dip))
        if look["mouth"] == "grin":
            body.solid([(point, 0.007 * frame.size) for point in smile], MOUTH, wrap=True, ink=False, shade=False,
                       bias=-0.07)
            body.line([lerp(smile[0], smile[4], 0.22), lerp(smile[0], smile[4], 0.78)], 0.0045 * frame.size, WHITE,
                      bias=-0.08, least=1.0)
        else:
            body.line(smile, 0.009 * frame.size, MOUTH, bias=-0.07)


def ski(body, base, forward, left, up, k, look, cast=True):
    """Draws a ski under a boot: a waisted board, its tip turned up, a stripe, a binding."""
    stations = ((-0.76, 0.03, 0.012), (-0.72, 0.049, 0.0), (-0.2, 0.042, 0.0), (0.45, 0.046, 0.0), (0.7, 0.054, 0.004),
                (0.8, 0.053, 0.025), (0.87, 0.044, 0.055), (0.92, 0.026, 0.085), (0.935, 0.008, 0.095))

    def outline(scale, low, start=-9.0, end=9.0):
        one = []
        two = []
        for t, half, rise in stations:
            if start <= t <= end:
                one.append(along(base, (forward, t * k), (left, half * scale * k), (up, (rise + low) * k)))
                two.append(along(base, (forward, t * k), (left, -half * scale * k), (up, (rise + low) * k)))
        return one + two[::-1]
    color = look["skis"]
    body.plate(outline(1.0, -0.016), INK, depth=base, bias=0.08, ink=False)
    body.plate(outline(1.0, 0.012), color, depth=base, bias=0.07)
    body.plate(outline(0.4, 0.013, -0.6, 0.75), tone(color, 0.34 if sum(color) < 520 else -0.2), depth=base,
               bias=0.065, ink=False)
    plate = [along(base, (forward, t * k), (left, s * 0.04 * k), (up, 0.03 * k))
             for t, s in ((-0.2, 1.0), (0.24, 1.0), (0.24, -1.0), (-0.2, -1.0))]
    body.plate(plate, COAL, depth=base, bias=0.06, ink=False)
    if cast:
        body.scene.cast([along(base, (forward, t * k), (left, s * 0.05 * k), (up, 0.02 * k))
                         for t, s in ((-0.76, 1.0), (0.9, 1.0), (0.9, -1.0), (-0.76, -1.0))], 225)


def board(body, base, across, forward, up, k, look):
    """Draws a snowboard under two boots: a long rounded board lying across the way the rider faces."""
    points = []
    for i in range(24):
        a = 2.0 * math.pi * i / 24
        c = math.cos(a)
        s = math.sin(a)
        reach = 0.62 * c + (0.14 if c > 0 else -0.14) * (1.0 - abs(s) ** 3)
        rise = 0.05 * smooth(0.55, 0.8, abs(reach))
        points.append((reach, 0.14 * s, rise))
    color = look["skis"]
    body.plate([along(base, (across, a * k), (forward, f * k), (up, (u - 0.014) * k)) for a, f, u in points], INK,
               depth=base, bias=0.3, ink=False)
    body.plate([along(base, (across, a * k), (forward, f * k), (up, (u + 0.014) * k)) for a, f, u in points], color,
               depth=base, bias=0.29)
    body.plate([along(base, (across, a * 0.5 * k + 0.02 * k), (forward, f * 0.5 * k), (up, 0.016 * k))
                for a, f, u in points], tone(color, 0.3), depth=base, bias=0.28, ink=False)
    body.scene.cast([along(base, (across, a * k), (forward, f * k), (up, 0.02 * k)) for a, f, u in points], 225)


POSE = {
    # The middle of the hips: forward, left, up.
    "hip": (-0.04, 0.0, 0.9),
    # The torso: leaning forward, bending to the left, the shoulders turned to the left, in degrees.
    "lean": 4.0, "bend": 0.0, "twist": 0.0,
    # The head against the torso: turned to the left, nodding down, tilted to the left; nod None keeps it level.
    "turn": 0.0, "nod": None, "tilt": 0.0,
    # The feet, left then right: forward and left; their heading; whether they follow the snow, or their height.
    "feet": ((0.0, 0.15), (0.0, -0.15)), "ski_turn": (0.0, 0.0), "grounded": True, "foot_up": (0.0, 0.0),
    # The hands, left then right: None for an arm at rest, or forward, left and up.
    "hands": (None, None),
    # The poles, left then right: None, "plant", "trail", or the place of the tip (forward, left; on the snow).
    "poles": ("plant", "plant"),
    # What is under the feet: "skis", "board" or None.
    "ride": "skis",
    # Whether the knees fall inward, and how far the elbows stand out.
    "knees": 0.0, "elbows": 0.6,
    # Whether the legs go "under" the hem of the jacket or "over" it, as the thighs of a deep crouch do.
    "legs": "under",
}


def skier(scene, frame, look, **pose):
    """Puts a skier in the scene; the frame is on the snow between the feet, forward where the skier faces."""
    p = dict(POSE)
    p.update(pose)
    k = frame.size * look["size"]
    f0, l0, u0 = frame.forward, frame.left, frame.up
    cam = scene.camera
    body = Body(scene, frame.origin)

    def at(forward, left, up):
        return along(frame.origin, (f0, forward * k), (l0, left * k), (u0, up * k))

    jacket = look["jacket"]
    pants = look["pants"]
    hips = at(*p["hip"])
    lean = p["lean"]
    tu = rotate(rotate(u0, l0, lean), f0, -p["bend"])
    tf = unit(cross(l0, tu))
    tl = cross(tu, tf)
    sl = rotate(tl, tu, p["twist"])
    cf = cross(sl, tu)
    chest = along(hips, (tu, TORSO * k))
    # The legs, the boots and what they ride.
    for index, side in ((0, 1.0), (1, -1.0)):
        ff, fl = p["feet"][index]
        base = at(ff, fl, 0.0)
        heading = rotate(f0, u0, p["ski_turn"][index])
        if p["grounded"]:
            base = scene.ground(base[0], base[1])
            ahead = scene.ground(base[0] + heading[0] * 0.4, base[1] + heading[1] * 0.4)
            behind = scene.ground(base[0] - heading[0] * 0.4, base[1] - heading[1] * 0.4)
            heading = unit(sub(ahead, behind))
        else:
            base = along(base, (u0, p["foot_up"][index] * k))
        left = unit(cross(u0, heading))
        up = cross(heading, left)
        if p["ride"] == "skis":
            ski(body, base, heading, left, up, k, look)
        ankle = along(base, (up, 0.13 * k))
        socket = along(hips, (tl, side * 0.105 * k))
        knee = joint(socket, ankle, THIGH * k, SHIN * k, along(heading, (left, -side * p["knees"])))
        leg = [(socket, 0.106 * k), (knee, 0.09 * k), (along(ankle, (up, 0.13 * k)), 0.084 * k)]
        if p["legs"] == "under":
            # The legs of somebody who stands go under the hem of the jacket, whatever the knees do.
            body.solid(leg, pants, bias=cam.project(socket)[2] + 0.03 - sum(cam.project(c)[2] for c, _ in leg) / 3.0)
        else:
            body.solid(leg, pants)
        boot = [(along(ankle, (up, 0.1 * k)), 0.08 * k), (along(ankle, (up, -0.01 * k)), 0.082 * k),
                (along(base, (heading, -0.09 * k), (up, 0.07 * k)), 0.068 * k),
                (along(base, (heading, 0.19 * k), (up, 0.066 * k)), 0.064 * k)]
        body.solid(boot, look["boots"], wrap=True, bias=0.01)
        body.solid([(along(ankle, (up, 0.03 * k), (heading, 0.075 * k), (left, s * 0.05 * k)), 0.016 * k)
                    for s in (-1.0, 1.0)], tone(look["boots"], 0.55), ink=False, shade=False, bias=-0.06)
        shade(scene, ankle, knee, 0.085 * k)
        shade(scene, knee, socket, 0.095 * k)
    if p["ride"] == "board":
        middle = at(0.0, 0.0, 0.0)
        if p["grounded"]:
            middle = scene.ground(middle[0], middle[1])
        board(body, middle, l0, f0, u0, k, look)
    # The jacket: from the hips to the shoulders, a yoke of another color, a collar.
    body.solid([(along(hips, (tl, 0.085 * k), (tu, -0.09 * k)), 0.128 * k),
                (along(hips, (tl, -0.085 * k), (tu, -0.09 * k)), 0.128 * k),
                (along(chest, (sl, 0.15 * k), (tu, -0.05 * k)), 0.112 * k),
                (along(chest, (sl, -0.15 * k), (tu, -0.05 * k)), 0.112 * k)], jacket, wrap=True)
    if look["yoke"] is not None:
        body.solid([(along(chest, (sl, 0.152 * k), (tu, -0.048 * k)), 0.114 * k),
                    (along(chest, (sl, -0.152 * k), (tu, -0.048 * k)), 0.114 * k),
                    (along(chest, (sl, 0.11 * k), (tu, -0.15 * k)), 0.128 * k),
                    (along(chest, (sl, -0.11 * k), (tu, -0.15 * k)), 0.128 * k)], look["yoke"], wrap=True, bias=-0.004,
                   ink=False)
    if look.get("bib") is not None:
        body.solid([(along(chest, (sl, 0.13 * k), (tu, -0.13 * k)), 0.122 * k),
                    (along(chest, (sl, -0.13 * k), (tu, -0.13 * k)), 0.122 * k),
                    (along(hips, (tl, 0.085 * k), (tu, 0.1 * k)), 0.134 * k),
                    (along(hips, (tl, -0.085 * k), (tu, 0.1 * k)), 0.134 * k)], look["bib"], wrap=True, bias=-0.006,
                   ink=False)
    front = dot(cf, unit(sub(cam.position, chest)))
    if front > 0.25:
        body.line([along(chest, (cf, 0.118 * k), (tu, 0.02 * k)), along(chest, (cf, 0.132 * k), (tu, -0.2 * k)),
                   along(hips, (tf, 0.135 * k), (tu, -0.13 * k))], 0.007 * k, tone(jacket, -0.45), bias=-0.2)
    body.solid([(along(chest, (tu, 0.045 * k), (cf, 0.01 * k)), 0.082 * k)], tone(look["yoke"] or jacket, -0.2),
               bias=-0.01)
    scene.cast_blob(lerp(hips, chest, 0.5), 0.3 * k, 225)
    scene.cast_blob(chest, 0.3 * k, 225)
    # The arms, the gloves and the poles.
    sleeve = look["yoke"] or jacket
    for index, side in ((0, 1.0), (1, -1.0)):
        shoulder = along(chest, (sl, side * 0.2 * k), (tu, -0.03 * k))
        hand = p["hands"][index]
        if hand is None:
            hand = along(shoulder, (tu, -0.5 * k), (cf, 0.14 * k), (sl, side * 0.08 * k))
        else:
            hand = at(*hand)
        reach = sub(hand, shoulder)
        far = math.sqrt(dot(reach, reach))
        if far > (ARM + FOREARM) * k * 0.98:
            hand = along(shoulder, (unit(reach), (ARM + FOREARM) * k * 0.98))
        elbow = joint(shoulder, hand, ARM * k, FOREARM * k,
                      along(mul(cf, -0.5), (sl, side * p["elbows"]), (tu, -0.5)))
        body.solid([(shoulder, 0.074 * k), (elbow, 0.064 * k), (lerp(elbow, hand, 0.86), 0.056 * k)], sleeve)
        grip = unit(sub(hand, elbow))
        body.solid([(hand, 0.062 * k), (along(hand, (grip, 0.045 * k)), 0.054 * k)], look["gloves"], bias=-0.01)
        shade(scene, shoulder, elbow, 0.065 * k)
        shade(scene, elbow, hand, 0.06 * k)
        pole = p["poles"][index]
        if pole is None:
            continue
        if pole == "plant":
            tip = along(hand, (cf, 0.06 * k), (sl, side * 0.14 * k))
            tip = scene.ground(tip[0], tip[1])
        elif pole == "trail":
            tip = along(hand, (f0, -1.0 * k), (l0, side * 0.1 * k), (u0, 0.22 * k))
        elif len(pole) == 3:
            tip = at(*pole)
        else:
            tip = at(pole[0], pole[1], 0.0)
            tip = scene.ground(tip[0], tip[1])
        shaft = unit(sub(tip, hand))
        top = along(hand, (shaft, -0.1 * k))
        body.line([top, tip], 0.011 * k, POLE, bias=0.02, least=2.0, ink=True)
        body.line([top, along(hand, (shaft, 0.06 * k))], 0.02 * k, COAL, bias=0.015, least=2.4)
        body.solid([(along(tip, (shaft, -0.07 * k)), 0.036 * k)], COAL, bias=0.02, shade=False)
        shade(scene, hand, tip, 0.016 * k, 170)
    # The head.
    big = look["big"]
    nod = p["nod"] if p["nod"] is not None else -lean * 0.85
    hf = rotate(cf, tu, p["turn"])
    hl = cross(tu, hf)
    hf = rotate(hf, hl, nod)
    hu = rotate(cross(hf, hl), hf, -p["tilt"])
    center = along(chest, (tu, (0.085 + 0.135 * big) * k), (cf, 0.02 * k))
    head = Frame(center, hf, hu, k * big)
    face(body, head, look, dot(head.forward, unit(sub(cam.position, center))))
    scene.cast_blob(center, 0.16 * k * big, 225)
    body.done()
    return body


# ----------------------------------------------------------------------------------------------------------------------
# The stage of a portrait.

def facing(scene, x, y, turn=0.0, size=1.0):
    """Returns the frame of somebody who stands on the snow at a place and faces the camera, turned by an angle."""
    base = scene.ground(x, y)
    cam = scene.camera.position
    toward = unit((cam[0] - x, cam[1] - y, 0.0))
    return Frame(base, rotate(toward, UP, turn), UP, size)


def heading(scene, x, y, degrees, lean=0.0, size=1.0):
    """Returns the frame of somebody who skis toward a heading, the body leaning to the left by an angle."""
    base = scene.ground(x, y)
    a = math.radians(degrees)
    ahead = scene.ground(x + math.cos(a) * 0.5, y + math.sin(a) * 0.5)
    forward = unit(sub(ahead, base))
    left = unit(cross(UP, forward))
    up = rotate(cross(forward, left), forward, -lean)
    return Frame(base, forward, up, size)



def open_scene(name, seed, eye, aim, fov, slope=0.2, peaks=1350.0, away=1500.0, rough=18.0, tree_line=70.0,
               rise=340.0, shape=None):
    """Prepares a scene around the origin, where the people stand: the mountain, the camera, the sky."""
    height = mountain(seed, slope=slope, rise=rise, peaks=peaks, away=away, rough=rough, corridor=30.0)
    if shape is not None:
        height = shape(height)
    h0 = height(0.0, 0.0)
    cam = Camera((eye[0], eye[1], h0 + eye[2]), (aim[0], aim[1], h0 + aim[2]), fov)
    scene = Scene(name, cam, height, seed)
    scene.forest = woods(scene, tree_line)
    scene.sky()
    return scene


def tracks(scene, start, turn, length, gap=0.26, wave=0.0):
    """Marks the two grooves skis left on the snow before a place."""
    a = math.radians(turn)
    for side in (-0.5, 0.5):
        points = []
        for i in range(0, int(length * 2.0) + 1):
            d = i * 0.5
            bend = math.radians(wave) * d * d * 0.02
            x = start[0] - math.cos(a + bend) * d - math.sin(a) * side * gap
            y = start[1] - math.sin(a + bend) * d + math.cos(a) * side * gap
            points.append(scene.ground(x, y))
        scene.mark(points, 0.09, (150, 190, 236), 170)


# ----------------------------------------------------------------------------------------------------------------------
# The pictures.

def glade(scene, clear, count=420, reach=170.0, near=10.0, tall=(7.0, 13.0), far=1400):
    """Plants the firs of a portrait: clumps near the people where a function allows, and the woods of the valley."""
    noise = scene.noise
    forest(scene, lambda x, y, z: 0.9 * smooth(0.42, 0.6, noise.fbm(x / 26.0 + 2.0, y / 26.0 + 5.0, 2)), count, reach,
             near=near, tall=tall, keep=clear)
    forest(scene, scene.forest, far, 1700.0, near=reach)



def spray(scene, starts, away, back, seed, depth, count=700):
    """Throws the snow a carving ski sprays: puffs that leave the edge, rise, widen and fade, and loose flakes."""
    cam = scene.camera
    rng = random.Random(seed)
    puffs = []
    for _ in range(count):
        start = lerp(starts[0], starts[1], rng.random() ** 1.4)
        t = rng.random() ** 1.6 * 0.6
        velocity = along((0.0, 0.0, 0.0), (away, 1.5 + 4.5 * rng.random()), (UP, 0.8 + 3.4 * rng.random()),
                         (back, 2.0 + 5.0 * rng.random()))
        point = along(start, (velocity, t), (UP, -4.5 * t * t))
        ground = scene.height(point[0], point[1])
        if point[2] < ground:
            point = (point[0], point[1], ground + 0.02)
        x, y, d = cam.project(point)
        radius = (0.04 + 0.42 * t) * (0.6 + 0.8 * rng.random()) * cam.focal / d
        puffs.append((radius, x, y, clamp(1.1 - t * 1.6)))
    puffs.sort(reverse=True)
    flakes = [(lerp(starts[0], starts[1], rng.random()), rng.random() ** 0.7, rng.random(), rng.random(), rng.random(),
               rng.random()) for _ in range(count // 4)]

    def paint():
        white = Image.new("L", (FULL_W, FULL_H), 0)
        shade = Image.new("L", (FULL_W, FULL_H), 0)
        draw_white = ImageDraw.Draw(white)
        draw_shade = ImageDraw.Draw(shade)
        for radius, x, y, strength in puffs:
            level = int(255 * strength)
            draw_shade.ellipse((x - radius, y - radius * 0.8, x + radius, y + radius * 0.8), fill=level)
            lift = radius * 0.3
            draw_white.ellipse((x - lift - radius * 0.82, y - lift - radius * 0.66, x - lift + radius * 0.82,
                                y - lift + radius * 0.66), fill=level)
        shade = shade.filter(ImageFilter.GaussianBlur(5.0)).point(lambda v: int(v * 0.9))
        white = white.filter(ImageFilter.GaussianBlur(3.5))
        scene.image.paste(Image.new("RGB", (FULL_W, FULL_H), (136, 180, 236)), (0, 0), shade)
        scene.image.paste(Image.new("RGB", (FULL_W, FULL_H), WHITE), (0, 0), white)
        scene.draw = ImageDraw.Draw(scene.image)
        for start, t, a, b, c, e in flakes:
            velocity = along((0.0, 0.0, 0.0), (away, 2.0 + 5.0 * a), (UP, 1.5 + 4.5 * b), (back, 2.0 + 6.0 * c))
            point = along(start, (velocity, t), (UP, -4.5 * t * t))
            if point[2] < scene.height(point[0], point[1]):
                continue
            x, y, d = cam.project(point)
            r = (0.012 + 0.02 * e) * cam.focal / d
            scene.draw.ellipse((x - r, y - r, x + r, y + r), fill=WHITE)
    scene.add(depth, paint)



def station(scene, x, y):
    """Builds the bottom station of a chairlift: a glazed hall on posts over the wheel, a snowy roof, a cabin."""
    frame = Frame(scene.ground(x, y), (1.0, 0.0, 0.0))
    body = (226, 232, 240)
    glass = (56, 84, 130)
    for fx in (-3.2, 3.6):
        for fy in (-3.2, 3.2):
            shaft(scene, frame.at(fx, fy, -0.5), frame.at(fx, fy, 4.2), 0.24, 0.2, STEEL)
    scene.box(frame, (-4.6, -3.9, 4.2), (5.2, 3.9, 6.3), body, bias=-0.2)
    for side in (-1.0, 1.0):
        scene.plate([frame.at(-4.2, side * 3.95, 4.7), frame.at(4.8, side * 3.95, 4.7), frame.at(4.8, side * 3.95, 5.8),
                     frame.at(-4.2, side * 3.95, 5.8)], glass, bias=-0.4, lit=False)
        scene.plate([frame.at(-4.6, side * 3.97, 4.2), frame.at(5.2, side * 3.97, 4.2), frame.at(5.2, side * 3.97, 4.5),
                     frame.at(-4.6, side * 3.97, 4.5)], GOLD, bias=-0.45, lit=False, ink=False)
    scene.plate([frame.at(-4.65, -3.4, 4.7), frame.at(-4.65, 3.4, 4.7), frame.at(-4.65, 3.4, 5.8),
                 frame.at(-4.65, -3.4, 5.8)], glass, bias=-0.4, lit=False)
    scene.plate([frame.at(-4.67, -3.9, 4.2), frame.at(-4.67, 3.9, 4.2), frame.at(-4.67, 3.9, 4.5),
                 frame.at(-4.67, -3.9, 4.5)], GOLD, bias=-0.45, lit=False, ink=False)
    scene.box(frame, (-5.1, -4.4, 6.3), (5.7, 4.4, 6.9), SNOW_LIGHT, bias=-0.5, ink=False)
    scene.disc(frame.at(-1.0, 0.0, 3.9), (0.0, 0.0, 1.0), 2.3, GOLD, bias=0.3)
    shaft(scene, frame.at(-1.0, 0.0, 0.0), frame.at(-1.0, 0.0, 3.9), 0.3, 0.26, STEEL_DARK)
    cabin = frame.moved(-1.5, 6.6, 0.0)
    scene.box(cabin, (-1.6, -1.5, 0.0), (1.6, 1.5, 2.6), WOOD)
    scene.plate([cabin.at(-1.62, -1.0, 1.1), cabin.at(-1.62, 1.0, 1.1), cabin.at(-1.62, 1.0, 2.1),
                 cabin.at(-1.62, -1.0, 2.1)], glass, bias=-0.3, lit=False)
    scene.plate([cabin.at(-1.0, -1.52, 1.1), cabin.at(1.0, -1.52, 1.1), cabin.at(1.0, -1.52, 2.1),
                 cabin.at(-1.0, -1.52, 2.1)], glass, bias=-0.3, lit=False)
    scene.box(cabin, (-2.0, -1.9, 2.6), (2.0, 1.9, 3.0), SNOW_LIGHT, bias=-0.4, ink=False)
    scene.cast([frame.at(-5.1, -4.4, 6.5), frame.at(5.7, -4.4, 6.5), frame.at(5.7, 4.4, 6.5), frame.at(-5.1, 4.4, 6.5)])
    scene.cast([cabin.at(-1.6, -1.5, 0.0), cabin.at(1.6, -1.5, 0.0), cabin.at(2.0, 1.9, 2.8), cabin.at(-2.0, 1.9, 2.8)])



# ----------------------------------------------------------------------------------------------------------------------
# Third part: what the events need.

def stage(name, seed, eye, aim, fov, columns=COLUMNS, sky=None, step=1.012, **options):
    """Prepares a scene and paints its sky and its ground, in rows that grow by a step."""
    scene = open_scene(name, seed, eye, aim, fov, **options)
    if sky is not None:
        sky(scene)
    scene.terrain(columns=columns, step=step)
    return scene


def finish(scene, grade=None, over=None):
    """Ends a scene: the shadows, the parts, a change of light, a flat drawing over it all; returns the picture."""
    scene.finish_ground()
    scene.flush()
    if grade is not None:
        scene.image = grade(scene.image)
    scene.draw = ImageDraw.Draw(scene.image)
    if over is not None:
        over(scene)
    return scene.image.resize((WIDTH, HEIGHT), Image.BOX)


def walker(scene, frame, look, **pose):
    """Puts somebody on foot in the scene."""
    options = {"ride": None, "poles": (None, None), "hip": (0.0, 0.0, 0.98)}
    options.update(pose)
    return skier(scene, frame, look, **options)


def toward(scene, x, y, degrees, size=1.0):
    """Returns the frame of somebody who stands at a place and faces a compass angle of the ground."""
    a = math.radians(degrees)
    return Frame(scene.ground(x, y), (math.cos(a), math.sin(a), 0.0), UP, size)


ASPHALT = (86, 94, 116)


def ribbon(scene, middle, half, color, start, end, step=2.0, dashes=None):
    """Paints at once a strip of the ground along Y, around a middle line: a road, a track, a painted line."""
    cam = scene.camera
    y = start
    index = 0
    while y < end:
        nxt = min(end, y + step)
        index += 1
        if dashes is None or index % dashes == 0:
            quad = [scene.ground(middle(y) - half, y), scene.ground(middle(y) + half, y),
                    scene.ground(middle(nxt) + half, nxt), scene.ground(middle(nxt) - half, nxt)]
            if all(dot(sub(p, cam.position), cam.forward) > 0.5 for p in quad):
                scene.draw.polygon([cam.project(add(p, (0.0, 0.0, 0.03)))[:2] for p in quad], fill=color)
        y = nxt


def boulder(scene, x, y, radius, seed, squash=0.8, sink=0.25, color=ROCK_MID, light=ROCK_LIGHT):
    """Drops a boulder: a broken lump with a face in the light, a face in the shade, and cracks."""
    rng = random.Random(seed)
    cam = scene.camera
    center = add(scene.ground(x, y), (0.0, 0.0, radius * squash * (1.0 - sink)))
    sun = unit(add(cam.sun, mul(cam.forward, -0.15)))
    groups = ([], [], [])
    stretch = (0.85 + 0.4 * rng.random(), 0.85 + 0.4 * rng.random())
    for _ in range(46):
        a = rng.random() * 2.0 * math.pi
        z = rng.random() * 2.0 - 1.0
        r = math.sqrt(1.0 - z * z)
        n = (r * math.cos(a), r * math.sin(a), z)
        reach = radius * (0.72 + 0.34 * rng.random())
        point = add(center, (n[0] * reach * stretch[0], n[1] * reach * stretch[1], n[2] * reach * squash))
        if point[2] < scene.height(point[0], point[1]) - 0.05:
            point = (point[0], point[1], scene.height(point[0], point[1]) - 0.05)
        px, py, _ = cam.project(point)
        lit = dot(n, sun)
        groups[0].append((round(px, 1), round(py, 1)))
        if lit > -0.1:
            groups[1].append((round(px, 1), round(py, 1)))
        if lit > 0.5:
            groups[2].append((round(px, 1), round(py, 1)))
    cx, cy, depth = cam.project(center)
    edge = clamp(cam.focal / depth * 0.02, 0.0, 4.0)
    pixels = radius * cam.focal / depth
    cracks = [(rng.random() * 2.0 - 1.0, rng.random() * 2.0 - 1.0, rng.random() * 6.3) for _ in range(3)]

    def paint():
        draw = scene.draw
        outline = hull(groups[0])
        if len(outline) < 3:
            return
        if edge >= 0.7:
            scene.stroke(draw, outline + [outline[0]], 2.0 * edge, INK, False)
        draw.polygon(outline, fill=mix(ROCK_SHADE, INK, 0.25))
        middle = hull(groups[1])
        if len(middle) >= 3:
            draw.polygon(middle, fill=color)
        top = hull(groups[2])
        if len(top) >= 3:
            draw.polygon(top, fill=light)
        if pixels > 26.0:
            for u, v, a in cracks:
                sx = cx + u * pixels * 0.4
                sy = cy + v * pixels * 0.3
                length = pixels * 0.32
                draw.line(((sx, sy), (sx + math.cos(a) * length * 0.5, sy + abs(math.sin(a)) * length * 0.5),
                           (sx + math.cos(a + 0.7) * length, sy + abs(math.sin(a + 0.7)) * length)),
                          fill=mix(ROCK_SHADE, INK, 0.5), width=max(1, int(edge)))
    scene.add(depth, paint)
    scene.cast_blob(add(center, (0.0, 0.0, radius * 0.2)), radius * 0.95, 235)
    scene.cast_blob(add(center, (0.0, 0.0, radius * 0.7)), radius * 0.6, 235)


def side(scene, frame, where, at, low, high, color, bias=-0.3, ink=True):
    """Lays a rectangle on a side of a box: where is "f" (a face across the way) or "l" (a face along it)."""
    (a0, u0), (a1, u1) = low, high
    if where == "f":
        points = [frame.at(at, a0, u0), frame.at(at, a1, u0), frame.at(at, a1, u1), frame.at(at, a0, u1)]
    else:
        points = [frame.at(a0, at, u0), frame.at(a1, at, u0), frame.at(a1, at, u1), frame.at(a0, at, u1)]
    scene.plate(points, color, ink=ink, bias=bias, lit=False)


def bus(scene, x, y, degrees, body=(244, 240, 226), band=NAVY, lights=True):
    """Parks a coach: a long body, a band of color, dark windows, wheels, its lamps lit."""
    a = math.radians(degrees)
    frame = Frame(scene.ground(x, y), (math.cos(a), math.sin(a), 0.0))
    cam = scene.camera
    lx, ly, low, tall = 5.4, 1.28, 0.42, 3.15
    glass = (40, 58, 96)
    for f in (-3.4, 3.5):
        for s in (-1.0, 1.0):
            scene.disc(frame.at(f, s * (ly - 0.05), 0.5), frame.left, 0.52, (28, 32, 46), bias=0.25)
            scene.disc(frame.at(f, s * (ly + 0.02), 0.5), frame.left, 0.24, STEEL, bias=0.2, ink=False)
    scene.box(frame, (-lx, -ly, low), (lx, ly, 1.35), band, bias=0.1)
    scene.box(frame, (-lx, -ly, 1.35), (lx, ly, tall), body, bias=0.05, top=tone(body, 0.3))
    for s in (-1.0, 1.0):
        if dot(mul(frame.left, s), sub(cam.position, frame.at(0.0, s * ly, 1.5))) > 0:
            scene_side = s * (ly + 0.03)
            side(scene, frame, "l", scene_side, (-lx + 0.5, 1.75), (lx - 1.5, 2.75), glass)
            for f in (-3.3, -1.9, -0.5, 0.9, 2.3):
                side(scene, frame, "l", scene_side, (f - 0.05, 1.75), (f + 0.05, 2.75), body, bias=-0.35, ink=False)
            side(scene, frame, "l", scene_side, (-lx, 1.36), (lx, 1.56), GOLD, bias=-0.33, ink=False)
            side(scene, frame, "l", scene_side, (lx - 1.2, 0.6), (lx - 0.3, 2.75), tone(glass, 0.12), bias=-0.34)
    for s in (-1.0, 1.0):
        if dot(mul(frame.forward, s), sub(cam.position, frame.at(s * lx, 0.0, 1.5))) > 0:
            f = s * (lx + 0.03)
            side(scene, frame, "f", f, (-ly + 0.14, 1.62), (ly - 0.14, 2.86), glass)
            side(scene, frame, "f", f, (-ly, 1.36), (ly, 1.56), GOLD, bias=-0.33, ink=False)
            side(scene, frame, "f", f, (-0.6, 0.62), (0.6, 1.14), tone(band, -0.3), bias=-0.33, ink=False)
            if s > 0:
                # The glare of the windscreen and the two wipers.
                scene.plate([frame.at(f + 0.01, 0.3, 1.7), frame.at(f + 0.01, 1.0, 1.7), frame.at(f + 0.01, 0.6, 2.8),
                             frame.at(f + 0.01, -0.1, 2.8)], tone(glass, 0.3), ink=False, bias=-0.36, lit=False)
                for w in (-0.75, 0.35):
                    scene.tube([frame.at(f + 0.03, w, 1.66), frame.at(f + 0.03, w + 0.5, 2.2)], 0.025, INK, ink=False,
                               shine=False, bias=-0.4)
            for w in (-1.0, 1.0):
                lamp = (255, 240, 170) if (lights and s > 0) else (RED if s < 0 else STEEL)
                scene.ball(frame.at(f + 0.02, w * (ly - 0.32), 0.9), 0.17, lamp, bias=-0.4, shine=False)
            for w in (-1.0, 1.0):
                if s > 0:
                    scene.tube([frame.at(f, w * ly, 2.5), frame.at(f + 0.45, w * (ly + 0.28), 2.45)], 0.04, INK,
                               ink=False, shine=False, bias=-0.4)
                    scene.box(frame.moved(f + 0.45, w * (ly + 0.3), 2.1), (-0.05, -0.12, 0.0), (0.05, 0.12, 0.5), INK,
                              bias=-0.4, ink=False)
    scene.box(frame, (-lx + 0.3, -ly + 0.2, tall), (lx - 0.6, ly - 0.2, tall + 0.14), SNOW_LIGHT, ink=False, bias=-0.1)
    scene.cast([frame.at(-lx, -ly, 0.0), frame.at(lx, -ly, 0.0), frame.at(lx, ly, 0.0), frame.at(-lx, ly, 0.0)])
    scene.cast([frame.at(-lx, -ly, tall), frame.at(lx, -ly, tall), frame.at(lx, ly, tall), frame.at(-lx, ly, tall)])
    scene.cast([frame.at(-lx, -ly, 0.0), frame.at(-lx, -ly, tall), frame.at(lx, -ly, tall), frame.at(lx, -ly, 0.0)])
    scene.cast([frame.at(-lx, ly, 0.0), frame.at(-lx, ly, tall), frame.at(lx, ly, tall), frame.at(lx, ly, 0.0)])
    return frame


def striped(scene, start, end, low, high, count=6, colors=(RED, WHITE), bias=0.0):
    """Hangs a board painted in stripes between two points of the ground level."""
    cam = scene.camera
    corners = lambda t: (cam.project(add(lerp(start, end, t), (0.0, 0.0, low))),
                         cam.project(add(lerp(start, end, t), (0.0, 0.0, high))))
    cuts = [corners(i / count) for i in range(count + 1)]
    depth = (cuts[0][0][2] + cuts[-1][0][2]) / 2.0
    edge = scene.ink(cam.focal / depth)

    def paint():
        draw = scene.draw
        outline = [cuts[0][0][:2], cuts[-1][0][:2], cuts[-1][1][:2], cuts[0][1][:2]]
        if edge >= 0.7:
            scene.stroke(draw, outline + [outline[0]], 2.0 * edge, INK, False)
        for i in range(count):
            draw.polygon((cuts[i][0][:2], cuts[i + 1][0][:2], cuts[i + 1][1][:2], cuts[i][1][:2]), fill=colors[i % 2])
    scene.add(depth + bias, paint)
    scene.cast([add(start, (0.0, 0.0, low)), add(end, (0.0, 0.0, low)), add(end, (0.0, 0.0, high)),
                add(start, (0.0, 0.0, high))], 220)


def barrier(scene, start, end, tall=1.0):
    """Stands a road barrier: a striped board on two trestles, a lamp on each."""
    for point, other in ((start, end), (end, start)):
        foot = lerp(point, other, 0.08)
        across = unit(cross(sub(other, point), UP))
        for s in (-1.0, 1.0):
            scene.tube([add(foot, mul(across, s * 0.45)), add(foot, (0.0, 0.0, tall + 0.1))], 0.05, STEEL_DARK,
                       bias=0.05)
            scene.cast([add(foot, mul(across, s * 0.45)), add(foot, (0.0, 0.0, tall + 0.1))], 200)
        scene.ball(add(foot, (0.0, 0.0, tall + 0.32)), 0.16, (255, 176, 40), bias=-0.05)
    striped(scene, start, end, tall - 0.42, tall)


def warning(scene, x, y, tall=2.5, size=1.1):
    """Plants a warning sign: a white triangle with a red border, on a post, facing the camera."""
    base = scene.ground(x, y)
    cam = scene.camera
    right = cam.right
    top = add(base, (0.0, 0.0, tall))
    scene.tube([base, top], 0.05, STEEL_DARK, bias=0.1)
    scene.cast([base, top], 200)
    center = add(base, (0.0, 0.0, tall - size * 0.25))
    for scale, color, ink, bias in ((1.0, RED, True, -0.1), (0.62, WHITE, False, -0.15)):
        scene.plate([add(center, mul(right, -size * 0.58 * scale)), add(center, mul(right, size * 0.58 * scale)),
                     add(center, (0.0, 0.0, size * scale))], color, ink=ink, bias=bias, lit=False)
        center = add(center, (0.0, 0.0, size * 0.12))
    for dx, dz, r in ((-0.05, 0.2, 0.09), (0.1, 0.06, 0.07), (-0.14, 0.03, 0.05)):
        scene.ball(add(add(center, mul(right, dx * size)), (0.0, 0.0, (dz - 0.1) * size)), r * size, INK, ink=False,
                   shine=False, bias=-0.2)
    scene.cast([add(center, mul(right, -size * 0.5)), add(center, mul(right, size * 0.5)),
                add(center, (0.0, 0.0, size * 0.8))], 220)


def reach(frame, look, forward, left, up):
    """Returns the point of the scene where a hand given in the frame of somebody is."""
    k = frame.size * look["size"]
    return along(frame.origin, (frame.forward, forward * k), (frame.left, left * k), (frame.up, up * k))


def card(scene, center, wide, tall, color, ink=True, bias=0.0, lean=0.0, turn=None):
    """Queues a rectangle that faces the camera, or a direction, around its middle; returns its corners."""
    right = scene.camera.right if turn is None else turn
    up = rotate(UP, unit(cross(right, UP)), lean)
    right = rotate(right, unit(cross(right, UP)), lean)
    points = [along(center, (right, -wide / 2.0), (up, -tall / 2.0)), along(center, (right, wide / 2.0), (up, -tall / 2.0)),
              along(center, (right, wide / 2.0), (up, tall / 2.0)), along(center, (right, -wide / 2.0), (up, tall / 2.0))]
    scene.plate(points, color, ink=ink, bias=bias, lit=False)
    return points


def placard(scene, hand, color=WHITE, wide=0.95, tall=0.66, lean=0.0, shadow=True):
    """Puts in a hand a blank placard on its stick."""
    low = add(hand, (0.0, 0.0, -0.3))
    top = along(hand, (rotate(UP, unit(cross(scene.camera.right, UP)), lean), 1.2))
    scene.tube([low, top], 0.022, WOOD, bias=0.06, least=3.0)
    card(scene, top, wide, tall, color, bias=-0.05, lean=lean)
    if shadow:
        scene.cast([low, top], 200)
        scene.cast_blob(top, wide * 0.4, 215)


def gate(scene, x, y, color, across, wide=0.8, tall=1.75):
    """Plants a gate of a race: two poles and the panel between them."""
    one = scene.ground(x, y)
    two = scene.ground(x + across[0] * wide, y + across[1] * wide)
    for base in (one, two):
        scene.tube([base, add(base, (0.0, 0.0, tall))], 0.035, color, bias=0.03, least=3.0)
        scene.cast([base, add(base, (0.0, 0.0, tall))], 215)
    low, high = tall - 0.72, tall - 0.08
    panel = [add(one, (0.0, 0.0, low)), add(two, (0.0, 0.0, low)), add(two, (0.0, 0.0, high)), add(one, (0.0, 0.0, high))]
    scene.plate(panel, color, bias=-0.02, lit=False)
    scene.plate([lerp(panel[0], panel[3], 0.4), lerp(panel[1], panel[2], 0.4), lerp(panel[1], panel[2], 0.6),
                 lerp(panel[0], panel[3], 0.6)], tone(color, 0.5), ink=False, bias=-0.05, lit=False)
    scene.cast(panel, 215)


def flag(scene, x, y, tall, color, wide=1.5, seed=0.0, shadow=True):
    """Raises a plain pennant on a pole, flying to the right of the picture."""
    base = scene.ground(x, y)
    top = add(base, (0.0, 0.0, tall))
    right = scene.camera.right
    scene.tube([base, top], 0.04, STEEL, bias=0.05, least=2.4)
    scene.ball(top, 0.07, GOLD, bias=0.0)
    if shadow:
        scene.cast([base, top], 200)
    high = 0.6 * wide
    upper = []
    lower = []
    for i in range(9):
        u = i / 8.0
        wave = math.sin(u * 5.5 + seed * 6.0) * 0.07 * wide * u
        upper.append(along(top, (right, u * wide), (UP, -0.06 + wave - (0.08 + 0.42 * high / wide) * u * wide)))
        lower.append(along(top, (right, u * wide), (UP, -0.06 - high + wave + (0.42 * high / wide - 0.1) * u * wide)))
    scene.plate(upper + lower[::-1], color, bias=-0.03, lit=False)


def net(scene, points, tall=1.1, color=ORANGE):
    """Stretches the safety net of a race between posts."""
    for one, two in zip(points, points[1:]):
        scene.plate([add(one, (0.0, 0.0, 0.1)), add(two, (0.0, 0.0, 0.1)), add(two, (0.0, 0.0, tall)),
                     add(one, (0.0, 0.0, tall))], color, ink=False, bias=0.02, lit=False, alpha=150)
        for level in (0.1, tall):
            scene.tube([add(one, (0.0, 0.0, level)), add(two, (0.0, 0.0, level))], 0.02, tone(color, -0.25), ink=False,
                       shine=False, least=2.0)
        scene.cast([add(one, (0.0, 0.0, 0.1)), add(two, (0.0, 0.0, 0.1)), add(two, (0.0, 0.0, tall)),
                    add(one, (0.0, 0.0, tall))], 90)
    for point in points:
        scene.tube([point, add(point, (0.0, 0.0, tall + 0.12))], 0.035, tone(color, -0.3), least=2.4)


CLOTHES = (RED, GOLD, NAVY, TEAL, ORANGE, PINK, CREAM, LIME, SKY, VIOLET)
TROUSERS = ((52, 64, 104), (70, 84, 120), (40, 84, 170), (196, 200, 212), (120, 60, 150), TEAL, (150, 40, 50),
            (90, 96, 110))


def anyone(rng, child=False, goggles=True):
    """Returns the look of somebody of a crowd."""
    jacket = rng.choice(CLOTHES)
    size = 0.6 + 0.12 * rng.random() if child else 0.9 + 0.12 * rng.random()
    return wear(jacket, rng.choice(TROUSERS), rng.choice([c for c in CLOTHES if c != jacket]),
                yoke=rng.choice((None, None, CREAM, COAL, GOLD)), skis=rng.choice((RED, GOLD, SKY, LIME, ORANGE, CREAM)),
                lens=rng.choice(((240, 150, 40), (70, 160, 220), (60, 70, 110))), skin=rng.randrange(5), size=size,
                big=1.3 if child else 1.0, hair=rng.choice((None, None, 0, 1, 2, 3)),
                beanie=rng.random() < 0.5, goggles=rng.choice(("on", "up", "up")) if goggles else None,
                mouth=rng.choice(("smile", "grin")))


def crowd(scene, rng, start, end, count, deep=1.6, flags=0.0):
    """Lines up people on foot behind a line of the ground, facing the camera, some of them cheering."""
    for index in range(count):
        t = (index + rng.random() * 0.8) / count
        base = lerp(start, end, t)
        back = unit(cross(sub(end, start), UP))
        if dot(back, sub(scene.camera.position, base)) > 0:
            back = mul(back, -1.0)
        place = add(base, mul(back, 0.3 + rng.random() * deep))
        look = anyone(rng, rng.random() < 0.15)
        cheer = rng.random()
        hands = (None, None)
        if cheer < 0.3:
            hands = ((0.1, 0.4, 1.8), (0.1, -0.4, 1.8))
        elif cheer < 0.55:
            hands = ((0.14, 0.44, 1.7), None)
        elif cheer < 0.7:
            hands = (None, (0.14, -0.44, 1.7))
        frame = facing(scene, place[0], place[1], (rng.random() - 0.5) * 50.0)
        walker(scene, frame, look, hands=hands, elbows=1.0, turn=(rng.random() - 0.5) * 40.0)
        if rng.random() < flags:
            hand = reach(frame, look, 0.14, 0.44 if cheer < 0.55 else -0.44, 1.7 * 0.96)
            top = add(hand, (0.0, 0.0, 0.9))
            scene.tube([add(hand, (0.0, 0.0, -0.1)), top], 0.012, WOOD_DARK, least=2.0, ink=False)
            right = scene.camera.right
            color = rng.choice((RED, GOLD, SKY, LIME, WHITE))
            scene.plate([top, along(top, (right, 0.6), (UP, -0.2)), add(top, (0.0, 0.0, -0.36))], color, bias=-0.02, lit=False)


class Brush:
    """A brush for the flat drawings laid over a scene; its places are in pixels of the final picture."""

    def __init__(self, image):
        self.image = image
        self.draw = ImageDraw.Draw(image)

    @staticmethod
    def scaled(points):
        """Returns points of the final picture in the large picture."""
        return [(x * SCALE, y * SCALE) for x, y in points]

    def poly(self, points, fill, edge=1.1, outline=INK):
        """Draws a polygon with its ink line."""
        path = self.scaled(points)
        if edge > 0.0:
            width = max(1, int(round(edge * 2.0 * SCALE)))
            self.draw.line(path + [path[0], path[1]], fill=outline, width=width, joint="curve")
        self.draw.polygon(path, fill=fill)

    def line(self, points, width, color, cap=True):
        """Draws a line with round ends."""
        Scene.stroke(self.draw, self.scaled(points), width * SCALE, color, cap)

    def blob(self, circles, color, wrap=False, edge=1.1, shade=True, dark=-0.26, glint=True):
        """Draws a rounded solid around circles (x, y, radius), inked and shaded as the people are."""
        solid(self.draw, [(x * SCALE, y * SCALE, r * SCALE) for x, y, r in circles], color, wrap, edge * SCALE, shade,
              dark, glint)

    def oval(self, box, fill, edge=1.1):
        """Draws an ellipse inside a box, with its ink line."""
        x0, y0, x1, y1 = [v * SCALE for v in box]
        e = edge * SCALE
        if edge > 0.0:
            self.draw.ellipse((x0 - e, y0 - e, x1 + e, y1 + e), fill=INK)
        self.draw.ellipse((x0, y0, x1, y1), fill=fill)

    def glaze(self, points, color, alpha, blur=0.0):
        """Lays a translucent polygon, its edge blurred or not."""
        mask = Image.new("L", self.image.size, 0)
        ImageDraw.Draw(mask).polygon(self.scaled(points), fill=alpha)
        if blur > 0.0:
            mask = mask.filter(ImageFilter.GaussianBlur(blur * SCALE))
        self.image.paste(Image.new("RGB", self.image.size, color), (0, 0), mask)

    def light(self, mask, color):
        """Adds light of a color through a mask of the large picture."""
        layer = Image.composite(Image.new("RGB", self.image.size, color), Image.new("RGB", self.image.size, (0, 0, 0)),
                                mask)
        self.image.paste(ImageChops.add(self.image, layer))


def heart(x, y, size, turn=0.0):
    """Returns the outline of a heart around a place."""
    points = []
    a = math.radians(turn)
    for i in range(40):
        t = 2.0 * math.pi * i / 40
        hx = 16.0 * math.sin(t) ** 3
        hy = -(13.0 * math.cos(t) - 5.0 * math.cos(2.0 * t) - 2.0 * math.cos(3.0 * t) - math.cos(4.0 * t))
        hx, hy = hx * size / 32.0, hy * size / 32.0
        points.append((x + hx * math.cos(a) - hy * math.sin(a), y + hx * math.sin(a) + hy * math.cos(a)))
    return points


def tinted(color, share=0.0, toward=(0, 0, 0)):
    """Returns the change of light that multiplies a picture by a color, then pulls it toward another one."""
    def grade(image):
        image = ImageChops.multiply(image, Image.new("RGB", image.size, color))
        if share > 0.0:
            image = Image.blend(image, Image.new("RGB", image.size, toward), share)
        return image
    return grade


def bolt(rng, start, end, jitter, steps=9):
    """Returns the broken line of a flash of lightning between two places."""
    points = [start]
    for i in range(1, steps):
        t = i / steps
        swing = (rng.random() - 0.5) * 2.0 * jitter * (1.0 - t * 0.6)
        points.append((start[0] + (end[0] - start[0]) * t + swing, start[1] + (end[1] - start[1]) * t))
    points.append(end)
    return points


def night_sky(top, low, clouds=None, seed=0):
    """Returns the painter of a sky of dusk or of night: two colors, and banks of cloud when a color is given."""
    def paint(scene):
        horizon = scene.camera.horizon()
        column = Image.new("RGB", (1, FULL_H))
        for y in range(FULL_H):
            column.putpixel((0, y), mix(low, top, smooth(0.0, 1.0, (horizon - y) / (FULL_H * 0.8))))
        scene.image.paste(column.resize((FULL_W, FULL_H), Image.NEAREST))
        if clouds is not None:
            rng = random.Random(seed)
            layer = Image.new("L", (FULL_W, FULL_H), 0)
            draw = ImageDraw.Draw(layer)
            for _ in range(150):
                x = rng.random() * FULL_W
                y = rng.random() ** 1.6 * FULL_H * 0.62
                r = (60.0 + 150.0 * rng.random()) * (1.2 - y / FULL_H)
                draw.ellipse((x - r * 1.9, y - r * 0.6, x + r * 1.9, y + r * 0.6), fill=255)
            soft = layer.filter(ImageFilter.GaussianBlur(14.0))
            scene.image.paste(Image.new("RGB", (FULL_W, FULL_H), clouds), (0, 0), soft)
            under = ImageChops.offset(layer, -26, -30).filter(ImageFilter.GaussianBlur(20.0)).point(lambda v: int(v * 0.5))
            scene.image.paste(Image.new("RGB", (FULL_W, FULL_H), tone(clouds, 0.22)), (0, 0),
                              ImageChops.multiply(under, soft))
        scene.draw = ImageDraw.Draw(scene.image)
    return paint


def power_pole(scene, x, y, tall=9.0):
    """Plants a wooden pole of a power line and returns the three points its wires hang from."""
    base = scene.ground(x, y)
    top = add(base, (0.0, 0.0, tall))
    shaft(scene, add(base, (0.0, 0.0, -0.3)), top, 0.2, 0.14, WOOD_DARK)
    arm = [add(top, (-1.3, 0.0, -0.6)), add(top, (1.3, 0.0, -0.6))]
    scene.tube(arm, 0.09, WOOD_DARK)
    scene.tube([add(top, (0.0, 0.0, -1.5)), add(top, (-0.9, 0.0, -0.62))], 0.04, WOOD_DARK)
    scene.tube([add(top, (0.0, 0.0, -1.5)), add(top, (0.9, 0.0, -0.62))], 0.04, WOOD_DARK)
    scene.cast([base, top], 200)
    hangs = []
    for dx, dz in ((-1.15, -0.6), (0.0, 0.0), (1.15, -0.6)):
        foot = add(top, (dx, 0.0, dz))
        scene.tube([foot, add(foot, (0.0, 0.0, 0.3))], 0.06, (150, 190, 200), bias=-0.02)
        hangs.append(add(foot, (0.0, 0.0, 0.32)))
    return hangs


def wires(scene, one, two, sag=0.9, radius=0.02):
    """Hangs the wires between two poles, each wire sagging."""
    for a, b in zip(one, two):
        points = []
        for i in range(13):
            t = i / 12.0
            p = lerp(a, b, t)
            points.append((p[0], p[1], p[2] - 4.0 * sag * t * (1.0 - t)))
        for i in range(0, 12, 2):
            scene.tube(points[i:i + 3], radius, INK, ink=False, shine=False, least=2.0, cap=False)


# ----------------------------------------------------------------------------------------------------------------------
# The pictures.

def picture_rockfall(name, seed):
    """Boulders fallen across the valley road, a barrier and its warning sign, a coach stopped behind them."""
    def middle(y):
        return 7.0 * math.sin(y / 70.0) - 9.0 * smooth(60.0, 240.0, y)

    def bench(base):
        level = base(0.0, 0.0)
        noise = Noise(seed + 7)

        def height(x, y):
            far = smooth(500.0, 1200.0, math.hypot(x, y))
            d = x - middle(y)
            steep = min(d - 4.6, 16.0 + 14.0 * noise.fbm(x / 40.0, y / 40.0, 2))
            wall = smooth(4.6, 9.0, d) * (3.0 + steep * (1.2 + 0.5 * noise.fbm(x / 30.0, y / 30.0, 2))
                                          + max(0.0, d - 4.6 - steep) * 0.42)
            fall = -smooth(4.6, 12.0, -d) * (-d - 4.6) * 0.42
            fall = max(fall, -34.0)
            bank = 0.55 * math.exp(-((abs(d) - 5.2) ** 2) / 1.6)
            chute = math.exp(-((y - 4.0 - (d - 5.0) * 0.12) ** 2) / 60.0) * smooth(5.0, 9.0, d) * -2.5
            rough = (noise.ridged(x / 26.0, y / 26.0, 3) - 0.4) * 11.0 * smooth(7.0, 16.0, d)
            near = level + wall + fall + bank + chute + rough
            return near + (base(x, y) - near) * far
        return height
    scene = stage(name, seed, (-1.2, -21.0, 4.0), (0.6, 8.0, 3.0), 42.0, slope=0.2, peaks=1500.0, away=1500.0,
                  rough=14.0, shape=bench, tree_line=260.0)
    scene.rock_slope = (0.36, 0.5)
    rng = random.Random(seed)
    ribbon(scene, middle, 4.5, (200, 214, 236), -40.0, 330.0)
    ribbon(scene, middle, 3.7, ASPHALT, -40.0, 330.0)
    ribbon(scene, middle, 0.09, (240, 196, 70), -40.0, 330.0, step=1.5, dashes=3)
    for off in (-1.9, 1.9):
        ribbon(scene, lambda y, off=off: middle(y) + off, 0.5, tone(ASPHALT, -0.12), -40.0, 330.0)
    # The dirt and the stones the slide left on the slope and on the road.
    for k in range(5):
        start = 4.0 + (rng.random() - 0.5) * 9.0
        points = [scene.ground(middle(start) + d, start + d * 0.12 + math.sin(d * 0.3 + k) * 0.8)
                  for d in range(4, 44, 3)]
        for one, two, three in zip(points, points[1:], points[2:]):
            scene.mark([one, two, three], 1.0 + rng.random() * 1.2, mix(ROCK_MID, ROCK_SHADE, rng.random() * 0.6), 150)
    for x, y, radius in ((-1.9, 2.2, 1.75), (1.5, 3.4, 1.45), (3.5, 0.8, 1.15), (0.1, -0.4, 0.95), (-3.6, -0.3, 0.75),
                         (2.2, -1.5, 0.6), (-1.2, -2.0, 0.45), (5.4, 3.5, 1.3), (-4.6, 3.0, 0.55)):
        boulder(scene, middle(y) + x, y, radius, rng.random())
    for _ in range(46):
        x = (rng.random() - 0.5) * 11.0
        y = -4.0 + rng.random() * 10.5
        boulder(scene, middle(y) + x, y, 0.1 + 0.32 * rng.random() ** 2, rng.random(), sink=0.1)
    for _ in range(40):
        d = 6.0 + rng.random() * 38.0
        y = 4.0 + d * 0.12 + (rng.random() - 0.5) * (4.0 + d * 0.25)
        boulder(scene, middle(y) + d, y, 0.2 + 0.7 * rng.random() ** 2, rng.random(), sink=0.2)
    barrier(scene, scene.ground(middle(-5.0) - 3.9, -5.6), scene.ground(middle(-5.0) + 0.1, -5.0))
    barrier(scene, scene.ground(middle(-5.0) + 0.7, -4.8), scene.ground(middle(-5.0) + 4.2, -5.7))
    warning(scene, middle(-6.0) - 4.6, -3.5, tall=3.0, size=1.5)
    bus(scene, middle(21.0) - 0.6, 21.0, -92.0)
    driver = wear(NAVY, COAL, RED, skin=1, beanie=True, goggles=None, mouth="smile")
    walker(scene, toward(scene, middle(-2.6) - 3.3, -2.2, 50.0), driver,
           hands=((0.1, 0.3, 1.66), (0.1, -0.3, 1.66)), elbows=1.4, nod=-6.0)
    noise = scene.noise
    forest(scene, lambda x, y, z: 0.85 * smooth(0.36, 0.6, noise.fbm(x / 34.0, y / 34.0, 2)), 520, 330.0, near=14.0,
           tall=(8.0, 15.0), keep=lambda x, y: x - middle(y) < -7.0 or (x - middle(y) > 70.0))
    forest(scene, scene.forest, 1500, 2200.0, near=330.0)
    return finish(scene)


def picture_classes(name, seed):
    """Children in helmets and bibs who follow their instructor down a gentle run, one behind the other."""
    scene = stage(name, seed, (-9.4, -8.6, 1.6), (-0.1, 0.5, 0.62), 41.0, slope=0.09, tree_line=110.0, peaks=900.0,
                  away=2300.0, rough=9.0)

    def path(x):
        return 1.3 * math.sin(x * 0.5 + 0.9) + x * 0.16

    def course(x):
        return math.degrees(math.atan2(path(x - 0.3) - path(x + 0.3), -0.6))
    teacher = wear(RED, NAVY, RED, yoke=None, skis=CREAM, lens=(60, 70, 110), skin=1, goggles="up", mouth="grin",
                   beanie=True)
    x = -5.2
    skier(scene, heading(scene, x, path(x), course(x) - 4.0), teacher, ski_turn=(-8.0, 8.0),
          feet=((0.0, 0.22), (0.0, -0.22)), hip=(-0.08, 0.0, 0.84), lean=8.0, twist=26.0, turn=52.0, nod=0.0,
          hands=((-0.1, 0.5, 1.56), (0.3, -0.34, 0.92)), poles=(None, "plant"), elbows=0.9, knees=0.2)
    bibs = (GOLD, SKY, LIME, ORANGE, GOLD, PINK)
    jackets = (TEAL, PINK, NAVY, VIOLET, RED, SKY)
    hats = (ORANGE, CREAM, RED, GOLD, LIME, PINK)
    trousers = ((40, 84, 170), VIOLET, (70, 84, 120), TEAL, COAL, (40, 84, 170))
    skis = (LIME, GOLD, ORANGE, SKY, PINK, RED)
    rng = random.Random(seed)
    for index, x in enumerate((-3.0, -1.0, 1.0, 3.0, 5.0, 7.0)):
        child = wear(jackets[index], trousers[index], hats[index], skis=skis[index],
                     lens=((240, 150, 40), (70, 160, 220))[index % 2], skin=(0, 2, 1, 4, 3, 0)[index],
                     size=0.6 + 0.05 * rng.random(), big=1.32, hair=(1, None, None, 2, None, 3)[index],
                     goggles=("on", "up")[index % 2], mouth=("grin", "smile")[index % 2])
        child["bib"] = bibs[index]
        wide = 0.5 + 0.12 * rng.random()
        skier(scene, heading(scene, x, path(x), course(x), lean=(rng.random() - 0.5) * 8.0), child,
              ski_turn=(-17.0, 17.0), feet=((0.0, 0.31), (0.0, -0.31)), hip=(-0.1, 0.0, 0.78), lean=14.0,
              hands=((0.22, wide, 0.98 + 0.2 * rng.random()), (0.22, -wide, 0.98 + 0.2 * rng.random())),
              poles=(None, None), elbows=0.5, knees=0.5, turn=(rng.random() - 0.5) * 30.0, nod=-4.0)
    for gap in (-0.32, 0.32):
        points = [scene.ground(-5.2 + i * 0.5, path(-5.2 + i * 0.5) + gap) for i in range(80)]
        for i in range(0, len(points) - 2, 2):
            scene.mark(points[i:i + 3], 0.26, (150, 190, 236), 150)
    glade(scene, lambda x, y: y - x * 0.16 > 11.0 + abs(x) * 0.1, count=380)
    chalet(scene, 30.0, 40.0, 250.0, 1.1, floors=2)
    return finish(scene)


def picture_race(name, seed):
    """A racer who leans around a red gate, a blue gate above, the crowd and its flags behind the net."""
    scene = stage(name, seed, (-0.9, 6.6, 1.0), (0.5, 0.0, 0.95), 40.0, slope=0.15, tree_line=90.0, peaks=900.0,
                  away=2400.0, rough=8.0)
    look = wear(GOLD, GOLD, RED, yoke=NAVY, skis=RED, lens=(70, 160, 220), skin=1, mouth="grin")
    look["bib"] = WHITE
    turn = 70.0
    frame = heading(scene, 0.0, 0.0, turn, lean=-30.0)
    body = skier(scene, frame, look, feet=((-0.12, 0.26), (0.14, -0.2)), hip=(-0.12, 0.0, 0.7), lean=30.0, bend=-18.0,
                 twist=8.0, turn=4.0, nod=-10.0, tilt=12.0, hands=((0.36, 0.52, 0.98), (0.42, -0.5, 0.7)),
                 poles=((-0.55, 0.8, 0.45), (-0.45, -0.78, 0.2)), elbows=0.9, knees=0.2, legs="over")
    a = math.radians(turn)
    forward = (math.cos(a), math.sin(a), 0.0)
    left = (-math.sin(a), math.cos(a), 0.0)
    for gap in (0.26, -0.2):
        points = []
        for i in range(60):
            d = i * 0.5
            swing = d * d * 0.03
            points.append(scene.ground(-forward[0] * d + left[0] * (gap - swing),
                                       -forward[1] * d + left[1] * (gap - swing)))
        scene.mark(points, 0.12, (140, 184, 236), 215)
    back = mul(forward, -1.0)
    start = scene.ground(left[0] * 0.36 + forward[0] * 0.3, left[1] * 0.36 + forward[1] * 0.3)
    end = scene.ground(left[0] * 0.3 + back[0] * 2.6, left[1] * 0.3 + back[1] * 2.6)
    spray(scene, (start, end), left, back, seed, body.depth + 0.5, count=420)
    across = (-1.0, 0.0, 0.0)
    gate(scene, 2.7, -0.5, RED, across, tall=1.7)
    gate(scene, 0.4, -7.5, (36, 96, 214), across, tall=1.7)
    gate(scene, 3.6, -19.0, RED, across, tall=1.7)
    rng = random.Random(seed)
    posts = [scene.ground(x, -13.5 + 0.12 * x) for x in range(-22, 23, 4)]
    net(scene, posts)
    crowd(scene, rng, posts[0], posts[-1], 34, flags=0.3)
    for index, x in enumerate((-17.0, -9.0, -1.0, 7.0, 15.0)):
        flag(scene, x, -17.0 + 0.12 * x, 5.2, (RED, GOLD, (36, 96, 214), GOLD, RED)[index], seed=index * 0.37)
    noise = scene.noise
    forest(scene, lambda x, y, z: 0.9 * smooth(0.4, 0.6, noise.fbm(x / 26.0 + 2.0, y / 26.0 + 5.0, 2)), 420, 170.0,
           near=24.0, tall=(7.0, 13.0), keep=lambda x, y: y < -24.0)
    forest(scene, scene.forest, 1400, 1700.0, near=170.0)
    return finish(scene)


def level_ground(reach=26.0, far=110.0):
    """Returns a change of a mountain that flattens it around the origin, where a village stands."""
    def change(base):
        level = base(0.0, 0.0)

        def height(x, y):
            keep = max(smooth(reach, far, x + abs(y) * 0.15), smooth(500.0, 1100.0, math.hypot(x, y)))
            return level + (base(x, y) - level) * keep
        return height
    return change


def village(scene, seed, x0=10.0, y0=26.0, rows=3, columns=4):
    """Builds the chalets of the resort beside the lift."""
    houses = random.Random(seed)
    for row in range(rows):
        for column in range(columns):
            hx = x0 + column * 20.0 + houses.random() * 5.0 + row * 7.0
            hy = y0 + row * 18.0 + houses.random() * 4.0
            chalet(scene, hx, hy, houses.choice((0.0, 90.0, 15.0, 100.0)) + houses.random() * 12.0,
                   0.95 + houses.random() * 0.3, wall=houses.choice((WOOD, WOOD_DARK, (170, 112, 62))),
                   floors=houses.choice((2, 2, 1)))


def lift(scene, places, heights, rng, fill=0.0, first=10.0, spacing=19.0, kind="express4"):
    """Builds a chairlift from its station along X: towers, ropes, chairs; fill is the share of seats taken."""
    up, down = line(scene, places, heights, 4.6)
    for x in places[1:]:
        tower(scene, (up, down), x, wheels=4)
    up.draw(scene, places[0], places[-1])
    down.draw(scene, places[0], places[-1])
    seats = CHAIRS[kind]["seats"]
    x = places[0] + first
    while x < places[-1] - 20.0:
        chair(scene, up.frame(x), kind, riders(rng, seats, fill), bar_down=fill > 0.0)
        chair(scene, down.frame(x + spacing * 0.47), kind, [None] * seats, bar_down=False)
        x += spacing
    return up, down


def picture_strike(name, seed):
    """The lift staff in red jackets, placards up, in front of their station closed by a barrier."""
    scene = stage(name, seed, (-15.5, -3.2, 1.5), (4.0, 0.6, 2.25), 42.0, slope=0.24, tree_line=120.0,
                  peaks=1300.0, away=2300.0, rough=14.0, shape=level_ground(), rise=60.0)
    rng = scene.rng
    station(scene, 9.0, 0.6)
    lift(scene, (8.0, 43.0, 97.0, 167.0, 257.0), (4.1, 10.5, 12.0, 12.0, 12.0), rng)
    barrier(scene, scene.ground(1.6, -3.6), scene.ground(1.9, 0.5), tall=1.1)
    barrier(scene, scene.ground(1.9, 0.9), scene.ground(1.6, 4.8), tall=1.1)
    # The round sign of a closed way, on its post.
    base = scene.ground(1.2, -4.9)
    top = add(base, (0.0, 0.0, 2.7))
    scene.tube([base, top], 0.05, STEEL_DARK, bias=0.1)
    scene.cast([base, top], 200)
    scene.disc(top, scene.camera.forward, 0.52, RED, bias=-0.05)
    card(scene, add(top, mul(scene.camera.forward, -0.02)), 0.7, 0.2, WHITE, ink=False, bias=-0.1)
    spots = ((-7.4, -3.1, 14.0, 0, "flat"), (-6.4, -1.7, 4.0, 2, "flat"), (-7.0, -0.2, -6.0, 1, "sad"),
             (-5.6, 1.1, -14.0, 3, "flat"))
    boards = (WHITE, GOLD, WHITE, CREAM, WHITE)
    for index, (x, y, turn, skin, mouth) in enumerate(spots):
        look = wear(RED, (NAVY, COAL)[index % 2], (NAVY, COAL, RED)[index % 3], skin=skin, beanie=index != 2,
                    goggles=None if index != 2 else "up", mouth=mouth, size=(1.0, 0.94, 1.02, 0.96, 1.0)[index],
                    hair=(None, 1, None, 2, None)[index], yoke=None)
        frame = facing(scene, x, y, turn)
        if index in (0, 1, 3, 4):
            side_hand = 1.0 if index in (0, 3) else -1.0
            hand = (0.24, side_hand * 0.3, 1.5)
            hands = (hand, (0.26, -0.12, 1.12)) if side_hand > 0 else ((0.26, 0.12, 1.12), hand)
            walker(scene, frame, look, hands=hands, elbows=0.8)
            placard(scene, reach(frame, look, *hand), boards[index], lean=(8.0, -6.0, 0.0, -10.0, 7.0)[index])
        else:
            # Arms crossed.
            walker(scene, frame, look, hands=((0.24, -0.1, 1.22), (0.25, 0.1, 1.16)), elbows=0.9)
    village(scene, seed)
    noise = scene.noise
    forest(scene, lambda x, y, z: 0.8 * smooth(0.4, 0.6, noise.fbm(x / 30.0, y / 30.0, 2)), 700, 330.0, near=30.0,
           tall=(8.0, 14.0), keep=lambda x, y: (y < -26.0 - x * 0.1 or y > 84.0 or (y > 14.0 and x > 110.0)))
    forest(scene, scene.forest, 1600, 1800.0, near=330.0)
    return finish(scene)


def tripod(scene, x, y, tall, spread=0.55, color=COAL):
    """Stands a tripod on the snow and returns the point of its head."""
    base = scene.ground(x, y)
    top = add(base, (0.0, 0.0, tall))
    for k in range(3):
        a = math.radians(90.0 + 120.0 * k)
        foot = scene.ground(x + math.cos(a) * spread, y + math.sin(a) * spread)
        scene.tube([top, foot], 0.028, color, bias=0.05, least=3.0)
        scene.cast([top, foot], 215)
    scene.ball(add(top, (0.0, 0.0, 0.03)), 0.075, STEEL_DARK, bias=0.0)
    return top


def photo_camera(scene, center, forward, size=1.0):
    """Puts a photo camera in the air: a dark body, a long lens that looks forward, a flash shoe."""
    frame = Frame(center, forward, UP, size)
    scene.box(frame, (-0.045, -0.085, -0.055), (0.045, 0.085, 0.055), COAL)
    scene.box(frame, (-0.03, -0.035, 0.055), (0.03, 0.035, 0.085), COAL, bias=-0.01)
    scene.tube([frame.at(0.045, 0.0, 0.0), frame.at(0.2, 0.0, 0.0)], 0.048 * size, (58, 64, 84), bias=-0.02, cap=False)
    scene.disc(frame.at(0.2, 0.0, 0.0), frame.forward, 0.052 * size, (130, 190, 240), bias=-0.03, steps=14)
    scene.ball(frame.at(0.0, 0.05, 0.062), 0.018 * size, RED, ink=False, shine=False, bias=-0.03)


def picture_press(name, seed):
    """A journalist on skis, a camera at the eye and a notebook in the other hand, in front of the resort."""
    scene = stage(name, seed, (-1.2, -6.2, 1.35), (1.0, 0.0, 1.02), 40.0, slope=0.2, tree_line=120.0, peaks=1300.0,
                  away=2300.0, rough=12.0, shape=level_ground(48.0, 140.0), rise=70.0)
    rng = scene.rng
    look = wear((92, 112, 72), COAL, ORANGE, yoke=CREAM, skis=SKY, lens=(240, 150, 40), skin=0, hair=0, beanie=True,
                goggles="up", mouth="smile")
    frame = toward(scene, 0.0, 0.0, -44.0)
    eye = (0.3, -0.07, 1.6)
    pad = (0.34, 0.3, 1.12)
    skier(scene, frame, look, hands=((pad[0], pad[1], pad[2] - 0.06), (eye[0], eye[1] - 0.08, eye[2] - 0.05)),
          poles=(None, None), ski_turn=(4.0, -4.0), elbows=1.0, lean=2.0, nod=0.0, hip=(0.0, 0.0, 0.96))
    photo_camera(scene, reach(frame, look, *eye), frame.forward, 1.25)
    # The notebook: a white pad with its rings, and the pencil across it.
    middle = add(reach(frame, look, *pad), (0.0, 0.0, 0.14))
    sheet_points = card(scene, middle, 0.25, 0.33, WHITE, bias=-0.3, lean=-10.0)
    for i in range(6):
        ring = lerp(sheet_points[3], sheet_points[2], (i + 0.5) / 6.0)
        scene.ball(ring, 0.016, COAL, ink=False, shine=False, bias=-0.35)
    for i in range(4):
        one = lerp(sheet_points[0], sheet_points[3], 0.22 + i * 0.17)
        two = lerp(sheet_points[1], sheet_points[2], 0.22 + i * 0.17)
        scene.tube([lerp(one, two, 0.14), lerp(one, two, 0.86 - 0.2 * (i % 2))], 0.004, (150, 176, 220), ink=False,
                   shine=False, bias=-0.34, least=2.0)
    scene.tube([lerp(sheet_points[0], sheet_points[2], 0.15), lerp(sheet_points[0], sheet_points[2], 1.15)], 0.012, GOLD,
               bias=-0.4, least=3.0)
    tracks(scene, (0.0, 0.0, 0.0), -44.0, 14.0, wave=4.0)
    # The resort the article is about.
    station(scene, 28.0, 47.0)
    up, down = line(scene, (27.0, 62.0, 116.0, 186.0, 276.0), (4.1, 10.5, 12.0, 12.0, 12.0), 4.6, y=47.0)
    for x in (62.0, 116.0, 186.0, 276.0):
        tower(scene, (up, down), x, y=47.0, wheels=4)
    up.draw(scene, 27.0, 276.0)
    down.draw(scene, 27.0, 276.0)
    x = 37.0
    while x < 248.0:
        chair(scene, up.frame(x), "express4", riders(rng, 4, 0.8))
        chair(scene, down.frame(x + 9.0), "express4", [None] * 4, bar_down=False)
        x += 19.0
    houses = random.Random(seed)
    for hx, hy, turn in ((4.0, 50.0, 100.0), (5.0, 66.0, 10.0), (15.0, 54.0, 95.0), (20.0, 72.0, 8.0),
                         (33.0, 74.0, 95.0), (-8.0, 60.0, 100.0), (48.0, 64.0, 15.0), (-10.0, 80.0, 90.0)):
        chalet(scene, hx, hy, turn + houses.random() * 10.0, 1.0 + houses.random() * 0.3,
               wall=houses.choice((WOOD, WOOD_DARK, (170, 112, 62))), floors=2)
    for sx, sy, turn, lean in ((17.0, 35.0, 200.0, 16.0), (26.0, 30.0, 170.0, -16.0), (36.0, 36.0, 190.0, 10.0)):
        skier(scene, heading(scene, sx, sy, turn, lean), anyone(rng), hip=(-0.08, 0.0, 0.76), lean=24.0,
              bend=-lean * 0.5, hands=((0.36, 0.4, 0.9), (0.36, -0.4, 0.9)),
              poles=((-0.5, 0.8, 0.7), (-0.5, -0.8, 0.7)), feet=((0.06, 0.18), (-0.06, -0.18)), knees=0.15)
    noise = scene.noise
    forest(scene, lambda x, y, z: 0.8 * smooth(0.4, 0.6, noise.fbm(x / 30.0, y / 30.0, 2)), 600, 330.0, near=30.0,
           tall=(8.0, 14.0), keep=lambda x, y: y > 96.0 or (x < -22.0 and y > 30.0) or (y > 60.0 and x > 110.0))
    forest(scene, scene.forest, 1600, 1800.0, near=330.0)
    return finish(scene)


def picture_film(name, seed):
    """A film camera on its tripod in the snow, a blank clapperboard held up, and an actor who poses on skis."""
    scene = stage(name, seed, (-0.2, -9.0, 1.5), (0.0, 0.0, 1.1), 40.0, slope=0.08, tree_line=110.0, peaks=880.0,
                  away=2300.0, rough=10.0)
    # The camera: a body, two reels, a lens in its hood, a handle; it looks at the actor.
    actor_place = (0.1, 0.9)
    head_point = tripod(scene, -1.6, -2.4, 1.3)
    aim = unit((actor_place[0] + 1.6, actor_place[1] + 2.4, 0.0))
    box = Frame(add(head_point, (0.0, 0.0, 0.1)), aim, UP)
    dark = (52, 58, 80)
    scene.box(box, (-0.36, -0.14, 0.0), (0.3, 0.14, 0.42), dark, top=tone(dark, 0.25))
    for f, radius in ((-0.2, 0.25), (0.2, 0.21)):
        hub = box.at(f, 0.0, 0.42 + radius - 0.02)
        for s in (-0.06, 0.06):
            scene.disc(add(hub, mul(box.left, s)), box.left, radius, COAL, bias=-0.02 + abs(s) * 0.0)
        scene.disc(add(hub, mul(box.left, -0.075)), box.left, radius * 0.3, STEEL, ink=False, bias=-0.3, steps=12)
        scene.disc(add(hub, mul(box.left, 0.075)), box.left, radius * 0.3, STEEL, ink=False, bias=-0.3, steps=12)
    scene.tube([box.at(0.3, 0.0, 0.2), box.at(0.52, 0.0, 0.2)], 0.085, COAL, cap=False)
    hood = Frame(box.at(0.52, 0.0, 0.2), aim, UP)
    scene.box(hood, (0.0, -0.17, -0.13), (0.22, 0.17, 0.13), INK, bias=-0.05)
    scene.disc(box.at(0.75, 0.0, 0.2), aim, 0.075, (130, 190, 240), bias=-0.3, steps=14)
    scene.box(box, (-0.52, -0.05, 0.14), (-0.36, 0.05, 0.3), STEEL_DARK)
    scene.tube([box.at(-0.3, -0.16, 0.06), box.at(-0.62, -0.3, -0.2)], 0.02, STEEL_DARK, least=3.0)
    scene.ball(box.at(-0.62, -0.3, -0.2), 0.04, RED)
    scene.box(box, (-0.1, -0.15, 0.1), (0.2, -0.14, 0.3), GOLD, bias=-0.3, ink=False)
    scene.cast_blob(box.at(0.0, 0.0, 0.3), 0.42, 225)
    # The actor: a scarf in the wind, a hand on the hip, a pole raised.
    star = wear(GOLD, CREAM, RED, yoke=CREAM, skis=RED, lens=(60, 70, 110), skin=0, hair=3, goggles="up", mouth="grin")
    pose = facing(scene, actor_place[0], actor_place[1], -16.0)
    skier(scene, pose, star, ski_turn=(10.0, -4.0), tilt=6.0, bend=3.0, turn=10.0,
          hands=((0.12, 0.5, 1.72), (0.1, -0.32, 0.98)), poles=((0.2, 0.9, 2.6), "plant"), elbows=1.1)
    neck = reach(pose, star, 0.02, 0.0, 1.5)
    right = scene.camera.right
    for wave, color in ((0.0, RED), (0.16, tone(RED, -0.2))):
        scene.tube([along(neck, (right, 0.07 * i), (UP, 0.05 * math.sin(i * 0.9 + wave * 9.0) * i / 6.0 - wave * i / 10.0))
                    for i in range(11)], 0.036, color, bias=0.3 if wave else -0.3)
    tracks(scene, (actor_place[0], actor_place[1], 0.0), -70.0, 16.0, wave=-5.0)
    # The clapperboard, held up beside the actor by an assistant.
    helper = wear(TEAL, COAL, NAVY, yoke=None, skin=3, beanie=True, goggles=None, mouth="grin", size=0.97)
    spot = facing(scene, 1.8, -2.0, 16.0)
    grip = (0.16, -0.52, 1.12)
    walker(scene, spot, helper, hands=(None, grip), elbows=1.0, turn=24.0)
    slate = add(reach(spot, helper, *grip), (0.0, 0.0, 0.06))
    slate = along(slate, (right, -0.2))
    corners = card(scene, slate, 0.62, 0.46, (40, 44, 60), bias=-0.4)
    card(scene, slate, 0.54, 0.38, (58, 64, 84), bias=-0.42, ink=False)
    for level in (0.34, 0.62):
        scene.tube([lerp(lerp(corners[0], corners[3], level), lerp(corners[1], corners[2], level), 0.1),
                    lerp(lerp(corners[0], corners[3], level), lerp(corners[1], corners[2], level), 0.9)], 0.006,
                   (150, 158, 176), ink=False, shine=False, bias=-0.44, least=2.0)
    for lift_up, swing in ((0.02, 0.0), (0.02, 20.0)):
        a = math.radians(swing)
        along_bar = add(mul(right, math.cos(a)), mul(UP, math.sin(a)))
        across_bar = add(mul(right, -math.sin(a)), mul(UP, math.cos(a)))
        start = add(corners[3], (0.0, 0.0, lift_up + (0.1 if swing else 0.0)))
        for i in range(6):
            one = along(start, (along_bar, 0.62 * i / 6.0))
            two = along(start, (along_bar, 0.62 * (i + 1) / 6.0))
            scene.plate([one, two, along(two, (across_bar, 0.1)), along(one, (across_bar, 0.1))],
                        (WHITE, (40, 44, 60))[i % 2], ink=False, bias=-0.46 - (0.02 if swing else 0.0), lit=False)
        scene.plate([start, along(start, (along_bar, 0.62)), along(start, (along_bar, 0.62), (across_bar, 0.1)),
                     along(start, (across_bar, 0.1))], INK, bias=-0.45 - (0.02 if swing else 0.0), lit=False)
    # A reflector on its stand, that throws the sun back on the actor.
    top = tripod(scene, -1.5, 4.4, 1.9, spread=0.5, color=STEEL_DARK)
    scene.disc(add(top, (0.0, 0.0, 0.55)), unit((0.6, -0.75, 0.2)), 0.62, WHITE, bias=-0.1)
    scene.disc(add(top, (0.02, -0.03, 0.55)), unit((0.6, -0.75, 0.2)), 0.52, (252, 226, 130), bias=-0.15, ink=False)
    scene.cast_blob(add(top, (0.0, 0.0, 0.55)), 0.5, 215)
    glade(scene, lambda x, y: y > 15.0 and abs(x - 2.0 - y * 0.1) > 9.0 + y * 0.12, count=380)
    return finish(scene)


def local(frame, look, point):
    """Returns a point of the scene in the frame of somebody, as the place of a hand is given."""
    k = frame.size * look["size"]
    d = mul(sub(point, frame.origin), 1.0 / k)
    return (dot(d, frame.forward), dot(d, frame.left), dot(d, frame.up))


def coin(scene, center, radius, bias=0.0):
    """Shows a gold coin to the camera."""
    axis = scene.camera.forward
    scene.disc(center, axis, radius, (214, 150, 30), bias=bias)
    scene.disc(add(center, mul(axis, -0.004)), axis, radius * 0.8, GOLD, bias=bias - 0.02, ink=False)
    scene.disc(along(center, (axis, -0.008), (scene.camera.right, -radius * 0.2), (UP, radius * 0.22)), axis,
               radius * 0.34, (255, 232, 140), bias=bias - 0.04, ink=False, steps=10)


def town_hall(scene, x, y):
    """Builds the town hall: a pale front with a porch of columns under a pediment, a clock turret, two pennants."""
    frame = Frame(scene.ground(x, y), (1.0, 0.0, 0.0))
    lx, ly, tall = 8.0, 4.0, 6.6
    wall = (240, 226, 196)
    pane = (52, 66, 96)
    front = -ly - 0.04
    scene.box(frame, (-lx - 0.4, -ly - 0.4, -0.5), (lx + 0.4, ly + 0.4, 0.7), (196, 190, 184), bias=0.3)
    scene.box(frame, (-lx, -ly, 0.7), (lx, ly, tall), wall, bias=0.2)
    for level in (1.5, 4.1):
        for wx in (-6.4, -4.6, 4.6, 6.4):
            side(scene, frame, "l", front, (wx - 0.6, level), (wx + 0.6, level + 1.6), (250, 246, 236), bias=-0.2)
            side(scene, frame, "l", front - 0.01, (wx - 0.42, level + 0.18), (wx + 0.42, level + 1.42), pane, bias=-0.25,
                 ink=False)
            for shutter in (-0.86, 0.86):
                side(scene, frame, "l", front, (wx + shutter - 0.2, level), (wx + shutter + 0.2, level + 1.6),
                     (150, 44, 50), bias=-0.22, ink=False)
    # The roof and its snow.
    for sign in (-1.0, 1.0):
        slope = [frame.at(-lx - 0.6, sign * (ly + 0.8), tall - 0.2), frame.at(lx + 0.6, sign * (ly + 0.8), tall - 0.2),
                 frame.at(lx - 2.0, 0.0, tall + 2.6), frame.at(-lx + 2.0, 0.0, tall + 2.6)]
        scene.plate(slope, SNOW_LIGHT, ink=False, bias=-0.3)
        if sign < 0:
            scene.plate([slope[0], slope[1], add(slope[1], (0.0, 0.0, -0.45)), add(slope[0], (0.0, 0.0, -0.45))],
                        mix(SNOW_SHADE, SNOW_SOFT, 0.45), ink=False, bias=-0.35, lit=False)
    for sign in (-1.0, 1.0):
        scene.plate([frame.at(sign * (lx + 0.6), -ly - 0.8, tall - 0.2), frame.at(sign * (lx + 0.6), ly + 0.8, tall - 0.2),
                     frame.at(sign * (lx - 2.0), 0.0, tall + 2.6)], mix(SNOW_SHADE, SNOW_SOFT, 0.7 if sign < 0 else 0.3),
                    ink=False, bias=-0.3, lit=False)
    # The porch: steps, four columns, a pediment, the door.
    porch = frame.moved(0.0, -ly - 1.3, 0.0)
    for step, rise in ((1.9, 0.0), (1.5, 0.24), (1.1, 0.48)):
        scene.box(porch, (-3.6, -step, rise - 0.5 if rise == 0.0 else rise), (3.6, 1.3, rise + 0.24), (214, 210, 204),
                  bias=0.1 - rise * 0.1)
    side(scene, frame, "l", front, (-1.1, 0.72), (1.1, 3.9), NAVY, bias=-0.2)
    side(scene, frame, "l", front - 0.01, (-0.04, 0.72), (0.04, 3.9), GOLD, bias=-0.25, ink=False)
    for cx in (-3.0, -1.6, 1.6, 3.0):
        shaft(scene, porch.at(cx, -0.6, 0.72), porch.at(cx, -0.6, 4.7), 0.27, 0.23, (250, 246, 236), bias=-0.4)
    scene.box(porch, (-3.6, -1.0, 4.7), (3.6, 1.3, 5.3), (250, 246, 236), bias=-0.45)
    scene.plate([porch.at(-3.9, -1.02, 5.3), porch.at(3.9, -1.02, 5.3), porch.at(0.0, -1.02, 7.3)], wall, bias=-0.5,
                lit=False)
    scene.plate([porch.at(-4.2, -1.04, 5.3), porch.at(-3.9, -1.04, 5.3), porch.at(0.0, -1.04, 7.3),
                 porch.at(3.9, -1.04, 5.3), porch.at(4.2, -1.04, 5.3), porch.at(0.0, -1.04, 7.75)], SNOW_LIGHT,
                bias=-0.55, lit=False, ink=False)
    scene.disc(porch.at(0.0, -1.06, 6.05), frame.left, 0.42, GOLD, bias=-0.6, steps=16)
    # The turret and its clock, without figures.
    turret = frame.moved(0.0, 0.0, tall + 2.2)
    scene.box(turret, (-1.1, -1.1, 0.0), (1.1, 1.1, 2.6), wall, bias=-0.7)
    apex = turret.at(0.0, 0.0, 4.2)
    for a, b, shade_of in (((-1.4, -1.4), (1.4, -1.4), 0.0), ((1.4, -1.4), (1.4, 1.4), 0.5), ((-1.4, -1.4), (-1.4, 1.4), 0.0)):
        scene.plate([turret.at(a[0], a[1], 2.6), turret.at(b[0], b[1], 2.6), apex],
                    mix(SNOW_LIGHT, SNOW_SHADE, shade_of), bias=-0.75, lit=False, ink=False)
    face_center = turret.at(0.0, -1.13, 1.45)
    scene.disc(face_center, frame.left, 0.8, NAVY, bias=-0.8, steps=20)
    scene.disc(add(face_center, mul(frame.left, -0.02)), frame.left, 0.64, WHITE, bias=-0.85, ink=False, steps=20)
    hub = add(face_center, mul(frame.left, -0.04))
    scene.tube([hub, add(hub, (0.0, 0.0, 0.5))], 0.04, INK, ink=False, shine=False, bias=-0.9, least=3.0)
    scene.tube([hub, add(hub, (0.3, 0.0, 0.14))], 0.05, INK, ink=False, shine=False, bias=-0.9, least=3.0)
    scene.tube([apex, add(apex, (0.0, 0.0, 1.1))], 0.05, GOLD, bias=-0.9)
    scene.ball(add(apex, (0.0, 0.0, 1.15)), 0.16, GOLD, bias=-0.9)
    for sign, color in ((-1.0, RED), (1.0, GOLD)):
        mast = porch.at(sign * 4.9, -0.2, 0.0)
        flag(scene, mast[0], mast[1], 6.4, color, wide=2.3, seed=0.4 + sign * 0.2)
    scene.cast([frame.at(-lx, -ly, 0.0), frame.at(lx, -ly, 0.0), frame.at(lx, ly, tall), frame.at(-lx, ly, tall)])
    scene.cast([frame.at(-lx, -ly, 0.0), frame.at(lx, -ly, 0.0), frame.at(lx, -ly, tall), frame.at(-lx, -ly, tall)])


def picture_grant(name, seed):
    """An official of the town hall hands over a large sealed envelope full of coins, the mountain behind."""
    scene = stage(name, seed, (0.3, -7.5, 1.15), (0.0, 0.0, 1.36), 40.0, slope=0.2, tree_line=120.0, peaks=1300.0,
                  away=2300.0, rough=12.0, shape=level_ground(40.0, 130.0), rise=70.0)
    right = scene.camera.right
    middle = add(scene.ground(0.0, -0.42), (0.0, 0.0, 1.24))
    official = wear(NAVY, COAL, COAL, yoke=None, skin=1, goggles=None, mouth="grin", gloves=CREAM)
    manager = wear(RED, NAVY, RED, yoke=CREAM, skin=0, hair=1, beanie=True, goggles=None, mouth="grin", size=0.95)
    giver = toward(scene, -0.86, 0.0, -24.0)
    taker = toward(scene, 0.86, 0.0, 204.0)
    walker(scene, giver, official, hands=((0.34, 0.36, 1.12), local(giver, official, along(middle, (right, -0.36)))),
           elbows=0.8, lean=6.0, turn=-8.0)
    walker(scene, taker, manager,
           hands=(local(taker, manager, along(middle, (right, 0.36), (UP, -0.06))), (0.0, -0.56, 1.6)), elbows=0.9,
           lean=5.0, turn=8.0)
    # The top hat and the gold chain of the official.
    crown = reach(giver, official, 0.03, 0.0, 1.77)
    scene.disc(crown, UP, 0.2, COAL, bias=-0.3)
    scene.tube([add(crown, (0.0, 0.0, 0.02)), add(crown, (0.0, 0.0, 0.26))], 0.125, COAL, bias=-0.35, cap=False)
    scene.tube([add(crown, (0.0, 0.0, 0.03)), add(crown, (0.0, 0.0, 0.08))], 0.128, GOLD, bias=-0.4, cap=False,
               ink=False, shine=False)
    scene.disc(add(crown, (0.0, 0.0, 0.28)), UP, 0.125, tone(COAL, 0.15), bias=-0.45)
    # The envelope, its flap, its wax seal, and the coins that come out of it.
    corners = card(scene, middle, 0.84, 0.56, (252, 242, 214), bias=-0.6)
    tip = lerp(lerp(corners[0], corners[1], 0.5), lerp(corners[2], corners[3], 0.5), 0.42)
    scene.plate([corners[3], corners[2], tip], (238, 222, 184), bias=-0.65, lit=False)
    scene.tube([corners[0], lerp(corners[0], tip, 0.72)], 0.004, (200, 180, 140), ink=False, shine=False, bias=-0.62,
               least=2.0)
    scene.tube([corners[1], lerp(corners[1], tip, 0.72)], 0.004, (200, 180, 140), ink=False, shine=False, bias=-0.62,
               least=2.0)
    scene.disc(add(tip, mul(scene.camera.forward, -0.01)), scene.camera.forward, 0.1, RED, bias=-0.7, steps=14)
    scene.disc(add(tip, mul(scene.camera.forward, -0.02)), scene.camera.forward, 0.055, tone(RED, 0.3), bias=-0.72,
               ink=False, steps=10)
    top = lerp(corners[2], corners[3], 0.5)
    for dx, dz, radius in ((-0.26, 0.1, 0.1), (-0.08, 0.2, 0.11), (0.14, 0.14, 0.1), (0.3, 0.3, 0.09),
                           (-0.2, 0.42, 0.09), (0.06, 0.5, 0.1), (0.26, 0.66, 0.08), (-0.06, 0.78, 0.08)):
        coin(scene, along(top, (right, dx), (UP, dz), (scene.camera.forward, 0.05)), radius, bias=-0.3 - dz * 0.1)
    town_hall(scene, -5.0, 38.0)
    houses = random.Random(seed)
    for hx, hy, turn in ((16.0, 44.0, 95.0), (30.0, 56.0, 10.0), (-26.0, 50.0, 95.0), (44.0, 46.0, 100.0)):
        chalet(scene, hx, hy, turn + houses.random() * 10.0, 1.0 + houses.random() * 0.2,
               wall=houses.choice((WOOD, WOOD_DARK, (170, 112, 62))), floors=2)
    noise = scene.noise
    forest(scene, lambda x, y, z: 0.8 * smooth(0.4, 0.6, noise.fbm(x / 30.0, y / 30.0, 2)), 500, 330.0, near=30.0,
           tall=(8.0, 14.0), keep=lambda x, y: y > 60.0 or abs(x + 4.0) > 44.0)
    forest(scene, scene.forest, 1600, 1800.0, near=330.0)
    return finish(scene)


def picture_power_cut(name, seed):
    """A chairlift stopped at dusk under the storm, its riders in the air, dark houses, lightning on a power line."""
    scene = stage(name, seed, (13.5, -6.0, 6.4), (0.0, 1.6, 7.7), 46.0, slope=0.24, tree_line=120.0, peaks=1300.0,
                  away=2300.0, rough=14.0, shape=level_ground(), rise=60.0,
                  sky=night_sky((40, 44, 96), (226, 150, 130), clouds=(126, 120, 168), seed=seed))
    rng = scene.rng
    places = (-70.0, -22.0, 30.0, 92.0, 166.0, 256.0)
    up, down = line(scene, places, (9.5, 9.5, 10.5, 12.0, 12.0, 12.0), 4.6)
    for x in places[2:]:
        tower(scene, (up, down), x, wheels=4)
    up.draw(scene, -40.0, places[-1])
    down.draw(scene, -40.0, places[-1])
    x = 3.0
    while x < 240.0:
        hang = up.frame(x)
        chair(scene, Frame(hang.origin, rotate(hang.forward, hang.left, 5.0 if x < 10.0 else 0.0), UP), "express4",
              riders(rng, 4, 1.0 if x < 10.0 else 0.8))
        chair(scene, down.frame(x + 9.0), "express4", [None] * 4, bar_down=False)
        x += 19.0
    houses = random.Random(seed)
    for hx, hy, turn in ((-64.0, 32.0, 96.0), (-82.0, 10.0, 12.0), (-76.0, 56.0, 100.0), (-104.0, 30.0, 96.0),
                         (-66.0, -18.0, 8.0), (-96.0, -12.0, 10.0), (-120.0, 4.0, 100.0), (-124.0, 56.0, 10.0),
                         (-92.0, 80.0, 96.0), (-118.0, -40.0, 100.0), (-60.0, 78.0, 10.0)):
        chalet(scene, hx, hy, turn + houses.random() * 10.0, 1.0 + houses.random() * 0.3,
               wall=houses.choice((WOOD, WOOD_DARK, (170, 112, 62))), floors=2)
    poles = [power_pole(scene, px, py) for px, py in ((-40.0, 62.0), (-43.0, 34.0), (-46.0, 6.0), (-49.0, -22.0), (-52.0, -50.0))]
    for one, two in zip(poles, poles[1:]):
        wires(scene, one, two)
        noise = scene.noise
    forest(scene, lambda x, y, z: 0.8 * smooth(0.4, 0.6, noise.fbm(x / 30.0, y / 30.0, 2)), 700, 330.0, near=30.0,
           tall=(8.0, 14.0), keep=lambda x, y: x < -40.0 and (abs(y - 20.0) > 84.0 or x < -140.0))
    forest(scene, scene.forest, 1600, 1800.0, near=330.0)
    strike = scene.camera.project(poles[1][1])

    def over(scene):
        brush = Brush(scene.image)
        rng = random.Random(seed + 5)
        end = (strike[0] / SCALE, strike[1] / SCALE)
        main = bolt(rng, (end[0] + 40.0, -6.0), end, 20.0, 10)
        branches = [bolt(rng, main[3], (main[3][0] - 70.0, main[3][1] + 70.0), 10.0, 5),
                    bolt(rng, main[6], (main[6][0] + 54.0, main[6][1] + 56.0), 8.0, 4)]
        glow = Image.new("L", scene.image.size, 0)
        draw = ImageDraw.Draw(glow)
        draw.line(Brush.scaled(main), fill=255, width=18 * SCALE, joint="curve")
        for branch in branches:
            draw.line(Brush.scaled(branch), fill=200, width=8 * SCALE, joint="curve")
        draw.ellipse((strike[0] - 150, strike[1] - 150, strike[0] + 150, strike[1] + 150), fill=255)
        draw.ellipse((main[0][0] * SCALE - 900, -260, main[0][0] * SCALE + 900, 150), fill=170)
        brush.light(glow.filter(ImageFilter.GaussianBlur(40.0)).point(lambda v: int(v * 0.75)), (150, 160, 255))
        brush.draw = ImageDraw.Draw(brush.image)
        brush.line(main, 5.0, (214, 222, 255))
        brush.line(main, 2.6, WHITE)
        for branch in branches:
            brush.line(branch, 2.4, (214, 222, 255))
            brush.line(branch, 1.1, WHITE)
        # The sparks on the pole.
        for k in range(12):
            a = rng.random() * 6.3
            r0 = 5.0 + rng.random() * 4.0
            r1 = r0 + 6.0 + rng.random() * 12.0
            brush.line([(end[0] + math.cos(a) * r0, end[1] + math.sin(a) * r0),
                        (end[0] + math.cos(a) * r1, end[1] + math.sin(a) * r1)], 1.5, (255, 236, 150))
        brush.oval((end[0] - 6.0, end[1] - 6.0, end[0] + 6.0, end[1] + 6.0), WHITE, edge=0.0)
    return finish(scene, grade=tinted((168, 160, 214), 0.1, (60, 40, 110)), over=over)


def picture_avalanche(name, seed):
    """A slab of snow broken off a steep face, its cloud of powder running down toward tiny firs."""
    def face(base):
        noise = Noise(seed + 3)

        def height(x, y):
            gully = -26.0 * math.exp(-(y / 110.0) ** 2) * smooth(60.0, 200.0, x) * smooth(520.0, 380.0, x)
            crags = smooth(360.0, 470.0, x + noise.fbm(y / 90.0, 2.0, 2) * 80.0) * 60.0 * noise.ridged(x / 160.0, y / 160.0, 3)
            return base(x, y) + gully + crags
        return height
    scene = stage(name, seed, (-150.0, -215.0, 46.0), (150.0, -8.0, 140.0), 44.0, step=1.004, slope=0.86, rise=520.0, peaks=900.0,
                  away=2600.0, rough=16.0, tree_line=64.0, shape=face)
    scene.rock_slope = (0.5, 0.68)
    cam = scene.camera
    rng = random.Random(seed)
    noise = scene.noise

    def crown(y):
        return 318.0 + 16.0 * math.sin(y / 23.0) + 9.0 * math.sin(y / 7.0 + 1.0) - (y / 30.0) ** 2

    def spot(x, y, lift_up=0.25):
        return cam.project(add(scene.ground(x, y), (0.0, 0.0, lift_up)))[:2]
    wide = (-92.0, 84.0)
    draw = scene.draw
    # The bed the slab left: rougher and bluer snow, streaked along the fall line, between two flanks.
    bed = Image.new("L", (FULL_W, FULL_H), 0)
    bed_draw = ImageDraw.Draw(bed)
    outline = [spot(crown(y), y) for y in range(int(wide[0]), int(wide[1]) + 1, 4)]
    low = [spot(120.0 + 12.0 * math.sin(y / 17.0), y * 0.8) for y in range(int(wide[1]), int(wide[0]) - 1, -4)]
    bed_draw.polygon(outline + low, fill=150)
    scene.image.paste(Image.new("RGB", (FULL_W, FULL_H), (170, 204, 242)), (0, 0), bed.filter(ImageFilter.GaussianBlur(3.0)))
    scene.draw = draw = ImageDraw.Draw(scene.image)
    for _ in range(150):
        y = wide[0] + (wide[1] - wide[0]) * rng.random()
        x0 = crown(y) - 8.0 - rng.random() * 120.0
        length = 14.0 + rng.random() * 50.0
        path = [spot(x0 - length * t, y * (1.0 - 0.0006 * (crown(y) - x0 + length * t))) for t in (0.0, 0.5, 1.0)]
        draw.line(path, fill=mix(SNOW_SHADE, SNOW_SOFT, rng.random()), width=2 + int(rng.random() * 4))
    # The wall of the fracture, in the shade, and the line of its lip.
    for y in range(int(wide[0]), int(wide[1]), 2):
        thick = 7.0 + 3.0 * noise.at(y / 9.0, 3.0)
        a, b = crown(y), crown(y + 2)
        draw.polygon([spot(a, y), spot(b, y + 2), spot(b - thick, y + 2), spot(a - thick, y)], fill=SNOW_DEEP)
        draw.polygon([spot(a - thick * 0.55, y), spot(b - thick * 0.55, y + 2), spot(b - thick, y + 2), spot(a - thick, y)],
                     fill=mix(SNOW_DEEP, NAVY, 0.4))
    lip = [spot(crown(y), y) for y in range(int(wide[0]), int(wide[1]) + 1, 2)]
    draw.line(lip, fill=mix(NAVY, INK, 0.3), width=4, joint="curve")
    for end, sign in ((wide[0], -1.0), (wide[1], 1.0)):
        flank = [spot(crown(end) - d, end * (1.0 - 0.0006 * d) + sign * 3.0 * math.sin(d / 9.0)) for d in range(0, 150, 6)]
        draw.line(flank, fill=SNOW_DEEP, width=7, joint="curve")
        draw.line(flank, fill=mix(NAVY, INK, 0.3), width=2, joint="curve")
    # The blocks of the broken slab.
    for _ in range(90):
        y = wide[0] + 6.0 + (wide[1] - wide[0] - 12.0) * rng.random()
        x = crown(y) - 12.0 - rng.random() ** 1.5 * 90.0
        size = 2.5 + rng.random() * 4.5
        px, py = spot(x, y)
        s = size * cam.focal / cam.project(scene.ground(x, y))[2]
        turn = rng.random() * 0.8 - 0.4
        block = [(px + math.cos(a + turn) * s * r, py + math.sin(a + turn) * s * r * 0.7)
                 for a, r in ((0.0, 1.0), (1.3, 0.8), (2.6, 1.0), (3.6, 0.7), (4.9, 0.9))]
        draw.polygon(block, fill=SNOW_SHADE)
        draw.polygon([(x0 - s * 0.22, y0 - s * 0.22) for x0, y0 in block], fill=SNOW_LIGHT)
    # The cloud: puffs that swell toward its front, painted from the back to the front.
    puffs = []
    for _ in range(1100):
        t = rng.random() ** 0.8
        x = 236.0 - 178.0 * t
        spread = 26.0 + 54.0 * t
        y = (rng.random() + rng.random() - 1.0) * spread - 6.0
        edge = 1.0 - abs(y + 6.0) / spread
        tall = (4.0 + 44.0 * t ** 1.3) * rng.random() * (0.35 + 0.65 * edge)
        radius = (2.0 + 9.5 * t) * (0.5 + 0.9 * rng.random() ** 1.5)
        px, py, depth = cam.project(add(scene.ground(x, y), (0.0, 0.0, tall + radius * 0.5)))
        puffs.append((depth, px, py, radius * cam.focal / depth, rng.random()))
    puffs.sort(reverse=True)

    def cloud():
        layer = Image.new("RGBA", (FULL_W, FULL_H), (0, 0, 0, 0))
        paint = ImageDraw.Draw(layer)
        halo = Image.new("L", (FULL_W, FULL_H), 0)
        halo_draw = ImageDraw.Draw(halo)
        for _, px, py, r, _ in puffs:
            halo_draw.ellipse((px - r * 1.35, py - r * 1.25, px + r * 1.35, py + r * 1.25), fill=255)
        scene.image.paste(Image.new("RGB", (FULL_W, FULL_H), (226, 238, 252)), (0, 0),
                          halo.filter(ImageFilter.GaussianBlur(16.0)).point(lambda v: int(v * 0.8)))
        for _, px, py, r, roll in puffs:
            paint.ellipse((px - r, py - r, px + r, py + r), fill=mix((120, 166, 226), (164, 198, 240), roll) + (255,))
            paint.ellipse((px - r * 1.02, py - r * 1.05, px + r * 0.72, py + r * 0.62), fill=(208, 226, 248, 255))
            paint.ellipse((px - r * 0.96, py - r * 1.0, px + r * 0.36, py + r * 0.22), fill=(255, 255, 255, 255))
        layer = layer.filter(ImageFilter.GaussianBlur(1.6))
        scene.image.paste(layer, (0, 0), layer)
        scene.draw = ImageDraw.Draw(scene.image)
    scene.add(cam.project(scene.ground(70.0, 0.0))[2], cloud)
    forest(scene, lambda x, y, z: smooth(74.0, 30.0, z + (noise.at(x / 40.0, y / 40.0) - 0.5) * 40.0), 2600, 520.0,
           near=20.0, tall=(9.0, 16.0))
    return finish(scene)


def pylon(scene, x, y, tall, turn, color=(74, 86, 104)):
    """Raises the lattice pylon of a power line, its arms across a direction; returns where its wires hang."""
    a = math.radians(turn)
    frame = Frame(scene.ground(x, y), (math.cos(a), math.sin(a), 0.0))
    levels = [(0.0, 3.3), (0.22, 2.3), (0.42, 1.5), (0.6, 0.95), (0.76, 0.8), (0.9, 0.65), (1.0, 0.3)]
    corners = ((1.0, 1.0), (1.0, -1.0), (-1.0, -1.0), (-1.0, 1.0))
    rings = [[frame.at(cx * half, cy * half, t * tall) for cx, cy in corners] for t, half in levels]
    width = 0.11
    for k in range(4):
        scene.tube([ring[k] for ring in rings], width, color, least=3.0)
        scene.cast([rings[0][k], rings[-1][k]], 190)
    for low, high in zip(rings, rings[1:]):
        for k in range(4):
            n = (k + 1) % 4
            scene.tube([low[k], high[n]], width * 0.55, color, ink=False, shine=False, least=2.0)
            scene.tube([low[n], high[k]], width * 0.55, color, ink=False, shine=False, least=2.0)
            scene.tube([high[k], high[n]], width * 0.55, color, ink=False, shine=False, least=2.0)
    hangs = []
    for t, reach_out in ((0.62, 6.6), (0.78, 5.4), (0.92, 4.2)):
        z = t * tall
        for sign in (-1.0, 1.0):
            tip = frame.at(0.0, sign * reach_out, z + 0.2)
            scene.tube([frame.at(0.0, sign * 0.6, z + 0.9), tip], width * 0.8, color, least=2.4)
            scene.tube([frame.at(0.0, sign * 0.6, z - 0.2), tip], width * 0.8, color, least=2.4)
            scene.tube([frame.at(0.0, sign * reach_out * 0.5, z + 0.55), frame.at(0.0, sign * reach_out * 0.5, z)],
                       width * 0.5, color, ink=False, shine=False, least=2.0)
            hang = add(tip, (0.0, 0.0, -1.5))
            scene.tube([tip, hang], 0.1, (150, 196, 206), bias=-0.02, least=3.0)
            hangs.append(hang)
    scene.cast([rings[0][0], rings[0][2], rings[-1][0]], 150)
    return hangs


def coin_stack(brush, x, base, count, wide=27.0, flat=9.0, thick=8.5):
    """Piles coins seen from a little above; returns the height of the top of the pile."""
    for index in range(count):
        y = base - index * thick
        shift = (0.0, 1.6, -1.2, 0.8, -1.8, 1.0, -0.6, 1.4)[index % 8]
        cx = x + shift
        brush.oval((cx - wide, y - flat, cx + wide, y + flat), (196, 132, 26))
        brush.poly([(cx - wide, y - thick), (cx + wide, y - thick), (cx + wide, y), (cx - wide, y)], (196, 132, 26))
        brush.draw.rectangle(((cx - wide) * SCALE, (y - thick) * SCALE, (cx + wide) * SCALE, y * SCALE), fill=(214, 150, 30))
        brush.draw.rectangle(((cx - wide) * SCALE, (y - thick) * SCALE, (cx - wide * 0.3) * SCALE, y * SCALE),
                             fill=(236, 178, 44))
        brush.oval((cx - wide, y - thick - flat, cx + wide, y - thick + flat), GOLD)
        brush.oval((cx - wide * 0.72, y - thick - flat * 0.7, cx + wide * 0.72, y - thick + flat * 0.7), (255, 220, 110),
                   edge=0.0)
        brush.oval((cx - wide * 0.72, y - thick - flat * 0.52, cx + wide * 0.6, y - thick + flat * 0.7), GOLD, edge=0.0)
    return base - count * thick


def picture_energy(name, seed):
    """A pylon of the power line before the mountain and its lifts, and piles of coins that grow under a rising arrow."""
    scene = stage(name, seed, (2.0, -56.0, 3.0), (5.0, 0.0, 9.2), 40.0, slope=0.26, tree_line=130.0, peaks=1400.0,
                  away=2300.0, rough=14.0, shape=level_ground(30.0, 120.0), rise=90.0)
    rng = scene.rng
    hangs = pylon(scene, -7.5, 0.0, 18.5, 97.0)
    far = pylon(scene, 16.0, 170.0, 18.5, 97.0)
    wires(scene, hangs, far, sag=7.0, radius=0.035)
    wires(scene, hangs, [add(p, (-6.0, -48.0, 0.5)) for p in hangs], sag=1.2, radius=0.035)
    wires(scene, far, [add(p, (24.0, 170.0, 30.0)) for p in far], sag=7.0, radius=0.035)
    station(scene, 6.0, 40.0)
    up, down = line(scene, (5.0, 40.0, 94.0, 164.0, 254.0), (4.1, 10.5, 12.0, 12.0, 12.0), 4.6, y=40.0)
    for x in (40.0, 94.0, 164.0, 254.0):
        tower(scene, (up, down), x, y=40.0, wheels=4)
    up.draw(scene, 5.0, 254.0)
    down.draw(scene, 5.0, 254.0)
    x = 15.0
    while x < 232.0:
        chair(scene, up.frame(x), "express4", riders(rng, 4, 0.8))
        chair(scene, down.frame(x + 9.0), "express4", [None] * 4, bar_down=False)
        x += 19.0
    houses = random.Random(seed)
    for hx, hy, turn in ((-10.0, 66.0, 10.0), (12.0, 80.0, 95.0), (-30.0, 84.0, 95.0), (-4.0, 100.0, 15.0)):
        chalet(scene, hx, hy, turn + houses.random() * 10.0, 1.0 + houses.random() * 0.3,
               wall=houses.choice((WOOD, WOOD_DARK, (170, 112, 62))), floors=2)
    noise = scene.noise
    forest(scene, lambda x, y, z: 0.8 * smooth(0.4, 0.6, noise.fbm(x / 30.0, y / 30.0, 2)), 700, 360.0, near=30.0,
           tall=(8.0, 14.0), keep=lambda x, y: y > 108.0 or (x < -44.0 and y > 20.0) or (y > 64.0 and x > 110.0))
    forest(scene, scene.forest, 1600, 1800.0, near=360.0)

    def over(scene):
        brush = Brush(scene.image)
        base = 338.0
        tops = []
        for x, count in ((402.0, 2), (462.0, 4), (522.0, 7), (582.0, 11)):
            tops.append((x, coin_stack(brush, x, base, count)))
        # The arrow that climbs above the piles.
        path = [(356.0, 262.0), (414.0, 250.0), (462.0, 218.0), (522.0, 180.0), (566.0, 118.0), (594.0, 60.0)]
        brush.line(path, 17.0, INK)
        tip = path[-1]
        head = [(tip[0] + 13.0, tip[1] - 32.0), (tip[0] + 30.0, tip[1] + 22.0), (tip[0] - 34.0, tip[1] - 6.0)]
        brush.poly(head, RED, edge=1.8)
        brush.line(path, 12.0, RED)
        brush.poly(head, RED, edge=0.0)
        brush.line([(x - 2.0, y - 3.0) for x, y in path[:-1]], 3.0, tone(RED, 0.3))
        # The plug and its cable.
        cable = [(196.0, 372.0), (210.0, 338.0), (242.0, 322.0), (260.0, 300.0)]
        brush.line(cable, 11.0, INK)
        brush.line(cable, 7.0, COAL)
        brush.poly([(246.0, 304.0), (260.0, 280.0), (290.0, 262.0), (310.0, 286.0), (282.0, 310.0), (262.0, 316.0)], NAVY,
                   edge=1.6)
        brush.poly([(260.0, 284.0), (286.0, 268.0), (292.0, 276.0), (266.0, 292.0)], tone(NAVY, 0.25), edge=0.0)
        for dx, dy in ((0.0, 0.0), (13.0, 15.0)):
            brush.line([(296.0 + dx, 268.0 + dy), (316.0 + dx, 250.0 + dy)], 8.4, INK)
            brush.line([(296.0 + dx, 268.0 + dy), (316.0 + dx, 250.0 + dy)], 5.0, STEEL)
    return finish(scene, over=over)


def picture_video(name, seed):
    """A phone held up that films a skier who sprays powder in the sun, and the hearts the film wins."""
    scene = stage(name, seed, (-0.2, 7.6, 1.0), (1.3, 0.0, 0.5), 40.0, slope=0.16, tree_line=90.0, peaks=900.0,
                  away=2400.0, rough=10.0)
    look = wear(TEAL, (36, 60, 120), GOLD, yoke=GOLD, skis=RED, lens=(240, 150, 40), skin=1, mouth="grin")
    turn = 70.0
    frame = heading(scene, 0.0, 0.0, turn, lean=-30.0)
    body = skier(scene, frame, look, feet=((-0.12, 0.26), (0.14, -0.2)), hip=(-0.12, 0.0, 0.7), lean=30.0, bend=-18.0,
                 twist=8.0, turn=4.0, nod=-10.0, tilt=12.0, hands=((0.36, 0.52, 0.98), (0.42, -0.5, 0.7)),
                 poles=((-0.55, 0.8, 0.45), (-0.45, -0.78, 0.2)), elbows=0.9, knees=0.2, legs="over")
    a = math.radians(turn)
    forward = (math.cos(a), math.sin(a), 0.0)
    left = (-math.sin(a), math.cos(a), 0.0)
    for gap in (0.26, -0.2):
        points = []
        for i in range(60):
            d = i * 0.5
            swing = d * d * 0.03
            points.append(scene.ground(-forward[0] * d + left[0] * (gap - swing),
                                       -forward[1] * d + left[1] * (gap - swing)))
        scene.mark(points, 0.12, (140, 184, 236), 215)
    back = mul(forward, -1.0)
    start = scene.ground(left[0] * 0.36 + forward[0] * 0.3, left[1] * 0.36 + forward[1] * 0.3)
    end = scene.ground(left[0] * 0.3 + back[0] * 2.6, left[1] * 0.3 + back[1] * 2.6)
    spray(scene, (start, end), left, back, seed, body.depth + 0.5, count=900)
    glade(scene, lambda x, y: y < -24.0 and (x + y * 0.3 > 6.0 or x - y * 0.5 < -30.0), count=420)
    middle = scene.camera.project(reach(frame, look, 0.0, 0.0, 0.7))

    def over(scene):
        brush = Brush(scene.image)
        # The phone: what it films shows on its screen.
        wide, tall = 236, 124
        view_w, view_h = 250 * SCALE, 131 * SCALE
        cx = clamp(middle[0] + 50 * SCALE, view_w / 2, FULL_W - view_w / 2)
        cy = clamp(middle[1] - 6 * SCALE, view_h / 2, FULL_H - view_h / 2)
        shot = scene.image.crop((int(cx - view_w / 2), int(cy - view_h / 2), int(cx + view_w / 2), int(cy + view_h / 2)))
        room = 40
        phone = Image.new("RGBA", ((wide + room) * SCALE, (tall + room) * SCALE), (0, 0, 0, 0))
        draw = ImageDraw.Draw(phone)
        x0, y0 = room // 2 * SCALE, room // 2 * SCALE
        x1, y1 = x0 + wide * SCALE, y0 + tall * SCALE
        draw.rounded_rectangle((x0 - 4, y0 - 4, x1 + 4, y1 + 4), radius=16 * SCALE, fill=INK)
        draw.rounded_rectangle((x0, y0, x1, y1), radius=15 * SCALE, fill=(54, 60, 84))
        draw.rounded_rectangle((x0 + 2 * SCALE, y0 + 2 * SCALE, x1 - 2 * SCALE, y1 - 2 * SCALE), radius=13 * SCALE,
                               fill=(30, 34, 50))
        inner = (x0 + 20 * SCALE, y0 + 7 * SCALE, x1 - 26 * SCALE, y1 - 7 * SCALE)
        screen = shot.resize((inner[2] - inner[0], inner[3] - inner[1]), Image.LANCZOS)
        mask = Image.new("L", screen.size, 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, screen.size[0] - 1, screen.size[1] - 1), radius=6 * SCALE, fill=255)
        phone.paste(screen, inner[:2], mask)
        draw.ellipse((x0 + 7 * SCALE, (y0 + y1) // 2 - 3 * SCALE, x0 + 13 * SCALE, (y0 + y1) // 2 + 3 * SCALE),
                     fill=(70, 78, 104))
        # The round button that films, red, and the corners of the frame.
        bx, by = x1 - 13 * SCALE, (y0 + y1) // 2
        draw.ellipse((bx - 8 * SCALE, by - 8 * SCALE, bx + 8 * SCALE, by + 8 * SCALE), fill=WHITE)
        draw.ellipse((bx - 5 * SCALE, by - 5 * SCALE, bx + 5 * SCALE, by + 5 * SCALE), fill=RED)
        mark = 12 * SCALE
        for mx, my, sx, sy in ((inner[0] + 18, inner[1] + 18, 1, 1), (inner[2] - 18, inner[1] + 18, -1, 1),
                               (inner[0] + 18, inner[3] - 18, 1, -1), (inner[2] - 18, inner[3] - 18, -1, -1)):
            draw.line(((mx + sx * mark, my), (mx, my), (mx, my + sy * mark)), fill=WHITE, width=2 * SCALE)
        draw.ellipse((inner[0] + 30, inner[1] + 30, inner[0] + 30 + 7 * SCALE, inner[1] + 30 + 7 * SCALE), fill=RED)
        phone = phone.rotate(7.0, Image.BICUBIC, expand=True)
        place = (int(196 * SCALE - phone.size[0] / 2), int(246 * SCALE - phone.size[1] / 2))
        # The forearm in its sleeve, a flat cuff, the glove whose fingers go behind the phone; then the phone, and
        # the thumb on it.
        sleeve = (22, 112, 132)
        glove = (30, 34, 50)
        wrist = (98.0, 310.0)
        along_arm = (0.68, -0.73)
        across = (0.73, 0.68)

        def arm(back, half):
            return (wrist[0] - along_arm[0] * back + across[0] * half, wrist[1] - along_arm[1] * back + across[1] * half)
        brush.blob([(112.0, 286.0, 28.0), (110.0, 258.0, 27.0)], glove, wrap=True)
        for fx, fy in ((126.0, 196.0), (150.0, 191.0), (174.0, 188.0), (198.0, 186.0)):
            brush.blob([(fx - 3.0, fy + 26.0, 11.5), (fx, fy, 11.0)], glove)
        brush.poly([arm(150.0, -34.0), arm(150.0, 34.0), arm(8.0, 28.0), arm(8.0, -28.0)], sleeve, edge=1.4)
        brush.poly([arm(150.0, -34.0), arm(150.0, -16.0), arm(8.0, -13.0), arm(8.0, -28.0)], tone(sleeve, 0.16), edge=0.0)
        brush.poly([arm(150.0, 16.0), arm(150.0, 34.0), arm(8.0, 28.0), arm(8.0, 13.0)], tone(sleeve, -0.26), edge=0.0)
        brush.poly([arm(22.0, -31.0), arm(22.0, 31.0), arm(4.0, 31.0), arm(4.0, -31.0)], tone(sleeve, -0.42), edge=1.4)
        brush.line([arm(13.0, -27.0), arm(13.0, 27.0)], 2.0, tone(sleeve, 0.1))
        scene.image.paste(phone, place, phone)
        brush.draw = ImageDraw.Draw(scene.image)
        brush.blob([(92.0, 262.0, 20.0), (116.0, 250.0, 14.0), (140.0, 252.0, 12.0)], glove)
        # The hearts that rise from the phone.
        for hx, hy, size, lean, color in ((300.0, 150.0, 46.0, -12.0, RED), (248.0, 104.0, 34.0, 10.0, PINK),
                                          (318.0, 78.0, 28.0, -6.0, RED), (270.0, 40.0, 22.0, 14.0, PINK),
                                          (336.0, 28.0, 16.0, -10.0, RED)):
            shape = heart(hx, hy, size, lean)
            brush.poly(shape, color, edge=1.4)
            brush.poly(heart(hx - size * 0.04, hy - size * 0.05, size * 0.8, lean), tone(color, 0.16), edge=0.0)
            brush.oval((hx - size * 0.3, hy - size * 0.3, hx - size * 0.12, hy - size * 0.14), WHITE, edge=0.0)
    return finish(scene, over=over)


def picture_concert(name, seed):
    """An open-air stage on the snow at night: the band in the light, beams in the sky, the crowd in silhouette."""
    top_sky, low_sky = (16, 22, 70), (70, 80, 150)
    scene = stage(name, seed, (0.4, -20.0, 2.1), (0.0, 0.0, 3.7), 44.0, slope=0.2, tree_line=120.0, peaks=1500.0,
                  away=1900.0, rough=12.0, shape=level_ground(40.0, 130.0), rise=90.0,
                  sky=night_sky(top_sky, low_sky))
    cam = scene.camera
    rng = random.Random(seed)
    frame = Frame(scene.ground(0.0, 3.5), (1.0, 0.0, 0.0))
    deck = 1.4
    roof = 5.9
    scene.box(frame, (-6.2, -3.5, -0.3), (6.2, 3.5, deck), (58, 62, 90), bias=0.5, top=(150, 120, 110))
    side(scene, frame, "l", -3.53, (-6.2, 0.0), (6.2, deck - 0.16), NAVY, bias=0.2, ink=False)
    # The backdrop and its sun, the roof on its four masts, the lamps under it, the speakers.
    side(scene, frame, "l", 3.4, (-8.6, deck - 0.6), (8.6, roof + 0.4), (150, 44, 124), bias=3.0)
    for k, color in enumerate(((176, 54, 130), (206, 70, 128), (236, 96, 120))):
        scene.disc(frame.at(0.0, 3.36 - k * 0.01, 3.9), frame.left, 2.6 - k * 0.6, color, bias=2.9 - k * 0.1, ink=False,
                   steps=30)
    scene.disc(frame.at(0.0, 3.32, 3.9), frame.left, 1.15, (255, 196, 90), bias=2.5, ink=False, steps=30)
    for sx in (-6.2, 6.2):
        for sy in (-3.3, 3.3):
            shaft(scene, frame.at(sx, sy, deck), frame.at(sx, sy, roof), 0.2, 0.2, STEEL_DARK, bias=-0.2 if sy < 0 else 2.0)
    scene.box(frame, (-6.9, -4.0, roof), (6.9, 3.9, roof + 0.6), (44, 48, 72), bias=-0.4)
    scene.box(frame, (-7.1, -4.2, roof + 0.6), (7.1, 4.1, roof + 0.85), SNOW_LIGHT, bias=-0.5, ink=False)
    lamps = []
    for k in range(5):
        lamp = frame.at(-4.8 + k * 2.4, -3.7, roof - 0.35)
        scene.box(Frame(lamp, (1.0, 0.0, 0.0)), (-0.3, -0.3, -0.3), (0.3, 0.3, 0.3), INK, bias=-0.6)
        lamps.append(lamp)
    for sx in (-7.6, 7.6):
        speaker = frame.moved(sx, -2.2, 0.0)
        scene.box(speaker, (-0.8, -0.8, -0.3), (0.8, 0.8, 4.4), (40, 44, 64), bias=0.0)
        for z in (0.9, 2.2, 3.5):
            scene.disc(speaker.at(0.0, -0.83, z), frame.left, 0.6, INK, bias=-0.3, steps=16)
            scene.disc(speaker.at(0.0, -0.85, z), frame.left, 0.28, (90, 96, 124), bias=-0.35, ink=False, steps=12)
    # The band.
    def player(x, y, turn, look, **pose):
        place = Frame(frame.at(x, y - 3.5, deck), rotate((0.0, -1.0, 0.0), UP, turn), UP)
        walker(scene, place, look, grounded=False, **pose)
        return place
    singer = wear(GOLD, CREAM, RED, yoke=None, skin=0, hair=3, beanie=True, goggles=None, mouth="grin")
    spot = player(0.0, 1.5, 0.0, singer, hands=((0.1, 0.5, 1.86), (0.3, -0.12, 1.5)), elbows=1.0, tilt=-6.0)
    microphone = reach(spot, singer, 0.34, -0.12, 1.56)
    scene.tube([add(microphone, (0.0, 0.0, -0.16)), add(microphone, (0.0, 0.0, 0.05))], 0.03, COAL, bias=-0.3)
    scene.ball(add(microphone, (0.0, 0.0, 0.08)), 0.055, STEEL, bias=-0.32)
    guitarist = wear(SKY, COAL, LIME, yoke=None, skin=2, beanie=True, goggles=None, mouth="smile")
    spot = player(-3.4, 2.2, 14.0, guitarist, hands=((0.3, 0.5, 1.34), (0.3, -0.1, 1.02)), elbows=0.8, lean=-4.0)
    one = reach(spot, guitarist, 0.3, -0.24, 0.98)
    two = reach(spot, guitarist, 0.3, 0.62, 1.42)
    scene.tube([one, two], 0.03, WOOD_DARK, bias=-0.25, least=3.0)
    scene.disc(one, cam.forward, 0.24, RED, bias=-0.3, steps=16)
    scene.disc(lerp(one, two, 0.22), cam.forward, 0.17, RED, bias=-0.3, steps=14, ink=False)
    scene.disc(lerp(one, two, 0.08), cam.forward, 0.07, CREAM, bias=-0.35, steps=10, ink=False)
    drummer = wear(ORANGE, COAL, VIOLET, yoke=None, skin=1, beanie=True, goggles=None, mouth="grin")
    spot = player(3.5, 3.8, -10.0, drummer, hands=((0.3, 0.42, 1.5), (0.3, -0.42, 1.24)), elbows=1.0)
    for hand, tilt in (((0.3, 0.42, 1.5), 0.3), ((0.3, -0.42, 1.24), -0.3)):
        grip = reach(spot, drummer, *hand)
        scene.tube([grip, add(grip, (tilt, -0.3, 0.3))], 0.014, CREAM, bias=-0.3, least=2.4)
    drum = frame.at(3.5, -0.6, deck + 0.62)
    scene.disc(drum, frame.left, 0.62, RED, bias=-0.2, steps=18)
    scene.disc(add(drum, (0.0, -0.02, 0.0)), frame.left, 0.5, CREAM, bias=-0.25, steps=18, ink=False)
    for dx, dz, radius in ((-1.05, 1.0, 0.42), (1.1, 1.2, 0.46)):
        scene.tube([add(drum, (dx, 0.0, -0.62)), add(drum, (dx, 0.0, dz))], 0.02, STEEL, least=2.4)
        scene.disc(add(drum, (dx, 0.0, dz)), unit((0.1, -0.5, 1.0)), radius, GOLD, bias=-0.1, steps=14)
    noise = scene.noise
    forest(scene, lambda x, y, z: 0.8 * smooth(0.4, 0.6, noise.fbm(x / 30.0, y / 30.0, 2)), 500, 330.0, near=40.0,
           tall=(8.0, 14.0), keep=lambda x, y: y > 26.0 or abs(x) > 30.0)
    forest(scene, scene.forest, 1600, 1800.0, near=330.0)
    opening = [cam.project(frame.at(x, -3.6, z))[:2] for x, z in ((-6.4, deck - 0.4), (6.4, deck - 0.4), (6.4, roof),
                                                                  (-6.4, roof))]
    front = [cam.project(scene.ground(x, y))[:2] for x, y in ((-8.0, -0.3), (8.0, -0.3), (6.0, -3.6), (-6.0, -3.6))]
    lights = [cam.project(lamp)[:2] for lamp in lamps]
    tints = ((255, 214, 90), (255, 110, 170), (90, 200, 255), (255, 110, 170), (255, 214, 90))

    def grade(image):
        night = ImageChops.multiply(image, Image.new("RGB", image.size, (64, 78, 150)))
        night = Image.blend(night, Image.new("RGB", image.size, (10, 12, 50)), 0.18)
        # The stars, where the sky was left bare.
        stars = random.Random(seed + 9)
        draw = ImageDraw.Draw(night)
        horizon = cam.horizon()
        pixels = image.load()
        for _ in range(420):
            x = stars.randrange(4, FULL_W - 4)
            y = stars.randrange(4, int(FULL_H * 0.6))
            bare = mix(low_sky, top_sky, smooth(0.0, 1.0, (horizon - y) / (FULL_H * 0.8)))
            if max(abs(a - b) for a, b in zip(pixels[x, y], bare)) > 3:
                continue
            r = 1.2 + 2.6 * stars.random() ** 3
            draw.ellipse((x - r, y - r, x + r, y + r), fill=mix((150, 170, 230), WHITE, stars.random()))
        mask = Image.new("L", image.size, 0)
        ImageDraw.Draw(mask).polygon(opening, fill=255)
        soft = Image.new("L", image.size, 0)
        ImageDraw.Draw(soft).polygon(front, fill=150)
        mask = ImageChops.lighter(mask.filter(ImageFilter.GaussianBlur(7.0)), soft.filter(ImageFilter.GaussianBlur(40.0)))
        return Image.composite(image, night, mask)

    def over(scene):
        brush = Brush(scene.image)
        beams = Image.new("RGB", scene.image.size, (0, 0, 0))
        draw = ImageDraw.Draw(beams)
        roof_y = min(y for _, y in lights) - 30
        floor = opening[0][1] - 40
        for k, (x, y) in enumerate(lights):
            lean = (k - 2) * 0.3 + (0.1 if k % 2 else -0.1)
            long = 1150.0
            tip_x = x + math.sin(lean) * long
            tip_y = roof_y - math.cos(lean) * long
            spread = 120.0
            layer = Image.new("RGB", scene.image.size, (0, 0, 0))
            ImageDraw.Draw(layer).polygon(((x - 8, roof_y), (x + 8, roof_y), (tip_x + spread, tip_y), (tip_x - spread, tip_y)),
                                          fill=tone(tints[k], -0.62))
            beams = ImageChops.add(beams, layer)
            # The cone that falls on the stage.
            layer = Image.new("RGB", scene.image.size, (0, 0, 0))
            ImageDraw.Draw(layer).polygon(((x - 6, y), (x + 6, y), (x + 100, floor), (x - 100, floor)),
                                          fill=tone(tints[k], -0.8))
            beams = ImageChops.add(beams, layer)
        del draw
        scene.image.paste(ImageChops.add(scene.image, beams.filter(ImageFilter.GaussianBlur(5.0))))
        brush.draw = ImageDraw.Draw(scene.image)
        glow = Image.new("L", scene.image.size, 0)
        glow_draw = ImageDraw.Draw(glow)
        for x, y in lights:
            glow_draw.ellipse((x - 46, y - 46, x + 46, y + 46), fill=255)
        for k, (x, y) in enumerate(lights):
            layer = Image.new("L", scene.image.size, 0)
            ImageDraw.Draw(layer).ellipse((x - 50, y - 50, x + 50, y + 50), fill=255)
            brush.light(layer.filter(ImageFilter.GaussianBlur(16.0)), tints[k])
            brush.draw = ImageDraw.Draw(scene.image)
            brush.draw.ellipse((x - 17, y - 17, x + 17, y + 17), fill=mix(tints[k], WHITE, 0.6))
    # The scene in its light first; then the crowd over it, its back to us, arms up, dark against the stage.
    scene.finish_ground()
    scene.flush()
    scene.image = grade(scene.image)
    scene.draw = ImageDraw.Draw(scene.image)
    scene.shadow = Image.new("L", (FULL_W, FULL_H), 0)
    scene.shadow_draw = ImageDraw.Draw(scene.shadow)
    before = scene.image.copy()

    def people():
        for row, y in enumerate((-4.4, -6.0, -7.8, -9.6, -11.4, -13.0, -14.3)):
            count = 12 - row
            for index in range(count):
                x = (index - (count - 1) / 2.0) * (1.25 - row * 0.05) + (rng.random() - 0.5) * 0.7
                look = anyone(rng, False, goggles=False)
                cheer = rng.random()
                hands = (None, None)
                if cheer < 0.4:
                    hands = ((0.06, 0.42, 1.84), (0.06, -0.42, 1.84))
                elif cheer < 0.6:
                    hands = ((0.1, 0.4, 1.8), None)
                elif cheer < 0.8:
                    hands = (None, (0.1, -0.4, 1.8))
                walker(scene, toward(scene, x, y + (rng.random() - 0.5) * 0.8, 90.0 + (rng.random() - 0.5) * 30.0), look,
                       hands=hands, elbows=1.0, turn=(rng.random() - 0.5) * 30.0)
    people()
    scene.flush()
    changed = ImageChops.difference(scene.image, before).convert("L").point(lambda v: 255 if v > 0 else 0)
    dark = Image.blend(ImageChops.multiply(scene.image, Image.new("RGB", scene.image.size, (70, 70, 130))),
                       Image.new("RGB", scene.image.size, (14, 14, 44)), 0.6)
    scene.image.paste(dark, (0, 0), changed)
    scene.draw = ImageDraw.Draw(scene.image)
    over(scene)
    return scene.image.resize((WIDTH, HEIGHT), Image.BOX)


def picture_flu(name, seed):
    """Somebody wrapped in a blanket behind the window of a chalet, a thermometer in the mouth, tea, snow outside."""
    image = Image.new("RGB", (FULL_W, FULL_H), WOOD)
    brush = Brush(image)
    draw = brush.draw
    rng = random.Random(seed)
    # The wall of planks.
    for row in range(13):
        y0 = row * 30 - 8
        shade_of = (rng.random() - 0.5) * 0.16
        draw.rectangle((0, y0 * SCALE, FULL_W, (y0 + 30) * SCALE), fill=tone(WOOD, shade_of))
        draw.rectangle((0, (y0 + 2) * SCALE, FULL_W, (y0 + 7) * SCALE), fill=tone(WOOD, shade_of + 0.12))
        draw.rectangle((0, (y0 + 28) * SCALE, FULL_W, (y0 + 30) * SCALE), fill=WOOD_DARK)
        for _ in range(3):
            x = rng.random() * WIDTH
            brush.line([(x, y0 + 12 + rng.random() * 10), (x + 30 + rng.random() * 60, y0 + 13 + rng.random() * 10)], 1.0,
                       tone(WOOD, shade_of - 0.14))
        if rng.random() < 0.5:
            x = rng.random() * WIDTH
            brush.oval((x - 5, y0 + 12, x + 5, y0 + 20), tone(WOOD, -0.25), edge=0.0)
    brush.glaze([(330, 0), (640, 0), (640, 360), (520, 360)], INK, 46, blur=60.0)
    # The window: its frame, the warm room, the curtains.
    brush.poly([(146, 54), (504, 54), (504, 300), (146, 300)], (244, 236, 214), edge=1.4)
    room = (164, 72, 486, 282)
    column = Image.new("RGB", (1, room[3] - room[1]))
    for y in range(room[3] - room[1]):
        column.putpixel((0, y), mix((255, 212, 124), (232, 140, 76), y / (room[3] - room[1])))
    image.paste(column.resize(((room[2] - room[0]) * SCALE, (room[3] - room[1]) * SCALE), Image.BILINEAR),
                (room[0] * SCALE, room[1] * SCALE))
    brush.draw = draw = ImageDraw.Draw(image)
    lamp = Image.new("L", image.size, 0)
    ImageDraw.Draw(lamp).ellipse((392 * SCALE, 40 * SCALE, 500 * SCALE, 150 * SCALE), fill=150)
    box = Image.new("L", image.size, 0)
    ImageDraw.Draw(box).rectangle((room[0] * SCALE, room[1] * SCALE, room[2] * SCALE, room[3] * SCALE), fill=255)
    brush.light(ImageChops.multiply(lamp.filter(ImageFilter.GaussianBlur(50.0)), box), (90, 70, 30))
    brush.draw = draw = ImageDraw.Draw(image)
    # A picture of a mountain on the wall of the room, and the shade of the lamp.
    brush.poly([(196, 92), (250, 92), (250, 132), (196, 132)], (170, 210, 240), edge=1.0, outline=WOOD_DARK)
    brush.poly([(198, 130), (214, 106), (224, 116), (236, 100), (248, 130)], WHITE, edge=0.0)
    brush.poly([(430, 72), (470, 72), (480, 100), (420, 100)], (255, 240, 190), edge=1.0, outline=(190, 120, 60))
    outside = image.copy()
    # The patient: a blanket on the shoulders, a scarf, a woollen hat, a thermometer in the mouth.
    blanket = (52, 150, 160)
    brush.blob([(325, 330, 118), (250, 268, 44), (400, 268, 44), (325, 240, 62)], blanket, wrap=True, edge=1.3)
    for points in ([(262, 240), (286, 268), (296, 300)], [(392, 242), (372, 272), (366, 300)], [(240, 290), (262, 300)]):
        brush.line(points, 2.0, tone(blanket, -0.32))
    brush.line([(300, 214), (318, 250), (322, 300)], 7.0, tone(blanket, 0.5))
    brush.line([(350, 214), (334, 250), (332, 300)], 7.0, tone(blanket, 0.5))
    skin = (246, 200, 168)
    brush.blob([(294, 214, 15), (325, 220, 16), (356, 214, 15)], ORANGE, edge=1.2)
    brush.blob([(308, 236, 12), (304, 262, 11)], ORANGE, edge=1.2)
    brush.blob([(283, 166, 9)], skin, edge=1.1, dark=-0.14)
    brush.blob([(367, 166, 9)], skin, edge=1.1, dark=-0.14)
    brush.blob([(325, 164, 43)], skin, edge=1.3, dark=-0.12)
    brush.blob([(298, 122, 26), (352, 122, 26), (325, 104, 30)], NAVY, wrap=True, edge=1.3)
    brush.blob([(288, 137, 10), (325, 133, 10), (362, 137, 10)], GOLD, edge=1.2, shade=False)
    brush.blob([(325, 72, 13)], GOLD, edge=1.2)
    for cx in (299, 351):
        brush.oval((cx - 10, 176, cx + 10, 192), mix(skin, (240, 110, 110), 0.42), edge=0.0)
    brush.oval((318, 170, 332, 184), mix(skin, RED, 0.36), edge=0.0)
    brush.oval((319, 169, 325, 175), mix(skin, WHITE, 0.6), edge=0.0)
    for cx, sign in ((305, -1.0), (345, 1.0)):
        brush.line([(cx - 8, 160), (cx - 4, 164), (cx + 4, 164), (cx + 8, 160)], 2.4, INK)
        brush.line([(cx - 9, 148 + sign * 2.5), (cx + 9, 148 - sign * 2.5)], 2.4, (120, 76, 50))
    brush.line([(310, 197), (318, 201), (328, 201)], 2.4, MOUTH)
    brush.line([(330, 200), (390, 216)], 7.0, INK)
    brush.line([(330, 200), (390, 216)], 4.4, WHITE)
    brush.line([(346, 204.3), (388, 215.5)], 1.6, RED)
    brush.blob([(331, 200, 5)], mix(skin, (240, 110, 110), 0.3), edge=0.0, shade=False)
    # The cup of tea in two hands, and its steam.
    brush.line([(246, 262), (232, 258), (230, 274), (246, 278)], 6.5, INK)
    brush.line([(246, 262), (232, 258), (230, 274), (246, 278)], 3.5, CREAM)
    brush.poly([(244, 246), (292, 246), (287, 292), (249, 292)], CREAM, edge=1.3)
    brush.poly([(245.5, 258), (290.6, 258), (289.4, 270), (246.6, 270)], RED, edge=0.0)
    brush.oval((244, 240, 292, 252), (176, 96, 44), edge=1.2)
    brush.oval((250, 242, 282, 248), (206, 126, 60), edge=0.0)
    brush.blob([(294, 276, 12), (286, 286, 11)], skin, edge=1.2, dark=-0.14)
    for start, phase in ((258, 0.0), (276, 1.6)):
        path = [(start + math.sin(k * 0.8 + phase) * 6.0, 236 - k * 7.0) for k in range(9)]
        steam = Image.new("L", image.size, 0)
        ImageDraw.Draw(steam).line(Brush.scaled(path), fill=190, width=5 * SCALE, joint="curve")
        image.paste(Image.new("RGB", image.size, WHITE), (0, 0), steam.filter(ImageFilter.GaussianBlur(4.0)))
    brush.draw = draw = ImageDraw.Draw(image)
    # A box of tissues on the sill of the room.
    brush.poly([(408, 258), (462, 258), (462, 284), (408, 284)], SKY, edge=1.2)
    brush.poly([(420, 258), (428, 240), (438, 250), (446, 236), (452, 258)], WHITE, edge=1.1)
    # The curtains, and the glass: a shade under the frame, two streaks of light.
    for x0, x1 in ((164, 204), (486, 446)):
        brush.poly([(x0, 72), (x1, 72), (x0 + (x1 - x0) * 0.78, 130), (x0 + (x1 - x0) * 0.4, 178),
                    (x0 + (x1 - x0) * 0.62, 230), (x0 + (x1 - x0) * 0.86, 282), (x0, 282)], (196, 50, 60), edge=1.2)
        brush.line([(x0 + (x1 - x0) * 0.3, 80), (x0 + (x1 - x0) * 0.2, 170), (x0 + (x1 - x0) * 0.4, 276)], 1.6,
                   tone((196, 50, 60), -0.3))
        brush.line([(x0, 176), (x0 + (x1 - x0) * 0.42, 180)], 5.0, GOLD)
    brush.glaze([(164, 72), (486, 72), (486, 84), (176, 84), (176, 282), (164, 282)], INK, 70, blur=3.0)
    brush.glaze([(210, 282), (300, 72), (330, 72), (240, 282)], WHITE, 34)
    brush.glaze([(256, 282), (346, 72), (358, 72), (268, 282)], WHITE, 34)
    image.paste(outside, (0, 0), ImageChops.invert(box))
    brush.draw = draw = ImageDraw.Draw(image)
    draw.line(Brush.scaled([(164, 72), (486, 72), (486, 282), (164, 282), (164, 72)]), fill=INK, width=int(1.3 * 2 * SCALE))
    # The shutters, a heart cut in each.
    green = (38, 112, 92)
    for x0 in (88, 508):
        brush.poly([(x0, 58), (x0 + 54, 58), (x0 + 54, 296), (x0, 296)], green, edge=1.4)
        brush.poly([(x0, 58), (x0 + 12, 58), (x0 + 12, 296), (x0, 296)], tone(green, 0.14), edge=0.0)
        for y in range(150, 290, 16):
            brush.line([(x0 + 8, y), (x0 + 46, y)], 2.0, tone(green, -0.3))
        brush.poly(heart(x0 + 27, 104, 26), tone(WOOD_DARK, -0.4), edge=0.0)
        brush.line([(x0, 58), (x0 + 54, 58), (x0 + 54, 296), (x0, 296), (x0, 58)], 0.8, INK)
    # The snow: on the roof with its icicles, on the frame, on the shutters, heaped on the sill.
    blue = (150, 190, 236)

    def heap(x0, x1, y, thick, bumps, shade_under=True):
        top = [(x0 - 4, y)]
        for k in range(bumps * 4 + 1):
            u = k / (bumps * 4.0)
            top.append((x0 + (x1 - x0) * u, y - thick * (0.62 + 0.38 * abs(math.sin(u * bumps * math.pi + 0.4)))
                        * smooth(0.0, 0.06, u) * smooth(1.0, 0.94, u) - 2.0))
        top.append((x1 + 4, y))
        brush.poly(top, SNOW_LIGHT, edge=0.9, outline=(88, 130, 200))
        if shade_under:
            brush.poly([(x0, y)] + [(px + 2.0, py + thick * 0.62) for px, py in top[2:-2]] + [(x1, y)], blue, edge=0.0)
            brush.line([(x0 - 2, y), (x1 + 2, y)], 1.6, (88, 130, 200))
    brush.poly([(132, 300), (518, 300), (518, 316), (132, 316)], WOOD_DARK, edge=1.3)
    heap(136, 514, 301, 20, 5)
    heap(146, 504, 55, 11, 6)
    heap(88, 142, 59, 9, 2, False)
    heap(508, 562, 59, 9, 2, False)
    roof = [(0, 0), (0, 22)]
    for k in range(33):
        roof.append((k * 20.0, 22.0 + 7.0 * abs(math.sin(k * 0.9))))
    roof += [(640, 22), (640, 0)]
    for k in range(22):
        x = 12.0 + k * 29.5 + rng.random() * 10.0
        long = 16.0 + rng.random() * 30.0
        brush.poly([(x - 4.5, 24), (x + 4.5, 24), (x + 0.6, 24 + long)], (214, 234, 252), edge=0.7, outline=(88, 130, 200))
        brush.line([(x - 1.6, 27), (x - 0.2, 24 + long * 0.6)], 1.2, WHITE)
    brush.poly(roof, SNOW_LIGHT, edge=0.9, outline=(88, 130, 200))
    brush.poly([(0, 14)] + [(x, y - 5.0) for x, y in roof[2:-2]] + [(640, 14), (640, 30), (0, 30)], SNOW_LIGHT, edge=0.0)
    brush.poly([(0, 30)] + [(x, y - 1.0) for x, y in roof[2:-2]] + [(640, 30)], blue, edge=0.0)
    brush.poly([(0, 0), (640, 0), (640, 16), (0, 16)], SNOW_LIGHT, edge=0.0)
    # The snow that falls.
    for _ in range(90):
        x = rng.random() * WIDTH
        y = rng.random() * HEIGHT
        r = 1.2 + 2.4 * rng.random() ** 2
        brush.oval((x - r, y - r, x + r, y + r), WHITE, edge=0.0)
    return image.resize((WIDTH, HEIGHT), Image.BOX)


PICTURES = (
    ("rockfall", picture_rockfall, 1101),
    ("avalanche", picture_avalanche, 1202),
    ("power-cut", picture_power_cut, 1303),
    ("strike", picture_strike, 1404),
    ("flu", picture_flu, 1505),
    ("energy", picture_energy, 1606),
    ("video", picture_video, 1707),
    ("grant", picture_grant, 1808),
    ("press", picture_press, 1909),
    ("race", picture_race, 2010),
    ("film", picture_film, 2111),
    ("concert", picture_concert, 2212),
    ("classes", picture_classes, 2313),
)


def render(job):
    """Draws one picture and returns its name and its bytes."""
    name, function, seed = job
    image = function(name, seed)
    return name, image.tobytes()


def provenance(folder, names):
    """Writes the provenance record of the folder."""
    files = {}
    for name in names:
        files[name + ".png"] = {
            "author": "Byron 3D Games Studio",
            "source": "generated",
            "license": "GPL-3.0-or-later",
            "tools": ["Claude", "Pillow 13.0.0"],
            "comment": "Picture of the random event " + name + " shown on its postcard, drawn by " + SCRIPT,
        }
    record = {"format": "game.provenance", "version": 1, "files": files}
    with open(os.path.join(folder, "provenance.json"), "w", encoding="utf-8", newline="\n") as output:
        json.dump(record, output, indent=2, ensure_ascii=False)
        output.write("\n")


def save(image, path):
    """Writes a picture, opaque and in true colors, and returns it as written."""
    # The last bit of each channel is dropped: nothing shows, and the file is a sixth smaller.
    image = image.point(lambda value: min(254, value + 1) & 254)
    image.save(path, "PNG", optimize=True)
    if os.path.getsize(path) > LIMIT:
        raise ValueError(path + " is heavier than " + str(LIMIT) + " bytes")
    return image


SMALL = (170, 96)


def sheet(path, images):
    """Writes a contact sheet: the pictures at their size, then as small as the game shows them."""
    columns = 4
    rows = (len(images) + columns - 1) // columns
    small_columns = 7
    small_rows = (len(images) + small_columns - 1) // small_columns
    top = rows * (HEIGHT + 8) + 8
    board = Image.new("RGB", (columns * (WIDTH + 8) + 8, top + small_rows * (SMALL[1] + 8) + 8), (24, 30, 46))
    for index, image in enumerate(images):
        board.paste(image, (8 + (index % columns) * (WIDTH + 8), 8 + (index // columns) * (HEIGHT + 8)))
        board.paste(image.resize(SMALL, Image.LANCZOS),
                    (8 + (index % small_columns) * (SMALL[0] + 8), top + 8 + (index // small_columns) * (SMALL[1] + 8)))
    board.save(path, "PNG")


def main():
    """Writes every picture and the provenance record."""
    arguments = sys.argv[1:]
    only = None
    board = None
    folder = FOLDER
    jobs = min(3, os.cpu_count() or 1)
    while arguments:
        option = arguments.pop(0)
        if option == "--only" and arguments:
            only = arguments.pop(0).split(",")
        elif option == "--sheet" and arguments:
            board = arguments.pop(0)
        elif option == "--jobs" and arguments:
            jobs = max(1, min(3, int(arguments.pop(0))))
        elif option == "--out" and arguments:
            folder = arguments.pop(0)
        else:
            print(__doc__)
            return 2
    os.makedirs(folder, exist_ok=True)
    todo = [job for job in PICTURES if only is None or job[0] in only]
    if jobs > 1 and len(todo) > 1:
        with multiprocessing.Pool(jobs) as pool:
            done = pool.map(render, todo, 1)
    else:
        done = [render(job) for job in todo]
    images = []
    for name, data in done:
        images.append(save(Image.frombytes("RGB", (WIDTH, HEIGHT), data), os.path.join(folder, name + ".png")))
    if only is None:
        provenance(folder, [job[0] for job in PICTURES])
    if board:
        sheet(board, images)
    return 0


if __name__ == "__main__":
    sys.exit(main())
