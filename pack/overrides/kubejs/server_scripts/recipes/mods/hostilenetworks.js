// Refonte par mod : Hostile Neural Networks (ère 5).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/hostilenetworks/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Chambre de simulation : un processeur ionique et un fragment décodé dans les deux coins vides du haut.
  redo('hostilenetworks:sim_chamber', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "hostilenetworks", "key": {"C": {"item": "minecraft:comparator"}, "E": {"item": "minecraft:ender_pearl"}, "G": {"tag": "c:glass_panes"}, "M": {"tag": "c:gems/lapis"}, "O": {"tag": "c:obsidians"}, "@": {"item": "galactic:ionic_processor"}, "$": {"item": "galactic:decoded_fragment"}}, "pattern": ["@G$", "EOE", "MCM"], "result": {"count": 1, "id": "hostilenetworks:sim_chamber"}})
})
