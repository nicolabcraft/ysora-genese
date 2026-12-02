"""Composants au style d'Applied Energistics 2 : dessinés en code, rien n'est copié.

Le style visé (observé sur les textures du jar d'AE2, sans reprendre leurs pixels) :
  - puces posées en perspective isométrique : plaque sombre bleu nuit, petits points colorés sur la face,
    broches colorées pendant sous les deux flancs avant, arête avant éclairée ;
  - pièces rondes ou octogonales en métal gris lavande, contour sombre, anneau clair en haut à gauche,
    ombre en bas à droite, noyau coloré lumineux au centre ;
  - cartes : plaque grise à contour sombre, pattes en bas, contacts dorés ou colorés sur le côté droit ;
  - cristaux : grappe de pointes à facettes, tons très sombres à la base et reflets clairs en haut.
Lumière venant du haut à gauche. 16x16, contour intégré (jamais de noir pur), pas d'anticrénelage.

Chaque fonction publique de ce module renvoie une image RGBA 16x16.
"""
from __future__ import annotations

import math
import random

from PIL import Image

Couleur = tuple

# ---------------------------------------------------------------------------
# Rampes de teintes (de la plus sombre à la plus claire)
# ---------------------------------------------------------------------------

METAL = [(65, 63, 84), (77, 77, 103), (105, 109, 136), (135, 143, 165), (173, 176, 196), (203, 204, 212), (242, 242, 242)]
NAVY = [(13, 13, 20), (25, 27, 38), (34, 36, 51), (44, 49, 66), (53, 66, 79), (68, 77, 87), (88, 102, 107)]
CUIVRE = [(20, 16, 14), (38, 30, 26), (58, 46, 38), (78, 62, 50), (98, 80, 66), (122, 102, 86), (150, 128, 110)]
FORET = [(13, 20, 16), (24, 38, 30), (36, 58, 44), (46, 76, 58), (60, 98, 72), (80, 120, 92), (110, 150, 120)]
OR = [(117, 40, 2), (178, 100, 17), (220, 150, 19), (233, 177, 21), (250, 214, 74), (253, 245, 95), (255, 253, 224)]
CYAN = [(10, 44, 70), (28, 96, 140), (52, 156, 196), (110, 210, 236), (160, 232, 250), (210, 250, 255), (245, 255, 255)]
VIOLET = [(30, 12, 60), (56, 26, 104), (96, 52, 168), (140, 88, 220), (176, 124, 248), (212, 170, 255), (240, 220, 255)]
BRONZE = [(44, 26, 14), (92, 56, 26), (150, 98, 44), (200, 144, 70), (232, 184, 108), (250, 220, 150), (255, 244, 208)]
VERT_ACCENT = [(208, 255, 150), (120, 204, 72), (52, 112, 40)]
ROUGE_ACCENT = [(238, 84, 74), (176, 40, 48), (110, 22, 32)]
AMBRE_ACCENT = [(255, 232, 120), (240, 168, 28), (176, 100, 17)]
CYAN_ACCENT = [(226, 255, 255), (96, 224, 240), (30, 130, 176)]


class Toile:
    """Image 16x16 sous forme de dictionnaire (x, y) -> couleur."""

    def __init__(self) -> None:
        self.px: dict[tuple[int, int], Couleur] = {}

    def poser(self, x: int, y: int, c: Couleur) -> None:
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[(x, y)] = c

    def get(self, x: int, y: int):
        return self.px.get((x, y))

    def image(self) -> Image.Image:
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for (x, y), c in self.px.items():
            img.putpixel((x, y), tuple(c) + (255,) if len(c) == 3 else tuple(c))
        return img


def cases(lignes: list[str], car: str = "#") -> set[tuple[int, int]]:
    return {(x, y) for y, l in enumerate(lignes) for x, c in enumerate(l) if c == car}


def disque(cx: float, cy: float, r: float) -> set[tuple[int, int]]:
    return {(x, y) for y in range(16) for x in range(16) if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= r * r}


def octogone(cx: float, cy: float, demi: float, coupe: float) -> set[tuple[int, int]]:
    out = set()
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x + 0.5 - cx), abs(y + 0.5 - cy)
            if dx <= demi and dy <= demi and dx + dy <= demi * 2 - coupe:
                out.add((x, y))
    return out


def solide(t: Toile, forme: set, rampe: list, bruit: int = 0, graine: int = 1) -> None:
    """Remplit une forme au style AE2 : contour sombre, anneau clair haut-gauche, ombre bas-droite."""
    rnd = random.Random(graine)
    for (x, y) in forme:
        haut = (x, y - 1) not in forme
        gauche = (x - 1, y) not in forme
        bas = (x, y + 1) not in forme
        droite = (x + 1, y) not in forme
        if haut and gauche or haut and droite or bas and gauche or bas and droite:
            c = rampe[0]
        elif haut or gauche:
            c = rampe[0] if (haut and gauche) else rampe[0]
        elif bas or droite:
            c = rampe[0]
        else:
            c = rampe[3]
        t.poser(x, y, c)
    # second passage : anneau intérieur
    interieur = {(x, y) for (x, y) in forme
                 if all(n in forme for n in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))}
    for (x, y) in interieur:
        haut = (x, y - 1) not in interieur
        gauche = (x - 1, y) not in interieur
        bas = (x, y + 1) not in interieur
        droite = (x + 1, y) not in interieur
        if haut or gauche:
            c = rampe[5] if (haut and gauche) else rampe[4]
        elif bas or droite:
            c = rampe[2]
        else:
            c = rampe[3]
            if bruit and rnd.random() < bruit / 100:
                c = rampe[4] if rnd.random() < 0.5 else rampe[2]
        t.poser(x, y, c)


# ---------------------------------------------------------------------------
# Puces isométriques
# ---------------------------------------------------------------------------

FACE_PUCE = [
    "................",
    "................",
    ".........TT.....",
    ".......TTTTT....",
    ".....TTTTTTTT...",
    "...TTTTTTTTTTT..",
    "..TTTTTTTTTTTT..",
    "..TTTTTTTTTTT...",
    "...TTTTTTTTT....",
    "....TTTTTTT.....",
    ".....TTTTT......",
    "................",
    "................",
    "................",
    "................",
    "................",
]
CASES_PUCE = cases(FACE_PUCE, "T")
POINTS_PUCE = [(9, 3), (8, 4), (10, 4), (9, 5), (11, 5), (10, 6)]


def puce(corps: list, accent: list, broche: list, points: list | None = None, imprimee: bool = False,
         graine: int = 3) -> Image.Image:
    """Puce AE2. corps : rampe de 7 teintes ; accent : 3 teintes ; broche : 3 teintes (clair, moyen, sombre)."""
    t = Toile()
    for (x, y) in CASES_PUCE:
        for d in (1, 2):
            if (x, y + d) not in CASES_PUCE and t.get(x, y + d) is None:
                t.poser(x, y + d, corps[1] if d == 1 else corps[0])
    for (x, y) in sorted(CASES_PUCE):
        h = (x, y - 1) in CASES_PUCE
        b = (x, y + 1) in CASES_PUCE
        g = (x - 1, y) in CASES_PUCE
        d = (x + 1, y) in CASES_PUCE
        if not h and (not g or not d):
            c = corps[0]
        elif not h:
            c = corps[2]
        elif not b:
            c = corps[5]
        elif not g or not d:
            c = corps[4]
        else:
            c = corps[(1, 2, 2, 3, 2, 1)[(x * 7 + y * 3) % 6]]
        t.poser(x, y, c)
    # piste claire en diagonale sur la face
    for (x, y) in ((5, 8), (6, 7), (4, 7), (5, 6), (3, 6)):
        if (x, y) in CASES_PUCE and t.get(x, y) in corps[1:4]:
            t.poser(x, y, corps[4])
    if imprimee:
        for (x, y) in CASES_PUCE:
            if t.get(x, y) in corps[1:5]:
                t.poser(x, y, accent[1] if (x + y) % 3 else accent[0])
        for (x, y) in ((8, 4), (7, 5), (9, 5), (8, 6)):
            t.poser(x, y, accent[0])
    else:
        for (x, y) in (points or POINTS_PUCE):
            if (x, y) in CASES_PUCE:
                t.poser(x, y, accent[0] if (x + y) % 2 == 0 else accent[1])
                if (x - 1, y) in CASES_PUCE and (x + y) % 2 == 1:
                    t.poser(x - 1, y, accent[2])
    # broches : une colonne sur deux sous les flancs avant
    for x in range(2, 14):
        ys = [y for (cx, y) in CASES_PUCE if cx == x]
        if not ys:
            continue
        yb = max(ys) + 2
        if x % 2 == 0:
            t.poser(x, yb - 1, broche[1])
            t.poser(x, yb, broche[2] if x < 8 else broche[1])
            t.poser(x, yb + 1, broche[0])
    return t.image()


def puce_valve() -> Image.Image:
    return puce(CUIVRE, AMBRE_ACCENT, OR[4:1:-1], graine=4)


def puce_organique() -> Image.Image:
    return puce(FORET, VERT_ACCENT, [(208, 255, 150), (120, 204, 72), (52, 112, 40)], graine=5)


def puce_ionique() -> Image.Image:
    return puce(NAVY, CYAN_ACCENT, [(226, 255, 255), (96, 224, 240), (30, 130, 176)], graine=6)



# ---------------------------------------------------------------------------
# Pièces rondes et octogonales
# ---------------------------------------------------------------------------

def _anneau_octogone(rampe: list, trou: float, graine: int = 1) -> Toile:
    t = Toile()
    solide(t, octogone(8, 8, 6.2, 3.6), rampe, bruit=22, graine=graine)
    # trou central rond, bord haut-gauche sombre, bord bas-droite clair
    for (x, y) in disque(8, 8, trou):
        t.poser(x, y, rampe[0])
    for (x, y) in disque(8, 8, trou - 1):
        t.poser(x, y, rampe[1])
    return t


def palier_a_noyau(t: Toile, couleurs: list, rayon: float = 2.0) -> None:
    """Noyau lumineux : couleurs de l'extérieur vers le centre."""
    for (x, y) in disque(8, 8, rayon + 0.9):
        t.poser(x, y, couleurs[0])
    for (x, y) in disque(8, 8, rayon):
        d = math.hypot(x + 0.5 - 7.6, y + 0.5 - 7.6)
        t.poser(x, y, couleurs[min(len(couleurs) - 1, 1 + int(d / (rayon / 2.2)))] if d < rayon else couleurs[1])
    t.poser(7, 7, couleurs[-1])


def roulement() -> Image.Image:
    t = Toile()
    solide(t, disque(8, 8, 6.4), METAL, bruit=18, graine=2)
    for (x, y) in disque(8, 8, 3.1):
        t.poser(x, y, METAL[0])
    for (x, y) in disque(8, 8, 2.3):
        t.poser(x, y, METAL[1])
    t.poser(7, 7, METAL[3])
    t.poser(8, 8, METAL[2])
    # billes : quatre points clairs sur la piste
    for (x, y) in ((8, 3), (12, 7), (7, 12), (3, 8)):
        t.poser(x, y, METAL[6])
        t.poser(x + 1, y + 1, METAL[2])
    return t.image()


def bobine() -> Image.Image:
    t = Toile()
    solide(t, disque(8, 8, 6.4), METAL, bruit=0, graine=2)
    centre = (7.5, 7.5)
    for (x, y) in disque(8, 8, 6.4):
        r = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
        if 3.0 <= r <= 5.5:
            a = (math.degrees(math.atan2(y + 0.5 - 8, x + 0.5 - 8)) + 360) % 360
            tour = int(a // 30) % 2
            clair = (x + y) % 2 == 0
            t.poser(x, y, OR[3] if tour == 0 else OR[1])
            if tour == 0 and clair and (x < 8 and y < 8):
                t.poser(x, y, OR[5])
            if tour == 1 and (x > 8 or y > 8):
                t.poser(x, y, OR[0])
    for (x, y) in disque(8, 8, 3.0):
        t.poser(x, y, METAL[0])
    for (x, y) in disque(8, 8, 2.1):
        t.poser(x, y, NAVY[1])
    t.poser(7, 7, NAVY[4])
    return t.image()


def noyau_atmosphere(complet: bool) -> Image.Image:
    t = _anneau_octogone(METAL, 3.7, graine=3)
    if complet:
        # hélice à quatre pales cyan dans un noyau bleu pâle
        for (x, y) in disque(8, 8, 3.1):
            t.poser(x, y, CYAN[1])
        for (x, y) in ((8, 5), (8, 6), (7, 10), (7, 9), (5, 8), (6, 8), (10, 7), (9, 7)):
            t.poser(x, y, CYAN[5])
        for (x, y) in ((8, 7), (7, 8)):
            t.poser(x, y, CYAN[6])
        for (x, y) in ((9, 8), (8, 9), (9, 9)):
            t.poser(x, y, CYAN[2])
        t.poser(7, 7, METAL[6])
    else:
        for (x, y) in disque(8, 8, 3.1):
            t.poser(x, y, NAVY[1])
        t.poser(8, 5, METAL[3]); t.poser(7, 10, METAL[3]); t.poser(5, 8, METAL[3]); t.poser(10, 7, METAL[3])
        t.poser(7, 7, NAVY[4])
    for (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11)):
        t.poser(x, y, METAL[1])
        t.poser(x, y, METAL[1])
    return t.image()


def noyau_synthese() -> Image.Image:
    t = Toile()
    solide(t, octogone(8, 8, 6.5, 3.2), OR, bruit=15, graine=4)
    # anneau intérieur sombre puis noyau scindé : moitié cyan, moitié violet
    for (x, y) in disque(8, 8, 3.9):
        t.poser(x, y, OR[0])
    for (x, y) in disque(8, 8, 3.1):
        c = CYAN[2] if x + y < 15 else VIOLET[3]
        if x + y == 15:
            c = (250, 250, 255)
        t.poser(x, y, c)
    for (x, y) in ((6, 6), (7, 6), (6, 7)):
        t.poser(x, y, CYAN[5])
    for (x, y) in ((9, 9), (10, 9), (9, 10)):
        t.poser(x, y, VIOLET[5])
    t.poser(7, 7, (255, 255, 255))
    t.poser(8, 8, (255, 255, 255))
    return t.image()


def graine_biosphere() -> Image.Image:
    t = Toile()
    forme = disque(8, 8, 6.3)
    solide(t, forme, [(40, 70, 84), (60, 104, 118), (96, 156, 168), (150, 206, 214), (190, 236, 238), (226, 255, 255), (255, 255, 255)], bruit=0)
    # graine verte au centre, lueur claire en haut à gauche
    for (x, y) in ((7, 6), (8, 6), (6, 7), (7, 7), (8, 7), (9, 7), (6, 8), (7, 8), (8, 8), (9, 8), (7, 9), (8, 9)):
        t.poser(x, y, VERT_ACCENT[1])
    for (x, y) in ((7, 7), (8, 7), (7, 6)):
        t.poser(x, y, VERT_ACCENT[0])
    for (x, y) in ((9, 8), (8, 9), (9, 7), (8, 8)):
        t.poser(x, y, VERT_ACCENT[2])
    t.poser(8, 5, (60, 130, 50)); t.poser(9, 4, (60, 130, 50))
    t.poser(4, 4, (255, 255, 255)); t.poser(5, 4, (230, 252, 255)); t.poser(4, 5, (230, 252, 255))
    return t.image()


# ---------------------------------------------------------------------------
# Cartes, plaques, filtres
# ---------------------------------------------------------------------------

CARTE = [
    "................",
    "................",
    "..##########....",
    "..##########....",
    "..##########....",
    "..##########....",
    "..##########....",
    "..##########....",
    "..##########....",
    "..##########....",
    "..##########....",
    "..##########....",
    "..##########....",
    "................",
    "................",
    "................",
]


def carte(contacts: list, fenetre=None) -> Image.Image:
    """Carte AE2 : corps gris 10x11, pattes en bas, contacts à droite."""
    t = Toile()
    corps = {(x, y) for x in range(2, 12) for y in range(2, 13)}
    solide(t, corps, METAL, bruit=12, graine=5)
    # pattes en bas
    for x in (4, 6, 8):
        t.poser(x, 11, METAL[0]); t.poser(x, 12, METAL[0]); t.poser(x, 13, METAL[1]) if False else None
    # contacts latéraux
    for y in range(4, 11):
        t.poser(12, y, contacts[(y + 1) % 3] if False else contacts[min(2, (y - 4) // 2)])
        t.poser(13, y, contacts[min(3, 1 + (y - 4) // 2)] if False else contacts[min(2, (y - 4) // 2)])
    for y in (3, 11):
        t.poser(12, y, METAL[0]); t.poser(13, y, METAL[0])
    for x in (12, 13):
        t.poser(x, 3, METAL[0]); t.poser(x, 11, METAL[0])
    if fenetre:
        fenetre(t)
    return t.image()


def cle_portail() -> Image.Image:
    def glyphe(t: Toile) -> None:
        # losange creux violet autour d'un point clair
        for (x, y) in ((6, 4), (5, 5), (7, 5), (4, 6), (8, 6), (5, 7), (7, 7), (6, 8)):
            t.poser(x, y, VIOLET[3])
        for (x, y) in ((6, 5), (5, 6), (7, 6), (6, 7)):
            t.poser(x, y, VIOLET[1])
        t.poser(6, 6, (255, 240, 255))
        for (x, y) in ((4, 5), (8, 5), (4, 7), (8, 7)):
            t.poser(x, y, VIOLET[0])
        t.poser(6, 3, METAL[2]); t.poser(6, 9, METAL[2])
        for x in (3, 4, 5, 7, 8, 9):
            t.poser(x, 10, METAL[2])
    return carte([OR[5], OR[3], OR[1]], glyphe)


def credit_helion() -> Image.Image:
    t = Toile()
    corps = {(x, y) for x in range(1, 15) for y in range(4, 13)}
    solide(t, corps, METAL, bruit=10, graine=6)
    # puce dorée à gauche
    for (x, y) in ((3, 6), (4, 6), (5, 6), (3, 7), (4, 7), (5, 7), (3, 8), (4, 8), (5, 8)):
        t.poser(x, y, OR[3])
    for (x, y) in ((3, 6), (4, 6), (3, 7)):
        t.poser(x, y, OR[5])
    for (x, y) in ((5, 8), (4, 8), (5, 7)):
        t.poser(x, y, OR[1])
    t.poser(4, 7, OR[0])
    # bandeau d'inscription et lignes de texte
    for x in range(7, 13):
        t.poser(x, 6, METAL[2])
    for x in range(7, 11):
        t.poser(x, 8, METAL[3])
    for x in range(3, 13):
        t.poser(x, 10, OR[2] if x % 2 == 0 else OR[4])
    return t.image()


def plaque_coque() -> Image.Image:
    t = Toile()
    corps = {(x, y) for x in range(2, 14) for y in range(2, 14)}
    for c in ((2, 2), (13, 2), (2, 13), (13, 13)):
        corps.discard(c)
    solide(t, corps, METAL, bruit=10, graine=7)
    for (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11)):
        t.poser(x, y, METAL[2]); t.poser(x + 1 if x < 8 else x - 1, y, METAL[4])
    # écaille de peinture : métal nu au centre droit, trace orange
    for (x, y) in ((8, 7), (9, 7), (9, 8), (8, 8), (10, 8)):
        t.poser(x, y, METAL[2])
    t.poser(9, 8, METAL[1])
    for (x, y) in ((6, 9), (6, 10)):
        t.poser(x, y, OR[1])
    t.poser(6, 9, OR[2])
    return t.image()


def filtre_carbone() -> Image.Image:
    t = Toile()
    corps = {(x, y) for x in range(4, 12) for y in range(2, 14)}
    solide(t, corps, METAL, bruit=0, graine=8)
    for y in (4, 6, 8, 10):
        for x in range(5, 11):
            t.poser(x, y, NAVY[1])
            t.poser(x, y + 1, METAL[2]) if y < 10 else None
    for x in range(5, 11):
        t.poser(x, 12, METAL[1])
    t.poser(10, 11, METAL[1])
    return t.image()


def cellule_pression() -> Image.Image:
    t = Toile()
    corps = {(x, y) for x in range(3, 13) for y in range(2, 14)}
    corps -= {(3, 2), (12, 2)}
    solide(t, corps, METAL, bruit=10, graine=9)
    # cadran bleu nuit avec arc cyan et aiguille
    for x in range(5, 11):
        for y in range(4, 9):
            t.poser(x, y, NAVY[1] if (x, y) not in ((5, 4), (10, 4)) else METAL[1])
    for (x, y) in ((5, 7), (5, 6), (6, 5), (7, 4), (8, 4), (9, 5), (10, 6), (10, 7)):
        t.poser(x, y, CYAN[2])
    for (x, y) in ((7, 6), (8, 5)):
        t.poser(x, y, CYAN[6])
    t.poser(7, 7, OR[4]); t.poser(8, 7, OR[2])
    # voyants du bas
    for x in (5, 6, 8, 9, 10):
        t.poser(x, 10, METAL[0])
    t.poser(5, 11, CYAN[4]); t.poser(6, 11, CYAN[3]); t.poser(8, 11, CYAN[2]); t.poser(9, 11, METAL[1]); t.poser(10, 11, METAL[1])
    # embout de raccord orange en haut
    t.poser(7, 1, OR[1]); t.poser(8, 1, OR[3])
    return t.image()


def servomoteur(complet: bool) -> Image.Image:
    t = Toile()
    corps = {(x, y) for x in range(2, 12) for y in range(4, 13)}
    solide(t, corps, METAL, bruit=10, graine=10)
    # bande de bobinage orange au centre
    for y in range(6, 11):
        for x in range(4, 10):
            if complet:
                t.poser(x, y, OR[3] if y % 2 == 0 else OR[1])
            else:
                t.poser(x, y, NAVY[0])
    if complet:
        for x in range(4, 10):
            t.poser(x, 6, OR[5]) if x < 7 else None
        # arbre de sortie doré à droite
        for y in range(6, 10):
            t.poser(12, y, OR[4] if y < 8 else OR[2])
            t.poser(13, y, OR[3] if y < 8 else OR[1])
        for y in (5, 10):
            t.poser(12, y, METAL[0]); t.poser(13, y, METAL[0])
        for x in (12, 13):
            t.poser(x, 5, METAL[0]); t.poser(x, 10, METAL[0])
    else:
        # cavité vide, pas d'arbre : une vis posée sur la bande
        t.poser(6, 8, METAL[3]); t.poser(7, 8, METAL[2])
        for x in (12, 13):
            t.poser(x, 7, METAL[1])
    # connecteur du haut
    t.poser(5, 3, OR[1] if complet else METAL[1]); t.poser(6, 3, OR[3] if complet else METAL[2])
    t.poser(5, 2, METAL[0]); t.poser(6, 2, METAL[0])
    return t.image()


# ---------------------------------------------------------------------------
# Cristaux et lingots
# ---------------------------------------------------------------------------

AMAS = [
    "................",
    "..........#.....",
    "..........##....",
    ".....#....##....",
    ".....##..###....",
    ".....###.###....",
    "..#..#######.#..",
    "..##.########...",
    "..###########.#.",
    "..###########...",
    "...##########...",
    "....########....",
    ".....######.....",
    "................",
    "................",
    "................",
]

ECLAT = [
    "................",
    "................",
    "........##......",
    ".......###......",
    "......####......",
    "......#####.....",
    ".....######.....",
    ".....######.....",
    "....#######.....",
    "....######......",
    "....#####.......",
    ".....###........",
    ".....##.........",
    "................",
    "................",
    "................",
]


def cristal(forme: list[str], rampe: list, graine: int = 1) -> Image.Image:
    t = Toile()
    cs = cases(forme)
    rnd = random.Random(graine)
    xs = [x for x, _ in cs]
    centre = (min(xs) + max(xs)) / 2
    for (x, y) in cs:
        haut = (x, y - 1) not in cs
        gauche = (x - 1, y) not in cs
        bas = (x, y + 1) not in cs
        droite = (x + 1, y) not in cs
        profond = (y - min(yy for _, yy in cs)) / 11
        if (haut and gauche) or (haut and droite) or (bas and gauche) or (bas and droite) or bas:
            c = rampe[0]
        elif haut or gauche:
            c = rampe[4]
        elif droite:
            c = rampe[1]
        else:
            facette = x - centre
            if facette < -0.5:
                c = rampe[3] if profond < 0.7 else rampe[2]
            elif facette > 1.2:
                c = rampe[1] if profond > 0.4 else rampe[2]
            else:
                c = rampe[2] if rnd.random() < 0.7 else rampe[3]
        t.poser(x, y, c)
    # reflets : quelques pixels très clairs sur les arêtes gauches hautes
    pts = sorted(cs, key=lambda p: (p[1], p[0]))
    for (x, y) in pts[:60]:
        if (x - 1, y) not in cs and (x, y - 1) in cs and t.get(x + 1, y) is not None and rnd.random() < 0.6:
            t.poser(x + 1, y, rampe[5])
    t.poser(*pts[2], rampe[6])
    return t.image()


DALLE = [
    "................",
    "................",
    "....#...........",
    "...###..........",
    "..#####....#....",
    "..######..###...",
    ".########.####..",
    ".############...",
    ".###########....",
    "..##########....",
    "..#########.....",
    "...######.......",
    "....###.........",
    "................",
    "................",
    "................",
]


def fragment_architecte() -> Image.Image:
    """Éclat de dalle des Architectes : métal sombre gravé d'un glyphe de bronze."""
    t = Toile()
    sombre = [(18, 14, 24), (34, 28, 44), (56, 48, 70), (78, 68, 96), (100, 90, 120), (132, 120, 150), (170, 158, 188)]
    solide(t, cases(DALLE), sombre, bruit=20, graine=11)
    for (x, y) in ((6, 6), (7, 6), (5, 7), (8, 7), (6, 8), (7, 8)):
        t.poser(x, y, BRONZE[4])
    for (x, y) in ((6, 7), (7, 7)):
        t.poser(x, y, BRONZE[2])
    t.poser(6, 6, BRONZE[5])
    for (x, y) in ((10, 6), (11, 7)):
        t.poser(x, y, BRONZE[1])
    return t.image()


def fragment_decode() -> Image.Image:
    return cristal(AMAS, CYAN, graine=6)


def lingot_resonance() -> Image.Image:
    """Lingot biseauté en perspective, violet, avec quelques points cyan dans la masse."""
    forme = [
        "................",
        "................",
        "................",
        "......#########.",
        ".....##########.",
        "....###########.",
        "...############.",
        "..#############.",
        "..############..",
        "..###########...",
        "..##########....",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]
    t = Toile()
    cs = cases(forme)
    for (x, y) in cs:
        haut = (x, y - 1) not in cs
        gauche = (x - 1, y) not in cs
        bas = (x, y + 1) not in cs
        droite = (x + 1, y) not in cs
        if bas or droite:
            c = VIOLET[0]
        elif haut or gauche:
            c = VIOLET[0]
        else:
            c = VIOLET[2]
        t.poser(x, y, c)
    # dessus biseauté : bandeau clair, face avant sombre
    for (x, y) in cs:
        if t.get(x, y) == VIOLET[0]:
            continue
        t.poser(x, y, VIOLET[3] if y <= 7 else VIOLET[2])
        if y >= 9:
            t.poser(x, y, VIOLET[1])
    for (x, y) in cs:
        if (x, y - 1) not in cs:
            continue
        if (x - 1, y) not in cs or (x, y - 1) not in cs:
            continue
    # arêtes éclairées
    for (x, y) in ((8, 4), (9, 4), (10, 4), (7, 5), (6, 6), (5, 7), (4, 8), (10, 5), (11, 5)):
        if t.get(x, y) not in (None, VIOLET[0]):
            t.poser(x, y, VIOLET[5])
    for (x, y) in ((7, 4), (6, 5), (5, 6), (4, 7), (3, 8), (9, 5), (8, 5)):
        if t.get(x, y) not in (None, VIOLET[0]):
            t.poser(x, y, VIOLET[4])
    t.poser(8, 5, VIOLET[6])
    # points de résonance
    for (x, y) in ((6, 7), (10, 7), (8, 9), (12, 8)):
        if t.get(x, y) not in (None, VIOLET[0]):
            t.poser(x, y, CYAN[4])
    for (x, y) in ((7, 8), (11, 6)):
        if t.get(x, y) not in (None, VIOLET[0]):
            t.poser(x, y, CYAN[2])
    return t.image()
