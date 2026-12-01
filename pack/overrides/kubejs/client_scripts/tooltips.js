// Infobulles traduites des objets du pack.
ItemEvents.modifyTooltips(event => {
  for (const id of ['regolith_ice', 'spirulina_spores', 'atmospheric_mechanism', 'valve_circuit']) {
    event.add(`galactic:${id}`, Text.translatable(`tooltip.galactic.${id}`).gray())
  }
})
