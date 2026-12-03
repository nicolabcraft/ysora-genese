// Extreme Reactors : le réacteur modulaire vient après la Magnétosphère.
// Les deux combustibles d'origine (uranium et yellorium) gardent leur voie, sans contournement de composant.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/extremereactors/' + oldId.replace(':', '_').replace(/\//g, '_'))
  }
  const controller = (fuel, component, reinforced) => ({
    type: 'minecraft:crafting_shaped', category: 'building',
    key: { C: { item: reinforced ? 'bigreactors:reinforced_reactorcasing' : 'bigreactors:basic_reactorcasing' }, D: reinforced ? { tag: 'c:storage_blocks/diamond' } : { tag: 'c:gems/diamond' }, X: { item: 'minecraft:comparator' }, Y: { tag: fuel }, '@': { item: component } },
    pattern: ['CXC', 'YDY', 'C@C'], result: { count: 1, id: reinforced ? 'bigreactors:reinforced_reactorcontroller' : 'bigreactors:basic_reactorcontroller' }
  })
  const fuelRod = fuel => ({
    type: 'minecraft:crafting_shaped', category: 'building',
    key: { G: { tag: 'c:ingots/graphite' }, L: { tag: 'c:glass_blocks' }, M: { tag: 'c:ingots/iron' }, Y: { tag: fuel }, '@': { item: 'gscore:magnetic_coil' } },
    pattern: ['MG@', 'LYL', 'MGM'], result: { count: 1, id: 'bigreactors:basic_reactorfuelrod' }
  })

  ;['uranium', 'yellorium'].forEach(fuel => {
    redo(`bigreactors:reactor/basic/controller_ingots_${fuel}`, controller(`c:ingots/${fuel}`, 'gscore:magnetic_coil', false))
    redo(`bigreactors:reactor/basic/fuelrod_ingots_${fuel}`, fuelRod(`c:ingots/${fuel}`))
    redo(`bigreactors:reactor/reinforced/controller_ingots_${fuel}`, controller(`c:ingots/${fuel}`, 'gscore:decoded_fragment', true))
  })
})
