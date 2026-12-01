"""Draws the textures, models and block states of the Archives of the Architects (jalon 8). Needs Pillow.

Usage: python tools/gen_archive_textures.py
Writes into src/main/resources/assets/gscore: textures/block, models/block, models/item and blockstates for
archive_glyph (4 symbols, dark and lit), archive_core, archive_terminal and decoder (dark and lit).
The drawing is deterministic: running it twice gives the same files.
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from gen_engine_textures import CYAN_OFF, CYAN_OFF_SOFT, NIGHT, STEEL, clamp, shade, silent_base  # noqa: E402

SIZE = 16
ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore"
TEXTURES = ASSETS / "textures/block"

CYAN_LIT = (112, 238, 255)
CYAN_GLOW = (40, 120, 140)
CYAN_DIM = (52, 150, 166)


def put(img, x, y, color):
    if 0 <= x < SIZE and 0 <= y < SIZE:
        img.putpixel((x, y), color + (255,))


def line(img, x0, y0, x1, y1, color):
    steps = max(abs(x1 - x0), abs(y1 - y0), 1) * 2
    for i in range(steps + 1):
        t = i / steps
        put(img, round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t), color)


def symbol_pixels(index):
    """Pixels of the four symbols: circle, triangle, cross, wave. Drawn on a 16 x 16 grid."""
    pixels = set()
    c = 7.5
    if index == 0:
        for y in range(SIZE):
            for x in range(SIZE):
                if 4.4 <= math.hypot(x - c, y - c) <= 5.7:
                    pixels.add((x, y))
    elif index == 1:
        scratch = Image.new("RGBA", (SIZE, SIZE))
        for a, b in (((8, 3), (3, 12)), ((3, 12), (12, 12)), ((12, 12), (8, 3))):
            line(scratch, a[0], a[1], b[0], b[1], (255, 255, 255))
        pixels = {(x, y) for y in range(SIZE) for x in range(SIZE) if scratch.getpixel((x, y))[3]}
    elif index == 2:
        scratch = Image.new("RGBA", (SIZE, SIZE))
        for a, b in (((4, 4), (11, 11)), ((4, 11), (11, 4)), ((3, 3), (12, 12)), ((3, 12), (12, 3))):
            line(scratch, a[0], a[1], b[0], b[1], (255, 255, 255))
        pixels = {(x, y) for y in range(SIZE) for x in range(SIZE) if scratch.getpixel((x, y))[3]}
    else:
        for x in range(2, 14):
            for offset in (-3.0, 2.0):
                y = round(7.5 + offset + 1.6 * math.sin((x - 2) * math.pi / 3.0))
                pixels.add((x, y))
    return pixels


def glyph(index, lit):
    img = silent_base(500 + index)
    pixels = symbol_pixels(index)
    if lit:
        for x, y in pixels:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if (x + dx, y + dy) not in pixels:
                    put(img, x + dx, y + dy, CYAN_GLOW)
    for x, y in pixels:
        put(img, x, y, CYAN_LIT if lit else CYAN_OFF)
    # corner studs, so that the block reads as a carved tile and not as plain stone
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        put(img, x, y, CYAN_DIM if lit else CYAN_OFF_SOFT)
    return img


def archive_core():
    img = silent_base(560)
    for y in range(SIZE):
        for x in range(SIZE):
            r = math.hypot(x - 7.5, y - 7.5)
            if 5.2 <= r <= 6.2 or r <= 1.2:
                put(img, x, y, CYAN_OFF)
            elif 2.8 <= r <= 3.4:
                put(img, x, y, CYAN_OFF_SOFT)
    return img


def metal(seed, base, amplitude=4):
    rng = random.Random(seed)
    img = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            put(img, x, y, shade(base, rng.randint(-amplitude, amplitude)))
    return img


def terminal_front():
    img = metal(610, (30, 34, 44))
    for y in range(2, 14):
        for x in range(2, 14):
            put(img, x, y, (10, 22, 28))
    for row, width in ((3, 9), (5, 6), (7, 10), (9, 5), (11, 8)):
        for x in range(3, 3 + width):
            put(img, x, row, CYAN_LIT if row == 3 else CYAN_DIM)
    for x in range(2, 14):
        put(img, x, 1, STEEL)
        put(img, x, 14, STEEL)
    return img


def terminal_side():
    img = metal(611, (30, 34, 44))
    for x in range(SIZE):
        put(img, x, 2, STEEL)
        put(img, x, 13, STEEL)
    for y in (4, 11):
        for x in (3, 12):
            put(img, x, y, CYAN_OFF)
    return img


def terminal_top():
    img = metal(612, (26, 30, 40))
    for i in range(2, 14):
        put(img, i, 2, STEEL)
        put(img, i, 13, STEEL)
        put(img, 2, i, STEEL)
        put(img, 13, i, STEEL)
    return img


def decoder_front(lit):
    img = metal(620, (52, 62, 78))
    screen = (12, 30, 36) if not lit else (14, 62, 72)
    for y in range(2, 9):
        for x in range(2, 14):
            put(img, x, y, screen)
    color = CYAN_LIT if lit else CYAN_OFF
    # the diamond around a bar of the Architects, as on the gates
    for y in range(2, 9):
        for x in range(2, 14):
            d = abs(x - 7.5) + abs(y - 5.0)
            if 2.2 <= d <= 3.2:
                put(img, x, y, color)
    for y in range(3, 8):
        put(img, 7, y, color)
        put(img, 8, y, color)
    # input slot and output slot
    for x in range(3, 7):
        for y in range(10, 14):
            put(img, x, y, (16, 18, 24))
    for x in range(9, 13):
        for y in range(10, 14):
            put(img, x, y, (16, 18, 24))
    for x in range(2, 14):
        put(img, x, 1, shade((52, 62, 78), 18))
        put(img, x, 14, shade((52, 62, 78), -18))
    if lit:
        for x in range(3, 7):
            put(img, x, 12, CYAN_DIM)
    return img


def decoder_side():
    img = metal(621, (52, 62, 78))
    for x in range(SIZE):
        put(img, x, 1, shade((52, 62, 78), 18))
        put(img, x, 14, shade((52, 62, 78), -18))
    for y in range(4, 12):
        put(img, 3, y, CYAN_OFF_SOFT)
        put(img, 12, y, CYAN_OFF_SOFT)
    return img


def decoder_top():
    img = metal(622, (46, 56, 70))
    for i in range(3, 13):
        put(img, i, 3, CYAN_OFF_SOFT)
        put(img, i, 12, CYAN_OFF_SOFT)
        put(img, 3, i, CYAN_OFF_SOFT)
        put(img, 12, i, CYAN_OFF_SOFT)
    return img


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def cube_all(name, texture):
    write_json(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"gscore:block/{texture}"}})


def orientable(name, front, side, top):
    write_json(ASSETS / f"models/block/{name}.json", {
        "parent": "minecraft:block/orientable",
        "textures": {"front": f"gscore:block/{front}", "side": f"gscore:block/{side}", "top": f"gscore:block/{top}"}})


def item(name, model):
    write_json(ASSETS / f"models/item/{name}.json", {"parent": f"gscore:block/{model}"})


YROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def main():
    TEXTURES.mkdir(parents=True, exist_ok=True)
    images = {"archive_core": archive_core(), "archive_terminal_front": terminal_front(), "archive_terminal_side": terminal_side(),
              "archive_terminal_top": terminal_top(), "decoder_front": decoder_front(False), "decoder_front_lit": decoder_front(True),
              "decoder_side": decoder_side(), "decoder_top": decoder_top()}
    for index in range(4):
        images[f"archive_glyph_{index}"] = glyph(index, False)
        images[f"archive_glyph_{index}_lit"] = glyph(index, True)
    for name, img in images.items():
        img.save(TEXTURES / f"{name}.png", optimize=True)

    variants = {}
    for index in range(4):
        cube_all(f"archive_glyph_{index}", f"archive_glyph_{index}")
        cube_all(f"archive_glyph_{index}_lit", f"archive_glyph_{index}_lit")
        variants[f"lit=false,symbol={index}"] = {"model": f"gscore:block/archive_glyph_{index}"}
        variants[f"lit=true,symbol={index}"] = {"model": f"gscore:block/archive_glyph_{index}_lit"}
    write_json(ASSETS / "blockstates/archive_glyph.json", {"variants": variants})
    item("archive_glyph", "archive_glyph_0")

    cube_all("archive_core", "archive_core")
    write_json(ASSETS / "blockstates/archive_core.json", {"variants": {"": {"model": "gscore:block/archive_core"}}})
    item("archive_core", "archive_core")

    orientable("archive_terminal", "archive_terminal_front", "archive_terminal_side", "archive_terminal_top")
    write_json(ASSETS / "blockstates/archive_terminal.json", {"variants": {
        f"facing={facing}": {"model": "gscore:block/archive_terminal", **({"y": y} if y else {})} for facing, y in YROT.items()}})
    item("archive_terminal", "archive_terminal")

    orientable("decoder", "decoder_front", "decoder_side", "decoder_top")
    orientable("decoder_lit", "decoder_front_lit", "decoder_side", "decoder_top")
    states = {}
    for facing, y in YROT.items():
        for lit in (False, True):
            states[f"facing={facing},lit={str(lit).lower()}"] = {"model": "gscore:block/decoder_lit" if lit else "gscore:block/decoder",
                                                                 **({"y": y} if y else {})}
    write_json(ASSETS / "blockstates/decoder.json", {"variants": states})
    item("decoder", "decoder")
    print("wrote", len(images), "textures")


if __name__ == "__main__":
    main()
