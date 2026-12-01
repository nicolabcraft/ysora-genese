// Refonte par mod : Ad Astra (ère 4-5).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/ad_astra/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Fusée de rang 1 : un processeur ionique remplace un bloc d'acier.
  redo('ad_astra:nasa_workbench/tier_1_rocket_from_nasa_workbench', {"type": "ad_astra:nasa_workbench", "ingredients": [{"item": "ad_astra:rocket_nose_cone"}, {"tag": "ad_astra:steel_blocks"}, {"tag": "ad_astra:steel_blocks"}, {"tag": "ad_astra:steel_blocks"}, {"tag": "ad_astra:steel_blocks"}, {"tag": "ad_astra:steel_blocks"}, {"item": "galactic:ionic_processor"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:steel_tank"}, {"item": "ad_astra:steel_tank"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:steel_engine"}, {"item": "ad_astra:rocket_fin"}], "result": {"count": 1, "id": "ad_astra:tier_1_rocket"}})
  // Fusée de rang 2 : un fragment décodé remplace un bloc de desh.
  redo('ad_astra:nasa_workbench/tier_2_rocket_from_nasa_workbench', {"type": "ad_astra:nasa_workbench", "ingredients": [{"item": "ad_astra:rocket_nose_cone"}, {"tag": "ad_astra:desh_blocks"}, {"tag": "ad_astra:desh_blocks"}, {"tag": "ad_astra:desh_blocks"}, {"tag": "ad_astra:desh_blocks"}, {"tag": "ad_astra:desh_blocks"}, {"item": "galactic:decoded_fragment"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:desh_tank"}, {"item": "ad_astra:desh_tank"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:desh_engine"}, {"item": "ad_astra:rocket_fin"}], "result": {"count": 1, "id": "ad_astra:tier_2_rocket"}})
  // Fusée de rang 3 : un fragment décodé et un alliage de Résonance remplacent deux blocs d'ostrum.
  redo('ad_astra:nasa_workbench/tier_3_rocket_from_nasa_workbench', {"type": "ad_astra:nasa_workbench", "ingredients": [{"item": "ad_astra:rocket_nose_cone"}, {"tag": "ad_astra:ostrum_blocks"}, {"tag": "ad_astra:ostrum_blocks"}, {"tag": "ad_astra:ostrum_blocks"}, {"tag": "ad_astra:ostrum_blocks"}, {"item": "galactic:resonance_alloy"}, {"item": "galactic:decoded_fragment"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:ostrum_tank"}, {"item": "ad_astra:ostrum_tank"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:ostrum_engine"}, {"item": "ad_astra:rocket_fin"}], "result": {"count": 1, "id": "ad_astra:tier_3_rocket"}})
  // Fusée de rang 4 : un fragment décodé et un alliage de Résonance remplacent deux blocs de calorite.
  redo('ad_astra:nasa_workbench/tier_4_rocket_from_nasa_workbench', {"type": "ad_astra:nasa_workbench", "ingredients": [{"item": "ad_astra:rocket_nose_cone"}, {"tag": "ad_astra:calorite_blocks"}, {"tag": "ad_astra:calorite_blocks"}, {"tag": "ad_astra:calorite_blocks"}, {"tag": "ad_astra:calorite_blocks"}, {"item": "galactic:resonance_alloy"}, {"item": "galactic:decoded_fragment"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:calorite_tank"}, {"item": "ad_astra:calorite_tank"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:calorite_engine"}, {"item": "ad_astra:rocket_fin"}], "result": {"count": 1, "id": "ad_astra:tier_4_rocket"}})
})
