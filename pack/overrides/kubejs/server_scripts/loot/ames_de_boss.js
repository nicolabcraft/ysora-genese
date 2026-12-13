// Âmes de boss (K2-03) : butin garanti d'une âme sur six boss de Cataclysm, à chaque victoire.
// L'âme est l'ingrédient de la perle de l'assaut de ce boss (recipes/gateways_deriveurs.js, data/gateways/gateways/gscore/boss_*.json).
// Les boss d'Ysora (Gardien du Cratère, Cœur du Silence) restent à usage unique : pas d'âme. Les assauts de boss ne
// donnent pas le butin du boss (récompenses propres) : la boucle « âme, perle, âme » n'existe donc pas.

LootJS.modifiers(event => {
  const AMES = {
    'cataclysm:entities/ignis': 'gscore:soul_ignis',                                   // ère 4
    'cataclysm:entities/netherite_monstrosity': 'gscore:soul_monstrosity',             // ère 4
    'cataclysm:entities/maledictus': 'gscore:soul_maledictus',                         // ère 4
    'cataclysm:entities/ender_guardian': 'gscore:soul_ender_guardian',                 // ère 5
    'cataclysm:entities/the_harbinger': 'gscore:soul_harbinger',                       // ère 5
    'cataclysm:entities/ancient_remnant': 'gscore:soul_ancient_remnant'                // ère 5
  }
  for (const [table, ame] of Object.entries(AMES)) {
    event.addTableModifier(table).addLoot(ame)
  }
})
