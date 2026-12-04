# Générateur de textures

`tools/textures/gen_galactic.py` dessine en code les textures 16x16 des objets et blocs `gscore:` du pack. Chaque texture est une grille de caractères : on modifie le dessin à la main dans le script, puis on relance la commande. Seule dépendance : Pillow.

```
python tools/textures/gen_galactic.py                   # écrit les PNG et la planche
python tools/textures/gen_galactic.py --sans-planche    # écrit seulement les PNG
python tools/textures/gen_galactic.py --planche CHEMIN  # planche ailleurs
```

Sorties :

- `pack/overrides/kubejs/assets/gscore/textures/item/<id>.png` pour les objets ;
- `pack/overrides/kubejs/assets/gscore/textures/block/<id>.png` pour les blocs ;
- la planche de contrôle, par défaut `F:/dev-tmp/galactic/textures/planche.png` : toutes les textures agrandies x8, avec leur nom dessous. Ce dossier est temporaire et hors du dépôt.

**Ne jamais éditer les PNG à la main** : le script les écrase à chaque lancement.

## Format d'une texture

```python
SPRITES["hull_plate"] = sprite(
    "item",                              # "item" ou "block"
    {
        "W": (238, 238, 230),            # une lettre par teinte, 4 à 6 teintes par objet
        "R": (96, 102, 108),
    },
    [                                    # exactement 16 lignes de 16 caractères
        "................",
        "..WWWWWWWWWWWw..",
        # ...
    ],
)
```

- `.` = transparent. Toute autre lettre doit être dans la palette, sinon le script s'arrête.
- Un contour sombre est ajouté automatiquement autour de la forme. La forme ne doit pas toucher les bords du carré (ligne 0 ou 15, colonne 0 ou 15), sinon le script s'arrête.
- Lumière venant du haut à gauche : reflets clairs en haut à gauche, ombres en bas à droite.
- Pour une texture sans contour (verre, bloc plein), ajouter `outline=False`.
- Pour le verre, utiliser une couleur à canal alpha : `(r, g, b, a)`.

## Modifier une texture existante

1. Ouvrir `tools/textures/gen_galactic.py`, trouver `SPRITES["<id>"]`.
2. Modifier les lignes de la grille ou la palette.
3. Relancer le script, regarder la planche.

## Ajouter un objet ou un bloc

1. Déclarer l'objet dans `startup_scripts/registry/items.js` ou `blocks.js`, puis ajouter son nom dans `assets/gscore/lang/fr_fr.json` et `en_us.json`.
2. Ajouter une entrée `SPRITES["<id>"]` dans le script, dans la section de son ère (ère 0 à ère 6), dans « Composants mécaniques et monnaie » pour les composants Create + IE et la monnaie, ou dans « Blocs ».
3. Relancer le script.

Le script compare les noms avec `items.js` et `blocks.js`. Il refuse de tourner si un objet n'a pas de texture, ou si une texture n'a pas d'objet correspondant.

## Vérifier

```
python tools/textures/gen_galactic.py
```

Chaque PNG fait 16x16 en RGBA. Un objet mal dessiné se voit sur la planche : il doit être reconnaissable au premier coup d'œil dans un inventaire.

## Composants au style AE2 et poulets de Modern Chickens

- `tools/textures/applied_style.py` : 24 objets (19 composants KubeJS et les 5 objets du mod compagnon) sont **dérivés** de textures exactes de mods du pack : AE2 (CC BY-NC-SA 3.0) seulement pour les 3 circuits et processeurs, le reste depuis Mekanism, Oritech, Industrial Foregoing, Baubley Heart Canisters, Mystical Agriculture, Undergarden, Artifacts (MIT ou CC0), ou d'anciens dessins du projet (`tools/textures/base/`) retravaillés (relief, brillances). Les 5 objets du mod compagnon sont écrits dans `companion-mod/.../textures/item/` (kind `companion`). Le script lit la texture source dans le jar du mod (cache de `python tools/packtool.py fetch`, ou `GS_BUILD`, ou `build_dir` de `local.toml`), la recolore par teinte (plages de teinte, saturation, valeur) et pose quelques pixels de détail. Aucun PNG source n'est copié à la main. `gen_galactic.py` les appelle avec `procedural("item", fonction)`. Il refuse de tourner si une texture dérivée n'est pas citée dans `docs/credits-textures.md` (auteur, licence, modification). Create (assets tous droits réservés), Immersive Engineering (accord requis), Ad Astra et Draconic Evolution (licences restrictives) ne sont pas utilisés.
- `python tools/textures/planche_applied.py AVANT_DIR SORTIE.png` : planche source du mod / avant / après, x8 puis x1 (AVANT_DIR contient les `item/<id>.png` d'avant, extraits avec `git show REV:chemin`).
- `tools/textures/gen_chickens.py` colore les poulets comme Modern Chickens : peau 64x32 au gabarit du poulet de Minecraft (plumage sombre et saturé, mouchetures, bec ocre, caroncule rouge, yeux noirs), icône 16x16 de face.
- `python tools/textures/planche_avant_apres.py AVANT_DIR SORTIE.png` fait la planche avant / après (x8 et x1) ; AVANT_DIR contient l'arborescence `pack/overrides/kubejs/assets/...` d'avant (`git show REV:chemin`).

## Obtention visible dans JEI

`python tools/jei_check.py [--log logs/kubejs/server.log]` : chaque objet `gscore:` a une recette ou une page d'information (`global.GS_OBTENTION` dans `startup_scripts/obtention.js`, textes `jei.gscore.info.<nom>` en FR et EN, affichés par `client_scripts/jei_info.js`). Le contrôle `[GS-JEI]` du démarrage serveur (`server_scripts/checks/jei_check.js`) liste ce qui manque.


## Maquettes de textures (propositions avant application)

`tools/textures/gscore_propositions.py` contient les dessins proposés (spores de spiruline en trois variantes, une proposition par texture faible : tapis, spiruline, barre, ration, verre, blindage, régolithe, pierre, verre de lanterne). Dessins originaux, aucune source de mod. `tools/textures/gscore_maquettes.py` écrit les PNG prêts à copier, la planche et les pages d'options (objet en main, en inventaire, dans JEI, simulés) dans `.maquettes/2026-12-04-textures/` :

```
python tools/textures/gscore_maquettes.py --vue
```

Rien n'est écrit dans le pack : une proposition validée se copie à la main vers `pack/overrides/kubejs/assets/gscore/textures/` (ou vers le mod compagnon pour le régolithe et la lanterne), ou se transpose dans `gen_galactic.py` pour garder la génération en code. Les blocs en cutout (verre) n'ont que des alphas 0 ou 255.
