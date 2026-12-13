// Contrôle d'unification : une seule pièce par matériau, aucun doublon masqué encore fabricable.
//
// AlmostUnified choisit pour chaque tag de matériau (c:ingots/steel, c:dusts/lead...) un objet cible (priorités de
// config/almostunified/unification/materials.json), masque les autres dans le visualiseur de recettes et remplace
// leurs occurrences dans les recettes qu'il sait lire. Ce contrôle vérifie le résultat une fois toutes les recettes chargées :
// pour chaque tag suivi, il cherche les objets non retenus qu'une recette produit encore.
//
// Sortie dans le journal (seulement avec le drapeau de développement, voir startup_scripts/machines_eres.js) :
//   [GS-UNIF] CIBLE <tag> -> <objet retenu> (<n> objets dans le tag)
//   [GS-UNIF] DOUBLON <tag> <objet masqué> : <n> recette(s) <types> ex. <id>
//   [GS-UNIF] EXCEPTION <objet> ... (doublon accepté, voir GS_UNIF_EXCEPTIONS)
//   [GS-UNIF] n tags suivis, m avec doublon, k exception(s)
// python tools/unif_check.py relit ces lignes dans logs/kubejs/server.log et échoue si un doublon hors exception reste.

// Types de recette qu'AlmostUnified ignore volontairement (ignored_recipe_types) : leurs sorties ne sont pas des doublons.
const GS_UNIF_TYPES_IGNORES = ['chickens:avian_dousing', 'cucumber:shaped_tag']

// Doublons acceptés : objet masqué -> raison. Un objet absent de cette liste qui reste fabricable fait échouer le contrôle.
const GS_UNIF_EXCEPTIONS = {
  'oritech:nickel_ingot': 'recettes de compatibilité d\'Oritech (alliage et four à arc d\'Immersive Engineering) dont la sortie n\'est pas remplacée par AlmostUnified : à traiter par un replaceOutput, hors mission K1'
}

// Variantes de bloc d'un même minerai (ardoise des abîmes, Nether) : blocs distincts voulus, pas des doublons de matière.
const GS_UNIF_VARIANTES_MINERAI = /deepslate|nether/

ServerEvents.loaded(event => {
  if (!global.GS_DEV_CHECKS) return
  try {
    gsControleUnif(event)
  } catch (e) {
    console.error('[GS-UNIF] FAIL contrôle interrompu : ' + e)
  }
})

function gsControleUnif(event) {
  const server = event.server
  const AlmostUnified = Java.loadClass('com.almostreliable.unified.api.AlmostUnified')
  const BuiltInRegistries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
  const Recipe = Java.loadClass('net.minecraft.world.item.crafting.Recipe')
  const JsonOps = Java.loadClass('com.mojang.serialization.JsonOps')
  const ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE)

  const au = AlmostUnified.INSTANCE
  if (!au.isRuntimeLoaded()) {
    console.error('[GS-UNIF] AlmostUnified : runtime non chargé, contrôle impossible')
    return
  }

  // objet produit -> [{ id, type }]
  const produits = {}
  const collect = (node, acc) => {
    if (node === null || node === undefined) return
    if (typeof node === 'string') { acc.push(node); return }
    if (Array.isArray(node)) { node.forEach(n => collect(n, acc)); return }
    if (typeof node === 'object') {
      if (typeof node.id === 'string') acc.push(node.id)
      if (typeof node.item === 'string') acc.push(node.item)
      for (const k of Object.keys(node)) {
        if (k === 'id' || k === 'item' || k === 'count' || k === 'chance') continue
        collect(node[k], acc)
      }
    }
  }
  const holders = server.recipeManager.getRecipes().toArray()
  // Variables hors boucle : Rhino refuse un const redéclaré à chaque tour quand le corps contient try et continue.
  let holder, opt, json, type, outs
  for (let i = 0; i < holders.length; i++) {
    holder = holders[i]
    try {
      opt = Recipe.CODEC.encodeStart(ops, holder.value()).result()
      if (!opt.isPresent()) continue
      json = JSON.parse(String(opt.get()))
      type = String(json.type)
      outs = []
      for (const k of ['result', 'results', 'output', 'outputs']) {
        if (json[k] !== undefined) collect(json[k], outs)
      }
      outs.forEach(o => {
        if (!produits[o]) produits[o] = []
        produits[o].push({ id: String(holder.id()), type: type })
      })
    } catch (e) { /* recette illisible : ignorée */ }
  }

  const tags = au.getTags().toArray()
  let suivis = 0, avecDoublon = 0, exceptions = 0
  const lignes = []
  tags.forEach(tag => {
    const nomTag = String(tag.location())
    const entrees = au.getTagEntries(tag).toArray()
    if (entrees.length < 2) return
    let cible = null
    try { cible = au.getTagTargetItem(tag) } catch (e) { cible = null }
    if (cible === null || cible === undefined) return
    const idCible = String(BuiltInRegistries.ITEM.getKey(cible))
    suivis++
    lignes.push('[GS-UNIF] CIBLE ' + nomTag + ' -> ' + idCible + ' (' + entrees.length + ' objets dans le tag)')
    let doublon = false
    entrees.forEach(item => {
      const id = String(BuiltInRegistries.ITEM.getKey(item))
      if (id === idCible) return
      if (nomTag.indexOf('c:ores/') === 0 && GS_UNIF_VARIANTES_MINERAI.test(id)) return
      const recettes = (produits[id] || []).filter(r => GS_UNIF_TYPES_IGNORES.indexOf(r.type) < 0)
      if (recettes.length === 0) return
      const types = Array.from(new Set(recettes.map(r => r.type))).slice(0, 4).join(',')
      if (GS_UNIF_EXCEPTIONS[id] !== undefined) {
        exceptions++
        lignes.push('[GS-UNIF] EXCEPTION ' + id + ' (' + nomTag + ') : ' + GS_UNIF_EXCEPTIONS[id])
        return
      }
      doublon = true
      lignes.push('[GS-UNIF] DOUBLON ' + nomTag + ' ' + id + ' : ' + recettes.length + ' recette(s) ' + types + ' ex. ' + recettes[0].id)
    })
    if (doublon) avecDoublon++
  })
  lignes.sort()
  lignes.forEach(l => (l.indexOf('DOUBLON') >= 0 ? console.error(l) : console.info(l)))
  const resume = '[GS-UNIF] ' + suivis + ' tags suivis, ' + avecDoublon + ' avec doublon, ' + exceptions + ' exception(s)'
  if (avecDoublon === 0) console.info(resume)
  else console.error(resume)
}
