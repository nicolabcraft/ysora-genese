#!/usr/bin/env python3
"""Planche avant / après des textures : composants (AE2) et poulets (Modern Chickens), tailles x1 et x8.

  python tools/textures/planche_avant_apres.py AVANT_DIR SORTIE.png

AVANT_DIR contient l'arborescence pack/overrides/kubejs/assets/... d'avant (extraite de git, `git show REV:chemin`).
"""
from __future__ import annotations

import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

RACINE = Path(__file__).resolve().parents[2]
ASSETS = "pack/overrides/kubejs/assets/gscore/textures"
FOND = (139, 139, 139, 255)


def charger(chemin: Path):
    return Image.open(chemin).convert("RGBA") if chemin.exists() else None


def main() -> int:
    avant = Path(sys.argv[1])
    sortie = Path(sys.argv[2])
    apres = RACINE / ASSETS
    police = ImageFont.load_default(size=13)
    composants = sorted(p.name for p in (apres / "item").glob("*.png")
                        if (avant / ASSETS / "item" / p.name).exists())
    poulets = sorted(p.name for p in (apres / "item" / "chickens").glob("*.png"))

    H = 8 * 16 + 12
    cols = 4
    lignes_c = (len(composants) + cols - 1) // cols
    ligne_h = H + 18
    cw = 2 * 16 * 8 + 16 * 2 + 60
    toile_l = cols * cw + 20
    toile = Image.new("RGBA", (toile_l, 40 + lignes_c * ligne_h + 40 + ((len(poulets) + 5) // 6) * (2 * 128 + 24) + 20), FOND)
    d = ImageDraw.Draw(toile)
    d.text((10, 8), "COMPOSANTS : avant (gauche) / après (droite), x8 puis x1", fill=(0, 0, 0, 255), font=police)
    for k, nom in enumerate(composants):
        x0 = 10 + (k % cols) * cw
        y0 = 30 + (k // cols) * ligne_h
        a = charger(avant / ASSETS / "item" / nom)
        b = charger(apres / "item" / nom)
        toile.alpha_composite(a.resize((128, 128), Image.NEAREST), (x0, y0 + 14))
        toile.alpha_composite(b.resize((128, 128), Image.NEAREST), (x0 + 134, y0 + 14))
        toile.alpha_composite(a, (x0 + 272, y0 + 14))
        toile.alpha_composite(b, (x0 + 272, y0 + 34))
        d.text((x0, y0), nom[:-4], fill=(0, 0, 0, 255), font=police)
    y1 = 30 + lignes_c * ligne_h + 10
    d.text((10, y1), "POULETS (Modern Chickens) : objet avant / après, peau avant / après", fill=(0, 0, 0, 255), font=police)
    cp = 6
    for k, nom in enumerate(poulets):
        x0 = 10 + (k % cp) * (toile_l // cp)
        y0 = y1 + 20 + (k // cp) * (2 * 128 + 24)
        for dx, base in ((0, avant / ASSETS), (1, apres)):
            o = charger(base / "item" / "chickens" / nom)
            toile.alpha_composite(o.resize((96, 96), Image.NEAREST), (x0 + dx * 100, y0 + 14))
        # peaux : avant au-dessus, après dessous
        ea = charger(avant / ASSETS / "entity" / "chickens" / nom)
        eb = charger(apres / "entity" / "chickens" / nom)
        toile.alpha_composite(ea.resize((128, 64), Image.NEAREST), (x0, y0 + 114))
        toile.alpha_composite(eb.resize((128, 64), Image.NEAREST), (x0 + 130, y0 + 114))
        d.text((x0, y0), nom[:-4], fill=(0, 0, 0, 255), font=police)
    toile.save(sortie)
    print(sortie, toile.size)
    return 0


if __name__ == "__main__":
    sys.exit(main())
