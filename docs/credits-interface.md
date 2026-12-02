# Crédits de l'interface des machines

## Fenêtre de configuration des faces

La fenêtre qui règle, face par face, ce qui entre et ce qui sort des machines de gscore (récolteur stellaire, collecteur d'oxygène, décodeur, Cœur de Genèse) reprend la configuration des côtés de **Mekanism** (version 10.7.19.85 pour Minecraft 1.21.1, https://github.com/mekanism/Mekanism, auteurs Aidancbrady, Thommy101, Thiakil, pupnewfster, dizzyd et d'autres). Mekanism est publié sous licence MIT ; l'avis est reproduit en bas de ce fichier, comme la licence l'exige.

### Textures reprises

Sept textures PNG sont copiées telles quelles depuis le jar `Mekanism-1.21.1-10.7.19.85.jar` (dossier `assets/mekanism/gui/`) vers `companion-mod/src/main/resources/assets/gscore/textures/gui/side/`, sous un autre nom. Le script `companion-mod/tools/gen_side_icons.py <jar>` refait cette copie à l'identique.

| Fichier dans gscore | Texture source dans le jar de Mekanism | Taille | Usage |
|---|---|---|---|
| `faces.png` | `assets/mekanism/gui/configuration.png` | 18 x 18 | onglet qui ouvre la fenêtre (les six faces) |
| `item.png` | `assets/mekanism/gui/items.png` | 18 x 18 | onglet des objets (coffre) |
| `fluid.png` | `assets/mekanism/gui/fluids.png` | 18 x 18 | onglet des fluides (goutte) |
| `energy.png` | `assets/mekanism/gui/energy.png` | 18 x 18 | onglet de l'énergie (éclair) |
| `eject.png` | `assets/mekanism/gui/button/auto_eject.png` | 14 x 14 | bouton d'éjection automatique |
| `clear.png` | `assets/mekanism/gui/button/clear_sides.png` | 14 x 14 | bouton de remise à zéro |
| `close.png` | `assets/mekanism/gui/button/close.png` | 12 x 12 | bouton de fermeture |

### Conventions reprises sans fichier

Disposition (fenêtre de 156 pixels de large, six cases de 22 pixels en croix, onglets des types à gauche de la fenêtre, onglet d'ouverture sur le bord gauche de l'écran, boutons d'éjection et de remise à zéro à droite), couleurs des modes (gris, rouge, bleu, violet) et clics (gauche suivant, droit précédent, Maj remise à zéro). Le cadre, les onglets, les cases et l'écran intérieur sont tracés par le code de gscore (`client/screen/SideWindow.java`) ; aucune classe Java de Mekanism n'est copiée.

### Avis de licence de Mekanism

Texte du fichier `LICENSE` du dépôt de Mekanism (branche 1.21.x) :

```
MIT License

Copyright (c) 2017-2025 Aidan C. Brady

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

Les autres ressources du dépôt restent sous `LICENSE-ASSETS.md` ; ces sept textures font exception et restent sous la licence MIT de Mekanism ci-dessus.
