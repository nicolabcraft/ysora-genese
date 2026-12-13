// Mineurs d'Occultism par rang d'esprit (ères 3 à 6).
//
// Occultism livre 194 recettes de mineur. Les 108 de la table « minerais » sont servies par le foliot dès l'ère 3 :
// diamant, émeraude, iridium, uranium, osmium, thorium... Cela contourne les ères (le diamant par forage et par veine
// est déjà fermé : recipes/mods/createoreexcavation.js, laser de forage d'Industrial Foregoing). Ici :
//   - les minerais sensibles sont retirés de la table commune puis recréés pour un rang minimal d'esprit ;
//   - le rang est lié à une ère par le rituel qui fabrique le mineur : djinn = processeur ionique (ère 4),
//     afrit = fragment décodé (ère 5), marid = noyau de Synthèse (ère 6). Le foliot reste à l'ère 3 (circuit organique du livre de liaison).
// Rang 3 (foliot) : fer, cuivre, étain, plomb, zinc, nickel, argent, or, charbon, redstone, lapis, aluminium, argile... (table d'origine).
// Rang 4 (djinn) : osmium, uranium, thorium, tungstène, titane, platine, lithium, bore, magnésium, mithril, cobalt, ardite.
// Rang 5 (afrit) : diamant, émeraude, iridium. Rang 6 (marid) : draconium. Les tables « profondeurs » (afrit, marid) et « maître » (marid)
// d'Occultism sont déjà réservées à ces esprits et ne changent pas.
// Contrôle : [GS-CHECK] des trois mineurs (machines_eres.js) et [GS-K1] (checks/ajouts_check.js : aucun minerai de rang supérieur
// dans la table du foliot).

ServerEvents.tags('item', event => {
  // Mineurs capables de miner à chaque rang (le rang supérieur hérite des minerais du rang inférieur).
  event.add('gscore:miners/rang4', ['occultism:miner_djinni_ores', 'occultism:miner_afrit_deeps', 'occultism:miner_marid_master'])
  event.add('gscore:miners/rang5', ['occultism:miner_afrit_deeps', 'occultism:miner_marid_master'])
  event.add('gscore:miners/rang6', ['occultism:miner_marid_master'])
})

ServerEvents.recipes(event => {
  // Retire la recette d'origine (id occultism:miner/ores/<nom>) et la recrée avec le rang minimal.
  const rang = (nom, recette) => {
    event.remove({ id: 'occultism:miner/ores/' + nom })
    event.custom(recette).id('gscore:mods/occultism/miner_' + nom)
  }
  const rang4 = rang, rang5 = rang, rang6 = rang

  // Rang 4 : djinn.
  rang4('osmium_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/osmium"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/osmium", "weight": 203}})
  rang4('uranium_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/uranium"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/uranium", "weight": 140}})
  rang4('uraninite_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/uraninite"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/uraninite", "weight": 140}})
  rang4('uraninite_dense_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/uraninite_dense"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/uraninite_dense", "weight": 200}})
  rang4('uraninite_poor_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/uraninite_poor"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/uraninite_poor", "weight": 750}})
  rang4('uraninite_regular_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/uraninite_regular"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/uraninite_regular", "weight": 500}})
  rang4('thorium_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/thorium"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/thorium", "weight": 222}})
  rang4('tungsten_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/tungsten"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/tungsten", "weight": 192}})
  rang4('titanium_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/titanium"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/titanium", "weight": 10}})
  rang4('platinum_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/platinum"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/platinum", "weight": 150}})
  rang4('lithium_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/lithium"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/lithium", "weight": 201}})
  rang4('boron_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/boron"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/boron", "weight": 199}})
  rang4('magnesium_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/magnesium"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/magnesium", "weight": 233}})
  rang4('mithril_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/mithril"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/mithril", "weight": 169}})
  rang4('cobalt_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/cobalt"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/cobalt", "weight": 163}})
  rang4('ardite_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/ardite"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang4"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/ardite", "weight": 159}})
  // Rang 5 : afrit.
  rang5('diamond_ore', {"type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang5"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/diamond", "weight": 218}})
  rang5('emerald_ore', {"type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang5"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/emerald", "weight": 156}})
  rang5('iridium_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/iridium"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang5"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/iridium", "weight": 40}})
  // Rang 6 : marid.
  rang6('draconium_ore', {"neoforge:conditions": [{"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "occultism:miners/ores"}}, {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": "c:ores/draconium"}}], "type": "occultism:miner", "ingredient": {"tag": "gscore:miners/rang6"}, "result": {"type": "occultism:weighted_tag", "count": 1, "tag": "c:ores/draconium", "weight": 142}})

  // Rituels des mineurs : un composant d'ère remplace un ingrédient secondaire (même forme que la recette d'origine).
  const rituel = (oldId, recette) => {
    event.remove({ id: oldId })
    event.custom(recette).id('gscore:mods/occultism/' + oldId.split(':')[1].replace(/\//g, '_'))
  }
  // Djinn (ère 4) : un processeur ionique remplace le lapis.
  rituel('occultism:ritual/craft_miner_djinni_ores', {"type": "occultism:ritual", "activation_item": {"item": "occultism:book_of_binding_bound_djinni"}, "duration": 150, "ingredients": [{"item": "occultism:miner_foliot_unspecialized"}, {"item": "occultism:iesnium_pickaxe"}, {"tag": "c:ingots/gold"}, {"item": "gscore:ionic_processor"}, {"item": "occultism:spirit_attuned_crystal"}], "pentacle_id": "occultism:craft_djinni", "result": {"count": 1, "id": "occultism:miner_djinni_ores"}, "ritual_dummy": {"count": 1, "id": "occultism:ritual_dummy/craft_miner_djinni_ores"}, "ritual_type": "occultism:craft_miner_spirit"})
  // Afrit (ère 5) : un fragment décodé remplace l'obsidienne pleureuse.
  rituel('occultism:ritual/craft_miner_afrit_deeps', {"type": "occultism:ritual", "activation_item": {"item": "occultism:book_of_binding_bound_afrit"}, "duration": 300, "ingredients": [{"item": "occultism:miner_djinni_ores"}, {"item": "occultism:iesnium_pickaxe"}, {"item": "occultism:spirit_attuned_crystal"}, {"item": "occultism:afrit_essence"}, {"item": "minecraft:echo_shard"}, {"item": "gscore:decoded_fragment"}], "pentacle_id": "occultism:craft_afrit", "result": {"count": 1, "id": "occultism:miner_afrit_deeps"}, "ritual_dummy": {"count": 1, "id": "occultism:ritual_dummy/craft_miner_afrit_deeps"}, "ritual_type": "occultism:craft_miner_spirit"})
  // Marid (ère 6) : un noyau de Synthèse remplace le totem d'immortalité.
  rituel('occultism:ritual/craft_miner_marid_master', {"type": "occultism:ritual", "activation_item": {"item": "occultism:book_of_binding_bound_marid"}, "duration": 510, "ingredients": [{"item": "occultism:miner_afrit_deeps"}, {"item": "occultism:iesnium_pickaxe"}, {"item": "occultism:spirit_attuned_crystal"}, {"item": "minecraft:netherite_pickaxe"}, {"item": "minecraft:dragon_breath"}, {"item": "gscore:synthesis_core"}, {"item": "minecraft:nether_star"}, {"item": "occultism:marid_essence"}], "pentacle_id": "occultism:craft_marid", "result": {"count": 1, "id": "occultism:miner_marid_master"}, "ritual_dummy": {"count": 1, "id": "occultism:ritual_dummy/craft_miner_marid_master"}, "ritual_type": "occultism:craft_miner_spirit"})
})
