package fr.galacticscience.gscore.gate;

import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config of the Gates of the Architects, in its own file ({@code gscore-gate-server.toml}).
 * Values are only readable on a running server: never read them from client code.
 */
public final class GateConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue MIN_STAGE;
    public static final ModConfigSpec.IntValue NETHER_MIN_STAGE;
    public static final ModConfigSpec.IntValue ENERGY_PER_ACTIVATION;
    public static final ModConfigSpec.ConfigValue<String> KEY_ITEM;
    public static final ModConfigSpec.IntValue OPEN_SECONDS;
    public static final ModConfigSpec.BooleanValue TELEPORT_ENTITIES;
    public static final ModConfigSpec.IntValue RETURN_GATE_SEARCH_RADIUS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Gates of the Architects. Attunement items are the item tags gscore:gate_attunement/<destination>.")
                .push("gate");
        MIN_STAGE = builder
                .comment("Planet stage needed to open a gate to the Void (the_end) or to Sylve (twilight_forest).")
                .defineInRange("minStage", 5, 1, 6);
        NETHER_MIN_STAGE = builder
                .comment("Planet stage needed to open a gate to the Mantle (the_nether).")
                .defineInRange("netherMinStage", 3, 1, 6);
        ENERGY_PER_ACTIVATION = builder
                .comment("FE the controller must hold, and uses up, to open a gate. 0 makes opening free.")
                .defineInRange("energyPerActivation", 1_000_000, 0, 2_000_000_000);
        KEY_ITEM = builder
                .comment("Item id of a key (for example galactic:gate_key) taken from the inventory of the player who",
                        "opens a gate. Empty means no key. An id that matches no item keeps the gates shut.")
                .define("keyItem", "", value -> value instanceof String text
                        && (text.isEmpty() || ResourceLocation.tryParse(text) != null));
        OPEN_SECONDS = builder
                .comment("How long a gate stays open, in seconds. 0 keeps it open until it is switched off (sneak + empty",
                        "hand on the controller) or the frame is broken. Return gates never close.")
                .defineInRange("openSeconds", 60, 0, 86_400);
        TELEPORT_ENTITIES = builder
                .comment("Let mobs and items go through a gate. Players always can.")
                .define("teleportEntities", false);
        RETURN_GATE_SEARCH_RADIUS = builder
                .comment("An arrival builds a return gate only if there is none within this many blocks.")
                .defineInRange("returnGateSearchRadius", 64, 8, 128);
        builder.pop();

        SPEC = builder.build();
    }

    /** The key item, empty if no key is required. Throws nothing: an unknown id is reported by {@link #isKeyUnknown}. */
    public static Optional<Item> keyItem() {
        String id = KEY_ITEM.get();
        if (id.isEmpty()) {
            return Optional.empty();
        }
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(location);
    }

    /** True if a key is configured but no such item exists. */
    public static boolean isKeyUnknown() {
        return !KEY_ITEM.get().isEmpty() && keyItem().isEmpty();
    }

    private GateConfig() {
    }
}
