# Lot A2 : remap des items RVII vers Ysora

Genere le 2026-12-13 depuis le registre d'un boot de test (serveur NeoForge 1.21.1, 274 mods, boot OK 369 OK, 0 FAIL, KubeJS 0 erreur). Source RVII : livre Ragnamod VII In The Sky 7.1.10, Minecraft 1.18.2 (lecture seule).

## Methode

1. `A2/extract_rvii.py` lit les 35 chapitres et les 4 tables de recompenses (SNBT) du livre RVII et extrait tous les ids : taches item, kill (entites), dimension, observation, icones, recompenses item, entrees des tables tirees par les taches random/choice, tags `itemfilters:tag` (convertis en `#ns:chemin`).
2. Le registre Ysora est lu pendant un boot de test (`A2/zz_dump_registry.js`, script KubeJS temporaire, supprime du depot apres le boot) : items, blocs, fluides, entity_type, dimensions, biomes, structures, avancements, et tags d'items, blocs, fluides et entity_type avec leur taille.
3. `A2/noms.py` lit les noms en jeu (`en_us`) des jars RVII (instance Forge 1.18.2 : 279 jars 1.18.2 dans mods/, et non 1.20.1 comme indique dans le brief) et des jars Ysora, ainsi que les lang KubeJS.
4. `A2/build_remap.py` classe chaque id, sans saisie manuelle :
   - `identique` : l'id existe dans le registre Ysora (taille > 0 pour un tag).
   - `remappe`, seulement dans ces cas : (a) item ou entite, meme namespace (meme mod) dans Ysora, un seul id Ysora avec le meme nom en jeu ; (b) tag `#forge:X` remplace par `#c:X` (convention NeoForge) si non vide ; (c) tags Powah au pluriel (`powah:energy_cable` vers `powah:energy_cables`), verifies par `A2/manuel.py` : tous les membres du tag RVII sont dans le tag Ysora du jar Powah 6.2.10.
   - `absent` sinon. La raison dit si le mod est absent d'Ysora (`mod absent`) ou si l'id manque dans un mod present, avec un candidat cite (jamais remappe).

## Resume

| Statut | Ids | Refs (quetes) |
|---|---|---|
| identique | 1865 | 2569 |
| remappe | 78 | 78 |
| absent | 1277 | 1739 |

Total ids RVII : **3220** = 1865 identiques + 78 remappes + 1277 absents. Refs = nombre de quetes distinctes qui citent l'id (directement ou via une table).

Quetes RVII touchees par au moins un absent : **1102** sur 2132 quetes citant un id (les 35 chapitres sont lus). Absents dans un mod absent d'Ysora : 1092 ids, 1346 refs. Absents dans un mod present : 185 ids, 393 refs.

Cinq ids n'ont aucune quete : ils servent seulement d'icone de chapitre ou sont dans une table de loot non utilisee (`beginning`, `infinity_blade`).

## Remaps

| Id RVII | Id Ysora | Refs | Raison |
|---|---|---|---|
| `#forge:logs/archwood` | `#c:logs/archwood` | 1 | tag forge: remplace par c: (convention NeoForge), taille > 0 |
| `#powah:ender_cell` | `#powah:ender_cells` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:ender_cells (jar Powah 6.2.10 verifie) |
| `#powah:ender_gate` | `#powah:ender_gates` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:ender_gates (jar Powah 6.2.10 verifie) |
| `#powah:energizing_rod` | `#powah:energizing_rods` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:energizing_rods (jar Powah 6.2.10 verifie) |
| `#powah:energy_cable` | `#powah:energy_cables` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:energy_cables (jar Powah 6.2.10 verifie) |
| `#powah:energy_cell` | `#powah:energy_cells` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:energy_cells (jar Powah 6.2.10 verifie) |
| `#powah:energy_discharger` | `#powah:energy_dischargers` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:energy_dischargers (jar Powah 6.2.10 verifie) |
| `#powah:energy_hopper` | `#powah:energy_hoppers` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:energy_hoppers (jar Powah 6.2.10 verifie) |
| `#powah:furnator` | `#powah:furnators` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:furnators (jar Powah 6.2.10 verifie) |
| `#powah:magmator` | `#powah:magmators` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:magmators (jar Powah 6.2.10 verifie) |
| `#powah:player_transmitter` | `#powah:player_transmitters` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:player_transmitters (jar Powah 6.2.10 verifie) |
| `#powah:reactor` | `#powah:reactors` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:reactors (jar Powah 6.2.10 verifie) |
| `#powah:solar_panel` | `#powah:solar_panels` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:solar_panels (jar Powah 6.2.10 verifie) |
| `#powah:thermo_generator` | `#powah:thermo_generators` | 1 | tag Powah au pluriel : 7 membres RVII inclus dans powah:thermo_generators (jar Powah 6.2.10 verifie) |
| `apotheosis:epic_material` | `apotheosis:arcane_sands` | 1 | renommage (meme mod apotheosis, meme nom en jeu « Arcane Sands ») |
| `chipped:cobweb_9` | `chipped:stringy_cobweb` | 1 | renommage (meme mod chipped, meme nom en jeu « Stringy Cobweb ») |
| `chipped:raw_gold_block_23` | `chipped:creeper_raw_gold_block_carving` | 1 | renommage (meme mod chipped, meme nom en jeu « Creeper Raw Gold Block Carving ») |
| `chipped:shroomlight_12` | `chipped:reinforced_shroomlight` | 1 | renommage (meme mod chipped, meme nom en jeu « Reinforced Shroomlight ») |
| `chipped:yellow_concrete_19` | `chipped:striped_yellow_concrete` | 1 | renommage (meme mod chipped, meme nom en jeu « Striped Yellow Concrete ») |
| `clickmachine:auto_clicker` | `clickmachine:click_machine` | 1 | renommage (meme mod clickmachine, meme nom en jeu « Click Machine ») |
| `draconicevolution:chaotic_aoe_module` | `draconicevolution:item_chaotic_aoe` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic AOE Module ») |
| `draconicevolution:chaotic_damage_module` | `draconicevolution:item_chaotic_damage` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Damage Module ») |
| `draconicevolution:chaotic_energy_module` | `draconicevolution:item_chaotic_energy` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Energy Module ») |
| `draconicevolution:chaotic_flight_module` | `draconicevolution:item_chaotic_flight` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Flight Module ») |
| `draconicevolution:chaotic_large_shield_capacity_module` | `draconicevolution:item_chaotic_large_shield_capacity` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Large Shield Capacity Module ») |
| `draconicevolution:chaotic_proj_accuracy_module` | `draconicevolution:item_chaotic_proj_accuracy` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Projectile Accuracy Module ») |
| `draconicevolution:chaotic_proj_damage_module` | `draconicevolution:item_chaotic_proj_damage` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Projectile Damage Module ») |
| `draconicevolution:chaotic_proj_grav_comp_module` | `draconicevolution:item_chaotic_proj_grav_comp` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Projectile Gravity Compensation Module ») |
| `draconicevolution:chaotic_proj_penetration_module` | `draconicevolution:item_chaotic_proj_penetration` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Projectile Penetration Module ») |
| `draconicevolution:chaotic_proj_velocity_module` | `draconicevolution:item_chaotic_proj_velocity` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Projectile Velocity Module ») |
| `draconicevolution:chaotic_shield_capacity_module` | `draconicevolution:item_chaotic_shield_capacity` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Shield Capacity Module ») |
| `draconicevolution:chaotic_shield_control_module` | `draconicevolution:item_chaotic_shield_control` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Shield Control Module ») |
| `draconicevolution:chaotic_shield_recovery_module` | `draconicevolution:item_chaotic_shield_recovery` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Shield Recovery Module ») |
| `draconicevolution:chaotic_speed_module` | `draconicevolution:item_chaotic_speed` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Speed Module ») |
| `draconicevolution:chaotic_undying_module` | `draconicevolution:item_chaotic_undying` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Chaotic Undying Module ») |
| `draconicevolution:draconic_aoe_module` | `draconicevolution:item_draconic_aoe` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic AOE Module ») |
| `draconicevolution:draconic_damage_module` | `draconicevolution:item_draconic_damage` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Damage Module ») |
| `draconicevolution:draconic_energy_module` | `draconicevolution:item_draconic_energy` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Energy Module ») |
| `draconicevolution:draconic_flight_module` | `draconicevolution:item_draconic_flight` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Flight Module ») |
| `draconicevolution:draconic_large_shield_capacity_module` | `draconicevolution:item_draconic_large_shield_capacity` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Large Shield Capacity Module ») |
| `draconicevolution:draconic_proj_accuracy_module` | `draconicevolution:item_draconic_proj_accuracy` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Projectile Accuracy Module ») |
| `draconicevolution:draconic_proj_anti_immune_module` | `draconicevolution:item_draconic_proj_anti_immune` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Projectile Immunity Cancellation Module ») |
| `draconicevolution:draconic_proj_damage_module` | `draconicevolution:item_draconic_proj_damage` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Projectile Damage Module ») |
| `draconicevolution:draconic_proj_grav_comp_module` | `draconicevolution:item_draconic_proj_grav_comp` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Projectile Gravity Compensation Module ») |
| `draconicevolution:draconic_proj_penetration_module` | `draconicevolution:item_draconic_proj_penetration` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Projectile Penetration Module ») |
| `draconicevolution:draconic_proj_velocity_module` | `draconicevolution:item_draconic_proj_velocity` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Projectile Velocity Module ») |
| `draconicevolution:draconic_shield_capacity_module` | `draconicevolution:item_draconic_shield_capacity` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Shield Capacity Module ») |
| `draconicevolution:draconic_shield_control_module` | `draconicevolution:item_draconic_shield_control` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Shield Control Module ») |
| `draconicevolution:draconic_shield_recovery_module` | `draconicevolution:item_draconic_shield_recovery` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Shield Recovery Module ») |
| `draconicevolution:draconic_speed_module` | `draconicevolution:item_draconic_speed` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Speed Module ») |
| `draconicevolution:draconic_undying_module` | `draconicevolution:item_draconic_undying` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Draconic Undying Module ») |
| `draconicevolution:draconium_aoe_module` | `draconicevolution:item_draconium_aoe` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « AOE Module ») |
| `draconicevolution:draconium_damage_module` | `draconicevolution:item_draconium_damage` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Damage Module ») |
| `draconicevolution:draconium_energy_module` | `draconicevolution:item_draconium_energy` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Energy Module ») |
| `draconicevolution:draconium_speed_module` | `draconicevolution:item_draconium_speed` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Speed Module ») |
| `draconicevolution:wyvern_aoe_module` | `draconicevolution:item_wyvern_aoe` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern AOE Module ») |
| `draconicevolution:wyvern_auto_fire_module` | `draconicevolution:item_wyvern_auto_fire` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Auto Fire Module ») |
| `draconicevolution:wyvern_damage_module` | `draconicevolution:item_wyvern_damage` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Damage Module ») |
| `draconicevolution:wyvern_energy_module` | `draconicevolution:item_wyvern_energy` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Energy Module ») |
| `draconicevolution:wyvern_flight_module` | `draconicevolution:item_wyvern_flight` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Flight Module ») |
| `draconicevolution:wyvern_hill_step_module` | `draconicevolution:item_wyvern_hill_step` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Hill Step Module ») |
| `draconicevolution:wyvern_large_shield_capacity_module` | `draconicevolution:item_wyvern_large_shield_capacity` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Large Shield Capacity Module ») |
| `draconicevolution:wyvern_proj_accuracy_module` | `draconicevolution:item_wyvern_proj_accuracy` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Projectile Accuracy Module ») |
| `draconicevolution:wyvern_proj_damage_module` | `draconicevolution:item_wyvern_proj_damage` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Projectile Damage Module ») |
| `draconicevolution:wyvern_proj_grav_comp_module` | `draconicevolution:item_wyvern_proj_grav_comp` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Projectile Gravity Compensation Module ») |
| `draconicevolution:wyvern_proj_penetration_module` | `draconicevolution:item_wyvern_proj_penetration` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Projectile Penetration Module ») |
| `draconicevolution:wyvern_proj_velocity_module` | `draconicevolution:item_wyvern_proj_velocity` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Projectile Velocity Module ») |
| `draconicevolution:wyvern_shield_capacity_module` | `draconicevolution:item_wyvern_shield_capacity` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Shield Capacity Module ») |
| `draconicevolution:wyvern_shield_control_module` | `draconicevolution:item_wyvern_shield_control` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Shield Control Module ») |
| `draconicevolution:wyvern_shield_recovery_module` | `draconicevolution:item_wyvern_shield_recovery` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Shield Recovery Module ») |
| `draconicevolution:wyvern_speed_module` | `draconicevolution:item_wyvern_speed` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Speed Module ») |
| `draconicevolution:wyvern_undying_module` | `draconicevolution:item_wyvern_undying` | 1 | renommage (meme mod draconicevolution, meme nom en jeu « Wyvern Undying Module ») |
| `dummmmmmy:target_dummy_placer` | `dummmmmmy:target_dummy` | 1 | renommage (meme mod dummmmmmy, meme nom en jeu « Target Dummy ») |
| `hostilenetworks:empty_prediction` | `hostilenetworks:prediction_matrix` | 1 | renommage (meme mod hostilenetworks, meme nom en jeu « Prediction Matrix ») |
| `immersiveengineering:armor_faraday_chest` | `immersiveengineering:armor_faraday_chestplate` | 1 | renommage (meme mod immersiveengineering, meme nom en jeu « Faraday Chestplate ») |
| `immersiveengineering:armor_faraday_feet` | `immersiveengineering:armor_faraday_boots` | 1 | renommage (meme mod immersiveengineering, meme nom en jeu « Faraday Boots ») |
| `immersiveengineering:armor_faraday_head` | `immersiveengineering:armor_faraday_helmet` | 1 | renommage (meme mod immersiveengineering, meme nom en jeu « Faraday Helmet ») |
| `immersiveengineering:armor_faraday_legs` | `immersiveengineering:armor_faraday_leggings` | 1 | renommage (meme mod immersiveengineering, meme nom en jeu « Faraday Leggings ») |

## Mods RVII absents d'Ysora entiers

68 namespaces n'ont aucun id dans le registre Ysora : `ae2things`, `appbot`, `avaritia`, `beyond_earth`, `beyond_earth_giselle_addon`, `biomancy`, `bloodmagic`, `blue_skies`, `buildinggadgets`, `byg`, `cable_facades`, `camera`, `chickenchunks`, `compactcrafting`, `compressium`, `constructionwand`, `create_confectionery`, `create_sa`, `createqol`, `createsifter`, `dankstorage`, `darkerdepths`, `darkutils`, `decorative_blocks`, `dustrial_decor`, `enderchests`, `endertanks`, `engineersdecor`, `exnihilosequentia`, `fe_transformer`, `ftbic`, `gemsnjewels`, `gravitationalmodulatingunittweaks`, `hexerei`, `immersivepetroleum`, `javd`, `justhammers`, `kubejs`, `matc`, `materialis`, `miningmaster`, `miniutilities`, `myrtrees`, `mythicbotany`, `nomowanderer`, `packagedauto`, `packagedavaritia`, `ragnamod_seven`, `rainshield`, `redstone_arsenal`, `rftoolspower`, `rftoolsstorage`, `rftoolsutility`, `simplemagnets`, `solarflux`, `spirit`, `summoningrituals`, `supercircuitmaker`, `telepastries`, `thermal`, `thermal_extra`, `tinkers_reforged`, `toolbelt`, `travel_anchors`, `trofers`, `warden_and_sculk`, `woodenbucket`, `wormhole`.

`ragnamod_seven` (274 ids) : ce sont les items propres a Ragnamod (`tiny_agglomerate`, etc.), a remplacer par nos items ou retirer en Q0.

## Absents par mod

Refs = quetes RVII touchees. Trie par refs decroissantes. `mod absent` = namespace absent du registre Ysora.

| Mod | Statut du mod | Ids absents | Refs |
|---|---|---|---|
| `ragnamod_seven` | mod absent | 274 | 283 |
| `chickens` | mod present | 4 | 187 |
| `thermal` | mod absent | 112 | 173 |
| `bloodmagic` | mod absent | 94 | 125 |
| `ftbic` | mod absent | 95 | 115 |
| `blue_skies` | mod absent | 92 | 104 |
| `beyond_earth` | mod absent | 43 | 70 |
| `mysticalagriculture` | mod present | 70 | 70 |
| `trofers` | mod absent | 1 | 61 |
| `mythicbotany` | mod absent | 39 | 43 |
| `avaritia` | mod absent | 27 | 39 |
| `tconstruct` | mod present | 36 | 39 |
| `hexerei` | mod absent | 28 | 31 |
| `solarflux` | mod absent | 28 | 28 |
| `forbidden_arcanus` | mod present | 21 | 25 |
| `tinkers_reforged` | mod absent | 23 | 23 |
| `thermal_extra` | mod absent | 16 | 20 |
| `compressium` | mod absent | 19 | 19 |
| `occultism` | mod present | 4 | 18 |
| `spirit` | mod absent | 12 | 16 |
| `biomancy` | mod absent | 13 | 14 |
| `immersivepetroleum` | mod absent | 12 | 14 |
| `supercircuitmaker` | mod absent | 13 | 13 |
| `industrialforegoing` | mod present | 7 | 10 |
| `ars_nouveau` | mod present | 8 | 8 |
| `dankstorage` | mod absent | 8 | 8 |
| `rftoolsstorage` | mod absent | 7 | 7 |
| `rftoolsutility` | mod absent | 7 | 7 |
| `compactmachines` | mod present | 6 | 6 |
| `createsifter` | mod absent | 6 | 6 |
| `miniutilities` | mod absent | 6 | 6 |
| `telepastries` | mod absent | 6 | 6 |
| `wormhole` | mod absent | 6 | 6 |
| `beyond_earth_giselle_addon` | mod absent | 4 | 5 |
| `buildinggadgets` | mod absent | 5 | 5 |
| `engineersdecor` | mod absent | 4 | 5 |
| `exnihilosequentia` | mod absent | 5 | 5 |
| `matc` | mod absent | 5 | 5 |
| `rftoolspower` | mod absent | 5 | 5 |
| `botanypotstiers` | mod present | 4 | 4 |
| `byg` | mod absent | 4 | 4 |
| `constructionwand` | mod absent | 4 | 4 |
| `createqol` | mod absent | 3 | 4 |
| `myrtrees` | mod absent | 4 | 4 |
| `packagedauto` | mod absent | 4 | 4 |
| `simplemagnets` | mod absent | 4 | 4 |
| `ae2things` | mod absent | 3 | 3 |
| `cable_facades` | mod absent | 3 | 3 |
| `chemlib` | mod present | 1 | 3 |
| `create_sa` | mod absent | 3 | 3 |
| `gemsnjewels` | mod absent | 3 | 3 |
| `hostilenetworks` | mod present | 3 | 3 |
| `justhammers` | mod absent | 3 | 3 |
| `malum` | mod present | 4 | 3 |
| `quark` | mod present | 2 | 3 |
| `woodenbucket` | mod absent | 1 | 3 |
| `ae2` | mod present | 2 | 2 |
| `apotheosis` | mod present | 2 | 2 |
| `appbot` | mod absent | 2 | 2 |
| `camera` | mod absent | 2 | 2 |
| `chickenchunks` | mod absent | 2 | 2 |
| `compactcrafting` | mod absent | 2 | 2 |
| `create_confectionery` | mod absent | 2 | 2 |
| `enderchests` | mod absent | 2 | 2 |
| `endertanks` | mod absent | 2 | 2 |
| `immersiveengineering` | mod present | 2 | 2 |
| `kubejs` | mod absent | 2 | 2 |
| `nomowanderer` | mod absent | 2 | 2 |
| `toolbelt` | mod absent | 2 | 2 |
| `travel_anchors` | mod absent | 2 | 2 |
| `warden_and_sculk` | mod absent | 2 | 2 |
| `ae2wtlib` | mod present | 1 | 1 |
| `alchemistry` | mod present | 1 | 1 |
| `botania` | mod present | 1 | 1 |
| `botanypots` | mod present | 1 | 1 |
| `chipped` | mod present | 1 | 1 |
| `create_enchantment_industry` | mod present | 1 | 1 |
| `darkerdepths` | mod absent | 1 | 1 |
| `darkutils` | mod absent | 1 | 1 |
| `decorative_blocks` | mod absent | 1 | 1 |
| `dustrial_decor` | mod absent | 1 | 1 |
| `fe_transformer` | mod absent | 1 | 1 |
| `gravitationalmodulatingunittweaks` | mod absent | 1 | 1 |
| `ironfurnaces` | mod present | 1 | 1 |
| `javd` | mod absent | 1 | 1 |
| `materialis` | mod absent | 1 | 1 |
| `mekanism` | mod present | 1 | 1 |
| `miningmaster` | mod absent | 2 | 1 |
| `packagedavaritia` | mod absent | 1 | 1 |
| `rainshield` | mod absent | 1 | 1 |
| `redstone_arsenal` | mod absent | 1 | 1 |
| `summoningrituals` | mod absent | 1 | 1 |
| `tempad` | mod present | 1 | 0 |

### ragnamod_seven (mod absent, 274 ids, 283 refs)

- `ragnamod_seven:ghast_cow_tear` (item, 3)
- `ragnamod_seven:advanced_reactor_casing` (item, 2)
- `ragnamod_seven:advanced_reactor_glass` (item, 2)
- `ragnamod_seven:condensed_ingot` (item, 2)
- `ragnamod_seven:ftp` (item, 2)
- `ragnamod_seven:sculk_singularity` (item, 2)
- `ragnamod_seven:shub_niggurath_ingot_block` (item, 2)
- `ragnamod_seven:sphere` (item, 2)
- `#ragnamod_seven:tiny_agglomerate` (tag, 1)
- `ragnamod_seven:abjuration_essence_singularity` (item, 1)
- `ragnamod_seven:agglomerate_matter_ae2` (item, 1)
- `ragnamod_seven:agglomerate_matter_ars` (item, 1)
- `ragnamod_seven:agglomerate_matter_blocky` (item, 1)
- `ragnamod_seven:agglomerate_matter_blood_magic` (item, 1)
- `ragnamod_seven:agglomerate_matter_blue_skies` (item, 1)
- `ragnamod_seven:agglomerate_matter_botania` (item, 1)
- `ragnamod_seven:agglomerate_matter_create` (item, 1)
- `ragnamod_seven:agglomerate_matter_evil_craft` (item, 1)
- `ragnamod_seven:agglomerate_matter_forbidden_arcanus` (item, 1)
- `ragnamod_seven:agglomerate_matter_ftbic` (item, 1)
- `ragnamod_seven:agglomerate_matter_mekanism` (item, 1)
- `ragnamod_seven:agglomerate_matter_minecraft1` (item, 1)
- `ragnamod_seven:agglomerate_matter_minecraft2` (item, 1)
- `ragnamod_seven:agglomerate_matter_minecraft3` (item, 1)
- `ragnamod_seven:agglomerate_matter_mobs` (item, 1)
- `ragnamod_seven:agglomerate_matter_pneumaticcraft` (item, 1)
- `ragnamod_seven:agglomerate_matter_powah` (item, 1)
- `ragnamod_seven:agglomerate_matter_psi` (item, 1)
- `ragnamod_seven:agglomerate_matter_space` (item, 1)
- `ragnamod_seven:agglomerate_matter_tconstruct` (item, 1)
- `ragnamod_seven:agglomerate_matter_tech` (item, 1)
- `ragnamod_seven:agglomerate_matter_thermal` (item, 1)
- `ragnamod_seven:agglomerate_matter_twilight` (item, 1)
- `ragnamod_seven:agglomerate_matter_undergarden` (item, 1)
- `ragnamod_seven:air_essence_singularity` (item, 1)
- `ragnamod_seven:alfsteel_crux` (item, 1)
- `ragnamod_seven:alfsteel_singularity` (item, 1)
- `ragnamod_seven:alphayeti_singularity` (item, 1)
- `ragnamod_seven:amethyst_bronze_singularity` (item, 1)
- `ragnamod_seven:amethyst_singularity` (item, 1)
- `ragnamod_seven:andesite_pebble` (item, 1)
- `ragnamod_seven:antimatter_crux` (item, 1)
- `ragnamod_seven:antimatter_pellet_block` (item, 1)
- `ragnamod_seven:antimatter_singularity` (item, 1)
- `ragnamod_seven:aquite_singularity` (item, 1)
- `ragnamod_seven:arcanecrystal_singularity` (item, 1)
- `ragnamod_seven:basalz_singularity` (item, 1)
- `ragnamod_seven:black_psimetal_singularity` (item, 1)
- `ragnamod_seven:black_sphere` (item, 1)
- `ragnamod_seven:blazingcrystal_singularity` (item, 1)
- `ragnamod_seven:blitz_singularity` (item, 1)
- `ragnamod_seven:blizz_singularity` (item, 1)
- `ragnamod_seven:blood_waxed_coal_singularity` (item, 1)
- `ragnamod_seven:bloodpotash_singularity` (item, 1)
- `ragnamod_seven:blue_antimatter_pellet` (item, 1)
- `ragnamod_seven:blue_gem` (item, 1)
- `ragnamod_seven:cake_mold` (item, 1)
- `ragnamod_seven:calculation_processor_singularity` (item, 1)
- `ragnamod_seven:calorite_singularity` (item, 1)
- `ragnamod_seven:capacitor_singularity` (item, 1)
- `ragnamod_seven:carminite_singularity` (item, 1)
- `ragnamod_seven:catalyzinggland_singularity` (item, 1)
- `ragnamod_seven:cerebral_singularity` (item, 1)
- `ragnamod_seven:certus_quartz_crystal_singularity` (item, 1)
- `ragnamod_seven:chaos_dust` (item, 1)
- `ragnamod_seven:chaotic_crux` (item, 1)
- `ragnamod_seven:charoite_singularity` (item, 1)
- `ragnamod_seven:cheese_singularity` (item, 1)
- `ragnamod_seven:chemical_core` (item, 1)
- `ragnamod_seven:chemical_draconium_ingot` (item, 1)
- `ragnamod_seven:cloggrum_singularity` (item, 1)
- `ragnamod_seven:coal_singularity` (item, 1)
- `ragnamod_seven:cobalt_singularity` (item, 1)
- `ragnamod_seven:compactmachinewall_singularity` (item, 1)
- `ragnamod_seven:compressedcoalball_singularity` (item, 1)
- `ragnamod_seven:condensed_blood_singularity` (item, 1)
- `ragnamod_seven:conquest_block` (item, 1)
- `ragnamod_seven:conquest_boots` (item, 1)
- `ragnamod_seven:conquest_chestplate` (item, 1)
- `ragnamod_seven:conquest_essence` (item, 1)
- `ragnamod_seven:conquest_essence_materialized` (item, 1)
- `ragnamod_seven:conquest_helmet` (item, 1)
- `ragnamod_seven:conquest_ingot` (item, 1)
- `ragnamod_seven:conquest_leggings` (item, 1)
- `ragnamod_seven:copper_singularity` (item, 1)
- `ragnamod_seven:corrosivewill_singularity` (item, 1)
- `ragnamod_seven:creative_tc_crystal` (item, 1)
- `ragnamod_seven:cyan_gem` (item, 1)
- `ragnamod_seven:dark_gem_singularity` (item, 1)
- `ragnamod_seven:dark_matter_singularity` (item, 1)
- `ragnamod_seven:darknetherstar_singularity` (item, 1)
- `ragnamod_seven:darkpower_singularity` (item, 1)
- `ragnamod_seven:death_block` (item, 1)
- `ragnamod_seven:death_boots` (item, 1)
- `ragnamod_seven:death_chestplate` (item, 1)
- `ragnamod_seven:death_essence` (item, 1)
- `ragnamod_seven:death_essence_materialized` (item, 1)
- `ragnamod_seven:death_helmet` (item, 1)
- `ragnamod_seven:death_ingot` (item, 1)
- `ragnamod_seven:death_leggings` (item, 1)
- `ragnamod_seven:demonwill_singularity` (item, 1)
- `ragnamod_seven:desh_singularity` (item, 1)
- `ragnamod_seven:destructivewill_singularity` (item, 1)
- `ragnamod_seven:diamond_singularity` (item, 1)
- `ragnamod_seven:diorite_pebble` (item, 1)
- `ragnamod_seven:earth_essence_singularity` (item, 1)
- `ragnamod_seven:ebony_singularity` (item, 1)
- `ragnamod_seven:electrolytic_singularity` (item, 1)
- `ragnamod_seven:emerald_singularity` (item, 1)
- `ragnamod_seven:ender_golem_soul` (item, 1)
- `ragnamod_seven:ender_guardian_soul` (item, 1)
- `ragnamod_seven:enderpearl_singularity` (item, 1)
- `ragnamod_seven:energizedsteel_singularity` (item, 1)
- `ragnamod_seven:engineering_processor_singularity` (item, 1)
- `ragnamod_seven:f` (item, 1)
- `ragnamod_seven:falsite_singularity` (item, 1)
- `ragnamod_seven:famine_block` (item, 1)
- `ragnamod_seven:famine_boots` (item, 1)
- `ragnamod_seven:famine_chestplate` (item, 1)
- `ragnamod_seven:famine_essence` (item, 1)
- `ragnamod_seven:famine_essence_materialized` (item, 1)
- `ragnamod_seven:famine_helmet` (item, 1)
- `ragnamod_seven:famine_ingot` (item, 1)
- `ragnamod_seven:famine_leggings` (item, 1)
- `ragnamod_seven:fertilizer_singularity` (item, 1)
- `ragnamod_seven:fire_essence_singularity` (item, 1)
- `ragnamod_seven:fluix_singularity` (item, 1)
- `ragnamod_seven:forgotten_singularity` (item, 1)
- `ragnamod_seven:froststeel_singularity` (item, 1)
- `ragnamod_seven:frozencore_singularity` (item, 1)
- `ragnamod_seven:ftbroteinbar_singularity` (item, 1)
- `ragnamod_seven:fusion_coil` (item, 1)
- `ragnamod_seven:ghast_cow_star` (item, 1)
- `ragnamod_seven:glowstone_singularity` (item, 1)
- `ragnamod_seven:glycerol_singularity` (item, 1)
- `ragnamod_seven:gold_singularity` (item, 1)
- `ragnamod_seven:golden_scythe` (item, 1)
- `ragnamod_seven:granite_pebble` (item, 1)
- `ragnamod_seven:green_antimatter_pellet` (item, 1)
- `ragnamod_seven:green_gem` (item, 1)
- `ragnamod_seven:heatengine_singularity` (item, 1)
- `ragnamod_seven:honeycomb_singularity` (item, 1)
- `ragnamod_seven:horizonite_singularity` (item, 1)
- `ragnamod_seven:hydraulicengine_singularity` (item, 1)
- `ragnamod_seven:ice_shard_singularity` (item, 1)
- `ragnamod_seven:ignis_soul` (item, 1)
- `ragnamod_seven:imperium_seed` (item, 1)
- `ragnamod_seven:inferium_seed` (item, 1)
- `ragnamod_seven:infinity_crux` (item, 1)
- `ragnamod_seven:infinity_gem` (item, 1)
- `ragnamod_seven:insanium_seed` (item, 1)
- `ragnamod_seven:iron_compressed_singularity` (item, 1)
- `ragnamod_seven:iron_singularity` (item, 1)
- `ragnamod_seven:ironwood_singularity` (item, 1)
- `ragnamod_seven:ivory_singularity` (item, 1)
- `ragnamod_seven:lapislazuli_singularity` (item, 1)
- `ragnamod_seven:livingrock_singularity` (item, 1)
- `ragnamod_seven:livingwood_singularity` (item, 1)
- `ragnamod_seven:logic_processor_singularity` (item, 1)
- `ragnamod_seven:logicdirector_singularity` (item, 1)
- `ragnamod_seven:magicbeans_singularity` (item, 1)
- `ragnamod_seven:manadiamond_singularity` (item, 1)
- `ragnamod_seven:manyullyn_singularity` (item, 1)
- `ragnamod_seven:mekasuitmodule_singularity` (item, 1)
- `ragnamod_seven:moltencore_singularity` (item, 1)
- `ragnamod_seven:mundabitur_singularity` (item, 1)
- `ragnamod_seven:nebulousheart_singularity` (item, 1)
- `ragnamod_seven:netherbrass_singularity` (item, 1)
- `ragnamod_seven:netherite_monstrosity_soul` (item, 1)
- `ragnamod_seven:netheritescrap_singularity` (item, 1)
- `ragnamod_seven:neutronium_nutritious_compound` (item, 1)
- `ragnamod_seven:nioticcrystal_singularity` (item, 1)
- `ragnamod_seven:nitrocrystal_singularity` (item, 1)
- `ragnamod_seven:noisy_neutronium` (item, 1)
- `ragnamod_seven:oracle_jelly_singularity` (item, 1)
- `ragnamod_seven:osmium_singularity` (item, 1)
- `ragnamod_seven:ostrum_singularity` (item, 1)
- `ragnamod_seven:p` (item, 1)
- `ragnamod_seven:pixie_singularity` (item, 1)
- `ragnamod_seven:plastic_singularity` (item, 1)
- `ragnamod_seven:portal_activator` (item, 1)
- `ragnamod_seven:powdered_dirt` (item, 1)
- `ragnamod_seven:precisionmechanism_singularity` (item, 1)
- `ragnamod_seven:programming_puzzle_singularity` (item, 1)
- `ragnamod_seven:prudentium_seed` (item, 1)
- `ragnamod_seven:psi_stabilizer` (item, 1)
- `ragnamod_seven:psigem_singularity` (item, 1)
- `ragnamod_seven:purple_gem` (item, 1)
- `ragnamod_seven:quartz_singularity` (item, 1)
- `ragnamod_seven:questionable_mixture` (item, 1)
- `ragnamod_seven:rack` (item, 1)
- `ragnamod_seven:raw_unknown` (item, 1)
- `ragnamod_seven:red_antimatter_pellet` (item, 1)
- `ragnamod_seven:red_gem` (item, 1)
- `ragnamod_seven:redstone_singularity` (item, 1)
- `ragnamod_seven:regalium_singularity` (item, 1)
- `ragnamod_seven:reprocessedfissilefragment_singularity` (item, 1)
- `ragnamod_seven:revenant_soul` (item, 1)
- `ragnamod_seven:rosin_singularity` (item, 1)
- `ragnamod_seven:rune_singularity` (item, 1)
- `ragnamod_seven:runewood_seed` (item, 1)
- `ragnamod_seven:scorched_brick_singularity` (item, 1)
- `ragnamod_seven:scrap_singularity` (item, 1)
- `ragnamod_seven:sculk_ingot` (item, 1)
- `ragnamod_seven:sculk_metal` (item, 1)
- `ragnamod_seven:seared_brick_singularity` (item, 1)
- `ragnamod_seven:shadow_radiance_singularity` (item, 1)
- `ragnamod_seven:shub_niggurath_ingot` (item, 1)
- `ragnamod_seven:sickening_mixture` (item, 1)
- `ragnamod_seven:silicon_singularity` (item, 1)
- `ragnamod_seven:singularity_silent` (item, 1)
- `ragnamod_seven:slag_singularity` (item, 1)
- `ragnamod_seven:solid_nuclear_waste` (item, 1)
- `ragnamod_seven:spiritedcrystal_singularity` (item, 1)
- `ragnamod_seven:steadfaswill_singularity` (item, 1)
- `ragnamod_seven:steamengine_singularity` (item, 1)
- `ragnamod_seven:steeleaf_singularity` (item, 1)
- `ragnamod_seven:stone_alloy` (item, 1)
- `ragnamod_seven:stone_pebble` (item, 1)
- `ragnamod_seven:strange_mixture` (item, 1)
- `ragnamod_seven:sunmetal_singularity` (item, 1)
- `ragnamod_seven:supremium_seed` (item, 1)
- `ragnamod_seven:t` (item, 1)
- `ragnamod_seven:tertium_seed` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_ae2` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_ars` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_blocky` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_blood_magic` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_blue_skies` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_botania` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_create` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_evil_craft` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_forbidden_arcanus` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_ftbic` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_mekanism` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_minecraft1` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_minecraft2` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_minecraft3` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_mobs` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_pneumaticcraft` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_powah` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_psi` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_space` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_tconstruct` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_tech` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_thermal` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_twilight` (item, 1)
- `ragnamod_seven:tiny_agglomerate_matter_undergarden` (item, 1)
- `ragnamod_seven:transistor_singularity` (item, 1)
- `ragnamod_seven:unknown_ore` (item, 1)
- `ragnamod_seven:unpredictable_dust` (item, 1)
- `ragnamod_seven:upgrade_augment_5` (item, 1)
- `ragnamod_seven:upgrade_augment_6` (item, 1)
- `ragnamod_seven:upgrade_augment_7` (item, 1)
- `ragnamod_seven:uranium_singularity` (item, 1)
- `ragnamod_seven:utherium_singularity` (item, 1)
- `ragnamod_seven:variablecard_singularity` (item, 1)
- `ragnamod_seven:vengefulwill_singularity` (item, 1)
- `ragnamod_seven:ventium_singularity` (item, 1)
- `ragnamod_seven:vivid_opinium_core` (item, 1)
- `ragnamod_seven:war_block` (item, 1)
- `ragnamod_seven:war_boots` (item, 1)
- `ragnamod_seven:war_chestplate` (item, 1)
- `ragnamod_seven:war_essence` (item, 1)
- `ragnamod_seven:war_essence_materialized` (item, 1)
- `ragnamod_seven:war_helmet` (item, 1)
- `ragnamod_seven:war_ingot` (item, 1)
- `ragnamod_seven:war_leggings` (item, 1)
- `ragnamod_seven:wardstone_singularity` (item, 1)
- `ragnamod_seven:water_essence_singularity` (item, 1)
- `ragnamod_seven:white_gem` (item, 1)
- `ragnamod_seven:white_psimetal_singularity` (item, 1)
- `ragnamod_seven:yellow_gem` (item, 1)
- `ragnamod_seven:zombieheart_singularity` (item, 1)

### chickens (mod present, 4 ids, 187 refs)

- `chickens:chicken_item` (item, 183) : douteux, non remappe : candidat chickens:chicken (« Chicken » en jeu, modele chicken_item du jar RVII chickensmod) ; le type (NBT) des quetes est a reprendre ; decision du chef
- `chickens:chicken_shell` (item, 2) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `chickens:chicken_skin` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `chickens:smashed_chicken` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)

### thermal (mod absent, 112 ids, 173 refs)

- `thermal:lock` (item, 31)
- `thermal:pbj_sandwich` (item, 26)
- `thermal:machine_frame` (item, 3)
- `thermal:bitumen` (item, 2)
- `thermal:coal_coke` (item, 2)
- `thermal:enderium_block` (item, 2)
- `thermal:rf_coil` (item, 2)
- `thermal:apatite_block` (item, 1)
- `thermal:area_radius_augment` (item, 1)
- `thermal:basalz_rod` (item, 1)
- `thermal:beekeeper_boots` (item, 1)
- `thermal:beekeeper_chestplate` (item, 1)
- `thermal:beekeeper_helmet` (item, 1)
- `thermal:beekeeper_leggings` (item, 1)
- `thermal:blitz_rod` (item, 1)
- `thermal:blizz_rod` (item, 1)
- `thermal:bronze_block` (item, 1)
- `thermal:cinnabar_block` (item, 1)
- `thermal:constantan_block` (item, 1)
- `thermal:device_rock_gen` (item, 1)
- `thermal:device_soil_infuser` (item, 1)
- `thermal:device_water_gen` (item, 1)
- `thermal:diamond_dust` (item, 1)
- `thermal:diving_boots` (item, 1)
- `thermal:diving_chestplate` (item, 1)
- `thermal:diving_helmet` (item, 1)
- `thermal:diving_leggings` (item, 1)
- `thermal:dynamo_compression` (item, 1)
- `thermal:dynamo_disenchantment` (item, 1)
- `thermal:dynamo_fuel_augment` (item, 1)
- `thermal:dynamo_gourmand` (item, 1)
- `thermal:dynamo_lapidary` (item, 1)
- `thermal:dynamo_magmatic` (item, 1)
- `thermal:dynamo_numismatic` (item, 1)
- `thermal:dynamo_output_augment` (item, 1)
- `thermal:dynamo_stirling` (item, 1)
- `thermal:earth_tnt` (item, 1)
- `thermal:electrum_block` (item, 1)
- `thermal:enderium_ingot` (item, 1)
- `thermal:energy_cell` (item, 1)
- `thermal:fire_tnt` (item, 1)
- `thermal:fluid_cell` (item, 1)
- `thermal:fluid_reservoir` (item, 1)
- `thermal:fluid_tank_augment` (item, 1)
- `thermal:fluid_tank_creative_augment` (item, 1)
- `thermal:flux_capacitor` (item, 1)
- `thermal:flux_drill` (item, 1)
- `thermal:flux_magnet` (item, 1)
- `thermal:flux_saw` (item, 1)
- `thermal:hazmat_boots` (item, 1)
- `thermal:hazmat_chestplate` (item, 1)
- `thermal:hazmat_helmet` (item, 1)
- `thermal:hazmat_leggings` (item, 1)
- `thermal:ice_tnt` (item, 1)
- `thermal:invar_block` (item, 1)
- `thermal:item_filter_augment` (item, 1)
- `thermal:lead_block` (item, 1)
- `thermal:lead_ingot` (item, 1)
- `thermal:lightning_grenade` (item, 1)
- `thermal:lightning_tnt` (item, 1)
- `thermal:lumium_block` (item, 1)
- `thermal:machine_bottler` (item, 1)
- `thermal:machine_brewer` (item, 1)
- `thermal:machine_catalyst_augment` (item, 1)
- `thermal:machine_catalyst_creative_augment` (item, 1)
- `thermal:machine_centrifuge` (item, 1)
- `thermal:machine_chiller` (item, 1)
- `thermal:machine_crafter` (item, 1)
- `thermal:machine_crucible` (item, 1)
- `thermal:machine_cycle_augment` (item, 1)
- `thermal:machine_efficiency_creative_augment` (item, 1)
- `thermal:machine_furnace` (item, 1)
- `thermal:machine_insolator` (item, 1)
- `thermal:machine_output_augment` (item, 1)
- `thermal:machine_press` (item, 1)
- `thermal:machine_pulverizer` (item, 1)
- `thermal:machine_pyrolyzer` (item, 1)
- `thermal:machine_refinery` (item, 1)
- `thermal:machine_sawmill` (item, 1)
- `thermal:machine_smelter` (item, 1)
- `thermal:machine_speed_augment` (item, 1)
- `thermal:nickel_block` (item, 1)
- `thermal:nickel_ore` (item, 1)
- `thermal:niter_block` (item, 1)
- `thermal:phytosoil` (item, 1)
- `thermal:potion_amplifier_augment` (item, 1)
- `thermal:potion_duration_augment` (item, 1)
- `thermal:potion_infuser` (item, 1)
- `thermal:potion_quiver` (item, 1)
- `thermal:press_coin_die` (item, 1)
- `thermal:press_unpacking_die` (item, 1)
- `thermal:resin_bucket` (item, 1)
- `thermal:rf_coil_augment` (item, 1)
- `thermal:rf_coil_creative_augment` (item, 1)
- `thermal:rf_coil_storage_augment` (item, 1)
- `thermal:rf_coil_xfer_augment` (item, 1)
- `thermal:satchel` (item, 1)
- `thermal:signalum_block` (item, 1)
- `thermal:silver_block` (item, 1)
- `thermal:silver_ingot` (item, 1)
- `thermal:sulfur_block` (item, 1)
- `thermal:sulfur_dust` (item, 1)
- `thermal:tin_block` (item, 1)
- `thermal:tin_ingot` (item, 1)
- `thermal:tinker_bench` (item, 1)
- `thermal:tomato_block` (item, 1)
- `thermal:tree_oil_bucket` (item, 1)
- `thermal:upgrade_augment_1` (item, 1)
- `thermal:upgrade_augment_2` (item, 1)
- `thermal:upgrade_augment_3` (item, 1)
- `thermal:watering_can` (item, 1)
- `thermal:wrench` (item, 1)

### bloodmagic (mod absent, 94 ids, 125 refs)

- `bloodmagic:life_essence_bucket` (item, 6)
- `bloodmagic:basemonstersoul` (item, 3)
- `bloodmagic:dawnscribetool` (item, 3)
- `bloodmagic:defaultcrystal` (item, 3)
- `bloodmagic:infusedslate` (item, 3)
- `bloodmagic:rawdemoncrystal` (item, 3)
- `bloodmagic:ritualstone` (item, 3)
- `bloodmagic:altar` (item, 2)
- `bloodmagic:blankslate` (item, 2)
- `bloodmagic:corrosivecrystal` (item, 2)
- `bloodmagic:corrosivedemoncrystal` (item, 2)
- `bloodmagic:demonslate` (item, 2)
- `bloodmagic:destructivecrystal` (item, 2)
- `bloodmagic:destructivedemoncrystal` (item, 2)
- `bloodmagic:growing_doubt` (item, 2)
- `bloodmagic:hellforgedparts` (item, 2)
- `bloodmagic:rawdemonite` (item, 2)
- `bloodmagic:steadfastcrystal` (item, 2)
- `bloodmagic:steadfastdemoncrystal` (item, 2)
- `bloodmagic:vengefulcrystal` (item, 2)
- `bloodmagic:vengefuldemoncrystal` (item, 2)
- `bloodmagic:accelerationrune` (item, 1)
- `bloodmagic:activationcrystalcreative` (item, 1)
- `bloodmagic:activationcrystalweak` (item, 1)
- `bloodmagic:airritualstone` (item, 1)
- `bloodmagic:airscribetool` (item, 1)
- `bloodmagic:alchemicalreactionchamber` (item, 1)
- `bloodmagic:alchemytable` (item, 1)
- `bloodmagic:altarcapacityrune` (item, 1)
- `bloodmagic:apprenticebloodorb` (item, 1)
- `bloodmagic:arcaneashes` (item, 1)
- `bloodmagic:archmagebloodorb` (item, 1)
- `bloodmagic:bettercapacityrune` (item, 1)
- `bloodmagic:blankrune` (item, 1)
- `bloodmagic:bloodstonebrick` (item, 1)
- `bloodmagic:chargingrune` (item, 1)
- `bloodmagic:daggerofsacrifice` (item, 1)
- `bloodmagic:demoncrucible` (item, 1)
- `bloodmagic:demoncrystallizer` (item, 1)
- `bloodmagic:demonitegravel` (item, 1)
- `bloodmagic:demonwillgauge` (item, 1)
- `bloodmagic:dislocationrune` (item, 1)
- `bloodmagic:divinationsigil` (item, 1)
- `bloodmagic:doubt_bucket` (item, 1)
- `bloodmagic:dungeon_metal` (item, 1)
- `bloodmagic:duskritualstone` (item, 1)
- `bloodmagic:duskscribetool` (item, 1)
- `bloodmagic:earthritualstone` (item, 1)
- `bloodmagic:earthscribetool` (item, 1)
- `bloodmagic:etherealslate` (item, 1)
- `bloodmagic:fireritualstone` (item, 1)
- `bloodmagic:firescribetool` (item, 1)
- `bloodmagic:furnacecell_primitive` (item, 1)
- `bloodmagic:incensealtar` (item, 1)
- `bloodmagic:largebloodstonebrick` (item, 1)
- `bloodmagic:livingboots` (item, 1)
- `bloodmagic:livinghelmet` (item, 1)
- `bloodmagic:livingleggings` (item, 1)
- `bloodmagic:livingplate` (item, 1)
- `bloodmagic:magicianbloodorb` (item, 1)
- `bloodmagic:masterbloodorb` (item, 1)
- `bloodmagic:masterritualstone` (item, 1)
- `bloodmagic:obsidianbrickpath` (item, 1)
- `bloodmagic:orbcapacityrune` (item, 1)
- `bloodmagic:primitive_crystalline_resonator` (item, 1)
- `bloodmagic:primitive_hydration_cell` (item, 1)
- `bloodmagic:reagentbinding` (item, 1)
- `bloodmagic:reinforcedslate` (item, 1)
- `bloodmagic:ritualdiviner` (item, 1)
- `bloodmagic:ritualdivinerdusk` (item, 1)
- `bloodmagic:sacrificerune` (item, 1)
- `bloodmagic:sacrificialdagger` (item, 1)
- `bloodmagic:sanguinereverter` (item, 1)
- `bloodmagic:seersigil` (item, 1)
- `bloodmagic:selfsacrificerune` (item, 1)
- `bloodmagic:soulforge` (item, 1)
- `bloodmagic:soulgemcommon` (item, 1)
- `bloodmagic:soulgemgreater` (item, 1)
- `bloodmagic:soulgemlesser` (item, 1)
- `bloodmagic:soulgempetty` (item, 1)
- `bloodmagic:soulsnare` (item, 1)
- `bloodmagic:soulsword` (item, 1)
- `bloodmagic:speedrune` (item, 1)
- `bloodmagic:stonebrickpath` (item, 1)
- `bloodmagic:strong_tau` (item, 1)
- `bloodmagic:tauoil` (item, 1)
- `bloodmagic:upgradetome` (item, 1)
- `bloodmagic:waterritualstone` (item, 1)
- `bloodmagic:waterscribetool` (item, 1)
- `bloodmagic:weak_tau` (item, 1)
- `bloodmagic:weakbloodorb` (item, 1)
- `bloodmagic:weakbloodshard` (item, 1)
- `bloodmagic:woodbrickpath` (item, 1)
- `bloodmagic:wornstonebrickpath` (item, 1)

### ftbic (mod absent, 95 ids, 115 refs)

- `ftbic:machine_block` (item, 11)
- `ftbic:advanced_circuit` (item, 3)
- `ftbic:antimatter` (item, 2)
- `ftbic:carbon_plate` (item, 2)
- `ftbic:copper_wire` (item, 2)
- `ftbic:energy_crystal` (item, 2)
- `ftbic:landmark` (item, 2)
- `ftbic:lv_battery` (item, 2)
- `ftbic:nuclear_reactor` (item, 2)
- `ftbic:rubber` (item, 2)
- `ftbic:advanced_heat_exchanger` (item, 1)
- `ftbic:advanced_heat_vent` (item, 1)
- `ftbic:advanced_machine_block` (item, 1)
- `ftbic:antimatter_constructor` (item, 1)
- `ftbic:antimatter_crystal` (item, 1)
- `ftbic:basic_generator` (item, 1)
- `ftbic:canned_food` (item, 1)
- `ftbic:canning_machine` (item, 1)
- `ftbic:carbon_boots` (item, 1)
- `ftbic:carbon_chestplate` (item, 1)
- `ftbic:carbon_helmet` (item, 1)
- `ftbic:carbon_leggings` (item, 1)
- `ftbic:centrifuge` (item, 1)
- `ftbic:component_heat_exchanger` (item, 1)
- `ftbic:component_heat_vent` (item, 1)
- `ftbic:compressor` (item, 1)
- `ftbic:containment_reactor_plating` (item, 1)
- `ftbic:dark_spray_paint_can` (item, 1)
- `ftbic:dual_uranium_fuel_rod` (item, 1)
- `ftbic:ejector_upgrade` (item, 1)
- `ftbic:electronic_circuit` (item, 1)
- `ftbic:empty_can` (item, 1)
- `ftbic:energy_storage_upgrade` (item, 1)
- `ftbic:ev_battery` (item, 1)
- `ftbic:ev_battery_box` (item, 1)
- `ftbic:ev_cable` (item, 1)
- `ftbic:ev_solar_panel` (item, 1)
- `ftbic:ev_transformer` (item, 1)
- `ftbic:extruder` (item, 1)
- `ftbic:fluid_cell` (item, 1)
- `ftbic:geothermal_generator` (item, 1)
- `ftbic:gold_wire` (item, 1)
- `ftbic:heat_capacity_reactor_plating` (item, 1)
- `ftbic:heat_exchanger` (item, 1)
- `ftbic:heat_vent` (item, 1)
- `ftbic:hv_battery` (item, 1)
- `ftbic:hv_battery_box` (item, 1)
- `ftbic:hv_cable` (item, 1)
- `ftbic:hv_solar_panel` (item, 1)
- `ftbic:hv_transformer` (item, 1)
- `ftbic:iridium_block` (item, 1)
- `ftbic:iridium_circuit` (item, 1)
- `ftbic:iridium_neutron_reflector` (item, 1)
- `ftbic:iron_plate` (item, 1)
- `ftbic:iv_cable` (item, 1)
- `ftbic:large_coolant_cell` (item, 1)
- `ftbic:light_spray_paint_can` (item, 1)
- `ftbic:lv_battery_box` (item, 1)
- `ftbic:lv_cable` (item, 1)
- `ftbic:lv_solar_panel` (item, 1)
- `ftbic:lv_transformer` (item, 1)
- `ftbic:macerator` (item, 1)
- `ftbic:mechanical_elytra` (item, 1)
- `ftbic:medium_coolant_cell` (item, 1)
- `ftbic:mv_battery` (item, 1)
- `ftbic:mv_battery_box` (item, 1)
- `ftbic:mv_cable` (item, 1)
- `ftbic:mv_solar_panel` (item, 1)
- `ftbic:mv_transformer` (item, 1)
- `ftbic:neutron_reflector` (item, 1)
- `ftbic:nuclear_reactor_chamber` (item, 1)
- `ftbic:overclocked_heat_vent` (item, 1)
- `ftbic:overclocker_upgrade` (item, 1)
- `ftbic:powered_furnace` (item, 1)
- `ftbic:protein_bar` (item, 1)
- `ftbic:pump` (item, 1)
- `ftbic:quad_uranium_fuel_rod` (item, 1)
- `ftbic:quantum_boots` (item, 1)
- `ftbic:quantum_chestplate` (item, 1)
- `ftbic:quantum_helmet` (item, 1)
- `ftbic:quantum_leggings` (item, 1)
- `ftbic:quarry` (item, 1)
- `ftbic:reactor_heat_exchanger` (item, 1)
- `ftbic:reactor_heat_vent` (item, 1)
- `ftbic:reactor_plating` (item, 1)
- `ftbic:reprocessor` (item, 1)
- `ftbic:roller` (item, 1)
- `ftbic:scrap` (item, 1)
- `ftbic:scrap_box` (item, 1)
- `ftbic:silicon` (item, 1)
- `ftbic:small_coolant_cell` (item, 1)
- `ftbic:thick_neutron_reflector` (item, 1)
- `ftbic:transformer_upgrade` (item, 1)
- `ftbic:uranium_fuel_rod` (item, 1)
- `ftbic:wind_mill` (item, 1)

### blue_skies (mod absent, 92 ids, 104 refs)

- `blue_skies:bag_of_spoils` (item, 6)
- `blue_skies:aquite_block` (item, 2)
- `blue_skies:charoite_block` (item, 2)
- `blue_skies:diopside_block` (item, 2)
- `blue_skies:diopside_gem` (item, 2)
- `blue_skies:horizonite_block` (item, 2)
- `blue_skies:pyrope_block` (item, 2)
- `blue_skies:pyrope_gem` (item, 2)
- `blue_skies:alchemist` (entity, 1)
- `blue_skies:alchemist_spawn_egg` (item, 1)
- `blue_skies:alchemist_trophy` (item, 1)
- `blue_skies:aquite` (item, 1)
- `blue_skies:aquite_axe` (item, 1)
- `blue_skies:aquite_boots` (item, 1)
- `blue_skies:aquite_chestplate` (item, 1)
- `blue_skies:aquite_helmet` (item, 1)
- `blue_skies:aquite_leggings` (item, 1)
- `blue_skies:aquite_pickaxe` (item, 1)
- `blue_skies:aquite_shovel` (item, 1)
- `blue_skies:aquite_sword` (item, 1)
- `blue_skies:arachnarch` (entity, 1)
- `blue_skies:arachnarch_spawn_egg` (item, 1)
- `blue_skies:arachnarch_trophy` (item, 1)
- `blue_skies:astrolabe` (item, 1)
- `blue_skies:blinding_key` (item, 1)
- `blue_skies:blue_journal` (item, 1)
- `blue_skies:charoite` (item, 1)
- `blue_skies:charoite_axe` (item, 1)
- `blue_skies:charoite_boots` (item, 1)
- `blue_skies:charoite_chestplate` (item, 1)
- `blue_skies:charoite_helmet` (item, 1)
- `blue_skies:charoite_leggings` (item, 1)
- `blue_skies:charoite_pickaxe` (item, 1)
- `blue_skies:charoite_shovel` (item, 1)
- `blue_skies:charoite_sword` (item, 1)
- `blue_skies:cherry_spear` (item, 1)
- `blue_skies:diopside_axe` (item, 1)
- `blue_skies:diopside_boots` (item, 1)
- `blue_skies:diopside_chestplate` (item, 1)
- `blue_skies:diopside_helmet` (item, 1)
- `blue_skies:diopside_leggings` (item, 1)
- `blue_skies:diopside_pickaxe` (item, 1)
- `blue_skies:diopside_shovel` (item, 1)
- `blue_skies:diopside_sword` (item, 1)
- `blue_skies:everbright` (dimension, 1)
- `blue_skies:everbright_portal` (item, 1)
- `blue_skies:everdawn` (dimension, 1)
- `blue_skies:everdawn_portal` (item, 1)
- `blue_skies:falsite_block` (item, 1)
- `blue_skies:horizonite_axe` (item, 1)
- `blue_skies:horizonite_boots` (item, 1)
- `blue_skies:horizonite_chestplate` (item, 1)
- `blue_skies:horizonite_helmet` (item, 1)
- `blue_skies:horizonite_ingot` (item, 1)
- `blue_skies:horizonite_leggings` (item, 1)
- `blue_skies:horizonite_pickaxe` (item, 1)
- `blue_skies:horizonite_shovel` (item, 1)
- `blue_skies:horizonite_sword` (item, 1)
- `blue_skies:loot_bag_alchemist` (item, 1)
- `blue_skies:loot_bag_arachnarch` (item, 1)
- `blue_skies:loot_bag_starlit_crusher` (item, 1)
- `blue_skies:loot_bag_summoner` (item, 1)
- `blue_skies:moonstone` (item, 1)
- `blue_skies:nature_key` (item, 1)
- `blue_skies:pearl` (item, 1)
- `blue_skies:poison_key` (item, 1)
- `blue_skies:pyrope_axe` (item, 1)
- `blue_skies:pyrope_boots` (item, 1)
- `blue_skies:pyrope_chestplate` (item, 1)
- `blue_skies:pyrope_helmet` (item, 1)
- `blue_skies:pyrope_leggings` (item, 1)
- `blue_skies:pyrope_pickaxe` (item, 1)
- `blue_skies:pyrope_shovel` (item, 1)
- `blue_skies:pyrope_sword` (item, 1)
- `blue_skies:raw_aquite` (item, 1)
- `blue_skies:raw_charoite` (item, 1)
- `blue_skies:raw_falsite` (item, 1)
- `blue_skies:raw_horizonite` (item, 1)
- `blue_skies:raw_ventium` (item, 1)
- `blue_skies:soul_fragment` (item, 1)
- `blue_skies:star_emitter` (item, 1)
- `blue_skies:star_flare` (item, 1)
- `blue_skies:starlit_crusher` (entity, 1)
- `blue_skies:starlit_crusher_spawn_egg` (item, 1)
- `blue_skies:starlit_crusher_trophy` (item, 1)
- `blue_skies:summoner` (entity, 1)
- `blue_skies:summoner_spawn_egg` (item, 1)
- `blue_skies:summoner_trophy` (item, 1)
- `blue_skies:tool_box` (item, 1)
- `blue_skies:ventium_block` (item, 1)
- `blue_skies:warding_pearl` (item, 1)
- `blue_skies:zeal_lighter` (item, 1)

### beyond_earth (mod absent, 43 ids, 70 refs)

- `beyond_earth:steel_ingot` (item, 10)
- `beyond_earth:nasa_workbench` (item, 3)
- `beyond_earth:oxygen_tank` (item, 3)
- `beyond_earth:steel_block` (item, 3)
- `beyond_earth:fuel_refinery` (item, 2)
- `beyond_earth:moon` (dimension, 2)
- `beyond_earth:moon_globe` (item, 2)
- `beyond_earth:ostrum_ingot` (item, 2)
- `beyond_earth:oxygen_loader` (item, 2)
- `beyond_earth:oxygen_mask` (item, 2)
- `beyond_earth:raw_desh` (item, 2)
- `beyond_earth:rocket_launch_pad` (item, 2)
- `beyond_earth:rocket_t1` (item, 2)
- `beyond_earth:space_boots` (item, 2)
- `beyond_earth:space_pants` (item, 2)
- `beyond_earth:space_suit` (item, 2)
- `beyond_earth:calorite_block` (item, 1)
- `beyond_earth:calorite_ingot` (item, 1)
- `beyond_earth:coal_generator` (item, 1)
- `beyond_earth:compressor` (item, 1)
- `beyond_earth:desh_block` (item, 1)
- `beyond_earth:desh_ingot` (item, 1)
- `beyond_earth:earth_globe` (item, 1)
- `beyond_earth:fuel_bucket` (item, 1)
- `beyond_earth:glacio` (dimension, 1)
- `beyond_earth:glacio_globe` (item, 1)
- `beyond_earth:ice_shard` (item, 1)
- `beyond_earth:mars` (dimension, 1)
- `beyond_earth:mars_globe` (item, 1)
- `beyond_earth:netherite_oxygen_mask` (item, 1)
- `beyond_earth:netherite_space_boots` (item, 1)
- `beyond_earth:netherite_space_pants` (item, 1)
- `beyond_earth:netherite_space_suit` (item, 1)
- `beyond_earth:ostrum_block` (item, 1)
- `beyond_earth:oxygen_bubble_distributor` (item, 1)
- `beyond_earth:raw_calorite` (item, 1)
- `beyond_earth:raw_ostrum` (item, 1)
- `beyond_earth:rocket_nose_cone` (item, 1)
- `beyond_earth:rocket_t2` (item, 1)
- `beyond_earth:rocket_t3` (item, 1)
- `beyond_earth:rocket_t4` (item, 1)
- `beyond_earth:venus` (dimension, 1)
- `beyond_earth:venus_globe` (item, 1)

### mysticalagriculture (mod present, 70 ids, 70 refs)

- `mysticalagriculture:alfsteel_essence` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:steel_essence (chemin proche)
- `mysticalagriculture:alfsteel_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:steel_seeds (chemin proche)
- `mysticalagriculture:ametrine_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:aquamarine_seeds (chemin proche)
- `mysticalagriculture:antimatter_essence` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:antimatter_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:aquite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:cyanite_seeds (chemin proche)
- `mysticalagriculture:arcane_crystal_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:rock_crystal_seeds (chemin proche)
- `mysticalagriculture:arcane_gold_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:rose_gold_seeds (chemin proche)
- `mysticalagriculture:baolian_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:blazing_copper_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:calorite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:fluorite_seeds (chemin proche)
- `mysticalagriculture:chaotic_essence` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:chicken_essence (chemin proche)
- `mysticalagriculture:chaotic_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:charoite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:cyanite_seeds (chemin proche)
- `mysticalagriculture:chorus_metal_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:cinnabar_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:invar_seeds (chemin proche)
- `mysticalagriculture:cloggrum_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:crusteel_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:steel_seeds (chemin proche)
- `mysticalagriculture:cyber_steel_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:end_steel_seeds (chemin proche)
- `mysticalagriculture:dark_gem_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:dark_steel_seeds (chemin proche)
- `mysticalagriculture:decay_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:dye_seeds (chemin proche)
- `mysticalagriculture:demonite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:desh_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:dye_seeds (chemin proche)
- `mysticalagriculture:diopside_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:dragonsteel_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:manasteel_seeds (chemin proche)
- `mysticalagriculture:duralium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:uranium_seeds (chemin proche)
- `mysticalagriculture:durasteel_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:steel_seeds (chemin proche)
- `mysticalagriculture:electrical_copper_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:emeraldite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:emerald_seeds (chemin proche)
- `mysticalagriculture:energy_crystal_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:nitro_crystal_seeds (chemin proche)
- `mysticalagriculture:epidote_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:peridot_seeds (chemin proche)
- `mysticalagriculture:fairy_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:air_seeds (chemin proche)
- `mysticalagriculture:falsite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:fluorite_seeds (chemin proche)
- `mysticalagriculture:felsteel_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:steel_seeds (chemin proche)
- `mysticalagriculture:flux_infused_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:flux_infused_gem_seeds (chemin proche)
- `mysticalagriculture:forgotten_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:froststeel_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:steel_seeds (chemin proche)
- `mysticalagriculture:galu_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:signalum_seeds (chemin proche)
- `mysticalagriculture:gausum_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:gelot_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:horizonite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:hureaulite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:iesnium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:inferium_seeds (chemin proche)
- `mysticalagriculture:imperium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:inferium_seeds (chemin proche)
- `mysticalagriculture:infinity_essence` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:infinity_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:insanium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:uranium_seeds (chemin proche)
- `mysticalagriculture:kepu_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:lavium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:platinum_seeds (chemin proche)
- `mysticalagriculture:magma_steel_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:manasteel_seeds (chemin proche)
- `mysticalagriculture:ostrum_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:osmium_seeds (chemin proche)
- `mysticalagriculture:pendorite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:piroot_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:iron_seeds (chemin proche)
- `mysticalagriculture:plastic_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:platinum_seeds (chemin proche)
- `mysticalagriculture:prudentium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:prudentium_shears (chemin proche)
- `mysticalagriculture:pyrope_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:qivium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:iridium_seeds (chemin proche)
- `mysticalagriculture:red_beryl_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:regalium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:uranium_seeds (chemin proche)
- `mysticalagriculture:rune_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:rubber_seeds (chemin proche)
- `mysticalagriculture:shellite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:slime_seeds (chemin proche)
- `mysticalagriculture:soul_infused_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:source_gem_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:supremium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:supremium_shears (chemin proche)
- `mysticalagriculture:tertium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:tertium_shears (chemin proche)
- `mysticalagriculture:twinite_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:tin_seeds (chemin proche)
- `mysticalagriculture:utheric_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:nether_seeds (chemin proche)
- `mysticalagriculture:ventium_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:elementium_seeds (chemin proche)
- `mysticalagriculture:wavy_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `mysticalagriculture:yokel_seeds` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : mysticalagriculture:dye_seeds (chemin proche)

### trofers (mod absent, 1 ids, 61 refs)

- `trofers:large_pillar` (item, 61)

### mythicbotany (mod absent, 39 ids, 43 refs)

- `mythicbotany:alfsteel_ingot` (item, 3)
- `mythicbotany:asgard_rune` (item, 2)
- `mythicbotany:dreamwood_leaves` (item, 2)
- `mythicbotany:alfheim` (dimension, 1)
- `mythicbotany:alfheim_rune` (item, 1)
- `mythicbotany:alfsteel_block` (item, 1)
- `mythicbotany:alfsteel_boots` (item, 1)
- `mythicbotany:alfsteel_chestplate` (item, 1)
- `mythicbotany:alfsteel_helmet` (item, 1)
- `mythicbotany:alfsteel_leggings` (item, 1)
- `mythicbotany:alfsteel_pylon` (item, 1)
- `mythicbotany:aquapanthus` (item, 1)
- `mythicbotany:aura_ring_greatest` (item, 1)
- `mythicbotany:central_rune_holder` (item, 1)
- `mythicbotany:exoblaze` (item, 1)
- `mythicbotany:fimbultyr_tablet` (item, 1)
- `mythicbotany:fire_ring` (item, 1)
- `mythicbotany:gjallar_horn_empty` (item, 1)
- `mythicbotany:gjallar_horn_full` (item, 1)
- `mythicbotany:helheim_rune` (item, 1)
- `mythicbotany:hellebore` (item, 1)
- `mythicbotany:ice_ring` (item, 1)
- `mythicbotany:joetunheim_rune` (item, 1)
- `mythicbotany:kvasir_blood` (item, 1)
- `mythicbotany:kvasir_mead` (item, 1)
- `mythicbotany:mana_infuser` (item, 1)
- `mythicbotany:mana_ring_greatest` (item, 1)
- `mythicbotany:midgard_rune` (item, 1)
- `mythicbotany:mjoellnir` (item, 1)
- `mythicbotany:muspelheim_rune` (item, 1)
- `mythicbotany:nidavellir_rune` (item, 1)
- `mythicbotany:niflheim_rune` (item, 1)
- `mythicbotany:petrunia` (item, 1)
- `mythicbotany:raindeletia` (item, 1)
- `mythicbotany:raw_elementium_block` (item, 1)
- `mythicbotany:rune_holder` (item, 1)
- `mythicbotany:vanaheim_rune` (item, 1)
- `mythicbotany:wither_aconite` (item, 1)
- `mythicbotany:yggdrasil_branch` (item, 1)

### avaritia (mod absent, 27 ids, 39 refs)

- `avaritia:infinity_catalyst` (item, 6)
- `avaritia:infinity_ingot` (item, 5)
- `avaritia:infinity_block` (item, 3)
- `avaritia:crystal_matrix_ingot` (item, 2)
- `avaritia:compressor` (item, 1)
- `avaritia:crystal_matrix_block` (item, 1)
- `avaritia:endest_pearl` (item, 1)
- `avaritia:infinity_axe` (item, 1)
- `avaritia:infinity_boots` (item, 1)
- `avaritia:infinity_bow` (item, 1)
- `avaritia:infinity_chestplate` (item, 1)
- `avaritia:infinity_helmet` (item, 1)
- `avaritia:infinity_hoe` (item, 1)
- `avaritia:infinity_legs` (item, 1)
- `avaritia:infinity_pickaxe` (item, 1)
- `avaritia:infinity_shovel` (item, 1)
- `avaritia:infinity_sword` (item, 1)
- `avaritia:neutron_burger` (item, 1)
- `avaritia:neutron_collector` (item, 1)
- `avaritia:neutron_doughnut` (item, 1)
- `avaritia:neutron_pecan_pie` (item, 1)
- `avaritia:neutron_pile` (item, 1)
- `avaritia:neutron_sushi` (item, 1)
- `avaritia:neutron_taco` (item, 1)
- `avaritia:neutronium_block` (item, 1)
- `avaritia:neutronium_ingot` (item, 1)
- `avaritia:ultimate_stew` (item, 1)

### tconstruct (mod present, 36 ids, 39 refs)

- `tconstruct:earth_slime_crystal` (item, 2) : mod present, id absent du registre Ysora
- `tconstruct:ender_slime_crystal` (item, 2) : mod present, id absent du registre Ysora
- `tconstruct:ichor_slime_crystal` (item, 2) : mod present, id absent du registre Ysora
- `tconstruct:sky_slime_crystal` (item, 2) : mod present, id absent du registre Ysora
- `tconstruct:amethyst_bronze_block` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:cobalt_block` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:crafting_station` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:earth_slime_dirt` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:ender_slime_dirt` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:hepatizon_block` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:ichor_slime_dirt` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:ingot_cast` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:manyullyn_block` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:part_builder` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:pattern` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:pig_iron_block` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:queens_slime_block` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:rose_gold_block` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_basin` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_brick` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_bricks` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_chute` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_drain` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_duct` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_faucet` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_fuel_tank` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_heater` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_melter` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:seared_table` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:sky_slime_dirt` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:slimesteel_block` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:small_blade` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:smeltery_controller` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:tinker_station` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:tool_binding` (item, 1) : mod present, id absent du registre Ysora
- `tconstruct:broad_blade` (item, 0) : mod present, id absent du registre Ysora

### hexerei (mod absent, 28 ids, 31 refs)

- `hexerei:book_of_shadows` (item, 2)
- `hexerei:mixing_cauldron` (item, 2)
- `hexerei:seed_mixture` (item, 2)
- `#hexerei:candles` (tag, 1)
- `hexerei:belladonna_flowers` (item, 1)
- `hexerei:blood_bucket` (item, 1)
- `hexerei:blood_sigil` (item, 1)
- `hexerei:book_of_shadows_altar` (item, 1)
- `hexerei:broom_brush` (item, 1)
- `hexerei:broom_keychain` (item, 1)
- `hexerei:candle` (item, 1)
- `hexerei:candle_dipper` (item, 1)
- `hexerei:coffer` (item, 1)
- `hexerei:crow_flute` (item, 1)
- `hexerei:dowsing_rod` (item, 1)
- `hexerei:herb_drying_rack` (item, 1)
- `hexerei:herb_drying_rack_full` (item, 1)
- `hexerei:herb_jar` (item, 1)
- `hexerei:infused_fabric` (item, 1)
- `hexerei:mahogany_broom` (item, 1)
- `hexerei:mushroom_witch_hat` (item, 1)
- `hexerei:pestle_and_mortar` (item, 1)
- `hexerei:reading_glasses` (item, 1)
- `hexerei:small_satchel` (item, 1)
- `hexerei:willow_broom` (item, 1)
- `hexerei:witch_boots` (item, 1)
- `hexerei:witch_chestplate` (item, 1)
- `hexerei:witch_helmet` (item, 1)

### solarflux (mod absent, 28 ids, 28 refs)

- `solarflux:mirror` (item, 1)
- `solarflux:photovoltaic_cell_1` (item, 1)
- `solarflux:photovoltaic_cell_10` (item, 1)
- `solarflux:photovoltaic_cell_11` (item, 1)
- `solarflux:photovoltaic_cell_12` (item, 1)
- `solarflux:photovoltaic_cell_2` (item, 1)
- `solarflux:photovoltaic_cell_3` (item, 1)
- `solarflux:photovoltaic_cell_4` (item, 1)
- `solarflux:photovoltaic_cell_5` (item, 1)
- `solarflux:photovoltaic_cell_6` (item, 1)
- `solarflux:photovoltaic_cell_7` (item, 1)
- `solarflux:photovoltaic_cell_8` (item, 1)
- `solarflux:photovoltaic_cell_9` (item, 1)
- `solarflux:sp_1` (item, 1)
- `solarflux:sp_2` (item, 1)
- `solarflux:sp_3` (item, 1)
- `solarflux:sp_4` (item, 1)
- `solarflux:sp_5` (item, 1)
- `solarflux:sp_6` (item, 1)
- `solarflux:sp_7` (item, 1)
- `solarflux:sp_8` (item, 1)
- `solarflux:sp_custom_alfsteel` (item, 1)
- `solarflux:sp_custom_chaotic` (item, 1)
- `solarflux:sp_custom_draconic` (item, 1)
- `solarflux:sp_custom_neutronium` (item, 1)
- `solarflux:sp_custom_psi` (item, 1)
- `solarflux:sp_custom_ultimate` (item, 1)
- `solarflux:sp_custom_wyvern` (item, 1)

### forbidden_arcanus (mod present, 21 ids, 25 refs)

- `forbidden_arcanus:arcane_chiseled_polished_darkstone` (item, 2) : mod present, id absent du registre Ysora ; candidat a valider : forbidden_arcanus:chiseled_polished_darkstone (chemin proche)
- `forbidden_arcanus:arcane_gold_block` (item, 2) : mod present, id absent du registre Ysora
- `forbidden_arcanus:hephaestus_forge` (item, 2) : mod present, id absent du registre Ysora ; candidat a valider : forbidden_arcanus:hephaestus_forge_tier_5 (chemin proche)
- `forbidden_arcanus:orb_of_temporary_flight` (item, 2) : mod present, id absent du registre Ysora
- `forbidden_arcanus:arcane_darkstone_pedestal` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : forbidden_arcanus:darkstone_pedestal (chemin proche)
- `forbidden_arcanus:arcane_gold_ingot` (item, 1) : mod present, id absent du registre Ysora
- `forbidden_arcanus:arcane_gold_nugget` (item, 1) : mod present, id absent du registre Ysora
- `forbidden_arcanus:arcane_golden_glass` (item, 1) : mod present, id absent du registre Ysora
- `forbidden_arcanus:arcane_polished_darkstone_rod` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : forbidden_arcanus:arcane_polished_darkstone (chemin proche)
- `forbidden_arcanus:corrupted_pixie` (item, 1) : mod present, id absent du registre Ysora
- `forbidden_arcanus:dark_rune` (item, 1) : mod present, id absent du registre Ysora
- `forbidden_arcanus:dark_rune_block` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : forbidden_arcanus:rune_block (chemin proche)
- `forbidden_arcanus:dark_soul` (item, 1) : mod present, id absent du registre Ysora
- `forbidden_arcanus:edelwood_chicken_bucket` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : forbidden_arcanus:edelwood_milk_bucket (chemin proche)
- `forbidden_arcanus:golden_feather` (item, 1) : mod present, id absent du registre Ysora
- `forbidden_arcanus:golden_orchid_seeds` (item, 1) : mod present, id absent du registre Ysora
- `forbidden_arcanus:mystical_dagger` (item, 1) : mod present, id absent du registre Ysora
- `forbidden_arcanus:obsidian_ingot` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : forbidden_arcanus:obsidiansteel_ingot (chemin proche)
- `forbidden_arcanus:pixie` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : botania:pixie (meme nom en jeu, autre mod)
- `forbidden_arcanus:processed_obsidian_block` (item, 1) : mod present, id absent du registre Ysora
- `forbidden_arcanus:slimec_pickaxe` (item, 1) : mod present, id absent du registre Ysora

### tinkers_reforged (mod absent, 23 ids, 23 refs)

- `tinkers_reforged:aluminum_block` (item, 1)
- `tinkers_reforged:baolian_block` (item, 1)
- `tinkers_reforged:blazing_copper_block` (item, 1)
- `tinkers_reforged:chorus_metal_block` (item, 1)
- `tinkers_reforged:crusteel_block` (item, 1)
- `tinkers_reforged:cyber_steel_block` (item, 1)
- `tinkers_reforged:duralumin_block` (item, 1)
- `tinkers_reforged:durasteel_block` (item, 1)
- `tinkers_reforged:electrical_copper_block` (item, 1)
- `tinkers_reforged:epidote_block` (item, 1)
- `tinkers_reforged:felsteel_block` (item, 1)
- `tinkers_reforged:galu_block` (item, 1)
- `tinkers_reforged:gausum_block` (item, 1)
- `tinkers_reforged:gelot_block` (item, 1)
- `tinkers_reforged:hureaulite_block` (item, 1)
- `tinkers_reforged:kepu_block` (item, 1)
- `tinkers_reforged:lavium_block` (item, 1)
- `tinkers_reforged:magma_steel_block` (item, 1)
- `tinkers_reforged:piroot_block` (item, 1)
- `tinkers_reforged:qivium_block` (item, 1)
- `tinkers_reforged:red_beryl_block` (item, 1)
- `tinkers_reforged:wavy_block` (item, 1)
- `tinkers_reforged:yokel_block` (item, 1)

### thermal_extra (mod absent, 16 ids, 20 refs)

- `thermal_extra:dragonsteel_block` (item, 2)
- `thermal_extra:shellite_block` (item, 2)
- `thermal_extra:soul_infused_block` (item, 2)
- `thermal_extra:twinite_block` (item, 2)
- `thermal_extra:crystallized_sunflower_oil_bucket` (item, 1)
- `thermal_extra:dragonsteel_ingot` (item, 1)
- `thermal_extra:machine_speed_augment_1` (item, 1)
- `thermal_extra:machine_speed_augment_2` (item, 1)
- `thermal_extra:machine_speed_augment_3` (item, 1)
- `thermal_extra:machine_speed_augment_4` (item, 1)
- `thermal_extra:refined_sunflower_oil_bucket` (item, 1)
- `thermal_extra:shellite_ingot` (item, 1)
- `thermal_extra:soul_infused_ingot` (item, 1)
- `thermal_extra:sunflower_oil_bucket` (item, 1)
- `thermal_extra:twinite_ingot` (item, 1)
- `thermal_extra:upgrade_augment` (item, 1)

### compressium (mod absent, 19 ids, 19 refs)

- `compressium:clay_3` (item, 1)
- `compressium:coal_3` (item, 1)
- `compressium:cobblestone_3` (item, 1)
- `compressium:copper_2` (item, 1)
- `compressium:diamond_3` (item, 1)
- `compressium:dirt_3` (item, 1)
- `compressium:emerald_3` (item, 1)
- `compressium:endstone_3` (item, 1)
- `compressium:gold_2` (item, 1)
- `compressium:gravel_3` (item, 1)
- `compressium:iron_2` (item, 1)
- `compressium:lapis_3` (item, 1)
- `compressium:netherrack_3` (item, 1)
- `compressium:obsidian_3` (item, 1)
- `compressium:quartz_3` (item, 1)
- `compressium:redstone_3` (item, 1)
- `compressium:sand_3` (item, 1)
- `compressium:snow_3` (item, 1)
- `compressium:soulsand_2` (item, 1)

### occultism (mod present, 4 ids, 18 refs)

- `occultism:ritual_dummy/custom_ritual` (item, 15) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : occultism:ritual_dummy/custom_ritual_misc (chemin proche)
- `occultism:candle_white` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : occultism:large_candle_white (chemin proche)
- `occultism:chalk_gold_impure` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : occultism:chalk_red_impure (chemin proche)
- `occultism:wormhole_frame` (item, 1) : mod present, id absent du registre Ysora

### spirit (mod absent, 12 ids, 16 refs)

- `spirit:crude_soul_crystal` (item, 2)
- `spirit:pedestal` (item, 2)
- `spirit:soul_glass` (item, 2)
- `spirit:soul_slate` (item, 2)
- `spirit:soul_cage` (item, 1)
- `spirit:soul_crystal` (item, 1)
- `spirit:soul_crystal_shard` (item, 1)
- `spirit:soul_pedestal` (item, 1)
- `spirit:soul_powder` (item, 1)
- `spirit:soul_steel_block` (item, 1)
- `spirit:soul_steel_ingot` (item, 1)
- `spirit:soul_steel_sword` (item, 1)

### biomancy (mod absent, 13 ids, 14 refs)

- `biomancy:primordial_cradle` (item, 2)
- `biomancy:bio_forge` (item, 1)
- `biomancy:bio_lab` (item, 1)
- `biomancy:decomposer` (item, 1)
- `biomancy:digester` (item, 1)
- `biomancy:injector` (item, 1)
- `biomancy:living_flesh` (item, 1)
- `biomancy:malignant_flesh` (item, 1)
- `biomancy:mob_claw` (item, 1)
- `biomancy:mob_fang` (item, 1)
- `biomancy:mob_gland` (item, 1)
- `biomancy:nutrient_paste` (item, 1)
- `biomancy:primordial_core` (item, 1)

### immersivepetroleum (mod absent, 12 ids, 14 refs)

- `immersivepetroleum:crudeoil_bucket` (item, 3)
- `immersivepetroleum:coker_unit` (item, 1)
- `immersivepetroleum:derrick` (item, 1)
- `immersivepetroleum:diesel_sulfur_bucket` (item, 1)
- `immersivepetroleum:distillation_tower` (item, 1)
- `immersivepetroleum:kerosene_bucket` (item, 1)
- `immersivepetroleum:lubricant_bucket` (item, 1)
- `immersivepetroleum:naphtha_bucket` (item, 1)
- `immersivepetroleum:petcoke` (item, 1)
- `immersivepetroleum:pumpjack` (item, 1)
- `immersivepetroleum:seismic_survey` (item, 1)
- `immersivepetroleum:survey_result` (item, 1)

### supercircuitmaker (mod absent, 13 ids, 13 refs)

- `supercircuitmaker:button` (item, 1)
- `supercircuitmaker:circuit` (item, 1)
- `supercircuitmaker:delay` (item, 1)
- `supercircuitmaker:lamp` (item, 1)
- `supercircuitmaker:note` (item, 1)
- `supercircuitmaker:palette` (item, 1)
- `supercircuitmaker:platform` (item, 1)
- `supercircuitmaker:pulsar` (item, 1)
- `supercircuitmaker:randomizer` (item, 1)
- `supercircuitmaker:redstone_stick` (item, 1)
- `supercircuitmaker:screwdriver` (item, 1)
- `supercircuitmaker:tiny_redstone` (item, 1)
- `supercircuitmaker:tiny_rgb_redstone` (item, 1)

### industrialforegoing (mod present, 7 ids, 10 refs)

- `industrialforegoing:range_addon4` (item, 4) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : industrialforegoing:range_addon_tier_4 (chemin proche)
- `industrialforegoing:efficiency_addon_2` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : industrialforegoing:efficiency_addon_tier_2 (chemin proche)
- `industrialforegoing:laser_lens10` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `industrialforegoing:range_addon1` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : industrialforegoing:range_addon_tier_1 (chemin proche)
- `industrialforegoing:speed_addon_2` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : industrialforegoing:speed_addon_tier_2 (chemin proche)
- `industrialforegoing:supreme_black_hole_tank` (item, 1) : mod present, id absent du registre Ysora
- `industrialforegoing:supreme_black_hole_unit` (item, 1) : mod present, id absent du registre Ysora

### ars_nouveau (mod present, 8 ids, 8 refs)

- `ars_nouveau:arcane_stone` (item, 1) : mod present, id absent du registre Ysora
- `ars_nouveau:archmage_boots` (item, 1) : mod present, id absent du registre Ysora
- `ars_nouveau:archmage_hood` (item, 1) : mod present, id absent du registre Ysora
- `ars_nouveau:archmage_leggings` (item, 1) : mod present, id absent du registre Ysora
- `ars_nouveau:archmage_robes` (item, 1) : mod present, id absent du registre Ysora
- `ars_nouveau:blaze_fiber` (item, 1) : mod present, id absent du registre Ysora
- `ars_nouveau:bucket_of_source` (item, 1) : mod present, id absent du registre Ysora
- `ars_nouveau:end_fiber` (item, 1) : mod present, id absent du registre Ysora

### dankstorage (mod absent, 8 ids, 8 refs)

- `dankstorage:dank_1` (item, 1)
- `dankstorage:dank_2` (item, 1)
- `dankstorage:dank_3` (item, 1)
- `dankstorage:dank_4` (item, 1)
- `dankstorage:dank_5` (item, 1)
- `dankstorage:dank_6` (item, 1)
- `dankstorage:dank_7` (item, 1)
- `dankstorage:dock` (item, 1)

### rftoolsstorage (mod absent, 7 ids, 7 refs)

- `rftoolsstorage:modular_storage` (item, 1)
- `rftoolsstorage:storage_control_module` (item, 1)
- `rftoolsstorage:storage_module0` (item, 1)
- `rftoolsstorage:storage_module1` (item, 1)
- `rftoolsstorage:storage_module2` (item, 1)
- `rftoolsstorage:storage_module3` (item, 1)
- `rftoolsstorage:storage_scanner` (item, 1)

### rftoolsutility (mod absent, 7 ids, 7 refs)

- `rftoolsutility:advanced_charged_porter` (item, 1)
- `rftoolsutility:crafter3` (item, 1)
- `rftoolsutility:dialing_device` (item, 1)
- `rftoolsutility:environmental_controller` (item, 1)
- `rftoolsutility:matter_receiver` (item, 1)
- `rftoolsutility:matter_transmitter` (item, 1)
- `rftoolsutility:regeneration_module` (item, 1)

### compactmachines (mod present, 6 ids, 6 refs)

- `compactmachines:machine_giant` (item, 1) : mod present, id absent du registre Ysora
- `compactmachines:machine_large` (item, 1) : mod present, id absent du registre Ysora
- `compactmachines:machine_maximum` (item, 1) : mod present, id absent du registre Ysora
- `compactmachines:machine_normal` (item, 1) : mod present, id absent du registre Ysora
- `compactmachines:machine_small` (item, 1) : mod present, id absent du registre Ysora
- `compactmachines:machine_tiny` (item, 1) : mod present, id absent du registre Ysora

### createsifter (mod absent, 6 ids, 6 refs)

- `createsifter:andesite_mesh` (item, 1)
- `createsifter:brass_mesh` (item, 1)
- `createsifter:custom_mesh` (item, 1)
- `createsifter:sifter` (item, 1)
- `createsifter:string_mesh` (item, 1)
- `createsifter:zinc_mesh` (item, 1)

### miniutilities (mod absent, 6 ids, 6 refs)

- `miniutilities:angel_ring` (item, 1)
- `miniutilities:black_lapis_caelestis` (item, 1)
- `miniutilities:iron_drum` (item, 1)
- `miniutilities:netherite_reinforced_drum` (item, 1)
- `miniutilities:reinforced_large_drum` (item, 1)
- `miniutilities:unstable_drum` (item, 1)

### telepastries (mod absent, 6 ids, 6 refs)

- `telepastries:custom_cake` (item, 1)
- `telepastries:custom_cake2` (item, 1)
- `telepastries:end_cake` (item, 1)
- `telepastries:nether_cake` (item, 1)
- `telepastries:overworld_cake` (item, 1)
- `telepastries:twilight_cake` (item, 1)

### wormhole (mod absent, 6 ids, 6 refs)

- `wormhole:advanced_energy_cell` (item, 1)
- `wormhole:advanced_target_cell` (item, 1)
- `wormhole:advanced_target_device` (item, 1)
- `wormhole:creative_energy_cell` (item, 1)
- `wormhole:portal_frame` (item, 1)
- `wormhole:portal_stabilizer` (item, 1)

### beyond_earth_giselle_addon (mod absent, 4 ids, 5 refs)

- `beyond_earth_giselle_addon:oxygen_can` (item, 2)
- `beyond_earth_giselle_addon:fuel_loader` (item, 1)
- `beyond_earth_giselle_addon:module_gravity_normalizing_unit` (item, 1)
- `beyond_earth_giselle_addon:module_space_breathing_unit` (item, 1)

### buildinggadgets (mod absent, 5 ids, 5 refs)

- `buildinggadgets:gadget_building` (item, 1)
- `buildinggadgets:gadget_copy_paste` (item, 1)
- `buildinggadgets:gadget_destruction` (item, 1)
- `buildinggadgets:gadget_exchanging` (item, 1)
- `buildinggadgets:template_manager` (item, 1)

### engineersdecor (mod absent, 4 ids, 5 refs)

- `engineersdecor:sign_radioactive` (item, 2)
- `engineersdecor:sign_caution` (item, 1)
- `engineersdecor:small_freezer` (item, 1)
- `engineersdecor:small_mineral_smelter` (item, 1)

### exnihilosequentia (mod absent, 5 ids, 5 refs)

- `exnihilosequentia:cooked_silkworm` (item, 1)
- `exnihilosequentia:diamond_crook` (item, 1)
- `exnihilosequentia:oak_crucible` (item, 1)
- `exnihilosequentia:silkworm` (item, 1)
- `exnihilosequentia:stone_crook` (item, 1)

### matc (mod absent, 5 ids, 5 refs)

- `matc:imperium_crystal` (item, 1)
- `matc:inferium_crystal` (item, 1)
- `matc:prudentium_crystal` (item, 1)
- `matc:supremium_crystal` (item, 1)
- `matc:tertium_crystal` (item, 1)

### rftoolspower (mod absent, 5 ids, 5 refs)

- `rftoolspower:dimensionalcell` (item, 1)
- `rftoolspower:dimensionalcell_advanced` (item, 1)
- `rftoolspower:dimensionalcell_creative` (item, 1)
- `rftoolspower:dimensionalcell_simple` (item, 1)
- `rftoolspower:powercell_card` (item, 1)

### botanypotstiers (mod present, 4 ids, 4 refs)

- `#botanypotstiers:creative_hopper_botany_pot` (tag, 1) : tag absent dans Ysora
- `#botanypotstiers:elite_hopper_botany_pot` (tag, 1) : tag absent dans Ysora
- `#botanypotstiers:ultra_hopper_botany_pot` (tag, 1) : tag absent dans Ysora
- `botanypotstiers:creative_black_glazed_terracotta_hopper_botany_pot` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : botanypotstiers:elite_black_glazed_terracotta_hopper_botany_pot (chemin proche)

### byg (mod absent, 4 ids, 4 refs)

- `byg:ametrine_block` (item, 1)
- `byg:emeraldite_shards` (item, 1)
- `byg:pendorite_block` (item, 1)
- `byg:purple_bulbis_shell` (item, 1)

### constructionwand (mod absent, 4 ids, 4 refs)

- `constructionwand:core_angel` (item, 1)
- `constructionwand:core_destruction` (item, 1)
- `constructionwand:diamond_wand` (item, 1)
- `constructionwand:infinity_wand` (item, 1)

### createqol (mod absent, 3 ids, 4 refs)

- `createqol:shadow_radiance` (item, 2)
- `createqol:inventory_linker` (item, 1)
- `createqol:player_paper` (item, 1)

### myrtrees (mod absent, 4 ids, 4 refs)

- `myrtrees:latex` (item, 1)
- `myrtrees:rubberwood_sapling` (item, 1)
- `myrtrees:tree_tap` (item, 1)
- `myrtrees:wooden_bucket` (item, 1)

### packagedauto (mod absent, 4 ids, 4 refs)

- `packagedauto:encoder` (item, 1)
- `packagedauto:packager` (item, 1)
- `packagedauto:recipe_holder` (item, 1)
- `packagedauto:unpackager` (item, 1)

### simplemagnets (mod absent, 4 ids, 4 refs)

- `simplemagnets:advanced_demagnetization_coil` (item, 1)
- `simplemagnets:advancedmagnet` (item, 1)
- `simplemagnets:basic_demagnetization_coil` (item, 1)
- `simplemagnets:basicmagnet` (item, 1)

### ae2things (mod absent, 3 ids, 3 refs)

- `ae2things:advanced_inscriber` (item, 1)
- `ae2things:crystal_growth` (item, 1)
- `ae2things:disk_housing` (item, 1)

### cable_facades (mod absent, 3 ids, 3 refs)

- `cable_facades:directional_facade` (item, 1)
- `cable_facades:facade` (item, 1)
- `cable_facades:facade_wrench` (item, 1)

### chemlib (mod present, 1 ids, 3 refs)

- `chemlib:draconium_compound` (item, 3) : mod present, id absent du registre Ysora (nom RVII introuvable)

### create_sa (mod absent, 3 ids, 3 refs)

- `create_sa:brass_cube` (item, 1)
- `create_sa:brass_sword` (item, 1)
- `create_sa:steam_engine` (item, 1)

### gemsnjewels (mod absent, 3 ids, 3 refs)

- `gemsnjewels:jeweled_solid_diamond_sword` (item, 1)
- `gemsnjewels:jeweled_solid_garnet_axe` (item, 1)
- `gemsnjewels:kunzite_block` (item, 1)

### hostilenetworks (mod present, 3 ids, 3 refs)

- `hostilenetworks:blueskies_prediction` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `hostilenetworks:machine_frame` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `hostilenetworks:undergarden_prediction` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)

### justhammers (mod absent, 3 ids, 3 refs)

- `#justhammers:hammer` (tag, 1)
- `justhammers:netherite_impact_hammer` (item, 1)
- `justhammers:stone_hammer` (item, 1)

### malum (mod present, 4 ids, 3 refs)

- `malum:blighted_soil` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : malum:blighted_soulwood (chemin proche)
- `malum:chunk_of_brilliance` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : malum:block_of_brilliance (chemin proche)
- `malum:processed_soulstone` (item, 1) : mod present, id absent du registre Ysora
- `malum:spirit_pouch` (item, 0) : mod present, id absent du registre Ysora

### quark (mod present, 2 ids, 3 refs)

- `quark:rainbow_rune` (item, 2) : mod present, id absent du registre Ysora
- `quark:pink_blossom_sapling` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : quark:red_blossom_sapling (chemin proche)

### woodenbucket (mod absent, 1 ids, 3 refs)

- `woodenbucket:wooden_bucket` (item, 3)

### ae2 (mod present, 2 ids, 2 refs)

- `ae2:creative_item_cell` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : ae2:creative_storage_cell (chemin proche)
- `ae2:security_station` (item, 1) : mod present, id absent du registre Ysora

### apotheosis (mod present, 2 ids, 2 refs)

- `apotheosis:ender_library` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : apothic_enchanting:ender_library (meme nom en jeu, autre mod)
- `apotheosis:library` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : apothic_enchanting:library (meme nom en jeu, autre mod)

### appbot (mod absent, 2 ids, 2 refs)

- `appbot:fluix_mana_pool` (item, 1)
- `appbot:mana_cell_housing` (item, 1)

### camera (mod absent, 2 ids, 2 refs)

- `camera:camera` (item, 1)
- `camera:image_frame` (item, 1)

### chickenchunks (mod absent, 2 ids, 2 refs)

- `chickenchunks:chunk_loader` (item, 1)
- `chickenchunks:spot_loader` (item, 1)

### compactcrafting (mod absent, 2 ids, 2 refs)

- `compactcrafting:field_projector` (item, 1)
- `compactcrafting:match_proxy` (item, 1)

### create_confectionery (mod absent, 2 ids, 2 refs)

- `create_confectionery:chocolate_candy` (item, 1)
- `create_confectionery:honey_candy` (item, 1)

### enderchests (mod absent, 2 ids, 2 refs)

- `enderchests:ender_bag` (item, 1)
- `enderchests:ender_chest` (item, 1)

### endertanks (mod absent, 2 ids, 2 refs)

- `endertanks:ender_bucket` (item, 1)
- `endertanks:ender_tank` (item, 1)

### immersiveengineering (mod present, 2 ids, 2 refs)

- `immersiveengineering:buckshot` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)
- `immersiveengineering:storage_hop_graphite` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable) ; candidat a valider : immersiveengineering:dust_hop_graphite (chemin proche)

### kubejs (mod absent, 2 ids, 2 refs)

- `kubejs:chaos_liquid_bucket` (item, 1)
- `kubejs:distilled_water_bucket` (item, 1)

### nomowanderer (mod absent, 2 ids, 2 refs)

- `nomowanderer:no_mo_wanderer_totem` (item, 1)
- `nomowanderer:no_soliciting_sign` (item, 1)

### toolbelt (mod absent, 2 ids, 2 refs)

- `toolbelt:belt` (item, 1)
- `toolbelt:pouch` (item, 1)

### travel_anchors (mod absent, 2 ids, 2 refs)

- `travel_anchors:travel_anchor` (item, 1)
- `travel_anchors:travel_staff` (item, 1)

### warden_and_sculk (mod absent, 2 ids, 2 refs)

- `warden_and_sculk:sculk_block` (item, 1)
- `warden_and_sculk:sculk_shrieker` (item, 1)

### ae2wtlib (mod present, 1 ids, 1 refs)

- `ae2wtlib:infinity_booster_card` (item, 1) : mod present, id absent du registre Ysora

### alchemistry (mod present, 1 ids, 1 refs)

- `alchemistry:machine_frame` (item, 1) : mod present, id absent du registre Ysora (nom RVII introuvable)

### botania (mod present, 1 ids, 1 refs)

- `#botania:apothecary` (tag, 1) : tag absent dans Ysora

### botanypots (mod present, 1 ids, 1 refs)

- `#botanypots:basic_hopper_botany_pot` (tag, 1) : tag absent dans Ysora

### chipped (mod present, 1 ids, 1 refs)

- `chipped:mechanist_workbench` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : chipped:botanist_workbench (chemin proche)

### create_enchantment_industry (mod present, 1 ids, 1 refs)

- `create_enchantment_industry:disenchanter` (item, 1) : mod present, id absent du registre Ysora ; candidat a valider : draconicevolution:disenchanter (meme nom en jeu, autre mod)

### darkerdepths (mod absent, 1 ids, 1 refs)

- `darkerdepths:ash` (item, 1)

### darkutils (mod absent, 1 ids, 1 refs)

- `darkutils:vector_plate_fast` (item, 1)

### decorative_blocks (mod absent, 1 ids, 1 refs)

- `decorative_blocks:soul_brazier` (item, 1)

### dustrial_decor (mod absent, 1 ids, 1 refs)

- `dustrial_decor:cardboard_box` (item, 1)

### fe_transformer (mod absent, 1 ids, 1 refs)

- `fe_transformer:fe_transformer` (item, 1)

### gravitationalmodulatingunittweaks (mod absent, 1 ids, 1 refs)

- `gravitationalmodulatingunittweaks:module_gravitational_modulating_additional_unit` (item, 1)

### ironfurnaces (mod present, 1 ids, 1 refs)

- `ironfurnaces:item_linker` (item, 1) : mod present, id absent du registre Ysora

### javd (mod absent, 1 ids, 1 refs)

- `javd:portal_block` (item, 1)

### materialis (mod absent, 1 ids, 1 refs)

- `materialis:fairy_block` (item, 1)

### mekanism (mod present, 1 ids, 1 refs)

- `mekanism:upgrade_gas` (item, 1) : mod present, id absent du registre Ysora

### miningmaster (mod absent, 2 ids, 1 refs)

- `miningmaster:lucky_citrine_sword` (item, 1)
- `miningmaster:ultima_sword` (item, 0)

### packagedavaritia (mod absent, 1 ids, 1 refs)

- `packagedavaritia:extreme_crafter` (item, 1)

### rainshield (mod absent, 1 ids, 1 refs)

- `rainshield:rain_shield` (item, 1)

### redstone_arsenal (mod absent, 1 ids, 1 refs)

- `redstone_arsenal:flux_metal_block` (item, 1)

### summoningrituals (mod absent, 1 ids, 1 refs)

- `summoningrituals:altar` (item, 1)

### tempad (mod present, 1 ids, 0 refs)

- `tempad:he_who_remains_tempad` (item, 0) : mod present, id absent du registre Ysora

## Decisions a prendre

- `chickens:chicken_item` (183 quetes) : probable meme objet que `chickens:chicken` (« Chicken »), mais le type est porte par le NBT. Non remappe. Choix : remappe vers `chickens:chicken` avec NBT a reprendre, ou retrait.
- Tags absents sans equivalent (botania:apothecary, botanypots*, botanypotstiers*) : quetes a retirer ou remplacer par un tag Ysora (voir le registre, `A2/registre/registre.json`).
- Items `tconstruct:seared_*`, `tconstruct:*_block`, `draconicevolution` modules absents ou renommes : les remaps par nom sont dans la section Remaps ; le reste est a traiter en Q0.

## Verification

- `remap.json` : identiques + remappes + absents = ids_rvii (assertion dans `build_remap.py`).
- Aucun id `identique` ou `remappe` absent du registre (assertion dans `build_remap.py`).
- Fichiers : `docs/mission-quetes/A2-remap.json` (copie de remap.json), ce fichier.
