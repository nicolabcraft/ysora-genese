// Ère 3 : Biosphère. Elle se prépare au palier Hydrosphère : l'eau versable rend Mekanism,
// Industrial Foregoing et l'agriculture possibles. La Résonance (Ars Nouveau) entre en jeu.
// Composants pivots : Circuit organique (Ars + IE + IF) et Graine de biosphère (Ars + Farmer's Delight + Mekanism).

ServerEvents.recipes(event => {
  const ID = path => `galactic:era3/${path}`

  // ---------------------------------------------------------------- osmium au tamis de fer
  event.custom({
    type: 'exdeorum:sieve',
    ingredient: { item: 'gscore:regolith' },
    mesh: { item: 'exdeorum:iron_mesh' },
    result: { id: 'exdeorum:osmium_ore_chunk', count: 1 },
    result_amount: { type: 'minecraft:binomial', n: 1.0, p: 0.06 }
  }).id(ID('sieve/regolith/iron/osmium_ore_chunk'))

  // ---------------------------------------------------------------- Mekanism branché sur l'industrie
  // Le circuit de contrôle de base exige le circuit à lampes d'IE au lieu d'un simple lingot d'osmium.
  event.remove({ id: 'mekanism:control_circuit/basic' })
  event.custom({
    type: 'mekanism:metallurgic_infusing',
    chemical_input: { amount: 20, tag: 'mekanism:redstone' },
    item_input: { count: 1, item: 'galactic:valve_circuit' },
    output: { count: 2, id: 'mekanism:basic_control_circuit' },
    per_tick_usage: false
  }).id(ID('mekanism/basic_control_circuit'))

  // ---------------------------------------------------------------- Industrial Foregoing
  // Le cadre de base remplace les bûches par la cellule de pression : la vie arrive par la machine.
  event.remove({ id: 'industrialforegoing:machine_frame_pity' })
  event.shaped('industrialforegoing:machine_frame_pity', ['PIP', 'IRI', 'PIP'], {
    P: 'galactic:pressure_cell',
    I: '#c:ingots/steel',
    R: '#c:storage_blocks/redstone'
  }).id(ID('if/machine_frame_pity'))

  // ---------------------------------------------------------------- Circuit organique
  event.custom({
    type: 'ars_nouveau:enchanting_apparatus',
    keepNbtOfReagent: false,
    reagent: { item: 'galactic:valve_circuit' },
    pedestalItems: [
      { item: 'ars_nouveau:source_gem' },
      { item: 'ars_nouveau:source_gem' },
      { item: 'industrialforegoing:plastic' },
      { item: 'industrialforegoing:plastic' },
      { item: 'galactic:spirulina_mat' },
      { item: 'galactic:spirulina_mat' }
    ],
    result: { id: 'galactic:organic_circuit', count: 1 },
    sourceCost: 1000
  }).id(ID('organic_circuit'))

  // ---------------------------------------------------------------- Graine de biosphère
  event.custom({
    type: 'ars_nouveau:imbuement',
    input: { item: 'minecraft:wheat_seeds' },
    output: { id: 'galactic:biosphere_seed', count: 1 },
    pedestalItems: [
      { item: 'galactic:organic_circuit' },
      { item: 'farmersdelight:rich_soil' },
      { item: 'mekanism:bio_fuel' }
    ],
    source: 2000
  }).id(ID('biosphere_seed'))
})

// Balise du Cratère (mod gscore) : invoque le Gardien du Cratère au palier Biosphère.
// Son Cœur de Gardien est exigé par le Cœur de Genèse pour la Magnétosphère.
ServerEvents.recipes(event => {
  event.shaped('gscore:crater_beacon', ['RPR', 'OCO', 'HHH'], {
    R: 'gscore:regolith_stone',
    P: 'galactic:pressure_cell',
    O: 'galactic:organic_circuit',
    C: 'mekanism:basic_control_circuit',
    H: 'galactic:hull_plating'
  }).id('galactic:era3/crater_beacon')
})
