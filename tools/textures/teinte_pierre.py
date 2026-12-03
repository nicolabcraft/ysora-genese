# Pierre et pierre taillée d'Ysora : motif vanilla conservé, teinte « basalte froid » (choix de Nicolas, 2026-12-03, option B).
# Usage : python tools/textures/teinte_pierre.py <dossier textures/block vanilla extrait du jar client 1.21.1>
# La luminance de chaque pixel vanilla est projetée sur un dégradé entre une couleur sombre et une couleur claire.
import sys
from pathlib import Path
from PIL import Image

SOMBRE, CLAIR = (62, 68, 80), (160, 170, 186)
SORTIE = Path(__file__).resolve().parents[2] / "pack/overrides/kubejs/assets/minecraft/textures/block"


def teinte(im):
    im = im.convert("RGBA")
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            t = max(0.0, min(1.0, ((r + g + b) / 3 - 70) / (185 - 70)))
            px[x, y] = tuple(round(s + (c - s) * t) for s, c in zip(SOMBRE, CLAIR)) + (a,)
    return im


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__ or "usage : teinte_pierre.py <dossier block vanilla>")
    src = Path(sys.argv[1])
    SORTIE.mkdir(parents=True, exist_ok=True)
    for nom in ("stone", "cobblestone"):
        teinte(Image.open(src / f"{nom}.png")).save(SORTIE / f"{nom}.png")
        print(SORTIE / f"{nom}.png")


if __name__ == "__main__":
    main()
