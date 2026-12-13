// Établi et bâton universels : toute recette qui demande l'établi vanille ou le bâton vanille accepte aussi
// les équivalents déclarés dans les tags communs (c:player_workstations/crafting_tables, c:rods/wooden).
// Ainsi un bâton ou un établi d'un autre mod, une fois étiqueté, sert partout sans recette dédiée.
// Aucun verrou d'ère n'est touché : ni l'établi ni le bâton ne sont des composants d'ère.

ServerEvents.recipes(event => {
  event.replaceInput({}, 'minecraft:stick', '#c:rods/wooden')
  event.replaceInput({}, 'minecraft:crafting_table', '#c:player_workstations/crafting_tables')
})

// Unification de la sortie : les deux recettes de compatibilité d'Oritech (alliage et four à arc d'Immersive Engineering) sortent le lingot
// de nickel d'Oritech, que ni AlmostUnified ni replaceOutput ne remplacent (sortie `basePredicate` d'IE). On les refait à l'identique avec
// le lingot d'Immersive Engineering, retenu par config/almostunified (c:ingots/nickel). Même machine, même ère, mêmes quantités.
ServerEvents.recipes(event => {
  event.remove({ id: 'oritech:compat/immersiveengineering/alloying/nickelgem' })
  event.remove({ id: 'oritech:compat/immersiveengineering/arcalloying/nickelgem' })
  event.custom({
    type: 'immersiveengineering:alloy',
    input0: { item: 'oritech:nickel_gem' },
    input1: { item: 'oritech:nickel_gem' },
    result: { basePredicate: { item: 'immersiveengineering:ingot_nickel' }, count: 3 }
  }).id('gscore:unification/oritech_nickelgem_alloy')
  event.custom({
    type: 'immersiveengineering:arc_furnace',
    additives: [{ item: 'oritech:nickel_gem' }],
    energy: 51200,
    input: { item: 'oritech:nickel_gem' },
    results: [{ basePredicate: { item: 'immersiveengineering:ingot_nickel' }, count: 4 }],
    time: 100
  }).id('gscore:unification/oritech_nickelgem_arc')
})
