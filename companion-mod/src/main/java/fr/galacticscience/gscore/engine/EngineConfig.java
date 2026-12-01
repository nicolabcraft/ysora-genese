package fr.galacticscience.gscore.engine;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config of the Stellar Engine, in its own file ({@code gscore-engine-server.toml}). Every effect of a
 * ring can be switched off on its own. Values are only readable on a running server.
 */
public final class EngineConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue MIN_STAGE;

    public static final ModConfigSpec.BooleanValue PYLON_RANGE;
    public static final ModConfigSpec.DoubleValue PYLON_RANGE_MULTIPLIER;

    public static final ModConfigSpec.BooleanValue PYLON_BOOST;
    public static final ModConfigSpec.DoubleValue PYLON_SPEED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue PYLON_COST_MULTIPLIER;

    public static final ModConfigSpec.BooleanValue STELLAR_DAWN;
    public static final ModConfigSpec.DoubleValue DAY_LENGTH_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue DAWN_CROPS;
    public static final ModConfigSpec.DoubleValue CROP_GROWTH_BONUS;
    public static final ModConfigSpec.IntValue CROP_RADIUS_CHUNKS;

    public static final ModConfigSpec.BooleanValue ENERGY_OUTPUT;
    public static final ModConfigSpec.IntValue ENERGY_PER_TICK;

    public static final ModConfigSpec.BooleanValue RIFT;
    public static final ModConfigSpec.BooleanValue RIFT_TELEPORT_ENTITIES;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("The Stellar Engine. Rings are activated one after the other, with the requirements of the",
                "datapack folder gscore/stellar_ring. Each effect below needs its ring and can be switched off.")
                .push("engine");
        MIN_STAGE = builder
                .comment("Planet stage from which the engine can be placed and works. Below it, an engine already",
                        "standing sleeps and none of its effects apply.")
                .defineInRange("minStage", 6, 1, 6);
        builder.pop();

        builder.comment("Ring 1: the pylons reach further.").push("ring1");
        PYLON_RANGE = builder.comment("Apply the effect of ring 1.").define("enabled", true);
        PYLON_RANGE_MULTIPLIER = builder
                .comment("Factor on the maximum radius of every terraforming pylon.")
                .defineInRange("pylonRadiusMultiplier", 1.5, 1.0, 4.0);
        builder.pop();

        builder.comment("Ring 2: the pylons work faster and cheaper.").push("ring2");
        PYLON_BOOST = builder.comment("Apply the effect of ring 2.").define("enabled", true);
        PYLON_SPEED_MULTIPLIER = builder
                .comment("Factor on the number of operations of a pylon per second (2.0: twice as many).")
                .defineInRange("pylonSpeedMultiplier", 2.0, 1.0, 8.0);
        PYLON_COST_MULTIPLIER = builder
                .comment("Factor on the FE a pylon uses per operation (0.5: half).")
                .defineInRange("pylonEnergyCostMultiplier", 0.5, 0.0, 1.0);
        builder.pop();

        builder.comment("Ring 3: the stellar dawn.").push("ring3");
        STELLAR_DAWN = builder
                .comment("Apply the longer day of ring 3 (the overworld only).")
                .define("enabled", true);
        DAY_LENGTH_MULTIPLIER = builder
                .comment("How many times slower the day cycle advances while it is day (2.0: the day lasts twice as long).")
                .defineInRange("dayLengthMultiplier", 2.0, 1.0, 10.0);
        DAWN_CROPS = builder
                .comment("Crops (block tag minecraft:crops) grow faster in the terraformed biomes near players and in forceloaded chunks.")
                .define("fasterCrops", true);
        CROP_GROWTH_BONUS = builder
                .comment("Extra random ticks for those crops, as a share of the vanilla rate (1.0: they grow twice as fast).")
                .defineInRange("cropGrowthBonus", 1.0, 0.0, 10.0);
        CROP_RADIUS_CHUNKS = builder
                .comment("Chunks around each player where crops get the bonus.")
                .defineInRange("cropRadiusChunks", 4, 1, 8);
        builder.pop();

        builder.comment("Ring 4: the engine gives power.").push("ring4");
        ENERGY_OUTPUT = builder.comment("Apply the effect of ring 4.").define("enabled", true);
        ENERGY_PER_TICK = builder
                .comment("FE produced every tick and offered to every block around the engine core (pipes and cables can",
                        "also take it). The buffer holds 20 ticks of production.")
                .defineInRange("energyPerTick", 100_000, 0, 100_000_000);
        builder.pop();

        builder.comment("Ring 5: the Rift towards the dimension gscore:silence.").push("ring5");
        RIFT = builder
                .comment("Open the Rift above the core when ring 5 is active. Without it, the Silence stays out of reach.")
                .define("enabled", true);
        RIFT_TELEPORT_ENTITIES = builder
                .comment("Let mobs and items go through a Rift. Players always can.")
                .define("teleportEntities", false);
        builder.pop();

        SPEC = builder.build();
    }

    private EngineConfig() {
    }
}
