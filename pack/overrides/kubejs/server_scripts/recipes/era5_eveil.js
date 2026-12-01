// Ère 5 : Éveil. Elle se prépare au palier Magnétosphère : fusées vers les lunes (Ad Astra),
// gardiens à vaincre (Cataclysm), Fragments d'Architecte décodés à l'orbe de Powah.
// Composant pivot : Clé de Porte. Le palier 5 active les Portes des Architectes.

ServerEvents.recipes(event => {
  const ID = path => `gscore:era5/${path}`

  event.custom({
    type: 'powah:energizing',
    energy: 2000000,
    ingredients: [
      { item: 'gscore:architect_fragment' },
      { item: 'gscore:ionic_processor' }
    ],
    result: { id: 'gscore:decoded_fragment', count: 1 }
  }).id(ID('decoded_fragment'))

  event.shaped('gscore:gate_key', ['DOD', 'RCR', 'DOD'], {
    D: 'gscore:decoded_fragment',
    O: 'ad_astra:desh_plate',
    R: 'gscore:resonance_alloy',
    C: 'gscore:magnetic_coil'
  }).id(ID('gate_key'))
})

// Portes des Architectes (mod gscore). La Clé de Porte est consommée une fois, à la fabrication
// du contrôleur : ouvrir une Porte ne coûte ensuite que de l'énergie et un objet d'accord.
ServerEvents.recipes(event => {
  event.shaped('4x gscore:gate_frame', ['SSS', 'SRS', 'SSS'], {
    S: 'minecraft:polished_deepslate',
    R: 'gscore:resonance_alloy'
  }).id('gscore:era5/gate_frame')

  event.shaped('gscore:gate_controller', ['FDF', 'CKC', 'FPF'], {
    F: 'gscore:gate_frame',
    D: 'gscore:decoded_fragment',
    C: 'gscore:magnetic_coil',
    K: 'gscore:gate_key',
    P: 'gscore:ionic_processor'
  }).id('gscore:era5/gate_controller')
})
