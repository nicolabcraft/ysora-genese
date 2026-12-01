// Refonte par mod : Iron's Spells 'n Spellbooks (ère 4).
// Généré à partir du tableau de docs/recettes/refonte.md ; détail dans docs/recettes/mods.md.
// Chaque recette d'origine est retirée puis recréée avec le même type et la même forme,
// en changeant un seul ingrédient secondaire pour le composant d'ère indiqué.

ServerEvents.recipes(event => {
  const redo = (oldId, recipe) => {
    event.remove({ id: oldId })
    event.custom(recipe).id('galactic:mods/irons_spellbooks/' + oldId.split(':')[1].replace(/\//g, '_'))
  }

  // Enclume arcanique : un alliage de Résonance dans la case vide.
  redo('irons_spellbooks:arcane_anvil', {"type": "minecraft:crafting_shaped", "pattern": ["AAA", "@D ", "SVS"], "key": {"D": {"tag": "c:gems/diamond"}, "V": {"item": "minecraft:anvil"}, "S": {"item": "minecraft:polished_deepslate"}, "A": {"item": "minecraft:amethyst_block"}, "@": {"item": "galactic:resonance_alloy"}}, "result": {"id": "irons_spellbooks:arcane_anvil", "count": 1}})
  // Livre de sorts en diamant (rare) : un alliage de Résonance remplace un tissu magique.
  redo('irons_spellbooks:diamond_spell_book', {"type": "minecraft:crafting_shaped", "pattern": ["DHH", "@ET", "DHH"], "key": {"D": {"tag": "c:gems/diamond"}, "E": {"item": "minecraft:enchanted_book"}, "T": {"item": "irons_spellbooks:magic_cloth"}, "H": {"item": "irons_spellbooks:hogskin"}, "@": {"item": "galactic:resonance_alloy"}}, "result": {"id": "irons_spellbooks:diamond_spell_book", "count": 1}})
  // Livre de sorts en netherite (rare) : un alliage de Résonance remplace un tissu magique.
  redo('irons_spellbooks:netherite_spell_book', {"type": "minecraft:crafting_shaped", "pattern": ["TNT", "BRB", "TL@"], "key": {"N": {"tag": "c:ingots/netherite"}, "R": {"item": "irons_spellbooks:ruined_book"}, "T": {"item": "irons_spellbooks:magic_cloth"}, "B": {"item": "irons_spellbooks:blood_vial"}, "L": {"item": "irons_spellbooks:lightning_bottle"}, "@": {"item": "galactic:resonance_alloy"}}, "result": {"id": "irons_spellbooks:netherite_spell_book", "count": 1}})
})
