package fr.galacticscience.gscore.oxygen;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.ChatFormatting;

/** A block item whose tooltip is a few lines of lang keys: {@code key}, {@code key.2}, {@code key.3}... */
public class TooltipBlockItem extends BlockItem {
    private final String key;
    private final int lines;

    public TooltipBlockItem(Block block, Properties properties, String key, int lines) {
        super(block, properties);
        this.key = key;
        this.lines = lines;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (int i = 1; i <= lines; i++) {
            tooltip.add(Component.translatable(i == 1 ? key : key + "." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
