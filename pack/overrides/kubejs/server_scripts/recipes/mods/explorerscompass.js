// Explorer's Compass et Nature's Compass (ère 4-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// Les deux boussoles trouvent des structures et des biomes : pas avant la Magnétosphère.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/explorerscompass/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Boussole de l'explorateur : un fragment décodé remplace une toile.
  redo('explorerscompass:explorers_compass', {"type": "crafting_shaped", "group": "tools", "pattern": ["@SW", "SCS", "WSW"], "key": {"W": {"item": "minecraft:cobweb"}, "S": {"item": "minecraft:cracked_stone_bricks"}, "C": {"item": "minecraft:compass"}, "@": {"item": "gscore:decoded_fragment"}}, "result": {"id": "explorerscompass:explorerscompass"}})
  // Boussole de la nature : un processeur ionique remplace un sapin.
  redo('naturescompass:natures_compass', {"type": "crafting_shaped", "group": "tools", "pattern": ["@LS", "LCL", "SLS"], "key": {"S": {"tag": "saplings"}, "L": {"tag": "logs"}, "C": {"item": "minecraft:compass"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "naturescompass:naturescompass"}})
})
