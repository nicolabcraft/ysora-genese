#!/usr/bin/env python3
"""Textures 16x16 des objets et blocs KubeJS « galactic: » de Galactic Science : Genèse.

Chaque texture est dessinée en code, sous forme de grille de 16 lignes de 16
caractères. Le caractère « . » est transparent ; les autres caractères renvoient
à la palette de l'objet. Un contour sombre est ajouté automatiquement autour de
chaque forme (sauf « outline=False », utilisé pour le verre).

Commandes :
  python tools/textures/gen_galactic.py                  écrit les PNG et la planche
  python tools/textures/gen_galactic.py --sans-planche   écrit seulement les PNG
  python tools/textures/gen_galactic.py --planche CHEMIN écrit la planche ailleurs

Les noms doivent correspondre à startup_scripts/registry/items.js et blocks.js :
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

RACINE = Path(__file__).resolve().parents[2]
PACK = RACINE / "pack" / "overrides" / "kubejs"
TEXTURES = PACK / "assets" / "galactic" / "textures"
REGISTRE = PACK / "startup_scripts" / "registry"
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

# Plaque de coque récupérée : plaque blanche rivetée, usée jusqu'au métal.
SPRITES["hull_plate"] = sprite(
    "item",
    {
        "W": (238, 238, 230),  # peinture blanche
        "w": (200, 202, 196),  # peinture dans l'ombre
        "g": (150, 154, 156),  # éraflure
        "M": (112, 118, 122),  # métal à nu
        "R": (96, 102, 108),   # rivet
    },
    [
        "................",
        "................",
        "..WWWWWWWWWWWw..",
        "..WWRWWWWWWRWw..",
        "..WWWWWWWWWWWw..",
        "..WWWWWWWWWWWw..",
        "..WWWWgWWWWWWw..",
        "..WWWWgWWWWWWw..",
        "..WWWWWWWWMMWw..",
        "..WWWWWWWWMMWw..",
        "..WWWWWWWWWWWw..",
        "..WWRWWWWWWRWw..",
        "..WWWWWWWWWWWw..",
        "..wwwwwwwwwwww..",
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

# Filtre à charbon : cylindre métallique, grille noire.
SPRITES["carbon_filter"] = sprite(
    "item",
    {
        "T": (170, 176, 180),  # couvercle
        "H": (196, 202, 204),  # reflet
        "M": (138, 146, 150),  # métal
        "D": (88, 94, 100),    # métal dans l'ombre
        "S": (56, 60, 66),     # bord bas
        "B": (24, 24, 28),     # grille
    },
    [
        "................",
        "................",
        "....TTTTTTTT....",
        "....HHMMDDDS....",
        "....HMMMDDDS....",
        "....HBBBBBBS....",
        "....HMMMDDDS....",
        "....HBBBBBBS....",
        "....HMMMDDDS....",
        "....HBBBBBBS....",
        "....HMMMDDDS....",
        "....HBBBBBBS....",
        "....HMMMDDDS....",
        "....SSSSSSSS....",
        "................",
        "................",
    ],
)

# ---------------------------------------------------------------------------
# Ère 1 : Atmosphère
# ---------------------------------------------------------------------------

# Mécanisme inachevé : plaque de coque avec un engrenage laiton posé à moitié.
SPRITES["incomplete_atmospheric_mechanism"] = sprite(
    "item",
    {
        "W": (236, 236, 228),  # peinture blanche
        "w": (192, 194, 188),  # peinture dans l'ombre
        "M": (88, 96, 102),    # cavité et trou de boulon vide
        "B": (200, 152, 66),   # laiton
        "b": (128, 88, 34),    # laiton sombre
    },
    [
        "................",
        "................",
        "..WWWWWWWWWWWw..",
        "..WMMMMWWWWWWw..",
        "..WMMMMWbBbWWw..",
        "..WMMMMbBBBbWw..",
        "..WMMMMbBMBbWw..",
        "..WMMMMbBBBbWw..",
        "..WMMMMWbBbWWw..",
        "..WWWWWWWWWWWw..",
        "..WWWWWWWWWMWw..",
        "..WBWWWWWWWWWw..",
        "..WWWWWWWWWWWw..",
        "..wwwwwwwwwwww..",
        "................",
        "................",
    ],
)

# Mécanisme atmosphérique : turbine en acier dans un hublot de verre bleu ciel.
SPRITES["atmospheric_mechanism"] = sprite(
    "item",
    {
        "B": (214, 168, 78),   # laiton clair
        "b": (140, 96, 40),    # laiton sombre
        "G": (176, 220, 242),  # verre bleu ciel
        "g": (100, 160, 210),  # verre plus foncé
        "W": (246, 252, 255),  # reflet
        "S": (150, 172, 190),  # pale de turbine
    },
    [
        "................",
        "................",
        "......BBBB......",
        "....BBGGGGbb....",
        "...BGGGSSGGGgb..",
        "..BGGWGSSGGGgb..",
        "..BGSSSbbSSGgb..",
        "..BGSSSbbSSSGb..",
        "..BGGGGSSGGGgb..",
        "..BGGGGSSGGgGb..",
        "...BGGGSSGGGgb..",
        "...BGGGGGGGGgb..",
        "....BGGGGGGgbb..",
        "......bbbb......",
        "................",
        "................",
    ],
)

# ---------------------------------------------------------------------------
# Ère 2 : Hydrosphère
# ---------------------------------------------------------------------------

# Circuit à lampes : plaque verte, pistes de cuivre, deux tubes à vide orange.
SPRITES["valve_circuit"] = sprite(
    "item",
    {
        "h": (98, 196, 124),   # plaque, reflet
        "V": (36, 118, 66),    # plaque verte
        "v": (22, 72, 42),     # plaque dans l'ombre
        "O": (255, 150, 40),   # verre du tube, lueur orange
        "Y": (255, 226, 140),  # filament chaud
        "m": (168, 172, 170),  # broches métal
        "C": (206, 150, 84),   # piste de cuivre
        "K": (40, 42, 46),     # composant noir
    },
    [
        "................",
        "................",
        "..hhhhhhhhhhhh..",
        "..hVVVVVVVVVVv..",
        "..hVOOVVVVOOVv..",
        "..hVYYVVVVYYVv..",
        "..hVYYVVVVYYVv..",
        "..hVOOVVVVOOVv..",
        "..hVmmVVVVmmVv..",
        "..hVCCCCCCCCVv..",
        "..hVVVVVVVVVVv..",
        "..hVVKKVVVVVVv..",
        "..hVVKKVVVVVVv..",
        "..vvvvvvvvvvvv..",
        "................",
        "................",
    ],
)

# Cellule de pression : cylindre riveté, vanne en haut, manomètre laiton.
SPRITES["pressure_cell"] = sprite(
    "item",
    {
        "H": (214, 218, 222),  # acier, reflet
        "M": (150, 156, 162),  # acier
        "D": (92, 98, 106),    # acier dans l'ombre
        "R": (66, 72, 80),     # rivet
        "B": (206, 160, 72),   # laiton du manomètre
        "b": (140, 96, 40),    # laiton sombre, axe
        "G": (238, 234, 218),  # cadran crème
        "N": (204, 58, 40),    # aiguille rouge
    },
    [
        "................",
        ".......BB.......",
        "....DDDDDDDD....",
        "....HMMMMMMD....",
        "....HMBBBBMD....",
        "....HBGGGNBD....",
        "....HBGGNGBD....",
        "....HBGbGGBD....",
        "....HBGGGGBD....",
        "....HMBBBBMD....",
        "....HRMMMMRD....",
        "....HMMMMMMD....",
        "....HRMMMMRD....",
        "....DDDDDDDD....",
        "................",
        "................",
    ],
)

# ---------------------------------------------------------------------------
# Ère 3 : Biosphère
# ---------------------------------------------------------------------------

# Circuit organique : plateau sombre vivant, pistes de filaments verts, gemme de source violette.
SPRITES["organic_circuit"] = sprite(
    "item",
    {
        "L": (96, 116, 88),    # plateau, reflet
        "T": (58, 74, 56),     # plateau
        "t": (34, 44, 34),     # plateau dans l'ombre
        "b": (22, 30, 24),     # bord bas
        "F": (142, 246, 120),  # filament lumineux
        "f": (62, 168, 84),    # filament
        "w": (232, 208, 255),  # gemme, reflet
        "V": (150, 90, 220),   # gemme de source
        "v": (86, 40, 150),    # gemme dans l'ombre
    },
    [
        "................",
        "................",
        "....LLLLLLLL....",
        "...LTTTTTTTTt...",
        "..LTTfTTTTTTTt..",
        "..LTTfTwVTTTTt..",
        "..LTFFFVVFFFTt..",
        "..LTTfTVvTTTTt..",
        "..LTTfTvvTfTTt..",
        "..LTTfTTTTfTTt..",
        "..LTTfFFFFFFTt..",
        "..LTTTTfTTTTTt..",
        "...LTTTTTTTTt...",
        "....bbbbbbbb....",
        "................",
        "................",
    ],
)

# Graine de biosphère : graine dorée-verte dans une coque de cristal, cœur lumineux.
SPRITES["biosphere_seed"] = sprite(
    "item",
    {
        "c": (92, 170, 176),   # cristal, bord
        "C": (176, 226, 224),  # cristal
        "W": (246, 255, 255),  # cristal, reflet
        "S": (222, 196, 82),   # graine dorée
        "s": (160, 124, 44),   # graine dans l'ombre
        "G": (126, 206, 96),   # reflet vert
        "Q": (250, 255, 214),  # cœur lumineux
    },
    [
        "................",
        "................",
        "....cWCCCCCc....",
        "...cWCCCCCCCc...",
        "..cWCCCSSCCCCc..",
        "..cWCCSGSSCCCc..",
        "..cCCSSQQSsCcc..",
        "..cCCSQQGSsCcc..",
        "..cCCSGQQSsCcc..",
        "..cCCSSGSsCCcc..",
        "..cCCCSssCCCcc..",
        "...cCCCCCCCCc...",
        "...ccCCCCCCcc...",
        "....cccccccc....",
        "................",
        "................",
    ],
)

# ---------------------------------------------------------------------------
# Ère 4 : Magnétosphère
# ---------------------------------------------------------------------------

# Processeur ionique : puce bleu foncé à broches cyan, cœur lumineux (style AE2).
SPRITES["ionic_processor"] = sprite(
    "item",
    {
        "B": (34, 58, 118),    # corps bleu
        "b": (18, 30, 72),     # corps dans l'ombre
        "H": (72, 110, 178),   # bord éclairé
        "C": (96, 240, 255),   # broche cyan
        "c": (40, 160, 196),   # piste cyan
        "K": (14, 20, 44),     # cadre du cœur
        "X": (120, 248, 255),  # cœur lumineux
    },
    [
        "................",
        "....C.C.C.C.....",
        "...HHHHHHHHHb...",
        "..CHBBBBBBBBbC..",
        "...HBBBBBBBBb...",
        "..CHccKKKKBBbC..",
        "...HBBKXXKBBb...",
        "..CHBBKXXKBBbC..",
        "...HccKKKKBBb...",
        "..CHBBBBBBBBbC..",
        "...HBBBBBBBBb...",
        "...bbbbbbbbbb...",
        ".....C.C.C.C....",
        "................",
        "................",
        "................",
    ],
)

# Alliage de Résonance : lingot violet sombre, reflets cyan, motifs gravés.
SPRITES["resonance_alloy"] = sprite(
    "item",
    {
        "P": (150, 92, 206),   # dessus, reflet violet
        "p": (112, 56, 164),   # dessus dans l'ombre
        "K": (120, 244, 255),  # reflet cyan
        "k": (56, 176, 206),   # cyan atténué
        "V": (92, 40, 146),    # face violette
        "v": (56, 22, 92),     # face dans l'ombre
        "e": (30, 12, 54),     # gravure
    },
    [
        "................",
        "................",
        "................",
        ".....PPPPPP.....",
        "....PKPPPPPP....",
        "...PPPPPKPPPp...",
        "..PPPPPPPPPPPP..",
        "..VVVVVVVVVVVv..",
        "..VVeVVVVeVVVv..",
        "..VKVVVeVVVKVv..",
        "..VVVVVkVVVVVv..",
        "..VVeVVVVeVVvv..",
        "..vvvvvvvvvvvv..",
        "................",
        "................",
        "................",
    ],
)

# Bobine magnétique : bobine de cuivre autour d'un noyau, deux plots au-dessus.
SPRITES["magnetic_coil"] = sprite(
    "item",
    {
        "H": (214, 218, 222),  # acier, reflet
        "M": (150, 156, 162),  # acier
        "D": (92, 98, 106),    # acier dans l'ombre
        "m": (70, 76, 84),     # acier très sombre
        "C": (238, 150, 90),   # cuivre clair
        "c": (206, 110, 60),   # cuivre
        "k": (140, 62, 30),    # cuivre sombre
    },
    [
        "................",
        "................",
        "....HM....HM....",
        "....MM....MM....",
        "..HHkkkkkkkkmm..",
        "..HMCcCcCcCcMD..",
        "..HMCcCcCcCcMD..",
        "..HMCcCcCcCcMD..",
        "..HMCcCcCcCcMD..",
        "..HMCcCcCcCcMD..",
        "..HMCcCcCcCcMD..",
        "..MMkkkkkkkkDD..",
        "..mmmmmmmmmmmm..",
        "................",
        "................",
        "................",
    ],
)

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

SPRITES["architect_fragment"] = sprite(
    "item",
    {
        "H": (98, 96, 116),    # pierre, reflet
        "S": (68, 66, 84),     # pierre
        "s": (44, 42, 58),     # pierre dans l'ombre
        "x": (26, 24, 34),     # fissure
        "g": (46, 86, 98),     # glyphe éteint
        "c": (60, 106, 116),   # centre du glyphe éteint
    },
    ECLAT_ARCHITECTE,
)

# Fragment décodé : même éclat, glyphe allumé en cyan vif.
SPRITES["decoded_fragment"] = sprite(
    "item",
    {
        "H": (98, 96, 116),    # pierre, reflet
        "S": (68, 66, 84),     # pierre
        "s": (44, 42, 58),     # pierre dans l'ombre
        "x": (26, 24, 34),     # fissure
        "g": (120, 246, 255),  # glyphe allumé
        "c": (240, 255, 255),  # centre du glyphe, lumière blanche
    },
    ECLAT_ARCHITECTE,
)

# Clé de Porte : anneau géométrique or et violet, gemme cyan, panneton à dents.
SPRITES["gate_key"] = sprite(
    "item",
    {
        "W": (255, 240, 170),  # or, reflet
        "O": (232, 190, 80),   # or
        "P": (120, 60, 180),   # violet
        "G": (110, 240, 255),  # gemme cyan
        "g": (40, 150, 190),   # gemme dans l'ombre
    },
    [
        "................",
        "................",
        ".....WOOOOO.....",
        "....OPgGGgPO....",
        "....OP....PO....",
        "....OP....PO....",
        "....OP....PO....",
        "....OP....PO....",
        "....OPPPPPPO....",
        ".....OOOOOO.....",
        ".......OO.......",
        ".......OOOO.....",
        ".......OO.......",
        ".......OOO......",
        "................",
        "................",
    ],
)

# ---------------------------------------------------------------------------
# Ère 6 : Synthèse
# ---------------------------------------------------------------------------

# Noyau de Synthèse : sphère mi-laiton mi-cristal violet, cœur blanc-cyan.
SPRITES["synthesis_core"] = sprite(
    "item",
    {
        "B": (226, 180, 88),   # laiton, reflet
        "b": (180, 128, 56),   # laiton
        "k": (112, 72, 32),    # laiton sombre
        "x": (214, 176, 250),  # facette du cristal
        "V": (162, 102, 222),  # cristal violet
        "v": (102, 54, 158),   # cristal dans l'ombre
        "W": (246, 255, 255),  # cœur, blanc
        "C": (120, 240, 255),  # cœur, cyan
        "c": (62, 190, 222),   # bord du cœur
    },
    [
        "................",
        "................",
        ".....BbbxVv.....",
        "...BBBbkxVVVv...",
        "..BBBbbkxVVVvv..",
        "..BBbbbkVVVVvv..",
        "..BbbkcCCcVVvv..",
        "..BbbkCWWCVVvv..",
        "..BbbkCWWCVvvv..",
        "..BbkkcCCcvvvv..",
        "..bbkkkkvvvvvv..",
        "..bbbkkkvvvvvv..",
        "...bbkkvvvvvv...",
        ".....kkkvvv.....",
        "................",
        "................",
    ],
)

# ---------------------------------------------------------------------------
# Composants mécaniques (Create + IE) et monnaie
# ---------------------------------------------------------------------------

# Roulement de précision : bague extérieure en acier, billes, bague intérieure laiton.
SPRITES["precision_bearing"] = sprite(
    "item",
    {
        "H": (214, 218, 222),  # acier, reflet
        "M": (150, 156, 162),  # acier
        "D": (92, 98, 106),    # acier dans l'ombre
        "W": (240, 244, 248),  # bille, reflet
        "K": (40, 44, 52),     # piste sombre entre les billes
        "B": (214, 168, 78),   # laiton, reflet
        "b": (140, 96, 40),    # laiton sombre
    },
    [
        "................",
        ".....HHHHHH.....",
        "....HHHHHHHM....",
        "...HHHWKKWMMM...",
        "..HHKWWKKWWKMM..",
        ".HHHWKBBBBKMMDD.",
        ".HHWWBB..bbMMDD.",
        ".HHKKB....bKKDD.",
        ".HHKKB....bKKDD.",
        ".HHWWBb..bbMMDD.",
        ".HHMWKbbbbKMDDD.",
        "..MMKMMKKMMKDD..",
        "...MMMMKKMDDD...",
        "....MDDDDDDD....",
        ".....DDDDDD.....",
        "................",
    ],
)

# Servo-actionneur inachevé : plaque blanche comme les autres « inachevé »,
# un roulement posé en haut à droite, la cavité du moteur reste vide en bas à gauche.
SPRITES["incomplete_servo_actuator"] = sprite(
    "item",
    {
        "W": (236, 236, 228),  # peinture blanche
        "w": (192, 194, 188),  # peinture dans l'ombre
        "Q": (88, 96, 102),    # cavité vide
        "H": (214, 218, 222),  # acier, reflet
        "M": (150, 156, 162),  # acier
        "D": (92, 98, 106),    # acier dans l'ombre
        "K": (40, 44, 52),     # trou du roulement
    },
    [
        "................",
        "................",
        "..WWWWWWWWWWWw..",
        "..WWWWWWWHHWWw..",
        "..WWWWWWHHHMWw..",
        "..WWWWWHHKKDDw..",
        "..WWWWWHHKKDDw..",
        "..WWWWWWMDDDWw..",
        "..WWQQQWWDDWWw..",
        "..WQQQQQWWWWWw..",
        "..WQQQQQWWWWWw..",
        "..WQQQQQWWWWWw..",
        "..WWQQQWWWWWWw..",
        "..wwwwwwwwwwww..",
        "................",
        "................",
    ],
)

# Servo-actionneur : petit moteur articulé, carter acier, bobine de cuivre visible,
# embout laiton, voyant orange sur le dessus.
SPRITES["servo_actuator"] = sprite(
    "item",
    {
        "Y": (255, 214, 120),  # voyant, reflet
        "O": (255, 150, 40),   # voyant
        "o": (200, 96, 20),    # voyant dans l'ombre
        "H": (214, 218, 222),  # acier, reflet
        "M": (150, 156, 162),  # acier
        "D": (92, 98, 106),    # acier dans l'ombre
        "C": (238, 150, 90),   # cuivre clair
        "c": (206, 110, 60),   # cuivre
        "k": (140, 62, 30),    # cuivre sombre
        "B": (214, 168, 78),   # laiton, reflet
        "b": (140, 96, 40),    # laiton sombre
    },
    [
        "................",
        "....YO..........",
        "....Oo..........",
        "...DDDD.....bbb.",
        ".HHHHHHHHHHDBBb.",
        ".HMMCCCCCMDDBBb.",
        ".HMMcccccMDDBBb.",
        ".HMMCCCCCMDDBBb.",
        ".HMMcccccMDDBBb.",
        ".HMMCCCCCMDDBBb.",
        ".HMMkkkkkMDDBBb.",
        ".DDDDDDDDDDDBBb.",
        ".BMMMMMMMMMMbbb.",
        ".bDDDDDDDDDD....",
        "................",
        "................",
    ],
)

# Monnaie du Consortium Hélion : pièce d'or en relief, losange au centre.
SPRITES["helion_credit"] = sprite(
    "item",
    {
        "W": (255, 240, 170),  # or, reflet
        "O": (232, 190, 80),   # or
        "o": (176, 126, 40),   # or dans l'ombre
        "d": (120, 80, 28),    # losange en relief
    },
    [
        "................",
        ".....WWWWWW.....",
        "....WWOOOOWO....",
        "...WOOWWWOOOO...",
        "..WOWWWWWOOOoO..",
        ".WWOWWWWWOOOooo.",
        ".WOWWWWddOOOooo.",
        ".WOWWWdWWdooooo.",
        ".WOWWWdWWdooooo.",
        ".WOOOOOddoooooo.",
        ".WWOOOOoooooooo.",
        "..OOOOOooooooo..",
        "...Oooooooooo...",
        "....Oooooooo....",
        ".....oooooo.....",
        "................",
    ],
)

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
# Rendu
# ---------------------------------------------------------------------------

def normaliser(couleur: tuple) -> tuple:
    return (*couleur, 255) if len(couleur) == 3 else tuple(couleur)


def dessiner(nom: str, s: dict) -> Image.Image:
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
    return set(re.findall(r"event\.create\('galactic:([a-z0-9_]+)'", texte))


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


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Génère les textures 16x16 de Galactic Science.")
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
        img = dessiner(nom, s)
        cible = TEXTURES / s["kind"] / f"{nom}.png"
        cible.parent.mkdir(parents=True, exist_ok=True)
        img.save(cible, optimize=True)
        rendus.append((nom, img))
        print(f"ecrit {cible.relative_to(RACINE).as_posix()}")

    if not args.sans_planche:
        planche(rendus, args.planche)
        print(f"planche {args.planche}")
    print(f"{len(rendus)} textures 16x16 RGBA")
    return 0


if __name__ == "__main__":
    sys.exit(main())
