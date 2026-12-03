// Sophisticated Storage (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// Les paliers or et diamant sont dans storage.js ; ici le contrôleur et les améliorations de masse.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/sophisticatedstorage/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Contrôleur de stockage : un circuit organique.
  redo('sophisticatedstorage:controller', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedstorage:controller"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"type": "sophisticatedstorage:base_tier_wooden_storage"}, "C": {"item": "minecraft:comparator"}, "P": {"tag": "minecraft:planks"}, "S": {"tag": "c:stones"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@CS", "PBP", "SCS"], "result": {"count": 1, "id": "sophisticatedstorage:controller"}})
  // Entrée sortie de stockage : un circuit organique.
  redo('sophisticatedstorage:storage_io', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedstorage:storage_io"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"type": "sophisticatedstorage:base_tier_wooden_storage"}, "G": {"tag": "c:ingots/gold"}, "P": {"tag": "minecraft:planks"}, "R": {"item": "minecraft:repeater"}, "S": {"tag": "c:stones"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@PS", "RBG", "SPS"], "result": {"count": 1, "id": "sophisticatedstorage:storage_io"}})
  // Amélioration de pile, palier 2 : un circuit organique.
  redo('sophisticatedstorage:stack_upgrade_tier_2', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedstorage:stack_upgrade_tier_2"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"tag": "c:storage_blocks/iron"}, "I": {"tag": "c:ingots/iron"}, "S": {"item": "sophisticatedstorage:stack_upgrade_tier_1"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@II", "ISI", "BIB"], "result": {"count": 1, "id": "sophisticatedstorage:stack_upgrade_tier_2"}})
  // Amélioration de pile, palier 3 : un processeur ionique.
  redo('sophisticatedstorage:stack_upgrade_tier_3', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedstorage:stack_upgrade_tier_3"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"tag": "c:storage_blocks/gold"}, "G": {"tag": "c:ingots/gold"}, "S": {"item": "sophisticatedstorage:stack_upgrade_tier_2"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@GG", "GSG", "BGB"], "result": {"count": 1, "id": "sophisticatedstorage:stack_upgrade_tier_3"}})
  // Amélioration de pile, palier 4 : un alliage de Résonance.
  redo('sophisticatedstorage:stack_upgrade_tier_4', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedstorage:stack_upgrade_tier_4"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"tag": "c:storage_blocks/diamond"}, "D": {"tag": "c:gems/diamond"}, "S": {"item": "sophisticatedstorage:stack_upgrade_tier_3"}, "@": {"item": "gscore:resonance_alloy"}}, "pattern": ["@DD", "DSD", "BDB"], "result": {"count": 1, "id": "sophisticatedstorage:stack_upgrade_tier_4"}})
  // Amélioration de pile oméga : un fragment décodé.
  redo('sophisticatedstorage:stack_upgrade_omega_tier', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedstorage:stack_upgrade_omega_tier"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"S": {"item": "sophisticatedstorage:stack_upgrade_tier_5"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@SS", "SSS", "SSS"], "result": {"count": 1, "id": "sophisticatedstorage:stack_upgrade_omega_tier"}})
})
