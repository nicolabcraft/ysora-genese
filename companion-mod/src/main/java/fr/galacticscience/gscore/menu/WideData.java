package fr.galacticscience.gscore.menu;

import java.util.function.IntSupplier;

import net.minecraft.world.inventory.ContainerData;

/**
 * Menu data of full 32 bit values. A vanilla {@link ContainerData} slot travels as a short, so each value is cut in two
 * slots (low and high half). On the server the values come from suppliers, on the client the halves are stored as they
 * arrive and put back together by {@link #value(int)}.
 */
public final class WideData implements ContainerData {
    private final IntSupplier[] sources;
    private final int[] halves;

    private WideData(IntSupplier[] sources, int count) {
        this.sources = sources;
        this.halves = new int[count * 2];
    }

    /** Server side: one supplier per value. */
    public static WideData server(IntSupplier... sources) {
        return new WideData(sources, sources.length);
    }

    /** Client side: room for {@code count} values. */
    public static WideData client(int count) {
        return new WideData(null, count);
    }

    /** Value number {@code index}, whole. */
    public int value(int index) {
        if (sources != null) {
            return sources[index].getAsInt();
        }
        return (halves[index * 2] & 0xFFFF) | ((halves[index * 2 + 1] & 0xFFFF) << 16);
    }

    @Override
    public int get(int slot) {
        if (sources != null) {
            int value = sources[slot >> 1].getAsInt();
            return (slot & 1) == 0 ? value & 0xFFFF : value >>> 16;
        }
        return halves[slot];
    }

    @Override
    public void set(int slot, int value) {
        if (sources == null) {
            halves[slot] = value & 0xFFFF;
        }
    }

    @Override
    public int getCount() {
        return halves.length;
    }
}
