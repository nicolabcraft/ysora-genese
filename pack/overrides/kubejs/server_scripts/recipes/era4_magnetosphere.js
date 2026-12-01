// Ère 4 : Magnétosphère. Elle se prépare au palier Biosphère. Le Cœur doit générer un champ
// magnétique qui arrête les tempêtes solaires : il faut de l'électronique fine (AE2),
// des électroaimants (NuclearCraft) et la Résonance des Architectes (Malum, Iron's Spells, Ars).
// Composants pivots : Processeur ionique, Alliage de Résonance, Bobine magnétique.

ServerEvents.recipes(event => {
  const ID = path => `galactic:era4/${path}`

  // ---------------------------------------------------------------- Processeur ionique (AE2)
  event.custom({
    type: 'ae2:inscriber',
    mode: 'press',
    ingredients: {
      top: { item: 'ae2:printed_calculation_processor' },
      middle: { item: 'galactic:organic_circuit' },
      bottom: { item: 'ae2:printed_silicon' }
    },
    result: { id: 'galactic:ionic_processor', count: 1 }
  }).id(ID('ionic_processor'))

  // Le contrôleur ME exige le processeur ionique : le réseau numérique attend la Magnétosphère.
  event.replaceInput({ output: 'ae2:controller' }, 'ae2:engineering_processor', 'galactic:ionic_processor')

  // La table de la NASA (fusées Ad Astra) exige aussi l'électronique fine.
  event.replaceInput({ output: 'ad_astra:nasa_workbench' }, 'minecraft:redstone_torch', 'galactic:ionic_processor')

  // ---------------------------------------------------------------- Alliage de Résonance
  event.custom({
    type: 'create:mixing',
    heat_requirement: 'heated',
    ingredients: [
      { item: 'malum:soul_stained_steel_ingot' },
      { item: 'irons_spellbooks:arcane_essence' },
      { item: 'irons_spellbooks:arcane_essence' },
      { item: 'ars_nouveau:source_gem' },
      { tag: 'c:ingots/osmium' }
    ],
    results: [{ id: 'galactic:resonance_alloy', count: 1 }]
  }).id(ID('resonance_alloy'))

  // ---------------------------------------------------------------- Bobine magnétique
  event.shaped('galactic:magnetic_coil', ['WEW', 'RIR', 'WEW'], {
    W: '#c:wires/copper',
    E: 'nuclearcraft:basic_electromagnet',
    R: 'galactic:resonance_alloy',
    I: 'galactic:ionic_processor'
  }).id(ID('magnetic_coil'))
})
