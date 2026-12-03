// Ars Elemental (ère 4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/ars_elemental/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Relais élémentaire : un circuit organique sur un piédestal.
  redo('ars_elemental:air_relay', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": false, "pedestalItems": [{"item": "ars_nouveau:air_essence"}, {"item": "ars_nouveau:air_essence"}, {"tag": "c:gems/diamond"}, {"tag": "c:gems/diamond"}, {"item": "gscore:organic_circuit"}], "reagent": {"item": "ars_nouveau:relay_warp"}, "result": {"count": 1, "id": "ars_elemental:air_relay"}, "sourceCost": 0})
  // Focus élémentaire : une bobine magnétique sur un piédestal.
  redo('ars_elemental:air_focus', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": true, "pedestalItems": [{"item": "ars_elemental:mark_of_mastery"}, {"item": "gscore:magnetic_coil"}], "reagent": {"item": "ars_elemental:lesser_air_focus"}, "result": {"count": 1, "id": "ars_elemental:air_focus"}, "sourceCost": 5000})
  // Relais élémentaire : un circuit organique sur un piédestal.
  redo('ars_elemental:earth_relay', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": false, "pedestalItems": [{"item": "ars_nouveau:earth_essence"}, {"item": "ars_nouveau:earth_essence"}, {"tag": "c:gems/diamond"}, {"tag": "c:gems/diamond"}, {"item": "gscore:organic_circuit"}], "reagent": {"item": "ars_nouveau:relay_deposit"}, "result": {"count": 1, "id": "ars_elemental:earth_relay"}, "sourceCost": 0})
  // Focus élémentaire : une bobine magnétique sur un piédestal.
  redo('ars_elemental:earth_focus', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": true, "pedestalItems": [{"item": "ars_elemental:mark_of_mastery"}, {"item": "gscore:magnetic_coil"}], "reagent": {"item": "ars_elemental:lesser_earth_focus"}, "result": {"count": 1, "id": "ars_elemental:earth_focus"}, "sourceCost": 5000})
  // Relais élémentaire : un circuit organique sur un piédestal.
  redo('ars_elemental:fire_relay', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": false, "pedestalItems": [{"item": "ars_nouveau:fire_essence"}, {"item": "ars_nouveau:fire_essence"}, {"tag": "c:gems/diamond"}, {"tag": "c:gems/diamond"}, {"item": "gscore:organic_circuit"}], "reagent": {"item": "ars_nouveau:relay_collector"}, "result": {"count": 1, "id": "ars_elemental:fire_relay"}, "sourceCost": 0})
  // Focus élémentaire : une bobine magnétique sur un piédestal.
  redo('ars_elemental:fire_focus', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": true, "pedestalItems": [{"item": "ars_elemental:mark_of_mastery"}, {"item": "gscore:magnetic_coil"}], "reagent": {"item": "ars_elemental:lesser_fire_focus"}, "result": {"count": 1, "id": "ars_elemental:fire_focus"}, "sourceCost": 5000})
  // Relais élémentaire : un circuit organique sur un piédestal.
  redo('ars_elemental:water_relay', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": false, "pedestalItems": [{"item": "ars_nouveau:water_essence"}, {"item": "ars_nouveau:water_essence"}, {"tag": "c:gems/diamond"}, {"tag": "c:gems/diamond"}, {"item": "gscore:organic_circuit"}], "reagent": {"item": "ars_nouveau:relay_splitter"}, "result": {"count": 1, "id": "ars_elemental:water_relay"}, "sourceCost": 0})
  // Focus élémentaire : une bobine magnétique sur un piédestal.
  redo('ars_elemental:water_focus', {"type": "ars_nouveau:enchanting_apparatus", "keepNbtOfReagent": true, "pedestalItems": [{"item": "ars_elemental:mark_of_mastery"}, {"item": "gscore:magnetic_coil"}], "reagent": {"item": "ars_elemental:lesser_water_focus"}, "result": {"count": 1, "id": "ars_elemental:water_focus"}, "sourceCost": 5000})
})
