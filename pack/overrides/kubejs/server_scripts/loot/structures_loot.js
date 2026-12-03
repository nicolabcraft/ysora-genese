// Les ruines d'Ysora donnent de la récupération, jamais un raccourci vers la fin du jeu.

LootJS.modifiers(event => {
  const forbidden = [
    'minecraft:diamond',
    'minecraft:diamond_block',
    'minecraft:diamond_sword',
    'minecraft:diamond_pickaxe',
    'minecraft:diamond_axe',
    'minecraft:diamond_shovel',
    'minecraft:diamond_hoe',
    'minecraft:diamond_helmet',
    'minecraft:diamond_chestplate',
    'minecraft:diamond_leggings',
    'minecraft:diamond_boots',
    'minecraft:netherite_ingot',
    'minecraft:netherite_scrap',
    'minecraft:netherite_sword',
    'minecraft:netherite_pickaxe',
    'minecraft:netherite_axe',
    'minecraft:netherite_shovel',
    'minecraft:netherite_hoe',
    'minecraft:netherite_helmet',
    'minecraft:netherite_chestplate',
    'minecraft:netherite_leggings',
    'minecraft:netherite_boots',
    'minecraft:elytra',
    'minecraft:totem_of_undying',
    'minecraft:shulker_shell'
  ]

  const tables = [
    /^dungeons_arise:chests\/.*/,
    /^mvs:chests\/.*/,
    /^repurposed_structures:chests\/.*/,
    /^betterdungeons:chests\/.*/,
    /^block_factorys_bosses:chests\/.*/
  ]

  for (const table of tables) {
    const modifier = event.addTableModifier(table)
    for (const item of forbidden) modifier.removeLoot(item)
  }

  event.addTableModifier(/^dungeons_arise:chests\/(abandoned_temple|plague_asylum)\/.*/)
    .addLoot('2x gscore:meridian_scrap')
  event.addTableModifier(/^mvs:chests\/(castle_ruins|statue_ruins)\/.*/)
    .addLoot('gscore:survival_ration')
  event.addTableModifier(/^betterdungeons:chests\/.*/)
    .addLoot('gscore:nutrient_bar')
})
