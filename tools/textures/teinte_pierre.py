# Famille de pierre d'Ysora : tous les blocs de pierre prennent la teinte et la luminosité du régolithe de base gscore,
# chacun gardant son propre motif (pierre lisse, pavée, taillée, briques, pilier).
# (2026-12-04 : étend le lot précédent, qui ne traitait que stone et cobblestone, à toute la famille.)
# (2026-12-05 : basalte, pierre noire, deepslate, andésite, tuf, mousse, et le fond des minerais de pierre et de deepslate.)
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
#   - pierres moussues (mossy_*) : la mousse (pixels nettement plus verts que rouges) garde son vert, seule la pierre dessous est recolorée.
#   - minerais de stone et deepslate : les pixels identiques à la pierre de fond prennent le pixel de la pierre recolorée,
#     les pixels de minerai sont gardés (sinon un fond sombre de deepslate vanilla jurerait avec la nouvelle pierre).
# Après une regénération par companion-mod/tools/gen_textures.py ou gen_guardian.py, relancer ce script.
# Relancer le script réécrit aussi les 4 PNG du mod (à 1 niveau de gris près) : `git checkout` ceux qui ne changent pas vraiment.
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
#   accent : "cyan" = les pixels bleu-cyan (runes) sont gardés et exclus des mesures ; "mousse" = idem pour les pixels verts.
FAMILLE = {
    "regolith_stone": ("Pierre de régolithe", GSCORE, "courant", ("abs", 11.0), False),
    "cobbled_regolith_stone": ("Pierre de régolithe pavée", GSCORE, "courant", ("abs", 17.0), False),
    "regolith_pillar": ("Pilier de régolithe (côté)", GSCORE, "courant", ("rel", 1.0), "cyan"),
    "regolith_pillar_top": ("Pilier de régolithe (dessus)", GSCORE, "courant", ("rel", 1.0), "cyan"),
    "stone": ("Pierre (vanilla)", PACK, "vanilla", ("ref", 1.0), False),
    "cobblestone": ("Pierre taillée (vanilla)", PACK, "vanilla", ("rel", 0.9), False),
    "stone_bricks": ("Pierre taillée en briques", PACK, "vanilla", ("rel", 0.9), False),
    "cracked_stone_bricks": ("Briques fissurées", PACK, "vanilla", ("rel", 0.9), False),
    "chiseled_stone_bricks": ("Briques ciselées", PACK, "vanilla", ("rel", 0.9), False),
    "smooth_stone": ("Pierre lisse", PACK, "vanilla", ("rel", 1.0), False),
    "smooth_stone_slab_side": ("Dalle de pierre lisse (côté)", PACK, "vanilla", ("rel", 1.0), False),
}

# Lot du 2026-12-05 : (nom, libellé, facteur du motif, accent). Bruts 1.0 ; briques, pavés et ciselés 0.9 (joints plus doux).
AUTRES = [
    ("basalt_side", "Basalte (côté)", 1.0, False),
    ("basalt_top", "Basalte (dessus)", 1.0, False),
    ("polished_basalt_side", "Basalte poli (côté)", 1.0, False),
    ("polished_basalt_top", "Basalte poli (dessus)", 1.0, False),
    ("smooth_basalt", "Basalte lisse", 1.0, False),
    ("blackstone", "Pierre noire", 1.0, False),
    ("blackstone_top", "Pierre noire (dessus)", 1.0, False),
    ("polished_blackstone", "Pierre noire polie", 1.0, False),
    ("polished_blackstone_bricks", "Briques de pierre noire", 0.9, False),
    ("cracked_polished_blackstone_bricks", "Briques de pierre noire fissurées", 0.9, False),
    ("chiseled_polished_blackstone", "Pierre noire ciselée", 0.9, False),
    ("deepslate", "Deepslate (côté)", 1.0, False),
    ("deepslate_top", "Deepslate (dessus)", 1.0, False),
    ("cobbled_deepslate", "Deepslate pavé", 0.9, False),
    ("polished_deepslate", "Deepslate poli", 1.0, False),
    ("deepslate_bricks", "Briques de deepslate", 0.9, False),
    ("cracked_deepslate_bricks", "Briques de deepslate fissurées", 0.9, False),
    ("deepslate_tiles", "Carreaux de deepslate", 0.9, False),
    ("cracked_deepslate_tiles", "Carreaux de deepslate fissurés", 0.9, False),
    ("chiseled_deepslate", "Deepslate ciselé", 0.9, False),
    ("andesite", "Andésite", 1.0, False),
    ("polished_andesite", "Andésite polie", 1.0, False),
    ("tuff", "Tuf", 1.0, False),
    ("tuff_bricks", "Briques de tuf", 0.9, False),
    ("polished_tuff", "Tuf poli", 1.0, False),
    ("chiseled_tuff", "Tuf ciselé (côté)", 0.9, False),
    ("chiseled_tuff_top", "Tuf ciselé (dessus)", 0.9, False),
    ("chiseled_tuff_bricks", "Briques de tuf ciselées (côté)", 0.9, False),
    ("chiseled_tuff_bricks_top", "Briques de tuf ciselées (dessus)", 0.9, False),
    ("mossy_cobblestone", "Pierre pavée moussue", 0.9, "mousse"),
    ("mossy_stone_bricks", "Briques moussues", 0.9, "mousse"),
]
NOUVEAUX = [a[0] for a in AUTRES]
for _nom, _lib, _f, _acc in AUTRES:
    FAMILLE[_nom] = (_lib, PACK, "vanilla", ("rel", _f), _acc)

# Minerais posés sur la pierre ou le deepslate : fond recoloré, minerai gardé. nom : pierre de fond.
MINERAIS = {f"{pre}{o}_ore": base for base, pre in (("stone", ""), ("deepslate", "deepslate_"))
            for o in ("coal", "copper", "diamond", "emerald", "gold", "iron", "lapis", "redstone")}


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


def masque_accent(im, accent="cyan"):
    """Pixels gardés tels quels. "cyan" : reflets des runes du pilier (nettement plus bleus que rouges).
    "mousse" : mousse des pierres moussues (nettement plus verte que rouge, sans reflet bleu)."""
    a = rgb(im)
    if accent == "mousse":
        return ((a[..., 1] - a[..., 0]) >= 8) & (a[..., 1] > a[..., 2])
    return (a[..., 2] - a[..., 0]) > 35


def mesures(im, accent=False):
    a = rgb(im)
    garde = ~masque_accent(im, accent) if accent else np.ones(a.shape[:2], bool)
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
    garde = ~masque_accent(im, accent) if accent else np.ones(a.shape[:2], bool)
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


def minerai(nom, base, src, sorties):
    """Minerai vanilla : les pixels identiques à la pierre de fond prennent ceux de la pierre recolorée, le minerai est gardé."""
    ore = np.array(Image.open(src / f"{nom}.png").convert("RGBA"))
    fond_vanilla = np.array(Image.open(src / f"{base}.png").convert("RGBA"))
    fond_neuf = np.array(sorties[base])
    fond = (ore[..., :3] == fond_vanilla[..., :3]).all(axis=2) & (ore[..., 3] == 255)
    ore[fond, :3] = fond_neuf[fond, :3]
    return Image.fromarray(ore, "RGBA"), int(fond.sum())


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


def planche(src, avant_dir, ref, sorties, minerais, chemin, noms=None):
    """Planche avant / après des blocs `noms` (par défaut les nouveaux du lot), en tuiles 3 x 3, puis murs de comparaison.
    L'état avant vient de avant_dir s'il le contient, sinon du jar vanilla (blocs vanilla) ou du mod (blocs gscore, déjà recolorés)."""
    noms = noms or NOUVEAUX
    tuile = 16 * 2                      # tuile agrandie x2, bloc de 3 x 3 tuiles
    bloc, marge = tuile * 3, 14
    police, petite = police_lisible(15), police_lisible(12)
    cellule_w = 2 * bloc + 3 * marge
    cellule_h = bloc + 58
    cols = 4
    cellules = ["ref"] + list(noms)
    rangs = (len(cellules) + cols - 1) // cols
    par_rang, mini = 16, 48
    murs = [("Mur avant : tous les blocs côte à côte", "avant"), ("Mur après : tous les blocs côte à côte", "apres")]
    nb_rangs_mur = (len(FAMILLE) + par_rang - 1) // par_rang
    mur_h = len(murs) * (nb_rangs_mur * mini + 22) + 30
    mineraux_h = 2 * (mini + 22) + 20
    W = cols * cellule_w + marge
    H = 44 + rangs * cellule_h + mur_h + mineraux_h + marge
    img = Image.new("RGBA", (W, H), (30, 32, 38, 255))
    d = ImageDraw.Draw(img)
    d.text((marge, 12), "Pierres d'Ysora : avant (gauche) et après (droite), tuiles 3 x 3. ΔE = écart de teinte avec le régolithe, lum = écart de luminosité", font=police, fill=(235, 235, 240))
    regol = ref.convert("RGBA")

    def avant(nom):
        for dossier in (avant_dir, src if FAMILLE[nom][2] == "vanilla" else FAMILLE[nom][1]):
            if dossier and (dossier / f"{nom}.png").exists():
                return Image.open(dossier / f"{nom}.png").convert("RGBA")
        raise FileNotFoundError(nom)

    for i, nom in enumerate(cellules):
        x0 = marge + (i % cols) * cellule_w
        y0 = 44 + (i // cols) * cellule_h
        if nom == "ref":
            d.text((x0, y0), "Régolithe de base (référence)", font=police, fill=(235, 235, 240))
            bloc_3x3(img, regol, x0, y0 + 22, tuile)
            continue
        libelle, _, _, _, accent = FAMILLE[nom]
        d.text((x0, y0), libelle, font=petite, fill=(235, 235, 240))
        for c, tex in enumerate((avant(nom), sorties[nom])):
            xb = x0 + c * (bloc + marge)
            bloc_3x3(img, tex, xb, y0 + 22, tuile)
            e = ecart_teinte(tex, ref, accent)
            d.text((xb, y0 + 22 + bloc + 4), f"ΔE {e['deltaE']:.1f}   lum {round(e['dlum']):+d}", font=petite, fill=(190, 192, 200))
    y = 44 + rangs * cellule_h + 6
    for titre, mode in murs:
        d.text((marge, y), titre, font=petite, fill=(235, 235, 240))
        for k, nom in enumerate(FAMILLE):
            tex = avant(nom) if mode == "avant" else sorties[nom]
            img.alpha_composite(tex.resize((mini, mini), Image.NEAREST), (marge + (k % par_rang) * mini, y + 18 + (k // par_rang) * mini))
        y += nb_rangs_mur * mini + 22
    y += 8
    for titre, mode in (("Minerais de pierre et de deepslate, avant", "avant"), ("Minerais, après (fond recoloré, minerai gardé)", "apres")):
        d.text((marge, y), titre, font=petite, fill=(235, 235, 240))
        for k, nom in enumerate(MINERAIS):
            tex = Image.open(src / f"{nom}.png").convert("RGBA") if mode == "avant" else minerais[nom]
            img.alpha_composite(tex.resize((mini, mini), Image.NEAREST), (marge + k * mini, y + 18))
        y += mini + 22
    chemin.parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGB").save(chemin)
    print(chemin)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("vanilla", type=Path)
    ap.add_argument("--avant", type=Path, help="dossier avec un PNG par bloc gscore de la famille (état avant), optionnel")
    ap.add_argument("--planche", type=Path)
    ap.add_argument("--ecrire", action="store_true", help="écrit les PNG (sans cette option : mesures et planche seulement)")
    a = ap.parse_args()
    ref, sorties = generer(a.vanilla)
    ores = {nom: minerai(nom, base, a.vanilla, sorties) for nom, base in MINERAIS.items()}
    if a.planche:
        planche(a.vanilla, a.avant, ref, sorties, {n: o[0] for n, o in ores.items()}, a.planche)
    for nom, im in sorties.items():
        dossier, accent = FAMILLE[nom][1], FAMILLE[nom][4]
        e = ecart_teinte(im, ref, accent)
        if a.ecrire:
            dossier.mkdir(parents=True, exist_ok=True)
            im.save(dossier / f"{nom}.png")
        print(dossier / f"{nom}.png", f"deltaE {e['deltaE']:.2f}", f"dlum {e['dlum']:+.2f}", f"decart {e['decart']:+.2f}")
    for nom, (im, n) in ores.items():
        if a.ecrire:
            PACK.mkdir(parents=True, exist_ok=True)
            im.save(PACK / f"{nom}.png")
        print(PACK / f"{nom}.png", f"{n} pixels de fond recolorés")


if __name__ == "__main__":
    main()
