// The Undergarden : le catalyseur ouvre le portail. Avec une perle d'Ender, du cuivre et de la pierre, la dimension
// (minerais, flore, créatures) serait ouverte dès l'ère 0. Palier : circuit à lampes (ère 2, ruines des Architectes).

ServerEvents.recipes(event => {
  event.remove({ id: 'undergarden:catalyst' })
  event.custom({
    type: 'minecraft:crafting_shaped',
    category: 'equipment',
    key: {
      C: { tag: 'c:ingots/copper' },
      E: { tag: 'c:ender_pearls' },
      S: { tag: 'c:stones' },
      '@': { item: 'gscore:valve_circuit' }
    },
    pattern: ['CSC', 'SES', 'C@C'],
    result: { count: 1, id: 'undergarden:catalyst' }
  }).id('gscore:mods/undergarden/catalyst')
})
