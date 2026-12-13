// Infobulles des objets du lot K2 (textes dans assets/gscore_k2/lang, clé tooltip.gscore.<id>).
ItemEvents.modifyTooltips(event => {
  const ids = [
    'catalyst_small', 'catalyst_medium', 'catalyst_large',
    'soul_ignis', 'soul_monstrosity', 'soul_maledictus', 'soul_ender_guardian', 'soul_harbinger', 'soul_ancient_remnant',
    'undergarden_prediction', 'cataclysm_prediction',
    'resonance_alloy_nugget', 'resonance_alloy_block'
  ]
  const TROPHEES = [
    'naufrage', 'atmosphere', 'hydrosphere', 'biosphere', 'magnetosphere', 'eveil', 'synthese',
    'cuve', 'moulin', 'mine', 'arche', 'centrale', 'archive', 'reacteur',
    'crater_guardian', 'ignis', 'monstrosity', 'maledictus', 'ender_guardian', 'harbinger', 'ancient_remnant'
  ]
  for (const nom of TROPHEES) ids.push(`trophy_${nom}`)
  for (const id of ids) {
    event.add(`gscore:${id}`, Text.translatable(`tooltip.gscore.${id}`).gray())
  }
})
