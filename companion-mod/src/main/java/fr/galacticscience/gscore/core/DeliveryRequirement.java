package fr.galacticscience.gscore.core;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Something a machine asks to be delivered before it acts: items, energy and a countdown. Shared by the
 * stage requirements of the Genesis Core and the ring requirements of the Stellar Engine.
 */
public interface DeliveryRequirement {
    List<StageRequirement.ItemRequirement> items();

    /** FE to deliver. */
    int energy();

    /** Countdown in ticks once everything is delivered. */
    int duration();

    /**
     * Allocates the stored stacks to the entries in order and returns how many items
     * are still missing for each entry. {@code consumed[i]} receives how many items of
     * stack {@code i} the allocation uses.
     */
    default int[] allocate(List<ItemStack> stored, int[] consumed) {
        List<StageRequirement.ItemRequirement> entries = items();
        int[] available = new int[stored.size()];
        for (int slot = 0; slot < available.length; slot++) {
            available[slot] = stored.get(slot).getCount();
        }
        int[] missing = new int[entries.size()];
        for (int entry = 0; entry < missing.length; entry++) {
            StageRequirement.ItemRequirement requirement = entries.get(entry);
            int needed = requirement.count();
            for (int slot = 0; slot < available.length && needed > 0; slot++) {
                if (available[slot] > 0 && requirement.ingredient().test(stored.get(slot))) {
                    int taken = Math.min(available[slot], needed);
                    available[slot] -= taken;
                    consumed[slot] += taken;
                    needed -= taken;
                }
            }
            missing[entry] = needed;
        }
        return missing;
    }

    default int[] missing(List<ItemStack> stored) {
        return allocate(stored, new int[stored.size()]);
    }

    /** How many items of {@code stack} the machine still accepts for this requirement. */
    default int acceptableCount(ItemStack stack, List<ItemStack> stored) {
        int[] missing = missing(stored);
        int accepted = 0;
        for (int entry = 0; entry < missing.length; entry++) {
            if (items().get(entry).ingredient().test(stack)) {
                accepted += missing[entry];
            }
        }
        return accepted;
    }

    default boolean itemsSatisfied(List<ItemStack> stored) {
        for (int missing : missing(stored)) {
            if (missing > 0) {
                return false;
            }
        }
        return true;
    }

    /** Share of the items and of the energy already delivered, from 0 to 1 (1 when nothing is asked). */
    default double deliveredShare(List<ItemStack> stored, int energyStored) {
        int[] missing = missing(stored);
        double sum = 0;
        int parts = 0;
        for (int entry = 0; entry < missing.length; entry++) {
            int count = items().get(entry).count();
            sum += (double) (count - missing[entry]) / count;
            parts++;
        }
        if (energy() > 0) {
            sum += Math.min(1.0, (double) energyStored / energy());
            parts++;
        }
        return parts == 0 ? 1.0 : sum / parts;
    }

    /** Name of an ingredient for the chat: its first item, with a mention when others are accepted. */
    static Component ingredientName(Ingredient ingredient) {
        ItemStack[] options = ingredient.getItems();
        if (options.length == 0) {
            return Component.literal("?");
        }
        Component name = options[0].getHoverName();
        return options.length > 1 ? Component.translatable("message.gscore.core.or_equivalent", name) : name;
    }
}
