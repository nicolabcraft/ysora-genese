// AE2 Additions (ère 4-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/ae2additions/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Émetteur récepteur sans fil : un processeur ionique.
  redo('ae2additions:blocks/wireless_transceiver', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"item": "ae2:fluix_crystal"}, "b": {"item": "ae2:engineering_processor"}, "c": {"item": "ae2:wireless_receiver"}, "d": {"tag": "c:gems/diamond"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@ba", "cdc", "aba"], "result": {"count": 1, "id": "ae2additions:me_wireless_transceiver"}})
  // Cellule de fluides 4096k : un alliage de Résonance.
  redo('ae2additions:cells/fluid/4096k', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"item": "ae2:quartz_glass"}, "b": {"item": "ae2:fluix_dust"}, "c": {"item": "ae2additions:cell_component_4096"}, "d": {"tag": "c:ingots/copper"}, "@": {"item": "gscore:resonance_alloy"}}, "pattern": ["@ba", "bcb", "ddd"], "result": {"count": 1, "id": "ae2additions:fluid_storage_cell_4096"}})
  // Cellule de fluides 16384k : un fragment décodé.
  redo('ae2additions:cells/fluid/16384k', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"item": "ae2:quartz_glass"}, "b": {"item": "ae2:fluix_dust"}, "c": {"item": "ae2additions:cell_component_16384"}, "d": {"tag": "c:ingots/copper"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@ba", "bcb", "ddd"], "result": {"count": 1, "id": "ae2additions:fluid_storage_cell_16384"}})
  // Cellule chimique 4096k : un alliage de Résonance.
  redo('ae2additions:cells/chemical/4096k', {"neoforge:conditions": [{"type": "neoforge:and", "values": [{"type": "neoforge:mod_loaded", "modid": "appmek"}]}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"item": "ae2:quartz_glass"}, "b": {"item": "ae2:fluix_dust"}, "c": {"item": "ae2additions:cell_component_4096"}, "d": {"tag": "c:ingots/osmium"}, "@": {"item": "gscore:resonance_alloy"}}, "pattern": ["@ba", "bcb", "ddd"], "result": {"count": 1, "id": "ae2additions:chemical_storage_cell_4096"}})
  // Cellule chimique 16384k : un fragment décodé.
  redo('ae2additions:cells/chemical/16384k', {"neoforge:conditions": [{"type": "neoforge:and", "values": [{"type": "neoforge:mod_loaded", "modid": "appmek"}]}], "type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"item": "ae2:quartz_glass"}, "b": {"item": "ae2:fluix_dust"}, "c": {"item": "ae2additions:cell_component_16384"}, "d": {"tag": "c:ingots/osmium"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@ba", "bcb", "ddd"], "result": {"count": 1, "id": "ae2additions:chemical_storage_cell_16384"}})

  // Disques de fluides (R1 P0-2). Les recettes du jar exigent AE2 Things, absent du pack : les disques
  // restaient sans source. On refait le boîtier (un processeur ionique au centre, ère 4) puis chaque disque
  // en sans forme : boîtier + composant de cellule. Les gros disques reprennent le verrou des cellules
  // de fluides : alliage de Résonance pour 4096k, fragment décodé pour 16384k et 65536k.
  const gs = (id, recipe) => event.custom(recipe).id('gscore:mods/ae2additions/' + id)
  gs('disk_fluid_housing', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"item": "ae2:quartz_glass"}, "b": {"tag": "c:dusts/redstone"}, "d": {"tag": "c:ingots/netherite"}, "e": {"tag": "c:gems/lapis"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["aba", "b@b", "ded"], "result": {"count": 1, "id": "ae2additions:disk_fluid_housing"}})
  const disks = [
    ['1k', 'ae2:cell_component_1k', null],
    ['4k', 'ae2:cell_component_4k', null],
    ['16k', 'ae2:cell_component_16k', null],
    ['64k', 'ae2:cell_component_64k', null],
    ['256k', 'ae2:cell_component_256k', null],
    ['1024k', 'ae2additions:cell_component_1024', null],
    ['4096k', 'ae2additions:cell_component_4096', 'gscore:resonance_alloy'],
    ['16384k', 'ae2additions:cell_component_16384', 'gscore:decoded_fragment'],
    ['65536k', 'ae2additions:cell_component_65536', 'gscore:decoded_fragment']
  ]
  disks.forEach(([size, component, gate]) => {
    const ingredients = [{"item": "ae2additions:disk_fluid_housing"}, {"item": component}]
    if (gate) ingredients.push({"item": gate})
    gs('disk_fluid_' + size, {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ingredients, "result": {"count": 1, "id": "ae2additions:disk_fluid_" + size}})
  })
})
