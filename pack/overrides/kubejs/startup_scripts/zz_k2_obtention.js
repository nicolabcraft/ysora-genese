// Obtention des objets du lot K2 sans recette, vue depuis JEI (voir obtention.js pour le principe).
// Ce fichier porte le préfixe zz_ : il se charge après obtention.js, qui crée global.GS_OBTENTION. Les textes
// (jei.gscore.info.<nom>) sont dans assets/gscore_k2/lang.
global.GS_OBTENTION = global.GS_OBTENTION || {}
Object.assign(global.GS_OBTENTION, {
  // K2-03 : âmes de boss
  soul_ignis: "butin d'Ignis",
  soul_monstrosity: "butin de la Monstruosité de Netherite",
  soul_maledictus: "butin de Maledictus",
  soul_ender_guardian: "butin du Gardien de l'Ender",
  soul_harbinger: "butin de l'Annonciateur",
  soul_ancient_remnant: "butin du Vestige antique",
  // K2-05 : prédictions de Hostile Neural Networks
  undergarden_prediction: "sortie de la chambre de simulation",
  cataclysm_prediction: "sortie de la chambre de simulation",
  // K2-07 : trophées (les six trophées de boss de Cataclysm ont une recette visible)
  trophy_naufrage: "récompense de quête",
  trophy_atmosphere: "récompense de quête",
  trophy_hydrosphere: "récompense de quête",
  trophy_biosphere: "récompense de quête",
  trophy_magnetosphere: "récompense de quête",
  trophy_eveil: "récompense de quête",
  trophy_synthese: "récompense de quête",
  trophy_cuve: "récompense de quête",
  trophy_moulin: "récompense de quête",
  trophy_mine: "récompense de quête",
  trophy_arche: "récompense de quête",
  trophy_centrale: "récompense de quête",
  trophy_archive: "récompense de quête",
  trophy_reacteur: "récompense de quête",
  trophy_crater_guardian: "butin de boss"
})
