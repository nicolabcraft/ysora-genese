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

Douze répliques en français et en anglais, dans `assets/gscore/sounds/vesta/fr/` et `vesta/en/`, événements `gscore:vesta.<langue>.<id>` (par exemple `vesta.fr.wake`, `vesta.en.wake`). Textes source dans `companion-mod/tools/vesta/lines.json`. Les durées utiles au jeu (`durationMs`) et les textes de sous-titres sont écrits par le script dans `assets/gscore/vesta/lines.json` et les fichiers de langue.

- Voix : **ElevenLabs**, voix « Voix Sci fi AI » de Nicolas (`xMloHcUQTRpj8okKm4wz`, voix conçue dans son compte ElevenLabs), modèle `eleven_multilingual_v2`, la même voix en français et en anglais (réglages : stabilité 0,62, similarité 0,8, vitesse 0,95), puis filtre robot **léger** avec ffmpeg (un peu de modulation en anneau à 62 Hz mélangée à la voix sèche, réducteur de bits très discret, chorus étroit, bande 110 Hz à 8,2 kHz, normalisation, limiteur) pour que la voix reste reconnaissable. Même niveau sonore qu'avant. Sortie Ogg Vorbis mono 44,1 kHz, qualité 4. La clé est lue dans la variable `ELEVENLABS_API_KEY` ou dans le fichier donné par `--env`, jamais écrite dans le dépôt. Ancienne voix (jusqu'à la 0.9.7) : Sarah (`EXAVITQu4vr4xnSDxMaL`), voix de bibliothèque ; `--voice EXAVITQu4vr4xnSDxMaL` la remet.
- Régénération : `PYTHONIOENCODING=utf-8 python -P tools/gen_vesta_voice.py <dossier de travail> --env <fichier .env>` (option `--only id,id` pour quelques répliques, `--force` pour ignorer le cache).
- Repli hors ligne sans clé : `--backend piper`, voix `fr_FR-siwis-medium` (modèle Piper, corpus SIWIS, CC BY 4.0) et `en_GB-alba-medium` (modèle Piper, corpus Alba, CC BY 4.0) ; licences à revérifier sur la page du modèle avant tout usage. Provisoirement utilisé (gscore 0.10.15, branche fix/retours-8-2-3) pour les 15 répliques ajoutées le 2026-12-15 (dome_trees, tree_warning, leave_dome, first_pylon, core_explain, core_stage1 à core_stage6, q_sieve, q_water, q_collector, q_shard), à régénérer avec la voix de Nicolas avant la version publique.
- Niveaux et durées mesurés (volumedetect) : voir le tableau ci-dessous (moyenne et crête en dB, durées en ms). Pour comparaison, les anciennes voix de Sarah avaient une moyenne de -16,5 à -18,8 dB et une crête de -0,9 à -2,8 dB ; les nouvelles sont à -17,2 à -18,7 dB de moyenne (crête -0,5 à -2,6 dB), sauf `suffocate` (courte réplique, moyenne -22,1 dB en français et -20,2 dB en anglais, crête -1,3 et -1,0 dB).

| Réplique VESTA | FR durée (ms) | FR moyenne / crête (dB) | EN durée (ms) | EN moyenne / crête (dB) |
|---|---|---|---|---|
| crash_breach (intro, 5,2 s) | 4000 | -17,7 / -1,1 | 3229 | -17,5 / -1,3 |
| wake (voix d'Alice, premade `Xb7hH8MSUJpSbSDYk0k2`, même filtre) | 10872 | -17,2 / -0,6 | 8246 | -17,3 / -0,6 |
| exit_wreck | 5203 | -17,2 / -1,4 | 4692 | -17,2 / -1,3 |
| enter_dome | 7411 | -17,7 / -1,3 | 7541 | -17,6 / -1,2 |
| breath_low | 4417 | -17,4 / -0,9 | 3273 | -17,3 / -1,2 |
| suffocate | 2596 | -22,1 / -1,3 | 2976 | -20,2 / -1,0 |
| air_back | 3177 | -17,8 / -2,1 | 2647 | -18,7 / -1,2 |
| first_machine | 3117 | -17,4 / -2,6 | 2878 | -17,7 / -1,8 |
| core_stage1 | 4159 | -17,7 / -1,0 | 4522 | -17,5 / -0,5 |
| zone_leak (alarme de zone, fuite d'air) | 4542 | -17,5 / -1,3 | 4251 | -18,5 / -1,2 |
| zone_low (alarme de zone, oxygène bas) | 3959 | -17,7 / -0,7 | 2939 | -20,9 / -1,4 |
| zone_out (alarme de zone, oxygène épuisé) | 5813 | -17,8 / -1,2 | 4197 | -17,6 / -1,0 |

Les trois dernières répliques (alarme de zone d'air, voir `companion-mod/README.md`) sont générées avec la même voix et le même filtre que les autres (`--only zone_leak,zone_low,zone_out`) ; `zone_low` en anglais est un peu plus basse (-20,9 dB de moyenne).

## Sons de la cinématique et de l'alarme

Synthétisés par `companion-mod/tools/gen_intro_sounds.py` (numpy, aucun échantillon extérieur), propres au projet : `oxygen/alarm.ogg` (0,55 s, deux impulsions, crête -1,9 dB, jouée à 0,8 de volume), `intro/descent.ogg` (9,5 s, crête -3,0 dB), `intro/impact.ogg` (5,0 s, crête -2,5 dB). Sous-titres `subtitles.gscore.oxygen.alarm`, `subtitles.gscore.intro.descent`, `subtitles.gscore.intro.impact`.

Les voix ne sont plus absentes du projet : la note précédente (« Aucune voix synthétique n'est utilisée ») ne vaut que pour les sons du manque d'air listés plus haut.

Pas encore écoutés par un joueur (ni les voix, ni la cinématique) : les niveaux relatifs (volumes dans `sounds.json`) et les découpes ont été vérifiés par les durées et les crêtes, pas à l'oreille.

## Sons de l'alarme de zone d'air

Synthétisés par `companion-mod/tools/gen_zone_alarm_sounds.py` (numpy, aucun échantillon extérieur), propres au projet : `oxygen/zone_alarm.ogg` (1,1 s, sirène de vaisseau sci-fi faite pour la boucle : montée rapide puis longue plainte descendante de 880 à 440 Hz, deux dents de scie désaccordées et un sous-grave, filtre qui se ferme avec la hauteur, léger trémolo numérique, écho circulaire dont la queue boucle sur le début ; moyenne -8,8 dB, crête -1,7 dB, -8,7 LUFS ; volume 0,7 dans `sounds.json` puis 0,8 en jeu, ce qui donne à peu près la même sonie que l'ancien klaxon à deux notes (-4,7 LUFS à 0,45) ; rejoué toutes les 1,1 s par `AirAlarmHud`) pour la fuite d'air et l'oxygène épuisé. Référence de style : « Scifi Alarm Loop » d'Epidemic Sound (8 s), ni copiée ni téléchargée (licence payante) : le son est une synthèse originale du projet, libre de droits pour le pack (pas de clé ElevenLabs disponible dans l'environnement de l'agent, aucun son CC0 retenu) ; `oxygen/zone_warning.ogg` (0,62 s, trois bips doux à 990 Hz, moyenne -11,3 dB, crête -3,8 dB, volume 0,55) pour l'oxygène bas. Sous-titres `subtitles.gscore.oxygen.zone_alarm` et `subtitles.gscore.oxygen.zone_warning`. Pas écoutés à l'oreille : niveaux vérifiés par volumedetect seulement.

## Ambiance sonore du crash de la Méridienne

Voix et effets de la cinématique d'intro (client seul), dans `assets/gscore/sounds/intro/fr/`, `intro/en/` (voix) et `intro/sfx/` (effets). Source du minutage, des textes et des prompts : `companion-mod/tools/crash/sequence.json`. Génération : `PYTHONIOENCODING=utf-8 python -P tools/gen_crash_audio.py <dossier de travail> --env <fichier .env> [--sfx-backend elevenlabs|local|auto] [--only id,id] [--force] [--excerpt <dossier>]`. Le script écrit les fichiers audio, `assets/gscore/intro/sequence.json` (minutage en ticks et durées, lu par le mod), les événements `intro.<langue>.<id>` et `intro.sfx.<id>` de `sounds.json` et les textes de langue (`gscore.intro.line.<id>`, `gscore.intro.speaker.<personnage>`, sous-titres des effets). L'option `--excerpt` produit aussi `extrait-fr.ogg` et `extrait-en.ogg` : la séquence mixée dans l'ordre réel, avec les mêmes minutages et volumes que le jeu, pour l'écoute hors du jeu.

- **Voix des personnages** : ElevenLabs, modèle `eleven_multilingual_v2`, voix de bibliothèque (premade) : annonceuse de bord Alice (`Xb7hH8MSUJpSbSDYk0k2`), pilote Adam (`pNInz6obpgDQGcFmaJgB`), contrôle Daniel (`onwK4e9ZLuTAKqWW03F9`). Filtre ffmpeg par personnage : haut-parleur de bord avec léger écho pour l'annonceuse, radio brouillée (bande étroite, bitcrush, souffle, coupures pour le contrôle) pour le pilote et le contrôle. Niveau ajusté par gain mesuré, crête limitée à -2 dB. La voix de VESTA, elle, est celle de Nicolas (section précédente).
- **Effets** : API sound generation d'ElevenLabs (`eleven_text_to_sound_v3`, repli v2), prompts dans `sequence.json`, puis découpe du silence, fondus et crête normalisée à -2 dBFS. Sans la permission `sound_generation` sur la clé, le script bascule sur une synthèse locale (`tools/gen_crash_sfx_local.py`, numpy et scipy, propre au projet) pour tous les effets sauf `screams`, qui n'existe qu'avec l'API.
- **Licences** : les sons générés avec ElevenLabs (voix et effets) sont produits avec le compte de Nicolas ; leur usage commercial dépend de l'offre ElevenLabs de ce compte (à vérifier avant une publication payante). Les voix premade sont des voix de bibliothèque ElevenLabs soumises aux conditions du service. Aucun échantillon extérieur n'est utilisé.
- **Sous-titres** : chaque effet a un sous-titre vanilla (`subtitles.gscore.intro.sfx.<id>`, visible si les sous-titres du jeu sont activés) ; chaque voix a en plus sa boîte de sous-titre dans la cinématique (étiquette du personnage, texte de la réplique), qui suit la langue de la voix de VESTA.
- **Minutage** : 18 s de chute (choc à 18,0 s), contre 10 s avant ; fondu au noir à 21,2 s, noir total à 22,7 s, deux bips à 24,0 s et 24,7 s, retour de la caméra à 25,3 s, puis réveil. Durée totale 28,3 s contre 19,8 s (+8,5 s).

| Son | Début (s) | Durée (ms) | Moyenne / crête (dB) | Volume en jeu | Origine |
|---|---|---|---|---|---|
| `intro/sfx/klaxon.ogg` | 0,00 | 6000 | -17,2 / -2,1 | 0,38 | ElevenLabs sound effects |
| `intro/sfx/hull_groan.ogg` | 1,00 | 3554 | -16,9 / -1,9 | 0,7 | ElevenLabs sound effects |
| `intro/sfx/boom_a.ogg` | 3,10 | 2134 | -18,0 / -2,1 | 0,75 | ElevenLabs sound effects |
| `intro/fr/bord_alert.ogg` (annonce de bord) | 0,20 | 4839 | -19,7 / -2,0 | 1,0 | ElevenLabs, Alice (premade) |
| `intro/en/bord_alert.ogg` (ship announcer) | 0,20 | 4541 | -19,1 / -2,1 | 1,0 | ElevenLabs, Alice (premade) |
| `intro/sfx/depressurize.ogg` | 5,00 | 3355 | -17,0 / -2,0 | 0,45 | ElevenLabs sound effects |
| `intro/sfx/reentry.ogg` | 6,00 | 9804 | -16,5 / -2,1 | 0,5 | ElevenLabs sound effects |
| `intro/sfx/boom_b.ogg` | 8,30 | 2383 | -19,5 / -0,5 | 0,75 | ElevenLabs sound effects |
| `intro/sfx/squelch.ogg` | 9,20 | 972 | -27,6 / -1,6 | 0,7 | ElevenLabs sound effects |
| `intro/fr/radio_pilot.ogg` (pilote (radio)) | 9,40 | 3305 | -21,2 / -3,4 | 1,0 | ElevenLabs, Adam (premade) |
| `intro/en/radio_pilot.ogg` (pilot (radio)) | 9,40 | 2565 | -21,1 / -4,0 | 1,0 | ElevenLabs, Adam (premade) |
| `intro/sfx/screams.ogg` | 12,90 | 2442 | -17,4 / -2,2 | 0,22 | ElevenLabs sound effects |
| `intro/fr/radio_control.ogg` (contrôle (radio)) | 12,95 | 1768 | -25,4 / -3,9 | 1,0 | ElevenLabs, Daniel (premade) |
| `intro/en/radio_control.ogg` (control (radio)) | 12,95 | 1895 | -23,5 / -6,0 | 1,0 | ElevenLabs, Daniel (premade) |
| `intro/sfx/metal_tear.ogg` | 14,20 | 2822 | -16,3 / -1,0 | 0,6 | ElevenLabs sound effects |
| `intro/fr/count_2.ogg` (annonce de bord) | 15,60 | 883 | -19,4 / -4,1 | 1,0 | ElevenLabs, Alice (premade) |
| `intro/en/count_2.ogg` (ship announcer) | 15,60 | 859 | -19,3 / -4,1 | 1,0 | ElevenLabs, Alice (premade) |
| `intro/fr/count_1.ogg` (annonce de bord) | 16,80 | 747 | -20,4 / -3,1 | 1,0 | ElevenLabs, Alice (premade) |
| `intro/en/count_1.ogg` (ship announcer) | 16,80 | 750 | -19,4 / -2,0 | 1,0 | ElevenLabs, Alice (premade) |
| `intro/sfx/radio_fade.ogg` | 19,40 | 2939 | -32,3 / -2,1 | 0,6 | ElevenLabs sound effects |
| `intro/sfx/wake_beep.ogg` | 24,00 | 146 | -8,6 / -2,0 | 0,55 | ElevenLabs sound effects |
| `intro/sfx/wake_beep.ogg` | 24,70 | 146 | -8,6 / -2,0 | 0,55 | ElevenLabs sound effects |

Les extraits d'écoute (`extrait-fr.ogg`, `extrait-en.ogg`) durent environ 34 s et incluent `descent.ogg`, `impact.ogg` et les répliques de VESTA (alerte au début, réveil après les bips). Rien de tout cela n'a encore été écouté dans le jeu : seuls les durées, les niveaux et l'enchaînement mixé hors du jeu sont vérifiés.
