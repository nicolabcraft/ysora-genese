#!/usr/bin/env python3
"""Textures des poulets d'Ysora (mod Modern Chickens) pour Galactic Science : Genèse.

Pour chaque poulet déclaré dans pack/overrides/kubejs/startup_scripts/chickens.js, le script dessine :
  - la peau de l'entité, 64x32, au gabarit du poulet de Minecraft (tête, bec, caroncule, corps, patte, aile) ;
  - l'icône d'objet 16x16 (le poulet capturé dans l'inventaire).
Les couleurs viennent de la ligne du poulet (champs primary et secondary) : une seule source, le script JS.
L'ère (champ era) ajoute un signe distinctif : ère 4, reflets métalliques sur les ailes ; ère 5, yeux lumineux ;
ère 6, huppe dorée. Tout est dessiné en code, aucune image du mod ni d'un autre pack n'est copiée.

Commandes :
  python tools/textures/gen_chickens.py                  écrit les PNG et la planche
  python tools/textures/gen_chickens.py --sans-planche   écrit seulement les PNG
  python tools/textures/gen_chickens.py --planche CHEMIN écrit la planche ailleurs

Sorties : kubejs/assets/gscore/textures/entity/chickens/<nom>.png et textures/item/chickens/<nom>.png.
Le script s'arrête si un poulet du script JS n'a pas de dessin, et supprime les PNG d'un poulet qui n'existe plus.
Dépendance : Pillow. Ne jamais éditer les PNG à la main : le script les écrase.
"""
from __future__ import annotations

import argparse
import random
import re
import sys
from pathlib import Path

from PIL import Image, ImageDraw

RACINE = Path(__file__).resolve().parents[2]
KUBEJS = RACINE / "pack" / "overrides" / "kubejs"
SCRIPT_POULETS = KUBEJS / "startup_scripts" / "chickens.js"
DOSSIER_ENTITE = KUBEJS / "assets" / "gscore" / "textures" / "entity" / "chickens"
DOSSIER_OBJET = KUBEJS / "assets" / "gscore" / "textures" / "item" / "chickens"
PLANCHE_PAR_DEFAUT = Path("F:/dev-tmp/galactic/chickens/planche.png")

LIGNE = re.compile(
    r"\{\s*name:\s*'(?P<name>[a-z_]+)'.*?era:\s*(?P<era>\d+).*?"
    r"primary:\s*'(?P<primary>#[0-9a-fA-F]{6})',\s*secondary:\s*'(?P<secondary>#[0-9a-fA-F]{6})'"
)

Couleur = tuple[int, int, int]


def lire_poulets() -> list[dict]:
    texte = SCRIPT_POULETS.read_text(encoding="utf-8")
    poulets = []
    for ligne in texte.splitlines():
        m = LIGNE.search(ligne)
        if m:
            poulets.append({
                "name": m["name"], "era": int(m["era"]),
                "primary": hex_vers_rgb(m["primary"]), "secondary": hex_vers_rgb(m["secondary"]),
            })
    return poulets


def hex_vers_rgb(c: str) -> Couleur:
    return int(c[1:3], 16), int(c[3:5], 16), int(c[5:7], 16)


def melange(a: Couleur, b: Couleur, t: float) -> Couleur:
    """t = 0 donne a, t = 1 donne b."""
    return tuple(max(0, min(255, round(a[i] + (b[i] - a[i]) * t))) for i in range(3))  # type: ignore[return-value]


def eclaircir(c: Couleur, t: float) -> Couleur:
    return melange(c, (255, 255, 255), t)


def assombrir(c: Couleur, t: float) -> Couleur:
    return melange(c, (0, 0, 0), t)


# ---------------------------------------------------------------------------
# Peau d'entité 64x32 (gabarit du poulet de Minecraft)
# ---------------------------------------------------------------------------

# (nom, u, v, largeur, hauteur, profondeur) : un pavé dont le dépliage commence en (u, v).
PAVES = {
    "tete": (0, 0, 4, 6, 3),
    "bec": (14, 0, 4, 2, 2),
    "caroncule": (14, 4, 2, 2, 2),
    "corps": (0, 9, 6, 8, 6),
    "patte": (26, 0, 3, 5, 3),
    "aile": (24, 13, 1, 4, 6),
}


def faces(u: int, v: int, w: int, h: int, d: int) -> dict[str, tuple[int, int, int, int]]:
    """Rectangles (x, y, largeur, hauteur) des six faces d'un pavé dans la peau."""
    return {
        "dessus": (u + d, v, w, d),
        "dessous": (u + d + w, v, w, d),
        "droite": (u, v + d, d, h),
        "avant": (u + d, v + d, w, h),
        "gauche": (u + d + w, v + d, d, h),
        "arriere": (u + 2 * d + w, v + d, w, h),
    }


def peau_entite(p: dict) -> Image.Image:
    rng = random.Random(p["name"])
    prim, sec, era = p["primary"], p["secondary"], p["era"]
    plume = melange(prim, (244, 238, 226), 0.18)       # plumage : la couleur de la ressource adoucie
    plume_ombre = assombrir(plume, 0.22)
    plume_clair = eclaircir(plume, 0.22)
    aile = melange(sec, prim, 0.25)
    aile_clair = melange(aile, prim, 0.6)
    bec = (232, 168, 52)
    bec_ombre = (178, 112, 30)
    patte = (216, 148, 44)
    carb = (196, 52, 44)
    oeil = (24, 24, 30)

    im = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px = im.load()

    def remplir(rect, choix):
        x, y, w, h = rect
        for j in range(h):
            for i in range(w):
                px[x + i, y + j] = choix(i, j) + (255,)

    def bruit(base, ombre, clair, p_ombre=0.22, p_clair=0.14):
        def f(i, j):
            r = rng.random()
            if r < p_ombre:
                return ombre
            if r < p_ombre + p_clair:
                return clair
            return base
        return f

    # tête : plumage clair, joues plus sombres
    for nom, rect in faces(*PAVES["tete"]).items():
        remplir(rect, bruit(plume_clair, plume, eclaircir(plume_clair, 0.25), 0.25, 0.1))
    # bec
    for nom, rect in faces(*PAVES["bec"]).items():
        remplir(rect, bruit(bec, bec_ombre, eclaircir(bec, 0.3), 0.2, 0.1))
    # caroncule
    for nom, rect in faces(*PAVES["caroncule"]).items():
        remplir(rect, bruit(carb, assombrir(carb, 0.3), eclaircir(carb, 0.2)))
    # corps : plumage, dos plus foncé, poitrine claire (dessous), mouchetures de la couleur de la ressource
    f_corps = faces(*PAVES["corps"])
    for nom, rect in f_corps.items():
        if nom == "dessous":
            remplir(rect, bruit(eclaircir(plume, 0.25), plume, eclaircir(plume, 0.45), 0.2, 0.2))
        elif nom == "dessus":
            remplir(rect, bruit(plume_ombre, assombrir(plume_ombre, 0.2), plume, 0.2, 0.15))
        else:
            remplir(rect, bruit(plume, plume_ombre, plume_clair))
    mouchetures = 10 + 2 * era
    for _ in range(mouchetures):
        nom = rng.choice(["dessus", "droite", "gauche", "avant", "arriere"])
        x, y, w, h = f_corps[nom]
        px[x + rng.randrange(w), y + rng.randrange(h)] = eclaircir(prim, 0.35) + (255,)
    # patte
    for nom, rect in faces(*PAVES["patte"]).items():
        remplir(rect, bruit(patte, assombrir(patte, 0.28), eclaircir(patte, 0.25)))
    # aile : couleur secondaire, bout de plume clair ; ère 4 et plus, reflets métalliques en bandes
    f_aile = faces(*PAVES["aile"])
    for nom, rect in f_aile.items():
        remplir(rect, bruit(aile, assombrir(aile, 0.25), aile_clair, 0.25, 0.18))
    if era >= 4:
        for nom in ("droite", "gauche"):
            x, y, w, h = f_aile[nom]
            for j in range(0, h, 2):
                for i in range(w):
                    px[x + i, y + j] = eclaircir(aile_clair, 0.35) + (255,)
    # yeux : sur la face avant de la tête (x 3 et 6, y 4) ; ère 5 et plus, ils brillent
    couleur_oeil = eclaircir(sec, 0.55) if era >= 5 else oeil
    px[3, 4] = couleur_oeil + (255,)
    px[6, 4] = couleur_oeil + (255,)
    # ère 6 : huppe dorée sur le dessus de la tête
    if era >= 6:
        x, y, w, h = faces(*PAVES["tete"])["dessus"]
        for j in range(h):
            for i in range(w):
                px[x + i, y + j] = melange((236, 196, 70), (255, 240, 170), (i + j) % 2 * 0.5) + (255,)
    return im


# ---------------------------------------------------------------------------
# Icône d'objet 16x16 : poulet vu de côté, tourné vers la gauche
# ---------------------------------------------------------------------------

DESSIN_OBJET = [
    "................",
    "......RR........",
    ".....RRRR.......",
    "....HHHHH.......",
    "...HHEHHHH......",
    ".KKHHHHHHH......",
    "..KRHHHHBBB.....",
    "...RBBBBBBBBB...",
    "...BBBBBBBBBBB..",
    "...BBWWWWBBBBBB.",
    "...BBWWWWWBBBBB.",
    "....BBWWWWWBBB..",
    ".....BBBBBBBB...",
    "......BBBBBB....",
    ".......L..L.....",
    "......LL.LL.....",
]


def icone_objet(p: dict) -> Image.Image:
    prim, sec, era = p["primary"], p["secondary"], p["era"]
    plume = melange(prim, (244, 238, 226), 0.12)
    palette = {
        "B": plume,
        "H": eclaircir(plume, 0.3),
        "W": melange(sec, prim, 0.3),
        "R": (206, 58, 48),
        "K": (236, 172, 54),
        "L": (214, 146, 44),
        "E": eclaircir(sec, 0.6) if era >= 5 else (24, 24, 30),
    }
    contour = (28, 28, 32)
    forme = {}
    for y, ligne in enumerate(DESSIN_OBJET):
        assert len(ligne) == 16, ligne
        for x, c in enumerate(ligne):
            if c != ".":
                forme[(x, y)] = palette[c]
    # ombre au bas-droit des plumes : un cran plus sombre sur les pixels dont le voisin du bas est vide
    for (x, y), c in list(forme.items()):
        if (x, y + 1) not in forme and DESSIN_OBJET[y][x] in "BW":
            forme[(x, y)] = assombrir(c, 0.18)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for (x, y) in forme:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (x + dx, y + dy)
            if n not in forme and 0 <= n[0] < 16 and 0 <= n[1] < 16:
                px[n] = contour + (255,)
    for (x, y), c in forme.items():
        px[x, y] = c + (255,)
    # ère 6 : huppe dorée
    if era >= 6:
        for x in (6, 7):
            px[x, 1] = (240, 204, 80, 255)
    return im


# ---------------------------------------------------------------------------

def planche(rendus: list[tuple[str, Image.Image, Image.Image]], chemin: Path) -> None:
    chemin.parent.mkdir(parents=True, exist_ok=True)
    colonnes = 4
    cell_w, cell_h = 64 * 4 + 16 * 8 + 24, 32 * 4 + 28
    lignes = (len(rendus) + colonnes - 1) // colonnes
    feuille = Image.new("RGBA", (colonnes * cell_w, lignes * cell_h), (139, 139, 139, 255))
    d = ImageDraw.Draw(feuille)
    for k, (nom, peau, objet) in enumerate(rendus):
        x0, y0 = (k % colonnes) * cell_w + 8, (k // colonnes) * cell_h + 4
        d.text((x0, y0), nom, fill=(0, 0, 0, 255))
        feuille.alpha_composite(peau.resize((256, 128), Image.NEAREST), (x0, y0 + 16))
        feuille.alpha_composite(objet.resize((128, 128), Image.NEAREST), (x0 + 264, y0 + 16))
    feuille.save(chemin)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--sans-planche", action="store_true", help="N'écrit pas la planche de contrôle.")
    parser.add_argument("--planche", type=Path, default=PLANCHE_PAR_DEFAUT,
                        help=f"Chemin de la planche (défaut : {PLANCHE_PAR_DEFAUT}).")
    args = parser.parse_args(argv)

    poulets = lire_poulets()
    if not poulets:
        print(f"aucun poulet lu dans {SCRIPT_POULETS}", file=sys.stderr)
        return 1
    noms = [p["name"] for p in poulets]
    if len(set(noms)) != len(noms):
        print("noms de poulets en double dans le script JS", file=sys.stderr)
        return 1
    DOSSIER_ENTITE.mkdir(parents=True, exist_ok=True)
    DOSSIER_OBJET.mkdir(parents=True, exist_ok=True)
    rendus = []
    for p in poulets:
        peau, objet = peau_entite(p), icone_objet(p)
        peau.save(DOSSIER_ENTITE / f"{p['name']}.png")
        objet.save(DOSSIER_OBJET / f"{p['name']}.png")
        rendus.append((p["name"], peau, objet))
    for dossier in (DOSSIER_ENTITE, DOSSIER_OBJET):
        for f in dossier.glob("*.png"):
            if f.stem not in noms:
                f.unlink()
                print(f"supprimé : {f.name} (plus de poulet de ce nom)")
    print(f"{len(poulets)} poulets : {len(poulets)} peaux 64x32, {len(poulets)} icônes 16x16")
    if not args.sans_planche:
        planche(rendus, args.planche)
        print(f"planche {args.planche}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
