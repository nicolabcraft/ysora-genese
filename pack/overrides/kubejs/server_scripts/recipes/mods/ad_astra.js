// Refonte par mod : Ad Astra (ère 4-5).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/ad_astra/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Fusée de rang 1 : un processeur ionique remplace un bloc d'acier.
  redo('ad_astra:nasa_workbench/tier_1_rocket_from_nasa_workbench', {"type": "ad_astra:nasa_workbench", "ingredients": [{"item": "ad_astra:rocket_nose_cone"}, {"tag": "ad_astra:steel_blocks"}, {"tag": "ad_astra:steel_blocks"}, {"tag": "ad_astra:steel_blocks"}, {"tag": "ad_astra:steel_blocks"}, {"tag": "ad_astra:steel_blocks"}, {"item": "gscore:ionic_processor"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:steel_tank"}, {"item": "ad_astra:steel_tank"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:steel_engine"}, {"item": "ad_astra:rocket_fin"}], "result": {"count": 1, "id": "ad_astra:tier_1_rocket"}})
  // Fusée de rang 2 : un fragment décodé remplace un bloc de desh.
  redo('ad_astra:nasa_workbench/tier_2_rocket_from_nasa_workbench', {"type": "ad_astra:nasa_workbench", "ingredients": [{"item": "ad_astra:rocket_nose_cone"}, {"tag": "ad_astra:desh_blocks"}, {"tag": "ad_astra:desh_blocks"}, {"tag": "ad_astra:desh_blocks"}, {"tag": "ad_astra:desh_blocks"}, {"tag": "ad_astra:desh_blocks"}, {"item": "gscore:decoded_fragment"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:desh_tank"}, {"item": "ad_astra:desh_tank"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:desh_engine"}, {"item": "ad_astra:rocket_fin"}], "result": {"count": 1, "id": "ad_astra:tier_2_rocket"}})
  // Fusée de rang 3 : un fragment décodé et un alliage de Résonance remplacent deux blocs d'ostrum.
  redo('ad_astra:nasa_workbench/tier_3_rocket_from_nasa_workbench', {"type": "ad_astra:nasa_workbench", "ingredients": [{"item": "ad_astra:rocket_nose_cone"}, {"tag": "ad_astra:ostrum_blocks"}, {"tag": "ad_astra:ostrum_blocks"}, {"tag": "ad_astra:ostrum_blocks"}, {"tag": "ad_astra:ostrum_blocks"}, {"item": "gscore:resonance_alloy"}, {"item": "gscore:decoded_fragment"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:ostrum_tank"}, {"item": "ad_astra:ostrum_tank"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:ostrum_engine"}, {"item": "ad_astra:rocket_fin"}], "result": {"count": 1, "id": "ad_astra:tier_3_rocket"}})
  // Fusée de rang 4 : un fragment décodé et un alliage de Résonance remplacent deux blocs de calorite.
  redo('ad_astra:nasa_workbench/tier_4_rocket_from_nasa_workbench', {"type": "ad_astra:nasa_workbench", "ingredients": [{"item": "ad_astra:rocket_nose_cone"}, {"tag": "ad_astra:calorite_blocks"}, {"tag": "ad_astra:calorite_blocks"}, {"tag": "ad_astra:calorite_blocks"}, {"tag": "ad_astra:calorite_blocks"}, {"item": "gscore:resonance_alloy"}, {"item": "gscore:decoded_fragment"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:calorite_tank"}, {"item": "ad_astra:calorite_tank"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:rocket_fin"}, {"item": "ad_astra:calorite_engine"}, {"item": "ad_astra:rocket_fin"}], "result": {"count": 1, "id": "ad_astra:tier_4_rocket"}})
})

// Respirer sur Ysora (jalon 9) : l'air d'Ysora est irrespirable (data/ad_astra/planets/earth.json), donc la survie passe
// par l'oxygène d'Ad Astra. Ces huit recettes d'origine demandent de l'acier, du desh ou du diamant : elles sont refaites
// avec des matériaux d'Ysora (plaque de coque, fer de la ferraille, verre de régolithe, filtre à carbone) et, pour les
// machines, le mécanisme atmosphérique de l'ère 1. Les fusées gardent leurs recettes (acier, desh, composants d'ère) :
// le verrou de progression ne bouge pas. L'oxygène vient de l'arbre (gscore:oxygen_collector) tant que la planète n'a
// pas atteint l'Hydrosphère : la recette eau -> oxygène est dans data/ad_astra/recipe/oxygen_loading, conditionnée au palier 2.
ServerEvents.recipes(event => {
  const ID = path => `gscore:ad_astra/${path}`
  const redo = (output, build) => {
    event.remove({ output: output })
    build(output)
  }

  // Combinaison complète : casque, combinaison (elle porte le réservoir d'oxygène), pantalon, bottes.
  redo('ad_astra:space_helmet', out => event.shaped(out, ['IPI', 'IGI'], {
    I: 'minecraft:iron_ingot', P: 'gscore:hull_plate', G: 'gscore:regolith_glass'
  }).id(ID('space_helmet')))
  redo('ad_astra:space_suit', out => event.shaped(out, ['I I', 'CPC', 'IWI'], {
    I: 'minecraft:iron_ingot', C: 'gscore:carbon_filter', P: 'gscore:hull_plate', W: '#minecraft:wool'
  }).id(ID('space_suit')))
  redo('ad_astra:space_pants', out => event.shaped(out, ['III', 'W W', 'I I'], {
    I: 'minecraft:iron_ingot', W: '#minecraft:wool'
  }).id(ID('space_pants')))
  redo('ad_astra:space_boots', out => event.shaped(out, ['W W', 'I I'], {
    I: 'minecraft:iron_ingot', W: '#minecraft:wool'
  }).id(ID('space_boots')))

  // Générateur à charbon : de quoi tenir sans l'éclat d'étoile, dès l'ère 0.
  redo('ad_astra:coal_generator', out => event.shaped(out, ['III', 'CFC', 'IPI'], {
    I: 'minecraft:iron_ingot', C: '#minecraft:coals', F: 'minecraft:furnace', P: 'gscore:hull_plate'
  }).id(ID('coal_generator')))

  // Panneau solaire : l'énergie durable, à l'ère 1 (mécanisme atmosphérique de Create).
  redo('ad_astra:solar_panel', out => event.shaped(out, ['GGG', 'CRC', 'IMI'], {
    G: 'gscore:regolith_glass', C: 'minecraft:copper_ingot', R: 'minecraft:redstone',
    I: 'minecraft:iron_ingot', M: 'gscore:atmospheric_mechanism'
  }).id(ID('solar_panel')))

  // Chargeur d'oxygène et distributeur d'oxygène : le second distributeur se fabrique, à l'ère 1.
  redo('ad_astra:oxygen_loader', out => event.shaped(out, ['IMI', 'C|C', 'IRI'], {
    I: 'minecraft:iron_ingot', M: 'gscore:atmospheric_mechanism', C: 'gscore:carbon_filter',
    '|': 'minecraft:lightning_rod', R: 'minecraft:redstone_block'
  }).id(ID('oxygen_loader')))
  redo('ad_astra:oxygen_distributor', out => event.shaped(out, ['GCG', 'PLP', 'IMI'], {
    G: 'gscore:regolith_glass', C: 'gscore:carbon_filter', P: 'gscore:hull_plate', L: 'ad_astra:oxygen_loader',
    I: 'minecraft:iron_ingot', M: 'gscore:atmospheric_mechanism'
  }).id(ID('oxygen_distributor')))
})
