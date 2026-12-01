// Composants mécaniques : le pont entre Create (assemblage) et Immersive Engineering (acier).
// Le servo-actionneur est exigé par la robotique (Robit de Mekanism, bras mécanique de Create).

ServerEvents.recipes(event => {
  const ID = path => `galactic:components/${path}`
  const INC = 'galactic:incomplete_servo_actuator'

  event.shaped('2x galactic:precision_bearing', [' N ', 'NSN', ' N '], {
    N: '#c:nuggets/steel',
    S: 'create:brass_sheet'
  }).id(ID('precision_bearing'))

  const step = (type, extra) => Object.assign({ type: type, results: [{ id: INC }] }, extra)
  event.custom({
    type: 'create:sequenced_assembly',
    ingredient: { tag: 'c:plates/steel' },
    transitional_item: { id: INC },
    loops: 1,
    results: [{ id: 'galactic:servo_actuator', chance: 100.0 }],
    sequence: [
      step('create:deploying', { ingredients: [{ item: INC }, { item: 'galactic:precision_bearing' }] }),
      step('create:deploying', { ingredients: [{ item: INC }, { item: 'createaddition:copper_spool' }] }),
      step('create:deploying', { ingredients: [{ item: INC }, { item: 'galactic:valve_circuit' }] }),
      step('create:pressing', { ingredients: [{ item: INC }] })
    ]
  }).id(ID('servo_actuator'))

  // Robotique : le Robit (et donc le mineur numérique) et le bras mécanique demandent un servo.
  event.replaceInput({ output: 'mekanism:robit' }, '#c:ingots/steel', 'galactic:servo_actuator')
  event.replaceInput({ output: 'create:mechanical_arm' }, 'create:andesite_alloy', 'galactic:servo_actuator')
})
