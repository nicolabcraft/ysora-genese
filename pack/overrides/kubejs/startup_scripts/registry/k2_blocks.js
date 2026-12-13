// Blocs propres du lot K2. Fichier séparé de blocks.js pour ne pas mêler les ajouts.
// Noms : assets/gscore_k2/lang (clé block.gscore.<id>). Textures : assets/gscore/textures/block/<id>.png (16x16).
// Les modèles des trophées sont dans assets/gscore/models/block/trophy_<nom>.json (socle, tige, coupe).

StartupEvents.registry('block', event => {
  // K2-07 : trophées décoratifs. Aucun ne sert de recette : ils marquent une victoire.
  const TROPHEES = [
    // un par palier d'ère (récompense de quête)
    'naufrage', 'atmosphere', 'hydrosphere', 'biosphere', 'magnetosphere', 'eveil', 'synthese',
    // un par grande œuvre (récompense de quête)
    'cuve', 'moulin', 'mine', 'arche', 'centrale', 'archive', 'reacteur',
    // boss : Gardien du Cratère (butin garanti) et six boss de Cataclysm (fabrication avec leur âme)
    'crater_guardian', 'ignis', 'monstrosity', 'maledictus', 'ender_guardian', 'harbinger', 'ancient_remnant'
  ]
  for (const nom of TROPHEES) {
    event.create(`gscore:trophy_${nom}`)
      .model(`gscore:block/trophy_${nom}`)
      .soundType('metal')
      .hardness(1.5)
      .resistance(6.0)
      .notSolid()
      .defaultCutout()
      .box(3, 0, 3, 13, 13, 13, true)
      .tagBlock('minecraft:mineable/pickaxe')
  }

  // K2-10 : famille de l'alliage de Résonance (ère 4). Pépite dans k2_items.js, recettes dans recipes/k2_familles.js.
  event.create('gscore:resonance_alloy_block')
    .soundType('metal')
    .hardness(4.0)
    .resistance(8.0)
    .requiresTool(true)
    .tagBlock('minecraft:mineable/pickaxe')
    .tagBlock('minecraft:needs_stone_tool')
})
