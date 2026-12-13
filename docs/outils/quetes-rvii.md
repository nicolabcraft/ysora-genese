# Convertisseur Ragnamod VII : `tools/quests_rvii.py`

Convertit le livre de quêtes de Ragnamod VII (RVII, SNBT 1.18.2, lecture seule) en **brouillons de chapitres Ysora** dans `quests-draft/`. Le livre d'Ysora reste généré par `tools/quests.py` à partir de `quests-src/` : rien n'est jamais écrit dans `quests-src/` ni dans le livre du pack. Seule dépendance : PyYAML.

```
python tools/quests_rvii.py                  # écrit quests-draft/ (vide puis réécrit le dossier)
python tools/quests_rvii.py --check          # puis contrôle le brouillon (chargeur, lignes, ères, objets)
python tools/test_quests_rvii.py             # tests unitaires, bout en bout sur fixture, test sur le vrai livre RVII
python tools/quests.py check --src quests-draft --allow-todo     # le brouillon passe le chargeur du générateur
python tools/quests.py layout --src quests-draft --allow-todo    # 0 croisement, 0 traversée, 0 chevauchement
python tools/quests_eras.py --src quests-draft                   # 0 problème d'ère
```

Options :

| Option | Défaut | Rôle |
| --- | --- | --- |
| `--rvii <dossier>` | variable `RVII_QUESTS`, sinon l'instance Prism `Ragnamod VII In The Sky-7.1.10` | dossier `ftbquests/quests` de RVII |
| `--a1`, `--a2` | `docs/mission-quetes/A1-correspondance.json`, `A2-remap.json` | correspondance des chapitres, table de remap des objets |
| `--src`, `--out` | `quests-src`, `quests-draft` | livre Ysora lu, brouillon écrit |
| `--mods <dossier>` | celui de `quests_ids`, s'il existe | jars du pack : une tâche ou une récompense dont l'objet n'a pas de modèle dans les jars est retirée ; `--check` vérifie les ids |
| `--check` | non | contrôle le brouillon écrit, code de sortie 1 au moindre problème |

**Relancer écrase `quests-draft/`** (le dossier est supprimé puis réécrit). Une réécriture de texte faite dans le brouillon est donc perdue : le brouillon sert de point de départ, pas d'espace de travail. La sortie est déterministe : deux lancements de suite donnent exactement les mêmes fichiers (`git diff` vide).

## Ce que produit le brouillon

- Une copie de `book.yaml` et des tables de récompenses.
- Les **chapitres sans source RVII** (34 au moment de l'écriture) : recopiés octet pour octet, avec en plus la clé de chapitre `layout: dense` après `order:`. Les quêtes à écrire à la main (voir la colonne `visé` du rapport) viendront s'y ajouter.
- Les **chapitres avec source RVII** : les quêtes Ysora existantes plus des quêtes importées, jusqu'au nombre `vise` de `cibles_ysora` (A1). Le texte du fichier d'origine est conservé tel quel (fins de ligne CRLF ou LF comprises) ; seuls `x`, `y`, `shape`, `size` et `hidden_lines` d'une quête existante peuvent changer.
- Les **chapitres nouveaux** `mekanism`, `draconic_evolution` et `feuille_de_route`.

Le rapport affiche, par chapitre : quêtes existantes, appariées à une quête RVII, importées, total, visé, écart, lignes masquées. Il donne ensuite le bilan des quêtes RVII (appariées, importées, non retenues par raison) et des tâches retirées.

## Règles de conversion

**Appariement.** Une quête RVII dont l'objet principal (premier objet de sa première tâche à objet ; pour un poulet, l'objet et son type) est celui d'une quête Ysora existante donne à celle-ci sa position, sa forme et sa taille : pas de doublon. Deux passes : objet principal, puis n'importe quel objet de la quête. Si deux quêtes RVII appariées se chevauchent, la seconde existante est replacée à part. Une quête existante sans équivalent est posée sur la case demi-entière libre la plus proche de son parent, de préférence là où ses lignes ne croisent ni ne traversent rien. Les chapitres Ysora qui portent déjà des `x`/`y` (placement manuel) gardent leurs positions : les quêtes ajoutées prennent les cases libres.

**Sélection.** Par chapitre, jusqu'à `vise` moins le nombre de quêtes existantes. Une quête est retenue si elle est réalisable, jamais déjà couverte (tous ses objets déjà visés ailleurs dans le livre), sans doublon d'objet principal, sans chevauchement. Ordre : profondeur dans le graphe RVII (les carrefours passent avant), puis nombre d'enfants. Palier strict d'abord (aucune tâche retirée), puis palier partiel (au plus autant de tâches retirées que conservées). Les quêtes de lecture (cases à cocher) sont limitées à 10 % du quota, hors `accueil` et `feuille_de_route`. Les quêtes `hide` de RVII ne sont jamais importées. Les chapitres RVII répartis entre plusieurs chapitres Ysora (espace, stockage, industrie) le sont par `route_ns` (A1), chaque part formant un bloc, les blocs étant posés côte à côte (écart de 3 cases).

**Tâches.** Objets : remap A2 (`identique`, `remappe` ; `absent` retire la tâche). `itemfilters:tag` devient une tâche `filter` avec `tag`. `kill`, `dimension`, `observation` et `checkmark` sont gardées si leur cible existe. Un poulet RVII (`chickens:chicken_item`) devient `chickens:chicken` avec `minecraft:custom_data` `ChickenType` si le poulet existe dans `chickens.js`, sinon la tâche est retirée. Jamais « fabriquer 64 X » : un nombre supérieur à 16 est ramené à 16, supérieur à 64 à 1. Une quête sans aucune tâche restante n'est pas importée (sauf case à cocher).

**Récompenses.** Remap A2 ; les objets absents et `ragnamod_seven:*` sont retirés, les doublons dédoublonnés, `random_bonus` conservé, XP conservée. Les tirages et choix de tables RVII ne sont pas repris : l'économie de récompenses d'Ysora reste celle de `reward_tables/`.

**Dépendances.** Identifiant hexadécimal RVII vers identifiant lisible. Une dépendance vers une quête qui n'existe pas (orpheline) est ignorée. Si le parent n'est pas importé, l'enfant s'attache aux parents du parent (fermeture transitive, dans le même chapitre RVII). Les dépendances entre chapitres et le chapitre `progression` ne sont pas copiés. Une nouvelle racine dépend de la **quête d'entrée** du chapitre : la première racine qui porte une dépendance vers un autre chapitre (la porte d'ère), sinon la première racine. Pour les chapitres nouveaux, l'entrée est fixée dans `NEW_ENTRY` : `mekanism` après `biosphere:circuit_meka` (circuit de l'ère 3, cohérent avec le tiers de machines de Mekanism), `draconic_evolution` après `eveil:decode` (fragment décodé, ère 5).

**Feuille de route.** Pour chaque chapitre de tête (15 au plus, par `vise` décroissant) : une porte (case à cocher dépendant de la quête d'entrée du chapitre) et un trophée (case à cocher dépendant de la porte), modelés sur le hub de portes du chapitre RVII `progression`. Disposition en grille de 8 par rangée.

**Lignes masquées.** Toute ligne qui en croiserait une autre, qui en recouvrirait une, ou qui traverserait une quête est masquée par `hidden_lines`. Deux passes : chaque quête reçoit d'abord, si possible, une ligne visible vers sa dépendance la plus proche, puis les dépendances secondaires sont tracées tant qu'elles ne gênent rien. Résultat obligatoire : 0 croisement, 0 traversée, 0 chevauchement dans tout le brouillon (le convertisseur s'arrête sinon). Certaines quêtes n'ont aucune ligne tracée (parent trop éloigné ou ligne gênée) : c'est voulu, le chapitre reste lisible.

**Ères.** Après la conversion, toute quête importée qui demande un objet d'une ère supérieure à la sienne (règle de `quests_eras.py`) reçoit la dépendance vers la quête d'ère concernée (`ERA_QUEST`).

**Textes.** L'identifiant lisible d'une quête importée est `<mod>_<objet>` de son premier objet (ou `tag_…`, `kill_…`, `dim_…`, `obs_…`), sinon le slug du titre ; en cas de collision, suffixe `_2`, `_3`. Le titre `{fr, en}` est le titre RVII brut (codes de couleur et tirets longs retirés). **Aucune description** : le texte RVII n'est jamais publié. Chaque quête importée porte `todo_text: "<titre RVII> : <description RVII>"`, que `tools/quests.py check` et `build` refusent tant qu'il en reste (sauf `--allow-todo`).

## Ce que le convertisseur ne fait pas

- Il ne touche ni `quests-src/`, ni `pack/`, ni la RVII.
- Il ne réécrit aucun texte : les quêtes importées sont à rédiger (`todo_text`), puis le chapitre est déplacé dans `quests-src/`.
- Il ne comble pas les chapitres sans source RVII : leur écart avec `vise` est listé dans le rapport.

## Écarts connus

Le total du brouillon est inférieur au total visé (1500) de la somme des écarts des chapitres sans source (à écrire à la main) et de quelques chapitres à source trop pauvre : `poulets` (poulets RVII sans équivalent Ysora), `espace` (identifiants Ad Astra absents de la table A2) et `moteur_stellaire`.

## Tests

`python tools/test_quests_rvii.py` : analyse SNBT, conversion des tâches et des récompenses, géométrie des lignes masquées, bout en bout sur une mini-arborescence (existante appariée, racine vers l'entrée, fermeture transitive, CRLF conservé, chargeur sans erreur, relance identique), aller-retour octet pour octet de tous les fichiers de `quests-src/`. Le test sur le vrai livre RVII est sauté si le livre est absent.
