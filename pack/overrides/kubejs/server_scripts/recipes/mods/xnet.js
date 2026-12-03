// XNet (ère 3-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/xnet/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Contrôleur XNet : un circuit à lampes remplace un lingot d'or.
  redo('xnet:controller', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "minecraft:comparator"}, "F": {"item": "rftoolsbase:machine_frame"}, "I": {"item": "minecraft:repeater"}, "i": {"tag": "c:ingots/iron"}, "r": {"item": "minecraft:redstone"}, "@": {"item": "gscore:valve_circuit"}}, "pattern": ["ICI", "rFr", "i@i"], "result": {"count": 1, "id": "xnet:controller"}})
  // Routeur XNet : un circuit organique remplace un lingot de fer.
  redo('xnet:router', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "minecraft:comparator"}, "F": {"item": "rftoolsbase:machine_frame"}, "I": {"item": "minecraft:powered_rail"}, "i": {"tag": "c:ingots/iron"}, "o": {"tag": "c:ender_pearls"}, "r": {"item": "minecraft:redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["ICI", "rFr", "@oi"], "result": {"count": 1, "id": "xnet:router"}})
  // Routeur sans fil : un processeur ionique remplace une perle d'Ender.
  redo('xnet:wireless_router', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "minecraft:comparator"}, "F": {"item": "rftoolsbase:machine_frame"}, "o": {"tag": "c:ender_pearls"}, "r": {"item": "minecraft:redstone"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@Co", "rFr", "oro"], "result": {"count": 1, "id": "xnet:wireless_router"}})
  // Connecteur avancé : un circuit organique ajouté.
  redo('xnet:advanced_connector_blue', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "xnet:connector_blue"}, "d": {"item": "minecraft:diamond"}, "o": {"tag": "c:ender_pearls"}, "r": {"item": "minecraft:redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["Co", "dr", " @"], "result": {"count": 1, "id": "xnet:advanced_connector_blue"}})
  // Connecteur avancé : un circuit organique ajouté.
  redo('xnet:advanced_connector_green', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "xnet:connector_green"}, "d": {"item": "minecraft:diamond"}, "o": {"tag": "c:ender_pearls"}, "r": {"item": "minecraft:redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["Co", "dr", " @"], "result": {"count": 1, "id": "xnet:advanced_connector_green"}})
  // Connecteur avancé : un circuit organique ajouté.
  redo('xnet:advanced_connector_red', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "xnet:connector_red"}, "d": {"item": "minecraft:diamond"}, "o": {"tag": "c:ender_pearls"}, "r": {"item": "minecraft:redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["Co", "dr", " @"], "result": {"count": 1, "id": "xnet:advanced_connector_red"}})
  // Connecteur avancé : un circuit organique ajouté.
  redo('xnet:advanced_connector_yellow', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "xnet:connector_yellow"}, "d": {"item": "minecraft:diamond"}, "o": {"tag": "c:ender_pearls"}, "r": {"item": "minecraft:redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["Co", "dr", " @"], "result": {"count": 1, "id": "xnet:advanced_connector_yellow"}})
  // Connecteur avancé : un circuit organique ajouté.
  redo('xnet:advanced_connector_routing', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "xnet:connector_routing"}, "d": {"item": "minecraft:diamond"}, "o": {"tag": "c:ender_pearls"}, "r": {"item": "minecraft:redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["Co", "dr", " @"], "result": {"count": 1, "id": "xnet:advanced_connector_routing"}})
  // Amélioration de connecteur : un circuit organique ajouté.
  redo('xnet:connector_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"d": {"item": "minecraft:diamond"}, "o": {"tag": "c:ender_pearls"}, "p": {"item": "minecraft:paper"}, "r": {"item": "minecraft:redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["po", "dr", " @"], "result": {"count": 1, "id": "xnet:connector_upgrade"}})
})
