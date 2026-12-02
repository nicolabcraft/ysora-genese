package fr.galacticscience.gscore.side;

import java.util.Arrays;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

/**
 * The mode of each of the six faces of a machine, for each channel. Faces are stored relative to the facing of the block, so a
 * machine that is turned keeps the same configuration: 0 front, 1 right, 2 back, 3 left, 4 top, 5 bottom. A block without a
 * facing is read as if it faced north.
 */
public final class SideConfig {
    public static final int FACES = 6;
    private static final String KEY = "Sides";
    /** The thirteenth bit of the packed value of a channel: automatic ejection switched off. Zero means on, as it always was. */
    private static final int EJECT_OFF = 1 << (FACES * 2);

    private final SideSpec spec;
    private final SideMode[][] modes = new SideMode[SideChannel.values().length][FACES];
    private final boolean[] ejectOff = new boolean[SideChannel.values().length];

    public SideConfig(SideSpec spec) {
        this.spec = spec;
        reset();
    }

    public SideSpec spec() {
        return spec;
    }

    /** Back to the default of the machine on every face. */
    public void reset() {
        for (SideChannel channel : SideChannel.values()) {
            Arrays.fill(modes[channel.ordinal()], spec.defaultMode(channel));
        }
        Arrays.fill(ejectOff, false);
    }

    /** Whether a face of this channel set to a single direction output pushes by itself. On unless the player switched it off. */
    public boolean autoEject(SideChannel channel) {
        return !ejectOff[channel.ordinal()];
    }

    /** Switches the automatic ejection of a channel, if the machine has any. */
    public void setAutoEject(SideChannel channel, boolean on) {
        if (spec.canEject(channel)) {
            ejectOff[channel.ordinal()] = !on;
        }
    }

    /** Puts one face to zero: closed when the machine allows it, its default otherwise. */
    public void clear(SideChannel channel, int face) {
        if (face >= 0 && face < FACES && spec.has(channel)) {
            modes[channel.ordinal()][face] = spec.allows(channel, SideMode.OFF) ? SideMode.OFF : spec.defaultMode(channel);
        }
    }

    /** Closes every face of a channel (see {@link #clear}). */
    public void clearAll(SideChannel channel) {
        for (int face = 0; face < FACES; face++) {
            clear(channel, face);
        }
    }

    /** Every face of a channel and its ejection back to what the machine did before faces could be set. */
    public void restoreDefaults(SideChannel channel) {
        Arrays.fill(modes[channel.ordinal()], spec.defaultMode(channel));
        ejectOff[channel.ordinal()] = false;
    }

    /** The face of the block, from 0 to 5, that {@code side} of the world is, for a block that looks towards {@code facing}. */
    public static int face(Direction facing, Direction side) {
        if (side == Direction.UP) {
            return 4;
        }
        if (side == Direction.DOWN) {
            return 5;
        }
        Direction forward = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        return (side.get2DDataValue() - forward.get2DDataValue()) & 3;
    }

    /** The world side that face {@code face} is, the opposite of {@link #face}. */
    public static Direction side(Direction facing, int face) {
        if (face == 4) {
            return Direction.UP;
        }
        if (face == 5) {
            return Direction.DOWN;
        }
        Direction forward = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        return Direction.from2DDataValue(forward.get2DDataValue() + face);
    }

    public SideMode mode(SideChannel channel, int face) {
        return modes[channel.ordinal()][face];
    }

    /** The mode of the world side {@code side}, or null when there is no side (a caller that is not a pipe: unrestricted). */
    @Nullable
    public SideMode mode(SideChannel channel, Direction facing, @Nullable Direction side) {
        return side == null ? null : mode(channel, face(facing, side));
    }

    /** Sets a mode if the machine allows it. */
    public void set(SideChannel channel, int face, SideMode mode) {
        if (face >= 0 && face < FACES && spec.allows(channel, mode)) {
            modes[channel.ordinal()][face] = mode;
        }
    }

    /** Moves a face to the next (or previous) mode the machine allows. */
    public void cycle(SideChannel channel, int face, boolean backwards) {
        if (face >= 0 && face < FACES && spec.has(channel)) {
            set(channel, face, spec.next(channel, mode(channel, face), backwards));
        }
    }

    /** The six faces of a channel as two bits each, then the ejection switch, for the data slots of a menu. */
    public int pack(SideChannel channel) {
        int packed = ejectOff[channel.ordinal()] ? EJECT_OFF : 0;
        for (int face = 0; face < FACES; face++) {
            packed |= mode(channel, face).ordinal() << (face * 2);
        }
        return packed;
    }

    /** Reads what {@link #pack} made. A mode the machine does not allow falls back to its default. */
    public void unpack(SideChannel channel, int packed) {
        ejectOff[channel.ordinal()] = spec.canEject(channel) && (packed & EJECT_OFF) != 0;
        for (int face = 0; face < FACES; face++) {
            SideMode mode = SideMode.byId(packed >> (face * 2));
            modes[channel.ordinal()][face] = spec.allows(channel, mode) ? mode : spec.defaultMode(channel);
        }
    }

    public void save(CompoundTag tag) {
        CompoundTag sides = new CompoundTag();
        for (SideChannel channel : SideChannel.values()) {
            if (spec.has(channel)) {
                sides.putInt(channel.key(), pack(channel));
            }
        }
        tag.put(KEY, sides);
    }

    /** Missing data (a block saved before faces could be set) leaves the defaults. */
    public void load(CompoundTag tag) {
        reset();
        if (!tag.contains(KEY)) {
            return;
        }
        CompoundTag sides = tag.getCompound(KEY);
        for (SideChannel channel : SideChannel.values()) {
            if (spec.has(channel) && sides.contains(channel.key())) {
                unpack(channel, sides.getInt(channel.key()));
            }
        }
    }
}
