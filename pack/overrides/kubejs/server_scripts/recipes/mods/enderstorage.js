// Ender Storage (ère 4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/enderstorage/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Coffre d'Ender : une bobine magnétique (stockage partagé à distance).
  redo('enderstorage:ender_chest', {"type": "enderstorage:create_recipe", "key": {"B": {"item": "minecraft:blaze_rod"}, "C": {"tag": "c:chests/wooden"}, "O": {"tag": "c:obsidians"}, "P": {"tag": "c:ender_pearls"}, "W": {"tag": "c:wools"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@WB", "OCO", "BPB"], "result": {"count": 1, "id": "enderstorage:ender_chest"}})
  // Réservoir d'Ender : une bobine magnétique.
  redo('enderstorage:ender_tank', {"type": "enderstorage:create_recipe", "key": {"B": {"item": "minecraft:blaze_rod"}, "C": {"item": "minecraft:cauldron"}, "O": {"tag": "c:obsidians"}, "P": {"tag": "c:ender_pearls"}, "W": {"tag": "c:wools"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@WB", "OCO", "BPB"], "result": {"count": 1, "id": "enderstorage:ender_tank"}})
  // Sacoche d'Ender : une bobine magnétique.
  redo('enderstorage:ender_pouch', {"type": "enderstorage:create_recipe", "key": {"B": {"item": "minecraft:blaze_powder"}, "L": {"tag": "c:leathers"}, "P": {"tag": "c:ender_pearls"}, "W": {"tag": "c:wools"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@LB", "LPL", "BWB"], "result": {"count": 1, "id": "enderstorage:ender_pouch"}})
})
