// Parité des biocarburants entre Immersive Engineering (fermenteur) et PneumaticCraft (usine thermique), ère 2.
//
// Les deux filières font de l'éthanol, mais pas avec les mêmes plantes. Chaque filière reçoit les plantes de l'autre, avec un
// rendement inférieur ou égal à celui de la même plante dans la filière d'origine : l'ère 2 ne gagne pas de carburant en plus,
// elle gagne le choix de la machine. Rendements (mB) : betterave 40 (IE) -> 20 (PNC) ; baies lumineuses 100 -> 50 ;
// canne à sucre 80 -> 40 ; pomme de terre empoisonnée 50 (PNC) -> 40 (IE) ; sucre 50 (PNC) -> 40 (IE).

ServerEvents.recipes(event => {
  // PneumaticCraft : même levure, même plage de température que les recettes d'éthanol du mod.
  const pnc = (nom, item, quantite, vitesse) => event.custom({
    type: 'pneumaticcraft:thermo_plant',
    exothermic: true,
    inputs: { fluid: { amount: 100, tag: 'pneumaticcraft:yeast_culture' }, item: item },
    outputs: { fluid_output: { amount: quantite, id: 'pneumaticcraft:ethanol' } },
    speed: vitesse,
    temperature: { max: 333, min: 303 }
  }).id('gscore:mods/biocarburants/pnc_ethanol_' + nom)
  pnc('beetroot', { tag: 'c:crops/beetroot' }, 20, 0.25)
  pnc('glow_berries', { item: 'minecraft:glow_berries' }, 50, 0.4)
  pnc('sugar_cane', { item: 'minecraft:sugar_cane' }, 40, 0.25)

  // Immersive Engineering : fermenteur.
  const ie = (nom, item, quantite) => event.custom({
    type: 'immersiveengineering:fermenter',
    energy: 6400,
    fluid: { amount: quantite, id: 'immersiveengineering:ethanol' },
    input: { item: item }
  }).id('gscore:mods/biocarburants/ie_ethanol_' + nom)
  ie('poisonous_potato', 'minecraft:poisonous_potato', 40)
  ie('sugar', 'minecraft:sugar', 40)
})
