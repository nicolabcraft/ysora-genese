// LaserIO (ère 3-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/laserio/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Connecteur laser : un circuit organique.
  redo('laserio:laser_connector', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "laserio", "key": {"b": {"item": "laserio:logic_chip"}, "g": {"tag": "c:glass_blocks"}, "i": {"tag": "c:ingots/iron"}, "r": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@g ", "rbr", "iii"], "result": {"count": 1, "id": "laserio:laser_connector"}})
  // Connecteur laser avancé : un processeur ionique.
  redo('laserio:laser_connector_advanced', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "laserio", "key": {"b": {"item": "laserio:laser_connector"}, "d": {"tag": "c:gems/diamond"}, "e": {"tag": "c:ender_pearls"}, "i": {"tag": "c:ingots/gold"}, "r": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@de", "rbr", "iii"], "result": {"count": 1, "id": "laserio:laser_connector_advanced"}})
  // Carte de surcadençage : un processeur ionique.
  redo('laserio:overclocker_card', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "laserio", "key": {"g": {"tag": "c:ingots/gold"}, "p": {"item": "laserio:logic_chip"}, "r": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@g ", "rpr", "ggg"], "result": {"count": 1, "id": "laserio:overclocker_card"}})
  // Nœud de surcadençage : un processeur ionique.
  redo('laserio:overclocker_node', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "laserio", "key": {"g": {"tag": "c:gems/diamond"}, "p": {"item": "laserio:logic_chip"}, "r": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@g ", "rpr", "ggg"], "result": {"count": 1, "id": "laserio:overclocker_node"}})
  // Carte d'énergie : un circuit à lampes.
  redo('laserio:card_energy', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "laserio", "key": {"g": {"tag": "c:nuggets/gold"}, "l": {"tag": "c:storage_blocks/redstone"}, "p": {"item": "laserio:logic_chip"}, "q": {"tag": "c:gems/quartz"}, "r": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:valve_circuit"}}, "pattern": ["@lr", "qpq", "ggg"], "result": {"count": 1, "id": "laserio:card_energy"}})
})
