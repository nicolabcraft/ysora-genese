// Botania (port NeoForge non officiel) : verrous d'ère sur les quatre objets qui court-circuitent le monde d'Ysora.
//  - Orchidée de minerai (et Ignem) : produit tous les minerais depuis la pierre avec du mana, diamant et émeraude compris.
//    Palier : processeur ionique (ère 4, comme la foreuse d'échantillons d'IE).
//  - Bubbell : crée de l'eau sans seau, donc ignore la règle de l'eau (pluie à l'ère 2). Palier : circuit à lampes.
//  - Champ de flux de mana : mana vers FE, énergie sans machine. Palier : processeur ionique.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/botania/' + oldId.split(':')[1].replace(/\//g, '_'))
  }
  const REAGENT = { tag: 'botania:seed_apothecary_reagent' }
  const petal = c => ({ tag: 'botania:petals/' + c })
  const item = i => ({ item: i })

  redo('botania:petal_apothecary/orechid', {
    type: 'botania:petal_apothecary',
    ingredients: [petal('gray'), petal('gray'), petal('yellow'), petal('green'), petal('red'),
      item('botania:rune_pride'), item('botania:rune_greed'), item('botania:redstone_root'), item('botania:pixie_dust'),
      item('gscore:ionic_processor')],
    output: { count: 1, id: 'botania:orechid' },
    reagent: REAGENT
  })
  redo('botania:petal_apothecary/orechid_ignem', {
    type: 'botania:petal_apothecary',
    ingredients: [petal('red'), petal('red'), petal('white'), petal('white'), petal('pink'),
      item('botania:rune_pride'), item('botania:rune_greed'), item('botania:redstone_root'), item('botania:pixie_dust'),
      item('gscore:ionic_processor')],
    output: { count: 1, id: 'botania:orechid_ignem' },
    reagent: REAGENT
  })
  redo('botania:petal_apothecary/bubbell', {
    type: 'botania:petal_apothecary',
    ingredients: [petal('cyan'), petal('cyan'), petal('light_blue'), petal('light_blue'), petal('blue'), petal('blue'),
      item('botania:rune_water'), item('botania:rune_summer'), item('botania:pixie_dust'),
      item('gscore:valve_circuit')],
    output: { count: 1, id: 'botania:bubbell' },
    reagent: REAGENT
  })
  redo('botania:mana_fluxfield', {
    type: 'minecraft:crafting_shaped',
    category: 'misc',
    key: {
      M: { tag: 'botania:manasteel_ingots' },
      R: { item: 'minecraft:redstone_block' },
      S: { item: 'botania:livingrock' },
      '@': { item: 'gscore:ionic_processor' }
    },
    pattern: ['SRS', 'RMR', 'SR@'],
    result: { count: 1, id: 'botania:mana_fluxfield' }
  })
})
