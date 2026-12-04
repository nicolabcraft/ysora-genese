"""Block models with real 3D elements (Blockbench style) for the machines of gscore. Needs Pillow and numpy.

Usage:
  python tools/gen_models.py                  writes textures, models and blockstates, then checks them
  python tools/gen_models.py --sheet out.png  also draws an isometric contact sheet of every model
  python tools/gen_models.py --check          only checks the models: textures exist, no coplanar faces of two elements (z-fighting),
                                              nothing sticks out of the 0..16 block

Writes into src/main/resources/assets/gscore:
  textures/block/part/*.png   shared 16x16 materials (Architect stone, brass, crystals, Meridian hull, grille, fan...)
  models/block/<block>.json   element models, parent minecraft:block/block (inventory and hand display transforms)
  blockstates/<block>.json    only for blocks that were already declared the same way (no state is added or removed)
The item models already point at the block models and are not touched.

The pieces of the world: Architect science is dark slate stone, cyan glyphs and brass; human Meridian technology is white and
orange hull plates over graphite. The machines (oxygen collector, stellar harvester, decoder) use a steel case geometry (bevelled
box, ribbed lid, slotted plinth, lamps) in their own colours; the relics of the Architects keep their own sculpted shapes.

Animations: textures with a .png.mcmeta (scrolling screens, pulsing crystals) are written as vertical strips of 16 x 16 frames.
Two models are split in a static block model and a part that the client turns (see client/render): the fan of the oxygen
collector and the crystal of the Genesis Core. The matching *_item model holds everything, for the inventory and the hand. Rotated elements follow the vanilla rules (one axis, 22.5 degree steps, 45 at most).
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


# ---- steel case textures of the machines ------------------------------------------------------------------------------
def rivets(img, c, color):
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        put(img, x, y, color)
        put(img, x + 1, y + 1, shade(c, -30))


def tex_plate(base, seed, rivet=None):
    """A bevelled plate: light edge on the upper left, dark edge on the lower right, optional rivets."""
    img = plate(base, seed, 3)
    outline(img, 0, 0, 15, 15, shade(base, -22))
    hline(img, 1, 14, 1, shade(base, 16))
    vline(img, 1, 2, 14, shade(base, 9))
    hline(img, 2, 14, 14, shade(base, -12))
    vline(img, 14, 2, 13, shade(base, -9))
    if rivet:
        rivets(img, base, rivet)
    return img


def tex_lid(base, hi, lo, seed):
    """A lid with horizontal ribs, like a vent hood."""
    img = plate(base, seed, 2)
    outline(img, 0, 0, 15, 15, shade(base, -26))
    for y in range(2, 14, 3):
        hline(img, 2, 13, y, hi)
        hline(img, 2, 13, y + 1, lo)
    vline(img, 1, 1, 14, shade(base, 12))
    return img


def tex_panel(accent, glow, seed):
    """An inset front panel with a small engraved circuit."""
    img = tex_plate(STONE, seed)
    rect(img, 3, 3, 12, 12, STONE_DEEP)
    outline(img, 3, 3, 12, 12, (14, 16, 22))
    hline(img, 4, 11, 4, STONE)
    hline(img, 4, 9, 7, glow)
    vline(img, 9, 7, 10, glow)
    hline(img, 5, 9, 10, glow)
    for p in ((4, 7), (9, 10)):
        put(img, p[0], p[1], accent)
    put(img, 11, 5, accent)
    return img


def tex_vent_stone(accent, seed):
    img = plate(STONE_DEEP, seed, 2)
    outline(img, 0, 0, 15, 15, STONE)
    for y in (2, 5, 8, 11):
        hline(img, 2, 13, y, STONE_LIGHT)
        hline(img, 2, 13, y + 1, STONE)
        hline(img, 2, 13, y + 2, (16, 18, 26))
    hline(img, 2, 13, 14, accent)
    return img


def tex_slit_base(dark, light, slit, slit_hi, slit_lo, seed):
    """The plinth: dark case and four lit slits, the signature of a powered machine."""
    img = plate(dark, seed, 2)
    outline(img, 0, 0, 15, 15, shade(dark, -14))
    hline(img, 1, 14, 1, light)
    hline(img, 1, 14, 2, shade(dark, 8))
    for x in (2, 5, 8, 11):
        rect(img, x, 6, x + 1, 13, slit_lo)
        vline(img, x, 6, 13, slit)
        put(img, x, 6, slit_hi)
    return img


def tex_rail(base, seed):
    img = plate(base, seed, 3)
    vline(img, 0, 0, 15, shade(base, 36))
    vline(img, 1, 0, 15, shade(base, 14))
    vline(img, 15, 0, 15, shade(base, -40))
    return img


def tex_lamp(color, bg, seed):
    img = plate(bg, seed, 2)
    rect(img, 3, 3, 12, 12, color)
    rect(img, 5, 5, 10, 10, mix(color, (255, 255, 255), 0.5))
    outline(img, 0, 0, 15, 15, (14, 16, 22))
    return img


def tex_lamp_off(seed):
    img = plate(STONE_DEEP, seed, 2)
    rect(img, 3, 3, 12, 12, STONE)
    outline(img, 0, 0, 15, 15, (14, 16, 22))
    return img


def tex_lens(hi, mid, lo, seed):
    """The glass of an alarm lamp: ribs like a beacon lens, a lighter middle, darker edges."""
    img = plate(mid, seed, 3)
    for x in range(S):
        rib = (0, 1, 1, 0)[x % 4]
        for y in range(S):
            if rib:
                put(img, x, y, shade(img.getpixel((x, y))[:3], 14))
    rect(img, 4, 3, 11, 12, mix(mid, hi, 0.45))
    rect(img, 6, 5, 9, 10, mix(mid, hi, 0.9))
    hline(img, 0, 15, 0, lo)
    hline(img, 0, 15, 15, lo)
    vline(img, 0, 0, 15, lo)
    vline(img, 15, 0, 15, lo)
    return img


def tex_screen_glass(seed):
    """The dark glass of the oxygen screen: deep teal with faint scanlines and a glint in the upper left corner. The figures are drawn on it by the game."""
    img = plate((6, 22, 28), seed, 1)
    for y in range(0, S, 2):
        hline(img, 0, 15, y, (4, 17, 22))
    rect(img, 1, 1, 3, 1, (30, 70, 80))
    rect(img, 1, 2, 1, 3, (30, 70, 80))
    return img


def tex_flat(color):
    img = Image.new("RGBA", (S, S))
    for y in range(S):
        for x in range(S):
            img.putpixel((x, y), tuple(color) + (255,))
    return img


def tex_deck(on_keys, seed):
    img = plate(STONE_DEEP, seed, 2)
    outline(img, 0, 0, 15, 15, (12, 14, 18))
    for y in (2, 5, 8, 11):
        for x in (2, 5, 8, 11):
            rect(img, x, y, x + 1, y + 1, STONE_LIGHT)
    for x, y in on_keys:
        rect(img, x, y, x + 1, y + 1, CYAN)
    return img


def tex_col_band(seed):
    """White hull with the orange stripe of the Meridian, low on the plate."""
    img = tex_hull(WHITE, WHITE_SHADE, seed)
    rect(img, 1, 11, 14, 12, ORANGE)
    hline(img, 1, 14, 13, ORANGE_DARK)
    return img


def tex_col_lcd(seed):
    """Region 0..11 x 0..4: a small LCD with the leaf that feeds the machine."""
    img = plate(GRAPHITE, seed, 1)
    rect(img, 0, 0, 11, 4, (4, 26, 14))
    outline(img, 0, 0, 11, 4, (18, 92, 52))
    for p in ((5, 1), (6, 1), (4, 2), (5, 2), (6, 2), (7, 2), (5, 3), (6, 3)):
        put(img, p[0], p[1], GREEN)
    put(img, 6, 4, GREEN)
    put(img, 5, 2, GREEN_DARK)
    for x in (1, 2, 9, 10):
        put(img, x, 3, GREEN_DARK)
    return img


def tex_fan_well(seed):
    img = Image.new("RGBA", (S, S))
    rng = random.Random(seed)
    for y in range(S):
        for x in range(S):
            r = math.hypot(x - 7.5, y - 7.5)
            c = GRAPHITE_DEEP if r > 7.6 else (shade(GRAPHITE, -6 * (int(r) % 2)) if r > 2.2 else (20, 22, 28))
            img.putpixel((x, y), shade(c, rng.randint(-2, 2)) + (255,))
    return img


# ---- animated textures: vertical strips of 16 x 16 frames, with a .png.mcmeta ------------------------------------------
def strip(frames):
    out = Image.new("RGBA", (S, S * len(frames)))
    for i, f in enumerate(frames):
        out.paste(f, (0, i * S))
    return out


def pulse_frames(make, n=12, lo=0.74, hi=1.14):
    """The same texture breathing between dim and bright: a brightness scale plus a little white at the top of the beat."""
    base = np.array(make().convert("RGBA")).astype(np.float32)
    frames = []
    for i in range(n):
        k = 0.5 - 0.5 * math.cos(2 * math.pi * i / n)
        f = base.copy()
        f[..., :3] = np.clip(f[..., :3] * (lo + (hi - lo) * k) + 36 * max(0.0, k - 0.6) / 0.4, 0, 255)
        frames.append(Image.fromarray(f.astype(np.uint8), "RGBA"))
    return strip(frames)


def tex_screen_scroll(seed=71):
    """Lines of text that climb the screen: twelve frames, one pixel each, the border stays put."""
    widths = [9, 0, 6, 0, 10, 0, 5, 0, 8, 0, 3, 0]
    frames = []
    for f in range(12):
        img = plate((6, 24, 32), seed, 2)
        for r in range(12):
            w = widths[(r + f) % 12]
            for x in range(2, 2 + w):
                put(img, x, 2 + r, CYAN if (r + f) % 12 == 4 else CYAN_MID)
        outline(img, 0, 0, 15, 15, (24, 92, 106))
        frames.append(img)
    return strip(frames)


def tex_wave_scroll(seed=72):
    """A wave that runs sideways, period of eight pixels so that it loops: the screens of the Archives."""
    frames = []
    for f in range(8):
        img = plate((4, 20, 28), seed, 2)
        for x in range(1, 15):
            y = 8 + int(round(3.2 * math.sin(2 * math.pi * (x + f) / 8)))
            put(img, x, y, CYAN)
            put(img, x, y + 1, CYAN_MID)
        for x in range(1, 15, 3):
            put(img, 1 + (x + f) % 14, 3, CYAN_DIM)
        outline(img, 0, 0, 15, 15, (24, 92, 106))
        frames.append(img)
    return strip(frames)


def tex_deck_blink(seed=73):
    rng = random.Random(seed)
    spots = [(x, y) for x in (2, 5, 8, 11) for y in (2, 5, 8, 11)]
    return strip([tex_deck(rng.sample(spots, 4), 97) for _ in range(4)])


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
    "pipe": lambda: tex_pipe(),
    "cable": lambda: tex_cable(),
    "screen": lambda: tex_screen(False),
    "ember": lambda: tex_ember(),
    # steel case of the machines: stone and brass (decoder, harvester)
    "plate_stone": lambda: tex_plate(STONE, 81, BRASS_LIGHT),
    "plate_dark": lambda: tex_plate(STONE_DEEP, 82),
    "lid_stone": lambda: tex_lid(STONE_LIGHT, (112, 124, 148), (40, 46, 60), 83),
    "lid_brass": lambda: tex_lid(BRASS, BRASS_LIGHT, BRASS_DARK, 84),
    "panel_cyan": lambda: tex_panel(CYAN, CYAN_MID, 85),
    "panel_brass": lambda: tex_panel(BRASS_LIGHT, BRASS, 86),
    "vent_cyan": lambda: tex_vent_stone(CYAN_MID, 87),
    "vent_brass": lambda: tex_vent_stone(BRASS, 88),
    "base_cyan": lambda: tex_slit_base(STONE_DEEP, STONE_LIGHT, CYAN_MID, CYAN, CYAN_DIM, 89),
    "base_brass": lambda: tex_slit_base(STONE_DEEP, STONE_LIGHT, BRASS, BRASS_LIGHT, BRASS_DARK, 90),
    "rail_brass": lambda: tex_rail(BRASS, 91),
    "lamp_cyan": lambda: tex_lamp(CYAN, STONE_DEEP, 92),
    "lamp_gold": lambda: tex_lamp(BRASS_LIGHT, STONE_DEEP, 93),
    "lamp_ember": lambda: tex_lamp(ORANGE, STONE_DEEP, 94),
    "lamp_star": lambda: tex_lamp(STAR_WHITE, STONE_DEEP, 95),
    "lamp_off": lambda: tex_lamp_off(96),
    "deck": lambda: tex_deck([(5, 5), (8, 8)], 97),
    # steel case of the machines: white and orange hull (oxygen collector)
    "col_base": lambda: tex_slit_base(GRAPHITE_DEEP, GRAPHITE, ORANGE, (255, 190, 110), ORANGE_DARK, 101),
    "col_band": lambda: tex_col_band(102),
    "col_lid": lambda: tex_lid((206, 212, 220), (250, 252, 255), (150, 158, 172), 103),
    "col_lcd": lambda: tex_col_lcd(104),
    "fan_well": lambda: tex_fan_well(105),
    "lamp_green": lambda: tex_lamp(GREEN, GRAPHITE_DEEP, 106),
    "lamp_orange": lambda: tex_lamp(ORANGE, GRAPHITE_DEEP, 107),
    "lamp_white": lambda: tex_lamp(WHITE, GRAPHITE_DEEP, 108),
    # lens of the alarm lamp: dark (idle), then red and amber, bright and dim
    "alarm_lens_off": lambda: tex_lens((120, 30, 32), (64, 12, 14), (26, 5, 6), 110),
    "alarm_lens_red_bright": lambda: tex_lens((255, 120, 90), (232, 22, 22), (140, 10, 12), 111),
    "alarm_lens_red_dim": lambda: tex_lens((190, 60, 52), (136, 20, 22), (72, 8, 10), 112),
    "alarm_lens_amber_bright": lambda: tex_lens((255, 226, 110), (255, 164, 20), (170, 96, 6), 113),
    "alarm_lens_amber_dim": lambda: tex_lens((200, 140, 50), (148, 92, 14), (84, 48, 6), 114),
    # oxygen screen: its glass, the cyan edge of its opening, and the white square that the game tints for the figures
    "screen_glass": lambda: tex_screen_glass(115),
    "screen_edge": lambda: plate(CYAN_MID, 116, 2),
    "screen_cell": lambda: tex_flat((255, 255, 255)),
    # animated strips (frametime and interpolation in ANIMATIONS)
    "cyan_crystal_pulse": lambda: pulse_frames(lambda: tex_facets((190, 255, 255), CYAN, (20, 120, 150), 31)),
    "star_pulse": lambda: pulse_frames(lambda: tex_star(True, 35), lo=0.8, hi=1.1),
    "cyan_glow_pulse": lambda: pulse_frames(lambda: tex_glow(CYAN, 33), lo=0.55, hi=1.05),
    "screen_scroll_on": lambda: tex_screen_scroll(),
    "screen_wave_scroll": lambda: tex_wave_scroll(),
    "deck_blink": lambda: tex_deck_blink(),
}

# name -> animation block of the .png.mcmeta. interpolate blends the frames: the pulses are smooth, the screens step.
ANIMATIONS = {
    "cyan_crystal_pulse": {"frametime": 3, "interpolate": True},
    "star_pulse": {"frametime": 3, "interpolate": True},
    "cyan_glow_pulse": {"frametime": 3, "interpolate": True},
    "screen_scroll_on": {"frametime": 4},
    "screen_wave_scroll": {"frametime": 3},
    "deck_blink": {"frametime": 8},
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
            # every other bar is a hair thinner: neighbouring bars overlap at the corners and would share their top plane
            size[n_i] = height - (0.06 if k % 2 else 0)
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
                # the turned copy is a hair lower at both ends: its top and bottom must not lie in the plane of the straight
                # one, or the two fight for the same pixels where they overlap
                trim = 0.03 if yaw else 0.0
                self.bar((cx, y0 + hh / 2, cz), (width, hh - 2 * trim, width), yaw, tex, glow)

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
CORE_CRYSTAL_AT = (8, 10.2, 8)     # pivot of the crystal that the client turns and floats (pixels)


def genesis_core(part="world"):
    """part: 'world' (block model, no crystal), 'crystal' (the part the renderer turns), 'item' (both, for inventory and hand)."""
    m = Model({"world": "genesis_core", "crystal": "genesis_core_crystal", "item": "genesis_core_item"}[part],
              particle="brass")
    if part == "crystal":
        m.gem(CORE_CRYSTAL_AT, 3.8, 7.4, "cyan_crystal_pulse", glow=True)
        return m
    m.box((0, 0, 0), (16, 3, 16), {"side": "rune_band", "up": "stone_light", "down": "stone_deep"}, label="plinth")
    m.box((2, 3, 2), (14, 5, 14), {"side": "stone_light", "up": "stone"}, label="tier")
    for sx, sz in ((1, 1), (13, 1), (1, 13), (13, 13)):
        m.box((sx, 3, sz), (sx + 2, 11, sz + 2), {"side": "circuit", "up": "brass"}, label="post")
        m.box((sx - 0.5, 11, sz - 0.5), (sx + 2.5, 12, sz + 2.5), "brass", label="post cap")
    cy = 10.2
    for sx, sz, yaw in ((-1, -1, -45), (1, -1, 45), (-1, 1, 45), (1, 1, -45)):
        m.bar((8 + 4.9 * sx, 10.2, 8 + 4.9 * sz), (3.2, 1, 1), yaw, "brass_dark", glow=False)
    m.ring((8, cy, 8), 5.4, 1, 1, "y", "brass")
    m.ring((8, cy, 8), 4.6, 1, 1, "x", "brass_dark")
    m.ring((8, cy, 8), 3.8, 1, 1, "z", "brass")
    if part == "item":
        m.gem(CORE_CRYSTAL_AT, 3.8, 7.4, "cyan_crystal_pulse", glow=True)
    return m


def terraforming_pylon():
    m = Model("terraforming_pylon", particle="stone")
    m.box((3, 0, 3), (13, 2, 13), {"side": "stone_light", "up": "stone", "down": "stone_deep"}, label="base")
    m.box((4, 2, 4), (12, 3, 12), "brass", label="collar")
    # four buttresses leaning against the column
    m.box((7, 3, 3.5), (9, 10, 5.5), "stone_light", rot=((8, 3, 4.5), "x", 22.5), label="fin n")
    m.box((7.03, 3, 10.5), (8.97, 10, 12.5), "stone_light", rot=((8, 3, 11.5), "x", -22.5), label="fin s")
    m.box((10.5, 3, 7), (12.5, 10, 9), "stone_light", rot=((11.5, 3, 8), "z", 22.5), label="fin e")
    m.box((3.5, 3, 7.03), (5.5, 10, 8.97), "stone_light", rot=((4.5, 3, 8), "z", -22.5), label="fin w")
    m.box((6, 3, 6), (10, 12, 10), {"side": "pylon_column", "up": "green_glow", "down": "stone"}, label="column")
    m.box((5, 12, 5), (11, 13, 11), "brass", label="crown")
    for sx, sz in ((4, 4), (11, 4), (4, 11), (11, 11)):
        m.box((sx, 12, sz), (sx + 1, 15, sz + 1), "brass_dark", label="prong")
    m.gem((8, 13.9, 8), 3.2, 3.3, "green_crystal", glow=True)
    return m


def gate_controller(active):
    m = Model("gate_controller_active" if active else "gate_controller", particle="stone")
    rune = "rune_band_on" if active else "rune_band"
    circuit = "circuit_on" if active else "circuit"
    crystal = "cyan_crystal_pulse" if active else "cyan_crystal_dim"
    m.box((0, 0, 0), (16, 7, 16), {"side": rune, "up": "stone_light", "down": "stone_deep"}, label="base")
    m.box((0, 7, 0), (16, 8, 16), {"side": "brass", "up": "stone", "down": "stone"}, label="trim")
    # a cross shaped slab, engraved, inlaid in the top
    m.box((1, 8, 6), (15, 9, 10), {"up": circuit, "side": "stone_light", "down": "stone"}, label="slab we")
    m.box((6, 8, 1), (10, 9, 6), {"up": circuit, "side": "stone_light", "down": "stone"}, label="slab n")
    m.box((6, 8, 10), (10, 9, 15), {"up": circuit, "side": "stone_light", "down": "stone"}, label="slab s")
    corners(1, 15, 8, 12, {"side": "stone_light", "up": "brass", "down": "stone"}, m)
    m.box((6, 9, 6), (10, 11, 10), {"side": "stone_light", "up": "brass", "down": "stone"}, label="seat")
    m.gem((8, 13.25, 8), 3.4, 4.4, crystal, glow=active)
    for sx, sz, yaw in ((-1, -1, -45), (1, -1, 45), (-1, 1, 45), (1, 1, -45)):
        m.bar((8 + 3.2 * sx, 11, 8 + 3.2 * sz), (3, 0.8, 0.8), yaw, "brass")
    return m


def crater_beacon(active):
    m = Model("crater_beacon_active" if active else "crater_beacon", particle="ember")
    m.box((2, 0, 5), (14, 3, 11), {"side": "ember", "up": "stone", "down": "stone_deep"}, label="base ew")
    m.box((5, 0, 2), (11, 2.94, 14), {"side": "ember", "up": "stone"}, label="base ns")
    m.bar((8, 1.4, 8), (9.4, 2.8, 9.4), 45, {"side": "ember", "up": "stone"})
    m.box((4, 3, 4), (12, 4, 12), "brass", label="collar")
    m.box((6, 4, 6), (10, 9, 10), {"side": "stone_light", "up": "brass", "down": "stone"}, label="stem")
    m.box((7, 4.5, 4.5), (9, 4.5 + 5, 6.5), "brass_dark", rot=((8, 4.5, 5.5), "x", 22.5), label="claw n")
    m.box((7.03, 4.5, 9.5), (8.97, 4.5 + 5, 11.5), "brass_dark", rot=((8, 4.5, 10.5), "x", -22.5), label="claw s")
    m.box((9.5, 4.5, 7), (11.5, 4.5 + 5, 9), "brass_dark", rot=((10.5, 4.5, 8), "z", 22.5), label="claw e")
    m.box((4.5, 4.5, 7.03), (6.5, 4.5 + 5, 8.97), "brass_dark", rot=((5.5, 4.5, 8), "z", -22.5), label="claw w")
    m.gem((8, 11.4, 8), 3.6, 6, "cyan_crystal_pulse" if active else "cyan_crystal_dim", glow=active)
    if active:
        m.ring((8, 11.4, 8), 4.4, 0.8, 0.8, "y", "cyan_glow_pulse", glow=True)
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
    m.gem((8, cy - 0.1, 8), 4.4, 6.4, "star", glow=True)
    return m


def silence_altar():
    m = Model("silence_altar", particle="stone_deep")
    m.box((0, 0, 0), (16, 2, 16), {"side": "stone_deep", "up": "stone", "down": "stone_deep"}, label="step 1")
    m.box((2, 2, 2), (14, 4, 14), {"side": "rune_band", "up": "stone_light", "down": "stone"}, label="step 2")
    m.box((5, 4, 5), (11, 9, 11), {"side": "stone_light", "up": "stone", "down": "stone"}, label="stem")
    # the bowl: four walls around a dark well
    m.box((3, 9, 3), (13, 10, 13), {"side": "stone", "up": "stone_deep", "down": "stone"}, label="well floor")
    m.box((3, 10, 3), (13, 12, 4), {"side": "circuit", "up": "stone_light"}, label="wall n")
    m.box((3, 10, 12), (13, 12, 13), {"side": "circuit", "up": "stone_light"}, label="wall s")
    m.box((3, 10, 4), (4, 12, 12), {"side": "circuit", "up": "stone_light"}, label="wall w")
    m.box((12, 10, 4), (13, 12, 12), {"side": "circuit", "up": "stone_light"}, label="wall e")
    for sx, sz, rx, rz in ((2.5, 2.5, 1, 1), (12.5, 2.5, -1, 1), (2.5, 12.5, 1, -1), (12.5, 12.5, -1, -1)):
        m.box((sx, 10, sz), (sx + 1, 15, sz + 1), "stone_light", label="horn")
    m.gem((8, 11.8, 8), 3, 4.6, "cyan_crystal_dim")
    return m


def stellar_lantern(lit):
    m = Model("stellar_lantern_lit" if lit else "stellar_lantern", particle="brass_dark")
    crystal = "cyan_crystal_pulse" if lit else "cyan_crystal_dim"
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
        m.ring((8, 7.6, 8), 3.4, 0.6, 0.6, "y", "cyan_glow_pulse", glow=True)
    return m


ALARM_LENS = {"off": 0, "red_bright": 15, "red_dim": 5, "amber_bright": 15, "amber_dim": 5}


def alarm_lamp(kind):
    """The alarm lamp standing on the floor (lens up): a plate with a brass rim, a caged glass lens, a cap. The block state turns it."""
    name = "alarm_lamp" if kind == "off" else f"alarm_lamp_{kind}"
    m = Model(name, particle="brass_dark")
    lens = f"alarm_lens_{kind}"
    m.box((3, 0, 3), (13, 2, 13), {"side": "brass_dark", "up": "plate_dark", "down": "plate_dark"}, label="plate")
    m.box((4, 2, 4), (12, 3, 12), {"side": "plate_dark", "up": "brass", "down": "plate_dark"}, label="rim")
    for sx, sz in ((3, 3), (12, 3), (3, 12), (12, 12)):
        m.box((sx, 2, sz), (sx + 1, 3, sz + 1), "brass", label="bolt")
    m.box((5, 3, 5), (11, 4, 11), "brass_dark", label="neck")
    el = m.box((5.5, 4, 5.5), (10.5, 9.5, 10.5), lens, label="lens")
    for face in el["faces"].values():
        if ALARM_LENS[kind]:
            face["neoforge_data"] = {"block_light": ALARM_LENS[kind], "sky_light": ALARM_LENS[kind], "ambient_occlusion": False}
    for sx, sz in ((4.5, 4.5), (10.5, 4.5), (4.5, 10.5), (10.5, 10.5)):
        m.box((sx, 3.5, sz), (sx + 1, 9.5, sz + 1), "brass_dark", label="post")
    m.box((4, 9.5, 4), (12, 10.5, 12), {"side": "brass", "up": "brass", "down": "brass_dark"}, label="cap")
    m.box((7, 10.5, 7), (9, 11, 9), "brass_dark", label="finial")
    return m


def oxygen_screen():
    """The oxygen screen hanging on a wall, glass toward north: a dark case on the wall, a brass bezel with a cyan edge around a dark
    glass of 14 x 10 pixels. The figures and the gauge are drawn on the glass by the game (client/hud/OxygenScreenRenderer), 2.65 px
    in front of the wall at the plane z = 13.35 of this model; the blockstate turns the model to the four walls."""
    m = Model("oxygen_screen", particle="brass_dark")
    m.box((0, 2, 13.5), (16, 14, 16), {"side": "plate_dark", "north": "screen_glass", "south": "plate_dark"},
          uv={"north": [0, 2, 16, 14]}, label="case")
    m.box((0, 2, 12.5), (1, 14, 13.5), {"side": "brass_dark", "north": "brass", "up": "brass", "down": "brass_dark"}, label="bezel w")
    m.box((15, 2, 12.5), (16, 14, 13.5), {"side": "brass_dark", "north": "brass", "up": "brass", "down": "brass_dark"}, label="bezel e")
    m.box((1, 13, 12.5), (15, 14, 13.5), {"side": "brass_dark", "north": "brass", "up": "brass", "down": "brass_dark"}, label="bezel top")
    m.box((1, 2, 12.5), (15, 3, 13.5), {"side": "brass_dark", "north": "brass", "up": "brass", "down": "brass_dark"}, label="bezel bottom")
    # the cyan edge inside the opening: four thin bars, a hair proud of the glass
    m.box((1, 12.5, 13.0), (15, 13, 13.5), {"north": "screen_edge", "down": "screen_edge"}, label="edge top")
    m.box((1, 3, 13.0), (15, 3.5, 13.5), {"north": "screen_edge", "up": "screen_edge"}, label="edge bottom")
    m.box((1, 3.5, 13.0), (1.5, 12.5, 13.5), {"north": "screen_edge", "east": "screen_edge"}, label="edge w")
    m.box((14.5, 3.5, 13.0), (15, 12.5, 13.5), {"north": "screen_edge", "west": "screen_edge"}, label="edge e")
    return m


def oxygen_screen_blockstate():
    """Facing: the model looks north, turned clockwise to the other walls."""
    return {"variants": {"facing=north": {"model": "gscore:block/oxygen_screen"},
                         "facing=east": {"model": "gscore:block/oxygen_screen", "y": 90},
                         "facing=south": {"model": "gscore:block/oxygen_screen", "y": 180},
                         "facing=west": {"model": "gscore:block/oxygen_screen", "y": 270}}}


def alarm_blockstate():
    """Facing, mode (idle, low, alert), lit (the bright half of the pulse): the model of each state, turned to the face the lamp stands on."""
    rotation = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180},
                "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}
    kinds = {("idle", "false"): "off", ("idle", "true"): "off", ("low", "true"): "amber_bright", ("low", "false"): "amber_dim",
             ("alert", "true"): "red_bright", ("alert", "false"): "red_dim"}
    variants = {}
    for facing, rot in rotation.items():
        for (mode, lit), kind in kinds.items():
            model = "alarm_lamp" if kind == "off" else f"alarm_lamp_{kind}"
            variants[f"facing={facing},lit={lit},mode={mode}"] = dict({"model": f"gscore:block/{model}"}, **rot)
    return {"variants": variants}


def sides(tex, up=None, down=None, **faces):
    d = {"side": tex}
    if up:
        d["up"] = up
    if down:
        d["down"] = down
    d.update(faces)
    return d


def lamp(m, x, y, z, tex, w=1.5, label="lamp"):
    """A pilot light on the front (north) face: a small block that stands 0.6 out of the case."""
    m.box((x, y, z), (x + w, y + w, z + 0.6), {"*": tex}, label=label)


def decoder(lit):
    """Steel case geometry, dark stone, brass trim, cyan screen and crystal."""
    m = Model("decoder_lit" if lit else "decoder", particle="stone")
    screen = "screen_scroll_on" if lit else "screen"
    deck = "deck_blink" if lit else "deck"
    crystal = "cyan_crystal_pulse" if lit else "cyan_crystal_dim"
    m.box((0, 0, 1), (16, 2, 15), sides("base_cyan", "stone_deep", "stone_deep"), label="plinth")
    m.box((1, 2, 2), (15, 8, 15), sides("plate_stone", "plate_dark", "plate_dark", north="panel_cyan", east="vent_cyan",
                                        west="vent_cyan"), label="cabinet")
    m.box((0, 8, 1), (16, 9, 15), sides("brass", "lid_stone", "brass_dark"), label="trim")
    lamp(m, 2, 3, 1.4, "lamp_cyan" if lit else "lamp_off")
    lamp(m, 4.2, 3, 1.4, "lamp_gold" if lit else "lamp_off")
    # keyboard deck at the front (north), sloping up toward the back
    m.box((2, 9, 2), (14, 10, 7.5), {"*": "stone_deep", "up": deck}, rot=((8, 9, 4.75), "x", -22.5), label="deck")
    # reader: a cradle with a crystal slot
    m.box((6.5, 9, 7), (9.5, 10, 11), "stone_deep", label="reader base")
    m.box((6, 10, 7.5), (6.8, 12.5, 10.5), "brass_dark", label="reader w")
    m.box((9.2, 10, 7.5), (10, 12.5, 10.5), "brass_dark", label="reader e")
    m.gem((8, 11.2, 9), 1.9, 3.2, crystal, glow=lit)
    # standing screen at the back, leaning
    m.box((2, 9, 11), (14, 15, 13), {"side": "brass_dark", "up": "brass", "north": screen, "down": "stone_deep"},
          uv={"north": [0, 0, 16, 16]}, rot=((8, 9, 12), "x", 22.5), label="screen")
    m.box((6, 9, 12.5), (10, 13, 14.5), "stone_deep", label="screen back")
    return m


def archive_terminal():
    m = Model("archive_terminal", particle="stone")
    m.box((1, 0, 1), (15, 2, 15), {"side": "stone_light", "up": "stone", "down": "stone_deep"}, label="foot")
    m.box((3, 2, 3), (13, 3, 13), "brass", label="foot trim")
    m.box((4, 3, 4), (12, 12, 12), {"side": "circuit", "north": "screen_wave_scroll", "up": "stone_light", "down": "stone"},
          label="stele")
    m.box((3, 12, 3), (13, 13, 13), "brass", label="crown")
    for sx, sz in ((3, 3), (11, 3), (3, 11), (11, 11)):
        m.box((sx, 13, sz), (sx + 2, 15, sz + 2), "brass_dark", label="claw")
    m.gem((8, 14.0, 8), 3, 3.2, "cyan_crystal", glow=True)
    m.box((6, 5, 3.4), (10, 10, 4), {"north": "screen_wave_scroll", "*": "graphite"},
          uv={"north": [0, 0, 16, 16]}, glow=True, label="screen")
    return m


FAN_Y = 13.5     # top of the roof of the oxygen collector, where the fan shroud starts


def oxygen_collector(part="world"):
    """part: 'world' (no blades), 'rotor' (hub and blades, turned by the client around the Y axis through (8, y, 8)), 'item'."""
    m = Model({"world": "oxygen_collector", "rotor": "oxygen_collector_rotor", "item": "oxygen_collector_item"}[part],
              particle="hull_white")
    y = FAN_Y
    if part in ("rotor", "item"):
        m.box((7, y + 1.2, 7), (9, y + 2.4, 9), "hull_orange", label="hub")
        for (yaw, along_x), thick in zip(((0, True), (0, False), (45, True), (-45, True)), (0.5, 0.44, 0.38, 0.32)):
            size = (8, thick, 1.4) if along_x else (1.4, thick, 8)
            m.bar((8, y + 1.5, 8), size, yaw, "pipe")
    if part == "rotor":
        return m
    m.box((0, 0, 0), (16, 3, 16), sides("col_base", "graphite", "graphite"), label="plinth")
    m.box((1, 3, 1), (15, 12, 15), sides("col_band", "hull_white", "graphite", south="grille"), label="body")
    m.box((0, 12, 0), (16, y, 16), sides("graphite", "col_lid", "graphite"), label="roof")
    # front screen with the leaf, and three pilot lights below it
    m.box((2, 6, 0), (14, 11, 1), {"north": "col_lcd", "*": "graphite"}, uv={"north": [0, 0, 12, 5]}, label="bezel")
    for i, c in enumerate(("lamp_green", "lamp_orange", "lamp_white")):
        lamp(m, 3 + i * 2.2, 4, 0.4, c)
    # the shroud of the fan
    m.box((2, y, 2), (14, y + 1, 14), "graphite", label="shroud base")
    m.box((2, y + 1, 2), (14, y + 2, 3), "hull_white", label="shroud n")
    m.box((2, y + 1, 13), (14, y + 2, 14), "hull_white", label="shroud s")
    m.box((2, y + 1, 3), (3, y + 2, 13), "hull_white", label="shroud w")
    m.box((13, y + 1, 3), (14, y + 2, 13), "hull_white", label="shroud e")
    m.box((3, y + 1, 3), (13, y + 1.2, 13), {"up": "fan_well", "*": "graphite"}, label="fan well")
    # fluid fittings on the east and west faces
    for x0, x1, c0, c1 in ((15, 16, 15.05, 15.6), (0, 1, 0.4, 0.95)):
        m.box((x0, 5, 5.5), (x1, 9, 10.5), "pipe", label="pipe")
        m.box((c0, 4.5, 4.5), (c1, 9.5, 11.5), "hull_orange", label="collar")
    return m


def stellar_harvester(lit):
    """Steel case geometry, dark stone and brass, the shard in a cage of brass rails."""
    m = Model("stellar_harvester_lit" if lit else "stellar_harvester", particle="brass_dark")
    shard = "star_pulse" if lit else "star_dim"
    m.box((0, 0, 0), (16, 3, 16), sides("base_brass", "stone_deep", "stone_deep"), label="plinth")
    m.box((1, 3, 1), (15, 7, 15), sides("plate_stone", "lid_stone", "plate_dark", east="vent_brass", west="vent_brass"),
          label="body")
    m.box((3.5, 3.5, 0), (12.5, 6.5, 1), {"north": "panel_brass", "*": "stone_deep"}, label="hatch")
    lamp(m, 4.6, 4.2, 0.9, "lamp_gold" if lit else "lamp_off")
    lamp(m, 7.2, 4.2, 0.9, "lamp_ember" if lit else "lamp_off")
    lamp(m, 9.8, 4.2, 0.9, "lamp_star" if lit else "lamp_off")
    # the chamber: two crowns, four rails, the shard in the middle
    m.box((3.5, 7, 3.5), (12.5, 8, 12.5), sides("brass_dark", "lid_brass", "stone_deep"), label="ring low")
    for sx, sz in ((3.5, 3.5), (11.5, 3.5), (3.5, 11.5), (11.5, 11.5)):
        m.box((sx, 8, sz), (sx + 1, 14, sz + 1), "rail_brass", label="rail")
    m.box((3.5, 14, 3.5), (12.5, 15, 12.5), sides("brass_dark", "lid_brass", "stone_deep"), label="ring high")
    m.box((5, 15, 5), (11, 16, 11), sides("brass", "lid_brass", "brass"), label="cap")
    m.gem((8, 11.15, 8), 6.0, 6.2, shard, glow=lit)
    # cables out to the sides, with a clamp
    for (f, t, c1, c2) in (((15, 4, 7.2), (16, 5.4, 8.8), (15.3, 3.8, 6.6), (15.9, 6, 9.4)),
                           ((0, 4, 7.2), (1, 5.4, 8.8), (0.1, 3.8, 6.6), (0.7, 6, 9.4)),
                           ((7.2, 4, 15), (8.8, 5.4, 16), (6.6, 3.8, 15.3), (9.4, 6, 15.9))):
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


MODELS = [genesis_core("world"), genesis_core("crystal"), genesis_core("item"), terraforming_pylon(),
          gate_controller(False), gate_controller(True), crater_beacon(False), crater_beacon(True), stellar_engine_core(),
          silence_altar(), stellar_lantern(False), stellar_lantern(True), decoder(False), decoder(True), archive_terminal(),
          oxygen_collector("world"), oxygen_collector("rotor"), oxygen_collector("item"), stellar_harvester(False),
          stellar_harvester(True), silence_trophy(), alarm_lamp("off"), alarm_lamp("red_bright"), alarm_lamp("red_dim"),
          alarm_lamp("amber_bright"), alarm_lamp("amber_dim"), oxygen_screen()]

# what the contact sheet draws: the parts the client turns are shown in place (the *_item models hold everything)
PARTIAL = {"genesis_core", "genesis_core_crystal", "oxygen_collector", "oxygen_collector_rotor"}
# item models that must follow the full model, because the block model lacks the animated part
ITEM_MODELS = {"genesis_core": "genesis_core_item", "oxygen_collector": "oxygen_collector_item"}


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
        meta = PART / f"{name}.png.mcmeta"
        if name in ANIMATIONS:
            write_json(meta, {"animation": ANIMATIONS[name]})
        elif meta.exists():
            meta.unlink()
    for m in MODELS:
        write_json(ASSETS / f"models/block/{m.name}.json", m.json())
    write_json(ASSETS / "blockstates/alarm_lamp.json", alarm_blockstate())
    write_json(ASSETS / "models/item/alarm_lamp.json", {"parent": "gscore:block/alarm_lamp"})
    write_json(ASSETS / "blockstates/oxygen_screen.json", oxygen_screen_blockstate())
    # the icon looks at the glass head on (the model looks north, the default view of an item looks at the south face)
    write_json(ASSETS / "models/item/oxygen_screen.json", {
        "parent": "gscore:block/oxygen_screen",
        "display": {"gui": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.95, 0.95, 0.95]},
                    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
                    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.45, 0.45, 0.45]}}})
    # inventory and hand: the full model, with the part that the world renderer turns
    for block, full in ITEM_MODELS.items():
        write_json(ASSETS / f"models/item/{block}.json", {"parent": f"gscore:block/{full}"})


def check_animations():
    errors = []
    for name in TEXTURES:
        img = Image.open(PART / f"{name}.png")
        w, h = img.size
        meta = PART / f"{name}.png.mcmeta"
        if name in ANIMATIONS:
            if w != S or h % S or h == S or not meta.exists():
                errors.append(f"{name}: animated texture must be {S} wide, several frames tall, with a .mcmeta ({w}x{h})")
        elif (w, h) != (S, S):
            errors.append(f"{name}: static texture is {w}x{h}, not {S}x{S}")
    return errors


def world_quads(data):
    """Every face of every element as (element index, face, unit normal, four corners), rotations applied. Pixels."""
    quads = []
    for index, e in enumerate(data["elements"]):
        rot = e.get("rotation")
        for face, fd in e["faces"].items():
            p0, e1, e2 = face_quad(face, e["from"], e["to"], fd["uv"])
            n = np.array(NORMAL[face], dtype=float)
            if rot:
                m = rotation_matrix(rot["axis"], rot["angle"])
                o = np.array(rot["origin"])
                p0 = m @ (p0 - o) + o
                e1, e2, n = m @ e1, m @ e2, m @ n
            quads.append((index, face, n, [p0, p0 + e1, p0 + e1 + e2, p0 + e2]))
    return quads


def clip_area(subject, clip):
    """Area of the overlap of two convex polygons given as lists of 2D points (Sutherland-Hodgman)."""
    def side(a, b, p):
        return (b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0])

    def orient(poly):
        return sum(poly[k][0] * poly[(k + 1) % len(poly)][1] - poly[(k + 1) % len(poly)][0] * poly[k][1] for k in range(len(poly)))

    if orient(clip) < 0:
        clip = clip[::-1]
    out = subject
    for k in range(len(clip)):
        a, b = clip[k], clip[(k + 1) % len(clip)]
        inp, out = out, []
        for q in range(len(inp)):
            cur, prev = inp[q], inp[q - 1]
            sc, sp = side(a, b, cur), side(a, b, prev)
            if sc >= 0:
                if sp < 0:
                    t = sp / (sp - sc)
                    out.append((prev[0] + t * (cur[0] - prev[0]), prev[1] + t * (cur[1] - prev[1])))
                out.append(cur)
            elif sp >= 0:
                t = sp / (sp - sc)
                out.append((prev[0] + t * (cur[0] - prev[0]), prev[1] + t * (cur[1] - prev[1])))
        if not out:
            return 0.0
    return abs(orient(out)) / 2


def coplanar_faces(name, data, eps=1e-3, min_area=0.1):
    """Faces of two different elements that look the same way, lie in the same plane and overlap: they fight for the pixel
    (z-fighting, a texture that flickers or bleeds through). Rotated elements are included, their faces are put in place first.
    Faces that look opposite ways (two boxes touching) are fine and not reported."""
    groups = {}
    for quad in world_quads(data):
        index, face, n, corners = quad
        n = n / np.linalg.norm(n)
        key = (tuple(int(round(c * 1000)) for c in n), round(float(np.dot(n, corners[0])), 2))
        groups.setdefault(key, []).append(quad)
        # a plane that sits right on a rounding boundary: also file it under the neighbour offset
        groups.setdefault((key[0], round(key[1] + 0.01, 2)), []).append(quad)
    found = set()
    for quads in groups.values():
        for i, (ia, fa, na, ca) in enumerate(quads):
            for ib, fb, nb, cb in quads[i + 1:]:
                if ia == ib or abs(np.dot(na, ca[0]) - np.dot(nb, cb[0])) > eps * 10:
                    continue
                # project on two axes of the plane
                u = ca[1] - ca[0]
                u = u / np.linalg.norm(u)
                v = np.cross(na / np.linalg.norm(na), u)
                pa = [(float(np.dot(c, u)), float(np.dot(c, v))) for c in ca]
                pb = [(float(np.dot(c, u)), float(np.dot(c, v))) for c in cb]
                area = clip_area(pa, pb)
                if area > min_area:
                    la = data["elements"][ia].get("name", f"#{ia}")
                    lb = data["elements"][ib].get("name", f"#{ib}")
                    found.add(f"{name}: coplanar {fa} faces of '{la}' and '{lb}' (elements {min(ia, ib)} and {max(ia, ib)}) overlap {area:.2f} px2")
    return sorted(found)


def rotated_bounds(e):
    """Axis aligned bounds of an element once its rotation is applied (corners of the box turned around the origin)."""
    lo, hi = e["from"], e["to"]
    rot = e.get("rotation")
    corners = [(x, y, z) for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])]
    if rot:
        m = rotation_matrix(rot["axis"], rot["angle"])
        o = np.array(rot["origin"])
        corners = [tuple(m @ (np.array(c) - o) + o) for c in corners]
    return [float(min(c[i] for c in corners)) for i in range(3)], [float(max(c[i] for c in corners)) for i in range(3)]


def out_of_block(name, data, eps=0.01):
    """Elements that stick out of the 0..16 cube (after their rotation): they are cut by the culling or bleed into the neighbours."""
    found = []
    for index, e in enumerate(data["elements"]):
        lo, hi = rotated_bounds(e)
        if min(lo) < -eps or max(hi) > 16 + eps:
            found.append(f"{name}: '{e.get('name', f'#{index}')}' leaves the 0..16 block ({[round(v, 2) for v in lo]} to {[round(v, 2) for v in hi]})")
    return found


def check():
    errors = check_animations()
    for m in MODELS:
        data = json.loads((ASSETS / f"models/block/{m.name}.json").read_text(encoding="utf-8"))
        for key, ref in data["textures"].items():
            ns, _, path = ref.partition(":")
            if ns != "gscore" or not (ASSETS / "textures" / f"{path}.png").exists():
                errors.append(f"{m.name}: texture {key} -> {ref} missing")
        errors += coplanar_faces(m.name, data)
        errors += out_of_block(m.name, data)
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
            tex[key] = np.array(Image.open(path).convert("RGBA"))[:S]      # first frame of an animated strip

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
    names = [m.name for m in MODELS if m.name not in PARTIAL]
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
