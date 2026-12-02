#!/usr/bin/env python3
"""Régénère le logo de Galactic Science : Genèse (logo A « Relief de régolithe »).

Écrit dans docs/identite/ (ou --sortie) : logo.svg, logo-1024x256.png, edition.svg, edition-512x64.png, emblem.svg, emblem-512.png.
Le texte est remplaçable si le nom change :
  python tools/identite/generer_identite.py --ligne1 GALACTIC --ligne2 SCIENCE --edition GENÈSE
Lettres gérées : A-Z, chiffres, accents È É Ê À Ç Ô Î. Dépendances : Python 3.11, Pillow, numpy.

Pour mettre le logo en jeu, copier ensuite dans le mod :
  logo-1024x256.png -> companion-mod/src/main/resources/assets/minecraft/textures/gui/title/minecraft.png
  edition-512x64.png -> .../title/edition.png
  emblem-512.png     -> companion-mod/src/main/resources/pack.png et logo.png
"""
import argparse
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import logo_a  # noqa: E402
from common import OUT  # noqa: E402


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--ligne1", default="GALACTIC")
    ap.add_argument("--ligne2", default="SCIENCE")
    ap.add_argument("--edition", default="GENÈSE")
    ap.add_argument("--sortie", default=str(OUT))
    a = ap.parse_args()
    logo_a.build(a.sortie, lines=(a.ligne1, a.ligne2), edition=a.edition)
    print("logo écrit dans", a.sortie)


if __name__ == "__main__":
    main()
