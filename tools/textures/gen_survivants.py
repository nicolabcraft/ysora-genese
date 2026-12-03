#!/usr/bin/env python3
"""Tenues des PNJ d'Ysora (survivants de la Méridienne et Veilleurs) pour Ysora : Genèse.

Les deux métiers `gscore:survivor` et `gscore:watcher` (companion-mod, ModProfessions) donnent à un villageois une peau
`textures/entity/villager/profession/<nom>.png` : le client la superpose au villageois de base. La peau suit le gabarit
64x64 du modèle de villageois de Minecraft (tête, casque, nez, corps, manteau, bras croisés, jambes). Le mcmeta
`{"villager": {"hat": "full"}}` cache la tête de base : la tête et le casque viennent entièrement de cette peau.

  Survivant : combinaison de la Méridienne, blanc cassé usé, bande orange du fuselage, casque à visière fêlée, bloc
              d'oxygène dans le dos. Palette tirée de la combinaison Ad Astra du joueur (blancs verts, ombres prune).
  Veilleur  : combinaison sombre gris-bleu, liseré bleu pâle lumineux, marque hexagonale sur la poitrine, capuche-casque
              à fente de visière lumineuse.

Tout est dessiné en code (gabarit de cubes, bruit déterministe) : aucune texture d'un autre mod ni de Minecraft n'est copiée.

Commandes :
  python tools/textures/gen_survivants.py                  écrit les PNG, les mcmeta et la planche
  python tools/textures/gen_survivants.py --sans-planche   écrit seulement les PNG et les mcmeta
  python tools/textures/gen_survivants.py --planche CHEMIN écrit la planche ailleurs

Sorties : companion-mod/src/main/resources/assets/gscore/textures/entity/villager/profession/.
Dépendance : Pillow. Ne jamais éditer les PNG à la main : le script les écrase.
"""
from __future__ import annotations

import argparse
import json
import random
from pathlib import Path

from PIL import Image

RACINE = Path(__file__).resolve().parents[2]
SORTIE = RACINE / "companion-mod" / "src" / "main" / "resources" / "assets" / "gscore" / "textures" / "entity" / "villager" / "profession"
PLANCHE_PAR_DEFAUT = RACINE / ".maquettes" / "survivants" / "planche.png"

Couleur = tuple[int, int, int, int]


def c(hexa: str, a: int = 255) -> Couleur:
    return int(hexa[1:3], 16), int(hexa[3:5], 16), int(hexa[5:7], 16), a


CLAIR = (0, 0, 0, 0)

# Palette du pack : ombres prune et blancs verts de la combinaison Ad Astra, orange du fuselage de la Méridienne.
PALETTES = {
    "survivor": {
        "base": c("#c7dcd0"), "clair": c("#f1f6f2"), "ombre": c("#9babb2"), "creux": c("#7f708a"), "sombre": c("#694f62"),
        "contour": c("#45343e"), "accent": c("#d9731e"), "accent_sombre": c("#a4501a"), "poussiere": c("#8f7d63"),
        "graisse": c("#5a4b4f"), "voyant": c("#7c9e5b"), "voyant2": c("#526987"), "gant": c("#7f708a"), "botte": c("#45343e"),
        "peau": c("#c99a78"), "peau_ombre": c("#a87a5c"), "cheveux": c("#3b2c2a"), "oeil": c("#2e2121"),
        "casque": c("#d8e6dd"), "casque_ombre": c("#a9bbb6"), "fele": c("#f4fbf6"),
    },
    "watcher": {
        "base": c("#46526a"), "clair": c("#62718c"), "ombre": c("#333d52"), "creux": c("#262e40"), "sombre": c("#1d2433"),
        "contour": c("#141a26"), "accent": c("#8fd3d9"), "accent_sombre": c("#4f98a6"), "poussiere": c("#6c7388"),
        "graisse": c("#202838"), "voyant": c("#8fd3d9"), "voyant2": c("#c9a24a"), "gant": c("#262e40"), "botte": c("#1d2433"),
        "peau": c("#b98c70"), "peau_ombre": c("#9a6f57"), "cheveux": c("#cfd6dd"), "oeil": c("#8fd3d9"),
        "casque": c("#3a4660"), "casque_ombre": c("#2b3550"), "fele": c("#8fd3d9"),
    },
}


class Toile:
    """Une image 64x64 sur laquelle on peint des faces de cubes au gabarit de Minecraft."""

    def __init__(self, graine: int) -> None:
        self.img = Image.new("RGBA", (64, 64), CLAIR)
        self.hasard = random.Random(graine)

    def pixel(self, x: int, y: int, couleur: Couleur) -> None:
        if 0 <= x < 64 and 0 <= y < 64:
            self.img.putpixel((x, y), couleur)

    def rect(self, x: int, y: int, w: int, h: int, couleur: Couleur) -> None:
        for j in range(h):
            for i in range(w):
                self.pixel(x + i, y + j, couleur)

    def bruit(self, x: int, y: int, w: int, h: int, couleur: Couleur, proba: float) -> None:
        """Éclats de saleté : seulement sur des pixels déjà peints (jamais dans le vide d'une visière)."""
        for j in range(h):
            for i in range(w):
                if self.hasard.random() < proba and 0 <= x + i < 64 and 0 <= y + j < 64 and self.img.getpixel((x + i, y + j))[3] > 0:
                    self.pixel(x + i, y + j, couleur)

    def faces(self, u: int, v: int, w: int, h: int, d: int) -> dict[str, tuple[int, int, int, int]]:
        """Rectangles (x, y, largeur, hauteur) des six faces d'un cube de w x h x d dont le coin du dépliage est (u, v)."""
        return {
            "haut": (u + d, v, w, d), "bas": (u + d + w, v, w, d),
            "droite": (u, v + d, d, h), "face": (u + d, v + d, w, h),
            "gauche": (u + d + w, v + d, d, h), "dos": (u + 2 * d + w, v + d, w, h),
        }


def peindre(p: dict, nom: str) -> Image.Image:
    t = Toile(graine=4 if nom == "survivor" else 9)
    veilleur = nom == "watcher"
    tete(t, p, veilleur)
    casque(t, p, veilleur)
    nez(t, p)
    corps(t, p)
    manteau(t, p, veilleur)
    bras(t, p, veilleur)
    jambes(t, p, veilleur)
    return t.img


# ------------------------------------------------------------------ tête

def tete(t: Toile, p: dict, veilleur: bool) -> None:
    f = t.faces(0, 0, 8, 10, 8)
    # crâne : cheveux (calotte) sur le dessus, les côtés et le dos
    for nom in ("haut", "bas", "droite", "gauche", "dos"):
        x, y, w, h = f[nom]
        t.rect(x, y, w, h, p["cheveux"])
        if nom in ("droite", "gauche"):
            t.rect(x + 2, y + 4, 4, 3, p["peau"])            # oreille et tempe
            t.rect(x + 3, y + 5, 2, 1, p["peau_ombre"])
        if nom == "dos":
            t.rect(x, y + 7, w, 3, p["peau"])                # nuque
            t.rect(x, y + 7, w, 1, p["peau_ombre"])
    # visage
    x, y, w, h = f["face"]
    t.rect(x, y, w, h, p["peau"])
    t.rect(x, y, w, 2, p["cheveux"])                         # frange
    t.rect(x, y + 2, 1, 1, p["cheveux"])
    t.rect(x + 7, y + 2, 1, 1, p["cheveux"])
    t.rect(x + 1, y + 2, 6, 1, p["peau_ombre"])              # arcade
    # yeux fatigués : blanc, iris, cerne dessous
    for ex in (1, 5):
        t.rect(x + ex, y + 4, 2, 1, c("#e8e0d4"))
        t.pixel(x + ex + (1 if ex == 1 else 0), y + 4, p["oeil"])
        t.rect(x + ex, y + 5, 2, 1, p["peau_ombre"])
    # joues, barbe de plusieurs jours, bouche
    t.rect(x, y + 6, w, 4, p["peau"])
    t.bruit(x, y + 6, w, 4, p["peau_ombre"], 0.35)
    t.rect(x + 2, y + 8, 4, 1, p["peau_ombre"])
    t.rect(x + 3, y + 9, 2, 1, p["peau_ombre"])
    if veilleur:
        t.rect(x, y, w, 2, p["cheveux"])                     # cheveux blancs sous la capuche
        t.rect(x + 1, y + 6, 1, 3, p["cheveux"])
        t.rect(x + 6, y + 6, 1, 3, p["cheveux"])


# ------------------------------------------------------------------ casque (couche « chapeau », cube de 8x10x8 agrandi)

def casque(t: Toile, p: dict, veilleur: bool) -> None:
    f = t.faces(32, 0, 8, 10, 8)
    coque, ombre = p["casque"], p["casque_ombre"]
    for nom in ("haut", "bas", "droite", "gauche", "dos"):
        x, y, w, h = f[nom]
        t.rect(x, y, w, h, coque)
        t.rect(x, y, w, 1, ombre) if nom not in ("haut", "bas") else None
    # dessus : bande centrale
    x, y, w, h = f["haut"]
    t.rect(x + 3, y, 2, h, p["accent"])
    t.rect(x + 3, y, 2, 1, p["accent_sombre"])
    t.rect(x, y, w, 1, ombre)
    t.rect(x, y + h - 1, w, 1, ombre)
    t.rect(x, y, 1, h, ombre)
    t.rect(x + w - 1, y, 1, h, ombre)
    # dessous : collerette
    x, y, w, h = f["bas"]
    t.rect(x, y, w, h, p["creux"])
    # côtés : bande, joint de collerette, prise d'air
    for nom in ("droite", "gauche"):
        x, y, w, h = f[nom]
        t.rect(x, y + 3, w, 1, p["accent"] if not veilleur else p["accent_sombre"])
        t.rect(x, y + 8, w, 2, p["creux"])
        t.rect(x + 2, y + 5, 4, 2, ombre)
        t.rect(x + 3, y + 5, 2, 1, p["contour"])
        t.bruit(x, y, w, 8, p["poussiere"], 0.10)
    x, y, w, h = f["dos"]
    t.rect(x, y + 3, w, 1, p["accent"] if not veilleur else p["accent_sombre"])
    t.rect(x, y + 8, w, 2, p["creux"])
    t.rect(x + 2, y + 5, 4, 2, ombre)
    t.rect(x + 3, y + 5, 2, 1, p["contour"])
    t.bruit(x, y, w, 8, p["poussiere"], 0.10)
    # face : cadre plein, visière transparente (le visage se voit au travers)
    x, y, w, h = f["face"]
    t.rect(x, y, w, h, coque)
    t.rect(x, y, w, 1, ombre)
    t.rect(x, y + 1, w, 1, p["accent"] if not veilleur else p["accent_sombre"])
    if veilleur:
        # capuche : fente étroite, liseré lumineux autour
        t.rect(x + 1, y + 3, 6, 4, CLAIR)
        t.rect(x + 1, y + 2, 6, 1, p["accent"])
        t.rect(x + 1, y + 7, 6, 1, p["accent_sombre"])
        t.rect(x, y + 2, 1, 6, ombre)
        t.rect(x + 7, y + 2, 1, 6, ombre)
        t.pixel(x + 1, y + 3, p["accent"])
        t.pixel(x + 6, y + 3, p["accent"])
    else:
        t.rect(x + 1, y + 2, 6, 6, CLAIR)
        t.rect(x, y + 2, 1, 6, ombre)
        t.rect(x + 7, y + 2, 1, 6, ombre)
        t.rect(x + 1, y + 2, 6, 1, p["contour"])
        t.rect(x + 1, y + 7, 6, 1, p["contour"])
        # fêlure en diagonale sur la visière
        for k in range(4):
            t.pixel(x + 5 - k, y + 3 + k, p["fele"])
        t.pixel(x + 6, y + 3, p["fele"])
        t.pixel(x + 2, y + 6, p["fele"])
    t.rect(x, y + 8, w, 2, p["creux"])
    t.rect(x + 1, y + 8, w - 2, 1, p["sombre"])
    t.bruit(x, y, w, 2, p["poussiere"], 0.12)
    # rebord (le grand disque de chapeau reste vide : un casque n'a pas de bord)


def nez(t: Toile, p: dict) -> None:
    f = t.faces(24, 0, 2, 4, 2)
    for nom, (x, y, w, h) in f.items():
        t.rect(x, y, w, h, p["peau"])
    x, y, w, h = f["face"]
    t.rect(x, y + h - 1, w, 1, p["peau_ombre"])


# ------------------------------------------------------------------ corps, manteau (combinaison), bras, jambes

def corps(t: Toile, p: dict) -> None:
    f = t.faces(16, 20, 8, 12, 6)
    for nom, (x, y, w, h) in f.items():
        t.rect(x, y, w, h, p["ombre"])
        t.rect(x, y, w, 1, p["creux"])


def manteau(t: Toile, p: dict, veilleur: bool) -> None:
    """La combinaison : torse et jupe de combinaison (cube de 8x20x6 agrandi), la face avant porte les repères."""
    f = t.faces(0, 38, 8, 20, 6)
    base, ombre, creux = p["base"], p["ombre"], p["creux"]
    for nom, (x, y, w, h) in f.items():
        t.rect(x, y, w, h, base)
    # haut : collerette
    x, y, w, h = f["haut"]
    t.rect(x, y, w, h, creux)
    t.rect(x + 1, y + 1, w - 2, h - 2, ombre)
    x, y, w, h = f["bas"]
    t.rect(x, y, w, h, creux)

    def bandes(x: int, y: int, w: int, dos: bool = False) -> None:
        # collerette, épaules, bande de fuselage, ceinture, ourlets
        t.rect(x, y, w, 1, creux)
        t.rect(x, y + 1, w, 1, ombre)
        t.rect(x, y + 4, w, 2, p["accent"] if not veilleur else p["accent_sombre"])
        t.rect(x, y + 4, w, 1, p["accent"])
        t.rect(x, y + 12, w, 2, p["contour"])
        t.rect(x, y + 14, w, 1, creux)
        t.rect(x, y + 18, w, 2, creux)
        t.rect(x, y + 19, w, 1, p["sombre"])

    x, y, w, h = f["face"]
    bandes(x, y, w)
    t.rect(x + 3, y + 1, 2, 3, ombre)                         # fermeture éclair : sillon central
    t.rect(x + 3, y + 6, 2, 6, ombre)
    t.rect(x + 3, y + 6, 1, 6, creux)
    # écusson de la poitrine : voyants (vert et bleu) chez le survivant, hexagone lumineux chez le Veilleur
    if veilleur:
        for dx, dy in ((1, 0), (2, 0), (0, 1), (3, 1), (0, 2), (3, 2), (1, 3), (2, 3)):
            t.pixel(x + 1 + dx, y + 7 + dy, p["accent"])
        t.pixel(x + 5, y + 8, p["voyant2"])
    else:
        t.rect(x + 1, y + 7, 2, 2, p["clair"])
        t.pixel(x + 1, y + 7, p["voyant"])
        t.pixel(x + 2, y + 8, p["voyant2"])
        t.rect(x + 5, y + 7, 2, 1, p["accent_sombre"])         # pièce cousue
        t.rect(x + 5, y + 8, 2, 1, p["accent"])
    t.rect(x + 3, y + 12, 2, 2, p["accent"] if not veilleur else p["voyant2"])  # boucle de ceinture
    t.rect(x + 3, y + 12, 2, 1, p["clair"] if not veilleur else p["accent"])
    # genoux rapiécés sur la jupe
    t.rect(x + 1, y + 15, 2, 2, p["ombre"])
    t.rect(x + 5, y + 16, 2, 2, p["ombre"])
    t.bruit(x, y + 8, w, 12, p["poussiere"], 0.14)
    t.bruit(x, y + 12, w, 8, p["graisse"], 0.07)
    t.bruit(x, y, w, 8, p["clair"], 0.06)

    for nom in ("droite", "gauche"):
        x, y, w, h = f[nom]
        bandes(x, y, w)
        t.rect(x + 2, y + 7, 2, 4, ombre)                      # poche
        t.bruit(x, y + 8, w, 12, p["poussiere"], 0.14)

    # dos : bloc d'oxygène (réservoir, sangles, valve)
    x, y, w, h = f["dos"]
    bandes(x, y, w, dos=True)
    t.rect(x + 1, y + 2, 6, 11, ombre)
    t.rect(x + 2, y + 3, 4, 9, p["base"] if not veilleur else p["clair"])
    t.rect(x + 2, y + 3, 1, 9, p["clair"] if not veilleur else p["accent_sombre"])
    t.rect(x + 2, y + 6, 4, 1, creux)
    t.rect(x + 2, y + 9, 4, 1, creux)
    t.rect(x + 3, y + 1, 2, 1, p["accent"])                    # valve
    t.rect(x + 1, y + 2, 1, 10, p["contour"])                  # sangles
    t.rect(x + 6, y + 2, 1, 10, p["contour"])
    t.pixel(x + 5, y + 4, p["voyant"] if not veilleur else p["accent"])
    t.bruit(x, y + 8, w, 12, p["poussiere"], 0.14)
    # bords entre faces : une ligne sombre sur le côté du manteau, pour la lecture en volume
    for nom in ("droite", "gauche"):
        x, y, w, h = f[nom]
        t.rect(x, y + 1, 1, 18, ombre)


def bras(t: Toile, p: dict, veilleur: bool) -> None:
    base, ombre = p["base"], p["ombre"]
    manche = lambda x, y, w, h: (t.rect(x, y, w, h, base), t.rect(x, y, w, 1, p["creux"]))  # noqa: E731
    for u, v in ((44, 22),):
        for nom, (x, y, w, h) in t.faces(u, v, 4, 8, 4).items():
            manche(x, y, w, h)
            t.rect(x, y + 4, w, 1, p["accent"] if not veilleur else p["accent_sombre"])  # bande de manche
            t.rect(x, y + 5, w, 1, p["creux"])
            t.rect(x, y + 6, w, 2, p["gant"])                  # gant
            t.rect(x, y + 7, w, 1, p["contour"])
            t.bruit(x, y, w, h, p["poussiere"], 0.14)
        # épaule : plaque sur la face du haut
        x, y, w, h = t.faces(u, v, 4, 8, 4)["haut"]
        t.rect(x, y, w, h, p["creux"])
    # barre des bras croisés (40, 38) 8x4x4
    for nom, (x, y, w, h) in t.faces(40, 38, 8, 4, 4).items():
        manche(x, y, w, h)
        t.bruit(x, y, w, h, p["poussiere"], 0.12)
    x, y, w, h = t.faces(40, 38, 8, 4, 4)["face"]
    t.rect(x + 2, y + 1, 4, 3, p["gant"])
    t.rect(x + 2, y + 1, 4, 1, p["contour"])
    t.rect(x + 4, y + 1, 1, 3, p["creux"])


def jambes(t: Toile, p: dict, veilleur: bool) -> None:
    for nom, (x, y, w, h) in t.faces(0, 22, 4, 12, 4).items():
        if nom in ("haut", "bas"):
            t.rect(x, y, w, h, p["creux"])
            continue
        t.rect(x, y, w, h, p["base"])
        t.rect(x, y + 6, w, 2, p["ombre"])                     # genouillère
        t.rect(x, y + 6, w, 1, p["creux"])
        t.rect(x, y + 9, w, 3, p["botte"])                     # botte
        t.rect(x, y + 9, w, 1, p["creux"])
        t.rect(x, y + 11, w, 1, p["contour"])
        t.bruit(x, y, w, 9, p["poussiere"], 0.12)
        t.bruit(x, y + 9, w, 3, p["poussiere"], 0.20)


# ------------------------------------------------------------------ planche

def vue(img: Image.Image, dos: bool) -> Image.Image:
    """Le villageois à plat, vu de face ou de dos : tête, casque, nez, manteau, bras croisés, jambes (superposés comme en jeu)."""
    toile = Image.new("RGBA", (24, 32), (0, 0, 0, 0))

    def decoupe(x: int, y: int, w: int, h: int) -> Image.Image:
        return img.crop((x, y, x + w, y + h))

    def colle(im: Image.Image, x: int, y: int) -> None:
        toile.alpha_composite(im, (x, y))

    # coordonnées en pixels du modèle : tête de 8 de large centrée, le sommet du casque à y = 0 de la vue
    colle(decoupe(16, 20, 8, 12), 8, 10)                     # corps (sous le manteau)
    if dos:
        colle(decoupe(12, 26, 4, 12), 8, 22)                 # jambes (dos)
        colle(decoupe(12, 26, 4, 12), 12, 22)
        colle(decoupe(20, 44, 8, 20), 8, 10)                 # dos du manteau : bloc d'oxygène
        colle(decoupe(24, 8, 8, 10), 8, 0)                   # arrière de la tête
        colle(decoupe(56, 8, 8, 10), 8, 0)                   # arrière du casque
        colle(decoupe(56, 30, 4, 8), 4, 11)                  # bras
        colle(decoupe(56, 30, 4, 8).transpose(Image.FLIP_LEFT_RIGHT), 16, 11)
    else:
        colle(decoupe(4, 26, 4, 12), 8, 22)                  # jambes
        colle(decoupe(4, 26, 4, 12), 12, 22)
        colle(decoupe(6, 44, 8, 20), 8, 10)                  # manteau
        colle(decoupe(8, 8, 8, 10), 8, 0)                    # visage
        colle(decoupe(26, 2, 2, 4), 11, 7)                   # nez
        colle(decoupe(44, 42, 8, 4), 8, 15)  # bras croisés (barre)
        colle(decoupe(48, 30, 4, 8), 4, 11)                  # bras
        colle(decoupe(48, 30, 4, 8).transpose(Image.FLIP_LEFT_RIGHT), 16, 11)
        colle(decoupe(40, 8, 8, 10), 8, 0)                   # casque (visière transparente)
    return toile


def planche(images: dict[str, Image.Image], sortie: Path) -> None:
    sortie.parent.mkdir(parents=True, exist_ok=True)
    E_TEX, E_VUE, MARGE = 6, 10, 20
    fond = (92, 92, 104, 255)
    largeur = MARGE + len(images) * (64 * E_TEX + 24 * E_VUE * 2 + MARGE * 3)
    hauteur = MARGE * 2 + 64 * E_TEX
    sheet = Image.new("RGBA", (largeur, hauteur), fond)
    x = MARGE
    for nom, img in images.items():
        grande = img.resize((64 * E_TEX, 64 * E_TEX), Image.NEAREST)
        carreaux = Image.new("RGBA", grande.size, (70, 70, 80, 255))
        for j in range(0, 64 * E_TEX, 16):
            for i in range(0, 64 * E_TEX, 16):
                if (i // 16 + j // 16) % 2:
                    carreaux.paste((78, 78, 90, 255), (i, j, i + 16, j + 16))
        carreaux.alpha_composite(grande)
        sheet.paste(carreaux, (x, MARGE))
        x += 64 * E_TEX + MARGE
        for dos in (False, True):
            v = vue(img, dos).resize((24 * E_VUE, 32 * E_VUE), Image.NEAREST)
            sheet.alpha_composite(v, (x, MARGE + 20))
            x += 24 * E_VUE + MARGE // 2
        x += MARGE
    sheet.save(sortie)


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--sans-planche", action="store_true")
    ap.add_argument("--planche", type=Path, default=PLANCHE_PAR_DEFAUT)
    args = ap.parse_args()
    SORTIE.mkdir(parents=True, exist_ok=True)
    images = {}
    for nom, palette in PALETTES.items():
        img = peindre(palette, nom)
        img.save(SORTIE / f"{nom}.png")
        (SORTIE / f"{nom}.png.mcmeta").write_text(json.dumps({"villager": {"hat": "full"}}) + "\n", encoding="utf-8", newline="\n")
        images[nom] = img
        print("écrit", SORTIE / f"{nom}.png")
    if not args.sans_planche:
        planche(images, args.planche)
        print("planche", args.planche)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
