package fr.galacticscience.gscore.suit;

import org.jetbrains.annotations.NotNull;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/** The fluid capability of an oxygen tank: one tank that only takes {@code ad_astra:oxygen}, 1 mB for 1 unit. */
final class SuitTankFluids implements IFluidHandlerItem {
    private final ItemStack stack;

    SuitTankFluids(ItemStack stack) {
        this.stack = stack;
    }

    @NotNull
    @Override
    public ItemStack getContainer() {
        return stack;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @NotNull
    @Override
    public FluidStack getFluidInTank(int tank) {
        Fluid oxygen = SuitTankItem.oxygen();
        int content = SuitTankItem.content(stack);
        return oxygen == Fluids.EMPTY || content <= 0 ? FluidStack.EMPTY : new FluidStack(oxygen, content);
    }

    @Override
    public int getTankCapacity(int tank) {
        return SuitTankItem.capacityOf(stack);
    }

    @Override
    public boolean isFluidValid(int tank, @NotNull FluidStack fluid) {
        return isOxygen(fluid);
    }

    @Override
    public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
        if (!isOxygen(resource) || stack.getCount() != 1) {
            return 0;
        }
        int room = SuitTankItem.capacityOf(stack) - SuitTankItem.content(stack);
        int moved = Math.min(room, resource.getAmount());
        if (moved > 0 && action.execute()) {
            SuitTankItem.add(stack, moved);
        }
        return Math.max(moved, 0);
    }

    @NotNull
    @Override
    public FluidStack drain(@NotNull FluidStack resource, @NotNull FluidAction action) {
        return isOxygen(resource) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @NotNull
    @Override
    public FluidStack drain(int maxDrain, @NotNull FluidAction action) {
        Fluid oxygen = SuitTankItem.oxygen();
        if (oxygen == Fluids.EMPTY || stack.getCount() != 1 || maxDrain <= 0) {
            return FluidStack.EMPTY;
        }
        int moved = Math.min(maxDrain, SuitTankItem.content(stack));
        if (moved <= 0) {
            return FluidStack.EMPTY;
        }
        if (action.execute()) {
            SuitTankItem.take(stack, moved);
        }
        return new FluidStack(oxygen, moved);
    }

    private static boolean isOxygen(FluidStack fluid) {
        Fluid oxygen = SuitTankItem.oxygen();
        return oxygen != Fluids.EMPTY && !fluid.isEmpty() && fluid.getFluid() == oxygen;
    }
}
