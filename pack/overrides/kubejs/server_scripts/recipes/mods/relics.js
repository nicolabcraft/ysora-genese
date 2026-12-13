// Relics (ère 0).
// Le jar de Relics 0.10.7.6 ne livre aucune recette pour la table de recherche (dossier data/relics/recipe vide,
// aucune table de butin) : sans recette, la quête « La table de recherche » était impossible.
// Les reliques elles-mêmes restent un butin de structures et de boss ; la table n'a donc pas besoin d'une ère haute.
// Elle est verrouillée à l'ère 0 par une plaque de coque, comme les premiers outils de la Méridienne, ce qui reste
// cohérent avec la quête qui la demande (ère 0). Elle ne donne aucune relique : elle dépense l'expérience d'une
// relique déjà trouvée.

ServerEvents.recipes(event => {
  // Table de recherche : un livre entouré de lapis, une plaque de coque au centre, une base de pierre.
  event.custom({"type": "minecraft:crafting_shaped", "category": "misc", "key": {"b": {"item": "minecraft:book"}, "l": {"tag": "c:gems/lapis"}, "i": {"tag": "c:ingots/iron"}, "s": {"tag": "c:cobblestones"}, "@": {"item": "gscore:hull_plate"}}, "pattern": ["lbl", "i@i", "sss"], "result": {"count": 1, "id": "relics:researching_table"}}).id('gscore:mods/relics/researching_table')
})
