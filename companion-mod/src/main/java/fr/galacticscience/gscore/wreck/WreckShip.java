package fr.galacticscience.gscore.wreck;

import java.util.HashSet;
import java.util.Set;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/**
 * The inside of the Meridian as an exploration ship on two decks (the "B" layout chosen by Nicolas): closed rooms behind partitions and
 * MalisisDoors, a deck plate between the decks that follows the pitch and the roll of each piece, a stair from the lower deck to the upper
 * one, real chairs (Macaw's Furniture, crimson and warped: Nether wood does not burn) and the equipment of each room.
 *
 * <p>Everything is laid out in the frame of each piece: {@code z} cells along the ship and {@code x} cells sideways (cell centre at
 * {@code z + 0.5}, {@code x + 0.5}), the numbers of the layout drawn by {@code tools/ship/maq_layouts.py}. The lower deck stands on the
 * floor columns of {@link WreckSection#floorY}; the deck plate is the plane 0.5 over the axis; the upper deck stands one block over it.
 * A room is all or nothing: when too little of its floor exists (a piece sunk in a hill) it is left empty, with no door and no partition.
 * The aisle (the two cells on each side of the axis, {@link WreckInterior#AISLE}) only ever gets things you step over.
 */
final class WreckShip {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Height of the deck plate over the axis, in the frame of the piece. */
    private static final double DECK_RU = 0.5;
    private static final double STEP = 0.3;

    private final WreckInterior in;
    private final WreckBuilder b;
    private final WreckPlan plan;
    private final Set<Long> noDeck = new HashSet<>();
    private final Set<Long> deckCells = new HashSet<>();
    private int rooms;
    private int emptyRooms;
    private int chairs;
    private int doors;
    private int machines;
    private int beds;
    private int stairCount;

    WreckShip(WreckInterior interior, WreckBuilder builder) {
        this.in = interior;
        this.b = builder;
        this.plan = builder.plan;
    }

    int chairs() {
        return chairs;
    }

    // ------------------------------------------------------------------ blocks

    @Nullable
    private static Block block(String namespace, String path) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path)).orElse(null);
    }

    @Nullable
    private static BlockState state(String namespace, String path, String... properties) {
        Block block = block(namespace, path);
        if (block == null) {
            return null;
        }
        BlockState state = block.defaultBlockState();
        for (int i = 0; i + 1 < properties.length; i += 2) {
            state = WreckBuilder.with(state, properties[i], properties[i + 1]);
        }
        return state;
    }

    private static BlockState vanilla(Block block) {
        return block.defaultBlockState();
    }

    private final BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
    private final BlockState lightGray = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private final BlockState gray = Blocks.GRAY_CONCRETE.defaultBlockState();
    private final BlockState black = Blocks.BLACK_CONCRETE.defaultBlockState();
    private final BlockState orange = Blocks.ORANGE_CONCRETE.defaultBlockState();
    private final BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
    private final BlockState bars = Blocks.IRON_BARS.defaultBlockState();

    // ------------------------------------------------------------------ cells of the frame

    private static double t(int z) {
        return z + 0.5;
    }

    private static double rs(int x) {
        return x + 0.5;
    }

    /** The spot of the lower deck at the cell (z, x). */
    @Nullable
    private WreckInterior.Spot lo(WreckSection s, double t, double rs) {
        return in.spot(s, t, rs);
    }

    /** The spot of the upper deck: one block over the deck plate that stands at this place, or null where there is no plate or no head room. */
    @Nullable
    private WreckInterior.Spot up(WreckSection s, double t, double rs) {
        Vec3 p = s.at(t, rs, DECK_RU);
        int x = Mth.floor(p.x);
        int y = Mth.floor(p.y);
        int z = Mth.floor(p.z);
        if (!deckCells.contains(BlockPos.asLong(x, y, z))) {
            return null;
        }
        int head = 0;
        while (head < 6 && plan.get(x, y + 1 + head, z).isAir()) {
            head++;
        }
        return head >= 2 ? new WreckInterior.Spot(x, y + 1, z, head) : null;
    }

    @Nullable
    private WreckInterior.Spot at(WreckSection s, boolean upper, double t, double rs) {
        return upper ? up(s, t, rs) : lo(s, t, rs);
    }

    @Nullable
    private WreckInterior.Spot cell(WreckSection s, boolean upper, int z, int x) {
        return at(s, upper, t(z), rs(x));
    }

    /** True when most of the floor of the room exists: a room is built whole or not at all. */
    private boolean fits(String name, WreckSection s, boolean upper, int z0, int z1, int x0, int x1) {
        int good = 0;
        int total = 0;
        int noPlate = 0;
        int lowHead = 0;
        for (double t = t(z0); t <= t(z1) + 0.5; t += 0.7) {
            for (double r = rs(x0) - 0.4; r <= rs(x1) + 0.4; r += 0.7) {
                total++;
                if (at(s, upper, t, r) != null) {
                    good++;
                } else if (upper) {
                    Vec3 p = s.at(t, r, DECK_RU);
                    if (!deckCells.contains(BlockPos.asLong(Mth.floor(p.x), Mth.floor(p.y), Mth.floor(p.z)))) {
                        noPlate++;
                    } else {
                        lowHead++;
                    }
                }
            }
        }
        boolean ok = total > 0 && good >= 0.6 * total && good >= 3;
        if (ok) {
            rooms++;
        } else {
            emptyRooms++;
            LOGGER.info("Meridian room '{}' left empty: floor over {} of {} samples (no plate {}, low head {})", name, good, total, noPlate, lowHead);
        }
        return ok;
    }

    // ------------------------------------------------------------------ structure

    private void slab(int x, int y, int z, double h) {
        if (!plan.get(x, y, z).isAir()) {
            return;
        }
        plan.put(x, y, z, h < 0.7 ? WreckBuilder.adAstraBlock("iron_plateblock") != null ? WreckBuilder.adAstraBlock("iron_plateblock").defaultBlockState() : gray : gray);
        deckCells.add(BlockPos.asLong(x, y, z));
    }

    /** The deck plate between the decks over a stretch of the piece (where the lower floor exists), except over the stair. */
    private void deck(WreckSection s, double t0, double t1, double rs0, double rs1) {
        for (double t = t0; t <= t1; t += STEP) {
            for (double r = rs0; r <= rs1; r += STEP) {
                Vec3 p = s.at(t, r, DECK_RU);
                int x = Mth.floor(p.x);
                int y = Mth.floor(p.y);
                int z = Mth.floor(p.z);
                if (noDeck.contains(WreckSection.column(x, z)) || deckCells.contains(BlockPos.asLong(x, y, z)) || lo(s, t, r) == null) {
                    continue;
                }
                slab(x, y, z, b.hash(x, y, z, 81));
                // a lamp in the plate now and then: lit or dead, hanging over the lower deck
                double h = b.hash(x, y, z, 82);
                if (h < 0.05 && Math.abs(r) > 1.0) {
                    plan.put(x, y, z, h < 0.012 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.REDSTONE_LAMP.defaultBlockState());
                }
            }
        }
    }

    /**
     * A stair from the lower deck to the upper one, five to six steps going towards the nose from the cell (z, x), and the columns of
     * the deck plate over its upper steps left empty. The number of steps follows the plate of this piece (it can sit a block higher or
     * lower with the roll).
     */
    private void stairs(WreckSection s, int z, int x) {
        // the cell asked for first, then its neighbours: the real hull is rolled and the first step needs a walkable cell behind it
        int[][] tries = {{0, 0}, {0, 1}, {0, -1}, {-1, 0}, {1, 0}, {0, 2}, {0, -2}, {-1, 1}, {-1, -1}};
        String why = "";
        for (int[] o : tries) {
            why = tryStairs(s, z + o[0], x + o[1]);
            if (why == null) {
                return;
            }
        }
        LOGGER.info("Meridian stair near cell ({}, {}) not placed: {}", z, x, why);
    }

    /** Places the stair at the cell, or returns why it cannot go there. */
    @Nullable
    private String tryStairs(WreckSection s, int z, int x) {
        WreckInterior.Spot start = lo(s, t(z), rs(x));
        BlockState step = state("ad_astra", "iron_plating_stairs");
        if (start == null || step == null) {
            return start == null ? "no floor there" : "no stair block";
        }
        Direction d = WreckInterior.along(s);
        // the player must be able to walk onto the first step: a free cell on the same level behind it
        WreckInterior.Spot behind = lo(s, t(z) - 1.0, rs(x));
        if (behind == null || behind.y() != start.y() || !in.free(behind.x(), behind.y(), behind.z())) {
            return "nothing to walk in from behind the first step";
        }
        Vec3 exit = s.at(t(z) + 5.5, rs(x), DECK_RU);
        int deckY = Mth.floor(exit.y);
        int steps = Mth.clamp(deckY + 1 - start.y(), 4, 6);
        for (int i = 0; i < steps; i++) {
            int cx = start.x() + d.getStepX() * i;
            int cz = start.z() + d.getStepZ() * i;
            for (int k = 1; k <= 2; k++) {
                if (!plan.get(cx, start.y() + i + k, cz).isAir() && i > 0) {
                    return "step " + i + " blocked by " + plan.get(cx, start.y() + i + k, cz);
                }
            }
        }
        for (int i = 0; i < steps; i++) {
            int cx = start.x() + d.getStepX() * i;
            int cz = start.z() + d.getStepZ() * i;
            plan.put(cx, start.y() + i, cz, step.setValue(StairBlock.FACING, d));
            if (i >= 1) {
                noDeck.add(WreckSection.column(cx, cz));
            }
        }
        stairCount++;
        return null;
    }

    /**
     * A partition across the piece at {@code z}, from cell x0 to x1, {@code height} blocks high, on the lower or the upper deck. The
     * columns of the cells in {@code gaps} are doorways (a MalisisDoors door, left open, under a dark lintel).
     */
    private void wallZ(WreckSection s, boolean upper, int z, int x0, int x1, int height, int[] gaps, @Nullable String door, double torn) {
        Direction facing = WreckInterior.along(s);
        Set<Long> done = new HashSet<>();
        for (double r = rs(x0) - 0.5; r <= rs(x1) + 0.5; r += STEP) {
            WreckInterior.Spot spot = at(s, upper, t(z), r);
            if (spot == null || !done.add(WreckSection.column(spot.x(), spot.z()))) {
                continue;
            }
            column(spot, height, isGap(gaps, r), door, facing, torn, r);
        }
    }

    /** A partition along the piece at the cell {@code x}, between the cells z0 and z1. */
    private void wallX(WreckSection s, boolean upper, int x, int z0, int z1, int height, int[] gaps, @Nullable String door, double torn) {
        Direction facing = WreckInterior.along(s).getClockWise();
        Set<Long> done = new HashSet<>();
        for (double t = t(z0) - 0.5; t <= t(z1) + 0.5; t += STEP) {
            WreckInterior.Spot spot = at(s, upper, t, rs(x));
            if (spot == null || !done.add(WreckSection.column(spot.x(), spot.z()))) {
                continue;
            }
            column(spot, height, isGap(gaps, t), door, facing, torn, t);
        }
    }

    private static boolean isGap(int[] gaps, double position) {
        for (int g : gaps) {
            if (position >= g && position <= g + 1.0) {
                return true;
            }
        }
        return false;
    }

    private void column(WreckInterior.Spot spot, int height, boolean gap, @Nullable String door, Direction facing, double torn, double salt) {
        int top = Math.min(height, spot.head());
        if (gap) {
            BlockState lower = door == null ? null : state("malisisdoorsreborn", door, "facing", facing.getName(), "half", "lower", "hinge", "left", "open", "true");
            BlockState upper = door == null ? null : state("malisisdoorsreborn", door, "facing", facing.getName(), "half", "upper", "hinge", "left", "open", "true");
            if (lower != null && upper != null && in.put(spot, 0, lower)) {
                in.put(spot, 1, upper);
                doors++;
            }
            for (int dy = 3; dy < top; dy++) {
                in.put(spot, dy, black);
            }
            return;
        }
        for (int dy = 0; dy < top; dy++) {
            double h = b.hash(spot.x(), spot.y() + dy, spot.z(), 83);
            if (h < torn || dy >= top - 1 && h < 0.3 * (1 + torn)) {
                continue;
            }
            in.put(spot, dy, dy == 0 && h > 0.35 ? orange : h < 0.2 ? lightGray : white);
        }
    }

    // ------------------------------------------------------------------ furniture

    private void chair(WreckInterior.Spot spot, Direction looks, String kind) {
        BlockState chair = state("mcwfurnitures", kind, "facing", looks.getName());
        if (chair == null) {
            chair = Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, looks.getOpposite());
        }
        if (in.put(spot, 0, chair)) {
            chairs++;
        }
    }

    private void chairAt(WreckSection s, boolean upper, int z, int x, Direction looks, String kind) {
        WreckInterior.Spot spot = cell(s, upper, z, x);
        if (spot != null) {
            chair(spot, looks, kind);
        }
    }

    private void tableAt(WreckSection s, boolean upper, int z, int x, String kind) {
        WreckInterior.Spot spot = cell(s, upper, z, x);
        if (spot != null) {
            BlockState table = state("mcwfurnitures", kind);
            in.put(spot, 0, table != null ? table : Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        }
    }

    private void putAt(WreckSection s, boolean upper, int z, int x, int dy, @Nullable BlockState state) {
        WreckInterior.Spot spot = cell(s, upper, z, x);
        if (spot != null) {
            in.put(spot, dy, state);
        }
    }

    /** Puts a block on the floor at the cell, moving towards the axis when the hull is narrower there (the stern tube). */
    private boolean floorPut(WreckSection s, boolean upper, int z, int x, int dy, @Nullable BlockState state) {
        for (int step = 0; step < 4; step++) {
            WreckInterior.Spot spot = cell(s, upper, z, x + (x < 0 ? step : -step));
            if (spot != null && in.put(spot, dy, state)) {
                return true;
            }
        }
        return false;
    }

    private void bedAt(WreckSection s, boolean upper, int z, int x, Direction head, net.minecraft.world.level.block.Block bed) {
        WreckInterior.Spot h = cell(s, upper, z, x);
        if (h == null) {
            return;
        }
        int fx = h.x() - head.getStepX();
        int fz = h.z() - head.getStepZ();
        if (!in.free(h.x(), h.y(), h.z()) || !in.free(fx, h.y(), fz) || !in.free(h.x(), h.y() + 1, h.z())) {
            return;
        }
        // the foot must stand on the same deck level
        if (!upper) {
            Integer floor = s.floorY.get(WreckSection.column(fx, fz));
            if (floor == null || floor + 1 != h.y()) {
                return;
            }
        } else if (!deckCells.contains(BlockPos.asLong(fx, h.y() - 1, fz))) {
            return;
        }
        BlockState state = bed.defaultBlockState().setValue(BedBlock.FACING, head);
        plan.put(h.x(), h.y(), h.z(), state.setValue(BedBlock.PART, BedPart.HEAD));
        plan.put(fx, h.y(), fz, state.setValue(BedBlock.PART, BedPart.FOOT));
        beds++;
    }

    private BlockState slabBottom(Block block) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }

    private void bench(WreckSection s, boolean upper, int x, int z0, int z1, BlockState... tops) {
        for (int z = z0; z <= z1; z++) {
            WreckInterior.Spot spot = cell(s, upper, z, x);
            if (spot != null && in.put(spot, 0, Blocks.SMOOTH_STONE.defaultBlockState())) {
                in.put(spot, 1, tops[(z - z0) % tops.length]);
            }
        }
    }

    private void barrel(WreckSection s, boolean upper, int z, int x, @Nullable net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> loot) {
        WreckInterior.Spot spot = cell(s, upper, z, x);
        if (spot == null || !in.free(spot.x(), spot.y(), spot.z())) {
            return;
        }
        if (loot != null) {
            b.placeBarrel(spot.pos(), loot);
        } else {
            in.put(spot, 0, Blocks.BARREL.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ the forward piece

    void forward(WreckSection s) {
        Direction nose = WreckInterior.along(s);
        Direction side = nose.getClockWise();
        stairs(s, 16, 1);
        deck(s, t(15) + 0.5, t(29) + 0.5, -4.9, 4.9);
        // ---- lower deck
        wallZ(s, false, 15, -5, 4, 4, new int[] {-1, 0}, "iron_sliding_door", 0.03);
        if (fits("Laboratoire", s, false, 16, 21, -5, 4)) {
            wallZ(s, false, 22, -5, 4, 4, new int[] {-1, 0}, "iron_sliding_door", 0.05);
            bench(s, false, -4, 16, 21, Blocks.BREWING_STAND.defaultBlockState(), Blocks.CAULDRON.defaultBlockState(), Blocks.GLASS.defaultBlockState(),
                    slabBottom(Blocks.SMOOTH_STONE_SLAB), black, Blocks.CAULDRON.defaultBlockState());
            for (int z = 16; z <= 21; z++) {
                putAt(s, false, z, -5, 2, z % 2 == 1 ? Blocks.CYAN_STAINED_GLASS.defaultBlockState() : black);
            }
            putAt(s, false, 18, 2, 0, Blocks.GRINDSTONE.defaultBlockState());
            putAt(s, false, 19, 2, 0, Blocks.BLAST_FURNACE.defaultBlockState());
            putAt(s, false, 20, 2, 0, Blocks.LOOM.defaultBlockState());
            putAt(s, false, 21, 2, 0, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
            tableAt(s, false, 18, 0, "warped_table");
            chairAt(s, false, 17, 0, side.getOpposite(), "warped_stool_chair");
            chairAt(s, false, 19, 0, nose.getOpposite(), "warped_stool_chair");
            chairAt(s, false, 21, -3, nose.getOpposite(), "warped_stool_chair");
            chairAt(s, false, 19, -3, side, "warped_stool_chair");
            WreckInterior.Spot lab = cell(s, false, 17, 2);
            if (lab != null && in.free(lab.x(), lab.y(), lab.z())) {
                b.placeBarrel(lab.pos(), WreckBuilder.LAB);
            }
        }
        if (fits("Pont de commandement", s, false, 23, 28, -3, 2)) {
            chairAt(s, false, 26, -1, nose, "crimson_modern_chair");
            chairAt(s, false, 26, 0, nose, "crimson_modern_chair");
            chairAt(s, false, 24, -1, nose, "crimson_modern_chair");
            chairAt(s, false, 25, -3, nose, "warped_modern_chair");
            chairAt(s, false, 25, 2, nose, "warped_modern_chair");
            for (int x = -3; x <= 2; x++) {
                WreckInterior.Spot spot = cell(s, false, 28, x);
                if (spot != null && in.put(spot, 0, black)) {
                    double h = b.hash(spot.x(), spot.y(), spot.z(), 67);
                    BlockState radio = state("ad_astra", "radio");
                    in.put(spot, 1, h < 0.45 ? Blocks.CYAN_STAINED_GLASS.defaultBlockState() : h < 0.6 && radio != null ? radio : h < 0.72 ? Blocks.SEA_LANTERN.defaultBlockState() : null);
                }
            }
            BlockState globe = state("ad_astra", "moon_globe");
            putAt(s, false, 27, 0, 0, globe != null ? globe : iron);
        }
        // ---- upper deck: gallery over the bay, corridor, rooms
        wallZ(s, true, 15, -5, 4, 2, new int[] {-1, 0}, null, 0.0);
        wallZ(s, true, 23, -5, 4, 3, new int[] {-1, 0}, "laboratory_door", 0.05);
        if (fits("Infirmerie", s, true, 16, 22, -5, -3)) {
            wallX(s, true, -2, 16, 22, 3, new int[] {19}, "white_security_door", 0.04);
            for (int z : new int[] {17, 20}) {
                bedAt(s, true, z + 1, -5, nose, Blocks.WHITE_BED);
                bedAt(s, true, z + 1, -4, nose, Blocks.WHITE_BED);
            }
            putAt(s, true, 22, -3, 0, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
            chairAt(s, true, 19, -4, nose, "warped_chair");
        }
        if (fits("Armurerie", s, true, 16, 22, 3, 4)) {
            wallX(s, true, 2, 16, 22, 3, new int[] {19}, "red_security_door", 0.0);
            for (int z : new int[] {17, 18, 20, 21}) {
                putAt(s, true, z, 4, 0, Blocks.DISPENSER.defaultBlockState().setValue(net.minecraft.world.level.block.DispenserBlock.FACING, side.getOpposite()));
            }
            putAt(s, true, 18, 3, 0, bars);
            putAt(s, true, 20, 3, 0, bars);
            putAt(s, true, 22, 3, 0, Blocks.TARGET.defaultBlockState());
            barrel(s, true, 21, 3, WreckBuilder.LOCKER);
        }
        // the nose cone narrows after t 27: the two nose rooms stay three cells deep
        if (fits("Quartiers de l'équipage", s, true, 24, 26, -4, -3)) {
            wallX(s, true, -2, 24, 26, 3, new int[] {26}, "laboratory_door", 0.04);
            bedAt(s, true, 25, -4, nose, Blocks.LIGHT_GRAY_BED);
            bedAt(s, true, 25, -3, nose, Blocks.LIGHT_GRAY_BED);
            barrel(s, true, 26, -4, null);
        }
        if (fits("Salle de communication et bureau du capitaine", s, true, 24, 26, 2, 3)) {
            wallX(s, true, 1, 24, 26, 3, new int[] {26}, "white_security_door", 0.03);
            putAt(s, true, 24, 2, 0, black);
            putAt(s, true, 24, 2, 1, Blocks.CYAN_STAINED_GLASS.defaultBlockState());
            BlockState desk = state("mcwfurnitures", "crimson_desk");
            putAt(s, true, 24, 3, 0, desk != null ? desk : black);
            chairAt(s, true, 25, 3, nose.getOpposite(), "crimson_chair");
            BlockState radio = state("ad_astra", "radio");
            putAt(s, true, 26, 3, 0, radio != null ? radio : black);
        }
    }

    // ------------------------------------------------------------------ the stern piece

    void stern(WreckSection s) {
        Direction nose = WreckInterior.along(s);
        Direction side = nose.getClockWise();
        stairs(s, 11, -2);
        deck(s, t(6), t(28) + 0.5, -4.9, 4.9);
        // ---- lower deck: reactor, workshop
        if (fits("Salle du réacteur", s, false, 6, 15, -4, 3)) {
            BlockState pillar = state("ad_astra", "glowing_iron_pillar");
            for (int x = -1; x <= 0; x++) {
                for (int z = 10; z <= 11; z++) {
                    WreckInterior.Spot spot = cell(s, false, z, x);
                    if (spot != null) {
                        for (int dy = 0; dy < 4; dy++) {
                            in.put(spot, dy, pillar != null && dy != 3 ? pillar : iron);
                        }
                    }
                }
            }
            BlockState coal = state("ad_astra", "coal_generator");
            BlockState compressor = state("ad_astra", "compressor");
            BlockState distributor = state("ad_astra", "oxygen_distributor");
            for (int z : new int[] {7, 13}) {
                machines += floorPut(s, false, z, -4, 0, coal != null ? coal : iron) ? 1 : 0;
                machines += floorPut(s, false, z, 3, 0, compressor != null ? compressor : iron) ? 1 : 0;
            }
            machines += floorPut(s, false, 10, -3, 0, distributor != null ? distributor : iron) ? 1 : 0;
            BlockState duct = state("ad_astra", "cable_duct");
            for (int z = 7; z <= 14; z++) {
                if (b.hash(z, 0, 0, 68) > 0.2) {
                    putAt(s, false, z, 2, 1, duct != null ? duct : bars);
                }
            }
            wallZ(s, false, 16, -5, 4, 4, new int[] {-1, 0}, "iron_sliding_door", 0.05);
        }
        if (fits("Atelier et hangar à rover", s, false, 17, 26, -4, 3)) {
            putAt(s, false, 18, -4, 0, Blocks.CRAFTING_TABLE.defaultBlockState());
            putAt(s, false, 19, -4, 0, Blocks.SMITHING_TABLE.defaultBlockState());
            putAt(s, false, 20, -4, 0, Blocks.ANVIL.defaultBlockState());
            putAt(s, false, 21, -4, 0, Blocks.GRINDSTONE.defaultBlockState());
            barrel(s, false, 22, -5, WreckBuilder.CARGO);
            barrel(s, false, 23, -5, null);
            // the rover: a body of gray concrete with a dark cab, two wheels (blast furnaces) a side
            for (int x = 1; x <= 3; x++) {
                for (int z = 18; z <= 21; z++) {
                    boolean body = z == 19 || z == 20;
                    putAt(s, false, z, x, 1, body ? gray : null);
                    putAt(s, false, z, x, 2, body && x < 3 ? black : null);
                }
            }
            for (int z : new int[] {18, 21}) {
                for (int x : new int[] {1, 3}) {
                    putAt(s, false, z, x, 0, Blocks.BLAST_FURNACE.defaultBlockState());
                }
            }
            chairAt(s, false, 20, 2, side, "warped_stool_chair");
        }
        // ---- upper deck: refectory, washrooms, store, airlock
        wallZ(s, true, 7, -5, 4, 3, new int[] {-1, 0}, "iron_sliding_door", 0.05);
        if (fits("Cuisine et réfectoire", s, true, 8, 16, -4, 3)) {
            bench(s, true, -5, 9, 12, Blocks.SMOKER.defaultBlockState(), Blocks.CAULDRON.defaultBlockState(), slabBottom(Blocks.SMOOTH_STONE_SLAB),
                    Blocks.BLAST_FURNACE.defaultBlockState());
            for (int z : new int[] {13, 14}) {
                tableAt(s, true, z, -4, "warped_table");
                tableAt(s, true, z, 3, "warped_table");
                chairAt(s, true, z, -5, side, "warped_chair");
                chairAt(s, true, z, -3, side.getOpposite(), "warped_chair");
                chairAt(s, true, z, 2, side, "warped_chair");
                chairAt(s, true, z, 4, side.getOpposite(), "warped_chair");
            }
            barrel(s, true, 10, 4, WreckBuilder.GALLEY);
        }
        wallZ(s, true, 17, -5, 4, 3, new int[] {-1, 0}, "laboratory_door", 0.06);
        if (fits("Sanitaires", s, true, 18, 21, -4, -3)) {
            wallX(s, true, -2, 18, 21, 3, new int[] {19}, "laboratory_door", 0.03);
            for (int z : new int[] {18, 20}) {
                putAt(s, true, z, -4, 0, Blocks.CAULDRON.defaultBlockState());
                putAt(s, true, z + 1, -4, 0, slabBottom(Blocks.SMOOTH_QUARTZ_SLAB));
            }
        }
        if (fits("Réserve", s, true, 18, 21, 2, 3)) {
            wallX(s, true, 1, 18, 21, 3, new int[] {19}, "white_security_door", 0.03);
            barrel(s, true, 18, 3, WreckBuilder.CARGO);
            barrel(s, true, 19, 3, null);
            BlockState wardrobe = state("mcwfurnitures", "crimson_wardrobe");
            putAt(s, true, 21, 3, 0, wardrobe != null ? wardrobe : Blocks.BARREL.defaultBlockState());
        }
        if (fits("Sas et casiers", s, true, 22, 27, -4, 3)) {
            for (int z = 23; z <= 25; z += 2) {
                BlockState lower = state("minecraft", "iron_door", "facing", side.getName(), "half", "lower", "hinge", "left", "open", "false");
                BlockState upper = state("minecraft", "iron_door", "facing", side.getName(), "half", "upper", "hinge", "left", "open", "false");
                WreckInterior.Spot spot = cell(s, true, z, -4);
                if (spot != null && lower != null && in.put(spot, 0, lower)) {
                    in.put(spot, 1, upper);
                }
                barrel(s, true, z, 3, null);
            }
            // the airlock door of the store, across the aisle
            BlockState lowerAir = state("malisisdoorsreborn", "airlock_door", "facing", nose.getName(), "half", "lower", "hinge", "left", "open", "true");
            BlockState upperAir = state("malisisdoorsreborn", "airlock_door", "facing", nose.getName(), "half", "upper", "hinge", "left", "open", "true");
            WreckInterior.Spot air = cell(s, true, 27, 0);
            if (air != null && lowerAir != null && upperAir != null && in.put(air, 0, lowerAir)) {
                in.put(air, 1, upperAir);
                doors++;
            }
        }
    }

    void log() {
        LOGGER.info("Meridian ship layout B: {} rooms, {} left empty, {} chairs, {} doors, {} machines, {} beds, {} stairs", rooms, emptyRooms, chairs, doors, machines,
                beds, stairCount);
    }
}
