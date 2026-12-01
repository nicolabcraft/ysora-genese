package fr.galacticscience.gscore.api;

import fr.galacticscience.gscore.state.PlanetState;
import fr.galacticscience.gscore.state.StageAdvancements;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;

/** Public entry point to read and change the terraformation stage of the planet. */
public final class GenesisApi {
    /** Mirror of the stage for threads that must not touch the saved data (chunk generation). */
    private static volatile int stageMirror;

    /** Current stage, from 0 to 6. Server thread only. */
    public static int getStage(MinecraftServer server) {
        return PlanetState.get(server).getStage();
    }

    /**
     * Sets the stage, announces it to every player, grants the stage advancements (and takes back
     * the ones above the new stage when it goes down) and posts a {@link GenesisStageChangedEvent}. Does nothing if the stage does not change.
     *
     * @throws IllegalArgumentException if the stage is not between 0 and 6
     */
    public static void setStage(MinecraftServer server, int stage) {
        if (!GenesisStage.isValid(stage)) {
            throw new IllegalArgumentException("Genesis stage must be between " + GenesisStage.MIN + " and "
                    + GenesisStage.MAX + ", got " + stage);
        }
        PlanetState state = PlanetState.get(server);
        int previous = state.getStage();
        if (previous == stage) {
            return;
        }
        state.setStage(stage);
        stageMirror = stage;
        server.getPlayerList().broadcastSystemMessage(
                Component.translatable("message.gscore.stage_changed", stage, GenesisStage.displayName(stage))
                        .withStyle(ChatFormatting.AQUA),
                false);
        StageAdvancements.syncAll(server, stage);
        NeoForge.EVENT_BUS.post(new GenesisStageChangedEvent(server, previous, stage));
    }

    /** True while a solar storm is running. Always false from stage 4. Server thread only. */
    public static boolean isSolarStorm(MinecraftServer server) {
        return PlanetState.get(server).isSolarStorm();
    }

    /** Current stage from any thread. Only valid while a server is running. */
    public static int getStageUnsafe() {
        return stageMirror;
    }

    /** Called when a server loads its planet state. */
    public static void syncMirror(MinecraftServer server) {
        stageMirror = getStage(server);
    }

    private GenesisApi() {
    }
}
