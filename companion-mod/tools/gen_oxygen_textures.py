"""Draws the textures, models and block states of the oxygen system (jalon 9). Needs Pillow.

Usage: python tools/gen_oxygen_textures.py
Writes into src/main/resources/assets/gscore: textures/block and textures/item, models/block, models/item and blockstates
for oxygen_collector, stellar_harvester (dark and lit), stellar_shard and dead_star_shard.
The drawing is deterministic: running it twice gives the same files.
"""
import json
import random
from pathlib import Path

from PIL import Image

SIZE = 16
ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore"
BLOCK = ASSETS / "textures/block"
ITEM = ASSETS / "textures/item"

MOSS = (44, 68, 56)
MOSS_DARK = (24, 38, 32)
LEAF = (112, 204, 120)
LEAF_DIM = (62, 128, 76)
STEEL = (54, 58, 70)
STEEL_DARK = (28, 30, 38)
GOLD = (214, 172, 84)
GOLD_DIM = (112, 88, 46)
GOLD_HOT = (255, 226, 140)
ASH = (74, 72, 78)
ASH_DARK = (36, 35, 40)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(color, amount):
    return tuple(clamp(c + amount) for c in color)


def base(color, seed, spread=5):
    """A 16x16 noisy plate."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            img.putpixel((x, y), shade(color, rng.randint(-spread, spread)) + (255,))
    return img


def put(img, x, y, color):
    if 0 <= x < SIZE and 0 <= y < SIZE:
        img.putpixel((x, y), tuple(color) + (255,))


def frame(img, edge, inner=None):
    for i in range(SIZE):
        for (x, y) in ((i, 0), (i, SIZE - 1), (0, i), (SIZE - 1, i)):
            put(img, x, y, edge)
    if inner:
        for i in range(1, SIZE - 1):
            for (x, y) in ((i, 1), (i, SIZE - 2), (1, i), (SIZE - 2, i)):
                put(img, x, y, inner)
    for (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
        put(img, x, y, shade(edge, 40))


# ------------------------------------------------------------------ collector

def collector_side():
    img = base(MOSS, 101)
    frame(img, MOSS_DARK, shade(MOSS, 14))
    # a leaf with a stem, drawn on the middle of the plate
    leaf = [
        "....##....",
        "...####...",
        "..######..",
        ".###..###.",
        ".##.##.##.",
        "..######..",
        "...####...",
        "....##....",
    ]
    for j, row in enumerate(leaf):
        for i, ch in enumerate(row):
            if ch == "#":
                put(img, 3 + i, 3 + j, LEAF if (i + j) % 3 else LEAF_DIM)
    for y in range(11, 13):
        put(img, 7, y, LEAF_DIM)
        put(img, 8, y, LEAF_DIM)
    return img


def collector_top():
    img = base(STEEL, 102)
    frame(img, MOSS_DARK, shade(STEEL, 12))
    for y in range(3, 13):
        for x in range(3, 13):
            if (x + y) % 2 == 0:
                put(img, x, y, STEEL_DARK)
            else:
                put(img, x, y, shade(MOSS, 10))
    for (x, y) in ((7, 7), (8, 8), (7, 8), (8, 7)):
        put(img, x, y, LEAF)
    return img


def collector_bottom():
    img = base(MOSS_DARK, 103, 3)
    frame(img, shade(MOSS_DARK, -8))
    return img


# ------------------------------------------------------------------ harvester

def harvester_side(lit):
    img = base(STEEL, 201 + int(lit))
    frame(img, STEEL_DARK, shade(STEEL, 14))
    for x in range(2, 14):
        put(img, x, 3, GOLD_DIM)
        put(img, x, 12, GOLD_DIM)
    # a round window onto the shard
    core = GOLD_HOT if lit else GOLD_DIM
    halo = GOLD if lit else shade(GOLD_DIM, -30)
    for y in range(4, 12):
        for x in range(4, 12):
            d = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if d <= 4.0:
                put(img, x, y, core)
            elif d <= 12.5:
                put(img, x, y, halo)
            elif d <= 17:
                put(img, x, y, STEEL_DARK)
    return img


def harvester_top(lit):
    img = base(STEEL, 203 + int(lit))
    frame(img, STEEL_DARK, shade(STEEL, 14))
    core = GOLD_HOT if lit else GOLD_DIM
    for y in range(SIZE):
        for x in range(SIZE):
            d = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if d <= 5:
                put(img, x, y, core)
            elif d <= 19:
                put(img, x, y, GOLD if lit else shade(GOLD_DIM, -20))
            elif d <= 27:
                put(img, x, y, STEEL_DARK)
    return img


def harvester_bottom():
    img = base(STEEL_DARK, 205, 3)
    frame(img, shade(STEEL_DARK, -8))
    return img


# ------------------------------------------------------------------ shards

STAR = [
    ".......##.......",
    ".......##.......",
    "......####......",
    "......####......",
    "..##..####..##..",
    "...##.####.##...",
    "....########....",
    ".#############..",
    "..############..",
    "....########....",
    "...##.####.##...",
    "..##..####..##..",
    "......####......",
    "......####......",
    ".......##.......",
    ".......##.......",
]


def shard(live):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    rng = random.Random(301 if live else 302)
    light, mid, dark = (GOLD_HOT, GOLD, GOLD_DIM) if live else (ASH, shade(ASH, -16), ASH_DARK)
    outline = (60, 44, 18) if live else (20, 20, 24)
    cells = {(x, y) for y, row in enumerate(STAR) for x, ch in enumerate(row) if ch == "#"}
    for (x, y) in cells:
        d = abs(x - 7.5) + abs(y - 7.5)
        color = light if d < 3 else mid if d < 6.5 else dark
        put(img, x, y, shade(color, rng.randint(-6, 6)))
    for (x, y) in cells:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (x + dx, y + dy)
            if n not in cells and 0 <= n[0] < SIZE and 0 <= n[1] < SIZE:
                put(img, n[0], n[1], outline)
    if not live:
        for (x, y) in ((6, 6), (7, 7), (8, 8), (9, 9), (8, 6), (9, 5)):
            put(img, x, y, ASH_DARK)
    return img


# ------------------------------------------------------------------ files

def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def main():
    BLOCK.mkdir(parents=True, exist_ok=True)
    ITEM.mkdir(parents=True, exist_ok=True)
    collector_side().save(BLOCK / "oxygen_collector_side.png")
    collector_top().save(BLOCK / "oxygen_collector_top.png")
    collector_bottom().save(BLOCK / "oxygen_collector_bottom.png")
    for lit in (False, True):
        suffix = "_lit" if lit else ""
        harvester_side(lit).save(BLOCK / f"stellar_harvester_side{suffix}.png")
        harvester_top(lit).save(BLOCK / f"stellar_harvester_top{suffix}.png")
    harvester_bottom().save(BLOCK / "stellar_harvester_bottom.png")
    # (texture dérivée d'un mod du pack : écrite par tools/textures/gen_galactic.py à la racine du dépôt)
    # shard(True).save(ITEM / "stellar_shard.png"); shard(False).save(ITEM / "dead_star_shard.png")

    models = ASSETS / "models"
    write_json(models / "block/oxygen_collector.json", {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {"top": "gscore:block/oxygen_collector_top", "bottom": "gscore:block/oxygen_collector_bottom",
                     "side": "gscore:block/oxygen_collector_side"},
    })
    for lit in (False, True):
        suffix = "_lit" if lit else ""
        write_json(models / f"block/stellar_harvester{suffix}.json", {
            "parent": "minecraft:block/cube_bottom_top",
            "textures": {"top": f"gscore:block/stellar_harvester_top{suffix}",
                         "bottom": "gscore:block/stellar_harvester_bottom",
                         "side": f"gscore:block/stellar_harvester_side{suffix}"},
        })
    write_json(models / "item/oxygen_collector.json", {"parent": "gscore:block/oxygen_collector"})
    write_json(models / "item/stellar_harvester.json", {"parent": "gscore:block/stellar_harvester"})
    write_json(models / "item/stellar_shard.json", {"parent": "minecraft:item/generated",
                                                   "textures": {"layer0": "gscore:item/stellar_shard"}})
    write_json(models / "item/dead_star_shard.json", {"parent": "minecraft:item/generated",
                                                     "textures": {"layer0": "gscore:item/dead_star_shard"}})
    write_json(ASSETS / "blockstates/oxygen_collector.json", {"variants": {"": {"model": "gscore:block/oxygen_collector"}}})
    write_json(ASSETS / "blockstates/stellar_harvester.json", {"variants": {
        "lit=false": {"model": "gscore:block/stellar_harvester"},
        "lit=true": {"model": "gscore:block/stellar_harvester_lit"},
    }})


if __name__ == "__main__":
    main()
