// Advanced Peripherals (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/advancedperipherals/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Pont ME : un processeur ionique remplace un bloc de Fluix.
  redo('advancedperipherals:me_bridge', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "ae2"}], "type": "minecraft:crafting_shaped", "category": "redstone", "key": {"A": {"item": "advancedperipherals:peripheral_casing"}, "F": {"item": "ae2:fluix_block"}, "I": {"item": "ae2:interface"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@IF", "IAI", "FIF"], "result": {"count": 1, "id": "advancedperipherals:me_bridge"}})
  // Contrôleur de chunks : une bobine magnétique remplace un lingot de fer.
  redo('advancedperipherals:chunk_controller', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"A": {"item": "minecraft:ender_eye"}, "I": {"tag": "c:ingots/iron"}, "R": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@RI", "RAR", "IRI"], "result": {"count": 1, "id": "advancedperipherals:chunk_controller"}})
  // Scanner géologique : un processeur ionique remplace un bloc de redstone (trouve les minerais).
  redo('advancedperipherals:geo_scanner', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"C": {"item": "advancedperipherals:peripheral_casing"}, "D": {"tag": "c:gems/diamond"}, "M": {"item": "computercraft:wired_modem_full"}, "O": {"item": "minecraft:observer"}, "R": {"tag": "c:storage_blocks/redstone"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["DMD", "DCD", "@OR"], "result": {"count": 1, "id": "advancedperipherals:geo_scanner"}})
  // Gestionnaire d'inventaire : un circuit organique remplace un lingot de fer.
  redo('advancedperipherals:inventory_manager', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"A": {"item": "advancedperipherals:peripheral_casing"}, "C": {"tag": "c:chests"}, "I": {"tag": "c:ingots/iron"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@CI", "CAC", "ICI"], "result": {"count": 1, "id": "advancedperipherals:inventory_manager"}})
  // Stockage NBT : un circuit organique remplace un bloc de redstone.
  redo('advancedperipherals:nbt_storage', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"A": {"item": "advancedperipherals:peripheral_casing"}, "C": {"tag": "c:chests"}, "I": {"tag": "c:ingots/iron"}, "R": {"tag": "c:storage_blocks/redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["ICI", "CAC", "@CR"], "result": {"count": 1, "id": "advancedperipherals:nbt_storage"}})
  // Noyau d'automate faible : un circuit organique remplace un bloc de redstone.
  redo('advancedperipherals:weak_automata_core', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"A": {"item": "advancedperipherals:peripheral_casing"}, "D": {"tag": "c:gems/diamond"}, "L": {"type": "neoforge:components", "components": {"minecraft:potion_contents": {"potion": "minecraft:long_regeneration"}}, "items": "minecraft:potion"}, "R": {"tag": "c:storage_blocks/redstone"}, "S": {"item": "minecraft:soul_lantern"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@AR", "DSD", "RLR"], "result": {"count": 1, "id": "advancedperipherals:weak_automata_core"}})
  // Disque 16M : une bobine magnétique remplace de la poudre de glowstone.
  redo('advancedperipherals:ae_disk_cell_16m', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "ae2"}], "type": "minecraft:crafting_shaped", "category": "redstone", "key": {"D": {"item": "advancedperipherals:ae_disk_cell_4m"}, "G": {"item": "ae2:quartz_glass"}, "P": {"item": "ae2:calculation_processor"}, "R": {"tag": "c:dusts/glowstone"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@PR", "DGD", "RDR"], "result": {"count": 1, "id": "advancedperipherals:ae_disk_cell_16m"}})
  // Disque 64M : un alliage de Résonance remplace de la poudre de glowstone.
  redo('advancedperipherals:ae_disk_cell_64m', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "ae2"}], "type": "minecraft:crafting_shaped", "category": "redstone", "key": {"D": {"item": "advancedperipherals:ae_disk_cell_16m"}, "G": {"item": "ae2:quartz_glass"}, "P": {"item": "ae2:calculation_processor"}, "R": {"tag": "c:dusts/glowstone"}, "@": {"item": "gscore:resonance_alloy"}}, "pattern": ["@PR", "DGD", "RDR"], "result": {"count": 1, "id": "advancedperipherals:ae_disk_cell_64m"}})
  // Disque 256M : un fragment décodé remplace de la poussière du ciel.
  redo('advancedperipherals:ae_disk_cell_256m', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "ae2"}], "type": "minecraft:crafting_shaped", "category": "redstone", "key": {"D": {"item": "advancedperipherals:ae_disk_cell_64m"}, "G": {"item": "ae2:quartz_glass"}, "P": {"item": "ae2:calculation_processor"}, "R": {"item": "ae2:sky_dust"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@PR", "DGD", "RDR"], "result": {"count": 1, "id": "advancedperipherals:ae_disk_cell_256m"}})
})
