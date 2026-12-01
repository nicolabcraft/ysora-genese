// Refonte par mod : NuclearCraft (ère 4).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/nuclearcraft/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Contrôleur de réacteur de fission : une bobine magnétique remplace un circuit électrique de base.
  redo('nuclearcraft:fission_reactor_controller', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "nuclearcraft_fission", "key": {"D": {"item": "nuclearcraft:decay_hastener"}, "L": {"item": "nuclearcraft:fission_reactor_casing"}, "P": {"item": "nuclearcraft:plate_advanced"}, "T": {"item": "nuclearcraft:basic_electric_circuit"}, "@": {"item": "galactic:magnetic_coil"}}, "pattern": ["LPL", "@DT", "LPL"], "result": {"count": 1, "id": "nuclearcraft:fission_reactor_controller"}})
  // Accélérateur linéaire : une bobine magnétique remplace un processeur de base.
  redo('nuclearcraft:linear_accelerator_controller', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "nuclearcraft_accelerator", "key": {"B": {"item": "nuclearcraft:basic_processor"}, "E": {"tag": "c:ingots/extreme"}, "F": {"item": "nuclearcraft:accelerator_casing"}, "P": {"item": "nuclearcraft:plate_elite"}, "@": {"item": "galactic:magnetic_coil"}}, "pattern": ["PEP", "@FB", "PEP"], "result": {"count": 1, "id": "nuclearcraft:linear_accelerator_controller"}})
  // Accélérateur en anneau : une bobine magnétique remplace un processeur avancé.
  redo('nuclearcraft:ring_accelerator_controller', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "nuclearcraft_accelerator", "key": {"A": {"item": "nuclearcraft:advanced_processor"}, "E": {"tag": "c:ingots/extreme"}, "F": {"item": "nuclearcraft:accelerator_casing"}, "P": {"item": "nuclearcraft:plate_elite"}, "@": {"item": "galactic:magnetic_coil"}}, "pattern": ["PEP", "@FA", "PEP"], "result": {"count": 1, "id": "nuclearcraft:ring_accelerator_controller"}})
})
