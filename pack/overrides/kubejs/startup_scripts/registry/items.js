// Galactic Science : Genèse - objets propres au pack (espace de noms "galactic").
// Les noms affichés sont dans assets/galactic/lang/{fr_fr,en_us}.json.
// Textures : assets/galactic/textures/item/<id>.png (16x16).

StartupEvents.registry('item', event => {
  // Ère 0 : Naufrage
  event.create('galactic:meridian_scrap')            // ferraille de l'épave, premier métal
  event.create('galactic:hull_plate')                // plaque de coque récupérée, composant pivot de l'ère 0
  event.create('galactic:regolith_ice')              // seule source d'eau avant l'Hydrosphère
  event.create('galactic:spirulina_spores')          // trouvées au tamis, cultivées en tonneau d'eau
  event.create('galactic:spirulina_mat')             // tapis d'algues sorti du tonneau
  event.create('galactic:spirulina').food(food => food.nutrition(2).saturation(0.3).fastToEat())
  event.create('galactic:nutrient_bar').food(food => food.nutrition(6).saturation(0.6))
  event.create('galactic:survival_ration').food(food => food.nutrition(8).saturation(0.8)).maxStackSize(16)
  event.create('galactic:carbon_filter')

  // Ère 1 : Atmosphère
  event.create('galactic:incomplete_atmospheric_mechanism').maxStackSize(1)
  event.create('galactic:atmospheric_mechanism').rarity('uncommon')

  // Ère 2 : Hydrosphère (atteinte avec l'industrie d'IE et la pression de PneumaticCraft)
  event.create('galactic:valve_circuit')            // circuit à lampes, pivot électrique
  event.create('galactic:pressure_cell').rarity('uncommon')

  // Ère 3 : Biosphère (Mekanism, Industrial Foregoing, Ars Nouveau)
  event.create('galactic:organic_circuit').rarity('uncommon')   // pivot vivant : électronique et Résonance
  event.create('galactic:biosphere_seed').rarity('rare')        // graine de biosphère, exigée par le Cœur

  // Ère 4 : Magnétosphère (AE2, NuclearCraft, Malum, Iron's Spells, Ad Astra)
  event.create('galactic:ionic_processor').rarity('rare')     // électronique fine, pivot technologique
  event.create('galactic:resonance_alloy').rarity('rare')     // pivot de la Résonance
  event.create('galactic:magnetic_coil')                      // bobine du générateur de magnétosphère

  // Ère 5 : Éveil (exploration spatiale, boss, Archives des Architectes)
  event.create('galactic:architect_fragment').rarity('rare')   // trouvé sur les gardiens et dans les ruines
  event.create('galactic:decoded_fragment').rarity('rare')     // fragment rechargé à l'orbe d'énergie de Powah
  event.create('galactic:gate_key').rarity('epic').maxStackSize(16)

  // Ère 6 : Synthèse
  event.create('galactic:synthesis_core').rarity('epic')

  // Consortium Hélion : monnaie des contrats (chapitre helion/contrats)
  event.create('galactic:helion_credit').maxStackSize(64)

  // Composants mécaniques (Create + IE), utilisés par les machines de manutention et la robotique
  event.create('galactic:precision_bearing')
  event.create('galactic:incomplete_servo_actuator').maxStackSize(1)
  event.create('galactic:servo_actuator').rarity('uncommon')
})
