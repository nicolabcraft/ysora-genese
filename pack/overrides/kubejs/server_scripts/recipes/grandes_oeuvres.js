// Grandes oeuvres : un grand projet par ère, qui combine plusieurs mods (docs/grandes-oeuvres.md).
// Chaque oeuvre est un ingrédient du palier suivant du Cœur (data/gscore/gscore/genesis_stage/<n>.json ; le Moteur Stellaire,
// stellar_ring/5.json, pour la dernière). Les coûts n'utilisent que des objets de l'ère de l'oeuvre ou d'une ère antérieure.
//
//  ère 0  La Cuve glacée                     8 creusets givrés (64 glace + 8 creusets) + 1 tonneau de pierre   (Ex Deorum, gscore)
//  ère 1  Le Moulin de l'atmosphère          12 rotors (assemblage Create) + 12 carters de laiton + 12 carters d'andésite,
//                                            assemblés dans un réseau 6 x 6 d'assembleurs mécaniques          (Create, Create Encased)
//  ère 2  La grande mine d'ysorite           12 lingots d'ysorite (four à arc) + circuits, pompes, blocs d'ingénierie   (Immersive Engineering)
//  ère 3  L'Arche verte                      8 clés de voûte d'aura (pylône + Nature's Aura + Botany Pots) + une graine de biosphère
//                                            (Ars Nouveau, Nature's Aura, Botany Pots, gscore)
//  ère 4  La centrale de la Magnétosphère    4 stabilisateurs de champ + combustible + rotor de turbine, à l'orbe d'énergie
//                                            (Mekanism, Mekanism Generators, Powah)
//  ère 5  L'archive ouverte                  4 plaques d'archive (inscripteur AE2) + 2 ordinateurs avancés + alliage quantique
//                                            (AE2, Advanced AE, CC: Tweaked, Advanced Peripherals)
//  ère 6  Le Réacteur-Cœur                   fusion draconique : noyau de réacteur, matrice d'induction, chambre de fusion Alchemistry

ServerEvents.recipes(event => {
  const ID = path => `gscore:oeuvres/${path}`

  // ---------------------------------------------------------------- ère 0 : La Cuve glacée
  // Un creuset entouré de glace de régolithe : il garde l'eau que l'air d'Ysora boit sinon.
  event.shaped('gscore:frozen_crucible', ['III', 'ICI', 'III'], {
    I: 'gscore:regolith_ice',
    C: 'exdeorum:oak_crucible'
  }).id(ID('frozen_crucible'))

  event.shaped('gscore:glacial_vat', ['FFF', 'FBF', 'FFF'], {
    F: 'gscore:frozen_crucible',
    B: 'exdeorum:stone_barrel'
  }).id(ID('glacial_vat'))

  // ---------------------------------------------------------------- ère 1 : Le Moulin de l'atmosphère
  const ROTOR = 'gscore:incomplete_wind_rotor'
  const rotorStep = (type, extra) => Object.assign({ type: type, results: [{ id: ROTOR }] }, extra)
  event.custom({
    type: 'create:sequenced_assembly',
    ingredient: { item: 'create:windmill_bearing' },
    transitional_item: { id: ROTOR },
    loops: 2,
    results: [
      { id: 'gscore:wind_rotor', chance: 100.0 },
      { id: 'create:andesite_alloy', chance: 10.0 }
    ],
    sequence: [
      rotorStep('create:deploying', { ingredients: [{ item: ROTOR }, { item: 'create:white_sail' }] }),
      rotorStep('create:deploying', { ingredients: [{ item: ROTOR }, { tag: 'c:plates/brass' }] }),
      rotorStep('create:pressing', { ingredients: [{ item: ROTOR }] })
    ]
  }).id(ID('wind_rotor'))

  // 12 rotors, 12 carters de laiton (Create Encased) et 12 carters d'andésite : un réseau de 6 x 6 assembleurs mécaniques.
  event.custom({
    type: 'create:mechanical_crafting',
    accept_mirrored: false,
    category: 'misc',
    key: {
      R: { item: 'gscore:wind_rotor' },
      B: { item: 'createcasing:brass_gearbox' },
      A: { item: 'create:andesite_casing' }
    },
    pattern: ['RBARBA', 'BARBAR', 'RBARBA', 'BARBAR', 'RBARBA', 'BARBAR'],
    result: { count: 1, id: 'gscore:atmosphere_mill' }
  }).id(ID('atmosphere_mill'))

  // ---------------------------------------------------------------- ère 2 : La grande mine d'ysorite
  // L'ysorite se forge : deux lingots d'acier, de la poudre de nickel (veines de l'excavatrice) et du coke, au four à arc.
  event.custom({
    type: 'immersiveengineering:arc_furnace',
    additives: [{ tag: 'c:dusts/nickel' }, { tag: 'c:dusts/coal_coke' }],
    energy: 204800,
    input: { basePredicate: { tag: 'c:ingots/steel' }, count: 2 },
    results: [{ count: 1, id: 'gscore:ysorite_ingot' }],
    slag: { tag: 'c:slag' },
    time: 400
  }).id(ID('ysorite_ingot'))

  event.custom({
    type: 'immersiveengineering:blueprint',
    category: 'components',
    inputs: [
      { basePredicate: { item: 'gscore:ysorite_ingot' }, count: 12 },
      { basePredicate: { item: 'gscore:valve_circuit' }, count: 2 },
      { basePredicate: { item: 'immersiveengineering:fluid_pump' }, count: 2 },
      { basePredicate: { item: 'immersiveengineering:component_steel' }, count: 4 },
      { basePredicate: { item: 'immersiveengineering:heavy_engineering' }, count: 2 },
      { basePredicate: { item: 'immersiveengineering:light_engineering' }, count: 2 }
    ],
    result: { id: 'gscore:ysorite_drillhead', count: 1 }
  }).id(ID('ysorite_drillhead'))

  // ---------------------------------------------------------------- ère 3 : L'Arche verte
  event.custom({
    type: 'ars_nouveau:enchanting_apparatus',
    keepNbtOfReagent: false,
    reagent: { item: 'gscore:terraforming_pylon' },
    pedestalItems: [
      { item: 'naturesaura:infused_iron' },
      { item: 'naturesaura:infused_iron' },
      { item: 'naturesaura:gold_leaf' },
      { item: 'naturesaura:gold_leaf' },
      { item: 'ars_nouveau:source_gem' },
      { item: 'ars_nouveau:source_gem' },
      { item: 'botanypots:terracotta_botany_pot' },
      { item: 'botanypots:terracotta_botany_pot' }
    ],
    result: { id: 'gscore:aura_keystone', count: 1 },
    sourceCost: 2000
  }).id(ID('aura_keystone'))

  event.custom({
    type: 'ars_nouveau:enchanting_apparatus',
    keepNbtOfReagent: false,
    reagent: { item: 'gscore:biosphere_seed' },
    pedestalItems: [
      { item: 'gscore:aura_keystone' }, { item: 'gscore:aura_keystone' },
      { item: 'gscore:aura_keystone' }, { item: 'gscore:aura_keystone' },
      { item: 'gscore:aura_keystone' }, { item: 'gscore:aura_keystone' },
      { item: 'gscore:aura_keystone' }, { item: 'gscore:aura_keystone' }
    ],
    result: { id: 'gscore:green_ark', count: 1 },
    sourceCost: 8000
  }).id(ID('green_ark'))

  // ---------------------------------------------------------------- ère 4 : La centrale de la Magnétosphère
  event.custom({
    type: 'mekanism:metallurgic_infusing',
    chemical_input: { amount: 40, tag: 'mekanism:diamond' },
    item_input: { count: 1, item: 'gscore:magnetic_coil' },
    output: { count: 1, id: 'gscore:field_stabilizer' },
    per_tick_usage: false
  }).id(ID('field_stabilizer'))

  event.custom({
    type: 'powah:energizing',
    energy: 20000000,
    ingredients: [
      { item: 'gscore:field_stabilizer' },
      { item: 'gscore:field_stabilizer' },
      { item: 'gscore:field_stabilizer' },
      { item: 'gscore:field_stabilizer' },
      { item: 'mekanismgenerators:fission_fuel_assembly' },
      { item: 'mekanismgenerators:turbine_rotor' }
    ],
    result: { id: 'gscore:magnetosphere_plant', count: 1 }
  }).id(ID('magnetosphere_plant'))

  // ---------------------------------------------------------------- ère 5 : L'archive ouverte
  event.custom({
    type: 'ae2:inscriber',
    mode: 'press',
    ingredients: {
      top: { item: 'ae2:printed_logic_processor' },
      middle: { item: 'gscore:decoded_fragment' },
      bottom: { item: 'ae2:printed_silicon' }
    },
    result: { id: 'gscore:archive_plate', count: 1 }
  }).id(ID('archive_plate'))

  event.shaped('gscore:open_archive', ['PCP', 'DQD', 'PCP'], {
    P: 'gscore:archive_plate',
    C: 'computercraft:computer_advanced',
    D: 'advancedperipherals:peripheral_casing',
    Q: 'advanced_ae:quantum_alloy'
  }).id(ID('open_archive'))

  // ---------------------------------------------------------------- ère 6 : Le Réacteur-Cœur
  const slot = obj => ({ consume: true, ingredient: obj })
  event.custom({
    type: 'draconicevolution:fusion_crafting',
    catalyst: { item: 'draconicevolution:awakened_core' },
    ingredients: [
      slot({ item: 'draconicevolution:reactor_core' }),
      slot({ item: 'gscore:synthesis_core' }),
      slot({ item: 'gscore:synthesis_core' }),
      slot({ item: 'mekanism:ultimate_induction_cell' }),
      slot({ item: 'mekanism:ultimate_induction_cell' }),
      slot({ item: 'mekanism:ultimate_induction_provider' }),
      slot({ item: 'alchemistry:fusion_chamber_controller' }),
      slot({ item: 'gscore:resonance_alloy' })
    ],
    result: { id: 'gscore:heart_reactor', count: 1 },
    techLevel: 'draconic',
    totalEnergy: 1000000000
  }).id(ID('heart_reactor'))
})
