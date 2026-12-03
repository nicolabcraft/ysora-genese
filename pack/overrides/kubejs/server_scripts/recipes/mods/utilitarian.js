// Utilitarian (ère 3).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/utilitarian/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Bloc ange : un circuit organique dans un coin vide (poser des blocs en l'air).
  redo('utilitarian:angel_block', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"#": {"tag": "c:ingots/gold"}, "F": {"tag": "c:feathers"}, "O": {"tag": "c:obsidians"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@F ", "#O#", " F "], "result": {"count": 1, "id": "utilitarian:angel_block"}})
  // Bloc ange (variante tournée) : même circuit organique.
  redo('utilitarian:angel_block_rot', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"#": {"tag": "c:ingots/gold"}, "F": {"tag": "c:feathers"}, "O": {"tag": "c:obsidians"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@# ", "FOF", " # "], "result": {"count": 1, "id": "utilitarian:angel_block"}})
})
