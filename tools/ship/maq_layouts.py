"""Les trois amenagements de la Meridienne (maquettes). Chaque `build_*` pose, sur les deux troncons voxelises (Ship), les pieces,
cloisons, portes, sieges, lampes cassees et debris. Repere d'un troncon : x cote, y hauteur sur l'axe (sol -4, dalle 0, sol haut 1),
z le long du troncon. Voir maquette_interieur.py."""
import random

from maq_ship import DECK, FLOOR, UPPER, h

LAB = "malisisdoorsreborn:laboratory_door[facing={f},half={half},hinge=left,open=true]"
SEC = "malisisdoorsreborn:white_security_door[facing={f},half={half},hinge=left,open=true]"
SLIDE = "malisisdoorsreborn:iron_sliding_door[facing={f},half={half},hinge=left,open=true]"
STAIR = "ad_astra:iron_plating_stairs[facing=south,half=bottom]"
IRON, GLASS, BLACK, SEA = "minecraft:iron_block", "minecraft:light_blue_stained_glass", "minecraft:black_concrete", "minecraft:sea_lantern"


# ----------------------------------------------------------------------------- briques communes

def cryo_bay(P, z0=5, z1=14):
    """La baie de reveil, identique dans les trois propositions : capsule au centre, pupitre Vesta, capsules vides sur les flancs, double hauteur."""
    P.room("Baie cryogénique (réveil)", "bas", z0, z1)
    for side, x in ((-1, -4), (1, 3)):
        for i, z in enumerate((7, 10, 13)):
            whole = (i + side) % 2 == 0
            P.put(x, FLOOR, z, IRON)
            P.put(x, FLOOR + 1, z, "minecraft:blue_ice" if whole else None)
            P.put(x, FLOOR + 2, z, GLASS if whole else ("minecraft:tinted_glass" if h(x, 0, z, 65) < 0.5 else None))
            P.put(x, FLOOR + 3, z, IRON)
            P.put(x + side * -1, FLOOR + 1, z + 1, "minecraft:cyan_stained_glass" if whole else BLACK)
            P.tags["capsule cryo"] += 1
    for x in (-1, 0, 1):
        for z in range(10, 14):
            P.put(x, FLOOR, z, IRON, force=True)
            P.put(x, FLOOR + 1, z, "minecraft:blue_ice" if x == 0 and z < 13 else (GLASS if x != 0 else None))
            P.put(x, FLOOR + 2, z, GLASS if x == 1 and z < 12 else None)
    P.put(0, FLOOR + 2, 10, SEA)
    P.put(1, FLOOR + 1, 7, "minecraft:lectern[facing=south,has_book=false,powered=false]")
    for x in (0, 1, 2):
        P.put(x, FLOOR + 1, 6, BLACK)
        P.put(x, FLOOR + 2, 6, "minecraft:cyan_stained_glass")
    P.hang(-2, 12, 4, 2)
    P.hang(2, 8, 4, 3)
    P.rubble(z0, z1, -5, 4, None, 5, 3)


def stairs(P, x, z0):
    """Escalier de 5 marches monté vers +z, du sol bas au sol haut ; rend les cases de dalle à laisser vides."""
    for i in range(5):
        P.put(x, FLOOR + i, z0 + i, STAIR, force=True)
    P.tags["escalier"] += 1
    P.keep |= {(x + dx, z0 - 1 + i) for dx in (-1, 0, 1) for i in range(8)}
    return {(x, z0 + i) for i in range(2, 5)}


def lower_bulkhead(P, z, door=LAB, gaps=(-1, 0), torn=0.0):
    P.wall_z(z, FLOOR, DECK - 1, gaps=gaps, door=door, torn=torn)
    P.put(gaps[0], FLOOR + 2, z, None)


def ceiling(P, z0, z1, x0=-5, x1=4, skip=(), lamps=3):
    P.deck(z0, z1, x0, x1, DECK, skip)
    rnd = random.Random(z0 * 31 + z1)
    for _ in range(lamps):
        x, z = rnd.choice((-3, -2, 1, 2)), rnd.randint(z0 + 1, max(z0 + 1, z1 - 1))
        P.lamp(x, DECK, z, rnd.random() < 0.25)
        P.blocks[(x, DECK, z)] = P.blocks[(x, DECK, z)]


def upper_floor(P, z0, z1, skip=()):
    P.deck(z0, z1, -5, 4, DECK, skip)
    for z in range(z0 + 1, z1, 3):
        P.lamp(0 if z % 2 else -1, 4, z)


def upper_cabins(P, zs, door=LAB, prefix="Cabine", start=1, beds=("orange", "light_gray")):
    """Deux rangees de cabines (x -5..-4 et 3..4) de part et d'autre d'un couloir de 4 blocs (x -2..1), portes sur le couloir."""
    n = start
    for i, (z0, z1) in enumerate(zs):
        for side, (xa, xb, xw) in ((-1, (-5, -4, -3)), (1, (3, 4, 2))):
            P.room(f"{prefix} {n}", "haut", z0, z1, xa, xb + (1 if side < 0 else 0)) if False else P.room(f"{prefix} {n}", "haut", z0, z1, xa, xb)
            n += 1
            P.wall_x(xw, UPPER, UPPER + 2, z0, z1, gaps=((z0 + z1) // 2,), door=door, facing="east" if side < 0 else "west", torn=0.04)
            head = "south"
            P.bed(xa if side < 0 else xb, z0 + 3, head, beds[(i + (side > 0)) % 2], upper=True)
            P.table(xb if side < 0 else xa, z1 - 1, upper=True)
            P.put(xb if side < 0 else xa, UPPER + 2, z1 - 1, "minecraft:lantern[hanging=false]" if h(xa, 0, z0, 9) < 0.3 else None)
        if i < len(zs):
            P.wall_z(z1 + 1, UPPER, UPPER + 2, -5, -3, torn=0.05)
            P.wall_z(z1 + 1, UPPER, UPPER + 2, 2, 4, torn=0.05)


# ----------------------------------------------------------------------------- A : paquebot

def build_a(S):
    F, R = S.front, S.rear
    cryo_bay(F)
    # --- pont bas avant : salon-restaurant, pilotage
    lower_bulkhead(F, 15, torn=0.04)
    F.room("Salon-restaurant", "bas", 16, 21)
    lower_bulkhead(F, 22, torn=0.06)
    skip = stairs(F, 1, 16)
    ceiling(F, 16, 29, skip=skip, lamps=5)
    for z in (17, 20):
        F.table(-4, z)
        F.seat(-5, z, "east", y=FLOOR + 1)
        F.seat(-3, z, "west")
        F.tags["banquette"] += 1
    for z in (17, 20):
        F.put(-5, FLOOR + 3, z, "minecraft:wall_torch[facing=east]" if False else SEA if z == 20 else "minecraft:redstone_lamp[lit=false]")
    for z in (20, 21):
        for x in (2, 3):
            F.put(x, FLOOR, z, "minecraft:smooth_stone")
            F.put(x, FLOOR + 1, z, ["minecraft:smoker[facing=west,lit=false]", "minecraft:cauldron", "minecraft:smooth_stone_slab[type=bottom]"][(x + z) % 3])
    F.put(2, FLOOR, 18, "minecraft:note_block")
    F.put(2, FLOOR, 17, "minecraft:jukebox")
    F.hang(-1, 19, -1, 2)
    F.hang(1, 17, -1, 1)
    F.rubble(16, 21, -2, 1, None, 6, 5)
    F.room("Poste de pilotage", "bas", 23, 29)
    for x in (-1, 0):
        F.seat(x, 26, "south")
    for x in (-3, 2):
        F.seat(x, 24, "south")
    F.console(-3, 2, 28, FLOOR)
    F.table(1, 24)
    F.rubble(23, 28, -3, 2, None, 3, 7)
    # --- pont haut avant : galerie sur la baie, couloir et six cabines
    F.room("Galerie sur la baie", "haut", 5, 15)
    F.wall_z(15, UPPER, UPPER + 1, -5, 4, gaps=(-1, 0), mat="bars", door=None)
    upper_floor(F, 16, 29, skip=skip)
    upper_cabins(F, [(16, 19), (20, 23), (24, 27)], door=SEC)
    # --- arriere : machines et soute en bas, voyageurs en haut
    R.room("Salle des machines", "bas", 6, 15)
    for z, blk in ((8, "ad_astra:coal_generator[facing=east,lit=false]"), (11, "ad_astra:coal_generator[facing=east,lit=false]")):
        R.floor_put(-4, z, blk, tag="machine")
        R.floor_put(-4, z, BLACK, dy=1)
    R.floor_put(3, 9, "ad_astra:compressor[facing=west]", tag="machine")
    R.floor_put(3, 12, "ad_astra:oxygen_distributor", tag="machine")
    for z in (7, 14):
        for x in (-3, 2):
            for y in range(FLOOR - 1, DECK):
                R.put(x, y, z, "ad_astra:marked_iron_pillar")
    for z in range(7, 15):
        R.put(-5, FLOOR + 1, z, "ad_astra:cable_duct" if h(0, 0, z, 68) > 0.2 else None)
    lower_bulkhead(R, 16, door=SLIDE, torn=0.05)
    R.room("Soute à bagages", "bas", 17, 26)
    for n, (z, hgt) in enumerate(((17, 2), (20, 2), (23, 1))):
        R.container(-4, z, hgt, n)
        R.container(2, z + (1 if n % 2 else 0), 2 if n != 1 else 3, n + 1)
    for x, z in ((-1, 19), (0, 22)):
        R.put(x, FLOOR, z, "minecraft:barrel[facing=up]")
        R.tags["tonneau de butin"] += 1
    R.wall_z(25, FLOOR, FLOOR + 3, -4, -3, mat="bars", torn=0.4)
    skip_r = stairs(R, 1, 17)
    ceiling(R, 6, 24, skip=skip_r, lamps=5)
    R.room("Classe voyageurs", "haut", 8, 22)
    upper_floor(R, 6, 28, skip=skip_r)
    for z in range(9, 22, 2):
        for x in (-4, -3, 2, 3):
            R.seat(x, z, "south", upper=True)
        R.put(-5, UPPER + 1, z + 1, "minecraft:glass" if False else None)
    R.wall_z(7, UPPER, UPPER + 3, gaps=(-1, 0), door=SLIDE, torn=0.05)
    R.room("Office de bord", "haut", 23, 28)
    for x in (-4, -3, 2, 3):
        R.put(x, UPPER, 24, "minecraft:smooth_stone")
        R.put(x, UPPER + 1, 24, ["minecraft:smoker[facing=south,lit=false]", "minecraft:cauldron", "minecraft:smooth_stone_slab[type=bottom]"][x % 3])
    R.wall_z(23, UPPER, UPPER + 3, gaps=(-1, 0), door=None, torn=0.2)
    R.rubble(8, 22, -4, 3, UPPER, 4, 11)
    for z in (11, 17):
        R.hang(-1, z, 4, 1)
    S.layout_notes = {}


# ----------------------------------------------------------------------------- B : exploration

def build_b(S):
    F, R = S.front, S.rear
    cryo_bay(F)
    lower_bulkhead(F, 15, door=SLIDE, torn=0.03)
    F.room("Laboratoire", "bas", 16, 21)
    lower_bulkhead(F, 22, door=SLIDE, torn=0.05)
    skip = stairs(F, 1, 16)
    ceiling(F, 16, 29, skip=skip, lamps=5)
    for z in range(16, 22):
        F.put(-4, FLOOR, z, "minecraft:smooth_stone")
        F.put(-4, FLOOR + 1, z, ["minecraft:brewing_stand", "minecraft:cauldron", "minecraft:glass", "minecraft:smooth_stone_slab[type=bottom]", BLACK, "minecraft:cauldron"][z - 16])
        F.put(-5, FLOOR + 2, z, "minecraft:cyan_stained_glass" if z % 2 else BLACK)
        F.tags["paillasse"] += 1
    for z in (18, 19, 20, 21):
        F.put(2, FLOOR, z, ["minecraft:grindstone[face=floor,facing=east]", "minecraft:blast_furnace[facing=west,lit=false]", "minecraft:loom[facing=west]", "minecraft:cartography_table"][z - 18])
    F.table(-1, 18)
    F.table(0, 18)
    for z in (17, 20):
        F.seat(-2, z, "west", kind="mcwfurnitures:warped_stool_chair")
    for x in (-3, 2):
        F.put(x, FLOOR + 2, 21, "minecraft:cyan_stained_glass")
    F.hang(-1, 17, -1, 2)
    F.rubble(16, 21, -2, 1, None, 5, 5)
    F.room("Pont de commandement", "bas", 23, 29)
    for x in (-2, 1):
        F.seat(x, 25, "south")
    F.seat(-1, 24, "south", kind="mcwfurnitures:crimson_modern_chair")
    F.seat(-3, 25, "south", kind="mcwfurnitures:crimson_modern_chair")
    F.seat(2, 25, "south", kind="mcwfurnitures:crimson_modern_chair")
    F.console(-3, 2, 28, FLOOR)
    F.put(-3, FLOOR, 26, BLACK)
    F.put(2, FLOOR, 26, BLACK)
    F.put(0, FLOOR, 27, "ad_astra:moon_globe")
    F.rubble(23, 28, -3, 2, None, 3, 7)
    F.room("Galerie sur la baie", "haut", 5, 15)
    F.wall_z(15, UPPER, UPPER + 1, gaps=(-1, 0), mat="bars")
    upper_floor(F, 16, 29, skip=skip)
    F.room("Infirmerie", "haut", 16, 22, -5, -3)
    F.wall_x(-2, UPPER, UPPER + 2, 16, 22, gaps=(19,), door=SEC, facing="east", torn=0.04)
    for z in (17, 20):
        F.bed(-5, z + 1, "south", "white", upper=True)
        F.bed(-4, z + 1, "south", "white", upper=True)
    F.put(-3, UPPER, 22, "minecraft:chiseled_bookshelf[facing=east]")
    F.room("Armurerie", "haut", 16, 22, 3, 4)
    F.wall_x(2, UPPER, UPPER + 2, 16, 22, gaps=(19,), door="malisisdoorsreborn:red_security_door[facing={f},half={half},hinge=left,open=false]", facing="west", torn=0.0)
    for z in (17, 18, 20, 21):
        F.put(4, UPPER, z, "minecraft:dispenser[facing=west]")
        F.put(3, UPPER, z, "minecraft:iron_bars" if z in (18, 20) else None)
    F.put(3, UPPER, 22, "minecraft:target")
    F.put(2, UPPER + 1, 17, "malisisdoorsreborn:access_card_reader[facing=west]")
    F.wall_z(23, UPPER, UPPER + 2, -5, 4, gaps=(-1, 0), door=LAB, torn=0.05)
    # le cone du nez se resserre apres t 27 : les deux locaux du nez ne font que trois cases de profondeur
    F.room("Quartiers de l'équipage", "haut", 24, 26, -4, -3)
    F.wall_x(-2, UPPER, UPPER + 2, 24, 26, gaps=(26,), door=LAB, facing="east", torn=0.04)
    F.bed(-4, 25, "south", "light_gray", upper=True)
    F.bed(-3, 25, "south", "light_gray", upper=True)
    F.put(-4, UPPER, 26, "minecraft:barrel[facing=up]")
    F.room("Salle de communication et bureau du capitaine", "haut", 24, 26, 2, 3)
    F.wall_x(1, UPPER, UPPER + 2, 24, 26, gaps=(26,), door=SEC, facing="west", torn=0.03)
    F.put(2, UPPER, 24, BLACK)
    F.put(2, UPPER + 1, 24, "minecraft:cyan_stained_glass")
    F.put(3, UPPER, 24, "mcwfurnitures:crimson_desk")
    F.seat(3, 25, "north", upper=True, kind="mcwfurnitures:crimson_chair")
    F.put(3, UPPER, 26, "ad_astra:radio[facing=west]")
    F.rubble(16, 22, -1, 0, UPPER, 3, 9)
    R.room("Salle du réacteur", "bas", 6, 15)
    R.put(-1, FLOOR, 10, "ad_astra:glowing_iron_pillar")
    for x in (-1, 0):
        for z in (10, 11):
            for y in range(FLOOR, DECK):
                R.put(x, y, z, "ad_astra:glowing_iron_pillar" if y != FLOOR + 3 else IRON)
    for z, blk in ((7, "ad_astra:coal_generator[facing=east,lit=false]"), (13, "ad_astra:coal_generator[facing=east,lit=false]")):
        R.floor_put(-4, z, blk, tag="machine")
        R.floor_put(3, z, "ad_astra:compressor[facing=west]", tag="machine")
    R.floor_put(-3, 10, "ad_astra:oxygen_distributor", tag="machine")
    for z in range(7, 15):
        R.put(2, FLOOR + 1, z, "ad_astra:cable_duct" if h(0, 0, z, 68) > 0.2 else None)
    lower_bulkhead(R, 16, door=SLIDE, torn=0.05)
    R.room("Atelier et hangar à rover", "bas", 17, 26)
    for z, blk in ((18, "minecraft:crafting_table"), (19, "minecraft:smithing_table"), (20, "minecraft:anvil[facing=east]"), (21, "minecraft:grindstone[face=floor,facing=east]")):
        R.put(-4, FLOOR, z, blk)
        R.tags["etabli"] += 1
    for z in (22, 23):
        R.put(-5, FLOOR + 1, z, "minecraft:barrel[facing=east]")
    for x in range(1, 4):
        for z in range(18, 22):
            R.put(x, FLOOR + 1, z, "minecraft:gray_concrete" if z in (19, 20) else None)
            R.put(x, FLOOR + 2, z, BLACK if z in (19, 20) and x < 3 else None)
    for z in (18, 21):
        for x in (1, 3):
            R.put(x, FLOOR, z, "minecraft:blast_furnace[facing=west,lit=false]")
    R.tags["rover"] += 1
    skip_r = stairs(R, -2, 11)
    ceiling(R, 6, 24, skip=skip_r, lamps=5)
    R.room("Cuisine et réfectoire", "haut", 8, 16)
    upper_floor(R, 6, 28, skip=skip_r)
    for z in (9, 10, 11, 12):
        R.put(-5, UPPER, z, "minecraft:smooth_stone")
        R.put(-5, UPPER + 1, z, ["minecraft:smoker[facing=east,lit=false]", "minecraft:cauldron", "minecraft:smooth_stone_slab[type=bottom]", "minecraft:blast_furnace[facing=east,lit=false]"][z - 9])
    for z in (13, 14):
        R.table(-4, z, upper=True)
        R.table(3, z, upper=True)
        for x in (-5, -3, 2, 4):
            R.seat(x, z, "east" if x in (-5, 2) else "west", upper=True, kind="mcwfurnitures:warped_chair")
    R.wall_z(7, UPPER, UPPER + 3, gaps=(-1, 0), door=SLIDE, torn=0.05)
    R.wall_z(17, UPPER, UPPER + 3, gaps=(-1, 0), door=LAB, torn=0.06)
    R.room("Sanitaires", "haut", 18, 21, -4, -3)
    R.wall_x(-2, UPPER, UPPER + 2, 18, 21, gaps=(19,), door=LAB, facing="east", torn=0.03)
    for z in (18, 20):
        R.put(-4, UPPER, z, "minecraft:cauldron")
        R.put(-4, UPPER, z + 1, "minecraft:smooth_quartz_slab[type=bottom]")
    R.room("Réserve", "haut", 18, 21, 2, 3)
    R.wall_x(1, UPPER, UPPER + 2, 18, 21, gaps=(19,), door=SEC, facing="west", torn=0.03)
    R.put(3, UPPER, 18, "minecraft:barrel[facing=up]")
    R.put(3, UPPER, 19, "minecraft:barrel[facing=up]")
    R.put(3, UPPER, 21, "mcwfurnitures:crimson_wardrobe")
    R.room("Sas et casiers", "haut", 22, 28)
    for z in range(23, 26, 2):
        R.put(-5, UPPER, z, "minecraft:iron_door[facing=east,half=lower,hinge=left,open=false]")
        R.put(-5, UPPER + 1, z, "minecraft:iron_door[facing=east,half=upper,hinge=left,open=false]")
        R.put(4, UPPER, z, "minecraft:barrel[facing=west]")
    R.put(0, UPPER, 27, "malisisdoorsreborn:airlock_door[facing=south,half=lower,hinge=left,open=false]")
    R.put(0, UPPER + 1, 27, "malisisdoorsreborn:airlock_door[facing=south,half=upper,hinge=left,open=false]")
    R.rubble(8, 26, -4, 3, UPPER, 5, 13)


# ----------------------------------------------------------------------------- C : cargo habite

def build_c(S):
    F, R = S.front, S.rear
    cryo_bay(F)
    lower_bulkhead(F, 15, door=SLIDE, gaps=(-1, 0), torn=0.1)
    F.room("Mess et cuisine", "bas", 16, 21)
    lower_bulkhead(F, 22, door=LAB, torn=0.1)
    skip = stairs(F, 1, 16)
    ceiling(F, 16, 29, skip=skip, lamps=5)
    for z in range(16, 22):
        F.put(-4, FLOOR, z, "minecraft:polished_blackstone_wall") if z in (16, 21) else None
        F.put(-4, FLOOR + 1 if z in (16, 21) else FLOOR, z, "minecraft:smooth_stone_slab[type=bottom]" if z not in (16, 21) else "minecraft:polished_blackstone_pressure_plate")
    F.tags["table"] += 1
    for z in range(17, 21):
        F.seat(-3, z, "west", kind="minecraft:stone_brick_stairs")
        F.put(-5, FLOOR + 1, z, "minecraft:stone_brick_slab[type=bottom]")
        F.tags["siege"] += 1
    for z in (20, 21):
        F.put(2, FLOOR, z, "minecraft:smooth_stone")
        F.put(2, FLOOR + 1, z, ["minecraft:smoker[facing=west,lit=false]", "minecraft:barrel[facing=up]"][z - 20])
    F.put(2, FLOOR, 18, "minecraft:iron_block")
    F.put(2, FLOOR + 1, 18, "minecraft:iron_block")
    F.put(2, FLOOR, 19, "minecraft:composter")
    F.hang(-1, 18, -1, 2)
    F.hang(0, 20, -1, 1)
    F.rubble(16, 21, -2, 1, None, 6, 5)
    F.room("Cabine de pilotage", "bas", 23, 29)
    for x in (-1, 0):
        F.seat(x, 26, "south", kind="minecraft:stone_brick_stairs")
    F.console(-3, 2, 28, FLOOR)
    F.put(-3, FLOOR, 24, "minecraft:barrel[facing=up]")
    F.put(2, FLOOR, 24, "minecraft:crafting_table")
    F.rubble(23, 28, -3, 2, None, 3, 7)
    F.room("Dortoir (hamacs)", "haut", 16, 29)
    upper_floor(F, 16, 29, skip=skip)
    F.room("Galerie sur la baie", "haut", 5, 15)
    F.wall_z(15, UPPER, UPPER + 1, gaps=(-1, 0), mat="bars")
    n = 0
    for z in range(17, 29, 3):
        for x, head in ((-5, "south"), (-4, "south"), (3, "south"), (4, "south")):
            if x in (-4, 3) and z > 17:
                continue
            if F.bed(x, z + 1, head, "orange" if n % 2 else "gray", upper=True):
                n += 1
        F.put(-3, UPPER, z, "minecraft:barrel[facing=up]")
        F.put(2, UPPER, z + 1, "minecraft:barrel[facing=up]")
    F.rubble(16, 28, -2, 1, UPPER, 4, 9)
    R.room("Salle des machines", "bas", 6, 10)
    for z, blk in ((7, "ad_astra:coal_generator[facing=east,lit=false]"), (9, "ad_astra:coal_generator[facing=east,lit=false]")):
        R.floor_put(-4, z, blk, tag="machine")
        R.floor_put(3, z, "ad_astra:compressor[facing=west]", tag="machine")
    R.wall_z(11, FLOOR, FLOOR + 6, gaps=(-1, 0), door=SLIDE, torn=0.04)
    R.room("Soute centrale (conteneurs, pont roulant)", "bas", 12, 28)
    for n, z in enumerate((16, 19, 22, 25)):
        R.container(-4, z, 3 if n % 2 == 0 else 2, n)
        R.container(2, z + (1 if n % 2 else 0), 2 if n % 2 == 0 else 3, n + 1)
    for z in range(12, 27):
        for x in (-5, 4):
            R.put(x, DECK - 1 if False else FLOOR + 1, z, "minecraft:iron_bars" if False else None)
    # passerelles : dalles sur les conteneurs, garde-corps, echelles
    R.room("Passerelles hautes", "haut", 12, 28)
    for z in range(15, 27):
        for x in (-5, -4, -3, 2, 3, 4):
            if R.put(x, FLOOR + 3 if x not in (-5, 4) else FLOOR + 3, z, "minecraft:iron_trapdoor[facing=north,half=top,open=false]" if h(x, 0, z, 6) < 0.15 else "ad_astra:iron_plateblock" if False else "minecraft:smooth_stone_slab[type=top]"):
                pass
    for z in range(12, 27):
        for x, g in ((-2, 1), (1, 1)):
            R.put(x, FLOOR + 4, z, "minecraft:iron_bars" if h(x, 0, z, 8) > 0.15 else None)
    for x in (-5, 4):
        for y in range(FLOOR, FLOOR + 4):
            R.put(x, y, 14, f"minecraft:ladder[facing={'east' if x < 0 else 'west'}]")
    R.tags["echelle"] += 2
    for x in (-3, 2):
        for z in (14, 20):
            for y in (3,):
                R.put(x, y, z, "minecraft:iron_bars")
    # pont roulant : rails, poutre, treuil
    for z in range(12, 27):
        R.put(-2, 4, z, "minecraft:iron_bars") if False else None
    for x in range(-3, 3):
        R.put(x, 3, 19, "minecraft:iron_bars")
    for k in range(3):
        R.put(0, 2 - k, 19, "minecraft:chain[axis=y]")
    R.put(0, -1, 19, IRON)
    R.tags["pont roulant"] += 1
    for z in (13, 17, 22):
        R.hang(-1, z, 4, 1)
    R.rubble(12, 26, -2, 1, None, 6, 21)
    R.wall_z(27, FLOOR, FLOOR + 3, -5, 4, mat="bars", torn=0.5)
    S.layout_notes = {}


LAYOUTS = {
    "a": {"id": "A", "nom": "Paquebot colonial", "build": build_a, "coupe": 16, "coupe_long": 8, "wake": (-2, FLOOR, 15)},
    "b": {"id": "B", "nom": "Vaisseau d'exploration", "build": build_b, "coupe": 16, "coupe_long": 8, "wake": (-2, FLOOR, 15)},
    "c": {"id": "C", "nom": "Cargo habité", "build": build_c, "coupe": 11, "coupe_long": 12, "coupe_arriere": True, "wake": (-2, FLOOR, 15)},
}
