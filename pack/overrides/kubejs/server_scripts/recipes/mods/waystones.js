// Refonte par mod : Waystones (ère 5).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/waystones/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Pierre de distorsion : un fragment décodé remplace un éclat d'améthyste. Toutes les pierres de passage et pierres de partage la consomment.
  redo('waystones:warp_stone', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"item": "minecraft:amethyst_shard"}, "E": {"item": "minecraft:ender_pearl"}, "G": {"tag": "c:gems/emerald"}, "@": {"item": "galactic:decoded_fragment"}}, "pattern": ["@ED", "EGE", "DED"], "result": {"count": 1, "id": "waystones:warp_stone"}})
})
