# Phase 3 : architecture de la progression

Concept retenu : **A, Genèse** (choix de Nicolas, 2026-12-01). Langues : français et anglais.

Ce document est la référence de game design. Les scripts KubeJS, les quêtes et le mod compagnon l'implémentent ; quand ils divergent, on corrige l'un ou l'autre ici d'abord.

## 1. Boucle principale

```
explorer / récupérer  ->  transformer (machines, magie)  ->  nourrir le Cœur de Genèse
        ^                                                          |
        |                                                          v
   nouvelles zones, boss, planètes   <-   le monde change (palier suivant)
```

Chaque palier du Cœur de Genèse change une règle du monde. Ce changement ouvre la branche suivante. Les branches technologie, magie, exploration et agriculture avancent en parallèle, mais chaque palier exige des matériaux de plusieurs branches : impossible de finir en ne jouant qu'une seule voie.

## 2. Les ères (paliers du Cœur de Genèse)

| Ère | Palier | Règle du monde | Technologie | Magie (Résonance) | Exploration et combat | Durée visée |
|---|---|---|---|---|---|---|
| 0. Naufrage | 0 | pas de pluie, l'eau versée s'évapore, aucun animal, tempêtes solaires | tamis et creusets (Ex Deorum), outils de silex, recettes dans le monde (Lychee) | aucune | épave de la *Méridienne*, cratère | 2 à 4 h |
| 1. Atmosphère | 1 | ciel plus clair, cultures sous serre possibles | Create (andésite, laiton), premiers moulins à vent | premiers Échos (indices) | grottes de régolithe, épaves secondaires | 5 à 10 h |
| 2. Hydrosphère | 2 | pluie, l'eau redevient plaçable | Immersive Engineering (acier, coke, électricité), PneumaticCraft (pression, pétrole), Create Additions | Ars Nouveau (source, glyphes de base) | ruines des Architectes, assauts des Dériveurs (Gateways) | 10 à 20 h |
| 3. Biosphère | 3 | animaux, herbe et arbres dans les zones terraformées | Mekanism (traitement x3), Industrial Foregoing, Farmer's Delight | Occultism, Ars avancé, Mystical Agriculture paliers 1 et 2 | premier boss majeur : **le Gardien du Cratère** | 20 à 40 h |
| 4. Magnétosphère | 4 | fin des tempêtes solaires, l'électronique fine fonctionne | AE2, Powah, NuclearCraft (fission), Alchemistry, Oritech | Iron's Spells, Malum | Ad Astra : fusées vers les lunes d'Ysora ; boss de Cataclysm | 40 à 80 h |
| 5. Éveil | 5 | les Portes des Architectes s'activent | Mekanism fusion, AE2 avancé, Hostile Neural Networks | Mystical Agriculture paliers 3 à 5, Apotheosis avancé | **Sylve** (Twilight Forest), le Vide (End), donjons de planète | 80 à 150 h |
| 6. Synthèse | 6 | le noyau d'Ysora répond | Draconic Evolution (réacteur, chaos), Moteur Stellaire | magie et technologie fusionnées | **le Cœur du Silence**, boss final | 150 h et plus |

Après la Synthèse : cartographie galactique (contrats infinis, défis de Gateways de rang supérieur, records d'usine).

## 3. Mécanismes de verrouillage

On ne bloque pas avec des recettes arbitraires. Quatre leviers, du plus naturel au plus strict :

1. **Règles du monde** (mod compagnon) : sans pluie ni eau plaçable, une grande partie de Mekanism, de l'agriculture et d'IE ne tourne pas à grande échelle. Sans animaux, pas de cuir, laine, élevage. Les tempêtes solaires coupent l'électronique fine.
2. **Composants d'ère** : chaque ère a un composant pivot fabriqué seulement avec des matériaux de l'ère et d'au moins deux branches (tableau 4). Les machines clés des mods suivants exigent ce composant.
3. **Ressources planétaires** : matériaux trouvés seulement dans une dimension, un donjon ou sur un boss (tableau 6).
4. **Progrès de palier** : `gscore:genesis/stage_N`, accordés par le mod, lisibles par FTB Quests et KubeJS, pour les rares cas où rien d'autre ne suffit (ex. graines Mystical Agriculture de palier 5).

Contournements à fermer (liste vivante, vérifiée dans le chapitre équilibrage) :
- Mystical Agriculture : graines de ressource avancées derrière les composants d'ère, essence de palier 5 derrière la Synthèse.
- Industrial Foregoing (laser de forage) : lentilles et cadre derrière la Magnétosphère.
- Ex Deorum : pas de diamant, ni de minerai de fin de partie au tamis.
- Mekanism (cloneur, antimatière) et Draconic : derrière les ressources planétaires.
- Duplication par Create (lavage, broyage) : rendements revus pour rester sous Mekanism.

## 4. Composants d'ère (ébauche, ids KubeJS `gscore:`)

| Ère | Composant pivot | Fabrication (résumé) | Débloque |
|---|---|---|---|
| 0 | Plaque de coque récupérée | ferraille de l'épave + silex, marteau | outils, tamis renforcé, premier moulin |
| 1 | Mécanisme atmosphérique | laiton Create + verre de régolithe + filtre de charbon | Cœur palier 1, Create avancé |
| 2 | Circuit à lampes | acier IE + tube à vide (four à arc) + cuivre | machines IE électriques, Ars (source) |
| 2 | Cellule de pression | plastique PneumaticCraft + acier | drones, raffinerie |
| 3 | Circuit organique | circuit à lampes + biomasse (Industrial Foregoing) + source Ars | Mekanism avancé, Occultism |
| 4 | Processeur ionique | silicium AE2 + osmium + aimant (NuclearCraft) | AE2 complet, Powah, fission |
| 4 | Alliage de Résonance | métal + essence de Malum + gemme d'Iron's Spells | sorts avancés, armures |
| 5 | Fragment d'Architecte décodé | fragment d'archive + décodeur | Portes, Draconic, fusion |
| 6 | Noyau de Synthèse | chaos Draconic + alliage de Résonance + matière des Portes | Moteur Stellaire |

Les recettes exactes vivent dans `pack/overrides/kubejs/server_scripts/` et sont décrites dans `docs/recettes/`.

## 5. Matériaux d'Ysora (nouveaux)

- **Régolithe** (`gscore:regolith`) : sol de la planète, base du tamisage.
- **Pierre de régolithe** et sa version pavée : la « pierre » du monde.
- **Glace de régolithe** : seule source d'eau de l'ère 0 (tamisage, fondue au creuset).
- **Ferraille de la Méridienne** : butin de l'épave et du tamisage, premier métal.
- **Spiruline** : algue cultivée en tonneau d'eau, nourriture de l'ère 0.
- **Ysorite** : minerai propre à Ysora, apparaît en profondeur à partir de l'Hydrosphère (pluie et érosion), base de l'alliage de Résonance.
  Dans les grandes œuvres (`docs/grandes-oeuvres.md`), l'**ysorite** est aussi un lingot forgé au four à arc d'Immersive Engineering (acier, nickel, coke) : il sert à la grande mine de l'ère 2, sans lien avec le minerai. Choix de Nicolas (2026-12-02) : l'alliage reste tel quel.

## 6. Boss et dimensions

| Boss | Où | Ère | Mécaniques visées | Butin indispensable |
|---|---|---|---|---|
| Gardien du Cratère (mod compagnon) | fond du cratère, invoqué par le Cœur au palier 3 | 3 | 3 phases : bouclier de régolithe à briser par explosion, tempête solaire locale, pylônes à détruire | Cœur de Gardien (palier 4) |
| Reine des Dériveurs (Gateways + mod compagnon) | portail d'assaut | 3 et 4 | vagues, renforts, rançon | plans de fusée |
| Ignis, Harbinger, Leviathan (Cataclysm) | structures du Nether et des lunes | 4 et 5 | boss existants | matériaux de Résonance |
| Gardiens de Sylve (Twilight Forest) | Sylve | 5 | progression d'origine du mod | trophées pour les Portes |
| Ender Dragon, renommé Gardien du Vide | le Vide | 5 | | œuf pour Draconic |
| Cœur du Silence (mod compagnon) | dimension finale | 6 | combat d'équipe, mécaniques d'énergie | fin de l'histoire |

| Dimension | Accès | Rôle |
|---|---|---|
| Ysora (overworld modifié) | départ | planète à terraformer |
| Lunes et planètes d'Ad Astra (renommées) | fusée, ère 4 | ressources d'espace, oxygène, gravité |
| Nether, renommé Manteau d'Ysora | Porte des Architectes, ère 3 | ressources thermiques |
| Sylve (Twilight Forest) | Porte, ère 5 | exploration, boss |
| le Vide (End) | Porte, ère 5 | Draconic |
| le Silence | Moteur Stellaire, ère 6 | fin |

## 7. Systèmes exclusifs : plan de réalisation

| Système | Outil | Jalon |
|---|---|---|
| État de la planète, paliers, progrès | mod compagnon | 1 |
| Cœur de Genèse (exigences en datapack) | mod compagnon | 1 |
| Effets du monde (pluie, eau, animaux, tempêtes) | mod compagnon | 1 |
| Blocs d'Ysora (régolithe) | mod compagnon | 1 |
| Génération du monde mort | datapack (preset de monde, bruit, biomes) | 2 |
| Pylônes de terraformation (zone vivante qui s'étend) | mod compagnon | 2 |
| Épave de départ | structure NBT + mod compagnon | 2 |
| Archives des Architectes et décodeur | mod compagnon + KubeJS | 3 |
| Contrats Hélion, crédits, réputation | FTB Quests répétables puis terminal Java | 3 |
| Portes des Architectes | mod compagnon | 4 |
| Boss à mécaniques | mod compagnon + GeckoLib + Blockbench | 4 à 6 |

## 8. Livre de quêtes

Généré depuis `quests-src/` par `tools/quests.py`. Voix : VESTA. Chapitres prévus :

| Groupe | Chapitres |
|---|---|
| Histoire | Prologue (le crash), Ère 0 à Ère 6 : un chapitre par palier, fil narratif et objectifs du Cœur |
| Technologie | Mécanique (Create), Industrie (IE), Pression (PneumaticCraft), Chimie et minerais (Mekanism), Atome (NuclearCraft, Alchemistry), Énergie (Powah, générateurs), Stockage (AE2), Logistique, Draconic |
| Résonance | Source (Ars), Esprits (Occultism), Âmes (Malum), Sorts (Iron's Spells) |
| Survie et vie | Ravitaillement, Agriculture, Élevage, Ressources renouvelables |
| Exploration | Ysora, l'Espace (Ad Astra), Sylve, le Vide, Archives des Architectes |
| Combat | Équipement, Assauts, Boss |
| Hélion | Contrats (répétables), Réputation |

Règles d'écriture : chaque quête apprend quelque chose ou fait avancer l'histoire ; pas de « fabriquer 64 fois » sans raison d'usine ; les quêtes d'usine demandent un débit ou une quantité qui force l'automatisation ; récompenses utiles (pas de surcharge d'objets).

## 9. Contenus de données du lot K2 (Gateways, HNN, Botany Pots, trophées)

Ces contenus sont des données et de petits scripts KubeJS, rangés dans des fichiers `k2_*` ou des dossiers `gscore/` pour ne pas se mêler au reste. Leurs textes sont dans `assets/gscore_k2/lang/{fr_fr,en_us}.json`.

| Contenu | Ère | Comment l'obtenir | Fichiers |
|---|---|---|---|
| Catalyseurs de brèche petit, moyen, grand (`catalyst_small`, `catalyst_medium`, `catalyst_large`) | 2, 3, 4 | établi (circuit à lampes) ; appareil d'enchantement d'Ars Nouveau (circuit organique) ; énergisation Powah (processeur ionique et alliage de Résonance) | `recipes/gateways_deriveurs.js` |
| 24 assauts des Dériveurs (`gateways:gscore/<thème>_<taille>`, 8 thèmes en 3 tailles) et leurs perles `gscore:gateways/<assaut>` | 2 à 5 selon le thème | perle fabriquée avec le catalyseur de sa taille et le composant de l'ère la plus haute entre le thème et le catalyseur | `data/gateways/gateways/gscore/`, `recipes/gateways_deriveurs.js` |
| 6 âmes de boss (`soul_ignis`, `soul_monstrosity`, `soul_maledictus`, `soul_ender_guardian`, `soul_harbinger`, `soul_ancient_remnant`) | 4 (trois premières), 5 (trois autres) | butin garanti du boss de Cataclysm | `loot/ames_de_boss.js` |
| 6 assauts de boss (`gateways:gscore/boss_<boss>`), perle `gscore:gateways/boss_<boss>` | 4 ou 5 | perle fabriquée avec l'âme du boss, trois composants de l'ère et un catalyseur grand ; l'assaut ne donne pas le butin du boss (pas de boucle) | `data/gateways/gateways/gscore/boss_*.json` |
| 24 modèles Hostile Neural Networks, prédictions `undergarden_prediction` et `cataclysm_prediction` | 5 | chambre de simulation (modèle sur la matrice de la puce) | `data/hostilenetworks/data_models/gscore/` |
| Culture de spiruline et arbuste sec en pot (Botany Pots) sur sol de régolithe | 3 | graines de spiruline, pot sur sol d'eau ou de régolithe | `data/botanypots/recipe/gscore/`, `data/gscore/tags/item/botany/` |
| 21 trophées décoratifs Trofers (`gscore:naufrage` à `gscore:ancient_remnant`, composant `trofers:trophy`) | 0 à 6 | récompense de quête, butin du Gardien du Cratère, ou fabrication avec l'âme d'un boss de Cataclysm | `data/gscore/trofers/`, `recipes/k2_trophees_familles.js`, `config/trofers/general.json5` |
| 4 rituels de la forge d'Héphaïstos (alliage de Résonance, doublé par une âme de boss) | 4 et 5 | forge de Forbidden Arcanus, niveau 2 à 4 | `data/forbidden_arcanus/.../hephaestus_forge/ritual/gscore/` |
| Veines d'Immersive Engineering `ysoritic_seam`, `meridian_wreck`, `regolith_ice_pocket` ; quatre veines d'origine réécrites sans diamant, émeraude ni débris antiques | 2 | échantillon de carotte et pompe de forage | `data/immersiveengineering/recipe/` |
| Famille de l'alliage de Résonance : `resonance_alloy_nugget`, `resonance_alloy_block` | 4 | recettes de compaction (pépite, alliage, bloc) | `recipes/k2_trophees_familles.js` |

Choix tenus : aucune recette, veine ou table de butin ne donne un objet d'une ère supérieure à la sienne ; la famille de l'ysorite n'est pas faite (le contrôle `GS_MACHINES` exige de l'acier dans toute recette de `ysorite_ingot`, une compaction inverse le ferait échouer). L'épreuve des quatre champions (K2-11) et la table de synthèse 9 x 9 (K2-12) ne sont pas faites.
