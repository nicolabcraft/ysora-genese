"""Genere les civilisations souterraines d'Ysora (mod compagnon gscore).

Sorties (a relancer apres un changement) :
  companion-mod/src/main/resources/data/gscore/structure/civilisations/*.nbt        les gabarits (NBT gzip, DataVersion 3955)
  companion-mod/src/main/resources/data/gscore/worldgen/structure/*.json            une entree par structure
  companion-mod/src/main/resources/data/gscore/worldgen/structure_set/civ_*.json    espacement par nature
  companion-mod/src/main/resources/data/gscore/tags/worldgen/structure/breathable.json  les structures a l'air respirable
  companion-mod/src/main/resources/data/gscore/loot_table/chests/civilization/*.json, parts/*.json, entities/vault_warden.json
Option --preview : vues isometriques des gabarits dans .maquettes/structures/ (PIL).

Chaque gabarit est une boite pleine : un manteau de deepslate enferme les salles (aucune grotte ne les ouvre),
les marqueurs sont des blocs de structure en mode DATA (voir CivilizationMobs.java) :
  boss, echo, drifter:<pillager|vindicator>, mob:<id>, villager:<survivor|watcher>, book:<id>:<facing>, shaft.
Docs : docs/monde/civilisations.md
"""
import gzip
import json
import pathlib
import random
import struct
import sys

REPO = pathlib.Path(__file__).resolve().parents[2]
DATA = REPO / "companion-mod/src/main/resources/data/gscore"
DATA_VERSION = 3955
NS = "gscore"


# ----------------------------------------------------------------------------- NBT
def _s(text):
    raw = text.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


class T:
    """Un tag NBT type : T.b(1), T.i(5), T.s("x"), T.f(1.0), T.l(5, [...]), dict pour un compose."""

    def __init__(self, kind, value):
        self.kind, self.value = kind, value

    @staticmethod
    def b(v): return T(1, v)
    @staticmethod
    def i(v): return T(3, v)
    @staticmethod
    def L(v): return T(4, v)
    @staticmethod
    def f(v): return T(5, v)
    @staticmethod
    def s(v): return T(8, v)
    @staticmethod
    def l(kind, items): return T(9, (kind, items))


def _kind(v):
    if isinstance(v, T):
        return v.kind
    if isinstance(v, dict):
        return 10
    raise TypeError(v)


def _payload(v):
    if isinstance(v, dict):
        out = b""
        for key, item in v.items():
            out += struct.pack(">B", _kind(item)) + _s(key) + _payload(item)
        return out + b"\x00"
    k = v.kind
    if k == 1: return struct.pack(">b", v.value)
    if k == 3: return struct.pack(">i", v.value)
    if k == 4: return struct.pack(">q", v.value)
    if k == 5: return struct.pack(">f", v.value)
    if k == 8: return _s(v.value)
    if k == 9:
        kind, items = v.value
        return struct.pack(">Bi", kind, len(items)) + b"".join(_payload(x) for x in items)
    raise TypeError(k)


def write_nbt(path, root):
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = struct.pack(">B", 10) + _s("") + _payload(root)
    with open(path, "wb") as fh:
        # mtime fixe : le fichier ne change pas d'un lancement a l'autre
        fh.write(gzip.compress(raw, 9, mtime=0))


# ----------------------------------------------------------------------------- grille de blocs
AIR = "minecraft:air"


class Grid:
    def __init__(self, sx, sy, sz, shell="minecraft:deepslate"):
        self.size = (sx, sy, sz)
        self.cells = {}
        self.nbt = {}
        for x in range(sx):
            for y in range(sy):
                for z in range(sz):
                    self.cells[(x, y, z)] = shell

    def set(self, x, y, z, state, nbt=None):
        assert (x, y, z) in self.cells, ("hors gabarit", x, y, z, self.size)
        self.cells[(x, y, z)] = state
        if nbt is not None:
            self.nbt[(x, y, z)] = nbt
        else:
            self.nbt.pop((x, y, z), None)

    def get(self, x, y, z):
        return self.cells.get((x, y, z))

    def fill(self, x0, y0, z0, x1, y1, z1, state):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, state)

    def room(self, x0, y0, z0, x1, y1, z1, wall, floor=None, ceiling=None):
        """Salle a coque : (x0..x1, y0..y1, z0..z1) est le volume d'air, la coque l'entoure d'un bloc."""
        self.fill(x0 - 1, y0 - 1, z0 - 1, x1 + 1, y1 + 1, z1 + 1, wall)
        self.fill(x0, y0, z0, x1, y1, z1, AIR)
        if floor:
            self.fill(x0, y0 - 1, z0, x1, y0 - 1, z1, floor)
        if ceiling:
            self.fill(x0, y1 + 1, z0, x1, y1 + 1, z1, ceiling)

    def marker(self, x, y, z, text):
        self.set(x, y, z, "minecraft:structure_block[mode=data]", {
            "id": T.s("minecraft:structure_block"), "metadata": T.s(text), "mode": T.s("DATA"), "name": T.s(""),
            "author": T.s(""), "rotation": T.s("NONE"), "mirror": T.s("NONE"), "ignoreEntities": T.b(1),
            "powered": T.b(0), "showair": T.b(0), "showboundingbox": T.b(1), "integrity": T.f(1.0), "seed": T.L(0),
            "posX": T.i(0), "posY": T.i(1), "posZ": T.i(0), "sizeX": T.i(0), "sizeY": T.i(0), "sizeZ": T.i(0)})

    def chest(self, x, y, z, facing, loot, barrel=False):
        name = "minecraft:barrel[facing=up]" if barrel else f"minecraft:chest[facing={facing},type=single,waterlogged=false]"
        self.set(x, y, z, name, {"id": T.s("minecraft:barrel" if barrel else "minecraft:chest"),
                                 "LootTable": T.s(f"{NS}:chests/civilization/{loot}")})

    def dispenser(self, x, y, z, facing, arrows=8):
        self.set(x, y, z, f"minecraft:dispenser[facing={facing},triggered=false]", {
            "id": T.s("minecraft:dispenser"),
            "Items": T.l(10, [{"Slot": T.b(0), "id": T.s("minecraft:arrow"), "count": T.i(arrows)}])})

    def bed(self, x, y, z, facing, color):
        dx, dz = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}[facing]
        self.set(x, y, z, f"minecraft:{color}_bed[facing={facing},part=foot,occupied=false]")
        self.set(x + dx, y, z + dz, f"minecraft:{color}_bed[facing={facing},part=head,occupied=false]")

    def ladder(self, x, z, y0, y1, facing):
        for y in range(y0, y1 + 1):
            self.set(x, y, z, f"minecraft:ladder[facing={facing},waterlogged=false]")

    def pillar(self, x, z, y0, y1, state, cap=None):
        for y in range(y0, y1 + 1):
            self.set(x, y, z, state)
        if cap:
            self.set(x, y1 + 1, z, cap)

    def to_nbt(self):
        palette, index, blocks = [], {}, []
        for pos in sorted(self.cells):
            state = self.cells[pos]
            if state not in index:
                index[state] = len(palette)
                name, _, props = state.partition("[")
                entry = {"Name": T.s(name)}
                if props:
                    entry["Properties"] = {k: T.s(v) for k, v in (p.split("=") for p in props.rstrip("]").split(","))}
                palette.append(entry)
            block = {"pos": T.l(3, [T.i(c) for c in pos]), "state": T.i(index[state])}
            if pos in self.nbt:
                block["nbt"] = self.nbt[pos]
            blocks.append(block)
        return {
            "DataVersion": T.i(DATA_VERSION),
            "size": T.l(3, [T.i(c) for c in self.size]),
            "palette": T.l(10, palette),
            "blocks": T.l(10, blocks),
            "entities": T.l(10, []),
        }


# ----------------------------------------------------------------------------- les cinq structures
def survivor_shelter():
    """Abri de survivants : une salle, trois lits, de l'eau, un survivant qui echange."""
    g = Grid(15, 8, 15)
    wall, floor = "minecraft:light_gray_concrete", "minecraft:smooth_stone"
    g.room(3, 2, 3, 11, 5, 11, wall, floor, wall)
    for x in range(2, 13):  # bande orange a hauteur d'yeux
        for z in (2, 12):
            g.set(x, 3, z, "minecraft:orange_concrete")
    for z in range(2, 13):
        for x in (2, 12):
            g.set(x, 3, z, "minecraft:orange_concrete")
    g.fill(6, 2, 6, 8, 2, 8, "minecraft:orange_carpet")
    for z in (4, 6, 8):
        g.bed(3, 2, z, "east", "orange")
    g.set(3, 2, 10, "minecraft:barrel[facing=up]", {"id": T.s("minecraft:barrel"), "LootTable": T.s(f"{NS}:chests/civilization/shelter_barrel")})
    g.set(4, 2, 10, "minecraft:barrel[facing=up]", {"id": T.s("minecraft:barrel"), "LootTable": T.s(f"{NS}:chests/civilization/shelter_barrel")})
    g.set(11, 2, 3, "minecraft:crafting_table")
    g.set(10, 2, 3, "minecraft:furnace[facing=south,lit=false]")
    g.chest(9, 2, 3, "south", "shelter_stash")
    g.set(11, 2, 5, "minecraft:water_cauldron[level=3]")
    g.set(11, 2, 6, "minecraft:water_cauldron[level=3]")
    for x, z in ((4, 4), (10, 4), (4, 10), (10, 10)):
        g.set(x, 5, z, "minecraft:lantern[hanging=true,waterlogged=false]")
    g.marker(8, 2, 8, "villager:survivor")
    # puits d'acces : trou dans le plafond, echelle contre le mur sud
    g.set(7, 6, 11, AIR)
    g.set(7, 7, 11, AIR)
    g.ladder(7, 11, 2, 6, "north")
    g.marker(7, 7, 11, "shaft")
    return g


def watchers_hold():
    """Poste des Veilleurs : grande salle, dortoir a l'ouest, citerne a l'est, un marchand et un journal."""
    g = Grid(23, 9, 15)
    wall, floor, ceil = "minecraft:stone_bricks", "minecraft:polished_andesite", "minecraft:deepslate_tiles"
    g.room(7, 2, 3, 15, 6, 11, wall, floor, ceil)
    g.room(1, 2, 4, 5, 5, 10, wall, floor, ceil)    # dortoir
    g.room(17, 2, 4, 21, 5, 10, wall, floor, ceil)  # citerne
    for z in (7,):  # deux portes ouvertes dans les murs partages
        for y in (2, 3):
            g.set(6, y, z, AIR)
            g.set(16, y, z, AIR)
    g.set(6, 4, 7, "minecraft:chiseled_stone_bricks")
    g.set(16, 4, 7, "minecraft:chiseled_stone_bricks")
    for x in range(7, 16):  # damier de quartz au sol
        for z in range(3, 12):
            if (x + z) % 2 == 0:
                g.set(x, 1, z, "minecraft:smooth_quartz")
    for x, z in ((8, 4), (14, 4), (8, 10), (14, 10)):
        g.pillar(x, z, 2, 6, "minecraft:chiseled_stone_bricks")
    for x, z in ((9, 5), (13, 5), (9, 9), (13, 9)):
        g.set(x, 7, z, "minecraft:sea_lantern")
    g.set(11, 7, 7, "minecraft:sea_lantern")
    g.fill(10, 2, 7, 12, 2, 7, "minecraft:cyan_carpet")
    for x in list(range(7, 11)) + list(range(12, 16)):
        for y in (2, 3, 4):
            g.set(x, y, 3, "minecraft:bookshelf")
    g.marker(11, 2, 3, "book:hold:south")
    g.marker(11, 2, 6, "villager:watcher")
    g.chest(7, 2, 10, "north", "hold_cache")
    g.chest(15, 2, 10, "north", "hold_cache")
    # dortoir
    for z in (4, 6, 8, 10):
        g.bed(1, 2, z, "east", "light_blue")
    g.set(5, 2, 4, "minecraft:barrel[facing=up]", {"id": T.s("minecraft:barrel"), "LootTable": T.s(f"{NS}:chests/civilization/shelter_barrel")})
    g.set(5, 2, 10, "minecraft:lantern[hanging=false,waterlogged=false]")
    g.set(3, 5, 7, "minecraft:lantern[hanging=true,waterlogged=false]")
    # citerne : un bassin d'eau a fleur de sol et deux chaudrons
    g.fill(18, 1, 6, 20, 1, 8, "minecraft:water")
    g.fill(17, 1, 5, 21, 1, 9, "minecraft:smooth_quartz")
    g.fill(18, 1, 6, 20, 1, 8, "minecraft:water")
    g.set(21, 2, 4, "minecraft:water_cauldron[level=3]")
    g.set(21, 2, 10, "minecraft:water_cauldron[level=3]")
    g.set(19, 5, 7, "minecraft:lantern[hanging=true,waterlogged=false]")
    # puits d'acces au sud de la grande salle
    g.set(11, 7, 11, AIR)
    g.set(11, 8, 11, AIR)
    g.ladder(11, 11, 2, 7, "north")
    g.marker(11, 8, 11, "shaft")
    return g


def _blob(g, rng, cx, cz, rx, rz, y0, y1, wall):
    """Caverne irreguliere : ellipse dont le rayon et le plafond bougent."""
    for x in range(cx - rx - 1, cx + rx + 2):
        for z in range(cz - rz - 1, cz + rz + 2):
            d = ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2
            if d > 1.0 + rng.uniform(-0.12, 0.12):
                continue
            top = y1 - (1 if d > 0.7 else 0) - (1 if rng.random() < 0.18 else 0)
            for y in range(y0, top + 1):
                g.set(x, y, z, AIR)
            g.set(x, y0 - 1, z, rng.choice([wall, wall, "minecraft:cobbled_deepslate", "minecraft:tuff"]))


def drifter_den():
    """Antre des Deriveurs : un couloir piege, un camp de pillards, une cache derriere un sol de magma."""
    rng = random.Random(1012)
    g = Grid(25, 9, 21)
    wall = "minecraft:deepslate"
    # atterrissage et puits (echelle contre le mur sud)
    g.fill(10, 2, 15, 14, 4, 18, AIR)
    g.fill(10, 1, 15, 14, 1, 18, "minecraft:cobbled_deepslate")
    g.set(12, 5, 18, AIR)
    g.set(12, 6, 18, AIR)
    g.set(12, 7, 18, AIR)
    g.ladder(12, 18, 2, 7, "north")
    g.marker(12, 8, 18, "shaft")
    # couloir, etroit au milieu pour le piege a fleches
    g.fill(11, 2, 9, 13, 4, 14, AIR)
    g.fill(11, 1, 9, 13, 1, 14, "minecraft:cobbled_deepslate")
    g.fill(12, 2, 11, 12, 4, 13, AIR)
    for z in (11, 12, 13):
        g.set(11, 2, z, wall)
        g.set(13, 2, z, wall)
        g.set(11, 3, z, wall)
        g.set(13, 3, z, wall)
        g.set(11, 4, z, wall)
        g.set(13, 4, z, wall)
    g.set(12, 2, 12, "minecraft:stone_pressure_plate[powered=false]")
    g.dispenser(11, 2, 12, "east")
    g.dispenser(13, 2, 12, "west")
    g.set(12, 3, 10, "minecraft:cobweb")
    # le camp
    _blob(g, rng, 11, 5, 9, 4, 2, 5, wall)
    g.fill(12, 2, 8, 12, 4, 9, AIR)
    g.fill(11, 1, 8, 13, 1, 9, "minecraft:cobbled_deepslate")
    g.fill(11, 2, 8, 13, 4, 9, AIR)
    g.bed(4, 2, 3, "east", "brown")
    g.bed(4, 2, 5, "east", "brown")
    g.bed(6, 2, 7, "south", "gray")
    g.set(15, 2, 3, "minecraft:barrel[facing=up]", {"id": T.s("minecraft:barrel"), "LootTable": T.s(f"{NS}:chests/civilization/den_loot")})
    g.chest(7, 2, 2, "south", "den_loot")
    g.set(9, 2, 7, "minecraft:cobweb")
    g.set(16, 3, 6, "minecraft:cobweb")
    g.set(14, 2, 7, "minecraft:coal_block")
    g.set(10, 2, 3, "minecraft:gravel")
    for x, z in ((6, 4), (12, 3), (17, 5), (9, 7)):
        if g.get(x, 5, z) != AIR and g.get(x, 4, z) == AIR:
            g.set(x, 4, z, "minecraft:soul_lantern[hanging=true,waterlogged=false]")
    # la cache : alcove a l'est, sol de magma avec un chemin de pierre
    g.fill(18, 2, 2, 22, 4, 6, AIR)
    g.fill(17, 1, 1, 23, 1, 7, "minecraft:magma_block")
    g.fill(16, 1, 2, 17, 1, 6, "minecraft:magma_block")
    for z in range(2, 7):
        g.set(16, 1, z, "minecraft:magma_block")
    for x, z in ((16, 4), (17, 4), (18, 4), (18, 3), (19, 3), (19, 4), (20, 4), (21, 4), (21, 3)):
        g.set(x, 1, z, "minecraft:cobbled_deepslate")
    g.fill(17, 2, 2, 17, 4, 6, AIR)
    g.fill(16, 2, 3, 16, 4, 5, AIR)
    g.set(22, 2, 3, "minecraft:cobbled_deepslate")
    g.chest(22, 2, 2, "south", "den_stash")
    g.chest(22, 2, 4, "west", "den_stash")
    g.set(20, 4, 3, "minecraft:soul_lantern[hanging=true,waterlogged=false]")
    # les Deriveurs
    g.marker(7, 2, 4, "drifter:pillager")
    g.marker(10, 2, 6, "drifter:pillager")
    g.marker(15, 2, 7, "drifter:pillager")
    g.marker(6, 2, 5, "drifter:vindicator")
    g.marker(13, 2, 4, "drifter:vindicator")
    return g


def collapsed_works():
    """Chantier effondre des Architectes : une longue galerie en ruine, des Echos de pierre, deux pieges, trois caches."""
    rng = random.Random(2077)
    g = Grid(29, 9, 15)
    walls = ["minecraft:polished_blackstone_bricks"] * 3 + ["minecraft:cracked_polished_blackstone_bricks"]
    floor, ceil = "minecraft:deepslate_tiles", "minecraft:polished_blackstone_bricks"
    g.room(3, 2, 4, 25, 6, 10, walls[0], floor, ceil)
    # murs et plafond fissures
    for (x, y, z), state in list(g.cells.items()):
        if state == "minecraft:polished_blackstone_bricks" and rng.random() < 0.28:
            g.set(x, y, z, "minecraft:cracked_polished_blackstone_bricks")
    # piliers regulierement espaces, certains brises
    for x in (7, 11, 15, 19, 23):
        for z in (5, 9):
            top = 6 if rng.random() < 0.6 else rng.choice([3, 4])
            g.pillar(x, z, 2, top, "minecraft:chiseled_polished_blackstone")
            if top < 6:
                g.set(x + rng.choice([-1, 1]), 2, z + rng.choice([-1, 0, 1]), "minecraft:cobbled_deepslate")
    # eboulis tombes du plafond
    for _ in range(14):
        x, z = rng.randint(4, 24), rng.randint(5, 9)
        if g.get(x, 2, z) == AIR:
            g.set(x, 2, z, rng.choice(["minecraft:cobbled_deepslate", "minecraft:gravel", "minecraft:tuff"]))
            if rng.random() < 0.4 and g.get(x, 3, z) == AIR:
                g.set(x, 3, z, "minecraft:cobbled_deepslate")
    for x in (10, 18):  # trous dans le plafond, rebouches par la roche
        g.set(x, 6, 7, "minecraft:cobbled_deepslate")
        g.set(x, 7, 7, "minecraft:gravel")
    # l'atelier des Architectes
    g.set(13, 2, 7, "minecraft:blast_furnace[facing=south,lit=false]")
    g.set(14, 2, 7, "minecraft:smithing_table")
    g.set(15, 2, 7, "minecraft:grindstone[face=floor,facing=north]")
    g.set(12, 2, 7, "minecraft:anvil[facing=east]")
    for x, y in ((8, 4), (16, 5), (22, 3)):  # grappes d'amethyste sur le mur nord
        g.set(x, y, 4, "minecraft:amethyst_cluster[facing=south,waterlogged=false]")
    for x in (9, 13, 17, 21):
        g.set(x, 6, 6, "minecraft:soul_lantern[hanging=true,waterlogged=false]")
    # entree : puits contre le mur ouest
    g.set(3, 7, 7, AIR)
    g.set(3, 8, 7, AIR)
    g.ladder(3, 7, 2, 7, "east")
    g.marker(3, 8, 7, "shaft")
    # deux cloisons qui ne laissent qu'un passage d'un bloc : une plaque au sol, un distributeur de chaque cote
    for x, gap in ((5, 6), (21, 7)):
        g.fill(x, 2, 4, x, 5, 10, walls[0])
        g.fill(x, 2, gap, x, 5, gap, AIR)
        g.set(x, 2, gap, "minecraft:stone_pressure_plate[powered=false]")
        g.dispenser(x, 2, gap - 1, "south")
        g.dispenser(x, 2, gap + 1, "north")
    # caches
    g.chest(25, 2, 5, "west", "works_cache")
    g.chest(25, 2, 9, "west", "works_cache")
    g.chest(14, 2, 4, "south", "works_cache")
    g.set(24, 2, 7, "minecraft:cobweb")
    g.set(8, 3, 9, "minecraft:cobweb")
    # les gardiens
    for x, z in ((9, 7), (13, 5), (18, 8), (24, 7)):
        g.marker(x, 2, z, "echo")
    g.marker(16, 2, 9, "mob:minecraft:skeleton")
    g.marker(22, 2, 5, "mob:minecraft:skeleton")
    g.marker(12, 2, 9, "mob:minecraft:cave_spider")
    g.marker(19, 2, 5, "mob:minecraft:cave_spider")
    return g


def sealed_vault():
    """Caveau scelle des Architectes : puits bouche d'obsidienne, antichambre, couloir pieges, salle du Gardien."""
    g = Grid(27, 14, 27)
    brick, tile = "minecraft:polished_blackstone_bricks", "minecraft:deepslate_tiles"
    column = "minecraft:chiseled_polished_blackstone"
    soul = "minecraft:soul_lantern[hanging=true,waterlogged=false]"
    # antichambre au sud, couloir au milieu, salle du Gardien au nord
    g.room(8, 2, 17, 18, 7, 23, brick, tile, brick)
    g.room(12, 2, 10, 14, 5, 15, brick, tile, brick)
    g.room(4, 2, 2, 22, 9, 8, brick, tile, brick)
    # ouvertures : antichambre vers couloir, couloir vers la salle
    g.fill(12, 2, 16, 14, 5, 16, AIR)
    g.fill(12, 2, 9, 14, 5, 9, AIR)
    g.fill(12, 1, 16, 14, 1, 16, tile)
    g.fill(12, 1, 9, 14, 1, 9, tile)
    # antichambre : colonnes, sceau au sol, echos
    for x, z in ((9, 18), (17, 18), (9, 22), (17, 22)):
        g.pillar(x, z, 2, 7, column)
    g.set(13, 1, 20, "gscore:silent_glyph")
    for x, z in ((11, 18), (15, 18), (11, 20), (15, 20), (13, 18), (13, 22)):
        g.set(x, 1, z, "minecraft:polished_blackstone")
    g.set(10, 7, 20, soul)
    g.set(16, 7, 20, soul)
    g.marker(10, 2, 19, "echo")
    g.marker(16, 2, 19, "echo")
    # puits : echelle jusqu'au bouchon d'obsidienne (3 x 3, 3 blocs d'epaisseur)
    g.set(13, 8, 23, AIR)
    g.set(13, 9, 23, AIR)
    g.fill(12, 10, 22, 14, 12, 24, "minecraft:obsidian")
    g.ladder(13, 23, 2, 9, "north")
    g.marker(13, 13, 23, "shaft")
    # couloir : etroit au milieu, piege a fleches, puis sol de magma
    for z in (12, 13, 14):
        for y in (2, 3, 4, 5):
            g.set(12, y, z, brick)
            g.set(14, y, z, brick)
    g.set(13, 2, 13, "minecraft:stone_pressure_plate[powered=false]")
    g.dispenser(12, 2, 13, "east", 12)
    g.dispenser(14, 2, 13, "west", 12)
    g.set(13, 3, 12, "minecraft:cobweb")
    g.fill(12, 1, 10, 14, 1, 11, "minecraft:magma_block")
    for x, z in ((13, 10), (13, 11)):
        g.set(x, 1, z, "minecraft:polished_blackstone_bricks")
    g.set(13, 5, 13, soul)
    # salle du Gardien : estrade, colonnes, caches, echos
    g.fill(11, 2, 4, 15, 2, 6, brick)
    g.fill(12, 3, 4, 14, 3, 4, "minecraft:polished_blackstone_brick_slab[type=bottom,waterlogged=false]")
    g.set(13, 2, 5, "gscore:silent_glyph")
    for x, z in ((7, 3), (19, 3), (7, 7), (19, 7)):
        g.pillar(x, z, 2, 9, column)
        g.set(x, 8, z + (1 if z < 5 else -1), soul)
    for x in (5, 9, 17, 21):
        g.set(x, 9, 5, soul)
    g.chest(8, 2, 2, "south", "vault_cache")
    g.chest(18, 2, 2, "south", "vault_cache")
    for x, z in ((5, 3), (21, 3), (5, 7), (21, 7), (13, 8)):
        g.set(x, 2, z, "minecraft:polished_blackstone")
    g.marker(13, 3, 5, "boss")
    g.marker(6, 2, 5, "echo")
    g.marker(20, 2, 5, "echo")
    g.marker(10, 2, 7, "echo")
    return g


STRUCTURES = {
    "survivor_shelter": survivor_shelter,
    "watchers_hold": watchers_hold,
    "drifter_den": drifter_den,
    "collapsed_works": collapsed_works,
    "sealed_vault": sealed_vault,
}

# nature, ere visee, etage de la base du gabarit (min, max), type de puits, apparitions naturelles dans la boite
INFO = {
    "survivor_shelter": dict(nature="good", shaft="good", min_y=-34, max_y=-10),
    "watchers_hold": dict(nature="good", shaft="good", min_y=-36, max_y=-12),
    "drifter_den": dict(nature="bad", shaft="bad", min_y=-32, max_y=-8),
    "collapsed_works": dict(nature="bad", shaft="bad", min_y=-38, max_y=-10),
    "sealed_vault": dict(nature="worst", shaft="vault", min_y=-46, max_y=-26),
}

SPAWNS = {
    "survivor_shelter": [],
    "watchers_hold": [],
    "drifter_den": [("minecraft:pillager", 3, 1, 2), ("minecraft:husk", 2, 1, 2)],
    "collapsed_works": [("minecraft:husk", 3, 1, 2), ("minecraft:skeleton", 2, 1, 2), ("minecraft:cave_spider", 1, 1, 2)],
    "sealed_vault": [("minecraft:husk", 3, 1, 3), ("minecraft:skeleton", 2, 1, 2)],
}

# nature -> (structures avec poids, espacement, separation, sel)
SETS = {
    "civ_safe": ([("survivor_shelter", 3), ("watchers_hold", 2)], 30, 12, 1860140233),
    "civ_hostile": ([("drifter_den", 3), ("collapsed_works", 2)], 24, 9, 1860140234),
    "civ_vault": ([("sealed_vault", 1)], 160, 80, 1860140235),
}


# ----------------------------------------------------------------------------- donnees
def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def count(lo, hi=None):
    if hi is None or hi == lo:
        return {"function": "minecraft:set_count", "count": lo}
    return {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}


def item(name, weight, lo=1, hi=None, extra=None):
    entry = {"type": "minecraft:item", "name": name, "weight": weight}
    if lo != 1 or hi is not None:
        entry["functions"] = [count(lo, hi)]
    return entry


def part(name):
    return {"type": "minecraft:loot_table", "value": f"{NS}:chests/parts/{name}"}


def pool(rolls_lo, rolls_hi, entries):
    rolls = rolls_lo if rolls_hi is None or rolls_hi == rolls_lo else {"type": "minecraft:uniform", "min": rolls_lo, "max": rolls_hi}
    return {"rolls": rolls, "entries": entries}


def chest(name, pools):
    dump(DATA / f"loot_table/chests/civilization/{name}.json", {
        "type": "minecraft:chest", "pools": pools, "random_sequence": f"{NS}:chests/civilization/{name}"})


def modpart(name, conditions, entries, rolls=1):
    """Une part de butin qui n'existe que si les objets existent (les mods du pack peuvent changer)."""
    dump(DATA / f"loot_table/chests/parts/{name}.json", {
        "neoforge:conditions": [{"type": "neoforge:item_exists", "item": i} for i in conditions],
        "type": "minecraft:chest", "pools": [pool(rolls, None, entries)]})


def loot():
    # parts : un objet de mod, ou du pack, qui peut manquer
    modpart("nutrient_bar", ["gscore:nutrient_bar"], [item("gscore:nutrient_bar", 1, 1, 3)])
    modpart("carbon_filter", ["gscore:carbon_filter"], [item("gscore:carbon_filter", 1, 1, 2)])
    modpart("regolith_ice", ["gscore:regolith_ice"], [item("gscore:regolith_ice", 1, 2, 5)])
    modpart("create_basics", ["create:andesite_alloy", "create:zinc_ingot", "create:brass_nugget"], [
        item("create:andesite_alloy", 3, 3, 8), item("create:zinc_ingot", 2, 1, 3), item("create:brass_nugget", 2, 2, 6)])
    modpart("create_brass", ["create:brass_ingot", "create:copper_sheet"], [
        item("create:brass_ingot", 2, 1, 3), item("create:copper_sheet", 2, 2, 5)])
    modpart("ie_steel", ["immersiveengineering:ingot_steel", "immersiveengineering:component_iron"], [
        item("immersiveengineering:ingot_steel", 2, 1, 3), item("immersiveengineering:component_iron", 2, 1, 2)])
    modpart("osmium", ["mekanism:ingot_osmium"], [item("mekanism:ingot_osmium", 1, 1, 3)])
    modpart("architect_fragment_boss", ["gscore:architect_fragment"], [item("gscore:architect_fragment", 1, 2, 3)])
    modpart("architect_fragment_one", ["gscore:architect_fragment"], [item("gscore:architect_fragment", 1, 1, 1)])

    # ere 0 a 1 : abri de survivants
    chest("shelter_barrel", [
        pool(1, 2, [item("minecraft:coal", 4, 2, 5), item("minecraft:flint", 3, 2, 4), item("minecraft:dried_kelp", 2, 3, 6),
                    part("spirulina_spores"), part("nutrient_bar")])])
    chest("shelter_stash", [
        pool(1, None, [part("survival_ration")]),
        pool(2, 3, [item("minecraft:coal", 4, 3, 6), item("minecraft:flint", 3, 3, 6), item("minecraft:string", 2, 2, 4),
                    item("minecraft:iron_nugget", 3, 3, 8), item("minecraft:glass", 2, 4, 8), part("meridian_scrap"),
                    part("spirulina_spores"), part("regolith_ice")]),
        pool(1, None, [item("minecraft:iron_ingot", 3, 1, 2), part("carbon_filter")])])
    # ere 1 a 2 : poste des Veilleurs
    chest("hold_cache", [
        pool(1, None, [part("survival_ration")]),
        pool(2, 3, [item("minecraft:iron_ingot", 4, 2, 4), item("minecraft:copper_ingot", 3, 3, 6), item("minecraft:coal", 3, 4, 8),
                    item("minecraft:paper", 2, 3, 6), item("minecraft:book", 1, 1, 2), item("minecraft:experience_bottle", 2, 1, 3),
                    part("create_basics"), part("carbon_filter"), part("regolith_ice"), part("meridian_scrap")]),
        pool(1, None, [item("minecraft:compass", 1), item("minecraft:spyglass", 1), item("minecraft:glass_bottle", 3, 2, 4)])])
    # ere 1 a 2 : camp des Deriveurs
    chest("den_loot", [
        pool(2, 4, [item("minecraft:iron_ingot", 4, 1, 3), item("minecraft:copper_ingot", 3, 2, 5), item("minecraft:arrow", 4, 4, 12),
                    item("minecraft:gunpowder", 3, 2, 5), item("minecraft:bone", 3, 3, 6), item("minecraft:gold_nugget", 3, 3, 8),
                    item("minecraft:rotten_flesh", 2, 2, 5), part("create_basics"), part("meridian_scrap")]),
        pool(1, None, [item("minecraft:iron_axe", 1), item("minecraft:crossbow", 1), item("minecraft:shield", 1),
                       item("minecraft:iron_helmet", 1)])])
    chest("den_stash", [
        pool(2, 3, [item("minecraft:gold_ingot", 4, 2, 4), item("minecraft:iron_ingot", 4, 3, 6), item("minecraft:redstone", 3, 4, 10),
                    item("minecraft:lapis_lazuli", 3, 3, 8), item("minecraft:experience_bottle", 2, 2, 4), part("create_brass"),
                    part("ie_steel")]),
        pool(1, None, [item("minecraft:diamond", 1, 1, 1), item("minecraft:golden_apple", 1), item("minecraft:ender_pearl", 2)])])
    # ere 2 a 3 : chantier effondre
    chest("works_cache", [
        pool(2, 4, [item("minecraft:redstone", 4, 6, 14), item("minecraft:lapis_lazuli", 3, 4, 10), item("minecraft:gold_ingot", 3, 2, 5),
                    item("minecraft:amethyst_shard", 3, 3, 8), item("minecraft:experience_bottle", 2, 2, 5), part("ie_steel"),
                    part("create_brass"), part("osmium")]),
        pool(1, None, [item("minecraft:diamond", 3, 1, 2), item("minecraft:echo_shard", 2, 1, 1), item("minecraft:ender_pearl", 2, 1, 2),
                       item("minecraft:golden_apple", 1)])])
    # ere 3 a 4 : caveau scelle
    chest("vault_cache", [
        pool(1, None, [part("architect_fragment_one")]),
        pool(2, 4, [item("minecraft:diamond", 3, 1, 3), item("minecraft:emerald", 4, 2, 5), item("minecraft:echo_shard", 3, 1, 2),
                    item("minecraft:amethyst_shard", 4, 3, 8), item("minecraft:ender_pearl", 2, 1, 2), item("minecraft:golden_apple", 1),
                    item("minecraft:experience_bottle", 3, 2, 5), item("minecraft:lapis_lazuli", 3, 4, 9), part("osmium")])])
    dump(DATA / "loot_table/entities/vault_warden.json", {
        "type": "minecraft:entity",
        "pools": [
            pool(1, None, [part("architect_fragment_boss")]),
            pool(1, None, [item("minecraft:diamond", 1, 2, 4)]),
            pool(1, None, [item("minecraft:experience_bottle", 1, 4, 8)])],
        "random_sequence": f"{NS}:entities/vault_warden"})


def datapack():
    for name, info in INFO.items():
        spawns = {"bounding_box": "full" if not SPAWNS[name] else "piece",
                  "spawns": [{"type": t, "weight": w, "minCount": lo, "maxCount": hi} for t, w, lo, hi in SPAWNS[name]]}
        dump(DATA / f"worldgen/structure/{name}.json", {
            "type": f"{NS}:civilization",
            "biomes": f"#{NS}:has_civilization",
            "step": "underground_structures",
            "spawn_overrides": {"monster": spawns},
            "terrain_adaptation": "none",
            "template": f"{NS}:civilisations/{name}",
            "min_y": info["min_y"], "max_y": info["max_y"], "shaft": info["shaft"]})
    for set_name, (members, spacing, separation, salt) in SETS.items():
        dump(DATA / f"worldgen/structure_set/{set_name}.json", {
            "structures": [{"structure": f"{NS}:{n}", "weight": w} for n, w in members],
            "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": salt}})
    dump(DATA / "tags/worldgen/biome/has_civilization.json", {"replace": False, "values": [
        {"id": f"{NS}:{b}", "required": False} for b in
        ("regolith_plains", "crater_fields", "basalt_highlands", "regolith_ice_plains", "dead_canyons")]})
    dump(DATA / "tags/worldgen/structure/breathable.json", {"replace": False, "values": [
        f"{NS}:{n}" for n, info in INFO.items() if info["nature"] == "good"]})


# ----------------------------------------------------------------------------- vues isometriques
def _color(state):
    name = state.split("[")[0].split(":")[1]
    table = [("water", (60, 110, 220)), ("magma", (210, 90, 20)), ("obsidian", (35, 20, 60)), ("sea_lantern", (190, 240, 235)),
             ("lantern", (255, 200, 90)), ("silent_glyph", (60, 190, 210)), ("bed", (190, 50, 50)), ("carpet", (220, 130, 40)),
             ("chest", (150, 100, 40)), ("barrel", (130, 90, 45)), ("dispenser", (110, 110, 110)), ("pressure_plate", (200, 200, 60)),
             ("structure_block", (255, 0, 255)), ("ladder", (170, 120, 60)), ("cobweb", (235, 235, 235)), ("bookshelf", (120, 80, 40)),
             ("cauldron", (70, 70, 80)), ("quartz", (232, 228, 220)), ("andesite", (140, 140, 140)), ("light_gray_concrete", (150, 150, 155)),
             ("orange_concrete", (225, 110, 20)), ("stone_bricks", (125, 125, 125)), ("blackstone", (40, 36, 44)), ("deepslate_tiles", (55, 55, 60)),
             ("deepslate", (70, 70, 75)), ("tuff", (105, 105, 95)), ("gravel", (135, 130, 125)), ("smooth_stone", (160, 160, 160)),
             ("amethyst", (170, 110, 220)), ("furnace", (120, 120, 120)), ("table", (140, 100, 60)), ("grindstone", (150, 150, 150)),
             ("anvil", (60, 60, 65)), ("coal", (30, 30, 30))]
    for key, rgb in table:
        if key in name:
            return rgb
    return (150, 150, 150)


def preview(name, grid, outdir, cut_y):
    from PIL import Image, ImageDraw
    sx, sy, sz = grid.size
    w, h, hh = 14, 7, 14  # demi-largeur d'un cube, demi-hauteur du losange, hauteur d'un cube
    W = int((sx + sz) * w) + 40
    H = int((sx + sz) * h + sy * hh) + 40
    img = Image.new("RGB", (W, H), (22, 24, 30))
    draw = ImageDraw.Draw(img)
    ox, oy = sz * w + 20, sy * hh + 20

    def shade(c, f):
        return tuple(max(0, min(255, int(v * f))) for v in c)

    cells = [(x, y, z) for (x, y, z), s in grid.cells.items() if s != AIR and s != "minecraft:deepslate" and y < cut_y]
    cells.sort(key=lambda p: (p[0] + p[2], p[1]))
    solid = {p for p in cells}
    for x, y, z in cells:
        c = _color(grid.cells[(x, y, z)])
        px = ox + (x - z) * w
        py = oy + (x + z) * h - y * hh
        top = [(px, py - hh), (px + w, py - hh + h), (px, py - hh + 2 * h), (px - w, py - hh + h)]
        left = [(px - w, py - hh + h), (px, py - hh + 2 * h), (px, py + 2 * h), (px - w, py + h)]
        right = [(px, py - hh + 2 * h), (px + w, py - hh + h), (px + w, py + h), (px, py + 2 * h)]
        if (x, y + 1, z) not in solid:
            draw.polygon(top, fill=shade(c, 1.15))
        if (x, y, z + 1) not in solid:
            draw.polygon(left, fill=shade(c, 0.78))
        if (x + 1, y, z) not in solid:
            draw.polygon(right, fill=shade(c, 0.58))
    outdir.mkdir(parents=True, exist_ok=True)
    img.save(outdir / f"{name}.png")


# hauteur de coupe : a l'etage des meubles (plan) et sous le plafond (coupe)
CUT = {"survivor_shelter": (4, 6), "watchers_hold": (4, 7), "drifter_den": (5, 6), "collapsed_works": (4, 7), "sealed_vault": (4, 10)}


def main():
    grids = {name: build() for name, build in STRUCTURES.items()}
    if "--preview" in sys.argv:
        for name, grid in grids.items():
            low, high = CUT[name]
            preview(name + "_plan", grid, REPO / ".maquettes/structures", low)
            preview(name + "_coupe", grid, REPO / ".maquettes/structures", high)
            print("vue", name)
        return
    for name, grid in grids.items():
        write_nbt(DATA / f"structure/civilisations/{name}.nbt", grid.to_nbt())
        markers = sorted({v["metadata"].value for (p, v) in grid.nbt.items() if "metadata" in v})
        print(f"{name}: {grid.size} marqueurs {markers}")
    datapack()
    loot()


if __name__ == "__main__":
    main()
