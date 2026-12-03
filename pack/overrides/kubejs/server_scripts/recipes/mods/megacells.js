// MEGA Cells (ère 4-6).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/megacells/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Composant de cellule 1M : un processeur ionique.
  redo('megacells:cells/cell_component_1m', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"item": "ae2:sky_dust"}, "b": {"item": "megacells:accumulation_processor"}, "c": {"item": "ae2:cell_component_256k"}, "d": {"item": "ae2:quartz_vibrant_glass"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@ba", "cdc", "aca"], "result": {"count": 1, "id": "megacells:cell_component_1m"}})
  // Composant de cellule 4M : une bobine magnétique.
  redo('megacells:cells/cell_component_4m', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"tag": "c:dusts/ender_pearl"}, "b": {"item": "megacells:accumulation_processor"}, "c": {"item": "megacells:cell_component_1m"}, "d": {"item": "ae2:quartz_vibrant_glass"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@ba", "cdc", "aca"], "result": {"count": 1, "id": "megacells:cell_component_4m"}})
  // Composant de cellule 16M : un alliage de Résonance.
  redo('megacells:cells/cell_component_16m', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"tag": "c:dusts/ender_pearl"}, "b": {"item": "megacells:accumulation_processor"}, "c": {"item": "megacells:cell_component_4m"}, "d": {"item": "ae2:quartz_vibrant_glass"}, "@": {"item": "gscore:resonance_alloy"}}, "pattern": ["@ba", "cdc", "aca"], "result": {"count": 1, "id": "megacells:cell_component_16m"}})
  // Composant de cellule 64M : un fragment décodé.
  redo('megacells:cells/cell_component_64m', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"item": "ae2:matter_ball"}, "b": {"item": "megacells:accumulation_processor"}, "c": {"item": "megacells:cell_component_16m"}, "d": {"item": "ae2:quartz_vibrant_glass"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@ba", "cdc", "aca"], "result": {"count": 1, "id": "megacells:cell_component_64m"}})
  // Composant de cellule 256M : un noyau de Synthèse.
  redo('megacells:cells/cell_component_256m', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"item": "ae2:matter_ball"}, "b": {"item": "megacells:accumulation_processor"}, "c": {"item": "megacells:cell_component_64m"}, "d": {"item": "ae2:quartz_vibrant_glass"}, "@": {"item": "gscore:synthesis_core"}}, "pattern": ["@ba", "cdc", "aca"], "result": {"count": 1, "id": "megacells:cell_component_256m"}})
})
