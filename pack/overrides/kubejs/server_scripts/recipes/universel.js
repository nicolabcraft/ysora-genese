// Établi et bâton universels : toute recette qui demande l'établi vanille ou le bâton vanille accepte aussi
// les équivalents déclarés dans les tags communs (c:player_workstations/crafting_tables, c:rods/wooden).
// Ainsi un bâton ou un établi d'un autre mod, une fois étiqueté, sert partout sans recette dédiée.
// Aucun verrou d'ère n'est touché : ni l'établi ni le bâton ne sont des composants d'ère.

ServerEvents.recipes(event => {
  event.replaceInput({}, 'minecraft:stick', '#c:rods/wooden')
  event.replaceInput({}, 'minecraft:crafting_table', '#c:player_workstations/crafting_tables')
})
