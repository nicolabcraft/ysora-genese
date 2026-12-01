package fr.galacticscience.gscore.core;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.api.GenesisStage;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Holds what the next stage needs. Once items and energy are all there, a countdown
 * runs, then everything is consumed and the planet moves to the next stage.
 */
public class GenesisCoreBlockEntity extends BlockEntity {
    public static final int SLOTS = 36;
    public static final int MAX_SIGNAL = 15;

    private static final int CHECK_INTERVAL = 10;
    private static final String INVENTORY_KEY = "inventory";
    private static final String ENERGY_KEY = "energy";
    private static final String PROGRESS_KEY = "progress";
    private static final String PROGRESS_STAGE_KEY = "progress_stage";

    private final GenesisInventory inventory = new GenesisInventory(SLOTS, this::nextRequirement, this::setChanged);
    private final GenesisEnergy energy = new GenesisEnergy(this::requiredEnergy, this::setChanged);

    /** Ticks of the running countdown, 0 when idle. */
    private int progress;
    /** Planet stage when the countdown started. */
    private int progressStage;
    private int signal;

    public GenesisCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GENESIS_CORE.get(), pos, state);
    }

    public GenesisInventory getInventory() {
        return inventory;
    }

    public GenesisEnergy getEnergy() {
        return energy;
    }

    public int getSignal() {
        return signal;
    }

    @Nullable
    private StageRequirement nextRequirement() {
        if (level instanceof ServerLevel serverLevel) {
            return StageRequirements.forStage(GenesisApi.getStage(serverLevel.getServer()) + 1);
        }
        return null;
    }

    private int requiredEnergy() {
        StageRequirement next = nextRequirement();
        return next == null ? 0 : next.energy();
    }

    public void serverTick(ServerLevel level) {
        int stage = GenesisApi.getStage(level.getServer());
        StageRequirement next = StageRequirements.forStage(stage + 1);

        if (progress > 0 && (next == null || progressStage != stage)) {
            progress = 0;
            setChanged();
        }
        if (next != null) {
            if (progress > 0) {
                progress++;
                if (progress > next.duration()) {
                    complete(level, next);
                }
            } else if (level.getGameTime() % CHECK_INTERVAL == 0 && isReady(next)) {
                progress = 1;
                progressStage = stage;
                setChanged();
            }
        }
        if (level.getGameTime() % CHECK_INTERVAL == 0) {
            refreshSignal(level, stage, next);
        }
    }

    private boolean isReady(StageRequirement requirement) {
        return energy.getEnergyStored() >= requirement.energy() && requirement.itemsSatisfied(inventory.contents());
    }

    private void complete(ServerLevel level, StageRequirement requirement) {
        progress = 0;
        setChanged();
        if (energy.getEnergyStored() < requirement.energy() || !inventory.consume(requirement)) {
            return;
        }
        energy.consume(requirement.energy());
        GenesisApi.setStage(level.getServer(), requirement.stage());
    }

    private void refreshSignal(ServerLevel level, int stage, @Nullable StageRequirement next) {
        int updated = computeSignal(stage, next);
        if (updated != signal) {
            signal = updated;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    /**
     * Comparator output: half for the share of the requirement already delivered, half for the
     * countdown. 15 once the last stage is reached.
     */
    private int computeSignal(int stage, @Nullable StageRequirement next) {
        if (stage >= GenesisStage.MAX) {
            return MAX_SIGNAL;
        }
        if (next == null) {
            return 0;
        }
        double countdown = next.duration() == 0 ? (progress > 0 ? 1.0 : 0.0) : Math.min(1.0, (double) progress / next.duration());
        return Mth.ceil(MAX_SIGNAL * (deliveredShare(next) + countdown) / 2.0);
    }

    /** Mean of the delivered share of every item entry and of the energy. */
    private double deliveredShare(StageRequirement requirement) {
        int[] missing = requirement.missing(inventory.contents());
        double sum = 0;
        int parts = 0;
        for (int entry = 0; entry < missing.length; entry++) {
            int count = requirement.items().get(entry).count();
            sum += (double) (count - missing[entry]) / count;
            parts++;
        }
        if (requirement.energy() > 0) {
            sum += Math.min(1.0, (double) energy.getEnergyStored() / requirement.energy());
            parts++;
        }
        return parts == 0 ? 1.0 : sum / parts;
    }

    public List<Component> describeStatus(ServerLevel level) {
        int stage = GenesisApi.getStage(level.getServer());
        return CoreStatus.describe(stage, StageRequirements.forStage(stage + 1), inventory.contents(),
                energy.getEnergyStored(), progress);
    }

    public void dropContents(Level level, BlockPos pos) {
        inventory.dropAll(level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(INVENTORY_KEY, inventory.serializeNBT(registries));
        tag.putInt(ENERGY_KEY, energy.rawStored());
        tag.putInt(PROGRESS_KEY, progress);
        tag.putInt(PROGRESS_STAGE_KEY, progressStage);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound(INVENTORY_KEY));
        energy.setRawStored(tag.getInt(ENERGY_KEY));
        progress = tag.getInt(PROGRESS_KEY);
        progressStage = tag.getInt(PROGRESS_STAGE_KEY);
    }
}
