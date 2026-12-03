// Reliquary (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/reliquary/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Pistolet : un processeur ionique.
  redo('reliquary:handgun', {"neoforge:conditions": [{"type": "reliquary:handgun_enabled"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": {"item": "reliquary:grip_assembly"}, "I": {"tag": "c:ingots/iron"}, "M": {"item": "reliquary:hammer_assembly"}, "S": {"item": "reliquary:slime_pearl"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@IM", "ISI", "IGI"], "result": {"count": 1, "id": "reliquary:handgun"}})
  // Bâton d'Ender (téléportation) : un fragment décodé.
  redo('reliquary:ender_staff', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "reliquary:bat_wing"}, "E": {"item": "minecraft:ender_eye"}, "N": {"item": "reliquary:nebulous_heart"}, "S": {"item": "minecraft:stick"}, "V": {"type": "neoforge:components", "components": {"minecraft:attribute_modifiers": {"modifiers": []}, "minecraft:enchantments": {"levels": {}}, "minecraft:lore": [], "minecraft:max_stack_size": 64, "minecraft:rarity": "common", "minecraft:repair_cost": 0}, "items": "reliquary:void_tear", "strict": true}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@BE", "NVB", "SN "], "result": {"count": 1, "id": "reliquary:ender_staff"}})
  // Sceptre de mage de glace : une bobine magnétique.
  redo('reliquary:ice_magus_rod', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "c:gems/diamond"}, "F": {"item": "reliquary:frozen_core"}, "I": {"tag": "c:ingots/iron"}, "V": {"type": "neoforge:components", "components": {"minecraft:attribute_modifiers": {"modifiers": []}, "minecraft:enchantments": {"levels": {}}, "minecraft:lore": [], "minecraft:max_stack_size": 64, "minecraft:rarity": "common", "minecraft:repair_cost": 0}, "items": "reliquary:void_tear", "strict": true}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@DF", " VD", "I  "], "result": {"count": 1, "id": "reliquary:ice_magus_rod"}})
  // Sceptre de récolte : un circuit organique.
  redo('reliquary:harvest_rod', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"F": {"item": "reliquary:fertile_essence"}, "R": {"item": "minecraft:rose_bush"}, "S": {"item": "minecraft:stick"}, "T": {"type": "neoforge:components", "components": {"minecraft:attribute_modifiers": {"modifiers": []}, "minecraft:enchantments": {"levels": {}}, "minecraft:lore": [], "minecraft:max_stack_size": 64, "minecraft:rarity": "common", "minecraft:repair_cost": 0}, "items": "reliquary:void_tear", "strict": true}, "V": {"item": "minecraft:vine"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@RF", "VTR", "SV "], "result": {"count": 1, "id": "reliquary:harvest_rod"}})
  // Lanterne de paranoïa : un circuit organique.
  redo('reliquary:lantern_of_paranoia', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": {"tag": "c:glass_blocks"}, "I": {"tag": "c:ingots/iron"}, "M": {"item": "reliquary:molten_core"}, "S": {"item": "reliquary:slime_pearl"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["ISI", "GMG", "@I "], "result": {"count": 1, "id": "reliquary:lantern_of_paranoia"}})
  // Bâton glacial : une bobine magnétique ajoutée.
  redo('reliquary:glacial_staff', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "reliquary:ice_magus_rod"}, {"type": "neoforge:components", "components": {"minecraft:attribute_modifiers": {"modifiers": []}, "minecraft:enchantments": {"levels": {}}, "minecraft:lore": [], "minecraft:max_stack_size": 64, "minecraft:rarity": "common", "minecraft:repair_cost": 0}, "items": "reliquary:void_tear", "strict": true}, {"item": "reliquary:frozen_core"}, {"item": "reliquary:shears_of_winter"}, {"item": "gscore:magnetic_coil"}], "result": {"count": 1, "id": "reliquary:glacial_staff"}})
  // Autel d'alkahestrie : un circuit à lampes ajouté.
  redo('reliquary:alkahestry_altar', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"tag": "c:obsidians"}, {"item": "minecraft:redstone_lamp"}, {"item": "reliquary:nebulous_heart"}, {"item": "reliquary:catalyzing_gland"}, {"item": "gscore:valve_circuit"}], "result": {"count": 1, "id": "reliquary:alkahestry_altar"}})
})
