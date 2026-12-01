package fr.galacticscience.gscore.wreck;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/**
 * Builds the wreck of the Meridian: a shallow impact crater, a fuselage broken in two pieces, a cryogenic capsule,
 * a VESTA post, loot barrels, scattered debris and two smoking vents. Everything is computed from the world seed and
 * the centre, so the same world always gets the same wreck. Nothing is read from a structure file.
 */
public final class WreckBuilder {
    public static final ResourceKey<LootTable> GALLEY = lootTable("chests/meridian_galley");
    public static final ResourceKey<LootTable> CARGO = lootTable("chests/meridian_cargo");
    public static final ResourceKey<LootTable> LAB = lootTable("chests/meridian_lab");

    /** What a build did: where players wake up, the capsule, the barrels, and how many blocks changed. */
    public record Result(BlockPos spawn, BlockPos capsule, List<BlockPos> barrels, int changed) {
    }

    private static final int HALF = 44;
    private static final int SIDE = 2 * HALF + 1;
    private static final double MAIN_RADIUS = 3.5;
    private static final double REAR_RADIUS = 3.2;
    /** A hull cell hanging further than this over the ground (a cliff edge) is left to overhang. */
    private static final int MAX_FILL = 14;

    private final ServerLevel level;
    private final WreckPlan plan;
    private final long seed;
    private final RandomSource random;
    private final int cx;
    private final int cz;
    private final int[] ground = new int[SIDE * SIDE];
    private final Set<Long> occupied = new HashSet<>();
    private final List<int[]> supports = new ArrayList<>();
    private final List<BlockPos> barrels = new ArrayList<>();
    private final List<ResourceKey<LootTable>> barrelTables = new ArrayList<>();

    private final BlockState hullPlating;
    private final BlockState regolith = ModBlocks.REGOLITH.get().defaultBlockState();
    private final BlockState regolithStone = ModBlocks.REGOLITH_STONE.get().defaultBlockState();
    private final BlockState cobbled = ModBlocks.COBBLED_REGOLITH_STONE.get().defaultBlockState();
    private final BlockState air = Blocks.AIR.defaultBlockState();

    private WreckBuilder(ServerLevel level, BlockPos center, long worldSeed) {
        this.level = level;
        this.plan = new WreckPlan(level);
        this.cx = center.getX();
        this.cz = center.getZ();
        this.seed = worldSeed ^ (cx * 341873128712L) ^ (cz * 132897987541L);
        this.random = RandomSource.create(seed);
        BlockState found = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("galactic:hull_plating"))
                .map(Block::defaultBlockState).orElse(null);
        this.hullPlating = found != null ? found : Blocks.WHITE_CONCRETE.defaultBlockState();
    }

    /**
     * Builds the wreck around the given column. The terrain is read once before anything changes, so build it on bare
     * ground: trees and old structures count as ground.
     */
    public static Result build(ServerLevel level, BlockPos center, long worldSeed) {
        return new WreckBuilder(level, center, worldSeed).run();
    }

    /**
     * The flattest place near the spawn point for the wreck: candidates on a coarse grid around it, scored by how much
     * the ground varies under the footprint, with a small price for distance. Canyons and plateau edges lose.
     */
    public static BlockPos findSite(ServerLevel level, BlockPos spawn) {
        BlockPos best = spawn;
        double bestScore = Double.MAX_VALUE;
        for (int dx = -24; dx <= 24; dx += 6) {
            for (int dz = -24; dz <= 24; dz += 6) {
                int x = spawn.getX() + dx;
                int z = spawn.getZ() + dz;
                double sum = 0;
                double sumSquares = 0;
                int min = Integer.MAX_VALUE;
                int max = Integer.MIN_VALUE;
                int count = 0;
                for (int sx = -22; sx <= 22; sx += 4) {
                    for (int sz = -22; sz <= 22; sz += 4) {
                        if (sx * sx + sz * sz > 22 * 22) {
                            continue;
                        }
                        int h = topSolidY(level, x + sx, z + sz);
                        sum += h;
                        sumSquares += (double) h * h;
                        min = Math.min(min, h);
                        max = Math.max(max, h);
                        count++;
                    }
                }
                double mean = sum / count;
                double deviation = Math.sqrt(Math.max(0, sumSquares / count - mean * mean));
                double score = (max - min) + 2 * deviation + 0.05 * Math.sqrt(dx * dx + dz * dz);
                if (score < bestScore) {
                    bestScore = score;
                    best = new BlockPos(x, spawn.getY(), z);
                }
            }
        }
        return best;
    }

    private static ResourceKey<LootTable> lootTable(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, path));
    }

    private Result run() {
        snapshotGround();
        digCrater();

        double theta = random.nextDouble() * Math.PI * 2;
        double mainLength = 19 + random.nextInt(3);
        double rearLength = 9 + random.nextInt(3);
        int flip = random.nextBoolean() ? 1 : -1;

        WreckSection main = placeMain(theta, mainLength);
        WreckSection rear = placeRear(main, theta, rearLength, flip);
        addWindows(main, rear, flip);

        buildSection(main, 12, new double[][] {{3, 2}, {9, 1}});
        buildSection(rear, 5, new double[][] {{3, 2}});
        for (int[] support : supports) {
            fillBelow(support[0], support[1], support[2]);
        }
        tornEdges(main);
        tornEdges(rear);

        Capsule capsule = furnishMain(main);
        furnishRear(rear);
        scorch();
        outsideBarrel(main, flip);
        vent(main.at(main.length, 0, 0), main.axis, 4.5 * flip);
        vent(main.origin, main.axis, -4.0 * flip);
        debris();

        BlockPos spawn = chooseSpawn(capsule);
        int changed = plan.apply();
        fillLoot();
        return new Result(spawn, capsule.center, List.copyOf(barrels), changed);
    }

    // ------------------------------------------------------------------ terrain

    private void snapshotGround() {
        for (int dx = -HALF; dx <= HALF; dx++) {
            for (int dz = -HALF; dz <= HALF; dz++) {
                ground[(dx + HALF) * SIDE + dz + HALF] = surfaceY(cx + dx, cz + dz);
            }
        }
    }

    /** Top solid block of a column. The chunk is loaded (or generated) first: Level.getHeight answers the minimum height for unloaded chunks. */
    private int surfaceY(int x, int z) {
        return topSolidY(level, x, z);
    }

    private static int topSolidY(ServerLevel level, int x, int z) {
        return level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);
    }

    private int groundAt(int x, int z) {
        int dx = x - cx;
        int dz = z - cz;
        if (Math.abs(dx) > HALF || Math.abs(dz) > HALF) {
            return surfaceY(x, z);
        }
        return ground[(dx + HALF) * SIDE + dz + HALF];
    }

    private void setGround(int x, int z, int y) {
        ground[(x - cx + HALF) * SIDE + z - cz + HALF] = y;
    }

    /**
     * A shallow bowl with a low rim. It follows the local relief (the old surface is only pulled 60 % of the way
     * towards the average height), so the bowl never turns into a flat plate on a slope.
     */
    private void digCrater() {
        double radius = 11 + random.nextInt(3);
        double depth = 2.2 + random.nextDouble();
        List<Integer> heights = new ArrayList<>();
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                if (dx * dx + dz * dz <= 64) {
                    heights.add(groundAt(cx + dx, cz + dz));
                }
            }
        }
        heights.sort(Integer::compare);
        double reference = heights.get(heights.size() / 2);
        int reach = (int) Math.ceil(radius + 5);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > radius + 5) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                int old = groundAt(x, z);
                double blend = d <= radius ? 1.0 : smooth((radius + 5 - d) / 5.0);
                double bowl = d < radius ? depth * (1 - (d / radius) * (d / radius)) : 0;
                double lip = Math.max(0, 1.2 - Math.abs(d - (radius + 0.5)) / 2.2);
                double target = old + (reference - old) * 0.6 - bowl + lip;
                int height = (int) Math.round(old + (target - old) * blend);
                for (int y = height + 1; y <= old; y++) {
                    plan.cut(x, y, z);
                }
                for (int y = old + 1; y <= height; y++) {
                    plan.put(x, y, z, y == height ? craterTop(d, radius, x, y, z) : fillBlock(x, y, z));
                }
                if (height <= old && d <= radius + 1 && (height < old || hash(x, 0, z, 7) < 0.55)) {
                    plan.put(x, height, z, craterTop(d, radius, x, height, z));
                }
                setGround(x, z, height);
            }
        }
    }

    private static double smooth(double value) {
        double v = Mth.clamp(value, 0, 1);
        return v * v * (3 - 2 * v);
    }

    /** Compacted regolith, fused to glass and obsidian near the point of impact. */
    private BlockState craterTop(double d, double radius, int x, int y, int z) {
        double h = hash(x, y, z, 3);
        if (d < 4.5) {
            if (h < 0.12) {
                return Blocks.TINTED_GLASS.defaultBlockState();
            }
            if (h < 0.22) {
                return Blocks.OBSIDIAN.defaultBlockState();
            }
        }
        if (d >= radius - 1) {
            return h < 0.45 ? cobbled : h < 0.8 ? regolith : regolithStone;
        }
        return h < 0.5 ? regolithStone : h < 0.8 ? cobbled : regolith;
    }

    private BlockState fillBlock(int x, int y, int z) {
        double h = hash(x, y, z, 4);
        return h < 0.5 ? regolithStone : h < 0.8 ? cobbled : regolith;
    }

    // ------------------------------------------------------------------ fuselage

    /** The forward piece: nose sealed and half buried near the crater centre, torn end up the rim. */
    private WreckSection placeMain(double theta, double length) {
        double back = 7 + random.nextDouble() * 2 - 1;
        double noseX = cx + 0.5 - Math.cos(theta) * back;
        double noseZ = cz + 0.5 - Math.sin(theta) * back;
        double pitch = pitchFor(noseX, noseZ, theta, length, 0.14, 0.30, 0.10);
        double roll = (random.nextDouble() - 0.5) * 0.12;
        Vec3 origin = settle(noseX, noseZ, theta, pitch, length, MAIN_RADIUS);
        return new WreckSection(origin, theta, pitch, roll, length, MAIN_RADIUS, true, false, false, true, random);
    }

    /** The stern piece: thrown past the break, sideways, turned and rolled, its engine end sealed. */
    private WreckSection placeRear(WreckSection main, double theta, double length, int flip) {
        Vec3 tail = main.at(main.length, 0, 0);
        double lateral = 6 + random.nextDouble() * 2;
        double gap = 2.5 + random.nextDouble() * 1.5;
        double x = tail.x + Math.cos(theta) * gap - Math.sin(theta) * lateral * flip;
        double z = tail.z + Math.sin(theta) * gap + Math.cos(theta) * lateral * flip;
        double yaw = theta + flip * (0.35 + random.nextDouble() * 0.2);
        double pitch = pitchFor(x, z, yaw, length, -0.10, 0.30, 0.0);
        double roll = flip * (0.25 + random.nextDouble() * 0.15);
        Vec3 origin = settle(x, z, yaw, pitch, length, REAR_RADIUS);
        return new WreckSection(origin, yaw, pitch, roll, length, REAR_RADIUS, false, true, true, false, random);
    }

    /** Pitch that follows the slope of the ground along the axis, plus a little nose down bias. */
    private double pitchFor(double x, double z, double yaw, double length, double min, double max, double bias) {
        double horizontal = length * 0.97;
        int start = groundAt(Mth.floor(x), Mth.floor(z));
        int end = groundAt(Mth.floor(x + Math.cos(yaw) * horizontal), Mth.floor(z + Math.sin(yaw) * horizontal));
        double slope = Math.atan2(end - start, horizontal) + bias + (random.nextDouble() - 0.5) * 0.08;
        return Mth.clamp(slope, min, max);
    }

    /** Height of the axis start so that the hull sinks about half a block into the ground on average. */
    private Vec3 settle(double x, double z, double yaw, double pitch, double length, double radius) {
        double sum = 0;
        int count = 0;
        for (double t = 0; t <= length; t += 1.0) {
            double px = x + Math.cos(yaw) * Math.cos(pitch) * t;
            double pz = z + Math.sin(yaw) * Math.cos(pitch) * t;
            sum += groundAt(Mth.floor(px), Mth.floor(pz)) + 1 - Math.sin(pitch) * t;
            count++;
        }
        return new Vec3(x, sum / count + radius - 0.5, z);
    }

    private void addWindows(WreckSection main, WreckSection rear, int flip) {
        main.windows.add(new double[] {main.length - 9.5, main.length + 1, 0, 1.3});
        main.windows.add(new double[] {5, 10, -flip * 1.6, 0.5});
        rear.windows.add(new double[] {3, 8, flip * 1.7, 0.6});
        for (WreckSection section : List.of(main, rear)) {
            for (int i = 0; i < 3; i++) {
                double t = 2 + random.nextDouble() * (section.length - 6);
                section.windows.add(new double[] {t, t + 2.5, (random.nextDouble() - 0.5) * 5, 0.3});
            }
        }
    }

    private boolean inWindow(WreckSection section, double t, double phi, int x, int y, int z) {
        double edge = (hash(x, y, z, 5) - 0.4) * 0.28;
        for (double[] window : section.windows) {
            double nt = (t - (window[0] + window[1]) / 2) / ((window[1] - window[0]) / 2);
            double np = Mth.wrapDegrees((float) Math.toDegrees(phi - window[2])) / Math.toDegrees(window[3]);
            if (1 - Math.max(Math.abs(nt), Math.abs(np)) > edge) {
                return true;
            }
        }
        return false;
    }

    private void buildSection(WreckSection s, int ribAt, double[][] stripes) {
        int[] box = s.boundingBox();
        double uy = s.up.y;
        for (int x = box[0]; x <= box[3]; x++) {
            for (int z = box[2]; z <= box[5]; z++) {
                for (int y = box[1]; y <= box[4]; y++) {
                    Vec3 q = new Vec3(x + 0.5, y + 0.5, z + 0.5).subtract(s.origin);
                    double t = q.dot(s.axis);
                    if (t < 0 || t >= s.length) {
                        continue;
                    }
                    double ru = q.dot(s.up);
                    double rs = q.dot(s.side);
                    double r = Math.sqrt(ru * ru + rs * rs);
                    if (r > s.radius) {
                        continue;
                    }
                    double phi = Math.atan2(rs, ru);
                    double low = s.tornStart ? WreckSection.jag(s.jagStart, phi) : 0;
                    double high = s.tornEnd ? s.length - WreckSection.jag(s.jagEnd, phi) : s.length;
                    if (t < low || t >= high) {
                        continue;
                    }
                    if ((s.sealedStart && t < 1.0) || (s.sealedEnd && t >= s.length - 1.0)) {
                        plan.put(x, y, z, bulkhead(x, y, z, r));
                        hull(x, y, z);
                    } else if (r > s.radius - WreckSection.WALL) {
                        if (y > groundAt(x, z) && inWindow(s, t, phi, x, y, z)) {
                            continue;
                        }
                        double nearTear = Math.min(s.tornEnd ? high - t : 99, s.tornStart ? t - low : 99);
                        plan.put(x, y, z, skin(s, t, phi, ribAt, stripes, nearTear, x, y, z));
                        hull(x, y, z);
                    } else if (ru >= -s.floorDepth) {
                        plan.put(x, y, z, air);
                    } else if (ru >= -s.floorDepth - uy) {
                        plan.put(x, y, z, floor(x, y, z));
                        s.floorY.merge(WreckSection.column(x, z), y, Math::max);
                        supports.add(new int[] {x, y, z});
                    }
                }
            }
        }
    }

    private void hull(int x, int y, int z) {
        occupied.add(BlockPos.asLong(x, 0, z));
        supports.add(new int[] {x, y, z});
    }

    private BlockState bulkhead(int x, int y, int z, double r) {
        if (r < 1.6) {
            return Blocks.BLACK_CONCRETE.defaultBlockState();
        }
        return hash(x, y, z, 6) < 0.8 ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : Blocks.GRAY_CONCRETE.defaultBlockState();
    }

    private BlockState skin(WreckSection s, double t, double phi, int ribAt, double[][] stripes,
            double nearTear, int x, int y, int z) {
        double h = hash(x, y, z, 1);
        double sideAngle = Math.abs(Math.abs(phi) - Math.PI / 2);
        if (sideAngle < 0.22 && t > 2 && t < s.length - 2 && Math.floorMod((int) Math.floor(t), 4) < 2 && h > 0.12) {
            return Blocks.GLASS.defaultBlockState();
        }
        if (nearTear < 2.5 && h < 0.3) {
            return h < 0.12 ? Blocks.BLACK_CONCRETE.defaultBlockState() : Blocks.GRAY_CONCRETE.defaultBlockState();
        }
        for (double[] stripe : stripes) {
            if (t >= stripe[0] && t < stripe[0] + stripe[1]) {
                return h < 0.85 ? Blocks.ORANGE_CONCRETE.defaultBlockState() : Blocks.ORANGE_TERRACOTTA.defaultBlockState();
            }
        }
        if (t >= ribAt && t < ribAt + 1) {
            return hullPlating;
        }
        if (h > 0.97) {
            return Blocks.GRAY_CONCRETE.defaultBlockState();
        }
        return h < 0.84 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    }

    /** Floor plates: smooth stone slabs set in the upper half of the cell, with plain stone in between. */
    private BlockState floor(int x, int y, int z) {
        if (hash(x, y, z, 2) < 0.25) {
            return Blocks.SMOOTH_STONE.defaultBlockState();
        }
        return Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    /** Fills the free cells under a hull or floor cell down to the ground, so nothing floats. */
    private void fillBelow(int x, int y, int z) {
        int g = groundAt(x, z);
        for (int yy = y - 1; yy > g && yy > y - MAX_FILL; yy--) {
            if (plan.has(x, yy, z)) {
                break;
            }
            plan.put(x, yy, z, fillBlock(x, yy, z));
        }
    }

    /** Bent bars sticking out of the torn edges. */
    private void tornEdges(WreckSection s) {
        for (int i = 0; i < 9; i++) {
            double phi = random.nextDouble() * Math.PI * 2 - Math.PI;
            double radial = s.radius - 0.6;
            double t = s.tornEnd ? s.length - WreckSection.jag(s.jagEnd, phi) + 0.5 : WreckSection.jag(s.jagStart, phi) - 0.5;
            double dir = s.tornEnd ? 1 : -1;
            int run = 1 + random.nextInt(3);
            for (int k = 0; k < run; k++) {
                Vec3 p = s.at(t + dir * k, Math.sin(phi) * radial, Math.cos(phi) * radial);
                int x = Mth.floor(p.x);
                int y = Mth.floor(p.y);
                int z = Mth.floor(p.z);
                if (y > groundAt(x, z) && !plan.has(x, y, z) && plan.get(x, y, z).isAir()) {
                    plan.put(x, y, z, Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }
    }

    // ------------------------------------------------------------------ interior

    private record Capsule(BlockPos center, BlockPos foot, Direction forward, Direction across) {
    }

    /** The free cell on the floor at about this place, moving towards the axis when the wall is in the way. */
    @Nullable
    private BlockPos floorCell(WreckSection s, double t, double rs) {
        for (double shrink = 1.0; shrink > 0.1; shrink -= 0.2) {
            Vec3 p = s.at(t, rs * shrink, -s.floorDepth + 0.5);
            int x = Mth.floor(p.x);
            int z = Mth.floor(p.z);
            Integer floorY = s.floorY.get(WreckSection.column(x, z));
            if (floorY != null && plan.get(x, floorY + 1, z).isAir() && plan.get(x, floorY + 2, z).isAir()) {
                return new BlockPos(x, floorY + 1, z);
            }
        }
        return null;
    }

    private Capsule furnishMain(WreckSection main) {
        Direction forward = Math.abs(main.axis.x) > Math.abs(main.axis.z)
                ? (main.axis.x > 0 ? Direction.EAST : Direction.WEST)
                : (main.axis.z > 0 ? Direction.SOUTH : Direction.NORTH);
        Direction across = forward.getClockWise();
        double tc = main.length - 6.5;
        BlockPos bay = floorCell(main, tc, 0);
        for (double shift = 0.5; bay == null && shift < 4; shift += 0.5) {
            bay = floorCell(main, tc - shift, 0);
        }
        if (bay == null) {
            Vec3 p = main.at(tc, 0, -main.floorDepth + 0.5);
            bay = new BlockPos(Mth.floor(p.x), Mth.floor(p.y), Mth.floor(p.z));
        }
        int baseY = bay.getY() - 1;
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState glass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        for (int i = -1; i <= 3; i++) {
            for (int j = -1; j <= 1; j++) {
                BlockPos cell = bay.relative(forward, i).relative(across, j);
                for (int dy = 1; dy <= 4; dy++) {
                    plan.put(cell.getX(), baseY + dy, cell.getZ(), air);
                }
                if (i <= 2) {
                    plan.put(cell.getX(), baseY, cell.getZ(), iron);
                    fillBelow(cell.getX(), baseY, cell.getZ());
                }
            }
        }
        for (int i = -1; i <= 2; i++) {
            for (int j = -1; j <= 1; j++) {
                BlockPos cell = bay.relative(forward, i).relative(across, j);
                BlockState layer1 = null;
                if (i == -1) {
                    layer1 = iron;
                } else if (j == 0 && i <= 1) {
                    layer1 = Blocks.BLUE_ICE.defaultBlockState();
                } else if (j != 0 && !(j == -1 && i == 1)) {
                    layer1 = glass;
                }
                if (layer1 != null) {
                    plan.put(cell.getX(), baseY + 1, cell.getZ(), layer1);
                }
                if (i == -1 && j == 0) {
                    plan.put(cell.getX(), baseY + 2, cell.getZ(), Blocks.SEA_LANTERN.defaultBlockState());
                } else if ((j == 1 && i >= 0 && i <= 1) || (i == -1 && j == 1)) {
                    plan.put(cell.getX(), baseY + 2, cell.getZ(), glass);
                }
                if (i <= 0 && j >= 0 && !(i == -1 && j == 0)) {
                    plan.put(cell.getX(), baseY + 3, cell.getZ(), glass);
                }
            }
        }
        // The lid, torn off and propped against the long side.
        for (int i = 0; i <= 1; i++) {
            BlockPos cell = bay.relative(forward, i).relative(across, -2);
            BlockState lid = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true)
                    .setValue(TrapDoorBlock.FACING, across.getOpposite());
            plan.put(cell.getX(), baseY + 1, cell.getZ(), lid);
            plan.put(cell.getX(), baseY + 2, cell.getZ(), lid);
            fillBelow(cell.getX(), baseY + 1, cell.getZ());
        }

        vestaPost(main, tc, bay);
        double galleySide = main.side.x + main.side.z >= 0 ? -1.7 : 1.7;
        placeBarrel(floorCell(main, 7, galleySide), GALLEY);
        return new Capsule(bay.below(), bay.relative(forward, 3), forward, across);
    }

    /** A lectern with a dark screen behind it, facing the capsule, and the laboratory barrel next to it. */
    private void vestaPost(WreckSection main, double tc, BlockPos bay) {
        BlockPos post = null;
        for (double shift = 4.5; post == null && shift < 8; shift += 0.5) {
            post = floorCell(main, tc - shift, 1.5);
        }
        if (post == null) {
            placeBarrel(floorCell(main, tc - 3, -1.8), LAB);
            return;
        }
        Direction toCapsule = Math.abs(bay.getX() - post.getX()) > Math.abs(bay.getZ() - post.getZ())
                ? (bay.getX() > post.getX() ? Direction.EAST : Direction.WEST)
                : (bay.getZ() > post.getZ() ? Direction.SOUTH : Direction.NORTH);
        Direction along = toCapsule.getClockWise();
        plan.put(post.getX(), post.getY(), post.getZ(),
                Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, toCapsule.getOpposite()));
        for (int side = -1; side <= 1; side += 2) {
            BlockPos wing = post.relative(along, side);
            plan.put(wing.getX(), wing.getY(), wing.getZ(), Blocks.IRON_BLOCK.defaultBlockState());
        }
        for (int side = -1; side <= 1; side++) {
            BlockPos screen = post.relative(toCapsule.getOpposite()).relative(along, side);
            plan.put(screen.getX(), screen.getY(), screen.getZ(), Blocks.BLACK_CONCRETE.defaultBlockState());
            plan.put(screen.getX(), screen.getY() + 1, screen.getZ(), Blocks.CYAN_STAINED_GLASS.defaultBlockState());
        }
        BlockPos labCell = post.relative(along, 3);
        int floorY = labCell.getY() - 1;
        if (plan.get(labCell.getX(), labCell.getY(), labCell.getZ()).isAir()
                && !plan.get(labCell.getX(), floorY, labCell.getZ()).isAir()) {
            placeBarrel(labCell, LAB);
        } else {
            placeBarrel(floorCell(main, tc - 3, -1.8), LAB);
        }
    }

    private void furnishRear(WreckSection rear) {
        placeBarrel(floorCell(rear, 4, -1.6), CARGO);
        placeBarrel(floorCell(rear, 6.5, 1.5), GALLEY);
    }

    private void placeBarrel(@Nullable BlockPos pos, ResourceKey<LootTable> table) {
        if (pos == null) {
            return;
        }
        plan.put(pos.getX(), pos.getY(), pos.getZ(), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        barrels.add(pos);
        barrelTables.add(table);
    }

    /** One more cargo barrel, half sunk in the ground beside the break of the main piece. */
    private void outsideBarrel(WreckSection main, int flip) {
        Vec3 tail = main.at(main.length, 0, 0);
        int[] spot = findFree(Mth.floor(tail.x - main.side.x * flip * 5 + main.axis.x * 2),
                Mth.floor(tail.z - main.side.z * flip * 5 + main.axis.z * 2), 8);
        if (spot != null) {
            placeBarrel(new BlockPos(spot[0], groundAt(spot[0], spot[1]) + 1, spot[1]), CARGO);
            occupied.add(BlockPos.asLong(spot[0], 0, spot[1]));
        }
    }

    // ------------------------------------------------------------------ surroundings

    private boolean free(int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (occupied.contains(BlockPos.asLong(x + dx, 0, z + dz))) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * A lit campfire on hay (a signal fire: a tall column of smoke) at the bottom of a one block chimney of concrete.
     * There is no fire block, and the walls are two blocks high so nobody steps on it by accident.
     */
    private void vent(Vec3 anchor, Vec3 axis, double lateral) {
        int[] spot = findFree(Mth.floor(anchor.x - axis.z * lateral), Mth.floor(anchor.z + axis.x * lateral), 8);
        if (spot != null) {
            buildVent(spot[0], spot[1]);
        }
    }

    /** The closest column to the given one, ring after ring, that no part of the wreck uses. */
    @Nullable
    private int[] findFree(int x0, int z0, int maxRing) {
        for (int ring = 0; ring < maxRing; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == ring && free(x0 + dx, z0 + dz)) {
                        return new int[] {x0 + dx, z0 + dz};
                    }
                }
            }
        }
        return null;
    }

    private void buildVent(int x, int z) {
        int g = groundAt(x, z);
        plan.put(x, g, z, Blocks.HAY_BLOCK.defaultBlockState());
        plan.put(x, g + 1, z,
                Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, true));
        occupied.add(BlockPos.asLong(x, 0, z));
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int nx = x + direction.getStepX();
            int nz = z + direction.getStepZ();
            for (int y = groundAt(nx, nz) + 1; y < g + 1; y++) {
                plan.put(nx, y, nz, Blocks.GRAY_CONCRETE.defaultBlockState());
            }
            plan.put(nx, g + 1, nz, Blocks.BLACK_CONCRETE.defaultBlockState());
            plan.put(nx, g + 2, nz,
                    hash(nx, g, nz, 8) < 0.5 ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
            occupied.add(BlockPos.asLong(nx, 0, nz));
        }
    }

    private void scorch() {
        for (int i = 0; i < 9; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 3 + random.nextDouble() * 20;
            double patch = 1.5 + random.nextDouble() * 1.8;
            int px = cx + (int) Math.round(Math.cos(angle) * distance);
            int pz = cz + (int) Math.round(Math.sin(angle) * distance);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int x = px + dx;
                    int z = pz + dz;
                    if (dx * dx + dz * dz > patch * patch || occupied.contains(BlockPos.asLong(x, 0, z))
                            || hash(x, 0, z, 9) > 0.55) {
                        continue;
                    }
                    double h = hash(x, 1, z, 10);
                    BlockState scorched = h < 0.45 ? Blocks.BLACKSTONE.defaultBlockState()
                            : h < 0.8 ? Blocks.BASALT.defaultBlockState() : Blocks.SMOOTH_BASALT.defaultBlockState();
                    plan.put(x, groundAt(x, z), z, scorched);
                }
            }
        }
    }

    /** Loose plating, orange fragments and twisted bars scattered over the ground. */
    private void debris() {
        BlockState[] pieces = {hullPlating, Blocks.WHITE_CONCRETE.defaultBlockState(), Blocks.ORANGE_CONCRETE.defaultBlockState(),
                Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), Blocks.GRAY_CONCRETE.defaultBlockState()};
        for (int i = 0; i < 34; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 7 + random.nextDouble() * 21;
            int x = cx + (int) Math.round(Math.cos(angle) * distance);
            int z = cz + (int) Math.round(Math.sin(angle) * distance);
            if (!free(x, z)) {
                continue;
            }
            int g = groundAt(x, z);
            int kind = random.nextInt(10);
            int sunk = random.nextInt(3) == 0 ? 0 : 1;
            if (kind < 6) {
                BlockState piece = pieces[random.nextInt(pieces.length)];
                int count = 1 + random.nextInt(3);
                for (int k = 0; k < count; k++) {
                    int px = x + (k == 0 ? 0 : random.nextInt(3) - 1);
                    int pz = z + (k == 0 ? 0 : random.nextInt(3) - 1);
                    int top = groundAt(px, pz) + 1 - (k == 0 ? sunk : 0);
                    plan.put(px, top, pz, piece);
                }
            } else if (kind < 9) {
                int height = 1 + random.nextInt(3);
                for (int k = 0; k < height; k++) {
                    plan.put(x, g + 1 + k, z, Blocks.IRON_BARS.defaultBlockState());
                }
                if (height > 1 && random.nextBoolean()) {
                    Direction bend = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                    plan.put(x + bend.getStepX(), g + height, z + bend.getStepZ(), Blocks.IRON_BARS.defaultBlockState());
                }
            } else {
                plan.put(x, g + 1, z, Blocks.TINTED_GLASS.defaultBlockState());
            }
            occupied.add(BlockPos.asLong(x, 0, z));
        }
    }

    // ------------------------------------------------------------------ spawn and loot

    /** The cell in front of the capsule foot with open sky above, so that the world spawn lands exactly there. */
    private BlockPos chooseSpawn(Capsule capsule) {
        BlockPos foot = capsule.foot;
        for (int reach = 0; reach <= 2; reach++) {
            for (int side = 0; side <= 1; side++) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    BlockPos cell = foot.relative(capsule.forward, reach).relative(capsule.across, side * sign);
                    int floor = floorBelow(cell);
                    if (floor != Integer.MIN_VALUE && open(cell.getX(), floor + 1, cell.getZ())) {
                        return new BlockPos(cell.getX(), floor + 1, cell.getZ());
                    }
                }
            }
        }
        return foot;
    }

    private int floorBelow(BlockPos cell) {
        for (int y = cell.getY() + 2; y >= cell.getY() - 3; y--) {
            if (!plan.get(cell.getX(), y, cell.getZ()).isAir() && plan.get(cell.getX(), y + 1, cell.getZ()).isAir()) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private boolean open(int x, int y, int z) {
        for (int yy = y; yy <= y + 12; yy++) {
            if (!plan.get(x, yy, z).isAir()) {
                return false;
            }
        }
        return true;
    }

    private void fillLoot() {
        for (int i = 0; i < barrels.size(); i++) {
            RandomizableContainer.setBlockEntityLootTable(level, random, barrels.get(i), barrelTables.get(i));
        }
    }

    private double hash(int x, int y, int z, int salt) {
        long h = seed ^ ((long) x * 341873128712L) ^ ((long) y * 132897987541L) ^ ((long) z * 42317861L)
                ^ (salt * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }
}
