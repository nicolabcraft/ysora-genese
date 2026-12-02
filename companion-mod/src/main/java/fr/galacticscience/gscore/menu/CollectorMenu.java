package fr.galacticscience.gscore.menu;

import fr.galacticscience.gscore.oxygen.OxygenCollectorBlockEntity;
import fr.galacticscience.gscore.oxygen.OxygenConfig;
import fr.galacticscience.gscore.oxygen.OxygenRegistry;
import fr.galacticscience.gscore.registry.ModMenus;
import fr.galacticscience.gscore.side.MachineSides;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;

/** The screen of the Oxygen Collector: no slot, only what it sees, makes and holds. */
public class CollectorMenu extends MachineMenu {
    public static final int HEIGHT = 192;

    public static final int LEAVES = 0;
    public static final int ENERGY = 1;
    public static final int ENERGY_MAX = 2;
    /** mB of oxygen in the tank. */
    public static final int TANK = 3;
    public static final int TANK_MAX = 4;
    /** 0 running, 1 no leaf, 2 stopped, 3 oxygen fluid missing. */
    public static final int STATUS = 5;
    /** mB per leaf and per tick, in ten thousandths. */
    public static final int PER_LEAF = 6;
    /** FE per tick while running. */
    public static final int COST = 7;
    /** Half side of the cube of leaves. */
    public static final int RADIUS = 8;
    private static final int VALUES = 9;

    public CollectorMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenus.COLLECTOR.get(), containerId, OxygenRegistry.OXYGEN_COLLECTOR.get(),
                ContainerLevelAccess.create(inventory.player.level(), pos), WideData.client(VALUES + 3));
        initSides(MachineSides.COLLECTOR, VALUES, null);
        addPlayerSlots(inventory, HEIGHT);
    }

    public CollectorMenu(int containerId, Inventory inventory, OxygenCollectorBlockEntity collector) {
        super(ModMenus.COLLECTOR.get(), containerId, OxygenRegistry.OXYGEN_COLLECTOR.get(),
                ContainerLevelAccess.create(collector.getLevel(), collector.getBlockPos()),
                WideData.server(sideValues(collector,
                        collector::getLeaves,
                        () -> collector.getEnergy().getEnergyStored(),
                        () -> collector.getEnergy().getMaxEnergyStored(),
                        collector::getTankAmount,
                        () -> collector.getTank().getTankCapacity(0),
                        collector::getStatus,
                        () -> (int) Math.round(OxygenConfig.COLLECTOR_OXYGEN_PER_LEAF_PER_TICK.get() * 10_000),
                        OxygenConfig.COLLECTOR_ENERGY_PER_TICK::get,
                        OxygenConfig.COLLECTOR_RADIUS::get)));
        initSides(MachineSides.COLLECTOR, VALUES, collector);
        addPlayerSlots(inventory, HEIGHT);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
