// Mystical Agradditions (ère 6).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// Les graines de ressource de base ne changent pas (mysticalagriculture.js) ; ici les cruxes du palier insanium.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/mysticalagradditions/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Crux de draconium éveillé : un noyau de Synthèse.
  redo('mysticalagradditions:awakened_draconium_crux', {"type": "crafting_shaped", "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "draconicevolution"}, {"type": "mysticalagriculture:crop_enabled", "crop": "mysticalagradditions:awakened_draconium"}], "pattern": ["@HE", "WDW", "EWE"], "key": {"E": {"item": "mysticalagradditions:insanium_essence"}, "H": {"item": "draconicevolution:dragon_heart"}, "W": {"item": "draconicevolution:awakened_draconium_block"}, "D": {"tag": "c:storage_blocks/diamond"}, "@": {"item": "gscore:synthesis_core"}}, "result": {"id": "mysticalagradditions:awakened_draconium_crux"}})
  // Crux d'œuf de dragon : un noyau de Synthèse.
  redo('mysticalagradditions:dragon_egg_crux', {"type": "crafting_shaped", "neoforge:conditions": [{"type": "mysticalagriculture:crop_enabled", "crop": "mysticalagradditions:dragon_egg"}], "pattern": ["@CE", "CDC", "ECE"], "key": {"E": {"item": "mysticalagradditions:insanium_essence"}, "C": {"item": "mysticalagradditions:dragon_scale"}, "D": {"tag": "c:storage_blocks/diamond"}, "@": {"item": "gscore:synthesis_core"}}, "result": {"id": "mysticalagradditions:dragon_egg_crux"}})
  // Crux d'esprit de Gaïa : un noyau de Synthèse.
  redo('mysticalagradditions:gaia_spirit_crux', {"type": "crafting_shaped", "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "botania"}, {"type": "mysticalagriculture:crop_enabled", "crop": "mysticalagradditions:gaia_spirit"}], "pattern": ["@HE", "WDW", "EWE"], "key": {"E": {"item": "mysticalagradditions:insanium_essence"}, "H": {"item": "botania:terrasteel_block"}, "W": {"item": "botania:gaia_ingot"}, "D": {"tag": "c:storage_blocks/diamond"}, "@": {"item": "gscore:synthesis_core"}}, "result": {"id": "mysticalagradditions:gaia_spirit_crux"}})
  // Terre labourée insanium : un noyau de Synthèse ajouté.
  redo('mysticalagradditions:insanium_farmland', {"type": "crafting_shapeless", "group": "mysticalagriculture:farmland", "ingredients": [{"item": "mysticalagradditions:insanium_essence"}, {"item": "minecraft:farmland"}, {"item": "gscore:synthesis_core"}], "result": {"id": "mysticalagradditions:insanium_farmland"}})
})
