// Botany Pots Tiers (ère 4-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/botanypotstiers/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Amélioration élite : un processeur ionique.
  redo('botanypotstiers:elite_upgrade', {"bookshelf:load_conditions": [{"type": "botanypotstiers:config", "property": "can_craft_elite_basic_pots"}], "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["BBA", " @ "], "key": {"B": {"item": "minecraft:iron_block"}, "A": {"item": "minecraft:ender_pearl"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "botanypotstiers:elite_upgrade", "count": 1}})
  // Amélioration méga : un fragment décodé.
  redo('botanypotstiers:mega_upgrade', {"bookshelf:load_conditions": [{"type": "botanypotstiers:config", "property": "can_craft_mega_basic_pots"}], "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["BBA", " @ "], "key": {"B": {"item": "minecraft:netherite_block"}, "A": {"item": "minecraft:enchanted_golden_apple"}, "@": {"item": "gscore:decoded_fragment"}}, "result": {"id": "botanypotstiers:mega_upgrade", "count": 1}})
})
