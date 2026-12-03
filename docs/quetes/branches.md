# Chapitres de branches : plan

Les chapitres d'Histoire (ères 0 à 6) donnent le fil. Les chapitres de branches approfondissent chaque domaine, avec des objectifs d'usine, des tutoriels et plusieurs chemins. Ils dépendent des quêtes d'Histoire au bon moment (ex. une branche Mekanism s'ouvre sur `biosphere:pluie`), et l'Histoire renvoie vers eux dans ses textes.

Cible : environ 375 quêtes de branches, pour environ 500 au total. Chiffres indicatifs : on préfère moins de quêtes, toutes utiles.

## Règles communes

- Chaque chapitre commence par une quête d'introduction (coche) qui dit à quoi sert le domaine dans l'histoire d'Ysora et ce qu'il débloque.
- Tutoriels : une quête par mécanique nouvelle (multibloc, réseau, rituel), avec le geste exact.
- Quêtes d'usine : elles demandent un débit ou une quantité qui force l'automatisation (ex. 1 000 lingots d'osmium, 10 000 mB de biocarburant, un réseau AE2 avec 64 types), jamais 64 objets fabriqués à la main sans raison.
- Plusieurs chemins : quand deux mods font la même chose (énergie, stockage), une quête « l'un ou l'autre » (dépendance `one`).
- Récompenses : utiles au palier suivant, modestes ; les grosses récompenses vont aux quêtes d'usine.
- Ids vérifiés dans les jars avant d'écrire.

## Groupe Technologie (`technologie`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `mecanique` | Create : rotation, vent, broyage, lavage, tapis, déployeurs, tamis mécanique d'Ex Deorum, assemblage séquentiel, trains et wagons pour les ressources | `atmosphere:andesite` | ~30 |
| `industrie` | Immersive Engineering (multiblocs, fils, excavatrice), PneumaticCraft (pression, raffinerie, circuits imprimés, drones) | `hydrosphere:annonce` | ~30 |
| `minerais` | traitement des minerais : tamis, broyeurs Create, Mekanism x2, x3, x4, x5 ; quêtes d'usine par métal | `hydrosphere:maille_fer` | ~25 |
| `energie` | Create Additions, générateurs IE, Mekanism (générateurs, fission, fusion), Powah, NuclearCraft, réacteur Draconic ; choix de chemin à chaque palier | `hydrosphere:courant` | ~30 |
| `stockage` | coffres et tiroirs, Pipez, LaserIO, AE2 (de la première cellule à l'autocraft quantique), Flux Networks | `atmosphere:exigences` | ~30 |
| `haute_technologie` | Oritech, Alchemistry, NuclearCraft avancé, Hostile Neural Networks, Draconic Evolution (fusion, armures, réacteur) | `magnetosphere:tempetes` | ~25 |

## Groupe Résonance (`resonance`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `source` | Ars Nouveau : carnet, source, glyphes, rituels, familiers, Ars Elemental, Ars Creo (lien avec Create) | `biosphere:livre` | ~25 |
| `esprits` | Occultism : craie, pentacles, esprits travailleurs, dimensions miniatures, invocations | `biosphere:echo` | ~20 |
| `ames_sorts` | Malum (âmes, autel, artefacts) et Iron's Spells (encres, livres, enclume arcanique, boss mages) | `magnetosphere:nether` | ~25 |

Fil narratif : les Échos des Architectes parlent dans ces chapitres. Chaque chapitre révèle un morceau de la chute des Architectes (le Silence).

## Groupe Vie (`vie`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `agriculture` | serres, Farmer's Delight, élevage (palier 3), Mystical Agriculture par palier, automatisation des récoltes (Industrial Foregoing, Create) | `naufrage:spiruline` | ~30 |

## Groupe Exploration (`exploration`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `ysora` | les biomes morts, la glace de régolithe, les météorites AE2, les zones terraformées, l'épave ; découvertes archéologiques | `naufrage:reveil` | ~15 |
| `espace` | Ad Astra : oxygène, combinaisons, lune, Mars, Vénus, Mercure, Glacio, matières de chaque astre (desh, ostrum, calorite) | `eveil:nasa` | ~25 |
| `portes` | Portes des Architectes, Sylve (progression des boss de la Twilight Forest), le Manteau, le Vide | `eveil:calme` | ~20 |

## Groupe Combat (`combat`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `equipement` | armes et armures par ère, Apotheosis (raretés, gemmes), Artifacts, Relics | `naufrage:fer` | ~20 |
| `gardiens` | boss de Cataclysm (préparation, butin, Fragments d'Architecte), Gateways (assauts des Dériveurs), épreuves de difficulté croissante | `magnetosphere:tempetes` | ~20 |

## Groupe Hélion (`helion`)

| Chapitre | Contenu | Ouvert par | Quêtes |
|---|---|---|---|
| `contrats` | le Consortium Hélion reprend contact (balise radio). Contrats répétables : livrer une production (lingots, plastique, circuits, nourriture) contre des Crédits Hélion. Paliers de réputation par nombre de contrats remplis. Boutique : quêtes à récompense « choix » qui échangent des crédits contre des objets de confort (jamais de composant d'ère). | `hydrosphere:courant` | ~25 |

Personnages qui donnent des objectifs : VESTA (Histoire), les Échos (Résonance), Hélion (contrats). Chacun a sa voix.

## Chapitres facultatifs des mods ajoutés (2026-12-03)

Chapitres de branches pour les mods ajoutés les 2 et 3 décembre. Tous sont facultatifs : chacun s'ouvre sur une quête facultative `ext_*` placée dans le chapitre d'ère où le mod se débloque (elle porte un lien vers l'introduction du chapitre). Pas de recette décrite : les textes disent le rôle de l'objet.

| Chapitre | Groupe | Contenu | Ouvert par | Quêtes |
|---|---|---|---|---|
| `create_extra` | technologie | Create Ore Excavation, Create Encased, Copycats+, Slice & Dice, Enchantment Industry | `atmosphere:deployeur` | 8 |
| `logistique` | technologie | XNet, Modular Routers, Entangled | `hydrosphere:circuit` | 7 |
| `enderio` | technologie | Ender IO : alliages, conduits, condensateurs, âmes | `biosphere:circuit_meka` | 9 |
| `fermes` | technologie | Mob Grinding Utils, Item Collectors | `biosphere:bio` | 6 |
| `stockage_plus` | technologie | Applied Flux, Expanded AE, AE Additions, ME Requester, Ender Storage | `magnetosphere:reseau` | 6 |
| `integrated` | technologie | Integrated Dynamics, Tunnels, Crafting, Scripting | `magnetosphere:circuits_av` | 7 |
| `ordinateurs` | technologie | CC: Tweaked, Advanced Peripherals, CC:C Bridge | `eveil:decode` | 7 |
| `reacteurs` | technologie | Extreme Reactors, Energy Meter | `eveil:orbe` | 6 |
| `botania` | resonance | Botania Revived : mana, manasteel, terrasteel | `biosphere:bio` | 8 |
| `arcanus` | resonance | Forbidden and Arcanus, Apothic Enchanting | `magnetosphere:arcane` | 6 |
| `psi` | resonance | Psi | `magnetosphere:alliage` | 5 |
| `sang` | resonance | EvilCraft, Reliquary Reincarnations | `magnetosphere:nether` | 6 |
| `ars_ext` | resonance | Ars Elemancy, Ars Additions, Ars Controle, glyphes en plus | `source:maitrise` | 5 |
| `cuisine` | vie | Cooking et Farming for Blockheads, Croptopia, Cultural Delights, Spice of Life | `agriculture:cuisine` | 7 |
| `botany` | vie | Botany Pots, paliers, Mystical Agradditions | `agriculture:serre` | 5 |
| `confort` | vie | Comforts, Trash Cans, Time in a Bottle, Iron Jetpacks, Compact Machines, Baubley Heart Canisters | `naufrage:four` | 7 |
| `undergarden` | exploration | The Undergarden | `hydrosphere:circuit` | 5 |
| `manteau` | exploration | Infernal Expansion | `magnetosphere:nether` | 4 |
| `explorateur` | exploration | Explorer's Compass, Nature's Compass, Scannable, Corail Tombstone, Tempad | `magnetosphere:tempetes` | 6 |

Quêtes de liaison (facultatives, une par chapitre ci-dessus) : `atmosphere:ext_create`, `hydrosphere:ext_logistique` et `ext_undergarden`, `biosphere:ext_enderio`, `ext_botania` et `ext_fermes`, `magnetosphere:ext_stockage`, `ext_integrated`, `ext_arcanus`, `ext_psi`, `ext_sang`, `ext_manteau` et `ext_explorateur`, `eveil:ext_ordinateurs` et `ext_reacteurs`, `agriculture:ext_cuisine` et `ext_botany`, `source:ext_extensions`.

Pas de chapitre propre : les mods de décoration (Macaw's, Rechiseled, Architect's Palette, Factory Blocks, XyCraft...), de performance et de client.
