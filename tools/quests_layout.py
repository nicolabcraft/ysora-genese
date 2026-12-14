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


# ---------------------------------------------------------------------------
# Rows layout (lignes de Ragnamod VII : rangée principale, colonnes de paliers, familles en grille)
# ---------------------------------------------------------------------------

ROWS_GAP = 1.0          # cases vides minimales entre deux rangées empilées
ROWS_FAMILY_MAX_W = 4   # largeur maximale d'une famille posée en grille
ROWS_WINDOW = 10        # cases explorées autour du parent pour poser une rangée


def rows_layout(order: list, deps: dict, sizes: dict) -> tuple[dict, set]:
    """Layout in rows, after the Ragnamod VII chapters (same contract as dense_layout).

    Every quest keeps its deepest dependency as primary parent. For each quest:
    - its main line (the child with the longest chain) continues on the same row, to the right;
    - a child whose own subtree is a single chain (tiers: advanced, elite, ultimate) hangs as a vertical column
      under or above the quest, two columns at most (the quest and its diagonal), the row moving right to make room;
    - five or more such children that are single quests form a family grid under the quest (the lines after the
      first ones are hidden, as Ragnamod VII does for its module and upgrade grids);
    - a child with a branching subtree starts a new row, stacked under or above the band already drawn, as close
      as possible to its parent, its line drawn when clean.
    Roots are stacked in rows. No crossing, no line through a quest, no overlap; positions on the 0.5 grid.
    """
    layer: dict[str, int] = {}

    def depth(q: str) -> int:
        if q not in layer:
            layer[q] = 0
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
    height: dict[str, int] = {}

    def measure(q: str) -> None:
        for k in children[q]:
            measure(k)
        sub[q] = 1 + sum(sub[k] for k in children[q])
        height[q] = 1 + max((height[k] for k in children[q]), default=0)

    for r in roots:
        measure(r)

    def is_chain(q: str) -> bool:
        while True:
            if len(children[q]) > 1:
                return False
            if not children[q]:
                return True
            q = children[q][0]

    def chain(q: str) -> list:
        out = [q]
        while children[q]:
            q = children[q][0]
            out.append(q)
        return out

    def free(pos: dict, edges: list, npos: dict, nedges: list, conn) -> bool:
        return _fits(sizes, pos, edges, npos, nedges, conn)

    def build(q: str):
        pos = {q: (0.0, 0.0)}
        edges: list = []
        hidden: set = set()
        kids = sorted(children[q], key=lambda k: idx[k])
        if not kids:
            return pos, edges, hidden
        spine = max(kids, key=lambda k: (height[k], sub[k], -idx[k]))
        teeth = [k for k in kids if k != spine and is_chain(k)]
        branches = [k for k in kids if k != spine and not is_chain(k)]
        if spine is not None and not children[spine] and len(teeth) >= 4:
            # a quest whose children are all single quests: every one of them belongs to the family
            teeth.append(spine)
            teeth.sort(key=lambda k: idx[k])
            spine = None
        singles = [k for k in teeth if not children[k]]
        family = singles if len(singles) >= 5 else []
        columns = [k for k in teeth if k not in family]
        cell = max(1.0, step_between(sizes[q], 1.0))
        below_first = not branches
        # columns of chains: under / above the quest, then under / above its diagonal
        slots = [(0.0, 1), (0.0, -1), (1.0, 1), (1.0, -1)] if below_first else \
            [(0.0, -1), (1.0, -1), (1.0, 1), (0.0, 1)]
        used_cols = 0
        for k in columns:
            placed = False
            for cx, sgn in slots:
                ch = chain(k)
                x = cx * cell
                y0 = sgn * step_between(sizes[q], sizes[ch[0]])
                npos, nedges, y = {}, [], y0
                for i, n in enumerate(ch):
                    if i:
                        y += sgn * step_between(sizes[ch[i - 1]], sizes[n])
                        nedges.append((ch[i - 1], n))
                    npos[n] = (x, y)
                if free(pos, edges, npos, nedges, (q, k)):
                    pos.update(npos)
                    edges.extend(nedges)
                    edges.append((q, k))
                    used_cols = max(used_cols, int(cx) + 1)
                    placed = True
                    break
            if not placed:
                branches.append(k)
        if family:
            w = min(ROWS_FAMILY_MAX_W, max(2, math.ceil(math.sqrt(len(family)))))
            x0b, x1b, y0b, y1b = _bbox(pos)
            npos, found = {}, False
            for extra in range(0, 12):
                for sgn in ((1, -1) if below_first else (-1, 1)):
                    base = (y1b if sgn == 1 else -y0b) + step_between(sizes[q], 1.0) + extra * 0.5
                    npos = {}
                    for i, k in enumerate(family):
                        r, c = divmod(i, w)
                        npos[k] = (float(c), sgn * (base + r))
                    if _fits(sizes, pos, edges, npos, [], None):
                        found = True
                        break
                if found:
                    break
            pos.update(npos)
            for k in family:
                conn = (q, k)
                if _edge_ok_partial(conn, pos, sizes, edges):
                    edges.append(conn)
                else:
                    hidden.add(conn)
            used_cols = max(used_cols, w)
        if spine is not None:
            sb = build(spine)
            gx = step_between(sizes[q], sizes[spine])
            x = max(gx, used_cols * cell)
            done = False
            for _ in range(60):
                npos = {n: (p[0] + x, p[1]) for n, p in sb[0].items()}
                if free(pos, edges, npos, sb[1], (q, spine)):
                    pos.update(npos)
                    edges.extend(sb[1])
                    hidden.update(sb[2])
                    edges.append((q, spine))
                    done = True
                    break
                x += 0.5
            if not done:
                branches.insert(0, spine)
        for k in sorted(branches, key=lambda k: idx[k]):
            _stack(pos, edges, hidden, q, k, build(k), sizes)
        return pos, edges, hidden

    pos: dict = {}
    edges: list = []
    hidden: set = set()
    # several roots: blocks packed on shelves (left to right, then a new shelf), for a chapter about twice as wide as high
    blocks = [(r, build(r)) for r in sorted(roots, key=lambda r: idx[r])]
    area = sum((_bbox(b[0])[1] - _bbox(b[0])[0] + 2) * (_bbox(b[0])[3] - _bbox(b[0])[2] + 2) for _, b in blocks)
    widest = max((_bbox(b[0])[1] - _bbox(b[0])[0] + 1 for _, b in blocks), default=1.0)
    target = max(widest, math.sqrt(area * 2.2))
    shelf_x, shelf_y, shelf_h = 0.0, 0.0, 0.0
    for r, (bpos, bedges, bhidden) in blocks:
        bx0, bx1, by0, by1 = _bbox(bpos)
        bw, bh = bx1 - bx0, by1 - by0
        if shelf_x > 0 and shelf_x + bw > target:
            shelf_x, shelf_y, shelf_h = 0.0, shelf_y + shelf_h + ROWS_GAP + 1.0, 0.0
        ox, oy = shelf_x - bx0, shelf_y - by0
        while True:
            npos = {n: (p[0] + ox, p[1] + oy) for n, p in bpos.items()}
            if not pos or _fits(sizes, pos, edges, npos, bedges, None):
                break
            oy += 0.5
        pos.update(npos)
        edges.extend(bedges)
        hidden.update(bhidden)
        shelf_x += bw + ROWS_GAP + 1.0
        shelf_h = max(shelf_h, oy + by1 - shelf_y)
    tree = [(parent[q], q) for q in order if parent[q]]
    visible = [e for e in tree if e not in hidden and e in set(edges)]
    for e in tree:
        if e not in hidden and e not in set(edges):
            hidden.add(e)
    extra = [(d, q) for q in order for d in deps[q] if d != parent[q]]
    extra.sort(key=lambda e: (layer[e[1]] - layer[e[0]], idx[e[1]], idx[e[0]]))
    for e in extra:
        if _edge_ok(e, pos, sizes, visible):
            visible.append(e)
        else:
            hidden.add(e)
    xs = [p[0] for p in pos.values()]
    ys = [p[1] for p in pos.values()]
    mx = _half_up((min(xs) + max(xs)) / 2) if xs else 0.0
    my = _half_up((min(ys) + max(ys)) / 2) if ys else 0.0
    return {q: (p[0] - mx, p[1] - my) for q, p in pos.items()}, hidden


def _edge_ok_partial(e, pos, sizes, visible) -> bool:
    a, b = e
    if a not in pos or b not in pos:
        return False
    return _edge_ok(e, pos, sizes, visible)


def _stack(pos: dict, edges: list, hidden: set, parent_id, k, blk, sizes: dict) -> None:
    """Place block blk (rooted at k) as a new row next to its parent: the nearest clean spot, the drawing kept wide."""
    bpos, bedges, bhidden = blk
    bx0, bx1, by0, by1 = _bbox(bpos)
    ux0, ux1, uy0, uy1 = _bbox(pos)
    px, py = pos[parent_id] if parent_id is not None else (ux0, 0.0)
    area0 = (ux1 - ux0 + 1) * (uy1 - uy0 + 1)
    best = None
    for drawn in (True, False):
        cands = []
        for dy in range(-ROWS_WINDOW * 2, ROWS_WINDOW * 2 + 1):
            for dx in range(-4, ROWS_WINDOW * 2 + 1):
                ox, oy = px + dx * 0.5, py + dy * 0.5
                if parent_id is not None and abs(ox - px) < 1.0 and abs(oy - py) < 1.0:
                    continue
                x0, x1 = min(ux0, ox + bx0), max(ux1, ox + bx1)
                y0, y1 = min(uy0, oy + by0), max(uy1, oy + by1)
                grow = (x1 - x0 + 1) * (y1 - y0 + 1) - area0
                taller = max(0.0, (y1 - y0) - (uy1 - uy0))
                cands.append((abs(dx) * 0.5 + abs(dy) * 0.5 + taller * 1.5 + grow * 0.02, abs(dy), dy < 0, ox, oy))
        cands.sort()
        for c in cands:
            ox, oy = c[3], c[4]
            npos = {n: (p[0] + ox, p[1] + oy) for n, p in bpos.items()}
            conn = (parent_id, k) if (drawn and parent_id is not None) else None
            if _fits(sizes, pos, edges, npos, bedges, conn):
                best = (ox, oy, drawn)
                break
        if best:
            break
    if best is None:
        best = (ux0 - bx0, uy1 + ROWS_GAP + 1.0 - by0, False)
    ox, oy, drawn = best
    pos.update({n: (p[0] + ox, p[1] + oy) for n, p in bpos.items()})
    edges.extend(bedges)
    hidden.update(bhidden)
    if parent_id is not None:
        if drawn:
            edges.append((parent_id, k))
        else:
            hidden.add((parent_id, k))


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


def ligne_layout(order: list, deps: dict, sizes: dict) -> tuple[dict, set]:
    """Layout « Destination Moon » (Ragnamod VII) : une épine horizontale, les branches au-dessus et en dessous.

    L'épine est la plus longue chaîne de dépendances (de l'entrée à la quête la plus profonde), posée sur y = 0.
    Toute autre quête rejoint, par sa dépendance la plus profonde, un nœud de l'épine : chaque sous-arbre qui en part
    est placé en lignes (rows_layout) puis posé au plus près de son nœud, alternativement au-dessus et en dessous.
    Les autres dépendances sont tracées si elles restent propres. Même contrat que rows_layout.
    """
    layer: dict[str, int] = {}

    def depth(q: str) -> int:
        if q not in layer:
            layer[q] = 0
            layer[q] = 1 + max((depth(d) for d in deps[q]), default=-1)
        return layer[q]
    for q in order:
        depth(q)
    idx = {q: i for i, q in enumerate(order)}
    parent = {q: max(deps[q], key=lambda d: (layer[d], -idx[d])) if deps[q] else None for q in order}
    end = max(order, key=lambda q: (layer[q], -idx[q]))
    has_child = {d for q in order for d in deps[q]}
    jalons = [q for q in order if q not in has_child and sizes[q] >= 1.5 and layer[q] * 2 >= layer[end]]
    if jalons:                            # l'épine finit sur le grand jalon de fin (fin d'ère), comme Destination Moon
        end = max(jalons, key=lambda q: (sizes[q], layer[q], -idx[q]))
    spine = [end]
    while parent[spine[-1]] is not None:
        spine.append(parent[spine[-1]])
    spine.reverse()
    on_spine = set(spine)
    children: dict[str, list] = {q: [] for q in order}
    for q in order:
        if parent[q] is not None:
            children[parent[q]].append(q)
    # branches : sous-arbres hors épine, rattachés à leur nœud d'épine (racines sans parent : au premier nœud)
    branches: dict[str, list] = {s: [] for s in spine}
    for q in order:
        if q in on_spine:
            continue
        p = parent[q]
        if p is None:
            branches[spine[0]].append(q)
        elif p in on_spine:
            branches[p].append(q)

    def subtree(r: str) -> list:
        out, st = [], [r]
        while st:
            n = st.pop()
            out.append(n)
            st.extend(c for c in children[n] if c not in on_spine)
        return out
    big = max(sizes[s] for s in spine)
    clear = big / 2 + 1.25
    pos: dict[str, tuple] = {}
    edges: list = []
    x = 0.0
    prev = None
    extent = {-1: -math.inf, 1: -math.inf}
    side = -1
    for s in spine:
        if prev is not None:
            step = max(1.5, (sizes[s] + sizes[prev]) / 2 + 0.5)
            x = max(x + step, min(extent.values()) - 1.0)
            x = math.ceil(x * 2) / 2
        pos[s] = (x, 0.0)
        if prev is not None:
            edges.append((prev, s))
        prev = s
        for r in sorted(branches[s], key=lambda r: -len(subtree(r))):
            mem = subtree(r)
            local = {q: [d for d in deps[q] if d in mem] for q in mem}
            bpos, bhid = rows_layout([q for q in order if q in mem], local, {q: sizes[q] for q in mem})
            rx, ry = bpos[r]
            bpos = {q: (p[0] - rx, p[1] - ry) for q, p in bpos.items()}
            bedges = [(d, q) for q in mem for d in local[q] if (d, q) not in bhid]
            placed = None
            for drawn in (True, False):
                for sd in (side, -side):
                    for flip in (1, -1):
                        fp = {q: (p[0], p[1] * flip) for q, p in bpos.items()}
                        _, _, y0, y1 = _bbox(fp)
                        cands = []
                        for k in range(0, 13):
                            oy = (clear + k * 0.5 - y0) if sd > 0 else (-clear - k * 0.5 - y1)
                            for dx in range(-2, 25):
                                cands.append((abs(dx) * 0.5 + k * 0.6, x + dx * 0.5, oy))
                        cands.sort()
                        for _, ox, oy in cands:
                            npos = {q: (p[0] + ox, p[1] + oy) for q, p in fp.items()}
                            if _fits(sizes, pos, edges, npos, bedges, (s, r) if drawn else None):
                                placed = (npos, sd, drawn)
                                break
                        if placed:
                            break
                    if placed:
                        break
                if placed:
                    break
            if placed is None:              # dernier recours : sous tout le reste, sans ligne
                _, _, _, uy1 = _bbox(pos)
                _, _, y0, _ = _bbox(bpos)
                placed = ({q: (p[0] + x, p[1] + uy1 + 2 - y0) for q, p in bpos.items()}, 1, False)
            npos, sd, drawn = placed
            pos.update(npos)
            edges.extend(bedges)
            if drawn:
                edges.append((s, r))
            bx0, bx1, _, _ = _bbox(npos)
            extent[sd] = max(extent[sd], bx1 + 1.0)
            side = -sd
    drawn = set(edges)
    for q in order:                       # dépendances secondaires : tracées seulement si propres
        for d in deps[q]:
            if (d, q) not in drawn and _edge_ok((d, q), pos, sizes, edges):
                edges.append((d, q))
                drawn.add((d, q))
    hidden = {(d, q) for q in order for d in deps[q] if (d, q) not in drawn}
    return pos, hidden
