package fr.galacticscience.gscore.archive;

import java.util.ArrayList;
import java.util.List;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The room of a ruin of the Architects, drawn in code. Everything is a pure function of the origin, the rotation and the world
 * seed, so a chunk border never changes the result and the same ruin always has the same order and the same cracks.
 *
 * <p>Local frame (before rotation), x east, z south, y up, the origin is the first air block above the middle of the floor:
 * a 17 x 17 room (inside 15 x 15, walls at |x| = 8 or |z| = 8, 5 high, roof on top), the entrance in the south wall, a ramp
 * going out to the south, four pillars, four glyphs in the east and west walls, a lectern with the clue at (0, 0, 4), the
 * core stone in the floor at (0, -1, 0) and, against the north wall, a sealed vault (x -3 to 3, z -8 to -3) holding the chest
 * and the terminal. The room is dug three blocks into the ground: the origin sits 3 blocks under the surface.
 */
public final class RuinLayout {
    public static final int HALF = 8;
    public static final int RAMP = 10;
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "chests/architect_ruin"));

    /** Local positions of the four glyph blocks. */
    private static final int[][] GLYPH_SLOTS = {{-8, 1, -3}, {-8, 1, 3}, {8, 1, -3}, {8, 1, 3}};
    private static final int[][] PILLARS = {{-6, -6}, {-6, 6}, {6, -6}, {6, 6}};
    private static final int[][] LANTERNS = {{-4, 3}, {4, 3}, {-4, -1}, {4, -1}};

    /** What a ruin contains, in world positions: for tests and for the commands. */
    public record Plan(BlockPos core, int[] order, List<BlockPos> glyphs, List<BlockPos> door, BlockPos chest, BlockPos terminal, BlockPos lectern) {
    }

    public static BoundingBox boundsOf(BlockPos origin, Rotation rotation) {
        BlockPos a = rotate(origin, rotation, -HALF - 1, -14, -HALF - 1);
        BlockPos b = rotate(origin, rotation, HALF + 1, 9, HALF + RAMP + 1);
        return BoundingBox.fromCorners(a, b);
    }

    private static BlockPos rotate(BlockPos origin, Rotation rotation, int lx, int ly, int lz) {
        int x;
        int z;
        switch (rotation) {
            case NONE -> {
                x = lx;
                z = lz;
            }
            case CLOCKWISE_90 -> {
                x = -lz;
                z = lx;
            }
            case CLOCKWISE_180 -> {
                x = -lx;
                z = -lz;
            }
            default -> {
                x = lz;
                z = -lx;
            }
        }
        return origin.offset(x, ly, z);
    }

    /** The plan of a ruin, without touching the world. */
    public static Plan plan(BlockPos origin, Rotation rotation, long worldSeed) {
        long seed = seedOf(origin, worldSeed);
        RandomSource random = RandomSource.create(seed);
        int[] order = shuffled(random);
        int[] slots = shuffled(random);
        List<BlockPos> glyphs = new ArrayList<>();
        for (int i = 0; i < GLYPH_SLOTS.length; i++) {
            int[] slot = GLYPH_SLOTS[i];
            glyphs.add(rotate(origin, rotation, slot[0], slot[1], slot[2]));
        }
        List<BlockPos> door = List.of(rotate(origin, rotation, 0, 0, -3), rotate(origin, rotation, 0, 1, -3));
        return new Plan(rotate(origin, rotation, 0, -1, 0), order, glyphs, door, rotate(origin, rotation, -1, 0, -7),
                rotate(origin, rotation, 1, 0, -7), rotate(origin, rotation, 0, 0, 4));
    }

    /** The symbol on each glyph slot (same random sequence as {@link #plan}). */
    private static int[] slotSymbols(BlockPos origin, long worldSeed) {
        RandomSource random = RandomSource.create(seedOf(origin, worldSeed));
        shuffled(random);
        return shuffled(random);
    }

    private static long seedOf(BlockPos origin, long worldSeed) {
        return worldSeed ^ (origin.asLong() * 0x9E3779B97F4A7C15L);
    }

    private static int[] shuffled(RandomSource random) {
        int[] values = {0, 1, 2, 3};
        for (int i = values.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int swap = values[i];
            values[i] = values[j];
            values[j] = swap;
        }
        return values;
    }

    /** Writes the part of the ruin that lies inside {@code clip}. */
    public static void build(WorldGenLevel level, BlockPos origin, Rotation rotation, BoundingBox clip) {
        new Builder(level, origin, rotation, clip).run();
    }

    private static final class Builder {
        private final WorldGenLevel level;
        private final BlockPos origin;
        private final Rotation rotation;
        private final BoundingBox clip;
        private final long seed;
        private final BlockState stone = ModBlocks.SILENT_STONE.get().defaultBlockState();
        private final BlockState engraved = ModBlocks.SILENT_GLYPH.get().defaultBlockState();
        private final BlockState air = Blocks.AIR.defaultBlockState();

        Builder(WorldGenLevel level, BlockPos origin, Rotation rotation, BoundingBox clip) {
            this.level = level;
            this.origin = origin;
            this.rotation = rotation;
            this.clip = clip;
            this.seed = seedOf(origin, level.getSeed());
        }

        private BlockPos at(int lx, int ly, int lz) {
            return rotate(origin, rotation, lx, ly, lz);
        }

        private boolean set(int lx, int ly, int lz, BlockState state) {
            BlockPos pos = at(lx, ly, lz);
            if (!clip.isInside(pos)) {
                return false;
            }
            level.setBlock(pos, state.rotate(rotation), 2);
            return true;
        }

        private BlockState get(int lx, int ly, int lz) {
            BlockPos pos = at(lx, ly, lz);
            return clip.isInside(pos) ? level.getBlockState(pos) : air;
        }

        /** Deterministic value in [0, 1) for a local position and a purpose. */
        private double unit(int lx, int ly, int lz, int salt) {
            long z = seed + (long) lx * 341873128712L + (long) ly * 132897987541L + (long) lz * 42317861L + salt * 0x9E3779B97F4A7C15L;
            z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
            z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
            z ^= z >>> 31;
            return (z >>> 11) * 0x1.0p-53;
        }

        void run() {
            Plan plan = plan(origin, rotation, level.getSeed());
            int[] symbols = slotSymbols(origin, level.getSeed());
            floorAndFoundation();
            hollow();
            walls();
            pillars();
            entranceAndRamp();
            vault();
            fixtures();
            // the core, the glyphs and the lectern come last so that nothing above overwrites them
            set(0, -1, 0, ModBlocks.ARCHIVE_CORE.get().defaultBlockState());
            for (int i = 0; i < GLYPH_SLOTS.length; i++) {
                int[] slot = GLYPH_SLOTS[i];
                set(slot[0], slot[1], slot[2], ModBlocks.ARCHIVE_GLYPH.get().defaultBlockState()
                        .setValue(ArchiveGlyphBlock.SYMBOL, symbols[i]));
            }
            blockEntities(plan);
        }

        private void floorAndFoundation() {
            for (int x = -HALF; x <= HALF; x++) {
                for (int z = -HALF; z <= HALF; z++) {
                    set(x, -1, z, stone);
                    for (int y = -2; y >= -13; y--) {
                        BlockState below = get(x, y, z);
                        if (!below.isAir() && below.getFluidState().isEmpty()) {
                            break;
                        }
                        set(x, y, z, ModBlocks.REGOLITH_STONE.get().defaultBlockState());
                    }
                }
            }
        }

        /** Digs the inside of the room out of the ground. */
        private void hollow() {
            for (int x = -HALF + 1; x <= HALF - 1; x++) {
                for (int z = -HALF + 1; z <= HALF - 1; z++) {
                    for (int y = 0; y <= 4; y++) {
                        set(x, y, z, air);
                    }
                }
            }
        }

        private void walls() {
            for (int x = -HALF; x <= HALF; x++) {
                for (int z = -HALF; z <= HALF; z++) {
                    boolean ring = Math.abs(x) == HALF || Math.abs(z) == HALF;
                    boolean vaultZone = Math.abs(x) <= 3 && z <= -3;
                    boolean outerBand = Math.abs(x) >= 5 || Math.abs(z) >= 5;
                    if (ring) {
                        for (int y = 0; y <= 4; y++) {
                            // the top of the walls has fallen in places, never the lower half
                            if (y >= 3 && !vaultZone && unit(x, y, z, 1) < 0.2 * (y - 2)) {
                                continue;
                            }
                            boolean band = y == 2 && ((Math.abs(x) == HALF ? z : x) & 1) == 0;
                            set(x, y, z, band ? engraved : stone);
                        }
                    }
                    // roof, with holes where it has caved in; the vault and the middle keep theirs
                    if (!(outerBand && !vaultZone && unit(x, 5, z, 2) < 0.22)) {
                        set(x, 5, z, stone);
                    }
                }
            }
        }

        private void pillars() {
            for (int[] pillar : PILLARS) {
                for (int y = 0; y <= 4; y++) {
                    set(pillar[0], y, pillar[1], y == 2 ? engraved : stone);
                }
            }
        }

        private void entranceAndRamp() {
            for (int x = -1; x <= 1; x++) {
                for (int y = 0; y <= 2; y++) {
                    set(x, y, HALF, air);
                }
            }
            for (int y = 0; y <= 3; y++) {
                set(-2, y, HALF, engraved);
                set(2, y, HALF, engraved);
            }
            BlockState paving = ModBlocks.COBBLED_REGOLITH_STONE.get().defaultBlockState();
            for (int d = 1; d <= RAMP; d++) {
                int z = HALF + d;
                int floorY = Math.min(d - 2, 2);
                for (int x = -1; x <= 1; x++) {
                    for (int y = floorY + 1; y <= floorY + 4; y++) {
                        if (!get(x, y, z).isAir()) {
                            set(x, y, z, air);
                        }
                    }
                    set(x, floorY, z, paving);
                    if (get(x, floorY - 1, z).isAir()) {
                        set(x, floorY - 1, z, ModBlocks.REGOLITH_STONE.get().defaultBlockState());
                    }
                }
            }
        }

        private void vault() {
            for (int x = -3; x <= 3; x++) {
                for (int y = 0; y <= 3; y++) {
                    set(x, y, -3, stone);
                }
                for (int z = -7; z <= -3; z++) {
                    set(x, 4, z, stone);
                }
            }
            for (int z = -7; z <= -4; z++) {
                for (int y = 0; y <= 3; y++) {
                    set(-3, y, z, stone);
                    set(3, y, z, stone);
                }
            }
            for (int x = -2; x <= 2; x++) {
                for (int z = -7; z <= -4; z++) {
                    for (int y = 0; y <= 3; y++) {
                        set(x, y, z, air);
                    }
                }
            }
            set(0, 0, -3, engraved);
            set(0, 1, -3, engraved);
            BlockState sea = Blocks.SEA_LANTERN.defaultBlockState();
            set(-2, 3, -5, sea);
            set(2, 3, -5, sea);
            set(-1, 0, -7, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
            set(1, 0, -7, ModBlocks.ARCHIVE_TERMINAL.get().defaultBlockState().setValue(ArchiveTerminalBlock.FACING, Direction.SOUTH));
        }

        private void fixtures() {
            BlockState lantern = Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            for (int[] spot : LANTERNS) {
                set(spot[0], 4, spot[1], lantern);
            }
            set(0, 0, 4, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH)
                    .setValue(LecternBlock.HAS_BOOK, true));
            // dust that blew in through the entrance
            for (int x = -7; x <= 7; x++) {
                for (int z = 2; z <= 7; z++) {
                    if (unit(x, 0, z, 3) < 0.1 && get(x, 0, z).isAir() && !(x == 0 && z == 4)) {
                        set(x, 0, z, ModBlocks.REGOLITH.get().defaultBlockState());
                    }
                }
            }
        }

        private void blockEntities(Plan plan) {
            if (clip.isInside(plan.core()) && level.getBlockEntity(plan.core()) instanceof ArchiveCoreBlockEntity core) {
                core.configure(plan.order(), plan.glyphs(), plan.door());
            }
            for (BlockPos glyph : plan.glyphs()) {
                if (clip.isInside(glyph) && level.getBlockEntity(glyph) instanceof ArchiveGlyphBlock.Entity entity) {
                    entity.setCore(plan.core());
                }
            }
            if (clip.isInside(plan.chest())) {
                RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(seed), plan.chest(), LOOT);
            }
            if (clip.isInside(plan.lectern()) && level.getBlockEntity(plan.lectern()) instanceof LecternBlockEntity lectern) {
                lectern.setBook(clue(plan.order()));
            }
        }
    }

    /** The signed book on the lectern. The pages are translation keys: each client reads them in its own language. */
    public static ItemStack clue(int[] order) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> pages = List.of(
                Filterable.passThrough(Component.translatable("book.gscore.ruin.intro")),
                Filterable.passThrough(Component.translatable("book.gscore.ruin.order", symbol(order[0]), symbol(order[1]),
                        symbol(order[2]), symbol(order[3]))));
        book.set(DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent(Filterable.passThrough("Archives"), "Echo", 0, pages, true));
        return book;
    }

    private static Component symbol(int index) {
        return Component.translatable("glyph.gscore.symbol." + index);
    }

    private RuinLayout() {
    }
}
