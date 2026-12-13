// Compatibilités neutralisées (R1 P2-5).
// Bookshelf ne filtre pas ses conditions `bookshelf:load_conditions` dans ce pack : les recettes de compatibilité
// de Botany Pots et Botany Trees pour des mods absents échouent à la lecture. Elles étaient neutralisées par un
// fichier `neoforge:false` chacune (1 075 fichiers sous kubejs/data), ce qui produisait autant d'avertissements
// « Skipping recipe ..., not a json object ». Ce filtre les retire à la place, par identifiant, sans fichier ni
// avertissement. Même traitement pour 27 recettes Botany Pots de Croptopia (ancien format) et 13 recettes de Malum
// (réparation d'âmes pour Botania et Undergarden, esprits inconnus ; broyage du talc sinistre pour Create).
// Quand un de ces mods rejoindra le pack, retirer son dossier de la liste correspondante.

ServerEvents.recipes(event => {
  // Botany Pots : dossiers par mod (botanypots:<mod>/...)
  const botanyPotsMods = [
    'actuallyadditions',
    'allthemodium',
    'biomeswevegone',
    'creeperoverhaul',
    'deeperdarker',
    'eternal_starlight',
    'herbsandharvest',
    'mcwholidays',
    'minecolonies',
    'pamhc2crops',
    'pamhc2foodcore',
    'railcraft',
    'regions_unexplored',
    'rootsclassic',
    'securitycraft',
    'silentgear',
    'silentgems',
    'sushigocrafting',
    'the_bumblezone',
    'xycraft_world'
  ]
  // Botany Trees : dossiers par mod (botanytrees:<mod>/...)
  const botanyTreesMods = [
    'aether',
    'allthemodium',
    'atmospheric',
    'autumnity',
    'beachparty',
    'biomesoplenty',
    'biomeswevegone',
    'bloomingnature',
    'deep_aether',
    'deeperdarker',
    'ecologics',
    'eidolon_repraised',
    'environmental',
    'eternal_starlight',
    'evilcraft',
    'gaiadimension',
    'galosphere',
    'golden_apple_tree',
    'goodending',
    'herbsandharvest',
    'hexerei',
    'meadow',
    'merrymaking',
    'missingtrees',
    'mysticsbiomes',
    'natures_spirit',
    'pamhc2trees',
    'pastel',
    'regions_unexplored',
    'silentgear',
    'spectrum',
    'sushigocrafting',
    'terraqueous',
    'vampirism',
    'vinery',
    'wac',
    'woolytrees'
  ]
  event.remove({ id: new RegExp('^botanypots:(' + botanyPotsMods.join('|') + ')/') })
  event.remove({ id: new RegExp('^botanytrees:(' + botanyTreesMods.join('|') + ')/') })
  // Croptopia : recettes Botany Pots de l'ancien format
  event.remove({ id: /^croptopia:botanypots\// })
  // Malum : recettes à types d'esprits ou de mods absents
  const malumIds = [
    'malum:create/milling/grim_talc',
    'malum:malum/spirit_repair/botania/elementium',
    'malum:malum/spirit_repair/botania/manasteel',
    'malum:malum/spirit_repair/botania/terrasteel',
    'malum:malum/spirit_repair/occultism/gold_chalk',
    'malum:malum/spirit_repair/occultism/purple_chalk',
    'malum:malum/spirit_repair/occultism/red_chalk',
    'malum:malum/spirit_repair/occultism/white_chalk',
    'malum:malum/spirit_repair/undergarden/cloggrum',
    'malum:malum/spirit_repair/undergarden/forgotten',
    'malum:malum/spirit_repair/undergarden/froststeel',
    'malum:malum/spirit_repair/undergarden/slingshot',
    'malum:malum/spirit_repair/undergarden/utherium'
  ]
  malumIds.forEach(id => event.remove({ id: id }))
})
