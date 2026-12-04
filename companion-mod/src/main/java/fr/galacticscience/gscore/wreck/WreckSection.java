package fr.galacticscience.gscore.wreck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * One piece of the broken ship: the frame of the piece (its own axis, pitch and roll) in which the model of the Meridian is voxelized.
 * Local coordinates of a point: {@code t} along the axis from the origin (towards the nose), {@code ru} along the local up,
 * {@code rs} sideways; {@code phi} is the angle around the axis, 0 at the top. The model's own Z of the point is
 * {@code modelZ0 + t}, its X is {@code -rs} and its Y {@code ru}.
 */
final class WreckSection {
    static final int JAG_STEPS = 24;

    final Vec3 origin;
    final Vec3 axis;
    final Vec3 up;
    final Vec3 side;
    final double length;
    /** How far from the axis anything of the piece reaches (fins, antenna): the margin of the box that is scanned. */
    final double extent;
    /** Radius of the fuselage, for the bars that stick out of the torn edge. */
    final double hullRadius;
    /** The floor plates lie this far below the axis. */
    final double floorDepth;
    /** Z of the model at t = 0. */
    final double modelZ0;
    final boolean tornStart;
    final boolean tornEnd;
    final double[] jagStart = new double[JAG_STEPS];
    final double[] jagEnd = new double[JAG_STEPS];
    /** Holes in the skin: tLow, tHigh, phiCentre, phiHalfWidth. */
    final List<double[]> windows = new ArrayList<>();
    /** Floor block height by column, filled while the section is built. */
    final Map<Long, Integer> floorY = new HashMap<>();

    WreckSection(Vec3 origin, double yaw, double pitch, double roll, double length, double extent, double hullRadius, double floorDepth,
            double modelZ0, boolean tornStart, boolean tornEnd, RandomSource random) {
        this.origin = origin;
        double cosPitch = Math.cos(pitch);
        this.axis = new Vec3(Math.cos(yaw) * cosPitch, Math.sin(pitch), Math.sin(yaw) * cosPitch);
        Vec3 up0 = new Vec3(0, 1, 0).subtract(axis.scale(axis.y)).normalize();
        Vec3 side0 = axis.cross(up0);
        this.up = up0.scale(Math.cos(roll)).add(side0.scale(Math.sin(roll)));
        this.side = axis.cross(up);
        this.length = length;
        this.extent = extent;
        this.hullRadius = hullRadius;
        this.floorDepth = floorDepth;
        this.modelZ0 = modelZ0;
        this.tornStart = tornStart;
        this.tornEnd = tornEnd;
        fillJag(jagStart, random);
        fillJag(jagEnd, random);
    }

    /** Teeth of 0 to 6 blocks around the circle, smoothed once so that the edge reads as torn metal. */
    private static void fillJag(double[] jag, RandomSource random) {
        double[] raw = new double[JAG_STEPS];
        for (int i = 0; i < JAG_STEPS; i++) {
            raw[i] = random.nextInt(7);
        }
        for (int i = 0; i < JAG_STEPS; i++) {
            jag[i] = (raw[(i + JAG_STEPS - 1) % JAG_STEPS] + 2 * raw[i] + raw[(i + 1) % JAG_STEPS]) / 4.0;
        }
    }

    static double jag(double[] table, double phi) {
        double position = (phi + Math.PI) / (2 * Math.PI) * JAG_STEPS;
        int low = (int) Math.floor(position);
        double fraction = position - low;
        double a = table[Math.floorMod(low, JAG_STEPS)];
        double b = table[Math.floorMod(low + 1, JAG_STEPS)];
        return a + (b - a) * fraction;
    }

    /** World position of a local point. */
    Vec3 at(double t, double rs, double ru) {
        return origin.add(axis.scale(t)).add(side.scale(rs)).add(up.scale(ru));
    }

    double t(Vec3 point) {
        return point.subtract(origin).dot(axis);
    }

    double ru(Vec3 point) {
        return point.subtract(origin).dot(up);
    }

    double rs(Vec3 point) {
        return point.subtract(origin).dot(side);
    }

    /** The column that holds the point, as a long key for {@link #floorY}. */
    static long column(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }

    int[] boundingBox() {
        Vec3 end = origin.add(axis.scale(length));
        double margin = extent + 2;
        return new int[] {
                (int) Math.floor(Math.min(origin.x, end.x) - margin), (int) Math.floor(Math.min(origin.y, end.y) - margin),
                (int) Math.floor(Math.min(origin.z, end.z) - margin), (int) Math.ceil(Math.max(origin.x, end.x) + margin),
                (int) Math.ceil(Math.max(origin.y, end.y) + margin), (int) Math.ceil(Math.max(origin.z, end.z) + margin)
        };
    }
}
