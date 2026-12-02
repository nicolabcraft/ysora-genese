// Poulets d'Ysora : poulets à ressources du mod Modern Chickens (espace de noms « chickens »).
//
// Règles de conception (détail : docs/joueurs/guide.md et quests-src/chapters/poulets.yaml) :
//  - aucun poulet ne naît seul : les premiers viennent d'une quête, d'un oeuf d'élevage ou du croisement ;
//  - le tamis reste la source des métaux de base : aucun poulet de fer, cuivre, étain, plomb, zinc, nickel, or, argent ;
//  - les poulets servent l'automatisation de milieu et de fin de partie ;
//  - un poulet « d'ère » n'a pas de parents : on l'obtient au bain aviaire (recette dans
//    server_scripts/recipes/mods/chickens.js), payé avec un composant de l'ère.
//
// Une ligne par poulet (era : ère de déblocage, tier : palier d'élevage du mod, il multiplie le temps de ponte). Le script tools/textures/gen_chickens.py lit ces lignes (name, primary, secondary) pour dessiner les textures :
// garder le format « name: '...', ..., primary: '#...', secondary: '#...' » sur une seule ligne.
// Noms : le mod ne fabrique qu'un texte brut pour un poulet KubeJS (fr ci-dessous, repli). Au chargement final
// (StartupEvents.postInit, plus bas) le nom est remplacé par une clé de langue « entity.chickens.pack.<name> »
// traduite dans kubejs/assets/chickens/lang/en_us.json et fr_fr.json : en = anglais, fr = français. Garder les trois
// (fr, en, fichiers de langue) alignés.

const GS_CHICKENS = [
  // ---- Ère 3 : Biosphère (les deux poulets de départ n'ont pas de parents)
  { name: 'ash_chicken', id: 9000001, fr: 'Poulet cendré', en: 'Ash Chicken', lay: 'minecraft:bone', amount: 1, coef: 1.0, era: 3, tier: 1, parents: null, primary: '#d8d2c4', secondary: '#7c7667' },
  { name: 'algae_chicken', id: 9000002, fr: "Poulet d'algues", en: 'Algae Chicken', lay: 'gscore:spirulina_spores', amount: 1, coef: 1.0, era: 3, tier: 1, parents: null, primary: '#5f9a58', secondary: '#2d5a34' },
  { name: 'sand_chicken', id: 9000003, fr: 'Poulet des sables', en: 'Sand Chicken', lay: 'minecraft:sand', amount: 1, coef: 1.0, era: 3, tier: 2, parents: ['ash_chicken', 'algae_chicken'], primary: '#dccb8a', secondary: '#a68f52' },
  { name: 'flint_chicken', id: 9000004, fr: 'Poulet silex', en: 'Flint Chicken', lay: 'minecraft:flint', amount: 1, coef: 1.0, era: 3, tier: 2, parents: ['sand_chicken', 'ash_chicken'], primary: '#6e7076', secondary: '#34363b' },
  { name: 'clay_chicken', id: 9000005, fr: "Poulet d'argile", en: 'Clay Chicken', lay: 'minecraft:clay_ball', amount: 1, coef: 1.0, era: 3, tier: 2, parents: ['sand_chicken', 'algae_chicken'], primary: '#a3a9bd', secondary: '#6c7388' },
  { name: 'gunpowder_chicken', id: 9000006, fr: 'Poulet à poudre', en: 'Gunpowder Chicken', lay: 'minecraft:gunpowder', amount: 1, coef: 1.2, era: 3, tier: 3, parents: ['flint_chicken', 'clay_chicken'], primary: '#6a6a6a', secondary: '#2e2e30' },
  { name: 'slime_chicken', id: 9000007, fr: 'Poulet gélatineux', en: 'Slime Chicken', lay: 'minecraft:slime_ball', amount: 1, coef: 1.2, era: 3, tier: 3, parents: ['clay_chicken', 'algae_chicken'], primary: '#7fcf6a', secondary: '#3f8f3c' },
  { name: 'log_chicken', id: 9000008, fr: 'Poulet de bois', en: 'Wood Chicken', lay: 'minecraft:oak_log', amount: 1, coef: 1.0, era: 3, tier: 3, parents: ['ash_chicken', 'clay_chicken'], primary: '#9a7448', secondary: '#5b4127' },
  { name: 'redstone_chicken', id: 9000009, fr: 'Poulet redstone', en: 'Redstone Chicken', lay: 'minecraft:redstone', amount: 1, coef: 1.2, era: 3, tier: 3, parents: ['sand_chicken', 'flint_chicken'], primary: '#c8342a', secondary: '#6e1612' },
  { name: 'coal_chicken', id: 9000010, fr: 'Poulet charbon', en: 'Coal Chicken', lay: 'minecraft:coal', amount: 1, coef: 1.2, era: 3, tier: 4, parents: ['flint_chicken', 'log_chicken'], primary: '#3a3a3e', secondary: '#16161a' },
  { name: 'glass_chicken', id: 9000011, fr: 'Poulet de verre', en: 'Glass Chicken', lay: 'gscore:regolith_glass', amount: 1, coef: 1.5, era: 3, tier: 4, parents: ['sand_chicken', 'redstone_chicken'], primary: '#bfe6ee', secondary: '#6ea9b8' },
  { name: 'glow_chicken', id: 9000012, fr: 'Poulet lueur', en: 'Glow Chicken', lay: 'minecraft:glowstone_dust', amount: 1, coef: 1.5, era: 3, tier: 5, parents: ['redstone_chicken', 'coal_chicken'], primary: '#f2cf5a', secondary: '#b07f20' },

  // ---- Ère 4 : Magnétosphère
  { name: 'quartz_chicken', id: 9000013, fr: 'Poulet de quartz', en: 'Quartz Chicken', lay: 'ae2:certus_quartz_crystal', amount: 1, coef: 1.2, era: 4, tier: 5, parents: null, primary: '#cfe4f4', secondary: '#7fa6c8' },
  { name: 'silicon_chicken', id: 9000014, fr: 'Poulet de silicium', en: 'Silicon Chicken', lay: 'ae2:silicon', amount: 1, coef: 1.2, era: 4, tier: 5, parents: ['quartz_chicken', 'sand_chicken'], primary: '#8a8fa6', secondary: '#4a4e63' },
  { name: 'brass_chicken', id: 9000015, fr: 'Poulet de laiton', en: 'Brass Chicken', lay: 'create:brass_ingot', amount: 1, coef: 1.2, era: 4, tier: 5, parents: ['quartz_chicken', 'coal_chicken'], primary: '#d6a540', secondary: '#8b6a1d' },
  { name: 'osmium_chicken', id: 9000016, fr: "Poulet d'osmium", en: 'Osmium Chicken', lay: 'mekanism:ingot_osmium', amount: 1, coef: 1.3, era: 4, tier: 6, parents: ['coal_chicken', 'silicon_chicken'], primary: '#7f9fc4', secondary: '#3e5878' },
  { name: 'uranium_chicken', id: 9000017, fr: "Poulet d'uranium", en: 'Uranium Chicken', lay: 'mekanism:ingot_uranium', amount: 1, coef: 1.4, era: 4, tier: 6, parents: ['osmium_chicken', 'coal_chicken'], primary: '#7bbf3a', secondary: '#365f12' },
  { name: 'flux_chicken', id: 9000018, fr: 'Poulet à flux', en: 'Flux Chicken', lay: 'chickens:flux_egg', amount: 1, coef: 1.5, era: 4, tier: 5, parents: ['redstone_chicken', 'glow_chicken'], primary: '#e0513f', secondary: '#f6b24a' },
  { name: 'coil_chicken', id: 9000019, fr: 'Poulet à bobines', en: 'Coil Chicken', lay: 'gscore:magnetic_coil', amount: 1, coef: 1.5, era: 4, tier: 6, parents: ['osmium_chicken', 'redstone_chicken'], primary: '#b86a3a', secondary: '#5a3a24' },
  { name: 'ionic_chicken', id: 9000020, fr: 'Poulet ionique', en: 'Ionic Chicken', lay: 'gscore:ionic_processor', amount: 1, coef: 1.5, era: 4, tier: 7, parents: ['silicon_chicken', 'coil_chicken'], primary: '#47c6d9', secondary: '#1c6a84' },
  { name: 'resonance_chicken', id: 9000021, fr: 'Poulet de résonance', en: 'Resonance Chicken', lay: 'gscore:resonance_alloy', amount: 1, coef: 1.5, era: 4, tier: 6, parents: null, primary: '#9a5df0', secondary: '#3f1f86' },

  // ---- Ère 5 : Éveil
  { name: 'thorium_chicken', id: 9000022, fr: 'Poulet de thorium', en: 'Thorium Chicken', lay: 'nuclearcraft:thorium_ingot', amount: 1, coef: 1.5, era: 5, tier: 8, parents: ['uranium_chicken', 'clay_chicken'], primary: '#7a6f9e', secondary: '#3b3558' },
  { name: 'draconium_chicken', id: 9000023, fr: 'Poulet draconique', en: 'Draconic Chicken', lay: 'draconicevolution:draconium_ingot', amount: 1, coef: 1.5, era: 5, tier: 8, parents: null, primary: '#8b2fc4', secondary: '#3a0f5e' },
  { name: 'architect_chicken', id: 9000024, fr: "Poulet de l'Architecte", en: 'Architect Chicken', lay: 'gscore:architect_fragment', amount: 1, coef: 1.8, era: 5, tier: 8, parents: null, primary: '#e8d9a0', secondary: '#9c5f3c' },

  // ---- Ère 6 : Synthèse
  { name: 'supreme_chicken', id: 9000025, fr: 'Poulet suprême', en: 'Supreme Chicken', lay: 'mysticalagriculture:supremium_essence', amount: 1, coef: 2.0, era: 6, tier: 9, parents: null, primary: '#f4efe2', secondary: '#c9a84a' },
  { name: 'synthesis_chicken', id: 9000026, fr: 'Poulet de synthèse', en: 'Synthesis Chicken', lay: 'gscore:synthesis_core', amount: 1, coef: 2.0, era: 6, tier: 9, parents: null, primary: '#3de0b8', secondary: '#127a66' }
]

// Partagé avec les scripts serveur (verrou d'ère des naissances : server_scripts/systems/chickens_era_guard.js).
global.GS_CHICKENS = GS_CHICKENS

ChickensEvents.registry(event => {
  // 1. Tout ce que le mod apporte (dont les poulets de teinture et ceux de ressources de mods) est désactivé :
  //    seuls les poulets du pack existent. Un poulet désactivé ne pond rien, n'apparaît pas et sort des recettes.
  const mine = new Set(GS_CHICKENS.map(c => c.name))
  event.getNames().forEach(name => {
    if (!mine.has(name)) event.modify(name).enabled(false)
  })

  // 2. Les poulets d'Ysora.
  GS_CHICKENS.forEach(c => {
    const builder = event.create(c.name)
      .id(c.id)
      .displayName(c.fr)
      .layItem(c.lay, c.amount)
      .layCoefficient(c.coef)
      .tier(c.tier)
      .spawnType('NONE')
      .allowNaturalSpawn(false)
      .primaryColor(c.primary)
      .secondaryColor(c.secondary)
      .generatedTexture(false)
      .texturePath(`gscore:textures/entity/chickens/${c.name}.png`)
      .itemTexture(`gscore:textures/item/chickens/${c.name}.png`)
    if (c.parents) builder.parents(c.parents[0], c.parents[1])
  })
})

// Noms traduisibles : le registre du mod est final une fois les scripts de démarrage passés, on y remplace le nom brut par une clé.
// Le client lit la même clé dans sa langue ; le serveur n'envoie que le type du poulet.
StartupEvents.postInit(event => {
  const Registry = Java.loadClass('strhercules.chickens.ChickensRegistry')
  const Component = Java.loadClass('net.minecraft.network.chat.Component')
  GS_CHICKENS.forEach(c => {
    const item = Registry.getByEntityName(c.name)
    if (item === null) { console.error(`[GS-POULETS] poulet introuvable pour le nom : ${c.name}`); return }
    item.setDisplayName(Component.translatable(`entity.chickens.pack.${c.name}`))
  })
})
