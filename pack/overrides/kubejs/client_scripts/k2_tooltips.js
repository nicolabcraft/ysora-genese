// Infobulles des objets du lot K2 (textes dans assets/gscore_k2/lang, clé tooltip.gscore.<id>).
ItemEvents.modifyTooltips(event => {
  const ids = [
    'catalyst_small', 'catalyst_medium', 'catalyst_large'
  ]
  for (const id of ids) {
    event.add(`gscore:${id}`, Text.translatable(`tooltip.gscore.${id}`).gray())
  }
})
