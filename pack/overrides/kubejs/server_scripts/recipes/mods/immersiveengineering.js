// Refonte par mod : Immersive Engineering (ère 2).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/immersiveengineering/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Établi d'ingénieur : une plaque de coque occupe la case vide. Il faut déjà avoir démonté l'épave.
  redo('immersiveengineering:crafting/workbench', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"c": {"item": "immersiveengineering:craftingtable"}, "f": {"item": "immersiveengineering:treated_fence"}, "i": {"tag": "c:ingots/iron"}, "s": {"tag": "immersiveengineering:treated_wood_slab"}, "@": {"item": "galactic:hull_plate"}}, "pattern": ["iss", "c@f"], "result": {"count": 1, "id": "immersiveengineering:workbench"}})
  // Bloc générateur, pièce propre du générateur diesel (4 par multibloc) : un circuit à lampes remplace une tôle d'acier.
  redo('immersiveengineering:crafting/generator', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"c": {"item": "immersiveengineering:coil_mv"}, "g": {"item": "immersiveengineering:component_iron"}, "i": {"tag": "c:sheetmetals/steel"}, "@": {"item": "galactic:valve_circuit"}}, "pattern": ["@ci", "cgc", "ici"], "result": {"count": 4, "id": "immersiveengineering:generator"}})
  // Foreuse d'échantillonnage : sans elle on ne repère pas les veines de l'excavatrice. Le processeur ionique la place derrière la Magnétosphère.
  redo('immersiveengineering:crafting/sample_drill', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"e": {"item": "immersiveengineering:light_engineering"}, "f": {"item": "immersiveengineering:steel_fence"}, "s": {"item": "immersiveengineering:steel_scaffolding_standard"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["sfs", "sfs", "@fe"], "result": {"count": 1, "id": "immersiveengineering:sample_drill"}})
})
