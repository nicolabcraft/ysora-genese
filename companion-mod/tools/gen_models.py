"""Block models with real 3D elements (Blockbench style) for the machines of gscore. Needs Pillow and numpy.

Usage:
  python tools/gen_models.py                  writes textures, models and blockstates, then checks them
  python tools/gen_models.py --sheet out.png  also draws an isometric contact sheet of every model
  python tools/gen_models.py --check          only checks that every model texture exists

Writes into src/main/resources/assets/gscore:
  textures/block/part/*.png   shared 16x16 materials (Architect stone, brass, crystals, Meridian hull, grille, fan...)
  models/block/<block>.json   element models, parent minecraft:block/block (inventory and hand display transforms)
  blockstates/<block>.json    only for blocks that were already declared the same way (no state is added or removed)
The item models already point at the block models and are not touched.

The pieces of the world: Architect science is dark slate stone, cyan glyphs and brass; human Meridian technology is white and
orange hull plates over graphite. Rotated elements follow the vanilla rules (one axis, 22.5 degree steps, 45 at most).
Every random choice uses a fixed seed, so two runs give the same bytes.

Note: the older gen_*_textures.py scripts still write the cube models of some of these blocks; run this script last.
"""
import json
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore"
PART = ASSETS / "textures/block/part"
S = 16

# ----------------------------------------------------------------------------------------------------------------------
# Palette
# ----------------------------------------------------------------------------------------------------------------------
STONE = (38, 44, 58)
STONE_LIGHT = (64, 72, 90)
STONE_DEEP = (24, 28, 38)
CYAN = (90, 235, 245)
CYAN_MID = (34, 160, 182)
CYAN_DIM = (22, 84, 100)
BRASS = (176, 134, 60)
BRASS_LIGHT = (222, 182, 92)
BRASS_DARK = (104, 76, 36)
WHITE = (222, 227, 232)
WHITE_SHADE = (168, 176, 188)
ORANGE = (234, 124, 40)
ORANGE_DARK = (168, 80, 24)
GRAPHITE = (52, 56, 66)
GRAPHITE_DEEP = (24, 26, 32)
GREEN = (80, 230, 130)
GREEN_DARK = (26, 120, 74)
GOLD_HOT = (255, 238, 170)
STAR_WHITE = (255, 252, 228)


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(c, a):
    return tuple(clamp(v + a) for v in c)


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


# ----------------------------------------------------------------------------------------------------------------------
# Textures (16x16, opaque unless said)
# ----------------------------------------------------------------------------------------------------------------------
def plate(color, seed, spread=4):
    rng = random.Random(seed)
    img = Image.new("RGBA", (S, S))
    for y in range(S):
        for x in range(S):
            img.putpixel((x, y), shade(color, rng.randint(-spread, spread)) + (255,))
    return img


def put(img, x, y, c, a=255):
    if 0 <= x < S and 0 <= y < S:
        img.putpixel((x, y), tuple(c) + (a,))


def hline(img, x1, x2, y, c):
    for x in range(x1, x2 + 1):
        put(img, x, y, c)


def vline(img, x, y1, y2, c):
    for y in range(y1, y2 + 1):
        put(img, x, y, c)


def rect(img, x1, y1, x2, y2, c):
    for y in range(y1, y2 + 1):
        hline(img, x1, x2, y, c)


def outline(img, x1, y1, x2, y2, c):
    hline(img, x1, x2, y1, c)
    hline(img, x1, x2, y2, c)
    vline(img, x1, y1, y2, c)
    vline(img, x2, y1, y2, c)


def tex_stone(base=STONE, seed=1):
    img = plate(base, seed)
    hline(img, 0, 15, 0, shade(base, -12))
    hline(img, 0, 15, 8, shade(base, -12))
    vline(img, 0, 1, 7, shade(base, -10))
    vline(img, 8, 9, 15, shade(base, -10))
    hline(img, 1, 15, 1, shade(base, 7))
    hline(img, 1, 15, 9, shade(base, 7))
    return img


def glyph_marks(img, color, glow):
    """A band of three engraved Architect marks, rows 5 to 10."""
    for gx in (1, 6, 11):
        outline(img, gx, 5, gx + 3, 10, glow)
        put(img, gx + 1, 7, color)
        put(img, gx + 2, 8, color)
        put(img, gx + 1, 9, color)
        put(img, gx + 2, 6, color)


def tex_rune_band(on, seed=2):
    img = tex_stone(STONE, seed)
    glyph_marks(img, CYAN if on else CYAN_MID, CYAN_MID if on else CYAN_DIM)
    return img


def tex_stone_circuit(on, seed=3):
    img = tex_stone(STONE, seed)
    c, g = (CYAN, CYAN_MID) if on else (CYAN_MID, CYAN_DIM)
    hline(img, 2, 13, 4, g)
    vline(img, 13, 4, 11, g)
    hline(img, 4, 13, 11, g)
    vline(img, 4, 7, 11, g)
    hline(img, 4, 8, 7, g)
    for p in ((2, 4), (13, 4), (4, 11), (8, 7)):
        put(img, p[0], p[1], c)
    return img


def tex_brass(base=BRASS, seed=4):
    img = plate(base, seed, 6)
    hline(img, 0, 15, 0, shade(base, 28))
    hline(img, 0, 15, 15, shade(base, -34))
    vline(img, 0, 0, 15, shade(base, 12))
    vline(img, 15, 0, 15, shade(base, -22))
    for p in ((2, 2), (13, 2), (2, 13), (13, 13)):
        put(img, p[0], p[1], shade(base, 48))
        put(img, p[0] + 1, p[1] + 1, shade(base, -40))
    return img


def tex_facets(bright, mid, deep, seed, dim=False):
    """A crystal: bright upper left, deep lower right, a diagonal facet line and a few sparkles."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (S, S))
    for y in range(S):
        for x in range(S):
            t = (x + y) / 30.0
            c = mix(bright, mid, t * 2) if t < 0.5 else mix(mid, deep, (t - 0.5) * 2)
            c = shade(c, rng.randint(-5, 5))
            if abs(x - y) <= 0 or abs((15 - x) - y) <= 0:
                c = shade(c, 22 if not dim else 8)
            img.putpixel((x, y), c + (255,))
    for _ in range(0 if dim else 4):
        put(img, rng.randint(2, 13), rng.randint(2, 13), (255, 255, 255))
    return img


def tex_star(hot, seed, dim=False):
    rng = random.Random(seed)
    img = Image.new("RGBA", (S, S))
    for y in range(S):
        for x in range(S):
            r = math.hypot(x - 7.5, y - 7.5) / 10.5
            if dim:
                c = mix((126, 112, 92), (62, 54, 48), min(1, r))
            else:
                c = mix(STAR_WHITE, GOLD_HOT, min(1, r * 2)) if r < 0.5 else mix(GOLD_HOT, (214, 140, 40), min(1, (r - 0.5) * 2))
            img.putpixel((x, y), shade(c, rng.randint(-4, 4)) + (255,))
    return img


def tex_glow(color, seed, spread=10):
    img = plate(color, seed, spread)
    return img


def tex_pylon_column(on=True, seed=5):
    base = (30, 44, 44)
    img = plate(base, seed, 3)
    vline(img, 0, 0, 15, shade(base, -10))
    vline(img, 15, 0, 15, shade(base, -10))
    for y in (1, 5, 9, 13):
        rect(img, 6, y, 9, y + 1, GREEN if on else GREEN_DARK)
        hline(img, 5, 10, y + 2 if y < 13 else 15, GREEN_DARK)
    vline(img, 3, 0, 15, shade(base, 8))
    return img


def tex_hull(color, seam, seed, rivets=True):
    img = plate(color, seed, 3)
    outline(img, 0, 0, 15, 15, seam)
    hline(img, 1, 14, 1, shade(color, 10))
    vline(img, 1, 1, 14, shade(color, 6))
    if rivets:
        for p in ((2, 2), (13, 2), (2, 13), (13, 13)):
            put(img, p[0], p[1], shade(color, -34))
    return img


def tex_graphite(seed=6):
    img = plate(GRAPHITE, seed, 3)
    outline(img, 0, 0, 15, 15, GRAPHITE_DEEP)
    for x in (4, 8, 12):
        vline(img, x, 3, 12, shade(GRAPHITE, -14))
    return img


def tex_grille(seed=7):
    img = plate(GRAPHITE_DEEP, seed, 2)
    for y in range(1, 15, 3):
        hline(img, 1, 14, y, (150, 158, 170))
        hline(img, 1, 14, y + 1, (96, 104, 116))
    outline(img, 0, 0, 15, 15, (84, 90, 102))
    return img


def tex_fan(seed=8):
    img = Image.new("RGBA", (S, S))
    rng = random.Random(seed)
    for y in range(S):
        for x in range(S):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if r > 7.6:
                c = GRAPHITE_DEEP
            elif r < 2.6:
                c = ORANGE if r > 1.2 else (250, 190, 110)
            else:
                a = math.atan2(dy, dx)
                c = (214, 220, 228) if math.sin(4 * a + r * 0.42) > 0.05 else (70, 76, 90)
            img.putpixel((x, y), shade(c, rng.randint(-3, 3)) + (255,))
    return img


def tex_pipe(seed=9):
    img = plate((112, 122, 138), seed, 3)
    hline(img, 0, 15, 2, (180, 190, 204))
    hline(img, 0, 15, 13, (60, 66, 80))
    hline(img, 0, 15, 14, (60, 66, 80))
    return img


def tex_cable(seed=10):
    img = plate((40, 46, 60), seed, 3)
    vline(img, 5, 0, 15, (96, 108, 130))
    vline(img, 10, 0, 15, (26, 30, 40))
    for y in (3, 8, 13):
        hline(img, 0, 15, y, (22, 26, 34))
    return img


def tex_collector_panel(seed=11):
    img = tex_hull(WHITE, WHITE_SHADE, seed)
    rect(img, 1, 11, 14, 12, ORANGE)
    hline(img, 1, 14, 13, ORANGE_DARK)
    # a leaf, the sign of what feeds the machine
    for p in ((7, 3), (8, 3), (6, 4), (7, 4), (8, 4), (9, 4), (7, 5), (8, 5), (8, 6)):
        put(img, p[0], p[1], GREEN_DARK)
    put(img, 7, 4, GREEN)
    put(img, 8, 5, GREEN)
    put(img, 3, 4, GREEN)
    put(img, 12, 4, ORANGE)
    return img


def tex_screen(on, seed=12):
    img = plate((6, 24, 32), seed, 2)
    outline(img, 0, 0, 15, 15, (24, 92, 106) if on else (20, 52, 62))
    c, g = (CYAN, CYAN_MID) if on else (CYAN_MID, CYAN_DIM)
    for y, w in ((3, 9), (5, 6), (7, 10), (9, 5)):
        hline(img, 2, 1 + w, y, c)
    for x in (3, 7, 11):
        put(img, x, 12, g)
        put(img, x + 1, 12, g)
        put(img, x, 13, g)
    return img


def tex_screen_wave(on, seed=13):
    img = plate((4, 20, 28), seed, 2)
    outline(img, 0, 0, 15, 15, (24, 92, 106) if on else (20, 52, 62))
    c = CYAN if on else CYAN_MID
    for x in range(2, 14):
        y = 8 + int(round(3.2 * math.sin(x * 0.9)))
        put(img, x, y, c)
        put(img, x, y + 1, CYAN_DIM if not on else CYAN_MID)
    for x in (2, 13):
        put(img, x, 3, CYAN_DIM)
    return img


def tex_ember(seed=14):
    """Dark stone, red-brown seen from the cracks: the Beacon of the Crater."""
    img = tex_stone((44, 42, 48), seed)
    for p in ((3, 5), (4, 5), (4, 6), (10, 11), (11, 11), (11, 12)):
        put(img, p[0], p[1], (180, 80, 40))
    return img


TEXTURES = {
    "stone": lambda: tex_stone(),
    "stone_light": lambda: tex_stone(STONE_LIGHT, 21),
    "stone_deep": lambda: tex_stone(STONE_DEEP, 22),
    "rune_band": lambda: tex_rune_band(False),
    "rune_band_on": lambda: tex_rune_band(True),
    "circuit": lambda: tex_stone_circuit(False),
    "circuit_on": lambda: tex_stone_circuit(True),
    "brass": lambda: tex_brass(),
    "brass_dark": lambda: tex_brass(BRASS_DARK, 24),
    "cyan_crystal": lambda: tex_facets((190, 255, 255), CYAN, (20, 120, 150), 31),
    "cyan_crystal_dim": lambda: tex_facets((78, 128, 138), (34, 78, 92), (16, 42, 54), 32, dim=True),
    "cyan_glow": lambda: tex_glow(CYAN, 33),
    "cyan_glow_dim": lambda: tex_glow(CYAN_DIM, 34, 5),
    "star": lambda: tex_star(True, 35),
    "star_dim": lambda: tex_star(False, 36, dim=True),
    "green_crystal": lambda: tex_facets((200, 255, 210), GREEN, (20, 130, 80), 37),
    "green_glow": lambda: tex_glow(GREEN, 38),
    "pylon_column": lambda: tex_pylon_column(),
    "hull_white": lambda: tex_hull(WHITE, WHITE_SHADE, 41),
    "hull_orange": lambda: tex_hull(ORANGE, ORANGE_DARK, 42),
    "graphite": lambda: tex_graphite(),
    "grille": lambda: tex_grille(),
    "fan": lambda: tex_fan(),
    "pipe": lambda: tex_pipe(),
    "cable": lambda: tex_cable(),
    "collector_panel": lambda: tex_collector_panel(),
    "screen": lambda: tex_screen(False),
    "screen_on": lambda: tex_screen(True),
    "screen_wave": lambda: tex_screen_wave(False),
    "screen_wave_on": lambda: tex_screen_wave(True),
    "ember": lambda: tex_ember(),
}

# ----------------------------------------------------------------------------------------------------------------------
# Model builder
# ----------------------------------------------------------------------------------------------------------------------
FACES = ("north", "south", "east", "west", "up", "down")
SIDES = ("north", "south", "east", "west")
AXIS = {"x": 0, "y": 1, "z": 2}


def default_uv(face, f, t):
    """The uv that vanilla computes when a face has none (pixels of a 16 x 16 texture)."""
    return {
        "down": [f[0], 16 - t[2], t[0], 16 - f[2]],
        "up": [f[0], f[2], t[0], t[2]],
        "north": [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]],
        "south": [f[0], 16 - t[1], t[0], 16 - f[1]],
        "west": [f[2], 16 - t[1], t[2], 16 - f[1]],
        "east": [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]],
    }[face]


class Model:
    def __init__(self, name, particle="stone", render_type=None):
        self.name = name
        self.particle = particle
        self.render_type = render_type
        self.elements = []

    def box(self, f, t, tex, rot=None, glow=False, uv=None, label=None):
        """f and t: opposite corners in pixels. tex: a part name, or a dict by face ('side', 'up', 'down', '*' or a face)."""
        f, t = [float(v) for v in f], [float(v) for v in t]
        faces_tex = {}
        for face in FACES:
            if isinstance(tex, str):
                name = tex
            else:
                name = tex.get(face)
                if name is None:
                    name = tex.get("side") if face in SIDES else None
                if name is None:
                    name = tex.get("*")
            if name:
                faces_tex[face] = name
        element = {"from": f, "to": t, "faces": {}}
        if label:
            element["name"] = label
        for face, name in faces_tex.items():
            data = {"uv": [float(v) for v in ((uv or {}).get(face) or default_uv(face, f, t))], "texture": "#" + name}
            if glow:
                data["neoforge_data"] = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
            element["faces"][face] = data
        if rot:
            origin, axis, angle = rot
            assert axis in AXIS and abs(angle) <= 45 and (angle / 22.5) == int(angle / 22.5), rot
            element["rotation"] = {"origin": [float(v) for v in origin], "axis": axis, "angle": float(angle)}
        self.elements.append(element)
        return element

    def bar(self, center, size, yaw, tex, glow=False):
        """A box given by its centre, rotated around Y by yaw degrees about its own centre."""
        c = center
        f = [c[i] - size[i] / 2 for i in range(3)]
        t = [c[i] + size[i] / 2 for i in range(3)]
        return self.box(f, t, tex, rot=(c, "y", yaw) if yaw else None, glow=glow)

    def ring(self, c, r, thick, height, plane, tex, glow=False, length=None, ks=range(8)):
        """An octagonal ring of eight bars. plane: the axis the ring turns around ('y' = lying flat)."""
        a_i, b_i = {"y": (0, 2), "x": (1, 2), "z": (0, 1)}[plane]
        n_i = AXIS[plane]
        length = length or (0.8284 * r + thick * 0.9)
        for k in ks:
            th = math.radians(45 * k)
            pa, pb = c[a_i] + r * math.cos(th), c[b_i] + r * math.sin(th)
            ta, tb = -math.sin(th), math.cos(th)
            ang = round(math.degrees(math.atan2(tb, ta)) / 45) * 45 % 180
            center = list(c)
            center[a_i], center[b_i] = pa, pb
            size = [0, 0, 0]
            size[n_i] = height
            if ang == 0:
                size[a_i], size[b_i], rot_a = length, thick, 0
            elif ang == 90:
                size[a_i], size[b_i], rot_a = thick, length, 0
            else:
                size[a_i], size[b_i] = length, thick
                rot_a = (-45 if ang == 45 else 45) if plane == "y" else (45 if ang == 45 else -45)
            f = [center[i] - size[i] / 2 for i in range(3)]
            t = [center[i] + size[i] / 2 for i in range(3)]
            self.box(f, t, tex, rot=(center, plane, rot_a) if rot_a else None, glow=glow)

    def gem(self, c, w, h, tex, glow=False):
        """A crystal: three stacked tiers, each a box plus the same box turned 45 degrees (an eight pointed footprint)."""
        cx, cy, cz = c
        tiers = ((w * 0.45, h * 0.18, -h * 0.5), (w * 0.9, h * 0.22, -h * 0.32), (w, h * 0.2, -h * 0.1),
                 (w * 0.9, h * 0.2, h * 0.1), (w * 0.62, h * 0.18, h * 0.3), (w * 0.3, h * 0.12, h * 0.48))
        for width, hh, dy in tiers:
            y0 = cy + dy
            for yaw in (0, 45):
                self.bar((cx, y0 + hh / 2, cz), (width, hh, width), yaw, tex, glow)

    def textures(self):
        used = []
        for e in self.elements:
            for face in e["faces"].values():
                key = face["texture"][1:]
                if key not in used:
                    used.append(key)
        return used

    def json(self):
        used = self.textures()
        tex = {k: f"gscore:block/part/{k}" for k in used}
        tex["particle"] = f"gscore:block/part/{self.particle}"
        data = {"parent": "minecraft:block/block", "textures": tex, "elements": self.elements}
        if self.render_type:
            data["render_type"] = self.render_type
        return data


def frame(m, x1, z1, x2, z2, y1, y2, w, tex, label="frame"):
    """A square frame of four bars (open in the middle)."""
    m.box((x1, y1, z1), (x2, y2, z1 + w), tex, label=label + " n")
    m.box((x1, y1, z2 - w), (x2, y2, z2), tex, label=label + " s")
    m.box((x1, y1, z1 + w), (x1 + w, y2, z2 - w), tex, label=label + " w")
    m.box((x2 - w, y1, z1 + w), (x2, y2, z2 - w), tex, label=label + " e")


def corners(inset_lo, inset_hi, y1, y2, tex, m, size=2, glow=False):
    """Four square posts at the corners of the square [inset_lo, inset_hi]."""
    for x in (inset_lo, inset_hi - size):
        for z in (inset_lo, inset_hi - size):
            m.box((x, y1, z), (x + size, y2, z + size), tex, glow=glow)


# ----------------------------------------------------------------------------------------------------------------------
# The models
# ----------------------------------------------------------------------------------------------------------------------
def genesis_core():
    m = Model("genesis_core", particle="brass")
    m.box((0, 0, 0), (16, 3, 16), {"side": "rune_band", "up": "stone_light", "down": "stone_deep"}, label="plinth")
    m.box((2, 3, 2), (14, 5, 14), {"side": "stone_light", "up": "stone", "down": "stone"}, label="tier")
    for sx, sz in ((1, 1), (13, 1), (1, 13), (13, 13)):
        m.box((sx, 3, sz), (sx + 2, 11, sz + 2), {"side": "circuit", "up": "brass", "down": "stone"}, label="post")
        m.box((sx - 0.5, 11, sz - 0.5), (sx + 2.5, 12, sz + 2.5), "brass", label="post cap")
    cy = 10.2
    for sx, sz, yaw in ((-1, -1, -45), (1, -1, 45), (-1, 1, 45), (1, 1, -45)):
        m.bar((8 + 4.9 * sx, 10.2, 8 + 4.9 * sz), (3.2, 1, 1), yaw, "brass_dark", glow=False)
    m.ring((8, cy, 8), 5.4, 1, 1, "y", "brass")
    m.ring((8, cy, 8), 4.6, 1, 1, "x", "brass_dark")
    m.ring((8, cy, 8), 3.8, 1, 1, "z", "brass")
    m.gem((8, cy, 8), 3.8, 7.4, "cyan_crystal", glow=True)
    return m


def terraforming_pylon():
    m = Model("terraforming_pylon", particle="stone")
    m.box((3, 0, 3), (13, 2, 13), {"side": "stone_light", "up": "stone", "down": "stone_deep"}, label="base")
    m.box((4, 2, 4), (12, 3, 12), "brass", label="collar")
    # four buttresses leaning against the column
    m.box((7, 3, 3.5), (9, 10, 5.5), "stone_light", rot=((8, 3, 4.5), "x", 22.5), label="fin n")
    m.box((7, 3, 10.5), (9, 10, 12.5), "stone_light", rot=((8, 3, 11.5), "x", -22.5), label="fin s")
    m.box((10.5, 3, 7), (12.5, 10, 9), "stone_light", rot=((11.5, 3, 8), "z", 22.5), label="fin e")
    m.box((3.5, 3, 7), (5.5, 10, 9), "stone_light", rot=((4.5, 3, 8), "z", -22.5), label="fin w")
    m.box((6, 3, 6), (10, 12, 10), {"side": "pylon_column", "up": "green_glow", "down": "stone"}, label="column")
    m.box((5, 12, 5), (11, 13, 11), "brass", label="crown")
    for sx, sz in ((4, 4), (11, 4), (4, 11), (11, 11)):
        m.box((sx, 12, sz), (sx + 1, 15, sz + 1), "brass_dark", label="prong")
    m.gem((8, 14, 8), 3.6, 5, "green_crystal", glow=True)
    return m


def gate_controller(active):
    m = Model("gate_controller_active" if active else "gate_controller", particle="stone")
    rune = "rune_band_on" if active else "rune_band"
    circuit = "circuit_on" if active else "circuit"
    crystal = "cyan_crystal" if active else "cyan_crystal_dim"
    m.box((0, 0, 0), (16, 7, 16), {"side": rune, "up": "stone_light", "down": "stone_deep"}, label="base")
    m.box((0, 7, 0), (16, 8, 16), {"side": "brass", "up": "stone", "down": "stone"}, label="trim")
    # a cross shaped slab, engraved, inlaid in the top
    m.box((1, 8, 6), (15, 9, 10), {"up": circuit, "side": "stone_light", "down": "stone"}, label="slab we")
    m.box((6, 8, 1), (10, 9, 15), {"up": circuit, "side": "stone_light", "down": "stone"}, label="slab ns")
    corners(1, 15, 8, 12, {"side": "stone_light", "up": "brass", "down": "stone"}, m)
    m.box((6, 9, 6), (10, 11, 10), {"side": "stone_light", "up": "brass", "down": "stone"}, label="seat")
    m.gem((8, 14, 8), 3.4, 6.5, crystal, glow=active)
    for sx, sz, yaw in ((-1, -1, -45), (1, -1, 45), (-1, 1, 45), (1, 1, -45)):
        m.bar((8 + 3.2 * sx, 11, 8 + 3.2 * sz), (3, 0.8, 0.8), yaw, "brass")
    return m


def crater_beacon(active):
    m = Model("crater_beacon_active" if active else "crater_beacon", particle="ember")
    m.box((2, 0, 5), (14, 3, 11), {"side": "ember", "up": "stone", "down": "stone_deep"}, label="base ew")
    m.box((5, 0, 2), (11, 3, 14), {"side": "ember", "up": "stone", "down": "stone_deep"}, label="base ns")
    m.bar((8, 1.5, 8), (9.4, 3, 9.4), 45, {"side": "ember", "up": "stone", "down": "stone_deep"})
    m.box((4, 3, 4), (12, 4, 12), "brass", label="collar")
    m.box((6, 4, 6), (10, 9, 10), {"side": "stone_light", "up": "brass", "down": "stone"}, label="stem")
    m.box((7, 4.5, 4.5), (9, 4.5 + 5, 6.5), "brass_dark", rot=((8, 4.5, 5.5), "x", 22.5), label="claw n")
    m.box((7, 4.5, 9.5), (9, 4.5 + 5, 11.5), "brass_dark", rot=((8, 4.5, 10.5), "x", -22.5), label="claw s")
    m.box((9.5, 4.5, 7), (11.5, 4.5 + 5, 9), "brass_dark", rot=((10.5, 4.5, 8), "z", 22.5), label="claw e")
    m.box((4.5, 4.5, 7), (6.5, 4.5 + 5, 9), "brass_dark", rot=((5.5, 4.5, 8), "z", -22.5), label="claw w")
    m.gem((8, 11.4, 8), 3.6, 6, "cyan_crystal" if active else "cyan_crystal_dim", glow=active)
    if active:
        m.ring((8, 11.4, 8), 4.4, 0.8, 0.8, "y", "cyan_glow", glow=True)
    return m


def stellar_engine_core():
    m = Model("stellar_engine_core", particle="brass")
    m.box((0, 0, 0), (16, 3, 16), {"side": "graphite", "up": "stone_light", "down": "stone_deep"}, label="base")
    m.box((0, 3, 0), (16, 4, 16), {"side": "brass", "up": "stone", "down": "stone"}, label="base trim")
    corners(1, 15, 4, 13, {"side": "stone_light", "up": "brass", "down": "stone"}, m, size=2)
    for sx, sz in ((0.5, 0.5), (12.5, 0.5), (0.5, 12.5), (12.5, 12.5)):
        m.box((sx, 13, sz), (sx + 3, 14, sz + 3), "brass", label="cap")
    # the star in a cage of three octagonal rings and four spokes
    cy = 9
    m.ring((8, cy, 8), 5.2, 1, 1, "y", "brass")
    m.ring((8, cy, 8), 4.4, 1, 1, "x", "brass_dark")
    m.ring((8, cy, 8), 3.6, 1, 1, "z", "brass")
    for sx, sz, yaw in ((-1, -1, -45), (1, -1, 45), (-1, 1, 45), (1, 1, -45)):
        m.bar((8 + 5.2 * sx, cy, 8 + 5.2 * sz), (4, 1, 1), yaw, "brass_dark")
    m.gem((8, cy, 8), 4.4, 6.4, "star", glow=True)
    return m


def silence_altar():
    m = Model("silence_altar", particle="stone_deep")
    m.box((0, 0, 0), (16, 2, 16), {"side": "stone_deep", "up": "stone", "down": "stone_deep"}, label="step 1")
    m.box((2, 2, 2), (14, 4, 14), {"side": "rune_band", "up": "stone_light", "down": "stone"}, label="step 2")
    m.box((5, 4, 5), (11, 9, 11), {"side": "stone_light", "up": "stone", "down": "stone"}, label="stem")
    # the bowl: four walls around a dark well
    m.box((3, 9, 3), (13, 10, 13), {"side": "stone", "up": "stone_deep", "down": "stone"}, label="well floor")
    m.box((3, 10, 3), (13, 12, 4), {"side": "circuit", "up": "stone_light", "down": "stone"}, label="wall n")
    m.box((3, 10, 12), (13, 12, 13), {"side": "circuit", "up": "stone_light", "down": "stone"}, label="wall s")
    m.box((3, 10, 4), (4, 12, 12), {"side": "circuit", "up": "stone_light", "down": "stone"}, label="wall w")
    m.box((12, 10, 4), (13, 12, 12), {"side": "circuit", "up": "stone_light", "down": "stone"}, label="wall e")
    for sx, sz, rx, rz in ((2.5, 2.5, 1, 1), (12.5, 2.5, -1, 1), (2.5, 12.5, 1, -1), (12.5, 12.5, -1, -1)):
        m.box((sx, 10, sz), (sx + 1, 15, sz + 1), "stone_light", label="horn")
    m.gem((8, 11.8, 8), 3, 4.6, "cyan_crystal_dim")
    return m


def stellar_lantern(lit):
    m = Model("stellar_lantern_lit" if lit else "stellar_lantern", particle="brass_dark")
    crystal = "cyan_crystal" if lit else "cyan_crystal_dim"
    m.box((3, 0, 3), (13, 2, 13), {"side": "brass_dark", "up": "brass", "down": "stone_deep"}, label="foot")
    m.box((4, 2, 4), (12, 3, 12), "brass", label="foot top")
    for sx, sz in ((3.5, 3.5), (11.5, 3.5), (3.5, 11.5), (11.5, 11.5)):
        m.box((sx, 3, sz), (sx + 1, 12, sz + 1), "brass_dark", label="post")
    m.box((3, 12, 3), (13, 13, 13), "brass", label="shelf")
    m.box((4, 13, 4), (12, 14, 12), "brass_dark", label="cap")
    m.box((6, 14, 6), (10, 15, 10), "brass", label="cap 2")
    m.box((7, 15, 7), (9, 16, 9), "brass_dark", label="finial")
    m.gem((8, 7.6, 8), 4.4, 8, crystal, glow=lit)
    if lit:
        m.ring((8, 7.6, 8), 3.4, 0.6, 0.6, "y", "cyan_glow", glow=True)
    return m


def decoder(lit):
    m = Model("decoder_lit" if lit else "decoder", particle="stone")
    screen = "screen_on" if lit else "screen"
    wave = "screen_wave_on" if lit else "screen_wave"
    crystal = "cyan_crystal" if lit else "cyan_crystal_dim"
    m.box((0, 0, 1), (16, 8, 15), {"side": "stone_light", "north": "circuit_on" if lit else "circuit",
                                     "up": "stone", "down": "stone_deep"}, label="cabinet")
    m.box((0, 8, 1), (16, 9, 15), {"side": "brass", "up": "stone", "down": "stone"}, label="trim")
    # keyboard deck at the front (north), sloping up toward the back
    m.box((2, 9, 2), (14, 10, 7.5), {"*": "graphite", "up": wave}, rot=((8, 9, 4.75), "x", -22.5), label="deck")
    # reader: a brass cradle with a crystal slot
    m.box((6.5, 9, 7), (9.5, 10, 11), "brass", label="reader base")
    m.box((6, 10, 7.5), (6.8, 12.5, 10.5), "brass_dark", label="reader w")
    m.box((9.2, 10, 7.5), (10, 12.5, 10.5), "brass_dark", label="reader e")
    m.gem((8, 11.2, 9), 1.9, 3.2, crystal, glow=lit)
    # standing screen at the back, leaning
    m.box((2, 9, 11), (14, 15, 13), {"side": "graphite", "up": "brass", "north": screen, "down": "graphite"},
          uv={"north": [0, 0, 16, 16]}, rot=((8, 9, 12), "x", 22.5), label="screen")
    m.box((6, 9, 12.5), (10, 13, 14.5), "graphite", label="screen back")
    return m


def archive_terminal():
    m = Model("archive_terminal", particle="stone")
    m.box((1, 0, 1), (15, 2, 15), {"side": "stone_light", "up": "stone", "down": "stone_deep"}, label="foot")
    m.box((3, 2, 3), (13, 3, 13), "brass", label="foot trim")
    m.box((4, 3, 4), (12, 12, 12), {"side": "circuit", "north": "screen_wave_on", "up": "stone_light", "down": "stone"},
          label="stele")
    m.box((3, 12, 3), (13, 13, 13), "brass", label="crown")
    for sx, sz in ((3, 3), (11, 3), (3, 11), (11, 11)):
        m.box((sx, 13, sz), (sx + 2, 15, sz + 2), "brass_dark", label="claw")
    m.gem((8, 14.4, 8), 3, 3.2, "cyan_crystal", glow=True)
    m.box((6, 5, 3.4), (10, 10, 4), {"north": "screen_wave_on", "*": "graphite"},
          uv={"north": [0, 0, 16, 16]}, glow=True, label="screen")
    return m


def oxygen_collector():
    m = Model("oxygen_collector", particle="hull_white")
    m.box((0, 0, 0), (16, 2, 16), {"side": "graphite", "up": "graphite", "down": "graphite"}, label="frame")
    m.box((0, 2, 0), (16, 3, 16), "hull_orange", label="orange band")
    m.box((1, 3, 1), (15, 11, 15), {"side": "collector_panel", "up": "hull_white", "down": "graphite"}, label="housing")
    # intake grilles on the north and south faces, framed in graphite
    for z0, z1, gf in ((0, 1, "north"), (15, 16, "south")):
        m.box((3, 4, z0), (13, 10, z1), {gf: "grille", "up": "graphite", "down": "graphite", "east": "graphite",
                                         "west": "graphite", "north": "graphite", "south": "graphite", gf: "grille"},
              label="grille " + gf)
    # fluid fittings on the east and west faces
    for x0, x1, name in ((0, 2, "w"), (14, 16, "e")):
        pass
    m.box((14, 5, 5), (16, 9, 11), {"*": "pipe"}, label="pipe e")
    m.box((15, 4.5, 4.5), (16, 9.5, 11.5), "hull_orange", label="collar e")
    m.box((0, 5, 5), (2, 9, 11), {"*": "pipe"}, label="pipe w")
    m.box((0, 4.5, 4.5), (1, 9.5, 11.5), "hull_orange", label="collar w")
    # the fan on top, in a shroud
    m.box((2, 11, 2), (14, 12, 14), "graphite", label="shroud base")
    m.box((2, 12, 2), (14, 13, 3), "hull_white", label="shroud n")
    m.box((2, 12, 13), (14, 13, 14), "hull_white", label="shroud s")
    m.box((2, 12, 3), (3, 13, 13), "hull_white", label="shroud w")
    m.box((13, 12, 3), (14, 13, 13), "hull_white", label="shroud e")
    m.box((3, 12, 3), (13, 12.2, 13), {"up": "fan", "*": "graphite"}, label="fan disc")
    m.box((7, 12.2, 7), (9, 13.6, 9), "hull_orange", label="hub")
    for yaw, along_x in ((0, True), (0, False), (45, True), (-45, True)):
        size = (8, 0.5, 1.4) if along_x else (1.4, 0.5, 8)
        m.bar((8, 12.5, 8), size, yaw, "pipe")
    # two vertical vent stacks
    m.box((3, 11, 3), (5, 11.5, 5), "hull_orange", label="mark")
    return m


def stellar_harvester(lit):
    m = Model("stellar_harvester_lit" if lit else "stellar_harvester", particle="brass_dark")
    shard = "star" if lit else "star_dim"
    m.box((0, 0, 0), (16, 3, 16), {"side": "graphite", "up": "stone_light", "down": "graphite"}, label="base")
    m.box((0, 3, 0), (16, 4, 16), {"side": "brass_dark", "up": "stone", "down": "stone"}, label="base trim")
    m.box((4, 4, 4), (12, 6, 12), {"side": "brass", "up": "brass_dark", "down": "stone"}, label="cradle cup")
    m.box((6, 6, 6), (10, 7, 10), "brass", label="cradle seat")
    # a cradle made of two crossed half rings holds the shard
    m.ring((8, 11, 8), 4.6, 1.2, 1.2, "x", "brass", ks=range(2, 7))
    m.ring((8, 11, 8), 4.2, 1.2, 1.2, "z", "brass_dark", ks=(4, 5, 6, 7, 0))
    for sx, sz in ((2, 2), (12, 2), (2, 12), (12, 12)):
        m.box((sx, 4, sz), (sx + 2, 6, sz + 2), "brass_dark", label="stud")
    m.gem((8, 11, 8), 4.6, 8.4, shard, glow=lit)
    # cables going out to the sides, with a clamp
    for (f, t, c1, c2) in (((14, 4, 7.2), (16, 5.4, 8.8), (13, 4, 6.6), (14, 6, 9.4)),
                           ((0, 4, 7.2), (2, 5.4, 8.8), (2, 4, 6.6), (3, 6, 9.4)),
                           ((7.2, 4, 14), (8.8, 5.4, 16), (6.6, 4, 13), (9.4, 6, 14)),
                           ((7.2, 4, 0), (8.8, 5.4, 2), (6.6, 4, 2), (9.4, 6, 3))):
        m.box(f, t, "cable", label="cable")
        m.box(c1, c2, "brass_dark", label="clamp")
    return m


def silence_trophy():
    m = Model("silence_trophy", particle="brass")
    m.box((2, 0, 2), (14, 2, 14), {"side": "stone_deep", "up": "stone", "down": "stone_deep"}, label="plinth")
    m.box((4, 2, 4), (12, 4, 12), {"side": "rune_band", "up": "brass", "down": "stone"}, label="step")
    m.box((6, 4, 6), (10, 6, 10), "brass", label="neck")
    for sx, sz, yaw in ((-1, -1, -45), (1, -1, 45), (-1, 1, 45), (1, 1, -45)):
        m.bar((8 + 2.4 * sx, 7, 8 + 2.4 * sz), (2.6, 3, 0.9), yaw, "brass_dark")
    m.gem((8, 9.6, 8), 4.8, 8, "star", glow=True)
    m.ring((8, 9.6, 8), 4.6, 0.7, 0.7, "x", "brass")
    return m


MODELS = [genesis_core(), terraforming_pylon(), gate_controller(False), gate_controller(True), crater_beacon(False),
          crater_beacon(True), stellar_engine_core(), silence_altar(), stellar_lantern(False), stellar_lantern(True),
          decoder(False), decoder(True), archive_terminal(), oxygen_collector(), stellar_harvester(False),
          stellar_harvester(True), silence_trophy()]


# ----------------------------------------------------------------------------------------------------------------------
# Output and checks
# ----------------------------------------------------------------------------------------------------------------------
def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def generate():
    PART.mkdir(parents=True, exist_ok=True)
    for name, fn in TEXTURES.items():
        fn().save(PART / f"{name}.png")
    for m in MODELS:
        write_json(ASSETS / f"models/block/{m.name}.json", m.json())


def check():
    errors = []
    for m in MODELS:
        data = json.loads((ASSETS / f"models/block/{m.name}.json").read_text(encoding="utf-8"))
        for key, ref in data["textures"].items():
            ns, _, path = ref.partition(":")
            if ns != "gscore" or not (ASSETS / "textures" / f"{path}.png").exists():
                errors.append(f"{m.name}: texture {key} -> {ref} missing")
        for e in data["elements"]:
            for face, fd in e["faces"].items():
                if fd["texture"][1:] not in data["textures"]:
                    errors.append(f"{m.name}: face {face} uses unknown #{fd['texture'][1:]}")
            for i in range(3):
                if not (-16 <= e["from"][i] <= 32 and -16 <= e["to"][i] <= 32):
                    errors.append(f"{m.name}: element out of range {e['from']} {e['to']}")
    for path in (ASSETS / "blockstates").glob("*.json"):
        for variant in json.loads(path.read_text(encoding="utf-8")).get("variants", {}).values():
            for v in variant if isinstance(variant, list) else [variant]:
                ns, _, mp = v["model"].partition(":")
                if not (ASSETS / "models" / f"{mp}.json").exists():
                    errors.append(f"{path.name}: model {v['model']} missing")
    for path in (ASSETS / "models").rglob("*.json"):
        data = json.loads(path.read_text(encoding="utf-8"))
        parent = data.get("parent", "")
        if parent.startswith("gscore:") and not (ASSETS / "models" / f"{parent.partition(':')[2]}.json").exists():
            errors.append(f"{path.name}: parent {parent} missing")
        for ref in data.get("textures", {}).values():
            if ref.startswith("gscore:") and not (ASSETS / "textures" / f"{ref.partition(':')[2]}.png").exists():
                errors.append(f"{path.name}: texture {ref} missing")
    return errors


# ----------------------------------------------------------------------------------------------------------------------
# Isometric contact sheet (a small z-buffer rasteriser, same uv rules as the game)
# ----------------------------------------------------------------------------------------------------------------------
def rotation_matrix(axis, deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    if axis == "x":
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == "y":
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def face_quad(face, f, t, uv):
    """Corner P0 and edges E1 (u direction), E2 (v direction) of a face, in pixels."""
    u1, v1, u2, v2 = uv
    x1, y1, z1 = f
    x2, y2, z2 = t
    if face == "north":
        return np.array([x2, y2, z1]), np.array([x1 - x2, 0, 0]), np.array([0, y1 - y2, 0])
    if face == "south":
        return np.array([x1, y2, z2]), np.array([x2 - x1, 0, 0]), np.array([0, y1 - y2, 0])
    if face == "west":
        return np.array([x1, y2, z1]), np.array([0, 0, z2 - z1]), np.array([0, y1 - y2, 0])
    if face == "east":
        return np.array([x2, y2, z2]), np.array([0, 0, z1 - z2]), np.array([0, y1 - y2, 0])
    if face == "up":
        return np.array([x1, y2, z1]), np.array([x2 - x1, 0, 0]), np.array([0, 0, z2 - z1])
    return np.array([x1, y1, z2]), np.array([x2 - x1, 0, 0]), np.array([0, 0, z1 - z2])


NORMAL = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}
LIGHT = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}


def render(model_json, size=300, yaw_deg=0, elev=30, tex_cache={}):
    """Draws one model. yaw_deg 0 looks from the north west corner (north face left, west face right)."""
    scale = size / 26.0
    yaw = math.radians(45 + yaw_deg)
    lh = np.array([math.cos(yaw), 0, math.sin(yaw)])           # horizontal look direction
    e = math.radians(elev)
    fwd = np.array([lh[0] * math.cos(e), -math.sin(e), lh[2] * math.cos(e)])
    right = np.cross(fwd, np.array([0, 1, 0]))
    right /= np.linalg.norm(right)
    up = np.cross(right, fwd)
    if up[1] < 0:
        up = -up
    if np.dot(np.cross(right, up), fwd) > 0:
        right = -right
    W = H = size
    color = np.zeros((H, W, 4), dtype=np.float32)
    zbuf = np.full((H, W), 1e9, dtype=np.float32)
    center = np.array([8.0, 8.0, 8.0])
    tex = {}
    for key, ref in model_json["textures"].items():
        path = ASSETS / "textures" / (ref.partition(":")[2] + ".png")
        if key != "particle":
            tex[key] = np.array(Image.open(path).convert("RGBA"))

    def proj(p):
        d = p - center
        return np.array([W / 2 + scale * np.dot(d, right), H * 0.52 - scale * np.dot(d, up)])

    for el in model_json["elements"]:
        f, t = el["from"], el["to"]
        rot = el.get("rotation")
        for face, fd in el["faces"].items():
            p0, e1, e2 = face_quad(face, f, t, fd["uv"])
            n = np.array(NORMAL[face], dtype=float)
            if rot:
                m = rotation_matrix(rot["axis"], rot["angle"])
                o = np.array(rot["origin"])
                p0 = m @ (p0 - o) + o
                e1, e2, n = m @ e1, m @ e2, m @ n
            if np.dot(n, fwd) >= -1e-6:
                continue
            s0, s1, s2 = proj(p0), proj(p0 + e1) - proj(p0), proj(p0 + e2) - proj(p0)
            det = s1[0] * s2[1] - s1[1] * s2[0]
            if abs(det) < 1e-6:
                continue
            pts = [s0, s0 + s1, s0 + s2, s0 + s1 + s2]
            x0 = max(0, int(math.floor(min(p[0] for p in pts))))
            x1 = min(W - 1, int(math.ceil(max(p[0] for p in pts))))
            y0 = max(0, int(math.floor(min(p[1] for p in pts))))
            y1 = min(H - 1, int(math.ceil(max(p[1] for p in pts))))
            if x1 < x0 or y1 < y0:
                continue
            xs, ys = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
            dx, dy = xs - s0[0], ys - s0[1]
            a = (dx * s2[1] - dy * s2[0]) / det
            b = (s1[0] * dy - s1[1] * dx) / det
            inside = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
            if not inside.any():
                continue
            u1, v1, u2, v2 = fd["uv"]
            img = tex[fd["texture"][1:]]
            tx = np.clip(((u1 + a * (u2 - u1)) / 16 * img.shape[1]).astype(int), 0, img.shape[1] - 1)
            ty = np.clip(((v1 + b * (v2 - v1)) / 16 * img.shape[0]).astype(int), 0, img.shape[0] - 1)
            px = img[ty, tx].astype(np.float32)
            depth = np.dot(p0 - center, fwd) + a * np.dot(e1, fwd) + b * np.dot(e2, fwd)
            glow = "neoforge_data" in fd
            lit = 1.0 if glow else LIGHT[face]
            sub = zbuf[y0:y1 + 1, x0:x1 + 1]
            win = inside & (depth < sub) & (px[..., 3] > 10)
            sub[win] = depth[win]
            col = color[y0:y1 + 1, x0:x1 + 1]
            col[win, :3] = px[win, :3] * lit
            col[win, 3] = 255
    return Image.fromarray(np.clip(color, 0, 255).astype(np.uint8), "RGBA")


def sheet(path, per_row=5, size=300):
    names = [m.name for m in MODELS]
    tiles = []
    for name in names:
        data = json.loads((ASSETS / f"models/block/{name}.json").read_text(encoding="utf-8"))
        tiles.append((name, render(data, size)))
    from PIL import ImageDraw
    rows = (len(tiles) + per_row - 1) // per_row
    out = Image.new("RGBA", (per_row * size, rows * (size + 18)), (58, 62, 74, 255))
    d = ImageDraw.Draw(out)
    for i, (name, im) in enumerate(tiles):
        x, y = (i % per_row) * size, (i // per_row) * (size + 18)
        out.alpha_composite(im, (x, y + 18))
        d.text((x + 6, y + 3), name, fill=(235, 240, 245, 255))
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    out.convert("RGB").save(path)


def views(names, path, size=520, angles=((0, 30), (180, 30), (0, 90))):
    """Several views of some models: python tools/gen_models.py --view genesis_core,decoder out.png"""
    from PIL import ImageDraw
    out = Image.new("RGBA", (len(angles) * size, len(names) * size), (58, 62, 74, 255))
    d = ImageDraw.Draw(out)
    for j, name in enumerate(names):
        data = json.loads((ASSETS / f"models/block/{name}.json").read_text(encoding="utf-8"))
        for i, (yaw, elev) in enumerate(angles):
            out.alpha_composite(render(data, size, yaw, elev), (i * size, j * size))
        d.text((6, j * size + 3), name, fill=(235, 240, 245, 255))
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    out.convert("RGB").save(path)


def main():
    args = sys.argv[1:]
    if "--view" in args:
        i = args.index("--view")
        generate()
        views(args[i + 1].split(","), args[i + 2])
        return 0
    if "--check" not in args:
        generate()
    errors = check()
    if errors:
        print("\n".join(errors))
        return 1
    print(f"{len(MODELS)} models and {len(TEXTURES)} textures, no missing texture or model")
    if "--sheet" in args:
        target = args[args.index("--sheet") + 1]
        sheet(target)
        print("sheet:", target)
    return 0


if __name__ == "__main__":
    sys.exit(main())
