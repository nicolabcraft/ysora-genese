# Phase 1 : concepts

Point de départ : *Galactic Science* 1.7.0 (Minecraft 1.7.10, Forge). Le pack d'origine fait démarrer le joueur sur la Lune, tamise le régolithe (Ex Nihilo / Ex Astris), puis monte en technologie (Galacticraft, NuclearCraft, Minechem, EnderIO, RFTools) avec un livre HQM. Son identité : **survivre et industrialiser un astre mort par la science**.

La refonte garde cette identité et la pousse au niveau d'un grand pack : un monde qui change réellement avec la progression, une histoire, des systèmes propres au pack.

Trois directions sont proposées. Elles partagent la même base technique (voir `02-etude-technique.md`), seul le cœur du jeu change.

---

## Concept A : « Genèse » (terraformation d'un monde mort) — recommandé

**Pitch.** Le vaisseau-colonie *Méridienne* s'est écrasé sur Ysora, une planète morte : pas d'eau, pas d'air respirable, pas de vie, un sol de régolithe gris. Le joueur sort de cryogénie seul, avec VESTA, l'IA du vaisseau, réduite à un module de secours. Sous le régolithe dorment les ruines d'une civilisation disparue, les **Architectes**, et au cœur du cratère d'impact, une machine colossale à moitié enterrée : le **Cœur de Genèse**.

**Ce qui le rend unique.** Le monde évolue vraiment. Chaque palier du Cœur de Genèse transforme la planète, et ces changements sont des mécaniques, pas un décor :

| Palier | Effet sur le monde | Ce que ça débloque |
|---|---|---|
| 0. Monde mort | Régolithe, pas d'eau, nuits glaciales, tempêtes solaires fréquentes | Tamisage, récupération d'épave, énergie solaire et thermique |
| 1. Atmosphère | Ciel bleu autour des pylônes, oxygène local | Premières cultures sous serre, combustion |
| 2. Hydrosphère | La pluie existe, l'eau devient renouvelable | Agriculture, Create à eau, chimie |
| 3. Biosphère | Herbe, arbres, animaux dans la zone terraformée | Élevage, magie naturelle, mobs |
| 4. Magnétosphère | Fin des tempêtes solaires, l'électronique fine devient fiable | Électronique avancée, AE2 complet |
| 5. Éveil | Les Portes des Architectes s'activent | Dimensions-planètes, boss majeurs |
| 6. Synthèse | Le noyau de la planète répond | Endgame, Moteur Stellaire |

La terraformation est **locale et extensible** : des pylônes étendent la zone vivante autour de la base. Hors zone, la planète reste hostile, donc l'exploration garde un coût.

**Histoire.**
- *Contexte* : la colonie devait préparer Ysora pour 40 000 colons en sommeil dans l'orbite. Le crash a tout coupé.
- *Objectif* : rendre la planète habitable et réveiller la flotte, puis comprendre pourquoi les Architectes ont échoué au même endroit.
- *Mystère* : les Architectes avaient déjà terraformé Ysora. Quelque chose a éteint leur monde : le **Silence**, un phénomène qui dévore l'énergie des étoiles. Leur soleil faiblit encore.
- *Révélations par étapes* : les Échos (enregistrements holographiques des Architectes) racontent leur chute ; VESTA récupère des fragments de mémoire qui montrent que le crash n'était pas un accident ; le Consortium Hélion savait.
- *Finalité* : bâtir le **Moteur Stellaire**, rallumer l'étoile et affronter le Cœur du Silence. Après la fin : cartographie galactique, contrats infinis, planètes générées.

**Personnages et factions.**
- **VESTA**, IA du vaisseau : guide, voix du livre de quêtes, fil rouge narratif.
- **Consortium Hélion** : la compagnie qui finance la colonie. Contrats, crédits, réputation, boutique. Ambigu.
- **Les Échos** : consciences résiduelles des Architectes. Ouvrent la branche magie (la « Résonance »).
- **Les Dériveurs** : pillards, survivants d'une colonie précédente oubliée. Ennemis puis alliés possibles.

**Fusion des branches.** La technologie est la science humaine, la magie est la science des Architectes (Résonance). L'endgame exige les deux : la Synthèse.

---

## Concept B : « Les Portes d'Orion » (archéologie stellaire)

**Pitch.** Le joueur est archéologue sur une station-relais abandonnée, au centre d'un réseau de Portes stellaires des Architectes. Chaque Porte réparée ouvre une planète-dimension avec son thème, ses ressources, son donjon et son gardien.

**Force** : exploration très riche, structure en « mondes » claire, proche de la diversité de Ragnamod.
**Faiblesse** : la base reste un hub fixe, le monde ne change pas, l'identité repose sur le contenu des dimensions.

---

## Concept C : « Station Zéro » (survie orbitale)

**Pitch.** Une station orbitale en ruine flotte dans le vide. Le joueur la répare module par module, capture des astéroïdes et vend sa production à des corporations par contrats, avant de descendre sur des planètes.

**Force** : contraintes fortes, économie de contrats, sensation de construire une infrastructure.
**Faiblesse** : départ très proche d'un skyblock ou d'un StoneBlock, risque de « déjà vu ».

---

## Recommandation

**Concept A, enrichi par B.** Le Cœur de Genèse donne au pack sa mécanique identitaire (comparable en ambition au World Engine de StoneBlock 4, sans le copier : ici c'est la planète elle-même qui change). Les Portes des Architectes de B deviennent la couche d'exploration au palier 5. Les contrats de C deviennent le système Hélion.

Nom du pack : **Ysora : Genèse** (nom de travail jusqu'au 2026-12-02 : « Galactic Science : Genèse »).

## Systèmes exclusifs prévus (mod compagnon `gscore` + KubeJS)

1. **Cœur de Genèse** : multibloc à paliers, consomme matériaux, énergie et essences ; chaque palier modifie les règles du monde.
2. **Pylônes de terraformation** : étendent la zone vivante (biome réécrit, blocs convertis progressivement).
3. **Archives des Architectes** : fragments de données trouvés en exploration, décodés dans un Décodeur ; ils débloquent des recherches, donc des recettes.
4. **Contrats Hélion** : tableau de commandes tournantes, crédits, réputation par paliers, boutique.
5. **Événements planétaires** : tempêtes solaires (brouillent l'électronique, boostent le solaire), pluies de météorites (matériaux rares), aurores de Résonance (magie).
6. **Portes des Architectes** : multibloc qui ouvre les dimensions-planètes, une adresse à reconstituer par planète.
7. **Boss à mécaniques** : le Gardien du Cratère, la Reine des Dériveurs, les gardiens de planètes, le Cœur du Silence.
