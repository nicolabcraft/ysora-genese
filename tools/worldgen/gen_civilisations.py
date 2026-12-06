"""Genere les civilisations souterraines d'Ysora (mod compagnon gscore).

Sorties (a relancer apres un changement) :
  companion-mod/src/main/resources/data/ysora/structure/civilisations/*.nbt         les gabarits des salles et des entrees (NBT gzip, DataVersion 3955)
  companion-mod/src/main/resources/data/ysora/worldgen/structure/*.json             une entree par structure (espace de noms ysora)
  companion-mod/src/main/resources/data/ysora/worldgen/structure_set/civ_*.json     espacement par nature
  companion-mod/src/main/resources/data/ysora/tags/worldgen/structure/breathable.json  les structures a l'air respirable
  companion-mod/src/main/resources/data/gscore/loot_table/chests/civilization/*.json, parts/*.json, entities/vault_warden.json
Option --preview : vues isometriques des gabarits dans .maquettes/structures/ (PIL).

Chaque salle est une boite pleine : un manteau de deepslate enferme les salles (aucune grotte ne les ouvre).
Chaque entree est un gabarit a part (cases vides = on ne touche pas au terrain) pose a la surface, sol au niveau GROUND de la grille.
Les marqueurs sont des blocs de structure en mode DATA (voir CivilizationMobs.java, EntrancePiece.java) :
  boss, echo, drifter:<pillager|vindicator>, mob:<id>, villager:<survivor|watcher|vanilla>, book:<id>:<facing>,
  shaft:<hauteur au-dessus du sol de la salle>:<cote du mur> (salle) / shaft (entree : sommet du puits en colimacon),
  door:<direction> (porte coulissante Ad Astra, case du bas au milieu), air (deux coins du volume d'air de l'entree).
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
YDATA = REPO / "companion-mod/src/main/resources/data/ysora"
DATA_VERSION = 3955
NS = "gscore"      # objets, butins
SNS = "ysora"      # structures, jeux de structures, etiquettes de structure, gabarits
GROUND = 8         # couche de la grille d'une entree qui est au niveau du sol
VOID = "minecraft:structure_void"


def lamp(color, face="ceiling"):
    """Lampe industrielle d'Ad Astra posee sur un bloc plein (plafond ou sol). La lanterne vanilla est detruite par Ad Astra quand l'air manque."""
    return f"ad_astra:small_{color}_industrial_lamp[face={face},facing=north]"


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
        """shell=None : grille vide (une entree) ; les cases non posees ne sont pas ecrites dans le gabarit."""
        self.size = (sx, sy, sz)
        self.cells = {}
        self.nbt = {}
        if shell is not None:
            for x in range(sx):
                for y in range(sy):
                    for z in range(sz):
                        self.cells[(x, y, z)] = shell

    def inside(self, x, y, z):
        sx, sy, sz = self.size
        return 0 <= x < sx and 0 <= y < sy and 0 <= z < sz

    def set(self, x, y, z, state, nbt=None):
        assert self.inside(x, y, z), ("hors gabarit", x, y, z, self.size)
        self.cells[(x, y, z)] = state
        if nbt is not None:
            self.nbt[(x, y, z)] = nbt
        else:
            self.nbt.pop((x, y, z), None)

    def get(self, x, y, z):
        return self.cells.get((x, y, z))

    def carve(self, x0, y0, z0, x1, y1, z1):
        """Vide un volume : de l'air, donc le terrain est creuse."""
        self.fill(x0, y0, z0, x1, y1, z1, AIR)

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
            if state == VOID:
                continue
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
        g.set(x, 5, z, lamp("orange"))
    # un habitant par lit, plus deux habitants sans metier a cote de leurs postes de travail (ils en prennent un vanilla)
    g.marker(5, 2, 5, "villager:survivor")
    g.marker(5, 2, 7, "villager:survivor")
    g.marker(5, 2, 9, "villager:survivor")
    g.set(11, 2, 8, "minecraft:composter[level=0]")
    g.set(11, 2, 10, "minecraft:cartography_table")
    g.marker(10, 2, 8, "villager:vanilla")
    g.marker(10, 2, 6, "villager:vanilla")
    # puits d'acces : escalier en colimacon de 3 x 3 contre le mur sud (voir ShaftPiece), au-dessus du plafond (y 6)
    g.marker(7, 7, 10, "shaft:5:south")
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
    g.set(5, 2, 10, lamp("light_blue", "floor"))
    g.set(3, 5, 7, lamp("light_blue"))
    # citerne : un bassin d'eau a fleur de sol et deux chaudrons
    g.fill(18, 1, 6, 20, 1, 8, "minecraft:water")
    g.fill(17, 1, 5, 21, 1, 9, "minecraft:smooth_quartz")
    g.fill(18, 1, 6, 20, 1, 8, "minecraft:water")
    g.set(21, 2, 4, "minecraft:water_cauldron[level=3]")
    g.set(21, 2, 10, "minecraft:water_cauldron[level=3]")
    g.set(19, 5, 7, lamp("light_blue"))
    # un habitant par lit (le Veilleur de la grande salle en plus), et trois habitants sans metier a cote de leurs postes de travail
    for z in (5, 7, 9):
        g.marker(4, 2, z, "villager:watcher")
    g.set(8, 2, 10, "minecraft:cartography_table")
    g.set(9, 2, 10, "minecraft:fletching_table")
    g.set(14, 2, 10, "minecraft:smithing_table")
    g.marker(9, 2, 8, "villager:vanilla")
    g.marker(13, 2, 8, "villager:vanilla")
    g.marker(13, 2, 5, "villager:vanilla")
    # puits d'acces : escalier en colimacon de 3 x 3 contre le mur sud de la grande salle (plafond y 7)
    g.marker(11, 8, 10, "shaft:6:south")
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
    # atterrissage et pied du puits en colimacon (contre le mur sud, plafond de roche y 5)
    g.fill(10, 2, 15, 14, 4, 18, AIR)
    g.fill(10, 1, 15, 14, 1, 18, "minecraft:cobbled_deepslate")
    g.marker(12, 6, 17, "shaft:4:south")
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
    # entree : puits en colimacon contre le mur ouest (plafond y 7)
    g.marker(4, 8, 7, "shaft:6:west")
    # deux cloisons qui ne laissent qu'un passage d'un bloc : une plaque au sol, un distributeur de chaque cote
    for x, gap in ((9, 6), (21, 7)):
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
    for x, z in ((10, 8), (13, 5), (18, 8), (24, 7)):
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
    # puits : escalier en colimacon contre le mur sud, bouche d'un bouchon d'obsidienne de 3 blocs (pose par ShaftPiece, y 10 a 12)
    g.marker(13, 9, 22, "shaft:7:south")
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


# ----------------------------------------------------------------------------- les entrees (a la surface)
def stair(name, facing, half="bottom"):
    """Un escalier qui monte vers `facing` (son dos, la partie haute, est de ce cote)."""
    return f"{name}[facing={facing},half={half},shape=straight,waterlogged=false]"


def _chamber_and_ramp(drop, air_h, wall, floor, roof, stairs, side, apron):
    """Une petite chambre (7 x 7 d'air) au pied d'une rampe d'escalier qui descend du sol vers elle.

    Repere : x vers l'est, z vers le sud ; la rampe vient du sud (z croissant), l'ouverture de la chambre est dans son mur sud.
    Le sommet du puits en colimacon est au centre de la chambre (5, fc, 5), a la couche du sol de la chambre.
    """
    fc = GROUND - drop                    # couche du sol de la chambre
    ceil = fc + air_h + 1                 # couche du plafond
    g = Grid(11, GROUND + 9, 10 + drop + 3, shell=None)
    g.fill(1, fc, 1, 9, fc, 9, floor)
    g.fill(1, fc + 1, 1, 9, ceil - 1, 9, wall)
    g.carve(2, fc + 1, 2, 8, ceil - 1, 8)
    g.fill(1, ceil, 1, 9, ceil, 9, roof)
    g.carve(4, fc + 1, 9, 6, fc + 3, 9)   # l'ouverture sur la rampe
    for k in range(drop):
        z, y = 10 + k, fc + 1 + k
        g.carve(4, y + 1, z, 6, GROUND + 6, z)       # l'air au-dessus : la rampe est une tranchee ouverte au ciel
        g.fill(4, fc, z, 6, y - 1, z, floor)
        for x in (4, 5, 6):
            g.set(x, y, z, stair(stairs, "south"))
        g.fill(3, fc + 1, z, 3, GROUND + 1, z, side)
        g.fill(7, fc + 1, z, 7, GROUND + 1, z, side)
    g.fill(3, GROUND, 10 + drop, 7, GROUND, 10 + drop + 1, apron)
    g.carve(3, GROUND + 1, 10 + drop, 7, GROUND + 5, 10 + drop + 1)
    g.marker(5, fc, 5, "shaft")
    return g, fc, ceil


def entrance_bunker():
    """Survivants : un blockhaus bas d'Ad Astra, une rampe en tranchee et une porte coulissante en bas."""
    drop = 4
    white, orange = "minecraft:white_concrete", "minecraft:orange_concrete"
    plating = "ad_astra:iron_plating"
    g, fc, ceil = _chamber_and_ramp(drop, 5, white, plating, white, "ad_astra:iron_plating_stairs",
                                    "minecraft:light_gray_concrete", "minecraft:smooth_stone")
    # damier de plaques au sol de la chambre, tapis orange de la porte au puits
    for x in range(2, 9):
        for z in range(2, 9):
            if (x + z) % 2 == 0 and not (4 <= x <= 6 and 4 <= z <= 6):
                g.set(x, fc, z, "minecraft:smooth_stone")
    g.fill(4, fc + 1, 7, 6, fc + 1, 8, "minecraft:orange_carpet")
    # coins en piliers, bande orange sous le toit, bord orange du toit
    for x, z in ((1, 1), (9, 1), (1, 9), (9, 9)):
        g.fill(x, fc + 1, z, x, ceil - 1, z, "ad_astra:iron_pillar[axis=y]")
    for x in range(1, 10):
        for z in range(1, 10):
            if x in (1, 9) or z in (1, 9):
                g.set(x, ceil - 1, z, orange)
                g.set(x, ceil, z, orange)
    for x, z in ((3, 3), (7, 3), (3, 7), (7, 7)):
        g.set(x, ceil, z, "minecraft:sea_lantern")
    # cadre de la porte : montants de pilier, linteau orange ; la porte elle-meme est posee par le marqueur
    for x in (3, 7):
        g.fill(x, fc + 1, 9, x, fc + 4, 9, "ad_astra:iron_pillar[axis=y]")
    g.fill(4, fc + 4, 9, 6, fc + 4, 9, orange)
    g.marker(5, fc + 1, 9, "door:south")
    # mat d'antenne au-dessus du puits
    g.fill(5, ceil + 1, 5, 5, ceil + 3, 5, "minecraft:iron_bars")
    g.set(5, ceil + 4, 5, "minecraft:sea_lantern")
    # tranchee : bande orange en haut des murs, lampes dans les murs
    for k in range(drop):
        z = 10 + k
        g.set(3, GROUND + 1, z, orange)
        g.set(7, GROUND + 1, z, orange)
    for z in (11, 13):
        g.set(3, fc + 3, z, "minecraft:sea_lantern")
        g.set(7, fc + 3, z, "minecraft:sea_lantern")
    # volume d'air : la chambre (la porte la ferme)
    g.marker(2, fc + 1, 2, "air")
    g.marker(8, ceil - 1, 8, "air")
    return g


def entrance_kiosk():
    """Veilleurs : un kiosque de verre sur socle d'Ad Astra, toit de verre, une porte coulissante au sud."""
    g = Grid(9, GROUND + 7, 11, shell=None)
    plating, quartz, pillar = "ad_astra:iron_plating", "minecraft:smooth_quartz", "ad_astra:iron_pillar[axis=y]"
    glass = "minecraft:glass"
    top = GROUND + 5                     # couche du toit
    for x in range(9):
        for z in range(9):
            if 3 <= x <= 5 and 3 <= z <= 5:
                continue                  # le puits (ShaftPiece)
            ring = (x in (1, 7) or z in (1, 7)) and 1 <= x <= 7 and 1 <= z <= 7
            g.set(x, GROUND, z, quartz if ring else plating)
    g.carve(0, GROUND + 1, 0, 8, GROUND + 4, 8)
    for x, z in ((0, 0), (8, 0), (0, 8), (8, 8), (4, 0), (0, 4), (8, 4), (2, 8), (6, 8)):
        g.fill(x, GROUND + 1, z, x, GROUND + 4, z, pillar)
    for x in range(1, 8):
        if x != 4:
            g.fill(x, GROUND + 1, 0, x, GROUND + 4, 0, glass)
    for z in range(1, 8):
        if z != 4:
            g.fill(0, GROUND + 1, z, 0, GROUND + 4, z, glass)
            g.fill(8, GROUND + 1, z, 8, GROUND + 4, z, glass)
    for x in (1, 7):
        g.fill(x, GROUND + 1, 8, x, GROUND + 4, 8, glass)
    # la porte : 3 x 3, linteau de plaque au-dessus
    g.fill(3, GROUND + 4, 8, 5, GROUND + 4, 8, plating)
    g.marker(4, GROUND + 1, 8, "door:south")
    # toit : cadre de plaque, verre au milieu, coins orange, lampe au centre
    for x in range(9):
        for z in range(9):
            on_frame = x in (0, 8) or z in (0, 8) or x == 4 or z == 4
            g.set(x, top, z, "ad_astra:iron_plateblock" if on_frame else glass)
    for x, z in ((0, 0), (8, 0), (0, 8), (8, 8)):
        g.set(x, top, z, "minecraft:orange_concrete")
    g.set(4, top, 4, "minecraft:sea_lantern")
    # tapis cyan de la porte au puits, lanternes sous le toit, parvis
    g.fill(3, GROUND + 1, 6, 5, GROUND + 1, 7, "minecraft:cyan_carpet")
    for x, z in ((4, 1), (1, 4), (7, 4), (4, 7)):  # sous le cadre de plaque du toit (pas sous le verre)
        g.set(x, top - 1, z, lamp("light_blue"))
    g.fill(3, GROUND, 9, 5, GROUND, 10, "minecraft:polished_andesite")
    g.carve(3, GROUND + 1, 9, 5, GROUND + 4, 10)
    g.marker(4, GROUND, 4, "shaft")
    g.marker(1, GROUND + 1, 1, "air")
    g.marker(7, GROUND + 4, 7, "air")
    return g


def entrance_mine():
    """Deriveurs : une bouche de mine etayee de bois dans un tas de gravats, une rampe en tranchee, un crane sur un piquet."""
    drop = 5
    rng = random.Random(4041)
    deep, log, plank = "minecraft:cobbled_deepslate", "minecraft:dark_oak_log[axis=y]", "minecraft:dark_oak_planks"
    g, fc, ceil = _chamber_and_ramp(drop, 4, deep, deep, deep, "minecraft:cobbled_deepslate_stairs", deep, "minecraft:gravel")
    for x in range(2, 9):
        for z in range(2, 9):
            if (4 <= x <= 6 and 4 <= z <= 6) or rng.random() >= 0.25:
                continue
            g.set(x, fc, z, rng.choice(["minecraft:gravel", "minecraft:tuff", "minecraft:coarse_dirt"]))
    # etais de bois : un cadre tous les deux pas de la rampe
    for k in range(drop):
        z, y = 10 + k, fc + 1 + k
        if k % 2 == 0:
            g.fill(3, fc + 1, z, 3, y + 3, z, log)
            g.fill(7, fc + 1, z, 7, y + 3, z, log)
            for x in range(3, 8):
                g.set(x, y + 4, z, plank)
    # la bouche : cadre de la mine au bord du sol
    z = 10 + drop - 1
    g.carve(4, GROUND + 1, z, 6, GROUND + 3, z)
    g.set(4, GROUND + 3, z, "minecraft:cobweb")
    g.set(5, GROUND + 3, z, "minecraft:soul_lantern[hanging=true,waterlogged=false]")
    # crane sur un piquet, gravats, baril
    g.fill(8, GROUND + 1, z + 1, 8, GROUND + 2, z + 1, "minecraft:spruce_fence")
    g.set(8, GROUND + 3, z + 1, "minecraft:skeleton_skull[rotation=4]")
    for x, zz, h in ((2, z, 1), (8, z - 1, 2), (9, z + 1, 1), (2, z + 2, 1), (6, z + 2, 1)):
        for yy in range(GROUND + 1, GROUND + 1 + h):
            g.set(x, yy, zz, rng.choice([deep, "minecraft:gravel", "minecraft:tuff"]))
    g.set(7, GROUND + 1, z + 2, "minecraft:barrel[facing=up,open=false]")
    # chambre : lanternes d'ame au plafond, caisses
    for x, zz in ((3, 3), (7, 3), (3, 7), (7, 7)):
        g.set(x, ceil - 1, zz, "minecraft:soul_lantern[hanging=true,waterlogged=false]")
    g.set(2, fc + 1, 2, "minecraft:barrel[facing=up,open=false]")
    g.set(8, fc + 1, 2, "minecraft:barrel[facing=up,open=false]")
    g.set(2, fc + 1, 3, "minecraft:cobweb")
    return g


def entrance_ruin():
    """Chantier des Architectes : un escalier de pierre noire a ciel ouvert sous une arche brisee."""
    drop = 5
    rng = random.Random(5150)
    brick, tile = "minecraft:polished_blackstone_bricks", "minecraft:deepslate_tiles"
    cracked, col = "minecraft:cracked_polished_blackstone_bricks", "minecraft:chiseled_polished_blackstone"
    soul = "minecraft:soul_lantern[hanging=true,waterlogged=false]"
    g, fc, ceil = _chamber_and_ramp(drop, 4, brick, tile, brick, "minecraft:polished_blackstone_brick_stairs", brick, tile)
    for pos, state in list(g.cells.items()):
        if state == brick and rng.random() < 0.28:
            g.set(*pos, cracked)
    z = 10 + drop - 1
    # l'arche : un montant entier, un montant brise, un linteau a trous
    g.fill(3, GROUND + 1, z, 3, GROUND + 4, z, col)
    g.fill(7, GROUND + 1, z, 7, GROUND + 2, z, col)
    g.set(7, GROUND + 3, z, cracked)
    g.carve(4, GROUND + 1, z, 6, GROUND + 4, z)
    g.set(4, GROUND + 5, z, brick)
    g.set(3, GROUND + 5, z, brick)
    g.set(5, GROUND + 5, z, cracked)
    g.set(4, GROUND + 4, z, soul)
    # murs de la tranchee a trous, eboulis sur les marches, toiles
    for k in range(drop):
        zz = 10 + k
        for x in (3, 7):
            if rng.random() < 0.35:
                g.set(x, GROUND + 1, zz, AIR)
            if rng.random() < 0.18:
                g.set(x, GROUND, zz, AIR)
    g.set(5, GROUND + 1, z + 1, "minecraft:cobweb")
    for x, zz in ((3, 3), (7, 7)):
        g.set(x, ceil - 1, zz, soul)
    return g


def entrance_gate():
    """Caveau : une porte monumentale de pierre noire, deux colonnes a lanterne d'ame, un escalier large qui plonge."""
    drop = 5
    brick = "minecraft:polished_blackstone_bricks"
    col = "minecraft:chiseled_polished_blackstone"
    soul = "minecraft:soul_lantern[hanging=true,waterlogged=false]"
    standing = "minecraft:soul_lantern[hanging=false,waterlogged=false]"
    g, fc, ceil = _chamber_and_ramp(drop, 4, brick, "minecraft:deepslate_tiles", brick,
                                    "minecraft:polished_blackstone_brick_stairs", brick, "minecraft:polished_blackstone")
    z = 10 + drop - 1
    for x in (3, 7):
        g.fill(x, GROUND + 1, z, x, GROUND + 6, z, col)
        g.set(x, GROUND + 7, z, standing)
        g.fill(x, GROUND + 1, z + 1, x, GROUND + 2, z + 1,
               "minecraft:polished_blackstone_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]")
    g.carve(4, GROUND + 1, z, 6, GROUND + 5, z)
    g.fill(3, GROUND + 6, z, 7, GROUND + 6, z, brick)
    g.set(5, GROUND + 6, z, "gscore:silent_glyph")
    for x in (4, 6):
        g.set(x, GROUND + 5, z, soul)
    # tranchee : murs plus hauts, lanterne tous les deux pas
    for k in range(drop):
        zz = 10 + k
        g.fill(3, GROUND + 1, zz, 3, GROUND + 2, zz, brick)
        g.fill(7, GROUND + 1, zz, 7, GROUND + 2, zz, brick)
        if k % 2 == 1:
            g.set(3, GROUND + 3, zz, standing)
            g.set(7, GROUND + 3, zz, standing)
    # chambre : sceaux dans les coins, lanternes
    for x in (2, 8):
        g.set(x, fc + 1, 2, col)
        g.set(x, fc + 2, 2, standing)
    for x, zz in ((3, 3), (7, 3), (3, 7), (7, 7)):
        g.set(x, ceil - 1, zz, soul)
    return g


STRUCTURES = {
    "survivor_shelter": survivor_shelter,
    "watchers_hold": watchers_hold,
    "drifter_den": drifter_den,
    "collapsed_works": collapsed_works,
    "sealed_vault": sealed_vault,
}

# entree (gabarit a la surface) de chaque style ; le style du puits porte le meme nom (ShaftPiece)
ENTRANCES = {
    "bunker": entrance_bunker,
    "kiosk": entrance_kiosk,
    "mine": entrance_mine,
    "ruin": entrance_ruin,
    "gate": entrance_gate,
}

# nature, nombre de marches du puits en colimacon (min, max : la salle est a autant de blocs sous la chambre d'entree), style du puits
INFO = {
    "survivor_shelter": dict(nature="good", shaft="bunker", steps_min=10, steps_max=13),
    "watchers_hold": dict(nature="good", shaft="kiosk", steps_min=12, steps_max=15),
    "drifter_den": dict(nature="bad", shaft="mine", steps_min=10, steps_max=13),
    "collapsed_works": dict(nature="bad", shaft="ruin", steps_min=10, steps_max=13),
    "sealed_vault": dict(nature="worst", shaft="gate", steps_min=13, steps_max=16),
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
    # ere 0 a 1 : coffre de rations des villages (un par village, dans une maison), plus modeste que l'abri
    chest("village_stash", [
        pool(1, None, [part("survival_ration")]),
        pool(2, 3, [item("minecraft:coal", 4, 2, 5), item("minecraft:flint", 3, 2, 5), item("minecraft:string", 2, 2, 4),
                    item("minecraft:iron_nugget", 3, 3, 7), item("minecraft:bread", 3, 2, 4), item("minecraft:dried_kelp", 2, 3, 6),
                    part("spirulina_spores")])])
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
        dump(YDATA / f"worldgen/structure/{name}.json", {
            "type": f"{NS}:civilization",
            "biomes": f"#{SNS}:has_civilization",
            "step": "underground_structures",
            "spawn_overrides": {"monster": spawns},
            "terrain_adaptation": "none",
            "template": f"{SNS}:civilisations/{name}",
            "steps_min": info["steps_min"], "steps_max": info["steps_max"], "shaft": info["shaft"],
            "entrance": f"{SNS}:civilisations/entrance_{info['shaft']}"})
    for set_name, (members, spacing, separation, salt) in SETS.items():
        dump(YDATA / f"worldgen/structure_set/{set_name}.json", {
            "structures": [{"structure": f"{SNS}:{n}", "weight": w} for n, w in members],
            "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": salt}})
    dump(YDATA / "tags/worldgen/biome/has_civilization.json", {"replace": False, "values": [
        {"id": f"{NS}:{b}", "required": False} for b in
        ("regolith_plains", "crater_fields", "basalt_highlands", "regolith_ice_plains", "dead_canyons")]})
    dump(YDATA / "tags/worldgen/structure/breathable.json", {"replace": False, "values": [
        f"{SNS}:{n}" for n, info in INFO.items() if info["nature"] == "good"]})


# ----------------------------------------------------------------------------- vues isometriques
def _color(state):
    name = state.split("[")[0].split(":")[1]
    table = [("cyan_carpet", (40, 170, 190)), ("glass", (170, 225, 235)), ("plateblock", (205, 208, 214)), ("plating", (185, 190, 200)),
             ("iron_pillar", (150, 155, 168)), ("white_concrete", (235, 235, 238)), ("dark_oak", (75, 52, 32)), ("spruce", (110, 80, 50)),
             ("skull", (225, 225, 215)), ("iron_bars", (120, 125, 130)), ("sliding_door", (70, 150, 205)), ("polished_blackstone", (48, 44, 56)),
             ("water", (60, 110, 220)), ("magma", (210, 90, 20)), ("obsidian", (35, 20, 60)), ("sea_lantern", (190, 240, 235)),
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

    extra = {}
    for (mx, my, mz), data in grid.nbt.items():
        text = data["metadata"].value if "metadata" in data else ""
        if text.startswith("door:"):
            horizontal = text.split(":")[1] in ("south", "north")
            for c in (-1, 0, 1):
                for r in range(3):
                    extra[(mx + (c if horizontal else 0), my + r, mz + (0 if horizontal else c))] = "ad_astra:iron_sliding_door"
    shown = {k: v for k, v in grid.cells.items() if "structure_block" not in v}
    shown.update(extra)
    grid = type("View", (), {"size": grid.size, "cells": shown})()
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
    grids.update({f"entrance_{name}": build() for name, build in ENTRANCES.items()})
    if "--preview" in sys.argv:
        out = pathlib.Path(sys.argv[sys.argv.index("--out") + 1]) if "--out" in sys.argv else REPO / ".maquettes/structures"
        for name, grid in grids.items():
            if name in CUT:
                low, high = CUT[name]
                preview(name + "_plan", grid, out, low)
                preview(name + "_coupe", grid, out, high)
            else:
                preview(name, grid, out, 99)
            print("vue", name)
        return
    for name, grid in grids.items():
        write_nbt(YDATA / f"structure/civilisations/{name}.nbt", grid.to_nbt())
        markers = sorted({v["metadata"].value for (p, v) in grid.nbt.items() if "metadata" in v})
        print(f"{name}: {grid.size} marqueurs {markers}")
    datapack()
    loot()


if __name__ == "__main__":
    main()
