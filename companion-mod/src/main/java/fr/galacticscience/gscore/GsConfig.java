package fr.galacticscience.gscore;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config: every planet stage effect can be switched off on its own. */
public final class GsConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue NO_RAIN_BEFORE_HYDROSPHERE;
    public static final ModConfigSpec.BooleanValue BUCKET_EVAPORATION;
    public static final ModConfigSpec.BooleanValue NO_ANIMALS_BEFORE_BIOSPHERE;
    public static final ModConfigSpec.BooleanValue SOLAR_STORMS;
    public static final ModConfigSpec.IntValue SOLAR_STORM_AVERAGE_INTERVAL_MINUTES;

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

        SPEC = builder.build();
    }

    private GsConfig() {
    }
}
