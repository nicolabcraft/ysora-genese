// Poulets d'Ysora : verrous d'ère des machines de Modern Chickens, oeufs d'élevage, bains aviaires.
// Les poulets eux-mêmes sont déclarés dans startup_scripts/chickens.js.
//
//  - Ère 3 (Biosphère) : perchoir, nid, couveuse, attrape-poulet, poulaillers, collecteur.
//    Composants : circuit organique, graine de biosphère.
//  - Ère 4 (Magnétosphère) : incubateur, perchoir et nid mécaniques, convertisseurs, bain aviaire. Composant : processeur ionique.
//  - Ère 5 (Éveil) : générateur à perchoirs. Composant : fragment décodé.
//  - Les poulets « d'ère » (sans parents) se font au bain aviaire contre un composant de leur ère.
// Chaque verrou est vérifié au démarrage du serveur (lignes [GS-POULETS] du journal ; une erreur y fait échouer le boot).

const GS_CHICKEN_LOCKS = [
  // sortie, composants qu'exige toute recette qui la produit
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
  ['chickens:roost_generator', ['gscore:decoded_fragment']]
]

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
// Pour chaque machine : au moins une recette la produit, et TOUTES contiennent les composants attendus.
ServerEvents.loaded(event => {
  let server = event.server
  let Recipe = Java.loadClass('net.minecraft.world.item.crafting.Recipe')
  let JsonOps = Java.loadClass('com.mojang.serialization.JsonOps')
  let ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE)

  let texts = []
  let holders = server.recipeManager.getRecipes().toArray()
  for (let i = 0; i < holders.length; i++) {
    let encoded = Recipe.CODEC.encodeStart(ops, holders[i].value()).result()
    if (encoded.isPresent()) texts.push({ id: String(holders[i].id()), text: String(encoded.get()) })
  }

  let ok = 0
  let fail = 0
  GS_CHICKEN_LOCKS.forEach(([out, comps]) => {
    let mine = texts.filter(r => r.text.includes(`"id":"${out}"`))
    if (mine.length === 0) { fail++; console.error(`[GS-POULETS] FAIL ${out} aucune recette`); return }
    let missing = []
    mine.forEach(r => comps.forEach(c => { if (!r.text.includes(`"${c}"`)) missing.push(`${r.id} sans ${c}`) }))
    if (missing.length > 0) { fail++; console.error(`[GS-POULETS] FAIL ${out} ${missing.join(', ')}`); return }
    ok++
    console.info(`[GS-POULETS] OK ${out} (${mine.length} recette) exige ${comps.join(' + ')}`)
  })

  // Le registre de Modern Chickens : seuls les poulets du pack sont actifs.
  let Registry = Java.loadClass('strhercules.chickens.ChickensRegistry')
  let enabled = Registry.getItems().toArray()
  let foreign = 0
  for (let i = 0; i < enabled.length; i++) {
    let name = String(enabled[i].getEntityName())
    if (!/^[a-z]+_chicken$/.test(name) || enabled[i].getId() < 9000001 || enabled[i].getId() > 9000099) {
      foreign++
      console.error(`[GS-POULETS] FAIL poulet du mod encore actif : ${name} (${enabled[i].getId()})`)
    }
  }
  if (foreign === 0) { ok++; console.info(`[GS-POULETS] OK ${enabled.length} poulets actifs, tous du pack`) } else fail++

  console.info(`[GS-POULETS] ${ok} OK, ${fail} FAIL`)
})
