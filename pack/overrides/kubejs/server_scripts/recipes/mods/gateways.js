// Gateways to Eternity (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// Les perles de portail ouvrent des assauts : les plus durs viennent plus tard.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/gateways/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Perle des nuits de la surface : un circuit organique dans un coin vide.
  redo('gateways:overworldian_nights', {"type": "gateways:gate_recipe", "group": "gateways", "pattern": ["@ED", "GAG", "BFB"], "key": {"D": {"tag": "c:dusts/glowstone"}, "E": {"item": "minecraft:spider_eye"}, "G": {"tag": "c:gunpowders"}, "A": {"item": "minecraft:ender_eye"}, "B": {"tag": "c:bones"}, "F": {"item": "minecraft:rotten_flesh"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "gateways:gate_pearl"}, "gateway": "gateways:overworldian_nights"})
  // Perle de la forteresse infernale : une bobine magnétique dans un coin vide.
  redo('gateways:hellish_fortress', {"type": "gateways:gate_recipe", "group": "gateways", "pattern": ["@ED", "GAG", "BBB"], "key": {"D": {"item": "minecraft:rotten_flesh"}, "E": {"item": "minecraft:wither_skeleton_skull"}, "G": {"tag": "c:storage_blocks/gold"}, "A": {"item": "minecraft:ender_eye"}, "B": {"tag": "c:rods/blaze"}, "@": {"item": "gscore:magnetic_coil"}}, "result": {"id": "gateways:gate_pearl"}, "gateway": "gateways:hellish_fortress"})
  // Perle sans fin de Blaze : un processeur ionique dans un coin vide.
  redo('gateways:endless/blaze', {"type": "gateways:gate_recipe", "group": "gateways", "pattern": ["@NN", "#A#", "BBB"], "key": {"#": {"tag": "c:rods/blaze"}, "A": {"type": "neoforge:components", "items": ["gateways:gate_pearl"], "components": {"gateways:gateway": "gateways:basic/blaze"}}, "B": {"item": "minecraft:magma_cream"}, "N": {"tag": "c:gems/emerald"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "gateways:gate_pearl"}, "gateway": "gateways:endless/blaze"})
})
