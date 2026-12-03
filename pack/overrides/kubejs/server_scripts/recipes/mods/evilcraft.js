// EvilCraft (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/evilcraft/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Infuseur de sang : un circuit organique remplace un pavé.
  redo('evilcraft:crafting/blood_infuser', {"type": "minecraft:crafting_shaped", "pattern": ["C@C", "CIC", "CCC"], "key": {"C": {"tag": "c:cobblestones"}, "I": {"item": "evilcraft:blood_infusion_core"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "evilcraft:blood_infuser"}})
  // Établi exalté : un processeur ionique remplace un lingot de fer.
  redo('evilcraft:crafting/exalted_crafter', {"type": "minecraft:crafting_shaped", "pattern": ["GCG", "DED", "G@G"], "key": {"G": {"tag": "c:ingots/gold"}, "C": {"item": "minecraft:crafting_table"}, "D": {"item": "evilcraft:dark_gem_crushed"}, "E": {"tag": "c:chests/ender"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "evilcraft:exalted_crafter"}})
  // Perle de sang de téléportation : un fragment décodé remplace une perle d'Ender.
  redo('evilcraft:crafting/blood_pearl_of_teleportation', {"type": "minecraft:crafting_shaped", "pattern": ["PGP", "G@G", "PGP"], "key": {"P": {"tag": "c:ender_pearls"}, "G": {"item": "evilcraft:dark_power_gem"}, "@": {"item": "gscore:decoded_fragment"}}, "result": {"id": "evilcraft:blood_pearl_of_teleportation"}})
  // Cinéticateur : un circuit organique dans un coin vide.
  redo('evilcraft:crafting/kineticator', {"type": "minecraft:crafting_shaped", "pattern": ["@IS", "GOG", "SD "], "key": {"I": {"item": "evilcraft:blood_infusion_core"}, "S": {"item": "evilcraft:dark_stick"}, "G": {"tag": "c:ingots/gold"}, "O": {"item": "evilcraft:blood_orb_filled"}, "D": {"tag": "c:gems/diamond"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "evilcraft:kineticator"}})
})
