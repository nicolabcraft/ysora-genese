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

## Voix de VESTA (narration)

Neuf répliques en français et en anglais, dans `assets/gscore/sounds/vesta/fr/` et `vesta/en/`, événements `gscore:vesta.<langue>.<id>` (par exemple `vesta.fr.wake`, `vesta.en.wake`). Textes source dans `companion-mod/tools/vesta/lines.json`. Les durées utiles au jeu (`durationMs`) et les textes de sous-titres sont écrits par le script dans `assets/gscore/vesta/lines.json` et les fichiers de langue.

- Voix : **ElevenLabs**, voix de bibliothèque Sarah (`EXAVITQu4vr4xnSDxMaL`), modèle `eleven_multilingual_v2`, puis filtre robot léger avec ffmpeg (modulation en anneau, réducteur de bits, chorus, normalisation, limiteur). Sortie Ogg Vorbis mono 44,1 kHz, qualité 4. La clé est lue dans la variable `ELEVENLABS_API_KEY` ou dans le fichier donné par `--env`, jamais écrite dans le dépôt.
- Régénération : `PYTHONIOENCODING=utf-8 python -P tools/gen_vesta_voice.py <dossier de travail> --env <fichier .env>` (option `--only id,id` pour quelques répliques, `--force` pour ignorer le cache).
- Repli hors ligne sans clé : `--backend piper`, voix `fr_FR-siwis-medium` (modèle Piper, corpus SIWIS, CC BY 4.0) et `en_GB-alba-medium` (modèle Piper, corpus Alba, CC BY 4.0) ; licences à revérifier sur la page du modèle avant tout usage. Pas utilisé pour les fichiers livrés.
- Niveaux mesurés (volumedetect) : `wake` fr crête -1,0 dB, moyenne -17,1 dB ; `wake` en crête -0,9 dB, moyenne -17,7 dB ; `suffocate` fr crête -1,4 dB, moyenne -18,8 dB. Durées (ms, fr / en) : crash_alarm 4598 / 4260, wake 9569 / 6786, exit_wreck 5442 / 5122, enter_dome 8200 / 6742, breath_low 4962 / 3125, suffocate 2388 / 3040, air_back 3027 / 2445, first_machine 3418 / 3157, core_stage1 4680 / 4252.

## Sons de la cinématique et de l'alarme

Synthétisés par `companion-mod/tools/gen_intro_sounds.py` (numpy, aucun échantillon extérieur), propres au projet : `oxygen/alarm.ogg` (0,55 s, deux impulsions, crête -1,9 dB, jouée à 0,8 de volume), `intro/descent.ogg` (9,5 s, crête -3,0 dB), `intro/impact.ogg` (5,0 s, crête -2,5 dB). Sous-titres `subtitles.gscore.oxygen.alarm`, `subtitles.gscore.intro.descent`, `subtitles.gscore.intro.impact`.

Les voix ne sont plus absentes du projet : la note précédente (« Aucune voix synthétique n'est utilisée ») ne vaut que pour les sons du manque d'air listés plus haut.

Pas encore écoutés par un joueur (ni les voix, ni la cinématique) : les niveaux relatifs (volumes dans `sounds.json`) et les découpes ont été vérifiés par les durées et les crêtes, pas à l'oreille.
