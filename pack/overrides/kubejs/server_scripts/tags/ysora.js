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
})

ServerEvents.tags('block', event => {
  event.add('minecraft:base_stone_overworld', 'gscore:regolith_stone')
})
