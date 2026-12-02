# Bannières de la description CurseForge

Dix images de 840 x 140 px (CurseForge refuse plus de 850 px de large), plus la bannière principale `../banniere-curseforge-840.png` (840 x 220). Elles sont bilingues : titre anglais en gros, titre français en petit. Le nombre de mods affiché vient de `pack/mods.lock.json`. Dans la description, une bannière qui regroupe plusieurs catégories (histoire, survie et quêtes par exemple) garde chaque ancienne catégorie sous un sous-titre.

## Avant de publier la description

CurseForge n'héberge pas les images d'une description par un lien relatif : il faut les téléverser une fois, puis coller leur adresse.

1. Sur la page du projet CurseForge, ouvrir la galerie (Images) et téléverser les 11 fichiers ci-dessous.
2. Pour chaque image, copier son adresse (clic droit sur l'image, copier l'adresse de l'image : `https://media.forgecdn.net/attachments/...`).
3. Dans `docs/curseforge-description.html`, remplacer chaque `URL_A_REMPLACER/<nom>.png` par l'adresse correspondante. Chaque nom apparaît deux fois (partie anglaise et partie française), sauf la bannière du haut qui apparaît une fois. Une recherche et remplacement par nom suffit, par exemple `URL_A_REMPLACER/magie.png`.
4. Copier le contenu de la page (les commentaires `<!-- -->` peuvent rester ou partir) dans l'éditeur de description en mode source.

| Fichier à téléverser | Remplace |
|---|---|
| `../banniere-curseforge-840.png` | `URL_A_REMPLACER/banniere-curseforge-840.png` |
| `histoire.png` | `URL_A_REMPLACER/histoire.png` (histoire, survie et quêtes) |
| `technologie.png` | `URL_A_REMPLACER/technologie.png` (technologie et machines) |
| `stockage.png` | `URL_A_REMPLACER/stockage.png` (stockage et logistique) |
| `magie.png` | `URL_A_REMPLACER/magie.png` (magie) |
| `exploration.png` | `URL_A_REMPLACER/exploration.png` (exploration, espace et combat) |
| `agriculture.png` | `URL_A_REMPLACER/agriculture.png` (agriculture et poulets) |
| `construction.png` | `URL_A_REMPLACER/construction.png` (construction) |
| `confort.png` | `URL_A_REMPLACER/confort.png` (confort et multijoueur) |
| `performance.png` | `URL_A_REMPLACER/performance.png` (performance et bibliothèques) |
| `infos.png` | `URL_A_REMPLACER/infos.png` (recommandations et communauté) |

## Régénérer

Quand la liste des mods change (nombre de mods par catégorie, phrases) :

```
python tools/identite/categories.py --planche      # bannières + planche de contrôle (.maquettes/)
python tools/curseforge_description.py             # réécrit docs/curseforge-description.html et le contrôle
python tools/curseforge_description.py --verif     # contrôle seul
```

- Répartition des mods par catégorie, regroupement en bannières, titres et motifs : `tools/identite/categories_data.py`.
- Phrases anglaises et françaises de chaque mod, textes d'introduction : `tools/curseforge_description.py`.
- Un mod du lock sans phrase fait échouer le script, pour qu'aucun mod ne manque à la page.
- Rendu : Edge headless et ffmpeg (pas de Pillow). Les sorties intermédiaires vont dans `G:/dev-tmp/galactic/description-v2/`.
- Les motifs sont dessinés dans le code (aucune capture de jeu, aucune image d'un autre mod).
