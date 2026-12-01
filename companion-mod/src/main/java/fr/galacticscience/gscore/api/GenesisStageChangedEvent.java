package fr.galacticscience.gscore.api;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.Event;

/** Posted on {@code NeoForge.EVENT_BUS} after the planet stage changed. Not cancellable. */
public class GenesisStageChangedEvent extends Event {
    private final MinecraftServer server;
    private final int oldStage;
    private final int newStage;

    public GenesisStageChangedEvent(MinecraftServer server, int oldStage, int newStage) {
        this.server = server;
        this.oldStage = oldStage;
        this.newStage = newStage;
    }

    public MinecraftServer getServer() {
        return server;
    }

    public int getOldStage() {
        return oldStage;
    }

    public int getNewStage() {
        return newStage;
    }
}
