// Refonte par mod : Flux Networks (ère 5).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/fluxnetworks/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Point Flux : un processeur ionique dans un coin vide.
  redo('fluxnetworks:flux_point', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "fluxnetworks", "pattern": ["@c ", "cbc", " c "], "key": {"c": {"item": "fluxnetworks:flux_core"}, "b": {"item": "minecraft:redstone_block"}, "@": {"item": "galactic:ionic_processor"}}, "result": {"id": "fluxnetworks:flux_point", "count": 1}})
  // Prise Flux : même verrou que le point, pour ne pas le contourner.
  redo('fluxnetworks:flux_plug', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "fluxnetworks", "pattern": ["@c ", "cbc", " c "], "key": {"c": {"item": "fluxnetworks:flux_core"}, "b": {"item": "fluxnetworks:flux_block"}, "@": {"item": "galactic:ionic_processor"}}, "result": {"id": "fluxnetworks:flux_plug", "count": 1}})
  // Contrôleur Flux : un processeur ionique dans la case vide.
  redo('fluxnetworks:flux_controller', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "fluxnetworks", "pattern": ["bcb", "f@f", "bbb"], "key": {"c": {"item": "fluxnetworks:flux_core"}, "b": {"item": "fluxnetworks:flux_block"}, "f": {"item": "fluxnetworks:flux_dust"}, "@": {"item": "galactic:ionic_processor"}}, "result": {"id": "fluxnetworks:flux_controller", "count": 1}})
})
