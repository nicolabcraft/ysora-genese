# Refonte des recettes par mod : ce qui a changé

Détail, mod par mod, des recettes rebranchées par `pack/overrides/kubejs/server_scripts/recipes/mods/<mod>.js`, selon le tableau de `docs/recettes/refonte.md`.

Méthode : chaque recette d'origine est lue dans le jar du mod (jamais devinée), retirée, puis recréée avec le même type et la même forme. Un ingrédient secondaire est remplacé (ou une case vide remplie) par le composant d'ère. Les nouvelles recettes portent l'identifiant `gscore:mods/<mod>/<ancien chemin>`.

Contrôle : `server_scripts/checks/progression_check.js` relit toutes les recettes une fois le serveur chargé. Pour chaque machine clé listée ci-dessous, il vérifie qu'au moins une recette la produit et que toutes les recettes qui la produisent contiennent le composant. Il écrit `[GS-CHECK] OK <id>` ou `[GS-CHECK] FAIL <id> <raison>` dans le journal, puis le résumé `[GS-CHECK] n OK, m FAIL`.

Create : aucun changement (ère 1 naturelle, rendements déjà réglés dans `era1_atmosphere.js`).
Malum : aucun changement (ère 4 naturelle, Nether).


## Immersive Engineering (ère 2)

Les multiblocs d'IE (générateur diesel, excavatrice) n'ont pas de recette d'objet : on les construit au marteau avec des blocs. On rebranche donc la pièce propre à chaque machine.

| Machine | Composant | Ce qui change |
|---|---|---|
| `immersiveengineering:workbench` | `gscore:hull_plate` | Établi d'ingénieur : une plaque de coque occupe la case vide. Il faut déjà avoir démonté l'épave. |
| `immersiveengineering:generator` | `gscore:valve_circuit` | Bloc générateur, pièce propre du générateur diesel (4 par multibloc) : un circuit à lampes remplace une tôle d'acier. |
| `immersiveengineering:sample_drill` | `gscore:ionic_processor` | Foreuse d'échantillonnage : sans elle on ne repère pas les veines de l'excavatrice. Le processeur ionique la place derrière la Magnétosphère. |

Écart au tableau : Le multibloc de l'excavatrice n'a aucun bloc qui lui soit propre (ses pièces servent aussi au diesel, à l'arc électrique et à la raffinerie) : le verrou Magnétosphère est posé sur la foreuse d'échantillonnage, qui donne les veines à creuser. Le diesel est verrouillé par le bloc générateur (circuit à lampes, ère 2).

## PneumaticCraft: Repressurized (ère 2)

| Machine | Composant | Ce qui change |
|---|---|---|
| `pneumaticcraft:air_compressor` | `gscore:hull_plate` | Compresseur d'air : une plaque de coque dans la case vide. |
| `pneumaticcraft:refinery` | `gscore:pressure_cell` | Raffinerie : une cellule de pression remplace une des deux poudres de redstone. |
| `pneumaticcraft:assembly_controller` | `gscore:pressure_cell` | Contrôleur d'assemblage (imprimante de circuits et ligne d'assemblage) : une cellule de pression dans la case vide. |
| `pneumaticcraft:drone` | `gscore:ionic_processor` | Drone (et donc contrôleur programmable) : un processeur ionique dans un coin vide. |

## Create Crafts & Additions (ère 1-2)

| Machine | Composant | Ce qui change |
|---|---|---|
| `createaddition:alternator` | `gscore:atmospheric_mechanism` | Alternateur : un mécanisme atmosphérique dans un coin vide de l'assemblage mécanique. |

Écart au tableau : Le moteur électrique n'est pas touché : le tableau ne prévoit un composant que pour l'alternateur.

## Mekanism et Mekanism Generators (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `mekanism:purification_chamber` | `gscore:pressure_cell` | Purificateur : une cellule de pression remplace un lingot d'osmium. |
| `mekanism:chemical_injection_chamber` | `gscore:ionic_processor` | Chambre d'injection (x3 puis x4 sur les minerais) : un processeur ionique remplace un alliage renforcé. Ère 4. |
| `mekanism:chemical_dissolution_chamber` | `gscore:ionic_processor` | Chambre de dissolution, tête de la chaîne x5 (dissolution, lavage, cristallisation) : même verrou que l'injection pour fermer la multiplication x5 avant l'ère 4. |
| `mekanismgenerators:fission_reactor_port` | `gscore:magnetic_coil` | Port du réacteur de fission (un port est indispensable à tout réacteur) : une bobine magnétique dans un coin vide. |
| `mekanism:sps_port` | `gscore:synthesis_core` | Port du SPS : un noyau de synthèse dans un coin vide. Ère 6. |

Écart au tableau : Mekanism 10.7 n'a pas de cloneur : la ligne « cloneur » du tableau est sans objet. L'infuseur métallurgique est déjà rebranché par era3 (circuit de contrôle de base).

## Industrial Foregoing (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `industrialforegoing:laser_drill` | `gscore:ionic_processor` | Foreuse laser : un processeur ionique remplace la redstone. |
| `industrialforegoing:ore_laser_base` | `gscore:resonance_alloy` | Base laser à minerais (cadre avancé du laser) : un alliage de Résonance remplace la poudre de redstone. |
| `industrialforegoing:fluid_laser_base` | `gscore:resonance_alloy` | Base laser à fluides : même verrou que la base à minerais. |

Les 16 lentilles laser (chambre de dissolution) exigent un processeur ionique en plus de leurs vitres et de leur teinture. Les lentilles se recolorent entre elles sans coût, mais la première doit être payée.

Écart au tableau : Industrial Foregoing n'a pas de « matter fabricator » (cette machine n'existe pas dans le mod en 1.21.1) : ligne sans objet. Le cadre avancé reste libre pour les autres machines : on verrouille ses seules utilisations laser.

## Powah (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `powah:energizing_orb` | `gscore:ionic_processor` | Orbe d'énergie : un processeur ionique remplace une vitre. L'orbe décode aussi les fragments d'Architecte (ère 5). |
| `powah:reactor_starter` | `gscore:magnetic_coil` | Réacteur Powah (tous les paliers partent du réacteur de départ) : une bobine magnétique remplace de l'uraninite. |

## Applied Energistics 2 (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `ae2:inscriber` | `gscore:hull_plate` | Inscripteur : une plaque de coque dans la case vide. Il sert aux processeurs, donc il reste atteignable dès l'ère 2. |
| `ae2:molecular_assembler` | `gscore:ionic_processor` | Assembleur moléculaire : un processeur ionique remplace un lingot de fer. |
| `ae2:spatial_io_port` | `gscore:decoded_fragment` | Port d'E/S spatial : un fragment décodé remplace un lingot de fer. |

Écart au tableau : Le contrôleur ME est déjà verrouillé par era4. ExtendedAE et Advanced AE ont leurs propres machines (assembleur étendu, etc.) qui ne sont pas encore rebranchées : à traiter dans un lot ultérieur.

## NuclearCraft (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `nuclearcraft:fission_reactor_controller` | `gscore:magnetic_coil` | Contrôleur de réacteur de fission : une bobine magnétique remplace un circuit électrique de base. |
| `nuclearcraft:linear_accelerator_controller` | `gscore:magnetic_coil` | Accélérateur linéaire : une bobine magnétique remplace un processeur de base. |
| `nuclearcraft:ring_accelerator_controller` | `gscore:magnetic_coil` | Accélérateur en anneau : une bobine magnétique remplace un processeur avancé. |

## Alchemistry (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `alchemistry:dissolver` | `gscore:ionic_processor` | Dissolveur : un processeur ionique remplace la redstone centrale. |
| `alchemistry:combiner` | `gscore:ionic_processor` | Combineur : un processeur ionique remplace la redstone centrale. |

Le combineur d'Alchemistry 1.21.1 ne fabrique aucun métal. Il fabrique en revanche des matières de fin de partie : on retire ses recettes d'étoile du Nether, de perle de l'Ender, de carapace de shulker et de crâne de wither squelette, qui court-circuiteraient les gardiens et les Portes des ères 5 et 6.

Écart au tableau : Le tableau parle de « métaux de fin » : le combineur n'en produit pas, on ferme donc les matières de fin qu'il produit (étoile du Nether, perle de l'Ender, carapace de shulker, crâne de wither).

## Oritech (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `oritech:pulverizer_block` | `gscore:valve_circuit` | Pulvérisateur (machine de base) : un circuit à lampes remplace un lingot de fer. |
| `oritech:foundry_block` | `gscore:valve_circuit` | Fonderie : un circuit à lampes remplace un lingot de cuivre. |
| `oritech:centrifuge_block` | `gscore:valve_circuit` | Centrifugeuse : un circuit à lampes remplace une fiole. |
| `oritech:powered_furnace_block` | `gscore:valve_circuit` | Four électrique : un circuit à lampes remplace un lingot de cuivre. |
| `oritech:assembler_block` | `gscore:ionic_processor` | Assembleur (machine avancée) : un processeur ionique remplace un lingot de cuivre. |
| `oritech:atomic_forge_block` | `gscore:ionic_processor` | Forge atomique : un processeur ionique remplace un bloc de blindage. |
| `oritech:laser_arm_block` | `gscore:ionic_processor` | Bras laser : un processeur ionique remplace un bloc de blindage. |
| `oritech:enchanter_block` | `gscore:ionic_processor` | Enchanteur : un processeur ionique remplace un livre. |

## Ad Astra (ère 4-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `ad_astra:tier_1_rocket` | `gscore:ionic_processor` | Fusée de rang 1 : un processeur ionique remplace un bloc d'acier. |
| `ad_astra:tier_2_rocket` | `gscore:decoded_fragment` | Fusée de rang 2 : un fragment décodé remplace un bloc de desh. |
| `ad_astra:tier_3_rocket` | `gscore:decoded_fragment`, `gscore:resonance_alloy` | Fusée de rang 3 : un fragment décodé et un alliage de Résonance remplacent deux blocs d'ostrum. |
| `ad_astra:tier_4_rocket` | `gscore:decoded_fragment`, `gscore:resonance_alloy` | Fusée de rang 4 : un fragment décodé et un alliage de Résonance remplacent deux blocs de calorite. |

Écart au tableau : La table de la NASA est déjà verrouillée par era4 (processeur ionique).

## Mystical Agriculture (ère 3-6)

| Machine | Composant | Ce qui change |
|---|---|---|
| `mysticalagriculture:prudentium_essence` | `gscore:organic_circuit` | Essence prudentium (palier 2) : un circuit organique dans un coin vide. Toutes les graines du palier 2 passent par elle. |
| `mysticalagriculture:tertium_essence` | `gscore:resonance_alloy` | Essence tertium (palier 3) : un alliage de Résonance. |
| `mysticalagriculture:imperium_essence` | `gscore:decoded_fragment` | Essence imperium (palier 4) : un fragment décodé. |
| `mysticalagriculture:supremium_essence` | `gscore:synthesis_core` | Essence supremium (palier 5) : un noyau de synthèse. |

Les graines n'ont pas de recette par palier dans le jeu : elles utilisent l'essence de leur culture. Verrouiller les essences de palier verrouille donc toutes les graines du palier. Les graines de ressources de fin de partie (diamant, draconium, netherite) exigent en plus de l'essence supremium à la place de leur essence habituelle (table de craft et autel d'infusion).

Écart au tableau : Le mod n'a pas de graine « antimatière » : on verrouille à la place la graine de netherite, autre ressource de fin de partie. L'essence inferium (palier 1) reste libre, comme prévu pour l'ère 3.

## Hostile Neural Networks (ère 5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `hostilenetworks:sim_chamber` | `gscore:ionic_processor`, `gscore:decoded_fragment` | Chambre de simulation : un processeur ionique et un fragment décodé dans les deux coins vides du haut. |

## Draconic Evolution (ère 6)

| Machine | Composant | Ce qui change |
|---|---|---|
| `draconicevolution:crafting_core` | `gscore:decoded_fragment` | Noyau de fusion : un fragment décodé remplace un bloc de lapis. |
| `draconicevolution:reactor_core` | `gscore:synthesis_core` | Cœur de réacteur : un noyau de synthèse s'ajoute aux ingrédients de la fusion. |

## Flux Networks (ère 5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `fluxnetworks:flux_point` | `gscore:ionic_processor` | Point Flux : un processeur ionique dans un coin vide. |
| `fluxnetworks:flux_plug` | `gscore:ionic_processor` | Prise Flux : même verrou que le point, pour ne pas le contourner. |
| `fluxnetworks:flux_controller` | `gscore:ionic_processor` | Contrôleur Flux : un processeur ionique dans la case vide. |

## Ars Nouveau (ère 3)

| Machine | Composant | Ce qui change |
|---|---|---|
| `ars_nouveau:enchanting_apparatus` | `gscore:spirulina` | Appareil d'enchantement : une spiruline remplace une pépite d'or (la Résonance naît de la vie). |
| `ars_nouveau:imbuement_chamber` | `gscore:spirulina` | Chambre d'imprégnation : une spiruline dans la case vide. |

## Occultism (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `occultism:book_of_binding_foliot` | `gscore:organic_circuit` | Livre de liaison du foliot, premier esprit : un circuit organique dans la case vide. Les deux recettes (depuis le livre tabou, depuis le livre vide) sont rebranchées. |
| `occultism:dimensional_matrix` | `gscore:organic_circuit` | Matrice dimensionnelle (stockage et dimensions miniatures) : le rituel exige en plus un circuit organique. |

Écart au tableau : Le livre de liaison vide peut aussi se faire au feu d'esprit avec n'importe quel livre : on verrouille donc le livre du foliot lui-même, pas le livre vide.

## Iron's Spells 'n Spellbooks (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `irons_spellbooks:arcane_anvil` | `gscore:resonance_alloy` | Enclume arcanique : un alliage de Résonance dans la case vide. |
| `irons_spellbooks:diamond_spell_book` | `gscore:resonance_alloy` | Livre de sorts en diamant (rare) : un alliage de Résonance remplace un tissu magique. |
| `irons_spellbooks:netherite_spell_book` | `gscore:resonance_alloy` | Livre de sorts en netherite (rare) : un alliage de Résonance remplace un tissu magique. |

Écart au tableau : Le mod range les livres par matière : on a retenu les deux livres de sorts rares évidents (diamant et netherite).

## Apotheosis (ère 4-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `apotheosis:augmenting_table` | `gscore:resonance_alloy` | Table d'augmentation : un alliage de Résonance dans la case vide. |
| `apotheosis:reforging_table` | `gscore:resonance_alloy` | Table de reforge : un alliage de Résonance dans la case vide. |

Écart au tableau : Apotheosis 8.9 n'a plus de table d'enchantement propre (le module d'enchantement est un mod à part, absent du pack) : on verrouille les deux tables d'équipement les plus puissantes (augmentation et reforge).

## Sophisticated Storage, Sophisticated Backpacks et Functional Storage (ère 1-3)

| Machine | Composant | Ce qui change |
|---|---|---|
| `sophisticatedstorage:basic_to_diamond_tier_upgrade` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |
| `sophisticatedstorage:basic_to_gold_tier_upgrade` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |
| `sophisticatedstorage:copper_to_diamond_tier_upgrade` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |
| `sophisticatedstorage:copper_to_gold_tier_upgrade` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |
| `sophisticatedstorage:gold_to_diamond_tier_upgrade` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |
| `sophisticatedstorage:iron_to_diamond_tier_upgrade` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |
| `sophisticatedstorage:iron_to_gold_tier_upgrade` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |
| `sophisticatedbackpacks:diamond_backpack` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |
| `sophisticatedbackpacks:gold_backpack` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |
| `functionalstorage:diamond_upgrade` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |
| `functionalstorage:gold_upgrade` | `#c:ingots/steel` | Palier or ou diamant : un lingot d'acier remplace un ingrédient. |

Les paliers cuivre et fer restent au fer (ère 1 et 2). À partir du palier or, chaque amélioration exige en plus un lingot d'acier à la place d'un lingot d'or (ère 3). Les paliers netherite passent par un établi de forgeron sur le palier diamant et héritent donc du verrou.

## Waystones (ère 5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `waystones:warp_stone` | `gscore:decoded_fragment` | Pierre de distorsion : un fragment décodé remplace un éclat d'améthyste. Toutes les pierres de passage et pierres de partage la consomment. |

Écart au tableau : Les parchemins de téléportation et les plaques de distorsion passent par la poussière de distorsion, pas par la pierre : ils ne sont pas verrouillés par ce lot.

## Ajouts du 2026-12-02 (Botania, Undergarden, Scannable, RFTools Builder, Create Ore Excavation, Click Machine)

Fichiers : `recipes/mods/botania.js`, `undergarden.js`, `scannable.js`, `rftoolsbuilder.js`, `createoreexcavation.js`. Raisons et liste des mods refusés : `docs/etudes/ajout-mods-2026-12-02.md`.

| Machine | Composant | Ce qui change |
|---|---|---|
| `botania:orechid`, `botania:orechid_ignem` | `gscore:ionic_processor` | Un processeur ionique s'ajoute aux ingrédients de l'apothicaire (10 ingrédients). |
| `botania:bubbell` | `gscore:valve_circuit` | Un circuit à lampes s'ajoute aux ingrédients de l'apothicaire. |
| `botania:mana_fluxfield` | `gscore:ionic_processor` | Un processeur ionique remplace un livingrock d'angle. |
| `undergarden:catalyst` | `gscore:valve_circuit` | Un circuit à lampes remplace la pierre du bas. |
| `scannable:scanner` | `gscore:ionic_processor` | Un processeur ionique remplit la case vide entre les deux lingots de fer. |
| `rftoolsbuilder:builder` | `gscore:ionic_processor` | Un processeur ionique remplace la redstone du bas. |
| `createoreexcavation:drilling_machine` | `gscore:valve_circuit` | Un circuit à lampes remplace le déversoir au centre (fabrication mécanique, recette refaite en entier). |
| `clickmachine:click_machine` | `minecraft:chorus_flower` | Aucun changement : la fleur de chorus (End, ère 5) est le verrou ; `[GS-CHECK]` vérifie qu'elle reste dans la recette. |

Create Ore Excavation : les veines de diamant, diamant durci, émeraude, netherite et d'eau (et leurs recettes de forage et d'extraction) sont retirées par KubeJS ; les veines restantes sont finies (`config/createoreexcavation-server.toml`). `[GS-CHECK]` interdit désormais ces sorties par forage et l'eau par extraction.

## Ajouts de la seconde passe : Ender IO et Extreme Reactors

Les recettes ont été extraites des jars verrouillés avant leur réécriture. Les deux mods apportent des machines à fort impact ; leurs câbles, conduits et blocs décoratifs restent accessibles pour ne pas compliquer la logistique de base.

| Machine | Composant | Ce qui change |
|---|---|---|
| `enderio:sag_mill` | `gscore:valve_circuit` | Le broyeur Ender IO arrive avec l'industrie électrique de l'ère 2. |
| `enderio:alloy_smelter` | `gscore:organic_circuit` | Le four à alliages demande la Biosphère, avec la machine et le four d'origine conservés. |
| `enderio:soul_binder`, `enderio:powered_spawner` | `gscore:decoded_fragment` | Les machines qui manipulent les âmes et les fermes de créatures attendent l'Éveil. |
| `bigreactors:basic_reactorcontroller`, `bigreactors:basic_reactorfuelrod` | `gscore:magnetic_coil` | Le réacteur modulaire de base arrive à la Magnétosphère, quelle que soit sa filière uranium ou yellorium. |
| `bigreactors:reinforced_reactorcontroller` | `gscore:decoded_fragment` | Le réacteur renforcé reste après l'ouverture des Archives. |

`[GS-CHECK]` vérifie les sept sorties. Il couvre toutes les recettes alternatives uranium et yellorium, pas seulement la première recette chargée.

## Iron Furnaces : fours d'Ysora (ères 2, 4, 6)

Les fours de base du mod (cuivre, fer, or, diamant, émeraude, cristal, obsidienne, netherite) ne changent pas. Les trois paliers « modded » prévus pour All The Mods deviennent les fours d'Ysora (`recipes/mods/ironfurnaces.js`), avec leurs noms (`kubejs/assets/ironfurnaces/lang`) et leurs textures dans la couleur de leur matériau (`kubejs/assets/ironfurnaces/textures`, maquette A « Métal pur » choisie le 2026-12-03). Les recettes d'origine sont retirées.

| Four | Identifiant | Recette | Amélioration (au lieu du four) | Vitesse |
|---|---|---|---|---|
| Four en ysorite | `ironfurnaces:allthemodium_furnace` | 4 lingots d'ysorite, 4 circuits à valves, four en netherite | `#ironfurnaces:netherite_upgrade_crafting` | 5 ticks, 16 objets |
| Four de résonance | `ironfurnaces:vibranium_furnace` | 4 alliages de résonance, 4 bobines magnétiques, four en ysorite | lingot d'ysorite | 3 ticks, 32 objets |
| Four stellaire | `ironfurnaces:unobtainium_furnace` | 4 carters stellaires, 1 noyau de Synthèse, 3 fragments décodés, four de résonance | alliage de résonance | 1 tick, 64 objets |

GS-CHECK vérifie que chaque four et chaque amélioration exige la matière de son ère.


# Deuxième passage : couverture des mods (lot C2)

Un fichier par mod dans `server_scripts/recipes/mods/<mod>.js`, généré à partir des recettes lues dans les jars verrouillés (`build/cache/mods`). Chaque recette d'origine est retirée par identifiant puis recréée à l'identique avec un composant d'ère ; les identifiants deviennent `gscore:mods/<mod>/<ancien chemin>`. Les câbles, tuyaux, coffres, outils simples et la décoration ne changent pas.

## Mekanism Generators (ère 3-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `mekanismgenerators:solar_generator` | `gscore:organic_circuit` | Un circuit organique remplace un lingot de fer. Le solaire demande la biosphère. |
| `mekanismgenerators:advanced_solar_generator` | `gscore:ionic_processor` | Un processeur ionique remplace un lingot de fer (Magnétosphère). |
| `mekanismgenerators:bio_generator` | `gscore:organic_circuit` | Un circuit organique remplace un lingot de fer. |
| `mekanismgenerators:wind_generator` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `mekanismgenerators:heat_generator` | `gscore:valve_circuit` | Un circuit à lampes remplace un lingot de fer. |
| `mekanismgenerators:gas_burning_generator` | `gscore:ionic_processor` | Un processeur ionique remplace un lingot d'osmium. |
| `mekanismgenerators:turbine_valve` | `gscore:magnetic_coil` | Une bobine magnétique dans un coin vide : pas de turbine avant l'ère 4. |
| `mekanismgenerators:rotational_complex` | `gscore:magnetic_coil` | Une bobine magnétique remplace un lingot d'acier. |
| `mekanismgenerators:control_rod_assembly` | `gscore:magnetic_coil` | Une bobine magnétique remplace un lingot d'acier. |
| `mekanismgenerators:fission_fuel_assembly` | `gscore:magnetic_coil` | Une bobine magnétique remplace un lingot de plomb. |
| `mekanismgenerators:fusion_reactor_controller` | `gscore:decoded_fragment` | Un fragment décodé remplace un verre (Éveil). |
| `mekanismgenerators:fusion_reactor_port` | `gscore:decoded_fragment` | Un fragment décodé dans un coin vide. |
| `mekanismgenerators:laser_focus_matrix` | `gscore:decoded_fragment` | Un fragment décodé dans un coin vide. |

## MFFS (champs de force) (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `mffs:projector` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |
| `mffs:coercion_deriver` | `gscore:magnetic_coil` | Une bobine magnétique dans un coin vide. |
| `mffs:fortron_capacitor` | `gscore:magnetic_coil` | Une bobine magnétique remplace un lingot d'acier. |
| `mffs:biometric_identifier` | `gscore:ionic_processor` | Un processeur ionique remplace une matrice de focalisation. |
| `mffs:interdiction_matrix` | `gscore:ionic_processor` | Un processeur ionique remplace une matrice de focalisation. |
| `mffs:remote_controller` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |

Unification : mffs devient `minecraft:diamond`; mffs devient `minecraft:ender_pearl`.

## CC: Tweaked (ordinateurs) (ère 2-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `computercraft:computer_normal` | `gscore:valve_circuit` | Un circuit à lampes remplace une pierre (ère 2). |
| `computercraft:computer_advanced` | `gscore:organic_circuit` | Un circuit organique remplace un lingot d'or (ère 3). |
| `computercraft:wireless_modem_normal` | `gscore:organic_circuit` | Un circuit organique remplace une pierre. |
| `computercraft:wireless_modem_advanced` | `gscore:ionic_processor` | Un processeur ionique remplace un lingot d'or (ère 4). |

Unification : computercraft devient `minecraft:stone`.

## Advanced Peripherals (ère 3-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `advancedperipherals:me_bridge` | `gscore:ionic_processor` | Un processeur ionique remplace un bloc de Fluix : le réseau AE2 se pilote après la Magnétosphère. |
| `advancedperipherals:chunk_controller` | `gscore:magnetic_coil` | Une bobine magnétique remplace un lingot de fer (chargement de chunks). |
| `advancedperipherals:geo_scanner` | `gscore:ionic_processor` | Un processeur ionique remplace un bloc de redstone. |
| `advancedperipherals:inventory_manager` | `gscore:organic_circuit` | Un circuit organique remplace un lingot de fer. |
| `advancedperipherals:nbt_storage` | `gscore:organic_circuit` | Un circuit organique remplace un bloc de redstone. |
| `advancedperipherals:weak_automata_core` | `gscore:organic_circuit` | Un circuit organique remplace un bloc de redstone. |
| `advancedperipherals:ae_disk_cell_256m` | `gscore:decoded_fragment` | Un fragment décodé remplace de la poussière du ciel (Éveil). |

## Create Enchantment Industry (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `create_enchantment_industry:infuser` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `create_enchantment_industry:printer` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `create_enchantment_industry:gem_cutter` | `gscore:ionic_processor` | Un processeur ionique remplace un lingot de laiton. |
| `create_enchantment_industry:ender_woven_bag` | `gscore:ionic_processor` | Un processeur ionique remplace le cadre de laiton. |

## Compact Machines (ère 4-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `compactmachines:shrinking_module` | `gscore:ionic_processor` | Un processeur ionique remplace un bouton de pierre. |
| `compactmachines:enlarging_module` | `gscore:ionic_processor` | Un processeur ionique remplace un bouton de pierre. |
| `compactmachines:personal_shrinking_device` | `gscore:decoded_fragment` | Un fragment décodé remplace une pépite de fer (Éveil). |

## Integrated Dynamics, Tunnels, Crafting, Terminals, Scripting (ère 2-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `integrateddynamics:logic_programmer` | `gscore:valve_circuit` | Un circuit à lampes ajouté (ère 2). |
| `integrateddynamics:materializer` | `gscore:valve_circuit` | Un circuit à lampes remplace de la redstone. |
| `integrateddynamics:energy_battery` | `gscore:valve_circuit` | Un circuit à lampes remplace le bloc de redstone. |
| `integrateddynamics:mechanical_squeezer` | `gscore:valve_circuit` | Un circuit à lampes dans un coin vide. |
| `integrateddynamics:mechanical_drying_basin` | `gscore:valve_circuit` | Un circuit à lampes dans un coin vide. |
| `integrateddynamics:coal_generator` | `gscore:valve_circuit` | Un circuit à lampes ajouté. |
| `integrateddynamics:logic_director` | `gscore:organic_circuit` | Un circuit organique remplace un morceau de cristal (ère 3). |
| `integratedtunnels:part_interface_energy` | `gscore:valve_circuit` | Un circuit à lampes remplace un morceau de menril. |
| `integratedtunnels:part_exporter_world_block` | `gscore:organic_circuit` | Un circuit organique ajouté. |
| `integratedtunnels:part_importer_world_block` | `gscore:organic_circuit` | Un circuit organique ajouté. |
| `integratedtunnels:part_player_simulator` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |
| `integratedcrafting:part_interface_crafting` | `gscore:valve_circuit` | Un circuit à lampes remplace un lingot de fer. |
| `integratedterminals:part_terminal_storage` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `integratedterminals:part_terminal_crafting_job` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |
| `integratedterminals:terminal_storage_portable` | `gscore:ionic_processor` | Un processeur ionique ajouté sous le terminal. |
| `integratedscripting:part_terminal_scripting` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |
| `integratedscripting:scripting_drive` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |

## Iron Jetpacks (ère 3-5)

Les jetpacks sont des recettes dynamiques construites avec une bobine : on verrouille les bobines, donc le vol.

| Machine | Composant | Ce qui change |
|---|---|---|
| `ironjetpacks:basic_coil` | `gscore:organic_circuit` | Un circuit organique : pas de vol avant l'ère 3. |
| `ironjetpacks:advanced_coil` | `gscore:magnetic_coil` | Une bobine magnétique : jetpacks avancés à l'ère 4. |
| `ironjetpacks:elite_coil` | `gscore:resonance_alloy` | Un alliage de Résonance (ère 4). |
| `ironjetpacks:ultimate_coil` | `gscore:decoded_fragment` | Un fragment décodé (ère 5). |

## Mob Grinding Utils (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `mob_grinding_utils:entity_spawner` | `gscore:ionic_processor` | Un processeur ionique remplace un bloc de redstone. |
| `mob_grinding_utils:saw` | `gscore:valve_circuit` | Un circuit à lampes remplace un bloc de redstone. |
| `mob_grinding_utils:absorption_hopper` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `mob_grinding_utils:ender_inhibitor_on` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |

## Modular Routers (ère 2-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `modularrouters:modular_router` | `gscore:valve_circuit` | Un circuit à lampes remplace un lingot de fer. |
| `modularrouters:sender_module_2` | `gscore:organic_circuit` | Un circuit organique ajouté (téléportation d'objets). |
| `modularrouters:sender_module_3` | `gscore:ionic_processor` | Un processeur ionique ajouté (entre dimensions). |
| `modularrouters:puller_module_2` | `gscore:organic_circuit` | Un circuit organique ajouté. |
| `modularrouters:vacuum_module` | `gscore:valve_circuit` | Un circuit à lampes ajouté. |
| `modularrouters:player_module` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |

## XNet (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `xnet:controller` | `gscore:valve_circuit` | Un circuit à lampes remplace un lingot d'or. |
| `xnet:router` | `gscore:organic_circuit` | Un circuit organique remplace un lingot de fer. |
| `xnet:wireless_router` | `gscore:ionic_processor` | Un processeur ionique remplace une perle d'Ender. |
| `xnet:advanced_connector_blue` | `gscore:organic_circuit` | Un circuit organique ajouté à chaque connecteur avancé. |
| `xnet:connector_upgrade` | `gscore:organic_circuit` | Un circuit organique ajouté. |

## Wireless Chargers (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `wirelesschargers:basic_wireless_player_charger` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `wirelesschargers:basic_wireless_block_charger` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `wirelesschargers:advanced_wireless_player_charger` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |
| `wirelesschargers:advanced_wireless_block_charger` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |

## Entangled (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `entangled:block` | `gscore:magnetic_coil` | Une bobine magnétique remplace une perle d'Ender. |
| `entangled:item` | `gscore:magnetic_coil` | Une bobine magnétique dans un coin vide. |

## Utilitarian (ère 3)

| Machine | Composant | Ce qui change |
|---|---|---|
| `utilitarian:angel_block` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |

Le reste du mod (lampes, tampons, bois, sable) reste inchangé : objets de base ou décoration.

## Item Collectors (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `itemcollectors:basic_collector` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `itemcollectors:advanced_collector` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |

## Mekanistic Routers (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `mekanisticrouters:chemical_module_mk1` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `mekanisticrouters:chemical_upgrade` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `mekanisticrouters:chemical_module_mk2` | `gscore:ionic_processor` | Un processeur ionique ajouté. |
| `mekanisticrouters:chemical_refill_module` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |

## Mekanism More Machines (ère 4-6)

| Machine | Composant | Ce qui change |
|---|---|---|
| `mekmm:replicator` | `gscore:synthesis_core` | un noyau de Synthèse. Ère 6. |
| `mekmm:chemical_replicator` | `gscore:synthesis_core` | un noyau de Synthèse. |
| `mekmm:fluid_replicator` | `gscore:synthesis_core` | un noyau de Synthèse. |
| `mekmm:large_antiprotonic_nucleosynthesizer` | `gscore:synthesis_core` | un noyau de Synthèse. |
| `mekmm:large_wind_generator` | `gscore:ionic_processor` | un processeur ionique. |
| `mekmm:large_solar_neutron_activator` | `gscore:ionic_processor` | un processeur ionique. |
| `mekmm:large_heat_generator` | `gscore:magnetic_coil` | une bobine magnétique. |
| `mekmm:large_gas_burning_generator` | `gscore:magnetic_coil` | une bobine magnétique. |
| `mekmm:advanced_electrolysis_core` | `gscore:ionic_processor` | un processeur ionique. |
| `mekmm:wireless_transmission_station` | `gscore:ionic_processor` | un processeur ionique. |
| `mekmm:wireless_charging_station` | `gscore:organic_circuit` | un circuit organique. |
| `mekmm:planting_station` | `gscore:organic_circuit` | un circuit organique. |
| `mekmm:recycler` | `gscore:organic_circuit` | un circuit organique. |

## Mekanism Additions (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `mekanismadditions:walkie_talkie` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |

Plastique, panneaux lumineux, ballons : décoration et matériaux de base, inchangés.

## Ars Elemental (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `ars_elemental:fire_focus` | `gscore:magnetic_coil` | Une bobine magnétique sur un piédestal (un focus par élément). |
| `ars_elemental:fire_relay` | `gscore:organic_circuit` | Un circuit organique sur un piédestal (un relais par élément). |

## Ars Additions (ère 3-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `ars_additions:warp_index` | `gscore:decoded_fragment` | Un fragment décodé sur un piédestal (téléportation). |
| `ars_additions:source_spawner` | `gscore:ionic_processor` | Un processeur ionique sur un piédestal. |
| `ars_additions:undying_charm` | `gscore:resonance_alloy` | Un alliage de Résonance sur un piédestal. |
| `ars_additions:wayfinder` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |

## Nature's Aura (ère 3-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `naturesaura:chunk_loader` | `gscore:magnetic_coil` | Une bobine magnétique remplace un bloc d'obsidienne. |
| `naturesaura:rf_converter` | `gscore:ionic_processor` | Un processeur ionique remplace un bloc de redstone. |
| `naturesaura:time_changer` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |
| `naturesaura:weather_changer` | `gscore:ionic_processor` | Un processeur ionique remplace une brique infusée. |
| `naturesaura:animal_spawner` | `gscore:organic_circuit` | Un circuit organique remplace un lingot du ciel. |
| `naturesaura:ender_access` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `naturesaura:generator_limit_remover` | `gscore:ionic_processor` | Un processeur ionique remplace une pierre infusée. |
| `naturesaura:fortress_finder` | `gscore:magnetic_coil` | Une bobine magnétique dans un coin vide. |
| `naturesaura:outpost_finder` | `gscore:magnetic_coil` | Une bobine magnétique dans un coin vide. |
| `naturesaura:loot_finder` | `gscore:ionic_processor` | Un processeur ionique dans un coin vide. |
| `naturesaura:end_city_finder` | `gscore:decoded_fragment` | Un fragment décodé dans un coin vide. |
| `naturesaura:netherite_finder` | `gscore:decoded_fragment` | Un fragment décodé dans un coin vide. |
| `naturesaura:dimension_rail_nether` | `gscore:magnetic_coil` | Une bobine magnétique remplace de l'or corrompu. |
| `naturesaura:dimension_rail_end` | `gscore:decoded_fragment` | Un fragment décodé remplace un lingot du ciel. |

## Forbidden Arcanus (ère 4-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `forbidden_arcanus:dark_nether_star` | `gscore:decoded_fragment` | Un fragment décodé dans un coin vide. |
| `forbidden_arcanus:soul_extractor` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |
| `forbidden_arcanus:clibano_core` | `gscore:magnetic_coil` | Une bobine magnétique remplace une pierre sombre. |
| `forbidden_arcanus:arcane_dragon_egg` | `gscore:decoded_fragment` | Un fragment décodé dans un coin vide. |
| `forbidden_arcanus:magic_wand` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |

## Psi (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `psi:programmer` | `gscore:organic_circuit` | un circuit organique dans un coin vide. |
| `psi:cad_assembler` | `gscore:organic_circuit` | un circuit organique dans un coin vide. |
| `psi:spell_drive` | `gscore:organic_circuit` | un circuit organique ajouté. |
| `psi:cad_assembly_psimetal` | `gscore:ionic_processor` | un processeur ionique. |
| `psi:cad_core_overclocked` | `gscore:magnetic_coil` | une bobine magnétique. |
| `psi:cad_core_hyperclocked` | `gscore:resonance_alloy` | un alliage de Résonance. |
| `psi:exosuit_controller` | `gscore:ionic_processor` | un processeur ionique. |
| `psi:psimetal_exosuit_chestplate` | `gscore:magnetic_coil` | une bobine magnétique. |

## EvilCraft (ère 3-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `evilcraft:blood_infuser` | `gscore:organic_circuit` | Un circuit organique remplace un pavé. |
| `evilcraft:exalted_crafter` | `gscore:ionic_processor` | Un processeur ionique remplace un lingot de fer. |
| `evilcraft:blood_pearl_of_teleportation` | `gscore:decoded_fragment` | Un fragment décodé remplace une perle d'Ender (téléportation). |
| `evilcraft:kineticator` | `gscore:organic_circuit` | Un circuit organique dans un coin vide. |

## Reliquary (ère 3-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `reliquary:handgun` | `gscore:ionic_processor` | un processeur ionique. |
| `reliquary:ender_staff` | `gscore:decoded_fragment` | un fragment décodé. |
| `reliquary:ice_magus_rod` | `gscore:magnetic_coil` | une bobine magnétique. |
| `reliquary:harvest_rod` | `gscore:organic_circuit` | un circuit organique. |
| `reliquary:lantern_of_paranoia` | `gscore:organic_circuit` | un circuit organique. |
| `reliquary:glacial_staff` | `gscore:magnetic_coil` | Une bobine magnétique ajoutée. |
| `reliquary:alkahestry_altar` | `gscore:valve_circuit` | Un circuit à lampes ajouté. |

## Apothic Enchanting (ère 3-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `apothic_enchanting:apothic_enchanting_table` | `gscore:organic_circuit` | un circuit organique. |
| `apothic_enchanting:library` | `gscore:ionic_processor` | un processeur ionique. |
| `apothic_enchanting:draconic_endshelf` | `gscore:decoded_fragment` | un fragment décodé. |
| `apothic_enchanting:echoing_deepshelf` | `gscore:ionic_processor` | un processeur ionique. |
| `apothic_enchanting:blazing_hellshelf` | `gscore:magnetic_coil` | une bobine magnétique. |
| `apothic_enchanting:pearl_endshelf` | `gscore:organic_circuit` | un circuit organique. |

## Sophisticated Backpacks (ère 3-5)

Les paliers or et diamant sont dans storage.js ; ici les améliorations de pile (stockage de masse) et d'inception.

| Machine | Composant | Ce qui change |
|---|---|---|
| `sophisticatedbackpacks:stack_upgrade_tier_2` | `gscore:organic_circuit` | un circuit organique. |
| `sophisticatedbackpacks:stack_upgrade_tier_3` | `gscore:ionic_processor` | un processeur ionique. |
| `sophisticatedbackpacks:stack_upgrade_tier_4` | `gscore:resonance_alloy` | un alliage de Résonance. |
| `sophisticatedbackpacks:stack_upgrade_omega_tier` | `gscore:decoded_fragment` | un fragment décodé. |
| `sophisticatedbackpacks:inception_upgrade` | `gscore:ionic_processor` | un processeur ionique. |
| `sophisticatedbackpacks:everlasting_upgrade` | `gscore:organic_circuit` | un circuit organique. |

## Sophisticated Storage (ère 3-5)

Les paliers or et diamant sont dans storage.js ; ici le contrôleur et les améliorations de masse.

| Machine | Composant | Ce qui change |
|---|---|---|
| `sophisticatedstorage:controller` | `gscore:organic_circuit` | un circuit organique. |
| `sophisticatedstorage:storage_io` | `gscore:organic_circuit` | un circuit organique. |
| `sophisticatedstorage:stack_upgrade_tier_2` | `gscore:organic_circuit` | un circuit organique. |
| `sophisticatedstorage:stack_upgrade_tier_3` | `gscore:ionic_processor` | un processeur ionique. |
| `sophisticatedstorage:stack_upgrade_tier_4` | `gscore:resonance_alloy` | un alliage de Résonance. |
| `sophisticatedstorage:stack_upgrade_omega_tier` | `gscore:decoded_fragment` | un fragment décodé. |

## Functional Storage (ère 3-4)

Les paliers or et diamant sont dans storage.js ; ici le contrôleur, l'Ender et les compacteurs.

| Machine | Composant | Ce qui change |
|---|---|---|
| `functionalstorage:ender_drawer` | `gscore:ionic_processor` | un processeur ionique. |
| `functionalstorage:storage_controller` | `gscore:organic_circuit` | un circuit organique. |
| `functionalstorage:compacting_drawer` | `gscore:organic_circuit` | un circuit organique. |
| `functionalstorage:controller_extension` | `gscore:organic_circuit` | un circuit organique. |
| `functionalstorage:void_upgrade` | `gscore:valve_circuit` | un circuit à lampes. |
| `functionalstorage:water_generator_upgrade` | `gscore:pressure_cell` | une cellule de pression (l'eau reste rare à Ysora). |

## MEGA Cells (ère 4-6)

| Machine | Composant | Ce qui change |
|---|---|---|
| `megacells:cell_component_1m` | `gscore:ionic_processor` | un processeur ionique. |
| `megacells:cell_component_4m` | `gscore:magnetic_coil` | une bobine magnétique. |
| `megacells:cell_component_16m` | `gscore:resonance_alloy` | un alliage de Résonance. |
| `megacells:cell_component_64m` | `gscore:decoded_fragment` | un fragment décodé. |
| `megacells:cell_component_256m` | `gscore:synthesis_core` | un noyau de Synthèse. |

## Applied Mekanistics (ère 4-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `appmek:chemical_cell_housing` | `gscore:ionic_processor` | un processeur ionique. |
| `appmek:chemical_storage_cell_256k` | `gscore:decoded_fragment` | Un fragment décodé ajouté. |

## Advanced AE (ère 4-5)

L'alliage quantique est déjà verrouillé dans ae2_addons.js ; ici les cartes de vol et de confort.

| Machine | Composant | Ce qui change |
|---|---|---|
| `advanced_ae:flight_card` | `gscore:decoded_fragment` | un fragment décodé. |
| `advanced_ae:flight_drift_card` | `gscore:decoded_fragment` | un fragment décodé. |
| `advanced_ae:magnet_card` | `gscore:ionic_processor` | un processeur ionique. |
| `advanced_ae:regeneration_card` | `gscore:ionic_processor` | un processeur ionique. |
| `advanced_ae:recharging_card` | `gscore:ionic_processor` | un processeur ionique. |
| `advanced_ae:portable_workbench_card` | `gscore:magnetic_coil` | une bobine magnétique. |
| `advanced_ae:reaction_chamber` | `gscore:decoded_fragment` | un fragment décodé. |

## AE2 Additions (ère 4-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `ae2additions:me_wireless_transceiver` | `gscore:ionic_processor` | un processeur ionique. |

## ExtendedAE (ère 4-5)

Le cadre de machine est déjà verrouillé dans ae2_addons.js ; ici les machines et terminaux avancés.

| Machine | Composant | Ce qui change |
|---|---|---|
| `extendedae:crystal_assembler` | `gscore:magnetic_coil` | une bobine magnétique. |
| `extendedae:assembler_matrix_frame` | `gscore:magnetic_coil` | une bobine magnétique. |
| `extendedae:wireless_ex_pat` | `gscore:decoded_fragment` | un fragment décodé. |
| `extendedae:ingredient_buffer` | `gscore:ionic_processor` | un processeur ionique. |

## Applied Flux (ère 4-6)

| Machine | Composant | Ce qui change |
|---|---|---|
| `appflux:flux_accessor` | `gscore:ionic_processor` | un processeur ionique. |
| `appflux:core_16m` | `gscore:resonance_alloy` | un alliage de Résonance. |
| `appflux:core_256m` | `gscore:decoded_fragment` | un fragment décodé. |
| `appflux:induction_card` | `gscore:ionic_processor` | Un processeur ionique ajouté. |

## Ender Storage (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `enderstorage:ender_chest` | `gscore:magnetic_coil` | une bobine magnétique (stockage partagé à distance). |
| `enderstorage:ender_tank` | `gscore:magnetic_coil` | une bobine magnétique. |
| `enderstorage:ender_pouch` | `gscore:magnetic_coil` | une bobine magnétique. |

## LaserIO (ère 3-4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `laserio:laser_connector` | `gscore:organic_circuit` | un circuit organique. |
| `laserio:laser_connector_advanced` | `gscore:ionic_processor` | un processeur ionique. |
| `laserio:overclocker_card` | `gscore:ionic_processor` | un processeur ionique. |
| `laserio:overclocker_node` | `gscore:ionic_processor` | un processeur ionique. |
| `laserio:card_energy` | `gscore:valve_circuit` | un circuit à lampes. |

## Pipez (ère 3-5)

Les tuyaux restent libres ; seules les améliorations de débit sont verrouillées.

| Machine | Composant | Ce qui change |
|---|---|---|
| `pipez:improved_upgrade` | `gscore:organic_circuit` | un circuit organique. |
| `pipez:advanced_upgrade` | `gscore:ionic_processor` | un processeur ionique. |
| `pipez:ultimate_upgrade` | `gscore:resonance_alloy` | un alliage de Résonance. |

## Botany Pots Tiers (ère 4-5)

| Machine | Composant | Ce qui change |
|---|---|---|
| `botanypotstiers:elite_upgrade` | `gscore:ionic_processor` | un processeur ionique. |
| `botanypotstiers:mega_upgrade` | `gscore:decoded_fragment` | un fragment décodé. |

## Mystical Agradditions (ère 6)

Les graines de ressource de base ne changent pas (mysticalagriculture.js) ; ici les cruxes du palier insanium.

| Machine | Composant | Ce qui change |
|---|---|---|
| `mysticalagradditions:awakened_draconium_crux` | `gscore:synthesis_core` | un noyau de Synthèse. |
| `mysticalagradditions:dragon_egg_crux` | `gscore:synthesis_core` | un noyau de Synthèse. |
| `mysticalagradditions:gaia_spirit_crux` | `gscore:synthesis_core` | un noyau de Synthèse. |
| `mysticalagradditions:insanium_farmland` | `gscore:synthesis_core` | Un noyau de Synthèse ajouté. |

## Applied Cooking (ère 4)

| Machine | Composant | Ce qui change |
|---|---|---|
| `appliedcooking:kitchen_station` | `gscore:ionic_processor` | Un processeur ionique remplace un câble de verre Fluix. |

## Tempad (ère 5)

La téléportation vient après l'Éveil, comme les Waystones.

| Machine | Composant | Ce qui change |
|---|---|---|
| `tempad:tempad` | `gscore:decoded_fragment` | Un fragment décodé remplace un verre teinté (Éveil). |
| `tempad:time_twister` | `gscore:decoded_fragment` | Un fragment décodé dans un coin vide. |
| `tempad:player_teleport_upgrade` | `gscore:decoded_fragment` | Un fragment décodé remplace du varech séché. |
| `tempad:new_location_upgrade` | `gscore:decoded_fragment` | Un fragment décodé remplace du varech séché. |
| `tempad:chronon_battery` | `gscore:magnetic_coil` | Une bobine magnétique remplace un lingot de fer. |

## Gateways to Eternity (ère 3-5)

Les perles de portail ouvrent des assauts : les plus durs viennent plus tard.

## Explorer's Compass et Nature's Compass (ère 4-5)

Les deux boussoles trouvent des structures et des biomes : pas avant la Magnétosphère.

| Machine | Composant | Ce qui change |
|---|---|---|
| `explorerscompass:explorerscompass` | `gscore:decoded_fragment` | Un fragment décodé remplace une toile (structures repérées après l'Éveil). |
| `naturescompass:naturescompass` | `gscore:ionic_processor` | Un processeur ionique remplace un sapin (biomes repérés après la Magnétosphère). |

## Mods inchangés

| Mod | Pourquoi |
|---|---|
| Apothic Spawners | ses modificateurs sont des données (datapack), aucune recette d'objet utile ; le verrou vient de la fabrication des cages (Ender IO et Apotheosis). |
| Malum | ère 4 naturelle : ses objets exigent déjà des esprits du Manteau d'Ysora ; refaire les recettes d'infusion doublerait le verrou. |
| Click Machine | la fleur de chorus (le Vide, ère 5) reste le verrou ; contrôlé dans `progression_check.js`. |
| Farming for Blockheads | marché, engrais et nid de poule sont des objets de base de l'agriculture. |
| Relics | aucune recette : les reliques viennent du butin des structures (filtré ailleurs). |
| Artifacts | trois recettes de cuisson seulement ; les artefacts viennent du butin. |
| Cooking for Blockheads | décoration de cuisine : objets de base. |

