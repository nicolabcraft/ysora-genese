// Fragments d'Architecte : portés par les gardiens (boss de Cataclysm).
// Les ruines des Architectes et le Décodeur viendront avec le mod compagnon (Archives).

LootJS.modifiers(event => {
  const bosses = {
    'cataclysm:entities/ignis': 3,
    'cataclysm:entities/netherite_monstrosity': 2,
    'cataclysm:entities/ender_guardian': 2,
    'cataclysm:entities/maledictus': 3,
    'cataclysm:entities/ancient_remnant': 3,
    'cataclysm:entities/the_leviathan': 4,
    'cataclysm:entities/the_harbinger': 3,
    'cataclysm:entities/scylla': 3
  }
  for (const [table, count] of Object.entries(bosses)) {
    event.addTableModifier(table).addLoot(`${count}x galactic:architect_fragment`)
  }
})
