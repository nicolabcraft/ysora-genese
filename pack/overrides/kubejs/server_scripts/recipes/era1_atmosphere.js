// Ère 1 : Atmosphère. Create devient la colonne vertébrale de la base.
// Composant pivot : le Mécanisme atmosphérique, assemblé en séquence sur la plaque de coque.

ServerEvents.recipes(event => {
  const ID = path => `galactic:era1/${path}`
  const INC = 'galactic:incomplete_atmospheric_mechanism'

  const step = (type, extra) => Object.assign({
    type: type,
    results: [{ id: INC }]
  }, extra)

  event.custom({
    type: 'create:sequenced_assembly',
    ingredient: { item: 'galactic:hull_plate' },
    transitional_item: { id: INC },
    loops: 2,
    results: [
      { id: 'galactic:atmospheric_mechanism', chance: 100.0 },
      { id: 'galactic:meridian_scrap', chance: 10.0 }
    ],
    sequence: [
      step('create:deploying', { ingredients: [{ item: INC }, { tag: 'c:plates/brass' }] }),
      step('create:deploying', { ingredients: [{ item: INC }, { item: 'galactic:carbon_filter' }] }),
      step('create:deploying', { ingredients: [{ item: INC }, { item: 'galactic:regolith_glass' }] }),
      step('create:pressing', { ingredients: [{ item: INC }] })
    ]
  }).id(ID('atmospheric_mechanism'))

  // Les morceaux de minerai du tamis passent au broyeur Create : premier gain de rendement.
  const crush = (chunk, crushed) => event.custom({
    type: 'create:crushing',
    ingredients: [{ item: `exdeorum:${chunk}_ore_chunk` }],
    processing_time: 150,
    results: [
      { id: `create:crushed_raw_${crushed}`, count: 1 },
      { id: `create:crushed_raw_${crushed}`, chance: 0.25 }
    ]
  }).id(ID(`crushing/${chunk}_chunk`))
  crush('iron', 'iron')
  crush('copper', 'copper')
  crush('zinc', 'zinc')
  crush('tin', 'tin')

  // Laiton de fortune : sans brûleur à blaze (pas de Nether avant l'Éveil), le mélange
  // non chauffé existe mais coûte plus de cuivre que la recette chauffée de Create.
  event.custom({
    type: 'create:mixing',
    ingredients: [
      { tag: 'c:ingots/copper' }, { tag: 'c:ingots/copper' }, { tag: 'c:ingots/copper' },
      { tag: 'c:ingots/zinc' }
    ],
    results: [{ id: 'create:brass_ingot', count: 2 }]
  }).id(ID('mixing/brass_unheated'))
})

// Pylône de terraformation (mod gscore) : il étend la zone vivante autour de la base dès le palier 1.
ServerEvents.recipes(event => {
  event.shaped('gscore:terraforming_pylon', ['GGG', 'PMP', 'PCP'], {
    G: 'galactic:regolith_glass',
    P: 'galactic:hull_plate',
    M: 'galactic:atmospheric_mechanism',
    C: 'create:brass_casing'
  }).id('galactic:era1/terraforming_pylon')
})
