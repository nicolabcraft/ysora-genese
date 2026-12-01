package fr.galacticscience.gscore.archive;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;

/**
 * The result slot of a crafting grid, as the server sees it. It looks like the vanilla one, except that a result locked
 * behind research the player does not know yet shows as empty and cannot be taken (click, shift click, number keys).
 * The client keeps its vanilla slot: a refused click is put right by the next synchronisation.
 */
public final class LockedResultSlot extends ResultSlot {
    private static final int NOTICE_INTERVAL_TICKS = 60;

    private final ServerPlayer player;
    private final Container resultContainer;
    private long lastNotice = Long.MIN_VALUE;

    public LockedResultSlot(ServerPlayer player, CraftingContainer craftSlots, Container resultContainer, int index, int x, int y) {
        super(player, craftSlots, resultContainer, index, x, y);
        this.player = player;
        this.resultContainer = resultContainer;
    }

    private ItemStack rawItem() {
        return resultContainer.getItem(getContainerSlot());
    }

    private List<ResearchDefinition> missing(ItemStack stack) {
        return ResearchApi.missingFor(player.server, player.getUUID(), stack);
    }

    @Override
    public ItemStack getItem() {
        ItemStack stack = rawItem();
        if (stack.isEmpty()) {
            return stack;
        }
        List<ResearchDefinition> missing = missing(stack);
        if (missing.isEmpty()) {
            return stack;
        }
        long now = player.level().getGameTime();
        if (now - lastNotice >= NOTICE_INTERVAL_TICKS) {
            lastNotice = now;
            player.displayClientMessage(Component.translatable("message.gscore.research.locked", stack.getHoverName(),
                    missing.get(0).title()), true);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean mayPickup(Player picker) {
        ItemStack stack = rawItem();
        return missing(stack).isEmpty() && super.mayPickup(picker);
    }
}
