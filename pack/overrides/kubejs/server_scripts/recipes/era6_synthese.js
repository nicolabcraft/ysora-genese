// Ère 6 : Synthèse. Elle se prépare au palier Éveil, avec les matières des Portes
// (Sylve, le Vide) et la fusion draconique. Composant pivot : Noyau de Synthèse.

ServerEvents.recipes(event => {
  const ingredient = (obj) => ({ consume: true, ingredient: obj })
  event.custom({
    type: 'draconicevolution:fusion_crafting',
    catalyst: { item: 'draconicevolution:awakened_core' },
    ingredients: [
      ingredient({ item: 'galactic:resonance_alloy' }),
      ingredient({ item: 'galactic:resonance_alloy' }),
      ingredient({ item: 'galactic:decoded_fragment' }),
      ingredient({ item: 'galactic:decoded_fragment' }),
      ingredient({ item: 'mekanism:pellet_antimatter' }),
      ingredient({ item: 'twilightforest:fiery_ingot' }),
      ingredient({ item: 'twilightforest:carminite' }),
      ingredient({ item: 'mekanism:ultimate_control_circuit' })
    ],
    result: { id: 'galactic:synthesis_core', count: 1 },
    techLevel: 'draconic',
    totalEnergy: 500000000
  }).id('galactic:era6/synthesis_core')
})

// Moteur Stellaire (mod gscore) : socle, anneaux et noyau. Les exigences de chaque anneau
// sont dans data/gscore/gscore/stellar_ring/<n>.json (matières des lunes, de Sylve, du Vide).
ServerEvents.recipes(event => {
  event.shaped('8x gscore:stellar_casing', ['PDP', 'DRD', 'PDP'], {
    P: 'ad_astra:desh_plate',
    D: '#c:ingots/draconium',
    R: 'galactic:resonance_alloy'
  }).id('galactic:era6/stellar_casing')

  event.shaped('4x gscore:stellar_ring', ['OCO', 'CMC', 'OCO'], {
    O: 'ad_astra:ostrum_plate',
    C: 'galactic:magnetic_coil',
    M: 'gscore:stellar_casing'
  }).id('galactic:era6/stellar_ring')

  event.shaped('gscore:stellar_engine_core', ['SGS', 'KYK', 'SGS'], {
    S: 'gscore:stellar_casing',
    G: 'galactic:gate_key',
    K: 'galactic:synthesis_core',
    Y: 'gscore:guardian_core'
  }).id('galactic:era6/stellar_engine_core')
})
