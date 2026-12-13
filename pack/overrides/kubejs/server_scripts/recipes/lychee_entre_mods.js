// Recette Lychee entre mods (ère 5 : Twilight Forest), idée de Ragnamod VII.
//
// Format Lychee 6.5.3 (NeoForge 1.21.1) : type, item_in, block_in, post. Une émeraude jetée sur une racine de Twilight Forest
// la change en bloc de racine vivante (liveroot). La forêt de Sylve s'ouvre à l'Éveil (ère 5) : la recette n'ouvre aucune ère plus tôt.
// Les autres recettes de Ragnamod VII (runes sombres de Forbidden Arcanus, runes de Blood Magic, graines et galets propres)
// visent des objets absents d'Ysora ou déjà gérés par le mod : non portées.
// Contrôle : [GS-K1] (checks/ajouts_check.js) lit la recette dans le gestionnaire de recettes.

ServerEvents.recipes(event => {
  event.custom({
    type: 'lychee:block_interacting',
    item_in: { item: 'minecraft:emerald' },
    block_in: 'twilightforest:root',
    post: [{ type: 'place', block: 'twilightforest:liveroot_block' }]
  }).id('gscore:lychee/liveroot')
})
