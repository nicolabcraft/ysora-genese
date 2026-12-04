#!/usr/bin/env python3
"""Textures 16x16 des objets et blocs KubeJS « gscore: » de Ysora : Genèse.

Chaque texture est dessinée en code, sous forme de grille de 16 lignes de 16
caractères. Le caractère « . » est transparent ; les autres caractères renvoient
à la palette de l'objet. Un contour sombre est ajouté automatiquement autour de
chaque forme (sauf « outline=False », utilisé pour le verre).

Commandes :
  python tools/textures/gen_galactic.py                  écrit les PNG et la planche
  python tools/textures/gen_galactic.py --sans-planche   écrit seulement les PNG
  python tools/textures/gen_galactic.py --planche CHEMIN écrit la planche ailleurs

Les composants sont dérivés de textures de mods du pack (circuits : Applied Energistics 2, CC BY-NC-SA 3.0 ; le reste
Mekanism, Oritech, Industrial Foregoing, etc. : MIT ou CC0) : applied_style.py lit la texture dans le jar du mod (cache de
`python tools/packtool.py fetch`) et la
recolore. Crédits et licences : docs/credits-textures.md. Les noms doivent correspondre à startup_scripts/registry/items.js et blocks.js :
le script refuse de tourner si un objet n'a pas de texture, ou si une texture
ne correspond à aucun objet. Dépendance : Pillow. Doc : docs/outils/textures.md.
"""
from __future__ import annotations

import argparse
import math
import re
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).resolve().parent))
import applied_style as ap  # noqa: E402
import oeuvres_style as oeuvres  # noqa: E402

RACINE = Path(__file__).resolve().parents[2]
PACK = RACINE / "pack" / "overrides" / "kubejs"
TEXTURES = PACK / "assets" / "gscore" / "textures"
REGISTRE = PACK / "startup_scripts" / "registry"
COMPANION = RACINE / "companion-mod" / "src" / "main" / "resources" / "assets" / "gscore" / "textures" / "item"
PLANCHE_PAR_DEFAUT = Path("F:/dev-tmp/galactic/textures/planche.png")

TAILLE = 16
ECHELLE_PLANCHE = 8
CONTOUR = (28, 28, 32, 255)
FOND_PLANCHE = (139, 139, 139, 255)
VOISINS = ((1, 0), (-1, 0), (0, 1), (0, -1))


def sprite(kind: str, palette: dict, rows: list[str], outline: bool = True) -> dict:
    return {"kind": kind, "palette": palette, "rows": rows, "outline": outline}


# ---------------------------------------------------------------------------
# Ère 0 : Naufrage
# ---------------------------------------------------------------------------

SPRITES: dict[str, dict] = {}

# Ferraille de la Méridienne : morceau de métal plié, trace de peinture orange.
SPRITES["meridian_scrap"] = sprite(
    "item",
    {
        "H": (178, 186, 186),  # reflet métal
        "M": (118, 126, 128),  # métal terni
        "D": (70, 76, 82),     # métal dans l'ombre
        "O": (222, 124, 46),   # peinture orange écaillée
        "R": (150, 72, 30),    # rouille de la peinture
    },
    [
        "................",
        "................",
        "..HHHHMMMM......",
        "..HHMMMMMMD.....",
        "..HMMOOMMMDD....",
        "..HMOOOMMDDD....",
        "...HMOOMMDDDD...",
        "....MOOMMDDDD...",
        "....MRRDDDDD....",
        ".....RRDDDDM....",
        "......RDDDMM....",
        ".......RDDMM....",
        "........RRD.....",
        "................",
        "................",
        "................",
    ],
)

# Glace de régolithe : cristal bleu pâle, grains gris dans la masse.
SPRITES["regolith_ice"] = sprite(
    "item",
    {
        "W": (240, 252, 255),  # reflet
        "I": (196, 232, 246),  # glace claire
        "B": (120, 190, 226),  # glace moyenne
        "b": (62, 128, 180),   # glace profonde
        "G": (128, 128, 134),  # grain gris
        "g": (84, 86, 92),     # grain sombre
    },
    [
        "................",
        "................",
        ".......WW.......",
        "......WIIB......",
        ".....WIIIBB.....",
        "....WIIIIBBB....",
        "...WIIGIBBBbb...",
        "...WIIIIIBBBb...",
        "..WIIIIIIBBBBb..",
        "..WIIgIIIBBBbb..",
        "...WIIIGIBBbb...",
        "...WIIIBBBbbb...",
        "....WIBBbbb.....",
        ".....WBbb.......",
        "......bb........",
        "................",
    ],
)

# Spores de spiruline : petit sac de toile avec des points verts.
SPRITES["spirulina_spores"] = sprite(
    "item",
    {
        "T": (206, 196, 170),  # toile claire
        "t": (160, 150, 126),  # toile dans l'ombre
        "C": (96, 88, 76),     # cordon
        "G": (120, 214, 104),  # spore claire
        "g": (44, 126, 58),    # spore sombre
    },
    [
        "................",
        "................",
        ".....CCCCCC.....",
        "......TTTT......",
        ".....TTTTTT.....",
        "....TTTTTTTT....",
        "...TTgTTGTTTt...",
        "...TGTTTgTGTt...",
        "...TTTgTTTGTt...",
        "...TgTTGTgTTt...",
        "...TTTTgTTGTt...",
        "...TGTTTTgTTt...",
        "...tTTGTTTgTt...",
        "...tttttttttt...",
        "................",
        "................",
    ],
)

# Tapis de spiruline : nappe d'algues vert sombre, bord plus foncé.
SPRITES["spirulina_mat"] = sprite(
    "item",
    {
        "D": (38, 92, 50),    # algue sombre
        "M": (62, 128, 72),   # algue moyenne
        "L": (104, 172, 106), # reflet
        "Q": (22, 56, 36),    # bord replié
    },
    [
        "................",
        "................",
        "................",
        "..DMMDDMLMDDMD..",
        "..MDLMDDMMDLDM..",
        "..DMDDMLMDDMMD..",
        "..MMDLMDDMLMDD..",
        "..DDMDDMMLDMDM..",
        "..MLDMDDMDMMLD..",
        "..DDMMDLDMMDDM..",
        "..MDDMLMDDMDLD..",
        "..DMDDMDMLDDMM..",
        "..QQDDQQDDQQDD..",
        "................",
        "................",
        "................",
    ],
)

# Spiruline : brins verts en diagonale, reflet sur le bord gauche.
SPRITES["spirulina"] = sprite(
    "item",
    {
        "L": (176, 236, 140),  # reflet
        "S": (96, 190, 96),    # brin
        "d": (54, 136, 70),    # brin dans l'ombre
    },
    [
        "................",
        "................",
        "..........LS....",
        ".........LS.....",
        "........LS..LS..",
        "........LS.LS...",
        ".......LS..LS...",
        "......LS..LS....",
        ".....LS..LS.....",
        ".....Ld.Ld......",
        "....Ld.Ld.......",
        "...Ld.Ld........",
        "..Ld.Ld.........",
        "....Ld..........",
        "................",
        "................",
    ],
)

# Barre nutritive : barre vert-brun dans un emballage d'alu gris.
SPRITES["nutrient_bar"] = sprite(
    "item",
    {
        "F": (210, 212, 216),  # alu clair
        "f": (150, 154, 162),  # alu moyen
        "k": (100, 104, 112),  # sertissage
        "N": (112, 126, 64),   # barre vert-brun
        "n": (70, 82, 40),     # barre sombre
        "p": (150, 160, 94),   # grain clair
    },
    [
        "................",
        "................",
        "................",
        "................",
        "..kffffffffffk..",
        "..fFFFFFFFFFFf..",
        "..fFNNNNNNNNFf..",
        "..kFNpNNnNNpFk..",
        "..kFNNnNpNNNFk..",
        "..fFNNNpNNnNFf..",
        "..fFFFFFFFFFFf..",
        "..kffffffffffk..",
        "................",
        "................",
        "................",
        "................",
    ],
)

# Ration de survie : boîte métallique, bande orange et étiquette crème.
SPRITES["survival_ration"] = sprite(
    "item",
    {
        "H": (206, 212, 214),  # couvercle
        "M": (150, 156, 160),  # métal
        "D": (92, 98, 106),    # bord sombre
        "O": (222, 120, 44),   # bande orange
        "o": (158, 74, 28),    # orange sombre
        "L": (236, 230, 212),  # étiquette
    },
    [
        "................",
        "................",
        "................",
        "..HHHHHHHHHHHD..",
        "..MMMMMMMMMMMD..",
        "..DDDDDDDDDDDD..",
        "..MHMMMMMMMMMD..",
        "..OOOOOOOOOOOo..",
        "..OLLLLLLLLLOo..",
        "..OOOOOOOOOOOo..",
        "..MMMMMMMMMMMD..",
        "..MMMMMMMMMMDD..",
        "..DDDDDDDDDDDD..",
        "................",
        "................",
        "................",
    ],
)

# ---------------------------------------------------------------------------
# Ère 1 : Atmosphère
# ---------------------------------------------------------------------------

# ---------------------------------------------------------------------------
# Ère 2 : Hydrosphère
# ---------------------------------------------------------------------------

# ---------------------------------------------------------------------------
# Ère 3 : Biosphère
# ---------------------------------------------------------------------------

# ---------------------------------------------------------------------------
# Ère 4 : Magnétosphère
# ---------------------------------------------------------------------------

# ---------------------------------------------------------------------------
# Ère 5 : Éveil
# ---------------------------------------------------------------------------

# Éclat d'Architecte : pierre sombre ancienne, glyphe éteint. Même dessin que
# le fragment décodé : seule la palette change (glyphe sombre ou allumé).
ECLAT_ARCHITECTE = [
    "................",
    "................",
    "......HS........",
    "....HHSSSs......",
    "...HHSSSSSss....",
    "..HHSSSggSSss...",
    "..HHSSgSSgSsss..",
    "..HHSgSccSgsss..",
    "..HHSSgSSgSsss..",
    "..HHSSSggSssx...",
    "...HSSSSSSsss...",
    "...HSSSSSsss....",
    "....HSSSsss.....",
    ".....HSSss......",
    "................",
    "................",
]

# ---------------------------------------------------------------------------
# Ère 6 : Synthèse
# ---------------------------------------------------------------------------

# ---------------------------------------------------------------------------
# Composants mécaniques (Create + IE) et monnaie
# ---------------------------------------------------------------------------

# ---------------------------------------------------------------------------
# Blocs
# ---------------------------------------------------------------------------

# Verre de régolithe : cadre fin opaque, intérieur transparent avec reflets.
SPRITES["regolith_glass"] = sprite(
    "block",
    {
        "F": (172, 166, 152, 255),  # cadre clair
        "f": (124, 120, 110, 255),  # cadre sombre
        "h": (240, 240, 232, 170),  # reflet semi-transparent
        "t": (196, 204, 198, 70),   # teinte très légère
    },
    [
        "FFFFFFFFFFFFFFFF",
        "F..............f",
        "F..hh..........f",
        "F.hh...........f",
        "Fh.............f",
        "F.t............f",
        "F..............f",
        "F..............f",
        "F..............f",
        "F..............f",
        "F.............tf",
        "F............ttf",
        "F...........thhf",
        "F.............tf",
        "F..............f",
        "ffffffffffffffff",
    ],
    outline=False,
)

# Blindage de la Méridienne : panneau blanc cassé, rivets, bande orange.
# Bords en trait sombre : les blocs se raccordent en panneaux.
SPRITES["hull_plating"] = sprite(
    "block",
    {
        "W": (228, 226, 216),  # blanc cassé
        "w": (190, 188, 178),  # blanc dans l'ombre
        "E": (120, 118, 112),  # joint et rivet
        "r": (246, 244, 236),  # reflet du rivet
        "O": (216, 118, 44),   # bande orange
        "o": (146, 68, 24),    # orange sombre
    },
    [
        "EEEEEEEEEEEEEEEE",
        "EWWWWWWWWWWWWWwE",
        "EWWWWWWWWWWWWWwE",
        "EWWrEWWWWWWrEWwE",
        "EWWWWWWWWWWWWWwE",
        "EWWWWWWWWWWWWWwE",
        "EWWWWWWWWWWWWWwE",
        "EOOOOOOOOOOOOOoE",
        "EOOOOOOOOOOOOOoE",
        "EooooooooooooooE",
        "EWWWWWWWWWWWWWwE",
        "EWWWWWWWWWWWWWwE",
        "EWWrEWWWWWWrEWwE",
        "EWWWWWWWWWWWWWwE",
        "EwwwwwwwwwwwwwwE",
        "EEEEEEEEEEEEEEEE",
    ],
    outline=False,
)


# ---------------------------------------------------------------------------
# Composants dérivés d'AE2 (CC BY-NC-SA 3.0) et de Mekanism (MIT)
# La texture source est lue dans le jar du mod, puis recolorée (applied_style.py).
# ---------------------------------------------------------------------------

def procedural(kind: str, fabrique) -> dict:
    return {"kind": kind, "make": fabrique}


SPRITES["valve_circuit"] = procedural("item", ap.circuit_valve)                    # AE2 logic_processor, cuivre et lampes ambre
SPRITES["organic_circuit"] = procedural("item", ap.circuit_organique)              # AE2 calculation_processor, vert vivant
SPRITES["ionic_processor"] = procedural("item", ap.processeur_ionique)             # AE2 engineering_processor, bleu électrique
SPRITES["precision_bearing"] = procedural("item", ap.roulement)                    # Industrial Foregoing laser_lens0_inverted, acier
SPRITES["magnetic_coil"] = procedural("item", ap.bobine)                           # Oritech magnetic_coil (CC0)
SPRITES["atmospheric_mechanism"] = procedural("item", lambda: ap.noyau_atmosphere(True))
SPRITES["incomplete_atmospheric_mechanism"] = procedural("item", lambda: ap.noyau_atmosphere(False))
SPRITES["synthesis_core"] = procedural("item", ap.noyau_synthese)                  # ancien médaillon du pack retravaillé
SPRITES["biosphere_seed"] = procedural("item", ap.graine_biosphere)                # Mystical Agriculture inferium_seeds, vert
SPRITES["gate_key"] = procedural("item", ap.cle_portail)                           # Mekanism configuration_card_encoded, violet
SPRITES["helion_credit"] = procedural("item", ap.credit_helion)                    # Oritech gold_gem (CC0)
SPRITES["hull_plate"] = procedural("item", ap.plaque_coque)                        # Oritech plastic_sheet (CC0), bande de danger
SPRITES["carbon_filter"] = procedural("item", ap.filtre_carbone)                   # Industrial Foregoing adult_filter, graphite
SPRITES["pressure_cell"] = procedural("item", ap.cellule_pression)                 # Baubley canister, bandes ambre
SPRITES["servo_actuator"] = procedural("item", lambda: ap.servomoteur(True))       # Mekanism module_motorized_servo_unit
SPRITES["incomplete_servo_actuator"] = procedural("item", lambda: ap.servomoteur(False))
SPRITES["architect_fragment"] = procedural("item", ap.fragment_architecte)         # Undergarden utheric_shard, ardoise
SPRITES["decoded_fragment"] = procedural("item", ap.fragment_decode)               # Undergarden utheric_shard, cyan
SPRITES["resonance_alloy"] = procedural("item", ap.lingot_resonance)               # Mekanism ingot_refined_obsidian, indigo

# Objets du mod compagnon : écrits dans companion-mod (kind "companion").
SPRITES["dead_star_shard"] = procedural("companion", ap.eclat_etoile_morte)         # ancien éclat du pack retravaillé
SPRITES["stellar_shard"] = procedural("companion", ap.eclat_stellaire)              # ancienne étoile du pack retravaillée
SPRITES["star_heart"] = procedural("companion", ap.coeur_etoile)                    # Artifacts crystal_heart
SPRITES["shadow_orb"] = procedural("companion", ap.orbe_ombre)                      # ancienne orbe du pack + reflet Industrial Foregoing
SPRITES["guardian_core"] = procedural("companion", ap.noyau_gardien)                # Mekanism alloy_reinforced

# Grandes oeuvres (une par ere) et leurs segments : voir oeuvres_style.py
SPRITES["frozen_crucible"] = procedural("item", oeuvres.creuset_givre)
SPRITES["glacial_vat"] = procedural("item", oeuvres.cuve_glacee)
SPRITES["incomplete_wind_rotor"] = procedural("item", oeuvres.rotor_incomplet)
SPRITES["wind_rotor"] = procedural("item", oeuvres.rotor_eolien)
SPRITES["atmosphere_mill"] = procedural("item", oeuvres.moulin_atmosphere)
SPRITES["ysorite_ingot"] = procedural("item", oeuvres.lingot_ysorite)
SPRITES["ysorite_drillhead"] = procedural("item", oeuvres.grande_mine)
SPRITES["aura_keystone"] = procedural("item", oeuvres.cle_de_voute)
SPRITES["green_ark"] = procedural("item", oeuvres.arche_verte)
SPRITES["field_stabilizer"] = procedural("item", oeuvres.stabilisateur)
SPRITES["magnetosphere_plant"] = procedural("item", oeuvres.centrale_magnetosphere)
SPRITES["archive_plate"] = procedural("item", oeuvres.plaque_archive)
SPRITES["open_archive"] = procedural("item", oeuvres.archive_ouverte)
SPRITES["heart_reactor"] = procedural("item", oeuvres.reacteur_coeur)


# ---------------------------------------------------------------------------
# Rendu
# ---------------------------------------------------------------------------

def normaliser(couleur: tuple) -> tuple:
    return (*couleur, 255) if len(couleur) == 3 else tuple(couleur)


def dessiner(nom: str, s: dict) -> Image.Image:
    if "make" in s:
        return s["make"]()
    rows, palette, contour = s["rows"], {k: normaliser(v) for k, v in s["palette"].items()}, s["outline"]
    if len(rows) != TAILLE:
        raise ValueError(f"{nom} : {len(rows)} lignes au lieu de {TAILLE}")
    for y, ligne in enumerate(rows):
        if len(ligne) != TAILLE:
            raise ValueError(f"{nom} : ligne {y} de {len(ligne)} caractères au lieu de {TAILLE}")
        for ch in ligne:
            if ch != "." and ch not in palette:
                raise ValueError(f"{nom} : caractère {ch!r} absent de la palette (ligne {y})")

    def occupe(x: int, y: int) -> bool:
        return 0 <= x < TAILLE and 0 <= y < TAILLE and rows[y][x] != "."

    if contour:
        for y in range(TAILLE):
            for x in range(TAILLE):
                if occupe(x, y) and (x in (0, TAILLE - 1) or y in (0, TAILLE - 1)):
                    raise ValueError(f"{nom} : la forme touche le bord, le contour ne tient pas")

    img = Image.new("RGBA", (TAILLE, TAILLE), (0, 0, 0, 0))
    for y in range(TAILLE):
        for x in range(TAILLE):
            if rows[y][x] != ".":
                img.putpixel((x, y), palette[rows[y][x]])
            elif contour and any(occupe(x + dx, y + dy) for dx, dy in VOISINS):
                img.putpixel((x, y), CONTOUR)
    return img


def ids_registre(fichier: Path) -> set[str]:
    texte = fichier.read_text(encoding="utf-8")
    return set(re.findall(r"event\.create\('gscore:([a-z0-9_]+)'", texte))


def verifier_registre() -> list[str]:
    erreurs = []
    for kind, fichier in (("item", REGISTRE / "items.js"), ("block", REGISTRE / "blocks.js")):
        attendus = ids_registre(fichier)
        definis = {nom for nom, s in SPRITES.items() if s["kind"] == kind}
        for nom in sorted(attendus - definis):
            erreurs.append(f"{kind} {nom} : déclaré dans {fichier.name}, sans texture")
        for nom in sorted(definis - attendus):
            erreurs.append(f"{kind} {nom} : texture sans déclaration dans {fichier.name}")
    return erreurs


def verifier_credits() -> list[str]:
    """Chaque texture dérivée d'un jar doit figurer dans docs/credits-textures.md (auteur, licence, source)."""
    doc = (RACINE / "docs" / "credits-textures.md").read_text(encoding="utf-8")
    return [f"{nom} (source {mod})" for mod, nom, _jar, _ref in ap.utilisees() if f"`{nom}`" not in doc]


def planche(images: list[tuple[str, Image.Image]], chemin: Path) -> None:
    colonnes = 5
    cellule_l = 250
    cellule_h = TAILLE * ECHELLE_PLANCHE + 36
    marge = 12
    lignes = math.ceil(len(images) / colonnes)
    toile = Image.new("RGBA", (colonnes * cellule_l + 2 * marge, lignes * cellule_h + 2 * marge), FOND_PLANCHE)
    dessin = ImageDraw.Draw(toile)
    try:
        police = ImageFont.load_default(size=12)
    except TypeError:
        police = ImageFont.load_default()
    for i, (nom, img) in enumerate(images):
        x0 = marge + (i % colonnes) * cellule_l + (cellule_l - TAILLE * ECHELLE_PLANCHE) // 2
        y0 = marge + (i // colonnes) * cellule_h
        agrandie = img.resize((TAILLE * ECHELLE_PLANCHE, TAILLE * ECHELLE_PLANCHE), Image.NEAREST)
        toile.alpha_composite(agrandie, (x0, y0))
        dessin.text((marge + (i % colonnes) * cellule_l + 4, y0 + TAILLE * ECHELLE_PLANCHE + 8),
                    nom, fill=(20, 20, 20, 255), font=police)
    chemin.parent.mkdir(parents=True, exist_ok=True)
    toile.save(chemin)


# Textures redessinées dans gscore_propositions.py et choisies par Nicolas : elles remplacent la grille ci-dessus.
sys.path.insert(0, str(Path(__file__).resolve().parent))
import gscore_propositions as _choix  # noqa: E402

CHOISIES = {
    "spirulina_spores": _choix.spores_a,  # 2026-12-04, proposition A (sachet cousu)
    "spirulina_mat": _choix.spirulina_mat,  # 2026-12-04, planche validée
    "spirulina": _choix.spirulina,
    "nutrient_bar": _choix.nutrient_bar,
    "survival_ration": _choix.survival_ration,
    "hull_plating": _choix.hull_plating,
}


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Génère les textures 16x16 de Ysora : Genèse.")
    parser.add_argument("--sans-planche", action="store_true", help="N'écrit pas la planche de contrôle.")
    parser.add_argument("--planche", type=Path, default=PLANCHE_PAR_DEFAUT,
                        help=f"Chemin de la planche (défaut : {PLANCHE_PAR_DEFAUT}).")
    args = parser.parse_args(argv)

    erreurs = verifier_registre()
    if erreurs:
        print("Incohérence avec le registre KubeJS :", file=sys.stderr)
        for e in erreurs:
            print(f"  - {e}", file=sys.stderr)
        return 1

    rendus: list[tuple[str, Image.Image]] = []
    for nom, s in SPRITES.items():
        img = CHOISIES[nom]() if nom in CHOISIES else dessiner(nom, s)
        cible = COMPANION / f"{nom}.png" if s["kind"] == "companion" else TEXTURES / s["kind"] / f"{nom}.png"
        cible.parent.mkdir(parents=True, exist_ok=True)
        img.save(cible, optimize=True)
        rendus.append((nom, img))
        print(f"ecrit {cible.relative_to(RACINE).as_posix()}")

    manquants = verifier_credits()
    if manquants:
        print("docs/credits-textures.md ne cite pas ces textures dérivées :", file=sys.stderr)
        for m in manquants:
            print(f"  - {m}", file=sys.stderr)
        return 1

    if not args.sans_planche:
        planche(rendus, args.planche)
        print(f"planche {args.planche}")
    print(f"{len(rendus)} textures 16x16 RGBA")
    return 0


if __name__ == "__main__":
    sys.exit(main())
