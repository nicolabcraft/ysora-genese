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
