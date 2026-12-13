// Broyage des alliages dans toutes les machines équivalentes (lingot d'alliage -> poussière), ères 1 à 3.
//
// Idée de Ragnamod VII (502 appels d'aide) réduite à une table : seuls les ALLIAGES sont concernés (acier, bronze, électrum,
// constantan). Aucun minerai : un broyage de minerai multiplie le rendement et contournerait l'ère du minerai.
// Le broyage d'un lingot rend 1 poussière (même quantité que la fonte inverse) : aucun gain, seulement le choix de la machine.
// L'ère de chaque machine est celle de la machine elle-même (verrous de recipes/mods/*.js) :
//   Create (ère 1), Immersive Engineering (ère 2), Mekanism et esprit broyeur d'Occultism (ère 3).
// Les recettes que le mod fournit déjà sont ignorées : IE broie déjà l'acier, l'électrum et le constantan ; Mekanism l'acier et le bronze.
// Le laiton n'a pas de poussière dans le pack : il n'est pas dans la table.

// [matériau, poussière retenue (priorité d'unification, voir materials.json), machines qui ne broient pas encore ce lingot]
const BROYEURS = [
  ['steel', 'immersiveengineering:dust_steel', ['create', 'occultism']],
  ['bronze', 'mekanism:dust_bronze', ['create', 'immersiveengineering', 'occultism']],
  ['electrum', 'immersiveengineering:dust_electrum', ['create', 'mekanism', 'occultism']],
  ['constantan', 'immersiveengineering:dust_constantan', ['create', 'mekanism', 'occultism']]
]

// Fabriques de recettes : une par machine, mêmes formats que les recettes des mods (relus dans les jars).
const FABRIQUES_BROYAGE = {
  create: (m, poussiere) => ({
    type: 'create:crushing',
    ingredients: [{ tag: `c:ingots/${m}` }],
    results: [{ id: poussiere }],
    processing_time: 200
  }),
  immersiveengineering: (m, poussiere) => ({
    type: 'immersiveengineering:crusher',
    energy: 3000,
    input: { tag: `c:ingots/${m}` },
    result: { id: poussiere }
  }),
  mekanism: (m, poussiere) => ({
    type: 'mekanism:crushing',
    input: { count: 1, tag: `c:ingots/${m}` },
    output: { count: 1, id: poussiere }
  }),
  occultism: (m, poussiere) => ({
    type: 'occultism:crushing',
    crushing_time: 200,
    ignore_crushing_multiplier: true,
    ingredient: { tag: `c:ingots/${m}` },
    result: { type: 'occultism:item', count: 1, id: poussiere }
  })
}

ServerEvents.recipes(event => {
  BROYEURS.forEach(([materiau, poussiere, machines]) => {
    machines.forEach(machine => {
      event.custom(FABRIQUES_BROYAGE[machine](materiau, poussiere)).id(`gscore:broyage/${machine}_${materiau}`)
    })
  })
})
