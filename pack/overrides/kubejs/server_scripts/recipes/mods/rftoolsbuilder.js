// RFTools Builder : le constructeur creuse des zones entières (cartes carrière, fortune, toucher de soie) et pose
// des formes. Même palier que la foreuse laser d'Industrial Foregoing : processeur ionique (ère 4).

ServerEvents.recipes(event => {
  event.remove({ id: 'rftoolsbuilder:builder' })
  event.custom({
    type: 'minecraft:crafting_shaped',
    category: 'misc',
    key: {
      B: { item: 'minecraft:bricks' },
      F: { item: 'rftoolsbase:machine_frame' },
      o: { tag: 'c:ender_pearls' },
      r: { item: 'minecraft:redstone' },
      '@': { item: 'gscore:ionic_processor' }
    },
    pattern: ['BoB', 'rFr', 'B@B'],
    result: { count: 1, id: 'rftoolsbuilder:builder' }
  }).id('gscore:mods/rftoolsbuilder/builder')
})
