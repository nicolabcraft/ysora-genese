// Applied Flux (ère 4-6).
// Généré à partir des recettes lues dans le jar du mod ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// avec le composant d'ère indiqué dans une case libre ou à la place d'un ingrédient secondaire.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('gscore:mods/appflux/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Accesseur de flux : un processeur ionique.
  redo('appflux:flux_accessor', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "c:dusts/glowstone"}, "I": {"tag": "c:ingots/copper"}, "M": {"item": "ae2:energy_acceptor"}, "P": {"item": "appflux:energy_processor"}, "@": {"item": "gscore:ionic_processor"}}, "pattern": ["@PD", "IMI", "DPD"], "result": {"count": 1, "id": "appflux:flux_accessor"}})
  // Noyau FE 16M : un alliage de Résonance.
  redo('appflux:16m_core', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "c:dusts/diamond"}, "G": {"item": "ae2:quartz_vibrant_glass"}, "L": {"item": "appflux:core_4m"}, "P": {"item": "ae2:engineering_processor"}, "@": {"item": "gscore:resonance_alloy"}}, "pattern": ["@PD", "LGL", "DLD"], "result": {"count": 1, "id": "appflux:core_16m"}})
  // Noyau FE 256M : un fragment décodé.
  redo('appflux:256m_core', {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"D": {"tag": "c:dusts/emerald"}, "G": {"item": "ae2:quartz_vibrant_glass"}, "L": {"item": "appflux:core_64m"}, "P": {"item": "ae2:engineering_processor"}, "@": {"item": "gscore:decoded_fragment"}}, "pattern": ["@PD", "LGL", "DLD"], "result": {"count": 1, "id": "appflux:core_256m"}})
  // Accesseur de flux (variante) : un processeur ionique ajouté.
  redo('appflux:flux_accessor_alt', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "appflux:part_flux_accessor"}, {"item": "gscore:ionic_processor"}], "result": {"count": 1, "id": "appflux:flux_accessor"}})
  // Accesseur de flux en façade : un processeur ionique ajouté.
  redo('appflux:part_flux_accessor', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "appflux:flux_accessor"}, {"item": "gscore:ionic_processor"}], "result": {"count": 1, "id": "appflux:part_flux_accessor"}})
  // Carte d'induction : un processeur ionique ajouté.
  redo('appflux:induction_card', {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "appflux:flux_accessor"}, {"item": "ae2:basic_card"}, {"item": "gscore:ionic_processor"}], "result": {"count": 1, "id": "appflux:induction_card"}})
})
