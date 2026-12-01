// Ère 5 : Éveil. Elle se prépare au palier Magnétosphère : fusées vers les lunes (Ad Astra),
// gardiens à vaincre (Cataclysm), Fragments d'Architecte décodés à l'orbe de Powah.
// Composant pivot : Clé de Porte. Le palier 5 active les Portes des Architectes.

ServerEvents.recipes(event => {
  const ID = path => `galactic:era5/${path}`

  event.custom({
    type: 'powah:energizing',
    energy: 2000000,
    ingredients: [
      { item: 'galactic:architect_fragment' },
      { item: 'galactic:ionic_processor' }
    ],
    result: { id: 'galactic:decoded_fragment', count: 1 }
  }).id(ID('decoded_fragment'))

  event.shaped('galactic:gate_key', ['DOD', 'RCR', 'DOD'], {
    D: 'galactic:decoded_fragment',
    O: 'ad_astra:desh_plate',
    R: 'galactic:resonance_alloy',
    C: 'galactic:magnetic_coil'
  }).id(ID('gate_key'))
})
