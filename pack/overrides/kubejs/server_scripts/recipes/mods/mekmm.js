// Mekanism More Machines (ère 4-6).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/mekmm/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Réplicateur (duplication d'objets) : un noyau de Synthèse. Ère 6.
  redo('mekmm:replicator', {"type": "mekanism:mek_data", "category": "misc", "key": {"#": {"item": "mekmm:uu_matter"}, "A": {"tag": "mekanism:alloys/atomic"}, "C": {"tag": "c:circuits/ultimate"}, "S": {"tag": "c:chests"}, "X": {"item": "mekanism:steel_casing"}, "@": {"item": "gscore:synthesis_core"}}, "pattern": ["@#A", "CXC", "ASA"], "result": {"count": 1, "id": "mekmm:replicator"}})
  // Réplicateur chimique : un noyau de Synthèse.
  redo('mekmm:chemical_replicator', {"type": "mekanism:mek_data", "category": "misc", "key": {"#": {"item": "mekmm:uu_matter"}, "A": {"tag": "mekanism:alloys/atomic"}, "C": {"tag": "c:circuits/ultimate"}, "T": {"item": "mekanism:basic_chemical_tank"}, "X": {"item": "mekanism:steel_casing"}, "@": {"item": "gscore:synthesis_core"}}, "pattern": ["@#A", "CXC", "ATA"], "result": {"count": 1, "id": "mekmm:chemical_replicator"}})
  // Réplicateur de fluides : un noyau de Synthèse.
  redo('mekmm:fluid_replicator', {"type": "mekanism:mek_data", "category": "misc", "key": {"#": {"item": "mekmm:uu_matter"}, "A": {"tag": "mekanism:alloys/atomic"}, "B": {"item": "minecraft:bucket"}, "C": {"tag": "c:circuits/ultimate"}, "X": {"item": "mekanism:steel_casing"}, "@": {"item": "gscore:synthesis_core"}}, "pattern": ["@#A", "CXC", "ABA"], "result": {"count": 1, "id": "mekmm:fluid_replicator"}})
  // Grand nucléosynthétiseur antiprotonique : un noyau de Synthèse.
  redo('mekmm:large_antiprotonic_nucleosynthesizer', {"type": "mekanism:mek_data", "key": {"B": {"tag": "c:storage_blocks/steel"}, "C": {"tag": "c:pellets/antimatter"}, "R": {"item": "mekanism:robit"}, "T": {"item": "mekmm:ultimate_max_chemical_tank"}, "P": {"tag": "mekanism:personal_storage"}, "@": {"item": "gscore:synthesis_core"}}, "pattern": ["@CB", "TRP", "BCB"], "result": {"id": "mekmm:large_antiprotonic_nucleosynthesizer"}})
  // Grande éolienne : un processeur ionique.
  redo('mekmm:large_wind_generator', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "mekanismgenerators"}], "type": "mekanism:mek_data", "key": {"B": {"tag": "c:storage_blocks/steel"}, "C": {"item": "mekanismgenerators:wind_generator"}, "R": {"item": "mekanism:robit"}, "T": {"item": "mekanism:ultimate_induction_cell"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@CB", "BRB", "BTB"], "result": {"id": "mekmm:large_wind_generator"}})
  // Grand activateur solaire de neutrons : un processeur ionique.
  redo('mekmm:large_solar_neutron_activator', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "mekanismgenerators"}], "type": "mekanism:mek_data", "category": "misc", "key": {"B": {"tag": "c:storage_blocks/steel"}, "L": {"item": "mekanism:laser"}, "R": {"item": "mekanism:robit"}, "S": {"item": "mekanismgenerators:advanced_solar_generator"}, "T": {"item": "mekmm:ultimate_max_chemical_tank"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@SS", "BRB", "TLT"], "result": {"count": 1, "id": "mekmm:large_solar_neutron_activator"}})
  // Grand générateur thermique : une bobine magnétique.
  redo('mekmm:large_heat_generator', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "mekanismgenerators"}], "type": "mekanism:mek_data", "category": "misc", "key": {"B": {"tag": "c:storage_blocks/steel"}, "R": {"item": "mekanism:robit"}, "S": {"item": "mekanism:superheating_element"}, "T": {"item": "mekanism:ultimate_fluid_tank"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@SB", "TRT", "BSB"], "result": {"count": 1, "id": "mekmm:large_heat_generator"}})
  // Grand générateur à gaz : une bobine magnétique.
  redo('mekmm:large_gas_burning_generator', {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "mekanismgenerators"}], "type": "mekanism:mek_data", "category": "misc", "key": {"B": {"tag": "c:storage_blocks/steel"}, "E": {"item": "mekmm:advanced_electrolysis_core"}, "R": {"item": "mekanism:robit"}, "T": {"item": "mekmm:ultimate_max_chemical_tank"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@ET", "BRB", "TET"], "result": {"count": 1, "id": "mekmm:large_gas_burning_generator"}})
  // Noyau d'électrolyse avancé : un processeur ionique.
  redo('mekmm:advanced_electrolysis_core', {"type": "mekanism:mek_data", "category": "misc", "key": {"A": {"tag": "c:alloys/ultimate"}, "B": {"tag": "c:dusts/lapis"}, "C": {"tag": "c:dusts/diamond"}, "D": {"tag": "c:dusts/netherite"}, "E": {"item": "mekanism:electrolytic_core"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@EA", "BDC", "AEA"], "result": {"count": 1, "id": "mekmm:advanced_electrolysis_core"}})
  // Station de transmission sans fil : un processeur ionique.
  redo('mekmm:wireless_transmission_station', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"#": {"item": "mekanism:supercharged_coil"}, "H": {"item": "mekanism:hdpe_sheet"}, "P": {"tag": "c:pellets/plutonium"}, "Q": {"item": "mekanism:quantum_entangloporter"}, "R": {"item": "mekanism:robit"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@#H", "HRH", "PQP"], "result": {"count": 1, "id": "mekmm:wireless_transmission_station"}})
  // Station de recharge sans fil : un circuit organique.
  redo('mekmm:wireless_charging_station', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"#": {"item": "mekanism:teleportation_core"}, "C": {"tag": "c:circuits/ultimate"}, "E": {"item": "mekanism:ultimate_energy_cube"}, "H": {"item": "mekanism:hdpe_sheet"}, "R": {"item": "mekanism:robit"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@#H", "HRH", "CEC"], "result": {"count": 1, "id": "mekmm:wireless_charging_station"}})
  // Station de plantation : un circuit organique.
  redo('mekmm:planting_station', {"type": "mekanism:mek_data", "category": "misc", "key": {"#": {"item": "mekanism:bio_fuel"}, "A": {"tag": "mekanism:alloys/reinforced"}, "C": {"tag": "c:circuits/elite"}, "X": {"item": "mekanism:steel_casing"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@CA", "#X#", "ACA"], "result": {"count": 1, "id": "mekmm:planting_station"}})
  // Recycleur : un circuit organique.
  redo('mekmm:recycler', {"type": "mekanism:mek_data", "category": "misc", "key": {"#": {"item": "mekanism:crusher"}, "A": {"tag": "c:alloys/advanced"}, "C": {"tag": "c:circuits/advanced"}, "O": {"tag": "c:ingots/osmium"}, "@": {"item": "gscore:organic_circuit"}}, "pattern": ["@CA", "O#O", "ACA"], "result": {"count": 1, "id": "mekmm:recycler"}})
})
