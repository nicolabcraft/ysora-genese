# Player guide: Ysora: Genesis

A modpack for Minecraft 1.21.1, NeoForge 21.1.268. Pack version: 0.1.0-alpha, still in development. The last section is honest about what has been checked and what has not.

This guide tells you where to go and what to aim for. It does not replace the quest book (VESTA's Log), which explains every step.

## 1. The story on one page

The colony ship *Meridienne* has crashed on Ysora. The planet is dead: no water, no rain, no animals, and a ground of grey dust called regolith. You climb out of the cryo pod alone. VESTA, the ship's AI, runs on a backup module only. She talks to you through the quest book.

At the bottom of the impact crater lies a machine that is nothing like human work: the Genesis Core. Under the ground sleep the ruins of a vanished civilization, the Architects. They had also made this planet live. Something put them out.

Your goal: make Ysora livable, stage by stage, by feeding the Core. Then find out what put the Architects out, before it happens again to Ysora's sun. The rest is yours to find. Be careful with messages from the Helion Consortium, which funds the colony. It is very polite.

## 2. The first hours, step by step

The quest book follows this path. Open it as soon as you wake up. The chapter "Era 0: Shipwreck" has 26 quests.

1. **Waking up in the emergency module.** When a new world is created, you wake up in the wreck of the *Meridienne*, at the bottom of its crater, wearing a suit full of oxygen. Ysora's air is not breathable (see "Ysora's oxygen"): follow the orange beacons to the emergency module, a sealed glass dome about a hundred blocks from the wreck (half a minute on foot), and go in through the airlock. Take what the locker holds, then follow the chapter "Era 0: Breathing" of the book. Search the barrels: rations, scrap, flint, string. Each player gets their own loot (Lootr). The first quest also gives you a starter crate: 8 Meridienne scrap, 4 flint, 4 string, 16 oak planks, 4 oak logs, 8 sticks and 3 survival rations.
2. **Regolith.** Gather 16 regolith blocks (`gscore:regolith`). Everything starts here. Make a wooden pickaxe, break regolith stone to get cobbled regolith stone, then craft a hammer (Ex Deorum).
3. **The hull plate and the sieve.** The hull plate is the first component of the pack. It is needed for the oak sieve. You also need a string mesh to sieve.
4. **Sieving regolith.** The sieve gives Meridienne scrap, flint, regolith ice, spirulina spores, pebbles and, more rarely, iron and copper ore chunks. The flint mesh gives better results later.
5. **Water from ice.** There is no water on Ysora. Sieve regolith ice, melt it in an oak crucible (no heat source needed), then collect a bucket of water. Before stage 2, water poured from a bucket evaporates. Keep it in crucibles and barrels.
6. **Spirulina.** Place an oak barrel, add water and spores. You get spirulina, your survival food. It is also used for nutrient bars and compost, and so for dirt.
7. **Metal and glass.** Get iron ingots from the scrap, build a furnace, make regolith glass. The carbon filter and the hull plating are the last two pieces to craft.
8. **The crater signal.** When the glass and the plating are done, VESTA hands you a Genesis Core. Place it. The quest "The Genesis Core" opens Era 1.

## 3. The stages and what they change

The Genesis Core has six stages. To raise it one stage, you must deliver items and energy (FE). The Core shows what is missing: right-click it with an empty hand. You can hand items over by right-clicking, or through pipes and cables.

When everything is delivered, a sequence starts. The stage rises for **every player in the world**.

| Stage | Name | What changes in the world | Energy the Core asks for |
|---|---|---|---|
| 0 | Shipwreck | Dead world: no rain, bucket water evaporates, no animals, solar storms | none |
| 1 | Atmosphere | Terraforming pylons work: dead ground turns to steppe around them | 0 FE |
| 2 | Hydrosphere | Rain returns, bucket water stays in place | 100,000 FE |
| 3 | Biosphere | Animals return. Around pylons: meadow, then forest. A Gate to the Mantle (Nether) can open, if you have built one. The Crater Beacon can be used | 1,000,000 FE |
| 4 | Magnetosphere | Solar storms end | 10,000,000 FE |
| 5 | Awakening | The Gates of the Architects open to the Void and Sylve | 100,000,000 FE |
| 6 | Synthesis | Last stage of the Core. The Stellar Engine can be placed | 1,000,000,000 FE |

What the Core asks for in items, stage by stage (pack values):

| Stage | Items |
|---|---|
| 1 | 4 Atmospheric Mechanisms, 32 Regolith Glass, 8 Meridian Hull Plating, 8 Carbon Filters |
| 2 | 6 Valve Circuits, 4 Pressure Cells, 32 steel ingots, 16 Meridian Hull Plating |
| 3 | 8 Biosphere Seeds, 4 Organic Circuits, 16 Basic Control Circuits (Mekanism), 2 machine frames (Industrial Foregoing), 16 water buckets |
| 4 | 8 Magnetic Coils, 8 Ionic Processors, 8 Resonance Alloy, 16 Advanced Control Circuits (Mekanism), **1 Guardian Core** (see section 6) |
| 5 | 4 Gate Keys, 8 Decoded Architect Fragments, 16 Elite Control Circuits (Mekanism), 16 desh blocks |
| 6 | 4 Synthesis Cores, 1 Chaotic Core (Draconic Evolution), 8 Gate Keys |

Each stage requires the era's components, built from several branches. No single path is enough. The Story quests (one chapter per era) give you the thread. The branch quests teach the mods you need.

Useful details:
- The advancements `gscore:genesis/stage_1` to `stage_6` are granted at each stage. Quests use them.
- There is only one Core per planet, in the main world.
- Terraforming stays local: outside the pylons' area, Ysora stays dead.

## 4. The quest book branches

The book has 57 chapters, 2364 quests and 10 groups. Story chapters follow the eras. The other chapters are named after their mod (Create, Mekanism, Botania...): one quest per machine or item, laid out in rows. Small mods are gathered in "Miscellaneous". Each chapter opens once a given quest is done. The "Roadmap" gives one gate and one trophy per chapter.

| Group | Chapter | Topic | Quests | Opens after |
|---|---|---|---|---|
| Start here | Start here | Read this first: the story, the commands, the emergency suit, your links | 12 | start |
| Start here | Roadmap | One gate per chapter, a trophy once it is done | 60 | `mecanique:intro` |
| Story | Era 0: Shipwreck | First chapter to open. Ysora is dead, you are not, yet. | 34 | start |
| Story | Era 0: Breathing | Second chapter of era 0: the air, the tree, the suit | 11 | `naufrage:reveil` |
| Story | Era 1: Atmosphere | A first breath of air | 23 | `naufrage:coeur` |
| Story | Era 2: Hydrosphere | Steel, current and pressure | 29 | `atmosphere:palier1` |
| Story | Era 3: Biosphere | Bringing life into being | 33 | `hydrosphere:palier2` |
| Story | Era 4: Magnetosphere | Stopping the solar storms | 36 | `biosphere:palier3` |
| Story | Era 5: Awakening | Leaving Ysora, waking the Gates | 26 | `magnetosphere:palier4` |
| Story | Era 6: Synthesis | Marrying human science with the Architects' | 20 | `eveil:palier5` |
| Story | Final era: the Engine | Relight Ysora's star | 17 | `synthese:suite` |
| Great works | The Glacial Vat | Keeping water on a planet that drinks it | 11 | `naufrage:coeur` |
| Great works | The Mill | Twelve rotors to stir the sky | 15 | `atmosphere:mecanisme` |
| Great works | The Ysorite Mine | Ysora's alloy, melted in the arc furnace | 14 | `hydrosphere:circuit` |
| Great works | The Green Ark | Eight keystones, one seed, an arch of life | 16 | `biosphere:appareil` |
| Great works | The Power Plant | Four stabilizers to hold back the storms | 14 | `magnetosphere:bobine` |
| Great works | The Open Archive | Finally reading what the Architects wrote | 14 | `eveil:decode` |
| Great works | The Heart Reactor | A core forged so that Ysora's core answers | 14 | `synthese:synthese` |
| Step-by-step guides | Multiply every ore | From ore chunk to crystal: x2, x3, x4, x5, then metal by metal | 25 | `hydrosphere:maille_fer` |
| Step-by-step guides | The big machines | Multiblocks, digital miner, big tanks: build big without getting lost | 11 | `biosphere:circuit_meka` |
| Step-by-step guides | Nuclear step by step | From uranium ore to the Mekanism fission reactor, with safety rules | 15 | `magnetosphere:tempetes` |
| Step-by-step guides | Ores | From pebble to ingot: double, triple, multiply | 25 | `hydrosphere:maille_fer` |
| Step-by-step guides | Energy | From the first alternator to the reactor: produce, store, choose | 34 | `hydrosphere:courant` |
| Resonance | Ars Nouveau | Ars Nouveau, the voice of the Architects | 69 | `biosphere:livre` |
| Resonance | Occultism | Occultism, the spirits that work for you | 71 | `biosphere:echo` |
| Resonance | Malum | Malum: souls, the Resonance of battle | 25 | `magnetosphere:nether` |
| Resonance | Botania | Botania: magic flowers, mana, manasteel and terrasteel | 84 | `biosphere:bio` |
| Resonance | Forbidden & Arcanus | Forbidden and Arcanus, Apothic Enchanting | 32 | `magnetosphere:arcane` |
| Resonance | Psi | Psi: a casting device you build and program | 23 | `magnetosphere:alliage` |
| Resonance | EvilCraft | EvilCraft, Reliquary Reincarnations | 31 | `magnetosphere:nether` |
| Resonance | Nature's Aura | Nature's Aura: altar, bottles, ancient tree, caches and generators | 20 | `biosphere:circuit_org` |
| Life | Mystical Agriculture | Resource seeds, greenhouses and crops | 81 | `naufrage:spiruline` |
| Life | Chickens | A henhouse that lays resources | 69 | `agriculture:elevage` |
| Technology | Create | Create: the force that turns | 110 | `atmosphere:andesite` |
| Technology | Immersive Engineering | Immersive Engineering: steel, wires and multiblocks | 110 | `hydrosphere:annonce` |
| Technology | Applied Energistics 2 | From chests to quantum cells: storing, sorting, automating | 101 | `magnetosphere:reseau` |
| Technology | RFTools and XNet | XNet, Modular Routers, Entangled | 15 | `hydrosphere:circuit` |
| Technology | Ender IO | Alloys, conduits, capacitors, souls | 22 | `biosphere:circuit_meka` |
| Technology | Integrated Dynamics | Integrated Dynamics, tunnels, terminals, scripts | 17 | `magnetosphere:circuits_av` |
| Technology | Extreme Reactors | Modular reactor, turbine, energizer | 15 | `eveil:orbe` |
| Technology | CC: Tweaked | CC: Tweaked, Advanced Peripherals, Create bridge | 20 | `eveil:decode` |
| Technology | Industrial Foregoing | Industrial Foregoing: frames, fields, ranches and laser drill | 39 | `biosphere:plastique` |
| Technology | Powah | Powah: panels, generators, cells, cables and reactor | 39 | `magnetosphere:processeur` |
| Technology | Alchemistry | Alchemistry: dissolver, combiner, compactor, fission and fusion | 136 | `magnetosphere:processeur` |
| Technology | Draconic Evolution | Draconic power | 67 | `eveil:decode` |
| Technology | Mekanism | Mekanism machines and factories | 127 | `biosphere:circuit_meka` |
| Technology | Miscellaneous | Handy small mods: storage, comfort, tools, cooking | 258 | `agriculture:serre` |
| Technology | Oritech | Heavy machines and the accelerator | 20 | `magnetosphere:tempetes` |
| Technology | NuclearCraft | Fission, fusion and accelerators | 9 | `oritech:intro` |
| Technology | Hostile Neural Networks | Simulate creatures for their loot | 21 | `oritech:intro` |
| Technology | PneumaticCraft | Compressed air, tubes and drones | 54 | `industrie:intro` |
| Exploration | Ysora | Craters, meteorites, ruins | 22 | `naufrage:reveil` |
| Exploration | Ad Astra | Rockets, oxygen, metals from elsewhere | 34 | `eveil:nasa` |
| Exploration | The Gates | Mantle, Sylve, Void | 30 | `eveil:calme` |
| Exploration | The Undergarden | An underground dimension: relegated ores and bosses | 9 | `hydrosphere:circuit` |
| Combat | Guardians | Assaults, bosses, Architect Fragments | 39 | `magnetosphere:tempetes` |
| Helion | Helion Contracts | Deliver, get paid, ask no questions | 36 | `hydrosphere:courant` |

The book is available in French and English. Oritech, NuclearCraft and Draconic Evolution serve the late game. Draconic Evolution cores are required at stage 6 and for the Stellar Engine rings.

## 5. Systems unique to this pack

### Ysora's oxygen

The world's air is **not breathable** until the planet brings it back to life. Outside an air bubble and without a full suit, you hold your breath for **20 seconds**. Under half of it the VESTA alert shows (a banner with the countdown, the screen edges fog up) and your breathing speeds up; at zero you suffocate, with growing damage (1 heart per second at first, up to 4 hearts). Get back into the air: the breath refills in 4 seconds. The emergency module where you wake up is a glass dome with a small two-door airlock, two small oaks, an **oxygen collector** (it draws air from the leaves of the tree next to it), an Ad Astra oxygen distributor and a **stellar harvester** that burns a **star shard**. The module's locker holds a full suit (helmet, suit, pants, boots) already full of oxygen.

- **Do not cut the first oak**: without leaves, the bubble lasts about six minutes on its reserves, then goes out.
- **Use the airlock**: open the outer door only once the inner door is shut again. An open sliding door lets the air leak. A space is only airtight with full blocks and an Ad Astra sliding door.
- **The star shard runs out**: about three game days (one real hour). Build lasting power first: Ad Astra's coal generator or solar panel, craftable early from Ysora materials. A quest gives you a second shard, there is no recipe for new ones.
- **The suit** (four pieces) keeps 10 minutes of oxygen outside the bubble; under half of the tank VESTA warns you, with the Ad Astra bottle. A second distributor can be crafted (era 1).
- **Creatures**: villagers and animals that are tamed, leashed or bred at your place breathe like you. Ysora's wild fauna is adapted and breathes everywhere.
- **The air returns** with the planet: at stage 1 (Atmosphere) it is breathable in the biomes your pylons terraform; at stage 2 (Hydrosphere), everywhere. The "water to oxygen" recipe opens then too.

The quest chapter "Era 0: Breathing" guides you step by step.

### The Genesis Core

See section 3. Breaking the Core frees its slot and returns the block. Placing a second Core is refused, and the message tells you where the first one is.

### Terraforming pylons

The pylon is crafted in Era 1 (regolith glass, hull plates, atmospheric mechanism, Create brass casing). It works from stage 1 and uses energy (FE) brought by cable or pipe.

- It slowly rewrites the biome and the surface around it. The radius starts at 3 blocks and grows up to a maximum that depends on the stage: 16 blocks at stage 1, 96 at stage 6.
- Stages 1 and 2: steppe (barren dirt and dirt). From stage 3: meadow, which ages into forest.
- It only works on loaded chunks. Stay near it, or load the area (FTB Chunks is in the pack).
- Right-click with an empty hand: radius, energy, required stage.

### The Gates of the Architects

A Gate is a vertical frame, 5 wide and 6 tall, made of Gate frame blocks, with a Gate controller at the middle of the bottom edge. The inside (3 x 4) stays empty.

```
F F F F F
F . . . F
F . . . F
F . . . F
F . . . F
F F C F F      F = Gate frame, C = controller
```

**The Gate Key is not used to open a Gate.** It is consumed once, when you craft the controller (an Era 5 recipe). After that, a Gate only costs energy and an attunement item.

To open it, right-click the controller with an attunement item. The item is consumed.

| Destination | Attunement item | Minimum stage |
|---|---|---|
| the Void (End) | Eye of Ender | 5 |
| Sylve (Twilight Forest) | diamond | 5 |
| the Mantle (Nether) | obsidian | 3 |

The controller must also hold energy: 1,000,000 FE per opening by default. The Gate stays open for 60 seconds. On arrival, a return Gate is built if none exists nearby. Strongholds are removed from the world: without a Gate, the Void is unreachable. Empty hand on the controller shows the Gate's state. Sneaking with an empty hand on an open Gate closes it.

### Helion contracts

After Era 2, the Helion Consortium beacon answers. The chapter "Helion Contracts" offers repeatable contracts: you deliver goods (they are consumed), you receive Helion Credits, and the contract reopens. Credits are spent in the chapter's shop, on comfort items.

Reputation counts your completed contracts, per player: 10 for Bronze, 40 for Silver, 100 for Gold. Each level opens better paid contracts. Reputation is never lost. A message appears when you reach a level.

### Architect fragments

Cataclysm bosses drop Architect Fragments. They are decoded in Powah's energizing orb (2,000,000 FE per fragment), with an ionic processor. Decoded fragments are used for Gate Keys, the Gate controller, advanced rockets and several late-game machines.

### Ysora's chickens

The Modern Chickens mod is in the pack, tuned for Ysora. A chicken lays a resource in a roost: bone and sand in era 3, quartz, osmium and era components in era 4, Architect fragments and synthesis cores in the endgame. The "Ysora's Chickens" chapter (Life group) walks through it.

- No chicken is born on its own, and there are none before stage 3. The first two (ash chicken, algae chicken) are given by the "The first two chickens" quest. Every other chicken comes from breeding in the breeder. A crossbred chicken of era N is only born once the planet reaches stage N: before that, crossing gives back the parents, and an action bar message says so when the crossing happens in the world (the breeder refuses silently).
- Era chickens (quartz, resonance, draconic, Architect, supreme, synthesis) have no parents: they are made at the avian bath, by dousing a starting chicken in an era component with power.
- The sieve stays the source of base metals: there is no iron, copper, tin, lead, zinc, nickel, gold or silver chicken.
- Roost, nest, breeder and chicken catcher are crafted with an organic circuit (era 3). Mechanical machines need an ionic processor (era 4), the roost generator a decoded fragment (era 5).
- They are farm animals: they live under a breathable air bubble, like the rest of the livestock.
- A chicken's gain does not raise the laid amount (pack setting): only growth speeds up laying.
- Chicken names stay in French whatever the game language (a limit of the mod).

### The Stellar Engine

A late-game machine, placed at stage 6, one per planet. See section 7.

## 6. The bosses

Two bosses are made for this pack: the Crater Guardian and the Heart of the Silence. The Cataclysm guardians come from a mod.

**Before any fight.** Bring at least four golden apples and four ender pearls, armor from your era and a totem. Eat before you engage, not during the fight. Build an arena: flat floor, walls, a shelter to eat in, a quick way out. A boss killed in the open gets away from you.

### The Crater Guardian (stage 3, required)

The first boss of the pack. Its **Guardian Core** is required by the Genesis Core for stage 4. You cannot pass the Magnetosphere stage without defeating it.

**Preparation.**
- Craft the Crater Beacon (regolith stone, pressure cell, organic circuit, basic control circuit, Meridian hull plating). The quest is in the chapter "Era 4: Magnetosphere".
- You need stage 3 or higher, the overworld, and open sky above the Beacon.
- Clear an arena of 12 blocks radius around the Beacon, 5 blocks high (grass and flowers do not count). If something is missing, the chat says so and nothing is spent.
- Right-click the Beacon: 5 seconds of warning, then the Guardian rises. Breaking the Beacon during that time cancels everything.
- Convert the arena floor before summoning: in phase 3, the Guardian heals on regolith. A terraforming pylon does this job.

**The fight.** About 400 health, armor, no knockback. It never leaves the arena. Every attack is announced by particles, a sound and an animation.

| Phase | Health | What to do |
|---|---|---|
| 1: the shell | 100 to 66% | Four regolith pillars surround it. While they stand, it takes only 20% of the damage. Each broken pillar removes a quarter of the shell. A pillar breaks with a pickaxe or explosives. Attacks: ground slam (orange circle) and block throw |
| 2: the local storm | 66 to 33% | Cyan circles announce lightning: step out of them. A blindness pulse spreads over 14 blocks. Husks appear |
| 3: the rage | below 33% | It charges in a straight line over 16 blocks (an orange line warns you). It regenerates 1 health per second while touching regolith: lure it elsewhere |

Several players: it gains 50% base health per extra player in the arena.

**Rewards.** 1 Guardian Core (required for stage 4), experience, and the advancement `gscore:boss/crater_guardian` for every player within 64 blocks.

### The Cataclysm guardians (Mantle and Void)

They carry the Architect Fragments the pack needs. The chapter "Guardians" (Combat group) opens during Era 4, after the quest "The burning sky". One guardian is enough to move on.

| Guardian | Where | Summon | Fragments | Book's advice |
|---|---|---|---|---|
| Ignis | Mantle | flame eye, on the altar of its arena | 3 | the easiest one, fire-resistant armor, two phases |
| Netherite Monstrosity | Mantle | monstrous eye | 2 | keep your distance, lava |
| The Harbinger | Mantle | mechanical eye | 3 | beams and missiles, sequences to learn |
| Ender Guardian | Void | Void eye | 2 | no water, deadly fall, bring blocks to build |

Gateways to Eternity assaults (gate pearl) are wave trials, gentler than the bosses. If you die, the portal closes and the pearl is lost.

You will need many fragments: the quests count nearly thirty to collect, which means dozens of fights. Build an arena that is easy to reset.

### The Heart of the Silence (final boss)

See section 7. It lives in a dimension of its own, the Silence.

## 7. The ending and the endgame

### The Stellar Engine

Ysora's sun is fading, as the Architects' sun did before it. The Stellar Engine is the machine that relights it. The chapter "Final era: the Stellar Engine" opens after the last quest of Era 6 and has 13 quests.

**The structure.** Place the Engine core in the overworld, at stage 6, one per world. Around it:
- a 9 x 9 base of Stellar Casing, with the core in the middle;
- a pillar of 2 casings at each of the four corners of the 7 x 7 outline;
- five rings, each a 7 x 7 outline of Stellar Ring blocks, stacked above the core;
- the 3 blocks above the core stay free.

Right-click the core with an empty hand: it lists what is missing, block by block.

**The rings.** You activate them one by one. Each ring needs items and energy, delivered to the core, then a countdown. Pack values:

| Ring | Energy | Main items | Effect |
|---|---|---|---|
| 1 | 500 million FE | 32 Resonance Alloy, 16 Servo Actuators, 64 ostrum plates, 16 Magnetic Coils | pylon radius multiplied by 1.5 |
| 2 | 1 billion FE | 64 calorite plates, 8 wyvern cores, 16 polonium pellets, 32 Ionic Processors | pylons twice as fast, half the energy per operation |
| 3: the Dawn | 1 billion FE | 64 supremium essence, 16 fiery ingots, 16 Decoded Fragments, 32 Biosphere Seeds | days twice as long, crops grow faster in terraformed areas |
| 4 | 2 billion FE | 4 Synthesis Cores, 16 awakened cores, 32 antimatter pellets, 64 etrium plates | the core produces 100,000 FE per tick |
| 5: the Rift | 2 billion FE | 8 Synthesis Cores, 4 chaotic cores, 16 Nether stars, 8 Gate Keys | opens the Rift to the Silence |

If a structure block disappears, the rings concerned switch off, but nothing needs to be delivered again: repairing is enough.

### The Silence

When the fifth ring burns, a Rift opens above the core. Step in: you arrive in the dimension of the Silence, with no sky and no light. The arena is a circular platform of 32 blocks radius, with eight pillars and an altar in the middle. Four pillars carry a Stellar Lantern, unlit at the start. Blocks there cannot be broken. A return arch to the south takes you back near the core.

### The Heart of the Silence

**Summoning it.** Right-click the altar with the offering: a **Synthesis Core** in this pack. It is used up at every summoning (not in creative). Ten seconds of ritual, then the Heart appears. Only one fight at a time.

**Preparation.**
- End-era armor (the book suggests draconic armor), regeneration, food.
- Come with several players: the Heart gains 60% health per extra player. It has 1500 base health (750 hearts). Above 1024, the health bar is capped and damage is reduced in proportion.
- If no living player stays in the arena for 60 seconds, the Heart vanishes and **the offering is lost**. Do not all leave at once.

| Phase | Health | What to do |
|---|---|---|
| 1: Eclipse | 100 to 70% | The Heart is invulnerable while any of the four lanterns is out. Stand 8 seconds in a lantern's circle to light it (4 seconds if you are alone). Spread out: several players in the same circle do not speed anything up. A lantern lasts 30 seconds, unless all four are lit at the same time: then they stay lit. Hit the shadow orbs to destroy them |
| 2: Gravity | 70 to 35% | Pull toward the center (a ring of particles tightens), rays sweeping the arena (a red line warns you, jump over them), void fragments falling on red circles |
| 3: Implosion | below 35% | The edge of the arena collapses ring by ring (one every 12 seconds, flashing 3 seconds before). Two shadows copy a player and come back 30 seconds after they die. The Heart attacks 40% faster |

Falling into the void sends you back to the arrival point with 10 damage, and never kills. When the fight ends, by victory or abandonment, the arena is put back in place.

**Rewards.** 1 Star Heart (epic item) and experience. Every player in the arena gets the advancement `gscore:endgame/ending`.

### The end of the story

The first victory relights Ysora's star for good. VESTA closes the story in front of the whole server. Solar storms never return, even if an admin lowers the stage. The Engine's crops (ring 3) grow twice as fast again.

### After the ending

The book stays open. A new offering restarts the fight, harder: the Silence level goes up by 1 with each victory, and each level adds 25% health and damage. From the second victory on, the Heart also drops a Trophy of the Silence (a decorative block). The command `/gscore silence level` (admin) shows the level. Helion contracts stay available, and the Oritech, NuclearCraft and Draconic Evolution chapters give you plenty to build.

## 8. Tips

**Energy.**
- Stages ask for a lot of FE, and the Engine rings even more (up to 2 billion each). Plan some storage before you start a stage.
- The "Energy" chapter offers several paths: Create Additions, Immersive Engineering, Mekanism, Powah, NuclearCraft. The Oritech and Draconic Evolution chapters add more.
- A pylon only spends energy when it actually changes something.
- Before stage 4, solar storms return every 30 minutes on average.

**Multiplayer.**
- The planet's stage is shared by all players.
- Every player wakes up at the same spot, in the wreck.
- Lootr barrel loot is separate for each player.
- FTB Teams and FTB Chunks let you form teams and protect areas.
- The in-house bosses scale with the number of players in the arena.

**Performance.**
- A pack of 119 mods is heavy. Lower the render distance if your frame rate drops.
- The pack includes Sodium, ImmediatelyFast, Entity Culling, FerriteCore and ModernFix.
- Many active machines and pylons cost server time. Do not stack pylons in one place.

## 9. Recommended settings

- Java 21.
- 8 GB of memory allocated to the game: this is the value recommended by the pack manifest.
- Import the pack zip (CurseForge format) into a compatible launcher.

## 10. FAQ

**I have no water. What do I do?**
Sieve regolith to find regolith ice, then melt it in an oak crucible.

**My bucket of water emptied by itself.**
Before stage 2, poured water evaporates. Use crucibles and barrels.

**I cannot find any animals.**
None spawn before stage 3. After that, they mostly spawn in terraformed areas (meadow and forest).

**I cannot place a second Core.**
This is intended: one Core per planet. The message gives the coordinates of the first one.

**My Core vanished without me breaking it.**
Place a new one: the mod forgets a Core whose block no longer exists.

**The pylons do nothing.**
Check the stage (at least 1), the energy and whether the chunks around are loaded.

**I cannot open the Gate.**
Check the stage, the complete frame, the empty inside, the controller's energy and the attunement item. The message shown tells you what is missing.

**Do I need a Gate Key to open a Gate?**
No. The key is consumed when you craft the controller, not when you open the Gate.

**The Crater Beacon does nothing.**
Check the stage (3 or higher), the overworld, open sky and a free arena of 12 blocks radius. The chat lists what is missing, and nothing is spent.

**The Crater Guardian keeps healing.**
In phase 3 it regenerates on regolith. Convert the arena floor or lure it elsewhere.

**The altar of the Silence does not answer.**
It asks for a Synthesis Core. It answers "busy" during a fight or a ritual.

**I lost my offering.**
If no living player stayed in the arena for 60 seconds, the Heart withdraws and the offering is lost. This is intended.

**The world is grey and empty. Is that normal?**
Yes. Ysora has five dead biomes: regolith plains, crater fields, basalt highlands, regolith ice plains and dead canyons.

**Can I play on a world created with an older version?**
The wreck is only built when a new world is created, and an existing world keeps its old terrain. Create a new world.

**Can an admin unblock me?**
Yes, `/gscore stage set <0-6>` sets the stage (permission level 2). Test commands for the bosses and the Engine also exist, described in `docs/serveur.md`.

## 11. Honest status of the pack

What the repository has checked on a dedicated server, with automated tests: the full pack boots, the wreck at the spawn point, the stages and pylons, the Gates, the three phases of the Crater Guardian, the five Engine rings and the Silence arena, the Heart of the Silence fight with its victory and endgame.

What has not been checked yet:
- **No real player has played the pack yet.** The boss fights have not been seen on screen, nor entering the world, the textures, the biomes or the interfaces.
- Balance (era length, energy costs, boss difficulty) is a first estimate. Flaws are likely.
- Multiplayer has not been tested with real players.

Not in the pack yet:
- The Architects' ruins and their Decoder: fragments are decoded in Powah's energizing orb.
- The Helion terminal in Java: contracts run through the quest book.
- Custom music, loading screen and main menu.
