# Crédits des sons de gscore

Sons du manque d'air (alerte de VESTA), dans `companion-mod/src/main/resources/assets/gscore/sounds/oxygen/`, déclarés dans `assets/gscore/sounds.json` (sous-titres FR et EN dans les fichiers de langue). Tous en Ogg Vorbis mono 44,1 kHz (qualité 4), crête normalisée à -2 dBFS, fondus d'entrée et de sortie, produits par `companion-mod/tools/gen_oxygen_sounds.py` : `python -P tools/gen_oxygen_sounds.py <dossier de travail>`.

Les sons issus de Freesound sont tous sous licence **Creative Commons 0** (domaine public, aucune attribution exigée). Le script vérifie la mention « Creative Commons 0 » sur la page du son avant de le télécharger, et s'arrête sinon. Le site ne donne que l'aperçu haute qualité (Ogg) sans compte : les découpes partent de cet aperçu, pas du fichier d'origine. L'attribution est donnée ici par courtoisie.

| Fichier | Événement | Source | Licence | Découpe |
|---|---|---|---|---|
| `breath_short.ogg` | `gscore:oxygen.breath_short` | « heavy_breathing_1.wav », ShaneF91, Freesound 386573, https://freesound.org/people/ShaneF91/sounds/386573/ | CC0 | de 0,22 s sur 0,80 s |
| `pant.ogg` | `gscore:oxygen.pant` | même son (386573) | CC0 | de 0,28 s sur 1,00 s |
| `gasp.ogg` | `gscore:oxygen.gasp` | « Gasping », pikachu09, Freesound 204606, https://freesound.org/people/pikachu09/sounds/204606/ | CC0 | de 0,20 s sur 1,25 s |
| `suffocate_1.ogg` | `gscore:oxygen.suffocate` (variante 1) | « suffocating old man (variations getting more intense) », Wildersound, Freesound 515794, https://freesound.org/people/Wildersound/sounds/515794/ | CC0 | de 15,20 s sur 2,40 s |
| `suffocate_2.ogg` | `gscore:oxygen.suffocate` (variante 2) | même son (515794) | CC0 | de 19,30 s sur 2,10 s |
| `breath_deep.ogg` | `gscore:oxygen.breath_deep` | « - Deep Breath », rrehl, Freesound 717167, https://freesound.org/people/rrehl/sounds/717167/ | CC0 | de 0,00 s sur 3,00 s |
| `vesta_chime.ogg` | `gscore:oxygen.vesta_chime` | synthétisé par le script (deux notes sinusoïdales 740 et 988 Hz, harmoniques, enveloppe exponentielle) | propre au projet | sans objet |
| `vesta_beep.ogg` | `gscore:oxygen.vesta_beep` | synthétisé par le script (880 Hz, 0,16 s) | propre au projet | sans objet |
| `vesta_alarm.ogg` | `gscore:oxygen.vesta_alarm` | synthétisé par le script (deux impulsions à 520 Hz) | propre au projet | sans objet |

Aucune voix synthétique n'est utilisée : ElevenLabs n'a pas servi.

Pas encore écoutés par un joueur : les niveaux relatifs (volumes dans `sounds.json`) et les découpes ont été vérifiés par les durées et les crêtes, pas à l'oreille.
