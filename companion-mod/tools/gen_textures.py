"""Draws the 16x16 block textures of gscore. Needs Pillow.

Usage: python tools/gen_textures.py
The output goes to src/main/resources/assets/gscore/textures/block. The drawing is
deterministic, running it twice gives the same files.
"""
import math
import random
from pathlib import Path

from PIL import Image

SIZE = 16
OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore/textures/block"


def clamp(v):
    return max(0, min(255, int(v)))


def shade(color, delta):
    return tuple(clamp(c + delta) for c in color)


def noisy(color, rng, amplitude):
    return shade(color, rng.randint(-amplitude, amplitude))


def regolith():
    rng = random.Random(11)
    img = Image.new("RGB", (SIZE, SIZE))
    base = (138, 137, 140)
    for y in range(SIZE):
        for x in range(SIZE):
            img.putpixel((x, y), noisy(base, rng, 9))
    for _ in range(22):
        img.putpixel((rng.randrange(SIZE), rng.randrange(SIZE)), shade(base, -34))
    for _ in range(10):
        img.putpixel((rng.randrange(SIZE), rng.randrange(SIZE)), shade(base, 28))
    for _ in range(4):
        x, y = rng.randrange(SIZE - 1), rng.randrange(SIZE - 1)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            img.putpixel((x + dx, y + dy), shade(base, -22 if dx + dy < 2 else -8))
    return img


def regolith_stone():
    rng = random.Random(23)
    img = Image.new("RGB", (SIZE, SIZE))
    base = (98, 100, 108)
    for y in range(SIZE):
        # faint horizontal strata so the block reads as rock and not as dust
        band = -7 if (y // 3) % 2 else 5
        for x in range(SIZE):
            img.putpixel((x, y), noisy(shade(base, band), rng, 6))
    for _ in range(3):
        x, y = rng.randrange(2, SIZE - 4), rng.randrange(2, SIZE - 2)
        for step in range(rng.randint(3, 5)):
            img.putpixel((x + step, y + (step % 2)), shade(base, -30))
    for _ in range(12):
        img.putpixel((rng.randrange(SIZE), rng.randrange(SIZE)), shade(base, 22))
    return img


def cobbled_regolith_stone():
    rng = random.Random(37)
    seeds = [(rng.uniform(0, SIZE), rng.uniform(0, SIZE)) for _ in range(9)]
    base = (104, 105, 112)
    tones = [rng.randint(-16, 14) for _ in seeds]
    img = Image.new("RGB", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            distances = []
            for index, (sx, sy) in enumerate(seeds):
                # wrap around so the texture tiles without visible seams
                dx = min(abs(x - sx), SIZE - abs(x - sx))
                dy = min(abs(y - sy), SIZE - abs(y - sy))
                distances.append((math.hypot(dx, dy), index))
            distances.sort()
            gap = distances[1][0] - distances[0][0]
            tone = tones[distances[0][1]]
            if gap < 0.9:
                img.putpixel((x, y), shade(base, -48 + rng.randint(-4, 4)))
            else:
                light = 8 if gap > 2.4 else 0
                img.putpixel((x, y), noisy(shade(base, tone + light), rng, 5))
    return img


def genesis_core():
    rng = random.Random(53)
    img = Image.new("RGB", (SIZE, SIZE))
    steel = (58, 64, 74)
    cyan = (96, 240, 226)
    for y in range(SIZE):
        for x in range(SIZE):
            edge = min(x, y, SIZE - 1 - x, SIZE - 1 - y)
            if edge == 0:
                color = shade(steel, -26)
            elif edge == 1:
                color = shade(steel, 20)
            else:
                color = noisy(shade(steel, -14), rng, 4)
            img.putpixel((x, y), color)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img.putpixel((x, y), (150, 158, 170))
    centre = (SIZE - 1) / 2
    for y in range(SIZE):
        for x in range(SIZE):
            radius = math.hypot(x - centre, y - centre)
            if radius <= 2.0:
                img.putpixel((x, y), cyan)
            elif radius <= 3.4:
                img.putpixel((x, y), (28, 96, 100))
            elif 4.2 <= radius <= 5.2:
                img.putpixel((x, y), shade((44, 150, 150), rng.randint(-8, 8)))
            elif 5.2 < radius <= 6.2:
                img.putpixel((x, y), (24, 40, 46))
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        img.putpixel((x, y), (220, 255, 250))
    return img


PYLON_STEEL = (52, 60, 56)
PYLON_GLOW = (110, 235, 140)


def pylon_side():
    rng = random.Random(61)
    img = Image.new("RGB", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            edge = min(x, SIZE - 1 - x)
            if edge == 0:
                color = shade(PYLON_STEEL, -24)
            elif edge == 1:
                color = shade(PYLON_STEEL, 16)
            else:
                color = noisy(shade(PYLON_STEEL, -8), rng, 4)
            img.putpixel((x, y), color)
    # a glowing conduit runs up the middle, with a bright node every 5 pixels
    for y in range(SIZE):
        for x in (7, 8):
            img.putpixel((x, y), (30, 96, 60))
        if y % 5 == 2:
            for x in (6, 7, 8, 9):
                img.putpixel((x, y), PYLON_GLOW)
            for x in (5, 10):
                img.putpixel((x, y), (30, 96, 60))
    return img


def pylon_top():
    rng = random.Random(67)
    img = Image.new("RGB", (SIZE, SIZE))
    centre = (SIZE - 1) / 2
    for y in range(SIZE):
        for x in range(SIZE):
            edge = min(x, y, SIZE - 1 - x, SIZE - 1 - y)
            radius = math.hypot(x - centre, y - centre)
            if edge == 0:
                color = shade(PYLON_STEEL, -24)
            elif edge == 1:
                color = shade(PYLON_STEEL, 16)
            elif radius <= 1.8:
                color = (220, 255, 230)
            elif radius <= 3.2:
                color = PYLON_GLOW
            elif 4.4 <= radius <= 5.4:
                color = shade((40, 130, 80), rng.randint(-8, 8))
            else:
                color = noisy(shade(PYLON_STEEL, -8), rng, 4)
            img.putpixel((x, y), color)
    return img


def pylon_bottom():
    rng = random.Random(71)
    img = Image.new("RGB", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            edge = min(x, y, SIZE - 1 - x, SIZE - 1 - y)
            if edge == 0:
                color = shade(PYLON_STEEL, -30)
            elif edge == 1:
                color = shade(PYLON_STEEL, 4)
            else:
                color = noisy(shade(PYLON_STEEL, -18), rng, 4)
            img.putpixel((x, y), color)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        img.putpixel((x, y), (130, 140, 135))
    return img


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, draw in (("regolith", regolith), ("regolith_stone", regolith_stone),
                       ("cobbled_regolith_stone", cobbled_regolith_stone), ("genesis_core", genesis_core),
                       ("terraforming_pylon_side", pylon_side), ("terraforming_pylon_top", pylon_top),
                       ("terraforming_pylon_bottom", pylon_bottom)):
        draw().save(OUT / f"{name}.png", optimize=True)
        print("wrote", OUT / f"{name}.png")


if __name__ == "__main__":
    main()
