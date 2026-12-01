// Galactic Science : Genèse - objets propres au pack (espace de noms "gscore", celui du mod compagnon).
// Les noms affichés sont dans assets/gscore/lang/{fr_fr,en_us}.json.
// Textures : assets/gscore/textures/item/<id>.png (16x16).

StartupEvents.registry('item', event => {
  // Ère 0 : Naufrage
  event.create('gscore:meridian_scrap')            // ferraille de l'épave, premier métal
  event.create('gscore:hull_plate')                // plaque de coque récupérée, composant pivot de l'ère 0
  event.create('gscore:regolith_ice')              // seule source d'eau avant l'Hydrosphère
  event.create('gscore:spirulina_spores')          // trouvées au tamis, cultivées en tonneau d'eau
  event.create('gscore:spirulina_mat')             // tapis d'algues sorti du tonneau
  event.create('gscore:spirulina').food(food => food.nutrition(2).saturation(0.3).fastToEat())
  event.create('gscore:nutrient_bar').food(food => food.nutrition(6).saturation(0.6))
  event.create('gscore:survival_ration').food(food => food.nutrition(8).saturation(0.8)).maxStackSize(16)
  event.create('gscore:carbon_filter')

  // Ère 1 : Atmosphère
  event.create('gscore:incomplete_atmospheric_mechanism').maxStackSize(1)
  event.create('gscore:atmospheric_mechanism').rarity('uncommon')

  // Ère 2 : Hydrosphère (atteinte avec l'industrie d'IE et la pression de PneumaticCraft)
  event.create('gscore:valve_circuit')            // circuit à lampes, pivot électrique
  event.create('gscore:pressure_cell').rarity('uncommon')

  // Ère 3 : Biosphère (Mekanism, Industrial Foregoing, Ars Nouveau)
  event.create('gscore:organic_circuit').rarity('uncommon')   // pivot vivant : électronique et Résonance
  event.create('gscore:biosphere_seed').rarity('rare')        // graine de biosphère, exigée par le Cœur

  // Ère 4 : Magnétosphère (AE2, NuclearCraft, Malum, Iron's Spells, Ad Astra)
  event.create('gscore:ionic_processor').rarity('rare')     // électronique fine, pivot technologique
  event.create('gscore:resonance_alloy').rarity('rare')     // pivot de la Résonance
  event.create('gscore:magnetic_coil')                      // bobine du générateur de magnétosphère

  // Ère 5 : Éveil (exploration spatiale, boss, Archives des Architectes)
  event.create('gscore:architect_fragment').rarity('rare')   // trouvé sur les gardiens et dans les ruines
  event.create('gscore:decoded_fragment').rarity('rare')     // fragment rechargé à l'orbe d'énergie de Powah
  event.create('gscore:gate_key').rarity('epic').maxStackSize(16)

  // Ère 6 : Synthèse
  event.create('gscore:synthesis_core').rarity('epic')

  // Consortium Hélion : monnaie des contrats (chapitre helion/contrats)
  event.create('gscore:helion_credit').maxStackSize(64)

  // Composants mécaniques (Create + IE), utilisés par les machines de manutention et la robotique
  event.create('gscore:precision_bearing')
  event.create('gscore:incomplete_servo_actuator').maxStackSize(1)
  event.create('gscore:servo_actuator').rarity('uncommon')
})
