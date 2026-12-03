// Tempad (ère 5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// La téléportation vient après l'Éveil, comme les Waystones.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/tempad/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Tempad : un fragment décodé remplace un verre teinté.
  redo('tempad:tempad', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "tempad:chronon_battery"}, "E": {"tag": "c:ender_pearls"}, "G": {"tag": "c:glass_blocks/tinted"}, "Q": {"tag": "c:gems/quartz"}, "R": {"item": "minecraft:redstone_lamp"}, "T": {"item": "tempad:time_steel"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@GG", "QER", "TBT"], "result": {"count": 1, "id": "tempad:tempad"}})
  // Tordeur de temps : un fragment décodé dans un coin vide.
  redo('tempad:time_twister', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "tempad:chronon_battery"}, "E": {"tag": "c:ender_pearls"}, "G": {"tag": "c:glass_blocks/tinted"}, "T": {"item": "tempad:time_steel"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["TG@", "BEG", "TG "], "result": {"count": 1, "id": "tempad:time_twister"}})
  // Amélioration de téléportation de joueur : un fragment décodé remplace du varech séché.
  redo('tempad:player_teleport_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"tag": "c:ender_pearls"}, "L": {"item": "tempad:location_broadcaster"}, "k": {"item": "minecraft:dried_kelp"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["k@k", "ELE", "kkk"], "result": {"count": 1, "id": "tempad:player_teleport_upgrade"}})
  // Amélioration de nouveaux lieux : un fragment décodé remplace du varech séché.
  redo('tempad:new_location_upgrade', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"*": {"item": "minecraft:nether_star"}, "E": {"tag": "c:ender_pearls"}, "k": {"item": "minecraft:dried_kelp"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["k@k", "E*E", "kkk"], "result": {"count": 1, "id": "tempad:new_location_upgrade"}})
  // Batterie de chronons : une bobine magnétique remplace un lingot de fer.
  redo('tempad:chronon_battery', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": {"tag": "c:gems/amethyst"}, "C": {"item": "tempad:chronon_cell"}, "T": {"item": "tempad:time_steel"}, "i": {"tag": "c:ingots/iron"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@Ti", "CAC", "iTi"], "result": {"count": 1, "id": "tempad:chronon_battery"}})
})
