package fr.galacticscience.gscore.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.Block;

/**
 * Base of the machine menus: the player inventory at the place the background textures draw it, the data slots and the
 * distance check. Machine slots are added first by the subclass, the player slots come after them.
 */
public abstract class MachineMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;
    private final Block block;
    private final WideData data;

    protected MachineMenu(MenuType<?> type, int containerId, Block block, ContainerLevelAccess access, WideData data) {
        super(type, containerId);
        this.access = access;
        this.block = block;
        this.data = data;
        addDataSlots(data);
    }

    /** The 27 inventory slots then the hotbar, under a machine screen {@code imageHeight} pixels high. */
    protected final void addPlayerSlots(Inventory inventory, int imageHeight) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 9 + column * 18, imageHeight - 81 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 9 + column * 18, imageHeight - 23));
        }
    }

    /** Value number {@code index} of the data of the machine, on both sides. */
    public final int value(int index) {
        return data.value(index);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, block);
    }
}
