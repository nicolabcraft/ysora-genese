"""Outils communs : polices pixel dessinées à la main, écriture SVG par rectangles, rendu PNG via Edge."""
import os
import subprocess
import time
from pathlib import Path

import numpy as np

EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
OUT = Path(__file__).resolve().parents[2] / "docs" / "identite"
TMP = Path(os.environ.get("GS_TMP", r"F:\dev-tmp\galactic\identite\t"))

# ---------------------------------------------------------------- police 5x7 (dessinée à la main)
G5 = {
    "A": ".###.|#...#|#...#|#####|#...#|#...#|#...#",
    "B": "####.|#...#|#...#|####.|#...#|#...#|####.",
    "C": ".####|#....|#....|#....|#....|#....|.####",
    "D": "####.|#...#|#...#|#...#|#...#|#...#|####.",
    "E": "#####|#....|#....|####.|#....|#....|#####",
    "F": "#####|#....|#....|####.|#....|#....|#....",
    "G": ".####|#....|#....|#..##|#...#|#...#|.####",
    "H": "#...#|#...#|#...#|#####|#...#|#...#|#...#",
    "I": "#####|..#..|..#..|..#..|..#..|..#..|#####",
    "J": "..###|...#.|...#.|...#.|...#.|#..#.|.##..",
    "K": "#...#|#..#.|#.#..|##...|#.#..|#..#.|#...#",
    "L": "#....|#....|#....|#....|#....|#....|#####",
    "M": "#...#|##.##|#.#.#|#.#.#|#...#|#...#|#...#",
    "N": "#...#|##..#|#.#.#|#..##|#...#|#...#|#...#",
    "O": ".###.|#...#|#...#|#...#|#...#|#...#|.###.",
    "P": "####.|#...#|#...#|####.|#....|#....|#....",
    "Q": ".###.|#...#|#...#|#...#|#.#.#|#..#.|.##.#",
    "R": "####.|#...#|#...#|####.|#.#..|#..#.|#...#",
    "S": ".####|#....|#....|.###.|....#|....#|####.",
    "T": "#####|..#..|..#..|..#..|..#..|..#..|..#..",
    "U": "#...#|#...#|#...#|#...#|#...#|#...#|.###.",
    "V": "#...#|#...#|#...#|#...#|#...#|.#.#.|..#..",
    "W": "#...#|#...#|#...#|#.#.#|#.#.#|##.##|#...#",
    "X": "#...#|#...#|.#.#.|..#..|.#.#.|#...#|#...#",
    "Y": "#...#|#...#|.#.#.|..#..|..#..|..#..|..#..",
    "Z": "#####|....#|...#.|..#..|.#...|#....|#####",
    "0": ".###.|#...#|#..##|#.#.#|##..#|#...#|.###.",
    "1": "..#..|.##..|..#..|..#..|..#..|..#..|.###.",
    "2": ".###.|#...#|....#|...#.|..#..|.#...|#####",
    "3": "####.|....#|....#|.###.|....#|....#|####.",
    "4": "...#.|..##.|.#.#.|#..#.|#####|...#.|...#.",
    "5": "#####|#....|####.|....#|....#|#...#|.###.",
    "6": ".###.|#....|#....|####.|#...#|#...#|.###.",
    "7": "#####|....#|...#.|..#..|.#...|.#...|.#...",
    "8": ".###.|#...#|#...#|.###.|#...#|#...#|.###.",
    "9": ".###.|#...#|#...#|.####|....#|....#|.###.",
    "-": ".....|.....|.....|#####|.....|.....|.....",
    ":": ".....|..#..|.....|.....|.....|..#..|.....",
    ".": ".....|.....|.....|.....|.....|..#..|.....",
    " ": ".....|.....|.....|.....|.....|.....|.....",
}
# accents : lettre de base, marque
ACCENTS = {"È": ("E", "grave"), "É": ("E", "acute"), "Ê": ("E", "circ"), "À": ("A", "grave"),
           "Ç": ("C", "cedil"), "Ô": ("O", "circ"), "Î": ("I", "circ")}


def glyph5(ch):
    """Bitmap (rows, 5) du glyphe, avec marge haute de 2 lignes et basse de 2 lignes : forme (11, 5)."""
    ch = ch.upper() if ch not in ACCENTS else ch
    base, acc = ACCENTS.get(ch, (ch, None))
    rows = [[c == "#" for c in r] for r in G5[base].split("|")]
    g = np.zeros((11, 5), dtype=bool)
    g[2:9] = np.array(rows)
    if acc == "acute":
        g[0, 3] = g[1, 2] = True
    elif acc == "grave":
        g[0, 1] = g[1, 2] = True
    elif acc == "circ":
        g[0, 2] = g[1, 1] = g[1, 3] = True
    elif acc == "cedil":
        g[9, 2] = g[10, 1] = True
    return g


def text_bitmap(text, gap=1, bold=False, with_accent_space=True):
    """Texte -> bitmap booléen (11 lignes pour le 5x7 simple). bold : trait épaissi ×2 puis dilaté (12x16 par lettre)."""
    cols = []
    for i, ch in enumerate(text):
        g = glyph5(ch)
        if bold:
            g = np.kron(g, np.ones((2, 2), dtype=bool))
            p = np.pad(g, 1)
            d = np.zeros_like(p)
            for dy in (-1, 0, 1):
                for dx in (-1, 0, 1):
                    d |= np.roll(np.roll(p, dy, 0), dx, 1)
            g = d  # (24, 12)
        cols.append(g)
        if i < len(text) - 1:
            cols.append(np.zeros((g.shape[0], gap * (2 if bold else 1)), dtype=bool))
    return np.concatenate(cols, axis=1)


# ---------------------------------------------------------------- police 3x5 (micro)
G3 = {
    "A": ".#.|#.#|###|#.#|#.#", "B": "##.|#.#|##.|#.#|##.", "C": ".##|#..|#..|#..|.##",
    "D": "##.|#.#|#.#|#.#|##.", "E": "###|#..|##.|#..|###", "F": "###|#..|##.|#..|#..",
    "G": ".##|#..|#.#|#.#|.##", "H": "#.#|#.#|###|#.#|#.#", "I": "###|.#.|.#.|.#.|###",
    "J": "..#|..#|..#|#.#|.#.", "K": "#.#|#.#|##.|#.#|#.#", "L": "#..|#..|#..|#..|###",
    "M": "#.#|###|###|#.#|#.#", "N": "##.|#.#|#.#|#.#|#.#", "O": ".#.|#.#|#.#|#.#|.#.",
    "P": "##.|#.#|##.|#..|#..", "Q": ".#.|#.#|#.#|##.|.##", "R": "##.|#.#|##.|#.#|#.#",
    "S": ".##|#..|.#.|..#|##.", "T": "###|.#.|.#.|.#.|.#.", "U": "#.#|#.#|#.#|#.#|###",
    "V": "#.#|#.#|#.#|#.#|.#.", "W": "#.#|#.#|###|###|#.#", "X": "#.#|#.#|.#.|#.#|#.#",
    "Y": "#.#|#.#|.#.|.#.|.#.", "Z": "###|..#|.#.|#..|###", " ": "...|...|...|...|...",
}


def text3(text, gap=1, accent=False):
    """Micro 3x5. accent=True ajoute 2 lignes en haut pour un accent grave sur È (retourne 7 lignes)."""
    cols = []
    for i, ch in enumerate(text):
        acc = ch in ACCENTS
        base = ACCENTS[ch][0] if acc else ch
        g = np.zeros((7, 3), dtype=bool)
        g[2:] = np.array([[c == "#" for c in r] for r in G3[base].split("|")])
        if acc:
            k = ACCENTS[ch][1]
            if k == "grave":
                g[0, 0] = g[1, 1] = True
            elif k == "acute":
                g[0, 2] = g[1, 1] = True
            else:
                g[0, 1] = g[1, 0] = g[1, 2] = True
        cols.append(g)
        if i < len(text) - 1:
            cols.append(np.zeros((7, gap), dtype=bool))
    return np.concatenate(cols, axis=1)


# ---------------------------------------------------------------- SVG / PNG
def hexc(rgb):
    return "#%02x%02x%02x" % tuple(int(v) for v in rgb[:3])


def grid_to_svg_paths(img, cell, ox=0, oy=0):
    """img : tableau (H, W, 4) uint8. Retourne le texte des <path> (un par couleur), fusion par lignes puis par colonnes."""
    H, W = img.shape[:2]
    by_color = {}
    for y in range(H):
        x = 0
        while x < W:
            a = img[y, x, 3]
            if a == 0:
                x += 1
                continue
            c = tuple(img[y, x])
            x2 = x + 1
            while x2 < W and tuple(img[y, x2]) == c:
                x2 += 1
            by_color.setdefault(c, []).append((x, y, x2 - x))
            x = x2
    out = []
    for c, runs in by_color.items():
        d = "".join(f"M{ox + x * cell} {oy + y * cell}h{w * cell}v{cell}h{-w * cell}z" for x, y, w in runs)
        op = "" if c[3] == 255 else f' fill-opacity="{c[3] / 255:.3f}"'
        out.append(f'<path fill="{hexc(c)}"{op} d="{d}"/>')
    return "\n".join(out)


def svg_doc(w, h, body, bg=None):
    r = f'<rect width="{w}" height="{h}" fill="{bg}"/>' if bg else ""
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}" '
            f'shape-rendering="crispEdges">{r}\n{body}\n</svg>\n')


def svg_doc_smooth(w, h, body, bg=None):
    r = f'<rect width="{w}" height="{h}" fill="{bg}"/>' if bg else ""
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">{r}\n{body}\n</svg>\n'


def render_svg_png(svg_path, png_path, w, h):
    """SVG -> PNG transparent via Edge headless."""
    svg_path, png_path = Path(svg_path), Path(png_path)
    html = TMP / (svg_path.stem + "_wrap.html")
    html.write_text(f'<!doctype html><html><body style="margin:0;background:transparent">'
                    f'<img src="{svg_path.as_uri()}" width="{w}" height="{h}" style="display:block"></body></html>',
                    encoding="utf-8")
    if png_path.exists():
        png_path.unlink()
    subprocess.run([EDGE, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
                    "--default-background-color=00000000", f"--screenshot={png_path}", f"--window-size={w},{h}",
                    html.as_uri()], capture_output=True, timeout=90)
    for _ in range(20):
        if png_path.exists() and png_path.stat().st_size > 0:
            return
        time.sleep(0.3)
    raise RuntimeError(f"rendu Edge raté : {svg_path}")


def save_png_nearest(img, path, scale):
    from PIL import Image
    im = Image.fromarray(img, "RGBA")
    im = im.resize((im.width * scale, im.height * scale), Image.NEAREST)
    im.save(path, optimize=True)
    return im
