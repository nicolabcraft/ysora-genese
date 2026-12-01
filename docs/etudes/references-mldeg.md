# Études de référence : Ragnamod VII, StoneBlock 4, poulets, performance, skyblock

Étude lecture seule pour *Galactic Science : Genèse* (Minecraft 1.21.1, NeoForge 21.1.x). Toutes les valeurs de la section 1 sont mesurées par script sur les fichiers SNBT réels (analyseur dans `F:\dev-tmp\galactic\etude\`, non versionné). Sources :

| Source | Version | Contenu lu |
|---|---|---|
| Ragnamod VII (MLDEG) | 7.2.1, **Minecraft 1.18.2, Forge 40.3.11**, 321 mods | dépôt cloné : `config/ftbquests`, `kubejs`, `config` |
| Ragnamod VII In the Sky | même base 1.18.2 | dépôt cloné |
| FTB StoneBlock 4 | 1.24.2, **1.21.1, NeoForge 21.1.262**, 418 fichiers de mods | manifeste et `overrides` (quêtes, lang, tables, configs) |
| Modern Chickens | 2.6.1 (17 août 2026), MIT | page Modrinth, doc GitHub, jar lu sans exécution |
| Roost Ultimate | 4.2.3b | page Modrinth, doc GitBook |

Attention : Ragnamod VII est en 1.18.2. Ses fichiers sont un modèle de **style et de structure**, pas un format réutilisable tel quel (SNBT 1.18 : textes dans le chapitre, items en `tag:`). StoneBlock 4 est en 1.21.1 comme nous : ses textes sont dans `lang/en_us.snbt`, exactement comme notre générateur.

---

## 1. Style des quêtes

### 1.1 Chiffres mesurés

| Mesure | Ragnamod VII | StoneBlock 4 | Notre livre (FR) |
|---|---:|---:|---:|
| Chapitres | 33 | 22 | 24 |
| Quêtes | 1 998 | 942 | 541 |
| Quêtes par chapitre (moyenne) | 60,5 | 42,8 | 22,5 |
| Quêtes sans description | 205 (10,3 %) | 140 (14,9 %) | 0 |
| Description : caractères moyens (couleurs `&x` retirées) | 137,7 (médiane 89) | 350,4 (médiane 275) | 343,5 (médiane 343) |
| Description : mots moyens | 22,7 | 59,3 | 59,4 |
| Description : lignes non vides | 1,66 | 3,23 | 2,09 |
| Tâches par quête | 1,35 | 1,71 | 1,41 |
| Récompenses par quête | 0,99 | 1,51 | 1,36 |
| Quêtes avec au moins une récompense | 1 932 (96,7 %) | 929 (98,6 %) | 541 (100 %) |
| Dépendances par quête (moyenne) | 2,52 | 0,91 (284 quêtes sans dépendance, 30 %) | 1,33 |
| Groupes de chapitres | 0 | 3 (+ chapitres hors groupe) | 7 |
| Tables de récompenses | 2 (5 et 2 entrées) | 31 (515 entrées, 16,6 en moyenne, `loot_size` 1) | 0 |

Notre livre est déjà au niveau de StoneBlock 4 pour la longueur des textes. Il est en dessous pour la variété (types de tâches et de récompenses, tables, formes, images) et pour la densité (22 quêtes par chapitre contre 43 et 60).

### 1.2 Types de tâches (part des tâches)

| Type | Ragnamod VII (2 704) | StoneBlock 4 (1 611) | Nous (765) |
|---|---:|---:|---:|
| item | 2 569 (95,0 %) | 1 306 (81,1 %) | 611 (79,9 %) |
| checkmark | 114 (4,2 %) | 88 (5,5 %) | 67 (8,8 %) |
| gamestage | 0 | 91 (5,6 %) | 3 (stage) |
| structure | 0 | 54 (3,4 %) | 5 |
| kill | 11 (0,4 %) | 29 (1,8 %) | 25 (3,3 %) |
| location | 0 | 16 (1,0 %) | 0 |
| observation | 1 | 14 (0,9 %) | 1 |
| dimension | 9 (0,3 %) | 0 | 12 |
| stat | 0 | 6 | 0 |
| biome | 0 | 3 | 7 |
| fluid | 0 | 2 | 0 |
| advancement | 0 | 2 | 31 (4,1 %) |
| forge_energy | 0 | 0 | 3 |

Lecture : Ragnamod est un livre « fabrique l'objet » (95 % d'items). StoneBlock 4 mêle 19 % de tâches non-item (étapes de jeu, structures, lieux, observations) pour guider le récit. Les tâches `item` fréquentes de StoneBlock 4 sont des filtres : 215 utilisent `ftbfiltersystem:smart_filter` (un item « n'importe quel bois », « n'importe quel minerai »). Chez Ragnamod, 25 utilisent `itemfilters:tag`. Notre pack a déjà `ftb-filter-system` (mods.lock.json).

### 1.3 Récompenses

| Type | Ragnamod VII (1 983) | StoneBlock 4 (1 421) | Nous (734) |
|---|---:|---:|---:|
| item | 1 980 (99,8 %) ; moyenne 3,4 par stack, médiane 1 | 209 (14,7 %) ; moyenne 1 | 299 (40,7 %) ; moyenne 7,3 |
| currency (monnaie du pack) | 0 | 794 (55,9 %), valeurs 1 à 25 | 0 |
| gamestage (invisible, déblocage) | 0 | 248 (17,5 %) | 0 (stage dispo côté générateur) |
| command | 0 | 66 (4,6 %) | 14 (1,9 %) |
| loot (table pondérée) | 0 | 30 (2,1 %) + 9 `all_table` (0,6 %) | 0 |
| toast | 0 | 21 (1,5 %) | 0 |
| custom | 0 | 21 (1,5 %) | 0 |
| xp / xp_levels | 1 | 20 | 261 / 160 (57 %) |
| choice / random | 2 | 2 | 0 |

Points clés :
- Ragnamod donne **presque toujours un objet** (souvent lié à la quête : la quête du Catcher rend 64 oeufs, celle du lanceur rend les 9 plateformes). Pas de table, pas de caisse. Un objet utile par quête, 1 en médiane.
- StoneBlock 4 sépare trois couches : une monnaie de progression (55,9 % des récompenses, achète dans un marchand), des déblocages invisibles (`gamestage`, 17,5 %), et seulement 14,7 % d'objets. Les gros paliers donnent une combinaison : `currency 25 + loot + command + gamestage`.
- Les tables de StoneBlock 4 sont des loot crates : `loot_size: 1`, 3 à 49 entrées pondérées (poids 60 à 100), objets enchantés ou rechargés.
- Notre livre donne beaucoup d'XP (57 % des récompenses) mais très peu d'objets variés et aucune table.

### 1.4 Formes, tailles, structure

| Mesure | Ragnamod VII | StoneBlock 4 | Nous |
|---|---|---|---|
| Formes (quêtes avec forme explicite) | square 1 509 (75,5 %), circle 277, diamond 41, gear 40, octagon 30, hexagon 25, rsquare 9, pentagon 6, heart 1 | square 324, diamond 161, hexagon 133, rsquare 97, gear 56, octagon 16, none 12 ; 142 sans forme explicite (défaut du livre : `circle`) | défaut 407, hexagon 122, gear 12 |
| Tailles | 1,0 : 1 760 (88 %) ; 0,5 : 145 ; 2,0 : 61 ; 1,5 : 28 ; 3,0 : 1 ; 5,0 : 1 | 1,0 : 785 (83 %) ; 1,5 : 83 ; 2,0 : 29 ; 0,75 : 28 ; 1,25 : 8 ; 3,0 : 8 | 1 : 407 ; 1,5 : 93 ; 2 : 40 ; 2,5 : 1 |
| Quêtes optionnelles | 0 | 299 (31,7 %) | 9 (1,7 %) |
| Quêtes répétables (`can_repeat`) | 0 | 115 (12,2 %) | 22 (4,1 %) |
| `hide_until_deps_complete` | 0 | 73 (7,8 %) | 0 |
| Sous-titre de quête | 21 (1,1 %) | présent dans les lang | 236 (43,6 %) |
| Icône personnalisée | 243 | 585 (62 %) | non mesuré |
| Images de fond (chapitres) | 64 en tout, 24 dans Avaritia | 278 en tout, 34 à 44 par gros chapitre | 0 |
| Images dans les descriptions (`{image:...}`) | 253 quêtes (12,7 %), surtout portraits de poulets | 15 | 0 |
| Pages (`{@pagebreak}`) | 0 | 93 descriptions (11,6 %) | 0 |
| Texte cliquable ou info-bulle (`clickEvent`, `hoverEvent`) | 87 | 123 | 0 |
| Couleurs `&` dans les textes | 26 (1,5 %) | 768 (95,8 % des descriptions) | oui |

Rôle des formes chez StoneBlock 4 : `gear` pour les quêtes-machines clés, `hexagon` pour les jalons de chapitre, `diamond` pour les optionnelles (161 diamonds contre 299 optionnelles), `rsquare` pour les conseils et le contenu du Wiki, `none` pour les points invisibles servant d'ancre. Chez Ragnamod, la forme sert surtout à distinguer le nom de chapitre (`gear`, taille 2) du reste.

### 1.5 Chapitre d'accueil et progression centrale

**Ragnamod VII.** `welcome` : 7 quêtes, toutes checkmark, 1 seule récompense réelle (le livre, puis une shulker de remerciement). Elles expliquent équipe, FTB Chunks, joueurs factices, farm passif pour singularités. `progression` : 58 quêtes dont l'essentiel est « Unlock the X page » : un checkmark par chapitre-mod. Les chapitres de mods sont verrouillés derrière ce hub. C'est un **menu**, pas un récit. Le chapitre `get_back_to_earth` (30 quêtes, 2e dans l'ordre) est le fil d'objectif (fusée, Twilight, Undergarden).

**StoneBlock 4.** `welcome` : 4 quêtes (histoire, commandes `/home /back /spawn`, signaler un bug avec lien Discord et GitHub, équipes). `getting_started` : 38 quêtes en chaîne, ancre invisible (`shape: none`, taille 2) qui vérifie l'étape « parler à l'Écho » (tâche `location` + `gamestage`). Puis **6 chapitres de palier** (Tier 1 Foundation 30 quêtes, Tier 2 Horizon 22, Tier 3 Solaris 39, Tier 4 Oblivion 31, Tier 5 Hyperion 32, Tier 6 Ascension 18) qui forment la progression centrale (World Engine). Chaque chapitre de palier a 12 images de fond. Les chapitres de mods (Mekanism, Oritech, Draconic) sont dans un groupe « technologie » séparé et reçoivent aussi des `gamestage`.

Équivalent chez nous : nos 24 chapitres suivent déjà les ères (naufrage, atmosphère, hydrosphère, biosphère, magnétosphère, éveil, synthèse), ce qui est le modèle StoneBlock 4 (progression centrale par paliers) et non le modèle Ragnamod (menu).

### 1.6 Cinq quêtes exemplaires de chaque pack

**Ragnamod VII**

1. *Chicken Catcher* (chapitre poulets, forme `octagon`, taille 3, ouvre le chapitre) : « The Chicken Catcher is the tool to transform a chicken into their item forms. This doesn't work with vanilla chicken. » Tâche : le Catcher. Récompense : 64 oeufs. Court, une règle claire, récompense en rapport.
2. *Blue Chicken* (modèle répété 16 fois pour les poulets de teinture) : « To get a blue chicken, craft a blue egg and throw it on the ground. You have the same chance as a vanilla egg of having a chicken. » Tâches : l'oeuf OU le poulet capturé. Récompense : 32 teinture bleue + bonus aléatoire jusqu'à 32 (`random_bonus`).
3. *Blast Furnace* (Get Back To Earth) : explique un multibloc 3x3x3 en 3 lignes, tâche 27 briques, récompense 64 charbon de bois (la matière du prochain pas).
4. *Naga Fight* : « You need to beat the Naga to get some Naga Scales. » Tâches : trophée + écailles. Récompense : une rapière (équipement utile en combat).
5. *Launch Pad* (Beyond Earth) : « Rocket Launch Pad is mandatory to go on space! Make a 3x3 square on the floor with it, then put your rocket on it. » Tâche : 9 plateformes. Récompense : 9 plateformes (le coût est rendu).

**StoneBlock 4**

1. *A Mysterious Path...* (première quête, `shape: none`, taille 2) : « Welcome to the Archive of Guidance. Speak with the Echo to begin your journey... Note: if you're playing with friends, complete this quest first and reach your home base before inviting others. » Tâches : `location` et `gamestage`. Récompenses : 1 monnaie + déblocage invisible.
2. *Hard As A Rock* : « No dirt... no trees... no tools... But you've still got your fists. Break some Stone to get Pebbles. Note: this must be done with an empty hand! » Tâches : galets, établi. Récompenses : 1 monnaie + 4 galets.
3. *Bring Me To Life* (tâche `observation`) : créer une pièce sombre pour qu'un villageois zombie apparaisse, avec la mise en garde sur la distance à la source de soins. Récompense : 5 monnaie. Montre l'observation comme preuve d'un geste sans objet à fabriquer.
4. *A Token of the Mindless* (taille 1,5, forme `gear`) : tâche objet, puis la récompense la plus riche vue : 25 monnaie + `loot` (table) + `command` (`/ftbunearthed setlevel @s 3`) + `gamestage` (étape suivante de l'histoire). Une quête = un déblocage mécanique complet.
5. *Brushing In The Dirt* (`diamond`, **optionnelle**) : alternative à la quête principale (pinceau au lieu de crochet), 2 monnaie, 16 farines d'os. Illustre la branche optionnelle sans pénalité.

### 1.7 Règles à appliquer à notre livre

Format : quand le générateur le permet déjà (`tools/quests.py`), la règle le dit. Sinon, ce qu'il faut ajouter est donné entre crochets.

1. **Une quête = une action en jeu et un résultat concret.** Écrire d'abord l'action (« fabriquez X »), puis le pourquoi en une phrase, puis l'astuce de jeu. Ragnamod tient avec 23 mots, StoneBlock 4 avec 59. Notre longueur actuelle (59 mots) est la bonne. Garder 2 à 4 lignes non vides.
2. **Dépendances faibles, parallélisme.** StoneBlock 4 a 30 % de quêtes sans dépendance et 0,91 en moyenne. Nous avons 1 quête sans dépendance sur 541 : le joueur n'a aucun choix. Viser 10 à 15 % de quêtes ouvertes par chapitre et une moyenne proche de 1,0 (3 branches parallèles par palier).
3. **Chapitre de palier = colonne vertébrale.** Garder un chapitre par ère (déjà fait), et lui ajouter une quête-jalon `hexagon` taille 2 qui ouvre le palier et une quête `gear` pour le multibloc majeur. Les chapitres de mods deviennent des branches libres.
4. **Quêtes optionnelles visibles.** Passer de 1,7 % à 20 à 30 % : `optional: true` sur les variantes (« autre façon de... »), formes `diamond` [ajouter `shape: diamond` à une convention et le documenter ; le générateur accepte déjà `shape` et `optional`].
5. **Pagebreak pour les longues explications.** Utiliser `{@pagebreak}` quand une description dépasse 5 lignes (StoneBlock 4 : 11,6 % des descriptions). C'est une simple chaîne dans une ligne de description : à vérifier que `_text` du générateur ne la rejette pas.
6. **Chaque quête récompense, mais pas toujours en XP.** Remplacer la moitié des 421 récompenses d'XP par un objet utile lié à la quête suivante (Ragnamod : charbon pour le haut-fourneau, plateformes rendues, rapière après le boss). Règle : récompense = ce dont on aura besoin dans les 2 quêtes qui suivent.
7. **Tables de récompenses pour les jalons.** Ajouter de 8 à 12 tables pondérées (caisses d'ère : atmosphère, hydrosphère, biosphère...) de 8 à 25 entrées, `loot_size: 1`, appelées par `type: loot` ou `choice` sur les quêtes `gear`/`hexagon`. [Le générateur supporte déjà `loot`, `choice`, `random` et la clé `reward_tables` du livre (`TABLE_KEYS`, `TABLE_REWARD_KEYS`) mais notre livre n'en a aucune : il suffit d'en écrire. Manque : `all_table`, et pas de clé `title` par entrée.]
8. **Monnaie de progression : le Crédit Hélion.** StoneBlock 4 distribue une monnaie dans 55,9 % de ses récompenses. Nous avons déjà `galactic:helion_credit` et les Contrats Hélion. Donner 1 à 5 crédits par quête, 25 par jalon. [Le générateur n'a pas de type `currency` : le faire passer par un `item` `galactic:helion_credit` (déjà possible) évite tout ajout.]
9. **Récompenses de déblocage invisibles.** Utiliser `type: stage` en récompense (supporté) pour ouvrir des recettes KubeJS et des chapitres, avec `auto: invisible` (supporté). Le mod ne doit pas écrire « vous débloquez » dans la quête : le texte l'explique.
10. **Tâches non-item à 15 à 20 %.** Aujourd'hui 20 % d'item hors objets (checkmark 8,8 %, advancement 4,1 %, kill 3,3 %...). Ajouter `location` (supporté), `structure` (supporté), `observation` (supporté mais 1 seule utilisée : l'employer pour « voir un orage solaire », « laisser pleuvoir »), `stat`, `biome`.
11. **Tâches filtre.** Utiliser des filtres plutôt que des items précis quand n'importe quel bois ou minerai convient (215 smart_filter chez StoneBlock 4). [Ajouter au générateur un type `tag` : tâche item avec `components` `ftbfiltersystem:filter` ou une tâche `item` dont l'item est `ftbfiltersystem:smart_filter` avec composant `filter: "tag(c:ores)"`. Syntaxe exacte à confirmer dans une session Studio du jeu.]
12. **Quêtes répétables pour les consommables.** StoneBlock 4 : 12,2 % `can_repeat`. Nous avons déjà `repeatable` sur 22 quêtes : l'étendre aux quêtes de production (rations, crédits, fragments) avec une petite récompense.
13. **Images de fond et illustrations.** 278 images chez StoneBlock 4, 64 chez Ragnamod. [Ajouter au générateur une clé de chapitre `images:` (liste de {image, x, y, width, height, rotation, order, alpha, dependency}) et `default_quest_shape`.] Utiliser les images pour : titre d'ère, schéma d'un multibloc, portrait de VESTA. Placer les images dans `pack/overrides/kubejs/assets/ftbquests/textures/` (chemin Ragnamod).
14. **Aucune quête vide.** Ragnamod a 10 % de quêtes sans description, StoneBlock 4 15 % : à éviter. Nous sommes à 0. Garder : une quête sans texte est une quête où le joueur ne comprend pas pourquoi.
15. **Quêtes « conseil » séparées.** Reprendre le chapitre « Useful Items & Tips » (24 quêtes `rsquare`) et « Welcome » (4 quêtes) : commandes (`/home`, `/spawn`, équipe), signaler un bug avec lien. [Pour le lien cliquable : le texte doit supporter un segment JSON `{"text":..., "clickEvent":...}` (123 cas chez StoneBlock 4). Probablement pas supporté par `_text`.]
16. **Avertir avant le danger.** StoneBlock 4 met un « Note: » en jaune avant chaque piège (équipe, pièce sombre). Notre ton VESTA permet « Attention : ... » en `&e`.
17. **Taille et forme = hiérarchie.** `size 2` + `hexagon` ou `gear` pour les jalons, `size 1` le reste, `size 0,75` pour les quêtes secondaires. Ne pas dépasser 10 % de quêtes hors taille 1.
18. **Sous-titre = rappel d'objectif.** Nous le faisons déjà (43,6 % des quêtes, 21 chez Ragnamod). Continuer : une demi-ligne qui dit quoi faire.
19. **Quêtes à effet unique par `command`.** StoneBlock 4 utilise 66 commandes pour octroyer des états. Nous en avons 14 : OK pour donner un niveau de réputation, un stage ou un item NBT.
20. **Placer un point d'ancre invisible** en début de chapitre (`shape: none`) pour y vérifier une `location` ou un `stage`. [Le générateur n'accepte pas `shape: none` ni `hide_until_deps_complete`, `invisible`, `min_width`, `icon_scale`, `ignore_reward_blocking` : à ajouter à `QUEST_KEYS`.]

Récapitulatif des **ajouts utiles à `tools/quests.py`** :
- Quête : `hide_until_deps_complete`, `invisible`, `min_width`, `icon_scale`, `shape: none`.
- Chapitre : `images`, `default_quest_shape`, `default_min_width`, `progression_mode`, `hide_quest_details_until_startable`.
- Récompenses : `toast`, `all_table`, et un `weight` visible par entrée de table (déjà là).
- Tâche : un type `tag` ou `filter` pour les filtres.
- Texte : segments JSON avec `clickEvent`/`hoverEvent` et `{image:...}` (à vérifier).

---

## 2. Poulets à ressources

### 2.1 Comment Ragnamod VII les utilise

- **Mod** : « CreeperHost Presents Chickens » (1.18.2). Objets `chickens:catcher`, `roost`, `breeder`, `chicken_item`, `colored_egg`, `chicken_shell`, `chicken_skin`, `soul_chicken`.
- **`config/chickens/chickens.json`** : **178 poulets**, tous `is_enabled: true`, tous `spawn_type: NONE`, **tous `lay_coefficient: 1.0`, aucun parent** (`parent_1` et `parent_2` vides). Il n'y a donc pas d'arbre d'élevage : les poulets ne s'obtiennent pas en croisant. 16 poulets de teinture, 8 poulets de ressources vanille, ~60 poulets de métaux de mods (Thermal, Tinkers, Create, Mekanism, Powah, Botania, Draconic, Avaritia...), quelques poulets-clin d'oeil (contributeurs) qui pondent de la nourriture (Croptopia, Farmer's Delight).
- **Obtention** : 16 poulets de couleur par `colored_egg` jeté au sol. Les 158 autres par **invocation** (KubeJS `server_scripts/chickens/summon.js`, 243 lignes, 158 appels `summonChicken(item, bloc, nom)` + 4 recettes spéciales) : recette `spirit:soul_transmutation` (mod Spirit) sur un poulet ou une abeille, avec une `chicken_shell` + 6 lingots + 1 bloc de la ressource. Une version `custommachinery` (machine `soul_pedestal`) fait la même chose sans entité (poulet d'âme en entrée, poulet capturé en sortie).
- **`chicken_shell`** : fabriquée au Hephaestus Forge (Forbidden Arcanus), recette `data/forbidden_arcanus/hephaestus_forge/rituals/chicken_shell.json` : 6 ingrédients de 6 mods (phoenix down, essence de borer, expérience Create, spinelle, essence Ars, étincelle Botania) + `chickens:chicken_skin`, essences aureal 200, expérience 200, âmes 1. Le poulet se paie donc **cher au départ** et il faut déjà un lingot de la ressource.
- **Recettes KubeJS** (`kubejs/data/chickens/recipes/`) : Roost = 5 planches Blue Skies (`frostbright_planks`) + 3 balles de foin ; Breeder = planches `cherry_planks` + graines + foin ; Catcher = tête de poulet + baguette de divination Occultism. Ils ont été déplacés derrière les mods d'exploration (Blue Skies).
- **Chapitre `chickens.snbt`** : 178 quêtes (190 dans la version skyblock), ordre 6 sur 33, placé après Create et Ars Nouveau. 171 tâches « poulet capturé ». Structure : Catcher (octagon taille 3) puis Roost/Breeder, puis 16 quêtes de teinture (oeuf ou poulet, récompense 32 teintures + bonus aléatoire), puis une quête par poulet avec une **image** du poulet (`{image:ftbquests:textures/chickens/rm7_chicken_*.png width:150 height:100 align:1}`) et en récompense **le bloc de la ressource** (`tinkers_reforged:*_block`, `compressium`, etc.).
- **Place dans la progression** : chapitre ouvert par le hub « Unlock the Chickens page », en début de pack (6e dans l'ordre). Les poulets de fin de jeu (Avaritia, infinité, chaos) existent dans la même liste.
- **Autres** : un modèle Hostile Neural Networks pour le poulet vanille, un trophée, un rituel d'Hephaestus.
- **Limite** : pas de roost automatisé sophistiqué (pas de rooster, pas d'énergie). La production est constante, sans stat de croissance (le mod 1.18.2 a le 10/10/10, cité dans la quête du Roost).

### 2.2 Équivalent 1.21.1 NeoForge : Modern Chickens contre Roost Ultimate

| Critère | Modern Chickens 2.6.1 | Roost Ultimate 4.2.3b |
|---|---|---|
| Slug | `modern-chickens` (Modrinth) | `roostultimate` (Modrinth), `roost-ultimate` (CurseForge, id 621910) |
| Licence | **MIT** | Tous droits réservés |
| Poids du jar | **2,48 MiB** (2 596 641 octets) | 1,82 MiB Modrinth (1 913 017) ; 7,3 MiB sur CurseForge (7 695 272) |
| Dépendances requises | aucune (JEI, Jade, Mekanism, KubeJS optionnels) | CRLib et GeckoLib |
| Poulets de base | 48 dans `custom_chickens.toml` (16 teintures, vanille, un arbre de croisement : 33 sur 48 ont deux parents) | un catalogue fixe en objets `chicken_roost:c_*` |
| Poulets personnalisés | **oui** : `config/custom_chickens.toml`, **KubeJS** (`ChickensEvents.registry`), datapack (plans de spawn) | non documenté (pas de TOML ni d'événement KubeJS ; CRLib ne gère que les oeufs de fluide) |
| Recettes des machines | recettes de datapack ordinaires (`data/chickens/recipe/roost.json`, `breeder.json`, `catcher.json`...), donc remplaçables par KubeJS | idem, plus `chicken_roost:basic_breeding` pour chaque croisement (JSON) |
| Arbre d'élevage | dans la config : `parent1`/`parent2` par poulet (TOML ou `.parents('A','B')` en KubeJS) | un fichier de recette par croisement |
| Extras | Henhouse, Collector, Nest/Rooster, Incubateur RF, Roost Mécanique, Roost Générateur RF, Avian Dousing, poulets de fluides et de chimie Mekanism, oeufs de flux RF | Roost, Breeder, API CC: Tweaked |

**Choix : Modern Chickens.** Il est sous MIT, léger, et c'est le seul des deux à permettre de définir ses propres poulets sans recompiler. La page Modrinth parle encore d'un `chickens_custom.json` ; le jar 2.6.1 vérifié contient `defaultconfigs/custom_chickens.toml`, `chickens.toml` et `fluid_chicken_aliases.toml`. La doc de référence est celle du dépôt GitHub (`Explanation.md`, TOML), pas celle de la page.

### 2.3 Comment déclarer un poulet, changer les recettes et les arbres

**Fichier `config/custom_chickens.toml`** (le serveur fait foi) : une table par poulet. Un nom existant modifie le poulet de base, un nom neuf le crée.

```toml
[chickens."Resonance Chicken"]
texture = "chickens:textures/entity/resonance_chicken.png"
layItemName = "galactic:resonance_alloy"
layItemAmount = 1
dropItemName = "galactic:resonance_alloy"
dropItemAmount = 1
parent1 = "RedstoneChicken"
parent2 = "GlowstoneChicken"
spawnType = "NONE"
layCoefficient = 2.0
generatedTexture = true
backgroundColor = "#6a3df0"
foregroundColor = "#d9c8ff"
displayName = "Poulet de résonance"
```

Clés lues dans le jar : `enabled`, `layCoefficient` (multiplie le temps de ponte : plus c'est grand, plus c'est lent), `spawnType` (`NORMAL`, `SNOW`, `END`, `HELL`, `NONE`), `allowNaturalSpawn`, `allowDousing`, `parent1`/`parent2`, `layItemName/Amount`, `dropItemName/Amount`, `liquidDousingCost`, `texture`, `itemTexture`, `backgroundColor`, `foregroundColor`, `generatedTexture`, `displayName`. Le fichier n'est lu qu'au démarrage.

**KubeJS** (startup, plugin `ChickensKubeJSPlugin`, vérifié dans le jar) :

```js
ChickensEvents.registry(event => {
  event.create('resonance_chicken')
    .displayName('Poulet de résonance')
    .layItem('galactic:resonance_alloy')
    .parents('RedstoneChicken', 'GlowstoneChicken')
    .primaryColor('#6A3DF0').secondaryColor('#D9C8FF')
    .spawnType('NONE')
  event.modify('IronChicken').layItem('minecraft:iron_nugget').spawnWeight(4)
  event.teach('minecraft:paper', 'IronChicken')   // ajoute un poulet qui pond cet item
})
```

Méthodes lues dans le jar : `create`, `modify`, `teach`, `fluid`, `chemical`, `modifyEgg`, et pour un poulet : `layItem`, `dropItem`, `parents`, `primaryColor`, `secondaryColor`, `spawnType`, `spawnWeight`, `layCoefficient`, `tier`, `enabled`, `allowDousing`, `liquidDousingCost`, `texturePath`, `generatedTexture`, `displayName`. L'événement ne se relance pas avec `/kubejs reload_startup_scripts` : un redémarrage est nécessaire.

**Recettes** (côté serveur, rechargeables avec `/reload`) :
- Roost, Breeder, Catcher, Analyseur, Nest... : recettes ordinaires `chickens:roost`, etc. À remplacer avec `event.remove({output: 'chickens:roost'})` puis `event.shaped(...)` : donc les mettre derrière nos objets `gscore:`/`galactic:`.
- **Avian Dousing** (type `chickens:avian_dousing`) : transforme un poulet en un autre avec un réactif (objet, fluide ou chimie Mekanism) et de l'énergie. C'est l'équivalent des invocations de Ragnamod, **sans entité** : `event.recipes.chickens.avian_dousing('ResonanceChicken', 'RedstoneChicken', {type:'item', id:'galactic:resonance_alloy', amount:4}).energy(20000)`. Utile pour les poulets « coût de ressource » (rares).
- Ingrédient `chickens:variant` (`variant.kind('chicken').chickenid('IronChicken').minGrowth(5)`) pour exiger un poulet de niveau précis dans une recette de craft : parfait pour verrouiller une quête ou une machine.

**Arbres d'élevage** : via `parent1`/`parent2` (TOML) ou `.parents()` (KubeJS). Le multiplicateur global `breedingChanceMultiplier` règle les chances de nouveau poulet. Un poulet est désactivé avec `enabled=false`, ce qui désactive aussi ses descendants. La commande `/chickens export breeding` exporte l'arbre.

**Config globale** (`config/chickens.toml`, valeurs de départ lues) : `roostSpeed` 1, `breederSpeed` 1, `scalingDrops` true (gain 1 à 10 donne 1, 3, 6, 10, 16, 23, 31, 41, 52, 64 items), `roosterAuraMultiplier` 1,25, Roost Mécanique `mechanicalRoostTier1EnergyCost` 12 500 RF à `mechanicalRoostTier10EnergyCost` 650 000 RF par opération de 16 poulets, Roost Générateur de 50 RF par poulet.

### 2.4 Proposition pour Galactic Science (28 poulets)

Règles de conception :
- **Le tamis reste le chemin des ressources de départ.** Aucun poulet avant l'ère 3 (la vie arrive avec la biosphère : « pas un animal » sur Ysora avant). Aucun poulet de minerai brut d'ère 0 à 2 (cuivre, fer, étain brut) : ils restent tamisés (`exdeorum:*_ore_chunk`). Les poulets pondent des **produits intermédiaires** ou des **ressources rares tardives** que le tamis ne donne pas.
- `spawnType = "NONE"` partout (comme Ragnamod) : jamais de spawn naturel sur Ysora. Les trois poulets de base s'obtiennent par oeuf (quête de l'ère 3) ou par un oeuf de `galactic:biosphere_seed`.
- `layCoefficient` 1,5 à 3 pour les métaux, 4 à 6 pour les rares : un Roost de base ne dépasse pas ~3 items par minute avec gain 10 (à régler à `scalingDrops = false` si le débit est trop élevé).
- Verrous : recettes du Roost (ère 3), du Breeder (ère 3), de l'Incubateur et du Roost Mécanique (ère 4, magnétosphère), Dousing (ère 5).
- IDs d'objets à confirmer avec un `/kubejs dump_registry` en jeu : seuls les objets `galactic:` et les items vanille sont certains ici. Les ids `mekanism:`, `immersiveengineering:`, `ae2:`, `nuclearcraft:`, `draconicevolution:`, `mysticalagriculture:` suivent les noms de mods du pack.

| # | Poulet | Pond | Parents | Ère | Tâche de quête de déblocage |
|---|---|---|---|---:|---|
| 1 | Poulet blanc (base) | `minecraft:bone` | oeuf du Cœur de Genèse | 3 | obtenir via oeuf |
| 2 | Poulet jaune (base) | `minecraft:yellow_dye` | oeuf | 3 | idem |
| 3 | Poulet des sables | `minecraft:sand` | Blanc + Jaune | 3 | un Roost |
| 4 | Poulet silex | `minecraft:flint` | Sables + Blanc | 3 | aucun brut |
| 5 | Poulet argile | `minecraft:clay_ball` | Sables + Silex | 3 | après hydrosphère |
| 6 | Poulet bois | `minecraft:oak_log` | Blanc + Argile | 3 | lie le pack à la forêt |
| 7 | Poulet de spore | `galactic:spirulina_spores` | Argile + Bois | 3 | nourriture, soutient `spirulina` |
| 8 | Poulet régolithe | `gscore:regolith` | Sables + Silex | 3 | rend le sol facile, mais lent (coeff. 3) |
| 9 | Poulet glace d'Ysora | `galactic:regolith_ice` | Régolithe + Argile | 3 | ère 2 requise |
| 10 | Poulet verre | `galactic:regolith_glass` | Sables + Régolithe | 3 | serres |
| 11 | Poulet redstone | `minecraft:redstone` | Régolithe + Silex | 3 | électronique |
| 12 | Poulet lueur | `minecraft:glowstone_dust` | Redstone + Jaune | 3 | lampes |
| 13 | Poulet charbon | `minecraft:coal` | Silex + Bois | 3 | énergie |
| 14 | Poulet quartz | `ae2:certus_quartz_crystal` | Verre + Redstone | 4 | AE2 est après la magnétosphère |
| 15 | Poulet silicium | `ae2:silicon` | Quartz + Sables | 4 | circuits |
| 16 | Poulet laiton | `create:brass_ingot` | Redstone + Charbon | 3 | Create, ère mécanique |
| 17 | Poulet osmium | `mekanism:ingot_osmium` | Charbon + Silicium | 4 | pas de minerai brut |
| 18 | Poulet alliage de résonance | `galactic:resonance_alloy` | Lueur + Quartz | 4 | branche magie |
| 19 | Poulet bobine | `galactic:magnetic_coil` | Osmium + Redstone | 4 | requis par la magnétosphère |
| 20 | Poulet cristal ionique | `galactic:ionic_processor` | Silicium + Bobine | 4 | rare, coeff. 6 |
| 21 | Poulet uranium | `mekanism:ingot_uranium` | Osmium + Charbon | 4 | nucléaire (NuclearCraft) |
| 22 | Poulet thorium | `nuclearcraft:ingot_thorium` | Uranium + Argile | 5 | à confirmer (id) |
| 23 | Poulet draconium | `draconicevolution:draconium_ingot` | Lueur + Uranium | 5 | boss |
| 24 | Poulet essence supreme | `mysticalagriculture:supremium_essence` | Alliage + Draconium | 5 | Mystical Agriculture déjà dans le pack |
| 25 | Poulet fragment d'Architecte | `galactic:architect_fragment` | Alliage + Cristal ionique | 5 | **Dousing seulement** (réactif : 4 fragments décodés) |
| 26 | Poulet ferraille Méridienne | `galactic:meridian_scrap` | Brass + Bobine | 5 | réparation de la coque |
| 27 | Poulet noyau de synthèse | `galactic:synthesis_core` | Alliage + Fragment | 6 | fin de jeu, coeff. 6 |
| 28 | Poulet étoile du Silence | `minecraft:nether_star` | Dousing (Wither) | 6 | boss, comme le poulet Wither de Modern Chickens |

Arbre (compact) :

```mermaid
flowchart LR
  B[Blanc] --> S[Sables]
  J[Jaune] --> S
  S --> F[Silex]
  S --> R[Régolithe]
  F --> A[Argile]
  F --> C[Charbon]
  R --> RS[Redstone]
  RS --> L[Lueur]
  R --> V[Verre]
  V --> Q[Quartz]
  RS --> Q
  Q --> Si[Silicium]
  C --> O[Osmium]
  Si --> O
  O --> U[Uranium]
  L --> AR[Alliage de résonance]
  Q --> AR
  AR --> CI[Cristal ionique]
  AR --> SC[Noyau de synthèse]
```

Intégration quêtes : un chapitre « Basse-cour » de 24 à 30 quêtes à l'ère 3 (une quête par poulet, une image par poulet comme Ragnamod, récompense = l'objet pondu ou un bloc compressé, jamais un lingot de tamis). Une quête `gear` pour le Roost, une pour le Breeder, une `diamond` optionnelle pour le Roost Générateur.

---

## 3. Optimisation et poids

### 3.1 Poids de notre pack (mesuré, `pack/mods.lock.json`)

- **119 mods, 442,2 MiB** (463 711 474 octets, tailles déclarées par l'API). 111 mods client et serveur, 7 client seul, 1 serveur seul.
- Par branche : technologie 112,3 MiB, combat 81,1, magie 73,1, socle 54,2, construction 35,6, exploration 28,1, stockage 23,5, confort 8,7, performance 7,7, espace 7,0, agriculture 5,7, logistique 2,2, survie 2,0, multijoueur 0,9.
- **15 plus gros mods :**

| # | Mod | MiB | Branche |
|---:|---|---:|---|
| 1 | cataclysm | 69,98 | combat |
| 2 | malum | 32,03 | magie |
| 3 | twilight-forest | 25,90 | exploration |
| 4 | nuclearcraft | 24,91 | technologie |
| 5 | ars-nouveau | 18,92 | magie |
| 6 | create | 18,24 | technologie |
| 7 | chipped | 14,32 | construction |
| 8 | immersive-engineering | 13,57 | technologie |
| 9 | irons-spells | 13,25 | magie |
| 10 | supplementaries | 13,20 | construction |
| 11 | chemlib | 12,99 | socle |
| 12 | mekanism | 11,42 | technologie |
| 13 | pneumaticcraft | 11,34 | technologie |
| 14 | oritech | 10,49 | technologie |
| 15 | guideme | 8,90 | socle |

Les 5 premiers pèsent 171,7 MiB (38,8 %).

Comparaison : Ragnamod VII compte 321 mods, StoneBlock 4 418 fichiers de mods. Nous en avons 119.

### 3.2 Mods de performance de Ragnamod VII (déduits de `config/` et `modlist.html`)

| Mod 1.18.2 (config trouvée) | Réglage notable | Équivalent NeoForge 1.21.1 | Taille jar | Chez nous |
|---|---|---|---:|---|
| Embeddium + Embeddium++ (`embeddium-options.json`, `embeddiumplus.toml`) | options de rendu | **Sodium** (`sodium`) | 1,24 MiB | oui |
| ModernFix (`modernfix-common.toml`) | seul `blacklist_async_jei_plugins` modifié | `modernfix` | 0,61 MiB | oui |
| FerriteCore (`ferritecore-mixin.toml`) | défauts | `ferritecore` (CurseForge) | non vérifié ici | oui |
| Entity Culling (`entityculling.json`) | `tracingDistance` 128, `sleepDelay` 10, `hitboxLimit` 50, liste blanche (poulie Create, balise) | `entityculling` | 1,45 MiB | oui |
| Better FPS Render Distance (`betterfpsdist-common.toml`) | `stretch = 2.0` | fonction fournie par Sodium/vanilla | sans équivalent direct | non nécessaire |
| FPS Reducer (`fpsreducer-client.toml`) | `idleFps` 10, `guiScreenFps` 0 | `dynamic-fps` | 0,21 MiB | non |
| Fastload (`fastload.properties`) | `pre_generator_chunk_radius` 5, `pregen_chunk_radius` 5, `close_loading_screen_unsafely` true | aucune version NeoForge 1.21.1 trouvée (slug `fastload`) | n/a | n/a |
| LazyDFU | accélère le démarrage | aucun résultat NeoForge 1.21.1 | n/a | n/a |
| Not Enough Crashes | meilleurs rapports de plantage | aucune version NeoForge 1.21.1 (slug `not-enough-crashes`) | n/a | n/a |
| AI Improvements (`aiimprovements-common.toml`) | IA des mobs allégée | `ai-improvements` (0.5.3, ancien : juin 2024) | 0,03 MiB | non |
| Clumps | fusion des orbes d'XP | `clumps` 19.0.0.1 | 0,02 MiB | non |
| Long NBT Killer | protège des NBT géants | non vérifié | n/a | non |
| Lootr | coffres par joueur | `lootr` | non mesuré | oui |
| spark | profilage | `spark` | 3,47 MiB | oui |

Gamerules du pack Ragnamod : un seul script (`gamerules.js`, désactive la progression forcée de Twilight). Pas de réglage serveur de simulation lisible dans le dépôt (les configs `ftbchunks` sont dans `defaultconfigs`).

### 3.3 Ce que notre pack a déjà (branche `performance`, 7 mods)

`modernfix`, `ferritecore`, `alltheleaks`, `spark`, `sodium`, `immediatelyfast`, `entityculling`. C'est exactement l'ensemble de StoneBlock 4 (qui a des configs `modernfix`, `ferritecore`, `sodium`, `immediatelyfast`, `entityculling`, `spark`).

### 3.4 Mods manquants recommandés (versions NeoForge 1.21.1 mesurées sur Modrinth)

| Priorité | Slug | Version | MiB | Intérêt | Réserve |
|---|---|---|---:|---|---|
| 1 | `lithium` | 0.15.4 | 0,74 | tick, IA, pathfinding, génération | côté serveur et client |
| 2 | `noisium` | 2.3.0 | 0,06 | génération de terrain plus rapide | cible « 1.21 à 1.21.1 », fichier de 2024 ; à tester avec Twilight Forest et nos structures |
| 3 | `moreculling` | 1.0.11 | 0,32 | rendu des blocs et des objets | client |
| 4 | `servercore` | 1.5.19 | 1,39 | serveur dédié : entités et chunks | serveur seulement |
| 5 | `badoptimizations` | 3.0.1 | 0,12 | divers rendu et chargement | à tester |
| 6 | `structure-layout-optimizer` | 1.0.13 | 0,09 | génération de structures | utile avec des structures personnalisées (`gscore`) |
| 7 | `clumps` | 19.0.0.1 | 0,02 | orbes d'XP (notre livre en donne beaucoup) | |
| 8 | `ksyxis` | 1.4.6 | 0,02 | accélère la création du monde | |
| 9 | `dynamic-fps` | 3.11.4 | 0,21 | client en arrière-plan | client |
| 10 | `scalablelux` | 0.3.0 alpha | 0,19 | éclairage | alpha, risque |
| 11 | `c2me-neoforge` | 0.4.0 alpha | 3,55 | chunks parallèles | alpha, risqué avec nos structures et dimensions ajoutées par KubeJS ; seulement après un essai complet |

Coût total des 8 premiers : environ 2,8 MiB.

### 3.5 Incompatibilités connues

- **Embeddium et Sodium** : ne jamais installer les deux. Nous avons Sodium.
- Les versions Modrinth des mods du tableau ne déclarent **aucune incompatibilité** dans leurs métadonnées (vérifié par API pour `sodium`, `c2me-neoforge`, `scalablelux`, `lithium`, `noisium`, `moreculling`, `badoptimizations`, `servercore`). Les conflits réels (C2ME alpha avec des mods de génération, Noisium avec des biomes modifiés) ne sont pas listés par l'API : tester avec `/chunky` et un monde neuf.
- Pas de version NeoForge 1.21.1 trouvée par l'API pour `fastload`, `smoothboot-reloaded`, `not-enough-crashes`, `let-me-despawn`, `memoryleakfix`, `fastasyncworldsave`, `canary`, `starlight`, `krypton-reforged` : ces slugs ne sont pas utilisables (ils peuvent exister sous un autre nom).

### 3.6 Allègements possibles (rien n'a été retiré)

| Piste | Gain | Remarque |
|---|---|---|
| `chipped` (décoration) | 14,32 MiB | remplaçable par `framedblocks` déjà présent |
| `chemlib` + `alchemistry` | 12,99 MiB + alchemistry | seulement si la chimie n'est pas sur le chemin critique des quêtes |
| `supplementaries` (+ `moonlight`) | 13,20 MiB | décoration |
| `cataclysm` | 69,98 MiB | mod de boss le plus lourd du pack : vérifier combien de boss on garde ; sinon des boss `lootjs` et des mobs maison via `gscore` |
| `guideme` | 8,90 MiB | requis par AE2 et Powah (dépendance) : non optionnel |
| `nuclearcraft` 24,91 | | héritage du pack 1.7.10, à garder |

Les trois premières lignes représentent environ 40 MiB (9 % du pack). Le poids total n'est pas le bon indicateur de lenteur : le chargement dépend du nombre de blocs, d'items et de recettes. Mesurer avec `spark` et le temps de démarrage avant et après. Ajouter Modern Chickens coûte 2,48 MiB.

### 3.7 Réglages de Ragnamod VII utiles à reprendre

- **Entity Culling** : `tracingDistance` 128, `sleepDelay` 10, `hitboxLimit` 50, liste blanche des blocs animés (poulies Create) : à copier.
- **ModernFix** : `blacklist_async_jei_plugins` pour éviter les plantages JEI.
- **Fastload** (non portable) : prégénérer 5 chunks autour du spawn et fermer l'écran de chargement. En 1.21.1 : `chunky` (0,32 MiB) pour prégénérer, `ksyxis` pour le spawn.
- Lootr (coffres individuels) et un Not Enough Crashes sont déjà dans l'esprit des packs MLDEG.
- `defaultconfigs/` contient 5 fichiers (curios, ftbchunks, immersiveengineering, solcarrot, tinkerslevellingaddon) : les réglages serveur sont placés dans `defaultconfigs` pour que chaque nouveau monde les copie. Notre pack peut faire pareil avec `defaultconfigs/` pour FTB Chunks et Modern Chickens (`chickens.toml`, `custom_chickens.toml`).

---

## 4. Version skyblock : « Ragnamod VII In the Sky »

### 4.1 Ce qui change par rapport au pack normal (mesuré)

| Élément | Pack normal | Skyblock |
|---|---|---|
| Chapitres de quêtes | 33 | 35 (+ `biomancy` 13 quêtes, + `mystical_agriculture` 59 quêtes) |
| Quêtes | 1 998 | 2 159 (+ 161) ; `chickens` passe de 178 à 190 |
| Génération du monde | monde normal | `forge-common.toml` : `defaultWorldType = "skyblockbuilder:skyblock"` (mod **Skyblock Builder**) ; `config/skyblockbuilder/common-config.json5` : End `mainIsland: true` et par défaut, Nether par défaut, Overworld non par défaut ; rayon de spawn 50 ; inventaire non vidé |
| Île de départ | aucune | 4 modèles `.nbt` : `classic`, `one_block` (un seul bloc sous un arbre), `create_ready` (île plus grande avec roues à eau), `meatball` ; 4 points d'apparition ; `starter_item.json` vide |
| Recettes | scripts normaux | `skyblock.js` (607 lignes, absent du pack normal) : poussière de terre (4 poudres = 1 terre), galets de 10 pierres (`stone_pebble`, `andesite_pebble`...) qui se rassemblent en blocs, **alliage de pierre**, crochet, rack, tamis Create (`createsifter:sifter`), engrenage et manivelle sans bois, sol corrompu Malum |
| Ressources | minerais | Ex Nihilo Sequentia (`exnihilosequentia:crucible`, `dust`, `stone_crook`), tamisage, `mystical_seeds.js` (494 lignes, rituels d'arbre Nature's Aura pour les graines Mystical) |
| Poulets | invocation | idem avec 14 textures en plus (inferium, prudentium, tertium, imperium, supremium, insanium, sky stone, stellarite, antimatter, basalz, blitz, blizz...) |
| Schémas (`schematics/`) | 40 | 44 (+ `blue_space_station`, `green_space_station`, `red_space_station`, `fusion_control_computer`) |

Le dépôt skyblock = le dépôt normal avec : le mod Skyblock Builder et sa config, `skyblock.js`, `mystical_seeds.js`, deux chapitres de quêtes en plus, des textures et recettes de sky stone (AE2), un dossier `kubejs/data` presque identique (80 sous-dossiers contre 78). Les quêtes et leurs descriptions sont de même taille (description moyenne 137,5 caractères).

### 4.2 Dix recommandations pour une version « station spatiale »

1. **Monde** : ne pas utiliser un monde vide Skyblock Builder tel quel. Un monde « void » (générateur plat vide) avec une structure de station générée à la création (schéma `.nbt` chargé par `gscore`, comme `ModStructures`).
2. **Île de départ = module de survie** : un module de 5x5 avec un sas, 1 générateur, 1 distributeur d'oxygène Ad Astra, un coffre. Trois variantes de modules au choix (comme les 4 modèles de Ragnamod) : « Cryogénie », « Atelier », « Serre ».
3. **Sol** : la station remplace le tamis d'Ysora par des **astéroïdes** : un tamis alimenté par des débris spatiaux (`galactic:meridian_scrap`) et un « collecteur d'astéroïdes » (contrat Hélion) qui livre des blocs de régolithe.
4. **Oxygène partout** : la station est le moteur narratif du jalon 9 (Ad Astra). Le joueur étend l'enveloppe habitable module par module (une quête par module), exactement la logique du Cœur de Genèse.
5. **Recettes** : un `station.js` séparé, comme `skyblock.js`, qui remplace les ressources de surface par des ressources de station : poussière d'astéroïde, glace de comète, recyclage de la coque.
6. **Quêtes** : un livre de 15 à 20 chapitres (pas 35) : on garde les chapitres techno et magie, on retire Twilight Forest et les dimensions-planètes de surface, on ajoute « Modules de la station », « Astéroïdes », « Contrats Hélion ». Même format YAML : générer avec `tools/quests.py` depuis `quests-src-station/`.
7. **Poulets** : très adaptés (nourriture et ressources sans terre). Un module « Basse-cour » à l'ère 2 de la station, avant même les premières cultures. Prévoir un `custom_chickens.toml` propre.
8. **Départ de contenu** : `starter_item.json` de Ragnamod est vide : ne pas imiter. Donner un kit minimal (outil, ration, clé d'airlock) via la première quête.
9. **Portes et planètes** : les expéditions vers Ysora se font par module d'atterrissage (Ad Astra fusée) : la planète devient une destination, pas le point de départ. Le Cœur de Genèse peut y être un chantier à distance.
10. **Un dépôt et une base communs** : garder un seul `mods.lock.json` avec une liste `profil: station`, et un dossier `overrides-station/` pour les scripts propres, afin d'éviter la dérive des deux packs (c'est exactement ce que Ragnamod n'a pas fait : 78 contre 80 dossiers de données à maintenir en double).

---

## 5. Ce qui reste à décider (questions)

1. Faut-il intégrer Modern Chickens maintenant (2,48 MiB, un chapitre de 24 à 30 quêtes) ou après le jalon 9 (oxygène) ?
2. Doit-on adopter une monnaie de progression distincte du Crédit Hélion, ou réutiliser `galactic:helion_credit` comme monnaie unique ?
3. Veut-on étendre `tools/quests.py` (images de chapitre, tables, `hide_until_deps_complete`, formes, filtre) avant d'écrire plus de quêtes ?
