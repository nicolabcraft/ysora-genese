// Applied Mekanistics (ère 4-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/appmek/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Boîtier de cellule chimique : un processeur ionique.
  redo('appmek:chemical_cell_housing', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"O": {"tag": "c:ingots/osmium"}, "Q": {"item": "ae2:quartz_glass"}, "R": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["QRQ", "R@R", "OOO"], "result": {"count": 1, "id": "appmek:chemical_cell_housing"}})
  // Cellule chimique 16k : une bobine magnétique ajoutée.
  redo('appmek:chemical_storage_cell_16k', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "appmek:chemical_cell_housing"}, {"item": "ae2:cell_component_16k"}, {"item": "gscore:magnetic_coil"}], "result": {"count": 1, "id": "appmek:chemical_storage_cell_16k"}})
  // Cellule chimique 64k : un alliage de Résonance ajouté.
  redo('appmek:chemical_storage_cell_64k', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "appmek:chemical_cell_housing"}, {"item": "ae2:cell_component_64k"}, {"item": "gscore:resonance_alloy"}], "result": {"count": 1, "id": "appmek:chemical_storage_cell_64k"}})
  // Cellule chimique 256k : un fragment décodé ajouté.
  redo('appmek:chemical_storage_cell_256k', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "appmek:chemical_cell_housing"}, {"item": "ae2:cell_component_256k"}, {"item": "gscore:decoded_fragment"}], "result": {"count": 1, "id": "appmek:chemical_storage_cell_256k"}})
})
