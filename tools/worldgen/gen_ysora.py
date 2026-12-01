"""Genere le datapack Ysora dans pack/overrides/kubejs/data (a relancer apres un changement de reglage)."""
import json, os, pathlib, sys

REPO = pathlib.Path(__file__).resolve().parents[2]
# Vanilla worldgen data extracted from the 1.21.1 server jar (see docs/monde/ysora.md).
VAN = pathlib.Path(os.environ.get("GS_VANILLA_WORLDGEN", r"G:/dev-tmp/galactic/vanilla/data/minecraft/worldgen"))
OUT = REPO / "pack/overrides/kubejs/data"

REGOLITH = {"Name": "gscore:regolith"}
STONE = {"Name": "gscore:regolith_stone"}
COBBLED = {"Name": "gscore:cobbled_regolith_stone"}


def dump(path, obj):
    p = OUT / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


# ------------------------------------------------------------------ reglages
CRATER_RIM = 0.36      # bruit de cratere >= : zone "champs de crateres" (bord compris)
CRATER_FLOOR = 0.50    # >= : fond du cratere
CRATER_DEPTH = -0.18   # decalage d'altitude du fond (x128 = blocs)
RIM_HEIGHT = 0.06
CANYON_DEPTH = -0.26
CANYON_FLOOR_W = 0.03  # |weirdness| < : fond du canyon
CANYON_WALL_W = 0.10   # |weirdness| < : fin des parois
CANYON_BIOME_W = 0.055  # |weirdness| < : biome canyon
PLATEAU_C = (0.22, 0.27)   # continentalness : pied et sommet de l'escarpement
PLATEAU_HEIGHT = 0.20
PLATEAU_BIOME_C = 0.25
ICE_HUMIDITY = 0.20

# ------------------------------------------------------------------ bruit
dump("galactic/worldgen/noise/ysora_crater.json",
     {"firstOctave": -7, "amplitudes": [1.0, 0.0, 0.3]})


# ------------------------------------------------------------------ fonctions de densite
def pt(loc, val, d=0.0):
    return {"location": loc, "value": val, "derivative": d}


def spline(coord, points):
    return {"type": "minecraft:spline", "spline": {"coordinate": coord, "points": points}}


dump("galactic/worldgen/density_function/ysora/crater_noise.json",
     {"type": "minecraft:noise", "noise": "galactic:ysora_crater", "xz_scale": 1.0, "y_scale": 0.0})

dump("galactic/worldgen/density_function/ysora/crater_offset.json", spline(
    "galactic:ysora/crater_noise",
    [pt(CRATER_RIM - 0.04, 0.0), pt(CRATER_RIM + 0.04, RIM_HEIGHT), pt(CRATER_FLOOR + 0.04, CRATER_DEPTH),
     pt(0.55, CRATER_DEPTH - 0.02), pt(1.5, CRATER_DEPTH - 0.02)]))

w0, w1 = CANYON_FLOOR_W, CANYON_WALL_W
dump("galactic/worldgen/density_function/ysora/canyon_offset.json", spline(
    "minecraft:overworld/ridges",
    [pt(-w1, 0.0), pt(-w0, CANYON_DEPTH), pt(w0, CANYON_DEPTH), pt(w1, 0.0)]))

dump("galactic/worldgen/density_function/ysora/plateau_offset.json", spline(
    "minecraft:overworld/continents",
    [pt(PLATEAU_C[0], 0.0), pt(PLATEAU_C[1], PLATEAU_HEIGHT), pt(1.2, PLATEAU_HEIGHT)]))


def add(*args):
    out = args[-1]
    for a in reversed(args[:-1]):
        out = {"type": "minecraft:add", "argument1": a, "argument2": out}
    return out


dump("galactic/worldgen/density_function/ysora/offset.json", {
    "type": "minecraft:flat_cache",
    "argument": {"type": "minecraft:cache_2d", "argument": add(
        "minecraft:overworld/offset", "galactic:ysora/crater_offset",
        "galactic:ysora/canyon_offset", "galactic:ysora/plateau_offset")}})

dump("galactic/worldgen/density_function/ysora/depth.json", {
    "type": "minecraft:add",
    "argument1": {"type": "minecraft:y_clamped_gradient", "from_value": 1.5, "from_y": -64, "to_value": -1.5, "to_y": 320},
    "argument2": "galactic:ysora/offset"})


def swap(obj):
    s = json.dumps(obj)
    s = s.replace('"minecraft:overworld/depth"', '"galactic:ysora/depth"')
    s = s.replace('"minecraft:overworld/sloped_cheese"', '"galactic:ysora/sloped_cheese"')
    return json.loads(s)


van_sloped = json.loads((VAN / "density_function/overworld/sloped_cheese.json").read_text())
dump("galactic/worldgen/density_function/ysora/sloped_cheese.json", swap(van_sloped))

# ------------------------------------------------------------------ noise settings
ns = json.loads((VAN / "noise_settings/overworld.json").read_text())
ns["default_block"] = STONE
ns["default_fluid"] = {"Name": "minecraft:air"}
ns["aquifers_enabled"] = False
ns["ore_veins_enabled"] = False
ns["sea_level"] = -64   # pas de niveau de la mer : aucun mod ne remplit d'eau jusqu'a y=63
router = swap(ns["noise_router"])
router["depth"] = "galactic:ysora/depth"
router["temperature"] = "galactic:ysora/crater_noise"
ns["noise_router"] = router


def block(state): return {"type": "minecraft:block", "result_state": state}
def cond(if_true, then_run): return {"type": "minecraft:condition", "if_true": if_true, "then_run": then_run}
def seq(*rules): return {"type": "minecraft:sequence", "sequence": list(rules)}
def biome(*ids): return {"type": "minecraft:biome", "biome_is": [f"galactic:{i}" for i in ids]}
def depth(offset, secondary=0): return {"type": "minecraft:stone_depth", "add_surface_depth": False, "offset": offset,
                                        "secondary_depth_range": secondary, "surface_type": "floor"}
def nthr(noise, lo, hi): return {"type": "minecraft:noise_threshold", "noise": noise, "min_threshold": lo, "max_threshold": hi}


BASALT = {"Name": "minecraft:basalt", "Properties": {"axis": "y"}}
SMOOTH_BASALT = {"Name": "minecraft:smooth_basalt"}
BLACKSTONE = {"Name": "minecraft:blackstone"}

surface = seq(
    cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
          "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}},
         block({"Name": "minecraft:bedrock"})),
    cond({"type": "minecraft:above_preliminary_surface"}, seq(
        # hauts plateaux : 2 a 4 blocs de roche sombre en plaques
        cond(biome("basalt_highlands"), cond(depth(1, 3), seq(
            cond(nthr("minecraft:surface", -1.0, -0.15), block(BASALT)),
            cond(nthr("minecraft:surface", -0.15, 0.25), block(SMOOTH_BASALT)),
            block(BLACKSTONE)))),
        # plaines de glace : fine couche de glace par plaques, regolithe ailleurs
        cond(biome("regolith_ice_plains"), seq(
            cond(depth(0, 1), seq(
                cond(nthr("minecraft:ice", 0.50, 2.0), block({"Name": "minecraft:blue_ice"})),
                cond(nthr("minecraft:packed_ice", 0.05, 2.0), block({"Name": "minecraft:packed_ice"})))),
            cond(depth(1, 3), block(REGOLITH)))),
        # champs de crateres : bord en roche paveee (ejectas), fond et reste en regolithe
        cond(biome("crater_fields"), seq(
            cond(depth(0, 0), cond(nthr("galactic:ysora_crater", CRATER_RIM, CRATER_FLOOR), block(COBBLED))),
            cond(depth(1, 3), block(REGOLITH)))),
        # canyons morts : regolithe mince, les parois restent nues
        cond(biome("dead_canyons"), cond(depth(0, 2), block(REGOLITH))),
        # defaut (plaines) : 2 a 4 blocs de regolithe sur la pierre de regolithe
        cond(depth(1, 3), block(REGOLITH)))),
    cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:deepslate",
          "true_at_and_below": {"absolute": 0}, "false_at_and_above": {"absolute": 8}},
         block({"Name": "minecraft:deepslate", "Properties": {"axis": "y"}})),
)
ns["surface_rule"] = surface
dump("galactic/worldgen/noise_settings/ysora.json", ns)

# ------------------------------------------------------------------ biomes
MONSTERS = [
    {"type": "minecraft:spider", "weight": 100, "minCount": 4, "maxCount": 4},
    {"type": "minecraft:zombie", "weight": 95, "minCount": 4, "maxCount": 4},
    {"type": "minecraft:skeleton", "weight": 100, "minCount": 4, "maxCount": 4},
    {"type": "minecraft:creeper", "weight": 100, "minCount": 4, "maxCount": 4},
    {"type": "minecraft:enderman", "weight": 10, "minCount": 1, "maxCount": 4},
]
ORES = ["galactic:ore_tuff_deep", "galactic:ore_coal_deep", "galactic:ore_iron_deep", "galactic:ore_iron_surface",
        "galactic:ore_copper_deep", "galactic:ore_copper_surface", "galactic:ore_gold_deep",
        "galactic:ore_redstone_deep", "galactic:ore_lapis_deep", "galactic:ore_diamond_deep",
        "galactic:ore_diamond_large_deep"]


def mk_biome(temp, sky, fog):
    return {
        "temperature": temp,
        "downfall": 0.0,
        "has_precipitation": False,
        "effects": {
            "sky_color": sky, "fog_color": fog,
            "water_color": 0x5B5F52, "water_fog_color": 0x2B2E27,
            "particle": {"options": {"type": "minecraft:ash"}, "probability": 0.0008},
            "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0},
        },
        "carvers": {"air": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"]},
        "features": [[], [], [], [], [], [], list(ORES), [], [], [], []],
        "spawners": {"monster": MONSTERS, "creature": [], "ambient": [], "axolotls": [], "misc": [],
                     "water_creature": [], "water_ambient": [], "underground_water_creature": []},
        "spawn_costs": {},
        "creature_spawn_probability": 0.0,
    }


dump("galactic/worldgen/biome/regolith_plains.json", mk_biome(0.4, 0xD2C6A6, 0xB5A78C))
dump("galactic/worldgen/biome/crater_fields.json", mk_biome(0.45, 0xD4C09C, 0xB9A084))
dump("galactic/worldgen/biome/basalt_highlands.json", mk_biome(0.2, 0xC4BBA6, 0xA39A88))
dump("galactic/worldgen/biome/regolith_ice_plains.json", mk_biome(-0.2, 0xD6D0BC, 0xBDB9A8))
dump("galactic/worldgen/biome/dead_canyons.json", mk_biome(0.5, 0xCFB78F, 0xAE9A78))


# ------------------------------------------------------------------ minerais
def targets(stone_state, deep_state, stone=True, deep=True):
    t = []
    if stone:
        t.append({"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"}, "state": stone_state})
    if deep:
        t.append({"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"}, "state": deep_state})
    return t


dump("galactic/worldgen/configured_feature/ore_diamond_deepslate.json", {
    "type": "minecraft:ore",
    "config": {"size": 5, "discard_chance_on_air_exposure": 0.5,
               "targets": targets(None, {"Name": "minecraft:deepslate_diamond_ore"}, stone=False)}})
dump("galactic/worldgen/configured_feature/ore_diamond_large_deepslate.json", {
    "type": "minecraft:ore",
    "config": {"size": 10, "discard_chance_on_air_exposure": 0.7,
               "targets": targets(None, {"Name": "minecraft:deepslate_diamond_ore"}, stone=False)}})


def placed(feature, count, hmin, hmax, shape="uniform", rarity=None):
    pl = []
    if count is not None:
        pl.append({"type": "minecraft:count", "count": count})
    if rarity:
        pl.append({"type": "minecraft:rarity_filter", "chance": rarity})
    pl.append({"type": "minecraft:in_square"})
    pl.append({"type": "minecraft:height_range", "height": {"type": f"minecraft:{shape}",
               "min_inclusive": {"absolute": hmin}, "max_inclusive": {"absolute": hmax}}})
    pl.append({"type": "minecraft:biome"})
    return {"feature": feature, "placement": pl}


# profondeur (y < 0, normal) : charbon et metaux ; surface : rares, pas de charbon au-dessus de y=0
dump("galactic/worldgen/placed_feature/ore_tuff_deep.json", placed("minecraft:ore_tuff", 2, -64, 0))
dump("galactic/worldgen/placed_feature/ore_coal_deep.json", placed("minecraft:ore_coal_buried", 14, -64, -6))
dump("galactic/worldgen/placed_feature/ore_iron_deep.json", placed("minecraft:ore_iron", 10, -64, -2, "trapezoid"))
dump("galactic/worldgen/placed_feature/ore_iron_surface.json", placed("minecraft:ore_iron_small", None, 4, 72, rarity=4))
dump("galactic/worldgen/placed_feature/ore_copper_deep.json", placed("minecraft:ore_copper_small", 8, -64, -2, "trapezoid"))
dump("galactic/worldgen/placed_feature/ore_copper_surface.json", placed("minecraft:ore_copper_small", None, 4, 72, rarity=5))
dump("galactic/worldgen/placed_feature/ore_gold_deep.json", placed("minecraft:ore_gold", 4, -64, -8))
dump("galactic/worldgen/placed_feature/ore_redstone_deep.json", placed("minecraft:ore_redstone", 6, -64, -8))
dump("galactic/worldgen/placed_feature/ore_lapis_deep.json", placed("minecraft:ore_lapis", 2, -60, -4, "trapezoid"))
dump("galactic/worldgen/placed_feature/ore_diamond_deep.json", placed("galactic:ore_diamond_deepslate", 5, -64, -10, "trapezoid"))
dump("galactic/worldgen/placed_feature/ore_diamond_large_deep.json", placed("galactic:ore_diamond_large_deepslate", None, -64, -14, "trapezoid", rarity=9))


# ------------------------------------------------------------------ biome source, preset, dimension
def entry(b, temp, hum, cont, ero, weird):
    return {"biome": f"galactic:{b}", "parameters": {
        "temperature": temp, "humidity": hum, "continentalness": cont, "erosion": ero, "weirdness": weird,
        "depth": [-1.0, 1.0], "offset": 0.0}}


FULL = [-1.0, 1.0]
LOW_T = [-1.0, CRATER_RIM]          # hors cratere
WL, WH = [-1.0, -CANYON_BIOME_W], [CANYON_BIOME_W, 1.0]   # hors canyon
biomes = [
    entry("crater_fields", [CRATER_RIM, 2.0], FULL, FULL, FULL, FULL),
    entry("dead_canyons", LOW_T, FULL, FULL, FULL, [-CANYON_BIOME_W, CANYON_BIOME_W]),
]
for w in (WL, WH):
    biomes += [
        entry("basalt_highlands", LOW_T, FULL, [PLATEAU_BIOME_C, 1.0], FULL, w),
        entry("regolith_ice_plains", LOW_T, [ICE_HUMIDITY, 1.0], [-1.0, PLATEAU_BIOME_C], FULL, w),
        entry("regolith_plains", LOW_T, [-1.0, ICE_HUMIDITY], [-1.0, PLATEAU_BIOME_C], FULL, w),
    ]
# NB : la temperature du routeur est remplacee par le bruit de cratere, le froid n'a pas d'axe propre.
overworld_dim = {
    "type": "minecraft:overworld",
    "generator": {"type": "minecraft:noise",
                  "biome_source": {"type": "minecraft:multi_noise", "biomes": biomes},
                  "settings": "galactic:ysora"},
}
dump("minecraft/dimension/overworld.json", overworld_dim)
preset = json.loads((VAN / "world_preset/normal.json").read_text())
preset["dimensions"]["minecraft:overworld"] = overworld_dim
dump("minecraft/worldgen/world_preset/normal.json", preset)

# ------------------------------------------------------------------ tags
ALL = [f"galactic:{b}" for b in ("regolith_plains", "crater_fields", "basalt_highlands", "regolith_ice_plains", "dead_canyons")]
dump("minecraft/tags/worldgen/biome/is_overworld.json", {"replace": False, "values": ALL})


def opt(i): return {"id": i, "required": False}


dump("minecraft/tags/block/stone_ore_replaceables.json", {"replace": False, "values": [opt("gscore:regolith_stone")]})
dump("minecraft/tags/block/base_stone_overworld.json", {"replace": False, "values": [opt("gscore:regolith_stone")]})
dump("minecraft/tags/block/overworld_carver_replaceables.json",
     {"replace": False, "values": [opt("gscore:regolith"), opt("gscore:cobbled_regolith_stone")]})
# pas de forteresse : le tag vanilla n'est que #minecraft:is_overworld, il faut le vider
dump("minecraft/tags/worldgen/biome/has_structure/stronghold.json", {"replace": True, "values": []})
print("ok")
