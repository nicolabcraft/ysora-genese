// Create Ore Excavation : les veines du mod sont infinies par défaut (réglé en finies dans la config) et
// couvrent tout l'overworld. On ferme ce qui contourne le monde d'Ysora :
//  - veines de diamant, de diamant durci, d'émeraude : Ysora n'a ni émeraude ni diamant de surface ;
//  - veine de netherite : le débris antique arriverait sans passer par le Manteau d'Ysora ;
//  - veine d'eau et extracteur d'eau : eau infinie sans la pluie de l'ère 2.
// La foreuse (grosse machine de Create) exige un circuit à lampes (ère 2) à la place du déversoir.

ServerEvents.recipes(event => {
  ;['diamond', 'hardened_diamond', 'emerald', 'netherite'].forEach(v => {
    event.remove({ id: 'createoreexcavation:ore_vein_type/' + v })
    event.remove({ id: 'createoreexcavation:drilling/' + v })
  })
  event.remove({ id: 'createoreexcavation:ore_vein_type/water' })
  event.remove({ id: 'createoreexcavation:extractor/water' })

  event.remove({ id: 'createoreexcavation:drilling_machine' })
  event.custom({
    type: 'create:mechanical_crafting',
    accept_mirrored: true,
    category: 'misc',
    key: {
      B: { tag: 'c:storage_blocks/brass' },
      C: { item: 'create:brass_casing' },
      D: { item: 'create:mechanical_drill' },
      F: { item: 'create:brass_tunnel' },
      '@': { item: 'gscore:valve_circuit' },
      b: { tag: 'c:plates/brass' },
      e: { item: 'create:electron_tube' },
      m: { item: 'create:precision_mechanism' },
      s: { item: 'create:sturdy_sheet' },
      t: { item: 'create:copper_casing' }
    },
    pattern: ['BbtbB', 'be@eb', 'CmDmF', 'bsssb', 'BbbbB'],
    result: { count: 1, id: 'createoreexcavation:drilling_machine' }
  }).id('gscore:mods/createoreexcavation/drilling_machine')
})
