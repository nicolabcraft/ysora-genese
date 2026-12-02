package fr.galacticscience.gscore.menu;

import java.util.function.IntSupplier;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.side.SideChannel;
import fr.galacticscience.gscore.side.SideConfig;
import fr.galacticscience.gscore.side.SideHost;
import fr.galacticscience.gscore.side.SideSpec;
import net.minecraft.core.Direction;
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
 *
 * <p>It also carries the configuration of the faces. The last three values of the data are the packed modes of the item, fluid
 * and energy channels (see {@link #sideValues}); a click on a button of the screen cycles one face on the server.
 */
public abstract class MachineMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;
    private final Block block;
    private final WideData data;
    private SideSpec sideSpec;
    private int sideBase;
    @Nullable
    private SideHost sideHost;
    private SideConfig sides;
    private boolean sidesOpen;

    protected MachineMenu(MenuType<?> type, int containerId, Block block, ContainerLevelAccess access, WideData data) {
        super(type, containerId);
        this.access = access;
        this.block = block;
        this.data = data;
        addDataSlots(data);
    }

    /**
     * Declares the faces of the machine. {@code firstValue} is the index of the first of the three side values in the data;
     * {@code host} is the block entity on the server and null on the client.
     */
    protected final void initSides(SideSpec spec, int firstValue, @Nullable SideHost host) {
        this.sideSpec = spec;
        this.sideBase = firstValue;
        this.sideHost = host;
        this.sides = host != null ? host.getSides() : new SideConfig(spec);
    }

    /** The suppliers of the three side values, to put after the ones of the machine in {@link WideData#server}. */
    protected static IntSupplier[] sideValues(SideHost host, IntSupplier... machine) {
        IntSupplier[] all = new IntSupplier[machine.length + SideChannel.values().length];
        System.arraycopy(machine, 0, all, 0, machine.length);
        for (SideChannel channel : SideChannel.values()) {
            all[machine.length + channel.ordinal()] = () -> host.getSides().pack(channel);
        }
        return all;
    }

    /** The slots of the player: 27 inventory slots then the hotbar, under a machine screen {@code imageHeight} pixels high. */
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

    // ---- faces

    public final SideSpec sideSpec() {
        return sideSpec;
    }

    /** The configuration of the faces. On the client it follows the data the server sends: call {@link #refreshSides} first. */
    public final SideConfig sides() {
        return sides;
    }

    /** Client side: reads the packed modes the server sent. */
    public final void refreshSides() {
        if (sideHost == null) {
            for (SideChannel channel : SideChannel.values()) {
                if (sideSpec.has(channel)) {
                    sides.unpack(channel, data.value(sideBase + channel.ordinal()));
                }
            }
        }
    }

    /** Client side: whether the faces panel is open, which hides the slots of the machine. */
    public final boolean sidesOpen() {
        return sidesOpen;
    }

    public final void setSidesOpen(boolean open) {
        this.sidesOpen = open;
    }

    /** The id of the button that cycles {@code face} of {@code channel}. */
    public static int sideButton(SideChannel channel, int face, boolean backwards) {
        return ((channel.ordinal() * SideConfig.FACES + face) << 1) | (backwards ? 1 : 0);
    }

    /** Server side: a click on a face button of the screen. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (sideHost == null || id < 0) {
            return false;
        }
        int channelIndex = (id >> 1) / SideConfig.FACES;
        int face = (id >> 1) % SideConfig.FACES;
        if (channelIndex >= SideChannel.values().length || !stillValid(player)) {
            return false;
        }
        SideChannel channel = SideChannel.values()[channelIndex];
        if (!sideSpec.has(channel)) {
            return false;
        }
        sides.cycle(channel, face, (id & 1) != 0);
        sideHost.sidesChanged();
        return true;
    }

    /** The way the machine looks, to name its faces on the screen. North when unknown. */
    public Direction facing() {
        return sideHost != null ? sideHost.getFacing() : Direction.NORTH;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, block);
    }
}
