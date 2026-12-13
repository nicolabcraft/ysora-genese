// Obtention des objets propres au pack, vue depuis JEI.
//
// Tout objet « gscore: » (objets et blocs KubeJS ou du mod compagnon) doit avoir au moins une recette visible dans JEI, ou, à défaut,
// une page d'information qui dit comment l'obtenir (client_scripts/jei_info.js ; textes FR et EN dans assets/gscore/lang,
// clé jei.gscore.info.<nom>). Le contrôle [GS-JEI] du démarrage serveur (server_scripts/checks/jei_check.js) liste ce qui manque
// et python tools/jei_check.py le relit dans le journal.
//
// GS_OBTENTION : nom (sans « gscore: ») de chaque objet sans recette -> courte étiquette de la source (documentation, le texte est dans la langue).
global.GS_OBTENTION = {
  survival_ration: "butin de coffre",
  architect_fragment: "butin de boss et de ruine",
  helion_credit: "récompense de quête",
  incomplete_atmospheric_mechanism: "étape Create",
  incomplete_servo_actuator: "étape Create",
  incomplete_wind_rotor: "étape Create",
  guardian_core: "butin de boss",
  star_heart: "butin de boss",
  shadow_orb: "projectile de boss",
  stellar_shard: "départ, combustible",
  dead_star_shard: "sortie du moissonneur",
  genesis_core: "présent dans l'épave",
  oxygen_collector: "présent dans l'épave",
  stellar_harvester: "présent dans l'épave",
  stellar_lantern: "arène du Silence",
  silent_stone: "arène et ruines",
  silent_glyph: "arène et ruines",
  silence_altar: "arène du Silence",
  silence_trophy: "récompense de boss",
  archive_core: "ruines des Architectes",
  archive_glyph: "ruines des Architectes",
  archive_terminal: "ruines des Architectes",
  decoder: "ruines des Architectes",
  regolith: "bloc naturel",
  regolith_stone: "bloc naturel"
}

// Bains aviaires : poulet d'ère -> [poulet du bain, réactif, quantité, énergie]. Source unique : les recettes (recipes/mods/chickens.js)
// et les pages JEI des poulets la lisent.
global.GS_CHICKEN_BATH = {
  quartz_chicken: ['glass_chicken', 'gscore:ionic_processor', 2, 30000],
  resonance_chicken: ['glow_chicken', 'gscore:resonance_alloy', 2, 30000],
  draconium_chicken: ['uranium_chicken', 'gscore:decoded_fragment', 4, 60000],
  architect_chicken: ['resonance_chicken', 'gscore:decoded_fragment', 4, 60000],
  supreme_chicken: ['draconium_chicken', 'gscore:synthesis_core', 2, 100000],
  synthesis_chicken: ['architect_chicken', 'gscore:synthesis_core', 4, 100000]
}

// K1-06 : objets de MODS TIERS sans recette qui les produit, pages d'information JEI (client_scripts/jei_info.js).
// Clé : id complet de l'objet ; valeur : courte étiquette de la source (documentation). Le texte est dans la langue, clé
// jei.gscore.ext.<espace de noms>.<chemin avec des points à la place des « / » et « : »>.
// Liste de départ établie avec le contrôle [GS-JEI] EXT-SANS-RECETTE (checks/jei_check.js) : à compléter au fil des quêtes.
global.GS_OBTENTION_EXT = {
  "twilightforest:naga_scale": "butin du Naga",
  "twilightforest:hydra_chop": "butin de l'Hydre",
  "twilightforest:fiery_tears": "butin de l'Ur-Ghast",
  "twilightforest:naga_trophy": "butin du Naga",
  "twilightforest:hydra_trophy": "butin de l'Hydre",
  "twilightforest:ur_ghast_trophy": "butin de l'Ur-Ghast",
  "twilightforest:lich_trophy": "butin du Liche",
  "twilightforest:minoshroom_trophy": "butin du Minoshroom",
  "twilightforest:knight_phantom_trophy": "butin du Chevalier fantôme",
  "twilightforest:alpha_yeti_trophy": "butin du Yéti alpha"
}
