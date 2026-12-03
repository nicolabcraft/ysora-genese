// Mob Grinding Utils (ère 3-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/mob_grinding_utils/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Générateur d'entités : un processeur ionique remplace un bloc de redstone.
  redo('mob_grinding_utils:recipe_entity_spawner', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"item": "minecraft:ender_eye"}, "I": {"tag": "c:storage_blocks/iron"}, "P": {"item": "minecraft:piston"}, "X": {"item": "mob_grinding_utils:solid_xp_block"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["EEE", "X@X", "IPI"], "result": {"count": 1, "id": "mob_grinding_utils:entity_spawner"}})
  // Scie à mobs : un circuit à lampes remplace un bloc de redstone.
  redo('mob_grinding_utils:recipe_saw', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "c:gems/diamond"}, "I": {"tag": "c:storage_blocks/iron"}, "S": {"item": "minecraft:iron_sword"}, "V": {"item": "mob_grinding_utils:spikes"}, "@": {"item": "gscore:valve_circuit"}}, "pattern": ["SDS", "V@V", "DID"], "result": {"count": 1, "id": "mob_grinding_utils:saw"}})
  // Entonnoir d'absorption : un circuit organique dans un coin vide.
  redo('mob_grinding_utils:recipe_absorption_hopper', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"item": "minecraft:ender_eye"}, "H": {"item": "minecraft:hopper"}, "O": {"tag": "c:obsidians"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@E ", " O ", "OHO"], "result": {"count": 1, "id": "mob_grinding_utils:absorption_hopper"}})
  // Amélioration de hauteur du générateur : un processeur ionique remplace un œuf.
  redo('mob_grinding_utils:recipe_spawner_upgrade_height', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "minecraft:blaze_powder"}, "E": {"item": "minecraft:egg"}, "X": {"type": "mob_grinding_utils:fluid", "advanced": false, "value": {"Amount": 1000, "Tag": "c:experience"}}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@BE", "EXE", "EBE"], "result": {"count": 1, "id": "mob_grinding_utils:spawner_upgrade_height"}})
  // Amélioration de largeur du générateur : un processeur ionique remplace un œuf.
  redo('mob_grinding_utils:recipe_spawner_upgrade_width', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "minecraft:blaze_powder"}, "E": {"item": "minecraft:egg"}, "X": {"type": "mob_grinding_utils:fluid", "advanced": false, "value": {"Amount": 1000, "Tag": "c:experience"}}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@EE", "BXB", "EEE"], "result": {"count": 1, "id": "mob_grinding_utils:spawner_upgrade_width"}})
  // Inhibiteur d'Ender : un circuit organique dans un coin vide.
  redo('mob_grinding_utils:recipe_ender_inhibitor', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"item": "minecraft:ender_eye"}, "G": {"tag": "c:dusts/glowstone"}, "I": {"tag": "c:ingots/iron"}, "R": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@R ", "IEI", " G "], "result": {"count": 1, "id": "mob_grinding_utils:ender_inhibitor_on"}})
})
