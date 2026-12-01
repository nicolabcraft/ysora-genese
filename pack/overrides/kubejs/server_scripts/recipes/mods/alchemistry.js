// Refonte par mod : Alchemistry (ère 4).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/alchemistry/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Dissolveur : un processeur ionique remplace la redstone centrale.
  redo('alchemistry:dissolver', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "machines", "key": {"I": {"item": "minecraft:iron_ingot"}, "M": {"item": "minecraft:magma_block"}, "P": {"item": "minecraft:piston"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["IPI", "M@M", "IPI"], "result": {"count": 1, "id": "alchemistry:dissolver"}})
  // Combineur : un processeur ionique remplace la redstone centrale.
  redo('alchemistry:combiner', {"type": "minecraft:crafting_shaped", "category": "misc", "group": "machines", "key": {"D": {"item": "minecraft:diamond"}, "I": {"item": "minecraft:iron_ingot"}, "O": {"item": "minecraft:obsidian"}, "P": {"item": "minecraft:piston"}, "@": {"item": "galactic:ionic_processor"}}, "pattern": ["IDI", "O@O", "IPI"], "result": {"count": 1, "id": "alchemistry:combiner"}})

  // Le combineur ne doit plus fabriquer les matières de fin de partie.
  event.remove({ id: 'alchemistry:combiner/nether_star' }) // combineur : étoile du Nether
  event.remove({ id: 'alchemistry:combiner/ender_pearl' }) // combineur : perle de l'Ender
  event.remove({ id: 'alchemistry:combiner/shulker_shell' }) // combineur : carapace de shulker
  event.remove({ id: 'alchemistry:combiner/wither_skeleton_skull' }) // combineur : crâne de wither squelette
})
