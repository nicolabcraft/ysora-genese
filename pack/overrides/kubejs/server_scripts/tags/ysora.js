// Tags qui font entrer les blocs d'Ysora dans les recettes vanilla et des mods.

ServerEvents.tags('item', event => {
  // La pierre de régolithe pavée sert de pierre : four, outils, recettes de pierre.
  event.add('minecraft:stone_crafting_materials', 'gscore:cobbled_regolith_stone')
  event.add('minecraft:stone_tool_materials', 'gscore:cobbled_regolith_stone')
  event.add('c:cobblestones', 'gscore:cobbled_regolith_stone')
  event.add('c:stones', 'gscore:regolith_stone')
  event.add('c:sands', 'gscore:regolith')
  // Le verre de régolithe est un verre incolore : accepté par les recettes qui demandent du verre.
  event.add('c:glass_blocks/colorless', 'gscore:regolith_glass')
  // Le lingot d'ysorite (four à arc d'IE) porte les tags de lingot, pour les recettes et les tâches de quête par tag.
  event.add('c:ingots', 'gscore:ysorite_ingot')
  event.add('c:ingots/ysorite', 'gscore:ysorite_ingot')
  // Table de décraft de Twilight Forest : ses recettes de démontage rendraient des composants d'ère à qui défait un objet fabriqué
  // avec eux. Le tag des ingrédients interdits (fourni par le mod) reçoit les dix composants d'ère : aucun n'est rendu par le décraft.
  event.add('twilightforest:banned_uncrafting_ingredients', [
    'gscore:hull_plate', 'gscore:atmospheric_mechanism', 'gscore:valve_circuit', 'gscore:pressure_cell', 'gscore:organic_circuit',
    'gscore:ionic_processor', 'gscore:magnetic_coil', 'gscore:resonance_alloy', 'gscore:decoded_fragment', 'gscore:synthesis_core'
  ])
  // Voiles du moulin de Create : le cadre de voile (sans laine) fait tourner le moulin comme la voile blanche. La quête du moulin accepte les deux.
  event.add('gscore:windmill_sails', ['create:sail_frame', 'create:white_sail'])
})

ServerEvents.tags('block', event => {
  event.add('minecraft:base_stone_overworld', 'gscore:regolith_stone')
})
