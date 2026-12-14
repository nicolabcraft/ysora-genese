# Générateur de quêtes

`tools/quests.py` transforme des fichiers YAML lisibles (`quests-src/`) en livre FTB Quests pour Minecraft 1.21.1, en français et en anglais. Seule dépendance : PyYAML.

```
python tools/quests.py build   # contrôle, vide puis réécrit pack/overrides/config/ftbquests/quests
python tools/quests.py check   # contrôles seulement, n'écrit rien
python tools/quests.py stats   # chapitres, quêtes, tâches et récompenses par type
python tools/quests.py style   # tableau de style par chapitre (voir « Contrôle de style »)
python tools/quests.py layout  # lignes, croisements, densité et voisin le plus proche par chapitre (voir « Placement »)
python tools/test_quests.py    # tests unitaires et contrôle de style du vrai livre
python tools/quests_ids.py     # chaque objet visé par une quête existe dans les jars du pack (voir « Contrôle des ids »)
python tools/quests_eras.py    # aucune tâche ni récompense ne saute une ère, aucun objet masqué par l'unification (voir « Contrôle d'ère »)
```

Options : `--src <dossier>` et `--out <dossier>` (par défaut `quests-src` et la sortie du pack), `--allow-todo` (voir « Texte à réécrire : `todo_text` »).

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
# background: "ns:chemin.png"   # optionnel, NON utilisé par le livre (voir « Fond des chapitres »)
layout: rows                     # optionnel : placement automatique des chapitres, sparse (défaut), dense ou rows (voir « Placement en lignes »)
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
layout: dense                    # optionnel : sparse, dense ou rows, remplace celui de book.yaml pour ce chapitre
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

**Le livre n'a plus de fond de chapitre** (retiré le 2026-12-04). FTB Quests 2101.1.39 n'a pas de propriété de fond fixe : toute image de chapitre fait partie de la carte, défile avec elle et montre ses bords au milieu du ciel étoilé du thème. La clé `background` de `book.yaml` reste prise en charge par `tools/quests.py` (une seule image 16:9 centrée sur la carte, marge de 5 cases, `order: -100`, `background: false` dans un chapitre pour l'exclure) mais ne doit pas être remise. La texture `gscore:textures/gui/quetes/fond_nebuleuse.png` est conservée dans `pack/overrides/kubejs/assets/gscore/textures/gui/quetes/`.

Le thème visuel (console de vaisseau : cadres graphite, formes `ysora_console*`, états vert et cyan, lignes de dépendance) est dans `pack/overrides/kubejs/assets/ftbquests/` : `ftb_quests_theme.txt` (seules les clés changées, il se superpose à celui de FTB Quests) et `textures/` (`shapes/<forme>/{background,outline,shape}.png`, 128x128 blanc teinté par le jeu ; `gui/ysora/`). Toute nouvelle forme se déclare en ajoutant son dossier de textures **et** son nom à `SHAPES` de `tools/quests.py`. La fenêtre de détail d'une quête reste celle de FTB Quests : ne pas toucher aux clés `quest_view_*`, `button`, `panel`, `text_color`.

## Quête

| Champ | Obligatoire | Notes |
|---|---|---|
| `id` | oui | unique dans le chapitre, a-z 0-9 _ |
| `title` | oui | `{fr, en}`, une ligne |
| `subtitle` | non | `{fr, en}` |
| `description` | non | `{fr, en}`, chaque langue = liste de lignes (`""` = ligne vide, `"{@pagebreak}"` = saut de page). Codes `&a`, `&r`... autorisés. Une ligne peut aussi être une image ou des segments cliquables (voir « Textes riches ») |
| `icon` | non | `ns:item` ou `{id, components}` |
| `x`, `y` | non | les deux ou aucun. Sans position : placement automatique du chapitre (`layout` : en couches espacées par défaut, ou dense) |
| `shape` | non | `circle`, `square`, `rsquare`, `diamond`, `hexagon`, `octagon`, `pentagon`, `heart`, `gear`, `ysora_console` (quête du thème Ysora), `ysora_console_hex` (jalon du thème Ysora) ou `none` (sans cadre, seule l'icône reste : points d'ancrage) |
| `size` | non | nombre décimal > 0 (`0.75`, `1.5`, `2`) |
| `min_width` | non | largeur minimale du panneau, entier > 0 |
| `icon_scale` | non | échelle de l'icône, nombre > 0 |
| `dependencies` | non | liste d'ids locaux ou `chapitre:quete` |
| `todo_text` | non | chaîne non vide : texte à réécrire (repère interne). Bloque `check`, `build`, `layout`, `stats` et `style` tant qu'une quête en porte une, sauf avec `--allow-todo`. Jamais écrit dans le livre (voir « Texte à réécrire : `todo_text` ») |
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

`python tools/quests.py layout` affiche par chapitre le mode (`auto`, `dense` ou `manual`), le nombre de lignes, de lignes masquées, de **croisements** (deux lignes qui se coupent), de **traversées** (une ligne qui passe à moins d'une demi-quête d'une autre quête) et de **chevauchements** (quêtes trop proches), puis la **densité** et le **voisin** (`nn`). `build` et `python tools/test_quests.py` échouent si l'un des trois premiers nombres dépasse 0, y compris pour un chapitre à positions manuelles. Les jalons sont en `shape: ysora_console_hex`, les autres quêtes prennent la forme par défaut du livre (`ysora_console`).

Définitions : la densité est le nombre de quêtes divisé par la surface `(largeur + 1) x (hauteur + 1)` de l'étendue des centres, en cases ; `nn` est la médiane, sur les quêtes du chapitre, de la distance au plus proche voisin (`-` pour une quête seule). Dans la ligne TOTAL, densité et `nn` sont les médianes des chapitres. Repères : Ragnamod VII 0,45 quête par case et voisin 1,1 ; placement par défaut d'Ysora 0,05 et 3,0.

### Placement dense

`layout: dense` (clé de `book.yaml`, remplaçable par chapitre ; défaut `sparse` = le placement ci-dessus, inchangé) donne au chapitre le placement de Ragnamod VII (`dense_layout` dans `tools/quests_layout.py`). Il ne touche que les chapitres sans `x`/`y` : un chapitre à positions manuelles garde les siennes, et `layout: dense` écrit dans un chapitre qui a des `x`/`y` est une erreur.

- Grille de 0,5 : toutes les positions sont des multiples de 0,5.
- Une quête est à 1 case de sa dépendance principale (la plus profonde). Les quêtes de taille 1,5 ou 2 écartent leurs voisines du juste nécessaire (1,5 ou 2 cases), jamais de chevauchement. Le premier enfant (le plus gros sous-arbre) part à droite, les autres se rangent dessous, dessus ou en diagonale, au plus près : les lignes verticales sont permises.
- Chaque sous-arbre est un bloc rigide ; le générateur place les blocs des enfants autour de leur parent à l'endroit qui ajoute le moins de surface au dessin, parmi ceux où la ligne du parent ne coupe ni ne traverse rien. Une quête qui a beaucoup d'enfants (la quête centrale) les étale donc en éventail autour d'elle. Les chapitres à plusieurs racines empilent leurs racines dans la colonne de départ.
- Environ cinq enfants tiennent à droite, dessous et dessus d'une quête sans qu'une ligne en traverse une autre. Au-delà, l'enfant est posé au plus près et **sa ligne est masquée** (`dep_line_visibility`, avec la note « autres prérequis » dans la description, comme pour les dépendances secondaires).
- Les dépendances secondaires ne sont dessinées que si leur ligne est propre, sinon elles sont masquées (comme en `sparse`).
- Toujours 0 croisement, 0 traversée, 0 chevauchement, quelle que soit la taille des quêtes. Résultat déterministe.
- Sur le livre actuel (59 chapitres automatiques) : densité médiane 0,44 (de 0,18 à 0,74), voisin médian 1,0, lignes masquées 189 sur 1160 contre 68 en `sparse`.

Ordre de lecture : vers la droite, les chaînes restent sur une ligne et les branches se rangent dessous. Pour garder une dépendance verticale ou diagonale sur une quête précise, place le chapitre à la main (`x`/`y`).

### Placement en lignes (`rows`, défaut du livre depuis 0.2.2-alpha)

`layout: ligne` (`ligne_layout`) : style Destination Moon, pour les chapitres d'ère. La plus longue chaîne de dépendances forme une ligne horizontale qui finit sur le jalon de fin d'ère, les branches sont rangées en lignes au-dessus et au-dessous de cette colonne vertébrale, sans croisement. Même règle : seuls les chapitres sans `x`/`y`.

`layout: rows` (`rows_layout` dans `tools/quests_layout.py`) range un chapitre comme les chapitres de mod de Ragnamod VII : de longues lignes horizontales, une colonne par palier sous la machine, des grilles pour les familles. Même règle que `dense` : seuls les chapitres sans `x`/`y` sont touchés.

- L'épine (l'enfant au plus haut sous-arbre) continue vers la droite, à 1 case.
- Une chaîne d'enfants (paliers d'une machine) devient une colonne verticale sous la quête (au-dessus si la quête a aussi des branches).
- Cinq enfants simples ou plus forment une grille de famille (4 de large au plus) posée là où elle tient ; leurs lignes sont masquées si elles ne sont pas propres.
- Les enfants qui ont des branches sont posés au plus près, à l'endroit le moins coûteux où la ligne reste propre ; sinon la ligne est masquée avec la note « autres prérequis ».
- Plusieurs racines : les blocs sont rangés en étagères, environ 2,2 fois plus larges que hauts.
- Toujours 0 croisement, 0 traversée, 0 chevauchement.

### Outils de la refonte façon Ragnamod VII (issue #7)

- Clé de quête `legacy: "<ancien_chapitre>:<ancien_id>"` : la quête a été déplacée ; ses ids FTB (quête, tâches, récompenses) sont calculés sur l'ancien chemin, la progression des joueurs est gardée. Ne jamais retirer cette clé.
- `python tools/quests_rvii.py --copie-forte` : reprend des chapitres de mod de Ragnamod VII (positions, liens, formes, tailles, toutes les quêtes faisables) d'après `docs/mission-quetes/A1-rm7.json`. Les textes sont des `todo_text`, jamais ceux de MLDEG. Sans l'option, le comportement d'origine est gardé.
- `python tools/quests_split.py` : une quête par objet. Une quête à plusieurs objets garde le premier ; chaque autre objet devient une quête `<id>_<objet>` en chaîne, avec un `todo_text`. Chapitres manuels, guides, œuvres et contrats non touchés.
- `tools/quests_restructure.py` (passe unique, déjà appliquée) : range les quêtes par mod (`divers` pour les petits mods), pose `legacy:` sur chaque quête déplacée et met à jour toutes les références.
- `python tools/quests_cadres.py` : dessine nos cadres (`kubejs/assets/gscore/textures/gui/quetes/cadres/`) et écrit les `images:` des chapitres (cadre autour des multiblocs avec une petite structure isométrique faite des textures du mod quand aucune quête ne la cache, panneaux titrés « MekaSuit », « Modules », bandes « Génératrices » et « Fonctionnelles » de Botania, pentacle d'Occultism). Les dessins sont à nous (`tools/quests_dessins.py`), rien n'est copié de Ragnamod VII.
- `python tools/quests_panneaux.py` : range Divers en panneaux titrés (Stockage, Fermes, Cuisine, Confort, Machines, Boss, Équipement, Magie, Exploration), comme le chapitre Miscellaneous de Ragnamod VII. Une quête va dans le panneau de son plus proche ancêtre d'ancrage (`PANNEAUX`), chaque bloc est placé en lignes, les lignes entre blocs sont masquées. Écrit x, y, hidden_lines et images: de `divers.yaml`.
- `python tools/quests_ajouts.py` : pour les chapitres de mod repris de Ragnamod VII (Stockage, Agriculture, Mécanique, Source, Poulets, PneumaticCraft, Powah, Arcanus, Hostile Neural Networks), garde à leur place les quêtes qui existent aussi dans le chapitre de Ragnamod VII (le cœur) et range nos quêtes ajoutées dans des panneaux titrés (`AJOUTS`, un panneau par famille de mods), à droite du cœur s'il est haut, dessous sinon. Les lignes entre cœur et panneaux sont masquées. Relançable : le cœur ne bouge pas.
- Clé de chapitre `hide_dependency_lines: true` : aucune ligne tracée (le dessin de fond porte la lecture, ex. le pentacle d'Occultism).

### Texte à réécrire : `todo_text`

`todo_text: "..."` sur une quête marque un texte provisoire (par exemple un repère repris d'un autre livre) à réécrire en français et en anglais. Le contenu est un repère pour l'humain : il n'est jamais écrit dans le livre ni dans les fichiers de langue. Tant qu'une quête en porte un, `check`, `build`, `stats`, `style` et `layout` échouent et listent chaque `chapitre:quete` concerné ; `--allow-todo` (sur les cinq commandes) les laisse passer, ce qui sert à travailler sur un livre en cours de réécriture. La clé doit être une chaîne non vide. Retirer la clé une fois le texte réécrit.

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

Une quête qui porte `legacy: "c:q"` hashe `c:q` à la place de son chemin (déplacement sans perte). Régénérer ne change donc aucun id tant que les ids lisibles et l'ordre des tâches et récompenses d'une quête restent les mêmes. **Renommer une quête, un chapitre, ou réordonner ses tâches change les ids et perd la progression des joueurs sur cet élément.** Deux chemins qui donnent le même id sont une erreur.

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
- quête qui porte encore un `todo_text` (sauf avec `--allow-todo`), valeur de `layout` inconnue, `layout: dense`, `rows` ou `ligne` sur un chapitre à positions manuelles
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

Les chapitres `accueil` (parcours, liens, récompense de secours répétable), `guide_minerais`, `guide_nucleaire` et `guide_machines` (guides pas à pas avec images, liens de quête, tâches facultatives) montrent les ajouts les plus récents. Les tables de récompenses sont dans `quests-src/reward_tables/` : `butin.yaml` (une caisse par ère, `caisse_ere0` à `caisse_ere6`, tirage au sort ; `trouvaille`, bonus rare ; `choix_lingots` et `choix_confort`, au choix) et `themes.yaml` (caisses thématiques `caisse_magie_ere3` à `5`, `caisse_nature_ere3` et `4`, `caisse_aventure_ere4` et `5`, et `choix_lingots_base` pour les ères 0 à 2, sans métal de Mekanism). Règle : une caisse ne contient jamais un objet de l'ère suivante.

### Récompenses du livre (règles de la passe Q5)

- Une quête de lecture (coche) peut ne donner que de l'XP ou des crédits. Une quête qui demande un vrai objet donne un objet (matériau utile, souvent par 4, 8 ou 16, avec `random_bonus` sur les matériaux), jamais de l'XP seule : le contrôle de style tolère 50 % d'XP seule par chapitre, le livre est à 5 %.
- Hubs (`hexagon`, taille 1,5 ou plus), sous-hubs (`octagon`) et quêtes bonus de fin de branche (`size: 0.5`) portent une caisse de butin (`loot`). La caisse est celle de l'ère de la quête, dans la famille du chapitre : magie (`botania`, `source`, `ars_ext`, `arcanus`, `esprits`, `sang`, `aura`, `psi`, `ames_sorts`, `alchimie`), nature (`agriculture`, `cuisine`, `poulets`, `botany`) ou aventure (`espace`, `portes`, `manteau`, `explorateur`, `gardiens`, `equipement`, `undergarden`, `ysora`), sinon la caisse d'ère générale. Une quête de l'ère 1 ne tire donc jamais dans `caisse_ere3`.
- Jamais d'objet masqué par AlmostUnified (voir ci-dessous) : utiliser l'objet préféré (`immersiveengineering:ingot_lead`, `ingot_steel`, `ingot_uranium`, `dust_iron`, `dust_sulfur`, `storage_uranium`...) ou un tag dans une tâche (`#c:ingots/silver`, `#c:dusts/iron`, `#c:wires/copper`).
- Quêtes d'usine : une par chaîne de production, quantité de 256 au plus. Les contrats Hélion (`contrats`), les multiblocs (casings) et `oeuvre_cuve:glace` gardent leurs quantités de jeu.
- Ids stables : on peut changer l'objet, la quantité, le type ou la table d'une récompense existante, jamais son rang ; on ajoute à la fin.

## Contrôle des ids

`python tools/quests_ids.py` lit les tâches `item`, les récompenses `item` et les icônes de tous les chapitres et vérifie que chaque id existe : modèles d'objet des jars de `build/cache/mods` (ou du dossier `--mods`), ressources du mod compagnon, objets KubeJS, `minecraft:` toujours accepté, tags ignorés. Code de sortie 1 s'il manque un id. Un modèle présent dans un jar ne prouve pas que l'objet soit enregistré (modèles orphelins) : le boot fait foi. Au démarrage du serveur de test, `packtool boot` complète donc ce contrôle : `invalid_items` du rapport liste tout objet de quête que FTB Quests n'a pas pu charger (attendu : liste vide).

## Chapitres écrits d'après Ragnamod VII

La passe du 2026-12-04 (voir `docs/quetes/branches.md`) a repris la couverture des chapitres de Ragnamod VII pour les mods présents dans les deux packs, sans recopier ses textes. Règles suivies : tâche à l'échelle de l'ère du chapitre (le composant d'ère de l'objet n'est jamais d'une ère plus haute que la dépendance), pas de « fabriquer 64 fois X », descriptions réécrites avec un geste ou un conseil concret, récompenses en caisses d'ère ou matériaux modestes.

## Contrôle d'ère

`python tools/quests_eras.py` vérifie qu'aucune tâche `item` ne demande un objet d'une ère plus haute que sa quête. Il tourne aussi dans `python tools/test_quests.py` (test `EraTests.test_book_eras`), donc à chaque contrôle du livre. Attendu : 0 problème.

- Ère d'un objet : le composant d'ère le plus haut de sa recette KubeJS (`gscore:hull_plate` 0, `atmospheric_mechanism` 1, `valve_circuit` et `pressure_cell` 2, `organic_circuit` 3, `ionic_processor`, `magnetic_coil` et `resonance_alloy` 4, `decoded_fragment` 5, `synthesis_core` 6). Si l'objet a plusieurs recettes, la moins exigeante compte. La liste de `checks/progression_check.js` prime. Un objet sans recette KubeJS n'est pas contrôlé.
- Ère d'une quête : celle de son chapitre pour les chapitres d'ère (`naufrage` et `oxygene` 0 ... `synthese` 6), sinon la plus haute ère de ses dépendances (la plus basse avec `dependency_requirement: one`).
- Correction : ajouter une dépendance vers la quête d'ère qui fait fabriquer le composant (le message la donne : `biosphere:circuit_org`, `magnetosphere:processeur`, `eveil:decode`...), ou déplacer la tâche dans une quête qui a déjà cette ère. Ne pas changer l'id de la quête.
- Récompenses (`reward_problems`, test `test_book_rewards_have_no_era_gap`) : un objet de récompense, ou un objet d'une table de butin liée à la quête, ne dépasse pas l'ère de la quête ; une table `caisse_ereN` ne contient rien de l'ère N+1. Correction : récompense ou table de l'ère de la quête, ou dépendance vers la quête d'ère.
- Objets masqués (`masked_problems`) : aucune tâche, récompense, table ni icône ne désigne un objet que AlmostUnified masque (journal `logs/almostunified/almostunified.log` d'un boot, option `--unified-log`, défaut : dossier de test de `packtool`). Cet objet n'est plus fabriqué ni visible : prendre l'objet préféré ou un tag.
