package fr.galacticscience.gscore.boss;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config of the Crater Guardian, in its own file ({@code gscore-boss-server.toml}).
 * Values are only readable on a running server: never read them from client code.
 */
public final class GuardianConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue MIN_STAGE;
    public static final ModConfigSpec.IntValue WARNING_SECONDS;
    public static final ModConfigSpec.IntValue ARENA_FREE_RADIUS;
    public static final ModConfigSpec.IntValue LEASH_RADIUS;

    public static final ModConfigSpec.DoubleValue HEALTH;
    public static final ModConfigSpec.DoubleValue ARMOR;
    public static final ModConfigSpec.DoubleValue EXTRA_PLAYER_HEALTH;
    public static final ModConfigSpec.DoubleValue SHELL_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue REGEN_PER_SECOND;

    public static final ModConfigSpec.DoubleValue MELEE_DAMAGE;
    public static final ModConfigSpec.DoubleValue SLAM_DAMAGE;
    public static final ModConfigSpec.DoubleValue THROW_DAMAGE;
    public static final ModConfigSpec.DoubleValue LIGHTNING_DAMAGE;
    public static final ModConfigSpec.DoubleValue CHARGE_DAMAGE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("The Crater Guardian, first boss of the pack, summoned with a Crater Beacon.").push("crater_guardian");
        MIN_STAGE = builder
                .comment("Planet stage needed to use a Crater Beacon.")
                .defineInRange("minStage", 3, 1, 6);
        WARNING_SECONDS = builder
                .comment("Seconds between the click on the beacon and the arrival of the Guardian.")
                .defineInRange("warningSeconds", 5, 1, 60);
        ARENA_FREE_RADIUS = builder
                .comment("Radius, in blocks, of the arena that must be free of obstacles (5 blocks high) around the beacon.")
                .defineInRange("arenaRadius", 12, 6, 32);
        LEASH_RADIUS = builder
                .comment("The Guardian never goes further than this from the beacon: it walks back, then teleports back.")
                .defineInRange("leashRadius", 24, 8, 64);

        HEALTH = builder
                .comment("Health of the Guardian for one player (400 is 200 hearts).")
                .defineInRange("health", 400.0, 20.0, 100_000.0);
        ARMOR = builder
                .comment("Armor points of the Guardian.")
                .defineInRange("armor", 12.0, 0.0, 30.0);
        EXTRA_PLAYER_HEALTH = builder
                .comment("Health gained for every player in the arena beyond the first, as a fraction of the base health.",
                        "0.5 means +50 % per extra player. It is applied at the summoning and again if more players join the fight.")
                .defineInRange("extraPlayerHealth", 0.5, 0.0, 5.0);
        SHELL_DAMAGE_MULTIPLIER = builder
                .comment("Phase 1: share of the damage the Guardian takes while its four pillars stand.",
                        "Every broken pillar removes a quarter of the shell.")
                .defineInRange("shellDamageMultiplier", 0.2, 0.0, 1.0);
        REGEN_PER_SECOND = builder
                .comment("Phase 3: health the Guardian regains every second while it touches regolith.")
                .defineInRange("regenPerSecond", 1.0, 0.0, 100.0);

        MELEE_DAMAGE = builder.comment("Damage of a plain hit.")
                .defineInRange("meleeDamage", 12.0, 0.0, 1000.0);
        SLAM_DAMAGE = builder.comment("Damage of the ground slam (phase 1 and later).")
                .defineInRange("slamDamage", 16.0, 0.0, 1000.0);
        THROW_DAMAGE = builder.comment("Damage of a regolith boulder.")
                .defineInRange("throwDamage", 9.0, 0.0, 1000.0);
        LIGHTNING_DAMAGE = builder.comment("Damage of a bolt of the local storm (phase 2 and later).")
                .defineInRange("lightningDamage", 14.0, 0.0, 1000.0);
        CHARGE_DAMAGE = builder.comment("Damage of the enraged charge (phase 3).")
                .defineInRange("chargeDamage", 20.0, 0.0, 1000.0);
        builder.pop();

        SPEC = builder.build();
    }

    private GuardianConfig() {
    }
}
