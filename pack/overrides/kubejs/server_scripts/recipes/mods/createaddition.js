// Refonte par mod : Create Crafts & Additions (ère 1-2).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/createaddition/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Alternateur : un mécanisme atmosphérique dans un coin vide de l'assemblage mécanique.
  redo('createaddition:mechanical_crafting/alternator', {"type": "create:mechanical_crafting", "accept_mirrored": true, "category": "misc", "key": {"A": {"item": "create:andesite_alloy"}, "I": {"tag": "c:plates/iron"}, "R": {"tag": "c:rods/iron"}, "S": {"item": "createaddition:copper_spool"}, "@": {"item": "galactic:atmospheric_mechanism"}}, "pattern": ["@ A  ", " ISI ", "ISRSI", " ISI ", "  A  "], "result": {"count": 1, "id": "createaddition:alternator"}})
})
