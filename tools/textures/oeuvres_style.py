"""Textures des grandes oeuvres et de leurs segments, dans le meme style que les composants d'ere (ae2_style.py).

Les oeuvres (une par ere) sont des monuments : cadre octogonal dore, fond bleu nuit, emblème de l'ere au centre.
Les segments sont des pieces plus simples, sans cadre, de la couleur de leur ere.
Tout est dessine en code (rien n'est copie). Lumiere en haut a gauche, contour integre, 16x16.

Chaque fonction publique renvoie une image RGBA 16x16.
"""
from __future__ import annotations

import math

from PIL import Image

from ae2_style import (AMBRE_ACCENT, BRONZE, CYAN, CYAN_ACCENT, FORET, METAL, NAVY, OR, ROUGE_ACCENT, VERT_ACCENT, VIOLET,
                       Toile, cases, disque, octogone, solide)

ORANGE = [(40, 18, 10), (90, 40, 18), (150, 70, 26), (210, 110, 40), (244, 160, 70), (255, 206, 130), (255, 240, 200)]
GLACE = [(14, 40, 70), (40, 96, 150), (90, 160, 205), (150, 210, 238), (200, 238, 252), (232, 250, 255), (255, 255, 255)]
VERT = [(10, 30, 18), (22, 62, 36), (40, 104, 56), (70, 150, 80), (118, 196, 112), (176, 236, 150), (226, 255, 200)]


def _cadre(rampe: list = OR, fond: list = NAVY, graine: int = 1) -> Toile:
    """Cadre de monument : octogone dore, anneau sombre, fond bleu nuit."""
    t = Toile()
    solide(t, octogone(8, 8, 6.6, 3.0), rampe, bruit=14, graine=graine)
    for (x, y) in disque(8, 8, 4.95):
        t.poser(x, y, rampe[0])
    for (x, y) in disque(8, 8, 4.1):
        t.poser(x, y, fond[1])
    for (x, y) in disque(8, 8, 4.1):          # biseau interieur : ombre en haut a gauche, reflet en bas a droite
        if (x + 0.5 - 8) + (y + 0.5 - 8) < -4.6:
            t.poser(x, y, fond[0])
        elif (x + 0.5 - 8) + (y + 0.5 - 8) > 4.6:
            t.poser(x, y, fond[3])
    return t


def _rect(t: Toile, x0: int, y0: int, x1: int, y1: int, c) -> None:
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            t.poser(x, y, c)


# ---------------------------------------------------------------------------
# Les sept oeuvres
# ---------------------------------------------------------------------------

def cuve_glacee() -> Image.Image:
    """Ere 0 : un reservoir de glace, givre sur le dessus."""
    t = _cadre()
    _rect(t, 6, 6, 10, 11, GLACE[2])
    _rect(t, 6, 6, 6, 11, GLACE[4])            # reflet gauche
    _rect(t, 10, 6, 10, 11, GLACE[1])          # ombre droite
    _rect(t, 6, 8, 10, 8, GLACE[0])            # cerclage
    _rect(t, 6, 11, 10, 11, GLACE[0])
    _rect(t, 7, 6, 9, 6, GLACE[5])             # dessus givre
    for (x, y) in ((6, 5), (8, 4), (9, 5), (7, 5)):
        t.poser(x, y, GLACE[5] if (x + y) % 2 == 0 else GLACE[3])
    t.poser(7, 9, GLACE[6])
    t.poser(8, 10, GLACE[3])
    return t.image()


def moulin_atmosphere() -> Image.Image:
    """Ere 1 : une helice a quatre pales sur un moyeu de laiton."""
    t = _cadre()
    pales = ((0, -1), (1, 0), (0, 1), (-1, 0))
    for dx, dy in pales:
        px, py = -dy, dx                        # perpendiculaire : donne l'aspect de moulinet
        for d in (1, 2, 3):
            t.poser(8 + dx * d, 8 + dy * d, CYAN[4] if d < 3 else CYAN[3])
            if d >= 2:
                t.poser(8 + dx * d + px, 8 + dy * d + py, CYAN[2])
        t.poser(8 + dx * 3 + px, 8 + dy * 3 + py, CYAN[1])
    for (x, y) in disque(8, 8, 1.6):
        t.poser(x, y, BRONZE[3])
    t.poser(7, 7, BRONZE[5])
    t.poser(8, 8, BRONZE[1])
    return t.image()


def grande_mine() -> Image.Image:
    """Ere 2 : roue a godets d'excavatrice, dents orangees."""
    t = _cadre()
    for (x, y) in disque(8, 8, 3.7):
        t.poser(x, y, ORANGE[2])
    for (x, y) in disque(8, 8, 2.5):
        t.poser(x, y, ORANGE[0])
    for k in range(8):
        a = math.radians(k * 45 + 22.5)
        t.poser(8 + round(math.cos(a) * 3.4 - 0.5), 8 + round(math.sin(a) * 3.4 - 0.5), ORANGE[5] if k % 2 == 0 else ORANGE[4])
    for dx, dy in ((0, -1), (1, 0), (0, 1), (-1, 0)):     # rayons
        for d in (1, 2):
            t.poser(8 + dx * d - (1 if dx < 0 else 0), 8 + dy * d - (1 if dy < 0 else 0), ORANGE[3])
    for (x, y) in disque(8, 8, 1.2):
        t.poser(x, y, METAL[3])
    t.poser(7, 7, METAL[6])
    return t.image()


def arche_verte() -> Image.Image:
    """Ere 3 : un arc de pierre vegetale, une lueur verte dessous."""
    t = _cadre()
    for y in range(5, 12):
        for x in range(4, 12):
            r = math.hypot(x + 0.5 - 8, y + 0.5 - 10)
            if y <= 10 and 2.2 <= r <= 3.9:
                t.poser(x, y, VERT[4] if (x + y) % 3 else VERT[3])
    _rect(t, 4, 10, 5, 11, VERT[3])
    _rect(t, 10, 10, 11, 11, VERT[2])
    for (x, y) in ((8, 5), (7, 5), (9, 5)):
        t.poser(x, y, VERT[5])
    t.poser(8, 4, VERT_ACCENT[0])               # feuille a la cle de voute
    for (x, y) in ((7, 8), (8, 8), (9, 8), (8, 9), (7, 9), (9, 9), (8, 7)):
        t.poser(x, y, VERT_ACCENT[1] if (x, y) != (8, 8) else VERT_ACCENT[0])
    t.poser(4, 11, VERT[1])
    t.poser(11, 11, VERT[1])
    return t.image()


def centrale_magnetosphere() -> Image.Image:
    """Ere 4 : un aimant en fer a cheval, etincelle jaune au centre."""
    t = _cadre()
    for (x, y) in disque(8, 8.4, 3.9):
        r = math.hypot(x + 0.5 - 8, y + 0.5 - 8.4)
        a = (math.degrees(math.atan2(y + 0.5 - 8.4, x + 0.5 - 8)) + 360) % 360
        if 2.0 <= r <= 3.9 and not (235 <= a <= 305):
            t.poser(x, y, METAL[4] if (x + y) % 2 else METAL[3])
    for (x, y) in ((4, 5), (4, 6), (5, 4)):
        t.poser(x, y, ROUGE_ACCENT[0] if y < 6 else ROUGE_ACCENT[1])
    for (x, y) in ((11, 5), (11, 6), (10, 4)):
        t.poser(x, y, CYAN[3] if y < 6 else CYAN[2])
    for (x, y) in ((8, 8), (7, 8), (9, 8), (8, 7), (8, 9)):
        t.poser(x, y, OR[4] if (x, y) != (8, 8) else OR[6])
    return t.image()


def archive_ouverte() -> Image.Image:
    """Ere 5 : une dalle des Architectes ouverte, glyphes de bronze et lignes cyan."""
    t = _cadre(fond=NAVY)
    _rect(t, 5, 5, 10, 11, BRONZE[1])
    _rect(t, 6, 6, 9, 10, (34, 28, 44))
    for y in (6, 8, 10):
        _rect(t, 6, y, 9, y, CYAN[2] if y != 8 else CYAN[4])
    for (x, y) in ((6, 7), (7, 7), (9, 9), (8, 9)):
        t.poser(x, y, BRONZE[4])
    _rect(t, 5, 5, 10, 5, BRONZE[4])
    _rect(t, 5, 5, 5, 11, BRONZE[3])
    t.poser(10, 11, BRONZE[0])
    # clarte qui s'echappe de la dalle ouverte
    for (x, y) in ((11, 4), (12, 5), (4, 12), (3, 11)):
        t.poser(x, y, CYAN[5])
    return t.image()


def reacteur_coeur() -> Image.Image:
    """Ere 6 : un noyau en trois anneaux dans un cadre violet."""
    t = _cadre(rampe=VIOLET, fond=NAVY, graine=3)
    for (x, y) in disque(8, 8, 3.7):
        t.poser(x, y, ORANGE[3])
    for (x, y) in disque(8, 8, 2.8):
        t.poser(x, y, CYAN[2])
    for (x, y) in disque(8, 8, 1.9):
        t.poser(x, y, CYAN_ACCENT[0])
    for (x, y) in disque(8, 8, 1.0):
        t.poser(x, y, (255, 255, 255))
    for (x, y) in ((5, 5), (10, 5), (5, 10), (10, 10)):
        t.poser(x, y, AMBRE_ACCENT[0])
    t.poser(7, 7, (255, 255, 255))
    return t.image()


# ---------------------------------------------------------------------------
# Les segments
# ---------------------------------------------------------------------------

def creuset_givre() -> Image.Image:
    t = Toile()
    forme = cases(["................", "................", "................", "...###########..", "...###########..", "....#########...",
                   "....#########...", "....#########...", "....#########...", "....#########...", ".....#######....", "................",
                   "................", "................", "................", "................"])
    solide(t, forme, METAL, bruit=10, graine=5)
    _rect(t, 4, 3, 14, 4, GLACE[5])                        # givre sur le bord
    for x in range(4, 15):
        t.poser(x, 4, GLACE[4] if x % 2 else GLACE[5])
    for (x, y) in ((5, 5), (6, 5), (8, 5), (11, 5), (12, 5), (6, 6)):
        t.poser(x, y, GLACE[3])
    for (x, y) in ((9, 7), (10, 8), (7, 8)):
        t.poser(x, y, GLACE[2])
    t.poser(5, 9, METAL[0])
    return t.image()


def _roulement_nu(t: Toile) -> None:
    solide(t, disque(8, 8, 5.0), METAL, bruit=14, graine=7)
    for (x, y) in disque(8, 8, 2.4):
        t.poser(x, y, METAL[0])
    for (x, y) in disque(8, 8, 1.5):
        t.poser(x, y, NAVY[2])
    t.poser(7, 7, METAL[4])


def rotor_incomplet() -> Image.Image:
    t = Toile()
    _roulement_nu(t)
    for (x, y) in ((8, 2), (7, 13), (2, 8), (13, 7)):       # moignons de pales
        t.poser(x, y, METAL[2])
        t.poser(x + (1 if x in (8, 7) else 0), y + (1 if y in (8, 7) else 0), METAL[1])
    return t.image()


def rotor_eolien() -> Image.Image:
    t = Toile()
    solide(t, disque(8, 8, 2.8), METAL, bruit=0, graine=7)
    for dx, dy in ((0, -1), (1, 0), (0, 1), (-1, 0)):
        px, py = -dy, dx
        for d in (3, 4, 5):
            for w in range(0, 3 if d > 3 else 1):
                x, y = 8 + dx * d + px * w - (1 if dx < 0 else 0), 8 + dy * d + py * w - (1 if dy < 0 else 0)
                if 1 <= x <= 14 and 1 <= y <= 14:
                    t.poser(x, y, CYAN[5] if w == 0 else CYAN[3])
        x, y = 8 + dx * 5 + px * 2 - (1 if dx < 0 else 0), 8 + dy * 5 + py * 2 - (1 if dy < 0 else 0)
        if 1 <= x <= 14 and 1 <= y <= 14:
            t.poser(x, y, CYAN[1])
    for (x, y) in disque(8, 8, 1.3):
        t.poser(x, y, BRONZE[3])
    t.poser(7, 7, BRONZE[6])
    return t.image()


def lingot_ysorite() -> Image.Image:
    forme = ["................", "................", "................", "......#########.", ".....##########.", "....###########.",
             "...############.", "..#############.", "..############..", "..###########...", "..##########....", "................",
             "................", "................", "................", "................"]
    t = Toile()
    cs = cases(forme)
    for (x, y) in cs:
        bord = (x, y - 1) not in cs or (x - 1, y) not in cs or (x, y + 1) not in cs or (x + 1, y) not in cs
        t.poser(x, y, ORANGE[0] if bord else (ORANGE[3] if y <= 7 else ORANGE[2]))
        if not bord and y >= 9:
            t.poser(x, y, ORANGE[1])
    for (x, y) in ((8, 4), (9, 4), (10, 4), (7, 5), (6, 6), (5, 7), (4, 8), (10, 5), (11, 5)):
        if t.get(x, y) not in (None, ORANGE[0]):
            t.poser(x, y, ORANGE[5])
    for (x, y) in ((7, 4), (6, 5), (5, 6), (4, 7), (3, 8), (9, 5), (8, 5)):
        if t.get(x, y) not in (None, ORANGE[0]):
            t.poser(x, y, ORANGE[4])
    t.poser(8, 5, ORANGE[6])
    for (x, y) in ((6, 7), (10, 7), (8, 9), (12, 8)):          # veines de nickel dans la masse
        if t.get(x, y) not in (None, ORANGE[0]):
            t.poser(x, y, METAL[5])
    return t.image()


def cle_de_voute() -> Image.Image:
    forme = cases(["................", "................", "...###########..", "...###########..", "....#########...", "....#########...",
                   ".....#######....", ".....#######....", ".....#######....", "......#####.....", "......#####.....", "................",
                   "................", "................", "................", "................"])
    t = Toile()
    solide(t, forme, VERT, bruit=16, graine=9)
    for x in range(3, 14):
        t.poser(x, 2, OR[4] if x % 2 else OR[3])
    for (x, y) in ((7, 5), (8, 5), (9, 5), (8, 4), (8, 6), (7, 6), (9, 6), (8, 7)):
        t.poser(x, y, VERT_ACCENT[1] if (x, y) != (8, 5) else VERT_ACCENT[0])
    t.poser(8, 5, VERT_ACCENT[0])
    t.poser(8, 4, VERT[6])
    return t.image()


def stabilisateur() -> Image.Image:
    t = Toile()
    solide(t, octogone(8, 8, 6.2, 3.4), METAL, bruit=10, graine=11)
    for (x, y) in disque(8, 8, 5.0):
        r = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
        if 2.6 <= r <= 5.0:
            tour = int(((math.degrees(math.atan2(y + 0.5 - 8, x + 0.5 - 8)) + 360) % 360) // 30) % 2
            t.poser(x, y, VIOLET[4] if tour == 0 else VIOLET[2])
            if tour == 0 and x < 8 and y < 8:
                t.poser(x, y, VIOLET[5])
            if tour == 1 and (x > 8 or y > 8):
                t.poser(x, y, VIOLET[1])
    for (x, y) in disque(8, 8, 2.6):
        t.poser(x, y, NAVY[1])
    for (x, y) in disque(8, 8, 1.6):
        t.poser(x, y, OR[4])
    t.poser(7, 7, OR[6])
    return t.image()


def plaque_archive() -> Image.Image:
    t = Toile()
    sombre = [(18, 14, 24), (34, 28, 44), (56, 48, 70), (78, 68, 96), (100, 90, 120), (132, 120, 150), (170, 158, 188)]
    forme = cases(["................", "................", "..############..", "..############..", "..############..", "..############..",
                   "..############..", "..############..", "..############..", "..############..", "..############..", "..############..",
                   "................", "................", "................", "................"])
    solide(t, forme, sombre, bruit=18, graine=13)
    for y in (4, 6, 8, 10):
        for x in range(4, 12):
            t.poser(x, y, CYAN[2] if (x + y) % 3 else CYAN[4])
    for (x, y) in ((4, 5), (5, 5), (10, 7), (11, 7), (5, 9), (6, 9), (9, 11)):
        t.poser(x, y, BRONZE[4])
    t.poser(4, 3, BRONZE[5])
    return t.image()
