// Applied Cooking (ère 4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/appliedcooking/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Station de cuisine ME : un processeur ionique remplace un câble de verre Fluix.
  redo('appliedcooking:kitchen_station', {"type": "minecraft:crafting_shaped", "pattern": ["abc", "@ed", "gfh"], "key": {"a": {"item": "cookingforblockheads:toaster"}, "b": {"item": "ae2:chest"}, "c": {"item": "cookingforblockheads:milk_jar"}, "d": {"item": "ae2:fluix_glass_cable"}, "e": {"item": "ae2:cell_component_16k"}, "f": {"item": "ae2:engineering_processor"}, "g": {"item": "cookingforblockheads:crafting_book"}, "h": {"item": "cookingforblockheads:no_filter_edition"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "appliedcooking:kitchen_station", "count": 1}})
})
