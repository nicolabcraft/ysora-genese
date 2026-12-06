"""Rendu des blocs reels de l'epave (monde de test), avec les textures du pack : le troncon avant ou arriere vu d'en haut, toit retire.

Usage : python tools/ship/render_world.py <dossier world> <latest.log> <dossier de sortie> [rayon]
Ecrit epave_bas.png (pont bas : tout ce qui est sous la dalle du pont haut) et epave_haut.png (pont haut, toit de coque retire),
cadres autour de la case de reveil (troncon avant). Les proprietes de blocs (sens des chaises, des escaliers, des portes) viennent du monde.
"""
import re
import sys
from pathlib import Path

import numpy as np

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import maq_voxel as mv  # noqa: E402
from read_wreck import World, volume  # noqa: E402
from walk_wreck import parse_log  # noqa: E402

SHIP = re.compile(r"(_concrete|terracotta|glass|iron_|barrel|_bed|cauldron|chain|lantern|lamp|campfire|fire$|furnace|smoker|_table|anvil|grindstone|loom|dispenser|target|bookshelf|brewing|"
                  r"smooth_stone|smooth_quartz|hay_block|netherrack|magma|blue_ice|mcwfurnitures|malisis|ad_astra|simplylight|gscore:hull|pressure_plate|trapdoor|ladder|sea_lantern|cartography)")


def main():
    world = World(sys.argv[1], props=True)
    sites = parse_log(sys.argv[2])
    out = Path(sys.argv[3])
    out.mkdir(parents=True, exist_ok=True)
    r = int(sys.argv[4]) if len(sys.argv) > 4 else 26
    cx, cy, cz = sites["wake"]
    vol, names = volume(world, cx - r, cx + r, cy - 14, cy + 14, cz - r, cz + r)
    keep_names = np.array([n != "minecraft:air" and n != "minecraft:cave_air" and bool(SHIP.search(n.split("[")[0])) for n in names])
    cells = {}
    for x, y, z in np.argwhere(keep_names[vol]):
        cells[(int(x), int(y), int(z))] = names[vol[x, y, z]]
    print("blocs d'epave :", len(cells), "manquants du rendu :", sorted(mv.MISSING)[:10])
    # the roof: from the highest deck plate level up, the hull above is dropped; the lower deck view also drops the upper deck's plates and what lies over them
    plate_ys = [y for (x, y, z), n in cells.items() if n.startswith("ad_astra:iron_plateblock")]
    deck = int(np.median(plate_ys)) if plate_ys else cy + 5
    for tag, (ymin, ymax) in (("bas", (-99, deck - 1)), ("haut", (deck - 1, deck + 4))):
        sel = {k: v for k, v in cells.items() if ymin <= k[1] <= ymax}
        img = mv.Renderer(sel, yaw=30, elev=46, scale=30).render()
        img.save(out / f"epave_{tag}.png")
        print("ecrit", out / f"epave_{tag}.png", img.size, "coupe : y de", ymin + cy - 14, "a", ymax + cy - 14)


if __name__ == "__main__":
    main()
