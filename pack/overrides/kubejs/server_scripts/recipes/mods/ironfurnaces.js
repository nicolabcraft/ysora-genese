// Iron Furnaces : les trois paliers « modded » (prévus pour All The Mods, sans recette ici) deviennent les fours d'Ysora.
// Noms et textures : kubejs/assets/ironfurnaces (lang, textures). Vitesses : config/ironfurnaces-common.toml (valeurs du mod).
//   allthemodium -> Four en ysorite    (ère 2, lingot d'ysorite de la Mine)     5 ticks, 16 objets à la fois
//   vibranium    -> Four de résonance  (ère 4, alliage de résonance)            3 ticks, 32 objets
//   unobtainium  -> Four stellaire     (ère 6, carter stellaire, noyau de Synthèse) 1 tick, 64 objets
// Les fours de base du mod (fer à netherite) ne changent pas. Chaque palier part du four précédent ;
// l'amélioration (clic accroupi sur un four posé) a la même recette avec un ingrédient à la place du four.

ServerEvents.recipes(event => {
  const ID = (p) => 'gscore:mods/ironfurnaces/' + p
  // Recettes d'origine (lingots et blocs d'All The Mods, absents) : deux améliorations se chargent quand même, à vide.
  ;['allthemodium', 'vibranium', 'unobtainium'].forEach(m => {
    event.remove({ id: 'ironfurnaces:furnaces/' + m + '_furnace' })
    event.remove({ id: 'ironfurnaces:upgrades/upgrade_' + m })
  })

  event.shaped('ironfurnaces:allthemodium_furnace', ['Y#Y', '#X#', 'Y#Y'], {
    Y: 'gscore:ysorite_ingot',
    '#': 'gscore:valve_circuit',
    X: '#c:furnaces/netherite'
  }).id(ID('ysorite_furnace'))
  event.shaped('ironfurnaces:upgrade_allthemodium', ['Y#Y', '#X#', 'Y#Y'], {
    Y: 'gscore:ysorite_ingot',
    '#': 'gscore:valve_circuit',
    X: '#ironfurnaces:netherite_upgrade_crafting'
  }).id(ID('upgrade_ysorite'))

  event.shaped('ironfurnaces:vibranium_furnace', ['R#R', '#X#', 'R#R'], {
    R: 'gscore:resonance_alloy',
    '#': 'gscore:magnetic_coil',
    X: 'ironfurnaces:allthemodium_furnace'
  }).id(ID('resonance_furnace'))
  event.shaped('ironfurnaces:upgrade_vibranium', ['R#R', '#X#', 'R#R'], {
    R: 'gscore:resonance_alloy',
    '#': 'gscore:magnetic_coil',
    X: 'gscore:ysorite_ingot'
  }).id(ID('upgrade_resonance'))

  event.shaped('ironfurnaces:unobtainium_furnace', ['CSC', '#X#', 'C#C'], {
    C: 'gscore:stellar_casing',
    S: 'gscore:synthesis_core',
    '#': 'gscore:decoded_fragment',
    X: 'ironfurnaces:vibranium_furnace'
  }).id(ID('stellar_furnace'))
  event.shaped('ironfurnaces:upgrade_unobtainium', ['CSC', '#X#', 'C#C'], {
    C: 'gscore:stellar_casing',
    S: 'gscore:synthesis_core',
    '#': 'gscore:decoded_fragment',
    X: 'gscore:resonance_alloy'
  }).id(ID('upgrade_stellar'))
})
