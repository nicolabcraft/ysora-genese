// Pipez (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// Les tuyaux restent libres ; seules les améliorations de débit sont verrouillées.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/pipez/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Amélioration améliorée : un circuit organique.
  redo('pipez:improved_upgrade', {"type": "minecraft:crafting_shaped", "pattern": ["@RG", "RUR", "GRG"], "key": {"U": {"item": "pipez:basic_upgrade"}, "G": {"tag": "c:ingots/gold"}, "R": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "pipez:improved_upgrade", "count": 1}})
  // Amélioration avancée : un processeur ionique.
  redo('pipez:advanced_upgrade', {"type": "minecraft:crafting_shaped", "pattern": ["@RD", "RUR", "DRD"], "key": {"D": {"tag": "c:gems/diamond"}, "R": {"tag": "c:storage_blocks/redstone"}, "U": {"item": "pipez:improved_upgrade"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "pipez:advanced_upgrade", "count": 1}})
  // Amélioration ultime : un alliage de Résonance.
  redo('pipez:ultimate_upgrade', {"type": "minecraft:crafting_shaped", "pattern": ["@RN", "RUR", "NRN"], "key": {"N": {"tag": "c:ingots/netherite"}, "R": {"tag": "c:storage_blocks/redstone"}, "U": {"item": "pipez:advanced_upgrade"}, "@": {"item": "gscore:resonance_alloy"}}, "result": {"id": "pipez:ultimate_upgrade", "count": 1}})
})
