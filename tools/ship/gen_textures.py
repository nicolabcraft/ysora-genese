"""Textures du vaisseau de l'intro (Meridienne) et du module de secours : 9 images de 16 x 16 dans
companion-mod/src/main/resources/assets/gscore/textures/entity/meridienne/.

white et orange reprennent les blocs hull_white et hull_orange du mod, plate le hull_plating du pack : le vaisseau qui tombe
et l'epave au sol ont la meme peau. gray, dark, metal, glass, glow et leaf sont dessines ici (bruit leger, bords sombres).
Usage : python tools/ship/gen_textures.py
"""
import random
import shutil
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent.parent
OUT = ROOT / "companion-mod/src/main/resources/assets/gscore/textures/entity/meridienne"
COPIES = {
    "white": ROOT / "companion-mod/src/main/resources/assets/gscore/textures/block/part/hull_white.png",
    "orange": ROOT / "companion-mod/src/main/resources/assets/gscore/textures/block/part/hull_orange.png",
    "plate": ROOT / "pack/overrides/kubejs/assets/gscore/textures/block/hull_plating.png",
}


def noise_tile(seed, base, amp, edge=1.0):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            k = (rnd.random() - 0.5) * amp
            e = edge if x in (0, 15) or y in (0, 15) else 1.0
            img.putpixel((x, y), tuple(max(0, min(255, int((b + k) * e))) for b in base) + (255,))
    return img


def glass_tile():
    img = noise_tile(4, (112, 176, 204), 8)
    for i in range(16):
        for x, y in ((i, i), ((i + 8) % 16, i)):
            if (x + y) % 8 == 0:
                r, g, b, a = img.getpixel((x, y))
                img.putpixel((x, y), (min(255, r + 70), min(255, g + 60), min(255, b + 40), a))
    return img


def glow_tile():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            r = min(1.0, ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 / 8)
            img.putpixel((x, y), (255, int(240 - 90 * r), int(180 - 120 * r), 255))
    return img


def leaf_tile():
    rnd = random.Random(7)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            k = rnd.random()
            img.putpixel((x, y), (int(40 + 30 * k), int(110 + 60 * k), int(40 + 20 * k), 255))
    return img


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, src in COPIES.items():
        shutil.copyfile(src, OUT / f"{name}.png")
    noise_tile(1, (90, 94, 100), 10, 0.84).save(OUT / "gray.png")
    noise_tile(2, (34, 35, 40), 6).save(OUT / "dark.png")
    noise_tile(3, (158, 163, 170), 16).save(OUT / "metal.png")
    glass_tile().save(OUT / "glass.png")
    glow_tile().save(OUT / "glow.png")
    leaf_tile().save(OUT / "leaf.png")
    print("ecrit dans", OUT)


if __name__ == "__main__":
    main()
