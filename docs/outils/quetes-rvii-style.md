# Livre de quêtes au style Ragnamod VII

Règles de mise en page du livre d'Ysora : Genèse, relevées sur le livre de Ragnamod VII 7.2.1 (MLDEG, 33 chapitres,
1998 quêtes, `Ragnamod-VII-7.2.1.zip`, lecture seule) et appliquées par `tools/quests_rm7.py` (issues #9 et #10).
Seule la disposition est reprise. Les textes d'Ysora sont écrits pour Ysora (espace, ères de terraformation,
VESTA qui vouvoie le joueur) ; aucun texte de RVII n'est copié.

## Ce que fait RVII (mesuré sur le zip)

| Mesure | RVII | Ysora après migration |
| --- | --- | --- |
| Tuile courante | carré (ou cercle pour Botania), taille 1 | carré, taille 1 |
| Distance au plus proche voisin (médiane) | 1,00 dans 27 chapitres sur 33 (1,12 poulets et Psi) | 1,00 dans 54 chapitres sur 57 (1,12 esprits, poulets, Psi) |
| Jalons | hexagone ou octogone de 2 (parfois 1,5), 0 à 5 par chapitre (12 dans Botania) | hexagone de 2, environ un pour douze quêtes |
| Lignes | courtes, entre tuiles jointives ; les longues sont masquées | idem, aucune ligne ne croise ni ne traverse une quête |
| Forme générale | grappes compactes, branches jointives, pas d'épine linéaire | idem |
| Centrage | contenu autour de l'origine | milieu de la boîte englobante (images comprises) sur l'origine, à 0,25 près |
| Images | vrais rendus de multiblocs (Immersive Engineering), bandeaux titrés (Botania, Mekanism, Draconic, Misc) | panneaux décoratifs et faux multiblocs retirés ; bandeaux titrés gardés et recalés ; multiblocs IE en tuiles au vrai modèle 3D |
| Poulets | anneaux autour de la quête centrale : 8 au premier anneau, œufs puis poulets vers l'extérieur | idem (octogone central de 2, premier anneau en carrés arrondis) |
| Progression | grille de jalons et trophées | feuille de route gardée en grille |

## Règles appliquées

1. Une quête ordinaire est un carré de taille 1, collé à ses voisines (aucun vide d'une case dans une grappe).
2. Un jalon d'ère ou de chapitre est un hexagone de 2 ; les quêtes qui étaient grandes deviennent des octogones de 1
   au-delà du quota de jalons (un pour quinze quêtes ajoutées en calque, un pour douze en mode auto).
3. Chaque quête pousse contre son parent ; la ligne vers le parent est courte. Une ligne qui croiserait une autre
   ligne ou traverserait une quête est masquée (`hidden_lines`), jamais déviée.
4. Le chapitre est centré : FTB Quests ouvre la vue sur l'origine.
5. Pas de recette dessinée en lettres (« S F S / S _ S ») : une phrase en mots, ou « JEI montre la recette ».
6. Pas d'image de faux multibloc : le vrai modèle de l'objet en icône (IE) ou rien.
7. Pas de « & » suivi d'une espace dans un titre ou un texte (FTB Quests affiche « Invalid formatting ») :
   écrire « et » / « and ». `tools/quests.py` le refuse désormais.
8. Pas de tiret long ni demi-cadratin (règle du dépôt, contrôlée par `tools/quests.py`).

## Modes par chapitre

| Mode | Chapitres | Principe |
| --- | --- | --- |
| calque | mecanique (create), stockage (ae2), mekanism, botania, industrial_foregoing, pneumaticcraft, powah, psi, draconic_evolution, hostilenetworks, logistique (rftools_and_co), arcanus (forbidden_and_arcanus), aura (nature_aura), source (ars_nouveau), sang (evilcraft), espace (add_astra), agriculture (mystical_agriculture) | une quête posée sur une case RVII garde la case, la forme et la taille RVII ; les autres poussent contre leur parent en remplissant d'abord les cases RVII restées vides |
| garde | alchimie (tableau périodique), esprits (pentacle), feuille_de_route, industrie (IE), divers (panneaux par thème) | positions gardées ; tailles et formes ramenées au style RVII ; multibloc IE à la place de son ancienne image |
| radial | poulets (chickens) | anneaux de RVII, du centre vers l'extérieur : équipement, poulets par ère, captures ; jalons d'ère en hexagones au-dessus |
| auto | ères (naufrage, oxygene, atmosphere, hydrosphere, biosphere, magnetosphere, eveil, synthese, moteur_stellaire), œuvres, guides, accueil, ysora, contrats, gardiens, portes et chapitres de mods sans équivalent RVII | une seule grappe depuis la racine, en largeur, jalons hexagonaux, logo juste au-dessus |

## Relancer

L'outil lit des positions « à la Ragnamod » : il se relance sur une copie d'origine du livre, pas sur sa sortie.

```
git archive b6d8e77 quests-src | tar -x -C <copie>       # livre avant migration, textes corrigés ensuite
python tools/quests_rm7.py --src <copie>/quests-src --out quests-src [--only a,b] [--rvii-zip <zip>]
python tools/quests.py check && python tools/quests.py build
python -m pytest tools/test_quests.py -q
```

Le zip est cherché dans `RVII_ZIP`, puis à la racine du dépôt et dans ses parents. Le rapport par chapitre donne le
mode, le nombre de quêtes, de lignes visibles et masquées, de croisements, traversées et chevauchements (tous à 0),
et d'images retirées. `RM7_DEBUG=1` liste les quêtes déplacées pour sortir d'un chevauchement.

`tools/test_quests.py` (`test_real_book_is_rvii_style`) vérifie sur le vrai livre : tout en positions manuelles,
centré à 0,25 près, plus de forme `ysora_console`, distance médiane au plus proche voisin entre 1,0 et 1,25.

## Quêtes ajoutées

Toutes les quêtes RVII faisables avec les mods d'Ysora étaient déjà couvertes (voir `A2-remap.json`), sauf :
Botania `auto_crafting_halo` et `black_lotus` (sans donjon sur Ysora, il sort du modèle du Gardien de Gaïa dans le
fabricateur de Hostile Neural Networks) et les trois générateurs mycéliens d'Industrial Foregoing
(`mycelial_death`, `mycelial_pink`, `mycelial_slimey`), ajoutés. Les chapitres propres à Ysora gagnent des branches spatiales : pièces de fusée dans l'ère 5 (cadre de
moteur, moteur d'acier, réservoirs, coiffe, ailerons) et équipement Ad Astra dans l'espace (grand réservoir,
engrenage à oxygène, combinaisons de netherite et à réaction, roue, pompe à eau, énergiseur, pistolet à air, radio).
