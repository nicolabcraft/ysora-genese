package fr.galacticscience.gscore.intro;

import org.jetbrains.annotations.Nullable;

/**
 * Where the camera of the crash cinematic stands, and the rule that keeps it out of the ground. No Minecraft class: the client reads the
 * terrain of its own level through {@link Terrain}, and the server probe ({@code /gscore camera}) reads the real world through the same
 * interface, so the position that is tested is the position that is played.
 *
 * <p>The rule: a spot is only taken when the chunks of every column that matters are loaded (otherwise the heights are unknown and the
 * cinematic waits); the eye is {@link #MARGIN} blocks over the highest of the motion-blocking tops within {@link #REACH} blocks, and then
 * raised until the 3 x 3 x 3 cells around it hold no block at all. {@link #lift} is the same rule for a position already chosen: the
 * client calls it every tick, so nothing that appears later (the crater, the hulls written at the impact, a chunk that arrives late)
 * can leave the camera inside a block.
 */
public final class CameraSite {
    /** Blocks between the eye and the highest ground around it. */
    public static final double MARGIN = 6.0;
    /** The ground is sampled this far around the eye (blocks), every {@link #STEP} blocks. */
    public static final int REACH = 6;
    public static final int STEP = 2;
    /** The eye never climbs more than this over the ground it was computed from (a cave or a ceiling above the spot). */
    private static final int MAX_CLIMB = 48;
    /** Where the camera stands, as {sideways, back} from the crash site along the flight: far enough to see the whole ship and the parting module. */
    public static final double[][] SPOTS = {{58.0, 75.0}, {46.0, 40.0}, {36.0, 12.0}, {26.0, -6.0}};

    /** The terrain under the camera, as one side of the game reads it. */
    public interface Terrain {
        /** True when the chunk that holds the column is there and complete. */
        boolean loaded(int x, int z);

        /** The first free Y over the highest motion-blocking block of the column (the column must be loaded). */
        int top(int x, int z);

        /** True when the cell holds a block the camera must not be in (anything that blocks motion or hides the view). */
        boolean solid(int x, int y, int z);

        int minY();

        int maxY();
    }

    public record Eye(double x, double y, double z) {
    }

    private CameraSite() {
    }

    /**
     * The eye for a crash at the given column and flight heading (a Minecraft yaw in degrees), on the side of the flight path opposite to
     * the module's dome when there is one. Null when no spot has all its chunks loaded yet.
     */
    @Nullable
    public static Eye choose(Terrain terrain, int crashX, int crashY, int crashZ, float heading, boolean hasDome, int domeX, int domeZ) {
        double rad = Math.toRadians(heading);
        double dirX = -Math.sin(rad);
        double dirZ = Math.cos(rad);
        double sideX = Math.cos(rad);
        double sideZ = Math.sin(rad);
        double sign = 1.0;
        if (hasDome) {
            sign = ((domeX - crashX) * sideX + (domeZ - crashZ) * sideZ) > 0 ? -1.0 : 1.0;
        }
        for (double[] spot : SPOTS) {
            double x = crashX + 0.5 + sideX * spot[0] * sign - dirX * spot[1];
            double z = crashZ + 0.5 + sideZ * spot[0] * sign - dirZ * spot[1];
            if (!terrain.loaded(crashX, crashZ) || !aroundLoaded(terrain, floor(x), floor(z))) {
                continue;
            }
            // the crash site is the axis of the fuselage, about 5 blocks over the ground
            double wanted = Math.max(ground(terrain, floor(x), floor(z)) + MARGIN, crashY - 6 + MARGIN);
            return new Eye(x, lift(terrain, x, wanted, z), z);
        }
        return null;
    }

    /** The highest {@link Terrain#top} within {@link #REACH} blocks of the column. All the columns must be loaded. */
    public static int ground(Terrain terrain, int x, int z) {
        int top = terrain.minY();
        for (int dx = -REACH; dx <= REACH; dx += STEP) {
            for (int dz = -REACH; dz <= REACH; dz += STEP) {
                top = Math.max(top, terrain.top(x + dx, z + dz));
            }
        }
        return top;
    }

    /** True when every column {@link #ground} reads is loaded. */
    public static boolean aroundLoaded(Terrain terrain, int x, int z) {
        for (int dx = -REACH; dx <= REACH; dx += STEP) {
            for (int dz = -REACH; dz <= REACH; dz += STEP) {
                if (!terrain.loaded(x + dx, z + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** True when the 3 x 3 x 3 cells around the point hold no block the camera must not be in (the shake moves it by a fraction of a block). */
    public static boolean clear(Terrain terrain, double x, double y, double z) {
        int cx = floor(x);
        int cy = floor(y);
        int cz = floor(z);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!terrain.loaded(cx + dx, cz + dz)) {
                    continue;
                }
                for (int dy = -1; dy <= 1; dy++) {
                    if (terrain.solid(cx + dx, cy + dy, cz + dz)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * The same Y or the first one above it where the camera is clear of blocks. Never lowers the eye. When the surroundings are not loaded
     * the Y stays as it is (nothing is known there).
     */
    public static double lift(Terrain terrain, double x, double y, double z) {
        double lifted = Math.min(y, terrain.maxY() - 2);
        for (int i = 0; i < MAX_CLIMB && !clear(terrain, x, lifted, z); i++) {
            lifted += 1.0;
        }
        return lifted;
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }
}
