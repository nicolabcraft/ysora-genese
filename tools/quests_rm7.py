#!/usr/bin/env python3
"""Mise en page du livre de quêtes au style Ragnamod VII (MLDEG) : tuiles carrées jointives, jalons hexagonaux,
branches compactes, chapitre centré sur l'origine (voir docs/outils/quetes-rvii-style.md).

    python tools/quests_rm7.py [--src quests-src] [--out quests-src] [--only a,b] [--rvii-zip ZIP]

Le texte des quêtes n'est jamais touché : seuls x, y, shape, size, hidden_lines (et icon des multiblocs IE)
changent dans chaque bloc, et dans l'en-tête les clés layout, default_quest_shape et images.

Modes (table PLAN) :
- calque : chapitre de mod qui a un équivalent RVII. Une quête posée sur une case d'une quête RVII garde sa case,
  prend la forme et la taille de la quête RVII ; les autres poussent en tuiles jointives contre leur parent, en
  comblant d'abord les cases RVII restées vides (même nombre de branches, mêmes positions relatives que RVII) ;
- garde : positions gardées (tableau périodique, pentacle, feuille de route, Immersive Engineering) ;
- radial : poulets, disposés comme le chapitre Chickens de RVII (anneaux autour de la quête centrale) ;
- auto : chapitre propre à Ysora. Une seule grappe de tuiles jointives pousse depuis la racine, chaque quête contre
  son parent, en largeur (rapport 2) ; quelques jalons (un pour douze quêtes) restent des hexagones de 2, les
  autres quêtes de taille >= 1,5 deviennent des octogones de 1. Le logo éventuel est posé juste au-dessus.
Partout : panneaux et fausses images de multiblocs retirés, lignes qui croisent ou traversent masquées, contenu
centré (le milieu de la boîte englobante, images comprises, est l'origine du chapitre). Les panneaux titrés gardés
(MekaSuit, modules Draconic) sont recalés sur leurs quêtes (titre libre, côtés rentrés) ; un bandeau qui mord sur
une quête voisine s'écarte ; une quête à cheval sur le bord d'une image en sort.
RM7_DEBUG=1 affiche les quêtes déplacées par la résolution des chevauchements.

Outil de migration : il lit des positions « à la Ragnamod » (cases des quêtes RVII) ; on le relance sur une copie
d'origine du livre, pas sur sa propre sortie (les cases RVII ne coïncident plus une fois le chapitre centré).
"""
from __future__ import annotations

import argparse
import math
import os
import re
import sys
import zipfile
from collections import Counter, defaultdict
from pathlib import Path

import yaml

sys.path.insert(0, str(Path(__file__).resolve().parent))
import quests_layout as ql  # noqa: E402
import quests_rvii as qr  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
ZIP_NAME = "Ragnamod-VII-7.2.1.zip"
ZIP_CHAPTERS = "overrides/config/ftbquests/quests/chapters/"

CALQUE = {
    "mecanique": "create", "stockage": "ae2", "mekanism": "mekanism", "botania": "botania",
    "industrial_foregoing": "industrial_foregoing", "pneumaticcraft": "pneumaticcraft", "powah": "powah",
    "psi": "psi", "draconic_evolution": "draconic_evolution", "hostilenetworks": "hostil_neural_networks",
    "logistique": "rftools_and_co", "arcanus": "forbidden_and_arcanus", "aura": "nature_aura",
    "source": "ars_nouveau", "sang": "evilcraft", "espace": "add_astra", "divers": "miscellaneous",
    "agriculture": "mystical_agriculture",
}
GARDE = {"alchimie", "esprits", "feuille_de_route", "industrie", "divers"}
RADIAL = {"poulets": "chickens"}
# Images gardées : décors à la Ragnamod (logo, tableau périodique, pentacle, bandeaux, panneaux remplis en grille).
IMAGE_DROP = re.compile(r"cadres/(panneau_(?!mekanism_mekasuit|draconic_evolution_modules|divers_|botania_)|multibloc_|cadre_)"
                        r"|immersiveengineering:textures/item/")
# Multiblocs d'Immersive Engineering : le jeu fournit un objet par multibloc, dont l'icône est le vrai modèle 3D.
IE_MULTIBLOCS = {
    "assembler_quest_2": "assembler", "automated_workbench_quest": "auto_workbench",
    "bottling_machine_quest": "bottling_machine", "crusher_quest": "crusher", "diesel_generator_quest": "diesel_generator",
    "excavator_quest": "excavator", "fermenter_quest": "fermenter", "metal_press_quest": "metal_press",
    "mixer_quest": "mixer", "refinery_quest": "refinery", "squeezer_quest": "squeezer", "sawmill_quest": "sawmill",
    "arc_furnace_quest": "arc_furnace", "coke_oven_quest": "coke_oven", "blast_furnace_quest": "blast_furnace",
}
HUB_SHAPES = {"ysora_console_hex": "hexagon"}
KEEP_SHAPES = {"hexagon", "octagon", "gear", "diamond", "pentagon", "heart", "circle", "rsquare", "square"}


# --------------------------------------------------------------------------
# Ragnamod VII
# --------------------------------------------------------------------------

def find_zip() -> Path | None:
    env = os.environ.get("RVII_ZIP")
    if env:
        return Path(env)
    for p in [ROOT, *ROOT.parents][:5]:
        if (p / ZIP_NAME).exists():
            return p / ZIP_NAME
    return None


def load_rvii_chapter(name: str, zpath: Path | None) -> dict | None:
    if zpath and zpath.exists():
        with zipfile.ZipFile(zpath) as z:
            n = ZIP_CHAPTERS + name + ".snbt"
            if n in z.namelist():
                return qr.snbt_parse(z.read(n).decode("utf-8"))
    f = qr.DEFAULT_RVII / "chapters" / f"{name}.snbt"
    return qr.snbt_parse(f.read_text(encoding="utf-8")) if f.exists() else None


def rvii_slots(c: dict) -> dict:
    """{(x, y): (forme, taille)} des quêtes d'un chapitre RVII (forme par défaut du chapitre, sinon cercle)."""
    dshape = c.get("default_quest_shape") or "circle"
    out = {}
    for q in c.get("quests", []):
        out[(float(q.get("x", 0)), float(q.get("y", 0)))] = (q.get("shape") or dshape, float(q.get("size", 1.0)))
    return out


# --------------------------------------------------------------------------
# Géométrie
# --------------------------------------------------------------------------

def collide(p, s, pos: dict, sizes: dict, skip=None) -> bool:
    """Deux tuiles se recouvrent (jointives : pas de recouvrement)."""
    for n, o in pos.items():
        if n == skip:
            continue
        lim = (s + sizes[n]) / 2 - 1e-6
        if abs(p[0] - o[0]) < lim and abs(p[1] - o[1]) < lim:
            return True
    return False


def gap(p, s, o, so) -> float:
    """Écart entre deux tuiles carrées (0 : jointives)."""
    return max(abs(p[0] - o[0]) - (s + so) / 2, abs(p[1] - o[1]) - (s + so) / 2, 0.0)


def through_any(a, b, pos: dict, sizes: dict, skip) -> bool:
    for n, p in pos.items():
        if n in skip:
            continue
        if ql.dist_point_segment(p, a, b) < sizes[n] / 2 + ql.THROUGH_MARGIN:
            return True
    return False


def lattice_of(size: float, origin) -> tuple[float, float]:
    """Décalage de la grille d'une tuile : taille 1 sur les cases, taille 2 au coin de quatre cases."""
    if abs(size - 2.0) < 1e-6:
        return ((origin[0] + 0.5) % 1.0, (origin[1] + 0.5) % 1.0)
    return (origin[0] % 1.0, origin[1] % 1.0)


def candidates(anchor, size, origin, radius: int):
    ox, oy = lattice_of(size, origin)
    ax, ay = round(anchor[0] - ox), round(anchor[1] - oy)
    for r in range(0, radius + 1):
        for dx in range(-r, r + 1):
            for dy in range(-r, r + 1):
                if max(abs(dx), abs(dy)) == r:
                    yield (ax + dx + ox, ay + dy + oy)


def grow(order: list, deps: dict, sizes: dict, pos: dict, origin, *, holes=(), centre=None, forbid=None,
         hub_of=None, weights=(1.0, 0.25, 0.08), aspect=1.8) -> None:
    """Pose chaque quête de `order` (sans position) en tuile jointive contre son parent déjà posé.

    Coût d'une case : écart au parent le plus proche (primordial), distances aux autres parents, distance au
    centre de la grappe (compacité), bonus pour une case RVII restée vide, malus si la ligne vers le parent
    traverse une autre quête.
    """
    holes = set(holes)
    w_par, w_other, w_centre = weights
    for q in order:
        if q in pos:
            continue
        s = sizes[q]
        parents = [d for d in deps.get(q, []) if d in pos]
        if parents:
            anchor = min((pos[d] for d in parents), key=lambda p: math.dist(p, centre or p))
        else:
            anchor = centre or (0.0, 0.0)
        hub = hub_of.get(q) if hub_of else None
        hc = pos.get(hub) if hub else (centre or anchor)
        best, best_cost = None, None
        for c in candidates(anchor, s, origin, 14):
            if collide(c, s, pos, sizes):
                continue
            if forbid and forbid(c, s, q):
                continue
            gaps = [gap(c, s, pos[d], sizes[d]) for d in parents] or [math.dist(c, anchor)]
            cost = min(gaps) * 4.0 * w_par + sum(gaps) * w_other
            cost += (abs(c[0] - hc[0]) + abs(c[1] - hc[1]) * aspect) * w_centre
            if parents:
                near = min(parents, key=lambda d: gap(c, s, pos[d], sizes[d]))
                if through_any(pos[near], c, pos, sizes, (near,)):
                    cost += 3.0
                if min(gaps) > 1e-6:
                    cost += 0.5
            if (round(c[0], 3), round(c[1], 3)) in holes:
                cost -= 0.45
            key = (round(cost, 6), c[1], c[0])
            if best_cost is None or key < best_cost:
                best, best_cost = c, key
            if best_cost[0] < -1 and math.dist(c, anchor) > 6:
                break
        if best is None:
            raise RuntimeError(f"aucune case pour {q}")
        pos[q] = best
        holes.discard((round(best[0], 3), round(best[1], 3)))


def topo(ids: list, deps: dict) -> list:
    """Ordre des parents avant les enfants, stable (ordre du fichier)."""
    out, seen, temp = [], set(), set()
    idx = {q: i for i, q in enumerate(ids)}

    def visit(q):
        if q in seen or q in temp:
            return
        temp.add(q)
        for d in sorted(deps.get(q, []), key=lambda d: idx.get(d, 0)):
            if d in idx:
                visit(d)
        temp.discard(q)
        seen.add(q)
        out.append(q)
    for q in ids:
        visit(q)
    return out


# --------------------------------------------------------------------------
# Modes
# --------------------------------------------------------------------------

def layout_calque(ids, deps, sizes, shapes, cur, rslots, extra_fixed=()):
    pos, fixed = {}, set()
    for q in ids:
        p = cur.get(q)
        if p is not None and (p in rslots or q in extra_fixed):
            if p in pos.values():
                continue
            pos[q] = p
            fixed.add(q)
            if p in rslots:
                shapes[q], sizes[q] = rslots[p]
                if sizes[q] < 1.0:      # repère RVII sous une image : tuile pleine
                    sizes[q] = 1.0
    if not pos:
        return None
    for q in ids:                 # une tuile trop grande pour sa case (taille changée) : rien à faire, la case reste
        pass
    origin = Counter((p[0] % 1.0, p[1] % 1.0) for q, p in pos.items() if abs(sizes[q] - 1.0) < 1e-6).most_common(1)
    origin = origin[0][0] if origin else (0.0, 0.0)
    holes = [(round(p[0], 3), round(p[1], 3)) for p in rslots if p not in pos.values()]
    xs = [p[0] for p in pos.values()]
    ys = [p[1] for p in pos.values()]
    centre = (sum(xs) / len(xs), sum(ys) / len(ys))
    rest = [q for q in topo(ids, deps) if q not in pos]
    kids = Counter(d for q in ids for d in deps.get(q, []))
    big = sorted((q for q in rest if sizes[q] >= 1.5), key=lambda q: (-sizes[q], -kids[q], ids.index(q)))
    hubs = set(big[:max(1, round(len(rest) / 15))])
    for q in rest:
        if q in hubs:
            sizes[q] = 2.0
            shapes[q] = "hexagon"
        elif sizes[q] >= 1.5:
            sizes[q] = 1.0
            shapes[q] = "octagon"
        else:
            sizes[q] = 1.0
            if shapes[q] not in KEEP_SHAPES or shapes[q] == "ysora_console":
                shapes[q] = "square"
    grow(rest, deps, sizes, pos, origin, holes=holes, centre=centre)
    return pos


def pick_hubs(ids, deps, sizes, kids) -> list:
    hubs = [q for q in ids if sizes[q] >= 1.5]
    if not hubs or hubs[0] != ids[0] and not deps.get(ids[0]):
        roots = [q for q in ids if not deps.get(q)]
        if roots and roots[0] not in hubs:
            hubs.insert(0, roots[0])
    n = len(ids)
    want = max(1, math.ceil(n / 14))
    if len(hubs) < want:
        extra = sorted((q for q in ids if q not in hubs), key=lambda q: (-len(kids[q]), ids.index(q)))
        for q in extra[: want - len(hubs)]:
            if len(kids[q]) >= 3:
                hubs.append(q)
    return [q for q in topo(ids, deps) if q in hubs]


def depth_order(ids: list, deps: dict) -> list:
    """Ordre par profondeur (plus long chemin depuis une racine), puis ordre du fichier."""
    order = topo(ids, deps)
    depth = {}
    for q in order:
        depth[q] = 1 + max((depth[d] for d in deps.get(q, []) if d in depth), default=-1)
    idx = {q: i for i, q in enumerate(ids)}
    return sorted(order, key=lambda q: (depth[q], idx[q]))


def layout_auto(ids, deps, sizes, shapes, aspect=2.0):
    """Une seule grappe de tuiles jointives qui pousse depuis la quête d'entrée, plus large que haute (comme les
    chapitres Blood Magic, Hexerei ou Nature's Aura de RVII) ; les jalons y sont des hexagones de 2."""
    kids = Counter(d for q in ids for d in deps.get(q, []))
    big = [q for q in ids if sizes[q] >= 1.5]
    keep = max(1, round(len(ids) / 12))
    big.sort(key=lambda q: (-sizes[q], -kids[q], ids.index(q)))
    hubs = set(big[:keep]) | {ids[0]} if sizes[ids[0]] >= 1.5 else set(big[:keep])
    for q in ids:
        if q in hubs:
            sizes[q] = 2.0
            if shapes[q] not in ("gear", "octagon", "diamond", "pentagon", "heart"):
                shapes[q] = "hexagon"
        elif sizes[q] >= 1.5:
            sizes[q] = 1.0
            if shapes[q] in ("hexagon", "ysora_console", "square", "rsquare"):
                shapes[q] = "octagon"
        else:
            sizes[q] = 1.0
            if shapes[q] not in KEEP_SHAPES or shapes[q] == "ysora_console":
                shapes[q] = "square"
    order = depth_order(ids, deps)
    root = order[0]
    pos = {root: (0.0, 0.0) if sizes[root] == 1.0 else (0.5, 0.5)}
    grow(order, deps, sizes, pos, (0.0, 0.0), centre=pos[root], weights=(1.0, 0.25, 0.30), aspect=aspect)
    return pos


def layout_radial(ids, deps, sizes, shapes, rch: dict, data: dict):
    """Poulets : la quête d'entrée au centre (octogone de 2), l'équipement sur le premier anneau, puis les
    poulets par ère, sur les cases des anneaux de RVII prises du centre vers l'extérieur ; les jalons d'ère en
    hexagones au-dessus, comme les trois hexagones du haut du chapitre RVII."""
    slots = []
    for q in rch.get("quests", []):
        x, y = float(q.get("x", 0)), float(q.get("y", 0))
        if float(q.get("size", 1)) == 1.0 and (x, y) != (0.0, 0.0):
            slots.append((x, y))
    slots.sort(key=lambda p: (round(math.hypot(*p), 2), round(math.atan2(p[0], -p[1]) % (2 * math.pi), 4)))
    by_id = {q["id"]: q for q in data["quests"]}

    def task_item(q):
        for t in q.get("tasks", []):
            it = t.get("item")
            if isinstance(it, str):
                return it
        return ""
    centre = ids[0]
    hubs = [q for q in ids if q != centre and sizes[q] >= 2.0]
    equip = [q for q in ids if q not in hubs and q != centre and task_item(by_id[q]).startswith("chickens:")
             and task_item(by_id[q]) != "chickens:chicken"]
    equip += [q for q in ids if q not in hubs and q != centre and q not in equip and task_item(by_id[q]) == ""
              and not any(t.get("type") == "item" for t in by_id[q].get("tasks", []))
              and not q.startswith(("capture_",)) and by_id[q].get("tasks", [{}])[0].get("type") == "checkmark"]
    birds = [q for q in ids if q not in hubs and q != centre and q not in equip and not q.startswith("capture_")]
    caps = [q for q in ids if q.startswith("capture_")]
    seq = equip + birds + caps
    pos = {centre: (0.0, 0.0)}
    sizes[centre], shapes[centre] = 2.0, "octagon"     # 2 : les diagonales du premier anneau restent jointives
    ring1 = [p for p in slots if math.hypot(*p) < 2.3]
    rest_slots = [p for p in slots if math.hypot(*p) >= 2.3]
    for q, p in zip(seq, ring1 + rest_slots):
        pos[q] = p
        sizes[q] = 1.0
        shapes[q] = "rsquare" if p in ring1 else "square"
    top = min(p[1] for p in pos.values()) - 2.0
    n = len(hubs)
    for i, h in enumerate(hubs):
        pos[h] = ((i - (n - 1) / 2) * 2.0, top)
        sizes[h], shapes[h] = 2.0, "hexagon"
    return pos


# --------------------------------------------------------------------------
# Écriture
# --------------------------------------------------------------------------

PANEL_FIT = re.compile(r"cadres/panneau_(mekanism_mekasuit|draconic_evolution_modules)")
PANEL_TITLE = 0.14      # part de la hauteur occupée par le titre en haut du panneau


def fit_panels(images: list, pos: dict, sizes: dict) -> None:
    """Panneau titré (MekaSuit, modules) recalé sur les quêtes qu'il contient : haut gardé, quêtes sous le titre, côtés rentrés."""
    for im in images:
        if "x" not in im or not PANEL_FIT.search(im["image"]):
            continue
        hw, hh = im["width"] / 2, im["height"] / 2
        inside = [q for q, p in pos.items() if abs(p[0] - im["x"]) <= hw - sizes[q] / 2 + 0.05
                  and abs(p[1] - im["y"]) <= hh - sizes[q] / 2 + 0.05]
        if not inside:
            continue
        x0 = min(pos[q][0] - sizes[q] / 2 for q in inside)
        x1 = max(pos[q][0] + sizes[q] / 2 for q in inside)
        y0 = min(pos[q][1] - sizes[q] / 2 for q in inside)
        y1 = max(pos[q][1] + sizes[q] / 2 for q in inside)
        h = (y1 - y0 + 0.5) / (1 - PANEL_TITLE)
        # le panneau garde son haut ; ses quêtes descendent sous le titre
        top = im["y"] - hh
        dy = math.ceil(max(0.0, top + PANEL_TITLE * h + 0.25 - y0) * 2) / 2
        for q in inside:
            pos[q] = (pos[q][0], pos[q][1] + dy)
        h = y1 + dy + 0.25 - top
        im["y"], im["height"] = round(top + h / 2, 4), round(h, 4)
        # bords gauche et droit rentrés jusqu'à ses quêtes au plus, et devant une quête voisine qu'ils couvriraient
        left, right = max(im["x"] - hw, x0), min(im["x"] + hw, x1)
        cy, hh = im["y"], h / 2
        for q, p in pos.items():
            s = sizes[q] / 2
            if q in inside or abs(p[1] - cy) >= hh + s or not (left - s < p[0] < right + s):
                continue
            if p[0] < (left + right) / 2:
                left = max(left, p[0] + s)
            else:
                right = min(right, p[0] - s)
        im["x"], im["width"] = round((left + right) / 2, 4), round(right - left, 4)


def nudge_banners(images: list, pos: dict, sizes: dict) -> None:
    """Bandeau qui mord d'un quart ou d'un demi sur une quête voisine : il s'écarte, si ses quêtes y tiennent encore."""
    for im in images:
        if "x" not in im:
            continue
        hw, hh = im["width"] / 2, im["height"] / 2
        members = [q for q, p in pos.items() if abs(p[0] - im["x"]) <= hw and abs(p[1] - im["y"]) <= hh - 0.4]
        for q, p in pos.items():
            s = sizes[q] / 2
            if q in members or abs(p[0] - im["x"]) >= hw + s:
                continue
            over = hh + s - abs(p[1] - im["y"])
            if not 0 < over <= 0.5 + 1e-6:
                continue
            ny = im["y"] - over if p[1] > im["y"] else im["y"] + over
            if all(abs(pos[m][1] - ny) <= hh - sizes[m] / 2 + 1e-6 for m in members):
                im["y"] = ny


def shift_value(v: float) -> float:
    return round(v * 4) / 4


def rewrite_header(header: list[str], images: list[dict], drop_shape=True) -> list[str]:
    out, in_images = [], False
    for ln in header:
        if ln.startswith("images:"):
            in_images = True
            continue
        if in_images:
            if ln.startswith("  - ") or ln.startswith("    "):
                continue
            in_images = False
        if re.match(r"^(layout|default_quest_shape):", ln):
            continue
        out.append(ln)
    i = out.index("quests:")
    add = ["default_quest_shape: square"]
    if images:
        add.append("images:")
        for im in images:
            add.append("  - " + qr.y_val(im))
    return out[:i] + add + out[i:]


def process(yc: "qr.YChapter", zpath, report: list) -> bytes:
    data = yc.data
    cid = yc.id
    qs = data["quests"]
    ids = [q["id"] for q in qs]
    deps = {q["id"]: [d for d in yc.local_deps(q) if d in ids] for q in qs}
    sizes = {q["id"]: float(q.get("size") or 1.0) for q in qs}
    shapes = {q["id"]: q.get("shape") or "ysora_console" for q in qs}
    shapes = {k: HUB_SHAPES.get(v, v) for k, v in shapes.items()}
    cur = {q["id"]: (float(q["x"]), float(q["y"])) for q in qs if q.get("x") is not None and q.get("y") is not None}
    icons = {}
    images = [dict(im) for im in data.get("images", []) or []]
    dropped = [im for im in images if IMAGE_DROP.search(im["image"])]
    images = [im for im in images if not IMAGE_DROP.search(im["image"])]
    mode = "auto"
    pos = None
    if cid in GARDE:
        mode = "garde"
        pos = dict(cur)
        for q in ids:
            if sizes[q] < 1.0:
                sizes[q] = 1.0 if q not in IE_MULTIBLOCS else sizes[q]
            if shapes[q] == "ysora_console":
                shapes[q] = "square"
        # quête repère d'un multibloc : posée à la place de l'image retirée, en tuile de 2 au vrai modèle
        for im in dropped:
            if not re.search(r"multibloc_|cadre_", im["image"]):
                continue
            box = (im["x"], im["y"], im["width"], im["height"])
            inside = [q for q in ids if abs(pos[q][0] - box[0]) <= box[2] / 2 + 0.01
                      and abs(pos[q][1] - box[1]) <= box[3] / 2 + 0.01 and sizes[q] <= 1.0]
            if inside:
                q = min(inside, key=lambda q: (q not in IE_MULTIBLOCS, math.dist(pos[q], (box[0], box[1]))))
                others = {k: v for k, v in pos.items() if k != q}
                osz = {k: sizes[k] for k in others}
                for size in (2.0, 1.75, 1.5, 1.0):
                    spots = sorted(((box[0] + i / 4, box[1] + k / 8) for k in range(-6, 7) for i in range(-2, 3)),
                                   key=lambda p: (abs(p[0] - box[0]) * 2 + abs(p[1] - box[1]), p))
                    ok = [p for p in spots if not collide(p, size, others, osz)]
                    if ok:
                        pos[q], sizes[q], shapes[q] = ok[0], size, "square"
                        break
        for q, item in IE_MULTIBLOCS.items():
            if q in pos and cid == "industrie":
                icons[q] = f"immersiveengineering:{item}"
                shapes[q] = "square"
    elif cid in RADIAL:
        mode = "radial"
        rch = load_rvii_chapter(RADIAL[cid], zpath)
        pos = layout_radial(ids, deps, sizes, shapes, rch, data)
    elif cid in CALQUE:
        rch = load_rvii_chapter(CALQUE[cid], zpath)
        if rch:
            pos = layout_calque(ids, deps, sizes, shapes, cur, rvii_slots(rch))
            mode = "calque" if pos else "auto"
    if pos is None:
        pos = layout_auto(ids, deps, sizes, shapes)
    for q in ids:
        if shapes[q] == "ysora_console":
            shapes[q] = "square"
    fit_panels(images, pos, sizes)
    nudge_banners(images, pos, sizes)
    # chevauchements restants (tailles changées en mode garde) : la quête la plus tardive cherche une case libre ;
    # une quête à cheval sur le bord d'une image gardée (bandeau) en sort aussi
    boxes = [(im["x"], im["y"], im["width"] / 2, im["height"] / 2) for im in images
             if "x" in im and mode != "auto"]

    def on_image(c, s, _q=None, edge_only=False):
        for x, y, hw, hh in boxes:
            if abs(c[0] - x) < hw + s / 2 - 1e-6 and abs(c[1] - y) < hh + s / 2 - 1e-6:
                inside = abs(c[0] - x) <= hw and abs(c[1] - y) <= hh - 0.4      # centre bien dedans : quête du panneau
                if not (edge_only and inside):
                    return True
        return False
    stable = {q: p for q, p in pos.items()
              if not collide(p, sizes[q], pos, sizes, skip=q) and not on_image(p, sizes[q], edge_only=True)}
    fixed = {}
    for q in ids:
        p = pos[q]
        if collide(p, sizes[q], fixed, {k: sizes[k] for k in fixed}) or on_image(p, sizes[q], edge_only=True):
            tmp = {k: v for k, v in stable.items() if k != q}   # une case libre, sans prendre celle d'une autre
            tmp.update(fixed)
            grow([q], {q: deps[q]}, sizes, tmp, (p[0] % 1.0, p[1] % 1.0), centre=p, forbid=on_image)
            if os.environ.get("RM7_DEBUG"):
                print(f"  {yc.id}: {q} {p} -> {tmp[q]}", file=sys.stderr)
            p = tmp[q]
        fixed[q] = p
    pos = fixed
    # lignes : tracées si elles ne croisent ni ne traversent rien, les plus courtes d'abord
    visible, hidden = qr.choose_hidden(pos, sizes, deps, {}, {})
    if mode == "garde":
        for d, q in list(visible):
            if math.dist(pos[d], pos[q]) > 6.0:
                visible.remove((d, q))
                hidden.add((d, q))
    if mode == "radial":
        for d, q in list(visible):
            if math.dist(pos[d], pos[q]) > 2.3:
                visible.remove((d, q))
                hidden.add((d, q))
    if mode == "auto" and images:
        # décor (logo) posé juste au-dessus de la grappe, centré sur elle
        top = min(p[1] - sizes[q] / 2 for q, p in pos.items())
        cx = (min(p[0] - sizes[q] / 2 for q, p in pos.items()) + max(p[0] + sizes[q] / 2 for q, p in pos.items())) / 2
        y = top - 0.5
        for im in images:
            if "x" in im:
                im["x"], im["y"] = cx, y - im["height"] / 2
                y -= im["height"]
    # centrage : milieu de la boîte englobante (images comprises) sur l'origine
    xs = [p[0] - sizes[q] / 2 for q, p in pos.items()] + [p[0] + sizes[q] / 2 for q, p in pos.items()]
    ys = [p[1] - sizes[q] / 2 for q, p in pos.items()] + [p[1] + sizes[q] / 2 for q, p in pos.items()]
    for im in images:
        if "x" in im:
            xs += [im["x"] - im["width"] / 2, im["x"] + im["width"] / 2]
            ys += [im["y"] - im["height"] / 2, im["y"] + im["height"] / 2]
    dx = -shift_value((min(xs) + max(xs)) / 2)
    dy = -shift_value((min(ys) + max(ys)) / 2)
    pos = {q: (p[0] + dx, p[1] + dy) for q, p in pos.items()}
    for im in images:
        if "x" in im:
            im["x"] = round(im["x"] + dx, 4)
            im["y"] = round(im["y"] + dy, 4)
    hid_of = defaultdict(list)
    for d, q in hidden:
        hid_of[q].append(d)
    blocks = []
    for b in yc.blocks:
        q = b.id
        lines = qr.edit_block(b.lines, x=pos[q][0], y=pos[q][1], shape=("" if shapes[q] == "square" else shapes[q]),
                              size=sizes[q], hidden=sorted(hid_of.get(q, []), key=lambda d: deps[q].index(d)))
        if q in icons:
            lines = [ln for ln in lines if not ln.startswith("    icon:")]
            lines.insert(1, f"    icon: {icons[q]}")
        blocks.append(lines)
    header = rewrite_header(yc.header, images)
    rep = ql.analyse(pos, sizes, visible)
    seen = {q for _, q in visible} | {d for d, _ in visible}
    lone = [q for q in ids if q not in seen]
    report.append((cid, mode, len(ids), len(visible), len(hidden), len(rep["crossings"]), len(rep["through"]),
                   len(rep["overlaps"]), len(dropped), len(lone)))
    return qr.join_blocks(header, blocks, yc.crlf)


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--src", type=Path, default=ROOT / "quests-src")
    ap.add_argument("--out", type=Path, default=None)
    ap.add_argument("--only", default="")
    ap.add_argument("--rvii-zip", type=Path, default=None)
    a = ap.parse_args(argv)
    out = a.out or a.src
    zpath = a.rvii_zip or find_zip()
    only = {s for s in a.only.split(",") if s}
    report = []
    for f in sorted((a.src / "chapters").glob("*.yaml")):
        yc = qr.YChapter(f)
        if only and yc.id not in only:
            continue
        data = process(yc, zpath, report)
        dst = out / "chapters" / f.name
        dst.parent.mkdir(parents=True, exist_ok=True)
        dst.write_bytes(data)
    print(f"{'chapitre':22s} {'mode':7s} quêtes visibles masquées croisements traversées chevauchements images_retirées")
    for r in report:
        print(f"{r[0]:22s} {r[1]:7s} {r[2]:6d} {r[3]:8d} {r[4]:8d} {r[5]:11d} {r[6]:11d} {r[7]:15d} {r[8]:6d} isolées={r[9]}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
