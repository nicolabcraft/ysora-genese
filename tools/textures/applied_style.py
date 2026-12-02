"""Composants dérivés des textures d'Applied Energistics 2 (et de Mekanism) : source lue dans le jar, recolorée en code.

Chaque fonction publique renvoie une image RGBA 16x16 construite ainsi :
  1. la texture source est lue DANS LE JAR du mod (cache de `python tools/packtool.py fetch`), rien n'est copié à la main ;
  2. une recoloration par teinte (changement de teinte, de saturation, de valeur, pixel par pixel selon des
     plages de teinte) est appliquée ;
  3. au besoin, quelques pixels de détail distinctif sont posés (coordonnées explicites).

Licences (voir docs/credits-textures.md) :
  - Applied Energistics 2 : textures et modèles CC BY-NC-SA 3.0 (c) Ridanisaurus Rid, AlgorithmX2 et al.
    Les textures dérivées restent sous CC BY-NC-SA 3.0 (non commercial, partage à l'identique, attribution).
  - Mekanism : MIT (c) Aidancbrady et al.
  - Create : assets « All Rights Reserved » -> NON utilisés. Immersive Engineering : accord requis -> NON utilisé.
  - ExtendedAE, AdvancedAE : LGPL-3.0 sans clause claire pour les textures, dérivées du style AE2 -> non utilisés
    (AE2 suffit pour tout ce lot).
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
}
LICENCES = {
    "ae2": "CC BY-NC-SA 3.0",
    "mek": "MIT",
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
    chemins = [n for n in z.namelist() if n.endswith(f"/textures/item/{nom}.png")]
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
    """Roulement de précision : noyau d'annihilation d'AE2, anneau en acier neutre, billes sombres au centre."""
    img = _ref("ae2:annihilation_core", "precision_bearing")
    img = recolorer(img, [
        (plage(20, 70, 0.08, 0.5), teinte_fixe(212, 0.55, 0.62)),     # centre beige -> acier sombre
    ])
    # petites billes claires autour de l'axe
    return poser(img, {(6, 6): (214, 218, 230), (9, 6): (214, 218, 230), (6, 9): (160, 166, 184), (9, 9): (160, 166, 184)})


def bobine() -> Image.Image:
    """Bobine magnétique : composant spatial d'AE2, anneau cuivré, pôles rouge (gauche) et bleu (droite)."""
    img = _ref("ae2:spatial_cell_component_16", "magnetic_coil")
    lentille = lambda h, s, v, x, y: s >= 0.27 and dans(h, 260, 340)  # noqa: E731
    regles = [
        (lambda h, s, v, x, y: lentille(h, s, v, x, y) and x < 8, teinte_fixe(358, 1.6, 1.0)),     # pôle gauche : rouge
        (lambda h, s, v, x, y: lentille(h, s, v, x, y) and x >= 8, teinte_fixe(210, 1.7, 1.0)),    # pôle droit : bleu
        (lambda h, s, v, x, y: v >= 0.40, lambda h, s, v: (24, 0.50 + (v - 0.4) * 0.30, v * 0.98)),  # anneau -> cuivre
        (toujours, lambda h, s, v: (20, 0.42, v * 0.92)),                                          # ombre du cuivre
    ]
    return recolorer(img, regles)


def noyau_atmosphere(complet: bool) -> Image.Image:
    """Mécanisme atmosphérique : noyau de formation d'AE2 ; fenêtre aqua si complet, douille éteinte sinon."""
    img = _ref("ae2:formation_core", "atmospheric_mechanism" if complet else "incomplete_atmospheric_mechanism")
    if complet:
        return recolorer(img, [(plage(180, 240, 0.28), decaler(-22, 1.0, 1.05))])
    return recolorer(img, [(plage(180, 240, 0.28), teinte_fixe(220, 0.12, 0.34))])


def noyau_synthese() -> Image.Image:
    """Noyau de synthèse : singularité d'AE2, spirales dorées autour d'un cœur sombre."""
    img = _ref("ae2:singularity", "synthesis_core")
    img = recolorer(img, [
        (plage(250, 330, 0.30, 0.55), teinte_fixe(46, 0.78, 1.25)),   # liserés violets clairs -> or
        (plage(250, 330, 0.30, 0.0), teinte_fixe(36, 0.95, 0.80)),    # liserés violets sombres -> bronze
    ])
    return poser(img, {(8, 7): (255, 246, 190), (7, 8): (255, 214, 96)})


def graine_biosphere() -> Image.Image:
    """Graine de biosphère : perle de fluix d'AE2, reflets violets passés au vert vivant."""
    img = _ref("ae2:fluix_pearl", "biosphere_seed")
    img = recolorer(img, [
        (plage(230, 345, 0.18), decaler(-150, 1.0, 1.0)),
    ])
    return poser(img, {(7, 7): (210, 255, 150), (8, 8): (120, 210, 90)})


def cle_portail() -> Image.Image:
    """Clé de portail : carte avancée d'AE2, contacts sarcelle passés au violet, corps teinté."""
    img = _ref("ae2:advanced_card", "gate_key")
    return recolorer(img, [
        (plage(150, 210, 0.25), teinte_fixe(276, 0.95, 1.0)),         # contacts -> violet
        (lambda h, s, v, x, y: 0.05 <= s < 0.25 and x < 9, lambda h, s, v: (268, 0.12, v)),  # reflet violacé du corps
    ])


def credit_helion() -> Image.Image:
    """Crédit Hélion : carte basique d'AE2, corps chauffé, contacts or gardés."""
    img = _ref("ae2:basic_card", "helion_credit")
    return recolorer(img, [
        (lambda h, s, v, x, y: s < 0.30 and x < 9, lambda h, s, v: (38, 0.20 + s * 0.4, min(1.0, v * 1.05))),
    ])


def plaque_coque() -> Image.Image:
    """Plaque de coque : presse d'ingénierie d'AE2, métal blanc cassé, carré central orange (peinture de la Méridienne)."""
    img = _ref("ae2:engineering_processor_press", "hull_plate")
    img = recolorer(img, [
        (lambda h, s, v, x, y: s < 0.30, lambda h, s, v: (42, 0.10 + s * 0.4, min(1.0, v * 1.08))),
    ])
    return poser(img, {(7, 6): (222, 120, 44), (8, 6): (222, 120, 44), (7, 7): (216, 110, 36), (8, 7): (150, 70, 24)})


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
    """Cellule de pression : cellule de stockage 1k d'AE2, bandes bleues passées à l'ambre (voyant de pression)."""
    img = _ref("ae2:item_storage_cell_1k", "pressure_cell")
    return recolorer(img, [(plage(190, 250, 0.30), teinte_fixe(36, 0.88, 1.1))])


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
    """Fragment d'Architecte : cristal de fluix d'AE2, tons de pierre ancienne, glyphe éteint."""
    img = _ref("ae2:fluix_crystal", "architect_fragment")
    return recolorer(img, [
        (plage(230, 345, 0.18), teinte_fixe(205, 0.20, 0.78)),
        (lambda h, s, v, x, y: s < 0.18, lambda h, s, v: (205, 0.10, v)),
    ])


def fragment_decode() -> Image.Image:
    """Fragment décodé : même cristal, rechargé : cœur doré et pointes cyan."""
    img = _ref("ae2:fluix_crystal", "decoded_fragment")
    img = recolorer(img, [
        (lambda h, s, v, x, y: s >= 0.18 and v > 0.78, teinte_fixe(52, 0.65, 1.1)),   # pointes claires -> or
        (plage(230, 345, 0.18), teinte_fixe(196, 0.82, 1.15)),                          # reste -> cyan
    ])
    return img


def lingot_resonance() -> Image.Image:
    """Lingot de résonance : lingot d'obsidienne raffinée de Mekanism (MIT), teinte passée au bleu indigo avec reflets cyan."""
    img = _ref("mek:ingot_refined_obsidian", "resonance_alloy")
    return recolorer(img, [
        (lambda h, s, v, x, y: s >= 0.10 and v > 0.72, teinte_fixe(190, 0.55, 1.1)),
        (coloree(0.10), decaler(-40, 1.15, 1.0)),
    ])


if __name__ == "__main__":
    sys.exit("module de bibliothèque : lancer tools/textures/gen_galactic.py")
