// Nettoyage du visualiseur de recettes (JEI) : objets créatifs, de débogage et techniques masqués.
//
// Rien n'est supprimé du jeu : ces objets n'ont aucune recette de progression, ils encombrent seulement la liste des objets
// (capacités infinies, cubes d'énergie créatifs, outils de débogage, blocs de commande). Les doublons de matériaux
// sont déjà masqués par AlmostUnified (recipe_viewer_hiding dans config/almostunified/unification/materials.json).
// Les objets factices des rituels d'Occultism (ritual_dummy, jei_dummy) ne servent qu'à l'affichage de leurs pages.
// Liste établie sur le registre du pack (A2) et croisée avec quests-src : aucun de ces objets n'est une tâche ou une récompense de quête.

const GS_MASQUES = [
  // ae2
  'ae2:creative_energy_cell',
  'ae2:creative_storage_cell',
  'ae2:debug_card',
  'ae2:debug_cube_gen',
  'ae2:debug_energy_gen',
  'ae2:debug_eraser',
  'ae2:debug_item_gen',
  'ae2:debug_meteorite_placer',
  'ae2:debug_phantom_node',
  'ae2:debug_replicator_card',
  // ad_astra_giselle_addon
  'ad_astra_giselle_addon:creative_oxygen_can',
  // ars_elemental
  'ars_elemental:debug',
  // ars_nouveau
  'ars_nouveau:creative_source_jar',
  'ars_nouveau:creative_spell_book',
  'ars_nouveau:debug',
  // bigreactors
  'bigreactors:basic_turbinecreativesteamgenerator',
  'bigreactors:reinforced_reactorcreativewatergenerator',
  'bigreactors:reinforced_turbinecreativesteamgenerator',
  // block_factorys_bosses
  'block_factorys_bosses:placeholder',
  // botania
  'botania:corporea_spark_creative',
  'botania:creative_pool',
  'botania:placeholder',
  // chickens
  'chickens:creative_catcher',
  // create
  'create:creative_blaze_cake',
  'create:creative_crate',
  'create:creative_fluid_tank',
  'create:creative_motor',
  // create_enchantment_industry
  'create_enchantment_industry:creative_bookshelf',
  // createaddition
  'createaddition:creative_energy',
  // draconicevolution
  'draconicevolution:creative_capacitor',
  'draconicevolution:creative_op_capacitor',
  // enderio
  'enderio:creative_power',
  'enderio:creative_tab_icon',
  // evilcraft
  'evilcraft:creative_blood_drop',
  // farmersdelight
  'farmersdelight:debug_pumpkin_pie',
  // fluxnetworks
  'fluxnetworks:admin_configurator',
  // functionalstorage
  'functionalstorage:creative_vending_upgrade',
  // immersiveengineering
  'immersiveengineering:capacitor_creative',
  // integrateddynamics
  'integrateddynamics:energy_battery_creative',
  // integratedtunnels
  'integratedtunnels:dummy_pickaxe',
  // malisisdoorsreborn
  'malisisdoorsreborn:access_card_admin',
  // mekanism
  'mekanism:creative_bin',
  'mekanism:creative_chemical_tank',
  'mekanism:creative_energy_cube',
  'mekanism:creative_fluid_tank',
  // mffs
  'mffs:infinite_power_card',
  // minecraft
  'minecraft:barrier',
  'minecraft:chain_command_block',
  'minecraft:command_block_minecart',
  'minecraft:debug_stick',
  'minecraft:jigsaw',
  'minecraft:light',
  'minecraft:repeating_command_block',
  'minecraft:structure_void',
  // modularrouters
  'modularrouters:creative_module',
  // mysticalagradditions
  'mysticalagradditions:creative_essence',
  // mysticalagriculture
  'mysticalagriculture:creative_soulium_dagger',
  // nuclear_radiation
  'nuclear_radiation:creative_rad_source',
  // nuclearcraft
  'nuclearcraft:creative_particle_source',
  'nuclearcraft:dummy_turbine_blade',
  // occultism
  'occultism:debug_djinni_manage_machine',
  'occultism:debug_djinni_test',
  'occultism:debug_foliot_cleaner',
  'occultism:debug_foliot_farmer',
  'occultism:debug_foliot_lumberjack',
  'occultism:debug_foliot_trader',
  'occultism:debug_foliot_transport_items',
  'occultism:debug_wand',
  'occultism:miner_debug_unspecialized',
  // oritech
  'oritech:creative_storage_block',
  'oritech:creative_tank_block',
  // pneumaticcraft
  'pneumaticcraft:creative_compressed_iron_block',
  'pneumaticcraft:creative_compressor',
  'pneumaticcraft:creative_upgrade',
  // powah
  'powah:energy_cell_creative',
  // psi
  'psi:cad_assembly_creative',
  // sophisticatedstorage
  'sophisticatedstorage:debug_tool',
  // tempad
  'tempad:creative_chronometer',
  // zerocore
  'zerocore:debugtool'
]

RecipeViewerEvents.removeEntries('item', event => {
  GS_MASQUES.forEach(id => event.remove(id))
  event.remove(/^occultism:(ritual|jei)_dummy\//)
})
