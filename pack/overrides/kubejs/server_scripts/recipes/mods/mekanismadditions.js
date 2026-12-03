// Mekanism Additions (ère 3-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/mekanismadditions/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Talkie-walkie : un circuit organique dans un coin vide.
  redo('mekanismadditions:walkie_talkie', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"tag": "c:circuits/basic"}, "O": {"tag": "c:ingots/osmium"}, "S": {"tag": "c:ingots/steel"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@ O", "SCS", " S "], "result": {"count": 1, "id": "mekanismadditions:walkie_talkie"}})
})
