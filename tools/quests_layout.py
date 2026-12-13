#!/usr/bin/env python3
"""Disposition des chapitres de quetes : placement automatique sans croisement et controle des lignes.

Utilise par tools/quests.py. Aucune dependance externe.

Modele : FTB Quests trace une ligne droite de chaque dependance vers la quete qui en depend, centre a
centre. Une ligne est inutile (toile d'araignee) quand elle en coupe une autre ou qu'elle traverse une
autre quete. Ce module :

- place les quetes d'un chapitre en arbre planaire (colonne = profondeur, une ligne par sous-branche) ;
- choisit les dependances secondaires dont la ligne n'est pas tracee (`dep_line_visibility` de FTB) ;
- propose un placement dense (`dense_layout`, grille de 0,5, quetes a une case, style Ragnamod VII) ;
- compte les croisements, les traversees de quete et les chevauchements d'un chapitre, mesure sa densite.
"""
from __future__ import annotations

import math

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


# ---------------------------------------------------------------------------
# Dense layout (style Ragnamod VII)
# ---------------------------------------------------------------------------

# Rows searched above and below a parent for a clean spot (then a wider window for a hidden line).
DENSE_WINDOW = 4.0
DENSE_WINDOW_HIDDEN = 10.0


def _half_up(v: float) -> float:
    """Round up to the 0.5 grid."""
    return math.ceil(v * 2 - 1e-9) / 2


def step_between(sa: float, sb: float) -> float:
    """Smallest centre distance on the 0.5 grid that keeps two quests apart (never below one cell)."""
    return max(1.0, _half_up((sa + sb) / 2 * 0.9))


def _bbox(pos: dict) -> tuple:
    xs = [p[0] for p in pos.values()]
    ys = [p[1] for p in pos.values()]
    return min(xs), max(xs), min(ys), max(ys)


def _hits(pa, pb, pn, sn) -> bool:
    return dist_point_segment(pn, pa, pb) < sn / 2 + THROUGH_MARGIN


def _fits(sizes: dict, old_pos: dict, old_edges: list, blk_pos: dict, blk_edges: list, conn) -> bool:
    """Can a block (nodes, drawn edges, and the drawn edge `conn` joining it to old_pos) join the old drawing?

    Same three rules as analyse(): no overlap, no line through a quest, no crossing. The inside of the
    old drawing and of the block is already clean, only the pairs that mix both are checked.
    """
    for n, p in blk_pos.items():
        sn = sizes[n]
        for m, r in old_pos.items():
            lim = (sn + sizes[m]) / 2 * 0.9
            if abs(p[0] - r[0]) < lim and abs(p[1] - r[1]) < lim:
                return False
    new_edges = list(blk_edges)
    if conn is not None:
        new_edges.append(conn)
    for a, b in new_edges:
        pa = blk_pos[a] if a in blk_pos else old_pos[a]
        pb = blk_pos[b] if b in blk_pos else old_pos[b]
        for src in (old_pos, blk_pos):
            for n, p in src.items():
                if n != a and n != b and _hits(pa, pb, p, sizes[n]):
                    return False
        for c, d in old_edges:
            if segments_cross(pa, pb, old_pos[c], old_pos[d]) or _collinear_overlap(pa, pb, old_pos[c], old_pos[d]):
                return False
    for c, d in old_edges:
        pc, pd = old_pos[c], old_pos[d]
        for n, p in blk_pos.items():
            if _hits(pc, pd, p, sizes[n]):
                return False
    if conn is not None:
        pa, pb = old_pos[conn[0]], blk_pos[conn[1]]
        for c, d in blk_edges:
            if segments_cross(pa, pb, blk_pos[c], blk_pos[d]) or _collinear_overlap(pa, pb, blk_pos[c], blk_pos[d]):
                return False
    return True


def _offsets(gx: float, window: float, wide: float) -> list:
    """Candidate offsets of a child block from its parent: columns 0 to gx + wide, rows within +-window."""
    xs = [i * 0.5 for i in range(0, int((gx + wide) * 2) + 1)]
    n = int(window * 2)
    return [(x, i * 0.5) for x in xs for i in range(-n, n + 1)]


def dense_layout(order: list, deps: dict, sizes: dict) -> tuple[dict, set]:
    """Dense tree layout of one chapter (grid of 0.5, quests one cell apart, style Ragnamod VII).

    Same contract as planar_layout: returns (positions, hidden edges). Every quest keeps its deepest
    dependency as primary parent. The forest of primary lines is built bottom-up: the subtree of a quest is a rigid
    block, and the blocks of its children are packed around it, the biggest one straight to the right, the others
    below or above (vertical lines allowed), at the spot that adds the least surface to the drawing among the spots
    where the line from the parent crosses nothing and traverses nothing. A quest with many children therefore
    fans them out around it. When no clean spot exists (a parent with too many children) the child is packed
    as close as possible and its line is hidden. The other dependencies are drawn only if clean, as in planar_layout.
    Deterministic; positions are multiples of 0.5.
    """
    layer: dict[str, int] = {}

    def depth(q: str) -> int:
        if q not in layer:
            layer[q] = 0  # cycles are rejected before
            layer[q] = 1 + max((depth(d) for d in deps[q]), default=-1)
        return layer[q]

    for q in order:
        depth(q)
    idx = {q: i for i, q in enumerate(order)}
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
    sub: dict[str, int] = {}

    def subtree(q: str) -> int:
        if q not in sub:
            sub[q] = 1 + sum(subtree(k) for k in children[q])
        return sub[q]

    for q in order:
        subtree(q)
    far = step_between(max(sizes.values(), default=1.0), max(sizes.values(), default=1.0))

    def attach(pos: dict, edges: list, hidden: set, parent_id, k, blk, gx: float) -> None:
        """Pack block blk (rooted at k, coordinates relative to k) into the drawing; parent_id is None for a root."""
        bpos, bedges, bhidden = blk
        bx0, bx1, by0, by1 = _bbox(bpos)
        px, py = pos[parent_id] if parent_id is not None else (0.0, 0.0)

        def put(ox: float, oy: float, visible: bool) -> None:
            x, y = px + ox, py + oy
            pos.update({n: (p[0] + x, p[1] + y) for n, p in bpos.items()})
            edges.extend(bedges)
            hidden.update(bhidden)
            if parent_id is not None:
                if visible:
                    edges.append((parent_id, k))
                else:
                    hidden.add((parent_id, k))

        if not pos:
            put(0.0, 0.0, True)
            return
        ux0, ux1, uy0, uy1 = _bbox(pos)

        def ranked(window: float, wide: float) -> list:
            """Offsets sorted by the surface of the drawing they give, then by length of the line."""
            cands = []
            for ox, oy in _offsets(gx, window, wide):
                if parent_id is None and ox != 0.0:
                    continue
                if parent_id is not None:
                    lim = (sizes[parent_id] + sizes[k]) / 2 * 0.9
                    if abs(ox) < lim and abs(oy) < lim:
                        continue
                x, y = px + ox, py + oy
                area = (max(ux1, bx1 + x) - min(ux0, bx0 + x) + 1) * (max(uy1, by1 + y) - min(uy0, by0 + y) + 1)
                cands.append((area, math.hypot(ox, oy), abs(ox - gx) + abs(oy), oy < 0, ox, oy))
            cands.sort()
            return [(c[4], c[5]) for c in cands]

        def fits(ox: float, oy: float, drawn: bool) -> bool:
            x, y = px + ox, py + oy
            npos = {n: (p[0] + x, p[1] + y) for n, p in bpos.items()}
            return _fits(sizes, pos, edges, npos, bedges, (parent_id, k) if drawn and parent_id is not None else None)

        if parent_id is None:
            window = (uy1 - uy0) + 2 * far
            for ox, oy in ranked(window, 0.0):
                if fits(ox, oy, True):
                    put(ox, oy, True)
                    return
        else:
            # the first child of a quest goes straight to the right when that spot is clean
            tried = [(gx, 0.0)] + ranked(DENSE_WINDOW, 1.5)
            for ox, oy in tried:
                if fits(ox, oy, True):
                    put(ox, oy, True)
                    return
            for ox, oy in ranked(DENSE_WINDOW_HIDDEN, 3.0):
                if fits(ox, oy, False):
                    put(ox, oy, False)
                    return
        # nothing fits nearby: pack the block below the drawing (hidden line if it has a parent)
        put(ux0 - bx0 - px, uy1 - by0 + far - py, parent_id is None)

    def build(q: str):
        pos = {q: (0.0, 0.0)}
        edges: list = []
        hidden: set = set()
        for k in sorted(children[q], key=lambda k: (-sub[k], idx[k])):
            attach(pos, edges, hidden, q, k, build(k), step_between(sizes[q], sizes[k]))
        return pos, edges, hidden

    pos: dict = {}
    edges: list = []
    hidden: set = set()
    for r in sorted(roots, key=lambda r: (-sub[r], idx[r])):
        attach(pos, edges, hidden, None, r, build(r), 0.0)
    tree = [(parent[q], q) for q in order if parent[q]]
    extra = [(d, q) for q in order for d in deps[q] if d != parent[q]]
    extra.sort(key=lambda e: (layer[e[1]] - layer[e[0]], idx[e[1]], idx[e[0]]))
    visible = [e for e in tree if e not in hidden]
    for e in extra:
        if _edge_ok(e, pos, sizes, visible):
            visible.append(e)
        else:
            hidden.add(e)
    ys = [p[1] for p in pos.values()]
    mid = _half_up((min(ys) + max(ys)) / 2) if ys else 0.0
    return {q: (p[0], p[1] - mid) for q, p in pos.items()}, hidden


def measures(pos: dict) -> dict:
    """Density and nearest-neighbour distance of a drawing (same definitions as the RVII analysis).

    density = quests / ((width + 1) x (height + 1)) where width and height are the extents of the quest
    centres in cells; nn = median distance from a quest to its nearest neighbour (None for a single quest).
    """
    if not pos:
        return {"density": 0.0, "nn": None}
    x0, x1, y0, y1 = _bbox(pos)
    density = len(pos) / ((x1 - x0 + 1) * (y1 - y0 + 1))
    pts = list(pos.values())
    nn = None
    if len(pts) > 1:
        ds = sorted(min(math.hypot(p[0] - r[0], p[1] - r[1]) for j, r in enumerate(pts) if j != i)
                    for i, p in enumerate(pts))
        nn = ds[len(ds) // 2] if len(ds) % 2 else (ds[len(ds) // 2 - 1] + ds[len(ds) // 2]) / 2
    return {"density": density, "nn": nn}
