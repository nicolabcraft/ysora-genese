"""Draws the 16x16 textures of the Gates of the Architects. Needs Pillow.

Usage: python tools/gen_gate_textures.py
The output goes to src/main/resources/assets/gscore/textures/block. The drawing is deterministic,
running it twice gives the same files. The portal texture is an 8 frame animation (16x128).
"""
import math
import random
from pathlib import Path

from PIL import Image

SIZE = 16
FRAMES = 8
OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore/textures/block"

STONE = (44, 50, 64)
GLYPH_DIM = (24, 30, 40)
GLYPH_LIT = (110, 235, 240)
GLYPH_LIT_SOFT = (46, 140, 150)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(color, delta):
    return tuple(clamp(c + delta) for c in color)


def base_stone(seed):
    """Dark ancient stone with a bevelled edge."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            edge = min(x, y, SIZE - 1 - x, SIZE - 1 - y)
            if edge == 0:
                color = shade(STONE, -22)
            elif edge == 1:
                color = shade(STONE, 14)
            else:
                color = shade(STONE, rng.randint(-6, 6) + (-5 if (y // 4) % 2 else 3))
            img.putpixel((x, y), color + (255,))
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        img.putpixel((x, y), shade(STONE, 40) + (255,))
    return img


def engrave(img, glyph, soft):
    """Draws the Architects' glyph: a diamond around a vertical bar with two side ticks."""
    cx = cy = (SIZE - 1) / 2
    for y in range(SIZE):
        for x in range(SIZE):
            d = abs(x - cx) + abs(y - cy)
            if 4.2 <= d <= 5.4:
                img.putpixel((x, y), glyph + (255,))
            elif 5.4 < d <= 6.4 and soft is not None:
                img.putpixel((x, y), soft + (255,))
    for y in range(5, 11):
        for x in (7, 8):
            img.putpixel((x, y), glyph + (255,))
    for x, y in ((4, 7), (4, 8), (11, 7), (11, 8)):
        img.putpixel((x, y), glyph + (255,))
    return img


def gate_frame():
    return engrave(base_stone(101), GLYPH_DIM, None)


def gate_frame_lit():
    return engrave(base_stone(101), GLYPH_LIT, GLYPH_LIT_SOFT)


def controller(active):
    img = base_stone(113)
    cx = cy = (SIZE - 1) / 2
    core = (255, 205, 110) if active else (70, 62, 52)
    ring = (130, 210, 220) if active else (34, 44, 54)
    for y in range(SIZE):
        for x in range(SIZE):
            r = math.hypot(x - cx, y - cy)
            if r <= 2.2:
                img.putpixel((x, y), core + (255,))
            elif r <= 3.4:
                img.putpixel((x, y), shade(ring, -30) + (255,))
            elif 4.4 <= r <= 5.6:
                img.putpixel((x, y), ring + (255,))
            elif 5.6 < r <= 6.6:
                img.putpixel((x, y), shade(STONE, -20) + (255,))
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        img.putpixel((x, y), ((255, 240, 200) if active else (110, 100, 86)) + (255,))
    # four studs between the ring and the corners
    for x, y in ((2, 7), (13, 8), (7, 2), (8, 13)):
        img.putpixel((x, y), (ring if active else shade(ring, 10)) + (255,))
    return img


def portal():
    """Eight frames of a slow swirl. Every term is periodic in x, y and time, so frames and tiles loop."""
    strip = Image.new("RGBA", (SIZE, SIZE * FRAMES))
    deep = (62, 34, 150)
    bright = (96, 224, 255)
    for frame in range(FRAMES):
        phase = 2 * math.pi * frame / FRAMES
        for y in range(SIZE):
            for x in range(SIZE):
                u = 2 * math.pi * x / SIZE
                v = 2 * math.pi * y / SIZE
                value = (math.sin(u + phase) + math.sin(2 * v - phase) + math.sin(u + v + 2 * phase)
                         + math.sin(2 * u - v - phase)) / 4
                t = (value + 1) / 2
                color = tuple(clamp(deep[i] + (bright[i] - deep[i]) * t) for i in range(3))
                alpha = clamp(150 + 80 * t)
                strip.putpixel((x, frame * SIZE + y), color + (alpha,))
    return strip


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, draw in (("gate_frame", gate_frame), ("gate_frame_lit", gate_frame_lit),
                       ("gate_controller", lambda: controller(False)),
                       ("gate_controller_active", lambda: controller(True)), ("gate_portal", portal)):
        draw().save(OUT / f"{name}.png", optimize=True)
        print("wrote", OUT / f"{name}.png")
    (OUT / "gate_portal.png.mcmeta").write_text(
        '{\n  "animation": {\n    "frametime": 3,\n    "interpolate": true\n  }\n}\n', encoding="utf-8")


if __name__ == "__main__":
    main()
