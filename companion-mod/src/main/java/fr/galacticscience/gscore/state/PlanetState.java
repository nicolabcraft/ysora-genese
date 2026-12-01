package fr.galacticscience.gscore.state;

import fr.galacticscience.gscore.api.GenesisStage;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;

/** Planet wide persistent state, stored with the overworld data. */
public final class PlanetState extends SavedData {
    private static final String DATA_NAME = "gscore_planet";
    private static final String STAGE_KEY = "stage";
    private static final String STORM_KEY = "solar_storm_ticks";

    private static final Factory<PlanetState> FACTORY = new Factory<>(PlanetState::new, PlanetState::load, null);

    private int stage;
    private int solarStormTicks;

    public static PlanetState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private static PlanetState load(CompoundTag tag, HolderLookup.Provider registries) {
        PlanetState state = new PlanetState();
        state.stage = Mth.clamp(tag.getInt(STAGE_KEY), GenesisStage.MIN, GenesisStage.MAX);
        state.solarStormTicks = Math.max(0, tag.getInt(STORM_KEY));
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(STAGE_KEY, stage);
        tag.putInt(STORM_KEY, solarStormTicks);
        return tag;
    }

    public int getStage() {
        return stage;
    }

    public void setStage(int stage) {
        this.stage = stage;
        setDirty();
    }

    public boolean isSolarStorm() {
        return solarStormTicks > 0;
    }

    public int getSolarStormTicks() {
        return solarStormTicks;
    }

    public void setSolarStormTicks(int ticks) {
        this.solarStormTicks = Math.max(0, ticks);
        setDirty();
    }
}
