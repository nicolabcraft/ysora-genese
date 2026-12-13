// Infobulles traduites des objets du pack.
ItemEvents.modifyTooltips(event => {
  for (const id of ['regolith_ice', 'spirulina_spores', 'atmospheric_mechanism', 'valve_circuit', 'organic_circuit', 'biosphere_seed', 'ionic_processor', 'resonance_alloy', 'architect_fragment', 'gate_key', 'synthesis_core', 'helion_credit', 'servo_actuator', 'frozen_crucible', 'glacial_vat', 'wind_rotor', 'atmosphere_mill', 'ysorite_ingot', 'ysorite_drillhead', 'aura_keystone', 'green_ark', 'field_stabilizer', 'magnetosphere_plant', 'archive_plate', 'open_archive', 'heart_reactor']) {
    event.add(`gscore:${id}`, Text.translatable(`tooltip.gscore.${id}`).gray())
  }
})

// Ère requise des machines clés : table partagée avec le contrôle [GS-CHECK] (startup_scripts/machines_eres.js).
// L'ère d'une machine est celle du composant d'ère le plus haut que toutes ses recettes exigent.
ItemEvents.modifyTooltips(event => {
  const STAGES = ['monde_mort', 'atmosphere', 'hydrosphere', 'biosphere', 'magnetosphere', 'eveil', 'synthese']
  const eres = global.GS_COMPOSANTS_ERE || {}
  ;(global.GS_MACHINES || []).forEach(entree => {
    let top = -1
    entree[1].forEach(c => {
      if (c.startsWith('gscore:') && eres[c.substring(7)] !== undefined && eres[c.substring(7)] > top) top = eres[c.substring(7)]
    })
    if (top < 0) return
    try {
      event.add(entree[0], Text.translatable('tooltip.gscore.era', String(top), Text.translatable(`gscore.stage.${STAGES[top]}`)).gold())
    } catch (e) {
      console.warn('[GS] infobulle d\'ère ignorée pour ' + entree[0] + ' : ' + e)
    }
  })
})

// Infobulles scientifiques : symbole, numéro atomique et famille sur les lingots, pépites, poussières et plaques des métaux.
// [symbole, numéro atomique, famille]. Table relue : Fe 26, Cu 29, Au 79, Ag 47, Pb 82, Sn 50, Zn 30, Ni 28, Al 13,
// Os 76, U 92, Th 90, Ti 22, Pt 78, W 74, Li 3.
const GS_ELEMENTS = {
  iron: ['Fe', 26, 'transition'], copper: ['Cu', 29, 'transition'], gold: ['Au', 79, 'transition'],
  silver: ['Ag', 47, 'transition'], lead: ['Pb', 82, 'post_transition'], tin: ['Sn', 50, 'post_transition'],
  zinc: ['Zn', 30, 'transition'], nickel: ['Ni', 28, 'transition'], aluminum: ['Al', 13, 'post_transition'],
  osmium: ['Os', 76, 'transition'], uranium: ['U', 92, 'actinide'], thorium: ['Th', 90, 'actinide'],
  titanium: ['Ti', 22, 'transition'], platinum: ['Pt', 78, 'transition'], tungsten: ['W', 74, 'transition'],
  lithium: ['Li', 3, 'alkali']
}
ItemEvents.modifyTooltips(event => {
  Object.keys(GS_ELEMENTS).forEach(matiere => {
    const e = GS_ELEMENTS[matiere]
    ;['ingots', 'nuggets', 'dusts', 'plates'].forEach(type => {
      event.add(`#c:${type}/${matiere}`, Text.translatable('tooltip.gscore.element', e[0], String(e[1]), Text.translatable(`tooltip.gscore.family.${e[2]}`)).aqua())
    })
  })
})
