"""Maquettes de l'interieur de la Meridienne : trois propositions d'amenagement, rendues avec de vrais blocs.

Le troncon est le vrai : tools/ship/DumpHull.java voxelise la coque comme WreckBuilder (meme ShipModel), droite (sans le lacet, le
tangage ni le roulis du crash), ecrit tools/ship/models/hull_front.txt et hull_rear.txt. Les amenagements sont poses sur ces cellules
libres seulement (une case deja prise ou hors coque est sautee, comme `put` de WreckInterior).

Usage : python tools/ship/maquette_interieur.py <dossier de sortie> [a|b|c ...]
Ecrit pour chaque option : plan_bas.png, plan_haut.png, iso_bas.png, iso_haut.png, coupe.png, pieces.json, controle.txt.
Repere d'un troncon : x = cote (rs = x + 0.5), y = hauteur sur l'axe (sol sur y = -4, plafond de coque y = 4), z = t le long du troncon.
Avant : t 0 = cassure, nez vers +z (interieur utile jusqu'a t 29). Arriere : t 0 = tuyeres, cassure vers +z (interieur de 6 a 28).
"""
import json
import math
import sys
from collections import deque
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import maq_voxel as mv  # noqa: E402
from maq_layouts import LAYOUTS  # noqa: E402
from maq_ship import Ship  # noqa: E402


def main():
    out = Path(sys.argv[1])
    wanted = [a.lower() for a in sys.argv[2:]] or ["a", "b", "c"]
    for key in wanted:
        layout = LAYOUTS[key]
        ship = Ship()
        layout["build"](ship)
        folder = out / key
        folder.mkdir(parents=True, exist_ok=True)
        ship.report(folder, layout)
        ship.render_all(folder, layout)
        print(key, "ok", len(ship.world), "blocs", sorted(mv.MISSING)[:12])


if __name__ == "__main__":
    main()
