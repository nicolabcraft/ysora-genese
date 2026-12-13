// Pages d'information JEI : comment obtenir ce qui n'a pas de recette.
//
//  1. Objets du pack sans recette : global.GS_OBTENTION (startup_scripts/obtention.js), texte jei.gscore.info.<nom>.
//  2. Poulets du pack : une page par poulet (élevage, bain aviaire ou poulet de départ), construite à partir de global.GS_CHICKENS
//     et global.GS_CHICKEN_BATH. Pourquoi : en solo, le verrou d'ère des naissances (server_scripts/systems/chickens_era_guard.js)
//     désactive les poulets d'une ère non atteinte dans le registre de Modern Chickens, que JEI lit : la page d'élevage du mod
//     disparaît alors pour ces poulets. Cette page d'information ne dépend pas de l'état du verrou.
// Le contrôle serveur [GS-JEI] (checks/jei_check.js) vérifie que les objets sans recette sont bien listés dans GS_OBTENTION.

RecipeViewerEvents.addInformation('item', event => {
  Object.keys(global.GS_OBTENTION || {}).forEach(name => {
    event.add(`gscore:${name}`, [Text.translatable(`jei.gscore.info.${name}`)])
  })

  const ModRegistry = Java.loadClass('strhercules.chickens.registry.ModRegistry')
  const Registry = Java.loadClass('strhercules.chickens.ChickensRegistry')
  const STAGES = ['monde_mort', 'atmosphere', 'hydrosphere', 'biosphere', 'magnetosphere', 'eveil', 'synthese']
  const chickenName = name => Text.translatable(`entity.chickens.pack.${name}`)

  ;(global.GS_CHICKENS || []).forEach(c => {
    const item = Registry.getByEntityName(c.name)
    if (item === null) return
    const stack = ModRegistry.CHICKEN_ITEM.get().createFor(item)
    const lines = []
    const bain = (global.GS_CHICKEN_BATH || {})[c.name]
    if (c.parents) {
      lines.push(Text.translatable('jei.gscore.chicken.cross', chickenName(c.parents[0]), chickenName(c.parents[1]),
        Text.translatable(`gscore.stage.${STAGES[c.era]}`), String(c.era)))
    } else if (bain) {
      lines.push(Text.translatable('jei.gscore.chicken.bath', chickenName(bain[0]), Item.of(bain[1]).hoverName, String(bain[2]), String(bain[3])))
    } else {
      lines.push(Text.translatable('jei.gscore.chicken.start'))
    }
    lines.push(Text.translatable('jei.gscore.chicken.lay', Item.of(c.lay).hoverName))
    event.add(stack, lines)
  })
})

// K1-06 : pages d'information des objets de mods tiers sans recette (global.GS_OBTENTION_EXT, startup_scripts/obtention.js).
RecipeViewerEvents.addInformation('item', event => {
  Object.keys(global.GS_OBTENTION_EXT || {}).forEach(id => {
    if (!Item.exists(id)) return
    event.add(id, [Text.translatable('jei.gscore.ext.' + id.replace(/[:\/]/g, '.'))])
  })
})
