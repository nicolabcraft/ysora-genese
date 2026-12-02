package fr.galacticscience.gscore.menu;

import java.util.function.BiConsumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A few stacks of a block entity seen as a {@link Container}, so that menu slots work on what the block really holds.
 * The getter hands out the stack the block keeps, the setter puts one in (an empty stack empties the slot).
 */
public final class BlockSlots implements Container {
    private final int size;
    private final IntFunction<ItemStack> getter;
    private final BiConsumer<Integer, ItemStack> setter;
    private final Runnable changed;
    private final Predicate<Player> valid;

    public BlockSlots(int size, IntFunction<ItemStack> getter, BiConsumer<Integer, ItemStack> setter, Runnable changed,
            Predicate<Player> valid) {
        this.size = size;
        this.getter = getter;
        this.setter = setter;
        this.changed = changed;
        this.valid = valid;
    }

    @Override
    public int getContainerSize() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        for (int slot = 0; slot < size; slot++) {
            if (!getter.apply(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return getter.apply(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack current = getter.apply(slot);
        if (current.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = current.split(amount);
        if (current.isEmpty()) {
            setter.accept(slot, ItemStack.EMPTY);
        }
        setChanged();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack current = getter.apply(slot);
        setter.accept(slot, ItemStack.EMPTY);
        return current;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        setter.accept(slot, stack);
    }

    @Override
    public void setChanged() {
        changed.run();
    }

    @Override
    public boolean stillValid(Player player) {
        return valid.test(player);
    }

    @Override
    public void clearContent() {
        for (int slot = 0; slot < size; slot++) {
            setter.accept(slot, ItemStack.EMPTY);
        }
    }
}
