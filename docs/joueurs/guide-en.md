# Player guide: Galactic Science: Genesis

A modpack for Minecraft 1.21.1, NeoForge 21.1.268. Pack version: 0.1.0, still in development. The last section lists what is not in the pack yet.

This guide tells you where to go and what to aim for. It does not replace the quest book (VESTA's Log), which explains every step.

## 1. The story on one page

The colony ship *Meridienne* has crashed on Ysora. The planet is dead: no water, no rain, no animals, and a ground of grey dust called regolith. You climb out of the cryo pod alone. VESTA, the ship's AI, runs on a backup module only. She talks to you through the quest book.

At the bottom of the impact crater lies a machine that is nothing like human work: the Genesis Core. Under the ground sleep the ruins of a vanished civilization, the Architects. They had also made this planet live. Something put them out.

Your goal: make Ysora livable, stage by stage, by feeding the Core. The rest is yours to find. Be careful with messages from the Helion Consortium, which funds the colony. It is very polite.

## 2. The first hours, step by step

The quest book follows this path. Open it as soon as you wake up. The chapter "Era 0: Shipwreck" has 26 quests.

1. **Waking up in the wreck.** When a new world is created, you appear next to the cryo pod, inside the *Meridienne* crater. Search the barrels: rations, scrap, flint, string. Each player gets their own loot (Lootr). The first quest also gives you a starter crate: 8 Meridienne scrap, 4 flint, 4 string, 16 oak planks, 4 oak logs, 8 sticks and 3 survival rations.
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
| 3 | Biosphere | Animals return. Around pylons: meadow, then forest | 1,000,000 FE |
| 4 | Magnetosphere | Solar storms end | 10,000,000 FE |
| 5 | Awakening | The Gates of the Architects open to the Void and Sylve | 100,000,000 FE |
| 6 | Synthesis | Last stage of the Core | 1,000,000,000 FE |

Each stage requires the era's components, which are built from several branches. No single path is enough. The Story quests (one chapter per era) give you the thread. The branch quests teach the mods you need.

Useful details:
- The advancements `gscore:genesis/stage_1` to `stage_6` are granted at each stage. Quests rely on them.
- There is only one Core per planet, in the main world.
- Terraforming stays local: outside the pylons' area, Ysora stays dead.

## 4. The quest book branches

The book has 7 groups. Story chapters follow the eras. The other chapters unlock when one specific quest is done.

| Group | Chapter | Topic | Unlocks after quest |
|---|---|---|---|
| Story | Era 0 to Era 6 | the thread of the Genesis Core | the previous era |
| Technology | Mechanics | Create | `atmosphere:andesite` (andesite alloy) |
| Technology | Industry | Immersive Engineering, PneumaticCraft | `hydrosphere:annonce` |
| Technology | Ores | ore processing | `hydrosphere:maille_fer` |
| Technology | Energy | generators, reactors | `hydrosphere:courant` |
| Technology | Storage | chests, AE2 and beyond | `atmosphere:exigences` |
| Resonance | The Song of the Source | Ars Nouveau | `biosphere:livre` |
| Resonance | The Watchers | Occultism | `biosphere:echo` |
| Resonance | Souls and Spells | Malum, Iron's Spells | `magnetosphere:nether` |
| Life | Sowing on ash | greenhouses, cooking, husbandry | `naufrage:spiruline` |
| Exploration | Ysora | biomes, meteorites, ruins | `naufrage:reveil` |
| Exploration | Space | Ad Astra rockets | `eveil:nasa` |
| Exploration | The Gates | Gates of the Architects | `eveil:calme` |
| Combat | Gear | weapons, armor, rarities, relics | `naufrage:fer` |
| Combat | Guardians | Gateways assaults, Cataclysm bosses | `magnetosphere:tempetes` |
| Helion | Helion Contracts | repeatable contracts, credits | `hydrosphere:courant` |

Current total: 22 chapters and 498 quests. The book is available in French and English.

## 5. Systems unique to this pack

### The Genesis Core

See section 3. Breaking the Core frees its slot and returns the block. Placing a second Core is refused, and the message tells you where the first one is.

### Terraforming pylons

The pylon is crafted in Era 1 (regolith glass, hull plates, atmospheric mechanism, Create brass casing). It works from stage 1 and uses energy (FE) brought by cable or pipe.

- It slowly rewrites the biome and the surface around it. The radius starts at 3 blocks and grows up to a maximum that depends on the stage: 16 blocks at stage 1, 96 at stage 6.
- Stages 1 and 2: steppe (barren dirt and dirt). From stage 3: meadow, which ages into forest.
- It only works on loaded chunks. Stay near it, or load the area (FTB Chunks is in the pack).
- Right-click with an empty hand: radius, energy, required stage.

### The Gates of the Architects

A Gate is a vertical frame, 5 wide and 6 tall, made of Gate frame blocks, with a Gate controller at the middle of the bottom edge. The inside (3 x 4) stays empty. The controller and the Gate key are crafted in Era 5.

To open it, right-click the controller with an attunement item. The item is consumed.

| Destination | Attunement item | Minimum stage |
|---|---|---|
| the Void (End) | Eye of Ender | 5 |
| Sylve (Twilight Forest) | diamond | 5 |
| the Mantle (Nether) | obsidian | 3 |

The controller must also hold energy: 1,000,000 FE per opening by default. The Gate stays open for 60 seconds. On arrival, a return Gate is built if none exists nearby. Strongholds are removed from the world: without a Gate, the Void is unreachable. Empty hand on the controller shows the Gate's state. Sneaking with an empty hand on an open Gate closes it.

### Helion contracts

After Era 2, the Helion Consortium beacon answers. The chapter "Helion Contracts" offers repeatable contracts: you deliver goods (they are consumed), you receive Helion Credits, and the contract reopens. Credits are spent in the chapter's shop, on comfort items.

Reputation counts your completed contracts: 10 for Bronze, 40 for Silver, 100 for Gold. Each level opens better paid contracts. Reputation is never lost.

### Architect fragments

Cataclysm bosses drop Architect Fragments. They are decoded in Powah's energizing orb, with an ionic processor. Decoded fragments are used for the Gates, advanced rockets and several late-game machines.

## 6. Tips

**Energy.**
- Stages ask for a lot of FE. Plan some storage before you start a stage.
- The "Energy" chapter offers several paths: Create Additions, Immersive Engineering, Mekanism, Powah, NuclearCraft.
- A pylon only spends energy when it actually changes something.
- Before stage 4, solar storms return every 30 minutes on average.

**Multiplayer.**
- The planet's stage is shared by all players.
- Every player wakes up at the same spot, in the wreck.
- Lootr barrel loot is separate for each player.
- FTB Teams and FTB Chunks let you form teams and protect areas.

**Performance.**
- A pack of 119 mods is heavy. Lower the render distance if your frame rate drops.
- The pack includes Sodium, ImmediatelyFast, Entity Culling, FerriteCore and ModernFix.
- Many active machines and pylons cost server time. Do not stack pylons in one place.

## 7. Recommended settings

- Java 21.
- 8 GB of memory allocated to the game: this is the value recommended by the pack manifest.
- Import the pack zip (CurseForge format) into a compatible launcher.

## 8. FAQ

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

**The world is grey and empty. Is that normal?**
Yes. Ysora has five dead biomes: regolith plains, crater fields, basalt highlands, regolith ice plains and dead canyons.

**Can I play on a world created with an older version?**
The wreck is only built when a new world is created, and an existing world keeps its old terrain. Create a new world.

**Can an admin unblock me?**
Yes, `/gscore stage set <0-6>` sets the stage (permission level 2).

## 9. What is not in the pack yet

- The Crater Guardian, the Drifter Queen and the Heart of Silence: these bosses of the in-house mod are not implemented. The Cataclysm bosses are there.
- The Architects' ruins and their Decoder: not yet. Fragments are decoded in the Powah orb.
- The Stellar Engine and the end of the story.
- The Java Helion terminal: contracts go through the quest book.
- The pack has not yet been tested in game with players. Balance problems are likely.
