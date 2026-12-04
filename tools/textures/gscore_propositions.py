#!/usr/bin/env python3
"""Propositions de textures gscore (maquettes, rien n'est appliqué au pack).

Dessins 100 % originaux (aucune texture de mod copiée ni recolorée). Chaque proposition est une fonction qui
renvoie une image RGBA 16x16 ; les grilles de caractères suivent le format de gen_galactic.py (« . » transparent,
contour sombre ajouté automatiquement, lumière en haut à gauche).

Trois propositions pour les spores de spiruline (SPORES_A, SPORES_B, SPORES_C), une proposition par texture faible
pour les autres (AUTRES). Les blocs en cutout (verre) n'utilisent que des alphas 0 ou 255.

Écriture des PNG prêts à copier et de la planche : python tools/textures/gscore_maquettes.py
"""
from __future__ import annotations

import math
import random

from PIL import Image

T = 16
CONTOUR = (28, 28, 32, 255)
VOISINS = ((1, 0), (-1, 0), (0, 1), (0, -1))


def _rgba(c):
    return (*c, 255) if len(c) == 3 else tuple(c)


def grille(palette: dict, rows: list[str], outline: bool = True, flottants: str = "") -> Image.Image:
    """Image 16x16 depuis une grille. `flottants` : caractères sans contour (grains en suspension)."""
    pal = {k: _rgba(v) for k, v in palette.items()}
    assert len(rows) == T, f"{len(rows)} lignes"
    for y, r in enumerate(rows):
        assert len(r) == T, f"ligne {y} : {len(r)} caractères : {r!r}"
        for ch in r:
            assert ch == "." or ch in pal, f"ligne {y} : {ch!r} absent de la palette"

    def occupe(x, y):
        return 0 <= x < T and 0 <= y < T and rows[y][x] != "." and rows[y][x] not in flottants

    img = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    for y in range(T):
        for x in range(T):
            ch = rows[y][x]
            if ch != ".":
                img.putpixel((x, y), pal[ch])
            elif outline and any(occupe(x + dx, y + dy) for dx, dy in VOISINS):
                img.putpixel((x, y), CONTOUR)
    return img


def contourer(img: Image.Image, ignorer: set | None = None) -> Image.Image:
    """Ajoute le contour sombre autour des pixels opaques d'une image déjà colorée."""
    out = img.copy()
    px = img.load()
    ignorer = ignorer or set()
    for y in range(T):
        for x in range(T):
            if px[x, y][3] == 0 and any(
                0 <= x + dx < T and 0 <= y + dy < T and px[x + dx, y + dy][3] > 0 and (x + dx, y + dy) not in ignorer
                for dx, dy in VOISINS
            ):
                out.putpixel((x, y), CONTOUR)
    return out


# ---------------------------------------------------------------------------
# Spores de spiruline : trois directions
# ---------------------------------------------------------------------------

# A : Sachet cousu. Le plus proche de l'actuel (sac de toile), mais avec du volume, un cordon noué,
# une pièce cousue et une déchirure d'où la poudre verte s'échappe : plus de points alignés.
def spores_a() -> Image.Image:
    return grille(
        {
            "H": (236, 226, 198),  # toile éclairée
            "T": (206, 194, 160),  # toile
            "t": (160, 146, 116),  # toile dans l'ombre
            "d": (112, 98, 78),    # pli et couture
            "C": (150, 98, 52),    # cordon
            "c": (96, 62, 34),     # cordon dans l'ombre
            "P": (184, 150, 98),   # pièce
            "G": (178, 246, 122),  # spore claire
            "g": (88, 196, 84),    # spore
            "s": (38, 118, 62),    # spore sombre
        },
        [
            "................",
            ".......gG.......",
            "......gGGGg.....",
            "....HHTgGsTTt...",
            "....HTTTssTTt...",
            ".....tTTTTTt....",
            "....CCCCCCCCCc..",
            ".....cCc..cC....",
            "...HHTTTTTTTTt..",
            "..HHTTTTTTTTTTt.",
            "..HTdPdPTTTTTTt.",
            "..HTPPPPTTTTgGt.",
            "..HTPPPPTTTTgsGg",
            "..HTdPdPTTTGsgt.",
            "...HTTTTTTTgGt..",
            "....tttttttts...",
        ],
        flottants="",
    )


# B : Fiole. Tube de verre bouché de liège, collerette en laiton, poudre verte qui scintille.
def spores_b() -> Image.Image:
    return grille(
        {
            "K": (188, 138, 86),   # liège
            "k": (130, 90, 54),    # liège dans l'ombre
            "Y": (226, 188, 84),   # laiton
            "y": (150, 110, 40),   # laiton dans l'ombre
            "W": (240, 252, 250),  # reflet du verre
            "e": (150, 196, 200),  # verre, intérieur vide
            "b": (96, 140, 150),   # verre dans l'ombre
            "G": (184, 250, 128),  # spore claire
            "g": (92, 204, 86),    # spore
            "s": (40, 126, 66),    # spore sombre
        },
        [
            "................",
            ".....KKKKk......",
            ".....KkKKk......",
            ".....KKKkk......",
            "....YYYYYYy.....",
            "....WeeeeeB.....".replace("B", "b"),
            "....WeeGeeb.....",
            "....WeeeeGb.....",
            "....WgGggGb.....",
            "....WGgsgsb.....",
            "....WgsgGgb.....",
            "....WsgsgGb.....",
            "....WgsgssB.....".replace("B", "b"),
            "....WbbbbbB.....".replace("B", "b"),
            "................",
            "................",
        ],
    )


# C : Vesse-de-loup. Champignon rond et pâle à pustules, dont l'orifice libère un nuage de spores vertes lumineuses.
def spores_c() -> Image.Image:
    img = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    chair = [(232, 236, 220), (190, 202, 186), (140, 156, 148), (92, 108, 108)]   # éclairé, moyen, ombre, ombre profonde
    glow = [(204, 255, 142), (108, 218, 92), (48, 136, 72)]
    cx, cy, rx, ry = 7.5, 9.6, 5.7, 4.5
    for y in range(T):
        for x in range(T):
            ex, ey = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
            if ex * ex + ey * ey > 1.0:
                continue
            lum = -0.62 * ex - 0.78 * ey     # lumière en haut à gauche
            i = 0 if lum > 0.42 else (1 if lum > -0.05 else (2 if lum > -0.62 else 3))
            img.putpixel((x, y), (*chair[i], 255))
    for (x, y) in ((4, 9), (6, 12), (10, 8), (9, 12), (11, 11), (5, 11), (8, 10)):   # pustules
        if img.getpixel((x, y))[3]:
            img.putpixel((x, y), (*chair[3], 255))
    for (x, y, c) in ((6, 14, 3), (7, 14, 3), (8, 14, 3), (9, 14, 3), (6, 13, 2), (7, 13, 2), (8, 13, 3), (9, 13, 3)):   # pied
        img.putpixel((x, y), (*chair[c], 255))
    # orifice : bord sombre, coeur lumineux
    for (x, y, c) in ((5, 6, glow[2]), (6, 5, glow[2]), (7, 5, glow[1]), (8, 5, glow[1]), (9, 5, glow[2]), (10, 6, glow[2]),
                      (6, 6, glow[1]), (7, 6, glow[0]), (8, 6, glow[0]), (9, 6, glow[1]), (7, 7, glow[2]), (8, 7, glow[2])):
        img.putpixel((x, y), (*c, 255))
    img = contourer(img)
    # nuage de spores (sans contour), plus dense près de l'orifice
    for (x, y, c) in ((7, 4, glow[0]), (8, 4, glow[1]), (6, 4, glow[1]), (9, 4, glow[0]), (7, 3, glow[1]), (8, 3, glow[0]),
                      (6, 2, glow[0]), (9, 2, glow[1]), (7, 1, glow[1]), (10, 1, glow[0]), (5, 1, glow[1]), (11, 3, glow[1]),
                      (4, 3, glow[0]), (12, 5, glow[2]), (3, 5, glow[1]), (8, 0, glow[1]), (13, 2, glow[2]), (5, 4, glow[2])):
        if img.getpixel((x, y))[3] == 0:
            img.putpixel((x, y), (*c, 255))
    return img


SPORES = {"a": spores_a, "b": spores_b, "c": spores_c}

# ---------------------------------------------------------------------------
# Autres textures faibles : une proposition chacune
# ---------------------------------------------------------------------------


def spirulina_mat() -> Image.Image:
    """Tapis de spiruline : galette épaisse vue de dessus, filaments en diagonale, tranche sombre, éclats humides."""
    rnd = random.Random(7)
    vert = [(150, 214, 118), (96, 176, 92), (60, 134, 74), (36, 92, 58)]
    tranche = [(46, 108, 62), (30, 78, 48), (20, 52, 34)]
    img = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    # silhouette de la face supérieure : coins arrondis, bord légèrement ondulé
    for y in range(2, 12):
        for x in range(1, 15):
            coin = (x in (1, 14)) + (y in (2, 11))
            if coin == 2:
                continue
            if y == 2 and x in (2, 13) and rnd.random() < 0.6:
                continue
            # filaments : bandes diagonales de 2 pixels de large, qui se brisent au hasard
            b = (x + y) % 6
            ton = (1, 1, 0, 1, 2, 3)[b]
            if rnd.random() < 0.10:
                ton = max(0, ton - 1)
            if rnd.random() < 0.06:
                ton = min(3, ton + 1)
            # lumière en haut à gauche : le bord haut et gauche s'éclaircit
            if y == 3 or x == 2:
                ton = max(0, ton - 1)
            if y == 11 or x == 14:
                ton = min(3, ton + 1)
            img.putpixel((x, y), (*vert[ton], 255))
    # tranche avant
    for y in (12, 13):
        for x in range(2, 14):
            ton = 0 if y == 12 else 1
            if (x * 3 + y) % 5 == 0:
                ton = min(2, ton + 1)
            img.putpixel((x, y), (*tranche[ton], 255))
    # gouttes et éclats humides
    for (x, y) in ((4, 4), (9, 6), (11, 9), (6, 9)):
        img.putpixel((x, y), (214, 250, 190, 255))
    for (x, y) in ((4, 5), (9, 7)):
        img.putpixel((x, y), (150, 214, 118, 255))
    return contourer(img)


def spirulina() -> Image.Image:
    """Spiruline : tresse d'algues torsadée en S, rayures obliques de la torsion, effilochée aux deux bouts."""
    img = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    tons = [(196, 246, 148), (112, 202, 100), (58, 150, 78), (36, 104, 60)]
    n = 240
    ligne = []
    for k in range(n + 1):
        s = k / n
        ligne.append((s, 3.2 + 9.4 * s + 1.7 * math.sin(2 * math.pi * s), 13.0 - 10.6 * s))
    for y in range(T):
        for x in range(T):
            px_, py_ = x + 0.5, y + 0.5
            d, so = min(((math.hypot(px_ - lx, py_ - ly), s) for (s, lx, ly) in ligne), key=lambda t: t[0])
            if d > 1.75 or so in (0.0, 1.0) and d > 1.1:
                continue
            side = (px_ - (3.2 + 9.4 * so + 1.7 * math.sin(2 * math.pi * so))) + (py_ - (13.0 - 10.6 * so))
            torsion = int(so * 11.0 + (px_ + py_) * 0.18) % 2          # rayures de la torsade
            base = 1 if torsion else 2
            if side < -0.9:
                base -= 1                                              # côté éclairé
            elif side > 0.9:
                base += 1
            img.putpixel((x, y), (*tons[max(0, min(3, base))], 255))
    # extrémités effilochées
    for (x, y, c) in ((11, 2, 1), (12, 1, 0), (13, 3, 2), (3, 14, 2), (2, 13, 1), (5, 14, 3)):
        img.putpixel((x, y), (*tons[c], 255))
    return contourer(img)


def nutrient_bar() -> Image.Image:
    """Barre nutritive : en diagonale, emballage d'alu à bande orange déchiré d'un côté, barre verte à graines."""
    rnd = random.Random(11)
    img = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    alu = [(232, 234, 238), (190, 194, 202), (136, 142, 154)]
    orange = [(238, 144, 56), (178, 88, 32)]
    barre = [(150, 170, 92), (110, 130, 62), (72, 90, 44)]
    graine = (210, 214, 150)
    L, H = 6.7, 2.55
    for y in range(T):
        for x in range(T):
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            u = (dx - dy) / math.sqrt(2)     # le long de la barre : négatif en bas à gauche
            v = (dx + dy) / math.sqrt(2)     # perpendiculaire : négatif en haut à gauche
            if abs(u) > L or abs(v) > H:
                continue
            dechire = -0.4 + 0.9 * ((int(round(v * 1.2)) % 2) - 0.5)
            if u < dechire:
                c = alu[0] if v < -1.0 else (alu[1] if v < 1.2 else alu[2])
                if -4.9 < u < -3.4:
                    c = orange[0] if v < 1.0 else orange[1]
                if u < -L + 1.0 and abs(v) < 2.1 and int(round(v)) % 2 == 0:
                    c = alu[2]                 # sertissage
            else:
                c = barre[0] if v < -1.0 else (barre[1] if v < 1.2 else barre[2])
                if rnd.random() < 0.16:
                    c = graine
                if u > L - 1.2:
                    c = barre[0] if v < 0.8 else barre[1]   # tranche coupée, plus claire
            img.putpixel((x, y), (*c, 255))
    return contourer(img)


def survival_ration() -> Image.Image:
    """Ration de survie : boîte cylindrique debout, couvercle à anneau, bande orange et étiquette crème."""
    return grille(
        {
            "H": (232, 236, 238),  # reflet
            "M": (178, 184, 190),  # acier
            "m": (130, 138, 148),  # acier dans l'ombre
            "D": (84, 92, 104),    # acier sombre
            "O": (238, 134, 48),   # bande orange
            "o": (168, 82, 28),    # orange sombre
            "L": (244, 236, 214),  # étiquette
            "l": (190, 176, 148),  # étiquette dans l'ombre
            "r": (110, 116, 126),  # anneau d'ouverture
        },
        [
            "................",
            "....DDDDDDDD....",
            "...DHHHHHHHMD...",
            "..DHHMMMMMMMmD..",
            "..DMMMrrrrMmmD..",
            "..DDMMrMMrMmDD..",
            "...HMMMMMMMmD...",
            "...HOOOOOOOoD...",
            "...HOLLLLLLoD...",
            "...HOLllllLoD...",
            "...HOOOOOOOoD...",
            "...HMMMMMMMmD...",
            "...HMMMMMMmmD...",
            "....DmmmmmmD....",
            "................",
            "................",
        ],
    )


# ---------------------------------------------------------------------------
# Blocs
# ---------------------------------------------------------------------------


def regolith_glass() -> Image.Image:
    """Verre de régolithe : cadre biseauté en alliage clair, rivets de coin, reflets nets. Alphas 0 ou 255 (cutout)."""
    pal = {
        "F": (214, 206, 188),  # cadre éclairé
        "f": (166, 158, 142),  # cadre
        "D": (104, 98, 88),    # cadre dans l'ombre
        "R": (244, 240, 226),  # rivet
        "W": (246, 250, 250),  # reflet vif
        "g": (186, 208, 210),  # reflet doux
        "i": (150, 168, 172),  # ombre intérieure
    }
    rows = [
        "FFFFFFFFFFFFFFFF",
        "FfffffffffffffDD",
        "FfgggggggggggiDD".replace("g", "g"),
        "FfgR.........RDD",
        "Ffg...........DD",
        "Ffg....W......DD",
        "Ff....W.......DD",
        "Ff...W........DD",
        "Ff............DD",
        "Ff.........W..DD",
        "Ff........W...DD",
        "Ff.......gg...DD",
        "Ff.............D",
        "FfgR.........RDD",
        "FDDDDDDDDDDDDDDD",
        "DDDDDDDDDDDDDDDD",
    ]
    return grille(pal, rows, outline=False)


def hull_plating() -> Image.Image:
    """Blindage de la Méridienne : panneau biseauté, chevrons sur la bande orange, rivets, brûlures et éclats de peinture."""
    pal = {
        "E": (96, 94, 92),     # joint
        "W": (232, 230, 220),  # tôle
        "w": (206, 204, 194),  # tôle un peu sombre
        "r": (250, 248, 240),  # biseau éclairé
        "s": (168, 166, 158),  # biseau dans l'ombre
        "x": (120, 118, 112),  # rivet
        "O": (230, 124, 44),   # bande orange
        "o": (170, 84, 28),    # chevron et bas de bande
        "B": (74, 70, 66),     # brûlure
        "b": (128, 122, 114),  # suie
        "c": (190, 188, 180),  # éclat de peinture
    }
    rows = [
        "EEEEEEEEEEEEEEEE",
        "ErrrrrrrrrrrrrsE",
        "ErWWWWWWWWWWWWsE",
        "ErWxrWWWWWWxrWsE",
        "ErWWWWWWWWWWWWsE",
        "ErWWWWWWWWWWWWsE",
        "",
        "",
        "",
        "ErooooooooooooEE".replace("EE", "sE"),
        "ErWWWWWWWWWWwwsE",
        "ErWWWWWWWWwwbbsE",
        "ErWxrWWWWwwbBbsE",
        "ErWWWWWwwwbBBbsE",
        "EsssssssssbbbssE",
        "EEEEEEEEEEEEEEEE",
    ]
    for y in (6, 7, 8):   # bande à chevrons : rayures obliques de deux pixels, décalées d'une ligne à l'autre
        rows[y] = "Er" + "".join("o" if ((x - y) // 3) % 2 else "O" for x in range(2, 14)) + "sE"
    img = grille(pal, rows, outline=False)
    # éclats de peinture sur la bande (le métal gris apparaît)
    for (x, y) in ((11, 7), (12, 7), (4, 8)):
        img.putpixel((x, y), _rgba(pal["c"]))
    return img


def _bruit_tuilable(seed: int, taille: int, maille: int) -> list[list[float]]:
    """Bruit de valeurs lissé qui se raccorde sur les bords (tuilable)."""
    rnd = random.Random(seed)
    g = [[rnd.random() for _ in range(maille)] for _ in range(maille)]
    out = []
    for y in range(taille):
        fy = y * maille / taille
        y0 = int(fy) % maille
        y1 = (y0 + 1) % maille
        ty = fy - int(fy)
        ty = ty * ty * (3 - 2 * ty)
        ligne = []
        for x in range(taille):
            fx = x * maille / taille
            x0 = int(fx) % maille
            x1 = (x0 + 1) % maille
            tx = fx - int(fx)
            tx = tx * tx * (3 - 2 * tx)
            a = g[y0][x0] * (1 - tx) + g[y0][x1] * tx
            b = g[y1][x0] * (1 - tx) + g[y1][x1] * tx
            ligne.append(a * (1 - ty) + b * ty)
        out.append(ligne)
    return out


def regolith() -> Image.Image:
    """Régolithe : poussière fine en plaques de quatre tons, petits cailloux ombrés, grains clairs. Tuilable."""
    tons = [(124, 122, 120), (142, 140, 138), (160, 158, 154), (176, 174, 168)]
    n = _bruit_tuilable(21, T, 4)
    n2 = _bruit_tuilable(22, T, 8)
    rnd = random.Random(5)
    img = Image.new("RGBA", (T, T))
    for y in range(T):
        for x in range(T):
            v = 0.7 * n[y][x] + 0.3 * n2[y][x]
            i = 0 if v < 0.38 else (1 if v < 0.5 else (2 if v < 0.62 else 3))
            img.putpixel((x, y), (*tons[i], 255))
    # grains clairs et sombres isolés
    for _ in range(14):
        x, y = rnd.randrange(T), rnd.randrange(T)
        img.putpixel((x, y), (*tons[3], 255) if rnd.random() < 0.5 else (*tons[0], 255))
    # cailloux : deux pixels sombres avec un reflet au-dessus
    for (x, y) in ((3, 4), (11, 2), (8, 10), (13, 13), (2, 12)):
        img.putpixel((x, y), (92, 90, 90, 255))
        img.putpixel(((x + 1) % T, y), (80, 78, 80, 255))
        img.putpixel((x, (y - 1) % T), (196, 194, 188, 255))
    return img


def regolith_stone() -> Image.Image:
    """Pierre de régolithe : strates horizontales de tons froids, joints sombres décalés, fissures fines. Tuilable."""
    tons = [(92, 98, 110), (108, 114, 126), (124, 130, 142), (140, 146, 158)]
    joint = (60, 64, 74)
    rnd = random.Random(33)
    img = Image.new("RGBA", (T, T))
    bandes = [(0, 4), (4, 7), (7, 12), (12, 16)]   # strates
    base = [1, 2, 0, 2]
    for (y0, y1), b in zip(bandes, base):
        for y in range(y0, y1):
            for x in range(T):
                i = b
                r = rnd.random()
                if r < 0.18:
                    i = min(3, i + 1)
                elif r < 0.34:
                    i = max(0, i - 1)
                if y == y0:
                    i = max(0, i - 1)    # dessus de strate sombre : joint doux
                if y == y1 - 1:
                    i = min(3, i + 1)    # bas de strate éclairé
                img.putpixel((x, y), (*tons[i], 255))
        for x in range(T):
            img.putpixel((x, y0), (*joint, 255) if rnd.random() < 0.7 else (*tons[0], 255))
    # fissures verticales courtes à cheval sur deux strates
    for (x, y, h) in ((5, 1, 3), (11, 8, 3), (2, 9, 2)):
        for k in range(h):
            img.putpixel((x + (k % 2), y + k), (*joint, 255))
    return img


def lanterne_verre(allumee: bool) -> Image.Image:
    """Verre de lanterne stellaire : anneaux losanges en aplats, croix de scintillement, bordure sombre."""
    if allumee:
        cercles = [(255, 255, 246), (206, 252, 255), (116, 226, 244), (52, 176, 212), (30, 120, 160)]
        bord, coin = (22, 78, 112), (96, 200, 224)
        croix = (232, 254, 255)
    else:
        cercles = [(70, 104, 118), (46, 78, 94), (36, 62, 78), (28, 50, 66), (22, 40, 54)]
        bord, coin = (14, 28, 40), (40, 70, 88)
        croix = (54, 88, 104)
    img = Image.new("RGBA", (T, T))
    for y in range(T):
        for x in range(T):
            d = abs(x - 7.5) + abs(y - 7.5)     # distance losange
            i = 0 if d < 1.6 else (1 if d < 4.2 else (2 if d < 7.0 else (3 if d < 10.0 else 4)))
            img.putpixel((x, y), (*cercles[i], 255))
    if allumee:
        for k in range(2, 14):
            if abs(k - 7.5) > 2:
                for (x, y) in ((k, 7), (k, 8), (7, k), (8, k)):
                    img.putpixel((x, y), (*croix, 255))
        # la croix s'éteint vers les bords
        for (x, y) in ((2, 7), (2, 8), (13, 7), (13, 8), (7, 2), (8, 2), (7, 13), (8, 13)):
            img.putpixel((x, y), (*cercles[2], 255))
    for k in range(T):
        for (x, y) in ((k, 0), (k, 15), (0, k), (15, k)):
            img.putpixel((x, y), (*bord, 255))
    for (x, y) in ((0, 0), (15, 0), (0, 15), (15, 15)):
        img.putpixel((x, y), (*coin, 255))
    return img


# nom -> (genre, fonction, remplace, note). `genre` : item ou block.
AUTRES = {
    "spirulina_mat": ("item", spirulina_mat, "item/spirulina_mat.png"),
    "spirulina": ("item", spirulina, "item/spirulina.png"),
    "nutrient_bar": ("item", nutrient_bar, "item/nutrient_bar.png"),
    "survival_ration": ("item", survival_ration, "item/survival_ration.png"),
    "regolith_glass": ("block", regolith_glass, "block/regolith_glass.png"),
    "hull_plating": ("block", hull_plating, "block/hull_plating.png"),
    "regolith": ("block", regolith, "block/regolith.png (mod compagnon)"),
    "regolith_stone": ("block", regolith_stone, "block/regolith_stone.png (mod compagnon)"),
    "stellar_lantern_glass_on": ("block", lambda: lanterne_verre(True), "block/stellar_lantern_glass_on.png (mod compagnon)"),
    "stellar_lantern_glass_off": ("block", lambda: lanterne_verre(False), "block/stellar_lantern_glass_off.png (mod compagnon)"),
}
