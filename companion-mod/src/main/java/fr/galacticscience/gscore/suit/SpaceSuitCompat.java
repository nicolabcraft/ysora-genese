package fr.galacticscience.gscore.suit;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * What the space equipment page needs to know about the Ad Astra suit. The class of Ad Astra is found by name and never
 * referenced: it implements an interface of a library the mod does not compile against.
 */
public final class SpaceSuitCompat {
    private static final String SUIT_CLASS = "earth.terrarium.adastra.common.items.armor.SpaceSuitItem";

    /** The four armor slots, head to feet, in the order the page lists them. */
    public static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    @Nullable
    private static final Class<?> SUIT = find();

    @Nullable
    private static Class<?> find() {
        try {
            return Class.forName(SUIT_CLASS);
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    /** True for a piece of an Ad Astra suit (space, netherite or jet suit). */
    public static boolean isSuit(ItemStack stack) {
        return SUIT != null && !stack.isEmpty() && SUIT.isInstance(stack.getItem());
    }

    /** True for a piece of the suit that goes in {@code slot}. */
    public static boolean fits(ItemStack stack, EquipmentSlot slot) {
        return isSuit(stack) && stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot;
    }

    /** How many of the four armor slots hold a piece of the suit. */
    public static int pieces(LivingEntity entity) {
        int count = 0;
        for (EquipmentSlot slot : SLOTS) {
            if (isSuit(entity.getItemBySlot(slot))) {
                count++;
            }
        }
        return count;
    }

    private SpaceSuitCompat() {
    }
}
