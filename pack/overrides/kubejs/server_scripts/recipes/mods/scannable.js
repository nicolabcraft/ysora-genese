// Scannable : le scanneur montre minerais, coffres et créatures à travers les murs. Même palier que la foreuse
// d'échantillons d'IE : processeur ionique (ère 4). Les modules (minerais rares, etc.) ne servent qu'avec le scanneur.

ServerEvents.recipes(event => {
  event.remove({ id: 'scannable:scanner' })
  event.custom({
    type: 'minecraft:crafting_shaped',
    category: 'equipment',
    group: 'scanner',
    key: {
      b: { item: 'minecraft:iron_bars' },
      g: { tag: 'c:ingots/gold' },
      i: { tag: 'c:ingots/iron' },
      q: { tag: 'c:gems/quartz' },
      r: { tag: 'c:dusts/redstone' },
      '@': { item: 'gscore:ionic_processor' }
    },
    pattern: ['i@i', 'brb', 'gqg'],
    result: { count: 1, id: 'scannable:scanner' }
  }).id('gscore:mods/scannable/scanner')
})
