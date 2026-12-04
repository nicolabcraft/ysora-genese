package fr.galacticscience.gscore.colony;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import earth.terrarium.adastra.api.systems.OxygenApi;
import fr.galacticscience.gscore.civilization.CivilizationMobs;
import fr.galacticscience.gscore.oxygen.AlarmLampBlock;
import fr.galacticscience.gscore.oxygen.OxygenCollectorBlockEntity;
import fr.galacticscience.gscore.oxygen.OxygenRegistry;
import fr.galacticscience.gscore.oxygen.StellarHarvesterBlock;
import fr.galacticscience.gscore.oxygen.StellarHarvesterBlockEntity;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModStructures;
import fr.galacticscience.gscore.worldgen.StructureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;

/**
 * A colony of survivors under a glass dome, on the surface of Ysora: a hemisphere of white and orange ribs with glass between
 * them (the style of the emergency module of the Meridian), an airlock of two Ad Astra sliding doors, a small farm on soil
 * (wheat, carrots, potatoes, beetroot, a scarecrow), beds, lamps, survivors (profession {@code gscore:survivor}), villagers without
 * a job next to work stations (they take a vanilla one), and the air machines: a Stellar Harvester (power), an Oxygen Collector (fed by
 * a small oak whose leaves never fall) and an Ad Astra Oxygen Distributor, in a row against the back of the dome, running.
 *
 * <p>The piece is a pure function of its position, its floor height, its front and the profile of its path: each cell of the
 * piece is computed from them, so every chunk draws its own part and the result does not depend on the order. The air under the
 * dome belongs to the structure ({@link #hasAir}, read by {@code OxygenRules}); the villagers are placed once, by the chunk that
 * holds their cell.
 *
 * <p>Local frame: {@code u} across, {@code v} towards the airlock, {@code dy} 0 is the first layer of air above the floor
 * (the floor itself is {@code dy = -1}, at {@code floorY}).
 */
public class ColonyPiece extends StructurePiece {
    /** Radius of the hemisphere of air. About 1 900 blocks of air under the dome. */
    public static final double DOME_R = 10.0;
    public static final int DOME_R_INT = 10;
    /** The floor goes further than the dome, so the foot of the shell always stands on it. */
    public static final double FLOOR_R = DOME_R + 1.6;
    /** The airlock stands in front of the dome: inner door in the shell, outer door 4 blocks further. */
    public static final int LOCK_INNER = 10;
    public static final int LOCK_OUTER = 14;
    private static final int LOCK_HEIGHT = 3;
    /** Floor pad in front of the outer door (rows of v), then the path that follows the ground. */
    public static final int PAD_LAST = LOCK_OUTER + 2;
    public static final int PATH_MAX = 16;
    /** Deepest foundation under the floor, and under the path. */
    private static final int FOUNDATION_DEPTH = 26;
    private static final int BANK = 4;
    /** Reach of the piece around the centre of the dome (the bank included). */
    private static final int REACH = (int) Math.ceil(FLOOR_R + BANK) + 1;
    /** The four ways to turn the colony: the airlock points along {vx, vz}. */
    public static final int[][] FRONTS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    private static final ResourceKey<LootTable> BARREL_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath("gscore", "chests/civilization/shelter_barrel"));
    /** Where the survivors appear (u, v), standing on the floor. */
    private static final int[][] VILLAGERS = {{0, -3}, {4, 2}, {-1, 4}};
    /** Where the villagers without a job appear: they take the job of a work station of the dome. */
    private static final int[][] NEIGHBOURS = {{3, -3}, {2, 3}, {5, 0}};
    /** The air machines against the back of the dome (v -7): harvester, collector, distributor, side by side (the harvester powers both within 4 blocks). */
    private static final int MACHINES_V = -7;
    /** The oak that feeds the collector, and its trunk (u, v). */
    private static final int[] OAK = {2, -4};

    private final int ox;
    private final int oz;
    private final int floorY;
    private final int front;
    private final int[] path;

    private final int ux;
    private final int uz;
    private final int vx;
    private final int vz;
    private final Map<Long, BlockState> furniture = new HashMap<>();
    private final BlockState hullPlating;
    private final BlockState regolith = ModBlocks.REGOLITH.get().defaultBlockState();
    private final BlockState regolithStone = ModBlocks.REGOLITH_STONE.get().defaultBlockState();
    private final BlockState air = Blocks.AIR.defaultBlockState();
    private BlockPos barrel;
    private BlockPos harvester;
    private BlockPos collector;
    private BlockPos distributor;

    public ColonyPiece(int ox, int oz, int floorY, int front, int[] path) {
        super(ModStructures.COLONY_PIECE.get(), 0, boxOf(ox, oz, floorY, front, path.length));
        this.ox = ox;
        this.oz = oz;
        this.floorY = floorY;
        this.front = front;
        this.path = path;
        this.ux = -FRONTS[front][1];
        this.uz = FRONTS[front][0];
        this.vx = FRONTS[front][0];
        this.vz = FRONTS[front][1];
        this.hullPlating = hullPlating();
        furnish();
    }

    public ColonyPiece(CompoundTag tag) {
        super(ModStructures.COLONY_PIECE.get(), tag);
        this.ox = tag.getInt("OX");
        this.oz = tag.getInt("OZ");
        this.floorY = tag.getInt("FloorY");
        this.front = tag.getInt("Front");
        this.path = tag.getIntArray("Path");
        this.ux = -FRONTS[front][1];
        this.uz = FRONTS[front][0];
        this.vx = FRONTS[front][0];
        this.vz = FRONTS[front][1];
        this.hullPlating = hullPlating();
        furnish();
    }

    private static BlockState hullPlating() {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("gscore:hull_plating"))
                .map(Block::defaultBlockState).orElse(Blocks.WHITE_CONCRETE.defaultBlockState());
    }

    private static BoundingBox boxOf(int ox, int oz, int floorY, int front, int pathLength) {
        int ux = -FRONTS[front][1];
        int uz = FRONTS[front][0];
        int vx = FRONTS[front][0];
        int vz = FRONTS[front][1];
        int far = Math.max(REACH, PAD_LAST + pathLength + 1);
        int[][] corners = {{-REACH, -REACH}, {REACH, -REACH}, {-REACH, far}, {REACH, far}};
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (int[] c : corners) {
            int x = ox + ux * c[0] + vx * c[1];
            int z = oz + uz * c[0] + vz * c[1];
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
        }
        return new BoundingBox(minX, floorY - FOUNDATION_DEPTH, minZ, maxX, floorY + DOME_R_INT + 6, maxZ);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("OX", ox);
        tag.putInt("OZ", oz);
        tag.putInt("FloorY", floorY);
        tag.putInt("Front", front);
        tag.putIntArray("Path", path);
    }

    // ------------------------------------------------------------------ frame

    private int worldX(int u, int v) {
        return ox + ux * u + vx * v;
    }

    private int worldZ(int u, int v) {
        return oz + uz * u + vz * v;
    }

    private int localU(int x, int z) {
        return ux * (x - ox) + uz * (z - oz);
    }

    private int localV(int x, int z) {
        return vx * (x - ox) + vz * (z - oz);
    }

    private BlockPos cell(int u, int dy, int v) {
        return new BlockPos(worldX(u, v), floorY + 1 + dy, worldZ(u, v));
    }

    /** Horizontal direction of increasing u. */
    private Direction towardsU() {
        return ux > 0 ? Direction.EAST : ux < 0 ? Direction.WEST : uz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** Horizontal direction of increasing v: where the airlock points. */
    private Direction towardsV() {
        return vx > 0 ? Direction.EAST : vx < 0 ? Direction.WEST : vz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    // ------------------------------------------------------------------ air

    /** True for the cells of air of the hemisphere. */
    public static boolean domeInside(int u, int dy, int v) {
        return dy >= 0 && u * u + v * v + (dy + 0.5) * (dy + 0.5) < DOME_R * DOME_R;
    }

    private static boolean domeSkin(int u, int dy, int v) {
        return dy >= 0 && !domeInside(u, dy, v) && (domeInside(u - 1, dy, v) || domeInside(u + 1, dy, v) || domeInside(u, dy, v - 1)
                || domeInside(u, dy, v + 1) || domeInside(u, dy - 1, v));
    }

    /**
     * True when the block holds the air of the colony: the whole hemisphere, and the airlock between its two doors. The shell and
     * the open ground around it are not air: the planet stays dead outside.
     */
    public boolean hasAir(BlockPos pos) {
        int u = localU(pos.getX(), pos.getZ());
        int v = localV(pos.getX(), pos.getZ());
        int dy = pos.getY() - (floorY + 1);
        if (domeInside(u, dy, v)) {
            return true;
        }
        return Math.abs(u) <= 1 && v >= LOCK_INNER && v < LOCK_OUTER && dy >= 0 && dy < LOCK_HEIGHT;
    }

    // ------------------------------------------------------------------ what stands inside

    private static long key(int u, int dy, int v) {
        return ((long) (u + 512) << 40) | ((long) (dy + 512) << 20) | (v + 512);
    }

    private void put(int u, int dy, int v, BlockState state) {
        furniture.put(key(u, dy, v), state);
    }

    private static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<T> property, String value) {
        return property.getValue(value).map(parsed -> state.setValue(property, parsed)).orElse(state);
    }

    private static BlockState with(BlockState state, String property, String value) {
        Property<?> found = state.getBlock().getStateDefinition().getProperty(property);
        return found == null ? state : withValue(state, found, value);
    }

    @Nullable
    private static Block adAstraBlock(String path) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", path)).orElse(null);
    }

    private static double hash(int x, int y, int z, int salt) {
        long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L ^ salt * 2654435761L;
        h ^= h >>> 15;
        h *= 0x2c1b3c6dL;
        h ^= h >>> 12;
        return (h & 0xFFFFF) / (double) 0x100000;
    }

    /** Soil, crops, scarecrow, beds, lamps, barrel: the same in every colony, turned with the airlock. */
    private void furnish() {
        // the farm, on the side opposite to the beds: rows along v, a channel of water in the middle (one source feeds the soil
        // within four blocks), a scarecrow in the channel, a lamp post at each end
        BlockState water = Blocks.WATER.defaultBlockState();
        Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, null, Blocks.POTATOES, Blocks.WHEAT};
        for (int row = 0; row < 5; row++) {
            int u = -7 + row;
            for (int v = -4; v <= 4; v++) {
                if (row == 2) {
                    put(u, -1, v, v == 0 ? Blocks.DIRT.defaultBlockState() : water);
                    continue;
                }
                put(u, -1, v, farmland());
                int age = 4 + (int) (hash(worldX(u, v), 0, worldZ(u, v), 7) * 4);
                put(u, 0, v, crops[row].defaultBlockState().setValue(CropBlock.AGE, Math.min(7, age)));
            }
        }
        // scarecrow: post, hay, carved pumpkin looking at the middle of the dome
        put(-5, 0, 0, Blocks.OAK_FENCE.defaultBlockState());
        put(-5, 1, 0, Blocks.HAY_BLOCK.defaultBlockState());
        put(-5, 2, 0, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, towardsU()));
        // lamp posts: two blocks of orange concrete and a lamp of Ad Astra on top (a lantern would not last: Ad Astra breaks it where
        // there is no air, and a lamp needs a solid block under it)
        for (int v : new int[] {-6, 6}) {
            put(-5, 0, v, Blocks.ORANGE_CONCRETE.defaultBlockState());
            put(-5, 1, v, Blocks.ORANGE_CONCRETE.defaultBlockState());
            put(-5, 2, v, lamp("floor"));
        }

        // the beds against the east wall, heads to the wall
        Direction towardsU = towardsU();
        for (int v : new int[] {-3, -1, 1}) {
            put(8, 0, v, Blocks.ORANGE_BED.defaultBlockState().setValue(BedBlock.FACING, towardsU).setValue(BedBlock.PART, BedPart.HEAD));
            put(7, 0, v, Blocks.ORANGE_BED.defaultBlockState().setValue(BedBlock.FACING, towardsU).setValue(BedBlock.PART, BedPart.FOOT));
        }
        put(8, 0, 3, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        barrel = cell(8, 0, 3);
        put(8, 0, 4, Blocks.COMPOSTER.defaultBlockState());
        put(7, 0, 4, Blocks.CRAFTING_TABLE.defaultBlockState());
        // work stations of vanilla jobs: composter (farmer, above), cartography table, lectern, smithing table
        put(8, 0, 5, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        put(8, 0, -5, Blocks.LECTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LecternBlock.FACING, towardsU.getOpposite()));
        put(7, 0, -5, Blocks.SMITHING_TABLE.defaultBlockState());
        furnishMachines();
        for (int[] spot : new int[][] {{6, -4}, {6, 3}, {0, 0}}) {
            put(spot[0], 0, spot[1], lamp("floor"));
        }
        // lamps hung under the ribs (a rib is a solid block of white concrete: the lamp holds)
        BlockState hung = lamp("ceiling");
        for (int[] spot : new int[][] {{0, -5}, {5, -4}, {-4, 6}, {3, 5}, {5, 4}}) {
            for (int dy = 7; dy >= 2; dy--) {
                if (domeInside(spot[0], dy, spot[1]) && !domeInside(spot[0], dy + 1, spot[1])
                        && domeSkinBlock(spot[0], dy + 1, spot[1]).is(Blocks.WHITE_CONCRETE)) {
                    put(spot[0], dy, spot[1], hung);
                    break;
                }
            }
        }
        // two alarm lamps hung under the shell (gscore:alarm_lamp)
        BlockState alarm = OxygenRegistry.ALARM_LAMP.get().defaultBlockState().setValue(AlarmLampBlock.FACING, Direction.DOWN);
        for (int[] spot : new int[][] {{-3, -3}, {4, 0}}) {
            for (int dy = DOME_R_INT; dy >= 1; dy--) {
                if (domeInside(spot[0], dy, spot[1])) {
                    put(spot[0], dy, spot[1], alarm);
                    break;
                }
            }
        }
    }

    /** A small orange lamp of Ad Astra on the given face (the sea lantern, a full block, without Ad Astra). */
    private static BlockState lamp(String face) {
        Block lampBlock = adAstraBlock("small_orange_industrial_lamp");
        if (lampBlock == null) {
            return Blocks.SEA_LANTERN.defaultBlockState();
        }
        return with(with(lampBlock.defaultBlockState(), "face", face), "facing", "north");
    }

    /**
     * The air machines of the dome, as in the emergency module: the Stellar Harvester (lit, a Star Shard in it, see {@link #postProcess}),
     * the Oxygen Collector against it and the Oxygen Distributor of Ad Astra, in a row at the back of the dome; and a small oak a few
     * blocks away whose leaves (persistent) feed the collector. The air of the dome belongs to the structure whatever the machines do;
     * they are the visible, working source, and the first thing a player can build on.
     */
    private void furnishMachines() {
        harvester = cell(-1, 0, MACHINES_V);
        collector = cell(0, 0, MACHINES_V);
        distributor = cell(1, 0, MACHINES_V);
        put(-1, 0, MACHINES_V, OxygenRegistry.STELLAR_HARVESTER.get().defaultBlockState().setValue(StellarHarvesterBlock.LIT, true));
        put(0, 0, MACHINES_V, OxygenRegistry.OXYGEN_COLLECTOR.get().defaultBlockState());
        Block distributorBlock = adAstraBlock("oxygen_distributor");
        if (distributorBlock != null) {
            put(1, 0, MACHINES_V, with(with(distributorBlock.defaultBlockState(), "face", "floor"), "facing", towardsV().getName()));
        }
        // the oak: a trunk of four logs, two thick layers of leaves, a cap (about 45 leaves in reach of the collector)
        for (int dy = 0; dy <= 3; dy++) {
            put(OAK[0], dy, OAK[1], Blocks.OAK_LOG.defaultBlockState());
        }
        BlockState leaf = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dy = 2; dy <= 4; dy++) {
            int reach = dy == 4 ? 1 : 2;
            for (int du = -reach; du <= reach; du++) {
                for (int dv = -reach; dv <= reach; dv++) {
                    boolean corner = Math.abs(du) == reach && Math.abs(dv) == reach;
                    if ((corner && reach == 2) || (dy == 4 && corner) || (du == 0 && dv == 0 && dy <= 3)) {
                        continue;
                    }
                    int u = OAK[0] + du;
                    int v = OAK[1] + dv;
                    if (domeInside(u, dy, v) && !furniture.containsKey(key(u, dy, v))) {
                        put(u, dy, v, leaf);
                    }
                }
            }
        }
    }

    private static BlockState farmland() {
        return Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
    }

    // ------------------------------------------------------------------ shape

    /** White and orange frame, glass between the ribs, the apex a sea lantern. */
    private static BlockState domeSkinBlock(int u, int dy, int v) {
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

    private static boolean inLockFootprint(int u, int v) {
        return Math.abs(u) <= 2 && v >= LOCK_INNER && v <= LOCK_OUTER;
    }

    /** Floor of the colony and its foundation: the disk of the dome, the airlock, the pad before it. */
    private static boolean onFloor(int u, int v) {
        return u * u + v * v < FLOOR_R * FLOOR_R || Math.abs(u) <= 2 && v >= LOCK_INNER - 1 && v <= PAD_LAST;
    }

    @Nullable
    private BlockState floorState(int u, int v, int x, int z) {
        if (!onFloor(u, v)) {
            return null;
        }
        BlockState special = furniture.get(key(u, -1, v));
        if (special != null) {
            return special;
        }
        boolean pad = v > LOCK_OUTER;
        return pad || hash(x, 0, z, 11) < 0.2 ? hullPlating : Blocks.SMOOTH_STONE.defaultBlockState();
    }

    /** What the cell is, above the floor: the airlock, then what stands inside, then the dome (air or skin), then the cleared pad. */
    @Nullable
    private BlockState volumeState(int u, int dy, int v) {
        if (inLockFootprint(u, v) && dy <= LOCK_HEIGHT) {
            return lockState(u, dy, v);
        }
        BlockState special = furniture.get(key(u, dy, v));
        if (special != null) {
            return special;
        }
        if (domeInside(u, dy, v)) {
            return air;
        }
        if (domeSkin(u, dy, v)) {
            return domeSkinBlock(u, dy, v);
        }
        if (Math.abs(u) <= 2 && v > LOCK_OUTER && v <= PAD_LAST && dy <= 3) {
            return air;
        }
        return null;
    }

    /**
     * Two Ad Astra sliding doors 3 blocks apart in a short white tunnel with an orange roof: the inner one in the shell of the
     * dome, the outer one at {@link #LOCK_OUTER}. Both seal when closed. Plating posts frame each door. A 3 x 3 door: the controller
     * is the bottom middle block, the parts go to its sides and above.
     */
    private BlockState lockState(int u, int dy, int v) {
        boolean doorRow = v == LOCK_INNER || v == LOCK_OUTER;
        if (dy == LOCK_HEIGHT) {
            return Blocks.ORANGE_CONCRETE.defaultBlockState();
        }
        if (Math.abs(u) == 2) {
            if (doorRow) {
                return hullPlating;
            }
            return dy == 0 ? Blocks.ORANGE_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState();
        }
        if (doorRow) {
            Block door = adAstraBlock("iron_sliding_door");
            if (door == null) {
                return air;
            }
            String[][] parts = {{"top_left", "top", "top_right"}, {"left", "center", "right"}, {"bottom_left", "bottom", "bottom_right"}};
            return with(with(door.defaultBlockState(), "facing", towardsV().getName()), "part", parts[2 - dy][1 - u]);
        }
        if (dy == 0 && u == 1 && v == (LOCK_INNER + LOCK_OUTER) / 2) {
            Block lampBlock = adAstraBlock("small_orange_industrial_lamp");
            if (lampBlock != null) {
                return with(with(lampBlock.defaultBlockState(), "face", "floor"), "facing", "north");
            }
        }
        return air;
    }

    // ------------------------------------------------------------------ test

    /**
     * One line for the test command {@code /gscore colony probe}: where the colony is, what stands in it (counted on the real
     * blocks), the survivors in the dome, and the air at the floor under the dome, in the airlock, outside and above it.
     */
    public String describe(ServerLevel level) {
        Map<String, Integer> counts = new java.util.TreeMap<>();
        for (int u = -DOME_R_INT - 1; u <= DOME_R_INT + 1; u++) {
            for (int v = -DOME_R_INT - 1; v <= LOCK_OUTER; v++) {
                for (int dy = -1; dy <= DOME_R_INT + 1; dy++) {
                    BlockPos pos = cell(u, dy, v);
                    String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath();
                    if (!id.equals("air") && !id.equals("regolith") && !id.equals("regolith_stone") && !id.equals("cobbled_regolith_stone")) {
                        counts.merge(id, 1, Integer::sum);
                    }
                }
            }
        }
        BlockPos centre = cell(0, 0, 0);
        List<Villager> people = level.getEntitiesOfClass(Villager.class,
                new AABB(centre).inflate(DOME_R_INT + 1, DOME_R_INT, DOME_R_INT + 1));
        StringBuilder who = new StringBuilder();
        for (Villager villager : people) {
            who.append(BuiltInRegistries.VILLAGER_PROFESSION.getKey(villager.getVillagerData().getProfession())).append(villager.isAlive() ? "(alive) " : "(dead) ");
        }
        return "[GS-COLONY] centre " + ox + " " + oz + " floorY " + floorY + " front " + towardsV().getName() + " path " + path.length
                + " | air floor " + OxygenApi.API.hasOxygen(level, cell(0, 1, 0)) + " lock " + OxygenApi.API.hasOxygen(level, cell(0, 0, (LOCK_INNER + LOCK_OUTER) / 2))
                + " outside_behind " + OxygenApi.API.hasOxygen(level, cell(0, 1, -DOME_R_INT - 4)) + " outside_front " + OxygenApi.API.hasOxygen(level, cell(0, 1, LOCK_OUTER + 4))
                + " above " + OxygenApi.API.hasOxygen(level, cell(0, DOME_R_INT + 3, 0)) + " shell " + OxygenApi.API.hasOxygen(level, cell(-DOME_R_INT, 0, 0))
                + " | villagers " + people.size() + " " + who + "| machines " + machines(level) + " | blocks " + counts;
    }

    /** The state of the three machines on the real blocks: shard of the harvester, leaves and tank of the collector, the distributor. */
    private String machines(ServerLevel level) {
        String power = level.getBlockEntity(harvester) instanceof StellarHarvesterBlockEntity h ? "shard" + h.getShardState() + " rate" + h.getRate()
                + " targets" + h.getTargetCount() + " lit" + level.getBlockState(harvester).getValue(StellarHarvesterBlock.LIT) : "none";
        String oxygen = level.getBlockEntity(collector) instanceof OxygenCollectorBlockEntity c ? "leaves" + c.getLeaves() + " tank" + c.getTankAmount()
                + " producing" + c.isProducing() : "none";
        return "harvester(" + power + ") collector(" + oxygen + ") distributor(" + BuiltInRegistries.BLOCK.getKey(level.getBlockState(distributor).getBlock())
                + " " + (level.getBlockEntity(distributor) != null) + ")";
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox clip, ChunkPos chunkPos, BlockPos pivot) {
        BoundingBox box = getBoundingBox();
        int minX = Math.max(clip.minX(), box.minX());
        int maxX = Math.min(clip.maxX(), box.maxX());
        int minZ = Math.max(clip.minZ(), box.minZ());
        int maxZ = Math.min(clip.maxZ(), box.maxZ());
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int u = localU(x, z);
                int v = localV(x, z);
                BlockState floor = floorState(u, v, x, z);
                if (floor != null) {
                    set(level, clip, x, floorY, z, floor);
                    foundation(level, clip, x, floorY - 1, z, regolithStone);
                } else {
                    embankment(level, clip, x, z, u, v);
                }
                for (int dy = 0; dy <= DOME_R_INT + 2; dy++) {
                    BlockState state = volumeState(u, dy, v);
                    if (state != null) {
                        set(level, clip, x, floorY + 1 + dy, z, state);
                    }
                }
                pathColumn(level, clip, x, z, u, v);
            }
        }
        if (clip.isInside(barrel)) {
            if (level.getBlockEntity(barrel) instanceof BarrelBlockEntity entity) {
                entity.setLootTable(BARREL_LOOT, random.nextLong());
            }
        }
        for (int[] spot : VILLAGERS) {
            BlockPos pos = cell(spot[0], 0, spot[1]);
            if (clip.isInside(pos)) {
                CivilizationMobs.handle("villager:survivor", pos, level, random, Rotation.NONE);
            }
        }
        for (int[] spot : NEIGHBOURS) {
            BlockPos pos = cell(spot[0], 0, spot[1]);
            if (clip.isInside(pos)) {
                CivilizationMobs.handle("villager:vanilla", pos, level, random, Rotation.NONE);
            }
        }
        prime(level, clip);
    }

    /**
     * Starts the machines: a Star Shard in the harvester, some oxygen and energy in the collector. The distributor needs nothing: it drinks
     * from the collector next to it and is powered by the harvester within a second of the chunk being loaded.
     */
    private void prime(WorldGenLevel level, BoundingBox clip) {
        if (clip.isInside(harvester) && level.getBlockEntity(harvester) instanceof StellarHarvesterBlockEntity entity) {
            entity.insert(new ItemStack(OxygenRegistry.STELLAR_SHARD.get()));
        }
        if (clip.isInside(collector) && level.getBlockEntity(collector) instanceof OxygenCollectorBlockEntity entity) {
            entity.prime(600, 300);
        }
    }

    private static void set(WorldGenLevel level, BoundingBox clip, int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        if (clip.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }

    private static boolean replaceable(BlockState state) {
        return state.isAir() || state.canBeReplaced() || !state.getFluidState().isEmpty();
    }

    /** Fills from {@code top} down while the cell is air, a plant or a fluid: the colony never hangs over a hole. */
    private void foundation(WorldGenLevel level, BoundingBox clip, int x, int top, int z, BlockState fill) {
        int bottom = Math.max(level.getMinBuildHeight(), top - FOUNDATION_DEPTH);
        for (int y = top; y >= bottom; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!clip.isInside(pos) || !replaceable(level.getBlockState(pos))) {
                return;
            }
            level.setBlock(pos, fill, 2);
        }
    }

    /** Where the ground is lower than the floor, a bank one block lower for each block away from the floor, up to four blocks. */
    private void embankment(WorldGenLevel level, BoundingBox clip, int x, int z, int u, int v) {
        double d = Math.hypot(u, v);
        if (d > FLOOR_R + BANK || Math.abs(u) <= 3 && v >= LOCK_INNER - 1) {
            return;
        }
        int top = floorY - (int) Math.ceil(d - FLOOR_R);
        BlockPos pos = new BlockPos(x, top, z);
        if (clip.isInside(pos) && replaceable(level.getBlockState(pos))) {
            level.setBlock(pos, regolith, 2);
            foundation(level, clip, x, top - 1, z, regolithStone);
        }
    }

    /** The path from the pad: 3 wide, following the ground (profile computed when the colony was found), the ground above cleared. */
    private void pathColumn(WorldGenLevel level, BoundingBox clip, int x, int z, int u, int v) {
        int index = v - PAD_LAST - 1;
        if (Math.abs(u) > 1 || index < 0 || index >= path.length) {
            return;
        }
        int y = path[index];
        set(level, clip, x, y, z, regolithStone);
        foundation(level, clip, x, y - 1, z, regolithStone);
        for (int up = 1; up <= 4; up++) {
            set(level, clip, x, y + up, z, air);
        }
    }
}
