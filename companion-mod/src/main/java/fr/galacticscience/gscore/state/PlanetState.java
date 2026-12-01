package fr.galacticscience.gscore.state;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.api.GenesisStage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;

/** Planet wide persistent state, stored with the overworld data. */
public final class PlanetState extends SavedData {
    private static final String DATA_NAME = "gscore_planet";
    private static final String STAGE_KEY = "stage";
    private static final String STORM_KEY = "solar_storm_ticks";
    private static final String CORE_DIMENSION_KEY = "core_dimension";
    private static final String CORE_POS_KEY = "core_pos";
    private static final String WRECK_DONE_KEY = "wreck_done";
    private static final String ENGINE_DIMENSION_KEY = "engine_dimension";
    private static final String ENGINE_POS_KEY = "engine_pos";
    private static final String ENGINE_RINGS_KEY = "engine_rings";
    private static final String SILENCE_BUILT_KEY = "silence_built";

    /** Number of rings of the Stellar Engine (kept here so that the state does not depend on the engine package). */
    public static final int ENGINE_RING_MAX = 5;

    private static final Factory<PlanetState> FACTORY = new Factory<>(PlanetState::new, PlanetState::load, null);

    private int stage;
    private int solarStormTicks;
    @Nullable
    private GlobalPos corePos;
    private boolean wreckDone;
    @Nullable
    private GlobalPos enginePos;
    private int engineRings;
    private boolean silenceBuilt;

    public static PlanetState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private static PlanetState load(CompoundTag tag, HolderLookup.Provider registries) {
        PlanetState state = new PlanetState();
        state.stage = Mth.clamp(tag.getInt(STAGE_KEY), GenesisStage.MIN, GenesisStage.MAX);
        state.solarStormTicks = Math.max(0, tag.getInt(STORM_KEY));
        state.wreckDone = tag.getBoolean(WRECK_DONE_KEY);
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString(CORE_DIMENSION_KEY));
        if (dimension != null && tag.contains(CORE_POS_KEY)) {
            state.corePos = GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension),
                    BlockPos.of(tag.getLong(CORE_POS_KEY)));
        }
        state.engineRings = Mth.clamp(tag.getInt(ENGINE_RINGS_KEY), 0, ENGINE_RING_MAX);
        state.silenceBuilt = tag.getBoolean(SILENCE_BUILT_KEY);
        ResourceLocation engineDimension = ResourceLocation.tryParse(tag.getString(ENGINE_DIMENSION_KEY));
        if (engineDimension != null && tag.contains(ENGINE_POS_KEY)) {
            state.enginePos = GlobalPos.of(ResourceKey.create(Registries.DIMENSION, engineDimension),
                    BlockPos.of(tag.getLong(ENGINE_POS_KEY)));
        }
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(STAGE_KEY, stage);
        tag.putInt(STORM_KEY, solarStormTicks);
        tag.putBoolean(WRECK_DONE_KEY, wreckDone);
        if (corePos != null) {
            tag.putString(CORE_DIMENSION_KEY, corePos.dimension().location().toString());
            tag.putLong(CORE_POS_KEY, corePos.pos().asLong());
        }
        tag.putInt(ENGINE_RINGS_KEY, engineRings);
        tag.putBoolean(SILENCE_BUILT_KEY, silenceBuilt);
        if (enginePos != null) {
            tag.putString(ENGINE_DIMENSION_KEY, enginePos.dimension().location().toString());
            tag.putLong(ENGINE_POS_KEY, enginePos.pos().asLong());
        }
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

    /** Where the one Genesis Core of the planet stands, null while none is placed. */
    @Nullable
    public GlobalPos getCorePos() {
        return corePos;
    }

    public void setCorePos(@Nullable GlobalPos corePos) {
        this.corePos = corePos;
        setDirty();
    }

    /** True once the first creation of the world has been dealt with: the wreck is never built a second time. */
    public boolean isWreckDone() {
        return wreckDone;
    }

    public void setWreckDone(boolean wreckDone) {
        this.wreckDone = wreckDone;
        setDirty();
    }

    /** Where the one Stellar Engine of the planet stands, null while none is placed. */
    @Nullable
    public GlobalPos getEnginePos() {
        return enginePos;
    }

    public void setEnginePos(@Nullable GlobalPos enginePos) {
        this.enginePos = enginePos;
        setDirty();
    }

    /** Rings of the Stellar Engine that have been activated, from 0 to 5. They stay earned if the engine is broken. */
    public int getEngineRings() {
        return engineRings;
    }

    public void setEngineRings(int rings) {
        this.engineRings = Mth.clamp(rings, 0, ENGINE_RING_MAX);
        setDirty();
    }

    /** True once the arena of the Silence has been built: it is built a single time, at the first arrival. */
    public boolean isSilenceBuilt() {
        return silenceBuilt;
    }

    public void setSilenceBuilt(boolean silenceBuilt) {
        this.silenceBuilt = silenceBuilt;
        setDirty();
    }
}
