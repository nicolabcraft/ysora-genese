// Refonte par mod : Sophisticated Storage, Sophisticated Backpacks et Functional Storage (ère 1-3).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/storage/' + oldId.split(':')[1].replace(/\//g, '_'))
  }


  // Paliers or et diamant : un lingot d'acier remplace un lingot d'or ou une gemme (ère 3).
  redo('sophisticatedstorage:basic_to_diamond_tier_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "c:gems/diamond"}, "T": {"item": "sophisticatedstorage:basic_to_gold_tier_upgrade"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["DDD", "DTD", "DD@"], "result": {"count": 1, "id": "sophisticatedstorage:basic_to_diamond_tier_upgrade"}})
  redo('sophisticatedstorage:basic_to_gold_tier_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": {"tag": "c:ingots/gold"}, "T": {"item": "sophisticatedstorage:basic_to_iron_tier_upgrade"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["GGG", "GTG", "GG@"], "result": {"count": 1, "id": "sophisticatedstorage:basic_to_gold_tier_upgrade"}})
  redo('sophisticatedstorage:copper_to_diamond_tier_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "c:gems/diamond"}, "T": {"item": "sophisticatedstorage:copper_to_gold_tier_upgrade"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["DDD", "DTD", "DD@"], "result": {"count": 1, "id": "sophisticatedstorage:copper_to_diamond_tier_upgrade"}})
  redo('sophisticatedstorage:copper_to_gold_tier_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": {"tag": "c:ingots/gold"}, "T": {"item": "sophisticatedstorage:copper_to_iron_tier_upgrade"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["GGG", "GTG", "GG@"], "result": {"count": 1, "id": "sophisticatedstorage:copper_to_gold_tier_upgrade"}})
  redo('sophisticatedstorage:gold_to_diamond_tier_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "c:gems/diamond"}, "L": {"item": "minecraft:lever"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["DDD", "DLD", "DD@"], "result": {"count": 1, "id": "sophisticatedstorage:gold_to_diamond_tier_upgrade"}})
  redo('sophisticatedstorage:iron_to_diamond_tier_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "c:gems/diamond"}, "T": {"item": "sophisticatedstorage:iron_to_gold_tier_upgrade"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["DDD", "DTD", "DD@"], "result": {"count": 1, "id": "sophisticatedstorage:iron_to_diamond_tier_upgrade"}})
  redo('sophisticatedstorage:iron_to_gold_tier_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": {"tag": "c:ingots/gold"}, "L": {"item": "minecraft:lever"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["GGG", "GLG", "GG@"], "result": {"count": 1, "id": "sophisticatedstorage:iron_to_gold_tier_upgrade"}})
  redo('sophisticatedbackpacks:diamond_backpack', {"type": "sophisticatedbackpacks:backpack_upgrade", "category": "misc", "key": {"B": {"item": "sophisticatedbackpacks:gold_backpack"}, "D": {"tag": "c:gems/diamond"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["DDD", "DBD", "DD@"], "result": {"count": 1, "id": "sophisticatedbackpacks:diamond_backpack"}})
  redo('sophisticatedbackpacks:gold_backpack', {"type": "sophisticatedbackpacks:backpack_upgrade", "category": "misc", "key": {"B": {"item": "sophisticatedbackpacks:iron_backpack"}, "G": {"tag": "c:ingots/gold"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["GGG", "GBG", "GG@"], "result": {"count": 1, "id": "sophisticatedbackpacks:gold_backpack"}})
  redo('functionalstorage:diamond_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"tag": "c:storage_blocks/diamond"}, "C": {"tag": "c:chests/wooden"}, "D": {"item": "functionalstorage:gold_upgrade"}, "I": {"tag": "c:gems/diamond"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["IBI", "CDC", "IB@"], "result": {"count": 1, "id": "functionalstorage:diamond_upgrade"}})
  redo('functionalstorage:gold_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"tag": "c:storage_blocks/gold"}, "C": {"tag": "c:chests/wooden"}, "D": {"item": "functionalstorage:copper_upgrade"}, "I": {"tag": "c:ingots/gold"}, "@": {"tag": "c:ingots/steel"}}, "pattern": ["IBI", "CDC", "B@B"], "result": {"count": 1, "id": "functionalstorage:gold_upgrade"}})
})
