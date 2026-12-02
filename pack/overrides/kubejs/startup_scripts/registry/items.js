// Ysora : Genèse - objets propres au pack (espace de noms "gscore", celui du mod compagnon).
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

  // Grandes œuvres : un grand projet par ère, qui combine plusieurs mods. Chaque œuvre est un ingrédient du palier suivant du Cœur
  // (le Moteur Stellaire pour la dernière). Détail : docs/grandes-oeuvres.md, recettes : recipes/grandes_oeuvres.js.
  event.create('gscore:frozen_crucible')                                    // ère 0 : segment de la Cuve glacée
  event.create('gscore:glacial_vat').rarity('uncommon').maxStackSize(16)    // ère 0 : La Cuve glacée
  event.create('gscore:incomplete_wind_rotor').maxStackSize(1)              // ère 1 : étape Create du rotor
  event.create('gscore:wind_rotor')                                         // ère 1 : segment du Moulin de l'atmosphère
  event.create('gscore:atmosphere_mill').rarity('uncommon').maxStackSize(16) // ère 1 : Le Moulin de l'atmosphère
  event.create('gscore:ysorite_ingot')                                      // ère 2 : segment de la grande mine
  event.create('gscore:ysorite_drillhead').rarity('rare').maxStackSize(16)  // ère 2 : La grande mine d'ysorite
  event.create('gscore:aura_keystone')                                      // ère 3 : segment de l'Arche verte
  event.create('gscore:green_ark').rarity('rare').maxStackSize(16)          // ère 3 : L'Arche verte
  event.create('gscore:field_stabilizer')                                   // ère 4 : segment de la centrale
  event.create('gscore:magnetosphere_plant').rarity('rare').maxStackSize(16) // ère 4 : La centrale de la Magnétosphère
  event.create('gscore:archive_plate')                                      // ère 5 : segment de l'archive
  event.create('gscore:open_archive').rarity('epic').maxStackSize(16)       // ère 5 : L'archive ouverte
  event.create('gscore:heart_reactor').rarity('epic').maxStackSize(16)      // ère 6 : Le Réacteur-Cœur

  // Composants mécaniques (Create + IE), utilisés par les machines de manutention et la robotique
  event.create('gscore:precision_bearing')
  event.create('gscore:incomplete_servo_actuator').maxStackSize(1)
  event.create('gscore:servo_actuator').rarity('uncommon')
})
