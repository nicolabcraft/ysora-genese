// Objets propres du lot K2 (contenus de données). Fichier séparé de items.js pour ne pas mêler les ajouts.
// Les noms sont dans assets/gscore_k2/lang/{fr_fr,en_us}.json, les textures dans assets/gscore/textures/item/<id>.png (16x16).
// Obtention : une recette visible, ou une entrée de GS_OBTENTION dans startup_scripts/zz_k2_obtention.js.

StartupEvents.registry('item', event => {
  // K2-02 : catalyseurs de brèche (assauts de Gateways). Petit : ère 2, moyen : ère 3, grand : ère 4.
  event.create('gscore:catalyst_small')
  event.create('gscore:catalyst_medium').rarity('uncommon')
  event.create('gscore:catalyst_large').rarity('rare')

  // K2-03 : âmes de boss. Butin garanti des boss de Cataclysm (loot/ames_de_boss.js), ingrédient de la perle de leur assaut.
  event.create('gscore:soul_ignis').rarity('rare')               // ère 4
  event.create('gscore:soul_monstrosity').rarity('rare')         // ère 4
  event.create('gscore:soul_maledictus').rarity('rare')          // ère 4
  event.create('gscore:soul_ender_guardian').rarity('epic')      // ère 5
  event.create('gscore:soul_harbinger').rarity('epic')           // ère 5
  event.create('gscore:soul_ancient_remnant').rarity('epic')     // ère 5

  // K2-05 : prédictions propres de Hostile Neural Networks (ère 5). Sorties de la chambre de simulation pour les modèles
  // de data/hostilenetworks/data_models/gscore/ ; le fabricant de butin les consomme.
  event.create('gscore:undergarden_prediction')
  event.create('gscore:cataclysm_prediction').rarity('uncommon')

  // K2-10 : pépite de la famille de l'alliage de Résonance (ère 4). Cycle de compaction dans recipes/k2_familles.js.
  event.create('gscore:resonance_alloy_nugget')
})
