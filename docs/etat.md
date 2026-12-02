# État du projet

Mis à jour le 2026-12-01 au soir. « Vérifié » veut dire prouvé par une commande, pas seulement écrit.

## Chiffres

| Élément | Valeur | Source |
|---|---|---|
| Mods | 218 (NeoForge 1.21.1), dépendances complètes ; 88 ajoutés le 2026-12-02 (`docs/etudes/ajout-mods-2026-12-02.md`) | `pack/mods.lock.json`, `packtool deps` |
| Quêtes | 730 dans 37 chapitres, FR et EN (dont 78 dans les 7 chapitres des grandes œuvres) | `python tools/quests.py stats` |
| Recettes KubeJS | 176 ajoutées, 100 retirées, 4 modifiées, 0 en échec | `packtool boot`, `logs/kubejs/server.log` |
| Contrôle de progression | 140 machines clés vérifiées (dont les 7 grandes œuvres), 0 échec | ligne `[GS-CHECK]` du boot |
| Objets et blocs KubeJS | 40 objets et 2 blocs `gscore:`, 40 textures d'objet | `tools/textures/gen_galactic.py` |
| Mod compagnon `gscore` | 0.7.0 (7 jalons) | `companion-mod/README.md` |

## Fait et vérifié sur serveur dédié

| Élément | Preuve |
|---|---|
| Démarrage du pack complet avec gscore 0.7.0 | `packtool boot --fresh` strict : démarré en 50 à 65 s, 0 erreur KubeJS, 0 objet de quête invalide |
| Zip serveur exporté, installé depuis un dossier vierge | `start.bat` : installe NeoForge, démarre, construit l'épave |
| Planète par paliers, Cœur de Genèse unique, effets du monde | tests des jalons 1 et 2 (`F:\Brains\echanges\2026-12-01-gs-mod-*.md`) |
| Pylônes de terraformation (biomes et sol réécrits) | jalon 2 : 49 colonnes échantillonnées |
| Épave de la Méridienne au spawn, butin | jalon 3, boot du pack |
| Portes des Architectes (Vide, Sylve, Manteau) | jalon 4 : téléportation d'entités, portes de retour |
| Gardien du Cratère (3 phases) | jalon 5 : réduction de dégâts, phases, régénération, butin |
| Moteur Stellaire (5 anneaux à effets réels), dimension du Silence | jalon 6 : mesures par anneau, arène construite |
| Cœur du Silence (boss final), fin de l'histoire, après-jeu | jalon 7 : invulnérabilité, phases, effondrement et réparation, victoire |
| Réputation Hélion (score réel, paliers par étapes KubeJS) | objectif `helion_rep` créé et écrit au boot |
| Monde Ysora | échantillon de 3637 chunks, `docs/monde/ysora.md` |
| Grandes œuvres (7 objets, recettes, paliers du Cœur, 7 chapitres) | boot du serveur de test : 0 erreur KubeJS, 0 objet de quête invalide, `[GS-CHECK] 140 OK, 0 FAIL`, `[GS-JEI] 0 manquant`, livre chargé (37 chapitres, 730 quêtes) ; voir `docs/grandes-oeuvres.md` |

## Pas encore vérifié

- Client : l'instance Prism « Ysora Genese (dev) » (`packtool prism`) lance le jeu et charge les 119 mods sans plantage ; l'entrée dans le monde et le rendu (textures, biomes, boss, interfaces) n'ont pas encore été vus : la capture de fenêtre attend l'accord de Nicolas.
- Joueur réel : progrès accordés en jeu, quêtes cochées, combats de boss joués, insertion par tuyaux.
- Grandes œuvres en jeu : rendu des textures et des images du livre, grille 6 x 6 de l'assembleur mécanique, salle de fusion, aura de Nature's Aura pour l'autel, coût réel de chaque projet en temps ; fonds du livre en tuiles (raccords).
- Équilibrage réel (durée des ères, coûts en énergie), test multijoueur à plusieurs.

## En cours

- Documentation joueurs et serveur (`docs/joueurs/`, `docs/serveur.md`).
- Minerais des mods relégués en profondeur.

## À faire ensuite

- Passe visuelle en jeu : épave redessinée, disposition des chapitres placés automatiquement, textures retouchées.
- Archives des Architectes (ruines, Décodeur) comme système de recherche à part entière.
- Musique, écran de chargement, menu principal.
- Partie complète du début à la fin, puis réglage des quantités.

## Espace de noms et anciennes sauvegardes

- Depuis le 2026-12-02 tous les objets, blocs, biomes et recettes propres au pack sont dans l'espace `gscore` (celui du mod compagnon, nommé « Ysora : Genèse » dans JEI et Jade). L'ancien espace `galactic` n'existe plus. Migration rejouable : `python tools/migrate_namespace.py`.
- Les mondes créés avant cette date contiennent des `galactic:*` devenus inconnus (objets perdus, biomes remplacés). Le pack n'est pas publié : accepté, repartir d'un monde neuf.
- Le nom affiché du mod se règle à un seul endroit : `mod_name` dans `companion-mod/gradle.properties` (plus la clé de langue `itemGroup.gscore`).

