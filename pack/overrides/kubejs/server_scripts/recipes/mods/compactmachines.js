// Compact Machines (ère 4-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/compactmachines/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Module de rétrécissement : un processeur ionique remplace un bouton de pierre.
  redo('compactmachines:shrinking_module', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "minecraft:stone_button"}, "E": {"item": "minecraft:ender_eye"}, "L": {"item": "minecraft:light_weighted_pressure_plate"}, "P": {"item": "minecraft:sticky_piston"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@PB", "BEB", "BLB"], "result": {"count": 1, "id": "compactmachines:shrinking_module"}})
  // Module d'agrandissement : un processeur ionique remplace un bouton de pierre.
  redo('compactmachines:enlarging_module', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "minecraft:stone_button"}, "E": {"item": "minecraft:ender_eye"}, "L": {"item": "minecraft:light_weighted_pressure_plate"}, "P": {"item": "minecraft:piston"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@PB", "BEB", "BLB"], "result": {"count": 1, "id": "compactmachines:enlarging_module"}})
  // Dispositif de rétrécissement personnel : un fragment décodé remplace une pépite de fer.
  redo('compactmachines:personal_shrinking_device', {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {"1": {"tag": "c:nuggets/iron"}, "2": {"tag": "c:glass_panes"}, "3": {"item": "compactmachines:enlarging_module"}, "4": {"item": "minecraft:ender_eye"}, "5": {"item": "compactmachines:shrinking_module"}, "6": {"tag": "c:ingots/iron"}, "7": {"tag": "c:ingots/copper"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@21", "345", "676"], "result": {"count": 1, "id": "compactmachines:personal_shrinking_device"}})
})
