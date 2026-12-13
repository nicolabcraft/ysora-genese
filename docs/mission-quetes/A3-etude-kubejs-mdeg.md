# A3 : étude du KubeJS de MLDEG (Ragnamod VII In The Sky) et idées retenues pour K1 et K2

Mission m-iymms, lot A3 (Architecture). Date de l'étude : 2026-12-13. Lecture seule sur l'instance Ragnamod, aucun boot lancé.

## 0. Résumé

- Le dossier kubejs de RVII pèse 13 832 lignes de JavaScript (62 fichiers) et 3 522 fichiers de données et de ressources. Il ne contient **aucun système de jeu codé** : pas d'événement joueur, pas de commande, pas de réseau, pas de script lié à FTB Quests (le seul lien est un tag d'objets). Tout est du **contenu déclaratif** : enregistrement d'objets, recettes (environ 3 500 recettes déclarées : 225 shaped, 173 shapeless, 407 custom, 16 fours, 2 686 appels d'aide), suppressions (945), unification (127 remplacements), masquage JEI (462), infobulles.
- Le gros du volume est de la **table de données déguisée en code** : 2 686 appels de fonctions d'aide contre 407 `e.custom`, 225 `e.shaped`, 173 `e.shapeless`.
- Correction du brief : RVII "In The Sky" est en **Minecraft 1.18.2, Forge, KubeJS 1802.5.5** (Rhino ES5, `onEvent(...)`), pas en 1.20.1. Preuves : `RVIIM/kubejs-forge-1802.5.5-build.569.jar` et `components` de `mmc-pack.json` (net.minecraft 1.18.2). Le portage vers NeoForge 1.21.1 / KubeJS 2101 change les formats de données (voir section 3.2).
- Ce qui vaut le plus la peine pour Ysora, par ordre : (1) **fermer les contournements de ressources** (tables des mineurs Occultism et du laser de forage : 194 et 91 recettes d'origine sans filtre d'ère dans Ysora), (2) **Gateways propres et chaîne de perles**, (3) **modèles Hostile Neural Networks** pour les mods d'Ysora, (4) **nettoyage JEI et infobulles d'obtention**, (5) **Botany Pots et trophées** pour la Biosphère et la fin de chaque ère.
- À ne pas porter : singularités, matière agglomérée, table de craft extrême, mode skyblock, objets créatifs d'Avaritia, poulets par invocation (Ysora a ses bains aviaires), tout ce qui vit dans des mods absents d'Ysora (Thermal, FTB Industrial Contraptions, Tinkers, Blue Skies, Beyond Earth).
- Liste retenue : 14 entrées K1, 12 entrées K2 (section 5), plus 8 familles d'objets de RVII à traiter côté quêtes (section 6).

Convention des chemins dans ce document (contrôlés par `YS/docs/mission-quetes/A3-verif-chemins.py`) : `RVII/` = dossier kubejs de l'instance RVII, `RVIIC/` = son dossier config, `RVIIM/` = son dossier mods, `YS/` = fichier existant du worktree Ysora, `YS+/` = fichier à créer.

## 1. Méthode et reproduction des chiffres

Tous les chiffres viennent de commandes. Les trois scripts sont dans le dépôt et ne modifient rien de ce qu'ils lisent.

| Chiffre | Commande (depuis la racine du worktree ; `$MC` = `...\Ragnamod VII In The Sky-7.1.10\minecraft`) |
|---|---|
| Lignes, recettes, appels d'aide, créations par fichier | `python -I docs/mission-quetes/A3-inventaire.py "$MC/kubejs"` (lignes = nombre de `\n`, identique à `wc -l`) |
| Total des lignes JS : 13 832 | `find startup_scripts client_scripts server_scripts -name '*.js' -print0 \| xargs -0 cat \| wc -l` dans `$MC/kubejs` |
| Suppressions de recettes : 945 | `grep -cE "^\s*('[^']+'\|/[^/]+/),?\s*$" server_scripts/removes.js` |
| Masquages JEI d'objets : 462 | `grep -cE "^\s*('[^']+'\|/[^/]+/\|Item\.of\()" client_scripts/hide.js` |
| Tags : 87 ajouts, 182 retraits | `grep -cE '^\s*e\.add\(' server_scripts/tags.js` et `grep -cE '^\s*e\.remove\(' server_scripts/tags.js` |
| Unification : 127 remplacements, 502 lignes d'aide | `grep -cE "replaceIO\(I, '" server_scripts/unify.js` et le `grep` des fonctions d'aide (voir inventaire) |
| Tailleur de pierre : 62 | `grep -cE '^\s*stoneCutter\(' server_scripts/stonecutter.js` |
| Prédictions complètes : 116 | `grep -cE '^\s*completePrediction\(' startup_scripts/complete_prediction.js` |
| Invocations de poulets : 172 | `grep -cE '^\s*summonChicken\(' server_scripts/chickens/summon.js` |
| Gateways 63, trofers 61, modèles HNN 116, machines 27, fonctions 106 | `ls data/gateways/gateways \| wc -l`, `ls data/trofers/trofers \| wc -l`, `find data/hostilenetworks/data_models -type f \| wc -l`, `ls data/ragnamod_7/machines \| wc -l`, `find data/ragnamod_7/functions -type f \| wc -l` |
| Fichiers de données 1 373, ressources 2 149 | `find data -type f \| wc -l`, `find assets -type f \| wc -l` |
| Écart HNN RVII contre jar 1.21.1 du pack | `python -I docs/mission-quetes/A3-hnn-diff.py "$MC/kubejs" "<jar HostileNeuralNetworks 1.21.1>" "<liste des ids de mods d'Ysora>"` |
| Références du livre de quêtes RVII aux objets propres | `python -I docs/mission-quetes/A3-quetes-refs.py "$MC"` |
| Mods d'Ysora (308) | `pack/mods.lock.json`, clé `mods[].id` |

Jars lus sans exécution (zipfile) dans `G:\dev-tmp\galactic\run\server\mods` : Hostile Neural Networks 6.5.1, Gateways to Eternity 5.1.0, Custom Machinery 0.10.75, Occultism, Industrial Foregoing 3.6.39, Forbidden Arcanus 2.6.2, Alchemistry 2.4.5, KubeJS 2101.7.2. Disponibilité des mods absents : API publique Modrinth (versions NeoForge 1.21.1), sans identifiants.

Limites : rien n'a été lancé en jeu. Les formats 1.21.1 sont lus dans les jars, pas testés. Les ids d'entités des mods tiers (Undergarden, Infernal Expansion Redux, Cataclysm) restent à confirmer par `/kubejs dump_registry`.

## 2. Inventaire par domaine

Volumes : lignes de script, appels d'aide, fichiers de données. Source : `A3-inventaire.py` et les commandes de la section 1.

| Domaine | Où dans RVII | Volume mesuré | Ce que ça fait |
|---|---|---|---|
| Unification de ressources | `RVII/server_scripts/unify.js`, `RVII/server_scripts/stonecutter.js`, `RVII/server_scripts/tags.js`, `RVII/data/forge/tags/` | unify 707 lignes : 127 `replaceIO`, 502 lignes d'aide (broyeurs, presses, laminoirs, fonderie) ; tags 405 lignes : 182 retraits, 87 ajouts ; tailleur 62 conversions | Une seule pièce par matériau (lingot, pépite, bloc, poussière, plaque, engrenage, tige, fil, minerai brut). Gagnants : Thermal 69 sur 127, FTB IC 24, Mekanism 12. Puis chaque machine qui broie, presse ou lamine reçoit sa recette pour toutes les pièces. |
| Suppression de recettes | `RVII/server_scripts/removes.js` | 963 lignes, 945 ids (IE 172, FTB IC 92, Alchemistry 86, Thermal 52, ChemLib 50, Create 43, Gems and Jewels 40, Mekanism 38) | Retire les recettes d'origine concurrentes ou qui contournent la progression (laser de forage, mineurs Occultism, minerais IE, lavage Create). |
| Nettoyage JEI | `RVII/client_scripts/hide.js`, `RVII/client_scripts/add.js`, `RVII/client_scripts/infos.js` | hide 480 lignes : 462 objets, 6 fluides, 3 catégories ; add 35 objets ; infos 16 pages | Masque les doublons, objets créatifs et démos. Ajoute des objets hors onglet. Ajoute des pages "comment l'obtenir". |
| Infobulles | `RVII/client_scripts/tooltips.js` | 101 lignes, 19 appels `addAdvanced`, 12 appels de la fonction chimique | Symbole, numéro atomique et famille sur les métaux ; "où l'obtenir" ; avertissement sur les machines factices ("utilisez celle de tel mod"). |
| Recettes entre mods | `RVII/server_scripts/craft.js` et 36 fichiers par mod (`alchemistry/`, `create/`, `botania/`, `industrialforegoing/`, `nature_aura/`, `occultism/`, `hexerei/`, `lychee.js`, `thermal.js`, ...) | craft.js 657 lignes : 51 shaped, 124 shapeless, 27 custom, 12 fours ; dissolveur Alchemistry 299 lignes (143 aides) ; laser de forage 93 lignes (38 aides) ; mineurs Occultism 119 lignes (113 aides) ; Nature's Aura 3 fichiers (13 générateurs d'animaux) ; Lychee 14 recettes | Compactage et décompactage de blocs, chaînes de fabrication qui font passer un objet par 2 ou 3 mods, tables de production (minerais, animaux). |
| Recettes à paliers | `RVII/server_scripts/custom_machinery.js`, `RVII/server_scripts/avaritia/extreme_crafting_table.js`, `RVII/server_scripts/mystical_seeds.js`, `RVII/server_scripts/solar_flux.js`, `RVII/server_scripts/skyblock.js` | 3 351, 1 416, 494, 328, 607 lignes ; 41 recettes 9x9 ; 107 graines en shaped | Machines et objets de fin de partie, graines par palier via rituels d'aura, panneaux solaires de rangs 8 et plus, mode skyblock. |
| Objets, blocs, fluides propres | `RVII/startup_scripts/` | 894 lignes : 211 objets, 121 singularités, 31 blocs, 25 fluides, 16 armures, 8 nourritures, 5 outils, 116 prédictions complètes (une fonction) | Familles : singularités, matière agglomérée (24 plus 24 "tiny"), cavaliers (War, Famine, Death, Conquest), âmes de boss, gemmes colorées, graines de base, améliorations par rang. |
| Butins | `RVII/server_scripts/loot_tables.js`, `RVII/data/ragnamod_7/loot_tables/` | 65 lignes ; 4 tables | Âme de boss sur 6 créatures, coeurs Baubley (rouge, jaune, bleu), butin des quatre cavaliers. |
| Gateways | `RVII/data/gateways/gateways/`, `RVII/data/gateways/recipes/`, `RVII/server_scripts/gateways/crafts.js` | 63 gateways (21 créatures en 3 tailles), 33 recettes, 21 appels `gate(...)` | Un assaut par créature et par taille ; perles fabriquées avec une matière de la créature et un catalyseur (petit, moyen, grand). |
| Trofers | `RVII/data/trofers/trofers/` | 61 trophées | Un trophée par chapitre de progression ou par objet "créatif" (voir section 6). |
| Botany Pots | `RVII/server_scripts/botanypot.js`, `RVII/data/botanypotstiers/`, `RVII/data/botanypots/` | 148 lignes (26 custom, 16 shapeless) ; 48 plus 6 fichiers | Sols (9 corindons, 10 cruxes de Mystical Agriculture) et cultures propres (corindons, nipa, doutes, solnuts). |
| Hostile Neural Networks | `RVII/server_scripts/hostile_neural_networks.js`, `RVII/data/hostilenetworks/`, `RVII/startup_scripts/complete_prediction.js` | 467 lignes (232 aides) ; 116 modèles de données ; 116 objets "prédiction complète" | Modèles pour les mobs de mods, prédictions par dimension, évolution de modèle par une machine. |
| Machines Custom Machinery | `RVII/data/ragnamod_7/machines/` | 27 machines, 184 Ko de JSON | Table de craft 9x9 (82 composants), pupitre d'âmes, simulateur, fusion, usine à volontés, forge avancée, scinde-matière, etc. Chaque machine se fabrique avec un gabarit commun (voir 3.1). |
| Ajustements Mekanism, Create, IE, Occultism | `RVII/data/mekanism/recipes/`, `RVII/data/create/recipes/`, `RVII/data/immersiveengineering/recipes/`, `RVII/data/occultism/recipes/` | 108, 43, 57, 59 fichiers | Compatibilités de mods que ces mods ne livrent pas (sciage des bois BYG, broyage des roches Darker Depths, veines d'excavatrice, rituels des mineurs). |
| Commandes, événements, serveur | `RVII/server_scripts/gamerules.js`, `RVII/server_scripts/settings.js`, `RVII/data/ragnamod_7/functions/` | 3 et 6 lignes ; 106 fonctions | Une règle de jeu (progression de Twilight Forest coupée), les journaux de recettes, 98 fonctions de rituels d'Héphaïstos et une arène de boss. Un seul `onEvent('server.load')` dans tout le dossier. |
| Client (UI) | `RVII/client_scripts/` | 638 lignes, 0 écran | Uniquement JEI et infobulles. |
| Quêtes liées | `RVII/server_scripts/tags.js` (ligne du tag `ftbquests:crystal_blood_magic`), `RVII/assets/ftbquests/textures/` | 1 tag ; 352 images | Aucun script ne lit FTB Quests. Les liens sont indirects : 294 des 504 ids KubeJS déclarés en démarrage sont cités par le livre. |
| Ressources | `RVII/assets/` | 2 149 fichiers : 676 textures et 203 modèles `ragnamod_seven`, 352 images de quêtes, 216 textures de poulets, 186 retextures Ars Nouveau | Tout est visuel. Ne se porte pas. |

Systèmes originaux repérés (idées de conception, pas de code) : un **hub de progression en trophées** (un trophée par chapitre, 61 références dans `RVIIC/ftbquests/quests/chapters/progression.snbt`), les **âmes de boss et autels d'invocation** (6 boss ré-invocables), les **quatre cavaliers** (armures, armes, essences, lingots, arène), la **matière agglomérée** comme preuve de maîtrise de chaque mod, les **trois machines F, T, P**, le **skyblock** (607 lignes).

## 3. Techniques notables

### 3.1 Patrons réutilisables

1. **Table puis boucle** pour l'unification : une ligne par matériau (tag, rivaux, id retenu), une boucle qui fait `replaceInput` et `replaceOutput`. Réécriture pour KubeJS 2101 (à valider au boot, non testée) :
   ```js
   // table : [tag de référence, ids concurrents, id retenu]
   const UNIFICATION = [
     ['c:ingots/steel', ['mekanism:ingot_steel', 'immersiveengineering:ingot_steel'], 'immersiveengineering:ingot_steel']
   ]
   ServerEvents.recipes(event => {
     UNIFICATION.forEach(([tag, rivaux, retenu]) => {
       ;[`#${tag}`, ...rivaux].filter(id => id !== retenu).forEach(id => {
         event.replaceInput({}, id, retenu)
         event.replaceOutput({}, id, retenu)
       })
     })
   })
   ```
   Pour Ysora, la table remplace la liste de 127 lignes de RVII et sert aussi au contrôle de doublons (K1-04).
2. **Une fonction d'aide par type de machine, une table de matériaux** : RVII fait appeler 502 fois des fonctions comme "broyeur Create", "broyeur Mekanism", "broyeur IE" avec le même couple (entrée, sortie). Meilleure forme pour Ysora : une table `BROYEURS = [{ type, fabrique(entrée, sortie) }]` et une seule boucle, avec une colonne "ère minimale" pour ne pas ouvrir une machine avant son palier.
3. **Gabarit de recette de machine propre** : 21 machines Custom Machinery de RVII (`grep -c BCD` dans `RVII/server_scripts/custom_machinery.js`) utilisent la même forme `['ABA','BCD','ABA']` : A = un circuit commun, B = **une matière signature du mod que la machine représente**, C et D = contrôleur et écran communs. Une machine ne s'obtient donc qu'en ayant touché au mod concerné. C'est exactement la logique "composant d'ère plus matière d'une autre branche" déjà en place dans `YS/docs/recettes/refonte.md`.
4. **Infobulle pilotée par tag et par table** (réécriture, à valider) :
   ```js
   const ELEMENTS = { silver: ['Ag', 47, 'transition'], lead: ['Pb', 82, 'post_transition'] }
   ItemEvents.modifyTooltips(event => {
     Object.entries(ELEMENTS).forEach(([matiere, [symbole, z, famille]]) => {
       event.add([`#c:ingots/${matiere}`, `#c:dusts/${matiere}`, `#c:nuggets/${matiere}`],
         [Text.of(`${symbole} (${z})`).aqua(), Text.translatable(`gscore.element.${famille}`).gray()])
     })
   })
   ```
5. **Le pack de données comme couche de compatibilité** : tout ce qui manque entre deux mods est rajouté en JSON de données (`RVII/data/mekanism/recipes/`, `RVII/data/create/recipes/`, `RVII/data/immersiveengineering/recipes/`) plutôt qu'en script. Pour Ysora, c'est le bon format pour Gateways, HNN, Botany Pots, rituels et veines : pas de code, vérifiable par un boot.
6. **Source unique pour JEI et infobulles** : RVII répète les mêmes textes dans `infos.js` et `tooltips.js`. Ysora a déjà mieux (`YS/pack/overrides/kubejs/startup_scripts/obtention.js` lu par `YS/pack/overrides/kubejs/client_scripts/jei_info.js` et par le contrôle `YS/pack/overrides/kubejs/server_scripts/checks/jei_check.js`). À étendre, pas à remplacer.

### 3.2 Pièges de portage 1.18.2 / KubeJS 5 vers 1.21.1 / KubeJS 2101

| RVII (1.18.2) | Ysora (1.21.1) | Conséquence |
|---|---|---|
| `onEvent('recipes', e => ...)` | `ServerEvents.recipes(event => ...)` | Réécriture complète des scripts, pas de copie. |
| `onEvent('jei.hide.items', ...)`, `jei.information`, `jei.add.items`, `jei.remove.categories` | `RecipeViewerEvents.removeEntries`, `addInformation`, `addEntries`, `removeCategories` (classes vérifiées dans le jar KubeJS 2101.7.2) | JEI et autres visionneuses passent par le même événement. |
| `onEvent('item.tooltip', ...)` | `ItemEvents.modifyTooltips` (déjà utilisé dans `YS/pack/overrides/kubejs/client_scripts/tooltips.js`) | Idem. |
| `forge:ingots/x` | `c:ingots/x` | Tous les tags à renommer ; AlmostUnified les connaît déjà. |
| NBT d'objet `{...}` | composants de données | Les objets à NBT (modèles HNN, perles de Gateways, machines Custom Machinery) changent de forme. |
| `data/<ns>/recipes`, `loot_tables`, `functions`, `structures`, `advancements`, `tags/items` | `recipe`, `loot_table`, `function`, `structure`, `advancement`, `tags/item` (dossiers au singulier) | Un fichier posé au mauvais endroit est ignoré sans erreur. |
| Gateways 2.3.0 : `entities: [{entity}]`, modificateurs en clair | Gateways 5.1.0 : `type: gateways:normal`, `entities: [{type: gateways:standard, count, entity}]`, modificateurs typés (`gateways:attribute`, `add_multiplied_total`), récompenses `gateways:entity_loot` | Conversion mécanique, script possible. |
| HNN TS 1.0.0 : `type`, `base_drop: {item}`, `tier_data`, `data_per_kill` | HNN 6.5.1 : `entity`, `variants`, `base_drop: {id}`, `fabricator_drops` avec `optional`, `input` = `prediction_matrix` | Conversion mécanique, champs de paliers à abandonner. |
| Rituels d'Héphaïstos : 13 JSON plus 106 fonctions pour donner l'objet | Forbidden Arcanus 2.6.2 : le JSON porte un `result` de type `forbidden_arcanus:create_item` (45 fichiers `hephaestus_forge` dans le jar) | Les fonctions de RVII deviennent inutiles. |
| Custom Machinery 0.8.9, machines dans `data/ragnamod_7/machines/` | 0.10.75 : clés préfixées `custommachinery:` (`appearance`, `gui`), gabarits dans `data/custommachinery/machine/template/` du jar | Format changé : machines à refaire, pas à copier. Chemin exact des machines de pack à confirmer. |
| Armures et outils : `item.registry.armor_tiers` | `ArmorMaterialBuilder` et `ItemToolTiers` existent dans KubeJS 2101 (classes vérifiées) ; matériaux d'armure en 1.21 = registre de données | Faisable, API à lire avant d'estimer. |
| Butin : `entity.loot_tables` | LootJS 3.7.0 (déjà dans le pack) | Réécrire en LootJS. |
| Alchemistry : 143 aides de dissolveur pour ChemLib | Alchemistry 2.4.5 livre 1 352 recettes de dissolveur | Inutile à porter. |

## 4. Tableau de classement

Intérêt : 1 à 5 (apport pour Ysora). Effort : S (moins d'une demi-journée), M (environ une journée), L (plus). Faisabilité : oui, partiel ou non, avec la raison. "Déjà dans Ysora" : vérifié dans `YS/pack/overrides/kubejs` et `YS/pack/mods.lock.json`.

| # | Idée (RVII) | Domaine | Int. | Eff. | Faisabilité KubeJS 2101 / NeoForge 1.21.1 | Déjà dans Ysora ? | Lot |
|---|---|---|---|---|---|---|---|
| C01 | Table d'unification pilotée par table (127 remplacements) | unification | 4 | S | oui : `replaceInput` et `replaceOutput` ; mais les gagnants de RVII (Thermal 69 sur 127) sont absents d'Ysora | partiel : AlmostUnified avec priorités minecraft, kubejs, create, immersiveengineering, mekanism ; aucun `priority_overrides` | K1 |
| C02 | Contrôle des doublons après unification | unification | 4 | S | oui : lecture des tags au chargement serveur, patron de `YS/pack/overrides/kubejs/server_scripts/checks/jei_check.js` | non | K1 |
| C03 | Broyage et pressage dans toutes les machines équivalentes (502 lignes d'aide) | unification | 3 | M | partiel : types de recette 1.21 à relire ; ouvrir un broyeur avant son ère casse le palier | non | K1 |
| C04 | Conversion de blocs équivalents au tailleur de pierre (62) | unification | 1 | S | oui | AlmostUnified unifie et masque | aucun |
| C05 | Établi et bâton universels (`replaceInput` sur `crafting_table` et `stick`) | unification | 3 | S | oui, noms exacts des tags `c:` à confirmer par dump | non | K1 |
| C06 | Parité éthanol et huile végétale entre IE et PneumaticCraft (22 aides) | recettes | 2 | S | oui, formats 1.21 | non | K1 |
| C07 | Retraits ciblés de recettes de contournement (945 ids) | recettes | 5 | M | oui : `event.remove({id})` ; ids 1.21 à relire dans les jars | partiel : `redo` par machine clé, rien sur les tables de production | K1 |
| C08 | Table de minerais du laser de forage (38 aides) | recettes | 4 | M | oui : IF 3.6.39 lit `laser_drill_ore` (86 recettes d'origine) et `laser_drill_fluid` (5) | non : laser verrouillé par composant, table d'origine intacte | K1 |
| C09 | Table des mineurs Occultism (113 aides, 15 retraits) | recettes | 5 | M | oui : 194 recettes `occultism:miner` d'origine pondérées par tags `c:storage_blocks/*` (diamant, émeraude, débris antiques, iridium, uranium compris) | non : seul le livre de liaison du foliot est gardé (circuit organique) | K1 |
| C10 | Masquage JEI d'objets créatifs, démos, doublons (462) et fluides (6) | JEI | 4 | S | oui : `RecipeViewerEvents.removeEntries` ; liste Ysora à établir | partiel : AlmostUnified masque les doublons (`recipe_viewer_hiding`) | K1 |
| C11 | Catégories JEI parasites retirées (3) | JEI | 2 | S | oui : `removeCategories` ; cibles à voir en jeu | non | K1 |
| C12 | Objets ajoutés à JEI hors onglets (35) | JEI | 1 | S | oui : `addEntries` ; cibles Tinkers absentes | non | aucun |
| C13 | Pages d'information d'obtention (16) | JEI | 4 | S | oui : `addInformation` | oui pour `gscore:` et poulets (`GS_OBTENTION`), non pour les mods tiers | K1 |
| C14 | Infobulle chimique (symbole, numéro, famille ; 12 appels) | infobulles | 3 | S | oui : `ItemEvents.modifyTooltips` plus clés de langue | non | K1 |
| C15 | Infobulles d'obtention et avertissements (environ 7) | infobulles | 3 | S | oui | partiel : 26 objets `gscore:` | K1 (fusionnée avec C13) |
| C16 | Infobulle d'ère des machines clés (idée dérivée de RVII, "utilisez celle de tel mod") | infobulles | 4 | M | oui : données de `GS_MACHINES` dans `YS/pack/overrides/kubejs/server_scripts/checks/progression_check.js` | non | K1 |
| C17 | Recettes Lychee entre mods (14) | recettes | 3 | M | partiel : Lychee 6.5.3, syntaxe `block_interacting` et `item_inside` à relire | oui, ère 0 | K1 |
| C18 | Générateur d'animaux de Nature's Aura (13 recettes) | recettes | 3 | S | oui : type `naturesaura:animal_spawner`, champs 1.21 à relire | non | K1 |
| C19 | Dissolveur Alchemistry (59 custom, 143 aides) | recettes | 1 | S | inutile : 1 352 recettes dans le jar 1.21.1 | Alchemistry présent | aucun |
| C20 | Combineur et compacteur Alchemistry (6) : composé par éléments | recettes | 3 | M | partiel : éléments ChemLib absents du pack | non | aucun (réserve) |
| C21 | Graines Mystical Agriculture par rituels d'aura (107 shaped) | à paliers | 2 | M | oui | oui : `YS/pack/overrides/kubejs/server_scripts/recipes/mods/mysticalagriculture.js` | aucun |
| C22 | Singularités (121 objets, 122 aides Avaritia) | objets | 1 | M | partiel : AvaritiaNeo (MIT) existe, mais l'étude 2026-12-02 écarte Avaritia | non | aucun |
| C23 | Table de craft extrême 9x9 (41 recettes ; machine à 82 composants) | à paliers | 2 | L | partiel : format Custom Machinery changé | non | K2 (réserve) |
| C24 | Machines Custom Machinery propres (27, 3 351 lignes de recettes) | machines | 3 | L | partiel : mod présent en 0.10.75 avec ses addons Create et Mekanism ; machines à refaire ; modèles et GUI à produire | Custom Machinery présent, 0 machine | K2 (une seule) |
| C25 | Matière agglomérée par mod (24 plus 24 "tiny", machine de scission) | à paliers | 2 | L | oui | non | aucun |
| C26 | Quatre cavaliers (16 armures, 3 armes, essences, lingots, blocs, arène) | contenus | 4 | L | partiel : `ArmorMaterialBuilder` présent ; arène en fonction de données | non | K2 |
| C27 | Âmes de boss et autel d'invocation (6 invocations, 6 butins) | contenus | 4 | M | oui avec Gateways (déjà installé) ; Summoning Rituals existe en 1.21.1 (licence tous droits réservés) | non | K2 |
| C28 | Une gateway par créature et par taille (63 gateways, 33 recettes) | contenus | 5 | M | oui : format 5.1.0 (types explicites) | non : 0 gateway propre ; 3 recettes de perles d'origine refondues (3 `redo`) dans `YS/pack/overrides/kubejs/server_scripts/recipes/mods/gateways.js` | K2 |
| C29 | Catalyseurs de perle petit, moyen, grand (3 objets) | contenus | 4 | S | oui | non | K2 |
| C30 | Modèles HNN pour mods tiers (116 ; 28 manquants dans le jar et utiles à Ysora) | contenus | 4 | M | partiel : format 6.5.1 différent, ids d'entités à confirmer | HNN présent, 0 modèle propre | K2 |
| C31 | 116 prédictions complètes colorées | objets | 1 | S | oui | non | aucun |
| C32 | Machine d'évolution de modèle plus argile polymère | machines | 2 | M | non : progression des modèles refondue en 6.x, à vérifier | non | aucun |
| C33 | Trophées Trofers (61) | contenus | 3 | S | oui : Trofers 8.0.1 NeoForge, MIT ; **ajoute un mod** | non (seul `gscore:silence_trophy`) | K2 |
| C34 | Botany Pots : sols et cultures propres (26 recettes ; 9 corindons, 10 cruxes) | contenus | 4 | S | oui : format déjà présent dans Ysora (706 fichiers `data/botanypots/recipe/`) | non : aucun sol ni culture `gscore` | K2 |
| C35 | Rituels de la forge d'Héphaïstos (13 plus 106 fonctions) | contenus | 3 | S | oui, natif en 1.21.1 | Forbidden Arcanus présent, 0 rituel propre | K2 |
| C36 | Veines minérales IE propres (57 fichiers) | contenus | 3 | M | oui | non | K2 |
| C37 | Famille de matériau (lingot, pépite, bloc plus compactage ; 211 objets) | objets | 3 | S | oui : `StartupEvents.registry('item')` | partiel : `gscore:ysorite_ingot` sans pépite ni bloc | K2 |
| C38 | Fluides propres (25) | objets | 2 | S | oui | non | aucun (réserve) |
| C39 | Panneaux Solar Flux de rangs propres (328 lignes) | à paliers | 3 | M | non sans ajouter Solar Flux Reborn (tous droits réservés, 1.21.1 existe) | non | aucun (décision mod) |
| C40 | Mode skyblock (607 lignes, mod Skyblock Builder) | modes | 1 | L | non : Ysora est une station spatiale | non | aucun |
| C41 | Coeurs Baubley en butin (3 types) | butin | 2 | S | oui | Baubley Heart Canisters 1.5.0 présent, butin natif | aucun |
| C42 | Règle `tfEnforcedProgression` coupée | serveur | 2 | S | oui | non défini | aucun (décision de design) |
| C43 | Poulets par invocation (172 appels) | contenus | 1 | n/a | n/a | poulets Ysora par bains aviaires | aucun |
| C44 | Hub de progression en trophées (61 références) | quêtes | 4 | M | oui | non | liste Q (section 6) |

## 5. Liste retenue

Critères de vérification communs à toutes les entrées : `python tools/packtool.py boot` donne 369 OK, 0 FAIL, KubeJS 0 erreur, `invalid_items` vide (3 erreurs connues tolérées), `[GS-CHECK]` sans FAIL, `[GS-JEI]` sans manquant. Chaque entrée ajoute ci-dessous son critère propre. Conflits communs à surveiller : les recettes d'ère de `YS/docs/recettes/refonte.md` et le contrôle `YS/pack/overrides/kubejs/server_scripts/checks/progression_check.js`.

### 5.1 K1 : unification, nettoyage JEI, infobulles, recettes entre mods (ordre d'exécution conseillé)

| # | Entrée (idée RVII) | Fichiers Ysora à toucher | Risques | Critère de vérification propre |
|---|---|---|---|---|
| K1-01 | **Tables des mineurs Occultism par rang** (C09). Occultism 1.21.1 livre 194 recettes de mineur qui produisent diamant, émeraude, débris antiques, iridium, uranium. Ysora ne garde que le premier livre de liaison. RVII retire les siennes (15 ids) et recrée 113 entrées par rang. | `YS+/pack/overrides/kubejs/server_scripts/recipes/mods/occultism_miners.js` (retire `occultism:miner/*`, recrée une table par rang d'esprit : foliot ère 3, djinn ère 4, afrit ère 5, marid ère 6) ; mise à jour de la ligne Occultism de `YS/docs/recettes/refonte.md` | Contournement **probable, à confirmer en jeu** (aucun boot n'a été fait pour cette étude). Casse les quêtes qui demandent un minerai par mineur (voir A2). Les ids de recette viennent du jar, à relire. | Nouveau contrôle `[GS-CHECK]` : aucune recette `occultism:miner` ne produit un objet d'une ère supérieure à son rang ; boot commun |
| K1-02 | **Table de minerais du laser de forage** (C08). IF livre 86 recettes `laser_drill_ore` et 5 `laser_drill_fluid`. RVII recrée 38 entrées par appel d'aide (`laser_drill_ore.js`). | `YS/pack/overrides/kubejs/server_scripts/recipes/mods/industrialforegoing.js` (déjà : cadre, base à minerais, lentilles verrouillés) ; `YS+/pack/overrides/kubejs/server_scripts/recipes/mods/industrialforegoing_laser.js` | Les lentilles sont déjà verrouillées par ère dans `industrialforegoing.js` (16 occurrences de `lens`) : la table doit suivre ces ères. Ne pas ouvrir diamant et débris antiques avant l'ère 5. | `[GS-CHECK]` inchangé ; nouveau contrôle : chaque recette `laser_drill_ore` est rattachée à une lentille d'ère |
| K1-03 | **Priorités d'unification par matériau** (C01). Une seule pièce par matériau, choisie selon le rôle. | `YS/pack/overrides/config/almostunified/unification/materials.json` : ajouter `priority_overrides` (acier : IE ; laiton et zinc : Create ; osmium et uranium : Mekanism ; autres métaux d'ère 4 : Oritech ou NuclearCraft selon la ligne de `YS/docs/recettes/mods.md`) | Changer le mod retenu change la sortie de dizaines de recettes et l'id attendu par les quêtes (A2) : à décider avant Q0. | `[GS-UNIF]` (K1-04) sans doublon ; boot commun |
| K1-04 | **Contrôle de doublons `[GS-UNIF]`** (C02) : pour chaque tag `c:ingots`, `c:nuggets`, `c:dusts`, `c:plates`, `c:gears`, `c:rods`, `c:raw_materials`, `c:storage_blocks` d'un matériau suivi, liste les objets restants et leurs mods. | `YS+/pack/overrides/kubejs/server_scripts/checks/unif_check.js` (patron : `jei_check.js`) ; ligne ajoutée à `YS/tools/jei_check.py` ou nouveau `YS+/tools/unif_check.py` | Rhino refuse certains `const` redéclarés dans une boucle (note déjà dans `jei_check.js`). | Journal : `[GS-UNIF] n matériaux, m avec doublon` ; le script échoue si m dépasse la liste d'exceptions |
| K1-05 | **Masquage dans le visualiseur de recettes** (C10, C11) : objets créatifs (Mekanism, AE2, Draconic), démos de livres, objets de débogage, catégories parasites. 462 masquages d'objets chez RVII. | `YS+/pack/overrides/kubejs/client_scripts/recipe_viewer_hide.js` (`RecipeViewerEvents.removeEntries` et `removeCategories`) ; la liste est produite en listant les ids des jars du pack | Masquer un objet utilisé par une quête casse l'affichage de la quête : croiser avec `YS/quests-src/`. | Client : l'objet n'apparaît plus ; boot commun (script client seulement : pas d'effet serveur) |
| K1-06 | **Pages d'information et infobulles d'obtention pour les objets de mods tiers** (C13, C15) : ce que RVII fait en 16 pages et 7 infobulles (flux "poser le plat puis clic droit avec un bol", "jeter un composé chromatique à travers un phare"). Étendre `GS_OBTENTION` en `GS_OBTENTION_EXT` et faire lister par le contrôle les objets de mods tiers de la liste des quêtes sans recette visible. | `YS/pack/overrides/kubejs/startup_scripts/obtention.js`, `YS/pack/overrides/kubejs/client_scripts/jei_info.js`, `YS/pack/overrides/kubejs/server_scripts/checks/jei_check.js`, `YS/pack/overrides/kubejs/client_scripts/tooltips.js`, langues `YS/pack/overrides/kubejs/assets/gscore/lang/` | Textes FR et EN à écrire. Les objets d'Ex Deorum et de Farmer's Delight sont les premiers candidats. | `[GS-JEI] 0 manquant` étendu au périmètre élargi |
| K1-07 | **Infobulle d'ère des machines clés** (C16) : "Ère requise : 3, Biosphère" sur les machines listées par `GS_MACHINES` (dans RVII : "utilisez celle de tel mod"). Même table pour le contrôle et l'infobulle. | `YS/pack/overrides/kubejs/server_scripts/checks/progression_check.js` (sortir `GS_MACHINES` dans `YS+/pack/overrides/kubejs/startup_scripts/machines_eres.js`), `YS/pack/overrides/kubejs/client_scripts/tooltips.js`, langues | Une seule source de vérité : ne pas dupliquer la table. | `[GS-CHECK]` : même nombre de machines qu'avant le déplacement |
| K1-08 | **Infobulles scientifiques** (C14) : symbole, numéro atomique, famille sur les lingots, poussières et pépites des métaux d'Ysora. Cohérent avec le ton "science" du pack. | `YS/pack/overrides/kubejs/client_scripts/tooltips.js`, langues FR et EN | Faible. Ne pas écrire de formule fausse : table de 16 éléments relue. | Client |
| K1-09 | **Établi et bâton universels** (C05) plus **tags d'Ysora dans `c:`** (régolithe, ysorite) pour que les recettes des autres mods les acceptent. | `YS/pack/overrides/kubejs/server_scripts/tags/ysora.js` (14 lignes aujourd'hui), `YS+/pack/overrides/kubejs/server_scripts/recipes/universel.js` | `replaceInput` global touche toutes les recettes : tester sur le boot complet, noms de tags à confirmer. | Boot commun ; `[GS-CHECK]` |
| K1-10 | **Générateur d'animaux de Nature's Aura** (C18) pour les créatures de mods qui n'apparaissent pas naturellement dans Ysora (RVII : 13 recettes). | `YS/pack/overrides/kubejs/server_scripts/recipes/mods/naturesaura.js` | Ouvre des fermes de butin : limiter aux créatures d'ère 3 à 5 et au coût d'aura élevé. | Boot commun ; recette visible en JEI |
| K1-11 | **Recettes Lychee entre mods** (C17), ère 2 à 4 (RVII : 14 recettes "objet jeté dans l'eau", "clic sur un bloc"). | `YS/pack/overrides/kubejs/server_scripts/recipes/era2_hydrosphere.js` à `era4_magnetosphere.js` | Syntaxe Lychee 6.5.3 à relire dans le jar. | Boot commun |
| K1-12 | **Décraft Twilight et catégories parasites** (C11). RVII cache la catégorie de décraft de Twilight Forest. Dans Ysora, le décraft pourrait rendre des composants d'ère. | `YS+/pack/overrides/kubejs/client_scripts/recipe_viewer_hide.js` (partagé avec K1-05) ; liste noire de décraft dans la config de Twilight Forest si l'option existe | **À confirmer en jeu** : on ne sait pas si le décraft défait les recettes redo d'Ysora. | Essai en jeu documenté |
| K1-13 | **Parité des biocarburants IE et PneumaticCraft** (C06) : même liste de plantes pour les deux filières (RVII : 22 appels). | `YS+/pack/overrides/kubejs/server_scripts/recipes/mods/biocarburants.js` | Faible intérêt ; ne pas dépasser les rendements de l'ère 2. | Boot commun |
| K1-14 | **Broyage multi-machines des alliages seulement** (C03, version bornée). Ingot vers poussière pour les alliages d'Ysora dans les broyeurs de Create, IE, Mekanism, Occultism, avec une ère minimale par machine. | `YS+/pack/overrides/kubejs/server_scripts/recipes/broyage.js` (table `BROYEURS`) | Ouvre un chemin de recyclage : le limiter aux alliages sans minerai, pas aux minerais (sinon le gain d'ère est contourné). | Boot commun ; `[GS-CHECK]` |

### 5.2 K2 : contenus de données (ordre d'exécution conseillé)

| # | Entrée (idée RVII) | Fichiers Ysora à toucher | Risques | Critère de vérification propre |
|---|---|---|---|---|
| K2-01 | **Gateways propres : assauts des Dériveurs** (C28). 8 thèmes en 3 tailles (24 gateways) au lieu de 21 en 3 tailles. Thèmes à choisir parmi les mobs présents (vanille, Cataclysm, Mowzie, Iron's Spells, Twilight). Récompenses `gateways:entity_loot` plus butin d'ère. | `YS+/pack/overrides/kubejs/data/gateways/gateways/gscore/*.json` (format 5.1.0, voir 3.2) ; `YS/docs/03-architecture.md` (ère 2 à 5) | Équilibrage non testé ; butin d'entité qui ouvre des matières d'ère supérieure. Les 3 perles d'origine sont déjà refondues : ne pas les écraser. | Boot : 0 erreur de chargement de gateway dans le journal ; chaque gateway apparaît dans `/gateways` |
| K2-02 | **Catalyseurs et chaîne de perles** (C29) : 3 objets `gscore:catalyst_*` (petit, moyen, grand), puis une perle par gateway. RVII fabrique le moyen par Botania et le grand par Create Additions (recharge) : à adapter aux mods d'Ysora (Ars Nouveau, Powah, Create Additions). | `YS/pack/overrides/kubejs/startup_scripts/registry/items.js`, `YS/pack/overrides/kubejs/server_scripts/recipes/mods/gateways.js`, langues, textures `gscore` | 3 textures à fournir. Chaque recette doit exiger le composant de l'ère du thème. | `[GS-CHECK]` : perles et catalyseurs ont leur composant d'ère ; `[GS-JEI]` : objets avec recette |
| K2-03 | **Âmes de boss et assauts de boss** (C27) : butin d'une "âme" sur les boss de Cataclysm et d'Ysora, qui sert d'ingrédient d'une gateway de boss répétable. Pas de mod ajouté : on utilise Gateways, pas Summoning Rituals (tous droits réservés). | `YS/pack/overrides/kubejs/server_scripts/loot/` (LootJS), `YS+/pack/overrides/kubejs/data/gateways/gateways/gscore/boss_*.json`, `YS/pack/overrides/kubejs/startup_scripts/registry/items.js` | Boss multijoueur : vague de boss dans une gateway non testée. Les boss d'Ysora (Gardien du Cratère, Cœur du Silence) restent à usage unique. | Boot commun ; `[GS-JEI]` : âmes avec source déclarée |
| K2-04 | **Modèles Hostile Neural Networks pour les mods d'Ysora** (C30) : 28 modèles RVII utiles et absents du jar : Undergarden 12, Infernal Expansion 8, Cataclysm 3, vanilla 4 (abeille, panda, tortue, stray), Guardian de Gaïa 1. Conversion mécanique du format 1.18 vers 6.5.1 par script. Plus les mobs propres d'Ysora via le mod compagnon. | `YS+/pack/overrides/kubejs/data/hostilenetworks/data_models/*.json` ; `YS/pack/overrides/kubejs/server_scripts/recipes/mods/hostilenetworks.js` ; langues (`hostilenetworks.trivia.*`) | Les ids d'entités d'Infernal Expansion Redux peuvent différer de ceux de 1.18.2 ; chaque modèle faux est ignoré ou plante au chargement. | Boot : 0 erreur de modèle ; script `A3-hnn-diff.py` : 0 absent parmi les 28 |
| K2-05 | **Prédictions propres** : 2 ou 3 objets `hostilenetworks:*_prediction` (Undergarden, Ysora) plutôt que 116 prédictions complètes. | `YS/pack/overrides/kubejs/startup_scripts/registry/items.js`, langues | Faible. | `[GS-JEI]` |
| K2-06 | **Botany Pots : sols et cultures d'Ysora** (C34) : sol de régolithe et sol terraformé, culture de spiruline, cultures de cristaux d'ère, sols "crux" de Mystical Agradditions (RVII : 10 cruxes). Se place dans la Biosphère. | `YS+/pack/overrides/kubejs/data/botanypots/recipe/gscore/soil/*.json` et `.../crop/*.json` (même arborescence que les 706 fichiers existants) | Un sol qui accélère trop la croissance casse l'équilibre des cultures d'ère 3. Vérifier les catégories des pots de paliers (`botanypotstiers`). | Boot : 0 erreur de recette Botany Pots ; JEI montre les sols et cultures |
| K2-07 | **Trophées** (C33). Un trophée par ère (7), par grande œuvre (7), par boss majeur. Deux voies : ajouter Trofers 8.0.1 (MIT, +1 mod à faire valider) ou blocs KubeJS `gscore:trophy_*` (modèle commun). | selon le choix : `YS/pack/mods.toml` et `YS/pack/mods.lock.json` plus `YS+/pack/overrides/kubejs/data/trofers/...`, ou `YS/pack/overrides/kubejs/startup_scripts/registry/blocks.js` | **Décision de Nicolas** (ajout de mod). Le trophée sert aussi de récompense de quête et d'icône de chapitre (liste Q). | Boot commun ; objets visibles |
| K2-08 | **Rituels de la forge d'Héphaïstos** (C35) : 4 rituels pour des composants de la Résonance (RVII : 13 rituels et 106 fonctions ; les fonctions deviennent inutiles). | `YS+/pack/overrides/kubejs/data/forbidden_arcanus/forbidden_arcanus/hephaestus_forge/ritual/*.json` ; `YS/pack/overrides/kubejs/server_scripts/recipes/mods/forbidden_arcanus.js` | Chemin de données propre à FA 2.6.2 (vérifié dans le jar). Niveau de forge exigé à relier à l'ère. | Boot commun ; rituel visible en JEI |
| K2-09 | **Veines minérales d'Immersive Engineering** (C36) pour la "grande mine d'ysorite" de l'ère 2 et les minerais d'ère. | `YS+/pack/overrides/kubejs/data/immersiveengineering/recipe/mineral/*.json` ; `YS/docs/grandes-oeuvres.md` | Les veines décident ce que rend l'excavatrice : même risque de contournement que K1-01 (pas de diamant avant l'ère 5). | Boot commun ; `[GS-CHECK]` |
| K2-10 | **Familles de matériaux d'ère** (C37) : lingot, pépite, bloc et recettes de compactage pour l'ysorite et les matières de boss. Une fonction d'aide `famille(nom)` au lieu de 3 créations manuelles. | `YS/pack/overrides/kubejs/startup_scripts/registry/items.js`, `YS/pack/overrides/kubejs/startup_scripts/registry/blocks.js`, `YS/pack/overrides/kubejs/server_scripts/recipes/components_mecaniques.js`, langues | 3 textures par famille. | `[GS-JEI]` ; boot commun |
| K2-11 | **Épreuve des quatre champions** (C26), inspirée des quatre cavaliers : un champion par branche (technologie, magie, exploration, agriculture) avec armure, essence, lingot, arène. À placer en fin d'ère 5. | `YS/pack/overrides/kubejs/startup_scripts/registry/items.js` (armures : `ArmorMaterialBuilder`), `YS+/pack/overrides/kubejs/data/gscore/function/arene_champions.mcfunction` (dossier `function` au singulier), butin LootJS | **Effort L**, API d'armure à lire avant d'estimer. Dernier de la liste. Nom à choisir (éviter "Veilleurs" déjà pris par les villages). | Boot commun ; essai du combat en jeu |
| K2-12 | **Une machine Custom Machinery propre : la table de synthèse 9x9** (C23), pour le Noyau de Synthèse et le Moteur Stellaire (RVII : machine à 82 composants plus 41 recettes). Une seule, car le modèle et le GUI sont du travail visuel. | `YS+/pack/overrides/kubejs/data/gscore/table_synthese.json` (emplacement provisoire : le dossier des machines de pack de Custom Machinery 0.10.75 est à confirmer dans le jar) ; `YS/pack/overrides/kubejs/data/gscore/gscore/stellar_ring/` (anneaux déjà définis) | **Réserve**. Concurrence la logique des grandes œuvres (assemblage dans le monde) ; ne l'ouvrir que si le design le demande. Le mod compagnon prévoit une version Java. | Boot commun |

### 5.3 Idées refusées et pourquoi

| Idée RVII | Raison |
|---|---|
| Singularités (121 objets) et compresseur Avaritia | Remplissage (242 références dans un chapitre) ; Avaritia contourne la progression (étude 2026-12-02). |
| Matière agglomérée (24 plus 24 "tiny") | Preuve de maîtrise par mod : Ysora a déjà les grandes œuvres et les composants d'ère. |
| 116 prédictions complètes colorées | Une collection de 116 objets sans effet de jeu. Remplacé par K2-05. |
| Table de craft extrême 9x9 d'Avaritia | Contourne la progression ; la machine de remplacement est en réserve (K2-12). |
| Recettes Avaritia créatives (41 fichiers) | Objets créatifs : hors du jeu normal. |
| Mode skyblock (607 lignes) | Ysora est une station spatiale, pas un skyblock. |
| Dissolveur Alchemistry (143 aides) | Alchemistry 1.21.1 livre 1 352 recettes. |
| Graines Mystical Agriculture par rituels d'aura | Ysora a déjà refondu ces recettes par composants d'ère. |
| Poulets par invocation (172 appels) | Ysora a ses bains aviaires et son verrou d'ère (`YS/pack/overrides/kubejs/server_scripts/systems/chickens_era_guard.js`). |
| Tailleur de pierre entre blocs équivalents (62) | AlmostUnified unifie et masque. |
| Machine d'évolution de modèle HNN | La progression des modèles a changé en HNN 6.x. |
| Panneaux Solar Flux propres, mod Summoning Rituals | Mods à droits réservés qui s'ajouteraient ; Gateways et Powah couvrent le besoin. Décision de mod à part. |
| Thermal, FTB IC, Tinkers, Blue Skies, Beyond Earth, Hexerei (absent) | Mods absents d'Ysora, ou sans version 1.21.1 retenue. |
| Fonctions de rituels d'Héphaïstos (106) | Inutiles : le JSON 1.21.1 donne l'objet directement. |
| Règle `tfEnforcedProgression` coupée | Décision de design de Nicolas, pas un port ; laisser la valeur par défaut tant qu'elle n'a pas été jouée. |

## 6. Ce qui concerne les quêtes (Q0 à Q5)

Mesuré par `A3-quetes-refs.py` sur les 41 fichiers `.snbt` de `RVIIC/ftbquests/quests/`. Un id "propre" cité par le livre n'existe pas dans Ysora tant que son lot K2 n'est pas fait.

| Famille d'objets de RVII | Références | Chapitres | Décision pour les quêtes d'Ysora |
|---|---|---|---|
| Trophées `trofers:*` | 120 (61 dans `progression`, 59 dans `creative_stuff`) | `progression`, `creative_stuff` | Le hub de progression avec un trophée par chapitre est une bonne idée de présentation : à garder si K2-07 est validé, sinon icônes d'ère `gscore:`. Ne pas reprendre `creative_stuff` (objets créatifs). |
| Hostile Neural Networks | 45 (44 dans le chapitre HNN) | `hostil_neural_networks`, `progression` | Chapitre HNN d'Ysora à construire sur les modèles de K2-04 ; objets `hostilenetworks:data_model` à NBT à refaire en composants. |
| Gateways | 4 | `get_back_to_earth`, `miscellaneous` | Perles et petites gateways : à rattacher à K2-01 et K2-02 ; tâche sur la perle avec composant `gateways:gateway`. |
| Âmes de boss `ragnamod_seven:*_soul` | 15 | `miscellaneous` | À rattacher à K2-03 ; retirer l'âme de la vache Ghast (mod absent). |
| Quatre cavaliers | 40 | `end_game` | À rattacher à K2-11 si retenu ; sinon retirer. |
| Machines Custom Machinery | 33 | 11 chapitres dont `end_game` 7, `alchemistry` 4, `blood_magic` 4 | Remplacer par la vraie machine du mod concerné ; seule la table de synthèse (K2-12) pourrait revenir. |
| Singularités | 242 (240 dans `extended_crafting`) | `extended_crafting` | Chapitre sans équivalent : à remplacer par les grandes œuvres et le Moteur Stellaire. Ne rien reprendre. |
| Matière agglomérée | 73 | `end_game`, `tiny_agglomerate` | Ne rien reprendre. |
| Poulets | 448 | `chickens` | Hors périmètre K : couvert par A1 et A2 (poulets d'Ysora). |

Autres pistes pour Q0 : (1) 26 tâches de RVII passent par `itemfilters:tag` ("n'importe lequel de ces objets") ; le générateur `YS/tools/quests.py` doit supporter un filtre par tag `c:` avant Q1. (2) Le seul tag lié aux quêtes dans RVII est `ftbquests:crystal_blood_magic` : le patron "un tag par choix d'objets équivalents" est utile aux quêtes d'Ysora et ne demande qu'un tag KubeJS. (3) 294 des 504 ids KubeJS déclarés par RVII sont cités par son livre : bon indicateur qu'un objet propre sans quête n'existe pas, et qu'un objet propre cité par une quête doit avoir une recette JEI (contrôle `[GS-JEI]`).

## 7. Vérification

Sorties relevées le 2026-12-13 (commandes de la section 1) :

1. Chemins cités (`A3-verif-chemins.py`) : `92 chemins cités, 92 corrects, 0 manquants`.
2. Inventaire (`A3-inventaire.py`) : startup 894 lignes, client 638, server 12 300, soit 13 832 (= `wc -l`) ; server : 225 shaped, 173 shapeless, 407 custom, 16 fours, 2 686 appels d'aide, 133 `replace` ; données 1 373 fichiers, ressources 2 149.
3. Tirets cadratins et demi-cadratins dans ce fichier : 0.

## 8. Questions ouvertes

1. Trofers (+1 mod, MIT) ou blocs KubeJS `gscore:trophy_*` pour K2-07 ?
2. Autoriser un boot de contrôle pour confirmer K1-01 (mineurs Occultism) et K1-12 (décraft Twilight) avant d'écrire les tables ?
3. Priorités d'unification (K1-03) : qui tranche avant Q0, puisque l'id retenu (acier, nickel, argent) apparaît dans les quêtes ?
4. K2-11 (épreuve des quatre champions) : faut-il la garder ou la reporter après la mission ?
