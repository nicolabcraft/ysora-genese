// Assauts de brèche : catalyseurs et perles de portail (Gateways to Eternity 5.1.0), lot K2-01 à K2-03.
// Les 24 assauts des Dériveurs (8 thèmes en 3 tailles) et les 6 assauts de boss sont dans data/gateways/gateways/gscore/.
// Chaque perle exige le catalyseur de sa taille et le composant de l'ère la plus haute entre celle du thème et celle du catalyseur :
// petit = ère 2 (circuit à lampes), moyen = ère 3 (circuit organique), grand = ère 4 (processeur ionique ou alliage de Résonance).
// Les trois perles d'origine refondues dans recipes/mods/gateways.js ne sont pas touchées.

ServerEvents.recipes(event => {
  const ID = path => `gscore:gateways/${path}`

  // ---------------------------------------------------------------- Catalyseurs (K2-02)
  // Petit (ère 2) : atelier, un circuit à lampes entouré de cuivre et de redstone.
  event.shaped('gscore:catalyst_small', [' R ', 'CVC', ' R '], {
    R: '#c:dusts/redstone',
    C: '#c:ingots/copper',
    V: 'gscore:valve_circuit'
  }).id(ID('catalyst_small'))

  // Moyen (ère 3) : appareil d'enchantement d'Ars Nouveau, un circuit organique et de la spiruline.
  event.custom({
    type: 'ars_nouveau:enchanting_apparatus',
    keepNbtOfReagent: false,
    reagent: { item: 'gscore:catalyst_small' },
    pedestalItems: [
      { item: 'gscore:organic_circuit' },
      { item: 'ars_nouveau:source_gem' },
      { item: 'ars_nouveau:source_gem' },
      { item: 'gscore:spirulina_mat' }
    ],
    result: { id: 'gscore:catalyst_medium', count: 1 },
    sourceCost: 1500
  }).id(ID('catalyst_medium'))

  // Grand (ère 4) : orbe d'énergie de Powah, un processeur ionique et un alliage de Résonance.
  event.custom({
    type: 'powah:energizing',
    energy: 4000000,
    ingredients: [
      { item: 'gscore:catalyst_medium' },
      { item: 'gscore:ionic_processor' },
      { item: 'gscore:resonance_alloy' }
    ],
    result: { id: 'gscore:catalyst_large', count: 1 }
  }).id(ID('catalyst_large'))

  // ---------------------------------------------------------------- Perles des assauts des Dériveurs (K2-01)
  // [thème, taille (0 petite, 1 moyenne, 2 grande), ère effective, composant d'ère, matière A, matière B]
  const PERLES = [
    ["maree", 0, 2, "gscore:valve_circuit", {"item": "minecraft:rotten_flesh"}, {"tag": "c:ingots/copper"}],
    ["maree", 1, 3, "gscore:organic_circuit", {"item": "minecraft:rotten_flesh"}, {"tag": "c:ingots/copper"}],
    ["maree", 2, 4, "gscore:ionic_processor", {"item": "minecraft:rotten_flesh"}, {"tag": "c:ingots/copper"}],
    ["pillards", 0, 2, "gscore:valve_circuit", {"item": "minecraft:arrow"}, {"tag": "c:ingots/iron"}],
    ["pillards", 1, 3, "gscore:organic_circuit", {"item": "minecraft:arrow"}, {"tag": "c:ingots/iron"}],
    ["pillards", 2, 4, "gscore:ionic_processor", {"item": "minecraft:arrow"}, {"tag": "c:ingots/iron"}],
    ["gouffre", 0, 3, "gscore:organic_circuit", {"item": "undergarden:raw_dweller_meat"}, {"item": "undergarden:cloggrum_ingot"}],
    ["gouffre", 1, 3, "gscore:organic_circuit", {"item": "undergarden:raw_dweller_meat"}, {"item": "undergarden:cloggrum_ingot"}],
    ["gouffre", 2, 4, "gscore:ionic_processor", {"item": "undergarden:raw_dweller_meat"}, {"item": "undergarden:cloggrum_ingot"}],
    ["essaim", 0, 3, "gscore:organic_circuit", {"tag": "c:strings"}, {"item": "minecraft:spider_eye"}],
    ["essaim", 1, 3, "gscore:organic_circuit", {"tag": "c:strings"}, {"item": "minecraft:spider_eye"}],
    ["essaim", 2, 4, "gscore:ionic_processor", {"tag": "c:strings"}, {"item": "minecraft:spider_eye"}],
    ["forge", 0, 4, "gscore:magnetic_coil", {"tag": "c:rods/blaze"}, {"item": "minecraft:magma_cream"}],
    ["forge", 1, 4, "gscore:magnetic_coil", {"tag": "c:rods/blaze"}, {"item": "minecraft:magma_cream"}],
    ["forge", 2, 4, "gscore:magnetic_coil", {"tag": "c:rods/blaze"}, {"item": "minecraft:magma_cream"}],
    ["arcanes", 0, 4, "gscore:resonance_alloy", {"item": "irons_spellbooks:arcane_essence"}, {"item": "irons_spellbooks:magic_cloth"}],
    ["arcanes", 1, 4, "gscore:resonance_alloy", {"item": "irons_spellbooks:arcane_essence"}, {"item": "irons_spellbooks:magic_cloth"}],
    ["arcanes", 2, 4, "gscore:resonance_alloy", {"item": "irons_spellbooks:arcane_essence"}, {"item": "irons_spellbooks:magic_cloth"}],
    ["abysses", 0, 5, "gscore:decoded_fragment", {"item": "minecraft:prismarine_crystals"}, {"item": "minecraft:nautilus_shell"}],
    ["abysses", 1, 5, "gscore:decoded_fragment", {"item": "minecraft:prismarine_crystals"}, {"item": "minecraft:nautilus_shell"}],
    ["abysses", 2, 5, "gscore:decoded_fragment", {"item": "minecraft:prismarine_crystals"}, {"item": "minecraft:nautilus_shell"}],
    ["vide", 0, 5, "gscore:decoded_fragment", {"item": "minecraft:ender_pearl"}, {"item": "minecraft:chorus_fruit"}],
    ["vide", 1, 5, "gscore:decoded_fragment", {"item": "minecraft:ender_pearl"}, {"item": "minecraft:chorus_fruit"}],
    ["vide", 2, 5, "gscore:decoded_fragment", {"item": "minecraft:ender_pearl"}, {"item": "minecraft:chorus_fruit"}],
  ]
  const CATALYSEURS = ['gscore:catalyst_small', 'gscore:catalyst_medium', 'gscore:catalyst_large']
  const TAILLES = ['small', 'medium', 'large']
  // Disposition : petite 5 ingrédients, moyenne 9, grande avec deux composants d'ère.
  const FORMES = [[' A ', 'BCB', ' K '], ['ABA', 'BCB', 'AKA'], ['ABA', 'KCK', 'ABA']]
  PERLES.forEach(([theme, taille, ere, comp, a, b]) => {
    const gate = `${theme}_${TAILLES[taille]}`
    event.custom({
      type: 'gateways:gate_recipe',
      group: 'gateways',
      pattern: FORMES[taille],
      key: { A: a, B: b, C: { item: CATALYSEURS[taille] }, K: { item: comp } },
      result: { id: 'gateways:gate_pearl' },
      gateway: `gateways:gscore/${gate}`
    }).id(ID(gate))
  })

  // ---------------------------------------------------------------- Perles des assauts de boss (K2-03)
  // Une âme du boss (butin du vrai boss, loot/ames_de_boss.js), un grand catalyseur et trois composants d'ère.
  // [assaut, ère, composant d'ère, âme]
  const PERLES_BOSS = [
    ["boss_ignis", 4, "gscore:ionic_processor", "gscore:soul_ignis"],
    ["boss_monstrosity", 4, "gscore:ionic_processor", "gscore:soul_monstrosity"],
    ["boss_maledictus", 4, "gscore:ionic_processor", "gscore:soul_maledictus"],
    ["boss_ender_guardian", 5, "gscore:decoded_fragment", "gscore:soul_ender_guardian"],
    ["boss_harbinger", 5, "gscore:decoded_fragment", "gscore:soul_harbinger"],
    ["boss_ancient_remnant", 5, "gscore:decoded_fragment", "gscore:soul_ancient_remnant"],
  ]
  PERLES_BOSS.forEach(([gate, ere, comp, ame]) => {
    event.custom({
      type: 'gateways:gate_recipe',
      group: 'gateways',
      pattern: [' K ', 'KSK', ' C '],
      key: { K: { item: comp }, S: { item: ame }, C: { item: 'gscore:catalyst_large' } },
      result: { id: 'gateways:gate_pearl' },
      gateway: `gateways:gscore/${gate}`
    }).id(ID(gate))
  })
})
