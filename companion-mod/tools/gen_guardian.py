"""Generates every asset of the Crater Guardian milestone. Needs Pillow.

Usage: python tools/gen_guardian.py

Writes, under src/main/resources/assets/gscore:
  geo/entity/crater_guardian.geo.json              GeckoLib model (Bedrock geometry format)
  animations/entity/crater_guardian.animation.json idle, walk, slam, throw, charge, cast, death
  textures/entity/crater_guardian.png              64x64 skin
  textures/entity/crater_guardian_glowing.png      emissive layer (eyes, heart, veins), same UVs
  textures/block/...                               pillar, crumbling regolith, beacon (idle and charging)
  textures/item/guardian_core.png                  the loot

Nothing is downloaded. Every random choice uses a fixed seed, so two runs give the same bytes.

Model note: the shape is laid out in "design units" on a 64x64 skin, then every length of the
geometry is multiplied by SCALE so the golem stands 3 blocks tall. Faces use explicit UVs, which
lets the skin stay compact while the model is bigger than its texels.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore"
SCALE = 4.0 / 3.0
TEX = 64

STONE = (126, 126, 132)
STONE_DARK = (78, 78, 86)
STONE_LIGHT = (158, 158, 164)
CYAN = (70, 240, 255)
CYAN_DIM = (30, 130, 150)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(color, delta):
    return tuple(clamp(c + delta) for c in color)


# --------------------------------------------------------------------------------------------
# Skin layout. Each box is (u, v, w, h, d) in design units, standard Minecraft box unwrapping.
# --------------------------------------------------------------------------------------------
BOXES = {
    "torso": (0, 0, 16, 14, 8),
    "head": (0, 22, 8, 8, 8),
    "arm": (0, 38, 6, 18, 6),
    "leg": (24, 38, 7, 14, 7),
    "fist": (32, 22, 7, 5, 7),
    "heart": (48, 0, 6, 6, 2),
    "horn": (52, 8, 2, 4, 2),
    "brow": (24, 59, 11, 2, 3),
}


def faces(box):
    """Pixel rectangle (x, y, w, h) of each face of a box on the skin."""
    u, v, w, h, d = box
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


def check_layout():
    taken = {}
    for name, box in BOXES.items():
        for face, (x, y, w, h) in faces(box).items():
            for px in range(x, x + w):
                for py in range(y, y + h):
                    if not (0 <= px < TEX and 0 <= py < TEX):
                        raise SystemExit(f"{name}.{face} leaves the skin at {px},{py}")
                    if (px, py) in taken:
                        raise SystemExit(f"{name}.{face} overlaps {taken[(px, py)]} at {px},{py}")
                    taken[(px, py)] = f"{name}.{face}"


# --------------------------------------------------------------------------------------------
# Model
# --------------------------------------------------------------------------------------------
def cube(box_name, origin, size, inflate=0.0):
    u, v, w, h, d = BOXES[box_name]
    entry = {
        "origin": [round(c * SCALE, 4) for c in origin],
        "size": [round(c * SCALE, 4) for c in size],
        "uv": {},
    }
    if inflate:
        entry["inflate"] = inflate
    for face, (x, y, fw, fh) in faces(BOXES[box_name]).items():
        entry["uv"][face] = {"uv": [x, y], "uv_size": [fw, fh]}
    return entry


def bone(name, pivot, parent=None, cubes=None):
    entry = {"name": name, "pivot": [round(c * SCALE, 4) for c in pivot]}
    if parent:
        entry["parent"] = parent
    if cubes:
        entry["cubes"] = cubes
    return entry


def mirror_x(origin, size):
    """The same cube on the other side of the body."""
    return (-(origin[0] + size[0]), origin[1], origin[2])


def build_geo():
    arm_o, arm_s = (8, 9, -3), (6, 18, 6)
    fist_o, fist_s = (7.5, 4, -3.5), (7, 5, 7)
    pad_o, pad_s = (7.5, 26.5, -3.5), (7, 5, 7)
    leg_o, leg_s = (1, 0, -3.5), (7, 14, 7)
    horn_s = (2, 4, 2)
    bones = [
        bone("root", (0, 0, 0)),
        bone("waist", (0, 14, 0), "root"),
        bone("body", (0, 14, 0), "waist", [cube("torso", (-8, 14, -4), (16, 14, 8))]),
        bone("heart", (0, 22, -4), "body", [cube("heart", (-3, 19, -5), (6, 6, 2))]),
        bone("head", (0, 28, -1), "body", [
            cube("head", (-4, 28, -5), (8, 8, 8)),
            cube("brow", (-5.5, 33, -6), (11, 2, 3)),
            cube("horn", (-5, 36, -2), horn_s),
            cube("horn", (3, 36, -2), horn_s),
        ]),
        bone("left_arm", (11, 26, 0), "body", [
            cube("arm", arm_o, arm_s),
            cube("fist", fist_o, fist_s),
            cube("fist", pad_o, pad_s),
        ]),
        bone("right_arm", (-11, 26, 0), "body", [
            cube("arm", mirror_x(arm_o, arm_s), arm_s),
            cube("fist", mirror_x(fist_o, fist_s), fist_s),
            cube("fist", mirror_x(pad_o, pad_s), pad_s),
        ]),
        bone("left_leg", (4.5, 14, 0), "root", [cube("leg", leg_o, leg_s)]),
        bone("right_leg", (-4.5, 14, 0), "root", [cube("leg", mirror_x(leg_o, leg_s), leg_s)]),
    ]
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.crater_guardian",
                "texture_width": TEX,
                "texture_height": TEX,
                "visible_bounds_width": 5,
                "visible_bounds_height": 5,
                "visible_bounds_offset": [0, 1.5, 0],
            },
            "bones": bones,
        }],
    }


# --------------------------------------------------------------------------------------------
# Animations. Keyframes are written in design units, converted with SCALE for positions.
# Rotation: positive X swings a hanging limb forward, negative X swings it back.
# --------------------------------------------------------------------------------------------
def track(frames, scale_position=False):
    out = {}
    for time, vector in frames:
        if scale_position:
            vector = [round(c * SCALE, 4) for c in vector]
        out[f"{time:.2f}"] = list(vector)
    return out


def anim(length, loop, bones):
    entry = {"loop": loop, "animation_length": length, "bones": {}}
    for bone_name, channels in bones.items():
        entry["bones"][bone_name] = {}
        if "position" in channels:
            entry["bones"][bone_name]["position"] = track(channels["position"], True)
        if "rotation" in channels:
            entry["bones"][bone_name]["rotation"] = track(channels["rotation"])
        if "scale" in channels:
            entry["bones"][bone_name]["scale"] = track(channels["scale"])
    return entry


def build_animations():
    z = [0, 0, 0]
    out = {}

    out["idle"] = anim(4.0, True, {
        "body": {"position": [(0, z), (2.0, [0, -0.5, 0]), (4.0, z)]},
        "head": {"rotation": [(0, z), (1.0, [2, 3, 0]), (2.0, z), (3.0, [2, -3, 0]), (4.0, z)]},
        "left_arm": {"rotation": [(0, [2, 0, -3]), (2.0, [5, 0, -5]), (4.0, [2, 0, -3])]},
        "right_arm": {"rotation": [(0, [2, 0, 3]), (2.0, [5, 0, 5]), (4.0, [2, 0, 3])]},
        "heart": {"scale": [(0, [1, 1, 1]), (1.0, [1.18, 1.18, 1.18]), (2.0, [1, 1, 1]),
                            (3.0, [1.18, 1.18, 1.18]), (4.0, [1, 1, 1])]},
    })

    out["walk"] = anim(1.2, True, {
        "left_leg": {"rotation": [(0, [24, 0, 0]), (0.6, [-24, 0, 0]), (1.2, [24, 0, 0])]},
        "right_leg": {"rotation": [(0, [-24, 0, 0]), (0.6, [24, 0, 0]), (1.2, [-24, 0, 0])]},
        "left_arm": {"rotation": [(0, [-16, 0, -4]), (0.6, [16, 0, -4]), (1.2, [-16, 0, -4])]},
        "right_arm": {"rotation": [(0, [16, 0, 4]), (0.6, [-16, 0, 4]), (1.2, [16, 0, 4])]},
        "body": {"position": [(0, [0, 0, 0]), (0.3, [0, -0.7, 0]), (0.6, [0, 0, 0]),
                              (0.9, [0, -0.7, 0]), (1.2, [0, 0, 0])],
                 "rotation": [(0, [0, 3, 0]), (0.6, [0, -3, 0]), (1.2, [0, 3, 0])]},
        "head": {"rotation": [(0, [0, -3, 0]), (0.6, [0, 3, 0]), (1.2, [0, -3, 0])]},
    })

    # 1 s of windup (the ground ring is drawn during it), impact at 1.0 s.
    out["slam"] = anim(1.6, False, {
        "left_arm": {"rotation": [(0, [2, 0, -3]), (0.9, [165, 0, -12]), (1.0, [165, 0, -12]),
                                  (1.12, [18, 0, -2]), (1.6, [2, 0, -3])]},
        "right_arm": {"rotation": [(0, [2, 0, 3]), (0.9, [165, 0, 12]), (1.0, [165, 0, 12]),
                                   (1.12, [18, 0, 2]), (1.6, [2, 0, 3])]},
        "body": {"rotation": [(0, z), (0.9, [14, 0, 0]), (1.0, [14, 0, 0]), (1.12, [-22, 0, 0]), (1.6, z)],
                 "position": [(0, z), (1.0, [0, 0.8, 0]), (1.12, [0, -2.2, 0]), (1.6, z)]},
        "head": {"rotation": [(0, z), (0.9, [14, 0, 0]), (1.12, [-14, 0, 0]), (1.6, z)]},
        "left_leg": {"rotation": [(0, z), (1.12, [-10, 0, 0]), (1.6, z)]},
        "right_leg": {"rotation": [(0, z), (1.12, [10, 0, 0]), (1.6, z)]},
    })

    out["throw"] = anim(1.2, False, {
        "right_arm": {"rotation": [(0, [2, 0, 3]), (0.45, [140, 0, 14]), (0.6, [14, 0, 4]), (1.2, [2, 0, 3])]},
        "left_arm": {"rotation": [(0, [2, 0, -3]), (0.45, [40, 0, -20]), (0.6, [18, 0, -8]), (1.2, [2, 0, -3])]},
        "body": {"rotation": [(0, z), (0.45, [12, -12, 0]), (0.6, [-14, 14, 0]), (1.2, z)]},
        "head": {"rotation": [(0, z), (0.45, [8, 0, 0]), (0.6, [-8, 0, 0]), (1.2, z)]},
    })

    # 1.25 s of windup (the line is drawn during it), then 0.8 s of charge.
    out["charge"] = anim(2.1, False, {
        "body": {"rotation": [(0, z), (0.5, [-24, 0, 0]), (1.25, [-24, 0, 0]), (2.0, [-28, 0, 0]), (2.1, z)],
                 "position": [(0, z), (0.5, [0, -2, 0]), (1.25, [0, -2, 0]), (2.1, z)]},
        "head": {"rotation": [(0, z), (0.5, [18, 0, 0]), (2.0, [18, 0, 0]), (2.1, z)]},
        "left_arm": {"rotation": [(0, z), (0.5, [-55, 0, -10]), (1.25, [-55, 0, -10]),
                                  (1.45, [40, 0, -4]), (1.65, [-55, 0, -10]), (1.85, [40, 0, -4]), (2.1, z)]},
        "right_arm": {"rotation": [(0, z), (0.5, [-55, 0, 10]), (1.25, [-55, 0, 10]),
                                   (1.45, [-40, 0, 4]), (1.65, [55, 0, 10]), (1.85, [-40, 0, 4]), (2.1, z)]},
        "left_leg": {"rotation": [(0, z), (0.5, [-18, 0, 0]), (1.25, [-18, 0, 0]),
                                  (1.45, [38, 0, 0]), (1.65, [-38, 0, 0]), (1.85, [38, 0, 0]), (2.1, z)]},
        "right_leg": {"rotation": [(0, z), (0.5, [18, 0, 0]), (1.25, [18, 0, 0]),
                                   (1.45, [-38, 0, 0]), (1.65, [38, 0, 0]), (1.85, [-38, 0, 0]), (2.1, z)]},
        "heart": {"scale": [(0, [1, 1, 1]), (1.25, [1.5, 1.5, 1.5]), (2.1, [1, 1, 1])]},
    })

    # Storm, blindness pulse and echoes: arms spread, head back, the heart flares.
    out["cast"] = anim(1.5, False, {
        "left_arm": {"rotation": [(0, [2, 0, -3]), (0.6, [100, 0, -50]), (1.0, [100, 0, -50]), (1.5, [2, 0, -3])]},
        "right_arm": {"rotation": [(0, [2, 0, 3]), (0.6, [100, 0, 50]), (1.0, [100, 0, 50]), (1.5, [2, 0, 3])]},
        "head": {"rotation": [(0, z), (0.6, [-22, 0, 0]), (1.0, [-22, 0, 0]), (1.5, z)]},
        "body": {"rotation": [(0, z), (0.6, [10, 0, 0]), (1.0, [10, 0, 0]), (1.5, z)]},
        "heart": {"scale": [(0, [1, 1, 1]), (0.6, [1.7, 1.7, 1.7]), (1.0, [1.7, 1.7, 1.7]), (1.5, [1, 1, 1])]},
    })

    out["death"] = anim(2.0, "hold_on_last_frame", {
        "body": {"rotation": [(0, z), (0.8, [-20, 0, 6]), (2.0, [-32, 0, 10])],
                 "position": [(0, z), (0.8, [0, -4, 0]), (2.0, [0, -9, 2])]},
        "head": {"rotation": [(0, z), (0.8, [-30, 0, 0]), (2.0, [-55, 0, 8])]},
        "left_arm": {"rotation": [(0, z), (2.0, [24, 0, -18])]},
        "right_arm": {"rotation": [(0, z), (2.0, [30, 0, 22])]},
        "left_leg": {"rotation": [(0, z), (0.8, [32, 0, 0]), (2.0, [64, 0, 0])]},
        "right_leg": {"rotation": [(0, z), (0.8, [32, 0, 0]), (2.0, [64, 0, 0])]},
        "heart": {"scale": [(0, [1, 1, 1]), (0.6, [1.4, 1.4, 1.4]), (2.0, [0.05, 0.05, 0.05])]},
    })

    return {
        "format_version": "1.8.0",
        "animations": {f"animation.crater_guardian.{name}": value for name, value in out.items()},
    }


# --------------------------------------------------------------------------------------------
# Skin
# --------------------------------------------------------------------------------------------
def fill_stone(img, rect, rng, base=STONE, amplitude=9):
    x, y, w, h = rect
    for py in range(y, y + h):
        for px in range(x, x + w):
            img.putpixel((px, py), shade(base, rng.randint(-amplitude, amplitude)))


def plates(img, rect, rng):
    """Darker seams between rock plates, so a flat face reads as stacked slabs."""
    x, y, w, h = rect
    row = y + rng.randint(2, 4)
    while row < y + h - 1:
        for px in range(x, x + w):
            img.putpixel((px, row), shade(STONE_DARK, rng.randint(-6, 6)))
        offset = rng.randint(0, 3)
        for px in range(x + offset, x + w, 5):
            for py in range(row - 2, row):
                if y <= py < y + h:
                    img.putpixel((px, py), shade(STONE_DARK, rng.randint(-6, 6)))
        row += rng.randint(3, 5)


def vein(img, glow, x0, y0, length, rng):
    """A short meandering crack that lets the cyan light through: faint in the skin, bright in the glow layer."""
    x, y = x0, y0
    for _ in range(length):
        for target, color in ((img, CYAN_DIM), (glow, shade(CYAN, -30))):
            if 0 <= x < TEX and 0 <= y < TEX:
                target.putpixel((x, y), color)
        y += 1
        x += rng.choice((-1, 0, 0, 1))


def build_skin():
    check_layout()
    rng = random.Random(404)
    skin = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))
    glow = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))

    for name, box in BOXES.items():
        for face, rect in faces(box).items():
            fill_stone(skin, rect, rng, base=STONE_LIGHT if face == "up" else STONE)
            if name in ("torso", "arm", "leg", "head") and face not in ("up", "down"):
                plates(skin, rect, rng)
    for rect in faces(BOXES["horn"]).values():
        fill_stone(skin, rect, rng, base=STONE_DARK)
    for rect in faces(BOXES["brow"]).values():
        fill_stone(skin, rect, rng, base=STONE_DARK, amplitude=6)

    # Chest cavity: a dark recess round the heart, cyan veins running away from it.
    tx, ty, tw, th = faces(BOXES["torso"])["north"]
    for py in range(ty + 3, ty + 11):
        for px in range(tx + 4, tx + 12):
            skin.putpixel((px, py), shade(STONE_DARK, -22 + rng.randint(-4, 4)))
    for start in ((tx + 3, ty), (tx + 12, ty + 1), (tx + 6, ty + 10), (tx + 9, ty + 10)):
        vein(skin, glow, start[0], start[1], rng.randint(3, 5), rng)
    for face in ("north", "west", "east"):
        rx, ry, rw, rh = faces(BOXES["arm"])[face]
        vein(skin, glow, rx + rng.randint(1, rw - 2), ry + 2, rng.randint(5, 8), rng)
    rx, ry, rw, rh = faces(BOXES["leg"])["north"]
    vein(skin, glow, rx + 3, ry + 1, 6, rng)

    # Head: two eye slits and a dark mouth line.
    hx, hy, hw, hh = faces(BOXES["head"])["north"]
    for px in (hx + 1, hx + 2, hx + 5, hx + 6):
        for target, color in ((skin, CYAN), (glow, CYAN)):
            target.putpixel((px, hy + 3), color)
    for px in (hx + 2, hx + 5):
        glow.putpixel((px, hy + 3), (220, 255, 255, 255))
        skin.putpixel((px, hy + 3), (220, 255, 255, 255))
    for px in range(hx + 2, hx + 6):
        skin.putpixel((px, hy + 6), STONE_DARK)

    # Heart: every face is lit, brightest in the middle of the front.
    for face, (x, y, w, h) in faces(BOXES["heart"]).items():
        for py in range(y, y + h):
            for px in range(x, x + w):
                distance = math.hypot(px - (x + (w - 1) / 2), py - (y + (h - 1) / 2))
                level = max(0.0, 1.0 - distance / (max(w, h) / 1.6))
                color = (clamp(40 + 190 * level), clamp(170 + 85 * level), clamp(200 + 55 * level), 255)
                skin.putpixel((px, py), color)
                glow.putpixel((px, py), color)

    # Edge shading: light on top faces, dark under them.
    for name in ("torso", "head", "arm", "leg", "fist"):
        x, y, w, h = faces(BOXES[name])["down"]
        for py in range(y, y + h):
            for px in range(x, x + w):
                r, g, b, a = skin.getpixel((px, py))
                skin.putpixel((px, py), (clamp(r - 28), clamp(g - 28), clamp(b - 28), a))
    return skin, glow


# --------------------------------------------------------------------------------------------
# Blocks and item (16x16)
# --------------------------------------------------------------------------------------------
def noisy16(base, rng, amplitude):
    img = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(base, rng.randint(-amplitude, amplitude)))
    return img


def pillar_side():
    rng = random.Random(71)
    img = noisy16((104, 106, 114), rng, 7)
    for y in range(16):
        for x in (0, 15):
            img.putpixel((x, y), shade((104, 106, 114), -34))
        for x in (1, 14):
            img.putpixel((x, y), shade((104, 106, 114), 14))
    for y in (0, 5, 10, 15):
        for x in range(16):
            img.putpixel((x, y), shade((104, 106, 114), -30))
    # a cyan seam of light down the middle of each slab
    for y in range(16):
        if y % 5 != 0:
            img.putpixel((7, y), (60, 200, 220))
            img.putpixel((8, y), (40, 150, 170))
    return img


def pillar_top():
    rng = random.Random(72)
    img = noisy16((118, 120, 128), rng, 6)
    for i in range(16):
        for edge in ((i, 0), (i, 15), (0, i), (15, i)):
            img.putpixel(edge, shade((118, 120, 128), -30))
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        img.putpixel((x, y), (80, 230, 245))
    return img


def crumbling():
    rng = random.Random(73)
    base = (132, 131, 135)
    img = noisy16(base, rng, 10)
    for _ in range(5):
        x, y = rng.randrange(1, 14), rng.randrange(1, 14)
        for _ in range(rng.randint(4, 7)):
            img.putpixel((x % 16, y % 16), (46, 44, 48))
            x += rng.choice((-1, 0, 1))
            y += rng.choice((0, 1))
    for _ in range(9):
        img.putpixel((rng.randrange(16), rng.randrange(16)), (150, 120, 90))
    return img


def beacon(active):
    rng = random.Random(81 if not active else 82)
    steel = (54, 58, 66)
    glow = (110, 245, 255) if active else (40, 110, 120)

    def frame(img):
        for i in range(16):
            for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
                img.putpixel((x, y), shade(steel, -22))
            for x, y in ((i, 1), (i, 14), (1, i), (14, i)):
                img.putpixel((x, y), shade(steel, 16))

    top = noisy16(steel, rng, 4)
    frame(top)
    centre = 7.5
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - centre, y - centre)
            if r <= 2.2:
                top.putpixel((x, y), glow)
            elif r <= 3.6:
                top.putpixel((x, y), shade(glow, -90))
            elif 5.0 <= r <= 5.8:
                top.putpixel((x, y), shade(glow, -60))

    side = noisy16(steel, rng, 4)
    frame(side)
    for y in range(3, 13):
        side.putpixel((7, y), shade(glow, -30))
        side.putpixel((8, y), shade(glow, -50))
    for x in range(4, 12):
        side.putpixel((x, 7), shade(glow, -50))
    bottom = noisy16(shade(steel, -14), rng, 3)
    frame(bottom)
    return top, side, bottom


def guardian_core():
    rng = random.Random(91)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    centre = 7.5
    for y in range(16):
        for x in range(16):
            dx, dy = x - centre, y - centre
            if abs(dx) + abs(dy) * 0.85 <= 6.6:  # faceted heart shell
                r = math.hypot(dx, dy)
                light = max(0.0, 1.0 - r / 7.0)
                shell = shade((88, 90, 98), rng.randint(-8, 8))
                if r <= 4.2:
                    color = (clamp(30 + 200 * light), clamp(150 + 105 * light), clamp(170 + 85 * light), 255)
                else:
                    color = shell + (255,)
                img.putpixel((x, y), color)
    for x, y in ((6, 6), (7, 6), (6, 7)):
        img.putpixel((x, y), (235, 255, 255, 255))
    for x, y in ((7, 1), (8, 1), (7, 14), (8, 14), (1, 7), (1, 8), (14, 7), (14, 8)):
        img.putpixel((x, y), (60, 62, 70, 255))
    return img


# --------------------------------------------------------------------------------------------
def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def save(img, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def main():
    write_json(ROOT / "geo/entity/crater_guardian.geo.json", build_geo())
    write_json(ROOT / "animations/entity/crater_guardian.animation.json", build_animations())
    skin, glow = build_skin()
    save(skin, ROOT / "textures/entity/crater_guardian.png")
    save(glow, ROOT / "textures/entity/crater_guardian_glowing.png")

    blocks = ROOT / "textures/block"
    save(pillar_side(), blocks / "regolith_pillar.png")
    save(pillar_top(), blocks / "regolith_pillar_top.png")
    save(crumbling(), blocks / "crumbling_regolith.png")
    for active in (False, True):
        top, side, bottom = beacon(active)
        suffix = "_active" if active else ""
        save(top, blocks / f"crater_beacon{suffix}_top.png")
        save(side, blocks / f"crater_beacon{suffix}_side.png")
        if not active:
            save(bottom, blocks / "crater_beacon_bottom.png")
    # (texture dérivée d'un mod du pack : écrite par tools/textures/gen_galactic.py à la racine du dépôt)
    # save(guardian_core(), ROOT / "textures/item/guardian_core.png")
    print("Crater Guardian assets written")


if __name__ == "__main__":
    main()
