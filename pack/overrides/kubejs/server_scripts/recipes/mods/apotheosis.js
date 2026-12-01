// Refonte par mod : Apotheosis (ère 4-5).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/apotheosis/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Table d'augmentation : un alliage de Résonance dans la case vide.
  redo('apotheosis:augmenting_table', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "apotheosis", "key": {"E": {"item": "minecraft:enchanting_table"}, "G": {"item": "apotheosis:godforged_pearl"}, "N": {"item": "minecraft:nether_star"}, "P": {"item": "minecraft:polished_blackstone"}, "@": {"item": "galactic:resonance_alloy"}}, "pattern": ["@N ", "GEG", "PPP"], "result": {"count": 1, "id": "apotheosis:augmenting_table"}})
  // Table de reforge : un alliage de Résonance dans la case vide.
  redo('apotheosis:reforging_table', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "apotheosis", "key": {"A": {"item": "apotheosis:arcane_sands"}, "I": {"tag": "c:ingots/netherite"}, "N": {"item": "minecraft:nether_bricks"}, "S": {"item": "apotheosis:simple_reforging_table"}, "@": {"item": "galactic:resonance_alloy"}}, "pattern": ["@I ", "ASA", "NNN"], "result": {"count": 1, "id": "apotheosis:reforging_table"}})
})
