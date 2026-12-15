package fr.galacticscience.gscore.suit;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * The space equipment page: the four pieces of the Ad Astra suit and the two oxygen tanks, above the inventory of the player.
 *
 * <p>The pieces stay in the real armor slots of the player (so nothing changes for Ad Astra or any other mod): the page only
 * shows those slots and refuses anything but a piece of the suit. The tanks live in the attachment {@link SuitRegistry#TANKS}
 * of the player; on the server the slots edit it directly, on the client they hold what the server sends.
 */
public class SuitMenu extends AbstractContainerMenu {
    public static final int HEIGHT = 208;

    /** Slots 0 to 3: head, chest, legs, feet. Slots 4 and 5: the tanks. Then the 27 slots of the inventory and the hotbar. */
    public static final int ARMOR_FIRST = 0;
    public static final int TANK_FIRST = 4;
    public static final int INVENTORY_FIRST = 6;
    public static final int INVENTORY_END = 33;
    public static final int HOTBAR_END = 42;

    /** Where the slots sit on the screen. */
    public static final int ARMOR_X = 9;
    public static final int ARMOR_Y = 44;
    public static final int TANK_X = 102;
    public static final int TANK_Y = 50;
    public static final int TANK_STEP = 20;

    private static final ResourceLocation[] EMPTY_ICONS = {
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_helmet"),
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_chestplate"),
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_leggings"),
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_boots")};

    private final Player owner;

    /** Client side: the slots start empty and the server fills them. */
    public SuitMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(SuitTanks.SLOTS));
    }

    public SuitMenu(int containerId, Inventory inventory, Container tanks) {
        super(SuitRegistry.MENU.get(), containerId);
        this.owner = inventory.player;
        for (int i = 0; i < SpaceSuitCompat.SLOTS.length; i++) {
            EquipmentSlot slot = SpaceSuitCompat.SLOTS[i];
            addSlot(new PieceSlot(inventory, 36 + slot.getIndex(), ARMOR_X, ARMOR_Y + i * 18, slot, i, owner));
        }
        for (int i = 0; i < SuitTanks.SLOTS; i++) {
            addSlot(new TankSlot(tanks, i, TANK_X, TANK_Y + i * TANK_STEP));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 9 + column * 18, HEIGHT - 81 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 9 + column * 18, HEIGHT - 23));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && !player.isRemoved();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < INVENTORY_FIRST) {
            if (!moveItemStackTo(stack, INVENTORY_FIRST, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            boolean moved = false;
            if (stack.getItem() instanceof SuitTankItem) {
                moved = moveItemStackTo(stack, TANK_FIRST, TANK_FIRST + SuitTanks.SLOTS, false);
            } else if (SpaceSuitCompat.isSuit(stack)) {
                for (int i = 0; i < SpaceSuitCompat.SLOTS.length && !moved; i++) {
                    if (SpaceSuitCompat.fits(stack, SpaceSuitCompat.SLOTS[i]) && !slots.get(ARMOR_FIRST + i).hasItem()) {
                        moved = moveItemStackTo(stack, ARMOR_FIRST + i, ARMOR_FIRST + i + 1, false);
                    }
                }
            }
            if (!moved) {
                moved = index < INVENTORY_END
                        ? moveItemStackTo(stack, INVENTORY_END, HOTBAR_END, false)
                        : moveItemStackTo(stack, INVENTORY_FIRST, INVENTORY_END, false);
            }
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }

    // ------------------------------------------------------------------ slots

    /** A real armor slot of the player that only takes the matching piece of the suit. */
    private static final class PieceSlot extends Slot {
        private final EquipmentSlot equipment;
        private final int icon;
        private final Player player;

        PieceSlot(Container container, int index, int x, int y, EquipmentSlot equipment, int icon, Player player) {
            super(container, index, x, y);
            this.equipment = equipment;
            this.icon = icon;
            this.player = player;
        }

        @Override
        public void setByPlayer(ItemStack newStack, ItemStack oldStack) {
            player.onEquipItem(equipment, oldStack, newStack);
            super.setByPlayer(newStack, oldStack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return SpaceSuitCompat.fits(stack, equipment);
        }

        @Override
        public boolean mayPickup(Player player) {
            ItemStack stack = getItem();
            return (stack.isEmpty() || player.isCreative() || !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
                    && super.mayPickup(player);
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return Pair.of(InventoryMenu.BLOCK_ATLAS, EMPTY_ICONS[icon]);
        }
    }

    /** A tank slot: one oxygen tank at most. */
    private static final class TankSlot extends Slot {
        TankSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof SuitTankItem;
        }
    }

    /** Server side: the two tank slots as a container that reads and writes the attachment of the player. */
    public static final class TankContainer implements Container {
        private final Player player;

        public TankContainer(Player player) {
            this.player = player;
        }

        private NonNullList<ItemStack> list() {
            return SuitTanks.of(player).stacks();
        }

        @Override
        public int getContainerSize() {
            return SuitTanks.SLOTS;
        }

        @Override
        public boolean isEmpty() {
            return SuitTanks.peek(player).isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return list().get(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack removed = ContainerHelper.removeItem(list(), slot, amount);
            if (!removed.isEmpty()) {
                setChanged();
            }
            return removed;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ContainerHelper.takeItem(list(), slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            list().set(slot, stack);
            setChanged();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            SuitTanks.save(player, SuitTanks.of(player));
        }

        @Override
        public boolean stillValid(Player viewer) {
            return viewer == player;
        }

        @Override
        public void clearContent() {
            NonNullList<ItemStack> items = list();
            for (int i = 0; i < items.size(); i++) {
                items.set(i, ItemStack.EMPTY);
            }
            setChanged();
        }
    }
}
