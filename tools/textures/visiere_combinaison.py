#!/usr/bin/env python3
"""Visière de la combinaison Ad Astra (space_suit, netherite_space_suit, jet_suit) : trois propositions.

Pourquoi : le calque d'armure de Minecraft (armorCutoutNoCull) ne sait pas faire de transparence partielle.
La visière d'origine (texels à alpha 102) sortait en bloc blanc opaque, on l'a donc effacée (tête nue).
Les propositions B et C (historique) sont dessinées avec des texels pleins (alpha 255) ou absents (alpha 0).
L'option A est faite pour la vraie transparence : le mixin SpaceSuitVisorMixin du mod compagnon dessine la visière
avec entityTranslucentCull, le verre fumé a donc un alpha partiel (environ 45 à 57 %, reflets plus opaques) et le
cadre est plein. Sans le mixin, les texels partiels sortent opaques : visière sombre pleine, sans plantage.

Zone peinte, calque 64x64, boîte « visor » d'Ad Astra (texOffs 32,0, 8x8x8, déformation 1,0) :
  face avant (40..47, 8..15), joue droite (34..39, 8..15), joue gauche (48..53, 8..15), dessus (40..47, 0..7).
Le reste de la texture (casque, corps) n'est pas touché.

Usage :
  python tools/textures/visiere_combinaison.py generer SORTIE --jar adastra-1.21.1-1.16.26-neoforge.jar
      écrit SORTIE/option-a|b|c/{entity/armor,item}/... (PNG prêts à copier)
  python tools/textures/visiere_combinaison.py planches SORTIE --jar ... --peau steve.png
      écrit SORTIE/planches/option-a|b|c-corps.png, -tete.png, actuel-*.png (feuilles d'images pour la maquette)
  python tools/textures/visiere_combinaison.py appliquer A|B|C --jar ...
      copie l'option choisie dans pack/overrides/kubejs/assets/ad_astra/textures/
  (A : texture translucide, a besoin du mixin ; B et C : texels pleins ou vides)

--jar accepte le jar d'Ad Astra ou le dossier assets/ad_astra déjà extrait.
"""
from __future__ import annotations

import argparse
import io
import sys
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from rendu_joueur import charger_joueur, rendre  # noqa: E402

RACINE = Path(__file__).resolve().parents[2]
SORTIE_PACK = RACINE / "pack/overrides/kubejs/assets/ad_astra/textures"
COMBINAISONS = ("space_suit", "netherite_space_suit", "jet_suit")
CASQUES = ("space_helmet", "netherite_space_helmet", "jet_suit_helmet")
OPTIONS = ("A", "B", "C")
ZONE_VISIERE = (32, 0, 64, 16)  # x0, y0, x1, y1


# --------------------------------------------------------------------------- lecture des originaux
def lire(jar: Path, chemin: str) -> Image.Image:
    """Lit assets/ad_astra/<chemin> dans le jar ou dans un dossier déjà extrait."""
    if jar.is_dir():
        data = (jar / chemin).read_bytes()
    else:
        with zipfile.ZipFile(jar) as z:
            data = z.read("assets/ad_astra/" + chemin)
    return Image.open(io.BytesIO(data)).convert("RGBA")


def base_armure(jar: Path, nom: str) -> Image.Image:
    """Texture d'origine sans les texels semi-transparents de la visière (comme l'override actuel)."""
    im = lire(jar, f"textures/entity/armor/{nom}.png")
    a = np.array(im)
    x0, y0, x1, y1 = ZONE_VISIERE
    zone = a[y0:y1, x0:x1]
    zone[(zone[..., 3] > 0) & (zone[..., 3] < 255)] = 0
    return Image.fromarray(a, "RGBA")


def teintes_coque(im: Image.Image):
    """Trois teintes (sombre, base, claire) de la coque du casque de cette combinaison."""
    a = np.array(im)[0:16, 0:32].reshape(-1, 4)
    a = a[a[:, 3] == 255][:, :3]
    uniques, nb = np.unique(a, axis=0, return_counts=True)
    uniques = [tuple(int(v) for v in u) for u, n in zip(uniques, nb) if n >= 4]
    uniques.sort(key=lambda c: 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2])
    return uniques[0], uniques[min(1, len(uniques) - 1)], uniques[min(3, len(uniques) - 1)]


# --------------------------------------------------------------------------- dessin
def mix(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return tuple(round(a + (b - a) * t) for a, b in zip(c1, c2))


def sombre(c, k):
    return tuple(round(v * k) for v in c)


class Pinceau:
    """Écrit des texels dans la zone de la visière, en coordonnées de la face avant et des joues."""

    def __init__(self, im: Image.Image):
        self.px = im.load()

    def pose(self, x, y, c, alpha=255):
        self.px[x, y] = (*c, alpha)

    def vide(self, x, y):
        self.px[x, y] = (0, 0, 0, 0)

    # face avant : fx, fy dans 0..7
    def avant(self, fx, fy, c, alpha=255):
        self.pose(40 + fx, 8 + fy, c, alpha)

    def avant_vide(self, fx, fy):
        self.vide(40 + fx, 8 + fy)

    # joues : cf = distance au bord avant (0 contre l'avant), fy dans 0..7
    def droite(self, cf, fy, c, alpha=255):
        self.pose(39 - cf, 8 + fy, c, alpha)

    def gauche(self, cf, fy, c, alpha=255):
        self.pose(48 + cf, 8 + fy, c, alpha)

    # dessus : dx, dy dans 0..7, dy = 7 contre l'avant
    def dessus(self, dx, dy, c, alpha=255):
        self.pose(40 + dx, dy, c, alpha)


def cf_max(fy):
    """Profondeur des joues : arrondi des angles bas, comme la visière d'origine."""
    return 5 if fy <= 5 else (4 if fy == 6 else 3)


def mur_joues():
    """Itère (cote, cf, fy) sur toutes les cases des deux joues."""
    for fy in range(8):
        for cf in range(cf_max(fy) + 1):
            yield "d", cf, fy
            yield "g", cf, fy


def peindre_dessus(p: Pinceau, teintes):
    sombre_, base, clair = teintes
    for dy in range(2, 8):  # lignes 0 et 1 : bande arrière, déjà couverte par la coque
        for dx in range(8):
            c = mix(base, clair, 0.35 + 0.35 * ((dx * 3 + dy * 5) % 4 == 0))
            if dy == 7:
                c = sombre_
            elif dy == 6:
                c = mix(base, sombre_, 0.35)
            p.dessus(dx, dy, c)


# --- A : verre fumé, translucide ------------------------------------------------------------
# Alpha du verre (0..255) : 112 en haut du verre, 146 en bas (44 % à 57 %), reflets plus opaques.
ALPHA_VERRE_HAUT, ALPHA_VERRE_BAS = 112, 146
ALPHA_TRAIT, ALPHA_TRAIT_LEGER, ALPHA_ECLAT = 205, 168, 238


def option_a(p: Pinceau, t):
    sombre_, base, clair = t
    haut, bas = (46, 62, 96), (14, 19, 34)
    trait, eclat = (118, 150, 196), (214, 232, 255)

    def verre(w, fy, cf=0):
        """Couleur et alpha d'un texel de verre."""
        k = (fy - 1) / 6
        c = mix(haut, bas, k)
        c = sombre(c, 1 - 0.05 * cf)
        alpha = round(ALPHA_VERRE_HAUT + (ALPHA_VERRE_BAS - ALPHA_VERRE_HAUT) * k)
        d = w - fy * 1.2
        if 1.0 <= d < 2.4 and 1 <= fy <= 6:
            if d < 2.0:
                c, alpha = trait, ALPHA_TRAIT
            else:
                c, alpha = mix(trait, c, 0.5), ALPHA_TRAIT_LEGER
        if 3.6 <= d < 4.2 and 2 <= fy <= 6:
            c, alpha = mix(c, trait, 0.45), max(alpha, ALPHA_TRAIT_LEGER - 24)
        return c, alpha

    for fy in range(8):
        for fx in range(8):
            if fy == 0:
                p.avant(fx, fy, mix(base, clair, 0.6))
            elif fy == 7:
                p.avant(fx, fy, sombre_)
            else:
                p.avant(fx, fy, *verre(fx, fy))
    p.avant(1, 1, eclat, ALPHA_ECLAT)
    for cote, cf, fy in mur_joues():
        poser = p.droite if cote == "d" else p.gauche
        if fy == 0:
            poser(cf, fy, mix(base, clair, 0.6))
        elif fy == 7 or cf == cf_max(fy):
            poser(cf, fy, sombre_ if fy == 7 else base)
        else:
            poser(cf, fy, *verre(-1 - cf if cote == "d" else 8 + cf, fy, cf))


# --- B : reflet doré --------------------------------------------------------------------------
def option_b(p: Pinceau, t):
    sombre_, base, clair = t
    ciel, or_clair, or_, or_fonce, horizon = (255, 238, 176), (246, 200, 84), (224, 160, 44), (160, 98, 26), (92, 58, 24)

    def miroir(w, fy, cf=0):
        if fy <= 3:
            c = mix(ciel, or_clair, (fy - 1) / 3)
        elif fy == 4:
            c = horizon
        else:
            c = mix(or_, or_fonce, (fy - 5) / 2)
        c = sombre(c, 1 - 0.045 * cf)
        if fy >= 5 and (w * 7 + fy * 3) % 5 == 0:   # petits reflets du relief lunaire
            c = mix(c, or_clair, 0.55)
        return c

    for fy in range(8):
        for fx in range(8):
            if fy == 0:
                c = mix(base, clair, 0.6)
            elif fy == 7:
                c = sombre_
            else:
                c = miroir(fx, fy)
            p.avant(fx, fy, c)
    for (x, y) in ((2, 1), (3, 1), (2, 2)):
        p.avant(x, y, (255, 255, 250))
    p.avant(6, 2, (255, 250, 214))
    for cote, cf, fy in mur_joues():
        if fy == 0:
            c = mix(base, clair, 0.6)
        elif fy == 7 or cf == cf_max(fy):
            c = sombre_ if fy == 7 else base
        else:
            c = miroir(-1 - cf if cote == "d" else 8 + cf, fy, cf)
        (p.droite if cote == "d" else p.gauche)(cf, fy, c)


# --- C : verre ambre ajouré, cadre graphite ---------------------------------------------------------
def option_c(p: Pinceau, t):
    graphite, rebord, rivet = (38, 34, 44), (84, 76, 92), (176, 164, 176)
    ambre_h, ambre_b = (255, 196, 84), (206, 112, 26)
    for fy in range(8):
        for fx in range(8):
            if fy == 0:   # arcade du front, en verre ambre sur deux lignes
                c = mix(ambre_h, ambre_b, fx / 7) if 0 < fx < 7 else rivet
                p.avant(fx, fy, c)
            elif fy == 1:
                p.avant(fx, fy, graphite if fx in (0, 7) else mix(ambre_b, graphite, 0.55))
            elif fy == 7:
                p.avant(fx, fy, rivet if fx in (0, 7) else rebord)
            elif fx in (0, 7):
                p.avant(fx, fy, graphite)
            elif (fx + fy) % 2 == 0:   # verre ambre en damier : un texel sur deux, le visage reste visible
                p.avant(fx, fy, mix(ambre_h, ambre_b, (fy - 2) / 4))
            else:
                p.avant_vide(fx, fy)
    for fx, fy in ((2, 2), (3, 3)):
        p.avant(fx, fy, (255, 228, 160))
    p.avant(0, 4, rivet)
    p.avant(7, 4, rivet)
    for cote, cf, fy in mur_joues():
        poser = p.droite if cote == "d" else p.gauche
        if fy == 0:
            poser(cf, fy, mix(ambre_h, ambre_b, 0.5))
        elif fy == 1:
            poser(cf, fy, mix(ambre_b, graphite, 0.55))
        elif fy == 7:
            poser(cf, fy, rebord)
        elif cf == 0 or cf == cf_max(fy):
            poser(cf, fy, graphite)
        else:
            p.vide(*((39 - cf, 8 + fy) if cote == "d" else (48 + cf, 8 + fy)))


STYLES = {"A": option_a, "B": option_b, "C": option_c}


def armure_option(base: Image.Image, option: str) -> Image.Image:
    im = base.copy()
    t = teintes_coque(im)
    p = Pinceau(im)
    peindre_dessus(p, t)
    STYLES[option](p, t)
    return im


# --------------------------------------------------------------------------- icônes d'inventaire
def masque_verre_icone(im: Image.Image, nom: str) -> np.ndarray:
    a = np.array(im)
    if nom == "space_helmet":
        verre = {(161, 158, 191), (188, 183, 204), (221, 218, 229), (255, 255, 255)}
        m = np.zeros(a.shape[:2], bool)
        for y in range(a.shape[0]):
            for x in range(a.shape[1]):
                if tuple(int(v) for v in a[y, x, :3]) in verre and a[y, x, 3] == 255:
                    m[y, x] = True
        return m
    # casques creux : cases transparentes enfermées par le contour
    libre = a[..., 3] == 0
    ext = np.zeros_like(libre)
    pile = [(y, x) for y in range(16) for x in range(16)
            if (y in (0, 15) or x in (0, 15)) and libre[y, x]]
    while pile:
        y, x = pile.pop()
        if ext[y, x] or not libre[y, x]:
            continue
        ext[y, x] = True
        for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= y + dy < 16 and 0 <= x + dx < 16:
                pile.append((y + dy, x + dx))
    return libre & ~ext


def icone_option(im: Image.Image, nom: str, option: str, t) -> Image.Image:
    m = masque_verre_icone(im, nom)
    ys, xs = np.where(m)
    out = im.copy()
    px = out.load()
    x0, x1, y0, y1 = xs.min(), xs.max(), ys.min(), ys.max()
    for y, x in zip(ys, xs):
        gx = (x - x0) / max(1, x1 - x0)
        gy = (y - y0) / max(1, y1 - y0)
        if option == "A":
            c = mix((52, 70, 108), (14, 19, 34), gy)
            d = (x - x0) - (y - y0) * 1.0
            if 1.0 <= d < 2.4:
                c = (118, 150, 196)
            if (x, y) == (x0 + 1, y0 + 1):
                c = (214, 232, 255)
        elif option == "B":
            if gy < 0.5:
                c = mix((255, 238, 176), (246, 200, 84), gy * 2)
            elif gy < 0.62:
                c = (92, 58, 24)
            else:
                c = mix((224, 160, 44), (160, 98, 26), (gy - 0.62) / 0.38)
            if (x, y) in ((x0 + 1, y0 + 1), (x0 + 2, y0 + 1), (x0 + 1, y0 + 2)):
                c = (255, 255, 250)
        else:
            c = mix((255, 196, 84), (206, 112, 26), gy)
            if (x - x0) - (y - y0) in (0, 1):
                c = (255, 228, 160)
            bord = any(not (0 <= y + dy < 16 and 0 <= x + dx < 16 and m[y + dy, x + dx])
                       for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if bord:   # cadre graphite autour du verre
                c = (38, 34, 44)
        px[x, y] = (*c, 255)
    return out


# --------------------------------------------------------------------------- planches pour la maquette
def planches(jar: Path, peau: Path, sortie: Path, angles=12):
    """Feuilles d'images (une image par pas de 360/angles degrés, côte à côte) pour la maquette.

    <nom>-corps.png : joueur entier en combinaison spatiale, <nom>-tete-<combinaison>.png : gros plan de la tête.
    nom = actuel (tête nue, état du pack), a, b, c.
    """
    sortie.mkdir(parents=True, exist_ok=True)
    for nom in ("actuel", *(o.lower() for o in OPTIONS)):
        for suit in COMBINAISONS:
            tex = base_armure(jar, suit)
            if nom != "actuel":
                tex = armure_option(tex, nom.upper())
            tmp = sortie / "_tmp.png"
            tex.save(tmp)
            cubes = charger_joueur(peau, tmp)
            tmp.unlink()
            tete = Image.new("RGBA", (angles * 240, 240))
            for i in range(angles):
                tete.paste(rendre(cubes, i * 360 / angles, 15, (0, -4, 0), (240, 240)), (i * 240, 0))
            tete.save(sortie / f"{nom}-tete-{suit}.png", optimize=True)
            if suit == "space_suit":
                corps = Image.new("RGBA", (angles * 208, 320))
                for i in range(angles):
                    corps.paste(rendre(cubes, i * 360 / angles, 7, (0, 12.5, 0), (208, 320)), (i * 208, 0))
                corps.save(sortie / f"{nom}-corps.png", optimize=True)
        print(sortie / f"{nom}-corps.png")


# --------------------------------------------------------------------------- commandes
def generer(jar: Path, sortie: Path):
    for o in OPTIONS:
        for nom in COMBINAISONS:
            dest = sortie / f"option-{o.lower()}" / "entity/armor" / f"{nom}.png"
            dest.parent.mkdir(parents=True, exist_ok=True)
            armure_option(base_armure(jar, nom), o).save(dest)
        for nom in CASQUES:
            im = lire(jar, f"textures/item/{nom}.png")
            dest = sortie / f"option-{o.lower()}" / "item" / f"{nom}.png"
            dest.parent.mkdir(parents=True, exist_ok=True)
            icone_option(im, nom, o, None).save(dest)
        print(sortie / f"option-{o.lower()}")


def appliquer(jar: Path, option: str):
    import tempfile
    import shutil
    with tempfile.TemporaryDirectory() as tmp:
        generer(jar, Path(tmp))
        src = Path(tmp) / f"option-{option.lower()}"
        for f in src.rglob("*.png"):
            dest = SORTIE_PACK / f.relative_to(src)
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(f, dest)
            print(dest)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("commande", choices=("generer", "planches", "appliquer"))
    ap.add_argument("cible")
    ap.add_argument("--jar", required=True, type=Path)
    ap.add_argument("--peau", type=Path, help="skin 64x64 (Steve) pour les planches")
    a = ap.parse_args()
    if a.commande == "generer":
        generer(a.jar, Path(a.cible))
    elif a.commande == "planches":
        if not a.peau:
            ap.error("--peau requis pour planches")
        planches(a.jar, a.peau, Path(a.cible) / "planches")
    else:
        appliquer(a.jar, a.cible.upper())


if __name__ == "__main__":
    main()
