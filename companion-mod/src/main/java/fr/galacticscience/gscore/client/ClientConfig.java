package fr.galacticscience.gscore.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config (file {@code gscore-client.toml}). Never loaded by a dedicated server. */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue TITLE_SCREEN_BUTTONS;
    public static final ModConfigSpec.BooleanValue BLOCK_ANIMATIONS;
    public static final ModConfigSpec.BooleanValue INTRO_CINEMATIC;
    public static final ModConfigSpec.BooleanValue INTRO_SHIP_MODEL;
    public static final ModConfigSpec.BooleanValue VESTA_VOICE;
    public static final ModConfigSpec.BooleanValue VESTA_SUBTITLES;
    public static final ModConfigSpec.ConfigValue<String> VESTA_LANGUAGE;
    public static final ModConfigSpec.BooleanValue ALARM_SOUND;
    public static final ModConfigSpec.BooleanValue ALARM_VIGNETTE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Intro.").push("intro");
        INTRO_CINEMATIC = builder
                .comment("The crash cinematic (the Meridian crossing the sky and hitting the ground) when you arrive on a new world.",
                        "False: you wake up in the wreck right away. The cinematic can be skipped with the Skip intro key (default Space).")
                .define("cinematic", true);
        INTRO_SHIP_MODEL = builder
                .comment("Draw the hull of the Meridian inside its fireball during the crash cinematic.",
                        "False (default): only the fireball and its trail of smoke cross the sky, as a ship burning up on re-entry looks from afar.")
                .define("shipModel", false);
        builder.pop();
        builder.comment("VESTA, the voice of the ship.").push("vesta");
        VESTA_VOICE = builder
                .comment("VESTA speaks her lines. False: subtitles only (if on). The volume follows the Voice slider of the sound options.")
                .define("voice", true);
        VESTA_SUBTITLES = builder
                .comment("Show what VESTA and the crash voices say, as a small line just above the health and food bars.",
                        "Also in Options, Music and Sounds, Voice subtitles.")
                .define("subtitles", false);
        VESTA_LANGUAGE = builder
                .comment("Language of her voice: auto (French when the game is in French, English otherwise), fr or en.")
                .define("language", "auto", value -> value instanceof String text && (text.equals("auto") || text.equals("fr") || text.equals("en")));
        builder.pop();
        builder.comment("Lack of air.").push("alarm");
        ALARM_SOUND = builder
                .comment("A soft alarm, in a slow loop, while the breath reserve is under half or the suit is nearly empty.")
                .define("sound", true);
        ALARM_VIGNETTE = builder
                .comment("A red light that pulses on the edges of the screen at the same time.")
                .define("vignette", true);
        builder.pop();

        builder.comment("Title screen.").push("titleScreen");
        TITLE_SCREEN_BUTTONS = builder
                .comment("Adventure labels (Start the adventure, Join a colony), the Website button and Realms as a small icon.",
                        "False: the title screen keeps the vanilla buttons and labels. The logo, the panorama and the button",
                        "textures come from the resource pack layer and are not affected by this switch.")
                .define("customButtons", true);
        builder.pop();
        builder.comment("Blocks.").push("blocks");
        BLOCK_ANIMATIONS = builder
                .comment("Moving parts drawn by a renderer: the fan of the Oxygen Collector and the crystal of the Genesis Core.",
                        "False: they stay at rest (nothing disappears). The animated textures (scrolling screens, pulsing",
                        "crystals) are part of the resource pack and are not affected by this switch.")
                .define("blockAnimations", true);
        builder.pop();
        SPEC = builder.build();
    }

    private ClientConfig() {
    }
}
