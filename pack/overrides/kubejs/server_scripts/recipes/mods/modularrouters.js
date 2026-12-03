// Modular Routers (ère 2-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/modularrouters/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Routeur modulaire : un circuit à lampes remplace un lingot de fer.
  redo('modularrouters:modular_router', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "minecraft:iron_bars"}, "I": {"tag": "c:ingots/iron"}, "M": {"item": "modularrouters:blank_module"}, "@": {"item": "gscore:valve_circuit"}}, "pattern": ["@BI", "BMB", "IBI"], "result": {"count": 4, "id": "modularrouters:modular_router"}})
  // Module d'envoi 2 : un circuit organique ajouté.
  redo('modularrouters:sender_module_2', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "modularrouters:sender_module_1"}, {"tag": "c:ender_pearls"}, {"item": "gscore:organic_circuit"}], "result": {"count": 1, "id": "modularrouters:sender_module_2"}})
  // Module d'envoi 2 (par quatre) : un circuit organique ajouté.
  redo('modularrouters:sender_module_2_x4', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "modularrouters:sender_module_1"}, {"item": "modularrouters:sender_module_1"}, {"item": "modularrouters:sender_module_1"}, {"item": "modularrouters:sender_module_1"}, {"tag": "c:ender_pearls"}, {"item": "gscore:organic_circuit"}], "result": {"count": 4, "id": "modularrouters:sender_module_2"}})
  // Module d'envoi 3 (entre dimensions) : un processeur ionique ajouté.
  redo('modularrouters:sender_module_3', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "modularrouters:sender_module_2"}, {"item": "minecraft:end_stone"}, {"item": "minecraft:ender_chest"}, {"item": "gscore:ionic_processor"}], "result": {"count": 1, "id": "modularrouters:sender_module_3"}})
  // Module de collecte 2 : un circuit organique ajouté.
  redo('modularrouters:puller_module_2', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "modularrouters:puller_module_1"}, {"tag": "c:ender_pearls"}, {"item": "gscore:organic_circuit"}], "result": {"count": 1, "id": "modularrouters:puller_module_2"}})
  // Module de collecte 2 (par quatre) : un circuit organique ajouté.
  redo('modularrouters:puller_module_2_x4', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "modularrouters:puller_module_1"}, {"item": "modularrouters:puller_module_1"}, {"item": "modularrouters:puller_module_1"}, {"item": "modularrouters:puller_module_1"}, {"tag": "c:ender_pearls"}, {"item": "gscore:organic_circuit"}], "result": {"count": 4, "id": "modularrouters:puller_module_2"}})
  // Module aspirateur : un circuit à lampes ajouté.
  redo('modularrouters:vacuum_module', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "modularrouters:blank_module"}, {"item": "minecraft:hopper"}, {"item": "minecraft:ender_eye"}, {"item": "gscore:valve_circuit"}], "result": {"count": 1, "id": "modularrouters:vacuum_module"}})
  // Module joueur : un processeur ionique dans un coin vide.
  redo('modularrouters:player_module', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "minecraft:diamond_chestplate"}, "H": {"item": "minecraft:diamond_helmet"}, "P": {"item": "modularrouters:puller_module_2"}, "S": {"item": "modularrouters:sender_module_3"}, "Z": {"item": "minecraft:wither_skeleton_skull"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@H ", "SZP", " C "], "result": {"count": 1, "id": "modularrouters:player_module"}})
})
