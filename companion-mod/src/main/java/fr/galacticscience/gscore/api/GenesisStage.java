package fr.galacticscience.gscore.api;

import java.util.List;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Names and bounds of the planet terraformation stages. */
public final class GenesisStage {
    public static final int MIN = 0;
    public static final int MAX = 6;

    private static final List<String> IDS = List.of(
            "monde_mort", "atmosphere", "hydrosphere", "biosphere", "magnetosphere", "eveil", "synthese");

    public static boolean isValid(int stage) {
        return stage >= MIN && stage <= MAX;
    }

    /** Stable machine id of a stage, for example {@code hydrosphere} for stage 2. */
    public static String id(int stage) {
        return IDS.get(stage);
    }

    public static Component displayName(int stage) {
        return Component.translatable("gscore.stage." + id(stage));
    }

    /** Advancement granted when the stage is reached. Stage 0 maps to the root advancement. */
    public static ResourceLocation advancementId(int stage) {
        String path = stage == 0 ? "genesis/root" : "genesis/stage_" + stage;
        return ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, path);
    }

    private GenesisStage() {
    }
}
