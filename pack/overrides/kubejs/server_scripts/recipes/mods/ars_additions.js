// Ars Additions (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/ars_additions/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Index de distorsion : un fragment décodé sur un piédestal (téléportation, comme les Waystones).
  redo('ars_additions:apparatus/warp_index', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": false, "pedestalItems": [{"item": "ars_nouveau:enchanters_eye"}, {"item": "ars_nouveau:scryers_crystal"}, {"item": "ars_nouveau:starbuncle_charm"}, {"item": "ars_nouveau:bookwyrm_charm"}, {"item": "gscore:decoded_fragment"}], "reagent": {"item": "ars_nouveau:mundane_belt"}, "result": {"count": 1, "id": "ars_additions:warp_index"}, "sourceCost": 0})
  // Index de distorsion stabilisé : un fragment décodé sur un piédestal.
  redo('ars_additions:apparatus/stabilized_warp_index', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": false, "pedestalItems": [{"item": "minecraft:netherite_ingot"}, {"item": "minecraft:nether_star"}, {"item": "minecraft:ender_chest"}, {"item": "gscore:decoded_fragment"}], "reagent": {"item": "ars_additions:warp_index"}, "result": {"count": 1, "id": "ars_additions:stabilized_warp_index"}, "sourceCost": 0})
  // Générateur de Source : un processeur ionique sur un piédestal.
  redo('ars_additions:apparatus/source_spawner', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": false, "pedestalItems": [{"item": "ars_nouveau:summon_focus"}, {"item": "ars_nouveau:conjuration_essence"}, {"item": "gscore:ionic_processor"}], "reagent": {"item": "ars_nouveau:drygmy_charm"}, "result": {"count": 1, "id": "ars_additions:source_spawner"}, "sourceCost": 0})
  // Baguette de domination avancée : une bobine magnétique sur un piédestal.
  redo('ars_additions:apparatus/advanced_dominion_wand', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": false, "pedestalItems": [{"item": "minecraft:amethyst_block"}, {"item": "minecraft:gold_ingot"}, {"item": "minecraft:gold_ingot"}, {"item": "gscore:magnetic_coil"}], "reagent": {"item": "ars_nouveau:dominion_wand"}, "result": {"count": 1, "id": "ars_additions:advanced_dominion_wand"}, "sourceCost": 0})
  // Charme d'immortalité : un alliage de Résonance sur un piédestal.
  redo('ars_additions:apparatus/undying_charm', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": false, "pedestalItems": [{"item": "minecraft:totem_of_undying"}, {"item": "minecraft:crying_obsidian"}, {"item": "minecraft:glowstone"}, {"item": "gscore:resonance_alloy"}], "reagent": {"item": "minecraft:glass_bottle"}, "result": {"count": 1, "id": "ars_additions:undying_charm"}, "sourceCost": 0})
  // Jarre d'expérience : un circuit organique sur un piédestal.
  redo('ars_additions:apparatus/xp_jar', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": false, "pedestalItems": [{"item": "ars_nouveau:allow_scroll"}, {"item": "minecraft:furnace"}, {"item": "minecraft:cobblestone"}, {"tag": "minecraft:coals"}, {"item": "minecraft:lapis_lazuli"}, {"item": "gscore:organic_circuit"}], "reagent": {"item": "minecraft:glass_bottle"}, "result": {"count": 1, "id": "ars_additions:xp_jar"}, "sourceCost": 0})
  // Guide de route : un circuit organique dans un coin vide.
  redo('ars_additions:wayfinder', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"a": {"item": "minecraft:amethyst_shard"}, "g": {"item": "minecraft:gold_ingot"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@g ", "gag", " g "], "result": {"count": 1, "id": "ars_additions:wayfinder"}})
})
