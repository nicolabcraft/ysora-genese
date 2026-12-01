package fr.galacticscience.gscore.silence;

import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config of the Heart of the Silence, in its own file ({@code gscore-silence-server.toml}).
 * Values are only readable on a running server: never read them from client code.
 */
public final class SilenceConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.ConfigValue<String> OFFERING_ITEM;
    public static final ModConfigSpec.IntValue RITUAL_SECONDS;
    public static final ModConfigSpec.IntValue ABANDON_SECONDS;

    public static final ModConfigSpec.DoubleValue HEALTH;
    public static final ModConfigSpec.DoubleValue EXTRA_PLAYER_HEALTH;
    public static final ModConfigSpec.DoubleValue LEVEL_BONUS;

    public static final ModConfigSpec.IntValue RELIGHT_SECONDS;
    public static final ModConfigSpec.IntValue SOLO_RELIGHT_SECONDS;
    public static final ModConfigSpec.IntValue LANTERN_HOLD_SECONDS;

    public static final ModConfigSpec.DoubleValue ORB_DAMAGE;
    public static final ModConfigSpec.DoubleValue PULL_DAMAGE;
    public static final ModConfigSpec.DoubleValue BEAM_DAMAGE;
    public static final ModConfigSpec.DoubleValue FRAGMENT_DAMAGE;

    public static final ModConfigSpec.IntValue COLLAPSE_INTERVAL_SECONDS;
    public static final ModConfigSpec.IntValue COLLAPSE_BANDS;
    public static final ModConfigSpec.DoubleValue VOID_FALL_DAMAGE;

    public static final ModConfigSpec.DoubleValue SHADOW_HEALTH;
    public static final ModConfigSpec.DoubleValue SHADOW_DAMAGE;
    public static final ModConfigSpec.IntValue SHADOW_RESPAWN_SECONDS;

    public static final ModConfigSpec.BooleanValue REKINDLED_STOPS_STORMS;
    public static final ModConfigSpec.DoubleValue REKINDLED_CROP_MULTIPLIER;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("The Heart of the Silence, final boss of the pack, summoned at the altar of the Silence.").push("silence_heart");
        OFFERING_ITEM = builder
                .comment("Item id the altar asks for (one is used up at every summoning, creative players keep it).",
                        "The pack sets galactic:synthesis_core. An id that matches no item leaves the altar silent.")
                .define("offeringItem", "minecraft:nether_star", value -> value instanceof String text && ResourceLocation.tryParse(text) != null);
        RITUAL_SECONDS = builder
                .comment("Seconds of the summoning scene between the offering and the arrival of the Heart.")
                .defineInRange("ritualSeconds", 10, 1, 120);
        ABANDON_SECONDS = builder
                .comment("Seconds without a living player in the arena after which the Heart vanishes, the arena is repaired",
                        "and the offering is lost.")
                .defineInRange("abandonSeconds", 60, 5, 3600);

        HEALTH = builder
                .comment("Health of the Heart for one player at level 0 (1500 is 750 hearts).")
                .defineInRange("health", 1500.0, 20.0, 1_000_000.0);
        EXTRA_PLAYER_HEALTH = builder
                .comment("Health gained for every player in the arena beyond the first, as a fraction of the base health.",
                        "0.6 means +60 % per extra player. It is applied at the summoning and again if more players join.")
                .defineInRange("extraPlayerHealth", 0.6, 0.0, 5.0);
        LEVEL_BONUS = builder
                .comment("After the end: every victory raises the level of the Silence by one, and the health and the damage",
                        "of the next fight by this fraction per level (0.25 means +25 % per level).")
                .defineInRange("levelBonus", 0.25, 0.0, 5.0);
        builder.pop();

        builder.comment("Phase 1, the eclipse: four lanterns to light.").push("phase1");
        RELIGHT_SECONDS = builder
                .comment("Seconds a player must stand in the circle of an extinguished lantern to light it.",
                        "Several players in the same circle do not go faster: they have to spread out.")
                .defineInRange("relightSeconds", 8, 1, 120);
        SOLO_RELIGHT_SECONDS = builder
                .comment("The same duration when a single player is in the arena.")
                .defineInRange("soloRelightSeconds", 4, 1, 120);
        LANTERN_HOLD_SECONDS = builder
                .comment("Seconds a lit lantern lasts before the Heart puts it out again, unless all four are lit at once.")
                .defineInRange("lanternHoldSeconds", 30, 5, 600);
        builder.pop();

        builder.comment("Damage of the attacks of the Heart at level 0 (the level of the Silence adds its bonus).").push("damage");
        ORB_DAMAGE = builder.comment("A shadow orb that reaches a player.")
                .defineInRange("orbDamage", 14.0, 0.0, 1000.0);
        PULL_DAMAGE = builder.comment("The burst that ends the gravity pull, around the Heart.")
                .defineInRange("pullDamage", 18.0, 0.0, 1000.0);
        BEAM_DAMAGE = builder.comment("A sweeping ray, for every hit (they do not stack faster than the invulnerability of a player).")
                .defineInRange("beamDamage", 12.0, 0.0, 1000.0);
        FRAGMENT_DAMAGE = builder.comment("A void fragment that lands on a player.")
                .defineInRange("fragmentDamage", 14.0, 0.0, 1000.0);
        builder.pop();

        builder.comment("Phase 3, the implosion: the edge of the arena collapses ring by ring.").push("phase3");
        COLLAPSE_INTERVAL_SECONDS = builder
                .comment("Seconds between two collapses of a ring of the platform (the ring flickers for 3 seconds before it goes).")
                .defineInRange("collapseIntervalSeconds", 12, 4, 120);
        COLLAPSE_BANDS = builder
                .comment("Number of rings that collapse in all, from the rim inwards, 3 blocks wide each (6 leaves a platform of radius 14).")
                .defineInRange("collapseBands", 6, 0, 8);
        VOID_FALL_DAMAGE = builder
                .comment("A player who falls into the void is sent back to the arrival point with this damage, and never dies of it.")
                .defineInRange("voidFallDamage", 10.0, 0.0, 1000.0);
        SHADOW_HEALTH = builder.comment("Health of a shadow, the weakened copy of a player (level 0).")
                .defineInRange("shadowHealth", 40.0, 1.0, 10_000.0);
        SHADOW_DAMAGE = builder.comment("Damage of a hit of a shadow (level 0).")
                .defineInRange("shadowDamage", 6.0, 0.0, 1000.0);
        SHADOW_RESPAWN_SECONDS = builder
                .comment("When both shadows are dead, two new ones come this many seconds later. 0 summons them only once.")
                .defineInRange("shadowRespawnSeconds", 30, 0, 600);
        builder.pop();

        builder.comment("What the victory changes in the world for good.").push("rekindled");
        REKINDLED_STOPS_STORMS = builder
                .comment("Once the star is rekindled the solar storms never come back, whatever the stage of the planet.")
                .define("stopSolarStorms", true);
        REKINDLED_CROP_MULTIPLIER = builder
                .comment("Once the star is rekindled the extra crop growth of ring 3 of the Stellar Engine is multiplied by this",
                        "(2.0: crops grow twice as fast as they did with the ring alone). 1.0 keeps the ring as it was.")
                .defineInRange("cropGrowthMultiplier", 2.0, 1.0, 10.0);
        builder.pop();

        SPEC = builder.build();
    }

    /** The item the altar asks for, empty if the configured id matches nothing. */
    public static Optional<Item> offering() {
        ResourceLocation id = ResourceLocation.tryParse(OFFERING_ITEM.get());
        return id == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(id);
    }

    /** 1 + the bonus of every level: the factor on the health and on the damage of a fight of this level. */
    public static double levelFactor(int level) {
        return 1.0 + LEVEL_BONUS.get() * Math.max(0, level);
    }

    private SilenceConfig() {
    }
}
