# État du projet

Mis à jour le 2026-12-01. Honnête : « vérifié » veut dire prouvé par une commande, pas seulement écrit.

## Fait et vérifié sur serveur dédié

| Élément | Preuve |
|---|---|
| 118 mods NeoForge 1.21.1 verrouillés, dépendances complètes | `packtool deps` : 0 manquante (client et serveur) |
| Démarrage du pack complet avec le mod gscore | `packtool boot --fresh` : démarré en 50 à 105 s, 0 erreur KubeJS |
| Objets, blocs et recettes des ères 0 à 6 (KubeJS) | 9 scripts serveur, 72 recettes ajoutées, 0 en échec |
| Exigences des 6 paliers du Cœur de Genèse | « Loaded 6 genesis stage requirements », passage réel aux paliers 1 et 2 testé par l'agent du mod |
| Mod gscore : planète, Cœur unique, effets du monde, pylônes de terraformation | tests serveur des jalons 1 et 2 (`F:\Brains\echanges\2026-12-01-gs-mod-*.md`) |
| Monde Ysora (5 biomes morts, pas d'eau, minerais en profondeur) | échantillon de 3637 chunks, `docs/monde/ysora.md` |
| Livre de quêtes : 7 chapitres, 124 quêtes, FR et EN | `python tools/quests.py check`, chargé sans objet invalide |
| Textures des 24 objets et 2 blocs KubeJS | planche de contrôle relue |

## Pas encore vérifié

- Aucun client lancé : rendu des textures, des biomes, des interfaces, création d'un monde solo.
- Aucun joueur connecté : progrès accordés, quêtes cochées en jeu, insertion par tuyaux dans le Cœur.
- Équilibrage réel (durée des ères, coûts en énergie).

## En cours

- Épave de la Méridienne au spawn (mod, jalon 3).
- Portes des Architectes (mod, jalon 4).
- Minerais des mods relégués en profondeur.

## À faire (prochains jalons)

- Boss : Gardien du Cratère, Reine des Dériveurs, Cœur du Silence (mod + GeckoLib + Blockbench).
- Archives des Architectes : ruines, Décodeur.
- Contrats Hélion : commandes répétables, crédits, réputation.
- Moteur Stellaire et fin de l'histoire.
- Chapitres de branche (technologie, Résonance, survie, exploration, combat, Hélion) pour atteindre ~500 quêtes.
- Guide du joueur, menu principal, écran de chargement.
- Export CurseForge et serveur, test multijoueur.
