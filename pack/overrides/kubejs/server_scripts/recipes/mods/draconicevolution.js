// Refonte par mod : Draconic Evolution (ère 6).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/draconicevolution/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Noyau de fusion : un fragment décodé remplace un bloc de lapis.
  redo('draconicevolution:machines/crafting_core', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": {"tag": "c:storage_blocks/lapis"}, "B": {"tag": "c:gems/diamond"}, "C": {"item": "draconicevolution:draconium_core"}, "@": {"item": "galactic:decoded_fragment"}}, "pattern": ["@BA", "BCB", "ABA"], "result": {"count": 1, "id": "draconicevolution:crafting_core"}})
  // Cœur de réacteur : un noyau de synthèse s'ajoute aux ingrédients de la fusion.
  redo('draconicevolution:machines/reactor_core', {"type": "draconicevolution:fusion_crafting", "catalyst": {"item": "draconicevolution:chaos_shard"}, "ingredients": [{"consume": true, "ingredient": {"tag": "c:ingots/draconium_awakened"}}, {"consume": true, "ingredient": {"tag": "c:ingots/draconium"}}, {"consume": true, "ingredient": {"tag": "c:ingots/draconium_awakened"}}, {"consume": true, "ingredient": {"tag": "c:ingots/draconium"}}, {"consume": true, "ingredient": {"tag": "c:ingots/draconium_awakened"}}, {"consume": true, "ingredient": {"tag": "c:ingots/draconium"}}, {"consume": true, "ingredient": {"tag": "c:ingots/draconium_awakened"}}, {"consume": true, "ingredient": {"item": "draconicevolution:large_chaos_frag"}}, {"consume": true, "ingredient": {"item": "draconicevolution:large_chaos_frag"}}, {"consume": true, "ingredient": {"item": "galactic:synthesis_core"}}], "result": {"count": 1, "id": "draconicevolution:reactor_core"}, "techLevel": "chaotic", "totalEnergy": 64000000})
})
