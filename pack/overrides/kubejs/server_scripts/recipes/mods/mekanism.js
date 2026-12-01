// Refonte par mod : Mekanism et Mekanism Generators (ère 3-4).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/mekanism/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Purificateur : une cellule de pression remplace un lingot d'osmium.
  redo('mekanism:purification_chamber', {"type": "mekanism:mek_data", "category": "misc", "key": {"A": {"tag": "mekanism:alloys/infused"}, "C": {"tag": "c:circuits/advanced"}, "O": {"tag": "c:ingots/osmium"}, "P": {"item": "mekanism:enrichment_chamber"}, "@": {"item": "galactic:pressure_cell"}}, "pattern": ["ACA", "@PO", "ACA"], "result": {"count": 1, "id": "mekanism:purification_chamber"}})
  // Chambre d'injection (x3 puis x4 sur les minerais) : un processeur ionique remplace un alliage renforcé. Ère 4.
  redo('mekanism:chemical_injection_chamber', {"type": "mekanism:mek_data", "category": "misc", "key": {"#": {"item": "mekanism:purification_chamber"}, "A": {"tag": "mekanism:alloys/reinforced"}, "C": {"tag": "c:circuits/elite"}, "I": {"tag": "c:ingots/gold"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["@CA", "I#I", "ACA"], "result": {"count": 1, "id": "mekanism:chemical_injection_chamber"}})
  // Chambre de dissolution, tête de la chaîne x5 (dissolution, lavage, cristallisation) : même verrou que l'injection pour fermer la multiplication x5 avant l'ère 4.
  redo('mekanism:chemical_dissolution_chamber', {"type": "mekanism:mek_data", "category": "misc", "key": {"C": {"tag": "c:circuits/ultimate"}, "I": {"tag": "c:ingots/refined_obsidian"}, "T": {"item": "mekanism:basic_chemical_tank"}, "X": {"item": "mekanism:steel_casing"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["ITI", "@XC", "ITI"], "result": {"count": 1, "id": "mekanism:chemical_dissolution_chamber"}})
  // Port du réacteur de fission (un port est indispensable à tout réacteur) : une bobine magnétique dans un coin vide.
  redo('mekanismgenerators:fission_reactor/port', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"tag": "c:circuits/elite"}, "F": {"item": "mekanismgenerators:fission_reactor_casing"}, "@": {"item": "galactic:magnetic_coil"}}, "pattern": ["@F ", "FCF", " F "], "result": {"count": 2, "id": "mekanismgenerators:fission_reactor_port"}})
  // Port du SPS : un noyau de synthèse dans un coin vide. Ère 6.
  redo('mekanism:sps_port', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"#": {"item": "mekanism:sps_casing"}, "C": {"tag": "c:circuits/ultimate"}, "@": {"item": "galactic:synthesis_core"}}, "pattern": ["@# ", "#C#", " # "], "result": {"count": 1, "id": "mekanism:sps_port"}})
})
