package fr.galacticscience.gscore.wreck;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.mixin.OxygenDistributorInvoker;
import fr.galacticscience.gscore.oxygen.AlarmLampBlock;
import fr.galacticscience.gscore.oxygen.OxygenCollectorBlockEntity;
import fr.galacticscience.gscore.oxygen.OxygenConfig;
import fr.galacticscience.gscore.oxygen.OxygenRegistry;
import fr.galacticscience.gscore.oxygen.OxygenScreenBlock;
import fr.galacticscience.gscore.oxygen.StellarHarvesterBlockEntity;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.ship.ShipModel;
import fr.galacticscience.gscore.worldgen.StructureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Builds the wreck of the Meridian: a shallow impact crater, the ship broken in two pieces, a cryogenic capsule,
 * a VESTA post, loot barrels, scattered debris and two smoking vents. Everything is computed from the world seed and
 * the centre, so the same world always gets the same wreck.
 *
 * <p>The two pieces are voxelized from the model of the ship ({@code assets/gscore/ship/meridienne.json}, see {@link ShipModel}), the very
 * file the client draws in the crash cinematic, so the ship that falls and the wreck on the ground are one object: 72 blocks long, an
 * octagonal fuselage of radius 6 hollowed out to a skin one block thick, with its bands, portholes, canopy, fins, nozzles and antenna. The
 * forward piece (nose, canopy, antenna) is cut at the break, the stern piece (engines, three fins) lies behind it, thrown sideways, each
 * with a torn, toothed edge where the fuselage split. The module under the belly is gone (it was dropped during the fall).
 */
public final class WreckBuilder {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final ResourceKey<LootTable> GALLEY = lootTable("chests/meridian_galley");
    public static final ResourceKey<LootTable> CARGO = lootTable("chests/meridian_cargo");
    public static final ResourceKey<LootTable> LAB = lootTable("chests/meridian_lab");
    /** The locker of the emergency module: the space suit and the oak saplings, always the same. */
    public static final ResourceKey<LootTable> LOCKER = lootTable("chests/meridian_locker");

    /**
     * What a build did: where players wake up (inside the fuselage, next to the capsule) and the way they face, the capsule,
     * the barrels, how many blocks changed, and the sites the intro needs: where the Meridian hit the ground, the heading it
     * flew, and the spawn cell inside the emergency module (glass dome), null when the module could not be placed.
     */
    public record Result(BlockPos spawn, float spawnYaw, BlockPos capsule, List<BlockPos> barrels, int changed, @Nullable Bay bay,
            BlockPos crash, float crashHeading, @Nullable BlockPos domeSpawn) {
    }

    /** The emergency module with its trees and machines (floor level, positions of the two machines and the two trees). */
    public record Bay(int floorY, BlockPos distributor, BlockPos collector, BlockPos harvester, BlockPos treeA, BlockPos treeB,
            BlockPos locker, int leavesA, int bubbleCells) {
    }

    /** Half side of the square of ground that is read before the wreck changes it: every block of the wreck lies in it. */
    private static final int HALF = 64;
    private static final int SIDE = 2 * HALF + 1;
    /** Radius of the circle of the fuselage, and the distance from its axis to the flat of its belly (octagon: apothem). */
    private static final double HULL_RADIUS = 6.0;
    private static final double BELLY = HULL_RADIUS * Math.cos(Math.PI / 8);
    /** The floor of the corridor lies this far below the axis (the belly is 5.5 below, so the floor is about 2 blocks over it). */
    private static final double FLOOR_DEPTH = 3.6;
    private static final double FRONT_LENGTH = ShipModel.MAX_Z - ShipModel.CUT_Z;
    private static final double REAR_LENGTH = ShipModel.CUT_Z - ShipModel.MIN_Z;
    /** How far from the axis the pieces reach (antenna and canopy on the forward one, fins on the stern one). */
    private static final double FRONT_EXTENT = 12.0;
    private static final double REAR_EXTENT = 18.0;
    /** A hull cell hanging further than this over the ground (a cliff edge) is left to overhang. */
    private static final int MAX_FILL = 14;

    final ServerLevel level;
    final WreckPlan plan;
    private final long seed;
    final RandomSource random;
    final int cx;
    final int cz;
    private final int[] ground = new int[SIDE * SIDE];
    /** The ground out of the square of the wreck (the emergency module and the way to it), read once per column, as it is needed. */
    private final Map<Long, Integer> farGround = new HashMap<>();
    final Set<Long> occupied = new HashSet<>();
    private final List<int[]> supports = new ArrayList<>();
    private final List<BlockPos> barrels = new ArrayList<>();
    private final List<ResourceKey<LootTable>> barrelTables = new ArrayList<>();

    final BlockState hullPlating;
    private final BlockState regolith = ModBlocks.REGOLITH.get().defaultBlockState();
    private final BlockState regolithStone = ModBlocks.REGOLITH_STONE.get().defaultBlockState();
    private final BlockState cobbled = ModBlocks.COBBLED_REGOLITH_STONE.get().defaultBlockState();
    private final BlockState air = Blocks.AIR.defaultBlockState();
    /** The emergency module of this build, null when there is none (or before it is planned). */
    @Nullable
    private BayPlan bayPlan;
    @Nullable
    private Frame domeFrame;

    private WreckBuilder(ServerLevel level, BlockPos center, long worldSeed) {
        this.level = level;
        this.plan = new WreckPlan(level);
        this.cx = center.getX();
        this.cz = center.getZ();
        this.seed = worldSeed ^ (cx * 341873128712L) ^ (cz * 132897987541L);
        this.random = RandomSource.create(seed);
        BlockState found = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("gscore:hull_plating"))
                .map(Block::defaultBlockState).orElse(null);
        this.hullPlating = found != null ? found : Blocks.WHITE_CONCRETE.defaultBlockState();
    }

    /**
     * Builds the wreck around the given column. The terrain is read once before anything changes, so build it on bare
     * ground: trees and old structures count as ground.
     */
    /** Diagnostic: whether the wake cell the last build planned was already standable before {@link #standableFeet} looked at it. */
    public static volatile boolean plannedWakeStandable = true;

    public static Result build(ServerLevel level, BlockPos center, long worldSeed) {
        return checked(level, new WreckBuilder(level, center, worldSeed).run(false), true);
    }

    /**
     * Like {@link #build}, but nothing is written yet: the plan is only computed. The emergency module (dome, airlock, the way out of it)
     * is written by {@link Pending#completeDome()}, at the moment the module of the intro touches the ground; everything else (crater,
     * hulls, debris, barrels, beacons) by {@link Pending#complete()}, at the moment of the impact. So nobody sees the dome before the
     * module lands on it, nor the wreck before the ship falls.
     */
    public static Pending buildDeferred(ServerLevel level, BlockPos center, long worldSeed) {
        WreckBuilder builder = new WreckBuilder(level, center, worldSeed);
        return new Pending(builder, builder.run(true));
    }

    /** A wreck that is planned but not written yet (see {@link #buildDeferred}). */
    public static final class Pending {
        private final WreckBuilder builder;
        private Result planned;
        private boolean domeDone;
        private int domeChanged;
        private Result done;

        private Pending(WreckBuilder builder, Result planned) {
            this.builder = builder;
            this.planned = planned;
        }

        /** What the wreck will be: the wake cell is only planned (the blocks are not there yet), the other sites are final. */
        public Result planned() {
            return planned;
        }

        /** True while the dome is planned and not written. */
        public boolean isDomePending() {
            return !domeDone && builder.domeFrame != null;
        }

        /**
         * Writes the emergency module: the dome with its trees, machines and lamps, the airlock, the pad and the way out, then primes the
         * machines. The cell where players appear in it is checked on the real blocks. Nothing happens the second time, nor when the
         * world has no module. Returns what the wreck is now (the dome cell may have moved).
         */
        public Result completeDome() {
            if (domeDone || builder.domeFrame == null) {
                return planned;
            }
            domeDone = true;
            domeChanged = builder.plan.apply(builder::inDomeZone);
            builder.fillLoot(builder::inDomeZone);
            builder.primeBay(builder.bayPlan);
            BlockPos dome = planned.domeSpawn() != null ? standableFeet(builder.level, planned.domeSpawn()) : null;
            planned = new Result(planned.spawn(), planned.spawnYaw(), planned.capsule(), planned.barrels(), planned.changed() + domeChanged,
                    planned.bay(), planned.crash(), planned.crashHeading(), dome);
            return planned;
        }

        /** Writes the dome when it is still waiting, then the rest of the wreck, and checks the wake cell on the real blocks. The same result again when already done. */
        public Result complete() {
            if (done == null) {
                completeDome();
                int changed = builder.plan.apply(key -> !builder.inDomeZone(key));
                builder.fillLoot(pos -> true);
                Result written = new Result(planned.spawn(), planned.spawnYaw(), planned.capsule(), planned.barrels(),
                        planned.changed() + changed, planned.bay(), planned.crash(), planned.crashHeading(), planned.domeSpawn());
                done = checked(builder.level, written, false);
            }
            return done;
        }
    }

    /** The cells where players appear are checked on the real blocks and moved when they are walled in. */
    private static Result checked(ServerLevel level, Result built, boolean checkDome) {
        plannedWakeStandable = isStanding(level, built.spawn());
        BlockPos wake = standableFeet(level, built.spawn());
        BlockPos dome = checkDome && built.domeSpawn() != null ? standableFeet(level, built.domeSpawn()) : built.domeSpawn();
        if (wake.equals(built.spawn()) && Objects.equals(dome, built.domeSpawn())) {
            return built;
        }
        return new Result(wake, built.spawnYaw(), built.capsule(), built.barrels(), built.changed(), built.bay(), built.crash(),
                built.crashHeading(), dome);
    }

    /** Biomes where the wreck and the module are never wanted when another place is possible: steep plateaus and canyons. */
    private static final List<ResourceKey<Biome>> STEEP_BIOMES = List.of(
            ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "basalt_highlands")),
            ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "dead_canyons")));
    /** Rings of candidate sites around the spawn point as {step, reach}, widest last. */
    private static final int[][] SITE_RINGS = {{12, 72}, {16, 176}, {32, 384}};

    /** True when the biome of the column is one of {@link #STEEP_BIOMES}. Reads the biome source: it generates nothing. */
    private static boolean steepBiome(ServerLevel level, int x, int z) {
        Holder<Biome> biome = level.getBiome(new BlockPos(x, level.getSeaLevel() + 64, z));
        for (ResourceKey<Biome> key : STEEP_BIOMES) {
            if (biome.is(key)) {
                return true;
            }
        }
        return false;
    }

    /** How many of nine points (the centre and a ring of 40 blocks) lie in a steep biome: 0 for a footprint on plains or craters. */
    private static int steepPoints(ServerLevel level, int x, int z) {
        int count = steepBiome(level, x, z) ? 1 : 0;
        for (int k = 0; k < 8; k++) {
            double angle = k * Math.PI / 4;
            count += steepBiome(level, x + (int) Math.round(Math.cos(angle) * 40), z + (int) Math.round(Math.sin(angle) * 40)) ? 1 : 0;
        }
        return count;
    }

    /**
     * The flattest place near the spawn point for the wreck. Candidates sit on rings of growing reach around it; a candidate
     * whose footprint touches the basalt highlands or the canyons only wins when no ring has any other place (the biomes are
     * read first, they cost nothing). Among the others the ground is scored by how much it varies under the footprint, with a
     * small price for distance: cliffs and plateau edges lose.
     */
    public static BlockPos findSite(ServerLevel level, BlockPos spawn) {
        BlockPos leastSteep = spawn;
        int leastSteepPoints = Integer.MAX_VALUE;
        for (int[] ring : SITE_RINGS) {
            BlockPos best = null;
            double bestScore = Double.MAX_VALUE;
            for (int dx = -ring[1]; dx <= ring[1]; dx += ring[0]) {
                for (int dz = -ring[1]; dz <= ring[1]; dz += ring[0]) {
                    int x = spawn.getX() + dx;
                    int z = spawn.getZ() + dz;
                    int steep = steepPoints(level, x, z);
                    if (steep > 0) {
                        if (steep < leastSteepPoints) {
                            leastSteepPoints = steep;
                            leastSteep = new BlockPos(x, spawn.getY(), z);
                        }
                        continue;
                    }
                    double score = footprintScore(level, x, z) + 0.05 * Math.sqrt(dx * dx + dz * dz);
                    if (score < bestScore) {
                        bestScore = score;
                        best = new BlockPos(x, spawn.getY(), z);
                    }
                }
            }
            if (best != null) {
                return best;
            }
        }
        // steep everywhere around: the flattest place near the least steep one
        return leastSteepPoints == Integer.MAX_VALUE ? spawn : flattest(level, spawn, leastSteep);
    }

    /** The steep world: the flattest candidate on a small grid around the least steep place found. */
    private static BlockPos flattest(ServerLevel level, BlockPos spawn, BlockPos around) {
        BlockPos best = around;
        double bestScore = Double.MAX_VALUE;
        for (int dx = -24; dx <= 24; dx += 6) {
            for (int dz = -24; dz <= 24; dz += 6) {
                int x = around.getX() + dx;
                int z = around.getZ() + dz;
                double score = footprintScore(level, x, z) + 8 * steepPoints(level, x, z) + 0.05 * Math.hypot(x - spawn.getX(), z - spawn.getZ());
                if (score < bestScore) {
                    bestScore = score;
                    best = new BlockPos(x, spawn.getY(), z);
                }
            }
        }
        return best;
    }

    /** Spread of the ground under a footprint of radius 40 around the column (the ship is 72 long): range plus twice the deviation. */
    private static double footprintScore(ServerLevel level, int x, int z) {
        double sum = 0;
        double sumSquares = 0;
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        int count = 0;
        for (int sx = -40; sx <= 40; sx += 6) {
            for (int sz = -40; sz <= 40; sz += 6) {
                if (sx * sx + sz * sz > 40 * 40) {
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
        return (max - min) + 2 * deviation;
    }

    // ------------------------------------------------------------------ a safe place to appear

    /**
     * A feet cell where a player can stand, as close as possible to the wanted one, checked on the real blocks of the world: two
     * cells of air (nothing that collides, no fluid, no fire or cactus) over a solid floor that is not magma. The wanted cell
     * when it qualifies; else the nearest cell that does within 8 blocks sideways and 5 up or down (inside the hull or on open
     * ground); else the surface of the column (or of a neighbour); and as the very last resort a pocket carved at the wanted cell
     * with a hull plating floor. Never returns a cell inside the terrain. Loads or generates the chunks it reads.
     */
    public static BlockPos standableFeet(ServerLevel level, BlockPos wanted) {
        if (isStanding(level, wanted)) {
            return wanted;
        }
        for (int reach = 0; reach <= 8; reach++) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != reach) {
                        continue;
                    }
                    for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5}) {
                        BlockPos candidate = wanted.offset(dx, dy, dz);
                        if (isStanding(level, candidate)) {
                            return candidate;
                        }
                    }
                }
            }
        }
        for (int reach = 0; reach <= 6; reach++) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != reach) {
                        continue;
                    }
                    int x = wanted.getX() + dx;
                    int z = wanted.getZ() + dz;
                    BlockPos surface = new BlockPos(x, level.getChunk(x >> 4, z >> 4)
                            .getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15), z);
                    if (isStanding(level, surface)) {
                        return surface;
                    }
                }
            }
        }
        BlockState floor = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("gscore:hull_plating")).map(Block::defaultBlockState)
                .orElse(Blocks.SMOOTH_STONE.defaultBlockState());
        level.setBlock(wanted.below(), floor, Block.UPDATE_CLIENTS);
        level.setBlock(wanted, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(wanted.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        return wanted;
    }

    /** One line for the logs and the tests: the blocks under, at and over a feet cell, the biome and the sky. */
    public static String describe(ServerLevel level, BlockPos feet) {
        return "feet " + feet.toShortString() + " floor=" + blockId(level, feet.below()) + " feet=" + blockId(level, feet) + " head="
                + blockId(level, feet.above()) + " above2=" + blockId(level, feet.above(2)) + " standing=" + isStanding(level, feet)
                + " sky=" + level.canSeeSky(feet.above()) + " biome=" + level.getBiome(feet).unwrapKey().map(k -> k.location().toString()).orElse("?");
    }

    private static String blockId(ServerLevel level, BlockPos pos) {
        return BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
    }

    /** Two cells of harmless air over a solid, harmless floor. */
    public static boolean isStanding(ServerLevel level, BlockPos feet) {
        if (feet.getY() <= level.getMinBuildHeight() + 1 || feet.getY() >= level.getMaxBuildHeight() - 3) {
            return false;
        }
        BlockState floor = level.getBlockState(feet.below());
        if (floor.getCollisionShape(level, feet.below()).isEmpty() || !floor.getFluidState().isEmpty() || floor.is(Blocks.MAGMA_BLOCK)
                || floor.is(Blocks.CACTUS) || floor.is(BlockTags.FIRE) || floor.is(Blocks.POWDER_SNOW)) {
            return false;
        }
        return freeForBody(level, feet) && freeForBody(level, feet.above());
    }

    private static boolean freeForBody(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty() && !state.is(Blocks.CACTUS)
                && !state.is(BlockTags.FIRE) && !state.is(Blocks.SWEET_BERRY_BUSH) && !state.is(Blocks.COBWEB) && !state.is(Blocks.CAMPFIRE)
                && !state.is(Blocks.POWDER_SNOW);
    }

    private static ResourceKey<LootTable> lootTable(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, path));
    }

    private Result run(boolean deferWreck) {
        snapshotGround();
        digCrater();

        double theta = random.nextDouble() * Math.PI * 2;
        int flip = random.nextBoolean() ? 1 : -1;

        WreckSection main = placeMain(theta);
        WreckSection rear = placeRear(main, theta, flip);
        addWindows(main, rear, flip);

        buildModelSection(main);
        buildModelSection(rear);
        for (int[] support : supports) {
            fillBelow(support[0], support[1], support[2]);
        }
        tornEdges(main);
        tornEdges(rear);

        Capsule capsule = furnishMain(main);
        furnishRear(rear);
        BayPlan bayPlan = buildBay();
        // the inside of the liner: cabins, lounge, cockpit, engine room, hold (after the capsule and the barrels, which keep their places)
        WreckInterior interior = new WreckInterior(this);
        interior.furnish(main, rear);
        scorch();
        outsideBarrel(main, flip);
        vent(main.at(0, 0, 0), main.axis, 8.0 * flip);
        vent(rear.at(0, 0, 0), rear.axis, -7.0 * flip);
        debris();

        BlockPos domeSpawn = bayPlan != null ? bayPlan.spawn : null;
        BlockPos spawn = chooseWake(capsule);
        if (bayPlan != null) {
            beacons(bayPlan, spawn);
        }
        // the fires come last: they keep away from the wake cell, the way to the module and everything that burns
        WreckFire fire = new WreckFire(this, interior, spawn, bayPlan != null ? cell(bayPlan.frame, bayPlan.floorY, 0, 0, PAD_LAST) : null);
        fire.place(main, rear);
        LOGGER.info("Meridian wreck dressed: {} fires {}, {} barrels", fire.fires().size(), fire.fires(), barrels.size());
        float spawnYaw = bayPlan != null ? yawTowards(spawn, bayPlan.spawn) : capsule.forward.getOpposite().toYRot();
        // the middle of the ship in the cinematic ends on the axis of the forward piece, at the same place along it
        BlockPos crash = BlockPos.containing(main.at(ShipModel.CENTER_Z - ShipModel.CUT_Z, 0, 0));
        float crashHeading = (float) (Math.atan2(-main.axis.x, main.axis.z) * 180.0 / Math.PI);
        this.bayPlan = bayPlan;
        this.domeFrame = bayPlan != null ? bayPlan.frame : null;
        // a deferred build writes nothing: the dome comes with the module of the intro, the rest with the impact
        int changed = deferWreck ? 0 : plan.apply();
        fillLoot(pos -> !deferWreck);
        Bay bay = bayPlan != null ? (deferWreck ? bayOf(bayPlan) : finishBay(bayPlan)) : null;
        return new Result(spawn, spawnYaw, capsule.center, List.copyOf(barrels), changed, bay, crash, crashHeading, domeSpawn);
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

    int groundAt(int x, int z) {
        int dx = x - cx;
        int dz = z - cz;
        if (Math.abs(dx) > HALF || Math.abs(dz) > HALF) {
            return farGround.computeIfAbsent(BlockPos.asLong(x, 0, z), key -> surfaceY(x, z));
        }
        return ground[(dx + HALF) * SIDE + dz + HALF];
    }

    private void setGround(int x, int z, int y) {
        int dx = x - cx;
        int dz = z - cz;
        if (Math.abs(dx) > HALF || Math.abs(dz) > HALF) {
            farGround.put(BlockPos.asLong(x, 0, z), y);
            return;
        }
        ground[(dx + HALF) * SIDE + dz + HALF] = y;
    }

    /**
     * A shallow bowl with a low rim. It follows the local relief (the old surface is only pulled 60 % of the way
     * towards the average height), so the bowl never turns into a flat plate on a slope.
     */
    private void digCrater() {
        double radius = 14 + random.nextInt(4);
        double depth = 2.6 + random.nextDouble();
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

    // ------------------------------------------------------------------ the two pieces

    /**
     * The forward piece (nose, canopy, antenna): its torn end at the break, 10 blocks behind the crater centre, its nose towards the
     * way the ship flew, a little lower than the break so that it is half buried. The cinematic ends with the middle of the ship on
     * this piece, 7 blocks from the break.
     */
    private WreckSection placeMain(double theta) {
        double back = 10 + random.nextDouble() * 2 - 1;
        double x = cx + 0.5 - Math.cos(theta) * back;
        double z = cz + 0.5 - Math.sin(theta) * back;
        double pitch = pitchFor(x, z, theta, FRONT_LENGTH, -0.12, 0.10, -0.05);
        double roll = (random.nextDouble() - 0.5) * 0.12;
        Vec3 origin = settle(x, z, theta, pitch, FRONT_LENGTH, BELLY);
        return new WreckSection(origin, theta, pitch, roll, FRONT_LENGTH, FRONT_EXTENT, HULL_RADIUS, FLOOR_DEPTH, ShipModel.CUT_Z,
                true, false, random);
    }

    /** The stern piece (engines, fins): behind the break, thrown to one side, turned and rolled, its torn end towards the other piece. */
    private WreckSection placeRear(WreckSection main, double theta, int flip) {
        Vec3 breakPoint = main.at(0, 0, 0);
        double lateral = 10 + random.nextDouble() * 2;
        double gap = 4 + random.nextDouble() * 2;
        double endX = breakPoint.x - Math.cos(theta) * gap - Math.sin(theta) * lateral * flip;
        double endZ = breakPoint.z - Math.sin(theta) * gap + Math.cos(theta) * lateral * flip;
        double yaw = theta + flip * (0.30 + random.nextDouble() * 0.2);
        double pitch = pitchFor(endX - Math.cos(yaw) * REAR_LENGTH, endZ - Math.sin(yaw) * REAR_LENGTH, yaw, REAR_LENGTH, -0.12, 0.15, -0.03);
        double roll = flip * (0.2 + random.nextDouble() * 0.2);
        double x = endX - Math.cos(yaw) * Math.cos(pitch) * REAR_LENGTH;
        double z = endZ - Math.sin(yaw) * Math.cos(pitch) * REAR_LENGTH;
        Vec3 origin = settle(x, z, yaw, pitch, REAR_LENGTH, BELLY);
        return new WreckSection(origin, yaw, pitch, roll, REAR_LENGTH, REAR_EXTENT, HULL_RADIUS, FLOOR_DEPTH, ShipModel.MIN_Z,
                false, true, random);
    }

    /** Pitch that follows the slope of the ground along the axis, plus a bias (nose down when negative). */
    private double pitchFor(double x, double z, double yaw, double length, double min, double max, double bias) {
        double horizontal = length * 0.97;
        int start = groundAt(Mth.floor(x), Mth.floor(z));
        int end = groundAt(Mth.floor(x + Math.cos(yaw) * horizontal), Mth.floor(z + Math.sin(yaw) * horizontal));
        double slope = Math.atan2(end - start, horizontal) + bias + (random.nextDouble() - 0.5) * 0.08;
        return Mth.clamp(slope, min, max);
    }

    /** Height of the axis start so that the belly sinks about half a block into the ground on average. */
    private Vec3 settle(double x, double z, double yaw, double pitch, double length, double belly) {
        double sum = 0;
        int count = 0;
        for (double t = 0; t <= length; t += 1.0) {
            double px = x + Math.cos(yaw) * Math.cos(pitch) * t;
            double pz = z + Math.sin(yaw) * Math.cos(pitch) * t;
            sum += groundAt(Mth.floor(px), Mth.floor(pz)) + 1 - Math.sin(pitch) * t;
            count++;
        }
        return new Vec3(x, sum / count + belly - 0.5, z);
    }

    /** Breaches in the skin: one big one on a flank of each piece, and a few small ones. The portholes are glass of the model. */
    private void addWindows(WreckSection main, WreckSection rear, int flip) {
        main.windows.add(new double[] {14, 22, -flip * 0.9, 0.5});
        rear.windows.add(new double[] {8, 14, flip * 1.1, 0.5});
        for (WreckSection section : List.of(main, rear)) {
            for (int i = 0; i < 3; i++) {
                double t = 3 + random.nextDouble() * (section.length - 10);
                section.windows.add(new double[] {t, t + 3, (random.nextDouble() - 0.5) * 5, 0.3});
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

    /**
     * Voxelizes one piece from the model of the ship. A cell is in the hull envelope when the fuselage of the model holds its centre
     * (the model is whole there: the break is not in it). An envelope cell with all six neighbours in the envelope is the inside: air
     * above the floor, floor plates under it. The other envelope cells are the skin, one block thick, in the material of the volume
     * of the model that draws over it (bands, portholes, canopy). Cells outside the envelope take the material of the volume that
     * holds them (fins, nozzles, antenna, cradle). The piece stops at the break with a toothed edge: teeth of up to 6 blocks, the
     * inside open there.
     */
    private void buildModelSection(WreckSection s) {
        ShipModel model = ShipModel.get();
        int[] box = s.boundingBox();
        int nx = box[3] - box[0] + 1;
        int ny = box[4] - box[1] + 1;
        int nz = box[5] - box[2] + 1;
        boolean[] envelope = new boolean[nx * ny * nz];
        for (int ix = 0; ix < nx; ix++) {
            for (int iz = 0; iz < nz; iz++) {
                for (int iy = 0; iy < ny; iy++) {
                    Vec3 q = new Vec3(box[0] + ix + 0.5, box[1] + iy + 0.5, box[2] + iz + 0.5).subtract(s.origin);
                    envelope[(ix * nz + iz) * ny + iy] = model.inHull(-q.dot(s.side), q.dot(s.up), s.modelZ0 + q.dot(s.axis));
                }
            }
        }
        for (int ix = 0; ix < nx; ix++) {
            for (int iz = 0; iz < nz; iz++) {
                for (int iy = 0; iy < ny; iy++) {
                    int x = box[0] + ix;
                    int y = box[1] + iy;
                    int z = box[2] + iz;
                    Vec3 q = new Vec3(x + 0.5, y + 0.5, z + 0.5).subtract(s.origin);
                    double t = q.dot(s.axis);
                    if (t < 0 || t >= s.length) {
                        continue;
                    }
                    double ru = q.dot(s.up);
                    double rs = q.dot(s.side);
                    double phi = Math.atan2(rs, ru);
                    double low = s.tornStart ? WreckSection.jag(s.jagStart, phi) : 0;
                    double high = s.tornEnd ? s.length - WreckSection.jag(s.jagEnd, phi) : s.length;
                    if (t < low || t >= high) {
                        continue;
                    }
                    int index = (ix * nz + iz) * ny + iy;
                    String material = model.materialAt(-rs, ru, s.modelZ0 + t);
                    if (envelope[index]) {
                        if (inside(envelope, ix, iy, iz, nx, ny, nz)) {
                            if (ru >= -s.floorDepth) {
                                plan.put(x, y, z, air);
                            } else {
                                plan.put(x, y, z, floor(x, y, z));
                                s.floorY.merge(WreckSection.column(x, z), y, Math::max);
                                supports.add(new int[] {x, y, z});
                            }
                            continue;
                        }
                        String skinMaterial = material != null ? material : "white";
                        if (y > groundAt(x, z) && !skinMaterial.equals("glass") && inWindow(s, t, phi, x, y, z)) {
                            continue;
                        }
                        double nearTear = Math.min(s.tornEnd ? high - t : 99, s.tornStart ? t - low : 99);
                        BlockState state = shellBlock(skinMaterial, nearTear, x, y, z);
                        if (state != null) {
                            plan.put(x, y, z, state);
                            hull(x, y, z);
                        }
                    } else if (material != null) {
                        plan.put(x, y, z, solidBlock(material, x, y, z));
                        occupied.add(BlockPos.asLong(x, 0, z));
                    }
                }
            }
        }
    }

    /** True when the cell and its six neighbours are all in the envelope (the cells at the edge of the box never are). */
    private static boolean inside(boolean[] envelope, int ix, int iy, int iz, int nx, int ny, int nz) {
        if (ix < 1 || iy < 1 || iz < 1 || ix > nx - 2 || iy > ny - 2 || iz > nz - 2) {
            return false;
        }
        int index = (ix * nz + iz) * ny + iy;
        return envelope[index - nz * ny] && envelope[index + nz * ny] && envelope[index - ny] && envelope[index + ny]
                && envelope[index - 1] && envelope[index + 1];
    }

    /** A cell of the skin: burnt near the break, a plate missing now and then; null leaves a hole. */
    @Nullable
    private BlockState shellBlock(String material, double nearTear, int x, int y, int z) {
        double h = hash(x, y, z, 1);
        if (material.equals("glass")) {
            return h < 0.92 ? Blocks.GLASS.defaultBlockState() : null;
        }
        if (h > 0.985) {
            return null;
        }
        if (nearTear < 3.0 && h < 0.3) {
            return h < 0.12 ? Blocks.BLACK_CONCRETE.defaultBlockState() : Blocks.GRAY_CONCRETE.defaultBlockState();
        }
        return solidBlock(material, x, y, z);
    }

    /** The block of a material of the model (the same colours as the textures the cinematic draws). */
    private BlockState solidBlock(String material, int x, int y, int z) {
        double h = hash(x, y, z, 2);
        return switch (material) {
            case "orange" -> h < 0.85 ? Blocks.ORANGE_CONCRETE.defaultBlockState() : Blocks.ORANGE_TERRACOTTA.defaultBlockState();
            case "plate" -> hullPlating;
            case "gray" -> h < 0.7 ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
            case "dark" -> Blocks.BLACK_CONCRETE.defaultBlockState();
            case "glass" -> Blocks.GLASS.defaultBlockState();
            case "metal" -> Blocks.IRON_BARS.defaultBlockState();
            default -> h < 0.84 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        };
    }

    private void hull(int x, int y, int z) {
        occupied.add(BlockPos.asLong(x, 0, z));
        supports.add(new int[] {x, y, z});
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
        for (int i = 0; i < 14; i++) {
            double phi = random.nextDouble() * Math.PI * 2 - Math.PI;
            double radial = s.hullRadius - 0.8;
            double t = s.tornEnd ? s.length - WreckSection.jag(s.jagEnd, phi) + 0.5 : WreckSection.jag(s.jagStart, phi) - 0.5;
            double dir = s.tornEnd ? 1 : -1;
            int run = 1 + random.nextInt(4);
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
        // 11 blocks from the break: past the teeth, with the way out behind the head of the capsule
        double tc = 11.0;
        BlockPos bay = floorCell(main, tc, 0);
        for (double shift = 0.5; bay == null && shift < 6; shift += 0.5) {
            bay = floorCell(main, tc + shift, 0);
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
        double galleySide = main.side.x + main.side.z >= 0 ? -2.8 : 2.8;
        placeBarrel(floorCell(main, 24, galleySide), GALLEY);
        return new Capsule(bay.below(), bay.relative(forward, 3), forward, across);
    }

    /** A lectern with a dark screen behind it, facing the capsule, and the laboratory barrel next to it. */
    private void vestaPost(WreckSection main, double tc, BlockPos bay) {
        BlockPos post = null;
        for (double shift = 4.5; post == null && shift < 8; shift += 0.5) {
            post = floorCell(main, tc - shift, 2.0);
        }
        if (post == null) {
            placeBarrel(floorCell(main, tc - 3, -2.8), LAB);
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
            placeBarrel(floorCell(main, tc - 3, -2.8), LAB);
        }
    }

    private void furnishRear(WreckSection rear) {
        placeBarrel(floorCell(rear, 12, -2.6), CARGO);
        placeBarrel(floorCell(rear, 16, 2.4), GALLEY);
    }

    void placeBarrel(@Nullable BlockPos pos, ResourceKey<LootTable> table) {
        if (pos == null) {
            return;
        }
        plan.put(pos.getX(), pos.getY(), pos.getZ(), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        barrels.add(pos);
        barrelTables.add(table);
    }

    /** One more cargo barrel, half sunk in the ground beside the break of the forward piece. */
    private void outsideBarrel(WreckSection main, int flip) {
        Vec3 breakPoint = main.at(0, 0, 0);
        int[] spot = findFree(Mth.floor(breakPoint.x - main.side.x * flip * 9 - main.axis.x * 3),
                Mth.floor(breakPoint.z - main.side.z * flip * 9 - main.axis.z * 3), 8);
        if (spot != null) {
            placeBarrel(new BlockPos(spot[0], groundAt(spot[0], spot[1]) + 1, spot[1]), CARGO);
            occupied.add(BlockPos.asLong(spot[0], 0, spot[1]));
        }
    }

    // ------------------------------------------------------------------ surroundings

    boolean free(int x, int z) {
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
    int[] findFree(int x0, int z0, int maxRing) {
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

    void buildVent(int x, int z) {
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
        for (int i = 0; i < 14; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 3 + random.nextDouble() * 34;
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
        for (int i = 0; i < 60; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 7 + random.nextDouble() * 40;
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

    // ------------------------------------------------------------------ emergency module (glass dome)

    /**
     * Radius of the dome: a voxel hemisphere centred on the floor of the module. About 1800 blocks of air under it (the 6000 of
     * Ad Astra's distributor are far away), 9 blocks high at the centre: room for a vanilla oak (trunk 4 to 6) to grow from a sapling.
     */
    private static final double DOME_R = 9.5;
    private static final int DOME_R_INT = 10;
    /** The floor goes a little further than the dome, so the foot of the shell always stands on it. */
    private static final double DOME_FLOOR_R = DOME_R + 1.6;
    /** Cells the floor loops walk from the centre (just over the radius of the floor). */
    private static final int FLOOR_REACH = DOME_R_INT + 2;
    /** The airlock stands in front of the dome, along v: inner door at v = 10 (in the shell), outer door at v = 14. */
    private static final int LOCK_INNER = DOME_R_INT;
    private static final int LOCK_OUTER = LOCK_INNER + 4;
    /** Height of the airlock walls (the roof is one block above). */
    private static final int LOCK_HEIGHT = 3;
    /** Floor pad in front of the outer door (rows of v), then the path that follows the ground. */
    private static final int PAD_LAST = LOCK_OUTER + 2;
    private static final int PATH_LAST = LOCK_OUTER + 16;
    /** Leaves the first oak must show to the collector, a bit above the 40 that keep the bubble alive. */
    private static final int MIN_LEAVES = 50;
    private static final int OAK_HEIGHT = 4;
    /**
     * Where the two oaks stand (u, v). The first one is on the same grid as the second one and the free squares (u and v at 3 from
     * the centre), so the four beds of grass line up; the machines stand two blocks off the wall so the collector sees its leaves.
     */
    private static final int[][] OAK_A_SPOTS = {{-3, -3}};
    private static final int[] OAK_B_SPOT = {3, -3};
    /**
     * Free squares of grass (3 x 3, level with the floor) for the player's own saplings, by the centre (u, v). They stand where the
     * dome is high enough for a vanilla oak of any height (trunk 4 to 6, and the free column of 3 x 3 the game checks above it):
     * the corners of the square stay under the shell up to 8 blocks above the floor.
     */
    private static final int[][] GARDEN_SPOTS = {{-3, 3}, {3, 3}};
    /** The west wall, inside the shell (the oxygen screen hangs on it, one block further). */
    private static final int WALL_U = -8;
    /** Machines in a row in front of the west wall: harvester, collector, distributor (the collector feeds the distributor), then the locker. */
    private static final int MACHINES_U = WALL_U + 2;
    /** The bed against the east wall: its head is at this u. */
    private static final int BED_U = 8;
    /**
     * The module stands well away from the wreck (a walk of about half a minute, a few percent of the suit), on the flattest of
     * these places around it. Orange beacons mark the way.
     */
    private static final int[] BAY_DISTANCES = {96, 112};
    private static final int BAY_ANGLES = 16;
    /** Blocks between two beacons on the way from the wreck to the module. */
    private static final int BEACON_SPACING = 9;
    /** The four ways to turn the module: the airlock points along {vx, vz}. */
    private static final int[][] FRONTS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    /** Local frame of the module: {@code u} across, {@code v} towards the airlock, both on the horizontal plane, origin under the centre of the dome. */
    private record Frame(int ox, int oz, int ux, int uz, int vx, int vz) {
        static Frame facing(int ox, int oz, int[] front) {
            return new Frame(ox, oz, -front[1], front[0], front[0], front[1]);
        }

        int x(int u, int v) {
            return ox + ux * u + vx * v;
        }

        int z(int u, int v) {
            return oz + uz * u + vz * v;
        }

        /** Horizontal direction of increasing u. */
        Direction towardsU() {
            return ux > 0 ? Direction.EAST : ux < 0 ? Direction.WEST : uz > 0 ? Direction.SOUTH : Direction.NORTH;
        }

        /** Horizontal direction of increasing v: where the airlock points. */
        Direction towardsV() {
            return vx > 0 ? Direction.EAST : vx < 0 ? Direction.WEST : vz > 0 ? Direction.SOUTH : Direction.NORTH;
        }
    }

    private record BayPlan(Frame frame, int floorY, BlockPos spawn, BlockPos distributor, BlockPos collector,
            BlockPos harvester, BlockPos treeA, BlockPos treeB, BlockPos locker, int leavesA, int airCells) {
    }

    /** A tree laid out in local cells: logs and leaves as {u, dy, v}. */
    private record Oak(int u, int v, List<int[]> logs, List<int[]> leaves) {
    }

    /**
     * The emergency module of the Meridian: a glass dome on a white and orange frame, next to the wreck, with a small airlock of
     * two Ad Astra sliding doors in front. Inside: two small oaks on grass (the first one makes the air, the second one
     * is for wood), two more squares of grass left bare where a sapling grows into a full oak, the Oxygen Collector against the first one's side of the room, the Oxygen Distributor it feeds, the Stellar
     * Harvester that powers both, a locker with the space suit, a bed and lamps. Players wake up inside.
     *
     * <p>Everything is computed from the seed and the ground snapshot, so a world always gets the same module. On a slope the
     * floor takes the median height of the ground; the low side gets a foundation and an embankment, and the way out of the
     * airlock follows the ground (never a wall in front of the door).
     */
    @Nullable
    private BayPlan buildBay() {
        Frame frame = null;
        double bestScore = Double.MAX_VALUE;
        for (int step = 0; step < BAY_ANGLES; step++) {
            for (int distance : BAY_DISTANCES) {
                double angle = step * Math.PI * 2 / BAY_ANGLES + 0.3;
                int centerX = cx + (int) Math.round(Math.cos(angle) * distance);
                int centerZ = cz + (int) Math.round(Math.sin(angle) * distance);
                // the airlock turned to the wreck as well as the four ways allow
                int[] front = FRONTS[0];
                double towards = -2;
                for (int[] each : FRONTS) {
                    double dot = ((cx - centerX) * each[0] + (cz - centerZ) * each[1]) / Math.max(1.0, Math.hypot(cx - centerX, cz - centerZ));
                    if (dot > towards) {
                        towards = dot;
                        front = each;
                    }
                }
                Frame candidate = Frame.facing(centerX, centerZ, front);
                double score = scoreBay(candidate, distance) + 8 * (1 - towards);
                if (score < bestScore) {
                    bestScore = score;
                    frame = candidate;
                }
            }
        }
        if (frame == null || bestScore == Double.MAX_VALUE) {
            return null;
        }
        Frame f = frame;
        int floorY = bayFloor(f);

        domeFoundation(f, floorY);
        domeShell(f, floorY);
        airlock(f, floorY);

        // the beds of the trees (grass in place of the floor, so a sapling planted there later has the same room), the free
        // squares of grass for the player's saplings, the machines, the locker
        Oak oakA = chooseOak(f, floorY);
        Oak oakB = oak(f, OAK_B_SPOT[0], OAK_B_SPOT[1], 2);
        for (Oak oak : List.of(oakA, oakB)) {
            grassSquare(f, floorY, oak.u, oak.v);
            growOak(f, floorY, oak);
        }
        for (int[] spot : GARDEN_SPOTS) {
            grassSquare(f, floorY, spot[0], spot[1]);
        }

        BlockPos harvester = cell(f, floorY, MACHINES_U, 0, -2);
        BlockPos collector = cell(f, floorY, MACHINES_U, 0, -1);
        BlockPos distributor = cell(f, floorY, MACHINES_U, 0, 0);
        BlockPos locker = cell(f, floorY, MACHINES_U, 0, 2);
        BlockPos spawn = cell(f, floorY, 0, 0, 1);
        plan.put(harvester.getX(), harvester.getY(), harvester.getZ(), OxygenRegistry.STELLAR_HARVESTER.get().defaultBlockState());
        plan.put(collector.getX(), collector.getY(), collector.getZ(), OxygenRegistry.OXYGEN_COLLECTOR.get().defaultBlockState());
        Block distributorBlock = adAstraBlock("oxygen_distributor");
        if (distributorBlock != null) {
            BlockState state = with(with(distributorBlock.defaultBlockState(), "face", "floor"), "facing", f.towardsU().getName());
            plan.put(distributor.getX(), distributor.getY(), distributor.getZ(), state);
        }
        placeBarrel(locker, LOCKER);
        furnishDome(f, floorY);

        int leavesA = 0;
        for (int[] leaf : oakA.leaves) {
            if (Math.abs(leaf[0] - MACHINES_U) <= OxygenConfig.COLLECTOR_RADIUS.get() && Math.abs(leaf[1]) <= OxygenConfig.COLLECTOR_RADIUS.get()
                    && Math.abs(leaf[2] + 1) <= OxygenConfig.COLLECTOR_RADIUS.get()) {
                leavesA++;
            }
        }
        int air = 0;
        for (int u = -DOME_R_INT; u <= DOME_R_INT; u++) {
            for (int v = -DOME_R_INT; v <= DOME_R_INT; v++) {
                for (int dy = 0; dy < DOME_R_INT; dy++) {
                    air += domeInside(u, dy, v) ? 1 : 0;
                }
            }
        }
        air += 3 * 3 * 3;

        approach(f, floorY);
        embankment(f, floorY);
        BlockPos treeA = cell(f, floorY, oakA.u, 0, oakA.v);
        BlockPos treeB = cell(f, floorY, oakB.u, 0, oakB.v);
        return new BayPlan(f, floorY, spawn, distributor, collector, harvester, treeA, treeB, locker, leavesA, air);
    }

    /** A square of 3 x 3 grass blocks in the floor itself (level with it) around the cell (u, v): the sapling goes on the one in the middle. */
    private void grassSquare(Frame f, int floorY, int u, int v) {
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                plan.put(f.x(u + du, v + dv), floorY, f.z(u + du, v + dv), grass);
            }
        }
    }

    /** World position of a local cell: {@code dy} 0 is the first layer of air above the floor. */
    private static BlockPos cell(Frame f, int floorY, int u, int dy, int v) {
        return new BlockPos(f.x(u, v), floorY + 1 + dy, f.z(u, v));
    }

    // ------------------------------------------------------------------ dome shape

    /** True for the cells of air of the hemisphere. */
    private static boolean domeInside(int u, int dy, int v) {
        return dy >= 0 && u * u + v * v + (dy + 0.5) * (dy + 0.5) < DOME_R * DOME_R;
    }

    /** The skin: the cells that touch the air of the dome on a side or from above, and are not air themselves. */
    private static boolean domeSkin(int u, int dy, int v) {
        return dy >= 0 && !domeInside(u, dy, v) && (domeInside(u - 1, dy, v) || domeInside(u + 1, dy, v) || domeInside(u, dy, v - 1)
                || domeInside(u, dy, v + 1) || domeInside(u, dy - 1, v));
    }

    private static boolean inLockFootprint(int u, int v) {
        return Math.abs(u) <= 2 && v >= LOCK_INNER && v <= LOCK_OUTER;
    }

    /** Floor of the module and its foundation: the disk of the dome, the airlock, the pad before it. */
    private boolean onFloor(int u, int v) {
        return u * u + v * v < DOME_FLOOR_R * DOME_FLOOR_R || Math.abs(u) <= 2 && v >= LOCK_INNER - 1 && v <= PAD_LAST;
    }

    private void domeFoundation(Frame f, int floorY) {
        BlockState smooth = Blocks.SMOOTH_STONE.defaultBlockState();
        for (int u = -FLOOR_REACH; u <= FLOOR_REACH; u++) {
            for (int v = -FLOOR_REACH; v <= PAD_LAST; v++) {
                if (!onFloor(u, v)) {
                    continue;
                }
                int x = f.x(u, v);
                int z = f.z(u, v);
                int g = groundAt(x, z);
                for (int y = g + 1; y < floorY; y++) {
                    plan.put(x, y, z, fillBlock(x, y, z));
                }
                boolean pad = v > LOCK_OUTER;
                plan.put(x, floorY, z, pad || hash(x, 0, z, 11) < 0.2 ? hullPlating : smooth);
                occupied.add(BlockPos.asLong(x, 0, z));
                setGround(x, z, floorY);
            }
        }
        // keep the surroundings of the module free of debris
        for (int u = -DOME_R_INT - 3; u <= DOME_R_INT + 3; u++) {
            for (int v = -DOME_R_INT - 3; v <= PATH_LAST; v++) {
                if (u * u + v * v <= (DOME_R + 3) * (DOME_R + 3) || Math.abs(u) <= 3 && v > 0 && v <= PATH_LAST) {
                    occupied.add(BlockPos.asLong(f.x(u, v), 0, f.z(u, v)));
                }
            }
        }
    }

    /** White and orange frame, glass between the ribs, the apex a sea lantern; the inside is cleared. */
    private void domeShell(Frame f, int floorY) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int u = -DOME_R_INT - 1; u <= DOME_R_INT + 1; u++) {
            for (int v = -DOME_R_INT - 1; v <= DOME_R_INT + 1; v++) {
                for (int dy = 0; dy <= DOME_R_INT; dy++) {
                    BlockPos p = cell(f, floorY, u, dy, v);
                    if (domeInside(u, dy, v)) {
                        plan.put(p.getX(), p.getY(), p.getZ(), air);
                    } else if (domeSkin(u, dy, v)) {
                        plan.put(p.getX(), p.getY(), p.getZ(), domeSkinBlock(u, dy, v));
                    }
                }
            }
        }
    }

    private BlockState domeSkinBlock(int u, int dy, int v) {
        if (u == 0 && v == 0) {
            return Blocks.SEA_LANTERN.defaultBlockState();
        }
        double hr = Math.hypot(u, v);
        double phi = Math.toDegrees(Math.atan2(dy + 0.5, hr));
        double theta = Math.toDegrees(Math.atan2(v, u));
        int band = phi < 36 ? 0 : phi < 63 ? 1 : 2;
        double step = 45.0;
        double offset = band == 1 ? 22.5 : 0.0;
        double shifted = theta - offset + step / 2;
        double delta = Math.abs(shifted - Math.floor(shifted / step) * step - step / 2);
        boolean rib = Math.toRadians(delta) * Math.max(hr, 1.0) <= 0.5;
        if (dy == 0) {
            return Blocks.ORANGE_CONCRETE.defaultBlockState();
        }
        if (dy == 1 || phi >= 84 || rib) {
            return Blocks.WHITE_CONCRETE.defaultBlockState();
        }
        return StructureBlocks.glass();
    }

    // ------------------------------------------------------------------ airlock

    /**
     * Two Ad Astra sliding doors 3 blocks apart in a short white tunnel with an orange roof: the inner one in the shell of the
     * dome (v = 10), the outer one at v = 14. Both seal when closed. Plating posts frame each door.
     */
    private void airlock(Frame f, int floorY) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState orange = Blocks.ORANGE_CONCRETE.defaultBlockState();
        for (int u = -2; u <= 2; u++) {
            for (int v = LOCK_INNER; v <= LOCK_OUTER; v++) {
                boolean post = Math.abs(u) == 2 && (v == LOCK_INNER || v == LOCK_OUTER);
                boolean wall = Math.abs(u) == 2;
                for (int dy = 0; dy <= LOCK_HEIGHT; dy++) {
                    BlockPos p = cell(f, floorY, u, dy, v);
                    BlockState state;
                    if (dy == LOCK_HEIGHT) {
                        state = orange;
                    } else if (post) {
                        state = hullPlating;
                    } else if (wall) {
                        state = dy == 0 ? orange : white;
                    } else {
                        state = air;
                    }
                    plan.put(p.getX(), p.getY(), p.getZ(), state);
                }
            }
        }
        // the dome skin that stands in the way of the tunnel at v = 7 only touches it at the door: nothing else to do
        slidingDoor(f, floorY, LOCK_INNER);
        slidingDoor(f, floorY, LOCK_OUTER);
        // a red bulb under the roof between the two doors (Nicolas, 2026-12-04); the old orange floor lamp without Simply Light
        Block bulb = simplyLightBlock("lightbulb_red");
        if (bulb != null) {
            BlockPos p = cell(f, floorY, 0, LOCK_HEIGHT - 1, (LOCK_INNER + LOCK_OUTER) / 2);
            plan.put(p.getX(), p.getY(), p.getZ(), with(bulb.defaultBlockState(), "facing", "down"));
        } else {
            BlockPos lamp = cell(f, floorY, 1, 0, (LOCK_INNER + LOCK_OUTER) / 2);
            Block lampBlock = adAstraBlock("small_orange_industrial_lamp");
            if (lampBlock != null) {
                plan.put(lamp.getX(), lamp.getY(), lamp.getZ(), with(with(lampBlock.defaultBlockState(), "face", "floor"), "facing", "north"));
            }
        }
    }

    /**
     * A 3 x 3 sliding door of Ad Astra across the tunnel at row {@code v}: the controller is the bottom middle block, the parts go
     * to its left and right and above (the offsets of {@code SlidingDoorPartProperty}). A plain door would leak: this one seals when closed.
     */
    private void slidingDoor(Frame f, int floorY, int v) {
        Block door = adAstraBlock("iron_sliding_door");
        if (door == null) {
            return;
        }
        Direction facing = f.towardsV();
        Direction side = facing.getClockWise().getOpposite();
        BlockPos controller = cell(f, floorY, 0, 0, v);
        String[][] parts = {{"top_left", "top", "top_right"}, {"left", "center", "right"}, {"bottom_left", "bottom", "bottom_right"}};
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                BlockPos pos = controller.relative(side, column - 1).above(2 - row);
                BlockState state = with(with(door.defaultBlockState(), "facing", facing.getName()), "part", parts[row][column]);
                plan.put(pos.getX(), pos.getY(), pos.getZ(), state);
            }
        }
    }

    // ------------------------------------------------------------------ oaks

    /** The first oak: the first spot that shows the collector enough leaves, else the one that shows the most. */
    private Oak chooseOak(Frame f, int floorY) {
        Oak best = null;
        int bestSeen = -1;
        for (int[] spot : OAK_A_SPOTS) {
            Oak candidate = oak(f, spot[0], spot[1], 1);
            int seen = 0;
            for (int[] leaf : candidate.leaves) {
                if (Math.abs(leaf[0] - MACHINES_U) <= OxygenConfig.COLLECTOR_RADIUS.get() && Math.abs(leaf[1]) <= OxygenConfig.COLLECTOR_RADIUS.get()
                        && Math.abs(leaf[2] + 1) <= OxygenConfig.COLLECTOR_RADIUS.get()) {
                    seen++;
                }
            }
            if (seen > bestSeen) {
                bestSeen = seen;
                best = candidate;
            }
            if (seen >= MIN_LEAVES) {
                return candidate;
            }
        }
        return best;
    }

    /**
     * A small oak on a square of grass level with the floor: four logs from the first layer of air, then the leaves of the vanilla
     * oak, in the same rows as the game's blob foliage (radius 1 at the top, 1, then 2 and 2), the corners dropped by the hash. Only
     * cells of air of the dome get leaves.
     */
    private Oak oak(Frame f, int u, int v, int salt) {
        List<int[]> logs = new ArrayList<>();
        List<int[]> leaves = new ArrayList<>();
        for (int dy = 0; dy < OAK_HEIGHT; dy++) {
            logs.add(new int[] {u, dy, v});
        }
        int top = OAK_HEIGHT;
        int[][] rows = {{top, 1}, {top - 1, 1}, {top - 2, 2}, {top - 3, 2}};
        for (int[] row : rows) {
            int dy = row[0];
            int radius = row[1];
            for (int du = -radius; du <= radius; du++) {
                for (int dv = -radius; dv <= radius; dv++) {
                    boolean corner = Math.abs(du) == radius && Math.abs(dv) == radius;
                    if (corner && (dy == top || hash(f.x(u + du, v + dv), dy, f.z(u + du, v + dv), 40 + salt) < 0.5)) {
                        continue;
                    }
                    if (du == 0 && dv == 0 && dy < OAK_HEIGHT) {
                        continue;
                    }
                    if (domeInside(u + du, dy, v + dv)) {
                        leaves.add(new int[] {u + du, dy, v + dv});
                    }
                }
            }
        }
        return new Oak(u, v, logs, leaves);
    }

    /** Writes the logs and the leaves, each leaf with its real distance to a log so the tree does not rot away at once. */
    private void growOak(Frame f, int floorY, Oak oak) {
        Map<Long, Integer> distance = new HashMap<>();
        Map<Long, BlockPos> where = new HashMap<>();
        for (int[] leaf : oak.leaves) {
            BlockPos p = cell(f, floorY, leaf[0], leaf[1], leaf[2]);
            where.put(p.asLong(), p);
            distance.put(p.asLong(), 7);
        }
        Set<Long> logCells = new HashSet<>();
        for (int[] log : oak.logs) {
            logCells.add(cell(f, floorY, log[0], log[1], log[2]).asLong());
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Map.Entry<Long, BlockPos> entry : where.entrySet()) {
                int best = distance.get(entry.getKey());
                for (Direction direction : Direction.values()) {
                    long neighbour = entry.getValue().relative(direction).asLong();
                    int candidate = logCells.contains(neighbour) ? 1 : distance.containsKey(neighbour) ? distance.get(neighbour) + 1 : 8;
                    best = Math.min(best, candidate);
                }
                if (best < distance.get(entry.getKey())) {
                    distance.put(entry.getKey(), best);
                    changed = true;
                }
            }
        }
        BlockState log = Blocks.OAK_LOG.defaultBlockState();
        for (long key : logCells) {
            BlockPos p = BlockPos.of(key);
            plan.put(p.getX(), p.getY(), p.getZ(), log);
        }
        for (Map.Entry<Long, BlockPos> entry : where.entrySet()) {
            BlockPos p = entry.getValue();
            plan.put(p.getX(), p.getY(), p.getZ(), Blocks.OAK_LEAVES.defaultBlockState()
                    .setValue(LeavesBlock.DISTANCE, Math.min(7, distance.get(entry.getKey())))
                    .setValue(LeavesBlock.PERSISTENT, false));
        }
    }

    // ------------------------------------------------------------------ furniture

    /** The bed and the light: the wall lamps of Simply Light, or the first lamps and lanterns without it. */
    private void furnishDome(Frame f, int floorY) {
        Direction towardsU = f.towardsU();
        BlockPos head = cell(f, floorY, BED_U, 0, 1);
        BlockPos foot = head.relative(towardsU.getOpposite());
        plan.put(head.getX(), head.getY(), head.getZ(), Blocks.ORANGE_BED.defaultBlockState()
                .setValue(BedBlock.FACING, towardsU).setValue(BedBlock.PART, BedPart.HEAD));
        plan.put(foot.getX(), foot.getY(), foot.getZ(), Blocks.ORANGE_BED.defaultBlockState()
                .setValue(BedBlock.FACING, towardsU).setValue(BedBlock.PART, BedPart.FOOT));
        alarmLamps(f, floorY);
        oxygenScreen(f, floorY);
        Block sconce = simplyLightBlock("wall_lamp_light_blue");
        if (sconce != null) {
            sconces(f, floorY, sconce);
            return;
        }
        // without Simply Light: the first lighting, orange lamps on the floor and lanterns under the ribs
        Block lampBlock = adAstraBlock("small_orange_industrial_lamp");
        if (lampBlock != null) {
            BlockState lamp = with(with(lampBlock.defaultBlockState(), "face", "floor"), "facing", "north");
            for (int[] spot : new int[][] {{MACHINES_U, 3}, {BED_U, -1}, {BED_U, 3}}) {
                BlockPos p = cell(f, floorY, spot[0], 0, spot[1]);
                plan.put(p.getX(), p.getY(), p.getZ(), lamp);
            }
        }
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        // under a rib of the shell and away from the columns the oaks and the free squares need
        for (int[] spot : new int[][] {{0, -8}, {6, -3}, {-6, -2}, {3, 6}, {-3, -6}, {6, 6}}) {
            for (int dy = DOME_R_INT - 2; dy >= 2; dy--) {
                if (domeInside(spot[0], dy, spot[1]) && !domeInside(spot[0], dy + 1, spot[1])
                        && domeSkinBlock(spot[0], dy + 1, spot[1]).is(Blocks.WHITE_CONCRETE)) {
                    BlockPos p = cell(f, floorY, spot[0], dy, spot[1]);
                    if (plan.get(p.getX(), p.getY(), p.getZ()).isAir()) {
                        plan.put(p.getX(), p.getY(), p.getZ(), lantern);
                    }
                    break;
                }
            }
        }
    }

    /**
     * The light of the dome as Nicolas set it in his world (2026-12-04, "c'est mieux comme ça"): twelve light blue wall lamps of
     * Simply Light, four on the diagonals under the shell pointing down, four on the axes at radius 8 and four on the axes at radius 4
     * high up, both rings turned towards the centre. A cell already taken (a leaf of the first oak) keeps what it has.
     */
    private void sconces(Frame f, int floorY, Block sconce) {
        BlockState down = with(sconce.defaultBlockState(), "facing", "down");
        for (int[] spot : new int[][] {{-6, -6}, {6, -6}, {-6, 6}, {6, 6}}) {
            putIfAir(cell(f, floorY, spot[0], 3, spot[1]), down);
        }
        Direction u = f.towardsU();
        Direction v = f.towardsV();
        for (int r : new int[] {8, 4}) {
            int dy = r == 8 ? 4 : 8;
            putIfAir(cell(f, floorY, r, dy, 0), with(sconce.defaultBlockState(), "facing", u.getOpposite().getSerializedName()));
            putIfAir(cell(f, floorY, -r, dy, 0), with(sconce.defaultBlockState(), "facing", u.getSerializedName()));
            putIfAir(cell(f, floorY, 0, dy, r), with(sconce.defaultBlockState(), "facing", v.getOpposite().getSerializedName()));
            putIfAir(cell(f, floorY, 0, dy, -r), with(sconce.defaultBlockState(), "facing", v.getSerializedName()));
        }
    }

    /**
     * Four alarm lamps of gscore hung under the shell, one in each quarter of the dome. They stay dark while the air is fine and flash
     * red or amber with the alarm of the distributor of the dome (see {@code AirZones}): the whole base flashes, not the edge of the screen.
     * A cell already taken (a leaf of an oak) keeps what it has.
     */
    private void alarmLamps(Frame f, int floorY) {
        BlockState lamp = OxygenRegistry.ALARM_LAMP.get().defaultBlockState().setValue(AlarmLampBlock.FACING, Direction.DOWN);
        for (int[] spot : new int[][] {{-5, -5}, {5, -5}, {-5, 5}, {5, 5}}) {
            for (int dy = DOME_R_INT; dy >= 1; dy--) {
                if (domeInside(spot[0], dy, spot[1])) {
                    putIfAir(cell(f, floorY, spot[0], dy, spot[1]), lamp);
                    break;
                }
            }
        }
    }

    /**
     * The oxygen screen of the dome: on the white plating of the wall behind the machines (two blocks behind them), one block above the floor (at eye height),
     * looking towards the middle of the dome. It shows the air of the room and flashes with the alarm (see {@code OxygenScreenBlock}).
     */
    private void oxygenScreen(Frame f, int floorY) {
        putIfAir(cell(f, floorY, WALL_U - 1, 1, 0), OxygenRegistry.OXYGEN_SCREEN.get().defaultBlockState()
                .setValue(OxygenScreenBlock.FACING, f.towardsU()));
    }

    private void putIfAir(BlockPos p, BlockState state) {
        if (plan.get(p.getX(), p.getY(), p.getZ()).isAir()) {
            plan.put(p.getX(), p.getY(), p.getZ(), state);
        }
    }

    @Nullable
    private static Block simplyLightBlock(String path) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("simplylight", path)).orElse(null);
    }

    // ------------------------------------------------------------------ the way out and the slope

    /**
     * The way from the outer door: a pad of plating (flat, at floor level), then a 3 wide path that follows the ground, at most one
     * block up or down per row, with the ground above it cleared. It ends where the ground meets it.
     */
    private void approach(Frame f, int floorY) {
        BlockState top = regolithStone;
        int y = floorY;
        int met = 0;
        for (int v = PAD_LAST + 1; v <= PATH_LAST && met < 2; v++) {
            int g = groundAt(f.x(0, v), f.z(0, v));
            y = Mth.clamp(g, y - 1, y + 1);
            met = g == y ? met + 1 : 0;
            for (int u = -1; u <= 1; u++) {
                int x = f.x(u, v);
                int z = f.z(u, v);
                int column = groundAt(x, z);
                for (int yy = column + 1; yy < y; yy++) {
                    plan.put(x, yy, z, fillBlock(x, yy, z));
                }
                if (column != y) {
                    plan.put(x, y, z, top);
                }
                for (int yy = y + 1; yy <= column; yy++) {
                    plan.cut(x, yy, z);
                }
                setGround(x, z, y);
            }
        }
    }

    /** Where the ground is lower than the floor, a bank one block lower for each block away from the floor, up to four blocks. */
    private void embankment(Frame f, int floorY) {
        for (int u = -DOME_R_INT - 6; u <= DOME_R_INT + 6; u++) {
            for (int v = -DOME_R_INT - 6; v <= DOME_R_INT + 6; v++) {
                double d = Math.hypot(u, v);
                if (onFloor(u, v) || d > DOME_FLOOR_R + 4 || inLockFootprint(u, v)) {
                    continue;
                }
                int x = f.x(u, v);
                int z = f.z(u, v);
                int g = groundAt(x, z);
                int top = floorY - (int) Math.ceil(d - DOME_FLOOR_R);
                if (top > g) {
                    for (int y = g + 1; y < top; y++) {
                        plan.put(x, y, z, fillBlock(x, y, z));
                    }
                    plan.put(x, top, z, fillBlock(x, top, z));
                    setGround(x, z, top);
                }
            }
        }
    }

    /** The flatter and the freer the ground under the module and around it, the lower the score. */
    private double scoreBay(Frame f, int distance) {
        List<Integer> heights = new ArrayList<>();
        double penalty = 0;
        for (int u = -DOME_R_INT - 4; u <= DOME_R_INT + 4; u++) {
            for (int v = -DOME_R_INT - 4; v <= PATH_LAST - 6; v++) {
                int x = f.x(u, v);
                int z = f.z(u, v);
                if (onFloor(u, v)) {
                    heights.add(groundAt(x, z));
                    if (!free(x, z)) {
                        penalty += 40;
                    }
                } else if (u * u + v * v <= (DOME_R + 3) * (DOME_R + 3) || Math.abs(u) <= 3 && v > 0) {
                    if (!free(x, z)) {
                        penalty += 4;
                    }
                }
            }
        }
        heights.sort(Integer::compare);
        int median = heights.get(heights.size() / 2);
        double deviation = 0;
        for (int h : heights) {
            deviation += Math.abs(h - median);
        }
        int range = heights.get(heights.size() - 1) - heights.get(0);
        // a module on the basalt highlands or in a canyon is the last resort (the way from the wreck is steep there)
        int steep = steepPoints(level, f.ox(), f.oz());
        return range * 6 + deviation / heights.size() * 3 + penalty + distance * 0.2 + steep * 60;
    }

    private int bayFloor(Frame f) {
        List<Integer> heights = new ArrayList<>();
        for (int u = -FLOOR_REACH; u <= FLOOR_REACH; u++) {
            for (int v = -FLOOR_REACH; v <= PAD_LAST; v++) {
                if (onFloor(u, v)) {
                    heights.add(groundAt(f.x(u, v), f.z(u, v)));
                }
            }
        }
        heights.sort(Integer::compare);
        return heights.get(heights.size() / 2);
    }

    @Nullable
    static Block adAstraBlock(String path) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", path)).orElse(null);
    }

    static BlockState with(BlockState state, String property, String value) {
        Property<?> found = state.getBlock().getStateDefinition().getProperty(property);
        return found == null ? state : withValue(state, found, value);
    }

    private static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<T> property, String value) {
        return property.getValue(value).map(parsed -> state.setValue(property, parsed)).orElse(state);
    }

    /** After the blocks are written: primes the machines (see {@link #primeBay}) and tells where everything is. */
    private Bay finishBay(BayPlan p) {
        primeBay(p);
        return bayOf(p);
    }

    private static Bay bayOf(BayPlan p) {
        return new Bay(p.floorY, p.distributor, p.collector, p.harvester, p.treeA, p.treeB, p.locker, p.leavesA, p.airCells);
    }

    /** Energy given to the distributor of the module at the start, in FE (see {@link #primeBay}). */
    private static final int PRIME_FE = 5000;

    /** Loads the harvester and fills the machines so the bubble holds at once. The blocks of the module must be written. */
    private void primeBay(BayPlan p) {
        if (level.getBlockEntity(p.harvester) instanceof StellarHarvesterBlockEntity harvester) {
            harvester.insert(new ItemStack(OxygenRegistry.STELLAR_SHARD.get()));
        }
        if (level.getBlockEntity(p.collector) instanceof OxygenCollectorBlockEntity collector) {
            collector.prime(600, 2000);
        }
        Fluid oxygen = BuiltInRegistries.FLUID.getOptional(OxygenCollectorBlockEntity.OXYGEN_ID).orElse(null);
        IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, p.distributor, null);
        if (oxygen != null && tank != null) {
            // The distributor has two tanks: the oxygen it receives (first) and the oxygen it distributes (second, which the loader fills
            // from the first, one batch per tick). With only the first one filled, the second is empty at the first tick and the
            // distributor, which cannot distribute, switches the bubble off for three seconds: the room is airless, the planet tick of Ad
            // Astra eats leaves of the oak and the collector can fall under the 40 leaves this bubble drinks (issue #14). So the first
            // tank is filled to the brim and what it cannot hold goes into the second.
            tank.fill(new FluidStack(oxygen, Math.max(0, tank.getTankCapacity(0)) + 500), IFluidHandler.FluidAction.EXECUTE);
        }
        IEnergyStorage battery = level.getCapability(Capabilities.EnergyStorage.BLOCK, p.distributor, null);
        if (battery != null) {
            // The distributor burns 35 FE a tick for a bubble of this size, and the loader 30 FE a tick while it fills the second tank. The
            // harvester only finds its machines at its next scan (up to a second away): 300 FE lasted 8 ticks and the bubble went out for
            // eight seconds (issue #14). 5000 FE hold for over a minute whatever the order in which the machines start.
            int given = 0;
            for (int pass = 0; pass < 20 && given < PRIME_FE; pass++) {
                int accepted = battery.receiveEnergy(PRIME_FE - given, false);
                if (accepted <= 0) {
                    break;
                }
                given += accepted;
            }
        }
        // the bubble from the first tick: otherwise the room stays airless until the distributor's first refresh (up to 5 s), and
        // the planet tick of Ad Astra eats leaves of the first oak in the meantime (a quarter of them in 3 s)
        if (level.getBlockEntity(p.distributor) instanceof OxygenDistributorInvoker distributor) {
            distributor.gscore$tickOxygen(level, p.distributor, level.getBlockState(p.distributor));
        }
    }

    // ------------------------------------------------------------------ spawn and loot

    /** Minecraft yaw (0 looks south, 90 looks west) from one cell to another. */
    private static float yawTowards(BlockPos from, BlockPos to) {
        return (float) (Math.atan2(-(to.getX() - from.getX()), to.getZ() - from.getZ()) * 180.0 / Math.PI);
    }

    /**
     * Where players wake up: on the floor of the fuselage, behind the head of the capsule (the capsule is open at the foot, so the
     * sleeper has just got out of it). The first free cell whose way out is not walled in (see {@link #hasWayOut}); the
     * cell in front of the capsule foot with open sky when none qualifies.
     */
    private BlockPos chooseWake(Capsule capsule) {
        BlockPos bay = capsule.center.above();
        int[][] spots = {{-2, 0}, {-2, 1}, {-2, -1}, {-3, 0}, {-3, 1}, {-3, -1}, {-2, 2}, {-2, -2}, {-4, 0}};
        for (int[] spot : spots) {
            BlockPos cell = bay.relative(capsule.forward, spot[0]).relative(capsule.across, spot[1]);
            int floor = floorBelow(cell);
            if (floor == Integer.MIN_VALUE) {
                continue;
            }
            BlockPos feet = new BlockPos(cell.getX(), floor + 1, cell.getZ());
            if (plan.get(feet.getX(), feet.getY(), feet.getZ()).isAir() && plan.get(feet.getX(), feet.getY() + 1, feet.getZ()).isAir()
                    && hasWayOut(feet)) {
                return feet;
            }
        }
        return chooseSpawn(capsule);
    }

    /**
     * True when a walk of at most one block up or down per step, two cells high, leads from the cell to a place 12 blocks away
     * under open sky. A bounded search over the planned blocks, so a wake cell is never inside a closed hull.
     */
    private boolean hasWayOut(BlockPos start) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start.asLong());
        int visited = 0;
        while (!queue.isEmpty() && visited < 6000) {
            BlockPos at = queue.poll();
            visited++;
            int dx = at.getX() - start.getX();
            int dz = at.getZ() - start.getZ();
            if (dx * dx + dz * dz >= 144 && open(at.getX(), at.getY(), at.getZ())) {
                return true;
            }
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                for (int dy = 1; dy >= -1; dy--) {
                    BlockPos next = at.relative(direction).above(dy);
                    if (seen.contains(next.asLong()) || !walkable(next)) {
                        continue;
                    }
                    if (dy == 1 && !plan.get(at.getX(), at.getY() + 2, at.getZ()).isAir()) {
                        continue;
                    }
                    seen.add(next.asLong());
                    queue.add(next);
                    break;
                }
            }
        }
        return false;
    }

    /** Feet cell with two cells of air above it and something solid underneath. */
    private boolean walkable(BlockPos feet) {
        return plan.get(feet.getX(), feet.getY(), feet.getZ()).isAir() && plan.get(feet.getX(), feet.getY() + 1, feet.getZ()).isAir()
                && !plan.get(feet.getX(), feet.getY() - 1, feet.getZ()).isAir()
                && plan.get(feet.getX(), feet.getY() - 1, feet.getZ()).getFluidState().isEmpty();
    }

    /**
     * Orange beacons from the wreck to the emergency module: every {@link #BEACON_SPACING} blocks along the straight line, a post
     * of two orange concrete blocks with an orange industrial lamp of Ad Astra on top (a lantern would not last: Ad Astra breaks
     * them where there is no air), on the ground, skipping the cells the hull or the module already use. They end at the pad in
     * front of the airlock, so the way from the wake cell to the dome is lit and cannot be missed.
     */
    private void beacons(BayPlan bay, BlockPos from) {
        BlockPos pad = cell(bay.frame, bay.floorY, 0, 0, PAD_LAST);
        double dx = pad.getX() - from.getX();
        double dz = pad.getZ() - from.getZ();
        double length = Math.hypot(dx, dz);
        if (length < 8) {
            return;
        }
        BlockState post = Blocks.ORANGE_CONCRETE.defaultBlockState();
        Block lampBlock = adAstraBlock("orange_industrial_lamp");
        BlockState lamp = lampBlock != null ? with(lampBlock.defaultBlockState(), "face", "floor") : Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        double px = -dz / length;
        double pz = dx / length;
        int[] shifts = {0, 1, -1, 2, -2, 3, -3};
        for (double along = 6; along < length - 2; along += BEACON_SPACING) {
            for (int shift : shifts) {
                int x = Mth.floor(from.getX() + 0.5 + dx / length * along + px * shift);
                int z = Mth.floor(from.getZ() + 0.5 + dz / length * along + pz * shift);
                int y = groundAt(x, z) + 1;
                boolean clear = true;
                for (int dy = -1; dy <= 4; dy++) {
                    BlockState state = plan.get(x, y + dy, z);
                    clear &= dy < 0 ? !state.isAir() && state.getFluidState().isEmpty() : state.isAir();
                }
                if (!clear || plan.has(x, y, z)) {
                    continue;
                }
                plan.put(x, y, z, post);
                plan.put(x, y + 1, z, post);
                plan.put(x, y + 2, z, lamp);
                break;
            }
        }
    }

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

    /** Sets the loot table of the barrels that match, once: a barrel whose table is done is not touched again. */
    private void fillLoot(Predicate<BlockPos> which) {
        for (int i = 0; i < barrels.size(); i++) {
            if (barrelTables.get(i) != null && which.test(barrels.get(i))) {
                RandomizableContainer.setBlockEntityLootTable(level, random, barrels.get(i), barrelTables.get(i));
                barrelTables.set(i, null);
            }
        }
    }

    /** Radius of the disk around the dome that belongs to the module (the floor, the embankment, a margin). */
    private static final int DOME_ZONE_R = (int) Math.ceil(DOME_FLOOR_R + 5);

    /**
     * True when the column belongs to the emergency module: a disk around the dome (its floor, shell and embankment) and the corridor
     * of the airlock and of the way out, with the beacons that line it. Written when the module of the intro touches down.
     */
    private boolean inDomeZone(long key) {
        Frame f = domeFrame;
        if (f == null) {
            return false;
        }
        int dx = BlockPos.getX(key) - f.ox();
        int dz = BlockPos.getZ(key) - f.oz();
        int u = dx * f.ux() + dz * f.uz();
        int v = dx * f.vx() + dz * f.vz();
        return u * u + v * v <= DOME_ZONE_R * DOME_ZONE_R || Math.abs(u) <= 4 && v > 0 && v <= PATH_LAST + 3;
    }

    private boolean inDomeZone(BlockPos pos) {
        return inDomeZone(pos.asLong());
    }

    double hash(int x, int y, int z, int salt) {
        long h = seed ^ ((long) x * 341873128712L) ^ ((long) y * 132897987541L) ^ ((long) z * 42317861L)
                ^ (salt * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }
}
