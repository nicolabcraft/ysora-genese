package fr.galacticscience.gscore.suit;

import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import fr.galacticscience.gscore.oxygen.OxygenConfig;

/**
 * An oxygen tank for the space suit: a small and a large one. It holds a number of units of oxygen (one unit is one mB of
 * {@code ad_astra:oxygen}, like the internal reserve of the suit) in the data component {@link SuitRegistry#OXYGEN}, shown as
 * the durability bar and in the tooltip. It is worn in the two tank slots of the space equipment page, never in the inventory.
 * It is refilled at an Oxygen Collector (right click) or by anything that works with the item fluid capability.
 */
public class SuitTankItem extends Item {
    public static final ResourceLocation OXYGEN_ID = ResourceLocation.fromNamespaceAndPath("ad_astra", "oxygen");
    private static final int BAR_COLOR = 0x5AEBF5;

    private final boolean large;

    public SuitTankItem(Properties properties, boolean large) {
        super(properties.stacksTo(1));
        this.large = large;
    }

    /** What the tank can hold, in units. */
    public int capacity() {
        return OxygenConfig.tankUnits(large);
    }

    public static Fluid oxygen() {
        return BuiltInRegistries.FLUID.getOptional(OXYGEN_ID).orElse(Fluids.EMPTY);
    }

    /** Units of oxygen in the stack (0 when it is not a tank). */
    public static int content(ItemStack stack) {
        if (!(stack.getItem() instanceof SuitTankItem tank)) {
            return 0;
        }
        return Mth.clamp(stack.getOrDefault(SuitRegistry.OXYGEN.get(), 0), 0, tank.capacity());
    }

    /** Capacity of the stack in units (0 when it is not a tank). */
    public static int capacityOf(ItemStack stack) {
        return stack.getItem() instanceof SuitTankItem tank ? tank.capacity() : 0;
    }

    /** Puts up to {@code units} in the tank. Returns what went in. */
    public static int add(ItemStack stack, int units) {
        if (!(stack.getItem() instanceof SuitTankItem tank) || units <= 0) {
            return 0;
        }
        int have = content(stack);
        int moved = Math.min(units, tank.capacity() - have);
        if (moved > 0) {
            stack.set(SuitRegistry.OXYGEN.get(), have + moved);
        }
        return Math.max(moved, 0);
    }

    /** Takes up to {@code units} out of the tank. Returns what came out. */
    public static int take(ItemStack stack, int units) {
        if (!(stack.getItem() instanceof SuitTankItem) || units <= 0) {
            return 0;
        }
        int have = content(stack);
        int moved = Math.min(units, have);
        if (moved > 0) {
            if (have - moved <= 0) {
                stack.remove(SuitRegistry.OXYGEN.get());
            } else {
                stack.set(SuitRegistry.OXYGEN.get(), have - moved);
            }
        }
        return moved;
    }

    /** A tank of this kind filled to the brim, for the creative tab. */
    public static ItemStack full(Item item) {
        ItemStack stack = new ItemStack(item);
        add(stack, capacityOf(stack));
        return stack;
    }

    /**
     * Fills the tank from an oxygen source (the tank of a collector). Returns what went in.
     */
    public static int fillFrom(ItemStack stack, IFluidHandler source) {
        Fluid oxygen = oxygen();
        if (oxygen == Fluids.EMPTY || !(stack.getItem() instanceof SuitTankItem tank)) {
            return 0;
        }
        int space = tank.capacity() - content(stack);
        if (space <= 0) {
            return 0;
        }
        FluidStack drained = source.drain(new FluidStack(oxygen, space), IFluidHandler.FluidAction.EXECUTE);
        return add(stack, drained.getAmount());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int capacity = capacityOf(stack);
        return capacity <= 0 ? 0 : Math.round(13.0F * content(stack) / capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.gscore.oxygen_tank.level", content(stack), capacityOf(stack))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.gscore.oxygen_tank.fill").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.gscore.oxygen_tank.wear").withStyle(ChatFormatting.GRAY));
    }
}
