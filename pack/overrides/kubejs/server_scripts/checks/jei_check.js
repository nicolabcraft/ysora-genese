// Contrôle JEI : chaque objet propre au pack doit être visible dans JEI avec une façon de l'obtenir.
//
// Pour chaque objet du registre dans l'espace de noms « gscore » (objets et blocs KubeJS et du mod compagnon), on exige :
//   - au moins une recette qui le produit (tout type de recette, lue dans le gestionnaire de recettes), OU
//   - une page d'information déclarée dans global.GS_OBTENTION (startup_scripts/obtention.js), affichée par client_scripts/jei_info.js.
// Pour chaque poulet du pack (global.GS_CHICKENS) : parents (page d'élevage de Modern Chickens), OU recette de bain aviaire,
// OU poulet de départ ; et dans tous les cas la page d'information des poulets (client_scripts/jei_info.js) qui lit les mêmes données.
// Sortie dans le journal :
//   [GS-JEI] SANS-RECETTE <id>   objet sans recette ni information : à corriger
//   [GS-JEI] INFO <id>           objet sans recette, couvert par une page d'information
//   [GS-JEI] n objets, m avec recette, k avec information, 0 manquant ; 26 poulets ...
// python tools/jei_check.py relit ces lignes dans logs/kubejs/server.log et échoue s'il manque quelque chose.

ServerEvents.loaded(event => {
  if (!global.GS_DEV_CHECKS) return  // contrôle de développement : voir startup_scripts/machines_eres.js
  const server = event.server
  const BuiltInRegistries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
  const Recipe = Java.loadClass('net.minecraft.world.item.crafting.Recipe')
  const JsonOps = Java.loadClass('com.mojang.serialization.JsonOps')
  const ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE)

  const sorties = new Set()
  const idsRecettes = new Set()
  const collect = (node) => {
    if (node === null || node === undefined) return
    if (typeof node === 'string') { sorties.add(node); return }
    if (Array.isArray(node)) { node.forEach(collect); return }
    if (typeof node === 'object') {
      if (typeof node.id === 'string') sorties.add(node.id)
      if (typeof node.item === 'string') sorties.add(node.item)
      for (const k of Object.keys(node)) {
        if (k === 'id' || k === 'item' || k === 'count' || k === 'chance') continue
        collect(node[k])
      }
    }
  }
  const jeiHolders = server.recipeManager.getRecipes().toArray()
  // Variables déclarées une fois hors de la boucle : Rhino refuse un const redéclaré à chaque tour
  // quand le corps contient try et continue (« redeclaration of var »).
  let jeiHolder, jeiOpt, jeiJson
  for (let i = 0; i < jeiHolders.length; i++) {
    jeiHolder = jeiHolders[i]
    idsRecettes.add(String(jeiHolder.id()))
    try {
      jeiOpt = Recipe.CODEC.encodeStart(ops, jeiHolder.value()).result()
      if (!jeiOpt.isPresent()) continue
      jeiJson = JSON.parse(String(jeiOpt.get()))
      for (const k of ['result', 'results', 'output', 'outputs']) {
        if (jeiJson[k] !== undefined) collect(jeiJson[k])
      }
    } catch (e) { /* recette illisible : ignorée */ }
  }

  let total = 0, avecRecette = 0, avecInfo = 0, manquants = 0
  const cles = BuiltInRegistries.ITEM.keySet().toArray()
  const ids = []
  let cleId
  for (let i = 0; i < cles.length; i++) {
    cleId = String(cles[i])
    if (cleId.startsWith('gscore:')) ids.push(cleId)
  }
  ids.sort()
  ids.forEach(id => {
    total++
    const nom = id.substring(7)
    if (sorties.has(id)) { avecRecette++; return }
    if (global.GS_OBTENTION && global.GS_OBTENTION[nom] !== undefined) {
      avecInfo++
      console.info('[GS-JEI] INFO ' + id)
      return
    }
    manquants++
    console.error('[GS-JEI] SANS-RECETTE ' + id)
  })

  // Pages d'information sans objet : entrée périmée de GS_OBTENTION.
  const registre = new Set(ids)
  Object.keys(global.GS_OBTENTION || {}).forEach(nom => {
    if (!registre.has('gscore:' + nom)) {
      manquants++
      console.error('[GS-JEI] INFO-ORPHELINE gscore:' + nom + ' (aucun objet de ce nom)')
    }
  })

  // K1-06 : objets de mods tiers sans recette qui les produit (information seulement, jamais une erreur) : candidats à une page
  // d'information (global.GS_OBTENTION_EXT). Les objets déjà couverts par GS_OBTENTION_EXT sont marqués EXT-INFO.
  const ns_ext = ['exdeorum', 'farmersdelight', 'twilightforest', 'naturesaura', 'occultism', 'forbidden_arcanus']
  let ext_sans = 0, ext_info = 0
  const ext_ids = []
  let ext_cle
  for (let i = 0; i < cles.length; i++) {
    ext_cle = String(cles[i])
    if (ns_ext.indexOf(ext_cle.split(':')[0]) >= 0) ext_ids.push(ext_cle)
  }
  ext_ids.sort()
  ext_ids.forEach(id => {
    if (sorties.has(id)) return
    if (global.GS_OBTENTION_EXT && global.GS_OBTENTION_EXT[id] !== undefined) { ext_info++; console.info('[GS-JEI] EXT-INFO ' + id); return }
    ext_sans++
    console.info('[GS-JEI] EXT-SANS-RECETTE ' + id)
  })
  console.info('[GS-JEI] mods tiers : ' + ext_sans + ' objet(s) sans recette, ' + ext_info + ' avec information')

  let poulets = 0, poulets_ko = 0
  ;(global.GS_CHICKENS || []).forEach(c => {
    poulets++
    const bain = global.GS_CHICKEN_BATH && global.GS_CHICKEN_BATH[c.name]
    const ok = c.parents || (bain && idsRecettes.has('gscore:mods/chickens/dousing/' + c.name)) || (!c.parents && !bain && c.era === 3)
    if (!ok) {
      poulets_ko++
      console.error('[GS-JEI] POULET-SANS-OBTENTION ' + c.name)
    }
  })
  const ligne = `[GS-JEI] ${total} objets, ${avecRecette} avec recette, ${avecInfo} avec information, ${manquants} manquant(s) ; ${poulets} poulets, ${poulets_ko} sans obtention`
  if (manquants + poulets_ko === 0) console.info(ligne)
  else console.error(ligne)
})
