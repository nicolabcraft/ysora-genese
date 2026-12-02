package fr.galacticscience.gscore.side;

import java.util.Arrays;

/**
 * What a kind of machine lets the player configure: for each channel, the modes that make sense and the one every face starts
 * with (the behaviour the machine had before faces could be configured). A channel with no allowed mode is not shown.
 */
public final class SideSpec {
    private final boolean rotates;
    private final int[] allowed = new int[SideChannel.values().length];
    private final SideMode[] defaults = new SideMode[SideChannel.values().length];

    /** @param rotates true when the block has a facing, so that its faces are named front, back... and turn with it */
    public SideSpec(boolean rotates) {
        this.rotates = rotates;
        Arrays.fill(defaults, SideMode.OFF);
    }

    /** Allows {@code defaultMode} and the other {@code modes} for the channel; every face starts with {@code defaultMode}. */
    public SideSpec with(SideChannel channel, SideMode defaultMode, SideMode... modes) {
        int mask = defaultMode.bit();
        for (SideMode mode : modes) {
            mask |= mode.bit();
        }
        allowed[channel.ordinal()] = mask;
        defaults[channel.ordinal()] = defaultMode;
        return this;
    }

    /** True when the faces turn with the block (named front, right...) and are not fixed to the compass. */
    public boolean rotates() {
        return rotates;
    }

    public boolean has(SideChannel channel) {
        return allowed[channel.ordinal()] != 0;
    }

    /** True when the machine can push this channel out by itself on a face set to a single direction output. Energy never ejects. */
    public boolean canEject(SideChannel channel) {
        return channel != SideChannel.ENERGY && allows(channel, SideMode.OUTPUT);
    }

    public boolean allows(SideChannel channel, SideMode mode) {
        return (allowed[channel.ordinal()] & mode.bit()) != 0;
    }

    public SideMode defaultMode(SideChannel channel) {
        return defaults[channel.ordinal()];
    }

    /** The next allowed mode after {@code mode} (or the previous one), skipping the ones this machine cannot use. */
    public SideMode next(SideChannel channel, SideMode mode, boolean backwards) {
        int count = SideMode.values().length;
        for (int step = 1; step <= count; step++) {
            SideMode candidate = SideMode.byId(mode.ordinal() + (backwards ? count - step : step));
            if (allows(channel, candidate)) {
                return candidate;
            }
        }
        return mode;
    }
}
