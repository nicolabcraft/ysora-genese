// Refonte par mod : Oritech (ère 4).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/oritech/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Pulvérisateur (machine de base) : un circuit à lampes remplace un lingot de fer.
  redo('oritech:crafting/pulverizer', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"tag": "c:storage_blocks/copper"}, "c": {"tag": "c:ingots/nickel"}, "f": {"item": "minecraft:iron_ingot"}, "s": {"item": "oritech:motor"}, "@": {"item": "galactic:valve_circuit"}}, "pattern": ["f@f", "fcf", "sbs"], "result": {"count": 1, "id": "oritech:pulverizer_block"}})
  // (variante) oritech:crafting/pulverizeralt
  redo('oritech:crafting/pulverizeralt', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"tag": "oritech:plating"}, "c": {"tag": "c:ingots/nickel"}, "f": {"item": "minecraft:iron_ingot"}, "s": {"item": "oritech:motor"}, "@": {"item": "galactic:valve_circuit"}}, "pattern": ["f@f", "fcf", "sbs"], "result": {"count": 1, "id": "oritech:pulverizer_block"}})
  // Fonderie : un circuit à lampes remplace un lingot de cuivre.
  redo('oritech:crafting/foundry', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"item": "minecraft:cauldron"}, "c": {"item": "oritech:motor"}, "f": {"tag": "c:ingots/copper"}, "s": {"tag": "c:ingots/electrum"}, "@": {"item": "galactic:valve_circuit"}}, "pattern": ["f@f", "fcf", "sbs"], "result": {"count": 1, "id": "oritech:foundry_block"}})
  // Centrifugeuse : un circuit à lampes remplace une fiole.
  redo('oritech:crafting/centrifuge', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"tag": "oritech:plating"}, "c": {"tag": "c:ingots/steel"}, "f": {"item": "minecraft:glass_bottle"}, "m": {"item": "oritech:motor"}, "s": {"item": "oritech:processing_unit"}, "@": {"item": "galactic:valve_circuit"}}, "pattern": ["f@f", "mcm", "sbs"], "result": {"count": 1, "id": "oritech:centrifuge_block"}})
  // (variante) oritech:crafting/centrifugealt
  redo('oritech:crafting/centrifugealt', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"item": "oritech:motor"}, "c": {"item": "oritech:motor"}, "f": {"item": "minecraft:glass_bottle"}, "m": {"tag": "c:ingots/copper"}, "s": {"tag": "c:storage_blocks/iron"}, "@": {"item": "galactic:valve_circuit"}}, "pattern": ["f@f", "mcm", "sbs"], "result": {"count": 1, "id": "oritech:centrifuge_block"}})
  // Four électrique : un circuit à lampes remplace un lingot de cuivre.
  redo('oritech:crafting/electricfurnace', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"tag": "c:player_workstations/furnaces"}, "c": {"tag": "c:ingots/electrum"}, "f": {"tag": "c:ingots/copper"}, "m": {"tag": "c:silicon"}, "s": {"item": "oritech:magnetic_coil"}, "@": {"item": "galactic:valve_circuit"}}, "pattern": ["f@f", "mcm", "sbs"], "result": {"count": 1, "id": "oritech:powered_furnace_block"}})
  // (variante) oritech:crafting/electricfurnacealt
  redo('oritech:crafting/electricfurnacealt', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"tag": "c:player_workstations/furnaces"}, "c": {"tag": "c:ingots/electrum"}, "f": {"tag": "c:ingots/copper"}, "m": {"tag": "c:ingots/platinum"}, "s": {"item": "oritech:magnetic_coil"}, "@": {"item": "galactic:valve_circuit"}}, "pattern": ["f@f", "mcm", "sbs"], "result": {"count": 1, "id": "oritech:powered_furnace_block"}})
  // Assembleur (machine avancée) : un processeur ionique remplace un lingot de cuivre.
  redo('oritech:crafting/assembler', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"item": "minecraft:blast_furnace"}, "c": {"item": "oritech:adamant_ingot"}, "f": {"tag": "c:ingots/copper"}, "m": {"item": "minecraft:crafter"}, "s": {"item": "oritech:motor"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["f@f", "mcm", "sbs"], "result": {"count": 1, "id": "oritech:assembler_block"}})
  // (variante) oritech:crafting/assembleralt
  redo('oritech:crafting/assembleralt', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"tag": "oritech:plating"}, "c": {"item": "oritech:adamant_ingot"}, "f": {"tag": "c:ingots/copper"}, "m": {"item": "minecraft:crafter"}, "s": {"item": "oritech:motor"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["f@f", "mcm", "sbs"], "result": {"count": 1, "id": "oritech:assembler_block"}})
  // Forge atomique : un processeur ionique remplace un bloc de blindage.
  redo('oritech:crafting/atomicforge', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"tag": "oritech:plating"}, "c": {"item": "oritech:enderic_compound"}, "f": {"item": "oritech:flux_gate"}, "m": {"tag": "c:plates/plastic"}, "s": {"item": "oritech:duratium_ingot"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["fsf", "mcm", "bb@"], "result": {"count": 1, "id": "oritech:atomic_forge_block"}})
  // Bras laser : un processeur ionique remplace un bloc de blindage.
  redo('oritech:crafting/laserarm', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"tag": "oritech:plating"}, "c": {"tag": "c:ingots/electrum"}, "f": {"tag": "c:carbon_fibre"}, "m": {"item": "oritech:motor"}, "s": {"item": "oritech:enderic_lens"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["fsf", "mcm", "bb@"], "result": {"count": 1, "id": "oritech:laser_arm_block"}})
  // Enchanteur : un processeur ionique remplace un livre.
  redo('oritech:crafting/enchanter', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"item": "oritech:duratium_ingot"}, "c": {"item": "oritech:enchantment_catalyst_block"}, "f": {"item": "minecraft:book"}, "s": {"item": "oritech:energite_ingot"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["f@f", "fcf", "sbs"], "result": {"count": 1, "id": "oritech:enchanter_block"}})
})
