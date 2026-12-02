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
}
LICENCES = {
    "ae2": "CC BY-NC-SA 3.0",
    "mek": "MIT",
    "ori": "CC0-1.0",
    "ifo": "MIT",
    "bau": "MIT",
    "ma": "MIT",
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


def noyau_atmosphere(complet: bool) -> Image.Image:
    """Mécanisme atmosphérique : propulseur ionique d'Oritech (CC0) ; voyant ciel si complet, voyant éteint sinon."""
    img = _ref("ori:ion_thruster", "atmospheric_mechanism" if complet else "incomplete_atmospheric_mechanism")
    if complet:
        return recolorer(img, [(plage(150, 215, 0.30), decaler(8, 0.9, 1.08))])
    return recolorer(img, [
        (plage(150, 215, 0.30), teinte_fixe(215, 0.10, 0.30)),
        (coloree(0.25), lambda h, s, v: (h, s * 0.4, v * 0.85)),
    ])


def noyau_synthese() -> Image.Image:
    """Noyau de synthèse : noyau de téléportation de Mekanism (MIT) passé à l'or, éclat blanc au centre."""
    img = _ref("mek:teleportation_core", "synthesis_core")
    img = recolorer(img, [
        (coloree(0.08), lambda h, s, v: (44, min(1.0, 0.35 + s * 1.6), min(1.0, v * 1.05))),
    ])
    return poser(img, {(8, 7): (255, 248, 200), (7, 8): (255, 226, 120)})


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


def plaque_coque() -> Image.Image:
    """Plaque de coque : feuille de plastique d'Oritech (CC0) blanc cassé, bande orange (peinture de la Méridienne)."""
    img = _ref("ori:plastic_sheet", "hull_plate")
    img = recolorer(img, [(toujours, lambda h, s, v: (42, s * 0.55, min(1.0, v * 1.06)))])
    bande = {}
    for y in (7, 8):
        for x in range(16):
            c = img.getpixel((x, y))
            if c[3] and hsv(c)[2] > 0.5 and 0 < x < 15 and img.getpixel((x - 1, y))[3] and img.getpixel((x + 1, y))[3]:
                bande[(x, y)] = (222, 120, 44) if y == 7 else (176, 84, 26)
    return poser(img, bande)



def filtre_carbone() -> Image.Image:
    """Filtre à carbone : silicium imprimé d'AE2, plaque noire avec fentes de ventilation."""
    img = _ref("ae2:printed_silicon", "carbon_filter")
    img = recolorer(img, [(toujours, lambda h, s, v: (h, s, min(1.0, v * 1.12 + 0.01)))])
    fentes = {}
    for y in (6, 8, 10):
        for x in range(5, 11):
            if img.getpixel((x, y))[3]:
                fentes[(x, y)] = (12, 12, 16)
    return poser(img, fentes)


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


def servomoteur(complet: bool) -> Image.Image:
    """Servomoteur : module motorisé de Mekanism (MIT), afficheur vert passé à l'ambre ; inachevé = afficheur éteint, broches ternes."""
    if complet:
        img = _ref("mek:module_motorized_servo_unit", "servo_actuator")
        return recolorer(img, [(plage(120, 190, 0.30), teinte_fixe(34, 0.92, 1.0))])
    img = _ref("mek:module_motorized_servo_unit", "incomplete_servo_actuator")
    return recolorer(img, [
        (plage(120, 190, 0.30), teinte_fixe(210, 0.10, 0.28)),        # afficheur éteint
        (coloree(0.25), lambda h, s, v: (h, s * 0.45, v * 0.80)),     # broches ternes
    ])


def fragment_architecte() -> Image.Image:
    """Fragment d'Architecte : cristal d'osmium de Mekanism (MIT), pierre sombre ancienne, glyphe éteint."""
    img = _ref("mek:crystal_osmium", "architect_fragment")
    img = recolorer(img, [(toujours, lambda h, s, v: (212, 0.14 + s * 0.3, v * 0.50))])
    return poser(img, {(8, 7): (70, 92, 104), (8, 8): (54, 72, 84)})


def fragment_decode() -> Image.Image:
    """Fragment décodé : même cristal rechargé : corps cyan, coeur et pointes dorés."""
    img = _ref("mek:crystal_osmium", "decoded_fragment")
    img = recolorer(img, [(toujours, lambda h, s, v: (192, 0.45 + s * 0.4, min(1.0, v * 0.95 + 0.06)))])
    return poser(img, {(8, 7): (255, 232, 130), (8, 8): (250, 200, 70), (8, 6): (255, 246, 190)})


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

def eclat_etoile_morte() -> Image.Image:
    """Éclat d'étoile morte : éclat d'osmium de Mekanism (MIT), noirci, veine violette éteinte."""
    img = _ref("mek:shard_osmium", "dead_star_shard")
    return recolorer(img, [(toujours, lambda h, s, v: (262, 0.18 + s * 0.4, v * 0.34))])


def eclat_stellaire() -> Image.Image:
    """Éclat stellaire : cristal d'or de Mekanism (MIT), éclairci, étincelle blanche."""
    img = _ref("mek:crystal_gold", "stellar_shard")
    img = recolorer(img, [(toujours, lambda h, s, v: (h, s * 0.9, min(1.0, v * 1.1 + 0.03)))])
    return poser(img, {(7, 5): (255, 255, 235)})


def coeur_etoile() -> Image.Image:
    """Coeur d'étoile : coeur bleu de Baubley Heart Canisters (MIT), bleu glacier, reflet blanc."""
    img = _ref("bau:blue_heart", "star_heart")
    img = recolorer(img, [(coloree(0.2), lambda h, s, v: (198, s * 0.85, min(1.0, v * 1.12)))])
    return poser(img, {(5, 5): (235, 252, 255), (6, 5): (200, 240, 255)})


def orbe_ombre() -> Image.Image:
    """Orbe d'ombre : boule sombre de lentille d'Industrial Foregoing (MIT), violet nuit, coeur pâle."""
    img = _ref("ifo:laser_lens15", "shadow_orb")
    img = recolorer(img, [(toujours, lambda h, s, v: (268, 0.45 + (1 - v) * 0.3, v * 0.62))])
    return poser(img, {(7, 7): (210, 232, 255), (8, 7): (180, 214, 255), (7, 8): (180, 214, 255), (8, 8): (150, 190, 250)})


def noyau_gardien() -> Image.Image:
    """Noyau du Gardien : lentille d'Oritech (CC0), voyant rouge passé au cyan."""
    img = _ref("ori:enderic_lens", "guardian_core")
    return recolorer(img, [(plage(335, 30, 0.30), teinte_fixe(184, 0.75, 1.08))])


if __name__ == "__main__":
    sys.exit("module de bibliothèque : lancer tools/textures/gen_galactic.py")
