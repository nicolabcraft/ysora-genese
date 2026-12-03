// Integrated Dynamics, Tunnels, Crafting, Terminals, Scripting (ère 2-4).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/integrateddynamics/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Programmeur logique : un circuit à lampes ajouté.
  redo('integrateddynamics:crafting/logic_programmer', {"type": "minecraft:crafting_shapeless", "group": "integrateddynamics:logic_programmer", "ingredients": [{"item": "integrateddynamics:crystalized_menril_block"}, {"item": "minecraft:crafting_table"}, {"item": "gscore:valve_circuit"}], "result": {"id": "integrateddynamics:logic_programmer"}})
  // Matérialiseur : un circuit à lampes remplace de la redstone.
  redo('integrateddynamics:crafting/materializer', {"type": "minecraft:crafting_shaped", "pattern": ["CVC", "CVC", "C@C"], "key": {"V": {"item": "integrateddynamics:variable"}, "C": {"item": "integrateddynamics:crystalized_menril_chunk"}, "@": {"item": "gscore:valve_circuit"}}, "result": {"id": "integrateddynamics:materializer"}})
  // Batterie : un circuit à lampes remplace le bloc de redstone.
  redo('integrateddynamics:crafting/energy_battery', {"type": "minecraft:crafting_shaped", "pattern": ["CBC", "C@C", "CBC"], "key": {"C": {"item": "integrateddynamics:crystalized_menril_chunk"}, "B": {"item": "integrateddynamics:crystalized_menril_block"}, "@": {"item": "gscore:valve_circuit"}}, "result": {"id": "integrateddynamics:energy_battery"}})
  // Presse mécanique : un circuit à lampes dans un coin vide.
  redo('integrateddynamics:crafting/mechanical_squeezer', {"type": "minecraft:crafting_shaped", "pattern": ["@D ", "BSB", " O "], "key": {"D": {"tag": "c:gems/diamond"}, "O": {"tag": "c:obsidians"}, "B": {"item": "integrateddynamics:energy_battery"}, "S": {"item": "integrateddynamics:squeezer"}, "@": {"item": "gscore:valve_circuit"}}, "result": {"id": "integrateddynamics:mechanical_squeezer"}})
  // Bassin de séchage mécanique : un circuit à lampes dans un coin vide.
  redo('integrateddynamics:crafting/mechanical_drying_basin', {"type": "minecraft:crafting_shaped", "pattern": ["@O ", "BSB", " O "], "key": {"O": {"tag": "c:obsidians"}, "B": {"item": "integrateddynamics:energy_battery"}, "S": {"item": "integrateddynamics:drying_basin"}, "@": {"item": "gscore:valve_circuit"}}, "result": {"id": "integrateddynamics:mechanical_drying_basin"}})
  // Générateur à charbon : un circuit à lampes ajouté.
  redo('integrateddynamics:crafting/coal_generator', {"type": "minecraft:crafting_shapeless", "ingredients": [{"item": "integrateddynamics:energy_battery"}, {"item": "minecraft:furnace"}, {"item": "gscore:valve_circuit"}], "result": {"id": "integrateddynamics:coal_generator"}})
  // Directeur logique : un circuit organique remplace un morceau de menril cristallisé.
  redo('integrateddynamics:crafting/logic_director', {"type": "minecraft:crafting_shaped", "pattern": ["@MC", "CDC", "CMC"], "key": {"C": {"item": "integrateddynamics:crystalized_chorus_chunk"}, "M": {"item": "integrateddynamics:crystalized_menril_chunk"}, "D": {"tag": "c:gems/diamond"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "integrateddynamics:logic_director", "count": 4}})
  // Interface d'énergie : un circuit à lampes remplace un morceau de menril.
  redo('integratedtunnels:crafting/part_interface_energy', {"type": "minecraft:crafting_shaped", "pattern": ["CBC", "C@C"], "key": {"C": {"item": "integrateddynamics:crystalized_menril_chunk"}, "B": {"item": "integrateddynamics:energy_battery"}, "@": {"item": "gscore:valve_circuit"}}, "result": {"id": "integratedtunnels:part_interface_energy", "count": 4}})
  // Exportateur de blocs (casse et pose) : un circuit organique ajouté.
  redo('integratedtunnels:crafting/part_exporter_world_block', {"type": "minecraft:crafting_shapeless", "ingredients": [{"item": "integratedtunnels:part_exporter_item"}, {"item": "integrateddynamics:logic_director"}, {"item": "minecraft:diamond_pickaxe"}, {"item": "gscore:organic_circuit"}], "result": {"id": "integratedtunnels:part_exporter_world_block"}})
  // Importateur de blocs : un circuit organique ajouté.
  redo('integratedtunnels:crafting/part_importer_world_block', {"type": "minecraft:crafting_shapeless", "ingredients": [{"item": "integratedtunnels:part_importer_item"}, {"item": "integrateddynamics:logic_director"}, {"item": "minecraft:diamond_pickaxe"}, {"item": "gscore:organic_circuit"}], "result": {"id": "integratedtunnels:part_importer_world_block"}})
  // Simulateur de joueur : un processeur ionique dans un coin vide.
  redo('integratedtunnels:crafting/part_player_simulator', {"type": "minecraft:crafting_shaped", "pattern": ["A@B", "CXD"], "key": {"A": {"item": "integratedtunnels:part_exporter_world_item"}, "B": {"item": "integratedtunnels:part_importer_world_block"}, "C": {"item": "integratedtunnels:part_importer_world_item"}, "D": {"item": "integratedtunnels:part_exporter_world_block"}, "X": {"tag": "c:gems/emerald"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "integratedtunnels:part_player_simulator"}})
  // Interface de fabrication : un circuit à lampes remplace un lingot de fer.
  redo('integratedcrafting:crafting/part_interface_crafting', {"type": "minecraft:crafting_shaped", "pattern": ["@CI", "VMW", "ICI"], "key": {"I": {"tag": "c:ingots/iron"}, "C": {"item": "minecraft:crafting_table"}, "V": {"item": "integrateddynamics:variable_transformer_output"}, "M": {"item": "integrateddynamics:crystalized_menril_block"}, "W": {"item": "integrateddynamics:variable_transformer_input"}, "@": {"item": "gscore:valve_circuit"}}, "result": {"id": "integratedcrafting:part_interface_crafting"}})
  // Interface de fabrication accordée : un circuit organique dans un coin vide.
  redo('integratedcrafting:crafting/part_interface_crafting_attuned', {"type": "minecraft:crafting_shaped", "pattern": ["@E ", "ICI", " E "], "key": {"I": {"item": "integratedcrafting:part_interface_crafting"}, "C": {"item": "integrateddynamics:crystalized_chorus_block"}, "E": {"tag": "c:gems/emerald"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "integratedcrafting:part_interface_crafting_attuned"}})
  // Interface de fabrication énumérée : un circuit organique dans un coin vide.
  redo('integratedcrafting:crafting/part_interface_crafting_enumerated', {"type": "minecraft:crafting_shaped", "pattern": ["@D ", "ICI", " D "], "key": {"I": {"item": "integratedcrafting:part_interface_crafting"}, "C": {"item": "integrateddynamics:crystalized_chorus_block"}, "D": {"tag": "c:gems/diamond"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "integratedcrafting:part_interface_crafting_enumerated"}})
  // Terminal de stockage : un circuit organique dans un coin vide.
  redo('integratedterminals:crafting/part_terminal_storage', {"type": "minecraft:crafting_shaped", "pattern": ["GMG", "VDW", "G@G"], "key": {"G": {"tag": "c:dusts/glowstone"}, "M": {"item": "integratedterminals:menril_glass"}, "V": {"item": "integrateddynamics:variable_transformer_output"}, "D": {"item": "integrateddynamics:part_display_panel"}, "W": {"item": "integrateddynamics:variable_transformer_input"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "integratedterminals:part_terminal_storage"}})
  // Terminal de tâches : un processeur ionique dans un coin vide.
  redo('integratedterminals:crafting/part_terminal_crafting_job', {"type": "minecraft:crafting_shaped", "pattern": ["GMG", "@D ", "GCG"], "key": {"G": {"tag": "c:dusts/glowstone"}, "M": {"item": "integratedterminals:menril_glass"}, "D": {"item": "integrateddynamics:part_display_panel"}, "C": {"item": "minecraft:crafting_table"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "integratedterminals:part_terminal_crafting_job"}})
  // Terminal de stockage portable : un processeur ionique ajouté sous le terminal.
  redo('integratedterminals:crafting/terminal_storage_portable', {"type": "minecraft:crafting_shaped", "pattern": ["CPC", " @ "], "key": {"P": {"item": "integratedterminals:part_terminal_storage"}, "C": {"item": "integrateddynamics:crystalized_menril_chunk"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "integratedterminals:terminal_storage_portable"}})
  // Terminal de script : un processeur ionique dans un coin vide.
  redo('integratedscripting:crafting/part_terminal_scripting', {"type": "minecraft:crafting_shaped", "pattern": ["RMR", "VDW", "R@R"], "key": {"R": {"tag": "c:dusts/redstone"}, "M": {"item": "integratedscripting:mendesite"}, "V": {"item": "integrateddynamics:variable_transformer_output"}, "D": {"item": "integrateddynamics:part_display_panel"}, "W": {"item": "integrateddynamics:variable_transformer_input"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "integratedscripting:part_terminal_scripting"}})
  // Lecteur de scripts : un circuit organique dans un coin vide.
  redo('integratedscripting:crafting/scripting_drive', {"type": "minecraft:crafting_shaped", "pattern": ["@D ", "DSD", " J "], "key": {"D": {"item": "integratedscripting:scripting_disk"}, "S": {"item": "integrateddynamics:variablestore"}, "J": {"item": "minecraft:jukebox"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "integratedscripting:scripting_drive"}})
})
