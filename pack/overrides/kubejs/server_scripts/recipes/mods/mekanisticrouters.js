// Mekanistic Routers (ère 3-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/mekanisticrouters/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Module chimique 1 : un circuit organique dans un coin vide.
  redo('mekanisticrouters:chemical_module_mk1', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": {"tag": "c:glass_blocks/cheap"}, "M": {"item": "modularrouters:blank_module"}, "O": {"tag": "c:ingots/osmium"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@O ", "GMG", " O "], "result": {"count": 1, "id": "mekanisticrouters:chemical_module_mk1"}})
  // Amélioration chimique : un circuit organique dans un coin vide.
  redo('mekanisticrouters:chemical_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": {"tag": "c:glass_blocks/cheap"}, "M": {"item": "modularrouters:blank_upgrade"}, "O": {"tag": "c:ingots/osmium"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@O ", "GMG", " O "], "result": {"count": 1, "id": "mekanisticrouters:chemical_upgrade"}})
  // Module chimique 2 : un processeur ionique ajouté.
  redo('mekanisticrouters:chemical_module_mk2', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "mekanisticrouters:chemical_module_mk1"}, {"item": "minecraft:prismarine_shard"}, {"item": "gscore:ionic_processor"}], "result": {"count": 1, "id": "mekanisticrouters:chemical_module_mk2"}})
  // Module chimique 2 (par quatre) : un processeur ionique ajouté.
  redo('mekanisticrouters:chemical_module_mk2_x4', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "mekanisticrouters:chemical_module_mk1"}, {"item": "mekanisticrouters:chemical_module_mk1"}, {"item": "mekanisticrouters:chemical_module_mk1"}, {"item": "mekanisticrouters:chemical_module_mk1"}, {"item": "minecraft:prismarine_shard"}, {"item": "gscore:ionic_processor"}], "result": {"count": 4, "id": "mekanisticrouters:chemical_module_mk2"}})
  // Module de recharge chimique : un processeur ionique dans un coin vide.
  redo('mekanisticrouters:chemical_refill_module', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"H": {"item": "minecraft:diamond_helmet"}, "M": {"item": "mekanisticrouters:chemical_module_mk2"}, "S": {"item": "minecraft:wither_skeleton_skull"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["H ", "M@", "S "], "result": {"count": 1, "id": "mekanisticrouters:chemical_refill_module"}})
})
