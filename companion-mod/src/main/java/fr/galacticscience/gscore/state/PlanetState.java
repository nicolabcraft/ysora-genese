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
    private static final String WAKE_POS_KEY = "wreck_wake_pos";
    private static final String WAKE_YAW_KEY = "wreck_wake_yaw";
    private static final String CRASH_POS_KEY = "wreck_crash_pos";
    private static final String CRASH_HEADING_KEY = "wreck_crash_heading";
    private static final String DOME_POS_KEY = "wreck_dome_pos";
    private static final String ENGINE_DIMENSION_KEY = "engine_dimension";
    private static final String ENGINE_POS_KEY = "engine_pos";
    private static final String ENGINE_RINGS_KEY = "engine_rings";
    private static final String SILENCE_BUILT_KEY = "silence_built";
    private static final String STAR_REKINDLED_KEY = "star_rekindled";
    private static final String SILENCE_LEVEL_KEY = "silence_level";
    private static final String RITUAL_TICKS_KEY = "silence_ritual_ticks";
    private static final String FIGHT_ACTIVE_KEY = "silence_fight_active";

    /** Number of rings of the Stellar Engine (kept here so that the state does not depend on the engine package). */
    public static final int ENGINE_RING_MAX = 5;

    private static final Factory<PlanetState> FACTORY = new Factory<>(PlanetState::new, PlanetState::load, null);

    private int stage;
    private int solarStormTicks;
    @Nullable
    private GlobalPos corePos;
    private boolean wreckDone;
    @Nullable
    private BlockPos wakePos;
    private float wakeYaw;
    @Nullable
    private BlockPos crashPos;
    private float crashHeading;
    @Nullable
    private BlockPos domePos;
    @Nullable
    private GlobalPos enginePos;
    private int engineRings;
    private boolean silenceBuilt;
    private boolean starRekindled;
    private int silenceLevel;
    private int ritualTicks;
    private boolean fightActive;

    public static PlanetState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private static PlanetState load(CompoundTag tag, HolderLookup.Provider registries) {
        PlanetState state = new PlanetState();
        state.stage = Mth.clamp(tag.getInt(STAGE_KEY), GenesisStage.MIN, GenesisStage.MAX);
        state.solarStormTicks = Math.max(0, tag.getInt(STORM_KEY));
        state.wreckDone = tag.getBoolean(WRECK_DONE_KEY);
        if (tag.contains(WAKE_POS_KEY)) {
            state.wakePos = BlockPos.of(tag.getLong(WAKE_POS_KEY));
            state.wakeYaw = tag.getFloat(WAKE_YAW_KEY);
        }
        if (tag.contains(CRASH_POS_KEY)) {
            state.crashPos = BlockPos.of(tag.getLong(CRASH_POS_KEY));
            state.crashHeading = tag.getFloat(CRASH_HEADING_KEY);
        }
        if (tag.contains(DOME_POS_KEY)) {
            state.domePos = BlockPos.of(tag.getLong(DOME_POS_KEY));
        }
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString(CORE_DIMENSION_KEY));
        if (dimension != null && tag.contains(CORE_POS_KEY)) {
            state.corePos = GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension),
                    BlockPos.of(tag.getLong(CORE_POS_KEY)));
        }
        state.engineRings = Mth.clamp(tag.getInt(ENGINE_RINGS_KEY), 0, ENGINE_RING_MAX);
        state.silenceBuilt = tag.getBoolean(SILENCE_BUILT_KEY);
        state.starRekindled = tag.getBoolean(STAR_REKINDLED_KEY);
        state.silenceLevel = Math.max(0, tag.getInt(SILENCE_LEVEL_KEY));
        state.ritualTicks = Math.max(0, tag.getInt(RITUAL_TICKS_KEY));
        state.fightActive = tag.getBoolean(FIGHT_ACTIVE_KEY);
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
        if (wakePos != null) {
            tag.putLong(WAKE_POS_KEY, wakePos.asLong());
            tag.putFloat(WAKE_YAW_KEY, wakeYaw);
        }
        if (crashPos != null) {
            tag.putLong(CRASH_POS_KEY, crashPos.asLong());
            tag.putFloat(CRASH_HEADING_KEY, crashHeading);
        }
        if (domePos != null) {
            tag.putLong(DOME_POS_KEY, domePos.asLong());
        }
        if (corePos != null) {
            tag.putString(CORE_DIMENSION_KEY, corePos.dimension().location().toString());
            tag.putLong(CORE_POS_KEY, corePos.pos().asLong());
        }
        tag.putInt(ENGINE_RINGS_KEY, engineRings);
        tag.putBoolean(SILENCE_BUILT_KEY, silenceBuilt);
        tag.putBoolean(STAR_REKINDLED_KEY, starRekindled);
        tag.putInt(SILENCE_LEVEL_KEY, silenceLevel);
        tag.putInt(RITUAL_TICKS_KEY, ritualTicks);
        tag.putBoolean(FIGHT_ACTIVE_KEY, fightActive);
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

    /** Where new players wake up inside the wreck (feet position), null on a world without the wreck. */
    @Nullable
    public BlockPos getWakePos() {
        return wakePos;
    }

    /** Yaw (Minecraft convention) the players look along when they wake up: towards the emergency module. */
    public float getWakeYaw() {
        return wakeYaw;
    }

    /** The point where the Meridian hit the ground (the intro cinematic ends there) and the horizontal heading it flew (degrees, Minecraft yaw). */
    @Nullable
    public BlockPos getCrashPos() {
        return crashPos;
    }

    public float getCrashHeading() {
        return crashHeading;
    }

    /** Centre of the floor of the emergency module (glass dome), null when the wreck has no module. */
    @Nullable
    public BlockPos getDomePos() {
        return domePos;
    }

    public void setWreckSites(@Nullable BlockPos wakePos, float wakeYaw, @Nullable BlockPos crashPos, float crashHeading, @Nullable BlockPos domePos) {
        this.wakePos = wakePos;
        this.wakeYaw = wakeYaw;
        this.crashPos = crashPos;
        this.crashHeading = crashHeading;
        this.domePos = domePos;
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

    /** True once the Heart of the Silence has been beaten: the star of Ysora burns again, for good. */
    public boolean isStarRekindled() {
        return starRekindled;
    }

    public void setStarRekindled(boolean starRekindled) {
        this.starRekindled = starRekindled;
        setDirty();
    }

    /** The level of the Silence: the number of victories over the Heart. The next fight is as strong as this level says. */
    public int getSilenceLevel() {
        return silenceLevel;
    }

    public void setSilenceLevel(int silenceLevel) {
        this.silenceLevel = Math.max(0, silenceLevel);
        setDirty();
    }

    /** Ticks left of the summoning scene at the altar, 0 when none is running. */
    public int getRitualTicks() {
        return ritualTicks;
    }

    public void setRitualTicks(int ritualTicks) {
        this.ritualTicks = Math.max(0, ritualTicks);
        setDirty();
    }

    /** True from the start of a summoning until the fight is won or abandoned: there is only one fight at a time. */
    public boolean isFightActive() {
        return fightActive;
    }

    public void setFightActive(boolean fightActive) {
        this.fightActive = fightActive;
        setDirty();
    }
}
