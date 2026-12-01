"""Genere l'equilibrage des minerais des mods sur Ysora.

Sorties (a relancer apres un changement de tableau) :
  pack/overrides/config/Mekanism/world.toml
  pack/overrides/config/nuclearcraft/worldgen.toml
  pack/overrides/config/immersiveengineering-server.toml   (section [ores] seulement)
  pack/overrides/kubejs/data/<modid>/worldgen/placed_feature/*.json
Voir docs/monde/minerais.md pour la justification par ere.
"""
import json
import pathlib

REPO = pathlib.Path(__file__).resolve().parents[2]
CFG = REPO / "pack/overrides/config"
DATA = REPO / "pack/overrides/kubejs/data"


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline="\n")


# ------------------------------------------------------------ placed features
def height(shape, lo, hi):
    return {"type": "minecraft:height_range", "height": {
        "type": "minecraft:" + shape,
        "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}}


def pf(mod, name, feature, lo, hi, shape="uniform", count=None, rarity=None, extra=(), tail=({"type": "minecraft:biome"},)):
    """count : nombre de filons par chunk ; rarity : 1 chunk sur N (prioritaire sur count, 1 filon)."""
    placement = []
    if rarity:
        placement.append({"type": "minecraft:rarity_filter", "chance": rarity})
    else:
        placement.append({"type": "minecraft:count", "count": count})
    placement.append({"type": "minecraft:in_square"})
    if lo is not None:
        placement.append(height(shape, lo, hi))
    placement += list(extra) + list(tail)
    write(DATA / mod / "worldgen/placed_feature" / (name + ".json"),
          json.dumps({"feature": feature, "placement": placement}, indent=2) + "\n")


# Ere 1-2 : metaux de base, profondeur -64 a -8
pf("create", "zinc_ore", "create:zinc_ore", -63, -8, count=3, tail=({"type": "create:config_filter"},))
pf("oritech", "ore_nickel", "oritech:ore_nickel", -64, -8, "trapezoid", count=2)
# Ere 3 : magie, minerais d'Occultism et de Mystical Agriculture
pf("occultism", "ore_silver", "occultism:ore_silver", -64, -12, "trapezoid", count=0)  # surface supprimee
pf("occultism", "ore_silver_deepslate", "occultism:ore_silver_deepslate", -60, -12, "trapezoid", count=3)
pf("mysticalagriculture", "inferium_ore", "mysticalagriculture:inferium_ore", -64, -6, count=4)
pf("mysticalagriculture", "prosperity_ore", "mysticalagriculture:prosperity_ore", -60, -8, count=2)
# Ere 4 : Powah, Malum, Iron's Spells, Oritech platine, tout en deepslate et rare
pf("powah", "uraninite_ore_poor", "powah:uraninite_ore_poor", -64, -24, rarity=2)
pf("powah", "uraninite_ore", "powah:uraninite_ore", -64, -30, rarity=3)
pf("powah", "uraninite_ore_dense", "powah:uraninite_ore_dense", -64, -40, rarity=6)
pf("oritech", "ore_platinum", "oritech:ore_platinum", -60, -24, "trapezoid", rarity=3)
pf("irons_spellbooks", "ore_mithril_placement", "irons_spellbooks:ore_mithril_feature", -63, -38, count=2)
pf("malum", "blazing_quartz_ore", "malum:blazing_quartz_ore", -48, -8, "trapezoid", count=1)
pf("malum", "ore_natural_quartz", "malum:natural_quartz_ore", -64, -8, "trapezoid", count=1)
pf("malum", "ore_brilliant", "malum:brilliant_ore", -64, -8, "trapezoid", rarity=2)
pf("malum", "cthonic_gold_ore", "malum:cthonic_gold_ore", -48, -8, "trapezoid", rarity=4)
pf("malum", "ore_soulstone", "malum:soulstone_ore", -64, -8, "trapezoid", count=1)
# Ere 4-6 : dernier palier
pf("oritech", "uranium_patch", "oritech:uranium_patch", None, None, rarity=3, extra=(
    {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform",
        "min_inclusive": {"above_bottom": 0}, "max_inclusive": {"above_bottom": 40}}},
    {"type": "minecraft:environment_scan", "allowed_search_condition": {
        "type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
     "direction_of_search": "up", "max_steps": 9,
     "target_condition": {"type": "minecraft:has_sturdy_face", "direction": "down"}},
    {"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": -1}))
pf("draconicevolution", "overworld_draconium_ore", "draconicevolution:overworld_draconium_ore", -64, -48, rarity=24)


# ------------------------------------------------------------------ Mekanism
MEK = [
    # (ore, sous-filon, par chunk, taille, min, max, actif)
    ("tin", "small", 5, 4, -64, -8, True),
    ("tin", "large", 3, 9, -64, -8, True),
    ("osmium", "upper", 1, 7, -64, -8, False),
    ("osmium", "middle", 2, 7, -60, -12, True),
    ("osmium", "small", 2, 4, -64, -8, True),
    ("uranium", "small", 1, 4, -64, -24, True),
    ("uranium", "buried", 1, 6, -64, -32, True),
    ("fluorite", "normal", 2, 5, -64, -8, True),
    ("fluorite", "buried", 1, 10, -64, -8, True),
    ("lead", "normal", 3, 8, -64, -8, True),
]


def mek_config():
    out = ["# Minerais de Mekanism sur Ysora : profondeur seulement (voir docs/monde/minerais.md).\n"
           "# Genere par tools/worldgen/gen_minerais.py, ne pas editer a la main.\n"]
    order = []
    for ore, *_ in MEK:
        if ore not in order:
            order.append(ore)
    for ore in order:
        out.append(f"\n[{ore}]\n\tshouldGenerate = true\n")
        for o, sub, pc, size, lo, hi, on in MEK:
            if o != ore:
                continue
            n = f"{ore}.{sub}"
            out.append(f'\n\t[{n}]\n\t\tshouldGenerate = {str(on).lower()}\n\t\tperChunk = {pc}\n\t\tmaxVeinSize = {size}\n'
                       f'\t\tshape = "UNIFORM"\n\t\tplateau = 0\n'
                       f'\n\t\t[{n}.minInclusive]\n\t\t\ttype = "ABSOLUTE"\n\t\t\tvalue = {lo}\n'
                       f'\n\t\t[{n}.maxInclusive]\n\t\t\ttype = "ABSOLUTE"\n\t\t\tvalue = {hi}\n')
    return "".join(out)


write(CFG / "Mekanism/world.toml", mek_config())

# --------------------------------------------------------------- NuclearCraft
# (ore, min, max, taille, filons par chunk) ; max >= -60 exige par le mod
NC = [
    ("lithium", -60, -12, 6, 1),
    ("tin", -60, -8, 6, 1),
    ("zinc", -60, -8, 6, 1),
    ("silver", -60, -16, 6, 1),
    ("platinum", -60, -30, 3, 1),
    ("uranium", -60, -24, 4, 1),
    ("thorium", -60, -30, 4, 1),
    ("magnesium", -60, -12, 6, 1),
    ("cobalt", -60, -12, 5, 1),
    ("lead", -60, -8, 6, 1),
    ("boron", -60, -12, 6, 1),
]
write(CFG / "nuclearcraft/worldgen.toml",
      "# Minerais de NuclearCraft sur Ysora (genere par tools/worldgen/gen_minerais.py).\n" +
      "".join(f"\n[{o}]\n\tmin_height = {lo}\n\tmax_height = {hi}\n\tvein_size = {s}\n\tveins_per_chunk = {n}\n"
              f"\twasteland_extra_veins_per_chunk = 0\n" for o, lo, hi, s, n in NC))

# ------------------------------------------------------- Immersive Engineering
# (ore, min, max, taille, tentatives par chunk)
IE = [
    ("bauxite", -48, -8, 6, 3),
    ("lead", -64, -8, 8, 4),
    ("silver", -64, -16, 8, 2),
    ("nickel", -64, -8, 5, 3),
    ("deep_nickel", -64, -24, 6, 3),
    ("uranium", -64, -24, 4, 1),
]
write(CFG / "immersiveengineering-server.toml",
      "# Minerais d'Immersive Engineering sur Ysora (genere par tools/worldgen/gen_minerais.py).\n[ores]\n" +
      "".join(f'\n\t[ores.{o}]\n\t\tdistribution = "UNIFORM"\n\t\tair_exposure = 0.0\n\t\tvein_size = {s}\n'
              f"\t\tmin_y = {lo}\n\t\tmax_y = {hi}\n\t\tattempts_per_chunk = {n}\n" for o, lo, hi, s, n in IE))
print("ok")
