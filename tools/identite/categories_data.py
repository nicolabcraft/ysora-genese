"""Sections de la description CurseForge : titres, motifs des bannières, répartition des mods.

Partagé par `categories.py` (bannières) et `tools/curseforge_description.py` (page HTML).
Chaque mod du lock tombe dans un seul groupe, donc dans une seule bannière ; ce qui n'est pas listé ici va dans le groupe « bibliotheques ».
"""

# Dix bannières. clé, titre anglais (gros), titre français (petit), motif dessiné, thème de couleurs, avec_compte
# Les titres sont en capitales sans accent sauf È É Ê À Ç Ô Î (police pixel de common.py).
# Le titre anglais fait au plus 20 lettres (121 cellules de large, le motif commence après).
SECTIONS = [
    ("histoire", "STORY AND SURVIVAL", "HISTOIRE, SURVIE ET QUÊTES", "epave", "orange", True),
    ("technologie", "TECHNOLOGY", "TECHNOLOGIE ET MACHINES", "engrenages", "cyan", True),
    ("stockage", "STORAGE", "STOCKAGE ET LOGISTIQUE", "caisses", "cyan", True),
    ("magie", "MAGIC", "MAGIE", "runes", "violet", True),
    ("exploration", "EXPLORE AND FIGHT", "EXPLORATION, ESPACE ET COMBAT", "fusee", "bleu", True),
    ("agriculture", "FARMING AND CHICKENS", "AGRICULTURE ET POULETS", "poulet", "vert", True),
    ("construction", "BUILDING", "CONSTRUCTION", "grue", "orange", True),
    ("confort", "COMFORT AND CO-OP", "CONFORT ET MULTIJOUEUR", "inventaire", "bleu", True),
    ("performance", "SPEED AND LIBRARIES", "PERFORMANCE ET BIBLIOTHÈQUES", "jauge", "vert", True),
    ("infos", "INFO AND COMMUNITY", "INFOS ET COMMUNAUTÉ", "bulles", "cyan", False),
]

KEYS = [s[0] for s in SECTIONS]

# Chaque bannière regroupe un ou plusieurs groupes de mods, affichés sous des sous-titres dans la page.
# bannière -> groupes (clés de _GROUPS, plus « bibliotheques » qui reçoit tout le reste)
BANNIERES = {
    "histoire": ["histoire", "survie", "quetes"],
    "technologie": ["technologie", "machines"],
    "stockage": ["stockage"],
    "magie": ["magie"],
    "exploration": ["exploration", "combat"],
    "agriculture": ["agriculture"],
    "construction": ["construction"],
    "confort": ["confort", "multijoueur"],
    "performance": ["performance", "bibliotheques"],
    "infos": [],
}
BANNIERE_DE = {g: b for b, gs in BANNIERES.items() for g in gs}

# noms des groupes (sous-titres et texte alternatif) : (anglais, français)
NOMS_GROUPES = {
    "histoire": ("Story and VESTA", "Histoire et VESTA"),
    "survie": ("Survival and oxygen", "Survie et oxygène"),
    "quetes": ("Quest book", "Livre de quêtes"),
    "technologie": ("Technology", "Technologie"),
    "machines": ("Big machines", "Grandes machines"),
    "stockage": ("Storage and logistics", "Stockage et logistique"),
    "magie": ("Magic", "Magie"),
    "exploration": ("Exploration and space", "Exploration et espace"),
    "combat": ("Combat and bosses", "Combat et boss"),
    "agriculture": ("Farming and chickens", "Agriculture et poulets"),
    "construction": ("Building", "Construction"),
    "confort": ("Comfort and interface", "Confort et interface"),
    "multijoueur": ("Multiplayer and server", "Multijoueur et serveur"),
    "performance": ("Performance and stability", "Performance et stabilité"),
    "bibliotheques": ("Libraries", "Bibliothèques"),
    "infos": ("Info and community", "Infos et communauté"),
}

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


def groupe_of(mod_id):
    """Groupe de mods (sous-titre) d'un mod du lock."""
    return ASSIGN.get(mod_id, "bibliotheques")


def section_of(mod_id):
    """Bannière (section de la page) d'un mod du lock."""
    return BANNIERE_DE[groupe_of(mod_id)]


def counts(lock_mods):
    """Nombre de mods par bannière d'après le lock."""
    out = {k: 0 for k in KEYS}
    for m in lock_mods:
        out[section_of(m["id"])] += 1
    return out


def counts_groupes(lock_mods):
    """Nombre de mods par groupe d'après le lock."""
    out = {g: 0 for g in BANNIERE_DE}
    for m in lock_mods:
        out[groupe_of(m["id"])] += 1
    return out
