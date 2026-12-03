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

## Deuxième passage : couverture des mods (lot C2)

Ce passage ajoute 521 opérations de recette (une recette refaite compte pour deux : retrait puis ajout ; un remplacement d'ingrédient compte pour une par recette modifiée) réparties sur 45 mods, sans toucher à `ironfurnaces.js`, `enderio.js` ni `extremereactors.js`. Un script par mod sous `server_scripts/recipes/mods/`, détail machine par machine dans `mods.md`, contrôle dans `progression_check.js`.

Règle du niveau moyen : machines clés et objets puissants (vol, téléportation, génération d'énergie, multiplication, stockage de masse, sorts forts) derrière le composant d'ère de leur ère ; câbles, tuyaux, coffres, outils simples et décoration inchangés. Les ingrédients métal et pierre passent par les tags `c:` (`#c:stones` accepte la pierre de régolithe).

| Mod | Ère | Statut | Opérations | Détail ou raison |
|---|---|---|---|---|
| Mekanism Generators | 3-5 | rebranché | 26 | solaire, éolienne, turbine, fission et fusion |
| Mekanism More Machines | 4-6 | rebranché | 26 | réplicateurs en ère 6, grandes machines en ère 4 |
| Mekanism Additions | 3-4 | rebranché | 2 | talkie-walkie ; plastique et ballons inchangés |
| MFFS | 4 | rebranché | 15 | projecteur, condensateur, matrice d'interdiction |
| CC: Tweaked | 2-4 | rebranché | 26 | ordinateurs en ère 2, avancés et sans fil en ère 3 et 4 |
| Advanced Peripherals | 3-5 | rebranché | 18 | pont ME, chargement de chunks, disques AE |
| Create Enchantment Industry | 3-4 | rebranché | 8 | infuseur, imprimante, tailleur de gemmes |
| Compact Machines | 4-5 | rebranché | 6 | modules de rétrécissement |
| Apothic Spawners | - | inchangé | 0 | modificateurs en données, pas de recette d'objet |
| Integrated Dynamics (+ Tunnels, Crafting, Terminals, Scripting) | 2-4 | rebranché | 38 | programmeur, batterie, terminaux, simulateur de joueur |
| Iron Jetpacks | 3-5 | rebranché | 8 | bobines : pas de vol avant l'ère 3, jetpacks avancés en ère 4 et plus |
| Mob Grinding Utils | 3-4 | rebranché | 12 | générateur d'entités, scie, entonnoir d'absorption |
| Modular Routers | 2-4 | rebranché | 16 | routeur, modules d'envoi et de collecte |
| XNet | 3-4 | rebranché | 18 | contrôleur, routeurs, connecteurs avancés |
| Wireless Chargers | 3-4 | rebranché | 8 | chargeurs de base et avancés |
| Entangled | 4 | rebranché | 4 | bloc et objet intriqués |
| Utilitarian | 3 | rebranché | 4 | bloc ange ; le reste est de la décoration |
| Item Collectors | 3-4 | rebranché | 4 | collecteurs |
| Mekanistic Routers | 3-4 | rebranché | 10 | modules chimiques |
| Click Machine | 5 | inchangé | 0 | verrou existant : la fleur de chorus du Vide |
| Ars Elemental | 4 | rebranché | 16 | relais et focus élémentaires |
| Ars Additions | 3-5 | rebranché | 14 | index de distorsion (téléportation), générateur de Source |
| Malum | 4 | inchangé | 0 | ère 4 naturelle, esprits du Manteau d'Ysora |
| Nature's Aura | 3-5 | rebranché | 28 | détecteurs de structures, rails dimensionnels, météo et temps |
| Forbidden Arcanus | 4-5 | rebranché | 10 | étoile sombre, extracteur d'âmes, œuf arcanique |
| Psi | 3-4 | rebranché | 16 | programmeur, assembleur, cœurs de CAD, exosquelette |
| EvilCraft | 3-5 | rebranché | 8 | infuseur de sang, perle de téléportation |
| Reliquary | 3-5 | rebranché | 14 | pistolet, bâton d'Ender, sceptres |
| Apothic Enchanting | 3-5 | rebranché | 12 | table, bibliothèque, étagères avancées |
| Sophisticated Backpacks | 3-5 | rebranché | 12 | améliorations de pile ; paliers dans storage.js |
| Sophisticated Storage | 3-5 | rebranché | 12 | contrôleur et améliorations de pile ; paliers dans storage.js |
| Functional Storage | 3-4 | rebranché | 12 | tiroir d'Ender, contrôleur ; paliers dans storage.js |
| MEGA Cells | 4-6 | rebranché | 10 | composants de cellule 1M à 256M |
| Applied Mekanistics | 4-5 | rebranché | 8 | cellules chimiques |
| Advanced AE | 4-5 | rebranché | 14 | cartes de vol, aimant, régénération |
| AE2 Additions | 4-5 | rebranché | 10 | émetteur sans fil, cellules fluides et chimiques |
| ExtendedAE | 4-5 | rebranché | 8 | assembleur de cristal, matrice d'assemblage |
| Applied Flux | 4-6 | rebranché | 12 | accesseur de flux, noyaux FE |
| Ender Storage | 4 | rebranché | 6 | coffre, réservoir, sacoche d'Ender |
| LaserIO | 3-4 | rebranché | 10 | connecteurs, cartes, surcadençage |
| Pipez | 3-5 | rebranché | 6 | améliorations de débit ; tuyaux libres |
| Botany Pots Tiers | 4-5 | rebranché | 4 | améliorations élite et méga |
| Mystical Agradditions | 6 | rebranché | 8 | cruxes du palier insanium |
| Farming for Blockheads | - | inchangé | 0 | marché et engrais : objets de base |
| Applied Cooking | 4 | rebranché | 2 | station de cuisine ME |
| Relics | - | inchangé | 0 | aucune recette, butin de structures |
| Artifacts | - | inchangé | 0 | aucune recette utile, butin de structures |
| Gateways to Eternity | 3-5 | rebranché | 6 | perles de portail selon la difficulté |
| Tempad | 5 | rebranché | 10 | téléportation derrière l'Éveil, comme les Waystones |
| Explorer's Compass | 5 | rebranché | 2 | structures repérées après l'Éveil |
| Nature's Compass | 4 | rebranché | 2 | biomes repérés après la Magnétosphère |

Mesuré au démarrage du serveur de test : KubeJS charge « Added 504 recipes, removed 423 recipes, modified 17 recipes, with 0 failed recipes » (944 opérations au total, contre 420 avant ce passage) et GS-CHECK affiche « 369 OK, 0 FAIL » (153 avant).

Total : 521 opérations, 45 mods rebranchés, 6 mods inchangés avec raison.
