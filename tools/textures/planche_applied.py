#!/usr/bin/env python3
"""Planche avant / après des composants dérivés d'AE2 et de Mekanism : source du mod, avant, après (x8 puis x1).

  python tools/textures/planche_applied.py AVANT_DIR SORTIE.png

AVANT_DIR contient <id>.png d'avant (composants KubeJS et objets du mod compagnon) (par exemple extraits de git : `git show REV:chemin`). La source est relue
dans le jar du mod par applied_style.py (lancer d'abord gen_galactic.py : il enregistre les sources utilisées).
"""
from __future__ import annotations

import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).resolve().parent))
import applied_style as ap  # noqa: E402
import gen_galactic as gg  # noqa: E402

FOND = (139, 139, 139, 255)


def main() -> int:
    avant, sortie = Path(sys.argv[1]), Path(sys.argv[2])
    for nom, s in gg.SPRITES.items():       # force le calcul pour remplir la liste des sources
        if "make" in s:
            s["make"]()
    vues = {}
    for mod, nom, jar, ref in ap.utilisees():
        vues[nom] = (ref, jar)
    for nom in gg.SPRITES:                 # anciens dessins du projet retravaillés (tools/textures/base)
        if nom not in vues and (ap.BASE / f"{nom}.png").exists():
            vues[nom] = (f"base:{nom}", "projet")
    apres_dir = gg.TEXTURES / "item"
    police = ImageFont.load_default(size=13)
    petit = ImageFont.load_default(size=11)
    noms = [n for n in gg.SPRITES if n in vues]   # ordre du registre
    cols = 3
    E = 8
    cw = 3 * 16 * E + 3 * 14 + 70          # source, avant, après (x8) + x1
    ch = 16 * E + 56
    toile = Image.new("RGBA", (cols * cw + 20, 40 + ((len(noms) + cols - 1) // cols) * ch + 10), FOND)
    d = ImageDraw.Draw(toile)
    d.text((10, 8), "COMPOSANTS : source du mod | avant (gscore) | apres (gscore), x8, puis x1 (source, avant, apres)",
           fill=(0, 0, 0, 255), font=police)
    for k, nom in enumerate(noms):
        ref, jar = vues[nom]
        x0 = 10 + (k % cols) * cw
        y0 = 34 + (k // cols) * ch
        src = ap.base(ref[5:]) if ref.startswith("base:") else ap.source(ref)
        av = Image.open(avant / f"{nom}.png").convert("RGBA")
        dossier = gg.COMPANION if gg.SPRITES[nom]["kind"] == "companion" else apres_dir
        ap_ = Image.open(dossier / f"{nom}.png").convert("RGBA")
        for i, img in enumerate((src, av, ap_)):
            toile.alpha_composite(img.resize((16 * E, 16 * E), Image.NEAREST), (x0 + i * (16 * E + 14), y0 + 16))
            toile.alpha_composite(img, (x0 + 3 * (16 * E + 14) + 4 + i * 20, y0 + 16))
        d.text((x0, y0), nom, fill=(0, 0, 0, 255), font=police)
        d.text((x0, y0 + 16 + 16 * E + 4), f"source : {ref}", fill=(30, 30, 30, 255), font=petit)
        d.text((x0, y0 + 16 + 16 * E + 18), "gauche source, centre avant, droite apres", fill=(60, 60, 60, 255), font=petit)
    sortie.parent.mkdir(parents=True, exist_ok=True)
    toile.save(sortie)
    print(sortie, toile.size)
    return 0


if __name__ == "__main__":
    sys.exit(main())
