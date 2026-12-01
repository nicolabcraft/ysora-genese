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
})
