#!/usr/bin/env python3
"""Cadres des chapitres façon Ragnamod VII (#7) : dessins à nous (style console d'Ysora) posés derrière les quêtes.

Ragnamod VII entoure ses multiblocs, ses familles et ses zones d'images ; on reprend les emplacements et les tailles,
jamais les images. Ce script dessine les textures (`gscore:textures/gui/quetes/cadres/`) et écrit la clé `images:`
des chapitres listés dans CADRES (remplacée à chaque lancement, le reste du fichier est intact).

  python tools/quests_cadres.py [--src quests-src]
"""
from __future__ import annotations

import argparse
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import yaml
import quests_dessins as dessins
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
TEX = ROOT / "pack" / "overrides" / "kubejs" / "assets" / "gscore" / "textures" / "gui" / "quetes" / "cadres"
PX = 32                                   # pixels par case
FILL = (7, 11, 20, 110)
EDGE = (53, 216, 240, 150)
ACCENT = (240, 150, 50, 230)

# chapitre -> [(style, x, y, largeur, hauteur, texture du mod affichée au centre ou None)] : positions et tailles
# des zones de Ragnamod VII (centre, en cases). La texture centrale est celle du mod, lue dans son jar (jamais copiée).
MEKA = {"fusion": (12.0, "mekanismgenerators:block/reactor_frame"), "sps": (15.0, "mekanism:block/sps_casing"),
        "evaporation": (0.0, "mekanism:block/thermal_evaporation_controller"),
        "induction": (3.0, "mekanism:block/induction_casing"), "fission": (6.0, "mekanismgenerators:block/fission_reactor_casing"),
        "chaudiere": (18.0, "mekanism:block/boiler_casing"), "reservoir": (21.0, "mekanism:block/dynamic_tank"),
        "turbine": (9.0, "mekanismgenerators:block/turbine_casing")}
IE_LIGHT = "immersiveengineering:block/metal_decoration/light_engineering"
IE_HEAVY = "immersiveengineering:block/metal_decoration/heavy_engineering"
# sans les cadres de Immersive Petroleum (absent du pack) : pumpjack, tour de distillation, cokerie
IE = [(12.5, 4.0, "immersiveengineering:item/graphite_electrode"), (20.5, -2.0, IE_LIGHT), (6.5, -2.0, IE_LIGHT),
      (14.5, -2.0, IE_LIGHT), (12.5, -2.0, "immersiveengineering:block/metal_decoration/steel_scaffolding"),
      (18.5, -2.0, "immersiveengineering:block/metal_decoration/generator"), (4.5, 4.0, IE_HEAVY),
      (16.5, 4.0, "immersiveengineering:block/metal_decoration/radiator"), (10.5, -2.0, "immersiveengineering:item/mold_plate"),
      (20.5, 4.0, IE_LIGHT), (18.5, 4.0, "immersiveengineering:block/metal_decoration/radiator"),
      (16.5, -2.0, "immersiveengineering:item/sawblade"), (14.5, 4.0, IE_HEAVY),
      (6.5, 4.0, IE_HEAVY)]
CADRES = {
    "mekanism": [("cadre", x, 3.0, 2.0, 2.5, t) for x, t in MEKA.values()]
                + [("panneau", -3.0, 5.1, 4.0, 8.5, {"titre": "MekaSuit", "couleur": (90, 225, 150)})],
    "industrie": [("cadre", x, y, 2.0, 2.5, t) for x, y, t in IE],
    "botania": [("panneau", 9.0, -4.5, 27.0, 1.5, {"titre": "Génératrices", "couleur": (70, 190, 80), "gauche": True}),
                ("panneau", 9.0, 5.0, 27.0, 3.0, {"titre": "Fonctionnelles", "couleur": (70, 190, 80), "gauche": True})],
    "draconic_evolution": [("panneau", 14.0, -0.5, 5.4, 9.4, {"titre": "Modules", "couleur": (170, 80, 235)})],
    "alchimie": [("grille", -2.0, -6.75, 21.5, 13.0, None)],
    "esprits": [("pentacle", 0.0, 0.4, 22.0, 22.0, None)],   # étoile et anneau calés sur les quêtes (rayon ~9,5),
}
# structures isométriques des cadres de multiblocs : texture du bloc -> structure 3 x 3 x 3 de ce bloc
ICON = 1.25                                # taille (cases) de la texture du mod au centre d'un cadre


def fmt(v: float) -> str:
    return str(int(v)) if float(v).is_integer() else f"{v:g}"


def texture(style: str, w: float, h: float) -> str:
    name = f"{style}_{fmt(w).replace('.', '_')}x{fmt(h).replace('.', '_')}"
    path = TEX / f"{name}.png"
    W, H = max(8, round(w * PX)), max(8, round(h * PX))
    im = Image.new("RGBA", (W, H))
    d = ImageDraw.Draw(im)
    if style == "cercle":
        cx, cy, r = W / 2, H / 2, min(W, H) / 2 - 4
        for k, a in ((1.0, 150), (0.93, 90), (0.62, 120), (0.56, 70), (0.25, 110)):
            rr = r * k
            d.ellipse([cx - rr, cy - rr, cx + rr, cy + rr], outline=EDGE[:3] + (a,), width=3)
        for i in range(5):           # étoile à cinq branches inscrite
            a1, a2 = math.radians(-90 + i * 144), math.radians(-90 + (i + 1) * 144)
            d.line([(cx + r * 0.62 * math.cos(a1), cy + r * 0.62 * math.sin(a1)),
                    (cx + r * 0.62 * math.cos(a2), cy + r * 0.62 * math.sin(a2))], fill=EDGE[:3] + (90,), width=2)
        for i in range(48):          # graduations entre les deux grands cercles
            a = math.radians(i * 7.5)
            d.line([(cx + r * 0.93 * math.cos(a), cy + r * 0.93 * math.sin(a)),
                    (cx + r * math.cos(a), cy + r * math.sin(a))], fill=ACCENT[:3] + (120 if i % 4 else 220,), width=2)
    else:
        d.rectangle([0, 0, W - 1, H - 1], fill=FILL, outline=EDGE, width=2)
        if style == "grille":
            for i in range(1, int(w)):
                d.line([(i * W / w, 2), (i * W / w, H - 3)], fill=EDGE[:3] + (35,), width=1)
            for j in range(1, int(h)):
                d.line([(2, j * H / h), (W - 3, j * H / h)], fill=EDGE[:3] + (35,), width=1)
        if style != "bande":
            d.rectangle([2, 2, W - 3, 10], fill=EDGE[:3] + (40,))
        c = 14
        for (x0, y0, sx, sy) in ((0, 0, 1, 1), (W - 1, 0, -1, 1), (0, H - 1, 1, -1), (W - 1, H - 1, -1, -1)):
            d.line([(x0, y0), (x0 + sx * c, y0)], fill=ACCENT, width=3)
            d.line([(x0, y0), (x0, y0 + sy * c)], fill=ACCENT, width=3)
    TEX.mkdir(parents=True, exist_ok=True)
    im.save(path)
    return f"gscore:textures/gui/quetes/cadres/{name}.png"


def write_images(f: Path, specs: list) -> None:
    raw = f.read_bytes().decode("utf-8")
    crlf = "\r\n" in raw
    lines = raw.replace("\r\n", "\n").split("\n")
    q = lines.index("quests:")
    head = lines[:q]
    i = next((k for k, ln in enumerate(head) if ln.startswith("images:")), None)
    if i is not None:          # retire l'ancienne clé images: et ses lignes indentées
        j = i + 1
        while j < len(head) and (head[j].startswith("  ") or not head[j].strip()):
            j += 1
        head = head[:i] + head[j:]
    quests = [qq for qq in (yaml.safe_load(raw) or {}).get("quests") or [] if "x" in qq and "y" in qq]

    def couvert(x: float, y: float) -> bool:   # une quête recouvre l'icône centrale : on ne la dessine pas
        return any(abs(qq["x"] - x) < (ICON + qq.get("size", 1)) / 2 and abs(qq["y"] - y) < (ICON + qq.get("size", 1)) / 2
                   and not (abs(qq["x"] - x) < 0.01 and qq.get("size", 1) <= 0.5 and qq["y"] > y)  # la quête du multibloc, en bas du cadre
                   for qq in quests)

    block = ["images:"]
    for style, x, y, w, h, tex in specs:
        if style == "panneau":
            nom = f"panneau_{f.stem}_{dessins.slug(tex['titre'])}"
            if tex.get("gauche"):
                ref = dessins.save(dessins.bande(w, h, tex["titre"], tex["couleur"]), TEX, nom)
            else:
                ref = dessins.save(dessins.panneau(w, h, tex["titre"], tex["couleur"]), TEX, nom)
            block.append(f'  - {{image: "{ref}", x: {fmt(x)}, y: {fmt(y)}, width: {fmt(w)}, height: {fmt(h)}, order: -2}}')
            continue
        if style == "pentacle":
            ref = dessins.save(dessins.pentacle(w, h), TEX, f"pentacle_{fmt(w).replace('.', '_')}")
            block.append(f'  - {{image: "{ref}", x: {fmt(x)}, y: {fmt(y)}, width: {fmt(w)}, height: {fmt(h)}, order: -2}}')
            continue
        if style == "cadre" and tex and ":block/" in tex and not couvert(x, y + 0.25):
            import icons_jar
            t = icons_jar.texture(tex)
            if t is not None:
                faces = {"c": (t, t, t)}
                plan = [(a, b, c, "c") for a in range(3) for b in range(3) for c in range(3)]
                nom = "multibloc_" + dessins.slug(tex.split(":")[1])
                ref = dessins.save(dessins.multibloc(w, h, faces, plan, nom), TEX, nom)
                block.append(f'  - {{image: "{ref}", x: {fmt(x)}, y: {fmt(y)}, width: {fmt(w)}, height: {fmt(h)}, order: -2}}')
                continue
        block.append(f'  - {{image: "{texture(style, w, h)}", x: {fmt(x)}, y: {fmt(y)}, width: {fmt(w)}, '
                     f'height: {fmt(h)}, order: -2}}')
        if tex and not couvert(x, y + 0.25):
            ns, _, path = tex.partition(":")
            block.append(f'  - {{image: "{ns}:textures/{path}.png", x: {fmt(x)}, y: {fmt(y + 0.25)}, width: {fmt(ICON)}, '
                         f'height: {fmt(ICON)}, order: -1}}')
    text = "\n".join(head + block + lines[q:])
    f.write_bytes((text.replace("\n", "\r\n") if crlf else text).encode("utf-8"))


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--src", type=Path, default=ROOT / "quests-src")
    args = ap.parse_args(argv)
    for cid, specs in CADRES.items():
        f = args.src / "chapters" / f"{cid}.yaml"
        if f.exists():
            write_images(f, specs)
            print(f"{cid}: {len(specs)} cadre(s)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
