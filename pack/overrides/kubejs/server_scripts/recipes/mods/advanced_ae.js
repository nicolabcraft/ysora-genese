// Advanced AE (ère 4-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.
// L'alliage quantique est déjà verrouillé dans ae2_addons.js ; ici les cartes de vol et de confort.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/advanced_ae/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Carte de vol : un fragment décodé.
  redo('advanced_ae:flight_card', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "advanced_ae:quantum_upgrade_base"}, "E": {"item": "minecraft:elytra"}, "F": {"item": "minecraft:feather"}, "P": {"item": "advanced_ae:quantum_alloy_plate"}, "T": {"item": "minecraft:tnt"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@EP", "FCF", "PTP"], "result": {"count": 1, "id": "advanced_ae:flight_card"}})
  // Carte de dérive en vol : un fragment décodé.
  redo('advanced_ae:flight_drift_card', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "advanced_ae:quantum_upgrade_base"}, "L": {"item": "minecraft:lodestone"}, "Q": {"item": "advanced_ae:quantum_processor"}, "R": {"item": "minecraft:recovery_compass"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@R ", "QCQ", " L "], "result": {"count": 1, "id": "advanced_ae:flight_drift_card"}})
  // Carte aimant : un processeur ionique.
  redo('advanced_ae:magnet_card', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": {"item": "advanced_ae:quantum_alloy"}, "C": {"item": "advanced_ae:quantum_upgrade_base"}, "I": {"item": "minecraft:iron_ingot"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["IIA", "IC@", "IIA"], "result": {"count": 1, "id": "advanced_ae:magnet_card"}})
  // Carte de régénération : un processeur ionique.
  redo('advanced_ae:regeneration_card', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": {"item": "minecraft:cake"}, "C": {"item": "advanced_ae:quantum_upgrade_base"}, "M": {"item": "minecraft:mushroom_stew"}, "O": {"item": "minecraft:cookie"}, "R": {"item": "minecraft:cooked_rabbit"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@A ", "RCM", " O "], "result": {"count": 1, "id": "advanced_ae:regeneration_card"}})
  // Carte de recharge : un processeur ionique.
  redo('advanced_ae:recharging_card', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"C": {"item": "advanced_ae:quantum_upgrade_base"}, "D": {"item": "ae2:dense_energy_cell"}, "E": {"item": "ae2:energy_card"}, "Q": {"item": "advanced_ae:quantum_processor"}, "S": {"item": "ae2:charged_staff"}, "W": {"item": "ae2:wireless_access_point"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@WS", "QCQ", "EDE"], "result": {"count": 1, "id": "advanced_ae:recharging_card"}})
  // Carte d'établi portable : une bobine magnétique.
  redo('advanced_ae:portable_workbench_card', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": {"item": "advanced_ae:quantum_alloy"}, "B": {"item": "ae2:cell_workbench"}, "C": {"item": "advanced_ae:quantum_upgrade_base"}, "P": {"item": "advanced_ae:quantum_processor"}, "W": {"item": "ae2:wireless_access_point"}, "@": {"item": "gscore:magnetic_coil"}}, "pattern": ["@W ", "PCP", "ABA"], "result": {"count": 1, "id": "advanced_ae:portable_workbench_card"}})
  // Chambre de réaction : un fragment décodé.
  redo('advanced_ae:reactionchamber', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"B": {"item": "minecraft:bucket"}, "E": {"item": "ae2:fluix_dust"}, "F": {"item": "ae2:fluix_dust"}, "G": {"item": "minecraft:glowstone_dust"}, "M": {"item": "ae2:condenser"}, "V": {"item": "ae2:vibration_chamber"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@ME", "FVF", "GBG"], "result": {"count": 1, "id": "advanced_ae:reaction_chamber"}})
})
