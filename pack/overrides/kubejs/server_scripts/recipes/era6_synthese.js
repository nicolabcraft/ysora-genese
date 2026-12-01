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
