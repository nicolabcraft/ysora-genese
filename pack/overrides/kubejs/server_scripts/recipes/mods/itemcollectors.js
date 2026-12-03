// Item Collectors (ère 3-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/itemcollectors/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Collecteur basique : un circuit organique dans un coin vide.
  redo('itemcollectors:basic_collector', {"type": "minecraft:crafting_shaped", "pattern": ["@A ", " B ", "BBB"], "key": {"A": {"tag": "c:ender_pearls"}, "B": {"tag": "c:obsidians"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "itemcollectors:basic_collector"}})
  // Collecteur avancé : un processeur ionique dans un coin vide.
  redo('itemcollectors:advanced_collector', {"type": "minecraft:crafting_shaped", "pattern": ["@A ", " B ", "CCC"], "key": {"A": {"item": "minecraft:ender_eye"}, "B": {"item": "itemcollectors:basic_collector"}, "C": {"tag": "c:obsidians"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "itemcollectors:advanced_collector"}})
})
