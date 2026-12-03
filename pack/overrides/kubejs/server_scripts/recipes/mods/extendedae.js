// ExtendedAE (ère 4-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// Le cadre de machine est déjà verrouillé dans ae2_addons.js ; ici les machines et terminaux avancés.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/extendedae/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Assembleur de cristal : une bobine magnétique.
  redo('extendedae:crystal_assembler', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"tag": "ae2:glass_cable"}, "K": {"item": "ae2:sky_stone_tank"}, "L": {"item": "ae2:logic_processor"}, "M": {"item": "extendedae:machine_frame"}, "T": {"item": "ae2:crafting_terminal"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@T ", "LML", "CKC"], "result": {"count": 1, "id": "extendedae:crystal_assembler"}})
  // Cadre de matrice d'assemblage : une bobine magnétique.
  redo('extendedae:assembler_matrix_frame', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"L": {"item": "minecraft:lapis_lazuli"}, "M": {"item": "extendedae:machine_frame"}, "Q": {"tag": "c:gems/quartz"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@LQ", "LML", "QLQ"], "result": {"count": 1, "id": "extendedae:assembler_matrix_frame"}})
  // Terminal de motifs sans fil : un fragment décodé.
  redo('extendedae:wireless_ex_pat', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": {"item": "ae2:wireless_receiver"}, "B": {"item": "extendedae:ex_pattern_access_part"}, "C": {"item": "ae2:dense_energy_cell"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["A ", "B@", "C "], "result": {"count": 1, "id": "extendedae:wireless_ex_pat"}})
  // Tampon d'ingrédients : un processeur ionique.
  redo('extendedae:ingredient_buffer', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": {"item": "ae2:quartz_glass"}, "I": {"tag": "c:ingots/iron"}, "K": {"item": "ae2:cell_component_1k"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["IKI", "G@G", "IKI"], "result": {"count": 1, "id": "extendedae:ingredient_buffer"}})
})
