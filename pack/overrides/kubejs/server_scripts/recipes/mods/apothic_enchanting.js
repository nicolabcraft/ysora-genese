// Apothic Enchanting (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/apothic_enchanting/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Table d'enchantement apothique : un circuit organique.
  redo('apothic_enchanting:apothic_enchanting_table', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "apothic_enchanting", "key": {"D": {"item": "minecraft:diamond"}, "O": {"item": "minecraft:obsidian"}, "T": {"tag": "apothic_enchanting:tomes"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@T ", "DOD", "OOO"], "result": {"count": 1, "id": "apothic_enchanting:apothic_enchanting_table"}})
  // Bibliothèque : un processeur ionique.
  redo('apothic_enchanting:library', {"type": "minecraft:crafting_shaped", "group": "lemons", "pattern": ["@SC", "STS", "CSC"], "key": {"C": {"item": "minecraft:ender_chest"}, "S": {"tag": "apothic_enchanting:infused_shelves"}, "T": {"item": "minecraft:enchanting_table"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "apothic_enchanting:library", "count": 1}})
  // Étagère draconique de l'End : un fragment décodé.
  redo('apothic_enchanting:draconic_endshelf', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "apothic_enchanting", "key": {"D": {"item": "minecraft:dragon_head"}, "E": {"tag": "c:ender_pearls"}, "N": {"item": "apothic_enchanting:endshelf"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@D ", "ENE", "EEE"], "result": {"count": 1, "id": "apothic_enchanting:draconic_endshelf"}})
  // Étagère profonde résonante : un processeur ionique.
  redo('apothic_enchanting:echoing_deepshelf', {"type": "minecraft:crafting_shaped", "group": "lemons", "pattern": ["@E ", " B ", "CCC"], "key": {"E": {"item": "minecraft:echo_shard"}, "B": {"item": "apothic_enchanting:deepshelf"}, "C": {"tag": "minecraft:candles"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "apothic_enchanting:echoing_deepshelf", "count": 1}})
  // Étagère infernale flamboyante : une bobine magnétique.
  redo('apothic_enchanting:blazing_hellshelf', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "apothic_enchanting", "key": {"B": {"item": "minecraft:blaze_powder"}, "F": {"item": "minecraft:fire_charge"}, "I": {"item": "apothic_enchanting:infused_hellshelf"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@F ", "FIF", "BBB"], "result": {"count": 1, "id": "apothic_enchanting:blazing_hellshelf"}})
  // Étagère de perles de l'End : un circuit organique.
  redo('apothic_enchanting:pearl_endshelf', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "apothic_enchanting", "key": {"D": {"item": "apothic_enchanting:endshelf"}, "E": {"item": "minecraft:end_rod"}, "N": {"tag": "c:ender_pearls"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["E@E", "NDN", "E E"], "result": {"count": 1, "id": "apothic_enchanting:pearl_endshelf"}})
})
