# Quêtes des ères 4 à 6 : plan

Suite de `ere2-ere3.md`. Les recettes citées sont dans `pack/overrides/kubejs/server_scripts/recipes/era4_magnetosphere.js`, `era5_eveil.js`, `era6_synthese.js`, et les exigences du Cœur dans `pack/overrides/kubejs/data/gscore/gscore/genesis_stage/4.json` à `6.json`.

## Ère 4 : Magnétosphère (`magnetosphere`, groupe Histoire, ordre 5)

But : arrêter les tempêtes solaires. Électronique fine (AE2), électroaimants (NuclearCraft), Résonance (Malum, Iron's Spells).

| # | id | Titre FR | Tâche | Dépend de |
|---|---|---|---|---|
| 1 | tempetes | Le ciel qui brûle | coche (VESTA : les tempêtes solaires et la Magnétosphère) | biosphere:palier3 |
| 2 | meteorite | Pierre tombée du ciel | 1 ae2:sky_stone_block | tempetes |
| 3 | quartz | Quartz certus | 16 ae2:certus_quartz_crystal | meteorite |
| 4 | inscripteur | L'inscripteur | 1 ae2:inscriber | quartz |
| 5 | silicium | Silicium gravé | 8 ae2:printed_silicon | inscripteur |
| 6 | processeur | Processeur ionique | 8 galactic:ionic_processor | silicium, biosphere:circuit_org |
| 7 | reseau | Le réseau ME | 1 ae2:controller | processeur |
| 8 | electroaimant | Électroaimants | 8 nuclearcraft:basic_electromagnet | tempetes |
| 9 | nether | Le Manteau d'Ysora | dimension minecraft:the_nether | tempetes |
| 10 | brasier | Le brûleur | 1 create:blaze_burner | nether |
| 11 | ames | Acier d'âme | 8 malum:soul_stained_steel_ingot | nether |
| 12 | arcane | Essence arcanique | 16 irons_spellbooks:arcane_essence | tempetes |
| 13 | alliage | Alliage de Résonance | 8 galactic:resonance_alloy | brasier, ames, arcane |
| 14 | bobine | Bobine magnétique | 8 galactic:magnetic_coil | alliage, processeur, electroaimant |
| 15 | circuits_av | Circuits avancés | 16 mekanism:advanced_control_circuit | tempetes |
| 16 | palier4 | Magnétosphère | progrès gscore:genesis/stage_4 | bobine, circuits_av, reseau |

## Ère 5 : Éveil (`eveil`, groupe Histoire, ordre 6)

But : quitter Ysora, affronter les gardiens, décoder les Archives, forger les Clés de Porte.

| # | id | Titre FR | Tâche | Dépend de |
|---|---|---|---|---|
| 1 | calme | Le calme | coche (fin des tempêtes, VESTA lit le ciel) | magnetosphere:palier4 |
| 2 | nasa | La table de la NASA | 1 ad_astra:nasa_workbench | calme |
| 3 | fusee | Fusée de rang 1 | 1 ad_astra:tier_1_rocket | nasa |
| 4 | combinaison | Respirer ailleurs | 1 ad_astra:space_helmet, 1 ad_astra:space_suit, 1 ad_astra:space_pants, 1 ad_astra:space_boots | nasa |
| 5 | lune | La première lune | dimension ad_astra:moon | fusee, combinaison |
| 6 | desh | Le desh | 16 ad_astra:desh_ingot | lune |
| 7 | gardien | Les gardiens | tuer 1 cataclysm:ignis OU 1 cataclysm:netherite_monstrosity OU 1 cataclysm:the_harbinger (quête à dépendance « one » de trois sous-quêtes de chasse) | calme |
| 8 | fragment | Fragment d'Architecte | 4 galactic:architect_fragment | gardien |
| 9 | orbe | L'orbe d'énergie | 1 powah:energizing_orb | calme |
| 10 | decode | Décoder les Archives | 8 galactic:decoded_fragment | fragment, orbe |
| 11 | cle | Clé de Porte | 4 galactic:gate_key | decode, desh |
| 12 | elite | Circuits élites | 16 mekanism:elite_control_circuit | calme |
| 13 | palier5 | Éveil | progrès gscore:genesis/stage_5 | cle, elite |

## Ère 6 : Synthèse (`synthese`, groupe Histoire, ordre 7)

But : réunir science humaine et science des Architectes, préparer le Moteur Stellaire.

| # | id | Titre FR | Tâche | Dépend de |
|---|---|---|---|---|
| 1 | portes | Les Portes s'ouvrent | coche (VESTA et les Échos : ce que sont les Portes) | eveil:palier5 |
| 2 | sylve | Sylve | dimension twilightforest:twilight_forest | portes |
| 3 | trophees | Les gardiens de Sylve | 1 twilightforest:naga_trophy, 1 twilightforest:lich_trophy | sylve |
| 4 | ardent | Lingot ardent | 4 twilightforest:fiery_ingot | trophees |
| 5 | carminite | Carminite | 4 twilightforest:carminite | sylve |
| 6 | vide | Le Vide | dimension minecraft:the_end | portes |
| 7 | draconium | Draconium | 32 draconicevolution:draconium_ingot | vide |
| 8 | noyau_eveille | Noyau éveillé | 1 draconicevolution:awakened_core | draconium |
| 9 | antimatiere | Antimatière | 4 mekanism:pellet_antimatter | portes |
| 10 | ultime | Circuits ultimes | 8 mekanism:ultimate_control_circuit | portes |
| 11 | synthese | Noyau de Synthèse | 4 galactic:synthesis_core | ardent, carminite, noyau_eveille, antimatiere, ultime |
| 12 | chaos | Le noyau chaotique | 1 draconicevolution:chaotic_core | noyau_eveille |
| 13 | palier6 | Synthèse | progrès gscore:genesis/stage_6 | synthese, chaos |
| 14 | suite | Le Moteur Stellaire | coche (annonce de la suite : Moteur Stellaire et Cœur du Silence, contenu à venir) | palier6 |
