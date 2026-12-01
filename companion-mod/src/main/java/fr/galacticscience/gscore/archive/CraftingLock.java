package fr.galacticscience.gscore.archive;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

/**
 * Puts the research lock on every vanilla crafting result slot a player gets: the inventory grid (when the player joins
 * the level) and every menu they open (crafting table and the menus of mods that reuse the vanilla result slot).
 * Menus with their own result slot (furnaces, stonecutter, anvil, machines of other mods) are not touched.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class CraftingLock {
    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            install(event.getContainer(), player);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            install(player.inventoryMenu, player);
        }
    }

    /** Replaces the vanilla result slots of {@code menu}. Returns how many were replaced. Safe to call twice. */
    public static int install(AbstractContainerMenu menu, ServerPlayer player) {
        if (!ArchiveConfig.CRAFT_LOCK.get()) {
            return 0;
        }
        CraftingContainer grid = null;
        for (Slot slot : menu.slots) {
            if (slot.container instanceof CraftingContainer found) {
                grid = found;
                break;
            }
        }
        if (grid == null) {
            return 0;
        }
        int replaced = 0;
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            if (slot.getClass() == ResultSlot.class) {
                LockedResultSlot locked = new LockedResultSlot(player, grid, slot.container, slot.getContainerSlot(), slot.x, slot.y);
                locked.index = slot.index;
                menu.slots.set(i, locked);
                replaced++;
            }
        }
        return replaced;
    }

    private CraftingLock() {
    }
}
