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

})
