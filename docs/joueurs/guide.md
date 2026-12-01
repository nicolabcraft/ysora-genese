# Guide du joueur : Galactic Science : Genèse

Pack pour Minecraft 1.21.1, NeoForge 21.1.268. Version du pack : 0.1.0, encore en développement. La dernière section liste ce qui n'est pas encore dans le pack.

Ce guide dit où aller et quoi viser. Il ne remplace pas le livre de quêtes (le Journal de VESTA), qui explique chaque geste.

## 1. L'histoire en une page

Le vaisseau-colonie *Méridienne* s'est écrasé sur Ysora. La planète est morte : pas d'eau, pas de pluie, pas d'animaux, un sol de poussière grise appelé régolithe. Vous sortez seul de la capsule cryogénique. VESTA, l'IA du vaisseau, ne tourne plus que sur un module de secours. Elle vous parle dans le livre de quêtes.

Au fond du cratère d'impact repose une machine qui n'a rien d'humain : le Cœur de Genèse. Sous le sol dorment les ruines d'une civilisation disparue, les Architectes. Eux aussi avaient fait vivre cette planète. Quelque chose les a éteints.

Votre but : rendre Ysora habitable, palier par palier, en nourrissant le Cœur. Le reste se découvre en jouant. Méfiez-vous des messages du Consortium Hélion, qui finance la colonie. Il est très poli.

## 2. Les premières heures, pas à pas

Le livre de quêtes suit ce chemin. Ouvrez-le dès le réveil. Le chapitre « Ère 0 : Naufrage » compte 26 quêtes.

1. **Réveil dans l'épave.** À la création d'un monde neuf, vous apparaissez près de la capsule cryogénique, dans le cratère de la *Méridienne*. Fouillez les barils : rations, ferraille, silex, ficelle. Chaque joueur a son propre butin (Lootr). La première quête donne aussi une caisse d'amorçage : 8 ferrailles de la Méridienne, 4 silex, 4 ficelles, 16 planches de chêne, 4 bûches de chêne, 8 bâtons et 3 rations de survie.
2. **Le régolithe.** Ramassez 16 blocs de régolithe (`gscore:regolith`). C'est la base de tout. Faites une pioche en bois, cassez de la pierre de régolithe pour obtenir de la pierre pavée de régolithe, puis un marteau (Ex Deorum).
3. **La plaque de coque et le tamis.** La plaque de coque est le premier composant du pack. Elle sert à faire le tamis en chêne. Il faut ensuite une maille de ficelle pour tamiser.
4. **Tamiser le régolithe.** Le tamis donne de la ferraille de la Méridienne, du silex, de la glace de régolithe, des spores de spiruline, des cailloux et, plus rarement, des morceaux de minerai de fer et de cuivre. La maille de silex, plus tard, donne de meilleurs résultats.
5. **L'eau par la glace.** Il n'y a pas d'eau sur Ysora. Tamisez de la glace de régolithe, fondez-la dans un creuset en chêne (sans source de chaleur), puis récupérez un seau d'eau. Avant le palier 2, l'eau d'un seau versé au sol s'évapore. Gardez-la dans des creusets et des tonneaux.
6. **La spiruline.** Placez un tonneau en chêne, mettez-y de l'eau et des spores. Vous obtenez de la spiruline, votre nourriture de survie. Elle sert aussi à fabriquer des barres nutritives et du compost, donc de la terre.
7. **Métal et verre.** Tirez des lingots de fer de la ferraille, construisez un four, faites du verre de régolithe. Le filtre à charbon et le blindage de coque sont les deux dernières pièces à fabriquer.
8. **Le signal du cratère.** Quand le verre et le blindage sont faits, VESTA vous remet un Cœur de Genèse. Posez-le. La quête « Le Cœur de Genèse » ouvre l'Ère 1.

## 3. Les paliers et ce qu'ils changent

Le Cœur de Genèse a six paliers. Pour monter d'un palier, il faut lui livrer des objets et de l'énergie (FE). Le Cœur affiche ce qui manque : clic droit main vide. Les objets se donnent par clic droit, ou par tuyaux et câbles.

Quand tout est livré, une séquence démarre. Le palier monte pour **tous les joueurs du monde**.

| Palier | Nom | Ce qui change dans le monde | Énergie demandée par le Cœur |
|---|---|---|---|
| 0 | Naufrage | Monde mort : pas de pluie, eau du seau évaporée, pas d'animaux, tempêtes solaires | aucune |
| 1 | Atmosphère | Les pylônes de terraformation fonctionnent : le sol mort devient steppe autour d'eux | 0 FE |
| 2 | Hydrosphère | La pluie revient, l'eau du seau reste en place | 100 000 FE |
| 3 | Biosphère | Les animaux réapparaissent. Autour des pylônes : prairie, puis forêt | 1 000 000 FE |
| 4 | Magnétosphère | Fin des tempêtes solaires | 10 000 000 FE |
| 5 | Éveil | Les Portes des Architectes s'ouvrent vers le Vide et Sylve | 100 000 000 FE |
| 6 | Synthèse | Dernier palier du Cœur | 1 000 000 000 FE |

Chaque palier exige les composants de l'ère, fabriqués à partir de plusieurs branches. Aucune voie ne suffit seule. Les quêtes d'Histoire (un chapitre par ère) donnent le fil. Les quêtes de branches enseignent les mods nécessaires.

Détails utiles :
- Les progrès `gscore:genesis/stage_1` à `stage_6` sont accordés à chaque palier. Les quêtes s'en servent.
- Il n'existe qu'un seul Cœur par planète, dans le monde principal.
- La terraformation reste locale : hors de la zone des pylônes, Ysora reste morte.

## 4. Les branches du livre de quêtes

Le livre compte 7 groupes. Les chapitres d'Histoire suivent les ères. Les autres chapitres s'ouvrent quand une quête précise est faite.

| Groupe | Chapitre | Sujet | S'ouvre après la quête |
|---|---|---|---|
| Histoire | Ère 0 à Ère 6 | le fil du Cœur de Genèse | l'ère précédente |
| Technologie | Mécanique | Create | `atmosphere:andesite` (alliage d'andésite) |
| Technologie | Industrie | Immersive Engineering, PneumaticCraft | `hydrosphere:annonce` |
| Technologie | Minerais | traitement des minerais | `hydrosphere:maille_fer` |
| Technologie | Énergie | générateurs, réacteurs | `hydrosphere:courant` |
| Technologie | Stockage | coffres, AE2 et suite | `atmosphere:exigences` |
| Résonance | Le Chant de la Source | Ars Nouveau | `biosphere:livre` |
| Résonance | Les Veilleurs | Occultism | `biosphere:echo` |
| Résonance | Âmes et sortilèges | Malum, Iron's Spells | `magnetosphere:nether` |
| Vie | Semer sur la cendre | serres, cuisine, élevage | `naufrage:spiruline` |
| Exploration | Ysora | biomes, météorites, ruines | `naufrage:reveil` |
| Exploration | L'Espace | fusées Ad Astra | `eveil:nasa` |
| Exploration | Les Portes | Portes des Architectes | `eveil:calme` |
| Combat | Équipement | armes, armures, raretés, reliques | `naufrage:fer` |
| Combat | Gardiens | assauts Gateways, boss Cataclysm | `magnetosphere:tempetes` |
| Hélion | Contrats Hélion | contrats répétables, crédits | `hydrosphere:courant` |

Total actuel : 22 chapitres et 498 quêtes. Le livre existe en français et en anglais.

## 5. Les systèmes propres au pack

### Le Cœur de Genèse

Voir la section 3. Casser le Cœur libère l'emplacement et rend le bloc. Poser un second Cœur est refusé, et le message indique où se trouve le premier.

### Les pylônes de terraformation

Le pylône se fabrique à l'Ère 1 (verre de régolithe, plaques de coque, mécanisme atmosphérique, carter de laiton Create). Il marche dès le palier 1 et consomme de l'énergie (FE) amenée par câble ou tuyau.

- Il réécrit peu à peu le biome et la surface autour de lui. Le rayon part de 3 blocs et grandit jusqu'à un maximum qui dépend du palier : 16 blocs au palier 1, 96 au palier 6.
- Paliers 1 et 2 : steppe (terre stérile et terre). À partir du palier 3 : prairie, qui vieillit en forêt.
- Il ne travaille que sur les chunks chargés. Restez près de lui, ou chargez la zone (FTB Chunks est dans le pack).
- Clic droit main vide : rayon, énergie, palier requis.

### Les Portes des Architectes

Une Porte est un cadre vertical de 5 de large sur 6 de haut en blocs de cadre de Porte, avec un contrôleur de Porte au centre du bord inférieur. L'intérieur (3 x 4) reste vide. Le contrôleur et la clé de Porte se fabriquent à l'Ère 5.

Pour l'ouvrir : clic droit sur le contrôleur avec un objet d'accord. L'objet est consommé.

| Destination | Objet d'accord | Palier minimum |
|---|---|---|
| le Vide (End) | œil d'Ender | 5 |
| Sylve (Twilight Forest) | diamant | 5 |
| le Manteau (Nether) | obsidienne | 3 |

Le contrôleur doit aussi contenir de l'énergie : 1 000 000 FE par ouverture, par défaut. La Porte reste ouverte 60 secondes. À l'arrivée, une Porte de retour est construite si aucune n'existe à proximité. Les strongholds sont retirés du monde : sans Porte, le Vide est inaccessible. Main vide sur le contrôleur : état de la Porte. Accroupi, main vide, sur une Porte ouverte : elle se referme.

### Les contrats Hélion

Après l'Ère 2, la balise du Consortium Hélion répond. Le chapitre « Contrats Hélion » propose des contrats répétables : vous livrez des marchandises (elles sont consommées), vous touchez des Crédits Hélion, le contrat se rouvre. Les crédits se dépensent dans la boutique du chapitre, en achats de confort.

La réputation compte vos contrats remplis : 10 pour Bronze, 40 pour Argent, 100 pour Or. Chaque niveau ouvre des contrats mieux payés. La réputation ne se perd pas.

### Les fragments d'Architecte

Les boss de Cataclysm laissent des Fragments d'Architecte. On les décode à l'orbe d'énergisation de Powah, avec un processeur ionique. Les fragments décodés servent aux Portes, aux fusées avancées et à plusieurs machines de fin de partie.

## 6. Conseils

**Énergie.**
- Les paliers demandent beaucoup de FE. Prévoyez du stockage avant de lancer une montée.
- Le chapitre « Énergie » propose plusieurs chemins : Create Additions, Immersive Engineering, Mekanism, Powah, NuclearCraft.
- Un pylône ne dépense de l'énergie que lorsqu'il change vraiment quelque chose.
- Avant le palier 4, les tempêtes solaires reviennent en moyenne toutes les 30 minutes.

**Multijoueur.**
- Le palier de la planète est commun à tous les joueurs.
- Tous les joueurs se réveillent au même point, dans l'épave.
- Le butin des barils Lootr est séparé par joueur.
- FTB Teams et FTB Chunks permettent de former des équipes et de protéger des zones.

**Performances.**
- Un pack de 119 mods est lourd. Baissez la distance d'affichage si les images par seconde chutent.
- Le pack inclut Sodium, ImmediatelyFast, Entity Culling, FerriteCore et ModernFix.
- Beaucoup de machines et de pylônes actifs coûtent du temps de serveur. Ne multipliez pas les pylônes au même endroit.

## 7. Configuration conseillée

- Java 21.
- 8 Go de mémoire alloués au jeu : c'est la valeur recommandée par le manifeste du pack.
- Importez le zip du pack (format CurseForge) dans un lanceur compatible.

## 8. FAQ

**Je n'ai pas d'eau. Que faire ?**
Tamisez du régolithe pour trouver de la glace de régolithe, puis fondez-la dans un creuset en chêne.

**Mon seau d'eau s'est vidé tout seul.**
Avant le palier 2, l'eau versée s'évapore. Utilisez les creusets et les tonneaux.

**Je ne trouve pas d'animaux.**
Aucun n'apparaît avant le palier 3. Ensuite, ils apparaissent surtout dans les zones terraformées (prairie et forêt).

**Je n'arrive pas à poser un deuxième Cœur.**
C'est voulu : un seul Cœur par planète. Le message donne les coordonnées du premier.

**Mon Cœur a disparu sans que je le casse.**
Posez-en un nouveau : le mod oublie un Cœur dont le bloc n'existe plus.

**Les pylônes ne font rien.**
Vérifiez le palier (1 au moins), l'énergie et le chargement des chunks autour.

**Je ne peux pas ouvrir la Porte.**
Vérifiez le palier, le cadre complet, l'intérieur vide, l'énergie du contrôleur et l'objet d'accord. Le message affiché dit ce qui manque.

**Le monde est gris et vide, est-ce normal ?**
Oui. Ysora a cinq biomes morts : plaines de régolithe, champs de cratères, hauts plateaux de basalte, plaines de glace de régolithe, canyons morts.

**Puis-je jouer sur un monde créé avec une ancienne version ?**
L'épave n'est construite qu'à la création d'un monde neuf, et un monde existant garde son ancien terrain. Créez un monde neuf.

**Un administrateur peut-il me débloquer ?**
Oui, `/gscore stage set <0-6>` fixe le palier (permission de niveau 2).

## 9. Ce qui n'est pas encore dans le pack

- Le Gardien du Cratère, la Reine des Dériveurs et le Cœur du Silence : ces boss du mod maison ne sont pas implémentés. Les boss de Cataclysm, eux, sont bien là.
- Les ruines des Architectes et leur Décodeur : pas encore. Les fragments se décodent à l'orbe de Powah.
- Le Moteur Stellaire et la fin de l'histoire.
- Le terminal Hélion en Java : les contrats passent par le livre de quêtes.
- Le pack n'a pas encore été éprouvé en jeu avec des joueurs. Des défauts d'équilibrage sont probables.
