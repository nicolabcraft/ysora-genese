// Refonte par mod : Powah (ère 4).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/powah/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Orbe d'énergie : un processeur ionique remplace une vitre. L'orbe décode aussi les fragments d'Architecte (ère 5).
  redo('powah:crafting/energizing_orb', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"c": {"item": "powah:dielectric_casing"}, "g": {"tag": "c:glass_blocks"}, "r": {"item": "powah:dielectric_rod_horizontal"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["g@g", "gcg", "rrr"], "result": {"count": 1, "id": "powah:energizing_orb"}})
  // Réacteur Powah (tous les paliers partent du réacteur de départ) : une bobine magnétique remplace de l'uraninite.
  redo('powah:crafting/reactor_starter', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"c": {"item": "powah:dielectric_casing"}, "l": {"item": "powah:capacitor_basic_tiny"}, "u": {"item": "powah:uraninite"}, "@": {"item": "galactic:magnetic_coil"}}, "pattern": ["@lu", "lcl", "ulu"], "result": {"count": 4, "id": "powah:reactor_starter"}})
})
