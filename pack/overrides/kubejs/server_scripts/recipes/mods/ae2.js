// Refonte par mod : Applied Energistics 2 (ère 4).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/ae2/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Inscripteur : une plaque de coque dans la case vide. Il sert aux processeurs, donc il reste atteignable dès l'ère 2.
  redo('ae2:network/blocks/inscribers', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"tag": "c:ingots/iron"}, "b": {"item": "minecraft:piston"}, "c": {"tag": "c:ingots/copper"}, "@": {"item": "galactic:hull_plate"}}, "pattern": ["aba", "c@a", "aba"], "result": {"count": 1, "id": "ae2:inscriber"}})
  // Assembleur moléculaire : un processeur ionique remplace un lingot de fer.
  redo('ae2:network/crafting/molecular_assembler', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"tag": "c:ingots/iron"}, "b": {"item": "ae2:quartz_glass"}, "c": {"item": "ae2:annihilation_core"}, "d": {"item": "minecraft:crafting_table"}, "e": {"item": "ae2:formation_core"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["@ba", "cde", "aba"], "result": {"count": 1, "id": "ae2:molecular_assembler"}})
  // Port d'E/S spatial : un fragment décodé remplace un lingot de fer.
  redo('ae2:network/blocks/spatial_io_port', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"tag": "c:glass_blocks/cheap"}, "b": {"item": "ae2:fluix_glass_cable"}, "c": {"item": "ae2:io_port"}, "d": {"tag": "c:ingots/iron"}, "e": {"item": "ae2:engineering_processor"}, "@": {"item": "galactic:decoded_fragment"}}, "pattern": ["aaa", "bcb", "@ed"], "result": {"count": 1, "id": "ae2:spatial_io_port"}})
})
