// Functional Storage (ère 3-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// Les paliers or et diamant sont dans storage.js ; ici le contrôleur, l'Ender et les compacteurs.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/functionalstorage/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Tiroir d'Ender : un processeur ionique.
  redo('functionalstorage:ender_drawer', {"neoforge:conditions": [{"type": "neoforge:item_exists", "item": "functionalstorage:ender_drawer"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"tag": "c:chests/ender"}, "L": {"type": "functionalstorage:tag_without_component", "tag": "functionalstorage:drawer"}, "P": {"tag": "minecraft:planks"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@PP", "LCL", "PPP"], "result": {"count": 1, "id": "functionalstorage:ender_drawer"}})
  // Contrôleur de stockage : un circuit organique.
  redo('functionalstorage:storage_controller', {"neoforge:conditions": [{"type": "neoforge:item_exists", "item": "functionalstorage:storage_controller"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "minecraft:quartz_block"}, "C": {"type": "functionalstorage:tag_without_component", "tag": "functionalstorage:drawer"}, "D": {"item": "minecraft:comparator"}, "I": {"tag": "c:stones"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@BI", "CDC", "IBI"], "result": {"count": 1, "id": "functionalstorage:storage_controller"}})
  // Tiroir compacteur : un circuit organique.
  redo('functionalstorage:compacting_drawer', {"neoforge:conditions": [{"type": "neoforge:item_exists", "item": "functionalstorage:compacting_drawer"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"type": "functionalstorage:tag_without_component", "tag": "functionalstorage:drawer"}, "I": {"tag": "c:ingots/iron"}, "P": {"item": "minecraft:piston"}, "S": {"tag": "c:stones"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@SS", "PDP", "SIS"], "result": {"count": 1, "id": "functionalstorage:compacting_drawer"}})
  // Extension de contrôleur : un circuit organique.
  redo('functionalstorage:controller_extension', {"neoforge:conditions": [{"type": "neoforge:item_exists", "item": "functionalstorage:controller_extension"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "minecraft:quartz_block"}, "C": {"type": "functionalstorage:tag_without_component", "tag": "functionalstorage:drawer"}, "D": {"item": "minecraft:repeater"}, "I": {"tag": "c:stones"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@BI", "CDC", "IBI"], "result": {"count": 1, "id": "functionalstorage:controller_extension"}})
  // Amélioration du vide : un circuit à lampes.
  redo('functionalstorage:void_upgrade', {"neoforge:conditions": [{"type": "neoforge:item_exists", "item": "functionalstorage:void_upgrade"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"type": "functionalstorage:tag_without_component", "tag": "functionalstorage:drawer"}, "I": {"tag": "c:obsidians"}, "@": {"item": "gscore:valve_circuit"}}, "pattern": ["@II", "IDI", "III"], "result": {"count": 1, "id": "functionalstorage:void_upgrade"}})
  // Amélioration génératrice d'eau : une cellule de pression (l'eau reste rare à Ysora).
  redo('functionalstorage:water_generator_upgrade', {"neoforge:conditions": [{"type": "neoforge:item_exists", "item": "functionalstorage:water_generator_upgrade"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "minecraft:water_bucket"}, "D": {"item": "minecraft:bucket"}, "I": {"tag": "c:stones"}, "@": {"item": "gscore:pressure_cell"}}, "pattern": ["@BI", "IDI", "IBI"], "result": {"count": 1, "id": "functionalstorage:water_generator_upgrade"}})
})
