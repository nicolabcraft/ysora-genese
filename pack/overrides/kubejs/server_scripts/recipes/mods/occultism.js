// Refonte par mod : Occultism (ère 3-4).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/occultism/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Livre de liaison du foliot, premier esprit : un circuit organique dans la case vide. Les deux recettes (depuis le livre tabou, depuis le livre vide) sont rebranchées.
  redo('occultism:crafting/book_of_binding_foliot', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"item": "occultism:taboo_book"}, "c": {"item": "occultism:purified_ink"}, "f": {"item": "occultism:awakened_feather"}, "w": {"tag": "c:dyes/blue"}, "@": {"item": "galactic:organic_circuit"}}, "pattern": ["cwf", "wbw", "@w "], "result": {"count": 1, "id": "occultism:book_of_binding_foliot"}})
  // (variante) occultism:crafting/book_of_binding_foliot_from_empty
  redo('occultism:crafting/book_of_binding_foliot_from_empty', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"item": "occultism:book_of_binding_empty"}, "w": {"tag": "c:dyes/blue"}, "@": {"item": "galactic:organic_circuit"}}, "pattern": ["@w ", "wbw", " w "], "result": {"count": 1, "id": "occultism:book_of_binding_foliot"}})
  // Matrice dimensionnelle (stockage et dimensions miniatures) : le rituel exige en plus un circuit organique.
  redo('occultism:ritual/craft_dimensional_matrix', {"type": "occultism:ritual", "activation_item": {"item": "occultism:book_of_binding_bound_djinni"}, "duration": 150, "ingredients": [{"item": "minecraft:quartz_block"}, {"item": "minecraft:quartz_block"}, {"item": "minecraft:quartz_block"}, {"tag": "c:ender_pearls"}, {"item": "galactic:organic_circuit"}], "pentacle_id": "occultism:craft_djinni", "result": {"count": 1, "id": "occultism:dimensional_matrix"}, "ritual_dummy": {"count": 1, "id": "occultism:ritual_dummy/craft_dimensional_matrix"}, "ritual_type": "occultism:craft_with_spirit_name"})
})
