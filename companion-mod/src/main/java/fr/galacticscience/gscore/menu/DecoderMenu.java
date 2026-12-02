package fr.galacticscience.gscore.menu;

import fr.galacticscience.gscore.archive.DecoderBlockEntity;
import fr.galacticscience.gscore.archive.DecodingRegistry;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModMenus;
import fr.galacticscience.gscore.side.MachineSides;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.Predicate;

/** The screen of the Decoder: the fragment to decode, the result, progress, energy and the last research found. */
public class DecoderMenu extends MachineMenu {
    public static final int HEIGHT = 192;
    public static final int INPUT_X = 21;
    public static final int INPUT_Y = 49;
    public static final int OUTPUT_X = 81;
    public static final int OUTPUT_Y = 49;

    /** Progress of the running decoding, 0 to 100. */
    public static final int PROGRESS = 0;
    public static final int ENERGY = 1;
    public static final int CAPACITY = 2;
    /** One of the {@code STATUS_} values of the block entity. */
    public static final int STATUS = 3;
    /** FE of a whole decoding of what is in the input slot. */
    public static final int NEEDED = 4;
    private static final int VALUES = 5;

    private final ServerPlayer viewer;
    private final DecoderBlockEntity decoder;
    private String sentResearch;
    private String lastResearch = "";

    /** Client side: the Decoder datapack lives on the server, so any item may be tried and the server decides. */
    public DecoderMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenus.DECODER.get(), containerId, ModBlocks.DECODER.get(),
                ContainerLevelAccess.create(inventory.player.level(), pos), WideData.client(VALUES + 3));
        initSides(MachineSides.DECODER, VALUES, null);
        this.viewer = null;
        this.decoder = null;
        addMachineSlots(new SimpleContainer(2), stack -> true);
        addPlayerSlots(inventory, HEIGHT);
    }

    public DecoderMenu(int containerId, Inventory inventory, DecoderBlockEntity decoder) {
        super(ModMenus.DECODER.get(), containerId, ModBlocks.DECODER.get(),
                ContainerLevelAccess.create(decoder.getLevel(), decoder.getBlockPos()),
                WideData.server(sideValues(decoder,
                        decoder::getProgressPercent,
                        decoder::getEnergy,
                        decoder::getCapacity,
                        () -> decoder.getStatus((ServerLevel) decoder.getLevel()),
                        decoder::getEnergyNeeded)));
        initSides(MachineSides.DECODER, VALUES, decoder);
        this.viewer = inventory.player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
        this.decoder = decoder;
        addMachineSlots(new BlockSlots(2,
                slot -> slot == 0 ? decoder.getInput() : decoder.getOutput(),
                (slot, stack) -> {
                    if (slot == 0) {
                        decoder.setInput(stack);
                    } else {
                        decoder.setOutput(stack);
                    }
                },
                decoder::setChanged, player -> !decoder.isRemoved()),
                stack -> DecodingRegistry.find(stack) != null);
        addPlayerSlots(inventory, HEIGHT);
    }

    private void addMachineSlots(Container container, Predicate<ItemStack> accepted) {
        addSlot(new Slot(container, 0, INPUT_X, INPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return accepted.test(stack);
            }

            @Override
            public boolean isActive() {
                return !sidesOpen();
            }
        });
        addSlot(new Slot(container, 1, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean isActive() {
                return !sidesOpen();
            }
        });
    }

    /** Title key of the last research found, empty when none yet. */
    public String lastResearch() {
        return lastResearch;
    }

    /** Client side: the server tells the last research found. */
    public void setLastResearch(String key) {
        this.lastResearch = key;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (viewer != null && decoder != null && !decoder.getLastResearch().equals(sentResearch)) {
            sentResearch = decoder.getLastResearch();
            PacketDistributor.sendToPlayer(viewer, new MenuNetwork.DecoderInfo(containerId, sentResearch));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < 2 ? moveItemStackTo(stack, 2, slots.size(), true) : moveItemStackTo(stack, 0, 1, false);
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
}
