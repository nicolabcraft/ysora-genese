package fr.galacticscience.gscore.menu;

import fr.galacticscience.gscore.oxygen.OxygenConfig;
import fr.galacticscience.gscore.oxygen.OxygenRegistry;
import fr.galacticscience.gscore.oxygen.StellarHarvesterBlockEntity;
import fr.galacticscience.gscore.registry.ModMenus;
import fr.galacticscience.gscore.side.MachineSides;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The screen of the Stellar Harvester: one slot for the Star Shard, what is left in it and what it gives. */
public class HarvesterMenu extends MachineMenu {
    public static final int HEIGHT = 192;
    public static final int SHARD_X = 21;
    public static final int SHARD_Y = 51;

    /** FE left in the shard. */
    public static final int REMAINING = 0;
    /** FE a new shard holds. */
    public static final int TOTAL = 1;
    /** FE given per tick. */
    public static final int RATE = 2;
    public static final int MACHINES = 3;
    /** 0 no shard, 1 spent shard, 2 live shard. */
    public static final int STATE = 4;
    public static final int MAX_OUTPUT = 5;
    public static final int RADIUS = 6;
    private static final int VALUES = 7;
    /** The three values of the faces come right after. */

    /** Client side: the block position comes from the opening packet. */
    public HarvesterMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenus.HARVESTER.get(), containerId, OxygenRegistry.STELLAR_HARVESTER.get(),
                ContainerLevelAccess.create(inventory.player.level(), pos), WideData.client(VALUES + 3));
        initSides(MachineSides.HARVESTER, VALUES, null);
        addSlot(new ShardSlot(new SimpleContainer(1)));
        addPlayerSlots(inventory, HEIGHT);
    }

    /** Server side: the slot works on the shard the harvester really keeps. */
    public HarvesterMenu(int containerId, Inventory inventory, StellarHarvesterBlockEntity harvester) {
        super(ModMenus.HARVESTER.get(), containerId, OxygenRegistry.STELLAR_HARVESTER.get(),
                ContainerLevelAccess.create(harvester.getLevel(), harvester.getBlockPos()),
                WideData.server(sideValues(harvester,
                        () -> (int) Math.min(Integer.MAX_VALUE, harvester.remainingEnergy()),
                        OxygenConfig.SHARD_TOTAL_ENERGY::get,
                        harvester::getRate,
                        harvester::getTargetCount,
                        harvester::getShardState,
                        OxygenConfig.HARVESTER_MAX_OUTPUT_PER_TICK::get,
                        OxygenConfig.HARVESTER_RADIUS::get)));
        initSides(MachineSides.HARVESTER, VALUES, harvester);
        addSlot(new ShardSlot(new BlockSlots(1, slot -> harvester.getShard(), (slot, stack) -> harvester.setShard(stack),
                harvester::setChanged, player -> !harvester.isRemoved())));
        addPlayerSlots(inventory, HEIGHT);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, slots.size(), true) : moveItemStackTo(stack, 0, 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    /** Only a Star Shard, one at a time. */
    private final class ShardSlot extends Slot {
        ShardSlot(Container container) {
            super(container, 0, SHARD_X, SHARD_Y);
        }

        @Override
        public boolean isActive() {
            return !sidesOpen();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.is(OxygenRegistry.STELLAR_SHARD.get()) && stack.getMaxDamage() > 0;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
