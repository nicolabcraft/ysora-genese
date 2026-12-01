"""Draws the 16x16 textures of the Stellar Engine and of the Silence. Needs Pillow.

Usage: python tools/gen_engine_textures.py
The output goes to src/main/resources/assets/gscore/textures/block. The drawing is deterministic, running it twice
gives the same files. The Rift portal texture is an 8 frame animation (16x128).
"""
import math
import random
from pathlib import Path

from PIL import Image

SIZE = 16
FRAMES = 8
OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore/textures/block"

STEEL = (54, 58, 70)
GOLD = (214, 172, 84)
GOLD_DIM = (112, 88, 46)
GOLD_HOT = (255, 226, 140)
NIGHT = (22, 24, 31)
CYAN_OFF = (34, 92, 100)
CYAN_OFF_SOFT = (26, 60, 68)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(color, delta):
    return tuple(clamp(c + delta) for c in color)


def plate(base, seed, amplitude=5):
    """A bevelled square plate with a little noise, the common ground of every block."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            edge = min(x, y, SIZE - 1 - x, SIZE - 1 - y)
            if edge == 0:
                color = shade(base, -22)
            elif edge == 1:
                color = shade(base, 14)
            else:
                color = shade(base, rng.randint(-amplitude, amplitude))
            img.putpixel((x, y), color + (255,))
    return img


def stellar_casing():
    img = plate(STEEL, 201)
    for i in range(3, SIZE - 3):
        for edge in (3, SIZE - 4):
            img.putpixel((i, edge), GOLD_DIM + (255,))
            img.putpixel((edge, i), GOLD_DIM + (255,))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img.putpixel((x, y), GOLD + (255,))
    return img


def stellar_ring(lit):
    img = plate(shade(STEEL, -8), 223)
    band = GOLD_HOT if lit else GOLD_DIM
    edge = GOLD if lit else shade(GOLD_DIM, -24)
    for x in range(1, SIZE - 1):
        img.putpixel((x, 6), edge + (255,))
        img.putpixel((x, 9), edge + (255,))
        for y in (7, 8):
            img.putpixel((x, y), band + (255,))
    # a star on the band: a plus and its diagonals
    cx = cy = 7.5
    for y in range(SIZE):
        for x in range(SIZE):
            d = abs(x - cx) + abs(y - cy)
            if d <= 1.5:
                img.putpixel((x, y), (GOLD_HOT if lit else GOLD) + (255,))
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        img.putpixel((x, y), (GOLD if lit else GOLD_DIM) + (255,))
    return img


def engine_core():
    img = plate(shade(STEEL, -14), 241, amplitude=4)
    cx = cy = (SIZE - 1) / 2
    for y in range(SIZE):
        for x in range(SIZE):
            r = math.hypot(x - cx, y - cy)
            angle = math.atan2(y - cy, x - cx)
            ray = abs(math.cos(angle * 4)) > 0.93  # eight thin rays
            if r <= 2.0:
                img.putpixel((x, y), (255, 248, 214, 255))
            elif r <= 3.4:
                img.putpixel((x, y), GOLD_HOT + (255,))
            elif r <= 6.6 and ray and r > 3.4:
                img.putpixel((x, y), GOLD + (255,))
            elif 4.6 <= r <= 5.4:
                img.putpixel((x, y), shade(GOLD_DIM, 12) + (255,))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img.putpixel((x, y), GOLD + (255,))
    return img


def silent_base(seed):
    """Almost black stone, with a few hairline cracks."""
    img = plate(NIGHT, seed, amplitude=3)
    rng = random.Random(seed + 1)
    for _ in range(3):
        x, y = rng.randrange(3, SIZE - 5), rng.randrange(3, SIZE - 3)
        for step in range(rng.randint(3, 5)):
            img.putpixel((x + step, y + (step % 2)), shade(NIGHT, -8) + (255,))
    return img


def glyph(img, strong):
    """The Architects' diamond around a bar, as in the gates, but burnt out: a faint cyan on black."""
    color = CYAN_OFF if strong else CYAN_OFF_SOFT
    cx = cy = (SIZE - 1) / 2
    for y in range(SIZE):
        for x in range(SIZE):
            d = abs(x - cx) + abs(y - cy)
            if 4.2 <= d <= 5.4:
                img.putpixel((x, y), color + (255,))
    for y in range(5, 11):
        for x in (7, 8):
            img.putpixel((x, y), color + (255,))
    return img


def silent_stone():
    return silent_base(301)


def silent_glyph():
    return glyph(silent_base(307), True)


def altar_top():
    img = silent_base(313)
    cx = cy = (SIZE - 1) / 2
    for y in range(SIZE):
        for x in range(SIZE):
            r = math.hypot(x - cx, y - cy)
            if 5.2 <= r <= 6.4:
                img.putpixel((x, y), CYAN_OFF + (255,))
            elif 2.6 <= r <= 3.4:
                img.putpixel((x, y), CYAN_OFF_SOFT + (255,))
            elif r <= 1.6:
                img.putpixel((x, y), (60, 140, 150, 255))
    return img


def altar_side():
    img = silent_base(317)
    for x in range(2, SIZE - 2):
        img.putpixel((x, 3), CYAN_OFF_SOFT + (255,))
        img.putpixel((x, 12), CYAN_OFF_SOFT + (255,))
    return glyph(img, False)


def rift_portal():
    """Eight frames of a slow vortex, violet and white. Every term is periodic in x, y and time, so frames and tiles loop."""
    strip = Image.new("RGBA", (SIZE, SIZE * FRAMES))
    deep = (20, 10, 56)
    bright = (150, 230, 255)
    for frame in range(FRAMES):
        phase = 2 * math.pi * frame / FRAMES
        for y in range(SIZE):
            for x in range(SIZE):
                u = 2 * math.pi * x / SIZE
                v = 2 * math.pi * y / SIZE
                value = (math.sin(u + phase) + math.sin(v - phase) + math.sin(2 * u + v + 2 * phase)
                         + math.sin(u - 2 * v - phase)) / 4
                t = max(0.0, (value + 1) / 2) ** 1.6
                color = tuple(clamp(deep[i] + (bright[i] - deep[i]) * t) for i in range(3))
                strip.putpixel((x, frame * SIZE + y), color + (clamp(170 + 70 * t),))
    return strip


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    images = {
        "stellar_casing": stellar_casing(),
        "stellar_ring": stellar_ring(False),
        "stellar_ring_lit": stellar_ring(True),
        "stellar_engine_core": engine_core(),
        "silent_stone": silent_stone(),
        "silent_glyph": silent_glyph(),
        "silence_altar_top": altar_top(),
        "silence_altar_side": altar_side(),
        "rift_portal": rift_portal(),
    }
    for name, img in images.items():
        img.save(OUT / f"{name}.png", optimize=True)
        print("wrote", OUT / f"{name}.png")
    (OUT / "rift_portal.png.mcmeta").write_text(
        '{\n  "animation": {\n    "frametime": 3,\n    "interpolate": true\n  }\n}\n', encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
