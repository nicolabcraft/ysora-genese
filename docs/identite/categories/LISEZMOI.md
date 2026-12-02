# Bannières de la description CurseForge

Dix images de 840 x 140 px (CurseForge refuse plus de 850 px de large), plus la bannière principale `../banniere-curseforge-840.png` (840 x 220). Elles sont bilingues : titre anglais en gros, titre français en petit. Le nombre de mods affiché vient de `pack/mods.lock.json`. Dans la description, une bannière qui regroupe plusieurs catégories (histoire, survie et quêtes par exemple) garde chaque ancienne catégorie sous un sous-titre.

## Avant de publier la description

CurseForge n'héberge pas les images d'une description par un lien relatif : il faut les téléverser dans la galerie du projet, puis coller leur adresse.

Les dix bannières de catégorie sont téléversées (2026-12-02). Leurs adresses sont dans `URLS`, en haut de `tools/curseforge_description.py` (forme `https://media.forgecdn.net/attachments/2318/<numéro>/<nom>-png.png`), et la page générée les utilise déjà.

Reste la bannière du haut, `../banniere-curseforge-840.png` : la téléverser, puis ajouter son adresse dans `URLS` sous la clé `banniere-curseforge-840` (ou remplacer `URL_A_REMPLACER/banniere-curseforge-840.png` dans la page). Le contrôle `--verif` liste les images encore à téléverser.

Ensuite, copier le contenu de `docs/curseforge-description.html` dans l'éditeur de description en mode source (les commentaires `<!-- -->` peuvent rester ou partir).

Les détails et les listes de mods de chaque catégorie sont dans des blocs `<div class="spoiler">`, fermés par défaut sur CurseForge (classe autorisée par CurseForge ; `<details>` ne l'est pas).

Si une bannière est régénérée (le nombre de mods affiché change), il faut la téléverser à nouveau : CurseForge lui donne un nouveau numéro, à reporter dans `URLS`.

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
