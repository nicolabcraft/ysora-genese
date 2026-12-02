# Crédits de l'interface des machines

## Fenêtre de configuration des faces

La fenêtre qui règle, face par face, ce qui entre et ce qui sort des machines de gscore (récolteur stellaire, collecteur d'oxygène, décodeur, Cœur de Genèse) s'inspire de la configuration des côtés de **Mekanism** (version 10.7.19, mod sous licence MIT d'après ses métadonnées, auteurs Aidancbrady, Thommy101, Thiakil, pupnewfster, dizzyd et d'autres, https://github.com/mekanism/Mekanism).

Ce qui en est repris, comme conventions d'interface et non comme fichiers :

- la disposition : un onglet sur le bord gauche de l'écran qui ouvre une fenêtre de 156 pixels de large, six cases de 22 pixels en croix (dessus, puis gauche, avant et droite, puis dessous et arrière), un onglet par type de chose à gauche de la fenêtre, un bouton d'éjection automatique en haut à droite, un bouton de remise à zéro en bas à droite ;
- les couleurs des modes : gris fermée, rouge entrée, bleu sortie, violet les deux ;
- les clics : clic gauche mode suivant, clic droit mode précédent, Maj + clic remise à zéro.

Aucune texture, aucun son, aucune classe Java de Mekanism n'est copié dans le mod : les jars de Mekanism sont lus pour mesurer la disposition seulement. Le jar ne livre pas de fichier de licence séparé pour ses textures ; par prudence, tous les dessins de la fenêtre sont refaits pour le projet :

| Élément | Origine |
|---|---|
| icônes (coffre, goutte, éclair, six faces, éjection, case pointillée, croix) | dessinées à la main en pixels, `companion-mod/tools/gen_side_icons.py`, sortie dans `assets/gscore/textures/gui/side/` (masques blancs teintés par le jeu) |
| cadre de la fenêtre, onglets, cases, écran intérieur | tracés par le code (`client/screen/SideWindow.java`), aux couleurs du thème graphite des écrans |

Ces dessins sont sous la licence des ressources du dépôt (`LICENSE-ASSETS.md`).
