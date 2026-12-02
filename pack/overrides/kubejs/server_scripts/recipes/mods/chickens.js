// Poulets d'Ysora : verrous d'ère des machines de Modern Chickens, oeufs d'élevage, bains aviaires.
// Les poulets eux-mêmes sont déclarés dans startup_scripts/chickens.js.
//
//  - Ère 3 (Biosphère) : perchoir, nid, couveuse, attrape-poulet, poulaillers, collecteur.
//    Composants : circuit organique, graine de biosphère.
//  - Ère 4 (Magnétosphère) : incubateur, perchoir et nid mécaniques, convertisseurs, bain aviaire. Composant : processeur ionique.
//  - Ère 5 (Éveil) : générateur à perchoirs. Composant : fragment décodé.
//  - Les poulets « d'ère » (sans parents) se font au bain aviaire contre un composant de leur ère.
// Les verrous des 18 machines sont vérifiés au démarrage par checks/progression_check.js (GS_MACHINES, lignes [GS-CHECK]).
// Le registre des poulets (aucun poulet du mod actif, noms traduisibles) est vérifié plus bas ([GS-POULETS]).

ServerEvents.recipes(event => {
  const ID = path => `gscore:mods/chickens/${path}`

  // ---------------------------------------------------------------- ce que le pack retire
  // Poulets de teinture et poulets du mod : désactivés (startup_scripts/chickens.js), leurs recettes aussi.
  ;['white', 'yellow', 'red', 'green', 'blue', 'black'].forEach(c => event.remove({ id: `chickens:${c}_chicken` }))
  event.remove({ id: 'chickens:avian_dousing_dragon' })
  event.remove({ id: 'chickens:avian_dousing_wither' })
  // Les poulets de chimie sont désactivés : le convertisseur chimique n'aurait rien à convertir.
  event.remove({ output: 'chickens:avian_chemical_converter' })

  // ---------------------------------------------------------------- ère 3 : les machines de l'élevage
  event.remove({ id: 'chickens:roost' })
  event.shaped('chickens:roost', ['PPP', 'PHP', 'POP'], {
    P: '#minecraft:planks', H: 'minecraft:hay_block', O: 'gscore:organic_circuit'
  }).id(ID('roost'))

  event.remove({ id: 'chickens:nest' })
  event.shaped('chickens:nest', ['SPS', 'RHR', 'POP'], {
    S: 'minecraft:wheat_seeds', P: '#minecraft:planks', R: 'chickens:roost', H: 'minecraft:hay_block', O: 'gscore:organic_circuit'
  }).id(ID('nest'))

  // La couveuse (Breeder) se nourrit d'une graine de biosphère à la place des graines de blé.
  event.remove({ id: 'chickens:breeder' })
  event.shaped('chickens:breeder', ['PPP', 'PBP', 'HHH'], {
    P: '#minecraft:planks', B: 'gscore:biosphere_seed', H: 'minecraft:hay_block'
  }).id(ID('breeder'))

  event.remove({ id: 'chickens:catcher' })
  event.shaped('chickens:catcher', ['EO', 'S ', 'F '], {
    E: 'minecraft:egg', O: 'gscore:organic_circuit', S: 'minecraft:stick', F: 'minecraft:feather'
  }).id(ID('catcher'))

  event.remove({ id: 'chickens:collector' })
  event.shaped('chickens:collector', ['PRP', 'OHP', 'PCP'], {
    P: '#minecraft:planks', R: 'chickens:roost', O: 'gscore:organic_circuit', H: 'minecraft:hopper', C: 'minecraft:chest'
  }).id(ID('collector'))

  ;[['henhouse', 'oak'], ['henhouse_acacia', 'acacia'], ['henhouse_birch', 'birch'],
    ['henhouse_dark_oak', 'dark_oak'], ['henhouse_jungle', 'jungle'], ['henhouse_spruce', 'spruce']].forEach(([name, wood]) => {
    event.remove({ id: `chickens:${name}` })
    event.shaped(`chickens:${name}`, ['WWW', 'WHW', 'YOY'], {
      W: `minecraft:${wood}_planks`, H: 'minecraft:hopper', Y: 'minecraft:hay_block', O: 'gscore:organic_circuit'
    }).id(ID(name))
  })

  // ---------------------------------------------------------------- ère 4 : l'élevage mécanisé
  event.remove({ id: 'chickens:incubator' })
  event.shaped('chickens:incubator', ['IFI', 'GBG', 'IPI'], {
    I: 'minecraft:iron_ingot', F: 'chickens:flux_egg', G: 'minecraft:glass', B: 'chickens:breeder', P: 'gscore:ionic_processor'
  }).id(ID('incubator'))

  event.remove({ id: 'chickens:mechanical_roost' })
  event.shaped('chickens:mechanical_roost', ['IFI', 'FRF', 'IPI'], {
    I: 'minecraft:iron_ingot', F: 'chickens:flux_egg', R: 'chickens:roost', P: 'gscore:ionic_processor'
  }).id(ID('mechanical_roost'))

  event.remove({ id: 'chickens:mechanical_nest' })
  event.shaped('chickens:mechanical_nest', ['IFI', 'FRF', 'IPI'], {
    I: 'minecraft:iron_ingot', F: 'chickens:flux_egg', R: 'chickens:nest', P: 'gscore:ionic_processor'
  }).id(ID('mechanical_nest'))

  event.remove({ id: 'chickens:avian_flux_converter' })
  event.shaped('chickens:avian_flux_converter', ['RGR', 'GCG', 'RPR'], {
    R: 'minecraft:redstone', G: 'minecraft:glowstone_dust', C: 'chickens:collector', P: 'gscore:ionic_processor'
  }).id(ID('avian_flux_converter'))

  event.remove({ id: 'chickens:avian_fluid_converter' })
  event.shaped('chickens:avian_fluid_converter', ['GWG', 'BCB', 'ILP'], {
    G: 'minecraft:glass', W: 'minecraft:water_bucket', B: 'minecraft:bucket', C: 'chickens:collector',
    I: 'minecraft:iron_block', L: 'minecraft:lava_bucket', P: 'gscore:ionic_processor'
  }).id(ID('avian_fluid_converter'))

  // Le bain aviaire fait les poulets d'ère : il demande aussi une bobine magnétique.
  event.remove({ id: 'chickens:avian_dousing_machine' })
  event.shaped('chickens:avian_dousing_machine', ['FBF', 'MCM', 'IPI'], {
    F: 'chickens:avian_fluid_converter', B: 'minecraft:bucket', M: 'gscore:magnetic_coil',
    C: 'chickens:collector', I: 'minecraft:iron_ingot', P: 'gscore:ionic_processor'
  }).id(ID('avian_dousing_machine'))

  // ---------------------------------------------------------------- ère 5 : le générateur à perchoirs
  event.remove({ id: 'chickens:roost_generator' })
  event.shaped('chickens:roost_generator', ['IFI', 'RMR', 'IDI'], {
    I: 'minecraft:iron_ingot', F: 'chickens:flux_egg', R: 'minecraft:redstone_block',
    M: 'chickens:mechanical_roost', D: 'gscore:decoded_fragment'
  }).id(ID('roost_generator'))

  // ---------------------------------------------------------------- oeufs d'élevage : les deux poulets de départ
  // Un oeuf lancé donne un poulet une fois sur huit. Les quêtes offrent un poulet de chaque pour ne pas dépendre du hasard.
  event.shapeless('chickens:colored_egg[custom_data={ChickenType:9000001}]',
    ['minecraft:egg', 'minecraft:bone', 'gscore:spirulina_mat']).id(ID('egg/ash_chicken'))
  event.shapeless('chickens:colored_egg[custom_data={ChickenType:9000002}]',
    ['minecraft:egg', 'gscore:spirulina_spores', 'gscore:spirulina_mat']).id(ID('egg/algae_chicken'))

  // ---------------------------------------------------------------- bains aviaires : les poulets d'ère
  // Le poulet de départ est consommé, le poulet d'ère garde ses statistiques ; le réactif et le courant paient l'ère.
  const dousing = (name, input, result, reagent, amount, energy) => event.custom({
    type: 'chickens:avian_dousing',
    input: input,
    result: result,
    reagent: { type: 'item', id: reagent, amount: amount },
    energy: energy
  }).id(ID(`dousing/${name}`))

  dousing('quartz_chicken', 'glass_chicken', 'quartz_chicken', 'gscore:ionic_processor', 2, 30000)
  dousing('resonance_chicken', 'glow_chicken', 'resonance_chicken', 'gscore:resonance_alloy', 2, 30000)
  dousing('draconium_chicken', 'uranium_chicken', 'draconium_chicken', 'gscore:decoded_fragment', 4, 60000)
  dousing('architect_chicken', 'resonance_chicken', 'architect_chicken', 'gscore:decoded_fragment', 4, 60000)
  dousing('supreme_chicken', 'draconium_chicken', 'supreme_chicken', 'gscore:synthesis_core', 2, 100000)
  dousing('synthesis_chicken', 'architect_chicken', 'synthesis_chicken', 'gscore:synthesis_core', 4, 100000)
})

// ---------------------------------------------------------------- vérification au démarrage du serveur
// Registre de Modern Chickens : seuls les poulets du pack existent (actifs ou verrouillés par le palier, voir
// systems/chickens_era_guard.js), et chacun porte un nom traduisible dont la clé existe en anglais et en français.
ServerEvents.loaded(event => {
  let Registry = Java.loadClass('strhercules.chickens.ChickensRegistry')
  let all = Registry.getItems().toArray().concat(Registry.getDisabledItems().toArray())
  let ok = 0
  let fail = 0

  // 1. Aucun poulet du mod, même verrouillé : un poulet actif hors pack ou un poulet du pack mal numéroté est une erreur.
  //    Les poulets désactivés par startup_scripts/chickens.js (114) restent dans le registre : ils ne comptent pas.
  let mine = new Set(global.GS_CHICKENS.map(c => c.name))
  let foreign = 0
  let present = 0
  for (let i = 0; i < all.length; i++) {
    let name = String(all[i].getEntityName())
    if (mine.has(name)) { present++; continue }
    if (all[i].isEnabled()) {
      foreign++
      console.error(`[GS-POULETS] FAIL poulet du mod encore actif : ${name} (${all[i].getId()})`)
    }
  }
  if (foreign === 0 && present === mine.size) { ok++; console.info(`[GS-POULETS] OK ${present} poulets du pack, aucun poulet du mod actif`) } else {
    fail++
    if (present !== mine.size) console.error(`[GS-POULETS] FAIL ${present} poulets du pack dans le registre, ${mine.size} attendus`)
  }

  // 2. Noms : clé de langue (Component traduisible) et textes dans les deux fichiers.
  let en = JsonIO.read('kubejs/assets/chickens/lang/en_us.json')
  let fr = JsonIO.read('kubejs/assets/chickens/lang/fr_fr.json')
  let text = (map, key) => (map === null ? null : map.get(key))
  let badNames = []
  global.GS_CHICKENS.forEach(c => {
    let item = Registry.getByEntityName(c.name)
    let key = 'entity.chickens.pack.' + c.name
    let contents = item === null ? null : item.getDisplayName().getContents()
    let gotKey = contents !== null && contents.getKey ? String(contents.getKey()) : null
    if (gotKey !== key) badNames.push(`${c.name} : clé ${gotKey}`)
    else if (!text(en, key) || !text(fr, key)) badNames.push(`${c.name} : texte manquant`)
    else if (String(text(en, key)) !== c.en || String(text(fr, key)) !== c.fr) badNames.push(`${c.name} : texte différent de startup_scripts/chickens.js`)
  })
  if (badNames.length === 0) { ok++; console.info(`[GS-POULETS] OK ${global.GS_CHICKENS.length} noms par clé de langue, en et fr`) } else {
    fail++
    console.error(`[GS-POULETS] FAIL noms : ${badNames.join(' ; ')}`)
  }

  console.info(`[GS-POULETS] ${ok} OK, ${fail} FAIL`)
})
