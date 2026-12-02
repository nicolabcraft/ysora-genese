package fr.galacticscience.gscore.oxygen;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A Star Shard. Its durability bar is the energy it still holds: the Stellar Harvester wears it down as machines take
 * power, and it turns into a Dead Star Shard when the bar is empty.
 */
public class StellarShardItem extends Item {
    public StellarShardItem(Properties properties) {
        super(properties);
    }

    /** Energy left, from 0 to 1. */
    public static double remaining(ItemStack stack) {
        int max = stack.getMaxDamage();
        return max <= 0 ? 0 : 1.0 - (double) stack.getDamageValue() / max;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.gscore.stellar_shard", Math.round(remaining(stack) * 100))
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.gscore.stellar_shard.2").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }
}
