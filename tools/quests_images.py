#!/usr/bin/env python3
"""Illustrations du livre de quetes (schemas de chaines, de multiblocs, parcours du livre).

Rend, en francais et en anglais, des PNG a partir des vraies textures des mods du pack (jars du cache de
packtool) et les ecrit dans pack/overrides/kubejs/assets/gscore/textures/quests/. Aucune capture du jeu :
tout est dessine par ce script avec Pillow. Police : systeme (Segoe UI, Arial ou DejaVu), ou GS_FONT=<fichier .ttf>.

    python tools/quests_images.py          # ecrit les images (fr et en)
    python tools/quests_images.py --check  # verifie seulement que les textures existent

Le cache est lu dans <build_dir>/cache/mods (local.toml, comme packtool.py).
"""
from __future__ import annotations

import argparse
import io
import sys
import tomllib
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "pack" / "overrides" / "kubejs" / "assets" / "gscore" / "textures" / "quests"

BG, PANEL, INK, DIM = (18, 22, 32), (30, 38, 54), (232, 236, 244), (150, 160, 180)
ACCENT, GOOD, WARN = (110, 190, 255), (120, 220, 150), (255, 190, 90)


def _cache_dir() -> Path:
    loc = ROOT / "local.toml"
    build = ROOT / "build"
    if loc.is_file():
        build = Path(tomllib.loads(loc.read_text(encoding="utf-8")).get("build_dir", build))
    return build / "cache" / "mods"


_JARS: list[zipfile.ZipFile] = []


def jars() -> list[zipfile.ZipFile]:
    if not _JARS:
        for p in sorted(_cache_dir().glob("*.jar")):
            try:
                _JARS.append(zipfile.ZipFile(p))
            except zipfile.BadZipFile:
                pass
    return _JARS


_TEX: dict[str, Image.Image] = {}


def tex(spec: str) -> Image.Image:
    """Texture 'namespace:path' (path relative to textures/, without .png), RGBA."""
    if spec not in _TEX:
        ns, _, path = spec.partition(":")
        name = f"assets/{ns}/textures/{path}.png"
        local = ROOT / "pack" / "overrides" / "kubejs" / name       # objets du pack (gscore:) : textures du depot
        if local.is_file():
            _TEX[spec] = Image.open(local).convert("RGBA")
            return _TEX[spec]
        for z in jars():
            if name in z.namelist():
                im = Image.open(io.BytesIO(z.read(name))).convert("RGBA")
                if im.height > im.width:      # animated strip: first frame
                    im = im.crop((0, 0, im.width, im.width))
                _TEX[spec] = im
                break
        else:
            raise SystemExit(f"texture introuvable : {spec} (cache lu : {_cache_dir()})")
    return _TEX[spec]


FONT_CANDIDATES = [
    "C:/Windows/Fonts/segoeui.ttf", "C:/Windows/Fonts/arial.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", "/usr/share/fonts/dejavu/DejaVuSans.ttf",
    "/System/Library/Fonts/Helvetica.ttc",
]


def font(size: int):
    """Police avec accents : variable GS_FONT, sinon une police systeme courante."""
    import os
    for p in ([os.environ["GS_FONT"]] if os.environ.get("GS_FONT") else []) + FONT_CANDIDATES:
        if Path(p).is_file():
            return ImageFont.truetype(p, size)
    raise SystemExit("aucune police avec accents trouvee : definir GS_FONT=<fichier .ttf>")


class Canvas:
    def __init__(self, w: int, h: int, lang: str):
        self.im = Image.new("RGB", (w, h), BG)
        self.d = ImageDraw.Draw(self.im)
        self.w, self.h, self.lang = w, h, lang

    def t(self, fr: str, en: str) -> str:
        return fr if self.lang == "fr" else en

    def text(self, xy, s, size=26, fill=INK, anchor="la"):
        self.d.text(xy, s, font=font(size), fill=fill, anchor=anchor)

    def panel(self, box, fill=PANEL, outline=(70, 84, 112), r=14):
        self.d.rounded_rectangle(box, r, fill=fill, outline=outline, width=2)

    def icon(self, spec, cx, cy, size=64):
        im = tex(spec).resize((size, size), Image.NEAREST)
        self.im.paste(im, (int(cx - size / 2), int(cy - size / 2)), im)

    def arrow(self, x1, y, x2, label="", color=ACCENT):
        self.d.line([(x1, y), (x2 - 10, y)], fill=color, width=4)
        self.d.polygon([(x2, y), (x2 - 16, y - 9), (x2 - 16, y + 9)], fill=color)
        if label:
            self.text(((x1 + x2) / 2, y - 12), label, 20, color, "ms")

    def node(self, cx, cy, spec=None, label="", sub="", w=130, h=140, fill=PANEL, accent=None):
        """Box with an icon (texture) or a coloured block, a label under it."""
        self.panel((cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2), fill=fill)
        if spec:
            self.icon(spec, cx, cy - 18, 56)
        elif accent:
            self.d.rounded_rectangle((cx - 28, cy - 46, cx + 28, cy + 10), 8, fill=accent)
        self.text((cx, cy + h / 2 - 50), label, 21, INK, "ma")
        if sub:
            self.text((cx, cy + h / 2 - 24), sub, 16, DIM, "ma")

    def save(self, name: str):
        OUT.mkdir(parents=True, exist_ok=True)
        self.im.save(OUT / f"{name}_{self.lang}.png", optimize=True)


# ---------------------------------------------------------------- images

def parcours(lang):
    c = Canvas(1100, 450, lang)
    c.text((550, 30), c.t("Le parcours du livre", "The book's journey"), 34, INK, "ma")
    steps = [(c.t("Accueil", "Start"), (255, 200, 90)), ("0", (140, 170, 255)), ("1", (120, 200, 255)),
             ("2", (100, 220, 220)), ("3", (110, 220, 150)), ("4", (180, 220, 110)),
             ("5", (240, 200, 100)), ("6", (250, 150, 100)), (c.t("Final", "Final"), (255, 120, 140))]
    x0, dx, y = 80, 117, 200
    for i, (lab, col) in enumerate(steps):
        x = x0 + i * dx
        if i:
            c.arrow(x - dx + 42, y, x - 42, color=DIM)
        c.d.rounded_rectangle((x - 42, y - 42, x + 42, y + 42), 16, fill=col)
        c.text((x, y), lab, 34 if i not in (0, 8) else 22, (20, 24, 34), "mm")
        sub = ["", c.t("Naufrage", "Shipwreck"), c.t("Air", "Air"), c.t("Eau", "Water"), c.t("Vie", "Life"),
               c.t("Champ", "Field"), c.t("Éveil", "Awake"), c.t("Synthèse", "Synthesis"), c.t("Moteur", "Engine")][i]
        c.text((x, y + 60), sub, 19, INK, "ma")
    c.text((x0, 120), c.t("HISTOIRE : les ères 0 à 6, dans l'ordre", "STORY: eras 0 to 6, in order"), 22, GOOD, "la")
    c.panel((80, 300, 1020, 400), fill=(26, 32, 46))
    c.text((100, 312), c.t("EN PARALLÈLE, quand l'Histoire vous y renvoie :", "IN PARALLEL, when the Story sends you there:"), 22, WARN)
    c.text((100, 350), c.t("Guides pas à pas  -  Technologie  -  Résonance  -  Vie  -  Exploration  -  Combat  -  Hélion",
                           "Step-by-step guides  -  Technology  -  Resonance  -  Life  -  Exploration  -  Combat  -  Helion"), 22, INK)
    c.save("parcours")


def minerai_x2(lang):
    c = Canvas(960, 480, lang)
    c.text((480, 24), c.t("Quatre voies pour doubler un minerai", "Four ways to double an ore"), 32, INK, "ma")
    rows = [
        ("Create", [("deux roues broyeuses", "two crushing wheels")], (255, 190, 90)),
        ("Immersive Eng.", [("broyeur (multibloc)", "crusher (multiblock)")], (120, 200, 255)),
        ("Mekanism", [("chambre d'enrichissement", "enrichment chamber")], (120, 220, 150)),
        ("Oritech", [("pulvérisateur", "pulverizer")], (220, 140, 255)),
    ]
    for i, (mod, mach, col) in enumerate(rows):
        y = 130 + i * 85
        c.panel((30, y - 34, 930, y + 34), fill=(26, 32, 46))
        c.text((50, y), mod, 26, col, "lm")
        c.icon("mekanism:block/osmium_ore", 300, y, 48)
        c.arrow(335, y + 8, 705, "")
        c.text((520, y - 14), c.t(*mach[0]), 20, INK, "mm")
        c.icon("mekanism:item/dust_osmium", 745, y, 48)
        c.text((790, y), "x2", 34, GOOD, "lm")
    c.text((480, 450), c.t("Mekanism est la seule voie qui monte au-delà du x2", "Mekanism is the only route that goes beyond x2"), 22, WARN, "mm")
    c.save("minerai_x2")


def minerai_meka(lang):
    c = Canvas(960, 480, lang)
    c.text((480, 22), c.t("Les quatre niveaux de Mekanism", "The four Mekanism levels"), 32, INK, "ma")
    rows = [
        ("x2", [("dust_osmium", "enrichissement", "enrichment")]),
        ("x3", [("clump_osmium", "purif. + oxygène", "purif. + oxygen"), ("dust_osmium", "puis x2", "then x2")]),
        ("x4", [("shard_osmium", "injection + HCl", "injection + HCl"), ("clump_osmium", "puis x3", "then x3")]),
        ("x5", [("crystal_osmium", "dissol. + lavage", "dissol. + wash"), ("shard_osmium", "puis x4", "then x4")]),
    ]
    for i, (lab, steps) in enumerate(rows):
        y = 120 + i * 88
        c.panel((20, y - 38, 940, y + 38), fill=(26, 32, 46))
        c.text((40, y), lab, 36, GOOD, "lm")
        c.icon("mekanism:block/osmium_ore", 150, y, 44)
        x = 150
        for spec, a, b in steps:
            c.arrow(x + 28, y, x + 112, c.t(a, b) if False else "")
            c.text((x + 70, y - 28), c.t(a, b), 16, DIM, "mm")
            x += 150
            c.icon(f"mekanism:item/{spec}", x, y, 44)
        c.arrow(x + 28, y, x + 112, "")
        c.icon("mekanism:item/ingot_osmium", x + 150, y, 44)
        c.text((x + 190, y), c.t(f"{lab}", f"{lab}"), 30, GOOD, "lm")
    c.text((480, 462), c.t("minerai  >  machines et produits chimiques  >  lingot", "ore  >  machines and chemicals  >  ingot"), 20, DIM, "mm")
    c.save("minerai_meka")


def gaz(lang):
    c = Canvas(960, 440, lang)
    c.text((480, 22), c.t("D'où viennent les gaz de la chaîne", "Where the chain's gases come from"), 32, INK, "ma")
    cols = [
        (c.t("Eau", "Water"), c.t("séparateur électrolytique", "electrolytic separator"),
         [("O2", c.t("oxygène : x3, x4", "oxygen: x3, x4"), (170, 220, 255)), ("H2", c.t("hydrogène", "hydrogen"), (240, 240, 250))]),
        (c.t("Saumure / sel", "Brine / salt"), c.t("infuseur chimique", "chemical infuser"),
         [("HCl", c.t("HCl : x4 et x5", "HCl: x4 and x5"), (190, 230, 110))]),
        (c.t("Soufre", "Sulfur"), c.t("chambre de dissolution", "dissolution chamber"),
         [("H2SO4", c.t("acide : x5", "acid: x5"), (255, 180, 90))]),
    ]
    for i, (src, mach, outs) in enumerate(cols):
        x = 170 + i * 310
        c.panel((x - 135, 70, x + 135, 410), fill=(26, 32, 46))
        c.text((x, 90), src, 26, ACCENT, "ma")
        c.arrow(x - 40, 150, x + 40, "")
        c.text((x, 160), mach, 19, INK, "ma")
        for j, (sym, desc, col) in enumerate(outs):
            y = 245 + j * 80
            c.d.rounded_rectangle((x - 120, y - 28, x - 40, y + 28), 12, fill=col)
            c.text((x - 80, y), sym, 24, (20, 24, 34), "mm")
            c.text((x - 28, y), desc, 16, INK, "lm")
    c.save("gaz")


def uranium(lang):
    c = Canvas(960, 400, lang)
    c.text((480, 20), c.t("Du lingot d'uranium au combustible", "From uranium ingot to fuel"), 32, INK, "ma")
    xs = [100, 270, 440, 610, 780]
    c.node(xs[0], 150, "mekanism:item/yellow_cake_uranium", c.t("Gâteau jaune", "Yellowcake"), c.t("enrichissement", "enrichment"))
    c.node(xs[1], 150, None, c.t("Oxyde d'U", "U oxide"), c.t("oxydeur chimique", "chem. oxidizer"), accent=(170, 230, 120))
    c.node(xs[2], 150, None, c.t("Hexafluorure", "Hexafluoride"), c.t("infuseur chimique", "chem. infuser"), accent=(255, 200, 100))
    c.node(xs[3], 150, None, c.t("Combustible", "Fuel"), c.t("centrifugeuse", "centrifuge"), accent=(255, 150, 90))
    c.node(xs[4], 150, None, c.t("Réacteur", "Reactor"), c.t("fission", "fission"), accent=(255, 110, 110))
    for i in range(4):
        c.arrow(xs[i] + 62, 150, xs[i + 1] - 62)
    c.node(xs[2], 320, "mekanism:item/fluorite_gem", c.t("Fluorite", "Fluorite"), c.t("+ acide sulf.", "+ sulf. acid"), w=140, h=100)
    c.d.line([(xs[2], 270), (xs[2], 235)], fill=WARN, width=4)
    c.d.polygon([(xs[2], 222), (xs[2] - 9, 238), (xs[2] + 9, 238)], fill=WARN)
    c.text((xs[2] + 80, 250), c.t("acide fluorhydrique", "hydrofluoric acid"), 18, WARN, "lm")
    c.text((480, 380), c.t("Tenue de protection obligatoire : tout ceci est radioactif.", "Protective suit required: all of this is radioactive."), 20, (255, 120, 120), "mm")
    c.save("uranium")


def _cell(c, x, y, s, kind):
    colors = {"C": (80, 90, 110), "W": (60, 120, 200), "F": (255, 150, 60), "R": (255, 90, 90), "A": (255, 220, 90), ".": (22, 26, 38)}
    if kind == "C":
        c.icon("mekanismgenerators:block/fission_reactor_casing", x + s / 2, y + s / 2, s - 2)
    elif kind == "P":
        c.icon("mekanismgenerators:block/fission_reactor_port_input", x + s / 2, y + s / 2, s - 2)
    elif kind == "L":
        c.icon("mekanismgenerators:block/fission_reactor_logic_adapter", x + s / 2, y + s / 2, s - 2)
    else:
        c.d.rectangle((x + 1, y + 1, x + s - 2, y + s - 2), fill=colors.get(kind, (60, 60, 60)))
    c.d.rectangle((x, y, x + s - 1, y + s - 1), outline=(10, 12, 18))


def fission(lang):
    c = Canvas(960, 520, lang)
    c.text((480, 18), c.t("Réacteur de fission 5 x 5 x 6", "5 x 5 x 6 fission reactor"), 32, INK, "ma")
    s = 44
    panels = [
        (c.t("Sol et toit (couches 1 et 6)", "Floor and roof (layers 1 and 6)"), ["CCCCC"] * 5, 60),
        (c.t("Parois (couches 2 à 5)", "Walls (layers 2 to 5)"), ["CCCCC", "CWWWC", "CWFWC", "CWWWC", "CCCCC"], 340),
    ]
    for title, grid, x0 in panels:
        c.text((x0 + 2.5 * s, 78), title, 19, DIM, "ma")
        for r, row in enumerate(grid):
            for q, k in enumerate(row):
                _cell(c, x0 + q * s, 110 + r * s, s, k)
    # port and adapter marks on the wall panel
    _cell(c, 340, 110 + 2 * s, s, "P")
    _cell(c, 340 + 4 * s, 110 + 2 * s, s, "P")
    _cell(c, 340 + 2 * s, 110, s, "L")
    # side cut (5 wide, 6 tall)
    x0 = 640
    c.text((x0 + 2.5 * 34, 78), c.t("Coupe de face", "Front cut"), 19, DIM, "ma")
    rows = ["CCCCC", "CWRWC", "CWAWC", "CWAWC", "CWAWC", "CCCCC"]
    for r, row in enumerate(rows):
        for q, k in enumerate(row):
            _cell(c, x0 + q * 34, 110 + r * 34, 34, k)
    _cell(c, x0, 110 + 3 * 34, 34, "P")
    _cell(c, x0 + 4 * 34, 110 + 3 * 34, 34, "P")
    # legend
    leg = [("C", c.t("coque de réacteur", "reactor casing")), ("P", c.t("port (entrée/sortie)", "port (in/out)")),
           ("L", c.t("adaptateur logique", "logic adapter")),
           ("W", c.t("eau (refroidissement)", "water (coolant)")),
           ("A", c.t("assemblages (x3)", "assemblies (x3)")), ("R", c.t("tige de contrôle", "control rod")),
           ("F", c.t("colonne centrale", "central column"))]
    for i, (k, lab) in enumerate(leg):
        x = 40 + (i % 3) * 310
        y = 380 + (i // 3) * 40
        _cell(c, x, y, 28, k)
        c.text((x + 36, y + 14), lab, 17, INK, "lm")
    c.save("fission")


def evaporation(lang):
    c = Canvas(880, 440, lang)
    c.text((440, 18), c.t("Usine d'évaporation thermique (exemple)", "Thermal evaporation plant (example)"), 30, INK, "ma")
    s = 56
    blk, ctl, vlv = ("mekanism:block/thermal_evaporation_block", "mekanism:block/thermal_evaporation_controller",
                     "mekanism:block/thermal_evaporation_valve")

    def cell(x, y, spec):
        c.icon(spec, x + s / 2, y + s / 2, s - 2)
        c.d.rectangle((x, y, x + s - 1, y + s - 1), outline=(10, 12, 18))

    c.text((60 + 2 * s, 66), c.t("Vue de dessus (4 x 4)", "Top view (4 x 4)"), 19, DIM, "ma")
    for r in range(4):
        for q in range(4):
            x, y = 60 + q * s, 100 + r * s
            if 0 < r < 3 and 0 < q < 3:
                c.d.rectangle((x, y, x + s - 1, y + s - 1), fill=(22, 26, 38), outline=(10, 12, 18))
                continue
            spec = blk
            if (r, q) == (3, 1):
                spec = ctl
            elif (r, q) in ((1, 0), (2, 3)):
                spec = vlv
            cell(x, y, spec)
    x0 = 420
    c.text((x0 + 2 * s, 66), c.t("Vue de face (4 de haut)", "Front view (4 tall)"), 19, DIM, "ma")
    for r in range(4):
        for q in range(4):
            spec = blk
            if (r, q) == (1, 1):
                spec = ctl
            elif (r, q) in ((2, 0), (2, 3)):
                spec = vlv
            cell(x0 + q * s, 100 + r * s, spec)
    leg = [(ctl, c.t("contrôleur", "controller")), (vlv, c.t("vanne (entrée, sortie)", "valve (in, out)")),
           (blk, c.t("bloc d'évaporation", "evaporation block"))]
    for i, (spec, lab) in enumerate(leg):
        c.icon(spec, 60 + i * 280 + 14, 372, 28)
        c.text((60 + i * 280 + 36, 372), lab, 17, INK, "lm")
    c.save("evaporation")


# ---------------------------------------------------------------- grandes oeuvres (une image par oeuvre, voir quests-src)
# Chaque schema : des matieres (colonne de gauche) -> un segment fabrique en serie (milieu) -> l'oeuvre (droite), avec les
# autres ingredients de l'oeuvre sous elle. Un noeud : (texture ou None, (fr, en), quantite[, couleur si pas de texture]).
STEEL, WOOD, STONE, MAG = (170, 176, 190), (205, 170, 110), (150, 150, 160), (255, 200, 90)
OEUVRES = {
    "cuve": dict(
        title=("La Cuve glacée", "The Glacial Vat"),
        inputs=[("gscore:item/regolith_ice", ("Glace de régolithe", "Regolith ice"), "x64"),
                (None, ("Creuset de chêne", "Oak crucible"), "x8", WOOD)],
        machine=("établi", "crafting table"),
        mid=("gscore:item/frozen_crucible", ("Creuset givré", "Frozen crucible"), "x8"),
        extras=[(None, ("Tonneau de pierre", "Stone barrel"), "x1", STONE)],
        final=("gscore:item/glacial_vat", ("La Cuve glacée", "The Glacial Vat"), ""),
        final_machine=("établi", "crafting table")),
    "moulin": dict(
        title=("Le Moulin de l'atmosphère", "The Atmosphere Mill"),
        inputs=[(None, ("Palier de moulin", "Windmill bearing"), "x12", STEEL),
                (None, ("Voile blanche", "White sail"), "x24", (235, 235, 235)),
                ("create:item/brass_sheet", ("Plaque de laiton", "Brass sheet"), "x24")],
        machine=("assemblage Create", "Create assembly"),
        mid=("gscore:item/wind_rotor", ("Rotor éolien", "Wind rotor"), "x12"),
        extras=[(None, ("Carter de laiton", "Brass gearbox"), "x12", MAG), (None, ("Carter d'andésite", "Andesite casing"), "x12", STONE)],
        final=("gscore:item/atmosphere_mill", ("Le Moulin", "The Mill"), ""),
        final_machine=("6 x 6 assembleurs mécaniques", "6 x 6 mechanical crafters")),
    "mine": dict(
        title=("La grande mine d'ysorite", "The Great Ysorite Mine"),
        inputs=[(None, ("Lingot d'acier", "Steel ingot"), "x24", STEEL),
                (None, ("Poudre de nickel", "Nickel dust"), "x12", (190, 200, 150)),
                (None, ("Poudre de coke", "Coke dust"), "x12", (90, 90, 100))],
        machine=("four à arc", "arc furnace"),
        mid=("gscore:item/ysorite_ingot", ("Lingot d'ysorite", "Ysorite ingot"), "x12"),
        extras=[("gscore:item/valve_circuit", ("Circuit à lampes", "Valve circuit"), "x2"),
                ("immersiveengineering:block/metal_decoration/heavy_engineering", ("Ingénierie lourde", "Heavy engineering"), ("pompes, blocs", "pumps, blocks"))],
        final=("gscore:item/ysorite_drillhead", ("La grande mine", "The Great Mine"), ""),
        final_machine=("établi d'ingénieur", "engineer's workbench")),
    "arche": dict(
        title=("L'Arche verte", "The Green Ark"),
        inputs=[(None, ("Pylône de terraformation", "Terraforming pylon"), "x8", MAG),
                ("naturesaura:item/infused_iron", ("Fer infusé + feuille d'or", "Infused iron + gold leaf"), "x16 + x16"),
                ("ars_nouveau:item/source_gem", ("Gemme de source", "Source gem"), "x16"),
                (None, ("Pot de culture en terre cuite", "Terracotta botany pot"), "x16", (200, 120, 90))],
        machine=("appareil d'enchantement", "enchanting apparatus"),
        mid=("gscore:item/aura_keystone", ("Clé de voûte d'aura", "Aura keystone"), "x8"),
        extras=[("gscore:item/biosphere_seed", ("Graine de biosphère", "Biosphere seed"), "x1")],
        final=("gscore:item/green_ark", ("L'Arche verte", "The Green Ark"), ""),
        final_machine=("appareil d'enchantement", "enchanting apparatus")),
    "centrale": dict(
        title=("La centrale de la Magnétosphère", "The Magnetosphere Plant"),
        inputs=[("gscore:item/magnetic_coil", ("Bobine magnétique", "Magnetic coil"), "x4"),
                ("mekanism:item/dust_diamond", ("Diamant (infusion)", "Diamond (infusion)"), "x160")],
        machine=("infuseur métallurgique", "metallurgic infuser"),
        mid=("gscore:item/field_stabilizer", ("Stabilisateur de champ", "Field stabilizer"), "x4"),
        extras=[(None, ("Assemblage de combustible", "Fuel assembly"), "x1", (170, 220, 120)),
                ("mekanismgenerators:item/turbine_blade", ("Rotor de turbine", "Turbine rotor"), "x1")],
        final=("gscore:item/magnetosphere_plant", ("La centrale", "The Plant"), ""),
        final_machine=("orbe d'énergie, 20 M FE", "energizing orb, 20 M FE")),
    "archive": dict(
        title=("L'archive ouverte", "The Open Archive"),
        inputs=[("gscore:item/decoded_fragment", ("Fragment décodé", "Decoded fragment"), "x4"),
                ("ae2:item/printed_logic_processor", ("Processeur logique imprimé", "Printed logic processor"), "x4"),
                ("ae2:item/printed_silicon", ("Silicium imprimé", "Printed silicon"), "x4")],
        machine=("inscripteur AE2", "AE2 inscriber"),
        mid=("gscore:item/archive_plate", ("Plaque d'archive", "Archive plate"), "x4"),
        extras=[(None, ("Ordinateur avancé", "Advanced computer"), "x2", MAG),
                ("advancedperipherals:block/peripheral_casing", ("Boîtier de périph.", "Peripheral casing"), "x2"),
                ("advanced_ae:item/quantum_alloy", ("Alliage quantique", "Quantum alloy"), "x1")],
        final=("gscore:item/open_archive", ("L'archive ouverte", "The Open Archive"), ""),
        final_machine=("établi", "crafting table")),
    "reacteur": dict(
        title=("Le Réacteur-Cœur", "The Heart Reactor"),
        inputs=[("draconicevolution:block/reactor/reactor_core", ("Noyau de réacteur", "Reactor core"), "x1"),
                ("gscore:item/synthesis_core", ("Noyau de Synthèse", "Synthesis core"), "x2"),
                ("gscore:item/resonance_alloy", ("Alliage de Résonance", "Resonance alloy"), "x1")],
        machine=("fusion draconique", "draconic fusion"),
        mid=(None, ("Cœur éveillé", "Awakened core"), ("catalyseur", "catalyst"), (255, 140, 90)),
        extras=[(None, ("Cellule ultime", "Ultimate cell"), "x2", (150, 120, 230)),
                (None, ("Fournisseur ultime", "Ultimate provider"), "x1", (150, 120, 230)),
                ("alchemistry:block/fusion_chamber_controller_off", ("Chambre de fusion", "Fusion chamber"), "x1")],
        final=("gscore:item/heart_reactor", ("Le Réacteur-Cœur", "The Heart Reactor"), "")),
}


def _wrap(label: str, limit: int) -> list[str]:
    words, lines, cur = label.split(), [], ""
    for w in words:
        if cur and len(cur) + 1 + len(w) > limit:
            lines.append(cur)
            cur = w
        else:
            cur = (cur + " " + w).strip()
    return lines + [cur]


def _node(c, cx, cy, n, w=160, h=104):
    spec, (fr, en), qty = n[0], n[1], n[2]
    top = cy - h / 2
    c.panel((cx - w / 2, top, cx + w / 2, cy + h / 2), fill=PANEL)
    ix = cx - 22 if qty else cx
    if spec:
        c.icon(spec, ix, top + 30, 40)
    else:
        c.d.rounded_rectangle((ix - 18, top + 12, ix + 18, top + 48), 7, fill=n[3] if len(n) > 3 else DIM)
    if qty:
        q = c.t(*qty) if isinstance(qty, tuple) else qty
        c.text((ix + 28, top + 30), q, 17 if len(q) < 9 else 13, WARN, "lm")
    for i, line in enumerate(_wrap(c.t(fr, en), max(8, int(w / 8.4)))[:2]):
        c.text((cx, top + 56 + i * 16), line, 14, INK, "ma")


def _oeuvre(key):
    def draw(lang):
        o = OEUVRES[key]
        c = Canvas(1000, 480, lang)
        c.text((500, 12), c.t(*o["title"]), 30, INK, "ma")
        ys = {1: [215], 2: [155, 290], 3: [105, 215, 325], 4: [85, 180, 275, 370]}[len(o["inputs"])]
        for n, y in zip(o["inputs"], ys):
            _node(c, 110, y, n, w=180, h=90)
            c.d.line([(200, y), (270, y), (270, 215)], fill=DIM, width=3)
        c.arrow(270, 215, 435, "", ACCENT)
        for i, line in enumerate(_wrap(c.t(*o["machine"]), 16)):
            c.text((352, 232 + i * 17), line, 14, ACCENT, "ma")
        _node(c, 520, 215, o["mid"], w=170, h=124)
        c.arrow(605, 215, 755, "", ACCENT)
        _node(c, 840, 215, o["final"], w=170, h=124)
        c.d.rounded_rectangle((753, 150, 927, 280), 14, outline=WARN, width=3)
        if o.get("final_machine"):
            for i, line in enumerate(_wrap(c.t(*o["final_machine"]), 24)):
                c.text((840, 288 + i * 16), line, 14, WARN, "ma")
        ex = o["extras"]
        xs = [840] if len(ex) == 1 else [840 + (i - (len(ex) - 1) / 2) * (120 if len(ex) == 2 else 106) for i in range(len(ex))]
        ew = 160 if len(ex) == 1 else (116 if len(ex) == 2 else 100)
        for n, x in zip(ex, xs):
            _node(c, x, 410, n, w=ew, h=100)
            c.d.line([(x, 360), (x, 330)], fill=WARN, width=3)
            c.d.polygon([(x, 322), (x - 7, 336), (x + 7, 336)], fill=WARN)
        c.save(f"oeuvre_{key}")
    draw.__name__ = f"oeuvre_{key}"
    return draw


IMAGES = [parcours, minerai_x2, minerai_meka, gaz, uranium, fission, evaporation] + [_oeuvre(k) for k in OEUVRES]


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--check", action="store_true", help="verifie les textures sans ecrire")
    args = ap.parse_args(argv)
    if args.check:
        for spec in sorted({"mekanism:block/osmium_ore", "mekanism:item/dust_osmium", "mekanism:item/clump_osmium",
                            "mekanism:item/shard_osmium", "mekanism:item/crystal_osmium", "mekanism:item/ingot_osmium",
                            "mekanism:item/yellow_cake_uranium", "mekanism:item/dust_fluorite", "mekanism:item/fluorite_gem",
                            "mekanism:block/thermal_evaporation_block", "mekanism:block/thermal_evaporation_controller",
                            "mekanism:block/thermal_evaporation_valve", "mekanismgenerators:block/fission_reactor_casing",
                            "mekanismgenerators:block/fission_reactor_port_input",
                            "mekanismgenerators:block/fission_reactor_logic_adapter"}):
            tex(spec)
        print("textures OK")
        return 0
    for lang in ("fr", "en"):
        for fn in IMAGES:
            fn(lang)
    print(f"{len(IMAGES) * 2} images ecrites dans {OUT}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
