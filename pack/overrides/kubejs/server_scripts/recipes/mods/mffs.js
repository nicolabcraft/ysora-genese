// MFFS (champs de force) (ère 4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/mffs/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Projecteur : un processeur ionique dans un coin vide.
  redo('mffs:projector', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "mffs:battery"}, "D": {"tag": "c:gems/diamond"}, "F": {"item": "mffs:focus_matrix"}, "S": {"tag": "c:ingots/steel"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@D ", "FFF", "SBS"], "result": {"count": 1, "id": "mffs:projector"}})
  // Dérivateur de coercition : une bobine magnétique dans un coin vide.
  redo('mffs:coercion_deriver', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "mffs:battery"}, "F": {"item": "mffs:focus_matrix"}, "S": {"tag": "c:ingots/steel"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["S@S", "SFS", "SBS"], "result": {"count": 1, "id": "mffs:coercion_deriver"}})
  // Condensateur de Fortron : une bobine magnétique remplace un lingot d'acier.
  redo('mffs:fortron_capacitor', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "mffs:battery"}, "F": {"item": "mffs:focus_matrix"}, "S": {"tag": "c:ingots/steel"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@FS", "FBF", "SFS"], "result": {"count": 1, "id": "mffs:fortron_capacitor"}})
  // Identifiant biométrique : un processeur ionique remplace une matrice de focalisation.
  redo('mffs:biometric_identifier', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "mffs:blank_card"}, "F": {"item": "mffs:focus_matrix"}, "S": {"tag": "c:ingots/steel"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@SF", "SCS", "FSF"], "result": {"count": 1, "id": "mffs:biometric_identifier"}})
  // Matrice d'interdiction : un processeur ionique remplace une matrice de focalisation.
  redo('mffs:interdiction_matrix', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"E": {"item": "minecraft:ender_chest"}, "F": {"item": "mffs:focus_matrix"}, "S": {"item": "mffs:shock_module"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["SSS", "FFF", "@EF"], "result": {"count": 1, "id": "mffs:interdiction_matrix"}})
  // Télécommande : un circuit organique dans un coin vide.
  redo('mffs:remote_controller', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "mffs:battery"}, "R": {"tag": "c:dusts/redstone"}, "S": {"tag": "c:ingots/steel"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@R ", "SBS", "SBS"], "result": {"count": 1, "id": "mffs:remote_controller"}})
  // Unification : toute gemme de diamant.
  event.replaceInput({ mod: 'mffs' }, 'minecraft:diamond', '#c:gems/diamond')
  // Unification : toute perle d'Ender.
  event.replaceInput({ mod: 'mffs' }, 'minecraft:ender_pearl', '#c:ender_pearls')
})
