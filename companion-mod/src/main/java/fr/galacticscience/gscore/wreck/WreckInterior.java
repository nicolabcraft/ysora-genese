package fr.galacticscience.gscore.wreck;

import java.util.HashSet;
import java.util.Set;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/**
 * What the Meridian had inside when it hit the ground: a colonial liner, not an empty tube. The forward piece keeps the cryogenic bay
 * (built by {@link WreckBuilder}), then a row of passenger cabins behind white partitions, the lounge with its tables and seats, the
 * galley counter and the cockpit under the canopy. The stern piece holds the engine room (machines, pillars, cables) and the cargo hold
 * (containers, crates). Everywhere: ceiling panels hanging by their cables, dead lamps, wreckage, with a part of the partitions torn.
 *
 * <p>Everything is laid out in the frame of each piece ({@code t} along the ship, {@code rs} sideways), on the floor columns the
 * voxelization recorded ({@link WreckSection#floorY}), and written into the plan like the rest of the wreck. Two rules keep the way
 * open: the aisle (|rs| under {@link #AISLE}) only ever gets things you step over (a plate, a slab), and nothing replaces a block that
 * is already planned. No flammable block is used: the fires of {@link WreckFire} must not eat the furniture.
 */
final class WreckInterior {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Half width of the aisle that stays free along the whole ship. */
    static final double AISLE = 1.9;
    /** Sideways reach of the furniture on the skin of the hull, at the foot of the curved walls. */
    private static final double FLANK = 4.6;
    /** Height of the partitions: they stop well under the ceiling, like the walls of a cabin deck. */
    private static final int WALL = 5;
    private static final double STEP = 0.35;

    private final WreckBuilder b;
    private final WreckPlan plan;
    /** What was really placed, for the log of the build (a spot is skipped where the hull leaves no floor or no head room). */
    private int beds;
    private int seats;
    private int tables;
    private int machineCount;
    private int containers;
    private int pods;
    private int consoles;
    private final BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
    private final BlockState lightGray = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private final BlockState gray = Blocks.GRAY_CONCRETE.defaultBlockState();
    private final BlockState black = Blocks.BLACK_CONCRETE.defaultBlockState();
    private final BlockState orange = Blocks.ORANGE_CONCRETE.defaultBlockState();
    private final BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
    private final BlockState bars = Blocks.IRON_BARS.defaultBlockState();

    /** The first free cell over a floor column, and how many cells of air stand over it. */
    record Spot(int x, int y, int z, int head) {
        BlockPos pos() {
            return new BlockPos(x, y, z);
        }
    }

    WreckInterior(WreckBuilder builder) {
        this.b = builder;
        this.plan = builder.plan;
    }

    // ------------------------------------------------------------------ the two pieces

    void furnish(WreckSection main, WreckSection rear) {
        WreckShip ship = new WreckShip(this, b);
        cryoPods(main, new double[] {8.6, 11.0, 13.4});
        ship.forward(main);
        ship.stern(rear);
        ceiling(main, 7.0, 25.0, 16);
        wreckage(main, 4.5, 25.0, 16);
        ceiling(rear, 7.0, 25.0, 12);
        wreckage(rear, 6.0, 25.0, 14);
        ship.log();
        LOGGER.info("Meridian interior: forward floor over {} blocks, stern floor over {} blocks; {} pods, {} chairs", floorReach(main), floorReach(rear), pods,
                ship.chairs());
    }

    /** How far from the torn end the piece has a floor with head room along its axis, in blocks. */
    private double floorReach(WreckSection s) {
        double last = 0;
        for (double t = 0; t <= s.length; t += 0.5) {
            if (spot(s, t, 0) != null) {
                last = t;
            }
        }
        return last;
    }

    /** Cryogenic bay (flanks), passenger cabins, lounge and galley, cockpit. {@code t} counts from the break towards the nose. */
    private void furnishForward(WreckSection s) {
        cryoPods(s, new double[] {8.6, 11.0, 13.4});
        // cabins: two on each flank behind partitions that start 14 blocks from the break, a door in each
        double[] bounds = {14.4, 17.4, 20.4};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < bounds.length - 1; i++) {
                cabin(s, side, bounds[i], bounds[i + 1], i);
            }
            for (double t : bounds) {
                wall(s, t, side * AISLE, t, side * 4.6, WALL, Double.NaN, Double.NaN);
            }
        }
        lounge(s);
        cockpit(s);
        ceiling(s, 7.0, 25.0, 16);
        wreckage(s, 4.5, 25.0, 16);
    }

    /** Engine room (machines against the walls, pillars, cables), cargo hold (containers, crates). {@code t} counts from the stern. */
    private void furnishStern(WreckSection s) {
        engineRoom(s);
        cargoHold(s);
        ceiling(s, 7.0, 25.0, 12);
        wreckage(s, 6.0, 25.0, 14);
    }

    // ------------------------------------------------------------------ floor spots

    /** The floor spot at this place of the piece, or null where there is no floor, no room, or something already stands. */
    @Nullable
    Spot spot(WreckSection s, double t, double rs) {
        Vec3 p = s.at(t, rs, -s.floorDepth + 0.5);
        int x = Mth.floor(p.x);
        int z = Mth.floor(p.z);
        Integer floor = s.floorY.get(WreckSection.column(x, z));
        if (floor == null) {
            floor = skinFloor(s, x, z, Mth.floor(p.y), rs);
        }
        if (floor == null) {
            return null;
        }
        int head = 0;
        while (head < 10 && plan.get(x, floor + 1 + head, z).isAir()) {
            head++;
        }
        return head >= 3 ? new Spot(x, floor + 1, z, head) : null;
    }

    /**
     * The floor of a column the voxelization left without deck: the flanks of the cabin deck, where the deck line meets the curve of the
     * hull. There the hull skin itself is the floor (a step of the skin, a block or two under the deck line). Only inside the hull
     * ({@link #FLANK} sideways at most), where the first solid block under a free cell is the skin and not the ground outside.
     */
    @Nullable
    private Integer skinFloor(WreckSection s, int x, int z, int deckY, double rs) {
        if (Math.abs(rs) > FLANK) {
            return null;
        }
        for (int y = deckY + 1; y >= deckY - 3; y--) {
            if (!plan.get(x, y, z).isAir() && plan.get(x, y + 1, z).isAir()) {
                return y;
            }
        }
        return null;
    }

    boolean free(int x, int y, int z) {
        return plan.get(x, y, z).isAir();
    }

    /** Puts the block when the cell is free (nothing planned there, air in the world). */
    boolean put(int x, int y, int z, @Nullable BlockState state) {
        if (state == null || !free(x, y, z)) {
            return false;
        }
        plan.put(x, y, z, state);
        return true;
    }

    boolean put(Spot spot, int dy, @Nullable BlockState state) {
        return put(spot.x, spot.y + dy, spot.z, state);
    }

    /** The horizontal direction the piece mostly runs along, towards its nose. */
    static Direction along(WreckSection s) {
        return Math.abs(s.axis.x) > Math.abs(s.axis.z) ? (s.axis.x > 0 ? Direction.EAST : Direction.WEST)
                : (s.axis.z > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    // ------------------------------------------------------------------ partitions and cabins

    /**
     * A partition between two points of the floor plan, {@code height} blocks high, white with an orange skirting, a part of it torn
     * (a hole now and then, the top often broken). A door gap between the fractions {@code gapFrom} and {@code gapTo} of its length
     * (NaN for none) is open up to the lintel.
     */
    private void wall(WreckSection s, double t0, double rs0, double t1, double rs1, int height, double gapFrom, double gapTo) {
        double length = Math.hypot(t1 - t0, rs1 - rs0);
        int steps = Math.max(1, (int) Math.ceil(length / STEP));
        Set<Long> done = new HashSet<>();
        for (int i = 0; i <= steps; i++) {
            double f = (double) i / steps;
            Spot spot = spot(s, t0 + (t1 - t0) * f, rs0 + (rs1 - rs0) * f);
            if (spot == null || !done.add(WreckSection.column(spot.x, spot.z))) {
                continue;
            }
            boolean gap = !Double.isNaN(gapFrom) && f >= gapFrom && f <= gapTo;
            int top = Math.min(height, spot.head - 1);
            for (int dy = gap ? 3 : 0; dy < top; dy++) {
                put(spot, dy, partition(spot.x, spot.y + dy, spot.z, dy, top));
            }
        }
    }

    @Nullable
    private BlockState partition(int x, int y, int z, int dy, int top) {
        double h = b.hash(x, y, z, 61);
        if (h < 0.05 || dy >= top - 1 && h < 0.45 || dy >= top - 2 && h < 0.12) {
            return null;
        }
        if (dy == 0 && h > 0.35) {
            return orange;
        }
        return h < 0.17 ? lightGray : h < 0.21 ? gray : white;
    }

    /**
     * One cabin of a flank, between two cross walls: the partition on the aisle side with its door in the middle, a bunk against the
     * hull, a crate, a wall lamp (lit in every other cabin, dead in the others). The cabins of index 0 hold a barrel of loot.
     */
    private void cabin(WreckSection s, int side, double t0, double t1, int index) {
        wall(s, t0, side * AISLE, t1, side * AISLE, WALL, 0.25, 0.75);
        double mid = (t0 + t1) / 2;
        // the lamp in the partition, over the door
        Spot lampSpot = spot(s, mid, side * AISLE);
        if (lampSpot != null) {
            replace(lampSpot, 3, ((side + index) & 1) == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.REDSTONE_LAMP.defaultBlockState());
            // a plate on the lintel, for the number of the cabin
            replace(lampSpot, 4, black);
        }
        // the bunk, the head towards the nose, against the hull
        Direction d = along(s);
        BlockState bed = (index & 1) == 0 ? Blocks.ORANGE_BED.defaultBlockState() : Blocks.LIGHT_GRAY_BED.defaultBlockState();
        boolean placed = false;
        for (double rs : new double[] {4.0, 3.5, 4.4, 3.0}) {
            for (double t : new double[] {t1 - 1.1, t0 + 1.9, mid + 0.4}) {
                if (!placed) {
                    placed = bed(s, t, side * rs, d, bed);
                }
            }
        }
        // a crate and a little table in the other corner
        for (double[] at : new double[][] {{t0 + 1.0, 4.0}, {t0 + 1.0, 3.4}, {t0 + 1.4, 4.4}}) {
            Spot spot = spot(s, at[0], side * at[1]);
            if (spot != null && spot.head > 4) {
                if ((index == 0 && side > 0 || index == 1 && side < 0) && free(spot.x, spot.y, spot.z)) {
                    b.placeBarrel(spot.pos(), index == 0 ? WreckBuilder.GALLEY : WreckBuilder.CARGO);
                } else {
                    put(spot, 0, crate(spot));
                    put(spot, 1, b.hash(spot.x, spot.y, spot.z, 62) < 0.5 ? Blocks.IRON_TRAPDOOR.defaultBlockState() : null);
                }
                break;
            }
        }
        Spot tableSpot = spot(s, mid + 0.8, side * 3.2);
        if (tableSpot != null) {
            table(tableSpot);
        }
    }

    private void replace(Spot spot, int dy, BlockState state) {
        BlockState there = plan.get(spot.x, spot.y + dy, spot.z);
        if (!there.isAir() && !there.is(Blocks.IRON_BARS)) {
            plan.put(spot.x, spot.y + dy, spot.z, state);
        }
    }

    /** A bed whose head is at the place and whose foot is the next cell back along {@code d}. */
    private boolean bed(WreckSection s, double t, double rs, Direction d, BlockState bed) {
        Spot head = spot(s, t, rs);
        if (head == null) {
            return false;
        }
        int fx = head.x - d.getStepX();
        int fz = head.z - d.getStepZ();
        Integer floor = s.floorY.get(WreckSection.column(fx, fz));
        if (floor == null || floor + 1 != head.y || !free(fx, head.y, fz) || !free(fx, head.y + 1, fz) || !free(head.x, head.y, head.z)) {
            return false;
        }
        beds++;
        plan.put(head.x, head.y, head.z, bed.setValue(BedBlock.FACING, d).setValue(BedBlock.PART, BedPart.HEAD));
        plan.put(fx, head.y, fz, bed.setValue(BedBlock.FACING, d).setValue(BedBlock.PART, BedPart.FOOT));
        return true;
    }

    private BlockState crate(Spot spot) {
        double h = b.hash(spot.x, spot.y, spot.z, 63);
        return h < 0.4 ? orange : h < 0.7 ? gray : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    }

    /** A stone post with a plate on it: a table that does not burn. */
    private void table(Spot spot) {
        if (put(spot, 0, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState())) {
            tables++;
            put(spot, 1, Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE.defaultBlockState());
        }
    }

    /** A seat of dark stairs facing the given way, upside down now and then (it came loose in the fall). */
    private void seat(Spot spot, Direction facing) {
        boolean loose = b.hash(spot.x, spot.y, spot.z, 64) < 0.2;
        seats++;
        put(spot, 0, Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing)
                .setValue(StairBlock.HALF, loose ? Half.TOP : Half.BOTTOM));
    }

    // ------------------------------------------------------------------ cryogenic bay

    /** Empty pods along the flanks of the bay: blue ice behind blue glass for those that held, bare frames for the others. */
    void cryoPods(WreckSection s, double[] ts) {
        BlockState glass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < ts.length; i++) {
                Spot spot = spot(s, ts[i], side * 3.7);
                if (spot == null || spot.head < 5) {
                    continue;
                }
                boolean whole = ((i + side) & 1) == 0;
                pods++;
                put(spot, 0, iron);
                put(spot, 1, whole ? Blocks.BLUE_ICE.defaultBlockState() : null);
                put(spot, 2, whole ? glass : (b.hash(spot.x, spot.y, spot.z, 65) < 0.5 ? Blocks.TINTED_GLASS.defaultBlockState() : null));
                put(spot, 3, iron);
                // the readout next to it
                Spot panel = spot(s, ts[i] + 0.9, side * 4.3);
                if (panel != null) {
                    put(panel, 1, whole ? Blocks.CYAN_STAINED_GLASS.defaultBlockState() : black);
                }
            }
        }
    }

    // ------------------------------------------------------------------ lounge, galley, cockpit

    private void lounge(WreckSection s) {
        for (int side = -1; side <= 1; side += 2) {
            for (double t : new double[] {22.4, 24.4}) {
                Spot at = spot(s, t, side * 3.2);
                if (at == null) {
                    continue;
                }
                table(at);
                for (double rs : new double[] {2.1, 4.3}) {
                    Spot seat = spot(s, t, side * rs);
                    if (seat != null && (seat.x != at.x || seat.z != at.z)) {
                        seat(seat, directionTo(seat, at));
                    }
                }
                // a seat knocked over by the shock
                Spot loose = spot(s, t + 1.3, side * 2.6);
                if (loose != null) {
                    seat(loose, Direction.from2DDataValue((int) (b.hash(loose.x, loose.y, loose.z, 72) * 4)));
                }
            }
        }
        // the galley counter: a run of stone and appliances along the hull, on the cabin side of the lounge
        for (int side = -1; side <= 1; side += 2) {
            for (double t = 20.8; t < 21.8; t += 0.5) {
                Spot spot = spot(s, t, side * 4.3);
                if (spot == null) {
                    continue;
                }
                if (put(spot, 0, Blocks.SMOOTH_STONE.defaultBlockState())) {
                    double h = b.hash(spot.x, spot.y, spot.z, 66);
                    put(spot, 1, h < 0.3 ? Blocks.SMOKER.defaultBlockState() : h < 0.5 ? Blocks.CAULDRON.defaultBlockState()
                            : Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }
    }

    private static Direction directionTo(Spot from, Spot to) {
        int dx = to.x - from.x;
        int dz = to.z - from.z;
        return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /** Two pilot seats facing the nose, a console across the front with dead screens, a radio, the dead glow of a few indicators. */
    private void cockpit(WreckSection s) {
        Direction d = along(s);
        for (double rs : new double[] {-1.4, 1.4}) {
            Spot spot = spot(s, 25.2, rs);
            if (spot != null) {
                seats++;
                put(spot, 0, Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, d));
            }
        }
        Block radio = WreckBuilder.adAstraBlock("radio");
        for (double rs = -3.0; rs <= 3.0; rs += 0.5) {
            Spot spot = spot(s, 26.4, rs);
            if (spot == null) {
                continue;
            }
            if (put(spot, 0, black)) {
                consoles++;
                double h = b.hash(spot.x, spot.y, spot.z, 67);
                put(spot, 1, h < 0.4 ? Blocks.CYAN_STAINED_GLASS.defaultBlockState() : h < 0.55 ? Blocks.SEA_LANTERN.defaultBlockState()
                        : h < 0.7 && radio != null ? radio.defaultBlockState() : null);
            }
        }
    }

    // ------------------------------------------------------------------ stern: engine room and cargo hold

    private void engineRoom(WreckSection s) {
        Block coal = WreckBuilder.adAstraBlock("coal_generator");
        Block compressor = WreckBuilder.adAstraBlock("compressor");
        Block pillar = WreckBuilder.adAstraBlock("marked_iron_pillar");
        Block duct = WreckBuilder.adAstraBlock("cable_duct");
        Block cable = WreckBuilder.adAstraBlock("steel_cable");
        for (int side = -1; side <= 1; side += 2) {
            // structural pillars, floor to ceiling
            for (double t : new double[] {11.0, 14.5}) {
                Spot spot = spot(s, t, side * 3.0);
                if (spot != null) {
                    for (int dy = 0; dy < Math.min(spot.head - 1, 7); dy++) {
                        put(spot, dy, pillar != null ? pillar.defaultBlockState() : iron);
                    }
                }
            }
            // machines between the pillars
            double[][] machines = {{12.7, 3.6}, {16.0, 3.9}, {17.6, 3.9}};
            for (int i = 0; i < machines.length; i++) {
                Spot spot = spot(s, machines[i][0], side * machines[i][1]);
                if (spot == null) {
                    continue;
                }
                Block machine = i == 0 ? coal : i == 1 ? compressor : null;
                machineCount++;
                if (machine != null) {
                    put(spot, 0, machine.defaultBlockState());
                    put(spot, 1, i == 1 ? null : black);
                } else {
                    put(spot, 0, iron);
                    put(spot, 1, Blocks.GRINDSTONE.defaultBlockState());
                }
            }
            // a cable run along the foot of the wall
            for (double t = 9.5; t <= 18.5; t += 0.6) {
                Spot spot = spot(s, t, side * 2.5);
                if (spot != null && b.hash(spot.x, spot.y, spot.z, 68) > 0.15) {
                    put(spot, 0, cable != null ? cable.defaultBlockState() : duct != null ? duct.defaultBlockState() : bars);
                }
            }
        }
    }

    private void cargoHold(WreckSection s) {
        // containers 2 x 2 x 2 along the flanks, some stacked, orange, gray and white like the ship
        double[][] stacks = {{19.2, 3.0, 2}, {21.6, 3.0, 2}, {23.6, 3.2, 1}};
        int n = 0;
        for (int side = -1; side <= 1; side += 2) {
            for (double[] stack : stacks) {
                n++;
                container(s, stack[0] + (side < 0 ? 0.7 : 0.0), side * stack[1], (int) stack[2], n);
            }
        }
        // crates and loot barrels between the containers and the hull
        for (double[] at : new double[][] {{16.4, 4.1}, {18.0, -4.1}, {20.4, -4.0}, {22.6, 4.0}}) {
            Spot spot = spot(s, at[0], at[1]);
            if (spot == null) {
                continue;
            }
            if (b.hash(spot.x, spot.y, spot.z, 69) < 0.5 && free(spot.x, spot.y, spot.z)) {
                b.placeBarrel(spot.pos(), at[1] > 0 ? WreckBuilder.CARGO : WreckBuilder.GALLEY);
            } else {
                put(spot, 0, Blocks.BARREL.defaultBlockState());
            }
        }
        // a cargo net: bars across the end of the hold, torn
        for (double rs = -4.4; rs <= 4.4; rs += 0.45) {
            if (Math.abs(rs) < AISLE) {
                continue;
            }
            Spot spot = spot(s, 18.6, rs);
            if (spot != null) {
                for (int dy = 0; dy < 4; dy++) {
                    if (b.hash(spot.x, spot.y + dy, spot.z, 70) < 0.6) {
                        put(spot, dy, bars);
                    }
                }
            }
        }
    }

    /**
     * A shipping container: a block of 2 x 2, {@code height} blocks high over the highest floor it stands on (the floor of a rolled
     * piece slopes: the lower columns are filled up to the same level), a colour by the number, an open corner now and then.
     */
    private void container(WreckSection s, double t, double rs, int height, int n) {
        Spot origin = spot(s, t, rs);
        if (origin == null) {
            return;
        }
        containers++;
        BlockState colour = n % 3 == 0 ? orange : n % 3 == 1 ? lightGray : white;
        int top = origin.y + height - 1;
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                int x = origin.x + dx;
                int z = origin.z + dz;
                Integer floor = s.floorY.get(WreckSection.column(x, z));
                if (floor == null || Math.abs(columnRs(s, x, z)) < AISLE) {
                    continue;
                }
                for (int y = floor + 1; y <= top; y++) {
                    if (b.hash(x, y, z, 71) > 0.06) {
                        put(x, y, z, y == top && (dx + dz) % 2 == 0 ? black : colour);
                    }
                }
            }
        }
    }

    /** Sideways distance of a column from the axis of the piece. */
    private static double columnRs(WreckSection s, int x, int z) {
        return s.rs(new Vec3(x + 0.5, s.origin.y, z + 0.5));
    }

    // ------------------------------------------------------------------ ceiling and wreckage

    /**
     * Cables and dead lamps hanging from the ceiling: chains of one to three blocks, some ending in a dead lamp. Never lower than
     * four blocks over the floor, so the aisle stays open.
     */
    void ceiling(WreckSection s, double t0, double t1, int count) {
        BlockState chain = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
        for (int i = 0; i < count; i++) {
            double t = t0 + b.random.nextDouble() * (t1 - t0);
            double rs = (b.random.nextDouble() - 0.5) * 8.4;
            Spot spot = spot(s, t, rs);
            if (spot == null || spot.head < 6 || spot.head >= 10) {
                continue;
            }
            int ceiling = spot.y + spot.head - 1;
            int length = 1 + b.random.nextInt(3);
            for (int k = 0; k < length; k++) {
                put(spot.x, ceiling - k, spot.z, chain);
            }
            int end = ceiling - length;
            if (end >= spot.y + 4 && b.random.nextInt(3) == 0) {
                put(spot.x, end, spot.z, b.random.nextBoolean() ? Blocks.REDSTONE_LAMP.defaultBlockState() : Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
    }

    /** Fallen panels and loose pieces on the floor: plates and slabs you step over in the aisle, blocks along the walls. */
    void wreckage(WreckSection s, double t0, double t1, int count) {
        for (int i = 0; i < count; i++) {
            double t = t0 + b.random.nextDouble() * (t1 - t0);
            double rs = (b.random.nextDouble() - 0.5) * 8.6;
            Spot spot = spot(s, t, rs);
            if (spot == null) {
                continue;
            }
            boolean aisle = Math.abs(rs) < AISLE + 0.4;
            double h = b.random.nextDouble();
            if (h < 0.4 || aisle) {
                put(spot, 0, h < 0.3 ? Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM)
                        : Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            } else if (h < 0.7) {
                put(spot, 0, gray);
                put(spot, 1, b.random.nextBoolean() ? Blocks.IRON_TRAPDOOR.defaultBlockState() : null);
            } else {
                put(spot, 0, bars);
                put(spot, 1, bars);
            }
        }
    }
}
