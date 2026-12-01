package fr.galacticscience.gscore.core;

import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Internal storage of the Genesis Core. It only accepts items the next stage still
 * needs and never gives anything back to automation.
 */
public final class GenesisInventory extends ItemStackHandler {
    private final Supplier<? extends DeliveryRequirement> requirement;
    private final Runnable onChanged;

    public GenesisInventory(int slots, Supplier<? extends DeliveryRequirement> requirement, Runnable onChanged) {
        super(slots);
        this.requirement = requirement;
        this.onChanged = onChanged;
    }

    public List<ItemStack> contents() {
        return stacks;
    }

    private int acceptableCount(ItemStack stack) {
        @Nullable DeliveryRequirement current = requirement.get();
        return current == null ? 0 : current.acceptableCount(stack, stacks);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return acceptableCount(stack) > 0;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        int allowed = Math.min(stack.getCount(), acceptableCount(stack));
        if (allowed <= 0) {
            return stack;
        }
        ItemStack rest = super.insertItem(slot, stack.copyWithCount(allowed), simulate);
        int leftover = stack.getCount() - allowed + rest.getCount();
        return leftover <= 0 ? ItemStack.EMPTY : stack.copyWithCount(leftover);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    /** Removes the items of {@code stage} (a stage or a ring requirement). Returns false and changes nothing if some are missing. */
    public boolean consume(DeliveryRequirement stage) {
        int[] consumed = new int[stacks.size()];
        for (int missing : stage.allocate(stacks, consumed)) {
            if (missing > 0) {
                return false;
            }
        }
        for (int slot = 0; slot < consumed.length; slot++) {
            if (consumed[slot] > 0) {
                ItemStack stack = stacks.get(slot);
                int remaining = stack.getCount() - consumed[slot];
                setStackInSlot(slot, remaining <= 0 ? ItemStack.EMPTY : stack.copyWithCount(remaining));
            }
        }
        return true;
    }

    public void dropAll(Level level, BlockPos pos) {
        for (ItemStack stack : stacks) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChanged.run();
    }
}
