// Ender IO : machines industrielles et automatisation d'âmes.
// Les conduits restent libres : seuls les machines qui transforment ou créent des ressources sont verrouillées.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/enderio/' + oldId.replace(':', '_'))
  }

  // Broyage à l'ère 2, alliages à l'ère 3.
  redo('enderio:sag_mill', {
    type: 'minecraft:crafting_shaped', category: 'misc',
    key: { F: { item: 'gscore:valve_circuit' }, G: { tag: 'c:gears/iron' }, I: { tag: 'c:ingots/iron' }, O: { tag: 'c:obsidians' }, P: { item: 'minecraft:piston' }, V: { item: 'enderio:void_chassis' } },
    pattern: ['GFG', 'IVI', 'OPO'], result: { count: 1, id: 'enderio:sag_mill' }
  })
  redo('enderio:alloy_smelter', {
    type: 'minecraft:crafting_shaped', category: 'misc',
    key: { F: { item: 'minecraft:furnace' }, G: { tag: 'c:gears/iron' }, I: { tag: 'c:ingots/iron' }, O: { tag: 'c:obsidians' }, V: { item: 'enderio:void_chassis' }, '@': { item: 'gscore:organic_circuit' } },
    pattern: ['GFG', 'FVF', '@OI'], result: { count: 1, id: 'enderio:alloy_smelter' }
  })

  // La capture et la fabrication d'âmes restent après les Portes des Architectes.
  redo('enderio:soul_binder', {
    type: 'minecraft:crafting_shaped', category: 'misc',
    key: { C: { item: 'enderio:ensouled_chassis' }, G: { tag: 'c:gears/energized' }, I: { tag: 'c:ingots/soularium' }, V: { type: 'enderio:empty_soul_storage', item: 'enderio:soul_vial' }, Z: { item: 'enderio:z_logic_controller' }, '@': { item: 'gscore:decoded_fragment' } },
    pattern: ['I@V', 'GCG', 'IZI'], result: { count: 1, id: 'enderio:soul_binder' }
  })
  redo('enderio:powered_spawner', {
    type: 'enderio:shaped_entity_storage', category: 'misc',
    key: { B: { item: 'enderio:broken_spawner' }, C: { item: 'enderio:ensouled_chassis' }, I: { tag: 'c:ingots/soularium' }, V: { tag: 'c:gems/vibrant_crystal' }, Z: { item: 'enderio:z_logic_controller' }, '@': { item: 'gscore:decoded_fragment' } },
    pattern: ['IBI', 'ICI', 'VZ@'], result: { count: 1, id: 'enderio:powered_spawner' }
  })
})
