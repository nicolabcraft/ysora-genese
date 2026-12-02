package fr.galacticscience.gscore.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config (file {@code gscore-client.toml}). Never loaded by a dedicated server. */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue TITLE_SCREEN_BUTTONS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Title screen.").push("titleScreen");
        TITLE_SCREEN_BUTTONS = builder
                .comment("Adventure labels (Start the adventure, Join a colony), the Website button and Realms as a small icon.",
                        "False: the title screen keeps the vanilla buttons and labels. The logo, the panorama and the button",
                        "textures come from the resource pack layer and are not affected by this switch.")
                .define("customButtons", true);
        builder.pop();
        SPEC = builder.build();
    }

    private ClientConfig() {
    }
}
