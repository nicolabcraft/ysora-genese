package fr.galacticscience.gscore.oxygen;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config of the oxygen system (file {@code gscore-oxygen-server.toml}). */
public final class OxygenConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue AIR_STAGE_EVERYWHERE;
    public static final ModConfigSpec.IntValue AIR_STAGE_TERRAFORMED;
    public static final ModConfigSpec.BooleanValue WILDLIFE_ADAPTED;

    public static final ModConfigSpec.BooleanValue BREATH_ENABLED;
    public static final ModConfigSpec.IntValue BREATH_RESERVE_SECONDS;
    public static final ModConfigSpec.IntValue BREATH_REFILL_SECONDS;
    public static final ModConfigSpec.DoubleValue BREATH_DAMAGE_START;
    public static final ModConfigSpec.IntValue BREATH_DAMAGE_STEP_SECONDS;
    public static final ModConfigSpec.DoubleValue BREATH_DAMAGE_STEP;
    public static final ModConfigSpec.DoubleValue BREATH_DAMAGE_MAX;
    public static final ModConfigSpec.IntValue SUIT_CONSUMPTION_PERCENT;

    public static final ModConfigSpec.BooleanValue ALARM_ENABLED;
    public static final ModConfigSpec.IntValue ALARM_LOW_SECONDS;
    public static final ModConfigSpec.IntValue ALARM_REMINDER_SECONDS;
    public static final ModConfigSpec.BooleanValue ALARM_LAMPS_BLINK;

    public static final ModConfigSpec.IntValue COLLECTOR_RADIUS;
    public static final ModConfigSpec.DoubleValue COLLECTOR_OXYGEN_PER_LEAF_PER_TICK;
    public static final ModConfigSpec.IntValue COLLECTOR_ENERGY_PER_TICK;
    public static final ModConfigSpec.IntValue COLLECTOR_TANK;

    public static final ModConfigSpec.IntValue TANK_SMALL_UNITS;
    public static final ModConfigSpec.IntValue TANK_LARGE_UNITS;

    public static final ModConfigSpec.IntValue HARVESTER_RADIUS;
    public static final ModConfigSpec.IntValue HARVESTER_MAX_OUTPUT_PER_TICK;
    public static final ModConfigSpec.IntValue SHARD_TOTAL_ENERGY;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Breathable air in the overworld. Ad Astra decides first (distributor bubbles, space suits).").push("air");
        AIR_STAGE_EVERYWHERE = builder
                .comment("From this planet stage the air is breathable everywhere in the overworld. 7 turns it off.")
                .defineInRange("stageEverywhere", 2, 1, 7);
        AIR_STAGE_TERRAFORMED = builder
                .comment("From this planet stage the air is breathable in the terraformed biomes (gscore:terraformed_*).",
                        "7 turns it off.")
                .defineInRange("stageTerraformed", 1, 1, 7);
        WILDLIFE_ADAPTED = builder
                .comment("Animals that spawned on their own (and every other creature that is not a villager, a pet, a leashed",
                        "animal or a farm animal) breathe everywhere in the overworld. False: they follow the player rule.")
                .define("wildlifeAdapted", true);
        builder.pop();

        builder.comment("Breath reserve. Replaces the immediate damage of Ad Astra (2 hit points every second, empty bubble bar):",
                "outside the air a creature first spends a reserve of breath, then suffocates with growing damage.",
                "The damage keeps the Ad Astra source (ad_astra:oxygen). Ad Astra checks the air once per second.").push("breath");
        BREATH_ENABLED = builder
                .comment("False gives back the behaviour of Ad Astra (2 hit points per second at once, no reserve).")
                .define("enabled", true);
        BREATH_RESERVE_SECONDS = builder
                .comment("Seconds of breath a creature holds outside the air before it starts to suffocate. 0 means no reserve.")
                .defineInRange("reserveSeconds", 60, 0, 600);
        BREATH_REFILL_SECONDS = builder
                .comment("Seconds needed to fill an empty reserve back up once the air is breathable again.")
                .defineInRange("refillSeconds", 4, 1, 120);
        BREATH_DAMAGE_START = builder
                .comment("Hit points lost per second during the first seconds of suffocation (2 = one heart).")
                .defineInRange("damageStart", 1.0, 0.5, 100.0);
        BREATH_DAMAGE_STEP_SECONDS = builder
                .comment("Every this many seconds of suffocation the damage per second grows by damageStep.")
                .defineInRange("damageStepSeconds", 8, 1, 120);
        BREATH_DAMAGE_STEP = builder
                .comment("Hit points added to the damage per second at each step.")
                .defineInRange("damageStep", 1.0, 0.0, 100.0);
        BREATH_DAMAGE_MAX = builder
                .comment("Highest damage per second. With the defaults a player with 20 hit points and a full reserve dies in about 100 seconds.")
                .defineInRange("damageMax", 4.0, 0.5, 1000.0);
        SUIT_CONSUMPTION_PERCENT = builder
                .comment("Share of the oxygen the Ad Astra space suit normally burns outside the air, in percent. Ad Astra empties a full tank",
                        "in 10 minutes: 50 makes it last 20 minutes, 100 gives back the behaviour of Ad Astra.")
                .defineInRange("suitConsumptionPercent", 50, 10, 100);
        builder.pop();

        builder.comment("Alarm of an air zone (the room an Oxygen Distributor fills): flashes and a siren on the screen of the players",
                "inside, and a line of VESTA. Three alerts: air leak (the bubble of the distributor reaches the block limit of Ad Astra,",
                "so a door is open or the hull is breached), oxygen low, oxygen out (the distributor stopped for lack of oxygen or power).").push("alarm");
        ALARM_ENABLED = builder
                .comment("False: no zone alarm at all.")
                .define("enabled", true);
        ALARM_LOW_SECONDS = builder
                .comment("Oxygen low: the tank of the distributor is losing oxygen (the production does not cover the consumption) and, at that",
                        "rate, would be empty in less than this many seconds. A distributor whose tank holds steady never raises it.")
                .defineInRange("lowSeconds", 300, 10, 3600);
        ALARM_REMINDER_SECONDS = builder
                .comment("VESTA speaks once when an alert starts, then repeats it after this many seconds while it lasts (never in a loop).")
                .defineInRange("reminderSeconds", 90, 20, 3600);
        ALARM_LAMPS_BLINK = builder
                .comment("The alarm lamps of the base (block gscore:alarm_lamp) alternate between bright and dim while an alert lasts.",
                        "False: they stay steadily lit instead (for servers that want no flashing light at all). A player can also switch",
                        "the red tint of the light of the room off for himself in Options, Music and Sounds, Alarm flashes.")
                .define("lampsBlink", true);
        builder.pop();

        builder.comment("Oxygen Collector: counts the leaves around it and makes oxygen from them.").push("collector");
        COLLECTOR_RADIUS = builder
                .comment("Half side, in blocks, of the cube of leaves the collector sees around itself.")
                .defineInRange("radius", 5, 1, 16);
        COLLECTOR_OXYGEN_PER_LEAF_PER_TICK = builder
                .comment("mB of oxygen made per leaf and per tick. A distributor bubble under 1500 blocks drinks 1 mB per tick,",
                        "so 0.025 means 40 leaves keep a small bubble alive.")
                .defineInRange("oxygenPerLeafPerTick", 0.025, 0.0, 10.0);
        COLLECTOR_ENERGY_PER_TICK = builder
                .comment("FE used per tick while the collector makes oxygen.")
                .defineInRange("energyPerTick", 2, 0, 10_000);
        COLLECTOR_TANK = builder
                .comment("Size of the internal oxygen tank, in mB.")
                .defineInRange("tank", 6000, 100, 1_000_000);
        builder.pop();

        builder.comment("Oxygen tanks of the space suit (space equipment page of the inventory). One unit is one mB of oxygen, like the",
                "internal reserve of the suit (1000 units, 10 minutes outside the air at 100 percent consumption). The suit spends its own",
                "reserve first, then the tanks.").push("tanks");
        TANK_SMALL_UNITS = builder
                .comment("Units of oxygen a small tank holds.")
                .defineInRange("smallUnits", 500, 50, 1_000_000);
        TANK_LARGE_UNITS = builder
                .comment("Units of oxygen a large tank holds.")
                .defineInRange("largeUnits", 1500, 50, 1_000_000);
        builder.pop();

        builder.comment("Stellar Harvester and Star Shard.").push("harvester");
        HARVESTER_RADIUS = builder
                .comment("Machines (anything that takes FE) within this many blocks of the harvester are powered without cables.")
                .defineInRange("radius", 4, 0, 16);
        HARVESTER_MAX_OUTPUT_PER_TICK = builder
                .comment("Most FE the harvester gives per tick, all machines together.")
                .defineInRange("maxOutputPerTick", 200, 1, 1_000_000);
        SHARD_TOTAL_ENERGY = builder
                .comment("Total FE a new Star Shard gives before it dies. The harvester only burns what machines take.",
                        "Default: about 6 game days of the collector and the distributor of the wreck bay running without a break.")
                .defineInRange("shardTotalEnergy", 5_600_000, 1000, 2_000_000_000);
        builder.pop();

        SPEC = builder.build();
    }

    /** {@code suitConsumptionPercent}, or its default while the server config is not loaded (client before joining). */
    public static int suitConsumptionPercent() {
        return SPEC.isLoaded() ? SUIT_CONSUMPTION_PERCENT.get() : 50;
    }

    /** Capacity of a small or large oxygen tank, or its default while the server config is not loaded (client before joining). */
    public static int tankUnits(boolean large) {
        if (!SPEC.isLoaded()) {
            return large ? 1500 : 500;
        }
        return (large ? TANK_LARGE_UNITS : TANK_SMALL_UNITS).get();
    }

    private OxygenConfig() {
    }
}
