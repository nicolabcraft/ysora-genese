// Réputation auprès du Consortium Hélion (chapitre helion/contrats).
// Chaque contrat rempli lance « scoreboard players add {p} helion_rep 1 » (récompense de quête).
// Ce script crée l'objectif et accorde les étapes helion_bronze, helion_silver, helion_gold
// (KubeJS Stages, lues par les tâches « stage » de FTB Quests) quand le seuil est atteint.

const HELION_OBJECTIVE = 'helion_rep'
const HELION_LEVELS = [
  { stage: 'helion_bronze', contracts: 10 },
  { stage: 'helion_silver', contracts: 40 },
  { stage: 'helion_gold', contracts: 100 }
]

ServerEvents.loaded(event => {
  event.server.runCommandSilent(`scoreboard objectives add ${HELION_OBJECTIVE} dummy`)
})

function helionScore(player) {
  const scoreboard = player.server.scoreboard
  const objective = scoreboard.getObjective(HELION_OBJECTIVE)
  if (objective == null) return 0
  const info = scoreboard.getPlayerScoreInfo(player, objective)
  return info == null ? 0 : info.value()
}

function syncHelionStages(player) {
  const score = helionScore(player)
  for (const level of HELION_LEVELS) {
    if (score >= level.contracts && !player.stages.has(level.stage)) {
      player.stages.add(level.stage)
      player.tell(Text.translatable(`message.galactic.${level.stage}`).gold())
    }
  }
}

// Les récompenses sont réclamées à n'importe quel moment : un contrôle léger toutes les 2 secondes suffit.
PlayerEvents.tick(event => {
  if (event.player.age % 40 === 0) syncHelionStages(event.player)
})
