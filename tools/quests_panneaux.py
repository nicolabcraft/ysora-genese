#!/usr/bin/env python3
"""Divers en panneaux titrés, façon « Miscellaneous » de Ragnamod VII (#7) : une famille de petits mods par panneau.

Chaque famille (une quête racine et tout ce qui en descend) va dans un panneau ; les quêtes du panneau sont placées
en lignes (rows_layout), les panneaux sont rangés en deux bandes. Les lignes entre deux panneaux sont masquées.
Écrit x, y et hidden_lines dans quests-src/chapters/divers.yaml, puis la clé images: (dessins de quests_dessins).

  python tools/quests_panneaux.py [--src quests-src]
"""
from __future__ import annotations

import argparse
import math
import re
import sys
from collections import defaultdict
from pathlib import Path

import yaml

sys.path.insert(0, str(Path(__file__).resolve().parent))
import quests_layout as ql  # noqa: E402
import quests_dessins as dessins  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
TEX = ROOT / "pack" / "overrides" / "kubejs" / "assets" / "gscore" / "textures" / "gui" / "quetes" / "cadres"

# panneaux de Divers : titre, couleur du titre, quêtes d'ancrage. Une quête va dans le panneau de son plus proche
# ancêtre d'ancrage (elle-même d'abord) ; chaque ancrage forme un bloc, les blocs sont rangés dans le panneau.
PANNEAUX = [
    ("Stockage", (214, 52, 46), ["stockage_intro", "ender", "bibliotheque"]),
    ("Fermes", (70, 190, 80), ["fermes_intro", "intro", "ext_botany", "tamis_meca"]),
    ("Cuisine", (236, 170, 60), ["terre_riche"]),
    ("Confort", (60, 140, 235), ["confort_intro"]),
    ("Machines", (40, 200, 200), ["batterie", "routeur", "flux", "important_message_regarding_the_hostile_neural"]),
    ("Boss", (230, 80, 40), ["kill_cataclysm_netherite_monstrosity", "kill_cataclysm_ignited_revenant",
                             "kill_cataclysm_ender_golem", "kill_cataclysm_ender_guardian", "armure_ignitium"]),
    ("Équipement", (200, 200, 210), ["equipement_intro", "armure_sylve"]),
    ("Magie", (170, 90, 230), ["livre_fer", "sang_tome"]),
    ("Exploration", (225, 200, 60), ["explorateur_intro", "manteau_intro"]),
]
TITRE = 1.6          # hauteur de la bande du titre (cases)
MARGE = 1.0          # marge intérieure autour des quêtes
ECART = 1.0          # écart entre deux panneaux
LARGEUR = 62.0       # largeur visée d'une bande de panneaux


def fmt(v: float) -> str:
    return str(int(v)) if float(v).is_integer() else f"{v:g}"


def familles(qs: list[dict]) -> dict[str, str]:
    ids = {q["id"] for q in qs}
    deps = {q["id"]: [d for d in (q.get("dependencies") or []) if d in ids] for q in qs}

    def racine(i: str, vus=()) -> str:
        return i if not deps[i] or i in vus else racine(deps[i][0], vus + (i,))
    return {q["id"]: racine(q["id"]) for q in qs}


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--src", type=Path, default=ROOT / "quests-src")
    args = ap.parse_args(argv)
    f = args.src / "chapters" / "divers.yaml"
    raw = f.read_bytes().decode("utf-8")
    nl = "\r\n" if "\r\n" in raw else "\n"
    data = yaml.safe_load(raw)
    qs = data["quests"]
    ids = [q["id"] for q in qs]
    fam = familles(qs)
    alldeps = {q["id"]: [d for d in (q.get("dependencies") or []) if d in fam] for q in qs}
    sizes = {q["id"]: float(q.get("size") or 1.0) for q in qs}
    ancre_panneau = {a: i for i, (_, _, ancres) in enumerate(PANNEAUX) for a in ancres}

    def ancre(q: str, vus=()) -> str | None:          # plus proche ancêtre d'ancrage (par la première dépendance)
        if q in ancre_panneau:
            return q
        if q in vus or not alldeps[q]:
            return None
        return ancre(alldeps[q][0], vus + (q,))
    bloc_de = {}
    for q in ids:
        a = ancre(q)
        if a is None:
            a = fam[q]
            ancre_panneau.setdefault(a, len(PANNEAUX) - 1)
            print("sans ancrage, rangée dans le dernier panneau :", q)
        bloc_de[q] = a
    blocs = defaultdict(list)
    for q in ids:
        blocs[bloc_de[q]].append(q)
    panneau_de = {q: ancre_panneau[bloc_de[q]] for q in ids}

    def placer(m: list) -> tuple[dict, set, float, float]:
        local = {q: [d for d in alldeps[q] if d in m] for q in m}
        pos, cach = ql.rows_layout(m, local, {q: sizes[q] for q in m})
        x0 = min(p[0] - sizes[q] / 2 for q, p in pos.items())
        y0 = min(p[1] - sizes[q] / 2 for q, p in pos.items())
        x0, y0 = math.floor(x0 * 2) / 2, math.floor(y0 * 2) / 2
        pos = {q: (p[0] - x0, p[1] - y0) for q, p in pos.items()}
        w = max(p[0] + sizes[q] / 2 for q, p in pos.items())
        h = max(p[1] + sizes[q] / 2 for q, p in pos.items())
        return pos, cach, w, h
    # chaque panneau : ses blocs placés en lignes puis rangés en étagères, largeur visée ~ carré un peu large
    boites = []
    for i, (titre, couleur, ancres) in enumerate(PANNEAUX):
        bl = [placer(blocs[a]) for a in ancres if blocs.get(a)] + \
             [placer(blocs[a]) for a in blocs if ancre_panneau.get(a) == i and a not in ancres]
        aire = sum(w * h for _, _, w, h in bl)
        cible = max(max(w for _, _, w, _ in bl), math.sqrt(aire) * 1.5)
        bl.sort(key=lambda b: -b[3])
        pos, cach = {}, set()
        x = y = hl = 0.0
        lw = 0.0
        for bp, bc, w, h in bl:
            if x > 0 and x + w > cible:
                y += hl + 1.0
                x, hl = 0.0, 0.0
            for q, (px, py) in bp.items():
                pos[q] = (px + x, py + y)
            cach |= bc
            lw = max(lw, x + w)
            x += w + 1.0
            hl = max(hl, h)
        w = lw + 2 * MARGE
        h = y + hl + 2 * MARGE + TITRE
        boites.append({"titre": titre, "couleur": couleur, "pos": pos, "cach": cach, "x0": 0.0, "y0": 0.0, "w": w, "h": h})
    # rangement en bandes, plus grands d'abord ; la largeur de bande retenue est celle qui laisse le moins de vide
    # (rapport largeur / hauteur du chapitre entre 1,3 et 2,2, comme un écran)
    ordre = sorted(range(len(boites)), key=lambda i: -boites[i]["h"] * boites[i]["w"])

    def bander(L: float) -> list:
        res, cur, lw = [], [], 0.0
        for i in ordre:
            if cur and lw + boites[i]["w"] > L:
                res.append(cur)
                cur, lw = [], 0.0
            cur.append(i)
            lw += boites[i]["w"] + ECART
        return res + ([cur] if cur else [])

    def cout(bd: list) -> float:
        lg = max(sum(boites[i]["w"] for i in b) + ECART * (len(b) - 1) for b in bd)
        ht = sum(max(boites[i]["h"] for i in b) for b in bd) + ECART * (len(bd) - 1)
        plein = sum(boites[i]["w"] * boites[i]["h"] for i in ordre)
        r = lg / ht
        return lg * ht - plein + (0 if 1.3 <= r <= 2.2 else 10 * lg * ht)
    bandes = min((bander(L) for L in [x * 0.5 for x in range(40, 240)]), key=cout)
    final, cache, specs = {}, defaultdict(list), []
    y = 0.0
    largeur = max(sum(boites[i]["w"] for i in b) + ECART * (len(b) - 1) for b in bandes)
    for b in bandes:
        hb = max(boites[i]["h"] for i in b)
        lb = sum(boites[i]["w"] for i in b) + ECART * (len(b) - 1)
        x = (largeur - lb) / 2
        for i in b:
            bx = boites[i]
            vide = (hb - bx["h"]) / 2 if len(b) > 1 else 0.0     # contenu centré en hauteur dans un panneau étiré
            bx["h"] = hb if len(b) > 1 else bx["h"]
            ox = round((x + MARGE - bx["x0"]) * 2) / 2          # décalage sur la grille de 0,5 : l'écart entre quêtes reste exact
            oy = round((y + TITRE + MARGE + vide - bx["y0"]) * 2) / 2
            for q, (px, py) in bx["pos"].items():
                final[q] = (px + ox, py + oy)
            for (d, q) in bx["cach"]:
                cache[q].append(d)
            specs.append(("panneau", x + bx["w"] / 2, y + bx["h"] / 2, bx["w"], bx["h"], bx))
            x += bx["w"] + ECART
        y += hb + ECART
    # centre le chapitre sur l'origine
    cx, cy = largeur / 2, y / 2
    final = {q: (p[0] - cx, p[1] - cy) for q, p in final.items()}
    inter = 0
    for q in ids:
        for d in alldeps[q]:
            if (bloc_de[d] != bloc_de[q]) and d not in cache[q]:
                cache[q].append(d)
                inter += 1
    # écriture : x, y, hidden_lines de chaque quête, le reste du fichier intact
    lines = raw.split(nl)
    out, cur_id = [], None
    for ln in lines:
        m = re.match(r"^  - id: (\S+)", ln)
        if m:
            cur_id = m.group(1)
            out.append(ln)
            px, py = final[cur_id]
            out.append(f"    x: {fmt(px)}")
            out.append(f"    y: {fmt(py)}")
            if cache[cur_id]:
                out.append(f"    hidden_lines: [{', '.join(sorted(set(cache[cur_id])))}]")
            continue
        if cur_id and re.match(r"^    (x|y|hidden_lines):", ln):
            continue
        out.append(ln)
    f.write_bytes(nl.join(out).encode("utf-8"))
    # images : un panneau titré par famille
    imgs = []
    for _, x, y, w, h, bx in specs:
        nom = "panneau_divers_" + dessins.slug(bx["titre"])
        ref = dessins.save(dessins.panneau(w, h, bx["titre"], bx["couleur"]), TEX, nom)
        imgs.append((ref, x - cx, y - cy, w, h))
    write_images(f, imgs)
    print(f"divers : {len(specs)} panneaux, {len(final)} quêtes, {inter} ligne(s) entre panneaux masquée(s)")
    return 0


def write_images(f: Path, imgs: list) -> None:
    raw = f.read_bytes().decode("utf-8")
    nl = "\r\n" if "\r\n" in raw else "\n"
    lines = raw.split(nl)
    q = lines.index("quests:")
    head = lines[:q]
    i = next((k for k, ln in enumerate(head) if ln.startswith("images:")), None)
    if i is not None:
        j = i + 1
        while j < len(head) and (head[j].startswith("  ") or not head[j].strip()):
            j += 1
        head = head[:i] + head[j:]
    block = ["images:"] + [f'  - {{image: "{ref}", x: {fmt(round(x, 2))}, y: {fmt(round(y, 2))}, width: {fmt(round(w, 2))}, '
                           f'height: {fmt(round(h, 2))}, order: -2}}' for ref, x, y, w, h in imgs]
    f.write_bytes(nl.join(head + block + lines[q:]).encode("utf-8"))


if __name__ == "__main__":
    sys.exit(main())
