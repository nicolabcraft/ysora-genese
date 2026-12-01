// Ère 2 : Hydrosphère. On l'atteint pendant le palier Atmosphère en montant l'industrie :
// acier et électricité (Immersive Engineering), air comprimé (PneumaticCraft).
// Composants pivots : Circuit à lampes (IE) et Cellule de pression (PneumaticCraft).

ServerEvents.recipes(event => {
  const ID = path => `galactic:era2/${path}`

  // ---------------------------------------------------------------- tamis à maille de fer
  // Les métaux de l'industrie viennent encore du régolithe, en plus grande variété.
  const ironMesh = [
    ['galactic:meridian_scrap', 0.2],
    ['galactic:regolith_ice', 0.25],
    ['exdeorum:iron_ore_chunk', 0.2],
    ['exdeorum:copper_ore_chunk', 0.2],
    ['exdeorum:zinc_ore_chunk', 0.12],
    ['exdeorum:tin_ore_chunk', 0.1],
    ['exdeorum:nickel_ore_chunk', 0.1],
    ['exdeorum:lead_ore_chunk', 0.08],
    ['exdeorum:aluminum_ore_chunk', 0.08],
    ['exdeorum:silver_ore_chunk', 0.05],
    ['exdeorum:gold_ore_chunk', 0.04],
    ['minecraft:redstone', 0.08]
  ]
  for (const [item, p] of ironMesh) {
    event.custom({
      type: 'exdeorum:sieve',
      ingredient: { item: 'gscore:regolith' },
      mesh: { item: 'exdeorum:iron_mesh' },
      result: { id: item, count: 1 },
      result_amount: { type: 'minecraft:binomial', n: 1.0, p: p }
    }).id(ID(`sieve/regolith/iron/${item.split(':')[1]}`))
  }

  // ---------------------------------------------------------------- Circuit à lampes
  // Établi d'ingénieur, plan « Composants » : relie IE, Create et l'épave.
  event.custom({
    type: 'immersiveengineering:blueprint',
    category: 'components',
    inputs: [
      { tag: 'c:plates/steel' },
      { item: 'immersiveengineering:electron_tube' },
      { item: 'immersiveengineering:electron_tube' },
      { tag: 'c:wires/copper' },
      { item: 'galactic:hull_plate' },
      { tag: 'c:plates/brass' }
    ],
    result: { id: 'galactic:valve_circuit', count: 1 }
  }).id(ID('valve_circuit'))

  // ---------------------------------------------------------------- Cellule de pression
  event.custom({
    type: 'pneumaticcraft:pressure_chamber',
    inputs: [
      { item: 'pneumaticcraft:ingot_iron_compressed', count: 2 },
      { item: 'galactic:hull_plate', count: 1 },
      { item: 'galactic:regolith_glass', count: 1 }
    ],
    pressure: 2.0,
    results: [{ id: 'galactic:pressure_cell', count: 1 }]
  }).id(ID('pressure_cell'))
})
