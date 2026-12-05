package fr.galacticscience.gscore;

import java.util.List;

import fr.galacticscience.gscore.engine.StellarEngine;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config: every planet stage effect can be switched off on its own, the pylons are tunable. */
public final class GsConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue NO_RAIN_BEFORE_HYDROSPHERE;
    public static final ModConfigSpec.BooleanValue BUCKET_EVAPORATION;
    public static final ModConfigSpec.BooleanValue NO_ANIMALS_BEFORE_BIOSPHERE;
    public static final ModConfigSpec.BooleanValue SOLAR_STORMS;
    public static final ModConfigSpec.IntValue SOLAR_STORM_AVERAGE_INTERVAL_MINUTES;

    public static final ModConfigSpec.IntValue PYLON_ENERGY_CAPACITY;
    public static final ModConfigSpec.IntValue PYLON_ENERGY_PER_OPERATION;
    public static final ModConfigSpec.IntValue PYLON_OPERATION_INTERVAL_TICKS;
    public static final ModConfigSpec.IntValue PYLON_OPERATIONS_PER_RADIUS;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> PYLON_MAX_RADIUS_PER_STAGE;
    public static final ModConfigSpec.DoubleValue FOREST_PROMOTION_CHANCE;

    public static final ModConfigSpec.BooleanValue WRECK_ENABLED;
    public static final ModConfigSpec.BooleanValue INTRO_ENABLED;

    public static final ModConfigSpec.IntValue SPAWN_SAFE_RADIUS;
    public static final ModConfigSpec.IntValue SPAWN_VILLAGE_DISTANCE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Planet stage effects. They only apply to the overworld.").push("effects");
        NO_RAIN_BEFORE_HYDROSPHERE = builder
                .comment("Stage below 2: rain and thunder are forced to clear weather.")
                .define("noRainBeforeHydrosphere", true);
        BUCKET_EVAPORATION = builder
                .comment("Stage below 2: a water bucket emptied by a player evaporates, as in the Nether.")
                .define("bucketEvaporation", true);
        NO_ANIMALS_BEFORE_BIOSPHERE = builder
                .comment("Stage below 3: no natural spawn of the entities in the tag gscore:needs_biosphere.")
                .define("noAnimalsBeforeBiosphere", true);
        SOLAR_STORMS = builder
                .comment("Stage below 4: random solar storms (announced to players, see GenesisApi.isSolarStorm).")
                .define("solarStorms", true);
        SOLAR_STORM_AVERAGE_INTERVAL_MINUTES = builder
                .comment("Average time between two solar storms, in minutes of server time. A storm lasts 2 to 5 minutes.")
                .defineInRange("solarStormAverageIntervalMinutes", 30, 1, 1440);
        builder.pop();

        builder.comment("Terraforming pylons. A pylon only works from stage 1.").push("pylon");
        PYLON_ENERGY_CAPACITY = builder
                .comment("Size of the FE buffer of a pylon.")
                .defineInRange("energyCapacity", 50_000, 1, 1_000_000_000);
        PYLON_ENERGY_PER_OPERATION = builder
                .comment("FE used by an operation that changes something. 0 makes the pylons free.")
                .defineInRange("energyPerOperation", 100, 0, 1_000_000);
        PYLON_OPERATION_INTERVAL_TICKS = builder
                .comment("Ticks between two operations. An operation terraforms one random column inside the radius.")
                .defineInRange("operationIntervalTicks", 20, 1, 1200);
        PYLON_OPERATIONS_PER_RADIUS = builder
                .comment("Operations needed to grow the radius of a pylon by one block, until the maximum of the stage.")
                .defineInRange("operationsPerRadius", 10, 1, 100_000);
        PYLON_MAX_RADIUS_PER_STAGE = builder
                .comment("Maximum radius of a pylon, in blocks, for the stages 1 to 6 in this order.")
                .defineList("maxRadiusPerStage", List.of(16, 24, 32, 48, 64, 96), () -> 16,
                        radius -> radius instanceof Integer value && value >= 1 && value <= 256);
        FOREST_PROMOTION_CHANCE = builder
                .comment("From stage 3, chance that a meadow column visited again by a pylon turns into forest.")
                .defineInRange("forestPromotionChance", 0.25, 0.0, 1.0);
        builder.pop();

        builder.comment("The wreck of the Meridian at the spawn point of a brand new world.").push("wreck");
        WRECK_ENABLED = builder
                .comment("Build the wreck (crater, hull, loot barrels) and set the world spawn inside it when a new world",
                        "is created. It is built once and never again. The command /gscore wreck place works either way.")
                .define("enabled", true);
        INTRO_ENABLED = builder
                .comment("A player who joins for the first time wakes up inside the wreck, already wearing the Ad Astra space suit",
                        "with its tank full, and VESTA tells the story (the crash cinematic itself is a client setting).",
                        "False: new players spawn at the world spawn point like in any world. The commands /gscore intro still work.")
                .define("introEnabled", true);
        builder.pop();

        builder.comment("Structures around the point where players start.").push("spawnZone");
        SPAWN_SAFE_RADIUS = builder
                .comment("Radius in blocks of the zone around the world spawn, the wreck and the emergency dome where no structure is",
                        "generated except the ones in the tag ysora:allowed_near_spawn (shelters, colonies, quiet vanilla ruins).",
                        "It covers every structure of every mod (dungeons, bosses, vaults, fortresses). 256 blocks = 16 chunks:",
                        "more than the chunks loaded when a world is created (about 176 blocks) and than the simulation distance.",
                        "The test is made on the chunk where the structure starts, a very large structure that starts outside can still reach in.",
                        "Only applies to chunks generated from now on, a world already explored keeps its structures. 0 turns the zone off.",
                        "/place structure is never blocked.")
                .defineInRange("radius", 256, 0, 2048);
        SPAWN_VILLAGE_DISTANCE = builder
                .comment("Villages (vanilla and mods, the tag ysora:villages_near_spawn) may start inside the zone, but not closer than this",
                        "many blocks to the world spawn, the wreck, the impact point or the emergency dome, so that none is stuck to the",
                        "landing site. Same test as the radius (the chunk where the village starts). 0 lets villages start anywhere.",
                        "Has no effect when the radius is 0. Only applies to chunks generated from now on.")
                .defineInRange("villageMinDistance", 50, 0, 2048);
        builder.pop();

        SPEC = builder.build();
    }

    /**
     * Largest radius a pylon may reach at this stage, 0 while pylons are asleep (below stage 1). Ring 1 of the
     * Stellar Engine widens it.
     */
    public static int pylonMaxRadius(int stage) {
        return StellarEngine.pylonRadius(pylonBaseMaxRadius(stage));
    }

    /** The configured maximum radius at this stage, without the Stellar Engine. */
    public static int pylonBaseMaxRadius(int stage) {
        List<? extends Integer> radii = PYLON_MAX_RADIUS_PER_STAGE.get();
        if (stage < 1 || radii.isEmpty()) {
            return 0;
        }
        return radii.get(Math.min(stage, radii.size()) - 1);
    }

    private GsConfig() {
    }
}
