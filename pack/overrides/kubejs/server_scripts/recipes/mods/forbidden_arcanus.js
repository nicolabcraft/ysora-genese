// Forbidden Arcanus (ère 4-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/forbidden_arcanus/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Étoile du Nether sombre : un fragment décodé dans un coin vide.
  redo('forbidden_arcanus:dark_nether_star', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"#": {"item": "forbidden_arcanus:obsidiansteel_ingot"}, "X": {"item": "minecraft:nether_star"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@# ", "#X#", " # "], "result": {"count": 1, "id": "forbidden_arcanus:dark_nether_star"}})
  // Extracteur d'âmes : un circuit organique dans un coin vide.
  redo('forbidden_arcanus:soul_extractor', {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {"#": {"item": "minecraft:nether_bricks"}, "Q": {"item": "minecraft:quartz"}, "U": {"item": "forbidden_arcanus:utrem_jar"}, "X": {"item": "minecraft:quartz_block"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["U@ ", "##X", "Q  "], "result": {"count": 1, "id": "forbidden_arcanus:soul_extractor"}})
  // Cœur de clibano : une bobine magnétique remplace une pierre sombre.
  redo('forbidden_arcanus:clibano_core', {"type": "minecraft:crafting_shaped", "category": "building", "key": {"#": {"item": "forbidden_arcanus:darkstone"}, "X": {"item": "minecraft:blast_furnace"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["###", "@X#", "###"], "result": {"count": 1, "id": "forbidden_arcanus:clibano_core"}})
  // Œuf de dragon arcanique : un fragment décodé dans un coin vide.
  redo('forbidden_arcanus:arcane_dragon_egg', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"#": {"item": "forbidden_arcanus:golden_dragon_scale"}, "X": {"item": "minecraft:dragon_egg"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@# ", "#X#", "###"], "result": {"count": 1, "id": "forbidden_arcanus:arcane_dragon_egg"}})
  // Baguette magique : un circuit organique dans un coin vide.
  redo('forbidden_arcanus:magic_wand', {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {"A": {"item": "forbidden_arcanus:arcane_crystal"}, "D": {"item": "forbidden_arcanus:deorum_ingot"}, "E": {"item": "forbidden_arcanus:edelwood_stick"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@ E", " D ", "A  "], "result": {"count": 1, "id": "forbidden_arcanus:magic_wand"}})
})
