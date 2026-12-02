#!/usr/bin/env python3
"""Textures des poulets d'Ysora (mod Modern Chickens) pour Ysora : Genèse.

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


def teintes(p: dict) -> dict[str, Couleur]:
    """Palette d'un poulet, calquée sur la façon de colorer de Modern Chickens : plumage sombre et saturé
    dans la couleur de la ressource, mouchetures plus claires, bec ocre, caroncule rouge, yeux noirs."""
    prim, sec = p["primary"], p["secondary"]
    mix = melange(prim, sec, 0.25)
    lum = (0.3 * mix[0] + 0.59 * mix[1] + 0.11 * mix[2]) / 255
    base = assombrir(mix, 0.40 - 0.28 * lum)          # les ressources claires restent claires (quartz, verre, suprême)
    return {
        "base": base,
        "ombre": assombrir(base, 0.3),
        "creux": assombrir(base, 0.5),
        "clair": eclaircir(base, 0.16),
        "reflet": eclaircir(prim, 0.3),
        "bec": (163, 124, 56),
        "bec_ombre": (105, 81, 36),
        "caroncule": (255, 0, 0),
        "caroncule_objet": (180, 0, 0),
        "patte": (123, 112, 57),
    }


# Pixels de la tête peints d'une autre couleur dans la peau du poulet de Minecraft (gabarit de Modern Chickens).
OEILS = ((3, 4), (6, 4))
ROUGES_TETE = ((4, 7), (5, 7), (4, 8), (5, 8), (8, 2), (9, 2))


def peau_entite(p: dict) -> Image.Image:
    rng = random.Random(p["name"])
    t = teintes(p)
    im = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px = im.load()

    def remplir(rect, choix):
        x, y, w, h = rect
        for j in range(h):
            for i in range(w):
                px[x + i, y + j] = choix(i, j) + (255,)

    def plumage(niveau: str):
        """niveau : « haut » (plus clair), « normal », « bas » (plus sombre)."""
        def f(i, j):
            r = rng.random()
            if r < 0.04:
                return t["reflet"]
            c = t["base"]
            if niveau == "haut":
                c = t["clair"]
            elif niveau == "bas":
                c = t["ombre"]
            if r < 0.30:
                return assombrir(c, 0.10 + 0.10 * rng.random())
            if r < 0.50:
                return eclaircir(c, 0.06 + 0.08 * rng.random())
            return c
        return f

    # plumage : tête, corps, patte et aile ; dessus clair, dessous sombre
    for nom in ("tete", "corps", "patte", "aile"):
        for face, rect in faces(*PAVES[nom]).items():
            niveau = "haut" if face == "dessus" else "bas" if face == "dessous" else "normal"
            remplir(rect, plumage(niveau))
    # bec : ocre à deux tons
    for rect in faces(*PAVES["bec"]).values():
        remplir(rect, lambda i, j: t["bec"] if rng.random() < 0.65 else t["bec_ombre"])
    # caroncule : rouge franc
    for rect in faces(*PAVES["caroncule"]).values():
        remplir(rect, lambda i, j: t["caroncule"])
    for xy in ROUGES_TETE:
        px[xy] = t["caroncule"] + (255,)
    for xy in OEILS:
        px[xy] = (0, 0, 0, 255)
    return im


# ---------------------------------------------------------------------------
# Icône d'objet 16x16 : poulet vu de face, comme les icônes de Modern Chickens
# ---------------------------------------------------------------------------

# Légende : A dessus de la tête, B oeil, C front, D bec clair, E bec sombre, F/I joues, H caroncule, W pattes,
# 1 bord du corps (sombre), 2 corps (ton moyen), 3 corps (clair), 4 corps (ombré), 5 bas du corps (sombre), P reflet.
DESSIN_OBJET = [
    "................",
    "................",
    "......AAAA......",
    "......BCCB......",
    "......DDDD......",
    "......EEEE......",
    ".....FAHHAF.....",
    "....122HH321....",
    "....12323P21....",
    "....13232321....",
    "....12323231....",
    ".....145451.....",
    "......W..W......",
    ".....WWWWWW.....",
    "................",
    "................",
]


def icone_objet(p: dict) -> Image.Image:
    t = teintes(p)
    rng = random.Random(p["name"] + "objet")
    palette = {
        "A": t["ombre"], "B": (0, 0, 0), "C": t["clair"],
        "D": t["bec"], "E": t["bec_ombre"],
        "F": t["creux"], "H": t["caroncule_objet"],
        "W": t["patte"], "P": t["reflet"],
        "1": t["creux"], "2": t["base"], "3": t["clair"], "4": t["ombre"], "5": t["creux"],
    }
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y, ligne in enumerate(DESSIN_OBJET):
        assert len(ligne) == 16, (y, ligne)
        for x, c in enumerate(ligne):
            if c == ".":
                continue
            col = palette[c]
            if c in "23" and rng.random() < 0.3:
                col = assombrir(col, 0.08) if rng.random() < 0.5 else eclaircir(col, 0.08)
            px[x, y] = col + (255,)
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
