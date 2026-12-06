package fr.galacticscience.gscore.village;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.worldgen.StructureBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

/** The pieces the three kinds of village share: palettes, houses and their furniture, fields, fountains, stairs, airlocks, domes. */
public final class VillageParts {
    private VillageParts() {
    }

    // ------------------------------------------------------------------ palettes

    /** A coherent set of materials for the houses of one village. */
    public record Style(BlockState wall, BlockState trim, BlockState base, BlockState roof, BlockState ridge, BlockState door, String roofName) {
    }

    private static BlockState roof(String name, Block fallback) {
        return VillagePlan.block("mcwroofs:" + name + "_roof", fallback);
    }

    private static BlockState ridge(String name, Block fallback) {
        return VillagePlan.block("mcwroofs:" + name + "_top_roof", fallback);
    }

    private static Style style(Block wall, Block trim, Block base, String roofName, Block roofFallback, String door, Block doorFallback) {
        return new Style(wall.defaultBlockState(), trim.defaultBlockState(), base.defaultBlockState(), roof(roofName, roofFallback),
                ridge(roofName, Blocks.SMOOTH_STONE_SLAB), VillagePlan.block(door, doorFallback), roofName);
    }

    public static Style stoneStyle(Random random) {
        Block cobble = ModBlocks.COBBLED_REGOLITH_STONE.get();
        return switch (random.nextInt(5)) {
            case 0 -> style(Blocks.SMOOTH_STONE, Blocks.DARK_OAK_LOG, cobble, "dark_oak", Blocks.DARK_OAK_STAIRS, "mcwdoors:dark_oak_cottage_door", Blocks.DARK_OAK_DOOR);
            case 1 -> style(Blocks.STONE_BRICKS, Blocks.SPRUCE_LOG, cobble, "spruce", Blocks.SPRUCE_STAIRS, "mcwdoors:spruce_four_panel_door", Blocks.SPRUCE_DOOR);
            case 2 -> style(Blocks.POLISHED_ANDESITE, Blocks.DARK_OAK_LOG, cobble, "brown_concrete", Blocks.STONE_BRICK_STAIRS, "mcwdoors:dark_oak_cottage_door", Blocks.DARK_OAK_DOOR);
            case 3 -> style(Blocks.WHITE_TERRACOTTA, Blocks.SPRUCE_LOG, cobble, "dark_oak", Blocks.DARK_OAK_STAIRS, "mcwdoors:spruce_four_panel_door", Blocks.SPRUCE_DOOR);
            default -> style(Blocks.LIGHT_GRAY_CONCRETE, Blocks.STRIPPED_SPRUCE_LOG, cobble, "red_concrete", Blocks.BRICK_STAIRS, "mcwdoors:dark_oak_cottage_door", Blocks.DARK_OAK_DOOR);
        };
    }

    public static Style hullStyle(Random random) {
        Block cobble = Blocks.SMOOTH_STONE;
        return switch (random.nextInt(4)) {
            case 0 -> style(Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE, cobble, "orange_concrete", Blocks.ORANGE_CONCRETE, "mcwdoors:metal_door", Blocks.IRON_DOOR);
            case 1 -> style(Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, cobble, "white_concrete", Blocks.WHITE_CONCRETE, "mcwdoors:metal_windowed_door", Blocks.IRON_DOOR);
            case 2 -> style(Blocks.SMOOTH_STONE, Blocks.ORANGE_CONCRETE, cobble, "red_concrete", Blocks.BRICK_STAIRS, "mcwdoors:metal_door", Blocks.IRON_DOOR);
            default -> style(Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE, cobble, "orange_concrete", Blocks.ORANGE_CONCRETE, "mcwdoors:metal_reinforced_door", Blocks.IRON_DOOR);
        };
    }

    private static final String[] PATHS = {"mcwpaths:andesite_flagstone", "mcwpaths:cobbled_deepslate_square_paving", "mcwpaths:andesite_crystal_floor",
            "mcwpaths:andesite_running_bond"};

    public static BlockState path(Random random) {
        return VillagePlan.block(PATHS[random.nextInt(PATHS.length)], Blocks.STONE_BRICKS);
    }

    public static BlockState plazaPath(Random random) {
        return VillagePlan.block(PATHS[random.nextInt(PATHS.length)], Blocks.SMOOTH_STONE);
    }

    private static BlockState window(Direction wall) {
        return VillagePlan.facing(VillagePlan.block("mcwwindows:metal_window", Blocks.GLASS_PANE), wall);
    }

    public static BlockState lamp(String face) {
        Block lampBlock = StructureBlocks.adAstra("small_orange_industrial_lamp");
        if (lampBlock == null) {
            return Blocks.SEA_LANTERN.defaultBlockState();
        }
        return VillagePlan.with(VillagePlan.with(lampBlock.defaultBlockState(), "face", face), "facing", "north");
    }

    public static BlockState glowBlock() {
        return VillagePlan.block("simplylight:illuminant_orange_block_on", Blocks.SEA_LANTERN);
    }

    public static BlockState hullPlating() {
        return VillagePlan.block("gscore:hull_plating", Blocks.WHITE_CONCRETE);
    }

    // ------------------------------------------------------------------ houses

    /** A built house: footprint, door cell, door side and the height of the ridge above the floor block. */
    public record House(int x0, int z0, int w, int d, int floorY, Direction doorSide, int doorX, int doorZ, int height) {
        public int x1() {
            return x0 + w - 1;
        }

        public int z1() {
            return z0 + d - 1;
        }
    }

    /** Height above the floor block of the roof of a house whose roof ridge crosses {@code across} cells: its walls plus the slope. */
    public static int roofHeight(int across, boolean flat) {
        return flat ? 6 : 4 + (across + 1) / 2;
    }

    /**
     * A one-storey house, gable or flat roof, with windows and a door. The footprint is x0..x0+w-1, z0..z0+d-1 on the floor block at
     * {@code floorY}; w and d are odd. {@code ridgeAlongX}: the ridge runs along x (slopes to north and south).
     */
    public static House house(VillagePlan plan, Random random, int x0, int z0, int w, int d, int floorY, Direction doorSide, Style st,
                              boolean ridgeAlongX, boolean flat, boolean porch, boolean chimney) {
        int x1 = x0 + w - 1;
        int z1 = z0 + d - 1;
        int top = floorY + 4;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                plan.set(x, floorY, z, st.base);
                for (int k = 1; k <= 4; k++) {
                    int y = floorY + k;
                    if (!edge) {
                        plan.clear(x, y, z);
                    } else if (corner || k == 4) {
                        plan.set(x, y, z, st.trim);
                    } else {
                        plan.set(x, y, z, st.wall);
                    }
                }
            }
        }
        // the door, in the middle of its wall
        int dx = doorSide == Direction.EAST ? x1 : doorSide == Direction.WEST ? x0 : (x0 + x1) / 2;
        int dz = doorSide == Direction.SOUTH ? z1 : doorSide == Direction.NORTH ? z0 : (z0 + z1) / 2;
        door(plan, dx, floorY + 1, dz, st.door, doorSide);
        // windows every second cell, a few left out, never beside the door
        for (Direction side : VillagePlan.HORIZONTAL) {
            boolean alongX = side == Direction.NORTH || side == Direction.SOUTH;
            int fixed = side == Direction.NORTH ? z0 : side == Direction.SOUTH ? z1 : side == Direction.EAST ? x1 : x0;
            int from = (alongX ? x0 : z0) + 2;
            int to = (alongX ? x1 : z1) - 2;
            for (int t = from; t <= to; t += 2) {
                int wx = alongX ? t : fixed;
                int wz = alongX ? fixed : t;
                if (Math.abs(wx - dx) + Math.abs(wz - dz) <= 1 || random.nextInt(5) == 0) {
                    continue;
                }
                plan.set(wx, floorY + 2, wz, window(side));
            }
        }
        if (flat) {
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                for (int z = z0 - 1; z <= z1 + 1; z++) {
                    boolean rim = x == x0 - 1 || x == x1 + 1 || z == z0 - 1 || z == z1 + 1;
                    plan.set(x, top + 1, z, rim ? Blocks.SMOOTH_STONE_SLAB.defaultBlockState() : st.trim);
                }
            }
            plan.set(x0 + 1, top + 2, z0 + 1, VillagePlan.block("mcwlights:classic_street_lamp", Blocks.LANTERN));
        } else {
            gable(plan, x0, z0, x1, z1, top, st, ridgeAlongX);
        }
        if (porch) {
            Direction out = doorSide;
            int px = dx + out.getStepX();
            int pz = dz + out.getStepZ();
            Direction side = VillagePlan.right(out);
            for (int s : new int[] {-1, 1}) {
                int qx = px + side.getStepX() * s;
                int qz = pz + side.getStepZ() * s;
                plan.set(qx, floorY + 1, qz, Blocks.DARK_OAK_FENCE.defaultBlockState());
                plan.set(qx, floorY + 2, qz, Blocks.DARK_OAK_FENCE.defaultBlockState());
                plan.set(qx, floorY + 3, qz, Blocks.DARK_OAK_SLAB.defaultBlockState());
            }
            plan.set(px, floorY + 3, pz, Blocks.DARK_OAK_SLAB.defaultBlockState());
            plan.set(px, floorY + 4 - 1, pz, Blocks.DARK_OAK_SLAB.defaultBlockState());
        }
        if (chimney && !flat) {
            int cx = ridgeAlongX ? x1 - 1 : (x0 + x1) / 2;
            int cz = ridgeAlongX ? (z0 + z1) / 2 : z1 - 1;
            int ridgeY = top + (((ridgeAlongX ? d : w) + 1) / 2);
            for (int y = top + 1; y <= ridgeY + 2; y++) {
                plan.set(cx, y, cz, Blocks.STONE_BRICKS.defaultBlockState());
            }
            plan.set(cx, ridgeY + 3, cz, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        }
        plan.houses++;
        return new House(x0, z0, w, d, floorY, doorSide, dx, dz, roofHeight(ridgeAlongX ? d : w, flat));
    }

    private static void gable(VillagePlan plan, int x0, int z0, int x1, int z1, int top, Style st, boolean ridgeAlongX) {
        int across = ridgeAlongX ? z1 - z0 + 1 : x1 - x0 + 1;
        int n = across + 2;
        int mid = (n - 1) / 2;
        for (int rr = 0; rr < n; rr++) {
            int lvl = Math.min(rr, n - 1 - rr);
            int y = top + lvl;
            for (int along = (ridgeAlongX ? x0 : z0) - 1; along <= (ridgeAlongX ? x1 : z1) + 1; along++) {
                int x = ridgeAlongX ? along : x0 - 1 + rr;
                int z = ridgeAlongX ? z0 - 1 + rr : along;
                if (rr == mid) {
                    plan.set(x, y, z, st.ridge);
                } else {
                    Direction up = ridgeAlongX ? (rr < mid ? Direction.SOUTH : Direction.NORTH) : (rr < mid ? Direction.EAST : Direction.WEST);
                    plan.set(x, y, z, VillagePlan.facing(st.roof, up));
                }
            }
            if (rr >= 1 && rr <= across) {
                for (int yy = top + 1; yy < top + lvl; yy++) {
                    if (ridgeAlongX) {
                        plan.set(x0, yy, z0 - 1 + rr, st.wall);
                        plan.set(x1, yy, z0 - 1 + rr, st.wall);
                    } else {
                        plan.set(x0 - 1 + rr, yy, z0, st.wall);
                        plan.set(x0 - 1 + rr, yy, z1, st.wall);
                    }
                }
            }
        }
    }

    public static void door(VillagePlan plan, int x, int y, int z, BlockState door, Direction facing) {
        BlockState lower = VillagePlan.with(VillagePlan.facing(door, facing), "half", "lower");
        BlockState upper = VillagePlan.with(VillagePlan.facing(door, facing), "half", "upper");
        plan.set(x, y, z, lower);
        plan.set(x, y + 1, z, upper);
    }

    // ------------------------------------------------------------------ furniture

    private static final Block[] JOBS = {Blocks.COMPOSTER, Blocks.LECTERN, Blocks.SMITHING_TABLE, Blocks.BLAST_FURNACE, Blocks.SMOKER,
            Blocks.STONECUTTER, Blocks.BARREL, Blocks.LOOM, Blocks.FLETCHING_TABLE, Blocks.CAULDRON, Blocks.BREWING_STAND, Blocks.GRINDSTONE,
            Blocks.CARTOGRAPHY_TABLE};

    public static BlockState jobBlock(Random random, Direction facing) {
        Block b = JOBS[random.nextInt(JOBS.length)];
        return VillagePlan.facing(b.defaultBlockState(), facing);
    }

    private static final String[] WOODS = {"spruce", "oak", "dark_oak"};

    private static BlockState furniture(String wood, String kind, Block fallback) {
        return VillagePlan.block("mcwfurnitures:" + wood + "_" + kind, fallback);
    }

    /**
     * Beds, a table with chairs, storage, a lamp and a work station inside a house; one villager. {@code job}: the house has a work
     * station and its villager takes the job; otherwise it is a survivor.
     */
    public static void furnish(VillagePlan plan, Random random, House h, boolean job) {
        plan.homes.add(h);
        String wood = WOODS[random.nextInt(WOODS.length)];
        int y = h.floorY + 1;
        List<int[]> wall = new ArrayList<>();       // x, z, dx, dz of the wall that cell touches
        for (int x = h.x0 + 1; x < h.x1(); x++) {
            for (int z = h.z0 + 1; z < h.z1(); z++) {
                if (Math.abs(x - h.doorX) + Math.abs(z - h.doorZ) <= 2) {
                    continue;
                }
                if (x == h.x0 + 1) {
                    wall.add(new int[] {x, z, -1, 0});
                }
                if (x == h.x1() - 1) {
                    wall.add(new int[] {x, z, 1, 0});
                }
                if (z == h.z0 + 1) {
                    wall.add(new int[] {x, z, 0, -1});
                }
                if (z == h.z1() - 1) {
                    wall.add(new int[] {x, z, 0, 1});
                }
            }
        }
        Collections.shuffle(wall, random);
        int beds = 1 + (h.w * h.d > 40 ? random.nextInt(2) : 0);
        int placed = 0;
        for (int[] c : wall) {
            if (placed >= beds) {
                break;
            }
            int fx = c[0] - c[2];
            int fz = c[1] - c[3];
            if (plan.get(c[0], y, c[1]) != null || plan.get(fx, y, fz) != null || Math.abs(fx - h.doorX) + Math.abs(fz - h.doorZ) <= 2) {
                continue;
            }
            if (fx <= h.x0 || fx >= h.x1() || fz <= h.z0 || fz >= h.z1()) {
                continue;
            }
            Direction towardsWall = c[2] == 1 ? Direction.EAST : c[2] == -1 ? Direction.WEST : c[3] == 1 ? Direction.SOUTH : Direction.NORTH;
            Block bed = random.nextBoolean() ? Blocks.ORANGE_BED : random.nextBoolean() ? Blocks.WHITE_BED : Blocks.LIGHT_GRAY_BED;
            plan.set(c[0], y, c[1], bed.defaultBlockState().setValue(BedBlock.FACING, towardsWall).setValue(BedBlock.PART, BedPart.HEAD));
            plan.set(fx, y, fz, bed.defaultBlockState().setValue(BedBlock.FACING, towardsWall).setValue(BedBlock.PART, BedPart.FOOT));
            placed++;
        }
        // the table in the middle, chairs on two sides
        int tx = (h.x0 + h.x1()) / 2 + random.nextInt(3) - 1;
        int tz = (h.z0 + h.z1()) / 2 + random.nextInt(3) - 1;
        if (plan.get(tx, y, tz) == null && Math.abs(tx - h.doorX) + Math.abs(tz - h.doorZ) > 2) {
            plan.set(tx, y, tz, furniture(wood, "table", Blocks.SPRUCE_FENCE));
            for (Direction around : VillagePlan.HORIZONTAL) {
                int cx = tx + around.getStepX();
                int cz = tz + around.getStepZ();
                if (random.nextInt(3) > 0 && plan.get(cx, y, cz) == null && cx > h.x0 && cx < h.x1() && cz > h.z0 && cz < h.z1()
                        && Math.abs(cx - h.doorX) + Math.abs(cz - h.doorZ) > 1) {
                    plan.set(cx, y, cz, VillagePlan.facing(furniture(wood, "chair", Blocks.SPRUCE_STAIRS), around.getOpposite()));
                }
            }
        }
        // storage and work along the walls
        String[] pieces = {"wardrobe", "bookshelf", "counter", "drawer", "kitchen_cabinet", "end_table"};
        int items = 2 + random.nextInt(3);
        for (int[] c : wall) {
            if (items <= 0) {
                break;
            }
            if (plan.get(c[0], y, c[1]) != null) {
                continue;
            }
            Direction facing = c[2] == 1 ? Direction.WEST : c[2] == -1 ? Direction.EAST : c[3] == 1 ? Direction.NORTH : Direction.SOUTH;
            int pick = random.nextInt(pieces.length + 3);
            BlockState state;
            if (job && items == 2) {
                state = jobBlock(random, facing);
            } else if (pick >= pieces.length) {
                state = switch (pick - pieces.length) {
                    case 0 -> Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP);
                    case 1 -> pottedPlant(random);
                    default -> lamp("floor");
                };
            } else {
                state = VillagePlan.facing(furniture(wood, pieces[pick], Blocks.BOOKSHELF), facing);
            }
            plan.set(c[0], y, c[1], state);
            items--;
        }
        if (job) {
            // the villager stands next to the work station it takes
            plan.spot(h.doorX - h.doorSide.getStepX(), y, h.doorZ - h.doorSide.getStepZ(), "villager:vanilla");
        } else {
            plan.spot(h.doorX - h.doorSide.getStepX(), y, h.doorZ - h.doorSide.getStepZ(), "villager:survivor");
        }
    }

    /**
     * The chest of rations: one per village, in the largest house (the first one built when sizes tie), against a wall, outside the
     * way from the door and not on a bed or a table. Falls back to the next largest house when the first has no free wall cell. Call it
     * last, so that it changes nothing of the plan drawn before.
     */
    public static void stash(VillagePlan plan, Random random) {
        List<House> homes = new ArrayList<>(plan.homes);
        homes.sort((a, b) -> Integer.compare(b.w() * b.d(), a.w() * a.d()));
        for (House h : homes) {
            int y = h.floorY() + 1;
            List<int[]> cells = new ArrayList<>();
            for (int x = h.x0() + 1; x < h.x1(); x++) {
                for (int z = h.z0() + 1; z < h.z1(); z++) {
                    // three cells from the door at least (the way in and the first chair), and a free cell above for the lid
                    if (Math.abs(x - h.doorX()) + Math.abs(z - h.doorZ()) <= 3 || plan.isSolid(x, y, z) || plan.isSolid(x, y + 1, z)) {
                        continue;
                    }
                    for (Direction wall : VillagePlan.HORIZONTAL) {
                        int wx = x + wall.getStepX();
                        int wz = z + wall.getStepZ();
                        boolean onWall = wx <= h.x0() || wx >= h.x1() || wz <= h.z0() || wz >= h.z1();
                        // a corner cell leaves both its free sides open; the cell in front must be free too, so nobody is walled in
                        int fx = x - wall.getStepX();
                        int fz = z - wall.getStepZ();
                        if (onWall && fx > h.x0() && fx < h.x1() && fz > h.z0() && fz < h.z1() && !plan.isSolid(fx, y, fz)) {
                            cells.add(new int[] {x, z, wall.ordinal()});
                            break;
                        }
                    }
                }
            }
            if (cells.isEmpty()) {
                continue;
            }
            int[] c = cells.get(random.nextInt(cells.size()));
            Direction wall = Direction.from3DDataValue(c[2]);
            plan.set(c[0], y, c[1], Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, wall.getOpposite()));
            plan.stash = new int[] {c[0], y, c[1]};
            return;
        }
    }

    public static BlockState pottedPlant(Random random) {
        Block[] pots = {Blocks.POTTED_FERN, Blocks.POTTED_CACTUS, Blocks.POTTED_AZALEA, Blocks.POTTED_BAMBOO, Blocks.POTTED_RED_MUSHROOM,
                Blocks.POTTED_OAK_SAPLING, Blocks.POTTED_DANDELION, Blocks.POTTED_BLUE_ORCHID};
        return pots[random.nextInt(pots.length)].defaultBlockState();
    }

    // ------------------------------------------------------------------ outside

    public static void lampPost(VillagePlan plan, int x, int y, int z) {
        plan.set(x, y + 1, z, Blocks.IRON_BARS.defaultBlockState());
        plan.set(x, y + 2, z, Blocks.IRON_BARS.defaultBlockState());
        plan.set(x, y + 3, z, lamp("floor"));
    }

    /** A small scene on a free cell: a table with chairs, barrels, a flower pot, a lamp post. */
    public static void decor(VillagePlan plan, Random random, int x, int y, int z) {
        switch (random.nextInt(6)) {
            case 0 -> {
                plan.set(x, y + 1, z, furniture("spruce", "table", Blocks.SPRUCE_FENCE));
                Direction d = VillagePlan.pick(random, List.of(VillagePlan.HORIZONTAL));
                if (plan.get(x + d.getStepX(), y + 1, z + d.getStepZ()) == null) {
                    plan.set(x + d.getStepX(), y + 1, z + d.getStepZ(), VillagePlan.facing(furniture("spruce", "chair", Blocks.SPRUCE_STAIRS), d.getOpposite()));
                }
            }
            case 1 -> {
                plan.set(x, y + 1, z, Blocks.BARREL.defaultBlockState());
                if (random.nextBoolean()) {
                    plan.set(x, y + 2, z, Blocks.BARREL.defaultBlockState());
                }
            }
            case 2 -> plan.set(x, y + 1, z, pottedPlant(random));
            case 3 -> lampPost(plan, x, y, z);
            case 4 -> {
                plan.set(x, y + 1, z, Blocks.HAY_BLOCK.defaultBlockState());
                plan.set(x, y + 2, z, Blocks.CARVED_PUMPKIN.defaultBlockState());
            }
            default -> {
                plan.set(x, y + 1, z, Blocks.COMPOSTER.defaultBlockState());
            }
        }
    }

    public static BlockState farmland() {
        return Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
    }

    /** Rows of crops on soil with a channel of water every third row (one source feeds the soil within four blocks). */
    public static void field(VillagePlan plan, Random random, int x0, int z0, int w, int d, int y, boolean rowsAlongX) {
        Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};
        int rows = rowsAlongX ? d : w;
        int len = rowsAlongX ? w : d;
        for (int r = 0; r < rows; r++) {
            boolean water = r % 3 == 1;
            Block crop = crops[random.nextInt(crops.length)];
            for (int t = 0; t < len; t++) {
                int x = rowsAlongX ? x0 + t : x0 + r;
                int z = rowsAlongX ? z0 + r : z0 + t;
                if (water) {
                    plan.set(x, y, z, Blocks.WATER.defaultBlockState());
                    plan.clear(x, y + 1, z);
                } else {
                    plan.set(x, y, z, farmland());
                    int age = 3 + (int) (VillagePlan.hash(x, 0, z, 7) * 5);
                    BlockState cs = crop.defaultBlockState();
                    if (crop == Blocks.BEETROOTS) {
                        cs = cs.setValue(net.minecraft.world.level.block.BeetrootBlock.AGE, Math.min(3, age / 2));
                    } else {
                        cs = cs.setValue(CropBlock.AGE, Math.min(7, age));
                    }
                    plan.set(x, y + 1, z, cs);
                }
            }
        }
        plan.fields++;
        if (random.nextBoolean()) {
            int sx = x0 + w / 2;
            int sz = z0 + d / 2;
            if (plan.get(sx, y + 1, sz) != null && !plan.get(sx, y, sz).is(Blocks.WATER)) {
                plan.set(sx, y + 1, sz, Blocks.OAK_FENCE.defaultBlockState());
                plan.set(sx, y + 2, sz, Blocks.HAY_BLOCK.defaultBlockState());
                plan.set(sx, y + 3, sz, Blocks.CARVED_PUMPKIN.defaultBlockState());
            }
        }
    }

    /** A basin of water with a stone-brick rim and a lamp on a post: radius 1 (3 x 3 of water inside a ring) or 2. */
    public static void fountain(VillagePlan plan, int cx, int cz, int y, int radius) {
        for (int x = cx - radius - 1; x <= cx + radius + 1; x++) {
            for (int z = cz - radius - 1; z <= cz + radius + 1; z++) {
                boolean rim = Math.abs(x - cx) == radius + 1 || Math.abs(z - cz) == radius + 1;
                if (rim) {
                    plan.set(x, y, z, Blocks.STONE_BRICKS.defaultBlockState());
                    plan.set(x, y + 1, z, Blocks.STONE_BRICK_SLAB.defaultBlockState());
                } else {
                    plan.set(x, y, z, Blocks.WATER.defaultBlockState());
                    plan.clear(x, y + 1, z);
                }
            }
        }
        plan.set(cx, y + 1, cz, Blocks.IRON_BARS.defaultBlockState());
        plan.set(cx, y + 2, cz, Blocks.IRON_BARS.defaultBlockState());
        plan.set(cx, y + 3, cz, lamp("floor"));
    }

    /** A small oak whose leaves never fall (a tree under glass or in a cave). */
    public static void tree(VillagePlan plan, int x, int y, int z, int height) {
        for (int dy = 1; dy <= height; dy++) {
            plan.set(x, y + dy, z, Blocks.OAK_LOG.defaultBlockState());
        }
        BlockState leaf = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dy = height - 1; dy <= height + 1; dy++) {
            int reach = dy == height + 1 ? 1 : 2;
            for (int du = -reach; du <= reach; du++) {
                for (int dv = -reach; dv <= reach; dv++) {
                    boolean corner = Math.abs(du) == reach && Math.abs(dv) == reach;
                    if ((corner && reach == 2) || (du == 0 && dv == 0 && dy <= height)) {
                        continue;
                    }
                    plan.set(x + du, y + dy, z + dv, leaf);
                }
            }
        }
    }

    // ------------------------------------------------------------------ stairs, airlocks, domes

    private static final int[][] RING = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};

    private static int ringIndex(Direction d) {
        return switch (d) {
            case NORTH -> 1;
            case EAST -> 3;
            case SOUTH -> 5;
            default -> 7;
        };
    }

    /**
     * A stair that spirals round a post in a 5 x 5 shaft lined in stone bricks. {@code topFloorY} is the floor block of the arrival
     * above, {@code bottomFloorY} the floor block of the cavern below. The last step is next to the middle of the wall {@code exit}.
     * Returns the number of steps. The shaft is cleared and air.
     */
    public static int spiral(VillagePlan plan, int cx, int cz, int topFloorY, int bottomFloorY, Direction exit, BlockState lining) {
        int steps = topFloorY - bottomFloorY - 1;
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                boolean ring5 = Math.abs(x - cx) == 2 || Math.abs(z - cz) == 2;
                for (int y = bottomFloorY + 1; y < topFloorY; y++) {
                    plan.set(x, y, z, ring5 ? lining : VillagePlan.AIR);
                }
            }
        }
        int rotate = Math.floorMod(ringIndex(exit) - (steps - 1) % 8, 8);
        BlockState stair = Blocks.STONE_BRICK_STAIRS.defaultBlockState();
        for (int i = 0; i < steps; i++) {
            int[] cell = RING[(i + rotate) % 8];
            int[] prev = i == 0 ? new int[] {cell[0], cell[1] - 1} : RING[(i + rotate - 1 + 8) % 8];
            Direction up = Direction.fromDelta(prev[0] - cell[0], 0, prev[1] - cell[1]);
            plan.set(cx + cell[0], topFloorY - 1 - i, cz + cell[1], VillagePlan.facing(stair, up == null ? Direction.NORTH : up));
        }
        for (int y = bottomFloorY + 1; y < topFloorY; y++) {
            plan.set(cx, y, cz, Blocks.DARK_OAK_LOG.defaultBlockState());
        }
        for (int y = bottomFloorY + 4; y < topFloorY - 2; y += 5) {
            plan.set(cx, y, cz, glowBlock());
        }
        return steps;
    }

    /** Position of the wall hole of the spiral shaft towards {@code exit}: the cell at the middle of that side of the lining. */
    public static int[] shaftExit(int cx, int cz, Direction exit) {
        return new int[] {cx + exit.getStepX() * 2, cz + exit.getStepZ() * 2};
    }

    /**
     * An airlock of two Ad Astra sliding doors 4 blocks apart (3 cells of air between), in a short white tunnel with an orange roof,
     * along {@code out}. {@code (x, z)} is the cell of the inner door; doors are 3 wide and 3 high. Returns the cell of the outer door.
     */
    public static int[] lock(VillagePlan plan, int x, int z, int y, Direction out, int length) {
        Direction across = VillagePlan.right(out);
        Block door = StructureBlocks.adAstra("iron_sliding_door");
        String[][] parts = {{"top_left", "top", "top_right"}, {"left", "center", "right"}, {"bottom_left", "bottom", "bottom_right"}};
        for (int t = 0; t <= length; t++) {
            int cx = x + out.getStepX() * t;
            int cz = z + out.getStepZ() * t;
            boolean doorRow = t == 0 || t == length;
            for (int u = -2; u <= 2; u++) {
                int wx = cx + across.getStepX() * u;
                int wz = cz + across.getStepZ() * u;
                plan.set(wx, y, wz, t == 0 || t == length || Math.abs(u) == 2 ? hullPlating() : Blocks.SMOOTH_STONE.defaultBlockState());
                for (int dy = 1; dy <= 3; dy++) {
                    BlockState s;
                    if (Math.abs(u) == 2) {
                        s = doorRow ? hullPlating() : dy == 1 ? Blocks.ORANGE_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState();
                    } else if (doorRow && door != null) {
                        s = VillagePlan.with(VillagePlan.with(door.defaultBlockState(), "facing", out.getName()), "part", parts[3 - dy][1 - u]);
                    } else {
                        s = VillagePlan.AIR;
                    }
                    plan.set(wx, y + dy, wz, s);
                }
                plan.set(wx, y + 4, wz, Blocks.ORANGE_CONCRETE.defaultBlockState());
            }
        }
        final int fx = x;
        final int fz = z;
        final int len = length;
        plan.air.add((ax, ay, az) -> {
            int t = (ax - fx) * out.getStepX() + (az - fz) * out.getStepZ();
            int u = (ax - fx) * across.getStepX() + (az - fz) * across.getStepZ();
            return Math.abs(u) <= 1 && t >= 0 && t <= len && ay > y && ay <= y + 3;
        });
        return new int[] {x + out.getStepX() * length, z + out.getStepZ() * length};
    }

    /** The shell of a hemisphere of radius {@code r} on the floor block at {@code baseY}: white ribs, glass between, orange foot. */
    public static void domeShell(VillagePlan plan, int cx, int cz, int baseY, int r, int ribs) {
        BlockState glass = StructureBlocks.glass();
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState orange = Blocks.ORANGE_CONCRETE.defaultBlockState();
        for (int x = cx - r - 1; x <= cx + r + 1; x++) {
            for (int z = cz - r - 1; z <= cz + r + 1; z++) {
                for (int dy = 0; dy <= r + 1; dy++) {
                    boolean in = domeInside(x - cx, dy, z - cz, r);
                    int y = baseY + 1 + dy;
                    if (in) {
                        plan.clear(x, y, z);
                        continue;
                    }
                    if (!(domeInside(x - cx + 1, dy, z - cz, r) || domeInside(x - cx - 1, dy, z - cz, r) || domeInside(x - cx, dy, z - cz + 1, r)
                            || domeInside(x - cx, dy, z - cz - 1, r) || domeInside(x - cx, dy - 1, z - cz, r))) {
                        continue;
                    }
                    double hr = Math.hypot(x - cx, z - cz);
                    double phi = Math.toDegrees(Math.atan2(dy + 0.5, hr));
                    double theta = Math.toDegrees(Math.atan2(z - cz, x - cx));
                    int band = phi < 36 ? 0 : phi < 63 ? 1 : 2;
                    double step = 360.0 / ribs;
                    double offset = band == 1 ? step / 2 : 0.0;
                    double shifted = theta - offset + step / 2;
                    double delta = Math.abs(shifted - Math.floor(shifted / step) * step - step / 2);
                    boolean rib = Math.toRadians(delta) * Math.max(hr, 1.0) <= 0.5;
                    BlockState s;
                    if (x == cx && z == cz) {
                        s = Blocks.SEA_LANTERN.defaultBlockState();
                    } else if (dy == 0) {
                        s = orange;
                    } else if (dy == 1 || phi >= 84 || rib) {
                        s = white;
                    } else {
                        s = glass;
                    }
                    plan.set(x, y, z, s);
                }
            }
        }
        final int fcx = cx;
        final int fcz = cz;
        final int fr = r;
        plan.air.add((x, y, z) -> domeInside(x - fcx, y - (baseY + 1), z - fcz, fr));
    }

    public static boolean domeInside(int dx, int dy, int dz, int r) {
        return dy >= 0 && (double) dx * dx + (double) dz * dz + (dy + 0.5) * (dy + 0.5) < (double) r * r;
    }

    /** Headroom: number of free layers above the floor block at a distance (dx, dz) from the centre of a dome of radius r. */
    public static int domeHeadroom(double dx, double dz, int r) {
        double d2 = dx * dx + dz * dz;
        return d2 >= (double) r * r ? -1 : (int) (Math.sqrt((double) r * r - d2) - 0.5);
    }
}
