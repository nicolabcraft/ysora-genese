// Iron Jetpacks (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// Les jetpacks sont des recettes dynamiques construites avec une bobine : on verrouille les bobines, donc le vol.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/ironjetpacks/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Bobine basique : un circuit organique, pas de vol avant la Biosphère.
  redo('ironjetpacks:basic_coil', {"type": "minecraft:crafting_shaped", "pattern": ["@DR", "DSD", "RD "], "key": {"R": {"tag": "c:dusts/redstone"}, "D": {"tag": "c:ingots/iron"}, "S": {"tag": "c:rods/wooden"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "ironjetpacks:basic_coil"}})
  // Bobine avancée : une bobine magnétique, jetpacks avancés en Magnétosphère.
  redo('ironjetpacks:advanced_coil', {"type": "minecraft:crafting_shaped", "pattern": ["@DR", "DSD", "RD "], "key": {"R": {"tag": "c:dusts/redstone"}, "D": {"tag": "c:ingots/gold"}, "S": {"tag": "c:rods/wooden"}, "@": {"item": "gscore:magnetic_coil"}}, "result": {"id": "ironjetpacks:advanced_coil"}})
  // Bobine d'élite : un alliage de Résonance.
  redo('ironjetpacks:elite_coil', {"type": "minecraft:crafting_shaped", "pattern": ["@DR", "DSD", "RD "], "key": {"R": {"tag": "c:dusts/redstone"}, "D": {"tag": "c:gems/diamond"}, "S": {"tag": "c:rods/wooden"}, "@": {"item": "gscore:resonance_alloy"}}, "result": {"id": "ironjetpacks:elite_coil"}})
  // Bobine ultime : un fragment décodé.
  redo('ironjetpacks:ultimate_coil', {"type": "minecraft:crafting_shaped", "pattern": ["@DR", "DSD", "RD "], "key": {"R": {"tag": "c:dusts/redstone"}, "D": {"tag": "c:gems/emerald"}, "S": {"tag": "c:rods/wooden"}, "@": {"item": "gscore:decoded_fragment"}}, "result": {"id": "ironjetpacks:ultimate_coil"}})
})
