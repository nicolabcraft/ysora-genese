package fr.galacticscience.gscore.oxygen;

/**
 * The rhythm of an air alarm, the same on the server (the alarm lamps toggle their light with it) and on the client (the red tint of
 * the light of the room swells with it), both read from the game time so that the lamps and the room pulse together. Alert levels are
 * those of {@link AirAlarmNetwork}: 1 oxygen low, 2 air leak, 3 oxygen out. Nothing here touches the client.
 */
public final class AlarmPulse {
    /** Ticks of one full pulse, by level: 2 s for a leak, 1.5 s with no oxygen left (the length of their sirens), 2.4 s for low oxygen. */
    private static final int[] PERIOD = {20, 48, 40, 30};

    public static int period(int level) {
        return PERIOD[Math.max(0, Math.min(level, PERIOD.length - 1))];
    }

    /** True during the bright half of the pulse at {@code gameTime} (the middle half of the period, where the swell is above one half). */
    public static boolean bright(int level, long gameTime) {
        int period = period(level);
        int tick = Math.floorMod(gameTime, period);
        return tick >= period / 4 && tick < period * 3 / 4;
    }

    /** Smooth 0..1 swell of the same pulse: 0 at the start of the period, 1 in the middle of the bright half. */
    public static float swell(int level, double gameTime) {
        int period = period(level);
        double phase = (gameTime - Math.floor(gameTime / period) * period) / period;
        return (float) (0.5 - 0.5 * Math.cos(phase * Math.PI * 2.0));
    }

    /**
     * The same pulse as a flash, like the alarm lights of a film: 0 outside the bright half, 1 inside it, with a ramp of
     * {@value #RAMP} ticks on each side so the edges do not tear. The room is normal between two flashes, not half red.
     */
    public static float flash(int level, double gameTime) {
        int period = period(level);
        double tick = gameTime - Math.floor(gameTime / period) * period;
        double start = period / 4;
        double end = period * 3 / 4;
        if (tick < start - RAMP || tick >= end + RAMP) {
            return 0.0F;
        }
        if (tick < start) {
            return (float) ((tick - (start - RAMP)) / RAMP);
        }
        if (tick >= end) {
            return (float) (1.0 - (tick - end) / RAMP);
        }
        return 1.0F;
    }

    /** Ticks of the soft edge of a {@link #flash}. */
    private static final double RAMP = 1.5;

    private AlarmPulse() {
    }
}
