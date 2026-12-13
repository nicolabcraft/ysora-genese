// Blocs propres du lot K2. Fichier séparé de blocks.js pour ne pas mêler les ajouts.
// Noms : assets/gscore_k2/lang (clé block.gscore.<id>). Textures : assets/gscore/textures/block/<id>.png (16x16).
// Les trophées (K2-07) ne sont plus des blocs KubeJS : ce sont des trophées Trofers (data/gscore/trofers/trophies/).

StartupEvents.registry('block', event => {
  // K2-10 : famille de l'alliage de Résonance (ère 4). Pépite dans k2_items.js, recettes dans recipes/k2_familles.js.
  event.create('gscore:resonance_alloy_block')
    .soundType('metal')
    .hardness(4.0)
    .resistance(8.0)
    .requiresTool(true)
    .tagBlock('minecraft:mineable/pickaxe')
    .tagBlock('minecraft:needs_stone_tool')
})
