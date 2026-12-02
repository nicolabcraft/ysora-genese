# Crédits des textures dérivées

Vingt-quatre textures d'objets sont **dérivées** de textures d'autres mods du pack : 19 composants KubeJS (`pack/overrides/kubejs/assets/gscore/textures/item/`) et 5 objets du mod compagnon (`companion-mod/src/main/resources/assets/gscore/textures/item/`). Le script `tools/textures/gen_galactic.py` (module `applied_style.py`) lit la texture source dans le jar du mod (cache de `python tools/packtool.py fetch`, jamais copiée à la main), la recolore par teinte, et pose au besoin quelques pixels de détail. Régénération : `python tools/textures/gen_galactic.py`. Le script refuse de tourner si une texture dérivée n'est pas citée dans le tableau ci-dessous.

Règle : Applied Energistics 2 (licence non commerciale) ne sert que pour les circuits et processeurs. Tout le reste vient de mods à licence permissive (MIT, CC0).

## Sources et licences

Licences lues dans `META-INF/neoforge.mods.toml` de chaque jar (et dans le dépôt du mod pour AE2).

| Mod (jar) | Auteurs | Licence | Usage ici |
|---|---|---|---|
| Applied Energistics 2 (19.2.18) | Ridanisaurus Rid, AlgorithmX2 et al., Team AppliedEnergistics | textures et modèles **CC BY-NC-SA 3.0** (https://creativecommons.org/licenses/by-nc-sa/3.0/), README du dépôt https://github.com/AppliedEnergistics/Applied-Energistics-2 | 4 textures (circuits, filtre) |
| Mekanism (10.7.19.85) | Aidancbrady, Thommy101, Thiakil, pupnewfster, dizzyd | **MIT** (copyright 2017-2025 Aidan C. Brady) | 9 textures |
| Oritech (1.2.13) | Rearth | **CC0-1.0** (domaine public, attribution par courtoisie) | 6 textures |
| Industrial Foregoing (3.6.39) | Buuz135 | **MIT** | 2 textures |
| Baubley Heart Canisters (1.5.0) | Traverse_Joe | **MIT** | 2 textures |
| Mystical Agriculture (8.0.29) | BlakeBr0 | **MIT** (déclarée dans le jar) | 1 texture |
| Create | Create Team | assets tous droits réservés | **non utilisé** |
| Immersive Engineering | BluSunrize | accord requis hors mod complémentaire | **non utilisé** |
| Ad Astra, Draconic Evolution, Malum, Powah, Twilight Forest, etc. | divers | licences restrictives, ambiguës ou non lues pour les textures | **non utilisés** |

## Conséquences

- **AE2 (CC BY-NC-SA 3.0)** : attribution (ce fichier), usage **non commercial** (le pack doit rester gratuit, sans accès payant), partage à l'identique : les 4 textures dérivées d'AE2 (`valve_circuit`, `organic_circuit`, `ionic_processor`, `carbon_filter`) sont elles-mêmes sous CC BY-NC-SA 3.0. Modifications : recoloration et pixels de détail (colonne « Modification »).
- **MIT** : la licence et la mention de copyright accompagnent les textures dérivées. Mekanism : https://github.com/mekanism/Mekanism/blob/1.21.x/LICENSE. Pour Industrial Foregoing, Baubley Heart Canisters et Mystical Agriculture, la licence MIT est celle déclarée dans le jar ; les dépôts n'ont pas été relus texture par texture.
- **CC0** (Oritech) : aucune obligation, auteur crédité par courtoisie.

## Textures dérivées (24)

| Texture | Source (dans le jar) | Auteur et licence | Modification |
|---|---|---|---|
| `valve_circuit` | AE2 `item/logic_processor` | Team AE2, CC BY-NC-SA 3.0 | diodes rouges en ambre, broches or en cuivre |
| `organic_circuit` | AE2 `item/calculation_processor` | Team AE2, CC BY-NC-SA 3.0 | teinte verte, diodes vert vif, 2 pixels de détail |
| `ionic_processor` | AE2 `item/engineering_processor` | Team AE2, CC BY-NC-SA 3.0 | broches en bleu électrique, diodes cyan, arc de 2 pixels |
| `carbon_filter` | AE2 `item/printed_silicon` | Team AE2, CC BY-NC-SA 3.0 | plaque éclaircie, 3 fentes de ventilation |
| `precision_bearing` | Industrial Foregoing `item/laser_lens0_inverted` | Buuz135, MIT | acier bleuté, 8 billes sombres |
| `magnetic_coil` | Oritech `item/magnetic_coil` | Rearth, CC0 | 2 pixels de pôles rouge et bleu |
| `atmospheric_mechanism` | Oritech `item/ion_thruster` | Rearth, CC0 | voyant décalé vers le ciel |
| `incomplete_atmospheric_mechanism` | Oritech `item/ion_thruster` | Rearth, CC0 | voyant éteint, tons ternes |
| `synthesis_core` | Mekanism `item/teleportation_core` | Mekanism, MIT | teinte or, 2 pixels d'éclat |
| `biosphere_seed` | Mystical Agriculture `item/inferium_seeds` | BlakeBr0, MIT | vert vif |
| `gate_key` | Mekanism `item/configuration_card_encoded` | Mekanism, MIT | voyants verts en violet |
| `helion_credit` | Oritech `item/gold_gem` | Rearth, CC0 | gravure sombre en soleil (8 pixels) |
| `hull_plate` | Oritech `item/plastic_sheet` | Rearth, CC0 | blanc cassé, bande orange |
| `pressure_cell` | Baubley Heart Canisters `item/canister` | Traverse_Joe, MIT | 2 bandes ambre |
| `servo_actuator` | Mekanism `item/module_motorized_servo_unit` | Mekanism, MIT | afficheur vert en ambre |
| `incomplete_servo_actuator` | Mekanism `item/module_motorized_servo_unit` | Mekanism, MIT | afficheur éteint, broches ternes |
| `architect_fragment` | Mekanism `item/crystal_osmium` | Mekanism, MIT | pierre sombre, 2 pixels de glyphe |
| `decoded_fragment` | Mekanism `item/crystal_osmium` | Mekanism, MIT | corps cyan, 3 pixels dorés |
| `resonance_alloy` | Mekanism `item/ingot_refined_obsidian` | Mekanism, MIT | teinte indigo, reflets cyan |
| `dead_star_shard` (mod compagnon) | Mekanism `item/shard_osmium` | Mekanism, MIT | noirci, teinte violette |
| `stellar_shard` (mod compagnon) | Mekanism `item/crystal_gold` | Mekanism, MIT | éclairci, 1 pixel d'étincelle |
| `star_heart` (mod compagnon) | Baubley Heart Canisters `item/blue_heart` | Traverse_Joe, MIT | bleu glacier, 2 pixels de reflet |
| `shadow_orb` (mod compagnon) | Industrial Foregoing `item/laser_lens15` | Buuz135, MIT | violet nuit, 4 pixels de coeur pâle |
| `guardian_core` (mod compagnon) | Oritech `item/enderic_lens` | Rearth, CC0 | voyant rouge en cyan |

Les autres textures du pack (nourriture, ferraille, glace, spores, blocs, poulets) sont originales (`gen_galactic.py` et `gen_chickens.py`).
