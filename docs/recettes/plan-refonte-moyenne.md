# Plan de refonte moyenne des recettes

Objectif : progression de type Ragnamod VII ou FTB récent. Les machines importantes sont reliées aux ères ; les objets courants restent simples. Les détails exécutés sont dans `refonte.md` et `mods.md`.

## Inventaire et portée

- 299 mods sont verrouillés dans `pack/mods.lock.json`.
- Les recettes ciblées vivent dans 40 scripts `server_scripts/recipes`, dont un script par mod rebranché sous `recipes/mods/`.
- Les recettes ont été lues dans les jars verrouillés de `build/cache/mods`, jamais inventées. Les décorations, bibliothèques, câbles, tuyaux, coffres et outils simples ne sont pas un verrou de progression.
- Almost Unified est le point d'unification des tags `c:`. Sa priorité garde `minecraft`, `kubejs`, `create`, `immersiveengineering`, puis `mekanism`. Les recettes utilisent les tags `c:ingots`, `c:dusts`, `c:plates` et `c:gears`, donc un seul matériau est proposé dans JEI.

## Échelle des ères

| Ère | Accès et composant | Machines et liens retenus |
|---|---|---|
| 0, Naufrage | plaque de coque | Ex Deorum, survie, générateur et combinaison Ad Astra. Aucun raccourci de minerai ou d'eau. |
| 1, Atmosphère | mécanisme atmosphérique | Create et alternateur Create Crafts & Additions. Le solaire et l'oxygène Ad Astra utilisent la même mécanique. |
| 2, Hydrosphère | circuit à lampes et cellule de pression | IE, PneumaticCraft, broyeur Ender IO, Oritech de base, catalyseur Undergarden et foreuse Create Ore Excavation. |
| 3, Biosphère | circuit organique | Mekanism initial, Industrial Foregoing, Ars, Occultism, poulets, four à alliages Ender IO et premiers paliers de stockage. |
| 4, Magnétosphère | processeur ionique, bobine magnétique, alliage de Résonance | AE2, Powah, NuclearCraft, Alchemistry, Oritech avancé, fusée Ad Astra, réacteur Extreme Reactors, Botania minérale et grosses machines de forage. |
| 5, Éveil | fragment d'Architecte décodé | Waystones, HNN, Flux Networks, ExtendedAE avancé, Ender IO des âmes et contrôleur Extreme Reactors renforcé. |
| 6, Synthèse | noyau de Synthèse | SPS Mekanism, Draconic Evolution, graines supremium et four stellaire. |

## Contournements fermés

- Create Ore Excavation ne produit ni diamant, émeraude, débris antique, ni eau.
- Alchemistry ne produit ni étoile du Nether, perle d'Ender, carapace de shulker, ni crâne de wither.
- Mekanism x5, lasers Industrial Foregoing, HNN, réacteurs et Draconic exigent leur composant d'ère.
- Les recettes alternatives gardent toutes le même verrou : variantes Oritech, uranium et yellorium d'Extreme Reactors, et recettes de recoloration exclues du contrôle quand elles ne créent rien.

## Contrôle et volume

`progression_check.js` relit les recettes chargées et interdit les sorties contournées. Chaque machine clé doit contenir son composant dans toutes ses recettes. Les retraits et remplacements existants totalisent plus de 180 opérations de recette explicites, auxquelles s'ajoutent les recettes de composants, d'ères, de grandes œuvres et de poulets.
