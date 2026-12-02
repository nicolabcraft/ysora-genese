package fr.galacticscience.gscore.menu;

import java.util.List;
import java.util.Optional;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.core.GenesisCoreBlockEntity;
import fr.galacticscience.gscore.core.GenesisInventory;
import fr.galacticscience.gscore.core.StageRequirement;
import fr.galacticscience.gscore.core.StageRequirements;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModMenus;
import fr.galacticscience.gscore.side.MachineSides;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The screen of the Genesis Core, three tabs on one menu: the stage, the effects in force, and the hold (36 slots that only
 * take what the next stage asks for and give nothing back). The slots of the hold are always there; only the tab chosen on the
 * client makes them visible. What the next stage asks for is a datapack, so the server sends it once per stage.
 */
public class CoreMenu extends MachineMenu {
    public static final int HEIGHT = 240;
    public static final int VAULT_COLUMNS = 9;
    public static final int VAULT_X = 9;
    public static final int VAULT_Y = 57;

    public static final int TAB_STAGE = 0;
    public static final int TAB_EFFECTS = 1;
    public static final int TAB_VAULT = 2;

    public static final int STAGE = 0;
    /** Ticks of the running sequence, 0 when idle. */
    public static final int PROGRESS = 1;
    /** Ticks of the sequence towards the next stage. */
    public static final int DURATION = 2;
    public static final int ENERGY = 3;
    public static final int ENERGY_NEEDED = 4;
    /** First of {@link PlanetEffects#COUNT} effect codes. */
    public static final int EFFECTS = 5;
    private static final int VALUES = EFFECTS + PlanetEffects.COUNT;

    /** The requirement as the client knows it. The server never reads it. */
    private static final class Box implements Supplier<StageRequirement> {
        @Nullable
        private StageRequirement requirement;
        private boolean known;

        @Override
        public StageRequirement get() {
            return requirement;
        }
    }

    private final Box box;
    private final GenesisInventory hold;
    @Nullable
    private final ServerPlayer viewer;
    @Nullable
    private final GenesisCoreBlockEntity core;
    private boolean sent;
    @Nullable
    private StageRequirement sentRequirement;
    private int tab = TAB_STAGE;

    /** Client side: the hold is a copy that follows the requirement the server sent. */
    public CoreMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, pos, new Box());
    }

    private CoreMenu(int containerId, Inventory inventory, BlockPos pos, Box box) {
        this(containerId, inventory, ContainerLevelAccess.create(inventory.player.level(), pos), box,
                new GenesisInventory(GenesisCoreBlockEntity.SLOTS, box, () -> { }), WideData.client(VALUES + 3), null, null);
    }

    /** Server side: the hold is the inventory of the core itself. */
    public CoreMenu(int containerId, Inventory inventory, GenesisCoreBlockEntity core) {
        this(containerId, inventory, ContainerLevelAccess.create(core.getLevel(), core.getBlockPos()), new Box(),
                core.getInventory(), serverData(core), inventory.player instanceof ServerPlayer player ? player : null, core);
    }

    private CoreMenu(int containerId, Inventory inventory, ContainerLevelAccess access, Box box, GenesisInventory hold,
            WideData data, @Nullable ServerPlayer viewer, @Nullable GenesisCoreBlockEntity core) {
        super(ModMenus.GENESIS_CORE.get(), containerId, ModBlocks.GENESIS_CORE.get(), access, data);
        this.box = box;
        this.hold = hold;
        this.viewer = viewer;
        this.core = core;
        initSides(MachineSides.CORE, VALUES, core);
        for (int slot = 0; slot < GenesisCoreBlockEntity.SLOTS; slot++) {
            addSlot(new HoldSlot(hold, slot, VAULT_X + slot % VAULT_COLUMNS * 18, VAULT_Y + slot / VAULT_COLUMNS * 18));
        }
        addPlayerSlots(inventory, HEIGHT);
    }

    private static WideData serverData(GenesisCoreBlockEntity core) {
        IntSupplier[] sources = new IntSupplier[VALUES];
        sources[STAGE] = () -> GenesisApi.getStage(core.getLevel().getServer());
        sources[PROGRESS] = core::getProgress;
        sources[DURATION] = () -> next(core) == null ? 0 : next(core).duration();
        sources[ENERGY] = () -> core.getEnergy().getEnergyStored();
        sources[ENERGY_NEEDED] = () -> next(core) == null ? 0 : next(core).energy();
        for (int effect = 0; effect < PlanetEffects.COUNT; effect++) {
            int which = effect;
            sources[EFFECTS + effect] = () -> PlanetEffects.code(which, GenesisApi.getStage(core.getLevel().getServer()),
                    core.getLevel().getServer());
        }
        return WideData.server(sideValues(core, sources));
    }

    @Nullable
    private static StageRequirement next(GenesisCoreBlockEntity core) {
        return StageRequirements.forStage(GenesisApi.getStage(core.getLevel().getServer()) + 1);
    }

    /** What the next stage asks for, null when none (last stage reached, or nothing defined). Client side. */
    @Nullable
    public StageRequirement requirement() {
        return box.requirement;
    }

    /** True once the server has said what the next stage asks for. Client side. */
    public boolean requirementKnown() {
        return box.known;
    }

    public void setRequirement(@Nullable StageRequirement requirement) {
        box.requirement = requirement;
        box.known = true;
    }

    public int tab() {
        return tab;
    }

    public void setTab(int tab) {
        this.tab = tab;
    }

    /** The items held, in slot order. */
    public List<ItemStack> held() {
        return hold.contents();
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (viewer != null && core != null) {
            StageRequirement now = next(core);
            if (!sent || now != sentRequirement) {
                sent = true;
                sentRequirement = now;
                PacketDistributor.sendToPlayer(viewer, new MenuNetwork.CoreRequirement(containerId, Optional.ofNullable(now)));
            }
        }
    }

    /** Nothing comes out of the hold. Shift click on an inventory slot puts in what the next stage still asks for. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < GenesisCoreBlockEntity.SLOTS) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        ItemStack rest = ItemHandlerHelper.insertItemStacked(hold, stack.copy(), false);
        int moved = stack.getCount() - rest.getCount();
        if (moved <= 0) {
            return ItemStack.EMPTY;
        }
        stack.shrink(moved);
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    /** A slot of the hold: it takes what the stage still asks for, up to the amount asked, and nothing can be taken out. */
    private final class HoldSlot extends SlotItemHandler {
        HoldSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean isActive() {
            return tab == TAB_VAULT && !sidesOpen();
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            int accepted = stack.getCount() - getItemHandler().insertItem(getSlotIndex(), stack, true).getCount();
            return getItem().getCount() + accepted;
        }
    }
}
