package fr.galacticscience.gscore.village;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The plan of the ground of a village on a grid of cells: streets that wind and branch, a plaza, houses along the streets turned
 * towards them, fields, scenery. Every building is placed whole or not at all, on cells that are inside the volume and high enough.
 */
final class Layout {
    interface Inside {
        boolean at(int x, int z);
    }

    /** Free layers of air above the floor block at the cell, -1 where there is none. */
    interface Free {
        int at(int x, int z);
    }

    static final int FREE = 0;
    static final int STREET = 1;
    static final int PLAZA = 2;
    static final int BUILDING = 3;
    static final int FIELD = 4;
    static final int OTHER = 5;
    static final int OUT = 9;

    final Random random;
    final VillagePlan plan;
    final int floorY;
    final Inside inside;
    final Free free;
    private final int minX;
    private final int minZ;
    private final int width;
    private final int depth;
    private final byte[] zone;
    /** x, z, index of the direction of travel in {@link VillagePlan#HORIZONTAL}, width. */
    final List<int[]> street = new ArrayList<>();
    final List<VillageParts.House> houses = new ArrayList<>();
    final List<int[]> fieldRects = new ArrayList<>();

    Layout(Random random, VillagePlan plan, int floorY, int minX, int minZ, int maxX, int maxZ, Inside inside, Free free) {
        this.random = random;
        this.plan = plan;
        this.floorY = floorY;
        this.minX = minX;
        this.minZ = minZ;
        this.width = maxX - minX + 1;
        this.depth = maxZ - minZ + 1;
        this.zone = new byte[width * depth];
        this.inside = inside;
        this.free = free;
    }

    int code(int x, int z) {
        int i = x - minX;
        int j = z - minZ;
        return i < 0 || j < 0 || i >= width || j >= depth ? OUT : zone[j * width + i];
    }

    void mark(int x, int z, int code) {
        int i = x - minX;
        int j = z - minZ;
        if (i >= 0 && j >= 0 && i < width && j < depth) {
            zone[j * width + i] = (byte) code;
        }
    }

    void markRect(int x0, int z0, int x1, int z1, int code) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (code(x, z) == FREE) {
                    mark(x, z, code);
                }
            }
        }
    }

    boolean usable(int x, int z, int minFree) {
        return inside.at(x, z) && free.at(x, z) >= minFree;
    }

    boolean rectFree(int x0, int z0, int x1, int z1, int minFree) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (code(x, z) != FREE || !usable(x, z, minFree)) {
                    return false;
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ streets

    private void paintStreet(int x, int z, int dirIndex, int w) {
        Direction side = VillagePlan.right(VillagePlan.HORIZONTAL[dirIndex]);
        for (int o = -(w / 2); o <= w / 2; o++) {
            int sx = x + side.getStepX() * o;
            int sz = z + side.getStepZ() * o;
            if (usable(sx, sz, 4) && (code(sx, sz) == FREE || code(sx, sz) == STREET)) {
                mark(sx, sz, STREET);
            }
        }
        street.add(new int[] {x, z, dirIndex, w});
    }

    /** A street that starts at (sx, sz) and winds: straight runs of 5 to 12 cells, turns of a quarter, until the volume ends. */
    void street(int sx, int sz, Direction start, int w, int maxLength) {
        int x = sx;
        int z = sz;
        int dir = start.get2DDataValue();
        int run = VillagePlan.between(random, 5, 12);
        for (int step = 0; step < maxLength; step++) {
            Direction d = Direction.from2DDataValue(dir);
            int nx = x + d.getStepX();
            int nz = z + d.getStepZ();
            if (run <= 0 || !streetOk(nx, nz, d)) {
                // turn: prefer a side, otherwise stop
                int a = (dir + (random.nextBoolean() ? 1 : 3)) % 4;
                int b = (a + 2) % 4;
                int pick = -1;
                for (int c : new int[] {a, b}) {
                    Direction cd = Direction.from2DDataValue(c);
                    if (streetOk(x + cd.getStepX(), z + cd.getStepZ(), cd) && streetOk(x + 2 * cd.getStepX(), z + 2 * cd.getStepZ(), cd)) {
                        pick = c;
                        break;
                    }
                }
                if (pick < 0) {
                    return;
                }
                dir = pick;
                run = VillagePlan.between(random, 5, 12);
                continue;
            }
            x = nx;
            z = nz;
            run--;
            paintStreet(x, z, dir, w);
        }
    }

    private boolean streetOk(int x, int z, Direction d) {
        int c = code(x, z);
        return usable(x, z, 5) && (c == FREE || c == STREET || c == PLAZA);
    }

    /** An L-shaped street between two cells (x first or z first), whatever the cells are. */
    void connect(int ax, int az, int bx, int bz, int w) {
        boolean xFirst = random.nextBoolean();
        int x = ax;
        int z = az;
        for (int leg = 0; leg < 2; leg++) {
            boolean alongX = (leg == 0) == xFirst;
            int target = alongX ? bx : bz;
            while ((alongX ? x : z) != target) {
                int step = Integer.signum(target - (alongX ? x : z));
                if (alongX) {
                    x += step;
                } else {
                    z += step;
                }
                paintStreet(x, z, alongX ? (step > 0 ? 1 : 3) : (step > 0 ? 2 : 0), w);
            }
        }
    }

    void plaza(int cx, int cz, int r) {
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                if ((x - cx) * (x - cx) + (z - cz) * (z - cz) <= r * r && usable(x, z, 4)) {
                    mark(x, z, PLAZA);
                }
            }
        }
    }

    /** Test aid: the zone of every cell as text (free cells show their headroom, 9 at most; outside the volume a blank). */
    String zoneMap() {
        StringBuilder out = new StringBuilder();
        for (int z = minZ; z < minZ + depth; z++) {
            for (int x = minX; x < minX + width; x++) {
                int c = code(x, z);
                char ch;
                if (c == FREE) {
                    ch = inside.at(x, z) ? (char) ('0' + Math.min(9, Math.max(0, free.at(x, z)))) : ' ';
                } else {
                    ch = c == STREET ? 's' : c == PLAZA ? 'P' : c == BUILDING ? 'B' : c == FIELD ? 'F' : 'o';
                }
                out.append(ch);
            }
            out.append('\n');
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ houses

    /**
     * Tries to place {@code target} houses along the streets. Each is turned towards its street, between 5 x 5 and 9 x 7, and checked
     * whole: free ground, inside the volume, a roof under the ceiling. {@code jobPercent}: chance that a house is a workshop.
     */
    int placeHouses(int target, List<VillageParts.Style> styles, int flatPercent, int chimneyPercent, int jobPercent) {
        int placed = 0;
        int failRect = 0;
        int failRing = 0;
        for (int attempt = 0; attempt < target * 80 && placed < target && !street.isEmpty(); attempt++) {
            // two attempts in three on the frontage of a street, the third anywhere, joined to the nearest street by a path
            boolean loose = attempt % 3 == 2;
            int x0;
            int z0;
            int w;
            int d;
            Direction doorSide;
            int near = 0;
            List<int[]> route = null;
            if (!loose) {
                int[] cell = street.get(random.nextInt(street.size()));
                Direction travel = VillagePlan.HORIZONTAL[cell[2]];
                boolean travelX = travel == Direction.EAST || travel == Direction.WEST;
                Direction side = random.nextBoolean() ? VillagePlan.left(travel) : VillagePlan.right(travel);
                int sw = pickAlong();
                int sd = random.nextInt(100) < 65 ? 5 : 7;
                near = cell[3] / 2 + 2;
                int shift = random.nextInt(3) - 1;
                int along = -(sw / 2) + shift;
                if (travelX) {
                    x0 = cell[0] + along;
                    w = sw;
                    d = sd;
                    z0 = side == Direction.SOUTH ? cell[1] + near : cell[1] - near - sd + 1;
                } else {
                    z0 = cell[1] + along;
                    d = sw;
                    w = sd;
                    x0 = side == Direction.EAST ? cell[0] + near : cell[0] - near - sd + 1;
                }
                doorSide = side.getOpposite();
            } else {
                w = pickAlong();
                d = random.nextInt(100) < 65 ? 5 : 7;
                if (random.nextBoolean()) {
                    int t = w;
                    w = d;
                    d = t;
                }
                x0 = minX + 2 + random.nextInt(Math.max(1, width - w - 4));
                z0 = minZ + 2 + random.nextInt(Math.max(1, depth - d - 4));
                int cx = x0 + w / 2;
                int cz = z0 + d / 2;
                int[] best = null;
                int bestDistance = Integer.MAX_VALUE;
                for (int[] cell : street) {
                    int dist = Math.abs(cell[0] - cx) + Math.abs(cell[1] - cz);
                    if (dist < bestDistance) {
                        bestDistance = dist;
                        best = cell;
                    }
                }
                int dxc = best[0] - cx;
                int dzc = best[1] - cz;
                doorSide = Math.abs(dxc) >= Math.abs(dzc) ? (dxc > 0 ? Direction.EAST : Direction.WEST) : (dzc > 0 ? Direction.SOUTH : Direction.NORTH);
                int doorX = doorSide == Direction.EAST ? x0 + w - 1 : doorSide == Direction.WEST ? x0 : (x0 + x0 + w - 1) / 2;
                int doorZ = doorSide == Direction.SOUTH ? z0 + d - 1 : doorSide == Direction.NORTH ? z0 : (z0 + z0 + d - 1) / 2;
                route = route(doorX + doorSide.getStepX(), doorZ + doorSide.getStepZ(), best[0], best[1], x0, z0, x0 + w - 1, z0 + d - 1);
                if (route == null) {
                    failRect++;
                    continue;
                }
            }
            int x1 = x0 + w - 1;
            int z1 = z0 + d - 1;
            boolean flat = random.nextInt(100) < flatPercent;
            // the ridge runs along the long side (a low roof) most of the time
            boolean ridgeAlongX = random.nextInt(100) < 80 ? d <= w : random.nextBoolean();
            int need = VillageParts.roofHeight(ridgeAlongX ? d : w, flat) + 1;
            if (!flat && !rectFree(x0, z0, x1, z1, need)) {
                // too low for a gable: a flat roof needs less headroom
                flat = true;
                need = VillageParts.roofHeight(ridgeAlongX ? d : w, true) + 1;
            }
            if (!rectFree(x0, z0, x1, z1, need)) {
                failRect++;
                continue;
            }
            if (!ringOk(x0 - 1, z0 - 1, x1 + 1, z1 + 1, need - 1)) {
                failRing++;
                continue;
            }
            VillageParts.Style style = VillagePlan.pick(random, styles);
            VillageParts.House house = VillageParts.house(plan, random, x0, z0, w, d, floorY, doorSide, style, ridgeAlongX, flat,
                    random.nextInt(100) < 35, random.nextInt(100) < chimneyPercent);
            VillageParts.furnish(plan, random, house, random.nextInt(100) < jobPercent);
            markRect(x0 - 1, z0 - 1, x1 + 1, z1 + 1, BUILDING);
            // the way from the door to the street
            if (route != null) {
                for (int[] c : route) {
                    mark(c[0], c[1], STREET);
                }
            } else {
                for (int k = 1; k <= near - 1; k++) {
                    for (int o = -1; o <= 1; o++) {
                        Direction across = VillagePlan.right(doorSide);
                        mark(house.doorX() + doorSide.getStepX() * k + across.getStepX() * (k == 1 ? o : 0),
                                house.doorZ() + doorSide.getStepZ() * k + across.getStepZ() * (k == 1 ? o : 0), STREET);
                    }
                }
            }
            houses.add(house);
            placed++;
        }
        plan.notes.add("houses wanted " + target + " placed " + placed + " (rejected: room " + failRect + ", ring " + failRing + ")");
        return placed;
    }

    /** An L-shaped one-cell path from (ax, az) to (bx, bz) over free or street cells, outside the box given; null when both ways are blocked. */
    private List<int[]> route(int ax, int az, int bx, int bz, int boxX0, int boxZ0, int boxX1, int boxZ1) {
        for (int variant = 0; variant < 2; variant++) {
            boolean xFirst = (variant == 0) == random.nextBoolean();
            List<int[]> cells = new ArrayList<>();
            int x = ax;
            int z = az;
            boolean ok = true;
            cells.add(new int[] {x, z});
            for (int leg = 0; leg < 2 && ok; leg++) {
                boolean alongX = (leg == 0) == xFirst;
                int target = alongX ? bx : bz;
                while ((alongX ? x : z) != target) {
                    if (alongX) {
                        x += Integer.signum(target - x);
                    } else {
                        z += Integer.signum(target - z);
                    }
                    cells.add(new int[] {x, z});
                }
            }
            for (int[] c : cells) {
                int code = code(c[0], c[1]);
                boolean inBox = c[0] >= boxX0 && c[0] <= boxX1 && c[1] >= boxZ0 && c[1] <= boxZ1;
                if (inBox || !(code == FREE || code == STREET || code == PLAZA) || !usable(c[0], c[1], 3)) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                return cells;
            }
        }
        return null;
    }

    private int pickAlong() {
        int r = random.nextInt(100);
        return r < 40 ? 5 : r < 80 ? 7 : 9;
    }

    private boolean ringOk(int x0, int z0, int x1, int z1, int minFree) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                if (edge) {
                    int c = code(x, z);
                    if (c == BUILDING || c == FIELD || c == OTHER || c == OUT || !inside.at(x, z) || free.at(x, z) < minFree) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ fields, scenery

    int placeFields(int target, int minFree) {
        return placeFields(target, minFree, 1);
    }

    /**
     * Tries to place {@code target} plots of crops, each as a whole. {@code margin}: free cells kept round the plot (0 where space is tight,
     * the plot then touches the street). Plots are tried near streets or anywhere in the volume, big first and smaller when there is no room.
     */
    int placeFields(int target, int minFree, int margin) {
        int placed = 0;
        for (int attempt = 0; attempt < target * 80 && placed < target; attempt++) {
            int shrink = attempt / 8;
            int minW = margin == 0 ? 4 : 5;
            int minD = margin == 0 ? 3 : 4;
            int w = VillagePlan.between(random, Math.max(minW, 8 - shrink), Math.max(minW, 12 - 2 * shrink));
            int d = VillagePlan.between(random, Math.max(minD, 6 - shrink), Math.max(minD, 8 - 2 * shrink));
            if (random.nextBoolean()) {
                int t = w;
                w = d;
                d = t;
            }
            int x0;
            int z0;
            if (attempt % 2 == 0 || street.isEmpty()) {
                x0 = minX + 1 + random.nextInt(Math.max(1, width - w - 2));
                z0 = minZ + 1 + random.nextInt(Math.max(1, depth - d - 2));
            } else {
                int[] cell = street.get(random.nextInt(street.size()));
                x0 = cell[0] + VillagePlan.between(random, -12, 12);
                z0 = cell[1] + VillagePlan.between(random, -12, 12);
            }
            if (!rectFree(x0 - margin, z0 - margin, x0 + w - 1 + margin, z0 + d - 1 + margin, minFree)) {
                continue;
            }
            markRect(x0 - margin, z0 - margin, x0 + w - 1 + margin, z0 + d - 1 + margin, FIELD);
            VillageParts.field(plan, random, x0, z0, w, d, floorY, w >= d);
            fieldRects.add(new int[] {x0, z0, w, d});
            // a composter and its farmer at a corner
            if (margin > 0) {
                // the corner and the cell beside it lie in the free margin of the plot
                plan.set(x0 - 1, floorY + 1, z0 - 1, Blocks.COMPOSTER.defaultBlockState());
                plan.spot(x0, floorY + 1, z0 - 1, "villager:vanilla");
            } else {
                plan.set(x0, floorY, z0, VillageParts.farmland());
                plan.set(x0, floorY + 1, z0, Blocks.COMPOSTER.defaultBlockState());
                plan.spot(x0 + 1, floorY + 1, z0, "villager:vanilla");
            }
            placed++;
        }
        plan.notes.add("fields wanted " + target + " placed " + placed);
        return placed;
    }

    /** Side streets (one cell wide, now and then three) that leave the streets at right angles and wind on, some of them dead ends. */
    void branches(int count, int minLength, int maxLength) {
        for (int i = 0; i < count && !street.isEmpty(); i++) {
            int[] cell = street.get(random.nextInt(street.size()));
            Direction travel = VillagePlan.HORIZONTAL[cell[2]];
            Direction side = random.nextBoolean() ? VillagePlan.left(travel) : VillagePlan.right(travel);
            int off = cell[3] / 2;
            street(cell[0] + side.getStepX() * off, cell[1] + side.getStepZ() * off, side, random.nextInt(3) == 0 ? 3 : 1,
                    VillagePlan.between(random, minLength, maxLength));
        }
    }

    /** Lamp posts along the streets and small scenes next to them and the houses. */
    void decorate(int scenes) {
        for (int i = 0; i < street.size(); i += 6) {
            int[] cell = street.get(i);
            Direction side = VillagePlan.right(VillagePlan.HORIZONTAL[cell[2]]);
            int s = (i / 6) % 2 == 0 ? 1 : -1;
            int x = cell[0] + side.getStepX() * s * (cell[3] / 2 + 1);
            int z = cell[1] + side.getStepZ() * s * (cell[3] / 2 + 1);
            if (usable(x, z, 5) && code(x, z) == FREE) {
                mark(x, z, OTHER);
                plan.set(x, floorY, z, VillageParts.plazaPath(random));
                VillageParts.lampPost(plan, x, floorY, z);
            }
        }
        for (int i = 0; i < scenes && !street.isEmpty(); i++) {
            int[] cell = street.get(random.nextInt(street.size()));
            Direction side = VillagePlan.right(VillagePlan.HORIZONTAL[cell[2]]);
            int s = random.nextBoolean() ? 1 : -1;
            int o = cell[3] / 2 + 1 + random.nextInt(2);
            int x = cell[0] + side.getStepX() * s * o;
            int z = cell[1] + side.getStepZ() * s * o;
            if (usable(x, z, 5) && code(x, z) == FREE) {
                mark(x, z, OTHER);
                VillageParts.decor(plan, random, x, floorY, z);
            }
        }
    }

    /** Writes the paving of the streets and of the plaza on the floor. */
    void paint(BlockState streetBlock, BlockState plazaBlock) {
        for (int x = minX; x < minX + width; x++) {
            for (int z = minZ; z < minZ + depth; z++) {
                int c = code(x, z);
                if (c == STREET && usable(x, z, 1)) {
                    plan.set(x, floorY, z, streetBlock);
                } else if (c == PLAZA && usable(x, z, 1)) {
                    plan.set(x, floorY, z, plazaBlock);
                }
            }
        }
    }
}
