// Contrôle de progression : prouve au démarrage du serveur que chaque machine clé exige son composant d'ère.
//
// Pour chaque machine clé (liste ci-dessous : sortie -> composants attendus), on parcourt le gestionnaire
// de recettes une fois toutes les recettes chargées, puis on vérifie :
//   1. au moins une recette produit cette sortie ;
//   2. TOUTES les recettes qui la produisent contiennent chacun des composants attendus.
// Le résultat est écrit dans le journal, une ligne par machine :
//   [GS-CHECK] OK <id>
//   [GS-CHECK] FAIL <id> <raison>
// puis un résumé : [GS-CHECK] n OK, m FAIL
//
// La liste est produite à partir de docs/recettes/refonte.md et des fichiers recipes/mods/*.js (poulets : recipes/mods/chickens.js).

const GS_MACHINES = [
  ['immersiveengineering:workbench', ['gscore:hull_plate']],
  ['immersiveengineering:generator', ['gscore:valve_circuit']],
  ['immersiveengineering:sample_drill', ['gscore:ionic_processor']],
  ['pneumaticcraft:air_compressor', ['gscore:hull_plate']],
  ['pneumaticcraft:refinery', ['gscore:pressure_cell']],
  ['pneumaticcraft:assembly_controller', ['gscore:pressure_cell']],
  ['pneumaticcraft:drone', ['gscore:ionic_processor']],
  ['createaddition:alternator', ['gscore:atmospheric_mechanism']],
  ['mekanism:purification_chamber', ['gscore:pressure_cell']],
  ['mekanism:chemical_injection_chamber', ['gscore:ionic_processor']],
  ['mekanism:chemical_dissolution_chamber', ['gscore:ionic_processor']],
  ['mekanismgenerators:fission_reactor_port', ['gscore:magnetic_coil']],
  ['mekanism:sps_port', ['gscore:synthesis_core']],
  ['industrialforegoing:laser_drill', ['gscore:ionic_processor']],
  ['industrialforegoing:ore_laser_base', ['gscore:resonance_alloy']],
  ['industrialforegoing:fluid_laser_base', ['gscore:resonance_alloy']],
  ['industrialforegoing:black_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:blue_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:brown_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:cyan_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:gray_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:green_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:light_blue_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:light_gray_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:lime_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:magenta_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:orange_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:pink_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:purple_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:red_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:white_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['industrialforegoing:yellow_laser_lens', ['gscore:ionic_processor'], '_recolor$'],
  ['powah:energizing_orb', ['gscore:ionic_processor']],
  ['powah:reactor_starter', ['gscore:magnetic_coil']],
  ['ae2:inscriber', ['gscore:hull_plate']],
  ['ae2:molecular_assembler', ['gscore:ionic_processor']],
  ['ae2:spatial_io_port', ['gscore:decoded_fragment']],
  ['nuclearcraft:fission_reactor_controller', ['gscore:magnetic_coil']],
  ['nuclearcraft:linear_accelerator_controller', ['gscore:magnetic_coil']],
  ['nuclearcraft:ring_accelerator_controller', ['gscore:magnetic_coil']],
  ['alchemistry:dissolver', ['gscore:ionic_processor']],
  ['alchemistry:combiner', ['gscore:ionic_processor']],
  ['oritech:pulverizer_block', ['gscore:valve_circuit']],
  ['oritech:foundry_block', ['gscore:valve_circuit']],
  ['oritech:centrifuge_block', ['gscore:valve_circuit']],
  ['oritech:powered_furnace_block', ['gscore:valve_circuit']],
  ['oritech:assembler_block', ['gscore:ionic_processor']],
  ['oritech:atomic_forge_block', ['gscore:ionic_processor']],
  ['oritech:laser_arm_block', ['gscore:ionic_processor']],
  ['oritech:enchanter_block', ['gscore:ionic_processor']],
  ['ad_astra:tier_1_rocket', ['gscore:ionic_processor']],
  ['ad_astra:tier_2_rocket', ['gscore:decoded_fragment']],
  ['ad_astra:tier_3_rocket', ['gscore:decoded_fragment', 'gscore:resonance_alloy']],
  ['ad_astra:tier_4_rocket', ['gscore:decoded_fragment', 'gscore:resonance_alloy']],
  ['mysticalagriculture:prudentium_essence', ['gscore:organic_circuit'], '_uncraft'],
  ['mysticalagriculture:tertium_essence', ['gscore:resonance_alloy'], '_uncraft'],
  ['mysticalagriculture:imperium_essence', ['gscore:decoded_fragment'], '_uncraft'],
  ['mysticalagriculture:supremium_essence', ['gscore:synthesis_core'], '_uncraft'],
  ['mysticalagriculture:diamond_seeds', ['mysticalagriculture:supremium_essence']],
  ['mysticalagriculture:draconium_seeds', ['mysticalagriculture:supremium_essence']],
  ['mysticalagriculture:netherite_seeds', ['mysticalagriculture:supremium_essence']],
  ['hostilenetworks:sim_chamber', ['gscore:ionic_processor', 'gscore:decoded_fragment']],
  ['draconicevolution:crafting_core', ['gscore:decoded_fragment']],
  ['draconicevolution:reactor_core', ['gscore:synthesis_core']],
  ['fluxnetworks:flux_point', ['gscore:ionic_processor'], 'fluxnetworks:wipe_'],
  ['fluxnetworks:flux_plug', ['gscore:ionic_processor'], 'fluxnetworks:wipe_'],
  ['fluxnetworks:flux_controller', ['gscore:ionic_processor'], 'fluxnetworks:wipe_'],
  ['ars_nouveau:enchanting_apparatus', ['gscore:spirulina']],
  ['ars_nouveau:imbuement_chamber', ['gscore:spirulina']],
  ['occultism:book_of_binding_foliot', ['gscore:organic_circuit']],
  ['occultism:dimensional_matrix', ['gscore:organic_circuit']],
  ['irons_spellbooks:arcane_anvil', ['gscore:resonance_alloy']],
  ['irons_spellbooks:diamond_spell_book', ['gscore:resonance_alloy']],
  ['irons_spellbooks:netherite_spell_book', ['gscore:resonance_alloy']],
  ['apotheosis:augmenting_table', ['gscore:resonance_alloy']],
  ['apotheosis:reforging_table', ['gscore:resonance_alloy']],
  ['sophisticatedstorage:basic_to_diamond_tier_upgrade', ['c:ingots/steel']],
  ['sophisticatedstorage:basic_to_gold_tier_upgrade', ['c:ingots/steel']],
  ['sophisticatedstorage:copper_to_diamond_tier_upgrade', ['c:ingots/steel']],
  ['sophisticatedstorage:copper_to_gold_tier_upgrade', ['c:ingots/steel']],
  ['sophisticatedstorage:gold_to_diamond_tier_upgrade', ['c:ingots/steel']],
  ['sophisticatedstorage:iron_to_diamond_tier_upgrade', ['c:ingots/steel']],
  ['sophisticatedstorage:iron_to_gold_tier_upgrade', ['c:ingots/steel']],
  ['sophisticatedbackpacks:diamond_backpack', ['c:ingots/steel']],
  ['sophisticatedbackpacks:gold_backpack', ['c:ingots/steel']],
  ['functionalstorage:diamond_upgrade', ['c:ingots/steel']],
  ['functionalstorage:gold_upgrade', ['c:ingots/steel']],
  ['waystones:warp_stone', ['gscore:decoded_fragment']],
  ['extendedae:machine_frame', ['gscore:ionic_processor']],
  ['advanced_ae:quantum_alloy', ['gscore:decoded_fragment'], '_from_block$'],
  ['waystones:warp_scroll', ['irons_spellbooks:arcane_essence']],
  ['waystones:return_scroll', ['irons_spellbooks:arcane_essence']],
  ['chickens:roost', ['gscore:organic_circuit']],
  ['chickens:nest', ['gscore:organic_circuit']],
  ['chickens:breeder', ['gscore:biosphere_seed']],
  ['chickens:catcher', ['gscore:organic_circuit']],
  ['chickens:collector', ['gscore:organic_circuit']],
  ['chickens:henhouse', ['gscore:organic_circuit']],
  ['chickens:henhouse_acacia', ['gscore:organic_circuit']],
  ['chickens:henhouse_birch', ['gscore:organic_circuit']],
  ['chickens:henhouse_dark_oak', ['gscore:organic_circuit']],
  ['chickens:henhouse_jungle', ['gscore:organic_circuit']],
  ['chickens:henhouse_spruce', ['gscore:organic_circuit']],
  ['chickens:incubator', ['gscore:ionic_processor']],
  ['chickens:mechanical_roost', ['gscore:ionic_processor']],
  ['chickens:mechanical_nest', ['gscore:ionic_processor']],
  ['chickens:avian_flux_converter', ['gscore:ionic_processor']],
  ['chickens:avian_fluid_converter', ['gscore:ionic_processor']],
  ['chickens:avian_dousing_machine', ['gscore:ionic_processor', 'gscore:magnetic_coil']],
  ['chickens:roost_generator', ['gscore:decoded_fragment']],
  // Ajouts de la vague 2026-12-02 (recettes/mods/botania.js, undergarden.js, scannable.js, rftoolsbuilder.js, createoreexcavation.js).
  ['botania:orechid', ['gscore:ionic_processor']],
  ['botania:orechid_ignem', ['gscore:ionic_processor']],
  ['botania:bubbell', ['gscore:valve_circuit']],
  ['botania:mana_fluxfield', ['gscore:ionic_processor']],
  ['undergarden:catalyst', ['gscore:valve_circuit']],
  ['scannable:scanner', ['gscore:ionic_processor']],
  ['rftoolsbuilder:builder', ['gscore:ionic_processor']],
  ['createoreexcavation:drilling_machine', ['gscore:valve_circuit']],
  // Deux mods de la seconde passe : industrie et réacteurs, sans verrou sur les conduits ni le bâti décoratif.
  ['enderio:sag_mill', ['gscore:valve_circuit'], '^enderio:erase_'],
  ['enderio:alloy_smelter', ['gscore:organic_circuit'], '^enderio:erase_'],
  ['enderio:soul_binder', ['gscore:decoded_fragment'], '^enderio:erase_'],
  // La liaison d'âme conserve le NBT d'un générateur déjà créé : elle ne le fabrique pas.
  ['enderio:powered_spawner', ['gscore:decoded_fragment'], '^enderio:(erase_|soulbinding/)'],
  ['bigreactors:basic_reactorcontroller', ['gscore:magnetic_coil']],
  ['bigreactors:basic_reactorfuelrod', ['gscore:magnetic_coil']],
  ['bigreactors:reinforced_reactorcontroller', ['gscore:decoded_fragment']],
  // Grandes oeuvres (recipes/grandes_oeuvres.js) : chaque oeuvre exige son segment, chaque segment sa matière d'ère.
  ['gscore:glacial_vat', ['gscore:frozen_crucible', 'exdeorum:stone_barrel']],
  ['gscore:frozen_crucible', ['gscore:regolith_ice']],
  ['gscore:atmosphere_mill', ['gscore:wind_rotor']],
  ['gscore:wind_rotor', ['create:windmill_bearing', 'create:white_sail']],
  ['gscore:ysorite_drillhead', ['gscore:ysorite_ingot', 'gscore:valve_circuit']],
  ['gscore:ysorite_ingot', ['c:ingots/steel']],
  // Fours d'Ysora (recipes/mods/ironfurnaces.js) : chaque palier exige la matière de son ère.
  ['ironfurnaces:allthemodium_furnace', ['gscore:ysorite_ingot']],
  ['ironfurnaces:vibranium_furnace', ['gscore:resonance_alloy']],
  ['ironfurnaces:unobtainium_furnace', ['gscore:synthesis_core']],
  ['ironfurnaces:upgrade_allthemodium', ['gscore:ysorite_ingot']],
  ['ironfurnaces:upgrade_vibranium', ['gscore:resonance_alloy']],
  ['ironfurnaces:upgrade_unobtainium', ['gscore:synthesis_core']],
  ['gscore:green_ark', ['gscore:aura_keystone', 'gscore:biosphere_seed']],
  ['gscore:aura_keystone', ['gscore:terraforming_pylon']],
  ['gscore:magnetosphere_plant', ['gscore:field_stabilizer']],
  ['gscore:field_stabilizer', ['gscore:magnetic_coil']],
  ['gscore:open_archive', ['gscore:archive_plate']],
  ['gscore:archive_plate', ['gscore:decoded_fragment']],
  ['gscore:heart_reactor', ['gscore:synthesis_core']],
  // Click Machine : pas de recette modifiée, le verrou est la fleur de chorus (End, ère 5). On vérifie qu'il tient.
  ['clickmachine:click_machine', ['minecraft:chorus_flower']],
  // Lot C2 : recettes de mods rebranchées (recipes/mods/*.js, un fichier par mod, détail dans docs/recettes/mods.md).
  // Mekanism Generators
  ['mekanismgenerators:solar_generator', ['gscore:organic_circuit']],
  ['mekanismgenerators:advanced_solar_generator', ['gscore:ionic_processor']],
  ['mekanismgenerators:bio_generator', ['gscore:organic_circuit']],
  ['mekanismgenerators:wind_generator', ['gscore:organic_circuit']],
  ['mekanismgenerators:heat_generator', ['gscore:valve_circuit']],
  ['mekanismgenerators:gas_burning_generator', ['gscore:ionic_processor']],
  ['mekanismgenerators:turbine_valve', ['gscore:magnetic_coil']],
  ['mekanismgenerators:rotational_complex', ['gscore:magnetic_coil']],
  ['mekanismgenerators:control_rod_assembly', ['gscore:magnetic_coil']],
  ['mekanismgenerators:fission_fuel_assembly', ['gscore:magnetic_coil']],
  ['mekanismgenerators:fusion_reactor_controller', ['gscore:decoded_fragment']],
  ['mekanismgenerators:fusion_reactor_port', ['gscore:decoded_fragment']],
  ['mekanismgenerators:laser_focus_matrix', ['gscore:decoded_fragment']],
  // MFFS (champs de force)
  ['mffs:projector', ['gscore:ionic_processor']],
  ['mffs:coercion_deriver', ['gscore:magnetic_coil']],
  ['mffs:fortron_capacitor', ['gscore:magnetic_coil']],
  ['mffs:biometric_identifier', ['gscore:ionic_processor']],
  ['mffs:interdiction_matrix', ['gscore:ionic_processor']],
  ['mffs:remote_controller', ['gscore:organic_circuit']],
  // CC: Tweaked (ordinateurs)
  ['computercraft:computer_normal', ['gscore:valve_circuit']],
  ['computercraft:computer_advanced', ['gscore:organic_circuit'], '_upgrade$'],
  ['computercraft:wireless_modem_normal', ['gscore:organic_circuit'], '^computercraft:(turtle|pocket)_'],
  ['computercraft:wireless_modem_advanced', ['gscore:ionic_processor'], '^computercraft:(turtle|pocket)_'],
  // Advanced Peripherals
  ['advancedperipherals:me_bridge', ['gscore:ionic_processor']],
  ['advancedperipherals:chunk_controller', ['gscore:magnetic_coil']],
  ['advancedperipherals:geo_scanner', ['gscore:ionic_processor']],
  ['advancedperipherals:inventory_manager', ['gscore:organic_circuit']],
  ['advancedperipherals:nbt_storage', ['gscore:organic_circuit']],
  ['advancedperipherals:weak_automata_core', ['gscore:organic_circuit']],
  ['advancedperipherals:ae_disk_cell_256m', ['gscore:decoded_fragment']],
  // Create Enchantment Industry
  ['create_enchantment_industry:infuser', ['gscore:organic_circuit']],
  ['create_enchantment_industry:printer', ['gscore:organic_circuit']],
  ['create_enchantment_industry:gem_cutter', ['gscore:ionic_processor']],
  ['create_enchantment_industry:ender_woven_bag', ['gscore:ionic_processor']],
  // Compact Machines
  ['compactmachines:shrinking_module', ['gscore:ionic_processor']],
  ['compactmachines:enlarging_module', ['gscore:ionic_processor']],
  ['compactmachines:personal_shrinking_device', ['gscore:decoded_fragment']],
  // Integrated Dynamics, Tunnels, Crafting, Terminals, Scripting
  ['integrateddynamics:logic_programmer', ['gscore:valve_circuit'], '_(from|to)_portable$'],
  ['integrateddynamics:materializer', ['gscore:valve_circuit']],
  ['integrateddynamics:energy_battery', ['gscore:valve_circuit']],
  ['integrateddynamics:mechanical_squeezer', ['gscore:valve_circuit']],
  ['integrateddynamics:mechanical_drying_basin', ['gscore:valve_circuit']],
  ['integrateddynamics:coal_generator', ['gscore:valve_circuit']],
  ['integrateddynamics:logic_director', ['gscore:organic_circuit']],
  ['integratedtunnels:part_interface_energy', ['gscore:valve_circuit']],
  ['integratedtunnels:part_exporter_world_block', ['gscore:organic_circuit']],
  ['integratedtunnels:part_importer_world_block', ['gscore:organic_circuit']],
  ['integratedtunnels:part_player_simulator', ['gscore:ionic_processor']],
  ['integratedcrafting:part_interface_crafting', ['gscore:valve_circuit']],
  ['integratedterminals:part_terminal_storage', ['gscore:organic_circuit']],
  ['integratedterminals:part_terminal_crafting_job', ['gscore:ionic_processor']],
  ['integratedterminals:terminal_storage_portable', ['gscore:ionic_processor']],
  ['integratedscripting:part_terminal_scripting', ['gscore:ionic_processor']],
  ['integratedscripting:scripting_drive', ['gscore:organic_circuit']],
  // Iron Jetpacks
  ['ironjetpacks:basic_coil', ['gscore:organic_circuit']],
  ['ironjetpacks:advanced_coil', ['gscore:magnetic_coil']],
  ['ironjetpacks:elite_coil', ['gscore:resonance_alloy']],
  ['ironjetpacks:ultimate_coil', ['gscore:decoded_fragment']],
  // Mob Grinding Utils
  ['mob_grinding_utils:entity_spawner', ['gscore:ionic_processor']],
  ['mob_grinding_utils:saw', ['gscore:valve_circuit']],
  ['mob_grinding_utils:absorption_hopper', ['gscore:organic_circuit']],
  ['mob_grinding_utils:ender_inhibitor_on', ['gscore:organic_circuit']],
  // Modular Routers
  ['modularrouters:modular_router', ['gscore:valve_circuit']],
  ['modularrouters:sender_module_2', ['gscore:organic_circuit']],
  ['modularrouters:sender_module_3', ['gscore:ionic_processor']],
  ['modularrouters:puller_module_2', ['gscore:organic_circuit']],
  ['modularrouters:vacuum_module', ['gscore:valve_circuit']],
  ['modularrouters:player_module', ['gscore:ionic_processor']],
  // XNet
  ['xnet:controller', ['gscore:valve_circuit']],
  ['xnet:router', ['gscore:organic_circuit']],
  ['xnet:wireless_router', ['gscore:ionic_processor']],
  ['xnet:advanced_connector_blue', ['gscore:organic_circuit'], '_dye$'],
  ['xnet:connector_upgrade', ['gscore:organic_circuit']],
  // Wireless Chargers
  ['wirelesschargers:basic_wireless_player_charger', ['gscore:organic_circuit']],
  ['wirelesschargers:basic_wireless_block_charger', ['gscore:organic_circuit']],
  ['wirelesschargers:advanced_wireless_player_charger', ['gscore:ionic_processor']],
  ['wirelesschargers:advanced_wireless_block_charger', ['gscore:ionic_processor']],
  // Entangled
  ['entangled:block', ['gscore:magnetic_coil'], '_clear_nbt$'],
  ['entangled:item', ['gscore:magnetic_coil']],
  // Utilitarian
  ['utilitarian:angel_block', ['gscore:organic_circuit']],
  // Item Collectors
  ['itemcollectors:basic_collector', ['gscore:organic_circuit']],
  ['itemcollectors:advanced_collector', ['gscore:ionic_processor']],
  // Mekanistic Routers
  ['mekanisticrouters:chemical_module_mk1', ['gscore:organic_circuit']],
  ['mekanisticrouters:chemical_upgrade', ['gscore:organic_circuit']],
  ['mekanisticrouters:chemical_module_mk2', ['gscore:ionic_processor']],
  ['mekanisticrouters:chemical_refill_module', ['gscore:ionic_processor']],
  // Mekanism More Machines
  ['mekmm:replicator', ['gscore:synthesis_core']],
  ['mekmm:chemical_replicator', ['gscore:synthesis_core']],
  ['mekmm:fluid_replicator', ['gscore:synthesis_core']],
  ['mekmm:large_antiprotonic_nucleosynthesizer', ['gscore:synthesis_core']],
  ['mekmm:large_wind_generator', ['gscore:ionic_processor']],
  ['mekmm:large_solar_neutron_activator', ['gscore:ionic_processor']],
  ['mekmm:large_heat_generator', ['gscore:magnetic_coil']],
  ['mekmm:large_gas_burning_generator', ['gscore:magnetic_coil']],
  ['mekmm:advanced_electrolysis_core', ['gscore:ionic_processor']],
  ['mekmm:wireless_transmission_station', ['gscore:ionic_processor']],
  ['mekmm:wireless_charging_station', ['gscore:organic_circuit']],
  ['mekmm:planting_station', ['gscore:organic_circuit']],
  ['mekmm:recycler', ['gscore:organic_circuit']],
  // Mekanism Additions
  ['mekanismadditions:walkie_talkie', ['gscore:organic_circuit']],
  // Ars Elemental
  ['ars_elemental:fire_focus', ['gscore:magnetic_coil']],
  ['ars_elemental:fire_relay', ['gscore:organic_circuit']],
  // Ars Additions
  ['ars_additions:warp_index', ['gscore:decoded_fragment']],
  ['ars_additions:source_spawner', ['gscore:ionic_processor']],
  ['ars_additions:undying_charm', ['gscore:resonance_alloy']],
  ['ars_additions:wayfinder', ['gscore:organic_circuit']],
  // Nature's Aura
  ['naturesaura:chunk_loader', ['gscore:magnetic_coil']],
  ['naturesaura:rf_converter', ['gscore:ionic_processor']],
  ['naturesaura:time_changer', ['gscore:ionic_processor']],
  ['naturesaura:weather_changer', ['gscore:ionic_processor']],
  ['naturesaura:animal_spawner', ['gscore:organic_circuit']],
  ['naturesaura:ender_access', ['gscore:organic_circuit']],
  ['naturesaura:generator_limit_remover', ['gscore:ionic_processor']],
  ['naturesaura:fortress_finder', ['gscore:magnetic_coil']],
  ['naturesaura:outpost_finder', ['gscore:magnetic_coil']],
  ['naturesaura:loot_finder', ['gscore:ionic_processor']],
  ['naturesaura:end_city_finder', ['gscore:decoded_fragment']],
  ['naturesaura:netherite_finder', ['gscore:decoded_fragment']],
  ['naturesaura:dimension_rail_nether', ['gscore:magnetic_coil']],
  ['naturesaura:dimension_rail_end', ['gscore:decoded_fragment']],
  // Forbidden Arcanus
  ['forbidden_arcanus:dark_nether_star', ['gscore:decoded_fragment']],
  ['forbidden_arcanus:soul_extractor', ['gscore:organic_circuit']],
  ['forbidden_arcanus:clibano_core', ['gscore:magnetic_coil']],
  ['forbidden_arcanus:arcane_dragon_egg', ['gscore:decoded_fragment']],
  ['forbidden_arcanus:magic_wand', ['gscore:organic_circuit']],
  // Psi
  ['psi:programmer', ['gscore:organic_circuit']],
  ['psi:cad_assembler', ['gscore:organic_circuit']],
  ['psi:spell_drive', ['gscore:organic_circuit']],
  ['psi:cad_assembly_psimetal', ['gscore:ionic_processor'], '_upgrade$'],
  ['psi:cad_core_overclocked', ['gscore:magnetic_coil']],
  ['psi:cad_core_hyperclocked', ['gscore:resonance_alloy']],
  ['psi:exosuit_controller', ['gscore:ionic_processor']],
  ['psi:psimetal_exosuit_chestplate', ['gscore:magnetic_coil']],
  // EvilCraft
  ['evilcraft:blood_infuser', ['gscore:organic_circuit']],
  ['evilcraft:exalted_crafter', ['gscore:ionic_processor']],
  ['evilcraft:blood_pearl_of_teleportation', ['gscore:decoded_fragment']],
  ['evilcraft:kineticator', ['gscore:organic_circuit']],
  // Reliquary
  ['reliquary:handgun', ['gscore:ionic_processor']],
  ['reliquary:ender_staff', ['gscore:decoded_fragment']],
  ['reliquary:ice_magus_rod', ['gscore:magnetic_coil']],
  ['reliquary:harvest_rod', ['gscore:organic_circuit']],
  ['reliquary:lantern_of_paranoia', ['gscore:organic_circuit']],
  ['reliquary:glacial_staff', ['gscore:magnetic_coil']],
  ['reliquary:alkahestry_altar', ['gscore:valve_circuit']],
  // Apothic Enchanting
  ['apothic_enchanting:apothic_enchanting_table', ['gscore:organic_circuit']],
  ['apothic_enchanting:library', ['gscore:ionic_processor']],
  ['apothic_enchanting:draconic_endshelf', ['gscore:decoded_fragment']],
  ['apothic_enchanting:echoing_deepshelf', ['gscore:ionic_processor']],
  ['apothic_enchanting:blazing_hellshelf', ['gscore:magnetic_coil']],
  ['apothic_enchanting:pearl_endshelf', ['gscore:organic_circuit']],
  // Sophisticated Backpacks
  ['sophisticatedbackpacks:stack_upgrade_tier_2', ['gscore:organic_circuit'], '_to_tier_|_from_'],
  ['sophisticatedbackpacks:stack_upgrade_tier_3', ['gscore:ionic_processor'], '_to_tier_|_from_'],
  ['sophisticatedbackpacks:stack_upgrade_tier_4', ['gscore:resonance_alloy'], '_to_tier_|_from_'],
  ['sophisticatedbackpacks:stack_upgrade_omega_tier', ['gscore:decoded_fragment'], '_to_tier_|_from_'],
  ['sophisticatedbackpacks:inception_upgrade', ['gscore:ionic_processor'], '_to_tier_|_from_'],
  ['sophisticatedbackpacks:everlasting_upgrade', ['gscore:organic_circuit'], '_to_tier_|_from_'],
  // Sophisticated Storage
  ['sophisticatedstorage:controller', ['gscore:organic_circuit'], '_to_tier_|_from_|_conversion'],
  ['sophisticatedstorage:storage_io', ['gscore:organic_circuit'], '_to_tier_|_from_|_conversion'],
  ['sophisticatedstorage:stack_upgrade_tier_2', ['gscore:organic_circuit'], '_to_tier_|_from_|_conversion'],
  ['sophisticatedstorage:stack_upgrade_tier_3', ['gscore:ionic_processor'], '_to_tier_|_from_|_conversion'],
  ['sophisticatedstorage:stack_upgrade_tier_4', ['gscore:resonance_alloy'], '_to_tier_|_from_|_conversion'],
  ['sophisticatedstorage:stack_upgrade_omega_tier', ['gscore:decoded_fragment'], '_to_tier_|_from_|_conversion'],
  // Functional Storage
  ['functionalstorage:ender_drawer', ['gscore:ionic_processor']],
  ['functionalstorage:storage_controller', ['gscore:organic_circuit']],
  ['functionalstorage:compacting_drawer', ['gscore:organic_circuit']],
  ['functionalstorage:controller_extension', ['gscore:organic_circuit']],
  ['functionalstorage:void_upgrade', ['gscore:valve_circuit']],
  ['functionalstorage:water_generator_upgrade', ['gscore:pressure_cell']],
  // MEGA Cells
  ['megacells:cell_component_1m', ['gscore:ionic_processor']],
  ['megacells:cell_component_4m', ['gscore:magnetic_coil']],
  ['megacells:cell_component_16m', ['gscore:resonance_alloy']],
  ['megacells:cell_component_64m', ['gscore:decoded_fragment']],
  ['megacells:cell_component_256m', ['gscore:synthesis_core']],
  // Applied Mekanistics
  ['appmek:chemical_cell_housing', ['gscore:ionic_processor']],
  ['appmek:chemical_storage_cell_256k', ['gscore:decoded_fragment'], 'disassembly|upgrade'],
  // Advanced AE
  ['advanced_ae:flight_card', ['gscore:decoded_fragment']],
  ['advanced_ae:flight_drift_card', ['gscore:decoded_fragment']],
  ['advanced_ae:magnet_card', ['gscore:ionic_processor']],
  ['advanced_ae:regeneration_card', ['gscore:ionic_processor']],
  ['advanced_ae:recharging_card', ['gscore:ionic_processor']],
  ['advanced_ae:portable_workbench_card', ['gscore:magnetic_coil']],
  ['advanced_ae:reaction_chamber', ['gscore:decoded_fragment']],
  // AE2 Additions
  ['ae2additions:me_wireless_transceiver', ['gscore:ionic_processor']],
  // ExtendedAE
  ['extendedae:crystal_assembler', ['gscore:magnetic_coil']],
  ['extendedae:assembler_matrix_frame', ['gscore:magnetic_coil']],
  ['extendedae:wireless_ex_pat', ['gscore:decoded_fragment']],
  ['extendedae:ingredient_buffer', ['gscore:ionic_processor']],
  // Applied Flux
  ['appflux:flux_accessor', ['gscore:ionic_processor']],
  ['appflux:core_16m', ['gscore:resonance_alloy']],
  ['appflux:core_256m', ['gscore:decoded_fragment']],
  ['appflux:induction_card', ['gscore:ionic_processor']],
  // Ender Storage
  ['enderstorage:ender_chest', ['gscore:magnetic_coil'], 'recolour_'],
  ['enderstorage:ender_tank', ['gscore:magnetic_coil'], 'recolour_'],
  ['enderstorage:ender_pouch', ['gscore:magnetic_coil'], 'recolour_'],
  // LaserIO
  ['laserio:laser_connector', ['gscore:organic_circuit']],
  ['laserio:laser_connector_advanced', ['gscore:ionic_processor']],
  ['laserio:overclocker_card', ['gscore:ionic_processor']],
  ['laserio:overclocker_node', ['gscore:ionic_processor']],
  ['laserio:card_energy', ['gscore:valve_circuit'], '_nbtclear$'],
  // Pipez
  ['pipez:improved_upgrade', ['gscore:organic_circuit']],
  ['pipez:advanced_upgrade', ['gscore:ionic_processor']],
  ['pipez:ultimate_upgrade', ['gscore:resonance_alloy']],
  // Botany Pots Tiers
  ['botanypotstiers:elite_upgrade', ['gscore:ionic_processor']],
  ['botanypotstiers:mega_upgrade', ['gscore:decoded_fragment']],
  // Mystical Agradditions
  ['mysticalagradditions:awakened_draconium_crux', ['gscore:synthesis_core']],
  ['mysticalagradditions:dragon_egg_crux', ['gscore:synthesis_core']],
  ['mysticalagradditions:gaia_spirit_crux', ['gscore:synthesis_core']],
  ['mysticalagradditions:insanium_farmland', ['gscore:synthesis_core'], '_till$'],
  // Applied Cooking
  ['appliedcooking:kitchen_station', ['gscore:ionic_processor']],
  // Tempad
  ['tempad:tempad', ['gscore:decoded_fragment']],
  ['tempad:time_twister', ['gscore:decoded_fragment']],
  ['tempad:player_teleport_upgrade', ['gscore:decoded_fragment']],
  ['tempad:new_location_upgrade', ['gscore:decoded_fragment']],
  ['tempad:chronon_battery', ['gscore:magnetic_coil']],
  // Explorer's Compass et Nature's Compass
  ['explorerscompass:explorerscompass', ['gscore:decoded_fragment'], 'repair_'],
  ['naturescompass:naturescompass', ['gscore:ionic_processor'], 'repair_'],
]

// Sorties qu'aucune recette du type donné ne doit produire (contournements fermés).
const GS_FORBID = [
  ['minecraft:nether_star', 'alchemistry:combiner'],
  ['minecraft:ender_pearl', 'alchemistry:combiner'],
  ['minecraft:shulker_shell', 'alchemistry:combiner'],
  ['minecraft:wither_skeleton_skull', 'alchemistry:combiner'],
  // Create Ore Excavation : pas de diamant, d'émeraude, de débris antique ni d'eau par veine.
  ['createoreexcavation:raw_diamond', 'createoreexcavation:drilling'],
  ['createoreexcavation:raw_emerald', 'createoreexcavation:drilling'],
  ['minecraft:ancient_debris', 'createoreexcavation:drilling'],
  ['minecraft:water', 'createoreexcavation:extracting'],
]

ServerEvents.loaded(event => {
  let server = event.server
  let Recipe = Java.loadClass('net.minecraft.world.item.crafting.Recipe')
  let JsonOps = Java.loadClass('com.mojang.serialization.JsonOps')
  let ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE)

  // Sorties déclarées dans le JSON d'une recette : tout ce qui est sous result, results, output, outputs.
  let collect = (node, acc) => {
    if (node === null || node === undefined) return
    if (typeof node === 'string') { acc.push(node); return }
    if (Array.isArray(node)) { node.forEach(n => collect(n, acc)); return }
    if (typeof node === 'object') {
      if (typeof node.id === 'string') acc.push(node.id)
      if (typeof node.item === 'string') acc.push(node.item)
      for (let k of Object.keys(node)) {
        if (k === 'id' || k === 'item' || k === 'count' || k === 'chance') continue
        collect(node[k], acc)
      }
    }
  }

  let byOutput = {}
  let all = []
  let unreadable = 0
  let holders = server.recipeManager.getRecipes().toArray()
  for (let i = 0; i < holders.length; i++) {
    let holder = holders[i]
    let id = String(holder.id())
    let text = null
    try {
      let res = Recipe.CODEC.encodeStart(ops, holder.value())
      let opt = res.result()
      if (opt.isPresent()) text = String(opt.get())
    } catch (e) {
      text = null
    }
    if (text === null) { unreadable++; all.push({ id: id, type: '?', text: null }); continue }
    let type = '?'
    let outs = []
    try {
      let json = JSON.parse(text)
      type = String(json.type)
      for (let k of ['result', 'results', 'output', 'outputs']) {
        if (json[k] !== undefined) collect(json[k], outs)
      }
    } catch (e) {
      unreadable++
    }
    let rec = { id: id, type: type, text: text, outs: outs }
    all.push(rec)
    for (let o of outs) {
      if (!byOutput[o]) byOutput[o] = []
      byOutput[o].push(rec)
    }
  }

  let ok = 0
  let fail = 0
  let report = (good, id, reason) => {
    if (good) { ok++; console.info('[GS-CHECK] OK ' + id) }
    else { fail++; console.error('[GS-CHECK] FAIL ' + id + ' ' + reason) }
  }

  for (let [out, comps, skip] of GS_MACHINES) {
    // skip : expression régulière des identifiants de recettes à ignorer (démontage d'essence, remise à zéro de configuration)
    let recipes = (byOutput[out] || []).filter(r => !(skip && new RegExp(skip).test(r.id)))
    if (recipes.length === 0) { report(false, out, 'aucune recette ne produit cette sortie'); continue }
    let reason = null
    for (let r of recipes) {
      for (let c of comps) {
        if (!r.text.includes('"' + c + '"')) { reason = 'la recette ' + r.id + ' (' + r.type + ') ne contient pas ' + c; break }
      }
      if (reason) break
    }
    report(reason === null, out, reason)
  }

  for (let [out, type] of GS_FORBID) {
    let bad = (byOutput[out] || []).filter(r => r.type === type)
    report(bad.length === 0, out + ' interdit via ' + type, 'recettes encore présentes : ' + bad.map(r => r.id).join(', '))
  }

  console.info('[GS-CHECK] ' + all.length + ' recettes lues, ' + unreadable + ' illisibles')
  console.info('[GS-CHECK] ' + ok + ' OK, ' + fail + ' FAIL')
})
