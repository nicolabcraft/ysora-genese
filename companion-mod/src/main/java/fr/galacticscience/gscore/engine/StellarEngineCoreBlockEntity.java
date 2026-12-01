package fr.galacticscience.gscore.engine;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.core.GenesisInventory;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.silence.RiftPortalBlock;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Brain of the Stellar Engine. Every second it looks at the structure and works out how many rings really run
 * (activated, intact, planet at the required stage), publishes it to {@link StellarEngine}, lights the rings and opens or
 * closes the Rift. The next ring is activated like a Genesis stage: items and energy delivered, then a countdown.
 * The rings already activated are kept in the planet state, so a broken engine only has to be rebuilt.
 */
public class StellarEngineCoreBlockEntity extends BlockEntity {
    public static final int SLOTS = 36;
    public static final int MAX_SIGNAL = 15;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int CHECK_INTERVAL = 20;
    private static final int READY_INTERVAL = 10;
    private static final String INVENTORY_KEY = "inventory";
    private static final String ENERGY_KEY = "energy";
    private static final String OUTPUT_KEY = "output";
    private static final String PROGRESS_KEY = "progress";
    private static final String PROGRESS_RING_KEY = "progress_ring";

    private final GenesisInventory inventory = new GenesisInventory(SLOTS, this::nextRequirement, this::setChanged);
    private final StellarEnergy energy = new StellarEnergy(this::requiredEnergy, this::outputCapacity, this::setChanged);

    /** Ticks of the running countdown, 0 when idle. */
    private int progress;
    /** Ring the countdown is for. */
    private int progressRing;
    private int signal;

    /** What the last look at the structure found. Not saved: it is redone as soon as the engine ticks. */
    private boolean scanned;
    private boolean awake;
    private boolean casingComplete;
    private int builtRings;
    private int effective = -1;

    public StellarEngineCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STELLAR_ENGINE_CORE.get(), pos, state);
    }

    public GenesisInventory getInventory() {
        return inventory;
    }

    public StellarEnergy getEnergy() {
        return energy;
    }

    public int getSignal() {
        return signal;
    }

    @Nullable
    private RingRequirement nextRequirement() {
        if (level instanceof ServerLevel serverLevel) {
            int ring = PlanetState.get(serverLevel.getServer()).getEngineRings() + 1;
            return ring <= EngineStructure.RING_COUNT ? RingRequirements.forRing(ring) : null;
        }
        return null;
    }

    private int requiredEnergy() {
        RingRequirement next = nextRequirement();
        return next == null ? 0 : next.energy();
    }

    private int outputCapacity() {
        if (!EngineConfig.SPEC.isLoaded()) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, (long) EngineConfig.ENERGY_PER_TICK.get() * StellarEnergy.BUFFER_TICKS);
    }

    public void serverTick(ServerLevel level) {
        PlanetState state = PlanetState.get(level.getServer());
        if (!worldPosition.equals(state.getEnginePos() == null ? null : state.getEnginePos().pos())) {
            // not the registered engine (yet): it does nothing, and above all does not speak for the real one
            return;
        }
        long time = level.getGameTime();
        if (time % CHECK_INTERVAL == 0 || effective < 0) {
            refresh(level, state);
        }
        advanceCountdown(level, state, time);
        produce(level);
    }

    /** Looks at the structure and applies what it says: effective rings, lit rings, the Rift, the comparator. */
    private void refresh(ServerLevel level, PlanetState state) {
        awake = StellarEngine.stageReached(level.getServer());
        EngineStructure.Scan scan = EngineStructure.scan(level, worldPosition);
        if (scan == null) {
            return;
        }
        scanned = true;
        casingComplete = scan.casingComplete();
        builtRings = scan.builtRings();

        int earned = state.getEngineRings();
        int working = awake && casingComplete ? Math.min(earned, builtRings) : 0;
        if (working != effective) {
            LOGGER.info("Stellar Engine at {}: {} ring(s) working (activated {}, built {}, base {}, stage {})",
                    worldPosition, working, earned, builtRings, casingComplete ? "complete" : "incomplete",
                    awake ? "reached" : "too low");
            effective = working;
        }
        StellarEngine.setEffectiveRings(working);
        lightRings(level, working);
        updateRift(level);
        int updated = computeSignal(earned);
        if (updated != signal) {
            signal = updated;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private void lightRings(ServerLevel level, int working) {
        for (int ring = 1; ring <= EngineStructure.RING_COUNT; ring++) {
            boolean lit = ring <= working;
            for (BlockPos pos : EngineStructure.ring(worldPosition, ring)) {
                BlockState state = level.getBlockState(pos);
                if (state.is(ModBlocks.STELLAR_RING.get()) && state.getValue(StellarRingBlock.LIT) != lit) {
                    level.setBlock(pos, state.setValue(StellarRingBlock.LIT, lit), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** The Rift column is filled while ring 5 works and cleared otherwise. Only free space is used, nothing is replaced. */
    private void updateRift(ServerLevel level) {
        boolean open = StellarEngine.riftOpen();
        for (BlockPos pos : EngineStructure.riftColumn(worldPosition)) {
            BlockState state = level.getBlockState(pos);
            if (open && state.isAir()) {
                level.setBlock(pos, RiftPortalBlock.verticalState(), Block.UPDATE_CLIENTS);
            } else if (!open && state.is(ModBlocks.RIFT_PORTAL.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private void advanceCountdown(ServerLevel level, PlanetState state, long time) {
        int ring = state.getEngineRings() + 1;
        RingRequirement requirement = ring <= EngineStructure.RING_COUNT ? RingRequirements.forRing(ring) : null;
        if (!scanned) {
            return;
        }
        boolean canRun = requirement != null && awake && casingComplete && builtRings >= ring;

        if (progress > 0 && (!canRun || progressRing != ring)) {
            progress = 0;
            setChanged();
        }
        if (!canRun) {
            return;
        }
        if (progress > 0) {
            progress++;
            if (progress > requirement.duration()) {
                complete(level, state, requirement);
            }
        } else if (time % READY_INTERVAL == 0 && isReady(requirement)) {
            progress = 1;
            progressRing = ring;
            setChanged();
        }
    }

    private boolean isReady(RingRequirement requirement) {
        return energy.delivered() >= requirement.energy() && requirement.itemsSatisfied(inventory.contents());
    }

    private void complete(ServerLevel level, PlanetState state, RingRequirement requirement) {
        progress = 0;
        setChanged();
        if (energy.delivered() < requirement.energy() || !inventory.consume(requirement)) {
            return;
        }
        energy.consumeDelivered(requirement.energy());
        state.setEngineRings(requirement.ring());
        MinecraftServer server = level.getServer();
        server.getPlayerList().broadcastSystemMessage(
                Component.translatable("message.gscore.engine.ring_activated", requirement.ring(), EngineStructure.RING_COUNT)
                        .withStyle(ChatFormatting.GOLD), false);
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.6F);
        EngineAdvancements.syncAll(server, requirement.ring());
        LOGGER.info("Stellar Engine at {}: ring {} activated", worldPosition, requirement.ring());
        refresh(level, state);
    }

    /** Ring 4: fills the output buffer and offers it to the blocks around the core. */
    private void produce(ServerLevel level) {
        int production = StellarEngine.energyPerTick();
        if (production <= 0) {
            if (energy.output() > 0) {
                energy.setOutput(0);
            }
            return;
        }
        energy.produce(production);
        for (Direction side : Direction.values()) {
            if (energy.output() <= 0) {
                return;
            }
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK,
                    worldPosition.relative(side), side.getOpposite());
            if (target != null && target.canReceive()) {
                energy.extractEnergy(target.receiveEnergy(energy.output(), false), false);
            }
        }
    }

    /** Comparator output: the rings activated, plus the countdown of the next one. 15 once all five are active. */
    private int computeSignal(int earned) {
        if (earned >= EngineStructure.RING_COUNT) {
            return MAX_SIGNAL;
        }
        RingRequirement next = RingRequirements.forRing(earned + 1);
        double countdown = next == null || progress <= 0 ? 0.0
                : next.duration() == 0 ? 1.0 : Math.min(1.0, (double) progress / next.duration());
        return Mth.ceil(MAX_SIGNAL * (earned + countdown) / EngineStructure.RING_COUNT);
    }

    /** Clears the Rift column and the effects when the engine block goes away. */
    public void shutDown(ServerLevel level) {
        for (BlockPos pos : EngineStructure.riftColumn(worldPosition)) {
            if (level.getBlockState(pos).is(ModBlocks.RIFT_PORTAL.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        StellarEngine.setEffectiveRings(0);
    }

    public List<Component> describeStatus(ServerLevel level) {
        PlanetState state = PlanetState.get(level.getServer());
        int earned = state.getEngineRings();
        int stage = GenesisApi.getStage(level.getServer());
        EngineStructure.Missing casing = EngineStructure.missingCasing(level, worldPosition);
        EngineStructure.Missing ring = earned < EngineStructure.RING_COUNT && casing.isComplete()
                ? EngineStructure.missingRing(level, worldPosition, earned + 1) : null;
        return EngineStatus.describe(stage, earned, Math.max(effective, 0), casing, ring,
                earned < EngineStructure.RING_COUNT ? RingRequirements.forRing(earned + 1) : null,
                inventory.contents(), energy.delivered(), progress);
    }

    public void dropContents(Level level, BlockPos pos) {
        inventory.dropAll(level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(INVENTORY_KEY, inventory.serializeNBT(registries));
        tag.putInt(ENERGY_KEY, energy.rawDelivered());
        tag.putInt(OUTPUT_KEY, energy.output());
        tag.putInt(PROGRESS_KEY, progress);
        tag.putInt(PROGRESS_RING_KEY, progressRing);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound(INVENTORY_KEY));
        energy.setRawDelivered(tag.getInt(ENERGY_KEY));
        energy.setOutput(tag.getInt(OUTPUT_KEY));
        progress = tag.getInt(PROGRESS_KEY);
        progressRing = tag.getInt(PROGRESS_RING_KEY);
    }
}
