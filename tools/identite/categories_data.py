"""Sections de la description CurseForge : titres, motifs des bannières, répartition des mods.

Partagé par `categories.py` (bannières) et `tools/curseforge_description.py` (page HTML).
Chaque mod du lock tombe dans une seule section ; ce qui n'est pas listé ici va dans « bibliotheques ».
"""

# clé, titre anglais (gros), titre français (petit), motif dessiné, thème de couleurs, avec_compte
# Les titres sont en capitales sans accent sauf È É Ê À Ç Ô Î (police pixel de common.py).
SECTIONS = [
    ("histoire", "STORY AND VESTA", "HISTOIRE ET VESTA", "epave", "orange", True),
    ("survie", "SURVIVAL AND OXYGEN", "SURVIE ET OXYGÈNE", "dome", "ambre", True),
    ("technologie", "TECHNOLOGY", "TECHNOLOGIE", "engrenages", "cyan", True),
    ("machines", "BIG MACHINES", "GRANDES MACHINES", "reacteur", "rouille", True),
    ("stockage", "STORAGE", "STOCKAGE ET LOGISTIQUE", "caisses", "cyan", True),
    ("magie", "MAGIC", "MAGIE", "runes", "violet", True),
    ("exploration", "EXPLORATION", "EXPLORATION ET ESPACE", "fusee", "bleu", True),
    ("combat", "COMBAT AND BOSSES", "COMBAT ET BOSS", "epees", "rouge", True),
    ("agriculture", "FARMING AND CHICKENS", "AGRICULTURE ET POULETS", "poulet", "vert", True),
    ("construction", "BUILDING", "CONSTRUCTION", "grue", "orange", True),
    ("quetes", "QUEST BOOK", "LIVRE DE QUÊTES", "livre", "or", True),
    ("confort", "COMFORT", "CONFORT ET INTERFACE", "inventaire", "bleu", True),
    ("multijoueur", "MULTIPLAYER", "MULTIJOUEUR ET SERVEUR", "equipe", "cyan", True),
    ("performance", "PERFORMANCE", "PERFORMANCE ET STABILITÉ", "jauge", "vert", True),
    ("bibliotheques", "LIBRARIES", "BIBLIOTHÈQUES", "pile", "violet", True),
    ("recommandations", "RECOMMENDATIONS", "RECOMMANDATIONS", "memoire", "ambre", False),
    ("communaute", "COMMUNITY", "COMMUNAUTÉ", "bulles", "cyan", False),
]

KEYS = [s[0] for s in SECTIONS]

# id du mod (champ `id` de pack/mods.toml) -> section
_GROUPS = {
    "histoire": "kubejs lootjs morejs kubejs-mekanism kubejs-powah almostunified lychee custom-machinery "
                "custom-machinery-mekanism custom-machinery-create",
    "quetes": "ftb-quests ftb-xmod-compat ftb-filter-system patchouli",
    "survie": "ex-deorum mffs torchmaster corail-tombstone curios",
    "technologie": "create createaddition immersive-engineering mekanism pneumaticcraft industrial-foregoing "
                   "alchemistry powah cc-tweaked advanced-peripherals cccbridge create-enchantment-industry "
                   "create-encased slice-and-dice mekanism-additions integrated-dynamics integrated-tunnels "
                   "click-machine energymeter",
    "machines": "mekanism-generators nuclearcraft draconic-evolution oritech create-ore-excavation compact-machines",
    "stockage": "sophisticated-backpacks sophisticated-storage functional-storage ae2 ae2wtlib advancedae mega-cells "
                "applied-mekanistics extendedae ae-additions merequester flux-networks laserio pipez",
    "magie": "ars-nouveau ars-elemental ars-creo occultism irons-spells malum botania natures-aura forbidden-arcanus "
             "psi apothic-enchanting",
    "exploration": "ad-astra waystones twilight-forest lootr the-undergarden infernal-expansion-redux structory "
                   "enhanced-celestials journeymap",
    "combat": "artifacts relics cataclysm apotheosis gateways-to-eternity baubley-heart-canisters",
    "agriculture": "farmers-delight mystical-agriculture hostile-neural-networks modern-chickens botany-pots "
                   "botany-pots-tiers botany-trees farming-for-blockheads cooking-for-blockheads applied-cooking "
                   "cultural-delights croptopia spice-of-life-carrot-edition",
    "construction": "building-gadgets construction-sticks framedblocks chipped supplementaries rftools-builder "
                    "architects-palette immersiveposts simply-light cosmetic-armor-reworked",
    "confort": "ftb-ultimine jei jade appleskin mouse-tweaks controlling crafting-tweaks inventory-sorter trashslot "
               "advancement-plaques better-advancements just-enough-resources enchantment-descriptions fastworkbench "
               "fastfurnace legendary-tooltips quark akashic-tome faster-ladder-climbing configured connectivity "
               "crash-utilities ding extreme-sound-muffler just-enough-professions just-zoom more-overlays-updated "
               "morph-o-tool authagain scannable simple-discord-rich-presence snad "
               "just-enough-immersive-multiblocks just-enough-mekanism-multiblocks",
    "multijoueur": "ftb-chunks ftb-essentials ftb-backups ftb-teams",
    "performance": "modernfix ferritecore alltheleaks spark sodium immediatelyfast entityculling chunky lithium "
                   "moreculling badoptimizations structure-layout-optimizer clumps ksyxis servercore dynamic-fps "
                   "lightspeed ai-improvements fast-leaf-decay long-nbt-killer attributefix max-health-fix",
}
ASSIGN = {mid: key for key, ids in _GROUPS.items() for mid in ids.split()}


def section_of(mod_id):
    return ASSIGN.get(mod_id, "bibliotheques")


def counts(lock_mods):
    """Nombre de mods par section d'après le lock."""
    out = {k: 0 for k in KEYS}
    for m in lock_mods:
        out[section_of(m["id"])] += 1
    return out
