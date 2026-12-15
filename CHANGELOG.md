# Journal des versions / Changelog

## 0.2.3-alpha (à venir)

Mod compagnon gscore 0.10.15. Minecraft 1.21.1, NeoForge 21.1.268. Retours des joueurs (issues #2, #3, #8 à #19).

### Nouveau
- **Page Équipement spatial** (#15) : un bouton dans l'inventaire ouvre une page avec les 4 pièces de la combinaison, 2 emplacements de bonbonnes d'oxygène, un aperçu du joueur et un afficheur (pièces portées, air restant, durée). Petite bonbonne (500 unités) et grande bonbonne (1500 unités), rechargées par clic droit sur le collecteur d'oxygène. Quand la combinaison est vide, les bonbonnes prennent le relais.
- **Succès « Respirations difficiles »** (#18) : nouvel onglet de 8 succès pour rire, dont 5 cachés : mourir asphyxié, couper un arbre malgré VESTA, sortir sans combinaison, mourir à deux pas du dôme, survivre de justesse, ouvrir les deux portes du sas...

### Amélioré
- **Plus de temps dehors** (#3) : la combinaison tient environ 20 minutes au lieu de 10, le souffle hors de l'air dure une minute au lieu de 20 secondes, et la suffocation monte moins vite. Le collecteur garde trois fois plus d'oxygène en réserve, l'alarme « oxygène bas » prévient plus tôt, et l'éclat stellaire tient environ six jours de jeu au lieu de trois.
  Sur un monde déjà créé, ces réglages restent ceux d'avant : supprimer `serverconfig/gscore-oxygen-server.toml` dans le dossier du monde pour prendre les nouveaux.
- **VESTA parle davantage** : un petit récit à chaque palier du Cœur de Genèse (Atmosphère à Synthèse), une présentation du Cœur quand on le pose, des explications sur le pylône de terraformation, la sortie du dôme, le tamis, l'eau, le collecteur et l'éclat stellaire.

- **Livre de quêtes au style Ragnamod VII** (#10) : tuiles collées les unes aux autres, grandes étapes en hexagones, liens courts, chaque chapitre centré. Les 17 chapitres qui existent dans Ragnamod VII reprennent la place de chaque quête. Poulets en anneaux autour d'une quête centrale. Fausses images de multiblocs retirées : la quête montre le vrai modèle de l'objet. Recettes écrites en lettres remplacées par des phrases ou par JEI. 21 quêtes ajoutées (pièces de fusée, équipement Ad Astra, Botania, générateurs mycéliens). Nouvelle quête « Qui est VESTA ? ». 57 chapitres, 2380 quêtes. Les quêtes déjà validées restent validées.
- **VESTA se présente** (#11) : au réveil, VESTA dit qui elle est et annonce elle-même que la Méridienne est détruite, puis donne le but : survivre jusqu'aux secours dans plusieurs années, terraformer Ysora, chercher des survivants quand l'oxygène le permet.
- **Alerte façon film** (#13) : les lampes et la lumière clignotent par éclairs francs au lieu de rougir peu à peu.
- **Sirènes de zone** (#17) : une sirène façon alerte bleue pour une fuite d'air, un klaxon façon alerte rouge quand il n'y a plus d'oxygène. Sons originaux.

### Corrigé
- **Meule de Create** (#8) : la pierre de régolithe pavée se cuit au four pour donner de la pierre de régolithe, qu'exige la meule. Indication ajoutée dans la quête et dans JEI.
- **Arbres du dôme** (#2) : VESTA prévient en entrant dans le dôme que le premier chêne nourrit le collecteur. Couper un arbre qui nourrit un collecteur d'oxygène est refusé une première fois, avec un avertissement ; frapper de nouveau dans les deux minutes le coupe quand même.
- **Titre de chapitre** (#9) : « Forbidden & Arcanus » affichait « Invalid formatting ». Le générateur refuse maintenant ce cas.
- **Teinte d'alerte gardée** (#12) : quitter le monde pendant une alerte ne laisse plus l'écran rouge ou jaune.
- **« Unnamed »** (#16) : les anciens chapitres retirés du pack ne restent plus dans le livre après une mise à jour.
- **Râle après la mort** (#19) : plus de son d'asphyxie ni d'alarme sur l'écran de mort.
- **L'air quitte la base** (#14) : au démarrage du dôme, le distributeur manquait d'énergie et d'oxygène prêt et coupait l'air quelques secondes. Le chêne perdait alors des feuilles, le collecteur ne suivait plus et le réservoir se vidait. Le dôme démarre maintenant plein, et les feuilles vues par un collecteur ne meurent plus si l'air se coupe un moment. En cas de vraie fuite, la position de la porte ouverte ou de la vitre cassée est donnée dans le chat avec la distance, et une colonne de fumée la marque.
  Sur un monde déjà créé, le dôme garde son démarrage d'avant, mais les feuilles protégées et l'indication de la fuite s'appliquent.

### English
- **New**: space equipment page (#15). A button in the inventory opens a page with the 4 suit pieces, 2 oxygen tank slots, a player preview and a readout (pieces worn, air left, time left). Small tank (500 units) and large tank (1500 units), refilled by right clicking the oxygen collector. Once the suit is empty, the tanks take over.
- **New**: "Breathing Difficulties" achievements tab (#18), 8 humorous achievements, 5 of them hidden (death by asphyxia, cutting a tree despite VESTA, going out without a suit, dying a few steps from the dome, airlock with both doors open...).
- **Improved**: more time outside (#3). The suit lasts about 20 minutes instead of 10, the breath reserve lasts one minute instead of 20 seconds and suffocation ramps up more slowly. The collector stores three times more oxygen, the low oxygen alarm warns earlier, the star shard lasts about six game days instead of three. VESTA speaks more: a short story at each stage of the Genesis Core, an introduction to the Core when placed, explanations about the terraforming pylon, leaving the dome, the sieve, water, the collector and the star shard.
- **Improved**: quest book in Ragnamod VII style (#10): tiles touching each other, hexagon milestones, short links, every chapter centered; the 17 chapters that exist in Ragnamod VII reuse each quest's place; chickens in rings; fake multiblock pictures removed; letter recipes replaced by sentences or JEI; 21 new quests and a "Who is VESTA?" quest (57 chapters, 2380 quests, completed quests stay completed). VESTA introduces herself on waking and announces that the Méridienne is destroyed, then gives the goal (#11). Film-like flashing alert (#13). Zone sirens: blue alert style for an air leak, red alert style when oxygen is gone, original sounds (#17).
- **Fixed**: chapter title with "&" showed "Invalid formatting" (#9). Alert tint no longer stays after leaving a world during an alert (#12). Old chapters removed from the pack no longer show as "Unnamed" (#16). No more choking sound or alarm on the death screen (#19).
- **Fixed**: air leaving the base (#14). The dome now starts with full tanks and enough energy, leaves seen by a collector no longer die when the air cuts out for a moment, and a real leak is located for the player (chat with distance, smoke column).
- **Fixed**: Create millstone (#8): smelt cobbled regolith stone to get the regolith stone it needs, hint added to the quest and JEI. Dome trees (#2): VESTA warns on entering the dome that the first oak feeds the collector; cutting a tree that feeds an oxygen collector is refused once with a warning, striking again within two minutes cuts it anyway.

## 0.2.2-alpha (2026-12-14)

Mod compagnon gscore 0.10.14. Minecraft 1.21.1, NeoForge 21.1.268. Livre de quêtes refait sur le modèle de Ragnamod VII (issue #7).

### Amélioré
- **Livre par mod** : un chapitre par mod (Create, Immersive Engineering, Mekanism, Botania, Ars Nouveau...) au lieu de chapitres par thème. Les petits mods sont rangés dans **Divers**. 57 chapitres, 2359 quêtes, rangés en 10 groupes.
- **Feuille de route** : une porte et un trophée par chapitre de mod, pour voir d'un coup d'œil ce qui est ouvert et ce qui est fini.
- **Placement en lignes** : quêtes rangées en colonnes et en lignes, sans croisement de liens. Cadres dessinés pour Ysora autour des multiblocs (Immersive Engineering, Mekanism) et des familles de quêtes.
- **Fonds dessinés** : panneaux titrés en français (Stockage, Fermes, Machines, Boss... dans Divers, AE2, Extensions, Graines, Races... dans les chapitres de mod), pentacle d'Occultism, bandes de Botania, petites structures isométriques dans les cadres des multiblocs.
- **Chapitres d'ère** façon Destination Moon : une grande ligne qui mène au jalon de fin d'ère, les branches au-dessus et au-dessous.
- **Alchimie** : une quête par élément chimique.
- **Textes** : titres et descriptions en français et en anglais pour toutes les quêtes. Récompenses pour toutes les quêtes.
- Les quêtes déjà validées restent validées : les identifiants n'ont pas changé.

### Corrigé
- Quêtes retirées pour des mods absents du pack (Tinkers' Construct, Immersive Petroleum).

### English
- **Improved**: quest book rebuilt after Ragnamod VII. One chapter per mod instead of themed chapters, small mods in **Miscellaneous**, 57 chapters and 2359 quests in 10 groups. New **Roadmap** chapter with a gate and a trophy per mod chapter. Quests laid out in rows and columns with no crossing links, frames drawn for Ysora around multiblocks and quest families. Drawn backgrounds: French titled panels, Occultism pentacle, Botania bands, small isometric structures in multiblock frames. Era chapters follow one long line to the era milestone, branches above and below. Alchemy has one quest per chemical element. French and English titles and descriptions and a reward for every quest. Completed quests stay completed (ids unchanged).
- **Fixed**: removed quests for mods not in the pack (Tinkers' Construct, Immersive Petroleum).

## 0.2.1-alpha (2026-12-13)

Mod compagnon gscore 0.10.14. Minecraft 1.21.1, NeoForge 21.1.268. Retours des premiers joueurs.

### Amélioré
- **Squat Grow** remplace Twerk Crop Growth : s'accroupir à côté d'une plante la fait pousser, avec des particules vertes et un son. Chaque plante à 3 blocs ou moins a une chance sur deux par accroupissement.
- **Ficelle** : de 2 à 5 ficelles par feuille infestée cassée à la crosse, au lieu d'une demie en moyenne. Ver à soie 1 fois sur 10 au lieu de 1 sur 100.
- **Laine sans mouton** : quête de la laine à partir de ficelle, moulin construit en cadres de voile ou voiles blanches.
- **Générateur à charbon** : 60 FE/t, pour moins de charbon brûlé par énergie produite.
- **Poudre d'os** : la spiruline et le tapis de spiruline vont au composteur.

### Corrigé
- Dôme de secours : le premier chêne est aligné sur les autres carrés d'herbe. Les machines d'oxygène sont deux blocs devant le mur. Nouveaux mondes seulement.

### English
- **Improved**: Squat Grow replaces Twerk Crop Growth (crouch next to a plant to grow it, with green particles and a sound; one in two chance per plant within 3 blocks). 2 to 5 strings per infested leaf broken with a crook; silkworm 1 in 10 instead of 1 in 100. Wool quest from string, windmill built with sail frames or white sails. Coal generator 60 FE/t. Spirulina and spirulina mat are compostable.
- **Fixed**: emergency dome, the first oak lines up with the other grass squares and the oxygen machines stand two blocks off the wall (new worlds only).

## 0.2.0-alpha (2026-12-12)

Mod compagnon gscore 0.10.13. Minecraft 1.21.1, NeoForge 21.1.268.

### Nouveau
- **Villages d'Ysora** : trois types de villages au plan aléatoire, troglodyte, grand dôme et galeries. De 6 à 17 villageois par village, et un coffre de rations dans la plus grande maison.
- **Colonies sous dôme** : dôme de verre avec sas, ferme et survivants. Elles remplacent sur Ysora les fermes, maisons et campements de Moog's Voyager Structures et trois structures de Mowzie's Mobs.
- **Alarme d'oxygène des bases** : fuite d'air, oxygène bas et oxygène épuisé, par zone de distributeur. Lampes d'alarme qui clignotent, pièce qui rougit, sirène et voix de VESTA en français et en anglais.
- **Écran d'oxygène** : nouveau bloc qui affiche l'état de l'air d'un dôme (recette en ère 1).
- **Intro du crash refaite** : le paquebot colonial la Méridienne, une épave grandeur nature en deux tronçons, un module de secours qui se détache en vol et se pose sur le dôme. Feux autour du réveil, intérieur du vaisseau aménagé (pièces fermées, chaises, portes).
- **MalisisDoors Reborn** : portes animées qui s'ouvrent à l'approche d'un joueur, avec 2 quêtes Confort.
- **Quêtes** : nouveaux chapitres Industrial Foregoing, Powah, Alchimie et Aura. Chapitres étoffés : Botania, Psi, Arcanus, Sang, Occultism, Ars Nouveau, Create, Immersive Engineering, PneumaticCraft, AE2, ordinateurs, réacteurs, Undergarden et cuisine.

### Amélioré
- **Dôme de secours** agrandi, avec des parcelles d'herbe pour planter et un nouvel éclairage (appliques bleues, ampoule rouge dans le sas).
- **Pierres d'Ysora** à la teinte du régolithe : pierre de régolithe (pavée, pilier), basalte, pierre noire, deepslate, andésite et tuf. Diorite et granite gardent leur style.
- **Combinaisons spatiales** : visière en verre fumé translucide sur les 3 combinaisons.
- **Départ plus sûr** : aucune structure à moins de 256 blocs du point de départ. Les villages restent autorisés à partir de 50 blocs.
- **Structures** : puits plus courts, escaliers en colimaçon praticables, lumières qui tiennent, métiers vanilla pour les villageois.
- **Nouvelles textures** : spiruline, barre nutritive, ration, blindage, verre de lanterne stellaire.

### Corrigé
- Villageois qui mouraient étouffés dans les villages et les postes des Veilleurs.
- Quêtes : objets absents du jeu retirés, 20 quêtes rattachées à la bonne ère, fond d'image des chapitres retiré (il défilait avec la carte).
- Twerk Crop Growth téléchargé depuis CurseForge.

### English
- **New**: three randomly laid out village types on Ysora (cliff dwellings, great dome, galleries) with 6 to 17 villagers and a ration chest each. Domed colonies with an airlock, a farm and survivors. Base oxygen alarm (air leak, low and depleted oxygen per distributor zone, flashing alarm lamps, red room tint, siren, VESTA voice in French and English). New Oxygen Screen block. Reworked crash intro (the colonial liner Meridienne, a full scale wreck in two sections, an escape pod that lands on the dome, furnished ship interior). MalisisDoors Reborn proximity doors with 2 Comfort quests. New quest chapters (Industrial Foregoing, Powah, Alchemy, Aura) and expanded chapters for many mods.
- **Improved**: larger emergency dome with grass plots and new lighting. Ysora stones tinted to match the regolith (diorite and granite unchanged). Smoked translucent visor on all 3 space suits. No structures within 256 blocks of spawn, except villages from 50 blocks. Shorter shafts, climbable spiral stairs, lasting lights, vanilla villager jobs. New textures.
- **Fixed**: villagers suffocating in villages and Watchers' outposts. Missing quest items removed, 20 quests moved to the right era, chapter background removed. Twerk Crop Growth now from CurseForge.

## 0.1.0-alpha (2026-12-04)

Première version de test, non publiée. Mod compagnon gscore 0.10.1. Histoire complète, du réveil dans l'épave au boss final.

First test build, not released. Companion mod gscore 0.10.1. Full story, from waking up in the wreck to the final boss.
