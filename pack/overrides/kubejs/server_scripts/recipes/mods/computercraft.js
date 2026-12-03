// CC: Tweaked (ordinateurs) (ère 2-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/computercraft/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Ordinateur : un circuit à lampes remplace une pierre ; la pierre du monde (régolithe) suffit.
  redo('computercraft:computer_normal', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"#": {"tag": "c:stones"}, "G": {"tag": "c:glass_panes"}, "R": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:valve_circuit"}}, "pattern": ["#@#", "#R#", "#G#"], "result": {"count": 1, "id": "computercraft:computer_normal"}})
  // Ordinateur avancé : un circuit organique remplace un lingot d'or.
  redo('computercraft:computer_advanced', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"#": {"tag": "c:ingots/gold"}, "G": {"tag": "c:glass_panes"}, "R": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["#@#", "#R#", "#G#"], "result": {"count": 1, "id": "computercraft:computer_advanced"}})
  // Amélioration en ordinateur avancé : même circuit organique.
  redo('computercraft:computer_advanced_upgrade', {"type": "computercraft:transform_shaped", "category": "redstone", "function": [{"type": "computercraft:copy_components", "from": {"item": "computercraft:computer_normal"}}], "key": {"#": {"tag": "c:ingots/gold"}, "C": {"item": "computercraft:computer_normal"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["#@#", "#C#", "# #"], "result": {"count": 1, "id": "computercraft:computer_advanced"}})
  // Tortue : un circuit à lampes remplace un lingot de fer.
  redo('computercraft:turtle_normal', {"type": "computercraft:transform_shaped", "category": "redstone", "function": [{"type": "computercraft:copy_components", "from": {"item": "computercraft:computer_normal"}}], "key": {"#": {"tag": "c:ingots/iron"}, "C": {"item": "computercraft:computer_normal"}, "I": {"tag": "c:chests/wooden"}, "@": {"item": "gscore:valve_circuit"}}, "pattern": ["#@#", "#C#", "#I#"], "result": {"count": 1, "id": "computercraft:turtle_normal"}})
  // Tortue avancée : un circuit organique remplace un lingot d'or.
  redo('computercraft:turtle_advanced', {"type": "computercraft:transform_shaped", "category": "redstone", "function": [{"type": "computercraft:copy_components", "from": {"item": "computercraft:computer_advanced"}}], "key": {"#": {"tag": "c:ingots/gold"}, "C": {"item": "computercraft:computer_advanced"}, "I": {"tag": "c:chests/wooden"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["#@#", "#C#", "#I#"], "result": {"count": 1, "id": "computercraft:turtle_advanced"}})
  // Amélioration en tortue avancée : même circuit organique.
  redo('computercraft:turtle_advanced_upgrade', {"type": "computercraft:transform_shaped", "category": "redstone", "function": [{"type": "computercraft:copy_components", "from": {"item": "computercraft:turtle_normal"}}], "key": {"#": {"tag": "c:ingots/gold"}, "B": {"tag": "c:storage_blocks/gold"}, "C": {"item": "computercraft:turtle_normal"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["#@#", "#C#", " B "], "result": {"count": 1, "id": "computercraft:turtle_advanced"}})
  // Ordinateur de poche : un circuit à lampes remplace une pierre.
  redo('computercraft:pocket_computer_normal', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"#": {"tag": "c:stones"}, "A": {"item": "minecraft:golden_apple"}, "G": {"tag": "c:glass_panes"}, "@": {"item": "gscore:valve_circuit"}}, "pattern": ["#@#", "#A#", "#G#"], "result": {"count": 1, "id": "computercraft:pocket_computer_normal"}})
  // Ordinateur de poche avancé : un circuit organique remplace un lingot d'or.
  redo('computercraft:pocket_computer_advanced', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"#": {"tag": "c:ingots/gold"}, "A": {"item": "minecraft:golden_apple"}, "G": {"tag": "c:glass_panes"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["#@#", "#A#", "#G#"], "result": {"count": 1, "id": "computercraft:pocket_computer_advanced"}})
  // Modem sans fil : un circuit organique remplace une pierre (la perle d'Ender ne suffit plus).
  redo('computercraft:wireless_modem_normal', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"#": {"tag": "c:stones"}, "E": {"tag": "c:ender_pearls"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["#@#", "#E#", "###"], "result": {"count": 1, "id": "computercraft:wireless_modem_normal"}})
  // Modem sans fil avancé : un processeur ionique remplace un lingot d'or.
  redo('computercraft:wireless_modem_advanced', {"type": "minecraft:crafting_shaped", "category": "redstone", "key": {"#": {"tag": "c:ingots/gold"}, "E": {"item": "minecraft:ender_eye"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["#@#", "#E#", "###"], "result": {"count": 1, "id": "computercraft:wireless_modem_advanced"}})
  // Unification : toute pierre du monde, régolithe comprise, dans les recettes restantes (moniteur, câble, lecteur de disque, haut-parleur).
  event.replaceInput({ mod: 'computercraft' }, 'minecraft:stone', '#c:stones')
})
