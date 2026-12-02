// Poulets d'Ysora : verrou d'ère des naissances.
//
// Un poulet d'une ère N (champ era de startup_scripts/chickens.js) ne peut naître, par croisement, qu'une fois
// la planète au palier N ou plus (GenesisApi.getStage, le palier de terraformation, commun à tous les joueurs).
// Les poulets sans parents (poulets de départ, poulets d'ère obtenus au bain aviaire) ne sont pas concernés :
// ils ne naissent jamais d'un croisement, et leur recette de bain est déjà payée avec le composant de l'ère.
//
// Comment : Modern Chickens tire l'enfant parmi les poulets ACTIFS dont les parents correspondent. Tant que le palier
// manque, le poulet est désactivé dans le registre du mod ; le croisement donne alors l'un des deux parents (couveuse,
// enclos, rooster, tout passe par ce tirage). Un poulet désactivé déjà présent (palier redescendu par commande) continue
// de vivre et de pondre. Le palier est relu toutes les secondes.
//
// Message : au croisement dans le monde, le joueur le plus proche (24 blocs) reçoit un message en barre d'action, en
// français et en anglais (clé message.chickens.pack.era_locked). La couveuse n'envoie aucun événement : elle refuse en silence.

const GS_GenesisApi = Java.loadClass('fr.galacticscience.gscore.api.GenesisApi')
const GS_ChickensRegistry = Java.loadClass('strhercules.chickens.ChickensRegistry')
const GS_BabyEvent = Java.loadClass('net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent')

const GS_STAGE_IDS = ['monde_mort', 'atmosphere', 'hydrosphere', 'biosphere', 'magnetosphere', 'eveil', 'synthese']
let gsAppliedStage = -1
const gsLastWarning = {}

function gsLockableChickens() {
  // Poulets nés d'un croisement : seuls ceux-là se verrouillent.
  return (global.GS_CHICKENS || []).filter(c => c.parents)
}

function gsApplyChickenLocks(server, force) {
  const stage = Number(GS_GenesisApi.getStage(server))
  if (!force && stage === gsAppliedStage) return
  gsAppliedStage = stage
  let locked = 0
  gsLockableChickens().forEach(c => {
    const item = GS_ChickensRegistry.getByEntityName(c.name)
    if (item === null) return
    const open = stage >= c.era
    item.setEnabled(open)
    if (!open) locked++
  })
  console.info(`[GS-POULETS] palier ${stage} : ${locked} poulets verrouillés à la naissance`)
}

ServerEvents.loaded(event => gsApplyChickenLocks(event.server, true))

ServerEvents.tick(event => {
  if (event.server.tickCount % 20 === 0) gsApplyChickenLocks(event.server, false)
})

NativeEvents.onEvent(GS_BabyEvent, event => {
  const a = event.parentA
  const b = event.parentB
  if (typeof a.chickenType === 'undefined' || typeof b.chickenType === 'undefined') return
  const server = a.level.server
  if (server === null) return
  const stage = Number(GS_GenesisApi.getStage(server))
  const idOf = name => (global.GS_CHICKENS.find(c => c.name === name) || {}).id
  const blocked = gsLockableChickens().filter(c => {
    if (stage >= c.era) return false
    const p0 = idOf(c.parents[0])
    const p1 = idOf(c.parents[1])
    return (p0 === a.chickenType && p1 === b.chickenType) || (p0 === b.chickenType && p1 === a.chickenType)
  })
  if (blocked.length === 0) return

  const era = Math.min.apply(null, blocked.map(c => c.era))
  const player = a.level.getNearestPlayer(a, 24)
  const names = blocked.map(c => c.name).join(', ')
  console.info(`[GS-POULETS] naissance verrouillée : ${names} (ère ${era}, palier ${stage})`)
  if (player === null) return
  const key = String(player.uuid)
  if (gsLastWarning[key] !== undefined && server.tickCount - gsLastWarning[key] < 100) return
  gsLastWarning[key] = server.tickCount
  const message = Text.translatable('message.chickens.pack.era_locked', String(era), Text.translatable('gscore.stage.' + GS_STAGE_IDS[era])).yellow()
  player.sendSystemMessage(message, true)
})
