// Extensions d'AE2. ExtendedAE fabrique tout dans son assembleur de cristal, lui-même posé sur
// un cadre de machine : verrouiller le cadre suffit à placer tout le mod après la Magnétosphère.
// Advanced AE repose sur l'alliage quantique : il exige un fragment d'Architecte décodé (Éveil).

ServerEvents.recipes(event => {
  event.replaceInput({ output: 'extendedae:machine_frame' }, 'ae2:quartz_glass', 'galactic:ionic_processor')

  event.remove({ id: 'advanced_ae:quantum_alloy' })
  event.custom({
    type: 'advanced_ae:reaction',
    input_energy: 200000,
    input_fluid: { amount: 1000, ingredient: { fluid: 'advanced_ae:quantum_infusion_source' } },
    input_items: [
      { amount: 4, ingredient: { item: 'minecraft:copper_ingot' } },
      { amount: 4, ingredient: { item: 'advanced_ae:shattered_singularity' } },
      { amount: 4, ingredient: { item: 'ae2:singularity' } },
      { amount: 1, ingredient: { item: 'galactic:decoded_fragment' } }
    ],
    output: { '#': 1, '#t': 'ae2:i', id: 'advanced_ae:quantum_alloy' }
  }).id('galactic:mods/advanced_ae/quantum_alloy')

  // Parchemins de Waystones : encre arcanique (Iron's Spells) au lieu de l'encre de seiche.
  event.replaceInput({ output: 'waystones:warp_scroll' }, 'minecraft:ink_sac', 'irons_spellbooks:arcane_essence')
  event.replaceInput({ output: 'waystones:return_scroll' }, 'minecraft:ink_sac', 'irons_spellbooks:arcane_essence')
})
