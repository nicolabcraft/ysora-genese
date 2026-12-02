#!/usr/bin/env python3
"""Disposition des chapitres de quetes : placement automatique sans croisement et controle des lignes.

Utilise par tools/quests.py. Aucune dependance externe.

Modele : FTB Quests trace une ligne droite de chaque dependance vers la quete qui en depend, centre a
centre. Une ligne est inutile (toile d'araignee) quand elle en coupe une autre ou qu'elle traverse une
autre quete. Ce module :

- place les quetes d'un chapitre en arbre planaire (colonne = profondeur, une ligne par sous-branche) ;
- choisit les dependances secondaires dont la ligne n'est pas tracee (`dep_line_visibility` de FTB) ;
- compte les croisements, les traversees de quete et les chevauchements d'un chapitre.
"""
from __future__ import annotations

EPS = 1e-9
# Une ligne qui passe a moins de (taille/2 + marge) du centre d'une quete la traverse.
THROUGH_MARGIN = 0.12


def _orient(p, q, r) -> float:
    return (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0])


def segments_cross(a, b, c, d) -> bool:
    """True when segments ab and cd properly cross (shared endpoints and touching do not count)."""
    d1, d2 = _orient(a, b, c), _orient(a, b, d)
    d3, d4 = _orient(c, d, a), _orient(c, d, b)
    return d1 * d2 < -EPS and d3 * d4 < -EPS


def dist_point_segment(p, a, b) -> float:
    dx, dy = b[0] - a[0], b[1] - a[1]
    n = dx * dx + dy * dy
    if n < EPS:
        return ((p[0] - a[0]) ** 2 + (p[1] - a[1]) ** 2) ** 0.5
    t = max(0.0, min(1.0, ((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / n))
    cx, cy = a[0] + t * dx, a[1] + t * dy
    return ((p[0] - cx) ** 2 + (p[1] - cy) ** 2) ** 0.5


def _collinear_overlap(a, b, c, d) -> bool:
    """Segments on one line that share more than a point."""
    if abs(_orient(a, b, c)) > EPS or abs(_orient(a, b, d)) > EPS:
        return False
    use_x = abs(b[0] - a[0]) >= abs(b[1] - a[1])
    i = 0 if use_x else 1
    lo1, hi1 = sorted((a[i], b[i]))
    lo2, hi2 = sorted((c[i], d[i]))
    return min(hi1, hi2) - max(lo1, lo2) > EPS


def analyse(pos: dict, sizes: dict, edges: list) -> dict:
    """Measure a drawing.

    pos: {node: (x, y)}, sizes: {node: size}, edges: [(dependency, quest)] drawn lines only.
    Returns {"crossings": [...], "through": [...], "overlaps": [...]} (lists of readable tuples).
    """
    crossings, through, overlaps = [], [], []
    for i in range(len(edges)):
        a, b = edges[i]
        for j in range(i + 1, len(edges)):
            c, d = edges[j]
            if segments_cross(pos[a], pos[b], pos[c], pos[d]) or _collinear_overlap(pos[a], pos[b], pos[c], pos[d]):
                crossings.append(((a, b), (c, d)))
    for a, b in edges:
        for n, p in pos.items():
            if n in (a, b):
                continue
            if dist_point_segment(p, pos[a], pos[b]) < sizes[n] / 2 + THROUGH_MARGIN:
                through.append(((a, b), n))
    nodes = list(pos)
    for i in range(len(nodes)):
        for j in range(i + 1, len(nodes)):
            p, q = pos[nodes[i]], pos[nodes[j]]
            lim = (sizes[nodes[i]] + sizes[nodes[j]]) / 2 * 0.9
            if abs(p[0] - q[0]) < lim and abs(p[1] - q[1]) < lim:
                overlaps.append((nodes[i], nodes[j]))
    return {"crossings": crossings, "through": through, "overlaps": overlaps}


def _edge_ok(e, pos, sizes, visible) -> bool:
    """Can edge e be drawn on top of the already visible edges without a crossing or a traversal?"""
    a, b = e
    for c, d in visible:
        if segments_cross(pos[a], pos[b], pos[c], pos[d]):
            return False
        if _collinear_overlap(pos[a], pos[b], pos[c], pos[d]):
            return False
    for n, p in pos.items():
        if n not in (a, b) and dist_point_segment(p, pos[a], pos[b]) < sizes[n] / 2 + THROUGH_MARGIN:
            return False
    # the new line must not run through a node it does not touch, and visible lines must not run through
    # nothing new: nodes are fixed, so only e needs checking
    return True


def planar_layout(order: list, deps: dict, sizes: dict) -> tuple[dict, set]:
    """Planar tree layout of one chapter.

    order: quest ids in file order. deps: {quest: [local dependencies]} (same chapter only).
    sizes: {quest: size}. Returns (positions, hidden edges as {(dependency, quest)}).

    Column = depth (longest path from a root). Every quest keeps its deepest dependency as the primary
    parent: those lines form a forest, laid out with one row per leaf, so they never cross. The other
    dependencies are drawn only if they cross nothing and traverse no quest; otherwise their line is hidden.
    """
    layer: dict[str, int] = {}

    def depth(q: str) -> int:
        if q not in layer:
            layer[q] = 0  # cycles are rejected before
            layer[q] = 1 + max((depth(d) for d in deps[q]), default=-1)
        return layer[q]

    for q in order:
        depth(q)
    parent: dict[str, str | None] = {}
    for q in order:
        best = None
        for d in deps[q]:
            if best is None or layer[d] > layer[best]:
                best = d
        parent[q] = best
    children: dict[str, list] = {q: [] for q in order}
    roots = []
    for q in order:
        (children[parent[q]] if parent[q] else roots).append(q)

    big = max(sizes.values(), default=1.0)
    dx = max(2.0, big + 1.0)
    dy = max(1.5, big + 0.5)
    ypos: dict[str, float] = {}
    slot = [0.0]

    def place(q: str) -> None:
        ks = children[q]
        if not ks:
            ypos[q] = slot[0] * dy
            slot[0] += 1
            return
        for k in ks:
            place(k)
        ypos[q] = (ypos[ks[0]] + ypos[ks[-1]]) / 2

    for r in roots:
        place(r)
    tree = [(parent[q], q) for q in order if parent[q]]

    def tree_ok(width: float) -> bool:
        pos_try = {q: (layer[q] * width, ypos[q]) for q in order}
        return all(_edge_ok(e, pos_try, sizes, []) for e in tree)

    # steep lines (a parent with many children) pass close to the neighbours of their column: widen the columns
    while dx < 12.0 and not tree_ok(dx):
        dx += 0.5
    pos = {q: (layer[q] * dx, ypos[q]) for q in order}
    visible = []
    for e in tree:
        if _edge_ok(e, pos, sizes, []):
            visible.append(e)
    tree_hidden = {e for e in tree if e not in visible}
    extra = [(d, q) for q in order for d in deps[q] if d != parent[q]]
    extra.sort(key=lambda e: (layer[e[1]] - layer[e[0]], order.index(e[1]), order.index(e[0])))
    hidden = set(tree_hidden)
    for e in extra:
        if _edge_ok(e, pos, sizes, visible):
            visible.append(e)
        else:
            hidden.add(e)
    # centre the drawing around y = 0 (cosmetic, ids and links do not depend on it)
    ys = [p[1] for p in pos.values()]
    mid = (min(ys) + max(ys)) / 2 if ys else 0.0
    pos = {q: (round(x, 2), round(y - mid, 2)) for q, (x, y) in pos.items()}
    return pos, hidden
