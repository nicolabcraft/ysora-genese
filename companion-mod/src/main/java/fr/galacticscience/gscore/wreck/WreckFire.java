package fr.galacticscience.gscore.wreck;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import earth.terrarium.adastra.api.events.AdAstraEvents;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * The fires of a ship that has just crashed. A fire burns on a block that burns for ever (netherrack, magma block: the infiniburn tag of
 * the dimension), hidden in the ground or in the floor, so it never spreads to the hull (concrete, iron and stone do not catch) and
 * never eats the furniture (no flammable block is used in the wreck, see {@link WreckInterior}). They stand around and on the pieces and
 * in the crater, and a few of them right next to the wake cell (see {@link #placeNearWake}): the player opens the eyes in the fire. None
 * stands on the wake cell or on the eight cells round it, in the aisle of a piece or on the way to the emergency module.
 *
 * <p>The overworld of Ysora is airless (Ad Astra): its random tick puts out every fire and every campfire within seconds. {@link
 * #environmentTick} spares the fires that stand on fuel inside the zone of the wreck ({@link #ZONE_RADIUS} blocks round the crash point)
 * for a few minutes, so that the wreck still burns when the player wakes up, and lets them go out one after the other afterwards: a fire
 * that has aged out is put out with one chance in four each time the tick finds it, the others start again. Outside the zone the rule of
 * the planet applies: a fire there goes out.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class WreckFire {
    private static final Logger LOGGER = LogUtils.getLogger();
    /**
     * Half side, in blocks, of the square round the crash point where the fires of the wreck are spared by Ad Astra. Everything the wreck
     * builds lies in the square of {@code WreckBuilder.HALF} (64) blocks round the centre of the crater, which is within a few blocks of
     * the crash point, so the margin covers the pieces, the crater and the fires round them.
     */
    static final int ZONE_RADIUS = 72;
    /** Out of ten, the share of fires that stand on netherrack (the others on a magma block, which glows through the flames). */
    private static final double NETHERRACK = 0.6;
    /** Radius around the wake cell where nothing burns, and distance to the way to the module. */
    private static final double WAKE_CLEAR = 18.0;
    private static final double ROUTE_BAND = 15.0;
    private static final double ROUTE_BEYOND = 12.0;
    /** Cosine of the angle (from the direction of the module) under which a column is on the side that faces the module. */
    private static final double FACING = 0.15;

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> AdAstraEvents.EnvironmentTickEvent.register(WreckFire::environmentTick));
    }

    /**
     * Listener of {@code EnvironmentTickEvent}: false spares the block. Inside the zone of the wreck, a fire on a block that burns for ever
     * is spared while it is young, then put out with one chance in four each time it is found old (the others start again); a lit campfire
     * on hay or on fuel (a signal fire) is put out with one chance in 24. Anything else, and everything outside the zone, keeps the rule of
     * the planet.
     */
    private static boolean environmentTick(ServerLevel level, BlockPos pos, BlockState state, short temperature) {
        if (state.getBlock() instanceof FireBlock) {
            if (!level.getBlockState(pos.below()).is(level.dimensionType().infiniburn()) || !inWreckZone(level, pos)) {
                return true;
            }
            if (state.getValue(FireBlock.AGE) < 15) {
                return false;
            }
            if (level.random.nextInt(4) == 0) {
                return true;
            }
            level.setBlock(pos, state.setValue(FireBlock.AGE, 0), Block.UPDATE_CLIENTS);
            return false;
        }
        if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) {
            BlockState below = level.getBlockState(pos.below());
            return !(below.is(Blocks.HAY_BLOCK) || below.is(level.dimensionType().infiniburn())) || !inWreckZone(level, pos)
                    || level.random.nextInt(24) == 0;
        }
        return true;
    }

    /**
     * True when the block is in the overworld, in the square of {@link #ZONE_RADIUS} blocks round the crash point of the wreck (kept in
     * {@link PlanetState}). False in a world without a wreck: there, no fire is spared.
     */
    static boolean inWreckZone(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        BlockPos crash = PlanetState.get(level.getServer()).getCrashPos();
        return crash != null && Math.abs(pos.getX() - crash.getX()) <= ZONE_RADIUS && Math.abs(pos.getZ() - crash.getZ()) <= ZONE_RADIUS;
    }

    // ------------------------------------------------------------------ placing the fires

    private final WreckBuilder b;
    private final WreckPlan plan;
    private final WreckInterior interior;
    private final BlockPos wake;
    @Nullable
    private final BlockPos pad;
    private final List<BlockPos> fires = new ArrayList<>();

    WreckFire(WreckBuilder builder, WreckInterior interior, BlockPos wake, @Nullable BlockPos pad) {
        this.b = builder;
        this.plan = builder.plan;
        this.interior = interior;
        this.wake = wake;
        this.pad = pad;
    }

    /** The cells where a fire stands (feet level), for the logs. */
    List<BlockPos> fires() {
        return fires;
    }

    /**
     * Fires around the pieces and in the crater, a few in the hollow of each piece (the torn end, the engine room, the hold), and two more
     * smoke columns from signal fires, so that the wreck smokes from far away.
     */
    void place(WreckSection main, WreckSection rear) {
        // inside: along the flanks of the engine room and of the hold, out of the aisle
        // (the section the player wakes in stays clear: its torn end is the way out)
        for (int i = 0; i < 8; i++) {
            interiorFire(rear, 11.0 + b.random.nextDouble() * 12.0, side(i) * (3.2 + b.random.nextDouble() * 1.2));
        }
        // outside: along both pieces, on both sides, near the torn ends, and in the crater
        for (WreckSection s : List.of(main, rear)) {
            for (int i = 0; i < 60; i++) {
                double t = -3.0 + b.random.nextDouble() * (s.length + 6.0);
                double rs = side(i) * (6.5 + b.random.nextDouble() * 5.0);
                Vec3 p = s.at(t, rs, 0);
                groundFire(Mth.floor(p.x), Mth.floor(p.z));
            }
        }
        for (int i = 0; i < 80; i++) {
            double angle = b.random.nextDouble() * Math.PI * 2;
            double distance = 4 + b.random.nextDouble() * 15;
            groundFire(b.cx + (int) Math.round(Math.cos(angle) * distance), b.cz + (int) Math.round(Math.sin(angle) * distance));
        }
        // signal fires: one at the nose, one at the stern
        for (WreckSection s : List.of(main, rear)) {
            Vec3 p = s.at(s.length * (s == main ? 0.85 : 0.2), s == main ? 9.0 : -9.0, 0);
            int[] spot = b.findFree(Mth.floor(p.x), Mth.floor(p.z), 9);
            if (spot != null && clearOfWay(spot[0], spot[1])) {
                b.buildVent(spot[0], spot[1]);
            }
        }
        placeNearWake();
    }

    // ------------------------------------------------------------------ fires at the wake

    /** Reach, in blocks, of the simulated walk from the wake cell (a square round it). */
    private static final int ROUTE_RADIUS = 40;
    /** Cells of the routes count for the clearance when they are within this horizontal distance of the wake cell. */
    private static final double ROUTE_NEAR = 14.0;
    /** Exits of the square that cost at most this many steps more (walked plus distance left) than the best one count as well. */
    private static final int EXIT_SLACK = 6;
    /** A fire stands at least this far (Chebyshev, in columns) from every cell of the route: two free cells on each side of it. */
    private static final int ROUTE_MARGIN = 3;
    /** Number of fires near the wake cell: at most {@link #NEAR_MAX}, and rings of growing reach until {@link #NEAR_WANTED} are found. */
    private static final int NEAR_MAX = 6;
    private static final int NEAR_WANTED = 4;
    private static final double[] NEAR_RINGS = {5.9, 7.5, 9.5};
    /** Eye of the player over the feet, and the cosine of half the width of the field of view the fires are wanted in (55 degrees). */
    private static final double EYE = 1.62;
    private static final double IN_VIEW = Math.cos(Math.toRadians(55));
    /** The walking rules of tools/ship/walk_wreck.py: what a player walks through. */
    private static final Set<String> WALK_THROUGH = Set.of("short_grass", "tall_grass", "snow", "redstone_wire", "tripwire", "lever");
    private static final Pattern WALK_THROUGH_SUFFIX = Pattern.compile(
            "(_button|torch|_sign|flower|sapling|fern|_carpet|vine|_pressure_plate|banner|sliding_door|_door|_trapdoor)$");
    private final Map<Block, Boolean> walkThrough = new HashMap<>();
    private final Map<Long, Boolean> solids = new HashMap<>();

    /** A cell near the wake cell where a fire may stand (feet level), with its distance to the wake cell and its worth. */
    private record Near(int x, int y, int z, double distance, double worth) {
    }

    /**
     * A few fires right next to the wake cell, so that the player opens the eyes in the fire: in the piece where it wakes, along its
     * flanks, and in the crater round the torn end. Each stands on hidden fuel like the others, at least two cells away from the wake
     * cell, and keeps {@link #ROUTE_MARGIN} columns away from every cell of the walk from the wake cell to the module: the route is
     * simulated here on the planned blocks with the rules of {@code walk_wreck.py}, and all its shortest variants count. Among the cells
     * that qualify, those the player sees from the wake cell and in front of it come first, spread round.
     */
    private void placeNearWake() {
        if (pad == null) {
            LOGGER.warn("Meridian fires: no emergency module, so no route to keep clear and no fire next to the wake cell {}", wake);
            return;
        }
        long started = System.nanoTime();
        List<int[]> route = routeNearWake();
        long routeMillis = (System.nanoTime() - started) / 1_000_000;
        double fx = pad.getX() - wake.getX();
        double fz = pad.getZ() - wake.getZ();
        double facing = Math.hypot(fx, fz);
        List<Near> chosen = new ArrayList<>();
        for (double ring : NEAR_RINGS) {
            List<Near> candidates = nearCandidates(ring, route, facing < 1.0 ? 0 : fx / facing, facing < 1.0 ? 0 : fz / facing);
            for (Near c : chosen) {
                candidates.removeIf(o -> Math.max(Math.abs(o.x() - c.x()), Math.abs(o.z() - c.z())) < 2);
            }
            while (chosen.size() < NEAR_MAX && !candidates.isEmpty()) {
                Near best = candidates.get(0);
                double bestWorth = -Double.MAX_VALUE;
                for (Near c : candidates) {
                    double worth = c.worth() - spreadPenalty(c, chosen);
                    if (worth > bestWorth) {
                        bestWorth = worth;
                        best = c;
                    }
                }
                final Near picked = best;
                candidates.removeIf(c -> Math.max(Math.abs(c.x() - picked.x()), Math.abs(c.z() - picked.z())) < 2);
                chosen.add(picked);
            }
            if (chosen.size() >= NEAR_WANTED) {
                break;
            }
        }
        for (Near c : chosen) {
            light(c.x(), c.y() - 1, c.z());
            b.occupied.add(BlockPos.asLong(c.x(), 0, c.z()));
        }
        LOGGER.info("Meridian fires next to the wake cell {}: {} fires {}, route kept clear over {} cells (searched in {} ms)", wake, chosen.size(),
                chosen.stream().map(c -> "(" + c.x() + " " + c.y() + " " + c.z() + ")@" + String.format("%.1f", c.distance())).toList(),
                route.size(), routeMillis);
    }

    /** Fires closer than 5 blocks to a chosen one are less wanted: the fires of the wake should be spread round, not heaped. */
    private static double spreadPenalty(Near c, List<Near> chosen) {
        double penalty = 0;
        for (Near o : chosen) {
            double d = Math.hypot(c.x() - o.x(), c.z() - o.z());
            penalty += d < 5.0 ? (5.0 - d) * 0.6 : 0;
        }
        return penalty;
    }

    /** The cells within the ring of the wake cell where a fire may stand, each with its worth (the caller picks the best). */
    private List<Near> nearCandidates(double ring, List<int[]> route, double forwardX, double forwardZ) {
        List<Near> out = new ArrayList<>();
        int reach = (int) Math.ceil(ring);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) < 2) {
                    continue;
                }
                int x = wake.getX() + dx;
                int z = wake.getZ() + dz;
                int y = standingFeet(x, wake.getY(), z);
                if (y == Integer.MIN_VALUE) {
                    continue;
                }
                double dy = y - wake.getY();
                double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (distance > ring || !solidFloor(x, y - 1, z) || !safeAround(x, y, z) || nearRoute(x, y, z, route)) {
                    continue;
                }
                double cos = (dx * forwardX + dz * forwardZ) / Math.max(1.0, Math.hypot(dx, dz));
                double worth = (visibleFromWake(x, y, z) ? 3.0 : 0.0) + (cos > IN_VIEW ? 2.0 : 0.0) + 0.5 * cos - Math.abs(distance - 4.0) * 0.15
                        + b.hash(x, y, z, 82) * 0.3;
                out.add(new Near(x, y, z, distance, worth));
            }
        }
        return out;
    }

    /** The feet cell of the column nearest to the given height (within three cells): two cells of air over something. */
    private int standingFeet(int x, int y, int z) {
        for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3}) {
            if (plan.get(x, y + dy, z).isAir() && plan.get(x, y + dy + 1, z).isAir() && !plan.get(x, y + dy - 1, z).isAir()) {
                return y + dy;
            }
        }
        return Integer.MIN_VALUE;
    }

    /** A floor that can become fuel: a full block or a slab, without block entity (no barrel, no bed) and that does not burn. */
    private boolean solidFloor(int x, int y, int z) {
        BlockState state = plan.get(x, y, z);
        BlockPos pos = new BlockPos(x, y, z);
        return !state.hasBlockEntity() && state.getFlammability(b.level, pos, Direction.UP) == 0 && state.getFluidState().isEmpty()
                && (state.isCollisionShapeFullBlock(b.level, pos) || state.getBlock() instanceof SlabBlock);
    }

    /** True when the cell is nearer than {@link #ROUTE_MARGIN} columns (and within three levels) to a cell of the route. */
    private static boolean nearRoute(int x, int y, int z, List<int[]> route) {
        for (int[] cell : route) {
            if (Math.abs(cell[1] - y) <= 3 && Math.max(Math.abs(cell[0] - x), Math.abs(cell[2] - z)) < ROUTE_MARGIN) {
                return true;
            }
        }
        return false;
    }

    /** True when nothing opaque stands on the straight line from the eyes of the player at the wake cell to the middle of the fire. */
    private boolean visibleFromWake(int x, int y, int z) {
        double ex = wake.getX() + 0.5;
        double ey = wake.getY() + EYE;
        double ez = wake.getZ() + 0.5;
        double dx = x + 0.5 - ex;
        double dy = y + 0.5 - ey;
        double dz = z + 0.5 - ez;
        int steps = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) / 0.25);
        for (int i = 1; i < steps; i++) {
            double f = (double) i / steps;
            BlockState state = plan.get(Mth.floor(ex + dx * f), Mth.floor(ey + dy * f), Mth.floor(ez + dz * f));
            if (!state.isAir() && state.canOcclude()) {
                return false;
            }
        }
        return true;
    }

    /**
     * The cells of the walk from the wake cell towards the module that lie within {@link #ROUTE_NEAR} blocks of it: every shortest
     * variant of it, towards the best exit and towards every exit that is nearly as good. The walk is the one of {@code walk_wreck.py}
     * (a step sideways, up one block or down three at most, two cells high, through doors and grass), over the planned blocks, in the
     * square of {@link #ROUTE_RADIUS} blocks round the wake cell, which the wreck has read and so is loaded; the way leaves the square
     * where the walk comes nearest to the module.
     */
    private List<int[]> routeNearWake() {
        int wx = wake.getX();
        int wz = wake.getZ();
        long start = wake.asLong();
        Map<Long, Integer> distance = new HashMap<>();
        Map<Long, List<Long>> parents = new HashMap<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        distance.put(start, 0);
        queue.add(start);
        while (!queue.isEmpty()) {
            long at = queue.poll();
            int x = BlockPos.getX(at);
            int y = BlockPos.getY(at);
            int z = BlockPos.getZ(at);
            int d = distance.get(at);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                int nx = x + direction.getStepX();
                int nz = z + direction.getStepZ();
                if (Math.abs(nx - wx) > ROUTE_RADIUS || Math.abs(nz - wz) > ROUTE_RADIUS) {
                    continue;
                }
                for (int dy : new int[] {1, 0, -1, -2, -3}) {
                    int ny = y + dy;
                    if (!standing(nx, ny, nz) || dy == 1 && solid(x, y + 2, z) || dy < 0 && !clearDrop(nx, nz, y, dy)) {
                        continue;
                    }
                    long next = BlockPos.asLong(nx, ny, nz);
                    Integer known = distance.get(next);
                    if (known == null) {
                        distance.put(next, d + 1);
                        parents.computeIfAbsent(next, k -> new ArrayList<>()).add(at);
                        queue.add(next);
                    } else if (known == d + 1) {
                        parents.get(next).add(at);
                    }
                    break;
                }
            }
        }
        // the exits: when the walk reaches the edge of the square, the edge cells from which the module is nearest (distance walked plus
        // distance left, with some slack: the shortest way to the module does not always leave by the best of them); else the cell
        // where the walk comes nearest to the module
        long nearest = start;
        double nearestLeft = Double.MAX_VALUE;
        double bestEdge = Double.MAX_VALUE;
        Map<Long, Double> edge = new HashMap<>();
        for (Map.Entry<Long, Integer> entry : distance.entrySet()) {
            int x = BlockPos.getX(entry.getKey());
            int y = BlockPos.getY(entry.getKey());
            int z = BlockPos.getZ(entry.getKey());
            double left = Math.abs(x - pad.getX()) + Math.abs(y - pad.getY()) + Math.abs(z - pad.getZ());
            if (left < nearestLeft) {
                nearestLeft = left;
                nearest = entry.getKey();
            }
            if (Math.max(Math.abs(x - wx), Math.abs(z - wz)) >= ROUTE_RADIUS - 1) {
                double total = entry.getValue() + left;
                edge.put(entry.getKey(), total);
                bestEdge = Math.min(bestEdge, total);
            }
        }
        Set<Long> seen = new HashSet<>();
        ArrayDeque<Long> back = new ArrayDeque<>();
        if (edge.isEmpty()) {
            back.add(nearest);
        } else {
            for (Map.Entry<Long, Double> entry : edge.entrySet()) {
                if (entry.getValue() <= bestEdge + EXIT_SLACK) {
                    back.add(entry.getKey());
                }
            }
        }
        List<int[]> route = new ArrayList<>();
        while (!back.isEmpty()) {
            long at = back.poll();
            if (!seen.add(at)) {
                continue;
            }
            int x = BlockPos.getX(at);
            int z = BlockPos.getZ(at);
            if (Math.hypot(x - wx, z - wz) <= ROUTE_NEAR) {
                route.add(new int[] {x, BlockPos.getY(at), z});
            }
            back.addAll(parents.getOrDefault(at, List.of()));
        }
        return route;
    }

    /** Two cells of room over something solid, as {@code Grid.standing} of walk_wreck.py. */
    private boolean standing(int x, int y, int z) {
        return !solid(x, y, z) && !solid(x, y + 1, z) && solid(x, y - 1, z);
    }

    /** Walking in at the old level, then dropping: the cells of the column from the end of the drop to the head of the old level are free. */
    private boolean clearDrop(int nx, int nz, int y, int dy) {
        for (int k = dy; k < 2; k++) {
            if (solid(nx, y + k, nz)) {
                return false;
            }
        }
        return true;
    }

    /** True for what stops a walker: anything that is not air, grass, a door, a plate and the like. A column that is not loaded stops it. */
    private boolean solid(int x, int y, int z) {
        long key = BlockPos.asLong(x, y, z);
        Boolean known = solids.get(key);
        if (known == null) {
            known = !plan.has(x, y, z) && !b.level.hasChunkAt(new BlockPos(x, y, z)) || !walkable(plan.get(x, y, z));
            solids.put(key, known);
        }
        return known;
    }

    private boolean walkable(BlockState state) {
        if (state.isAir()) {
            return true;
        }
        return walkThrough.computeIfAbsent(state.getBlock(), block -> {
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
            return WALK_THROUGH.contains(path) || WALK_THROUGH_SUFFIX.matcher(path).find();
        });
    }

    private static int side(int i) {
        return (i & 1) == 0 ? 1 : -1;
    }

    /**
     * True when the column is out of the way from the wake cell to the module. The player does not walk the straight line: the hull and
     * the crater send the way round, and it often leaves the wreck by the torn end behind the wake cell. So three things stay clear:
     * the disc of {@link #WAKE_CLEAR} blocks round the wake cell, the whole half of the plane that faces the module (the way goes through
     * it whatever the terrain does), and a band of {@link #ROUTE_BAND} blocks on each side of the line to the module. Fires burn on the
     * other half, all round the pieces and in the far half of the crater.
     */
    private boolean clearOfWay(int x, int z) {
        double dx = x + 0.5 - (wake.getX() + 0.5);
        double dz = z + 0.5 - (wake.getZ() + 0.5);
        double distance = Math.hypot(dx, dz);
        if (distance < WAKE_CLEAR) {
            return false;
        }
        if (pad == null) {
            return true;
        }
        double ex = pad.getX() - wake.getX();
        double ez = pad.getZ() - wake.getZ();
        double length = Math.hypot(ex, ez);
        if (length < 1.0) {
            return true;
        }
        double along = (dx * ex + dz * ez) / length;
        double lateral = Math.abs(dx * ez - dz * ex) / length;
        boolean facing = along / distance > FACING && along <= length + ROUTE_BEYOND;
        boolean band = lateral < ROUTE_BAND && along > -ROUTE_BEYOND && along <= length + ROUTE_BEYOND;
        return !facing && !band;
    }

    /** A fire on the ground at the column, on the hidden fuel that replaces the top block. Not on the hull, the debris or the module. */
    private void groundFire(int x, int z) {
        if (!b.free(x, z) || !clearOfWay(x, z)) {
            return;
        }
        int g = b.groundAt(x, z);
        if (g + 2 >= b.level.getMaxBuildHeight() || !plan.get(x, g + 1, z).isAir() || !plan.get(x, g + 2, z).isAir() || !safeAround(x, g + 1, z)) {
            return;
        }
        light(x, g, z);
        b.occupied.add(BlockPos.asLong(x, 0, z));
    }

    /** A fire on the floor of a piece (the floor block becomes the fuel), clear of the aisle and of the wake cell. */
    private void interiorFire(WreckSection s, double t, double rs) {
        WreckInterior.Spot spot = interior.spot(s, t, rs);
        if (spot == null || Math.abs(rs) < WreckInterior.AISLE + 1.0 || !clearOfWay(spot.x(), spot.z()) || !safeAround(spot.x(), spot.y(), spot.z())) {
            return;
        }
        light(spot.x(), spot.y() - 1, spot.z());
    }

    /**
     * True when no flammable block touches the cell or the cells around it (nothing the fire could catch) and no barrel of loot stands
     * within two cells (the player must get to it without walking next to the flames).
     */
    private boolean safeAround(int x, int y, int z) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (plan.get(x + dx, y + dy, z + dz).is(Blocks.BARREL)) {
                        return false;
                    }
                }
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (plan.get(x + dx, y + dy, z + dz).getFlammability(b.level, new BlockPos(x + dx, y + dy, z + dz), Direction.UP) > 0) {
                        return false;
                    }
                }
            }
        }
        return plan.get(x, y, z).isAir();
    }

    private void light(int x, int y, int z) {
        boolean netherrack = b.hash(x, y, z, 81) < NETHERRACK;
        plan.put(x, y, z, (netherrack ? Blocks.NETHERRACK : Blocks.MAGMA_BLOCK).defaultBlockState());
        plan.put(x, y + 1, z, Blocks.FIRE.defaultBlockState());
        fires.add(new BlockPos(x, y + 1, z));
    }
}
