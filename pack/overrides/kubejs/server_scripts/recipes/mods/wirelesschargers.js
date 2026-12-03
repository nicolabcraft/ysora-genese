// Wireless Chargers (ère 3-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/wirelesschargers/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Chargeur de joueur : un circuit organique dans un coin vide.
  redo('wirelesschargers:basic_wireless_player_charger', {"type": "minecraft:crafting_shaped", "pattern": ["@A ", "BCB", "BDB"], "key": {"A": {"tag": "c:ingots/gold"}, "B": {"tag": "c:ingots/iron"}, "C": {"tag": "c:ender_pearls"}, "D": {"tag": "c:storage_blocks/redstone"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "wirelesschargers:basic_wireless_player_charger"}})
  // Chargeur de blocs : un circuit organique dans un coin vide.
  redo('wirelesschargers:basic_wireless_block_charger', {"type": "minecraft:crafting_shaped", "pattern": ["@A ", "BCB", "BDB"], "key": {"A": {"tag": "c:dusts/glowstone"}, "B": {"tag": "c:ingots/iron"}, "C": {"tag": "c:ender_pearls"}, "D": {"tag": "c:storage_blocks/redstone"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "wirelesschargers:basic_wireless_block_charger"}})
  // Chargeur de joueur avancé : un processeur ionique dans un coin vide.
  redo('wirelesschargers:advanced_wireless_player_charger', {"type": "minecraft:crafting_shaped", "pattern": ["@A ", "BCB", "DED"], "key": {"A": {"tag": "c:dusts/glowstone"}, "B": {"tag": "c:ingots/gold"}, "C": {"item": "wirelesschargers:basic_wireless_player_charger"}, "D": {"item": "minecraft:blaze_powder"}, "E": {"tag": "c:storage_blocks/redstone"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "wirelesschargers:advanced_wireless_player_charger"}})
  // Chargeur de blocs avancé : un processeur ionique dans un coin vide.
  redo('wirelesschargers:advanced_wireless_block_charger', {"type": "minecraft:crafting_shaped", "pattern": ["@A ", "BCB", "DED"], "key": {"A": {"tag": "c:dusts/glowstone"}, "B": {"tag": "c:ingots/iron"}, "C": {"item": "wirelesschargers:basic_wireless_block_charger"}, "D": {"item": "minecraft:blaze_powder"}, "E": {"tag": "c:storage_blocks/redstone"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "wirelesschargers:advanced_wireless_block_charger"}})
})
