"""Composants dérivés des textures d'Applied Energistics 2 (et de Mekanism) : source lue dans le jar, recolorée en code.

Chaque fonction publique renvoie une image RGBA 16x16 construite ainsi :
  1. la texture source est lue DANS LE JAR du mod (cache de `python tools/packtool.py fetch`), rien n'est copié à la main ;
  2. une recoloration par teinte (changement de teinte, de saturation, de valeur, pixel par pixel selon des
     plages de teinte) est appliquée ;
  3. au besoin, quelques pixels de détail distinctif sont posés (coordonnées explicites).

Licences (voir docs/credits-textures.md), lues dans les jars (neoforge.mods.toml) et les dépôts des mods :
  - Applied Energistics 2 : textures CC BY-NC-SA 3.0 (Ridanisaurus Rid, AlgorithmX2 et al.) : seulement circuits et
    processeurs, le reste vient de mods à licence permissive.
  - Oritech : CC0-1.0. Mekanism, Industrial Foregoing, Mystical Agriculture, Baubley Heart Canisters : MIT.
  - Create (assets tous droits réservés), Immersive Engineering, Ad Astra, Draconic Evolution, Malum, etc. : NON utilisés.
"""
from __future__ import annotations

import colorsys
import io
import os
import re
import sys
import zipfile
from pathlib import Path

from PIL import Image

RACINE = Path(__file__).resolve().parents[2]

# Jars sources : motif de nom de fichier dans build/cache/mods.
SOURCES = {
    "ae2": r"appliedenergistics2-.*\.jar$",
    "mek": r"^\d+-Mekanism-\d.*\.jar$",
    "ori": r"-oritech-neoforge-.*\.jar$",
    "ifo": r"-industrialforegoing-.*\.jar$",
    "bau": r"-baubley-heart-canisters-.*\.jar$",
    "ma": r"-MysticalAgriculture-.*\.jar$",
    "ug": r"-The_Undergarden-.*\.jar$",
    "art": r"-artifacts-neoforge-.*\.jar$",
}
LICENCES = {
    "ae2": "CC BY-NC-SA 3.0",
    "mek": "MIT",
    "ori": "CC0-1.0",
    "ifo": "MIT",
    "bau": "MIT",
    "ma": "MIT",
    "ug": "MIT",
    "art": "MIT",
}

_jars: dict[str, zipfile.ZipFile] = {}
_utilisees: list[tuple[str, str, str, str]] = []   # (mod, nom de la texture dérivée, jar, référence source)


def dossier_cache() -> Path:
    """Même logique que packtool.py : local.toml (build_dir), sinon GS_BUILD, sinon build/."""
    if os.environ.get("GS_BUILD"):
        return Path(os.environ["GS_BUILD"]) / "cache" / "mods"
    local = RACINE / "local.toml"
    if local.exists():
        import tomllib
        cfg = tomllib.loads(local.read_text(encoding="utf-8"))
        if "build_dir" in cfg:
            return Path(cfg["build_dir"]) / "cache" / "mods"
    return RACINE / "build" / "cache" / "mods"


def _jar(source: str) -> zipfile.ZipFile:
    if source not in _jars:
        cache = dossier_cache()
        motif = re.compile(SOURCES[source])
        trouves = sorted(p for p in cache.glob("*.jar") if motif.search(p.name)) if cache.exists() else []
        if not trouves:
            raise SystemExit(
                f"jar source « {source} » introuvable dans {cache} : lancer `python tools/packtool.py fetch`")
        _jars[source] = zipfile.ZipFile(trouves[0])
        _jars[source].filename_nom = trouves[0].name  # type: ignore[attr-defined]
    return _jars[source]


def source(ref: str) -> Image.Image:
    """« ae2:logic_processor » -> image RGBA 16x16 lue dans le jar du mod."""
    mod, nom = ref.split(":")
    z = _jar(mod)
    chemins = [n for n in z.namelist() if "/textures/item/" in n and n.endswith(f"/{nom}.png")]
    chemins = [n for n in chemins if n.count("/") == min(c.count("/") for c in chemins)]   # le moins profond
    if len(chemins) != 1:
        raise SystemExit(f"texture {ref} : {len(chemins)} correspondance(s) dans {z.filename_nom}")  # type: ignore[attr-defined]
    img = Image.open(io.BytesIO(z.read(chemins[0]))).convert("RGBA")
    if img.width != 16 or img.height % 16:
        raise SystemExit(f"texture {ref} : taille {img.size}, 16x16 (ou bande animée) attendu")
    return img.crop((0, 0, 16, 16))   # texture animée : première image


def noter(ref: str, nom: str) -> None:
    mod = ref.split(":")[0]
    _utilisees.append((mod, nom, _jar(mod).filename_nom, ref))  # type: ignore[attr-defined]


def utilisees() -> list[tuple[str, str, str, str]]:
    return list(_utilisees)


# ---------------------------------------------------------------------------
# Recoloration
# ---------------------------------------------------------------------------

def hsv(c: tuple) -> tuple[float, float, float]:
    h, s, v = colorsys.rgb_to_hsv(c[0] / 255, c[1] / 255, c[2] / 255)
    return h * 360.0, s, v


def rgb(h: float, s: float, v: float) -> tuple[int, int, int]:
    r, g, b = colorsys.hsv_to_rgb((h % 360.0) / 360.0, max(0.0, min(1.0, s)), max(0.0, min(1.0, v)))
    return round(r * 255), round(g * 255), round(b * 255)


def dans(h: float, a: float, b: float) -> bool:
    """Teinte h (degrés) dans l'arc [a, b], arc pouvant passer par 0."""
    h, a, b = h % 360, a % 360, b % 360
    return a <= h <= b if a <= b else (h >= a or h <= b)


def recolorer(img: Image.Image, regles: list) -> Image.Image:
    """Applique des règles (prédicat(h, s, v, x, y), transformation(h, s, v) -> (h, s, v)) ; la première qui
    convient s'applique, les pixels sans règle sont gardés. Les pixels transparents ne bougent pas."""
    sortie = img.copy()
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.getpixel((x, y))
            if a == 0:
                continue
            h, s, v = hsv((r, g, b))
            for pred, fn in regles:
                if pred(h, s, v, x, y):
                    nh, ns, nv = fn(h, s, v)
                    sortie.putpixel((x, y), (*rgb(nh, ns, nv), a))
                    break
    return sortie


def poser(img: Image.Image, pixels: dict) -> Image.Image:
    """Pose des pixels de détail {(x, y): (r, g, b)} ; (x, y) hors des pixels opaques de la source : ignoré
    pour ne pas élargir la silhouette sauf si `etendre` est vrai pour cette couleur (4 composantes)."""
    sortie = img.copy()
    for (x, y), c in pixels.items():
        sortie.putpixel((x, y), tuple(c) + (255,) if len(c) == 3 else tuple(c))
    return sortie


def toujours(h, s, v, x, y):  # noqa: ARG001
    return True


def teinte_fixe(h_cible: float, sat: float = 1.0, val: float = 1.0, sat_min: float = 0.0):
    """Transformation : teinte imposée, saturation et valeur multipliées (la saturation garde un plancher)."""
    return lambda h, s, v: (h_cible, max(s * sat, sat_min), v * val)


def decaler(dh: float, sat: float = 1.0, val: float = 1.0):
    """Transformation : teinte décalée de dh degrés."""
    return lambda h, s, v: (h + dh, s * sat, v * val)


def coloree(s_min: float = 0.18):
    """Prédicat : pixel assez saturé pour avoir une teinte (les gris neutres ne sont pas touchés)."""
    return lambda h, s, v, x, y: s >= s_min


def plage(a: float, b: float, s_min: float = 0.18, v_min: float = 0.0):
    return lambda h, s, v, x, y: s >= s_min and v >= v_min and dans(h, a, b)


# ---------------------------------------------------------------------------
# Composants (AE2)
# ---------------------------------------------------------------------------

def _ref(ref: str, nom: str) -> Image.Image:
    noter(ref, nom)
    return source(ref)


def circuit_valve() -> Image.Image:
    """Circuit à lampes : processeur logique d'AE2, broches en cuivre, lampes ambre au lieu des diodes rouges."""
    img = _ref("ae2:logic_processor", "valve_circuit")
    img = recolorer(img, [
        (plage(335, 25, 0.35), teinte_fixe(38, 0.85, 1.12)),            # diodes rouges -> ambre
        (plage(25, 70, 0.30), teinte_fixe(24, 0.80, 0.92)),           # broches or -> cuivre
    ])
    return img


def circuit_organique() -> Image.Image:
    """Circuit organique : processeur de calcul d'AE2, broches et diodes vertes, corps vert forêt."""
    img = _ref("ae2:calculation_processor", "organic_circuit")
    img = recolorer(img, [
        (plage(335, 25, 0.35), teinte_fixe(100, 0.95, 1.15)),           # diodes rouges -> vert vif
        (plage(180, 260, 0.10), teinte_fixe(135, 1.0, 1.0, 0.22)),    # broches et corps bleutés -> vert
    ])
    return poser(img, {(8, 5): (190, 255, 130), (6, 6): (96, 200, 96)})


def processeur_ionique() -> Image.Image:
    """Processeur ionique : processeur d'ingénierie d'AE2, broches bleu électrique, diodes cyan, arc blanc."""
    img = _ref("ae2:engineering_processor", "ionic_processor")
    img = recolorer(img, [
        (plage(335, 25, 0.35), teinte_fixe(192, 0.55, 1.18)),           # diodes rouges -> cyan
        (plage(140, 200, 0.30), teinte_fixe(222, 0.95, 1.0)),         # broches sarcelle -> bleu électrique
    ])
    return poser(img, {(8, 4): (236, 252, 255), (7, 5): (150, 230, 255)})


def roulement() -> Image.Image:
    """Roulement de précision : anneau de lentille d'Industrial Foregoing (MIT), acier bleuté, billes sombres."""
    img = _ref("ifo:laser_lens0_inverted", "precision_bearing")
    img = recolorer(img, [(toujours, lambda h, s, v: (214, 0.10 + (1 - v) * 0.22, v * 0.92))])
    billes = {}
    for (x, y) in ((8, 3), (8, 12), (3, 8), (12, 8), (4, 4), (11, 4), (4, 11), (11, 11)):
        c = img.getpixel((x, y))
        if c[3]:
            billes[(x, y)] = (60, 68, 86)
    return poser(img, billes)


def bobine() -> Image.Image:
    """Bobine magnétique : bobine de cuivre d'Oritech (CC0), pôle rouge et pôle bleu sur le capuchon."""
    img = _ref("ori:magnetic_coil", "magnetic_coil")
    return poser(img, {(7, 1): (226, 70, 60), (8, 1): (70, 130, 230)})


def graine_biosphere() -> Image.Image:
    """Graine de biosphère : graines de Mystical Agriculture (MIT), vert vif."""
    img = _ref("ma:inferium_seeds", "biosphere_seed")
    return recolorer(img, [(coloree(0.15), lambda h, s, v: (112, min(1.0, s * 1.05), min(1.0, v * 1.35 + 0.05)))])


def cle_portail() -> Image.Image:
    """Clé de portail : carte configurée de Mekanism (MIT), voyants verts passés au violet."""
    img = _ref("mek:configuration_card_encoded", "gate_key")
    return recolorer(img, [(plage(110, 190, 0.30), teinte_fixe(280, 1.0, 1.0))])


def credit_helion() -> Image.Image:
    """Crédit Hélion : gemme dorée d'Oritech (CC0), gravure sombre au centre (un soleil)."""
    img = _ref("ori:gold_gem", "helion_credit")
    img = recolorer(img, [(coloree(0.25), lambda h, s, v: (h - 4, s, v))])
    return poser(img, {(7, 7): (150, 84, 14), (8, 7): (150, 84, 14), (7, 8): (176, 104, 18), (8, 8): (150, 84, 14),
                       (7, 5): (250, 224, 120), (7, 10): (190, 120, 24), (5, 7): (250, 224, 120), (10, 7): (190, 120, 24)})


def cellule_pression() -> Image.Image:
    """Cellule de pression : bonbonne de Baubley Heart Canisters (MIT), bandes ambre (voyant de pression)."""
    img = _ref("bau:canister", "pressure_cell")
    bande = {}
    for y in (5, 6, 9, 10):
        for x in range(16):
            c = img.getpixel((x, y))
            if c[3] and hsv(c)[2] > 0.45 and 0 < x < 15 and img.getpixel((x - 1, y))[3] and img.getpixel((x + 1, y))[3]:
                bande[(x, y)] = (240, 168, 28) if y in (5, 9) else (176, 100, 17)
    return poser(img, bande)


def lingot_resonance() -> Image.Image:
    """Lingot de résonance : lingot d'obsidienne raffinée de Mekanism (MIT), teinte passée au bleu indigo avec reflets cyan."""
    img = _ref("mek:ingot_refined_obsidian", "resonance_alloy")
    return recolorer(img, [
        (lambda h, s, v, x, y: s >= 0.10 and v > 0.72, teinte_fixe(190, 0.55, 1.1)),
        (coloree(0.10), decaler(-40, 1.15, 1.0)),
    ])


# ---------------------------------------------------------------------------
# Objets du mod compagnon (companion-mod/src/main/resources/assets/gscore/textures/item)
# ---------------------------------------------------------------------------

# ---------------------------------------------------------------------------
# Deuxième passage : sources plus parlantes et retouches des anciens dessins
# ---------------------------------------------------------------------------

BASE = Path(__file__).resolve().parent / "base"   # anciens dessins du pack (originaux), repris puis retravaillés


def base(nom: str) -> Image.Image:
    """Ancien dessin du pack (tools/textures/base/<nom>.png, création du projet, pas d'un autre mod)."""
    return Image.open(BASE / f"{nom}.png").convert("RGBA")


def relief(img: Image.Image, haut: float = 1.16, bas: float = 0.84) -> Image.Image:
    """Éclaire les bords tournés vers le haut et la gauche, assombrit ceux tournés vers le bas et la droite."""
    sortie = img.copy()

    def vide(x: int, y: int) -> bool:
        return not (0 <= x < 16 and 0 <= y < 16) or img.getpixel((x, y))[3] == 0

    for y in range(16):
        for x in range(16):
            r, g, b, a = img.getpixel((x, y))
            if a == 0:
                continue
            f = 1.0
            if vide(x, y - 1) or vide(x - 1, y):
                f *= haut
            if vide(x, y + 1) or vide(x + 1, y):
                f *= bas
            sortie.putpixel((x, y), (min(255, round(r * f)), min(255, round(g * f)), min(255, round(b * f)), a))
    return sortie


def noyau_atmosphere(complet: bool) -> Image.Image:
    """Mécanisme atmosphérique : roue dentée de diamant d'Industrial Foregoing (MIT), cyan lumineux ; inachevé : terne et éteint."""
    img = _ref("ifo:diamond_gear", "atmospheric_mechanism" if complet else "incomplete_atmospheric_mechanism")
    if complet:
        img = recolorer(img, [(coloree(0.20), decaler(6, 1.0, 1.05))])
        return poser(img, {(7, 7): (240, 255, 255), (8, 8): (240, 255, 255), (7, 8): (150, 235, 245), (8, 7): (150, 235, 245)})
    return recolorer(img, [(toujours, lambda h, s, v: (215, s * 0.12, v * 0.62))])


def noyau_synthese() -> Image.Image:
    """Noyau de synthèse : ancien médaillon doré du pack, retravaillé (relief, rivets, éclat de gemme)."""
    img = relief(base("synthesis_core"), 1.18, 0.82)
    rivets = {(8, 2): (255, 236, 150), (8, 13): (120, 60, 8), (2, 8): (255, 236, 150), (13, 8): (120, 60, 8)}
    for (x, y), c in rivets.items():
        if img.getpixel((x, y))[3]:
            img.putpixel((x, y), c + (255,))
    for (x, y), c in {(6, 6): (255, 255, 255), (9, 9): (226, 190, 255)}.items():
        img.putpixel((x, y), c + (255,))
    return img


def plaque_coque() -> Image.Image:
    """Plaque de coque : feuille de plastique d'Oritech (CC0), blanc cassé, bande de danger orange et sombre, rivets, joint."""
    img = _ref("ori:plastic_sheet", "hull_plate")
    img = recolorer(img, [(toujours, lambda h, s, v: (42, s * 0.55, min(1.0, v * 1.06)))])
    det = {}
    for y in (6, 7, 8):
        for x in range(16):
            c = img.getpixel((x, y))
            if c[3] and hsv(c)[2] > 0.5 and 0 < x < 15 and img.getpixel((x - 1, y))[3] and img.getpixel((x + 1, y))[3]:
                det[(x, y)] = (222, 120, 44) if ((x + y) // 2) % 2 == 0 else (52, 52, 60)
    img = poser(img, det)
    # rivets aux angles de la plaque (pixels clairs intérieurs les plus proches des 4 coins)
    clairs = [(x, y) for y in range(16) for x in range(16)
              if img.getpixel((x, y))[3] and hsv(img.getpixel((x, y)))[2] > 0.7 and (x, y) not in det]
    if clairs:
        coins = [min(clairs, key=lambda p: p[0] + p[1]), max(clairs, key=lambda p: p[0] + p[1]),
                 min(clairs, key=lambda p: p[0] - p[1]), max(clairs, key=lambda p: p[0] - p[1])]
        img = poser(img, {p: (110, 108, 104) for p in coins})
    return img


def filtre_carbone() -> Image.Image:
    """Filtre à carbone : filtre d'Industrial Foregoing (MIT), cadre graphite, charbon noir au centre, languettes ambre."""
    img = _ref("ifo:adult_filter", "carbon_filter")
    return recolorer(img, [
        (plage(335, 30, 0.35), teinte_fixe(36, 0.85, 1.05)),                 # languettes rouges -> ambre
        (plage(20, 70, 0.15), lambda h, s, v: (230, 0.10, 0.12 + v * 0.26)),  # centre crème -> charbon
        (toujours, lambda h, s, v: (218, 0.10 + s * 0.3, v * 0.64)),          # cadre blanc -> graphite
    ])


def servomoteur(complet: bool) -> Image.Image:
    """Servomoteur : moteur d'Oritech (CC0) à boulon ambre ; inachevé : moteur terne, boulon absent."""
    img = _ref("ori:motor", "servo_actuator" if complet else "incomplete_servo_actuator")
    if complet:
        return recolorer(img, [(plage(30, 60, 0.35), decaler(-6, 1.05, 1.08))])
    return recolorer(img, [
        (plage(25, 70, 0.20), teinte_fixe(215, 0.05, 0.36)),          # marque ambre absente
        (toujours, lambda h, s, v: (h, s * 0.5, v * 0.80)),
    ])


def fragment_architecte() -> Image.Image:
    """Fragment d'Architecte : éclat d'Undergarden (MIT) sur son socle de pierre, cristal éteint, tons ardoise."""
    img = _ref("ug:utheric_shard", "architect_fragment")
    return recolorer(img, [
        (plage(335, 30, 0.30), teinte_fixe(205, 0.20, 0.52)),                 # cristal rouge -> ardoise éteinte
        (coloree(0.15), lambda h, s, v: (210, s * 0.45, v * 0.82)),           # socle brun -> pierre bleutée
    ])


def fragment_decode() -> Image.Image:
    """Fragment décodé : même éclat rechargé : cristal cyan lumineux avec un coeur doré."""
    img = _ref("ug:utheric_shard", "decoded_fragment")
    img = recolorer(img, [
        (plage(335, 30, 0.30), teinte_fixe(190, 0.70, 1.15)),
        (coloree(0.15), lambda h, s, v: (210, s * 0.45, v * 0.82)),
    ])
    claires = [(x, y) for y in range(16) for x in range(16)
               if img.getpixel((x, y))[3] and 170 < hsv(img.getpixel((x, y)))[0] < 210 and hsv(img.getpixel((x, y)))[2] > 0.85]
    return poser(img, {p: (255, 236, 150) for p in claires[:3]})


def eclat_etoile_morte() -> Image.Image:
    """Éclat d'étoile morte : ancien éclat noir du pack, retravaillé (relief, veines violettes éteintes au centre)."""
    img = relief(base("dead_star_shard"), 1.30, 0.78)
    veines = {(8, 6): (86, 60, 128), (8, 7): (120, 84, 176), (7, 8): (104, 72, 156), (8, 8): (160, 120, 220),
              (9, 8): (104, 72, 156), (8, 9): (86, 60, 128), (6, 8): (66, 48, 100), (10, 8): (66, 48, 100)}
    return poser(img, {p: c for p, c in veines.items() if img.getpixel(p)[3]})


def eclat_stellaire() -> Image.Image:
    """Éclat stellaire : ancienne étoile dorée du pack, retravaillée (relief, coeur incandescent, scintillements)."""
    img = relief(base("stellar_shard"), 1.22, 0.80)
    brillants = {(8, 8): (255, 252, 226), (7, 8): (255, 238, 170), (9, 8): (255, 238, 170), (8, 7): (255, 238, 170),
                 (8, 9): (255, 238, 170), (8, 4): (255, 244, 190), (4, 8): (255, 244, 190), (12, 8): (255, 244, 190)}
    return poser(img, {p: c for p, c in brillants.items() if img.getpixel(p)[3]})


def coeur_etoile() -> Image.Image:
    """Coeur d'étoile : coeur de cristal d'Artifacts (MIT), passé au bleu glacier avec reflets dorés."""
    img = _ref("art:crystal_heart", "star_heart")
    img = recolorer(img, [(coloree(0.25), lambda h, s, v: (198, s * 0.85, min(1.0, v * 1.05)))])
    return poser(img, {(5, 5): (255, 244, 190), (10, 5): (255, 226, 130)})


def orbe_ombre() -> Image.Image:
    """Orbe d'ombre : ancienne orbe violette du pack (halo, coeur pâle) avec le reflet brillant de la lentille d'Industrial Foregoing."""
    img = relief(base("shadow_orb"), 1.0, 0.80)
    lentille = _ref("ifo:laser_lens15", "shadow_orb")
    # reflet : pixels les plus clairs de la lentille (en haut à gauche), repris en violet pâle sur l'orbe
    for y in range(8):
        for x in range(8):
            c = lentille.getpixel((x, y))
            if c[3] and hsv(c)[2] > 0.80 and img.getpixel((x, y))[3]:
                img.putpixel((x, y), (186, 160, 250, 255))
    return img


def noyau_gardien() -> Image.Image:
    """Noyau du Gardien : gemme renforcée de Mekanism (MIT), cyan, avec scintillements."""
    img = _ref("mek:alloy_reinforced", "guardian_core")
    img = recolorer(img, [(coloree(0.2), lambda h, s, v: (h - 6, s, min(1.0, v * 1.03)))])
    return poser(img, {(6, 6): (255, 255, 255)})


if __name__ == "__main__":
    sys.exit("module de bibliothèque : lancer tools/textures/gen_galactic.py")
