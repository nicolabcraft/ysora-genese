// Infobulles traduites des objets du pack.
ItemEvents.modifyTooltips(event => {
  for (const id of ['regolith_ice', 'spirulina_spores', 'atmospheric_mechanism', 'valve_circuit', 'organic_circuit', 'biosphere_seed', 'ionic_processor', 'resonance_alloy', 'architect_fragment', 'gate_key', 'synthesis_core', 'helion_credit', 'servo_actuator', 'frozen_crucible', 'glacial_vat', 'wind_rotor', 'atmosphere_mill', 'ysorite_ingot', 'ysorite_drillhead', 'aura_keystone', 'green_ark', 'field_stabilizer', 'magnetosphere_plant', 'archive_plate', 'open_archive', 'heart_reactor']) {
    event.add(`gscore:${id}`, Text.translatable(`tooltip.gscore.${id}`).gray())
  }
})
