# Famille de pierre d'Ysora : tous les blocs de pierre prennent la teinte et la luminosité du régolithe de base gscore,
# chacun gardant son propre motif (pierre lisse, pavée, taillée, briques, pilier).
# (2026-12-04 : étend le lot précédent, qui ne traitait que stone et cobblestone, à toute la famille.)
#
# Usage :
#   python tools/textures/teinte_pierre.py <dossier textures/block vanilla> [--avant <dossier des PNG actuels> --planche <sortie.png>]
#
# <dossier vanilla> : textures/block extrait du jar client 1.21.1.
# Méthode : la luminance de chaque pixel est recentrée sur la moyenne du régolithe
# (companion-mod/.../textures/block/regolith.png), puis colorée avec la couleur moyenne du régolithe.
#   - blocs vanilla (pack/overrides/kubejs/assets/minecraft/...) : source = jar vanilla, écart de luminance du motif
#     vanilla multiplié par un facteur (1 = motif intact, 0,9 pour les joints de la pierre taillée).
#   - blocs gscore (companion-mod/.../gscore/textures/block) : source = le PNG courant, écart de luminance ABSOLU
#     (le script se relance sans dériver). La pierre de régolithe pavée perd ses joints noirs (-48) pour des joints doux.
#   - pilier : les reflets cyan des runes sont gardés tels quels (ils ne comptent pas dans la moyenne), seule la pierre est recolorée.
# Après une regénération par companion-mod/tools/gen_textures.py ou gen_guardian.py, relancer ce script.
# --avant et --planche : planche avant / après en tuiles 3 x 3 (tous les blocs de la famille) et mur de comparaison.
import argparse
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

RACINE = Path(__file__).resolve().parents[2]
PACK = RACINE / "pack/overrides/kubejs/assets/minecraft/textures/block"
GSCORE = RACINE / "companion-mod/src/main/resources/assets/gscore/textures/block"
REGOLITHE = GSCORE / "regolith.png"

# nom : (libellé, dossier de sortie, source, écart)
#   source "vanilla" lit le jar ; "courant" relit le PNG du mod.
#   écart : ("rel", f) = f x écart propre au motif ; ("abs", x) = écart de luminance imposé ; ("ref", 1) = écart du régolithe.
#   accent : True = les pixels bleu-cyan (runes) sont gardés et exclus des mesures.
FAMILLE = {
    "regolith_stone": ("Pierre de régolithe", GSCORE, "courant", ("abs", 11.0), False),
    "cobbled_regolith_stone": ("Pierre de régolithe pavée", GSCORE, "courant", ("abs", 17.0), False),
    "regolith_pillar": ("Pilier de régolithe (côté)", GSCORE, "courant", ("rel", 1.0), True),
    "regolith_pillar_top": ("Pilier de régolithe (dessus)", GSCORE, "courant", ("rel", 1.0), True),
    "stone": ("Pierre (vanilla)", PACK, "vanilla", ("ref", 1.0), False),
    "cobblestone": ("Pierre taillée (vanilla)", PACK, "vanilla", ("rel", 0.9), False),
    "stone_bricks": ("Pierre taillée en briques", PACK, "vanilla", ("rel", 0.9), False),
    "cracked_stone_bricks": ("Briques fissurées", PACK, "vanilla", ("rel", 0.9), False),
    "chiseled_stone_bricks": ("Briques ciselées", PACK, "vanilla", ("rel", 0.9), False),
    "smooth_stone": ("Pierre lisse", PACK, "vanilla", ("rel", 1.0), False),
    "smooth_stone_slab_side": ("Dalle de pierre lisse (côté)", PACK, "vanilla", ("rel", 1.0), False),
}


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


def masque_accent(im):
    """Pixels de reflet cyan (runes du pilier) : nettement plus bleus que rouges."""
    a = rgb(im)
    return (a[..., 2] - a[..., 0]) > 35


def mesures(im, accent=False):
    a = rgb(im)
    garde = ~masque_accent(im) if accent else np.ones(a.shape[:2], bool)
    p = a[garde]
    lum = p.mean(axis=1)
    return {"moyenne": p.mean(axis=0), "lum": lum.mean(), "ecart": lum.std()}


def ecart_teinte(im, ref, accent=False):
    """Delta E (CIE76) entre la couleur moyenne de la tuile et celle du régolithe, et écarts de luminosité."""
    m, r = mesures(im, accent), mesures(ref)
    return {"deltaE": float(np.linalg.norm(lab(m["moyenne"]) - lab(r["moyenne"]))),
            "dlum": float(m["lum"] - r["lum"]), "decart": float(m["ecart"] - r["ecart"])}


def teinte(im, ref, ecart, accent=False):
    """Recentre la luminance sur le régolithe. ecart = ("rel", f) | ("abs", x) | ("ref", 1)."""
    r = mesures(ref)
    a = np.array(im.convert("RGBA")).astype(float)
    garde = ~masque_accent(im) if accent else np.ones(a.shape[:2], bool)
    lum = a[..., :3].mean(axis=2)
    moy, ecart_src = lum[garde].mean(), lum[garde].std()
    genre, valeur = ecart
    cible = {"rel": valeur * ecart_src, "abs": valeur, "ref": r["ecart"]}[genre]
    nouv = r["lum"] + (lum - moy) * (cible / ecart_src)
    couleur = r["moyenne"] / r["moyenne"].mean()  # teinte du régolithe, luminance 1
    # un second passage corrige l'écrêtage éventuel pour que la moyenne tombe exactement sur celle du régolithe
    for _ in range(2):
        vals = np.clip(nouv[..., None] * couleur[None, None, :], 0, 255).round()
        nouv += r["lum"] - vals[garde].mean(axis=1).mean()
    sortie = a.copy()
    sortie[garde, :3] = vals[garde]
    return Image.fromarray(sortie.astype(np.uint8), "RGBA")


def charger(nom, src):
    dossier, source = FAMILLE[nom][1], FAMILLE[nom][2]
    return Image.open((src if source == "vanilla" else dossier) / f"{nom}.png").convert("RGBA")


def generer(src):
    ref = Image.open(REGOLITHE)
    return ref, {nom: teinte(charger(nom, src), ref, f[3], f[4]) for nom, f in FAMILLE.items()}


def police_lisible(taille):
    """Police avec accents (la police par défaut de Pillow n'en a pas)."""
    for nom in ("segoeui.ttf", "arial.ttf", "DejaVuSans.ttf"):
        try:
            return ImageFont.truetype(nom, taille)
        except OSError:
            pass
    return ImageFont.load_default(size=taille)


def bloc_3x3(img, tex, x, y, tuile):
    big = tex.resize((tuile, tuile), Image.NEAREST)
    for ty in range(3):
        for tx in range(3):
            img.alpha_composite(big, (x + tx * tuile, y + ty * tuile))


def planche(avant_dir, ref, sorties, chemin):
    tuile = 16 * 3                      # tuile agrandie x3, bloc de 3 x 3 tuiles
    bloc, marge = tuile * 3, 14
    police, petite = police_lisible(15), police_lisible(12)
    cellule_w = 2 * bloc + 3 * marge
    cellule_h = bloc + 58
    cols = 3
    cellules = ["ref"] + list(FAMILLE)
    rangs = (len(cellules) + cols - 1) // cols
    mur_h = 2 * (16 * 4 + 22) + 30
    W = cols * cellule_w + marge
    H = 44 + rangs * cellule_h + mur_h + marge
    img = Image.new("RGBA", (W, H), (30, 32, 38, 255))
    d = ImageDraw.Draw(img)
    d.text((marge, 12), "Famille de pierre d'Ysora : avant (gauche) et après (droite), tuiles 3 x 3. ΔE = écart de teinte avec le régolithe, lum = écart de luminosité", font=police, fill=(235, 235, 240))
    regol = ref.convert("RGBA")
    for i, nom in enumerate(cellules):
        x0 = marge + (i % cols) * cellule_w
        y0 = 44 + (i // cols) * cellule_h
        if nom == "ref":
            d.text((x0, y0), "Régolithe de base (référence)", font=police, fill=(235, 235, 240))
            bloc_3x3(img, regol, x0, y0 + 22, tuile)
            continue
        libelle, _, _, _, accent = FAMILLE[nom]
        d.text((x0, y0), f"{libelle}  ({nom})", font=petite, fill=(235, 235, 240))
        avant = Image.open(avant_dir / f"{nom}.png").convert("RGBA")
        for c, tex in enumerate((avant, sorties[nom])):
            xb = x0 + c * (bloc + marge)
            bloc_3x3(img, tex, xb, y0 + 22, tuile)
            e = ecart_teinte(tex, ref, accent)
            d.text((xb, y0 + 22 + bloc + 4), f"ΔE {e['deltaE']:.1f}   lum {round(e['dlum']):+d}", font=petite, fill=(190, 192, 200))
    y = 44 + rangs * cellule_h + 6
    for ligne, titre in enumerate(("Mur avant : tous les blocs côte à côte", "Mur après : tous les blocs côte à côte")):
        d.text((marge, y), titre, font=petite, fill=(235, 235, 240))
        for k, nom in enumerate(FAMILLE):
            tex = Image.open(avant_dir / f"{nom}.png").convert("RGBA") if ligne == 0 else sorties[nom]
            img.alpha_composite(tex.resize((64, 64), Image.NEAREST), (marge + k * 64, y + 18))
        y += 64 + 22
    chemin.parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGB").save(chemin)
    print(chemin)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("vanilla", type=Path)
    ap.add_argument("--avant", type=Path, help="dossier avec un PNG par bloc de la famille (état avant)")
    ap.add_argument("--planche", type=Path)
    a = ap.parse_args()
    ref, sorties = generer(a.vanilla)
    if a.planche:
        if not a.avant:
            ap.error("--planche demande --avant")
        planche(a.avant, ref, sorties, a.planche)
    for nom, im in sorties.items():
        dossier, accent = FAMILLE[nom][1], FAMILLE[nom][4]
        dossier.mkdir(parents=True, exist_ok=True)
        im.save(dossier / f"{nom}.png")
        e = ecart_teinte(im, ref, accent)
        print(dossier / f"{nom}.png", f"deltaE {e['deltaE']:.2f}", f"dlum {e['dlum']:+.2f}", f"decart {e['decart']:+.2f}")


if __name__ == "__main__":
    main()
