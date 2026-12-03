// Sophisticated Backpacks (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// Les paliers or et diamant sont dans storage.js ; ici les améliorations de pile (stockage de masse) et d'inception.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/sophisticatedbackpacks/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Amélioration de pile, palier 2 : un circuit organique.
  redo('sophisticatedbackpacks:stack_upgrade_tier_2', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedbackpacks:stack_upgrade_tier_2"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": {"tag": "c:storage_blocks/gold"}, "S": {"item": "sophisticatedbackpacks:stack_upgrade_tier_1"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@GG", "GSG", "GGG"], "result": {"count": 1, "id": "sophisticatedbackpacks:stack_upgrade_tier_2"}})
  // Amélioration de pile, palier 3 : un processeur ionique.
  redo('sophisticatedbackpacks:stack_upgrade_tier_3', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedbackpacks:stack_upgrade_tier_3"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "c:storage_blocks/diamond"}, "S": {"item": "sophisticatedbackpacks:stack_upgrade_tier_2"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@DD", "DSD", "DDD"], "result": {"count": 1, "id": "sophisticatedbackpacks:stack_upgrade_tier_3"}})
  // Amélioration de pile, palier 4 : un alliage de Résonance.
  redo('sophisticatedbackpacks:stack_upgrade_tier_4', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedbackpacks:stack_upgrade_tier_4"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"N": {"tag": "c:storage_blocks/netherite"}, "S": {"item": "sophisticatedbackpacks:stack_upgrade_tier_3"}, "@": {"item": "gscore:resonance_alloy"}}, "pattern": ["@NN", "NSN", "NNN"], "result": {"count": 1, "id": "sophisticatedbackpacks:stack_upgrade_tier_4"}})
  // Amélioration de pile oméga : un fragment décodé.
  redo('sophisticatedbackpacks:stack_upgrade_omega_tier', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedbackpacks:stack_upgrade_omega_tier"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"S": {"item": "sophisticatedbackpacks:stack_upgrade_tier_4"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@SS", "SSS", "SSS"], "result": {"count": 1, "id": "sophisticatedbackpacks:stack_upgrade_omega_tier"}})
  // Amélioration d'inception : un processeur ionique.
  redo('sophisticatedbackpacks:inception_upgrade', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedbackpacks:inception_upgrade"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "sophisticatedbackpacks:upgrade_base"}, "D": {"tag": "c:gems/diamond"}, "E": {"item": "minecraft:ender_eye"}, "S": {"tag": "c:nether_stars"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@SE", "DBD", "EDE"], "result": {"count": 1, "id": "sophisticatedbackpacks:inception_upgrade"}})
  // Amélioration éternelle : un circuit organique.
  redo('sophisticatedbackpacks:everlasting_upgrade', {"neoforge:conditions": [{"type": "sophisticatedcore:item_enabled", "itemRegistryName": "sophisticatedbackpacks:everlasting_upgrade"}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "sophisticatedbackpacks:upgrade_base"}, "C": {"item": "minecraft:end_crystal"}, "S": {"tag": "c:nether_stars"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@SC", "SBS", "CSC"], "result": {"count": 1, "id": "sophisticatedbackpacks:everlasting_upgrade"}})
})
