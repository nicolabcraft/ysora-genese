// Refonte par mod : Ars Nouveau (ère 3).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/ars_nouveau/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Appareil d'enchantement : une spiruline remplace une pépite d'or (la Résonance naît de la vie).
  redo('ars_nouveau:enchanting_apparatus', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"d": {"tag": "c:gems/diamond"}, "g": {"tag": "c:ingots/gold"}, "n": {"tag": "c:nuggets/gold"}, "s": {"item": "ars_nouveau:sourcestone"}, "@": {"item": "galactic:spirulina"}}, "pattern": ["@sn", "gdg", "nsn"], "result": {"count": 1, "id": "ars_nouveau:enchanting_apparatus"}})
  // Chambre d'imprégnation : une spiruline dans la case vide.
  redo('ars_nouveau:imbuement_chamber', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"x": {"item": "ars_nouveau:archwood_planks"}, "y": {"tag": "c:ingots/gold"}, "@": {"item": "galactic:spirulina"}}, "pattern": ["xyx", "x@x", "xyx"], "result": {"count": 1, "id": "ars_nouveau:imbuement_chamber"}})
})
