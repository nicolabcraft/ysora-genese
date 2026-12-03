// Mekanism Generators (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/mekanismgenerators/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Générateur solaire : un circuit organique remplace un lingot de fer.
  redo('mekanismgenerators:generator/solar', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"#": {"item": "mekanismgenerators:solar_panel"}, "A": {"tag": "mekanism:alloys/infused"}, "I": {"tag": "c:ingots/iron"}, "O": {"tag": "c:ingots/osmium"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["###", "AIA", "O@O"], "result": {"count": 1, "id": "mekanismgenerators:solar_generator"}})
  // Générateur solaire avancé : un processeur ionique remplace un lingot de fer.
  redo('mekanismgenerators:generator/advanced_solar', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": {"tag": "mekanism:alloys/infused"}, "I": {"tag": "c:ingots/iron"}, "P": {"item": "mekanismgenerators:solar_generator"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["PAP", "PAP", "I@I"], "result": {"count": 1, "id": "mekanismgenerators:advanced_solar_generator"}})
  // Générateur de biocarburant : un circuit organique remplace un lingot de fer.
  redo('mekanismgenerators:generator/bio', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": {"tag": "mekanism:alloys/infused"}, "B": {"tag": "c:fuels/bio"}, "C": {"tag": "c:circuits/basic"}, "I": {"tag": "c:ingots/iron"}, "R": {"tag": "c:dusts/redstone"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["RAR", "BCB", "@AI"], "result": {"count": 1, "id": "mekanismgenerators:bio_generator"}})
  // Éolienne : un circuit organique dans un coin vide.
  redo('mekanismgenerators:generator/wind', {"type": "mekanism:mek_data", "category": "misc", "key": {"A": {"tag": "mekanism:alloys/infused"}, "C": {"tag": "c:circuits/basic"}, "E": {"item": "mekanism:energy_tablet"}, "O": {"tag": "c:ingots/osmium"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@O ", "OAO", "ECE"], "result": {"count": 1, "id": "mekanismgenerators:wind_generator"}})
  // Générateur thermique : un circuit à lampes remplace un lingot de fer.
  redo('mekanismgenerators:generator/heat', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"tag": "c:ingots/copper"}, "F": {"item": "minecraft:furnace"}, "I": {"tag": "c:ingots/iron"}, "O": {"tag": "c:ingots/osmium"}, "W": {"tag": "minecraft:planks"}, "@": {"item": "gscore:valve_circuit"}}, "pattern": ["I@I", "WOW", "CFC"], "result": {"count": 1, "id": "mekanismgenerators:heat_generator"}})
  // Générateur à gaz : un processeur ionique remplace un lingot d'osmium.
  redo('mekanismgenerators:generator/gas_burning', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": {"tag": "mekanism:alloys/infused"}, "C": {"item": "mekanism:electrolytic_core"}, "O": {"tag": "c:ingots/osmium"}, "X": {"item": "mekanism:steel_casing"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@AO", "XCX", "OAO"], "result": {"count": 1, "id": "mekanismgenerators:gas_burning_generator"}})
  // Soupape de turbine : une bobine magnétique dans un coin vide.
  redo('mekanismgenerators:turbine/valve', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"#": {"item": "mekanismgenerators:turbine_casing"}, "C": {"tag": "c:circuits/advanced"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@# ", "#C#", " # "], "result": {"count": 2, "id": "mekanismgenerators:turbine_valve"}})
  // Complexe rotatif : une bobine magnétique remplace un lingot d'acier.
  redo('mekanismgenerators:rotational_complex', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": {"tag": "mekanism:alloys/infused"}, "C": {"tag": "c:circuits/advanced"}, "S": {"tag": "c:ingots/steel"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@AS", "CAC", "SAS"], "result": {"count": 1, "id": "mekanismgenerators:rotational_complex"}})
  // Barre de contrôle : une bobine magnétique remplace un lingot d'acier.
  redo('mekanismgenerators:fission_reactor/control_rod_assembly', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"tag": "c:circuits/elite"}, "I": {"tag": "c:ingots/lead"}, "S": {"tag": "c:ingots/steel"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["ICI", "@IS", "SIS"], "result": {"count": 1, "id": "mekanismgenerators:control_rod_assembly"}})
  // Assemblage combustible : une bobine magnétique remplace un lingot de plomb.
  redo('mekanismgenerators:fission_reactor/fuel_assembly', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"I": {"tag": "c:ingots/lead"}, "S": {"tag": "c:ingots/steel"}, "T": {"item": "mekanism:basic_chemical_tank"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["ISI", "@TI", "ISI"], "result": {"count": 1, "id": "mekanismgenerators:fission_fuel_assembly"}})
  // Contrôleur de fusion : un fragment décodé remplace un verre. Ère 5.
  redo('mekanismgenerators:reactor/controller', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"tag": "c:circuits/ultimate"}, "F": {"item": "mekanismgenerators:fusion_reactor_frame"}, "T": {"item": "mekanism:basic_chemical_tank"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["C@C", "FTF", "FFF"], "result": {"count": 1, "id": "mekanismgenerators:fusion_reactor_controller"}})
  // Port de fusion : un fragment décodé dans un coin vide.
  redo('mekanismgenerators:reactor/port', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"tag": "c:circuits/ultimate"}, "F": {"item": "mekanismgenerators:fusion_reactor_frame"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@F ", "FCF", " F "], "result": {"count": 2, "id": "mekanismgenerators:fusion_reactor_port"}})
  // Matrice de focalisation laser : un fragment décodé dans un coin vide.
  redo('mekanismgenerators:laser_focus_matrix', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"G": {"item": "mekanismgenerators:reactor_glass"}, "R": {"tag": "c:storage_blocks/redstone"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@G ", "GRG", " G "], "result": {"count": 2, "id": "mekanismgenerators:laser_focus_matrix"}})
})
