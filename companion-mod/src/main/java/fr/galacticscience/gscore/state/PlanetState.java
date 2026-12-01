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

    private static final Factory<PlanetState> FACTORY = new Factory<>(PlanetState::new, PlanetState::load, null);

    private int stage;
    private int solarStormTicks;
    @Nullable
    private GlobalPos corePos;
    private boolean wreckDone;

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
}
