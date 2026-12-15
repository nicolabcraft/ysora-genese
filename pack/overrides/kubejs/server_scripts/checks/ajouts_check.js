// Contrôle des ajouts de la mission K1 : chaque recette ajoutée par script est bien chargée, et la table du foliot ne sort aucun minerai sensible.
//
// Sortie dans le journal (seulement avec le drapeau de développement, voir startup_scripts/machines_eres.js) :
//   [GS-K1] OK <id de recette>
//   [GS-K1] FAIL <id ou règle> <raison>
//   [GS-K1] n OK, m FAIL
// Les recettes `event.custom` mal formées sont ignorées sans erreur par Minecraft : seule leur absence ici le montre.

// Recettes ajoutées par script (id exact). Le mineur d'iridium est absent à dessein : le tag c:ores/iridium n'existe pas dans ce pack,
// la condition de la recette (tag non vide) l'écarte au chargement (boot 4 de K1 : FAIL attendu, retiré de la liste).
const GS_K1_RECETTES = [
  'gscore:mods/biocarburants/pnc_ethanol_beetroot', 'gscore:mods/biocarburants/pnc_ethanol_glow_berries',
  'gscore:mods/biocarburants/pnc_ethanol_sugar_cane', 'gscore:mods/biocarburants/ie_ethanol_poisonous_potato',
  'gscore:mods/biocarburants/ie_ethanol_sugar',
  'gscore:broyage/create_steel', 'gscore:broyage/occultism_steel', 'gscore:broyage/create_bronze',
  'gscore:broyage/immersiveengineering_bronze', 'gscore:broyage/occultism_bronze', 'gscore:broyage/create_electrum',
  'gscore:broyage/mekanism_electrum', 'gscore:broyage/occultism_electrum', 'gscore:broyage/create_constantan',
  'gscore:broyage/mekanism_constantan', 'gscore:broyage/occultism_constantan',
  'gscore:mods/naturesaura/animal_spawner_starbuncle', 'gscore:mods/naturesaura/animal_spawner_whirlisprig',
  'gscore:mods/naturesaura/animal_spawner_wilden_hunter', 'gscore:mods/naturesaura/animal_spawner_wilden_stalker',
  'gscore:mods/naturesaura/animal_spawner_wilden_guardian', 'gscore:mods/naturesaura/animal_spawner_deer',
  'gscore:mods/naturesaura/animal_spawner_winter_wolf',
  'gscore:lychee/liveroot', 'gscore:unification/oritech_nickelgem_alloy', 'gscore:unification/oritech_nickelgem_arc',
  'gscore:mods/occultism/miner_diamond_ore', 'gscore:mods/occultism/miner_emerald_ore',
  'gscore:mods/occultism/miner_uranium_ore', 'gscore:mods/occultism/miner_osmium_ore', 'gscore:mods/occultism/miner_draconium_ore',
  'gscore:mods/occultism/ritual_craft_miner_djinni_ores', 'gscore:mods/occultism/ritual_craft_miner_afrit_deeps',
  'gscore:mods/occultism/ritual_craft_miner_marid_master',
  'gscore:era0/small_oxygen_tank', 'gscore:era0/large_oxygen_tank'
]

// Minerais réservés à un rang d'esprit supérieur au foliot : aucune recette de mineur du rang 3 ne doit les sortir.
const GS_K1_MINERAIS_RESERVES = ['diamond', 'emerald', 'iridium', 'uranium', 'uraninite', 'uraninite_dense', 'uraninite_poor',
  'uraninite_regular', 'osmium', 'thorium', 'tungsten', 'titanium', 'platinum', 'lithium', 'boron', 'magnesium', 'mithril',
  'cobalt', 'ardite', 'draconium']

ServerEvents.loaded(event => {
  if (!global.GS_DEV_CHECKS) return
  try {
    gsControleAjouts(event)
  } catch (e) {
    console.error('[GS-K1] FAIL contrôle interrompu : ' + e)
  }
})

function gsControleAjouts(event) {
  const server = event.server
  const Recipe = Java.loadClass('net.minecraft.world.item.crafting.Recipe')
  const JsonOps = Java.loadClass('com.mojang.serialization.JsonOps')
  const ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE)

  const ids = new Set()
  const mineurs = []  // { id, ingredient, resultat } des recettes occultism:miner
  const holders = server.recipeManager.getRecipes().toArray()
  let holder, opt, json
  for (let i = 0; i < holders.length; i++) {
    holder = holders[i]
    ids.add(String(holder.id()))
    if (String(holder.id()).indexOf('occultism:miner/') !== 0 && String(holder.id()).indexOf('gscore:mods/occultism/miner_') !== 0) continue
    try {
      opt = Recipe.CODEC.encodeStart(ops, holder.value()).result()
      if (!opt.isPresent()) continue
      json = JSON.parse(String(opt.get()))
      mineurs.push({ id: String(holder.id()), ingredient: JSON.stringify(json.ingredient), resultat: JSON.stringify(json.result) })
    } catch (e) { /* recette illisible : ignorée */ }
  }

  let ok = 0, fail = 0
  GS_K1_RECETTES.forEach(id => {
    if (ids.has(id)) { ok++; console.info('[GS-K1] OK ' + id) }
    else { fail++; console.error('[GS-K1] FAIL ' + id + ' recette absente du gestionnaire (non chargée ou mal formée)') }
  })

  // Table du foliot (tag occultism:miners/ores ou basic_resources) : aucun minerai réservé.
  let rang3 = 0, fautes = 0
  mineurs.forEach(m => {
    const tableFoliot = m.ingredient.indexOf('"occultism:miners/ores"') >= 0 || m.ingredient.indexOf('"occultism:miners/basic_resources"') >= 0
    if (!tableFoliot) return
    rang3++
    GS_K1_MINERAIS_RESERVES.forEach(n => {
      if (m.resultat.indexOf('"c:ores/' + n + '"') >= 0 || m.resultat.indexOf('minecraft:' + n + '_ore"') >= 0) {
        fautes++
        fail++
        console.error('[GS-K1] FAIL ' + m.id + ' table du foliot : minerai réservé ' + n)
      }
    })
  })
  if (fautes === 0) { ok++; console.info('[GS-K1] OK table du foliot : ' + rang3 + ' recettes, aucun minerai réservé') }
  console.info('[GS-K1] ' + ok + ' OK, ' + fail + ' FAIL')
}
