// Refonte par mod : PneumaticCraft: Repressurized (ère 2).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/pneumaticcraft/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Compresseur d'air : une plaque de coque dans la case vide.
  redo('pneumaticcraft:air_compressor', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"F": {"item": "minecraft:furnace"}, "I": {"tag": "pneumaticcraft:reinforced_stone_bricks"}, "T": {"item": "pneumaticcraft:pressure_tube"}, "@": {"item": "galactic:hull_plate"}}, "pattern": ["III", "I@T", "IFI"], "result": {"count": 1, "id": "pneumaticcraft:air_compressor"}})
  // Raffinerie : une cellule de pression remplace une des deux poudres de redstone.
  redo('pneumaticcraft:refinery', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"R": {"tag": "c:dusts/redstone"}, "S": {"item": "pneumaticcraft:reinforced_stone_slab"}, "T": {"type": "neoforge:components", "components": {"minecraft:attribute_modifiers": {"modifiers": []}, "minecraft:enchantments": {"levels": {}}, "minecraft:lore": [], "minecraft:max_stack_size": 64, "minecraft:rarity": "common", "minecraft:repair_cost": 0}, "items": "pneumaticcraft:small_tank", "strict": true}, "@": {"item": "galactic:pressure_cell"}}, "pattern": ["SSS", "@TR", "SSS"], "result": {"count": 1, "id": "pneumaticcraft:refinery"}})
  // Contrôleur d'assemblage (imprimante de circuits et ligne d'assemblage) : une cellule de pression dans la case vide.
  redo('pneumaticcraft:assembly_controller', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "pneumaticcraft:printed_circuit_board"}, "I": {"tag": "c:ingots/compressed_iron"}, "T": {"item": "pneumaticcraft:pressure_tube"}, "@": {"item": "galactic:pressure_cell"}}, "pattern": ["@B ", "TBB", "III"], "result": {"count": 1, "id": "pneumaticcraft:assembly_controller"}})
  // Drone (et donc contrôleur programmable) : un processeur ionique dans un coin vide.
  redo('pneumaticcraft:drone', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "pneumaticcraft:turbine_rotor"}, "P": {"item": "pneumaticcraft:printed_circuit_board"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["@B ", "BPB", " B "], "result": {"count": 1, "id": "pneumaticcraft:drone"}})
})
