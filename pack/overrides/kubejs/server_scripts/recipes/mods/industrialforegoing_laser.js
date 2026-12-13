// Foreuse laser d'Industrial Foregoing : table de minerais (ère 4).
//
// La foreuse, ses bases et ses lentilles exigent déjà un processeur ionique et un alliage de Résonance (recipes/mods/industrialforegoing.js :
// ère 4). Mais le mod livre 86 recettes de minerais (type industrialforegoing:laser_drill_ore) sans filtre d'ère : dès la
// foreuse construite, elle sortirait du diamant, de l'émeraude, des débris antiques, du draconium et de l'iridium. Les veines
// de Create Ore Excavation et les mineurs d'Occultism sont déjà fermés pour ces ressources (docs/recettes/mods.md).
//
// Les cinq tables ci-dessous sont retirées : ces minerais restent obtenables en les minant, mais pas par machine avant l'ère 5
// (diamant, émeraude, débris antiques : fragment décodé) ou 6 (draconium). Les lentilles ne distinguent pas les ères, donc aucune
// entrée ne peut être « rattachée » à une lentille plus rare : on retire plutôt que de réouvrir.
// Les autres minerais (fer, cuivre, étain, plomb, argent, or, nickel, aluminium, osmium, uranium, platine...) gardent la table d'origine :
// ils appartiennent déjà aux ères 1 à 4. Contrôle : GS_FORBID de checks/progression_check.js (aucune recette laser_drill_ore ne sort ces objets).

ServerEvents.recipes(event => {
  ;[
    'industrialforegoing:laser_drill_ore/ancient_debris',
    'industrialforegoing:laser_drill_ore/diamond_ore',
    'industrialforegoing:laser_drill_ore/emerald_ore',
    'industrialforegoing:laser_drill_ore/ores/draconium',
    'industrialforegoing:laser_drill_ore/raw_materials/iridium'
  ].forEach(id => event.remove({ id: id }))
})
