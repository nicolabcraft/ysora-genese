# Pierre et pierre taillée d'Ysora : motif vanilla conservé, teinte et luminosité du régolithe de base gscore.
# (2026-12-04 : remplace le « basalte froid » bleuté, trop loin du régolithe gris neutre.)
#
# Usage :
#   python tools/textures/teinte_pierre.py <dossier textures/block vanilla> [--avant <dossier des PNG actuels> --planche <sortie.png>]
#
# <dossier vanilla> : textures/block extrait du jar client 1.21.1 (stone.png, cobblestone.png).
# Méthode : la luminance de chaque pixel vanilla est recentrée sur la moyenne du régolithe
# (companion-mod/.../textures/block/regolith.png), puis colorée avec la couleur moyenne du régolithe.
#   pierre         : même écart de luminance que le régolithe (le motif vanilla est déjà doux)
#   pierre taillée : écart propre au motif vanilla réduit à 90 %, pour garder les joints lisibles
# --avant et --planche : planche avant / après en tuiles 3 x 3 (actuel, nouveau, régolithe de référence).
import argparse
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

RACINE = Path(__file__).resolve().parents[2]
SORTIE = RACINE / "pack/overrides/kubejs/assets/minecraft/textures/block"
REGOLITHE = RACINE / "companion-mod/src/main/resources/assets/gscore/textures/block/regolith.png"
NOMS = ("stone", "cobblestone")
ECART_PIERRE_TAILLEE = 0.9  # fraction de l'écart de luminance vanilla


def rgb(im):
    return np.array(im.convert("RGBA")).astype(float)[..., :3]


def lab(c):
    """CIE Lab (D65) d'une couleur sRGB 0..255, pour chiffrer les écarts de teinte."""
    c = np.asarray(c, float) / 255
    c = np.where(c > 0.04045, ((c + 0.055) / 1.055) ** 2.4, c / 12.92)
    x = (c @ np.array([0.4124, 0.3576, 0.1805])) / 0.95047
    y = c @ np.array([0.2126, 0.7152, 0.0722])
    z = (c @ np.array([0.0193, 0.1192, 0.9505])) / 1.08883
    f = lambda t: np.where(t > 0.008856, np.cbrt(t), 7.787 * t + 16 / 116)
    fx, fy, fz = f(x), f(y), f(z)
    return np.array([116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)])


def mesures(im):
    a = rgb(im).reshape(-1, 3)
    lum = a.mean(axis=1)
    return {"moyenne": a.mean(axis=0), "lum": lum.mean(), "ecart": lum.std()}


def ecart_teinte(im, ref):
    """Delta E (CIE76) entre la couleur moyenne de la tuile et celle du régolithe, et écarts de luminosité."""
    m, r = mesures(im), mesures(ref)
    return {"deltaE": float(np.linalg.norm(lab(m["moyenne"]) - lab(r["moyenne"]))),
            "dlum": float(m["lum"] - r["lum"]), "decart": float(m["ecart"] - r["ecart"])}


def teinte(im, ref, ecart_cible=None):
    r = mesures(ref)
    src = im.convert("RGBA")
    a = np.array(src).astype(float)
    lum = a[..., :3].mean(axis=2)
    ecart_src = lum.std()
    ecart = r["ecart"] if ecart_cible is None else ecart_cible * ecart_src
    nouv = r["lum"] + (lum - lum.mean()) * (ecart / ecart_src)
    couleur = r["moyenne"] / r["moyenne"].mean()  # teinte du régolithe, luminance 1
    a[..., :3] = np.clip(nouv[..., None] * couleur[None, None, :], 0, 255).round()
    return Image.fromarray(a.astype(np.uint8), "RGBA")


def generer(src):
    ref = Image.open(REGOLITHE)
    sorties = {}
    for nom in NOMS:
        vanilla = Image.open(src / f"{nom}.png")
        sorties[nom] = teinte(vanilla, ref, None if nom == "stone" else ECART_PIERRE_TAILLEE)
    return ref, sorties


def police_lisible(taille):
    """Police avec accents (la police par défaut de Pillow n'en a pas)."""
    for nom in ("segoeui.ttf", "arial.ttf", "DejaVuSans.ttf"):
        try:
            return ImageFont.truetype(nom, taille)
        except OSError:
            pass
    return ImageFont.load_default(size=taille)


def planche(avant_dir, ref, sorties, chemin):
    tuile, pas = 16 * 4, 3          # tuile agrandie x4, bloc de 3 x 3 tuiles
    police, petite = police_lisible(15), police_lisible(12)
    bloc, marge, gauche, haut = tuile * pas, 16, 150, 48
    W = gauche + 3 * bloc + 4 * marge
    H = haut + 2 * (bloc + 44) + marge
    img = Image.new("RGBA", (W, H), (30, 32, 38, 255))
    d = ImageDraw.Draw(img)
    for i, titre in enumerate(("Actuel (basalte froid)", "Nouveau", "Régolithe de référence")):
        d.text((gauche + marge + i * (bloc + marge), 14), titre, font=police, fill=(235, 235, 240))
    regol = ref.convert("RGBA")
    for r, (nom, libelle) in enumerate((("stone", "Pierre"), ("cobblestone", "Pierre taillée"))):
        y0 = haut + r * (bloc + 44)
        d.text((12, y0 + bloc // 2 - 8), libelle, font=police, fill=(235, 235, 240))
        cols = (Image.open(avant_dir / f"{nom}.png").convert("RGBA"), sorties[nom], regol)
        for c, tex in enumerate(cols):
            x0 = gauche + marge + c * (bloc + marge)
            big = tex.resize((tuile, tuile), Image.NEAREST)
            for ty in range(pas):
                for tx in range(pas):
                    img.alpha_composite(big, (x0 + tx * tuile, y0 + ty * tuile))
            e = ecart_teinte(tex, ref)
            txt = "référence" if c == 2 else f"écart de teinte {e['deltaE']:.1f}   luminosité {e['dlum']:+.1f}"
            d.text((x0, y0 + bloc + 6), txt, font=petite, fill=(190, 192, 200))
    chemin.parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGB").save(chemin)
    print(chemin)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("vanilla", type=Path)
    ap.add_argument("--avant", type=Path)
    ap.add_argument("--planche", type=Path)
    a = ap.parse_args()
    ref, sorties = generer(a.vanilla)
    if a.planche:
        if not a.avant:
            ap.error("--planche demande --avant")
        planche(a.avant, ref, sorties, a.planche)
    SORTIE.mkdir(parents=True, exist_ok=True)
    for nom, im in sorties.items():
        im.save(SORTIE / f"{nom}.png")
        e = ecart_teinte(im, ref)
        print(SORTIE / f"{nom}.png", f"deltaE {e['deltaE']:.2f}", f"dlum {e['dlum']:+.2f}", f"decart {e['decart']:+.2f}")


if __name__ == "__main__":
    main()
