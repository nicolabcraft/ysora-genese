package fr.galacticscience.gscore.oxygen;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.NotNull;

import fr.galacticscience.gscore.side.MachineSides;
import fr.galacticscience.gscore.side.SideAccess;
import fr.galacticscience.gscore.side.SideConfig;
import fr.galacticscience.gscore.side.SideHost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Counts the leaves of the cube around it, uses a little energy and makes {@code ad_astra:oxygen} in proportion to
 * the leaves seen (no leaf, no oxygen). The oxygen leaves through the faces set to output (every face unless the player changes it) to a neighbour that takes it: an Oxygen
 * Distributor, an Oxygen Loader, a tank or a pipe.
 */
public class OxygenCollectorBlockEntity extends BlockEntity implements SideHost {
    public static final ResourceLocation OXYGEN_ID = ResourceLocation.fromNamespaceAndPath("ad_astra", "oxygen");

    private static final int SCAN_INTERVAL = 20;
    private static final int ENERGY_CAPACITY = 2000;
    /** Most oxygen pushed to the neighbours per tick, in mB. */
    private static final int PUSH_PER_TICK = 200;

    /** The collectors of the server that are loaded, by dimension (see {@link #sees}). */
    private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED = new ConcurrentHashMap<>();

    private final FluidTank tank = new FluidTank(OxygenConfig.COLLECTOR_TANK.get());
    private final Energy energy = new Energy();
    private final IFluidHandler output = new OutputOnly(tank);
    private final SideConfig sides = new SideConfig(MachineSides.COLLECTOR);

    private int leaves;
    private double accumulator;
    private boolean producing;
    /** What the clients were last told: the fan of the machine turns only while it produces. */
    private boolean syncedProducing;
    private int signal;

    public OxygenCollectorBlockEntity(BlockPos pos, BlockState state) {
        super(OxygenRegistry.OXYGEN_COLLECTOR_BE.get(), pos, state);
    }

    public IFluidHandler getTank() {
        return output;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            LOADED.computeIfAbsent(server.dimension(), key -> ConcurrentHashMap.newKeySet()).add(worldPosition.immutable());
        }
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel server) {
            Set<BlockPos> collectors = LOADED.get(server.dimension());
            if (collectors != null) {
                collectors.remove(worldPosition);
            }
        }
        super.setRemoved();
    }

    /** Forgets every collector (the server stops: the next world starts with none). */
    public static void forgetAll() {
        LOADED.clear();
    }

    /**
     * True when a loaded Oxygen Collector counts this block among its leaves (inside the cube of its radius). The planet tick of Ad
     * Astra spares such a leaf even while no bubble holds, see {@link OxygenRules}: the air of a base comes from these leaves, so
     * a bubble that goes out for a moment (the distributor restarting, a power cut, a door left open) must not take them with it, or
     * the base could never breathe again.
     */
    public static boolean sees(Level level, BlockPos leaf) {
        Set<BlockPos> collectors = LOADED.get(level.dimension());
        if (collectors == null || collectors.isEmpty()) {
            return false;
        }
        int radius = OxygenConfig.COLLECTOR_RADIUS.get();
        for (BlockPos collector : collectors) {
            if (Math.abs(collector.getX() - leaf.getX()) <= radius && Math.abs(collector.getY() - leaf.getY()) <= radius
                    && Math.abs(collector.getZ() - leaf.getZ()) <= radius) {
                return true;
            }
        }
        return false;
    }

    public IEnergyStorage getEnergy() {
        return energy;
    }

    @Override
    public SideConfig getSides() {
        return sides;
    }

    @Override
    public void sidesChanged() {
        setChanged();
        if (level != null) {
            level.invalidateCapabilities(worldPosition);
        }
    }

    /** This block has no facing: its faces are the compass ones. */
    @Override
    public Direction getFacing() {
        return Direction.NORTH;
    }

    public int getSignal() {
        return signal;
    }

    /** True while the collector makes oxygen. Synced to the clients, for the fan. */
    public boolean isProducing() {
        return producing;
    }

    /** Starts the collector with some oxygen and energy in it (the wreck bay, so that the bubble holds from the first second). */
    public void prime(int millibuckets, int fe) {
        Fluid oxygen = oxygen();
        if (oxygen != Fluids.EMPTY) {
            tank.fill(new FluidStack(oxygen, millibuckets), IFluidHandler.FluidAction.EXECUTE);
        }
        energy.stored = Mth.clamp(energy.stored + fe, 0, ENERGY_CAPACITY);
        setChanged();
    }

    public int getLeaves() {
        return leaves;
    }

    public int getTankAmount() {
        return tank.getFluidAmount();
    }

    /** Oxygen made per tick at the moment, in mB, ignoring the energy. */
    public double potentialFlow() {
        return leaves * OxygenConfig.COLLECTOR_OXYGEN_PER_LEAF_PER_TICK.get();
    }

    /** What the screen says: 0 running, 1 no leaf, 2 stopped (no energy, full tank), 3 the oxygen fluid is missing. */
    public int getStatus() {
        return oxygen() == Fluids.EMPTY ? 3 : leaves <= 0 ? 1 : producing ? 0 : 2;
    }

    private static Fluid oxygen() {
        return BuiltInRegistries.FLUID.getOptional(OXYGEN_ID).orElse(Fluids.EMPTY);
    }

    public void serverTick(ServerLevel level) {
        long time = level.getGameTime();
        if (time % SCAN_INTERVAL == (worldPosition.asLong() & 7) % SCAN_INTERVAL) {
            scan(level);
        }
        Fluid oxygen = oxygen();
        produce(oxygen);
        push(level);
        if (time % 10 == 0 && producing != syncedProducing) {
            syncedProducing = producing;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
        if (time % 20 == 0) {
            int updated = Mth.ceil(15.0 * tank.getFluidAmount() / Math.max(1, tank.getCapacity()));
            if (updated != signal) {
                signal = updated;
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
    }

    private void scan(ServerLevel level) {
        int radius = OxygenConfig.COLLECTOR_RADIUS.get();
        BlockPos min = worldPosition.offset(-radius, -radius, -radius);
        BlockPos max = worldPosition.offset(radius, radius, radius);
        if (!level.hasChunksAt(min, max)) {
            return;
        }
        int count = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int y = min.getY(); y <= max.getY(); y++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    if (level.getBlockState(cursor.set(x, y, z)).is(BlockTags.LEAVES)) {
                        count++;
                    }
                }
            }
        }
        leaves = count;
    }

    private void produce(Fluid oxygen) {
        producing = false;
        if (oxygen == Fluids.EMPTY || leaves <= 0 || tank.getSpace() <= 0) {
            return;
        }
        int cost = OxygenConfig.COLLECTOR_ENERGY_PER_TICK.get();
        if (energy.stored < cost) {
            return;
        }
        energy.stored -= cost;
        accumulator += potentialFlow();
        int whole = (int) accumulator;
        if (whole > 0) {
            accumulator -= whole;
            tank.fill(new FluidStack(oxygen, whole), IFluidHandler.FluidAction.EXECUTE);
            setChanged();
        }
        producing = true;
    }

    /** The oxygen goes out of every face set to output (all of them by default), into what takes it. */
    private void push(ServerLevel level) {
        if (tank.getFluidAmount() <= 0) {
            return;
        }
        if (SideAccess.ejectFluids(level, worldPosition, this, tank, PUSH_PER_TICK)) {
            setChanged();
        }
    }

    public List<Component> describeStatus(ServerLevel level) {
        double perSecond = potentialFlow() * 20;
        Component state = Component.translatable(oxygen() == Fluids.EMPTY ? "message.gscore.collector.no_fluid"
                : leaves <= 0 ? "message.gscore.collector.no_leaves"
                : producing ? "message.gscore.collector.running" : "message.gscore.collector.stalled");
        return List.of(
                Component.translatable("message.gscore.collector.leaves", leaves, OxygenConfig.COLLECTOR_RADIUS.get()),
                Component.translatable("message.gscore.collector.flow", String.format("%.1f", perSecond)),
                Component.translatable("message.gscore.collector.tank", tank.getFluidAmount(), tank.getCapacity()),
                Component.translatable("message.gscore.collector.energy", energy.stored, ENERGY_CAPACITY,
                        OxygenConfig.COLLECTOR_ENERGY_PER_TICK.get()),
                state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("energy", energy.stored);
        tag.putInt("leaves", leaves);
        tag.putDouble("accumulator", accumulator);
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
        sides.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.stored = Mth.clamp(tag.getInt("energy"), 0, ENERGY_CAPACITY);
        leaves = Math.max(0, tag.getInt("leaves"));
        accumulator = Math.max(0, tag.getDouble("accumulator"));
        tank.readFromNBT(registries, tag.getCompound("tank"));
        sides.load(tag);
        if (tag.contains("producing")) {
            producing = tag.getBoolean("producing");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("producing", producing);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Receive-only FE buffer. */
    private final class Energy implements IEnergyStorage {
        private int stored;

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int accepted = Math.min(Math.max(maxReceive, 0), ENERGY_CAPACITY - stored);
            if (accepted > 0 && !simulate) {
                stored += accepted;
                setChanged();
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return stored;
        }

        @Override
        public int getMaxEnergyStored() {
            return ENERGY_CAPACITY;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return stored < ENERGY_CAPACITY;
        }
    }

    /** The tank as the outside sees it: oxygen can be taken out, never put in. */
    private record OutputOnly(FluidTank tank) implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @NotNull
        @Override
        public FluidStack getFluidInTank(int index) {
            return tank.getFluidInTank(index);
        }

        @Override
        public int getTankCapacity(int index) {
            return tank.getTankCapacity(index);
        }

        @Override
        public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return false;
        }

        @Override
        public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
            return 0;
        }

        @NotNull
        @Override
        public FluidStack drain(@NotNull FluidStack resource, @NotNull FluidAction action) {
            return tank.drain(resource, action);
        }

        @NotNull
        @Override
        public FluidStack drain(int maxDrain, @NotNull FluidAction action) {
            return tank.drain(maxDrain, action);
        }
    }
}
