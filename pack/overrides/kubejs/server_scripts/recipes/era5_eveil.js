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

// Portes des Architectes (mod gscore). La Clé de Porte est consommée une fois, à la fabrication
// du contrôleur : ouvrir une Porte ne coûte ensuite que de l'énergie et un objet d'accord.
ServerEvents.recipes(event => {
  event.shaped('4x gscore:gate_frame', ['SSS', 'SRS', 'SSS'], {
    S: 'minecraft:polished_deepslate',
    R: 'galactic:resonance_alloy'
  }).id('galactic:era5/gate_frame')

  event.shaped('gscore:gate_controller', ['FDF', 'CKC', 'FPF'], {
    F: 'gscore:gate_frame',
    D: 'galactic:decoded_fragment',
    C: 'galactic:magnetic_coil',
    K: 'galactic:gate_key',
    P: 'galactic:ionic_processor'
  }).id('galactic:era5/gate_controller')
})
