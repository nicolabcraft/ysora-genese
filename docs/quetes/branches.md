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
