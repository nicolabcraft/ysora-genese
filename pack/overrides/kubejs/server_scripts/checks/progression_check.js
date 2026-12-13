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
// La liste des machines est dans startup_scripts/machines_eres.js (global.GS_MACHINES), partagée avec les infobulles d'ère.
// Ce contrôle ne tourne qu'avec le drapeau de développement (script startup_scripts/zz_dev_checks.js, créé par `packtool boot`) :
// il sérialise toutes les recettes, ce qui coûte plusieurs secondes sur le thread serveur.

const GS_MACHINES = global.GS_MACHINES  // table dans startup_scripts/machines_eres.js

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
  // Foreuse laser d'Industrial Foregoing (recipes/mods/industrialforegoing_laser.js) : ni diamant, ni émeraude, ni débris antique, ni draconium, ni iridium.
  ['minecraft:ancient_debris', 'industrialforegoing:laser_drill_ore'],
  ['minecraft:diamond_ore', 'industrialforegoing:laser_drill_ore'],
  ['minecraft:emerald_ore', 'industrialforegoing:laser_drill_ore'],
  ['c:ores/draconium', 'industrialforegoing:laser_drill_ore'],
  ['c:raw_materials/iridium', 'industrialforegoing:laser_drill_ore'],
]

ServerEvents.loaded(event => {
  if (!global.GS_DEV_CHECKS) return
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
