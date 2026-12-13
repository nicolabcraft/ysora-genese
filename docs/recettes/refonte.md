# Refonte des recettes par mod

Référence pour les scripts `pack/overrides/kubejs/server_scripts/recipes/mods/<mod>.js`. Les composants d'ère (`gscore:*`) sont décrits dans `docs/03-architecture.md` section 4 et implémentés dans `recipes/era*.js`.

Principe : chaque machine « clé » d'un mod exige le composant de l'ère où le mod doit arriver, et au moins une matière d'une autre branche. On ne bloque pas les objets de base (câbles, tuyaux simples) pour ne pas rendre le jeu pénible.

| Mod | Ère visée | Machines clés à rebrancher | Composant exigé | Contournement à fermer |
|---|---|---|---|---|
| Create | 1 | souffleur à hélice, déployeur, presse | aucun ajout (ère 1 naturelle) ; laiton non chauffé déjà en place | lavage et broyage trop rentables : rendements des minerais broyés à 1 + 25 % (déjà dans era1) |
| Immersive Engineering | 2 | établi d'ingénieur, générateur diesel, excavatrice | plaque de coque (établi), circuit à lampes (diesel, excavatrice) | excavatrice : derrière la Magnétosphère (processeur ionique) |
| PneumaticCraft | 2 | compresseur d'air, raffinerie, imprimante de circuits (assembly) | cellule de pression (raffinerie, assembly), plaque de coque (compresseur) | drones : processeur ionique |
| Create Crafts & Additions | 1-2 | alternateur, moteur électrique | mécanisme atmosphérique (alternateur) | |
| Mekanism | 3 | infuseur (déjà), purificateur, chambre d'injection, réacteur de fission, SPS, cloneur | circuits Mekanism (déjà rebranchés), cellule de pression (purificateur), processeur ionique (injection), bobine magnétique (fission), noyau de synthèse (SPS) | multiplication x5 avant l'ère 4 |
| Industrial Foregoing | 3 | cadre (déjà), laser de forage, matter fabricator | lentilles et cadre avancé du laser : processeur ionique et alliage de Résonance | laser de forage avant l'ère 4 ; les tables diamant, émeraude, débris antiques, draconium et iridium sont retirées (K1-02, voir `k1.md`) |
| Powah | 4 | orbe d'énergie, réacteur | processeur ionique (orbe), bobine magnétique (réacteur) | |
| AE2 | 4 | contrôleur (déjà), inscripteur, assembleur moléculaire, I/O spatial | plaque de coque (inscripteur), processeur ionique (assembleur), fragment décodé (spatial) | |
| NuclearCraft | 4 | réacteur de fission, accélérateur | bobine magnétique | |
| Alchemistry | 4 | dissolveur, combineur | processeur ionique | combineur qui fabrique des métaux de fin : désactiver les recettes de combinaison qui produisent des minerais des ères 5 et 6 |
| Oritech | 4 | machines de base | circuit à lampes, puis processeur ionique pour les machines avancées | |
| Ad Astra | 4-5 | table de la NASA (déjà), fusées de rang 2 à 4 | processeur ionique (rang 1), fragment décodé (rang 2+), alliage de Résonance (rang 3+) | |
| Mystical Agriculture | 3-6 | graines par palier | inferium : ère 3 ; prudentium : circuit organique ; tertium : alliage de Résonance ; imperium : fragment décodé ; supremium : noyau de synthèse | graines de ressources de fin (diamant, draconium, antimatière) : supremium |
| Hostile Neural Networks | 5 | simulateur | processeur ionique, fragment décodé | |
| Draconic Evolution | 6 | noyau de fusion, réacteur | fragment décodé (fusion), noyau de synthèse (réacteur) | |
| Flux Networks | 5 | point et contrôleur | processeur ionique | |
| Ars Nouveau | 3 | appareil d'enchantement, chambre d'imprégnation | spiruline (appareil : Résonance née de la vie) | |
| Occultism | 3-6 | craft du premier esprit, dimensions miniatures, mineurs d'esprit | circuit organique ; mineur djinn : processeur ionique, mineur afrit : fragment décodé, mineur marid : noyau de synthèse | minerais sensibles (uranium, osmium, diamant, émeraude, iridium, draconium...) retirés de la table du foliot, réservés aux rangs 4, 5 et 6 (K1-01, voir `k1.md`) |
| Iron's Spells | 4 | enclume arcanique, livres de sorts rares | alliage de Résonance (rares) | |
| Malum | 4 | autel des esprits | aucun (ère 4 naturelle, Nether) | |
| Apotheosis | 4-5 | table d'enchantement avancée | alliage de Résonance | |
| Sophisticated, Functional Storage | 1-3 | paliers d'amélioration | fer ou acier selon le palier | |
| Waystones | 5 | pierre de passage | fragment décodé | voyage rapide avant l'Éveil |
| Ender IO | 2-5 | SAG Mill, four à alliages, lieur d'âmes, générateur de créatures | circuit à lampes, circuit organique, fragment décodé | aucune machine à âmes ni ferme de créatures avant l'Éveil ; conduits libres |
| Extreme Reactors | 4-5 | contrôleur, barre de combustible et contrôleur renforcé | bobine magnétique, fragment décodé | les deux recettes uranium et yellorium gardent le même verrou |

Chaque recette rebranchée garde l'esprit de la recette d'origine (forme, ingrédients phares) et ajoute le composant d'ère à la place d'un ingrédient secondaire.

## Vérification

1. `python tools/packtool.py boot --fresh` : 0 recette en échec.
2. Script de contrôle `server_scripts/checks/progression_check.js` : au chargement du serveur il lit les recettes chargées et vérifie que chaque machine clé de ce tableau contient bien son composant. Il écrit `[GS-CHECK] OK <id>` ou `[GS-CHECK] FAIL <id> <raison>` par machine, puis `[GS-CHECK] n OK, m FAIL`. Le détail des recettes rebranchées est dans `docs/recettes/mods.md`.
