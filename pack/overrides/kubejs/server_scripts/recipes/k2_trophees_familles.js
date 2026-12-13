// Lot K2 : trophées de boss (K2-07) et famille de l'alliage de Résonance (K2-10).
// Les trophées sont des trophées Trofers (données : data/gscore/trofers/trophies/). Un trophée est un grand pilier
// Trofers qui porte le composant trofers:trophy.
// Les trophées de palier et de grande œuvre sont des récompenses de quête (pas de recette).
// Le trophée du Gardien du Cratère est un butin garanti (data/gscore/trofers/entity_drops/crater_guardian.json).

ServerEvents.recipes(event => {
  // ---------------------------------------------------------------- K2-07 : trophées des boss de Cataclysm
  // Âme du boss au sommet, trois lingots d'or, trois blocs d'obsidienne : un décor, aucune puissance.
  const BOSS = {
    ignis: 'soul_ignis',
    monstrosity: 'soul_monstrosity',
    maledictus: 'soul_maledictus',
    ender_guardian: 'soul_ender_guardian',
    harbinger: 'soul_harbinger',
    ancient_remnant: 'soul_ancient_remnant'
  }
  for (const [nom, ame] of Object.entries(BOSS)) {
    event.shaped(`trofers:large_pillar[trofers:trophy="gscore:${nom}"]`, [' S ', 'GGG', 'OOO'], {
      S: `gscore:${ame}`,
      G: '#c:ingots/gold',
      O: 'minecraft:obsidian'
    }).id(`gscore:k2/trophy_${nom}`)
  }

  // ---------------------------------------------------------------- K2-10 : famille de l'alliage de Résonance
  // Cycle complet pépite, alliage, bloc, dans les deux sens. L'alliage reste fabriqué à l'ère 4 : la famille ne crée
  // aucune matière nouvelle, elle compacte seulement ce qui existe déjà.
  event.shaped('gscore:resonance_alloy', ['NNN', 'NNN', 'NNN'], { N: 'gscore:resonance_alloy_nugget' })
    .id('gscore:k2/resonance_alloy_from_nuggets')
  event.shapeless('9x gscore:resonance_alloy_nugget', ['gscore:resonance_alloy'])
    .id('gscore:k2/resonance_alloy_to_nuggets')
  event.shaped('gscore:resonance_alloy_block', ['AAA', 'AAA', 'AAA'], { A: 'gscore:resonance_alloy' })
    .id('gscore:k2/resonance_alloy_to_block')
  event.shapeless('9x gscore:resonance_alloy', ['gscore:resonance_alloy_block'])
    .id('gscore:k2/resonance_alloy_from_block')
})
