// Blocs propres au pack définis en KubeJS. Les blocs du monde (régolithe) sont dans le mod gscore.

StartupEvents.registry('block', event => {
  event.create('galactic:regolith_glass')
    .glassSoundType()
    .hardness(0.3)
    .resistance(0.3)
    .defaultCutout()
    .notSolid()
    .transparent(true)
    .suffocating(false)
    .viewBlocking(false)
    .tagBlock('c:glass_blocks')
    .tagItem('c:glass_blocks')

  event.create('galactic:hull_plating')                  // bloc décoratif de la Méridienne
    .soundType('metal')
    .hardness(3.0)
    .resistance(6.0)
    .requiresTool(true)
    .tagBlock('minecraft:mineable/pickaxe')
    .tagBlock('minecraft:needs_stone_tool')
})
