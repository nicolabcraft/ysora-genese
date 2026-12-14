#!/usr/bin/env python3
"""Chapitres de mod repris de Ragnamod VII : le cœur RVII garde ses positions, nos ajouts vont dans des panneaux titrés.

Une quête est « cœur » si sa position est celle d'une quête du chapitre RVII source (lecture seule du livre RVII).
Les autres (objets ajoutés, extensions) sont rangées par mod dans des panneaux titrés (dessins de quests_dessins),
posés à côté du cœur. Les lignes entre le cœur et un panneau, ou entre deux panneaux, sont masquées.

  python tools/quests_ajouts.py [--src quests-src] [--rvii DIR] [chapitres...]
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
import quests_rvii as qr  # noqa: E402
from quests_panneaux import write_images, fmt  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
TEX = ROOT / "pack" / "overrides" / "kubejs" / "assets" / "gscore" / "textures" / "gui" / "quetes" / "cadres"

# chapitre -> (chapitre RVII source, [(titre, couleur, espaces de noms des objets ; None = tout le reste)])
AJOUTS = {
    "stockage": ("ae2", [("AE2", (60, 200, 230), ["ae2"]),
                         ("Extensions", (170, 90, 230), ["expandedae", "extendedae", "advanced_ae", "megacells",
                                                         "merequester", "appflux", "ae2additions"]),
                         ("QIO", (90, 225, 150), None)]),
    "agriculture": ("mystical_agriculture", [("Graines", (70, 190, 80), ["mysticalagriculture"]),
                                             ("Fermes", (225, 200, 60), None)]),
    "mecanique": ("create", [("Create", (236, 170, 60), ["create", "createaddition", "create_enchantment_industry",
                                                         "sliceanddice"]),
                             ("Extensions", (60, 140, 235), None)]),
    "source": ("ars_nouveau", [("Ars Nouveau", (60, 140, 235), None),
                               ("Extensions", (170, 90, 230), ["ars_elemancy", "ars_elemental", "ars_controle",
                                                               "ars_additions"])]),
    "poulets": ("chickens", [("Races", (236, 200, 60), ["chickens"]), ("Élevage", (70, 190, 80), None)]),
    "pneumaticcraft": ("pneumaticcraft", [("Améliorations", (214, 52, 46), None)]),
    "powah": ("powah", [("Cristaux", (60, 200, 230), None)]),
    "arcanus": ("forbidden_and_arcanus", [("Arcanes", (170, 90, 230), None)]),
    "hostilenetworks": ("hostil_neural_networks", [("Modèles", (60, 200, 230), None)]),
}
TITRE, MARGE, ECART = 1.6, 0.75, 1.0
DEFAULT_RVII = Path("G:/dev-tmp/galactic/ref/Ragnamod-VII-Skyblock/config/ftbquests/quests/chapters")


def objet(q: dict) -> str:
    for t in q.get("tasks") or []:
        it = t.get("item")
        if isinstance(it, dict):
            it = it.get("item") or it.get("id")
        if it:
            return it
    ic = q.get("icon")
    return ic if isinstance(ic, str) else (ic or {}).get("item", "") if isinstance(ic, dict) else ""


def ranger(m: list, deps: dict, sizes: dict) -> tuple[dict, set]:
    """Contenu d'un panneau : chaque groupe relié placé en lignes, les quêtes seules en grille serrée, le tout rangé
    en étagères (largeur visée : un peu plus large que haut). Positions locales, coin haut gauche en (0, 0)."""
    local = {q: [d for d in deps[q] if d in m] for q in m}
    voisins = defaultdict(set)
    for q in m:
        for d in local[q]:
            voisins[q].add(d)
            voisins[d].add(q)
    vus, comps = set(), []
    for q in m:
        if q in vus:
            continue
        pile, comp = [q], []
        vus.add(q)
        while pile:
            n = pile.pop()
            comp.append(n)
            for v in voisins[n]:
                if v not in vus:
                    vus.add(v)
                    pile.append(v)
        comps.append([x for x in m if x in set(comp)])
    blocs, cach = [], set()
    seuls = [c[0] for c in comps if len(c) == 1 and sizes[c[0]] <= 1.0]
    for c in comps:
        if len(c) == 1 and sizes[c[0]] > 1.0:          # grand jalon seul : son propre bloc
            blocs.append({c[0]: (0.0, 0.0)})
    for c in comps:
        if len(c) > 1:
            p, h = ql.rows_layout(c, {q: local[q] for q in c}, {q: sizes[q] for q in c})
            cach |= h
            blocs.append(p)
    if seuls:
        cols = max(1, math.ceil(math.sqrt(len(seuls) * 1.6)))
        cel = 1.0
        blocs.append({q: ((i % cols) * cel, (i // cols) * cel) for i, q in enumerate(seuls)})
    norm = []
    for p in blocs:
        x0 = math.floor(min(v[0] - sizes[q] / 2 for q, v in p.items()) * 2) / 2
        y0 = math.floor(min(v[1] - sizes[q] / 2 for q, v in p.items()) * 2) / 2
        p = {q: (v[0] - x0, v[1] - y0) for q, v in p.items()}
        w = max(v[0] + sizes[q] / 2 for q, v in p.items())
        h = max(v[1] + sizes[q] / 2 for q, v in p.items())
        norm.append((p, w, h))
    norm.sort(key=lambda b: -b[2])
    aire = sum(w * h for _, w, h in norm)
    cible = max(max(w for _, w, _ in norm), math.sqrt(aire) * 1.4)
    out, x, y, hl = {}, 0.0, 0.0, 0.0
    for p, w, h in norm:
        if x > 0 and x + w > cible:
            y += hl + 1.0
            x, hl = 0.0, 0.0
        for q, v in p.items():
            out[q] = (v[0] + x, v[1] + y)
        x += w + 1.0
        hl = max(hl, h)
    return out, cach


def traiter(f: Path, rvii: Path, cfg) -> str:
    src, panneaux = cfg
    rc = qr.snbt_parse((rvii / f"{src}.snbt").read_text(encoding="utf-8"))
    coeur_pos = {(float(q["x"]), float(q["y"])) for q in rc.get("quests", [])}
    raw = f.read_bytes().decode("utf-8")
    nl = "\r\n" if "\r\n" in raw else "\n"
    data = yaml.safe_load(raw)
    qs = data["quests"]
    ids = [q["id"] for q in qs]
    sizes = {q["id"]: float(q.get("size") or 1.0) for q in qs}
    deps = {q["id"]: [d for d in (q.get("dependencies") or []) if d in sizes] for q in qs}
    pos0 = {q["id"]: (float(q["x"]), float(q["y"])) for q in qs}
    coeur = [q for q in ids if pos0[q] in coeur_pos]
    ajouts = [q for q in ids if q not in set(coeur)]
    if not ajouts:
        return f"{f.stem} : aucun ajout"
    byid = {q["id"]: q for q in qs}
    groupe = {}
    for q in ajouts:
        ns = objet(byid[q]).lstrip("#").split(":")[0]
        k = next((i for i, (_, _, nss) in enumerate(panneaux) if nss and ns in nss), None)
        if k is None:
            k = next((i for i, (_, _, nss) in enumerate(panneaux) if nss is None), len(panneaux) - 1)
        groupe[q] = k
    boites = []
    for i, (titre, couleur, _) in enumerate(panneaux):
        m = [q for q in ajouts if groupe[q] == i]
        if not m:
            continue
        p, cach = ranger(m, deps, sizes)
        w = max(v[0] + sizes[q] / 2 for q, v in p.items()) + 2 * MARGE
        h = max(v[1] + sizes[q] / 2 for q, v in p.items()) + 2 * MARGE + TITRE
        boites.append({"titre": titre, "couleur": couleur, "pos": p, "cach": cach, "w": w, "h": h})
    # panneaux posés à droite du cœur (cœur haut) ou dessous (cœur large), en file
    cx0 = min(pos0[q][0] - sizes[q] / 2 for q in coeur)
    cx1 = max(pos0[q][0] + sizes[q] / 2 for q in coeur)
    cy0 = min(pos0[q][1] - sizes[q] / 2 for q in coeur)
    cy1 = max(pos0[q][1] + sizes[q] / 2 for q in coeur)
    a_droite = (cx1 - cx0) < (cy1 - cy0) * 1.6
    final = {q: pos0[q] for q in coeur}
    imgs = []
    x = math.ceil(cx1 + 1.5) if a_droite else math.floor(cx0)
    y = math.floor(cy0) if a_droite else math.ceil(cy1 + 1.5)
    for b in boites:
        ox = round((x + MARGE) * 2) / 2
        oy = round((y + TITRE + MARGE) * 2) / 2
        for q, v in b["pos"].items():
            final[q] = (v[0] + ox, v[1] + oy)
        nom = f"panneau_{f.stem}_{dessins.slug(b['titre'])}"
        ref = dessins.save(dessins.panneau(b["w"], b["h"], b["titre"], b["couleur"]), TEX, nom)
        imgs.append((ref, x + b["w"] / 2, y + b["h"] / 2, b["w"], b["h"]))
        if a_droite:
            y += b["h"] + ECART
        else:
            x += b["w"] + ECART
    cache = defaultdict(set)
    for b in boites:
        for d, q in b["cach"]:
            cache[q].add(d)
    for q in ids:
        for d in deps[q]:
            if (q in groupe) != (d in groupe) or (q in groupe and groupe[q] != groupe[d]):
                cache[q].add(d)
    # anciennes lignes masquées du cœur : gardées
    for q in coeur:
        for h in byid[q].get("hidden_lines") or []:
            cache[q].add(h)
    lines = raw.split(nl)
    out, cur = [], None
    for ln in lines:
        m = re.match(r"^  - id: (\S+)", ln)
        if m:
            cur = m.group(1)
            out.append(ln)
            px, py = final[cur]
            out.append(f"    x: {fmt(px)}")
            out.append(f"    y: {fmt(py)}")
            if cache[cur]:
                out.append(f"    hidden_lines: [{', '.join(sorted(cache[cur]))}]")
            continue
        if cur and re.match(r"^    (x|y|hidden_lines):", ln):
            continue
        out.append(ln)
    f.write_bytes(nl.join(out).encode("utf-8"))
    # images : celles déjà là (cadres...) + les panneaux
    old = [i for i in (data.get("images") or []) if "/cadres/panneau_" + f.stem + "_" not in i["image"]]
    keep = [(i["image"], i["x"], i["y"], i["width"], i["height"]) for i in old]
    write_images(f, keep + imgs)
    return f"{f.stem} : cœur {len(coeur)}, {len(ajouts)} ajout(s) en {len(boites)} panneau(x) {'à droite' if a_droite else 'dessous'}"


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--src", type=Path, default=ROOT / "quests-src")
    ap.add_argument("--rvii", type=Path, default=DEFAULT_RVII)
    ap.add_argument("chapitres", nargs="*")
    args = ap.parse_args(argv)
    for cid, cfg in AJOUTS.items():
        if args.chapitres and cid not in args.chapitres:
            continue
        print(traiter(args.src / "chapters" / f"{cid}.yaml", args.rvii, cfg))
    return 0


if __name__ == "__main__":
    sys.exit(main())
