"""Logo A : Relief de régolithe (évolution du nom d'origine, logo pixel en relief)."""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from common import *  # noqa

C = dict(
    outline=(10, 12, 18), face=[(132, 131, 138), (124, 123, 130), (140, 139, 145)], hi=(190, 189, 194),
    hi2=(160, 159, 165), lo=(92, 93, 101), lo2=(108, 109, 117), seam=(104, 104, 111),
    ext=[(66, 68, 77), (54, 56, 64), (43, 45, 52)], cyan=(96, 240, 226), cyan_d=(28, 96, 100),
    plate=(36, 40, 50), plate_hi=(78, 84, 96), plate_lo=(22, 25, 32), gold=(214, 172, 84),
)


def dilate(m, n=1):
    p = np.pad(m, n)
    d = np.zeros_like(p)
    for dy in range(-n, n + 1):
        for dx in range(-n, n + 1):
            d |= np.roll(np.roll(p, dy, 0), dx, 1)
    return d[n:-n, n:-n]


def shift(m, dx, dy):
    o = np.zeros_like(m)
    H, W = m.shape
    ys, yd = (slice(0, H - dy), slice(dy, H)) if dy >= 0 else (slice(-dy, H), slice(0, H + dy))
    xs, xd = (slice(0, W - dx), slice(dx, W)) if dx >= 0 else (slice(-dx, W), slice(0, W + dx))
    o[yd, xd] = m[ys, xs]
    return o


def big_bitmap(text, sx, sy, gap, fat=0):
    """Texte sur une ligne, police 5x7 agrandie sx (largeur) x sy (hauteur), gap colonnes entre lettres (accents ignorés)."""
    cols = []
    for i, ch in enumerate(text):
        g = glyph5(ch)[2:9]
        g = np.kron(g, np.ones((sy, sx), dtype=bool))
        g = dilate(np.pad(g, 1), 1) if fat else g   # trait épaissi d'1 pixel de chaque côté
        cols.append(g)
        if i < len(text) - 1:
            cols.append(np.zeros((g.shape[0], gap), dtype=bool))
    return np.concatenate(cols, axis=1)


def stone_logo(lines, W=256, H=44, seed=7, ext=3, big=None):
    """lines : liste de textes (une par ligne), centrés. Retourne image RGBA (H, W, 4) à l'échelle d'1 cellule = 1 pixel de jeu.
    big=(sx, sy, gap) : une seule ligne en grand (lettres 5x7 agrandies), à la place des lignes en gras."""
    rng = np.random.default_rng(seed)
    face = np.zeros((H, W), dtype=bool)
    if big:
        bms = [big_bitmap(t, *big) for t in lines]
    else:
        bms = [text_bitmap(t, gap=1, bold=True) for t in lines]
    # on recoupe les 2 lignes d'accent vides en haut/bas du bitmap gras (24 lignes -> utile 16 + marges)
    hs = [b.shape[0] for b in bms]
    top = 2
    ys = []
    y = top
    for b in bms:
        ys.append(y)
        y += 16 + 2   # 16 lignes de lettre + 2 d'interligne
    for b, y0 in zip(bms, ys):
        # lignes utiles : on retire les marges (accent exclu) : indices 4..20 (lettre 14 lignes dilatées + ...)
        rows = np.where(b.any(axis=1))[0]
        sub = b[rows.min():rows.max() + 1]
        x0 = (W - sub.shape[1]) // 2
        face[y0:y0 + sub.shape[0], x0:x0 + sub.shape[1]] |= sub
    # extrusion vers le bas
    body = face.copy()
    for d in range(1, ext + 1):
        body |= shift(face, 0, d)
    outline = dilate(body, 1) & ~body
    img = np.zeros((H, W, 4), dtype=np.uint8)
    img[outline] = (*C["outline"], 255)
    # extrusion
    ext_only = body & ~face
    for y in range(H):
        for x in range(W):
            if ext_only[y, x]:
                k = 0 if (y > 0 and face[y - 1, x]) else (1 if (y > 1 and face[y - 2, x]) else 2)
                if rng.random() < 0.18 and k < 2:
                    k += 1
                img[y, x] = (*C["ext"][k], 255)
    # face
    up = shift(face, 0, 1)      # pixel dont le voisin du dessus est la face
    for y in range(H):
        for x in range(W):
            if not face[y, x]:
                continue
            above = y == 0 or not face[y - 1, x]
            below = y == H - 1 or not face[y + 1, x]
            left = x == 0 or not face[y, x - 1]
            right = x == W - 1 or not face[y, x + 1]
            if above:
                col = C["hi"]
            elif left:
                col = C["hi2"]
            elif below:
                col = C["lo"]
            elif right:
                col = C["lo2"]
            else:
                col = C["face"][int(rng.integers(0, 3))]
            img[y, x] = (*col, 255)
    # joints de pierre : segments sombres dans l'intérieur
    interior = face & ~dilate(~face, 1)
    for _ in range(70):
        y = int(rng.integers(0, H))
        x = int(rng.integers(0, W))
        ln = int(rng.integers(3, 7))
        horiz = rng.random() < .5
        pts = [(y, x + i) if horiz else (y + i, x) for i in range(ln)]
        if all(0 <= py < H and 0 <= px < W and interior[py, px] for py, px in pts):
            for py, px in pts:
                img[py, px] = (*C["seam"], 255)
    # fissures lumineuses (cœur de genèse qui affleure), réparties sur les deux lignes
    cands = np.argwhere(interior)
    pick = rng.choice(len(cands), size=min(14, len(cands)), replace=False)
    placed = []
    for i in pick:
        y, x = cands[i]
        if any(abs(y - py) + abs(x - px) < 18 for py, px in placed):
            continue
        placed.append((y, x))
        for dy, dx, c in ((0, 0, C["cyan"]), (1, 0, C["cyan_d"]), (1, 1, C["cyan_d"])):
            yy, xx = y + dy, x + dx
            if 0 <= yy < H and 0 <= xx < W and interior[yy, xx]:
                img[yy, xx] = (*c, 255)
    return img


def edition_plate(text, W=128, H=14):
    """Plaque d'édition (128x14 cellules) : dalle sombre biseautée, texte 5x7 cyan."""
    bm = text_bitmap(text, gap=2)
    rows = np.where(bm.any(axis=1))[0]
    sub = bm[rows.min():rows.max() + 1]
    tw = sub.shape[1]
    pw = tw + 14
    img = np.zeros((H, W, 4), dtype=np.uint8)
    x0 = (W - pw) // 2
    img[0:H, x0:x0 + pw] = (*C["plate"], 255)
    img[0, x0:x0 + pw] = (*C["plate_hi"], 255)
    img[0:H, x0] = (*C["plate_hi"], 255)
    img[H - 1, x0:x0 + pw] = (*C["plate_lo"], 255)
    img[0:H, x0 + pw - 1] = (*C["plate_lo"], 255)
    # contour noir
    ob = np.zeros((H, W), dtype=bool)
    ob[:, x0:x0 + pw] = True
    o = dilate(ob, 1) & ~ob
    o[:, :] &= True
    img[o[:H, :W]] = (*C["outline"], 255)
    ty = (H - sub.shape[0]) // 2
    for y in range(sub.shape[0]):
        for x in range(tw):
            if sub[y, x]:
                img[ty + y, (W - tw) // 2 + x] = (*C["cyan"], 255)
    return img


def emblem_cube(N=64, seed=11):
    """Emblème : bloc de pierre isométrique dont le cœur laisse filer une lumière cyan."""
    rng = np.random.default_rng(seed)
    img = np.zeros((N, N, 4), dtype=np.uint8)

    def inside(poly, x, y):
        c = False
        j = len(poly) - 1
        for i in range(len(poly)):
            xi, yi = poly[i]
            xj, yj = poly[j]
            if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
                c = not c
            j = i
        return c

    T = [(32, 5), (57, 19), (32, 33), (7, 19)]
    L = [(7, 19), (32, 33), (32, 59), (7, 45)]
    R = [(32, 33), (57, 19), (57, 45), (32, 59)]
    core = [(32, 12), (44, 19), (32, 26), (20, 19)]
    base = {"T": [(154, 153, 160), (146, 145, 152), (162, 161, 167)],
            "L": [(104, 105, 113), (98, 99, 107), (110, 111, 118)],
            "R": [(78, 79, 88), (72, 73, 82), (84, 85, 94)]}
    face = np.full((N, N), "", dtype="<U1")
    for y in range(N):
        for x in range(N):
            px, py = x + .5, y + .5
            for k, poly in (("T", T), ("L", L), ("R", R)):
                if inside(poly, px, py):
                    face[y, x] = k
                    break
    body = face != ""
    out = dilate(body, 1) & ~body
    img[out] = (*C["outline"], 255)
    for y in range(N):
        for x in range(N):
            k = face[y, x]
            if k:
                img[y, x] = (*base[k][int(rng.integers(0, 3))], 255)
    # arêtes claires (haut des faces) et sombres
    for y in range(N):
        for x in range(N):
            k = face[y, x]
            if not k:
                continue
            up = face[y - 1, x] if y > 0 else ""
            dn = face[y + 1, x] if y < N - 1 else ""
            if up == "" and k in "TL" or (k == "L" and up == "T"):
                img[y, x] = (*(200, 199, 204), 255) if k == "T" else (*(140, 141, 150), 255)
            if k == "R" and up == "T":
                img[y, x] = (*(120, 121, 130), 255)
    # joints de pierre
    for _ in range(40):
        y, x = int(rng.integers(2, N - 3)), int(rng.integers(2, N - 3))
        k = face[y, x]
        if k and all(face[y, x + i] == k for i in range(4)):
            for i in range(4):
                img[y, x + i] = (*[int(v * .82) for v in base[k][0]], 255)
    # sillons lumineux le long de l'arête centrale (lumière qui s'échappe)
    for y in range(33, 59):
        for dx in (0, -1):
            x = 31 + dx if dx else 32
            if face[y, x] != "" and y % 5 != 3:
                img[y, x] = (*C["cyan"], 255)
    for y in range(34, 56):
        if y % 5 != 3:
            img[y, 32] = (*C["cyan"], 255)
            img[y, 31] = (*C["cyan_d"], 255)
    # le cœur : losange creux sur la face du dessus
    for y in range(N):
        for x in range(N):
            if inside(core, x + .5, y + .5):
                img[y, x] = (*C["cyan_d"], 255)
    core2 = [(32, 15), (39, 19), (32, 23), (25, 19)]
    for y in range(N):
        for x in range(N):
            if inside(core2, x + .5, y + .5):
                img[y, x] = (*C["cyan"], 255)
    core3 = [(32, 17), (35, 19), (32, 21), (29, 19)]
    for y in range(N):
        for x in range(N):
            if inside(core3, x + .5, y + .5):
                img[y, x] = (230, 255, 250, 255)
    # contour noir du cœur
    ring = np.zeros((N, N), dtype=bool)
    for y in range(N):
        for x in range(N):
            ring[y, x] = inside(core, x + .5, y + .5)
    o2 = dilate(ring, 1) & ~ring & body
    img[o2] = (*C["outline"], 255)
    return img


def apercu(out_dir, logo, ed):
    """apercu-fond-sombre.png et apercu-fond-clair.png : logo + plaque comme dans le menu (plaque centrée sous le logo), rognés."""
    for nom, bg in (("sombre", (12, 15, 21, 255)), ("clair", (233, 231, 223, 255))):
        im = Image.new("RGBA", (1024, 250), bg)
        lg = Image.fromarray(logo, "RGBA").resize((1024, 176), Image.NEAREST)
        pl = Image.fromarray(ed, "RGBA").resize((512, 56), Image.NEAREST)
        im.alpha_composite(lg, (0, 14))
        im.alpha_composite(pl, (256, 14 + 148))
        diff = np.array(im).astype(int) - np.array(bg)
        ys, xs = np.where(np.abs(diff).sum(axis=2) > 12)
        m = 14
        box = (max(xs.min() - m, 0), max(ys.min() - m, 0), min(xs.max() + m + 1, 1024), min(ys.max() + m + 1, 250))
        im.crop(box).save(Path(out_dir) / f"apercu-fond-{nom}.png", optimize=True)


def build(out_dir, lines=("YSORA",), edition="GENÈSE", big=(5, 4, 5, 1)):
    """Une seule ligne : lettres agrandies (big). Plusieurs lignes : police grasse empilée (big ignoré)."""
    out_dir = Path(out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    logo = stone_logo(list(lines), big=big if len(lines) == 1 else None)
    ed = edition_plate(edition)
    emb = emblem_cube()
    # svg sources (cellule = 4 unités)
    body = grid_to_svg_paths(logo, 4)
    (out_dir / "logo.svg").write_text(svg_doc(1024, 256, body), encoding="utf-8")
    (out_dir / "edition.svg").write_text(svg_doc(512, 64, grid_to_svg_paths(ed, 4)), encoding="utf-8")
    (out_dir / "emblem.svg").write_text(svg_doc(512, 512, grid_to_svg_paths(emb, 8)), encoding="utf-8")
    # png : disposition vanilla (logo dans les 176 premières lignes d'une toile 1024x256)
    canvas = np.zeros((64, 256, 4), dtype=np.uint8)
    canvas[:44] = logo
    save_png_nearest(canvas, out_dir / "logo-1024x256.png", 4)
    ed_c = np.zeros((16, 128, 4), dtype=np.uint8)
    ed_c[:14] = ed
    save_png_nearest(ed_c, out_dir / "edition-512x64.png", 4)
    save_png_nearest(emb, out_dir / "emblem-512.png", 8)
    apercu(out_dir, logo, ed)
    return logo, ed, emb


if __name__ == "__main__":
    build(OUT)
