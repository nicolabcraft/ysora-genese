// Entangled (ère 4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/entangled/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Bloc intriqué : une bobine magnétique remplace une perle d'Ender.
  redo('entangled:block', {"type": "minecraft:crafting_shaped", "pattern": ["A@A", "BCB", "ABA"], "key": {"A": {"tag": "c:ender_pearls"}, "B": {"tag": "c:obsidians"}, "C": {"tag": "c:chests/wooden"}, "@": {"item": "gscore:magnetic_coil"}}, "result": {"id": "entangled:block"}})
  // Objet intriqué : une bobine magnétique dans un coin vide.
  redo('entangled:item', {"type": "minecraft:crafting_shaped", "pattern": ["@AB", " CA", "C  "], "key": {"A": {"tag": "c:ender_pearls"}, "B": {"tag": "c:gems/diamond"}, "C": {"tag": "c:obsidians"}, "@": {"item": "gscore:magnetic_coil"}}, "result": {"id": "entangled:item"}})
})
