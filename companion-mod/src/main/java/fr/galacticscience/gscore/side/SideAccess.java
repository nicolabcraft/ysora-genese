package fr.galacticscience.gscore.side;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * What a pipe or a cable sees on one face: the handler of the machine cut down to what the mode of the face allows, nothing
 * at all when it is off. A caller with no side (a scan, a status screen) gets the handler as it is.
 */
public final class SideAccess {
    private SideAccess() {
    }

    @Nullable
    public static IItemHandler items(IItemHandler base, SideHost host, @Nullable Direction side) {
        SideMode mode = host.getSides().mode(SideChannel.ITEM, host.getFacing(), side);
        if (mode == null || mode == SideMode.BOTH) {
            return base;
        }
        return mode == SideMode.OFF ? null : new Items(base, mode.canInsert(), mode.canExtract());
    }

    @Nullable
    public static IEnergyStorage energy(IEnergyStorage base, SideHost host, @Nullable Direction side) {
        SideMode mode = host.getSides().mode(SideChannel.ENERGY, host.getFacing(), side);
        if (mode == null || mode == SideMode.BOTH) {
            return base;
        }
        return mode == SideMode.OFF ? null : new Energy(base, mode.canInsert(), mode.canExtract());
    }

    @Nullable
    public static IFluidHandler fluids(IFluidHandler base, SideHost host, @Nullable Direction side) {
        SideMode mode = host.getSides().mode(SideChannel.FLUID, host.getFacing(), side);
        if (mode == null || mode == SideMode.BOTH) {
            return base;
        }
        return mode == SideMode.OFF ? null : new Fluids(base, mode.canInsert(), mode.canExtract());
    }

    /**
     * Pushes items out of {@code source} into what touches every face set to a single direction output, unless the player switched the automatic ejection of items off. Returns true when
     * something moved. {@code perFace} caps the items moved through one face in one call.
     */
    public static boolean ejectItems(ServerLevel level, BlockPos pos, SideHost host, IItemHandler source, int perFace) {
        boolean moved = false;
        if (!host.getSides().autoEject(SideChannel.ITEM)) {
            return false;
        }
        for (int face = 0; face < SideConfig.FACES; face++) {
            if (!host.getSides().mode(SideChannel.ITEM, face).ejects()) {
                continue;
            }
            Direction side = SideConfig.side(host.getFacing(), face);
            IItemHandler neighbour = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(side), side.getOpposite());
            if (neighbour == null) {
                continue;
            }
            int budget = perFace;
            for (int slot = 0; slot < source.getSlots() && budget > 0; slot++) {
                ItemStack offer = source.extractItem(slot, budget, true);
                if (offer.isEmpty()) {
                    continue;
                }
                ItemStack rest = ItemHandlerHelper.insertItem(neighbour, offer, false);
                int taken = offer.getCount() - rest.getCount();
                if (taken > 0) {
                    source.extractItem(slot, taken, false);
                    budget -= taken;
                    moved = true;
                }
            }
        }
        return moved;
    }

    /** Pushes fluid out of {@code source} into what touches every face set to a single direction output. */
    public static boolean ejectFluids(ServerLevel level, BlockPos pos, SideHost host, IFluidHandler source, int perFace) {
        boolean moved = false;
        if (!host.getSides().autoEject(SideChannel.FLUID)) {
            return false;
        }
        for (int face = 0; face < SideConfig.FACES; face++) {
            if (!host.getSides().mode(SideChannel.FLUID, face).ejects()) {
                continue;
            }
            Direction side = SideConfig.side(host.getFacing(), face);
            IFluidHandler neighbour = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.relative(side), side.getOpposite());
            if (neighbour == null) {
                continue;
            }
            FluidStack offer = source.drain(perFace, IFluidHandler.FluidAction.SIMULATE);
            if (offer.isEmpty()) {
                return moved;
            }
            int taken = neighbour.fill(offer, IFluidHandler.FluidAction.EXECUTE);
            if (taken > 0) {
                source.drain(taken, IFluidHandler.FluidAction.EXECUTE);
                moved = true;
            }
        }
        return moved;
    }

    private record Items(IItemHandler base, boolean insert, boolean extract) implements IItemHandler {
        @Override
        public int getSlots() {
            return base.getSlots();
        }

        @NotNull
        @Override
        public ItemStack getStackInSlot(int slot) {
            return base.getStackInSlot(slot);
        }

        @NotNull
        @Override
        public ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            return insert ? base.insertItem(slot, stack, simulate) : stack;
        }

        @NotNull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return extract ? base.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return base.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return insert && base.isItemValid(slot, stack);
        }
    }

    private record Energy(IEnergyStorage base, boolean insert, boolean extract) implements IEnergyStorage {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return insert ? base.receiveEnergy(maxReceive, simulate) : 0;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return extract ? base.extractEnergy(maxExtract, simulate) : 0;
        }

        @Override
        public int getEnergyStored() {
            return base.getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            return base.getMaxEnergyStored();
        }

        @Override
        public boolean canExtract() {
            return extract && base.canExtract();
        }

        @Override
        public boolean canReceive() {
            return insert && base.canReceive();
        }
    }

    private record Fluids(IFluidHandler base, boolean insert, boolean extract) implements IFluidHandler {
        @Override
        public int getTanks() {
            return base.getTanks();
        }

        @NotNull
        @Override
        public FluidStack getFluidInTank(int tank) {
            return base.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return base.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return insert && base.isFluidValid(tank, stack);
        }

        @Override
        public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
            return insert ? base.fill(resource, action) : 0;
        }

        @NotNull
        @Override
        public FluidStack drain(@NotNull FluidStack resource, @NotNull FluidAction action) {
            return extract ? base.drain(resource, action) : FluidStack.EMPTY;
        }

        @NotNull
        @Override
        public FluidStack drain(int maxDrain, @NotNull FluidAction action) {
            return extract ? base.drain(maxDrain, action) : FluidStack.EMPTY;
        }
    }
}
