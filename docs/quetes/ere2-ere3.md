# Quêtes des ères 2 et 3 : plan

Suite de `ere0-ere1.md`. Même règles : chaque quête apprend un geste ou fait avancer l'histoire.

## Ère 2 : Hydrosphère (`hydrosphere`, groupe Histoire, ordre 3)

But du chapitre : monter l'industrie (acier, électricité, pression) pendant le palier Atmosphère, et livrer au Cœur de quoi faire tomber la pluie.

| # | id | Titre FR | Tâche | Dépend de |
|---|---|---|---|---|
| 1 | annonce | La promesse de la pluie | coche (VESTA explique le palier 2 et ses exigences) | atmosphere:palier1 |
| 2 | pylone | Une bulle d'air | 1 gscore:terraforming_pylon | annonce |
| 3 | courant | Le premier courant | 1 createaddition:alternator | annonce |
| 4 | maille_fer | Maille de fer | 1 exdeorum:iron_mesh | annonce |
| 5 | nickel | Nickel et plomb | 4 exdeorum:nickel_ore_chunk, 4 exdeorum:lead_ore_chunk | maille_fer |
| 6 | coke | Four à coke | 1 immersiveengineering:cokebrick (x27 pour le multibloc : demander 27) | annonce |
| 7 | haut_fourneau | Haut fourneau | 27 immersiveengineering:blastbrick | coke |
| 8 | acier | L'acier | 32 lingots d'acier (c:ingots/steel) | haut_fourneau |
| 9 | marteau_ie | Le marteau d'ingénieur | 1 immersiveengineering:hammer | acier |
| 10 | etabli | L'établi d'ingénieur | 1 immersiveengineering:workbench et 1 plan Composants (immersiveengineering:blueprint) | marteau_ie |
| 11 | tubes | Tubes électroniques | 8 immersiveengineering:electron_tube | etabli, nickel |
| 12 | circuit | Circuit à lampes | 6 galactic:valve_circuit | tubes, atmosphere:toles |
| 13 | compresseur | Air comprimé | 1 pneumaticcraft:air_compressor | annonce |
| 14 | fer_comprime | Fer comprimé | 16 pneumaticcraft:ingot_iron_compressed | compresseur |
| 15 | chambre | Chambre de pression | 1 pneumaticcraft:pressure_chamber_valve | fer_comprime |
| 16 | cellule | Cellule de pression | 4 galactic:pressure_cell | chambre |
| 17 | energie | Stocker l'énergie | 1 immersiveengineering:capacitor_lv | courant |
| 18 | livraison | Nourrir le Cœur | coche quand 12, 16 et 8 sont faites | circuit, cellule, acier, energie |
| 19 | palier2 | Hydrosphère | progrès gscore:genesis/stage_2 | livraison |

Récompense de palier2 : quelques seaux, un texte de VESTA sur la première pluie et sur les ruines visibles sous le régolithe lessivé.

## Ère 3 : Biosphère (`biosphere`, groupe Histoire, ordre 4)

But : faire naître la vie. Mekanism, Industrial Foregoing, agriculture et premiers pas dans la Résonance.

| # | id | Titre FR | Tâche | Dépend de |
|---|---|---|---|---|
| 1 | pluie | Il pleut sur Ysora | coche | hydrosphere:palier2 |
| 2 | eau | L'eau partout | 1 seau d'eau versé (coche, texte) puis 4 minecraft:water_bucket | pluie |
| 3 | osmium | L'osmium | 8 exdeorum:osmium_ore_chunk | pluie |
| 4 | infuseur | Infuseur métallurgique | 1 mekanism:metallurgic_infuser | osmium |
| 5 | circuit_meka | Circuit de contrôle | 16 mekanism:basic_control_circuit | infuseur, hydrosphere:circuit |
| 6 | enrichissement | Doubler le minerai | 1 mekanism:enrichment_chamber | circuit_meka |
| 7 | cadre | Cadre de machine | 2 industrialforegoing:machine_frame_pity | hydrosphere:cellule |
| 8 | latex | Le caoutchouc | 1 industrialforegoing:fluid_extractor | cadre |
| 9 | plastique | Plastique | 8 industrialforegoing:plastic | latex |
| 10 | sol_riche | Sol riche | 4 farmersdelight:rich_soil | pluie |
| 11 | bio | Biocarburant | 8 mekanism:bio_fuel | enrichissement |
| 12 | livre | Le carnet de la Résonance | 1 ars_nouveau:worn_notebook | pluie |
| 13 | source | La source | 1 ars_nouveau:source_jar et 1 ars_nouveau:source_gem | livre |
| 14 | appareil | L'appareil d'enchantement | 1 ars_nouveau:enchanting_apparatus | source |
| 15 | imbuement | Chambre d'imprégnation | 1 ars_nouveau:imbuement_chamber | source |
| 16 | circuit_org | Circuit organique | 4 galactic:organic_circuit | appareil, plastique |
| 17 | graine | Graine de biosphère | 8 galactic:biosphere_seed | imbuement, circuit_org, sol_riche, bio |
| 18 | echo | Le premier Écho | coche (premier contact narratif avec les Architectes par la Résonance) | source |
| 19 | palier3 | Biosphère | progrès gscore:genesis/stage_3 | graine, circuit_meka, cadre |

Récompense de palier3 : texte de VESTA (les animaux reviennent dans les zones terraformées ; le Gardien du Cratère s'éveille), quelques graines.
