#!/usr/bin/env python3
"""Bannières de catégorie de la description CurseForge (pixel art, même identité que la bannière principale).

Une bannière par section de `categories_data.py` (une section peut regrouper plusieurs groupes de mods) : ciel en bandes tramées, crêtes brunes, cristaux cyan,
titre anglais en gros, titre français en petit, motif propre à la catégorie, et le nombre de mods lu dans
`pack/mods.lock.json` (donc à régénérer quand la liste change).

    python tools/identite/categories.py                  # écrit docs/identite/categories/*.png
    python tools/identite/categories.py --planche        # écrit aussi la planche de contrôle
    python tools/identite/categories.py histoire magie   # seulement certaines sections (10 bannières au total)

Sans PIL : grille de cellules -> SVG (un <path> par couleur) -> PNG par Edge headless -> palette réduite par ffmpeg.
Chaque cellule fait 4 px, la bannière 840 x 140 px (CurseForge refuse au-delà de 850 px de large).
"""
import argparse
import json
import math
import random
import subprocess
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
import common  # noqa: E402
from categories_data import SECTIONS, counts  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "docs" / "identite" / "categories"
LOCK = ROOT / "pack" / "mods.lock.json"
WORK = Path(r"G:/dev-tmp/galactic/description-v2/t")
CELL = 4
GW, GH = 210, 35  # 840 x 140 px

# chiffres 3x5 pour le badge (la police de common.py n'a que les lettres)
common.G3.update({
    "0": "###|#.#|#.#|#.#|###", "1": ".#.|##.|.#.|.#.|###", "2": "##.|..#|.#.|#..|###",
    "3": "##.|..#|.#.|..#|##.", "4": "#.#|#.#|###|..#|..#", "5": "###|#..|##.|..#|##.",
    "6": ".##|#..|###|#.#|###", "7": "###|..#|.#.|.#.|.#.", "8": "###|#.#|###|#.#|###",
    "9": "###|#.#|###|..#|##.", ",": "...|...|...|.#.|#..", "-": "...|...|###|...|...",
})

# M, N et W en 3 colonnes se confondent : glyphes plus larges pour le petit texte
G3_WIDE = {
    "M": "#...#|##.##|#.#.#|#...#|#...#",
    "N": "#..#|##.#|####|#.##|#..#",
    "W": "#...#|#...#|#.#.#|##.##|#...#",
}


def text_small(text, gap=1):
    """Petit texte 5 lignes (+2 d'accent en haut) : renvoie un tableau (7, largeur)."""
    cols = []
    for i, ch in enumerate(text):
        base, acc = common.ACCENTS.get(ch, (ch, None))
        rows = (G3_WIDE.get(base) or common.G3[base]).split("|")
        w = len(rows[0])
        g = np.zeros((7, w), dtype=bool)
        g[2:] = np.array([[c == "#" for c in r] for r in rows])
        if acc:
            m = w // 2
            if acc == "grave":
                g[0, max(0, m - 1)] = g[1, m] = True
            elif acc == "acute":
                g[0, min(w - 1, m + 1)] = g[1, m] = True
            else:
                g[0, m] = g[1, max(0, m - 1)] = g[1, min(w - 1, m + 1)] = True
        cols.append(g)
        if i < len(text) - 1:
            cols.append(np.zeros((7, gap), dtype=bool))
    return np.concatenate(cols, axis=1)


DARK = "#05070d"
WHITE = "#f1ede6"

# ciel (5 arrêts), crêtes (4), accent
THEMES = {
    "orange": (["#05070d", "#0b1020", "#2a1e2e", "#5a2f2a", "#8a4a2c"], ["#2b2033", "#3a2a2a", "#4b3628", "#5e4330"], "#f0a35e", "#c7743a"),
    "cyan": (["#04090f", "#0a1a24", "#12303a", "#1f5a5a", "#2f8a82"], ["#14232b", "#1a2f33", "#233f3e", "#2d4f4a"], "#4fd6c8", "#2a8f86"),
    "violet": (["#07050f", "#130d26", "#2a1a47", "#4a2a6a", "#7a4a9a"], ["#1e1535", "#2a1f45", "#392b57", "#483868"], "#c4a7ff", "#8b5cf6"),
    "ambre": (["#0a0705", "#1c120b", "#3a2412", "#6a3a14", "#a8631c"], ["#2b1d12", "#3a2814", "#4b3318", "#5e4220"], "#ffc766", "#e0952f"),
    "rouille": (["#0b0605", "#1d0f0c", "#3b1a14", "#6a2a1c", "#a8452a"], ["#2b1514", "#3a1c1a", "#4b2620", "#5e3026"], "#ff8a5c", "#b5542f"),
    "bleu": (["#04060f", "#0a1230", "#14245a", "#26407a", "#4a6ca8"], ["#141c35", "#1d2845", "#273557", "#324468"], "#8fc4ff", "#5a8ad0"),
    "rouge": (["#0c0508", "#240a14", "#44142a", "#7a2236", "#b03a40"], ["#2a1220", "#3a1a28", "#4b2230", "#5e2c38"], "#ff8e8e", "#c84a4a"),
    "vert": (["#04080a", "#0a1a14", "#143024", "#245a3a", "#3f8a50"], ["#13261c", "#1b3324", "#24422d", "#2f5237"], "#9be37a", "#4fa05a"),
    "or": (["#0a0805", "#1c1608", "#3a2c0c", "#6a5010", "#a8801c"], ["#2b2410", "#3a3014", "#4b3d18", "#5e4c20"], "#ffd866", "#d6a82c"),
}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def lerp(a, b, t):
    a, b = rgb(a), rgb(b)
    return "#" + "".join(f"{round(x + (y - x) * t):02x}" for x, y in zip(a, b))


class Canvas:
    def __init__(self):
        self.img = np.zeros((GH, GW, 4), dtype=np.uint8)

    def px(self, x, y, c, a=255):
        x, y = int(x), int(y)
        if 0 <= x < GW and 0 <= y < GH:
            if a >= 255:
                self.img[y, x] = (*rgb(c), 255)
            else:  # mélange sur le fond déjà dessiné (le fond est toujours opaque)
                old = self.img[y, x, :3].astype(float)
                self.img[y, x, :3] = (old * (1 - a / 255) + np.array(rgb(c)) * (a / 255)).round()
                self.img[y, x, 3] = 255

    def rect(self, x, y, w, h, c, a=255):
        for j in range(int(h)):
            for i in range(int(w)):
                self.px(x + i, y + j, c, a)

    def rrect(self, x, y, w, h, c, a=255):
        for j in range(h):
            for i in range(w):
                if (i in (0, w - 1)) and (j in (0, h - 1)):
                    continue
                self.px(x + i, y + j, c, a)

    def disc(self, cx, cy, r, c, a=255):
        for y in range(int(cy - r - 1), int(cy + r + 2)):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r + 0.3:
                    self.px(x, y, c, a)

    def ring(self, cx, cy, r, c, a=255, w=1.0):
        for y in range(int(cy - r - 2), int(cy + r + 3)):
            for x in range(int(cx - r - 2), int(cx + r + 3)):
                d = math.hypot(x - cx, y - cy)
                if r - w < d <= r + 0.3:
                    self.px(x, y, c, a)

    def ellipse(self, cx, cy, rx, ry, c, a=255, ring=False):
        for y in range(int(cy - ry - 1), int(cy + ry + 2)):
            for x in range(int(cx - rx - 1), int(cx + rx + 2)):
                d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
                if (ring and 0.72 <= d <= 1.0) or (not ring and d <= 1.0):
                    self.px(x, y, c, a)

    def line(self, x0, y0, x1, y1, c, r=0.0, a=255):
        n = int(max(abs(x1 - x0), abs(y1 - y0))) * 2 + 1
        for i in range(n + 1):
            t = i / n
            x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            if r <= 0.5:
                self.px(round(x), round(y), c, a)
            else:
                self.disc(x, y, r, c, a)

    def poly(self, pts, c, a=255):
        ys = [p[1] for p in pts]
        for y in range(int(min(ys)), int(max(ys)) + 1):
            for x in range(int(min(p[0] for p in pts)), int(max(p[0] for p in pts)) + 1):
                inside = False
                j = len(pts) - 1
                for i in range(len(pts)):
                    xi, yi = pts[i]
                    xj, yj = pts[j]
                    if (yi > y + 0.5) != (yj > y + 0.5) and (x + 0.5) < (xj - xi) * (y + 0.5 - yi) / (yj - yi) + xi:
                        inside = not inside
                    j = i
                if inside:
                    self.px(x, y, c, a)

    def bitmap(self, bm, x, y, c, shadow=None):
        if shadow:
            self.bitmap(bm, x + 1, y + 1, shadow)
        ys, xs = np.nonzero(bm)
        for j, i in zip(ys, xs):
            self.px(x + i, y + j, c)

    def dither(self, x, y, w, h, c, density=0.5, seed=1, a=255):
        r = random.Random(seed)
        for j in range(h):
            for i in range(w):
                if (i + j) % 2 == 0 and r.random() < density * 2:
                    self.px(x + i, y + j, c, a)


# ---------------------------------------------------------------- fond commun
def background(cv, theme, seed):
    sky, ridges, accent, planet = THEMES[theme]
    stops = list(zip([0, 0.45, 0.72, 0.86, 1.0], sky))

    def skyc(t):
        for (t0, c0), (t1, c1) in zip(stops, stops[1:]):
            if t <= t1:
                return lerp(c0, c1, (t - t0) / (t1 - t0))
        return stops[-1][1]

    rnd = random.Random(seed)
    band = 3
    for y in range(0, 32, band):
        c, n = skyc(y / 32), skyc(min(1, (y + band) / 32))
        cv.rect(0, y, GW, band, c)
        for x in range(GW):  # tramage vers la bande suivante
            if (x + y // band) % 2 == 0 and rnd.random() < 0.7:
                cv.px(x, y + band - 1, n)
    # étoiles, plus denses en haut
    for _ in range(95):
        x = rnd.randrange(GW)
        y = int(rnd.random() ** 2 * 22)
        if x < 128 and y >= 9:  # pas d'étoiles derrière le texte
            continue
        cv.px(x, y, rnd.choice(["#e8eeff", "#9fb0d8", "#6c7aa0", "#6c7aa0"]))
    # crêtes : plus basses à gauche pour laisser le texte sur le ciel
    for k, (base, amp, col) in enumerate(zip([24, 27, 29, 31], [3, 2, 1, 1], ridges)):
        rr = random.Random(seed * 10 + k)
        y = base
        for x in range(0, GW, 2):
            y = max(base - amp, min(base + amp, y + rr.choice([-1, 0, 0, 1])))
            drop = round(5 * max(0, (115 - x) / 115)) if k < 3 else 0
            cv.rect(x, y + drop, 2, GH - y - drop, col)
    return accent


def foreground(cv, accent, seed):
    rnd = random.Random(seed + 77)
    for _ in range(4):
        x = rnd.randrange(130, 205)
        cv.rect(x, 32, 1, 2, "#4fd6c8")
        cv.px(x + 1, 33, "#2a8f86")


# ---------------------------------------------------------------- motifs (zone x 130..205, y 2..30)
GROUND = 30
GREY = "#8a93a6"
GREY_L = "#c3cad8"
GREY_D = "#4a5163"
CYAN = "#4fd6c8"
CYAN_D = "#2a8f86"
ORANGE = "#c7743a"
ORANGE_L = "#e9a25c"


def gear(cv, cx, cy, r_out, r_in, teeth, col, hole, rot=0.0, edge=None):
    for y in range(int(cy - r_out - 1), int(cy + r_out + 2)):
        for x in range(int(cx - r_out - 1), int(cx + r_out + 2)):
            d = math.hypot(x - cx, y - cy)
            a = math.atan2(y - cy, x - cx) + rot
            tooth = math.cos(a * teeth) > -0.1
            if d <= r_in or (d <= r_out and tooth):
                cv.px(x, y, edge if edge and d > r_in - 1.2 else col)
    cv.disc(cx, cy, hole, "#0b1020")
    cv.disc(cx, cy, hole - 1.2, CYAN_D)


def motif_epave(cv, acc):
    cv.line(147, 12, 191, 27, GREY_D, 4.6)
    cv.line(147, 11, 191, 26, GREY, 4.0)
    cv.line(148, 9, 190, 23, GREY_L, 1.0)
    for t in (0.28, 0.42, 0.56, 0.7):  # hublots allumés
        cv.disc(147 + 44 * t, 12 + 15 * t, 1.1, CYAN)
    cv.poly([(141, 11), (139, 2), (152, 8)], GREY_D)
    cv.poly([(141, 11), (140, 4), (149, 8)], GREY)
    cv.line(176, 28, 196, 24, "#2a2030", 2)  # sillon du crash
    for k in range(6):  # fumée tramée
        cv.disc(176 + (k % 2) * 2 - k // 2, 13 - k * 2, 2 + k // 2, "#7a7f8c", 140)
    cv.dither(166, 1, 14, 8, "#9aa0ac", 0.5, 3, 150)
    for x, y in [(186, 29), (190, 28), (194, 29), (183, 27)]:
        cv.px(x, y, ORANGE_L)
    cv.ring(132, 11, 5, CYAN, 230, 1.2)  # VESTA
    cv.ring(132, 11, 8, CYAN, 90, 1.0)
    cv.disc(132, 11, 2, WHITE)
    cv.px(132, 11, CYAN_D)


def motif_dome(cv, acc):
    cx, cy, r = 168, 30, 21
    for y in range(cy - r, cy + 1):
        for x in range(cx - r, cx + r + 1):
            if math.hypot(x - cx, (y - cy) * 1.05) <= r:
                cv.px(x, y, CYAN, 38)
    for y in range(cy - r, cy + 1):
        for x in range(cx - r, cx + r + 1):
            d = math.hypot(x - cx, (y - cy) * 1.05)
            if r - 1.1 < d <= r:
                cv.px(x, y, CYAN, 230)
    for k in (-1, 0, 1):  # nervures
        for y in range(cy - r, cy):
            w = math.sqrt(max(0, r * r - ((cy - y) * 1.05) ** 2))
            cv.px(cx + k * w * 0.5, y, CYAN, 110)
    cv.rect(163, 19, 2, 8, GREY_D)  # bouteille d'oxygène
    cv.rect(166, 23, 6, 7, "#e8eaf0")  # combinaison
    cv.rect(171, 23, 1, 7, "#b8bccb")
    cv.disc(169, 20, 3.2, "#e8eaf0")
    cv.rect(169, 19, 3, 2, ORANGE)
    cv.rect(167, 29, 2, 1, GREY_D)
    cv.rect(170, 29, 2, 1, GREY_D)
    for x, y, r2 in [(177, 22, 1.3), (180, 17, 1.6), (177, 12, 1.2), (182, 8, 1.0)]:
        cv.ring(x, y, r2, WHITE, 230, 1.0)
    cv.bitmap(text_small("O2"), 183, 20, acc, DARK)


def motif_engrenages(cv, acc):
    gear(cv, 166, 17, 13.5, 10.5, 10, "#7f8ba0", 4.2, 0.1, edge="#a9b4c8")
    gear(cv, 190, 22, 9, 6.6, 8, "#b97a3d", 3.0, 0.3, edge="#e0a45e")
    gear(cv, 190, 6, 5.5, 3.8, 6, "#5a6a82", 2.0, 0.0, edge="#8a9ab2")
    cv.poly([(139, 3), (147, 3), (143, 12), (149, 12), (137, 27), (141, 16), (135, 16)], "#ffe066")
    cv.poly([(140, 4), (145, 4), (141, 13), (146, 13), (138, 24)], "#fff3b0", 255)


def tower(cv, cx, top, bottom, hw_top, hw_waist, hw_base, waist):
    for y in range(top, bottom + 1):
        if y <= waist:
            t = (waist - y) / max(1, waist - top)
            hw = hw_waist + (hw_top - hw_waist) * t * t
        else:
            t = (y - waist) / max(1, bottom - waist)
            hw = hw_waist + (hw_base - hw_waist) * t * t
        hw = round(hw)
        for x in range(cx - hw, cx + hw + 1):
            cv.px(x, y, "#9aa3b3" if x <= cx + hw // 3 else "#6a7385")
        cv.px(cx - hw, y, "#c3cad8")
        cv.px(cx + hw, y, "#4a5163")
    for x in range(cx - hw_top, cx + hw_top + 1):
        cv.px(x, top, "#d6dbe6")


def motif_reacteur(cv, acc):
    cv.rect(143, 9, 4, 21, "#c3cad8")
    for y in range(10, 28, 4):
        cv.rect(143, y, 4, 2, "#b5452f")
    cv.rect(143, 7, 4, 2, GREY_D)
    tower(cv, 170, 9, GROUND, 7, 5, 11, 15)
    tower(cv, 193, 15, GROUND, 5, 3, 7, 20)
    cv.rect(166, 26, 8, 4, "#0b1020")
    cv.rect(167, 27, 6, 3, CYAN)
    cv.ring(170, 10, 7, CYAN, 200, 1.0)
    for k in range(5):  # vapeur
        cv.disc(168 + k * 2 - (k % 2) * 3, 5 - k // 3, 2.2, "#dfe4ee", 150)
    cv.dither(186, 7, 14, 7, "#dfe4ee", 0.45, 5, 130)
    cv.line(147, 24, 163, 24, GREY_D, 1)
    cv.rect(160, 22, 4, 4, ORANGE)
    cv.px(161, 23, ORANGE_L)


def crate(cv, x, y, w=12, h=9):
    cv.rect(x, y, w, h, "#9a6a3a")
    cv.rect(x, y, w, 1, "#c28c52")
    cv.rect(x, y + h - 1, w, 1, "#5a3a1e")
    cv.rect(x, y, 1, h, "#5a3a1e")
    cv.rect(x + w - 1, y, 1, h, "#5a3a1e")
    cv.line(x + 1, y + 1, x + w - 2, y + h - 2, "#6e4a28")
    cv.line(x + w - 2, y + 1, x + 1, y + h - 2, "#6e4a28")


def motif_caisses(cv, acc):
    for x in (138, 150, 162):
        crate(cv, x, 21)
    for x in (144, 156):
        crate(cv, x, 12)
    crate(cv, 150, 3)
    nodes = [(184, 9), (198, 15), (188, 23), (176, 17)]
    for a, b in [(0, 1), (1, 2), (2, 3), (3, 0), (0, 2)]:
        cv.line(*nodes[a], *nodes[b], CYAN, 0, 150)
    cv.line(163, 8, 176, 17, CYAN, 0, 150)
    for x, y in nodes:
        cv.poly([(x, y - 3), (x + 3, y), (x, y + 3), (x - 3, y)], CYAN)
        cv.px(x, y, WHITE)
    cv.rect(196, 24, 7, 5, GREY)  # cellule de stockage
    cv.rect(196, 24, 7, 1, GREY_L)
    cv.rect(197, 26, 2, 2, CYAN)
    cv.rect(200, 26, 2, 2, ORANGE_L)


def motif_runes(cv, acc):
    cv.rect(165, 2, 7, 25, acc, 40)
    cv.rect(167, 2, 3, 25, "#e6dcff", 60)
    cv.ellipse(168, 27, 25, 4.6, acc, 230, ring=True)
    cv.ellipse(168, 27, 17, 3.2, acc, 150, ring=True)
    for k in range(12):
        a = k * math.pi / 6
        cv.px(168 + 21 * math.cos(a), 27 + 3.9 * math.sin(a), WHITE)
    cv.poly([(168, 8), (172, 14), (168, 20), (164, 14)], "#8b5cf6")
    cv.poly([(168, 9), (170, 14), (168, 19), (166, 14)], "#e6dcff")
    for x, y in [(155, 18), (181, 12), (174, 5), (160, 8), (186, 21), (150, 24)]:
        cv.px(x, y, WHITE)
    for x, y in [(150, 10), (190, 8)]:  # étincelles en croix
        cv.px(x, y, WHITE)
        cv.px(x - 1, y, acc)
        cv.px(x + 1, y, acc)
        cv.px(x, y - 1, acc)
        cv.px(x, y + 1, acc)


def motif_fusee(cv, acc):
    for i, (x, y) in enumerate([(141, 28), (146, 24), (151, 19), (156, 15), (160, 10)]):
        cv.px(x, y, WHITE if i % 2 == 0 else acc)
    cv.poly([(170, 22), (167, 30), (170, 28), (173, 30)], "#ffb347")  # flamme
    cv.poly([(170, 22), (169, 27), (170, 26), (171, 27)], "#fff3b0")
    cv.rect(167, 9, 7, 14, "#e8eaf0")
    cv.rect(171, 9, 3, 14, "#b8bccb")
    cv.poly([(167, 9), (170, 2), (174, 9)], "#d9553a")
    cv.disc(170, 14, 2, CYAN)
    cv.px(169, 13, WHITE)
    cv.poly([(167, 18), (162, 25), (167, 23)], "#d9553a")
    cv.poly([(174, 18), (179, 25), (174, 23)], "#d9553a")
    for k, x in enumerate([160, 164, 176, 180, 184]):
        cv.disc(x, 29 - k % 2, 2 + (k % 2), "#aab0bd", 170)
    cv.disc(193, 9, 4.2, ORANGE)
    cv.disc(192, 8, 2, ORANGE_L)
    cv.ellipse(193, 9, 8, 2, "#d8cfc0", 230, ring=True)


def sword(cv, tip, pom):
    (tx, ty), (px_, py) = tip, pom
    gx, gy = tx + (px_ - tx) * 0.72, ty + (py - ty) * 0.72
    cv.line(tx, ty, gx, gy, GREY_D, 1.7)
    cv.line(tx, ty, gx, gy, "#dfe6f0", 1.0)
    dx, dy = (py - ty), -(px_ - tx)
    n = math.hypot(dx, dy)
    dx, dy = dx / n * 4.5, dy / n * 4.5
    cv.line(gx - dx, gy - dy, gx + dx, gy + dy, "#e0a830", 1.1)
    cv.line(gx, gy, px_, py, "#6a3a1e", 1.1)
    cv.disc(px_, py, 1.6, "#e0a830")


def motif_epees(cv, acc):
    sword(cv, (192, 2), (146, 30))
    sword(cv, (146, 2), (192, 30))
    cv.poly([(161, 9), (177, 9), (177, 19), (169, 27), (161, 19)], "#7a2a2a")
    cv.poly([(163, 11), (175, 11), (175, 18), (169, 24), (163, 18)], "#b5452f")
    cv.poly([(169, 12), (172, 17), (169, 22), (166, 17)], "#ffd866")
    cv.rect(161, 9, 17, 1, "#e8d9b0")
    for x, y in [(137, 20), (200, 20), (140, 8), (198, 8)]:
        cv.px(x, y, "#ff8e8e")


def motif_poulet(cv, acc):
    for k, x in enumerate((140, 146, 152)):  # blé
        h = 11 + (k % 2) * 3
        cv.rect(x, GROUND - h, 1, h, "#8a8a3a")
        for j in range(6):
            cv.px(x - 1 + (j % 2) * 2, GROUND - h + j, "#e0b030")
            cv.px(x, GROUND - h + j, "#f0d060")
    cv.px(158, 29, "#6ac060")
    cv.px(158, 28, "#6ac060")
    cv.px(157, 27, "#6ac060")
    cv.px(159, 27, "#6ac060")
    cv.ellipse(172, 23, 8, 5.5, "#f4f1ea")
    cv.ellipse(170, 24, 4.5, 3, "#d8d2c4")
    cv.poly([(163, 19), (160, 15), (165, 17)], "#f4f1ea")
    cv.poly([(164, 22), (160, 21), (162, 25)], "#d8d2c4")
    cv.disc(178, 17, 3.4, "#f4f1ea")
    cv.rect(177, 12, 1, 2, "#d9332a")
    cv.rect(178, 11, 1, 3, "#d9332a")
    cv.rect(179, 13, 1, 1, "#d9332a")
    cv.rect(181, 17, 3, 2, "#f0a030")
    cv.px(179, 16, DARK)
    cv.px(179, 19, "#d9332a")
    for x in (170, 174):
        cv.rect(x, 28, 1, 2, "#f0a030")
        cv.rect(x - 1, 30, 3, 1, "#f0a030")
    cv.ellipse(192, 27, 3, 3.6, "#efe6d0")
    cv.px(191, 26, CYAN)
    cv.px(192, 27, CYAN)
    cv.px(192, 25, WHITE)
    for x, y in [(195, 22), (188, 21)]:
        cv.px(x, y, CYAN)


def lattice(cv, x0, y0, x1, y1, col, step=3):
    if x0 == x1:
        cv.rect(x0, y0, 1, y1 - y0, col)
        cv.rect(x0 + 3, y0, 1, y1 - y0, col)
        for y in range(y0, y1, step):
            cv.line(x0, y, x0 + 3, y + step - 1, col)
    else:
        cv.rect(x0, y0, x1 - x0, 1, col)
        cv.rect(x0, y0 + 3, x1 - x0, 1, col)
        for x in range(x0, x1, step):
            cv.line(x, y0, x + step - 1, y0 + 3, col)


def motif_grue(cv, acc):
    for j in range(16):  # immeuble en briques
        for i in range(20):
            x, y = 140 + i, GROUND - 16 + j
            cv.px(x, y, "#a0522d" if (j % 3 != 2 and (i + (j // 3) * 3) % 6 != 5) else "#5a2f1e")
    for j in range(3):
        for i in range(3):
            cv.rect(143 + i * 6, GROUND - 13 + j * 5, 3, 3, "#1b2030" if (i + j) % 2 else "#e9c46a")
    for y in range(GROUND - 22, GROUND - 16, 3):
        cv.rect(140, y, 20, 1, GREY)
    for x in range(140, 161, 4):
        cv.rect(x, GROUND - 22, 1, 6, GREY)
    lattice(cv, 190, 4, 190, GROUND, "#e0a830")
    lattice(cv, 160, 3, 204, 3, "#e0a830")
    cv.rect(198, 4, 6, 6, GREY_D)
    cv.rect(188, 2, 8, 3, "#e0a830")
    cv.line(166, 7, 166, 17, GREY_L)
    cv.rect(163, 17, 7, 4, "#a0522d")
    cv.rect(163, 17, 7, 1, "#c76f3e")
    cv.rect(166, 15, 1, 2, "#e0a830")
    cv.rect(178, 22, 8, 8, "#d8cfc0")
    cv.rect(178, 22, 8, 1, WHITE)


def motif_livre(cv, acc):
    cv.poly([(148, 18), (168, 15), (168, 28), (148, 29)], "#6a3a1e")
    cv.poly([(188, 18), (168, 15), (168, 28), (188, 29)], "#6a3a1e")
    cv.poly([(150, 17), (168, 14), (168, 26), (150, 27)], "#efe6d0")
    cv.poly([(186, 17), (168, 14), (168, 26), (186, 27)], "#dccfae")
    for k in range(4):
        cv.line(153, 19 + k * 2, 165, 17 + k * 2, "#b8a98a")
        cv.line(171, 17 + k * 2, 183, 19 + k * 2, "#a89a7a")
    cv.rect(168, 14, 1, 12, "#8a7a5a")
    cv.ring(168, 8, 6, acc, 120, 1.0)
    cv.rect(167, 3, 3, 6, "#ffd866")
    cv.rect(167, 10, 3, 2, "#ffd866")
    cv.rect(168, 4, 1, 4, "#fff3b0")
    for x, y in [(155, 8), (181, 7), (160, 3), (176, 2), (148, 14), (189, 13)]:
        cv.px(x, y, WHITE)
        cv.px(x + 1, y, acc, 180)


def motif_inventaire(cv, acc):
    items = {1: ("#e0b030", "#fff3b0"), 3: ("#4fd6c8", "#d8fff8"), 4: ("#c84a4a", "#ff9a9a"), 6: ("#8b5cf6", "#e6dcff"), 8: ("#9be37a", "#e0ffd0")}
    for j in range(3):
        for i in range(3):
            x, y = 139 + i * 9, 3 + j * 9
            cv.rect(x, y, 9, 9, "#3a4258")
            cv.rect(x + 1, y + 1, 7, 7, "#1a2033")
            k = j * 3 + i
            if k in items:
                cv.rect(x + 2, y + 2, 5, 5, items[k][0])
                cv.rect(x + 2, y + 2, 2, 2, items[k][1])
    cv.rect(172, 6, 30, 15, "#2a1244")
    cv.rect(173, 7, 28, 13, "#150826")
    cv.rect(172, 6, 30, 1, "#7a3dc0")
    cv.rect(172, 20, 30, 1, "#7a3dc0")
    cv.rect(172, 6, 1, 15, "#7a3dc0")
    cv.rect(201, 6, 1, 15, "#7a3dc0")
    cv.rect(175, 9, 14, 1, WHITE)
    cv.rect(175, 12, 20, 1, "#9aa0b4")
    cv.rect(175, 15, 11, 1, "#9aa0b4")
    cv.rect(175, 17, 16, 1, acc)
    for k, w in enumerate([1, 2, 3, 4, 5, 6, 3, 3, 2]):  # curseur
        cv.rect(162, 18 + k, w + 1, 1, DARK)
        cv.rect(162, 18 + k, w, 1, WHITE)
    cv.rect(164, 25, 2, 4, DARK)
    cv.rect(164, 25, 1, 3, WHITE)


def astro(cv, x, base, suit, h=6):
    cv.rect(x - 1, base - h - 3, 1, h, GREY_D)  # sac
    cv.rect(x, base - h, 5, h - 1, suit)
    cv.rect(x, base - 1, 2, 1, GREY_D)
    cv.rect(x + 3, base - 1, 2, 1, GREY_D)
    cv.disc(x + 2.5, base - h - 2, 3.2, "#e8eaf0")
    cv.rect(x + 2, base - h - 3, 4, 3, "#1a5a6a")
    cv.px(x + 4, base - h - 3, CYAN)


def motif_equipe(cv, acc):
    for x in range(138, 204, 3):  # zone protégée en pointillés
        cv.px(x, 4, acc, 200)
        cv.px(x, 30, acc, 200)
    for y in range(4, 31, 3):
        cv.px(138, y, acc, 200)
        cv.px(203, y, acc, 200)
    cv.rect(167, 6, 7, 24, acc, 45)
    cv.disc(170, 8, 3, acc, 160)
    astro(cv, 147, 30, "#e07a3a", 9)
    astro(cv, 167, 30, "#e8eaf0", 11)
    astro(cv, 187, 30, "#3aa8c8", 9)
    for (x0, y0), (x1, y1) in [((152, 18), (166, 15)), ((173, 15), (189, 18))]:
        n = 8
        for i in range(n + 1):
            if i % 2 == 0:
                cv.px(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, acc)


def motif_jauge(cv, acc):
    cx, cy, r = 166, 28, 21
    cols = ["#4fa05a", "#9be37a", "#d6e86a", "#ffd866", "#ffa23a", "#e0502a"]
    for y in range(cy - r, cy + 1):
        for x in range(cx - r, cx + r + 1):
            d = math.hypot(x - cx, y - cy)
            if r - 3.2 < d <= r:
                a = math.atan2(cy - y, x - cx)  # pi (gauche) -> 0 (droite)
                k = min(5, int((math.pi - a) / math.pi * 6))
                cv.px(x, y, cols[k])
    for k in range(13):
        a = math.pi - k * math.pi / 12
        cv.px(cx + (r - 5) * math.cos(a), cy - (r - 5) * math.sin(a), WHITE)
    ang = math.radians(35)
    cv.line(cx, cy, cx + (r - 6) * math.cos(ang), cy - (r - 6) * math.sin(ang), WHITE, 0.9)
    cv.disc(cx, cy, 3, GREY_L)
    cv.disc(cx, cy, 1.4, "#e0502a")
    for k, h in enumerate([5, 8, 11, 15, 19]):
        cv.rect(193 + k * 3, GROUND - h, 2, h, "#9be37a")
        cv.px(193 + k * 3, GROUND - h, "#e0ffd0")
    cv.line(137, 8, 143, 8, acc)
    cv.line(138, 11, 146, 11, acc, 0, 140)


def motif_pile(cv, acc):
    books = [("#8b5cf6", 148, 5, 44), ("#2a8f86", 152, 5, 40), ("#c7743a", 146, 5, 46), ("#5a6a82", 150, 5, 42)]
    y = GROUND
    for k, (col, x, h, w) in enumerate(books):
        y -= h
        cv.rect(x, y, w, h - 1, col)
        cv.rect(x, y, w, 1, lerp(col, "#ffffff", 0.3))
        cv.rect(x + w - 4, y + 1, 4, h - 3, "#efe6d0")
        cv.rect(x + 3, y + 1, 1, h - 3, lerp(col, "#ffffff", 0.35))
        cv.rect(x + 7, y + 1, 1, h - 3, lerp(col, "#ffffff", 0.35))
        cv.rect(x + 14, y + 2, 10 + (k % 2) * 4, 2, "#ffd866")
    gear(cv, 172, y - 5, 6.5, 4.8, 8, "#7f8ba0", 2.0, 0.2, edge="#a9b4c8")
    cv.disc(188, y - 3, 2.2, CYAN)
    cv.rect(186, y - 1, 5, 1, CYAN_D)


def motif_memoire(cv, acc):
    cv.bitmap(common.text_bitmap("8 GO"), 160, 0, acc, DARK)
    cv.rect(138, 14, 66, 12, "#1f7a4a")
    cv.rect(138, 14, 66, 1, "#3aa86a")
    cv.rect(138, 25, 66, 1, "#14502f")
    for x in (144, 156, 172, 184):
        cv.rect(x, 16, 9, 7, "#14181f")
        cv.rect(x, 16, 9, 1, "#3a4258")
        cv.rect(x + 1, 18, 3, 1, "#9aa0b4")
        cv.rect(x + 1, 20, 5, 1, "#6a7288")
    cv.rect(166, 16, 3, 7, "#14181f")
    for x in range(139, 203, 2):
        if not 168 <= x <= 171:
            cv.rect(x, 26, 1, 3, "#e0b030")
    cv.rect(168, 26, 4, 3, "#1a2030")
    cv.rect(140, 17, 2, 2, "#d9332a")
    cv.rect(198, 17, 2, 2, "#d9332a")


def motif_bulles(cv, acc):
    cv.rrect(146, 6, 24, 12, WHITE)
    cv.poly([(151, 17), (151, 22), (157, 17)], WHITE)
    for k in range(3):
        cv.rect(152 + k * 5, 11, 2, 2, DARK)
    cv.rrect(172, 13, 28, 12, acc)
    cv.poly([(194, 24), (197, 29), (190, 24)], acc)
    cv.rect(176, 17, 18, 1, DARK)
    cv.rect(176, 20, 12, 1, DARK)
    for rows, x, y in [(["..#.#..", ".#######", ".#######", "..#####.", "...###..", "....#...."], 188, 3)]:
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == "#":
                    cv.px(x + i, y + j, "#e0502a")
    cv.px(190, 5, "#ff9a7a")
    for x, y in [(142, 14), (204, 14), (160, 26), (178, 3)]:
        cv.px(x, y, WHITE)


MOTIFS = {k[6:]: v for k, v in globals().items() if k.startswith("motif_")}


# ---------------------------------------------------------------- bannière
def build(key, n_mods):
    sec = next(s for s in SECTIONS if s[0] == key)
    _, en, fr, motif, theme, with_count = sec
    seed = sum(map(ord, key))
    cv = Canvas()
    accent = background(cv, theme, seed % 17 + 1)
    MOTIFS[motif](cv, accent)
    foreground(cv, accent, seed)
    title = common.text_bitmap(en)
    assert title.shape[1] <= 121, (key, title.shape)
    cv.bitmap(title, 7, 10, WHITE, DARK)
    sous = text_small(fr)
    assert sous.shape[1] <= 118, (key, sous.shape)  # reste à gauche du motif
    cv.bitmap(sous, 7, 23, accent, DARK)
    if with_count:
        lab = text_small(f"{n_mods} MODS")
        w = lab.shape[1]
        cv.rrect(7, 1, w + 2, 7, accent)
        cv.bitmap(lab, 8, 0, DARK)
    return cv.img


def render(key, img, out_dir):
    WORK.mkdir(parents=True, exist_ok=True)
    common.TMP = WORK
    svg = WORK / f"{key}.svg"
    svg.write_text(common.svg_doc(GW * CELL, GH * CELL, common.grid_to_svg_paths(img, CELL)), encoding="utf-8")
    raw = WORK / f"{key}-raw.png"
    common.render_svg_png(svg, raw, GW * CELL, GH * CELL)
    dst = out_dir / f"{key}.png"
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", str(raw), "-filter_complex",
                    "[0:v]split[a][b];[a]palettegen=max_colors=256[p];[b][p]paletteuse=dither=none", str(dst)], check=True)
    return dst


def planche(paths, dst):
    """Planche de contrôle : toutes les bannières empilées, séparées de 12 px, via ffmpeg."""
    n = len(paths)
    args = ["ffmpeg", "-y", "-v", "error"]
    for p in paths:
        args += ["-i", str(p)]
    pad = []
    for i in range(n):
        pad.append(f"[{i}:v]pad=iw:ih+12:0:0:color=0x20242e[v{i}]")
    cat = "".join(f"[v{i}]" for i in range(n)) + f"vstack=inputs={n}[o]"
    args += ["-filter_complex", ";".join(pad) + ";" + cat, "-map", "[o]", str(dst)]
    dst.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(args, check=True)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("sections", nargs="*")
    ap.add_argument("--sortie", default=str(OUT))
    ap.add_argument("--planche", action="store_true")
    ap.add_argument("--planche-sortie", default=str(ROOT / ".maquettes" / "2026-12-02-description-categories" / "planche-v2.png"))
    a = ap.parse_args()
    lock = json.loads(LOCK.read_text(encoding="utf-8"))["mods"]
    cnt = counts(lock)
    out = Path(a.sortie)
    out.mkdir(parents=True, exist_ok=True)
    keys = a.sections or [s[0] for s in SECTIONS]
    paths = []
    for k in keys:
        p = render(k, build(k, cnt[k]), out)
        paths.append(p)
        print(k, cnt[k], p)
    if a.planche:
        planche(paths, Path(a.planche_sortie))
        print("planche", a.planche_sortie)


if __name__ == "__main__":
    main()
