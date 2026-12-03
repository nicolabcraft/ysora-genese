// Psi (ère 3-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/psi/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Programmeur : un circuit organique dans un coin vide.
  redo('psi:programmer', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "psi:psidust"}, "I": {"tag": "c:ingots/iron"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["IDI", "I@I", " I "], "result": {"count": 1, "id": "psi:programmer"}})
  // Assembleur de CAD : un circuit organique dans un coin vide.
  redo('psi:assembler', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"I": {"tag": "c:ingots/iron"}, "P": {"item": "minecraft:piston"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["IPI", "I@I", " I "], "result": {"count": 1, "id": "psi:cad_assembler"}})
  // Disque de sort : un circuit organique ajouté.
  redo('psi:spell_drive', {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {"I": {"tag": "c:ingots/psimetal"}, "R": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["I ", "R@", "I "], "result": {"count": 1, "id": "psi:spell_drive"}})
  // Assemblage de CAD en psimétal : un processeur ionique.
  redo('psi:cad_assembly_psimetal', {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {"I": {"tag": "c:ingots/psimetal"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["III", "I@ "], "result": {"count": 1, "id": "psi:cad_assembly_psimetal"}})
  // Cœur de CAD suralimenté : une bobine magnétique.
  redo('psi:cad_core_overclocked', {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {"D": {"tag": "c:dusts/redstone"}, "I": {"tag": "c:ingots/psimetal"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@I ", "IDI", " I "], "result": {"count": 1, "id": "psi:cad_core_overclocked"}})
  // Cœur de CAD hyperfréquence : un alliage de Résonance.
  redo('psi:cad_core_hyperclocked', {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {"D": {"tag": "c:dusts/redstone"}, "G": {"tag": "c:gems/psigem"}, "I": {"tag": "c:ingots/psimetal"}, "@": {"item": "gscore:resonance_alloy"}}, "pattern": ["@G ", "IDI", " G "], "result": {"count": 1, "id": "psi:cad_core_hyperclocked"}})
  // Contrôleur d'exosquelette : un processeur ionique.
  redo('psi:exosuit_controller', {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {"G": {"tag": "c:glass_blocks"}, "I": {"tag": "c:ingots/psimetal"}, "R": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["R ", "G@", "I "], "result": {"count": 1, "id": "psi:exosuit_controller"}})
  // Plastron d'exosquelette : une bobine magnétique.
  redo('psi:psimetal_exosuit_chestplate', {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {"G": {"tag": "c:gems/psigem"}, "P": {"tag": "c:ingots/psimetal"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["P@P", "GPG", "PPP"], "result": {"count": 1, "id": "psi:psimetal_exosuit_chestplate"}})
})
