# Crédits des textures dérivées

Dix-neuf composants du pack (puces, noyaux, cartes, cristaux, lingot) sont **dérivés** de textures d'autres mods : le script `tools/textures/gen_galactic.py` (module `applied_style.py`) lit la texture source dans le jar du mod (cache de `python tools/packtool.py fetch`, jamais copiée à la main), la recolore par teinte, et pose au besoin quelques pixels de détail. Régénération : `python tools/textures/gen_galactic.py`. Le script refuse de tourner si une texture dérivée n'est pas citée dans le tableau ci-dessous.

## Sources et licences

| Mod | Auteurs | Licence des textures | Usage ici |
|---|---|---|---|
| Applied Energistics 2 (jar 19.2.18) | Ridanisaurus Rid, AlgorithmX2 et al., Team AppliedEnergistics | **CC BY-NC-SA 3.0** (https://creativecommons.org/licenses/by-nc-sa/3.0/), indiquée dans le README du dépôt https://github.com/AppliedEnergistics/Applied-Energistics-2 (« Textures and Models ») | utilisé |
| Mekanism (jar 10.7.19.85) | Aidancbrady, Thommy101, Thiakil, pupnewfster, dizzyd | **MIT** (déclarée dans le jar) | utilisé |
| Create (jar 6.0.10) | Create Team | assets **All Rights Reserved** (LICENSE.md du jar) | **non utilisé** |
| Immersive Engineering (jar 12.4.2-194) | BluSunrize, Damien A.W. Hazard | « Blu's License of Common Sense » : demander l'accord avant de copier des assets ; remix autorisé aux seuls mods complémentaires | **non utilisé** |
| ExtendedAE, AdvancedAE | GlodBlock, Pedroksl | LGPL-3.0 au niveau du dépôt, sans mention claire pour les textures (dérivées du style AE2) | **non utilisé** (AE2 suffit) |

## Conséquences de la licence CC BY-NC-SA 3.0 (AE2)

- **Attribution** : ce fichier, et la mention dans `LICENSE-ASSETS.md` et le README.
- **Non commercial** : le pack doit rester gratuit, sans accès payant, ni paywall, ni vente. Les textures dérivées d'AE2 ne doivent pas servir à un usage commercial (par exemple un serveur à accès payant qui en fait sa vitrine : à vérifier avant tout hébergement monétisé).
- **Partage à l'identique** : les textures dérivées d'AE2 listées ci-dessous sont elles-mêmes sous **CC BY-NC-SA 3.0** (elles échappent donc à la mention « tous droits réservés » de `LICENSE-ASSETS.md`). Des modifications ont été faites : recoloration, pixels de détail, voir le tableau.
- Mekanism (MIT) : la mention de droit d'auteur ci-dessous accompagne les textures dérivées.

> MIT License. Copyright (c) 2017-2025 Aidan C. Brady (licence complète : https://github.com/mekanism/Mekanism/blob/1.21.x/LICENSE). La mention de copyright et la licence accompagnent les textures dérivées de Mekanism.

## Textures dérivées (19)

Chemin des sorties : `pack/overrides/kubejs/assets/gscore/textures/item/<id>.png`.

| Texture | Source (dans le jar) | Auteur et licence | Modification |
|---|---|---|---|
| `valve_circuit` | AE2 `item/logic_processor` | Team AE2, CC BY-NC-SA 3.0 | diodes rouges en ambre, broches or en cuivre |
| `organic_circuit` | AE2 `item/calculation_processor` | Team AE2, CC BY-NC-SA 3.0 | teinte verte, diodes vert vif, 2 pixels de détail |
| `ionic_processor` | AE2 `item/engineering_processor` | Team AE2, CC BY-NC-SA 3.0 | broches en bleu électrique, diodes cyan, arc de 2 pixels |
| `precision_bearing` | AE2 `item/annihilation_core` | Team AE2, CC BY-NC-SA 3.0 | centre en acier sombre, 4 pixels de billes |
| `magnetic_coil` | AE2 `item/spatial_cell_component_16` | Team AE2, CC BY-NC-SA 3.0 | anneau cuivré, pôles rouge et bleu |
| `atmospheric_mechanism` | AE2 `item/formation_core` | Team AE2, CC BY-NC-SA 3.0 | fenêtre décalée vers l'aqua |
| `incomplete_atmospheric_mechanism` | AE2 `item/formation_core` | Team AE2, CC BY-NC-SA 3.0 | fenêtre éteinte (gris sombre) |
| `synthesis_core` | AE2 `item/singularity` | Team AE2, CC BY-NC-SA 3.0 | liserés violets en or et bronze, 2 pixels de cœur |
| `biosphere_seed` | AE2 `item/fluix_pearl` | Team AE2, CC BY-NC-SA 3.0 | reflets violets en vert, 2 pixels de cœur |
| `gate_key` | AE2 `item/advanced_card` | Team AE2, CC BY-NC-SA 3.0 | contacts sarcelle en violet |
| `helion_credit` | AE2 `item/basic_card` | Team AE2, CC BY-NC-SA 3.0 | corps réchauffé (crème), contacts or gardés |
| `hull_plate` | AE2 `item/engineering_processor_press` | Team AE2, CC BY-NC-SA 3.0 | métal blanc cassé, carré central orange |
| `carbon_filter` | AE2 `item/printed_silicon` | Team AE2, CC BY-NC-SA 3.0 | plaque éclaircie, 3 fentes de ventilation |
| `pressure_cell` | AE2 `item/item_storage_cell_1k` | Team AE2, CC BY-NC-SA 3.0 | bandes bleues en ambre |
| `architect_fragment` | AE2 `item/fluix_crystal` | Team AE2, CC BY-NC-SA 3.0 | tons de pierre ancienne |
| `decoded_fragment` | AE2 `item/fluix_crystal` | Team AE2, CC BY-NC-SA 3.0 | pointes dorées, corps cyan |
| `servo_actuator` | Mekanism `item/module_motorized_servo_unit` | Mekanism, MIT | afficheur vert en ambre |
| `incomplete_servo_actuator` | Mekanism `item/module_motorized_servo_unit` | Mekanism, MIT | afficheur éteint, broches ternes |
| `resonance_alloy` | Mekanism `item/ingot_refined_obsidian` | Mekanism, MIT | teinte indigo, reflets cyan |

Les autres textures du pack (nourriture, ferraille, glace, spores, blocs, poulets) sont originales (dessinées par `gen_galactic.py` et `gen_chickens.py`).
