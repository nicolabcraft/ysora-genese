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

  // Machines compactes (R1 P1-7). Les recettes des machines vivent dans le datapack optionnel basic_templates du mod,
  // non activé : aucune machine ne se fabriquait. On reprend ces recettes et leurs gabarits de pièce (données
  // kubejs/data/compactmachines/compactmachines/room_templates), sans les gabarits farming et soaryn. Les deux
  // modules ci-dessus portent déjà un processeur ionique (ère 4) ; chaque machine en ajoute un au mur du haut,
  // et la colossale (netherite) un fragment décodé (ère 5).
  const gs = (id, recipe) => event.custom(recipe).id('gscore:mods/compactmachines/' + id)
  // Machine compacte minuscule : un processeur ionique remplace le mur du haut.
  gs('new_machine_tiny', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"item": "compactmachines:enlarging_module"}, "P": {"tag": "c:ingots/copper"}, "S": {"item": "compactmachines:shrinking_module"}, "W": {"item": "compactmachines:wall"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["W@W", "EPS", "WWW"], "result": {"count": 1, "id": "compactmachines:new_machine", "components": {"compactmachines:machine_color": "#C95B13", "compactmachines:room_template": "compactmachines:tiny"}}})
  // Machine compacte petite : un processeur ionique remplace le mur du haut.
  gs('new_machine_small', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"item": "compactmachines:enlarging_module"}, "P": {"tag": "c:ingots/iron"}, "S": {"item": "compactmachines:shrinking_module"}, "W": {"item": "compactmachines:wall"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["W@W", "EPS", "WWW"], "result": {"count": 1, "id": "compactmachines:new_machine", "components": {"compactmachines:machine_color": "#D4D2D2", "compactmachines:room_template": "compactmachines:small"}}})
  // Machine compacte normale : un processeur ionique remplace le mur du haut.
  gs('new_machine_normal', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"item": "compactmachines:enlarging_module"}, "P": {"tag": "c:ingots/gold"}, "S": {"item": "compactmachines:shrinking_module"}, "W": {"item": "compactmachines:wall"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["W@W", "EPS", "WWW"], "result": {"count": 1, "id": "compactmachines:new_machine", "components": {"compactmachines:machine_color": "#FBF236", "compactmachines:room_template": "compactmachines:normal"}}})
  // Machine compacte grande : un processeur ionique remplace le mur du haut.
  gs('new_machine_large', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"item": "compactmachines:enlarging_module"}, "P": {"tag": "c:gems/diamond"}, "S": {"item": "compactmachines:shrinking_module"}, "W": {"item": "compactmachines:wall"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["W@W", "EPS", "WWW"], "result": {"count": 1, "id": "compactmachines:new_machine", "components": {"compactmachines:machine_color": "#211B2E", "compactmachines:room_template": "compactmachines:large"}}})
  // Machine compacte géante : un processeur ionique remplace le mur du haut.
  gs('new_machine_giant', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"item": "compactmachines:enlarging_module"}, "P": {"tag": "c:obsidians"}, "S": {"item": "compactmachines:shrinking_module"}, "W": {"item": "compactmachines:wall"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["W@W", "EPS", "WWW"], "result": {"count": 1, "id": "compactmachines:new_machine", "components": {"compactmachines:machine_color": "#43D6CD", "compactmachines:room_template": "compactmachines:giant"}}})
  // Machine compacte colossale : un fragment décodé remplace le mur du haut.
  gs('new_machine_colossal', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"item": "compactmachines:enlarging_module"}, "P": {"tag": "c:ingots/netherite"}, "S": {"item": "compactmachines:shrinking_module"}, "W": {"item": "compactmachines:wall"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["W@W", "EPS", "WWW"], "result": {"count": 1, "id": "compactmachines:new_machine", "components": {"compactmachines:machine_color": "#423F42", "compactmachines:room_template": "compactmachines:colossal"}}})
})
