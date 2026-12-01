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
// La liste est produite à partir de docs/recettes/refonte.md et des fichiers recipes/mods/*.js.

const GS_MACHINES = [
  ['immersiveengineering:workbench', ['galactic:hull_plate']],
  ['immersiveengineering:generator', ['galactic:valve_circuit']],
  ['immersiveengineering:sample_drill', ['galactic:ionic_processor']],
  ['pneumaticcraft:air_compressor', ['galactic:hull_plate']],
  ['pneumaticcraft:refinery', ['galactic:pressure_cell']],
  ['pneumaticcraft:assembly_controller', ['galactic:pressure_cell']],
  ['pneumaticcraft:drone', ['galactic:ionic_processor']],
  ['createaddition:alternator', ['galactic:atmospheric_mechanism']],
  ['mekanism:purification_chamber', ['galactic:pressure_cell']],
  ['mekanism:chemical_injection_chamber', ['galactic:ionic_processor']],
  ['mekanism:chemical_dissolution_chamber', ['galactic:ionic_processor']],
  ['mekanismgenerators:fission_reactor_port', ['galactic:magnetic_coil']],
  ['mekanism:sps_port', ['galactic:synthesis_core']],
  ['industrialforegoing:laser_drill', ['galactic:ionic_processor']],
  ['industrialforegoing:ore_laser_base', ['galactic:resonance_alloy']],
  ['industrialforegoing:fluid_laser_base', ['galactic:resonance_alloy']],
  ['industrialforegoing:black_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:blue_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:brown_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:cyan_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:gray_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:green_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:light_blue_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:light_gray_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:lime_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:magenta_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:orange_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:pink_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:purple_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:red_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:white_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['industrialforegoing:yellow_laser_lens', ['galactic:ionic_processor'], '_recolor$'],
  ['powah:energizing_orb', ['galactic:ionic_processor']],
  ['powah:reactor_starter', ['galactic:magnetic_coil']],
  ['ae2:inscriber', ['galactic:hull_plate']],
  ['ae2:molecular_assembler', ['galactic:ionic_processor']],
  ['ae2:spatial_io_port', ['galactic:decoded_fragment']],
  ['nuclearcraft:fission_reactor_controller', ['galactic:magnetic_coil']],
  ['nuclearcraft:linear_accelerator_controller', ['galactic:magnetic_coil']],
  ['nuclearcraft:ring_accelerator_controller', ['galactic:magnetic_coil']],
  ['alchemistry:dissolver', ['galactic:ionic_processor']],
  ['alchemistry:combiner', ['galactic:ionic_processor']],
  ['oritech:pulverizer_block', ['galactic:valve_circuit']],
  ['oritech:foundry_block', ['galactic:valve_circuit']],
  ['oritech:centrifuge_block', ['galactic:valve_circuit']],
  ['oritech:powered_furnace_block', ['galactic:valve_circuit']],
  ['oritech:assembler_block', ['galactic:ionic_processor']],
  ['oritech:atomic_forge_block', ['galactic:ionic_processor']],
  ['oritech:laser_arm_block', ['galactic:ionic_processor']],
  ['oritech:enchanter_block', ['galactic:ionic_processor']],
  ['ad_astra:tier_1_rocket', ['galactic:ionic_processor']],
  ['ad_astra:tier_2_rocket', ['galactic:decoded_fragment']],
  ['ad_astra:tier_3_rocket', ['galactic:decoded_fragment', 'galactic:resonance_alloy']],
  ['ad_astra:tier_4_rocket', ['galactic:decoded_fragment', 'galactic:resonance_alloy']],
  ['mysticalagriculture:prudentium_essence', ['galactic:organic_circuit'], '_uncraft'],
  ['mysticalagriculture:tertium_essence', ['galactic:resonance_alloy'], '_uncraft'],
  ['mysticalagriculture:imperium_essence', ['galactic:decoded_fragment'], '_uncraft'],
  ['mysticalagriculture:supremium_essence', ['galactic:synthesis_core'], '_uncraft'],
  ['mysticalagriculture:diamond_seeds', ['mysticalagriculture:supremium_essence']],
  ['mysticalagriculture:draconium_seeds', ['mysticalagriculture:supremium_essence']],
  ['mysticalagriculture:netherite_seeds', ['mysticalagriculture:supremium_essence']],
  ['hostilenetworks:sim_chamber', ['galactic:ionic_processor', 'galactic:decoded_fragment']],
  ['draconicevolution:crafting_core', ['galactic:decoded_fragment']],
  ['draconicevolution:reactor_core', ['galactic:synthesis_core']],
  ['fluxnetworks:flux_point', ['galactic:ionic_processor'], 'fluxnetworks:wipe_'],
  ['fluxnetworks:flux_plug', ['galactic:ionic_processor'], 'fluxnetworks:wipe_'],
  ['fluxnetworks:flux_controller', ['galactic:ionic_processor'], 'fluxnetworks:wipe_'],
  ['ars_nouveau:enchanting_apparatus', ['galactic:spirulina']],
  ['ars_nouveau:imbuement_chamber', ['galactic:spirulina']],
  ['occultism:book_of_binding_foliot', ['galactic:organic_circuit']],
  ['occultism:dimensional_matrix', ['galactic:organic_circuit']],
  ['irons_spellbooks:arcane_anvil', ['galactic:resonance_alloy']],
  ['irons_spellbooks:diamond_spell_book', ['galactic:resonance_alloy']],
  ['irons_spellbooks:netherite_spell_book', ['galactic:resonance_alloy']],
  ['apotheosis:augmenting_table', ['galactic:resonance_alloy']],
  ['apotheosis:reforging_table', ['galactic:resonance_alloy']],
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
  ['waystones:warp_stone', ['galactic:decoded_fragment']],
  ['extendedae:machine_frame', ['galactic:ionic_processor']],
  ['advanced_ae:quantum_alloy', ['galactic:decoded_fragment'], '_from_block$'],
  ['waystones:warp_scroll', ['irons_spellbooks:arcane_essence']],
  ['waystones:return_scroll', ['irons_spellbooks:arcane_essence']],
]

// Sorties qu'aucune recette du type donné ne doit produire (contournements fermés).
const GS_FORBID = [
  ['minecraft:nether_star', 'alchemistry:combiner'],
  ['minecraft:ender_pearl', 'alchemistry:combiner'],
  ['minecraft:shulker_shell', 'alchemistry:combiner'],
  ['minecraft:wither_skeleton_skull', 'alchemistry:combiner'],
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
