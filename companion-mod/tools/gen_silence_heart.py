"""Generates every asset of the Heart of the Silence milestone. Needs Pillow.

Usage: python tools/gen_silence_heart.py

Writes, under src/main/resources/assets/gscore:
  geo/entity/silence_heart.geo.json               GeckoLib model: a dark core, three tilted octagonal rings, small shards
  animations/entity/silence_heart.animation.json  idle, cast, death
  textures/entity/silence_heart.png               64x64 skin
  textures/entity/silence_heart_glowing.png       emissive layer, same UVs
  textures/block/stellar_lantern_*.png            the lantern (metal, glass out, glass lit)
  textures/block/silence_trophy_*.png             the trophy
  textures/item/star_heart.png, shadow_orb.png
  blockstates/models of the lantern and of the trophy, item models of the new items
and under src/main/resources/data/gscore:
  loot_table/entities/silence_heart.json, loot_table/blocks/silence_trophy.json, advancement/endgame/ending.json

Nothing is downloaded. Every random choice uses a fixed seed, so two runs give the same bytes.

Model note: lengths are in pixels (16 to the block). The entity box is 3.6 x 4 blocks, so the centre of the heart is 32 px above
the feet. Faces use explicit UVs so that the 64x64 skin can stay compact.
"""
import json
import sys
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore"
DATA = Path(__file__).resolve().parent.parent / "src/main/resources/data/gscore"
TEX = 64
CENTER_Y = 32

VOID = (22, 18, 34)
VOID_LIGHT = (44, 36, 66)
VIOLET = (110, 70, 190)
CYAN = (90, 235, 255)
CYAN_DIM = (40, 120, 150)
WHITE_HOT = (235, 255, 255)
GOLD = (222, 178, 80)
GOLD_DIM = (120, 94, 46)
STEEL = (54, 58, 70)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(color, delta):
    return tuple(clamp(c + delta) for c in color)


# Regions of the skin
CORE_UV = (0, 0, 16, 16)
RING_UV = (32, 0, 16, 16)
SHARD_UV = (0, 16, 8, 8)


# --------------------------------------------------------------------------------------------
# Model
# --------------------------------------------------------------------------------------------
def face_uv(region, sub=None):
    x, y, w, h = region
    if sub:
        sx, sy, sw, sh = sub
        x, y, w, h = x + sx, y + sy, sw, sh
    return {"uv": [x, y], "uv_size": [w, h]}


def cube(origin, size, region, sub=None, pivot=None, rotation=None):
    entry = {"origin": [round(c, 4) for c in origin], "size": [round(c, 4) for c in size], "uv": {}}
    if pivot is not None:
        entry["pivot"] = [round(c, 4) for c in pivot]
        entry["rotation"] = [round(c, 4) for c in rotation]
    for face in ("north", "south", "east", "west", "up", "down"):
        entry["uv"][face] = face_uv(region, sub)
    return entry


def octagon(radius):
    """Eight segments of a ring in the horizontal plane, centred on the heart: circumradius {radius} px."""
    apothem = radius * math.cos(math.radians(22.5))
    side = 2 * radius * math.sin(math.radians(22.5)) + 1.2
    cubes = []
    for k in range(8):
        angle = k * 45.0
        origin = (apothem - 2.0, CENTER_Y - 1.5, -side / 2)
        size = (4.0, 3.0, side)
        cubes.append(cube(origin, size, RING_UV, sub=(0, 6, 16, 4), pivot=(0, CENTER_Y, 0), rotation=(0, -angle, 0)))
    return cubes


def bone(name, parent=None, pivot=(0, CENTER_Y, 0), rotation=None, cubes=None):
    entry = {"name": name, "pivot": list(pivot)}
    if parent:
        entry["parent"] = parent
    if rotation:
        entry["rotation"] = list(rotation)
    if cubes:
        entry["cubes"] = cubes
    return entry


def build_geo():
    bones = [
        bone("root", pivot=(0, 0, 0)),
        bone("core", "root", cubes=[cube((-18, CENTER_Y - 18, -18), (36, 36, 36), CORE_UV)]),
        bone("shards", "root", cubes=[
            cube((sx * 23 - 3, CENTER_Y + sy * 23 - 3, sz * 23 - 3), (6, 6, 6), SHARD_UV)
            for sx in (-1, 1) for sy in (-1, 1) for sz in (-1, 1)
        ]),
        bone("rings", "root"),
        bone("ring1", "rings", rotation=(0, 0, 0)),
        bone("ring1_spin", "ring1", cubes=octagon(28)),
        bone("ring2", "rings", rotation=(60, 0, 0)),
        bone("ring2_spin", "ring2", cubes=octagon(34)),
        bone("ring3", "rings", rotation=(0, 0, -60)),
        bone("ring3_spin", "ring3", cubes=octagon(40)),
    ]
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.silence_heart",
                "texture_width": TEX,
                "texture_height": TEX,
                "visible_bounds_width": 7,
                "visible_bounds_height": 7,
                "visible_bounds_offset": [0, 2, 0],
            },
            "bones": bones,
        }],
    }


def build_animations():
    z = [0, 0, 0]

    def turns(count):
        return {"0.00": z, "14.00": [0, 360 * count, 0]}

    def scale(*frames):
        return {f"{t:.2f}": [s, s, s] for t, s in frames}

    out = {}
    out["idle"] = {
        "loop": True,
        "animation_length": 14.0,
        "bones": {
            "ring1_spin": {"rotation": turns(1)},
            "ring2_spin": {"rotation": turns(-2)},
            "ring3_spin": {"rotation": turns(3)},
            "shards": {"rotation": {"0.00": z, "14.00": [0, -720, 0]}},
            "core": {"scale": scale((0, 1.0), (3.5, 1.04), (7.0, 1.0), (10.5, 1.04), (14.0, 1.0))},
        },
    }
    out["cast"] = {
        "loop": False,
        "animation_length": 1.5,
        "bones": {
            "rings": {"rotation": {"0.00": z, "1.50": [0, 360, 0]}},
            "core": {"scale": scale((0, 1.0), (0.5, 1.28), (1.0, 1.28), (1.5, 1.0))},
            "shards": {"scale": scale((0, 1.0), (0.5, 1.4), (1.0, 1.4), (1.5, 1.0))},
        },
    }
    out["death"] = {
        "loop": "hold_on_last_frame",
        "animation_length": 4.0,
        "bones": {
            "rings": {"rotation": {"0.00": z, "4.00": [0, 1440, 0]},
                      "scale": scale((0, 1.0), (0.8, 1.5), (3.2, 1.9), (4.0, 0.0))},
            "core": {"scale": scale((0, 1.0), (0.8, 1.25), (3.2, 0.6), (4.0, 0.02))},
            "shards": {"scale": scale((0, 1.0), (0.8, 2.0), (3.2, 3.0), (4.0, 0.0))},
        },
    }
    return {
        "format_version": "1.8.0",
        "animations": {f"animation.silence_heart.{name}": value for name, value in out.items()},
    }


# --------------------------------------------------------------------------------------------
# Skin
# --------------------------------------------------------------------------------------------
def build_skin():
    rng = random.Random(7070)
    skin = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))
    glow = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))

    # Core face: an obsidian-dark ground, cold veins running to a white ember that fills the middle.
    cx, cy, cw, ch = CORE_UV
    for y in range(ch):
        for x in range(cw):
            base = shade(VOID, rng.randint(-5, 7))
            r = math.hypot(x - 7.5, y - 7.5)
            if r > 7.0:
                base = shade(base, -8)
            skin.putpixel((cx + x, cy + y), base + (255,))
    for _ in range(7):
        x, y = rng.choice((0, 15)), rng.randrange(2, 14)
        dx = 1 if x == 0 else -1
        for _ in range(rng.randint(3, 6)):
            if 0 <= x < 16 and 0 <= y < 16:
                skin.putpixel((cx + x, cy + y), VIOLET + (255,))
                glow.putpixel((cx + x, cy + y), shade(VIOLET, -50) + (255,))
            x += dx if rng.random() < 0.7 else 0
            y += rng.choice((-1, 0, 1))
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r <= 5.0:
                level = max(0.0, 1.0 - r / 5.0)
                color = (clamp(30 + 205 * level), clamp(120 + 135 * level), clamp(170 + 85 * level), 255)
                skin.putpixel((cx + x, cy + y), color)
                glow.putpixel((cx + x, cy + y), color)

    # Ring strip: dark metal with a cyan line in the middle two rows (the part of the skin the rings use is rows 6 to 9).
    rx, ry, rw, rh = RING_UV
    for y in range(rh):
        for x in range(rw):
            skin.putpixel((rx + x, ry + y), shade(STEEL, rng.randint(-6, 6) - (10 if y in (6, 9) else 0)) + (255,))
    for x in range(rw):
        for y, color in ((7, CYAN), (8, shade(CYAN, -50))):
            skin.putpixel((rx + x, ry + y), color + (255,))
            glow.putpixel((rx + x, ry + y), color + (255,))
    for x in range(1, rw, 4):
        skin.putpixel((rx + x, ry + 6), GOLD + (255,))
        skin.putpixel((rx + x, ry + 9), GOLD + (255,))

    # Shards: faceted dark crystals with a violet glint.
    sx, sy, sw, sh = SHARD_UV
    for y in range(sh):
        for x in range(sw):
            color = shade(VOID_LIGHT, rng.randint(-8, 10))
            if x in (0, sw - 1) or y in (0, sh - 1):
                color = shade(VOID, -4)
            skin.putpixel((sx + x, sy + y), color + (255,))
    for x, y in ((2, 2), (3, 2), (2, 3)):
        skin.putpixel((sx + x, sy + y), VIOLET + (255,))
        glow.putpixel((sx + x, sy + y), shade(VIOLET, -30) + (255,))
    return skin, glow


# --------------------------------------------------------------------------------------------
# Blocks and items (16x16)
# --------------------------------------------------------------------------------------------
def plate(base, seed, amplitude=5):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                color = shade(base, -22)
            elif edge == 1:
                color = shade(base, 14)
            else:
                color = shade(base, rng.randint(-amplitude, amplitude))
            img.putpixel((x, y), color + (255,))
    return img


def lantern_metal():
    img = plate(shade(STEEL, -6), 301)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img.putpixel((x, y), GOLD + (255,))
    for i in range(3, 13):
        img.putpixel((i, 7), GOLD_DIM + (255,))
    return img


def lantern_glass(lit):
    img = Image.new("RGBA", (16, 16))
    rng = random.Random(311 if lit else 312)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 10.0
            if lit:
                level = max(0.0, 1.0 - d)
                color = (clamp(70 + 180 * level), clamp(190 + 65 * level), clamp(220 + 35 * level))
            else:
                color = shade((26, 40, 52), int(-6 * d) + rng.randint(-3, 3))
            img.putpixel((x, y), color + (255,))
    for i in range(16):
        for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
            r, g, b, a = img.getpixel((x, y))
            img.putpixel((x, y), (clamp(r * 0.6), clamp(g * 0.6), clamp(b * 0.6), a))
    if not lit:
        for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
            img.putpixel((x, y), CYAN_DIM + (255,))
    return img


def trophy(top):
    img = plate(GOLD_DIM if top else shade(VOID, 10), 321 if top else 322)
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = abs(x - cx) + abs(y - cy)
            if top and d <= 4.2:
                img.putpixel((x, y), (GOLD if d > 2 else WHITE_HOT) + (255,))
            if not top:
                if y in (3, 4, 11, 12):
                    img.putpixel((x, y), (GOLD if y in (3, 11) else GOLD_DIM) + (255,))
                if 5 <= y <= 10 and abs(x - cx) + abs(y - 7.5) * 1.3 <= 3.6:
                    img.putpixel((x, y), (CYAN if abs(x - cx) < 1.5 else shade(CYAN, -70)) + (255,))
    return img


def star_heart():
    rng = random.Random(331)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    # an eight pointed star around a lit heart
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            ray = max(abs(dx), abs(dy)) <= 0.9 and r <= 7.4 or abs(abs(dx) - abs(dy)) <= 0.7 and r <= 5.2
            if ray:
                img.putpixel((x, y), shade(GOLD, rng.randint(-14, 10)) + (255,))
            if r <= 4.4:
                level = max(0.0, 1.0 - r / 4.4)
                img.putpixel((x, y), (clamp(60 + 190 * level), clamp(170 + 85 * level), clamp(210 + 45 * level), 255))
            elif r <= 5.4 and not ray:
                img.putpixel((x, y), shade(VOID_LIGHT, rng.randint(-6, 6)) + (255,))
    for x, y in ((6, 6), (7, 6), (6, 7)):
        img.putpixel((x, y), WHITE_HOT + (255,))
    return img


def shadow_orb():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rng = random.Random(341)
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r <= 6.5:
                level = max(0.0, 1.0 - r / 6.5)
                color = (clamp(18 + 70 * level), clamp(10 + 30 * level), clamp(30 + 120 * level))
                if r <= 2.4:
                    color = (clamp(150 + 100 * (1 - r / 2.4)), clamp(210 + 40 * (1 - r / 2.4)), 255)
                img.putpixel((x, y), shade(color, rng.randint(-5, 5)) + (255,))
            elif r <= 7.6 and rng.random() < 0.4:
                img.putpixel((x, y), VIOLET + (120,))
    return img


# --------------------------------------------------------------------------------------------
# JSON files
# --------------------------------------------------------------------------------------------
def lantern_model(glass_texture):
    def box(a, b, texture):
        return {"from": a, "to": b,
                "faces": {face: {"texture": texture} for face in ("north", "south", "east", "west", "up", "down")}}

    elements = [
        box([3, 0, 3], [13, 2, 13], "#metal"),
        box([4, 2, 4], [12, 12, 12], "#glass"),
        box([3, 12, 3], [13, 14, 13], "#metal"),
        box([7, 14, 7], [9, 16, 9], "#metal"),
    ]
    for x in (3, 12):
        for z in (3, 12):
            elements.append(box([x, 2, z], [x + 1, 12, z + 1], "#metal"))
    return {
        "textures": {"metal": "gscore:block/stellar_lantern_metal", "glass": glass_texture,
                     "particle": "gscore:block/stellar_lantern_metal"},
        "elements": elements,
    }


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def save(img, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main():
    write_json(ASSETS / "geo/entity/silence_heart.geo.json", build_geo())
    write_json(ASSETS / "animations/entity/silence_heart.animation.json", build_animations())
    skin, glow = build_skin()
    save(skin, ASSETS / "textures/entity/silence_heart.png")
    save(glow, ASSETS / "textures/entity/silence_heart_glowing.png")

    blocks = ASSETS / "textures/block"
    save(lantern_metal(), blocks / "stellar_lantern_metal.png")
    # Verre de la lanterne redessiné (planche du 2026-12-04, validée par Nicolas) : tools/textures/gscore_propositions.py.
    sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools" / "textures"))
    import gscore_propositions as choix
    save(choix.lanterne_verre(False), blocks / "stellar_lantern_glass_off.png")
    save(choix.lanterne_verre(True), blocks / "stellar_lantern_glass_on.png")
    save(trophy(True), blocks / "silence_trophy_top.png")
    save(trophy(False), blocks / "silence_trophy_side.png")
    # (texture dérivée d'un mod du pack : écrite par tools/textures/gen_galactic.py à la racine du dépôt)
    # save(star_heart(), ASSETS / "textures/item/star_heart.png"); save(shadow_orb(), ASSETS / "textures/item/shadow_orb.png")

    write_json(ASSETS / "blockstates/stellar_lantern.json", {"variants": {
        "lit=false": {"model": "gscore:block/stellar_lantern"},
        "lit=true": {"model": "gscore:block/stellar_lantern_lit"}}})
    write_json(ASSETS / "models/block/stellar_lantern.json", lantern_model("gscore:block/stellar_lantern_glass_off"))
    write_json(ASSETS / "models/block/stellar_lantern_lit.json", lantern_model("gscore:block/stellar_lantern_glass_on"))
    write_json(ASSETS / "models/item/stellar_lantern.json", {"parent": "gscore:block/stellar_lantern_lit"})

    write_json(ASSETS / "blockstates/silence_trophy.json", {"variants": {"": {"model": "gscore:block/silence_trophy"}}})
    write_json(ASSETS / "models/block/silence_trophy.json", {
        "parent": "minecraft:block/cube_column",
        "textures": {"end": "gscore:block/silence_trophy_top", "side": "gscore:block/silence_trophy_side"}})
    write_json(ASSETS / "models/item/silence_trophy.json", {"parent": "gscore:block/silence_trophy"})
    write_json(ASSETS / "models/item/star_heart.json", {"parent": "minecraft:item/generated",
                                                        "textures": {"layer0": "gscore:item/star_heart"}})
    write_json(ASSETS / "models/item/shadow_orb.json", {"parent": "minecraft:item/generated",
                                                        "textures": {"layer0": "gscore:item/shadow_orb"}})

    write_json(DATA / "loot_table/entities/silence_heart.json", {
        "type": "minecraft:entity",
        "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                   "entries": [{"type": "minecraft:item", "name": "gscore:star_heart"}]}],
        "random_sequence": "gscore:entities/silence_heart"})
    write_json(DATA / "loot_table/blocks/silence_trophy.json", {
        "type": "minecraft:block",
        "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                   "entries": [{"type": "minecraft:item", "name": "gscore:silence_trophy",
                                "conditions": [{"condition": "minecraft:survives_explosion"}]}]}],
        "random_sequence": "gscore:blocks/silence_trophy"})
    write_json(DATA / "advancement/endgame/ending.json", {
        "parent": "gscore:endgame/silence",
        "display": {
            "icon": {"id": "gscore:star_heart"},
            "title": {"translate": "advancement.gscore.endgame.ending.title"},
            "description": {"translate": "advancement.gscore.endgame.ending.description"},
            "frame": "challenge",
            "show_toast": True,
            "announce_to_chat": True,
            "hidden": False,
        },
        "criteria": {"completed": {"trigger": "minecraft:impossible"}}})
    print("Heart of the Silence assets written")


if __name__ == "__main__":
    main()
