package fr.galacticscience.gscore.archive;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config of the Architects' Archives (ruins, Decoder, research), in its own file
 * ({@code gscore-archives-server.toml}). Values are only readable on a running server: never read them from client code.
 */
public final class ArchiveConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue GUARDS_MIN;
    public static final ModConfigSpec.IntValue GUARDS_MAX;
    public static final ModConfigSpec.DoubleValue GUARD_HEALTH;
    public static final ModConfigSpec.IntValue GUARDS_AROUND_LIMIT;
    public static final ModConfigSpec.BooleanValue GUARDS_CRUMBLE_ON_SOLVE;

    public static final ModConfigSpec.IntValue DECODER_ENERGY_CAPACITY;
    public static final ModConfigSpec.IntValue DECODER_MAX_RECEIVE;

    public static final ModConfigSpec.BooleanValue SHARE_RESEARCH_IN_TEAM;
    public static final ModConfigSpec.BooleanValue CRAFT_LOCK;

    /** Defaults, also used when a value is asked for before the config is loaded (client side tooltips). */
    public static final int DEFAULT_DECODER_CAPACITY = 100_000;
    public static final int DEFAULT_DECODER_RECEIVE = 5_000;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("The ruins of the Architects: a trial with four glyphs, stone Echoes and a vault.").push("ruins");
        GUARDS_MIN = builder
                .comment("Fewest Stone Echoes (guardians) that wake after a wrong glyph.")
                .defineInRange("guardsMin", 2, 1, 16);
        GUARDS_MAX = builder
                .comment("Most Stone Echoes that wake after a wrong glyph. Never below guardsMin.")
                .defineInRange("guardsMax", 4, 1, 16);
        GUARD_HEALTH = builder
                .comment("Health of a Stone Echo (a husk, which has 20 by default).")
                .defineInRange("guardHealth", 40.0, 1.0, 1000.0);
        GUARDS_AROUND_LIMIT = builder
                .comment("No new Echo wakes while this many are alive within 24 blocks of the ruin: repeated mistakes do not flood it.")
                .defineInRange("guardsAroundLimit", 8, 1, 64);
        GUARDS_CRUMBLE_ON_SOLVE = builder
                .comment("Solving the trial turns the Echoes still standing in the ruin to dust.")
                .define("guardsCrumbleOnSolve", true);
        builder.pop();

        builder.comment("The Decoder, which turns Architect fragments into research.").push("decoder");
        DECODER_ENERGY_CAPACITY = builder
                .comment("FE the Decoder can store. Raise it if a decoding file asks for more.")
                .defineInRange("energyCapacity", DEFAULT_DECODER_CAPACITY, 1_000, 100_000_000);
        DECODER_MAX_RECEIVE = builder
                .comment("FE per tick the Decoder accepts from cables and pipes.")
                .defineInRange("maxReceive", DEFAULT_DECODER_RECEIVE, 1, 10_000_000);
        builder.pop();

        builder.comment("Research: what the Decoder grants and what recipes wait for.").push("research");
        SHARE_RESEARCH_IN_TEAM = builder
                .comment("With FTB Teams installed, a research learned by a player is known by the whole team (the team of the",
                        "player at that moment). Without FTB Teams, or with false here, research is per player.")
                .define("shareInTeam", true);
        CRAFT_LOCK = builder
                .comment("Items in a tag <namespace>:requires_research/<path> cannot be crafted in a crafting grid (crafting table,",
                        "inventory grid, and any menu using the vanilla crafting result slot) until the player knows that research.",
                        "False turns the lock off completely.")
                .define("craftLock", true);
        builder.pop();

        SPEC = builder.build();
    }

    /** Config value that never throws when the config is not loaded yet. */
    public static int safe(ModConfigSpec.IntValue value, int fallback) {
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return fallback;
        }
    }

    private ArchiveConfig() {
    }
}
