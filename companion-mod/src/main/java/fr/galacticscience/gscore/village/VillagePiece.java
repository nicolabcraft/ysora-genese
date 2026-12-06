package fr.galacticscience.gscore.village;

import java.util.Map;
import java.util.TreeMap;

import org.jetbrains.annotations.Nullable;

import earth.terrarium.adastra.api.systems.OxygenApi;
import fr.galacticscience.gscore.civilization.CivilizationMobs;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModStructures;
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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.AABB;

/**
 * One village (see {@link VillageStructure}): a seed, a position and a few heights read from the ground when it was found; the plan is a
 * pure function of those, rebuilt (and cached) wherever it is needed, so every chunk draws its own part and the result does not depend on
 * the order. The air belongs to the structure ({@link #hasAir}, read by {@code OxygenRules}); the villagers are placed once, by the chunk
 * that holds their cell.
 */
public class VillagePiece extends StructurePiece {
    public static final int CAVERN = 0;
    public static final int DOME = 1;
    public static final int GALLERY = 2;
    private static final int FOUNDATION_DEPTH = 26;
    private static final int PATH_MAX = 16;
    /** The chest of rations of the village, one per village (see {@link VillageParts#stash}). */
    private static final ResourceKey<LootTable> STASH_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath("gscore", "chests/civilization/village_stash"));

    private final int kind;
    private final int ox;
    private final int oz;
    private final long seed;
    private final int surfY;
    private final int minGround;
    private final int topY;
    private final int[] path;
    private final int pathX;
    private final int pathZ;
    private final int pathDir;
    private final VillagePlan plan;
    /** Test aid: cells closed by {@link #seal} (all chunks), shown by the probe. */
    private final java.util.concurrent.atomic.AtomicInteger sealed = new java.util.concurrent.atomic.AtomicInteger();

    private static final Map<String, VillagePlan> CACHE = new java.util.LinkedHashMap<>(8, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, VillagePlan> eldest) {
            return size() > 6;
        }
    };

    static VillagePlan planOf(int kind, long seed, int surfY, int minGround, int topY) {
        String key = kind + ":" + seed + ":" + surfY + ":" + minGround + ":" + topY;
        synchronized (CACHE) {
            VillagePlan cached = CACHE.get(key);
            if (cached != null) {
                return cached;
            }
        }
        VillagePlan built = switch (kind) {
            case CAVERN -> CavernVillage.build(seed, minGround, topY, minGround);
            case DOME -> DomeVillage.build(seed, surfY);
            default -> GalleryVillage.build(seed, surfY, minGround);
        };
        synchronized (CACHE) {
            CACHE.put(key, built);
        }
        return built;
    }

    public VillagePiece(int kind, int ox, int oz, long seed, int surfY, int minGround, int topY, int[] path, int pathX, int pathZ, int pathDir) {
        this(kind, ox, oz, seed, surfY, minGround, topY, path, pathX, pathZ, pathDir, planOf(kind, seed, surfY, minGround, topY));
    }

    private VillagePiece(int kind, int ox, int oz, long seed, int surfY, int minGround, int topY, int[] path, int pathX, int pathZ, int pathDir,
                         VillagePlan plan) {
        super(ModStructures.VILLAGE_PIECE.get(), 0, boxOf(plan, ox, oz, path, pathX, pathZ, pathDir));
        this.kind = kind;
        this.ox = ox;
        this.oz = oz;
        this.seed = seed;
        this.surfY = surfY;
        this.minGround = minGround;
        this.topY = topY;
        this.path = path;
        this.pathX = pathX;
        this.pathZ = pathZ;
        this.pathDir = pathDir;
        this.plan = plan;
    }

    public VillagePiece(CompoundTag tag) {
        this(tag.getInt("Kind"), tag.getInt("OX"), tag.getInt("OZ"), tag.getLong("Seed"), tag.getInt("SurfY"), tag.getInt("MinGround"),
                tag.getInt("TopY"), tag.getIntArray("Path"), tag.getInt("PathX"), tag.getInt("PathZ"), tag.getInt("PathDir"));
    }

    private static BoundingBox boxOf(VillagePlan plan, int ox, int oz, int[] path, int pathX, int pathZ, int pathDir) {
        BoundingBox box = plan.box(ox, oz);
        box = new BoundingBox(box.minX() - 1, box.minY() - FOUNDATION_DEPTH - 1, box.minZ() - 1, box.maxX() + 1, box.maxY() + 6, box.maxZ() + 1);
        if (path.length > 0) {
            Direction d = VillagePlan.HORIZONTAL[pathDir];
            int ex = ox + pathX + d.getStepX() * path.length;
            int ez = oz + pathZ + d.getStepZ() * path.length;
            int lo = Integer.MAX_VALUE;
            int hi = Integer.MIN_VALUE;
            for (int y : path) {
                lo = Math.min(lo, y);
                hi = Math.max(hi, y);
            }
            box.encapsulate(new BlockPos(ex - 2, lo - FOUNDATION_DEPTH, ez - 2));
            box.encapsulate(new BlockPos(ex + 2, hi + 6, ez + 2));
        }
        return box;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("Kind", kind);
        tag.putInt("OX", ox);
        tag.putInt("OZ", oz);
        tag.putLong("Seed", seed);
        tag.putInt("SurfY", surfY);
        tag.putInt("MinGround", minGround);
        tag.putInt("TopY", topY);
        tag.putIntArray("Path", path);
        tag.putInt("PathX", pathX);
        tag.putInt("PathZ", pathZ);
        tag.putInt("PathDir", pathDir);
    }

    public int kind() {
        return kind;
    }

    /** True where the village holds air: its caverns, domes, stairs, locks and galleries. Never the rock or the open ground. */
    public boolean hasAir(BlockPos pos) {
        return plan.hasAir(pos.getX() - ox, pos.getY(), pos.getZ() - oz);
    }

    // ------------------------------------------------------------------ drawing

    private static boolean replaceable(BlockState state) {
        return state.isAir() || state.canBeReplaced() || !state.getFluidState().isEmpty();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox clip,
                            ChunkPos chunkPos, BlockPos pivot) {
        BlockState rock = ModBlocks.REGOLITH_STONE.get().defaultBlockState();
        // columns first (floors that must not hang), then the soft cells, then everything that is always drawn
        for (int[] c : plan.columns) {
            int x = ox + c[0];
            int z = oz + c[1];
            if (x < clip.minX() || x > clip.maxX() || z < clip.minZ() || z > clip.maxZ()) {
                continue;
            }
            int bottom = Math.max(level.getMinBuildHeight(), c[2] - FOUNDATION_DEPTH);
            for (int y = c[2]; y >= bottom; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!replaceable(level.getBlockState(pos))) {
                    break;
                }
                level.setBlock(pos, rock, 2);
            }
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Map.Entry<Long, BlockState> e : plan.softCells().entrySet()) {
            pos.set(ox + VillagePlan.keyX(e.getKey()), VillagePlan.keyY(e.getKey()), oz + VillagePlan.keyZ(e.getKey()));
            if (clip.isInside(pos) && replaceable(level.getBlockState(pos))) {
                level.setBlock(pos, e.getValue(), 2);
            }
        }
        for (Map.Entry<Long, BlockState> e : plan.hardCells().entrySet()) {
            pos.set(ox + VillagePlan.keyX(e.getKey()), VillagePlan.keyY(e.getKey()), oz + VillagePlan.keyZ(e.getKey()));
            if (clip.isInside(pos)) {
                level.setBlock(pos, e.getValue(), 2);
            }
        }
        seal(level, clip);
        if (path.length > 0) {
            drawPath(level, clip);
        }
        if (plan.stash != null) {
            // the chest was drawn with the hard cells of its own chunk: fill it from the seed, once, by that chunk only
            BlockPos chest = new BlockPos(ox + plan.stash[0], plan.stash[1], oz + plan.stash[2]);
            if (clip.isInside(chest)) {
                RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(seed ^ 0x5a17c0deL), chest, STASH_LOOT);
            }
        }
        for (VillagePlan.Spot spot : plan.spots) {
            BlockPos at = new BlockPos(ox + spot.x(), spot.y(), oz + spot.z());
            if (clip.isInside(at)) {
                CivilizationMobs.handle(spot.marker(), at, level, random, Rotation.NONE);
            }
        }
    }

    /**
     * Closes what the drawing left open: every cell beside the open space of the village (see {@link VillagePlan#isOpen}) that the plan
     * does not decide and that is not a full block (air, fluid, plants, carpets of moss), or that would fall into the open cell (regolith, sand, gravel), becomes rock. Where a cave of the planet ran into the dug volume (a wall of the
     * cavern, a room or a gallery was never drawn there, or the cave opened after the lining), the villagers would walk out of the air and
     * suffocate. Cells are taken chunk by chunk like everything else: each chunk closes the cells it holds, whoever holds the open cell
     * beside them.
     */
    private void seal(WorldGenLevel level, BoundingBox clip) {
        int[] e = plan.extent();
        int minX = Math.max(ox + e[0] - 1, clip.minX());
        int maxX = Math.min(ox + e[3] + 1, clip.maxX());
        int minZ = Math.max(oz + e[2] - 1, clip.minZ());
        int maxZ = Math.min(oz + e[5] + 1, clip.maxZ());
        int minY = Math.max(e[1] - 1, clip.minY());
        int maxY = Math.min(e[4] + 1, clip.maxY());
        if (minX > maxX || minZ > maxZ || minY > maxY) {
            return;
        }
        BlockState rock = ModBlocks.REGOLITH_STONE.get().defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    pos.set(x, y, z);
                    BlockState here = level.getBlockState(pos);
                    int rx = x - ox;
                    int rz = z - oz;
                    // a block that falls (the regolith of the surface, sand, gravel) over an open cell of the village would fall into it and
                    // open the roof it held: it is lined too
                    boolean falls = here.getBlock() instanceof net.minecraft.world.level.block.FallingBlock && plan.isOpen(rx, y - 1, rz);
                    // a full block stays; air, fluids and what a villager can walk through or stand in (plants, carpet of moss, vines, slabs) do not
                    if (!falls && !replaceable(here) && here.isCollisionShapeFullBlock(level, pos)) {
                        continue;
                    }
                    if (plan.isHard(rx, y, rz) || plan.isOpen(rx, y, rz)) {
                        continue;
                    }
                    if (plan.isOpen(rx + 1, y, rz) || plan.isOpen(rx - 1, y, rz) || plan.isOpen(rx, y + 1, rz) || plan.isOpen(rx, y - 1, rz)
                            || plan.isOpen(rx, y, rz + 1) || plan.isOpen(rx, y, rz - 1)) {
                        level.setBlock(pos, rock, 2);
                        sealed.incrementAndGet();
                    }
                }
            }
        }
    }

    /** The path from the outer door of the airlock: 3 wide, following the ground (profile read when the village was found). */
    private void drawPath(WorldGenLevel level, BoundingBox clip) {
        Direction d = VillagePlan.HORIZONTAL[pathDir];
        Direction across = VillagePlan.right(d);
        BlockState stone = ModBlocks.REGOLITH_STONE.get().defaultBlockState();
        for (int i = 0; i < path.length; i++) {
            for (int u = -1; u <= 1; u++) {
                int x = ox + pathX + d.getStepX() * i + across.getStepX() * u;
                int z = oz + pathZ + d.getStepZ() * i + across.getStepZ() * u;
                BlockPos pos = new BlockPos(x, path[i], z);
                if (!clip.isInside(pos)) {
                    continue;
                }
                level.setBlock(pos, stone, 2);
                for (int y = path[i] - 1; y >= Math.max(level.getMinBuildHeight(), path[i] - FOUNDATION_DEPTH); y--) {
                    BlockPos below = new BlockPos(x, y, z);
                    if (!replaceable(level.getBlockState(below))) {
                        break;
                    }
                    level.setBlock(below, stone, 2);
                }
                for (int up = 1; up <= 4; up++) {
                    level.setBlock(new BlockPos(x, path[i] + up, z), VillagePlan.AIR, 2);
                }
            }
        }
    }

    // ------------------------------------------------------------------ test

    /**
     * One line for {@code /gscore village probe}: the kind, the seed, what the plan holds, the villagers in the box, and the air at a villager,
     * at the surface above and well outside. Also writes a top view of the living level to {@code gs-village-<x>-<z>.txt} in the run directory.
     */
    public String describe(ServerLevel level) {
        BoundingBox box = getBoundingBox();
        java.util.List<Villager> people = level.getEntitiesOfClass(Villager.class,
                new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1));
        Map<String, Integer> jobs = new TreeMap<>();
        int alive = 0;
        for (Villager v : people) {
            jobs.merge(BuiltInRegistries.VILLAGER_PROFESSION.getKey(v.getVillagerData().getProfession()).getPath(), 1, Integer::sum);
            if (v.isAlive()) {
                alive++;
            }
        }
        String air = "none";
        if (!plan.spots.isEmpty()) {
            VillagePlan.Spot s = plan.spots.get(0);
            BlockPos inside = new BlockPos(ox + s.x(), s.y(), oz + s.z());
            BlockPos above = new BlockPos(ox + s.x(), box.maxY() + 8, oz + s.z());
            BlockPos outside = new BlockPos(box.minX() - 6, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, box.minX() - 6, oz + s.z()) + 1, oz + s.z());
            air = "inside " + OxygenApi.API.hasOxygen(level, inside) + " above " + OxygenApi.API.hasOxygen(level, above) + " outside " + OxygenApi.API.hasOxygen(level, outside);
        }
        String stash = "none";
        if (plan.stash != null) {
            BlockPos chest = new BlockPos(ox + plan.stash[0], plan.stash[1], oz + plan.stash[2]);
            if (level.getBlockEntity(chest) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity entity) {
                int items = 0;
                for (int i = 0; i < entity.getContainerSize(); i++) {
                    items += entity.getItem(i).getCount();
                }
                stash = chest.toShortString() + " " + level.getBlockState(chest).getValue(net.minecraft.world.level.block.ChestBlock.FACING) + " table "
                        + (entity.getLootTable() == null ? "opened/empty" : entity.getLootTable().location()) + " items " + items
                        + " sample " + sample(level, chest);
            } else {
                stash = chest.toShortString() + " no chest entity (" + level.getBlockState(chest).getBlock() + ")";
            }
        }
        String line = "[GS-VILLAGE] " + plan.kind + " seed " + seed + " origin " + ox + " " + oz + " surfY " + surfY + " | houses " + plan.houses + " fields " + plan.fields
                + " spots " + plan.spots.size() + " | villagers " + people.size() + " alive " + alive + " " + jobs + " | air " + air + " | stash " + stash + " | sealed " + sealed.get() + " | leak " + leak(level) + " | " + plan.notes;
        dump(level, box);
        return line;
    }

    /**
     * Test aid: floods the cells a creature could stand in (no collision) from every spot of villagers, and counts the cells reached that the
     * plan does not hold as air, or that lie outside its box: the way out of the air. {@code 0} is a closed village. Gives the first few.
     */
    private String leak(ServerLevel level) {
        int[] e = plan.extent();
        int minX = ox + e[0] - 2;
        int maxX = ox + e[3] + 2;
        int minZ = oz + e[2] - 2;
        int maxZ = oz + e[5] + 2;
        int minY = e[1] - 2;
        int maxY = e[4] + 2;
        java.util.Set<Long> seen = new java.util.HashSet<>();
        java.util.Map<Long, Long> from = new java.util.HashMap<>();
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        for (VillagePlan.Spot spot : plan.spots) {
            BlockPos at = new BlockPos(ox + spot.x(), spot.y(), oz + spot.z());
            if (seen.add(at.asLong())) {
                queue.add(at);
            }
        }
        int outside = 0;
        int zoneExits = 0;
        int reached = 0;
        int[] lo = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] hi = {Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        StringBuilder first = new StringBuilder();
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        while (!queue.isEmpty() && reached < 600000) {
            BlockPos at = queue.poll();
            reached++;
            if (!plan.hasAir(at.getX() - ox, at.getY(), at.getZ() - oz) && !plan.isHard(at.getX() - ox, at.getY(), at.getZ() - oz)) {
                outside++;
                lo[0] = Math.min(lo[0], at.getX());
                lo[1] = Math.min(lo[1], at.getY());
                lo[2] = Math.min(lo[2], at.getZ());
                hi[0] = Math.max(hi[0], at.getX());
                hi[1] = Math.max(hi[1], at.getY());
                hi[2] = Math.max(hi[2], at.getZ());
                if (outside <= 3) {
                    Long before = from.get(at.asLong());
                    first.append(first.length() == 0 ? " at " : " ").append(at.toShortString())
                            .append(before == null ? "" : " via " + BlockPos.of(before).toShortString());
                }
            }
            for (Direction d : Direction.values()) {
                next.setWithOffset(at, d);
                BlockState state = level.getBlockState(next);
                if (!state.getCollisionShape(level, next).isEmpty()) {
                    continue;
                }
                if (next.getX() < minX || next.getX() > maxX || next.getZ() < minZ || next.getZ() > maxZ || next.getY() < minY || next.getY() > maxY) {
                    outside++;
                    zoneExits++;
                    if (outside <= 3) {
                        first.append(first.length() == 0 ? " at " : " ").append(next.toShortString());
                    }
                    continue;
                }
                if (seen.add(next.asLong())) {
                    from.put(next.asLong(), at.asLong());
                    queue.add(next.immutable());
                }
            }
        }
        return outside + "/" + reached + " exits " + zoneExits + (outside == 0 ? "" : " in " + lo[0] + "," + lo[1] + "," + lo[2] + ".." + hi[0] + "," + hi[1] + "," + hi[2]) + first;
    }

    /** What the table would give now (a draw that changes nothing), for the test line. */
    private String sample(ServerLevel level, BlockPos chest) {
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(chest))
                .create(LootContextParamSets.CHEST);
        StringBuilder out = new StringBuilder();
        for (net.minecraft.world.item.ItemStack stack : level.getServer().reloadableRegistries().getLootTable(STASH_LOOT).getRandomItems(params, seed)) {
            out.append(out.length() == 0 ? "" : ",").append(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()).append('x').append(stack.getCount());
        }
        return "[" + out + "]";
    }

    private void dump(ServerLevel level, BoundingBox box) {
        try {
            int y = plan.floorRef + 2;
            Map<String, Character> legend = new TreeMap<>();
            StringBuilder out = new StringBuilder();
            String letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int x = box.minX(); x <= box.maxX(); x++) {
                    BlockState s = level.getBlockState(new BlockPos(x, y, z));
                    if (s.isAir()) {
                        // open cell: what lies on the floor (path, crops, water, grass), or a crop above it
                        BlockState low = level.getBlockState(new BlockPos(x, y - 1, z));
                        BlockState floor = low.isAir() ? level.getBlockState(new BlockPos(x, y - 2, z)) : low;
                        if (floor.isAir()) {
                            out.append(' ');
                            continue;
                        }
                        s = floor;
                    }
                    String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
                    Character c = legend.get(id);
                    if (c == null) {
                        c = letters.charAt(Math.min(letters.length() - 1, legend.size()));
                        legend.put(id, c);
                    }
                    out.append(c);
                }
                out.append('\n');
            }
            StringBuilder head = new StringBuilder("# kind " + plan.kind + " seed " + seed + " y " + y + " box " + box.minX() + " " + box.minZ() + " " + box.maxX() + " " + box.maxZ() + "\n");
            legend.forEach((id, c) -> head.append("# ").append(c).append(' ').append(id).append('\n'));
            java.nio.file.Files.writeString(java.nio.file.Path.of("gs-village-" + ox + "_" + oz + ".txt"), head + out.toString());
            java.nio.file.Files.writeString(java.nio.file.Path.of("gs-zones-" + ox + "_" + oz + ".txt"), plan.zones);
        } catch (java.io.IOException | RuntimeException e) {
            // test aid only
        }
    }

    @Nullable
    VillagePlan plan() {
        return plan;
    }
}
