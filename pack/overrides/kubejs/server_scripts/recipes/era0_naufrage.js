// Ère 0 : Naufrage. Survie sur le régolithe, avant toute machine.
// Voir docs/03-architecture.md, section 2 et 5.
//
// Boucle : régolithe -> tamis -> ferraille, silex, glace, spores, morceaux de minerai
//          glace -> creuset -> eau ; spores + eau -> spiruline (nourriture)
//          ferraille -> plaque de coque (composant pivot de l'ère 0)

ServerEvents.recipes(event => {
  const ID = path => `gscore:era0/${path}`

  // ---------------------------------------------------------------- tamis
  // Tamis à maille de ficelle : de quoi survivre. Maille de silex : les métaux de base.
  const sieve = (input, mesh, result, p, n) => {
    event.custom({
      type: 'exdeorum:sieve',
      ingredient: { item: input },
      mesh: { item: `exdeorum:${mesh}_mesh` },
      result: { id: result, count: 1 },
      result_amount: { type: 'minecraft:binomial', n: n || 1.0, p: p }
    }).id(ID(`sieve/${input.split(':')[1]}/${mesh}/${result.split(':')[1]}`))
  }

  const stringDrops = [
    ['gscore:meridian_scrap', 0.18],
    ['minecraft:flint', 0.25],
    ['gscore:regolith_ice', 0.22],
    ['gscore:spirulina_spores', 0.05],
    ['exdeorum:stone_pebble', 0.5, 2],
    ['exdeorum:andesite_pebble', 0.3],
    ['exdeorum:iron_ore_chunk', 0.06],
    ['exdeorum:copper_ore_chunk', 0.08]
  ]
  for (const [item, p, n] of stringDrops) sieve('gscore:regolith', 'string', item, p, n)

  const flintDrops = [
    ['gscore:meridian_scrap', 0.22],
    ['minecraft:flint', 0.2],
    ['gscore:regolith_ice', 0.25],
    ['gscore:spirulina_spores', 0.07],
    ['exdeorum:andesite_pebble', 0.4, 2],
    ['exdeorum:iron_ore_chunk', 0.12],
    ['exdeorum:copper_ore_chunk', 0.14],
    ['exdeorum:zinc_ore_chunk', 0.08],
    ['exdeorum:tin_ore_chunk', 0.05],
    ['minecraft:redstone', 0.04]
  ]
  for (const [item, p, n] of flintDrops) sieve('gscore:regolith', 'flint', item, p, n)

  // Terre de compost : les pousses viennent des graines de la serre de la Méridienne,
  // mêlées au compost (Ex Deorum ne donne pas de pousse au tamis par défaut).
  for (const [mesh, oak, birch] of [['string', 0.05, 0.03], ['flint', 0.07, 0.04]]) {
    sieve('minecraft:dirt', mesh, 'minecraft:oak_sapling', oak)
    sieve('minecraft:dirt', mesh, 'minecraft:birch_sapling', birch)
  }

  // ---------------------------------------------------------------- marteau
  event.custom({
    type: 'exdeorum:hammer',
    ingredient: { item: 'gscore:cobbled_regolith_stone' },
    result: { id: 'gscore:regolith', count: 1 },
    result_amount: { type: 'minecraft:constant', value: 1.0 }
  }).id(ID('hammer/regolith'))

  event.custom({
    type: 'exdeorum:hammer',
    ingredient: { item: 'gscore:hull_plating' },
    result: { id: 'gscore:meridian_scrap', count: 1 },
    result_amount: { type: 'minecraft:uniform', min: 2.0, max: 4.0 }
  }).id(ID('hammer/hull_plating'))

  // ---------------------------------------------------------------- creusets
  event.custom({
    type: 'exdeorum:water_crucible',
    ingredient: { item: 'gscore:regolith_ice' },
    fluid: { id: 'minecraft:water', amount: 250 }
  }).id(ID('crucible/regolith_ice'))

  event.custom({
    type: 'exdeorum:lava_crucible',
    ingredient: { item: 'gscore:cobbled_regolith_stone' },
    fluid: { id: 'minecraft:lava', amount: 200 }
  }).id(ID('crucible/cobbled_regolith_stone'))

  // ---------------------------------------------------------------- tonneau : spiruline
  event.custom({
    type: 'exdeorum:barrel_mixing',
    ingredient: { item: 'gscore:spirulina_spores' },
    fluid: { fluid: 'minecraft:water', amount: 1000 },
    result: { id: 'gscore:spirulina_mat', count: 1 }
  }).id(ID('barrel/spirulina_mat'))

  event.shapeless('4x gscore:spirulina', ['gscore:spirulina_mat']).id(ID('spirulina'))
  event.shapeless('gscore:spirulina_spores', ['gscore:spirulina', 'gscore:spirulina']).id(ID('spirulina_spores'))
  event.smoking('gscore:nutrient_bar', 'gscore:spirulina_mat').xp(0.2).id(ID('nutrient_bar_smoking'))
  event.campfireCooking('gscore:nutrient_bar', 'gscore:spirulina_mat').xp(0.2).id(ID('nutrient_bar_campfire'))

  event.custom({
    type: 'exdeorum:barrel_compost',
    ingredient: { item: 'gscore:spirulina' },
    volume: 125
  }).id(ID('barrel/compost_spirulina'))

  // ---------------------------------------------------------------- pierre et verre
  event.shaped('gscore:cobbled_regolith_stone', ['PP', 'PP'], { P: 'exdeorum:stone_pebble' }).id(ID('cobbled_regolith_stone'))
  event.smelting('gscore:regolith_glass', 'gscore:regolith').xp(0.1).id(ID('regolith_glass'))
  // Pierre pavée -> pierre, comme le galet vanilla : la meule de Create (#c:stones) devient faisable dès l'ère 0 (#8).
  event.smelting('gscore:regolith_stone', 'gscore:cobbled_regolith_stone').xp(0.1).id(ID('regolith_stone'))

  // ---------------------------------------------------------------- ferraille
  event.smelting('3x minecraft:iron_nugget', 'gscore:meridian_scrap').xp(0.2).id(ID('scrap_to_nuggets'))
  event.blasting('3x minecraft:iron_nugget', 'gscore:meridian_scrap').xp(0.2).id(ID('scrap_to_nuggets_blasting'))

  event.shaped('gscore:hull_plate', ['SFS', 'S S', 'SFS'], {
    S: 'gscore:meridian_scrap',
    F: 'minecraft:flint'
  }).id(ID('hull_plate'))

  event.shaped('4x gscore:hull_plating', ['PP', 'PP'], { P: 'gscore:hull_plate' }).id(ID('hull_plating'))

  event.shaped('gscore:carbon_filter', [' S ', 'CCC', ' S '], {
    S: 'gscore:meridian_scrap',
    C: '#minecraft:coals'
  }).id(ID('carbon_filter'))

  // ---------------------------------------------------------------- bonbonnes d'oxygène
  // Réserve d'air portée en plus de la combinaison, remplie au collecteur (#15).
  event.shaped('gscore:small_oxygen_tank', ['ICI', 'IGI', 'III'], {
    I: 'minecraft:iron_ingot',
    C: 'minecraft:copper_ingot',
    G: 'minecraft:glass_pane'
  }).id(ID('small_oxygen_tank'))

  event.shaped('gscore:large_oxygen_tank', ['III', 'TCT', 'III'], {
    I: 'minecraft:iron_ingot',
    C: 'minecraft:copper_ingot',
    T: 'gscore:small_oxygen_tank'
  }).id(ID('large_oxygen_tank'))

  // Le premier tamis utilise la plaque de coque : on ne trouve pas de bois en quantité sur Ysora.
  event.remove({ id: 'exdeorum:oak_sieve' })
  event.shaped('exdeorum:oak_sieve', ['P P', 'PHP', 'S S'], {
    P: 'minecraft:oak_planks',
    H: 'gscore:hull_plate',
    S: 'minecraft:stick'
  }).id(ID('oak_sieve'))
})
