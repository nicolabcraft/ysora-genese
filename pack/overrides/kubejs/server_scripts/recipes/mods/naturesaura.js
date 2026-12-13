// Nature's Aura (ère 3-5).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/naturesaura/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Chargeur de chunks : une bobine magnétique remplace un bloc d'obsidienne.
  redo('naturesaura:chunk_loader', {"type": "minecraft:crafting_shaped", "pattern": ["@SO", "PEP", "ONO"], "key": {"E": {"item": "naturesaura:eye"}, "P": {"item": "minecraft:ender_pearl"}, "O": {"item": "minecraft:obsidian"}, "N": {"type": "neoforge:components", "components": {"naturesaura:aura_bottle_data": {"aura_type": "naturesaura:end"}}, "items": "naturesaura:aura_bottle"}, "S": {"item": "minecraft:spyglass"}, "@": {"item": "gscore:magnetic_coil"}}, "result": {"id": "naturesaura:chunk_loader"}, "conditions": [{"type": "naturesaura:enabled", "config": "chunkLoader"}]})
  // Convertisseur RF : un processeur ionique remplace un bloc de redstone.
  redo('naturesaura:rf_converter', {"type": "minecraft:crafting_shaped", "pattern": ["@WR", "ITI", "ROR"], "key": {"T": {"item": "naturesaura:conversion_catalyst"}, "R": {"item": "minecraft:redstone_block"}, "I": {"item": "naturesaura:sky_ingot"}, "W": {"item": "naturesaura:token_fear"}, "O": {"item": "naturesaura:token_anger"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "naturesaura:rf_converter"}, "conditions": [{"type": "naturesaura:enabled", "config": "rfConverter"}]})
  // Modificateur de temps : un processeur ionique dans un coin vide.
  redo('naturesaura:time_changer', {"type": "minecraft:crafting_shaped", "pattern": ["@O ", "BCB", " N "], "key": {"C": {"item": "minecraft:clock"}, "B": {"item": "naturesaura:infused_brick"}, "N": {"item": "naturesaura:token_terror"}, "O": {"item": "naturesaura:token_euphoria"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "naturesaura:time_changer"}})
  // Modificateur de météo : un processeur ionique remplace une brique infusée.
  redo('naturesaura:weather_changer', {"type": "minecraft:crafting_shaped", "pattern": ["@FB", "PES", "BTB"], "key": {"F": {"item": "minecraft:fire_charge"}, "P": {"item": "minecraft:dark_prismarine"}, "S": {"item": "minecraft:sunflower"}, "B": {"item": "naturesaura:infused_brick"}, "E": {"item": "naturesaura:token_euphoria"}, "T": {"item": "naturesaura:token_terror"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "naturesaura:weather_changer"}})
  // Générateur d'animaux : un circuit organique remplace un lingot du ciel.
  redo('naturesaura:animal_spawner', {"type": "minecraft:crafting_shaped", "pattern": ["@HS", "IWI", "SHS"], "key": {"H": {"item": "minecraft:hay_block"}, "I": {"item": "minecraft:iron_bars"}, "S": {"item": "naturesaura:sky_ingot"}, "W": {"item": "naturesaura:token_euphoria"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "naturesaura:animal_spawner"}})
  // Accès à l'Ender : un circuit organique dans un coin vide.
  redo('naturesaura:ender_access', {"type": "minecraft:crafting_shaped", "pattern": ["@Y ", "DED", " D "], "key": {"E": {"item": "minecraft:ender_chest"}, "Y": {"item": "minecraft:ender_eye"}, "D": {"type": "neoforge:components", "components": {"naturesaura:aura_bottle_data": {"aura_type": "naturesaura:end"}}, "items": "naturesaura:aura_bottle"}, "@": {"item": "gscore:organic_circuit"}}, "result": {"id": "naturesaura:ender_access"}})
  // Levée de limite des générateurs : un processeur ionique remplace une pierre infusée.
  redo('naturesaura:generator_limit_remover', {"type": "minecraft:crafting_shaped", "pattern": ["@1S", "2I3", "S4S"], "key": {"S": {"item": "naturesaura:infused_stone"}, "1": {"item": "naturesaura:token_euphoria"}, "2": {"item": "naturesaura:token_terror"}, "3": {"item": "naturesaura:token_rage"}, "4": {"item": "naturesaura:token_grief"}, "I": {"item": "naturesaura:tainted_gold"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "naturesaura:generator_limit_remover"}})
  // Détecteur de forteresse : une bobine magnétique dans un coin vide (pas de structure repérée trop tôt).
  redo('naturesaura:fortress_finder', {"type": "minecraft:crafting_shaped", "pattern": ["@B ", "CEC", " B "], "key": {"E": {"item": "minecraft:ender_pearl"}, "C": {"type": "neoforge:components", "components": {"naturesaura:aura_bottle_data": {"aura_type": "naturesaura:nether"}}, "items": "naturesaura:aura_bottle"}, "B": {"item": "minecraft:nether_brick"}, "@": {"item": "gscore:magnetic_coil"}}, "result": {"id": "naturesaura:fortress_finder"}})
  // Détecteur d'avant-poste : une bobine magnétique dans un coin vide.
  redo('naturesaura:outpost_finder', {"type": "minecraft:crafting_shaped", "pattern": ["@B ", "CEC", " B "], "key": {"E": {"item": "minecraft:ender_eye"}, "C": {"item": "minecraft:tripwire_hook"}, "B": {"type": "neoforge:components", "components": {"naturesaura:aura_bottle_data": {"aura_type": "naturesaura:overworld"}}, "items": "naturesaura:aura_bottle"}, "@": {"item": "gscore:magnetic_coil"}}, "result": {"id": "naturesaura:outpost_finder"}})
  // Détecteur de butin : un processeur ionique dans un coin vide.
  redo('naturesaura:loot_finder', {"type": "minecraft:crafting_shaped", "pattern": ["@DT", "GRD", "RG "], "key": {"R": {"item": "naturesaura:ancient_stick"}, "D": {"item": "minecraft:diamond"}, "G": {"item": "minecraft:gold_ingot"}, "T": {"item": "naturesaura:token_euphoria"}, "@": {"item": "gscore:ionic_processor"}}, "result": {"id": "naturesaura:loot_finder"}})
  // Détecteur de cité de l'End : un fragment décodé dans un coin vide (Éveil).
  redo('naturesaura:end_city_finder', {"type": "minecraft:crafting_shaped", "pattern": ["@B ", "CEC", " B "], "key": {"E": {"item": "minecraft:ender_eye"}, "C": {"item": "minecraft:chorus_fruit"}, "B": {"type": "neoforge:components", "components": {"naturesaura:aura_bottle_data": {"aura_type": "naturesaura:end"}}, "items": "naturesaura:aura_bottle"}, "@": {"item": "gscore:decoded_fragment"}}, "result": {"id": "naturesaura:end_city_finder"}})
  // Détecteur de nétherite : un fragment décodé dans un coin vide.
  redo('naturesaura:netherite_finder', {"type": "minecraft:crafting_shaped", "pattern": ["@XE", "IRI", "RY "], "key": {"R": {"item": "naturesaura:ancient_stick"}, "I": {"item": "naturesaura:sky_ingot"}, "E": {"item": "minecraft:netherite_ingot"}, "X": {"item": "minecraft:warped_stem"}, "Y": {"item": "minecraft:crimson_stem"}, "@": {"item": "gscore:decoded_fragment"}}, "result": {"id": "naturesaura:netherite_finder"}})
  // Rail dimensionnel du Nether : une bobine magnétique remplace de l'or corrompu.
  redo('naturesaura:dimension_rail_nether', {"type": "minecraft:crafting_shaped", "pattern": ["@EI", "ISI", "IOI"], "key": {"E": {"item": "naturesaura:token_terror"}, "O": {"type": "neoforge:components", "components": {"naturesaura:aura_bottle_data": {"aura_type": "naturesaura:nether"}}, "items": "naturesaura:aura_bottle"}, "S": {"tag": "c:rods/wooden"}, "I": {"item": "naturesaura:tainted_gold"}, "@": {"item": "gscore:magnetic_coil"}}, "result": {"id": "naturesaura:dimension_rail_nether"}})
  // Rail dimensionnel de l'End : un fragment décodé remplace un lingot du ciel.
  redo('naturesaura:dimension_rail_end', {"type": "minecraft:crafting_shaped", "pattern": ["@EI", "ISI", "IOI"], "key": {"E": {"item": "naturesaura:token_rage"}, "O": {"type": "neoforge:components", "components": {"naturesaura:aura_bottle_data": {"aura_type": "naturesaura:end"}}, "items": "naturesaura:aura_bottle"}, "S": {"tag": "c:rods/wooden"}, "I": {"item": "naturesaura:sky_ingot"}, "@": {"item": "gscore:decoded_fragment"}}, "result": {"id": "naturesaura:dimension_rail_end"}})
})

// Générateur d'animaux : créatures de mods qui n'apparaissent pas naturellement sur Ysora (idée de Ragnamod VII, 13 recettes).
// Seulement des créatures des ères 3 à 5, à coût d'aura élevé (la vache du mod coûte 50 000). Le générateur lui-même exige
// déjà un circuit organique (ère 3). Les créatures des ères 4 et 5 consomment en plus un composant d'ère à chaque apparition :
// aucun élevage ne sort de créature d'une ère plus haute que la sienne.
//   ère 3 : starbuncle et whirlisprig d'Ars Nouveau (essence, gemme de source, spiruline)
//   ère 4 : wilden (chasseur, rôdeur, gardien) : processeur ionique
//   ère 5 : cerf et loup d'hiver de Twilight Forest : fragment décodé
ServerEvents.recipes(event => {
  const spawner = (nom, entite, ingredients, aura) => event.custom({
    type: 'naturesaura:animal_spawner',
    ingredients: [{ item: 'naturesaura:birth_spirit' }].concat(ingredients.map(i => ({ item: i }))),
    entity: entite,
    aura: aura,
    time: 120
  }).id('gscore:mods/naturesaura/animal_spawner_' + nom)

  spawner('starbuncle', 'ars_nouveau:starbuncle', ['ars_nouveau:earth_essence', 'ars_nouveau:source_gem'], 100000)
  spawner('whirlisprig', 'ars_nouveau:whirlisprig', ['ars_nouveau:air_essence', 'gscore:spirulina'], 100000)
  spawner('wilden_hunter', 'ars_nouveau:wilden_hunter', ['ars_nouveau:wilden_horn', 'gscore:ionic_processor'], 200000)
  spawner('wilden_stalker', 'ars_nouveau:wilden_stalker', ['ars_nouveau:wilden_wing', 'gscore:ionic_processor'], 200000)
  spawner('wilden_guardian', 'ars_nouveau:wilden_guardian', ['ars_nouveau:wilden_spike', 'gscore:ionic_processor'], 200000)
  spawner('deer', 'twilightforest:deer', ['twilightforest:raw_venison', 'minecraft:wheat', 'gscore:decoded_fragment'], 300000)
  spawner('winter_wolf', 'twilightforest:winter_wolf', ['twilightforest:raw_venison', 'minecraft:snowball', 'gscore:decoded_fragment'], 300000)
})
