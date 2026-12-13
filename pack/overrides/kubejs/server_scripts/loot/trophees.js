// Trophée du Gardien du Cratère (K2-07) : butin garanti à chaque victoire, en plus du butin d'origine.
// Le Gardien du Cratère est un boss d'Ysora de l'ère 3 ; le trophée est décoratif et ne sert à aucune recette.

LootJS.modifiers(event => {
  event.addTableModifier('gscore:entities/crater_guardian').addLoot('gscore:trophy_crater_guardian')
})
