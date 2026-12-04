// Ère 1 : Atmosphère. Create devient la colonne vertébrale de la base.
// Composant pivot : le Mécanisme atmosphérique, assemblé en séquence sur la plaque de coque.

ServerEvents.recipes(event => {
  const ID = path => `gscore:era1/${path}`
  const INC = 'gscore:incomplete_atmospheric_mechanism'

  const step = (type, extra) => Object.assign({
    type: type,
    results: [{ id: INC }]
  }, extra)

  event.custom({
    type: 'create:sequenced_assembly',
    ingredient: { item: 'gscore:hull_plate' },
    transitional_item: { id: INC },
    loops: 2,
    results: [
      { id: 'gscore:atmospheric_mechanism', chance: 100.0 },
      { id: 'gscore:meridian_scrap', chance: 10.0 }
    ],
    sequence: [
      step('create:deploying', { ingredients: [{ item: INC }, { tag: 'c:plates/brass' }] }),
      step('create:deploying', { ingredients: [{ item: INC }, { item: 'gscore:carbon_filter' }] }),
      step('create:deploying', { ingredients: [{ item: INC }, { item: 'gscore:regolith_glass' }] }),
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
    G: 'gscore:regolith_glass',
    P: 'gscore:hull_plate',
    M: 'gscore:atmospheric_mechanism',
    C: 'create:brass_casing'
  }).id('gscore:era1/terraforming_pylon')
})


// Lampe d'alarme (mod gscore) : balise vitrée qui clignote en rouge ou en orange quand la pièce d'un distributeur d'oxygène
// fuit, manque d'air ou en a trop peu. Ère 1, avec l'air : plaque de coque, verre de régolithe, redstone et fer.
ServerEvents.recipes(event => {
  event.shaped('gscore:alarm_lamp', ['PGP', 'IRI'], {
    P: 'gscore:hull_plate',
    G: 'gscore:regolith_glass',
    I: 'minecraft:iron_ingot',
    R: 'minecraft:redstone'
  }).id('gscore:era1/alarm_lamp')
})


// Écran d'oxygène (mod gscore) : écran mural qui affiche le niveau d'air de la pièce d'un distributeur d'oxygène (vert, orange
// quand il baisse, rouge clignotant en cas de fuite ou de réserve vide). Ère 1, avec l'air : plaques de coque, verre de régolithe,
// fer, redstone et cuivre.
ServerEvents.recipes(event => {
  event.shaped('gscore:oxygen_screen', ['PPP', 'IGI', 'RCR'], {
    P: 'gscore:hull_plate',
    G: 'gscore:regolith_glass',
    I: 'minecraft:iron_ingot',
    R: 'minecraft:redstone',
    C: 'minecraft:copper_ingot'
  }).id('gscore:era1/oxygen_screen')
})
