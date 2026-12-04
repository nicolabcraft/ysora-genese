# Générateur de quêtes

`tools/quests.py` transforme des fichiers YAML lisibles (`quests-src/`) en livre FTB Quests pour Minecraft 1.21.1, en français et en anglais. Seule dépendance : PyYAML.

```
python tools/quests.py build   # contrôle, vide puis réécrit pack/overrides/config/ftbquests/quests
python tools/quests.py check   # contrôles seulement, n'écrit rien
python tools/quests.py stats   # chapitres, quêtes, tâches et récompenses par type
python tools/quests.py style   # tableau de style par chapitre (voir « Contrôle de style »)
python tools/test_quests.py    # tests unitaires et contrôle de style du vrai livre
python tools/quests_ids.py     # chaque objet visé par une quête existe dans les jars du pack (voir « Contrôle des ids »)
python tools/quests_eras.py    # aucune quête ne demande un objet d'une ère plus haute que la sienne (voir « Contrôle d'ère »)
```

Options : `--src <dossier>` et `--out <dossier>` (par défaut `quests-src` et la sortie du pack).

**Ne jamais éditer la sortie à la main** : `build` supprime le dossier avant de l'écrire.

## Arborescence source

```
quests-src/
  book.yaml            titre du livre, icône par défaut, groupes de chapitres
  reward_tables/       tables de récompenses, un ou plusieurs fichiers .yaml (sous-dossiers permis)
  reward_tables.yaml   ancien emplacement, toujours lu (optionnel)
  chapters/<id>.yaml   un fichier par chapitre, nommé comme son id
```

## book.yaml

```yaml
title: {fr: "Journal de VESTA", en: "VESTA Log"}
icon: gscore:regolith            # icône par défaut des chapitres sans icône
groups:                          # l'ordre de la liste est l'ordre dans le livre
  - id: genese
    title: {fr: "&6Genèse", en: "&6Genesis"}
background: "gscore:textures/gui/quetes/fond_nebuleuse.png"   # optionnel : fond 16:9 de tous les chapitres (voir « Fond des chapitres »)
settings: {}                     # optionnel : surcharge de data.snbt (ex. emergency_items_cooldown: 900)
emergency_items:                 # optionnel : objets du bouton « Objets de secours » natif de FTB Quests
  - {item: ad_astra:space_helmet}
  - {item: ad_astra:space_suit, components: {...}}   # composants comme une récompense `item`
```

## Chapitre

```yaml
id: prologue                     # a-z 0-9 _ ; doit égaler le nom du fichier
group: genese                    # id d'un groupe de book.yaml
icon: minecraft:crafting_table   # optionnel
order: 0                         # optionnel, tri dans le groupe
title:    {fr: "...", en: "..."} # obligatoire
subtitle: {fr: "...", en: "..."} # optionnel
default_quest_shape: rsquare     # optionnel, forme des quêtes sans `shape` (défaut du livre : ysora_console)
default_min_width: 250           # optionnel, largeur minimale du panneau d'une quête (250)
progression_mode: linear         # optionnel : default, flexible ou linear
hide_quest_details_until_startable: true   # optionnel, détails cachés tant que la quête n'est pas démarrable
images: [...]                    # optionnel, décors du chapitre (voir plus bas)
background: false                # optionnel : pas de fond de chapitre pour celui-ci (défaut : fond du livre)
quests: [...]
```

### Images de chapitre

Décors posés sur la carte des quêtes (titre d'ère, schéma, portrait). Les coordonnées sont celles des quêtes.

```yaml
images:
  - image: "ftbquests:textures/shapes/hexagon/shape.png"   # ressource (ns:chemin), obligatoire
    x: -4            # obligatoire, centre ou coin comme dans FTB Quests
    y: 3.25          # obligatoire
    width: 3.5       # obligatoire, > 0
    height: 3.5      # obligatoire, > 0
    rotation: 45     # optionnel, degrés (0)
    order: -1        # optionnel, ordre d'empilement (négatif : derrière les quêtes)
    alpha: 60        # optionnel, 0 à 255
    color: 0         # optionnel, entier 0 à 16777215
    dependency: intro            # optionnel, id de quête (`chapitre:quete` ou local) : l'image suit sa visibilité
    url: "https://exemple.org"   # optionnel, clic sur l'image (écrit click_action open_uri)
```

Les textures du jeu (par exemple `ftbquests:textures/...`) sont acceptées. Pour les images du livre, les placer dans `pack/overrides/kubejs/assets/<ns>/textures/`. Id FTB de l'image : `@chapter:<chapitre>:image:<n>`.

### Fond des chapitres et thème du livre

`background` (dans `book.yaml`) est une image 16:9 que `tools/quests.py` ajoute à **chaque chapitre** : elle est centrée sur la carte des quêtes (quêtes et images déclarées du chapitre, comme le logo de l'accueil), couvre la carte avec une marge de 5 cases, et passe derrière tout (`order: -100`). C'est toujours **une seule image** par chapitre, même pour une carte très large (l'image est alors plus grande et plus douce) : une grille de tuiles avait été essayée, mais les raccords se voyaient en jeu (planète coupée, bandes sombres). Elle est ajoutée en dernier : les ids des images déclarées dans le chapitre ne changent pas. `background: false` dans un chapitre la retire. Fichier : `pack/overrides/kubejs/assets/gscore/textures/gui/quetes/`.

Le thème visuel (console de vaisseau : cadres graphite, formes `ysora_console*`, états vert et cyan, lignes de dépendance) est dans `pack/overrides/kubejs/assets/ftbquests/` : `ftb_quests_theme.txt` (seules les clés changées, il se superpose à celui de FTB Quests) et `textures/` (`shapes/<forme>/{background,outline,shape}.png`, 128x128 blanc teinté par le jeu ; `gui/ysora/`). Toute nouvelle forme se déclare en ajoutant son dossier de textures **et** son nom à `SHAPES` de `tools/quests.py`. La fenêtre de détail d'une quête reste celle de FTB Quests : ne pas toucher aux clés `quest_view_*`, `button`, `panel`, `text_color`.

## Quête

| Champ | Obligatoire | Notes |
|---|---|---|
| `id` | oui | unique dans le chapitre, a-z 0-9 _ |
| `title` | oui | `{fr, en}`, une ligne |
| `subtitle` | non | `{fr, en}` |
| `description` | non | `{fr, en}`, chaque langue = liste de lignes (`""` = ligne vide, `"{@pagebreak}"` = saut de page). Codes `&a`, `&r`... autorisés. Une ligne peut aussi être une image ou des segments cliquables (voir « Textes riches ») |
| `icon` | non | `ns:item` ou `{id, components}` |
| `x`, `y` | non | les deux ou aucun. Sans position : placement automatique en couches (x = profondeur de dépendance, y = lignes centrées) |
| `shape` | non | `circle`, `square`, `rsquare`, `diamond`, `hexagon`, `octagon`, `pentagon`, `heart`, `gear`, `ysora_console` (quête du thème Ysora), `ysora_console_hex` (jalon du thème Ysora) ou `none` (sans cadre, seule l'icône reste : points d'ancrage) |
| `size` | non | nombre décimal > 0 (`0.75`, `1.5`, `2`) |
| `min_width` | non | largeur minimale du panneau, entier > 0 |
| `icon_scale` | non | échelle de l'icône, nombre > 0 |
| `dependencies` | non | liste d'ids locaux ou `chapitre:quete` |
| `hidden_lines` | non | liste d'ids pris parmi `dependencies` : la ligne vers cette dépendance n'est pas dessinée (`dep_line_visibility`). Utile sur une quête qui a une position manuelle. Avec le placement automatique, le générateur masque lui-même les lignes qui croiseraient autre chose et ajoute à la fin de la description une note « autres prérequis » qui les nomme |
| `dependency_requirement` | non | `all` (défaut) ou `one` |
| `optional` | non | quête facultative |
| `hide_until_deps_visible` | non | cachée tant que les dépendances ne sont pas visibles |
| `hide_until_deps_complete` | non | cachée tant que les dépendances ne sont pas terminées |
| `invisible` | non | quête invisible (ancre) ; `invisible_until_tasks: N` (entier >= 0) règle le nombre de tâches qui la révèlent |
| `tasks` | oui | au moins une |
| `repeatable` | non | quête qui se refait ; `repeat_cooldown: N` (secondes, entier > 0, exige `repeatable: true`) impose un délai entre deux récompenses |
| `rewards` | non | |

Toute clé inconnue est une erreur (protège des fautes de frappe).

### Placement automatique et contrôle des lignes

Seul le chapitre `accueil` est placé à la main (`x`/`y` sur chaque quête, logo du pack en image, cliquable vers le site). Les autres n'ont pas de `x`/`y` : le générateur place chaque chapitre tout seul (`tools/quests_layout.py`). Chaque quête a pour parent principal sa dépendance la plus profonde, l'arbre ainsi formé est étalé sur une ligne par feuille (donc sans croisement), les colonnes s'élargissent quand un éventail est raide. Une dépendance secondaire n'est dessinée que si sa ligne ne croise ni ne frôle rien, sinon elle est masquée.

`python tools/quests.py layout` affiche par chapitre le nombre de lignes, de lignes masquées, de **croisements** (deux lignes qui se coupent), de **traversées** (une ligne qui passe à moins d'une demi-quête d'une autre quête) et de **chevauchements** (quêtes trop proches). `build` et `python tools/test_quests.py` échouent si l'un de ces trois nombres dépasse 0, y compris pour un chapitre à positions manuelles. Les jalons sont en `shape: ysora_console_hex`, les autres quêtes prennent la forme par défaut du livre (`ysora_console`).

## Tâches

Champs communs : `type`, `title` (`{fr, en}`), `icon`, `optional`.

| type | champs |
|---|---|
| `item` | `item`*, `count`, `components` (alias `nbt`), `consume` |
| `checkmark` | aucun |
| `advancement` | `advancement`*, `criterion` |
| `kill` | `entity`*, `count` |
| `dimension` | `dimension`* |
| `structure` | `structure`* |
| `biome` | `biome`* (tag possible : `#ns:tag`) |
| `observation` | `to_observe`*, `observation_type` (défaut `block`), `observe_type` (0), `timer` (0) |
| `stat` | `stat`*, `value`* |
| `fluid` | `fluid`*, `amount` (mB, 1000) |
| `forge_energy` | `value`*, `max_input` |
| `location` | `dimension`*, `position`* `[x, y, z]`, `size` `[x, y, z]`, `ignore_dimension` |
| `filter` | `tag`, `items`, `mod`, `filter`, `count`, `consume` (voir « Filtres d'objets ») |
| `stage` | `stage`*, `team` (écrit une tâche `gamestage`) |
| `custom` | `max_progress`, `check_timer` (validée par KubeJS) |

Minecraft 1.21 n'a plus de NBT d'objet : `components` écrit les composants de données. `nbt` est un simple alias.

## Récompenses

Champs communs : `type`, `title`, `icon`, `auto` (`enabled`, `disabled`, `invisible`, `no_toast`), `team_reward`, `exclude_from_claim_all`.

| type | champs |
|---|---|
| `item` | `item`*, `count`, `components`, `random_bonus` |
| `xp` | `amount`* (points) |
| `xp_levels` | `amount`* (niveaux) |
| `command` | `command`*, `player_command`, `elevate_perms` (niveau de permission 4), `silent` |
| `loot`, `choice`, `random`, `all_table` | `reward_table`* (id d'une table de `reward_tables/`). `loot` tire au sort, `random` donne une entrée au hasard, `choice` laisse choisir, `all_table` donne tout. `exclude_from_claim_all` vaut `true` par défaut pour ces quatre types (comme StoneBlock 4), `false` pour le retirer |
| `toast` | `description` (une ligne : texte brut ou clé de traduction), `title` (`{fr, en}`, titre de la bulle). Une bulle d'information, sans objet |
| forme courte `credits: N` | `- {credits: 5}` équivaut à `item: gscore:helion_credit, count: 5` ; accepte `auto`, `title`, `icon`... mais pas `type`, `item`, `count` |
| `stage` | `stage`* |
| `advancement` | `advancement`*, `criterion` |
| `custom` | `tags` (liste de chaînes lues par KubeJS) |

## Tables de récompenses

Fichiers `quests-src/reward_tables/**/*.yaml` : chaque clé de premier niveau est l'id d'une table (a-z 0-9 _, unique dans tout le livre). Un même fichier peut en contenir plusieurs.

```yaml
epaves:
  title: {fr: "Épaves", en: "Wrecks"}   # obligatoire, écrit dans les deux langues
  loot_size: 1                          # nombre de tirages (défaut 1)
  icon: minecraft:chest                 # optionnel
  use_title: true                       # optionnel : afficher le titre au lieu de l'objet
  hide_tooltip: false                   # optionnel
  rewards:
    - {item: minecraft:iron_ingot, count: 4, weight: 10}
    - {item: minecraft:bread, count: 2, random_bonus: 4, weight: 5}   # 2 à 6 pains
    - {credits: 3, weight: 20}                                         # 3 Crédits Hélion
    - {command: "/say bravo", silent: true, elevate_perms: true, weight: 1}
```

Chaque entrée a exactement un parmi `item`, `credits`, `command`. `weight` (> 0, défaut 1) est le poids du tirage. `components` écrit des composants de données comme pour une récompense.

Une quête appelle la table avec `{type: loot, reward_table: epaves}` (ou `choice`, `random`, `all_table`).

## Identifiants stables

Chaque id FTB (16 caractères hexadécimaux en majuscules) est le début du SHA-1 du chemin lisible, sur 63 bits :

| Objet | Chemin hashé |
|---|---|
| groupe | `@group:<groupe>` |
| chapitre | `@chapter:<chapitre>` |
| quête | `<chapitre>:<quete>` |
| tâche | `<chapitre>:<quete>:task:<n>` |
| récompense | `<chapitre>:<quete>:reward:<n>` |
| table | `@table:<table>` (récompenses : `@table:<table>:reward:<n>`) |

Régénérer ne change donc aucun id tant que les ids lisibles et l'ordre des tâches et récompenses d'une quête restent les mêmes. **Renommer une quête, un chapitre, ou réordonner ses tâches change les ids et perd la progression des joueurs sur cet élément.** Deux chemins qui donnent le même id sont une erreur.

## Contrôles bloquants

Chaque erreur indique le fichier et la quête. `build` n'écrit rien si une erreur existe.

- id de chapitre, quête ou groupe en double ou mal formé ; fichier non nommé comme son id
- dépendance inconnue, auto-dépendance, cycle (y compris entre chapitres)
- texte manquant en français ou en anglais (titre de chapitre et de quête obligatoires)
- type de tâche ou de récompense inconnu, champ obligatoire absent, clé inconnue
- identifiant de ressource invalide (`namespace:chemin` en minuscules), `reward_table` inconnue, forme ou mode de progression inconnu
- lien de quête inconnu dans un texte ou une image, `{@pagebreak}` en nombre différent entre les langues, couleur ou lien invalide dans un segment
- filtre sans `title` (hors tag unique), entrée de table sans `item`, `credits` ou `command`
- tiret cadratin ou demi-cadratin dans un texte
- collision d'identifiants

## Sortie

`data.snbt`, `chapter_groups.snbt`, `chapters/<id>.snbt`, `reward_tables/<ID>.snbt`, `lang/en_us.snbt`, `lang/fr_fr.snbt`. Les textes (titres, sous-titres, descriptions, titres de tâches et récompenses) ne sont que dans les fichiers de langue (`quest.<ID>.title`, `quest.<ID>.quest_subtitle`, `quest.<ID>.quest_desc`, `task.<ID>.title`...). `en_us` sert de langue de repli côté FTB.


## Filtres d'objets

Pour « n'importe quel bois », « n'importe quel minerai », deux écritures, toutes deux écrites comme dans StoneBlock 4 (objet `ftbfiltersystem:smart_filter` portant le composant `ftbfiltersystem:filter`) :

```yaml
tasks:
  - {type: item, item: "#c:ores", count: 4}        # raccourci : un seul tag
  - {type: filter, tag: "minecraft:logs", count: 4}  # idem, plus souple
  - type: filter                                    # plusieurs tags, objets ou un mod : `or(...)`
    tag: [c:ores, c:gems]
    items: [minecraft:stone]
    mod: ae2
    title: {fr: "Un minerai ou une gemme", en: "An ore or a gem"}
  - {type: filter, filter: "and(mod(ae2)not(item(ae2:drive)))", title: {fr: "...", en: "..."}}   # expression brute
```

Un filtre d'un seul tag reçoit le titre automatique « N'importe quel #tag » / « Any #tag » (écrit dans les fichiers de langue) ; tout autre filtre exige `title`. `filter` (expression brute) ne se combine pas avec `tag`, `items`, `mod`. Mod requis : FTB Filter System (déjà dans le pack).

## Textes riches

Dans une `description`, une ligne peut être :

- une chaîne : `"{@pagebreak}"` coupe la page (même nombre de coupures en français et en anglais, sinon erreur) ; `"{image:ns:chemin.png width:100 height:100 align:center}"` marche aussi tel quel ;
- une image : `{image: "ns:chemin.png", width: 80, height: 40, align: center}` (largeur et hauteur 100 par défaut, `align` : `left`, `center`, `right`) ;
- des segments de texte, liste de chaînes et de mappings, écrits en JSON comme StoneBlock 4 (`["", {"text": ...}]`) :

```yaml
- ["Voir ", {text: "le guide", color: aqua, underlined: true, url: "https://exemple.org", hover: "Ouvrir"}, " puis ",
   {text: "la suite", quest: "chapitre:quete"}, " ou ", {text: "tester", command: "/spawn", bold: true}]
```

Clés d'un segment : `text`*, `color` (nom Minecraft, `rainbow` ou `#RRGGBB`), `bold`, `italic`, `underlined`, `hover` (info-bulle), et au plus un parmi `url` (`http://` ou `https://`, ouvre le lien), `quest` (id de quête, `chapitre:quete` ou local : ouvre cette quête), `command` (commence par `/`, exécute la commande). Une quête inconnue est une erreur.

## Liens du livre

`url: "@site"`, `"@discord"` ou `"@bugs"` dans un segment de texte riche est remplacé à la génération par l'adresse déclarée dans le dictionnaire `LINKS` de `tools/quests.py`. Un seul endroit à modifier. **L'adresse Discord est provisoire** (`TODO`) : la remplacer par l'invitation réelle avant de publier.

## Illustrations du livre

`python tools/quests_images.py` dessine (Pillow) en français et en anglais les schémas du livre à partir des vraies textures des mods (jars du cache de `packtool fetch`) et les écrit dans `pack/overrides/kubejs/assets/gscore/textures/quests/` (`parcours`, `minerai_x2`, `minerai_meka`, `gaz`, `uranium`, `fission`, `evaporation`, chacune `_fr` et `_en`). Ce ne sont pas des captures du jeu. Les proportions de chaque image doivent rester celles de `width`/`height` déclarés dans la description (`{image:gscore:textures/quests/...}`). `--check` vérifie seulement que les textures existent. Police : Segoe UI, Arial ou DejaVu, ou `GS_FONT=<fichier .ttf>`.

## Contrôle de style

`python tools/quests.py style` (et `python tools/test_quests.py`, qui l'affiche) mesure par chapitre : part de quêtes sans dépendance, part optionnelle, part de quêtes dont les récompenses sont seulement de l'XP, quêtes sans description, quêtes sans récompense. Cibles de l'étude de référence : sans dépendance au moins 10 %, optionnelles au moins 20 %, XP seule au plus 50 %. Une valeur hors cible porte une `*` : **avertissement seulement**. Une quête sans description ou sans récompense **fait échouer** le test (et la commande `style`).

## Quêtes répétables et tags

- `repeatable: true` sur une quête : elle se refait après avoir été rendue (contrats Hélion).
- Tâche `item` avec `item: "#c:ingots/steel"` : n'importe quel objet du tag compte. Le générateur écrit un filtre intelligent de FTB Filter System (`ftbfiltersystem:item_tag(...)`), mod présent dans le pack. Voir « Filtres d'objets » pour plusieurs tags, des objets ou un mod.

## Exemples vivants

Les chapitres `accueil` (parcours, liens, récompense de secours répétable), `guide_minerais`, `guide_nucleaire` et `guide_machines` (guides pas à pas avec images, liens de quête, tâches facultatives) montrent les ajouts les plus récents. Les tables de récompenses sont dans `quests-src/reward_tables/butin.yaml` : une caisse par ère (`caisse_ere0` à `caisse_ere6`, tirage au sort), `trouvaille` (bonus rare), `choix_lingots` et `choix_confort` (au choix). Règle : une caisse ne contient jamais un objet de l'ère suivante.

## Contrôle des ids

`python tools/quests_ids.py` lit les tâches `item`, les récompenses `item` et les icônes de tous les chapitres et vérifie que chaque id existe : modèles d'objet des jars de `build/cache/mods` (ou du dossier `--mods`), ressources du mod compagnon, objets KubeJS, `minecraft:` toujours accepté, tags ignorés. Code de sortie 1 s'il manque un id. Un modèle présent dans un jar ne prouve pas que l'objet soit enregistré (modèles orphelins) : le boot fait foi. Au démarrage du serveur de test, `packtool boot` complète donc ce contrôle : `invalid_items` du rapport liste tout objet de quête que FTB Quests n'a pas pu charger (attendu : liste vide).

## Chapitres écrits d'après Ragnamod VII

La passe du 2026-12-04 (voir `docs/quetes/branches.md`) a repris la couverture des chapitres de Ragnamod VII pour les mods présents dans les deux packs, sans recopier ses textes. Règles suivies : tâche à l'échelle de l'ère du chapitre (le composant d'ère de l'objet n'est jamais d'une ère plus haute que la dépendance), pas de « fabriquer 64 fois X », descriptions réécrites avec un geste ou un conseil concret, récompenses en caisses d'ère ou matériaux modestes.

## Contrôle d'ère

`python tools/quests_eras.py` vérifie qu'aucune tâche `item` ne demande un objet d'une ère plus haute que sa quête. Il tourne aussi dans `python tools/test_quests.py` (test `EraTests.test_book_eras`), donc à chaque contrôle du livre. Attendu : 0 problème.

- Ère d'un objet : le composant d'ère le plus haut de sa recette KubeJS (`gscore:hull_plate` 0, `atmospheric_mechanism` 1, `valve_circuit` et `pressure_cell` 2, `organic_circuit` 3, `ionic_processor`, `magnetic_coil` et `resonance_alloy` 4, `decoded_fragment` 5, `synthesis_core` 6). Si l'objet a plusieurs recettes, la moins exigeante compte. La liste de `checks/progression_check.js` prime. Un objet sans recette KubeJS n'est pas contrôlé.
- Ère d'une quête : celle de son chapitre pour les chapitres d'ère (`naufrage` et `oxygene` 0 ... `synthese` 6), sinon la plus haute ère de ses dépendances (la plus basse avec `dependency_requirement: one`).
- Correction : ajouter une dépendance vers la quête d'ère qui fait fabriquer le composant (le message la donne : `biosphere:circuit_org`, `magnetosphere:processeur`, `eveil:decode`...), ou déplacer la tâche dans une quête qui a déjà cette ère. Ne pas changer l'id de la quête.
