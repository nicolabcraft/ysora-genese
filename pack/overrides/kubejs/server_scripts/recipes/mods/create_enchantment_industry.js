// Create Enchantment Industry (ère 3-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/create_enchantment_industry/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Infuseur d'expérience : un circuit organique dans un coin vide.
  redo('create_enchantment_industry:crafting/infuser', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "apothic_enchanting"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"-": {"item": "create:brass_sheet"}, "=": {"item": "create:nixie_tube"}, "o": {"item": "create:spout"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@- ", " o ", "==="], "result": {"count": 1, "id": "create_enchantment_industry:infuser"}})
  // Imprimante d'enchantements : un circuit organique dans un coin vide.
  redo('create_enchantment_industry:crafting/printer', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"-": {"tag": "c:plates/brass"}, "=": {"tag": "c:storage_blocks/iron"}, "o": {"item": "create:spout"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["- ", "o@", "= "], "result": {"count": 1, "id": "create_enchantment_industry:printer"}})
  // Tailleur de gemmes (Apotheosis) : un processeur ionique remplace un lingot de laiton.
  redo('create_enchantment_industry:crafting/gem_cutter', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "apotheosis"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"S": {"item": "apotheosis:gem_dust"}, "o": {"item": "create:brass_ingot"}, "x": {"item": "minecraft:amethyst_shard"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["xxx", "@So", "xxx"], "result": {"count": 1, "id": "create_enchantment_industry:gem_cutter"}})
  // Sac tissé d'Ender : un processeur ionique remplace un cadre de laiton.
  redo('create_enchantment_industry:crafting/ender_woven_bag', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "apothic_enchanting"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"-": {"item": "create:brass_casing"}, "o": {"item": "apothic_enchanting:ender_lead"}, "x": {"item": "create:rose_quartz_lamp"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["oxo", "o@o", "o-o"], "result": {"count": 1, "id": "create_enchantment_industry:ender_woven_bag"}})
})
