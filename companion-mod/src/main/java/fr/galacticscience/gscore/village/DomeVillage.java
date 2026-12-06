package fr.galacticscience.gscore.village;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The village under a great dome: a hemisphere of 15 to 21 blocks of radius (white and orange ribs, glass between), a plaza with a
 * fountain, houses along winding streets, market stalls, lawns and trees; a greenhouse dome joined by a tunnel with an airlock at each
 * end, sometimes a second small dome (a garden); an airlock to the surface. The number and place of everything come from the seed.
 */
public final class DomeVillage {
    private DomeVillage() {
    }

    public record P(int r, int greenRadius, Direction greenDir, int greenLen, int annexRadius, Direction annexDir, int annexLen, Direction lockDir) {
        public int greenCx() {
            return greenDir.getStepX() * (r + greenLen + greenRadius);
        }

        public int greenCz() {
            return greenDir.getStepZ() * (r + greenLen + greenRadius);
        }

        public int annexCx() {
            return annexDir.getStepX() * (r + annexLen + annexRadius);
        }

        public int annexCz() {
            return annexDir.getStepZ() * (r + annexLen + annexRadius);
        }

        public boolean hasAnnex() {
            return annexRadius > 0;
        }
    }

    public static P params(long seed) {
        Random rnd = new Random(seed ^ 0xD03E5L);
        List<Direction> dirs = new ArrayList<>(List.of(VillagePlan.HORIZONTAL));
        java.util.Collections.shuffle(dirs, rnd);
        int r = VillagePlan.between(rnd, 16, 22);
        boolean annex = rnd.nextInt(100) < 55;
        return new P(r, VillagePlan.between(rnd, 7, 11), dirs.get(0), VillagePlan.between(rnd, 4, 8), annex ? VillagePlan.between(rnd, 6, 8) : 0,
                dirs.get(1), VillagePlan.between(rnd, 4, 7), dirs.get(annex ? 2 : 1));
    }

    public static int[] bounds(P p) {
        int[] b = {-p.r - 6, -p.r - 6, p.r + 6, p.r + 6};
        int[][] c = {{p.greenCx(), p.greenCz(), p.greenRadius}, {p.annexCx(), p.annexCz(), p.annexRadius}};
        for (int i = 0; i < (p.hasAnnex() ? 2 : 1); i++) {
            b[0] = Math.min(b[0], c[i][0] - c[i][2] - 6);
            b[1] = Math.min(b[1], c[i][1] - c[i][2] - 6);
            b[2] = Math.max(b[2], c[i][0] + c[i][2] + 6);
            b[3] = Math.max(b[3], c[i][1] + c[i][2] + 6);
        }
        return b;
    }

    /** Where the path to the outside starts: the cell beyond the outer door of the surface airlock, and its direction. */
    public static int[] pathStart(P p) {
        return new int[] {p.lockDir.getStepX() * (p.r + 5), p.lockDir.getStepZ() * (p.r + 5), VillagePlan.horizontalIndex(p.lockDir)};
    }

    private static void floor(VillagePlan plan, Random random, int cx, int cz, int y, int r, BlockState surface) {
        for (int x = cx - r - 5; x <= cx + r + 5; x++) {
            for (int z = cz - r - 5; z <= cz + r + 5; z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d < r + 1.6) {
                    plan.set(x, y, z, surface);
                    plan.column(x, z, y - 1);
                } else if (d <= r + 1.6 + 4) {
                    plan.column(x, z, y - (int) Math.ceil(d - (r + 1.6)));
                }
            }
        }
    }

    public static VillagePlan build(long seed, int floorY) {
        P p = params(seed);
        Random random = new Random(seed);
        VillagePlan plan = new VillagePlan();
        plan.kind = "dome";
        int f = floorY;
        plan.floorRef = f;
        BlockState smooth = Blocks.SMOOTH_STONE.defaultBlockState();
        // the shells and the floors
        floor(plan, random, 0, 0, f, p.r, smooth);
        floor(plan, random, p.greenCx(), p.greenCz(), f, p.greenRadius, smooth);
        if (p.hasAnnex()) {
            floor(plan, random, p.annexCx(), p.annexCz(), f, p.annexRadius, smooth);
        }
        // tunnels between the domes: doors in the shells, a white tube between, 3 cells of air at least
        VillageParts.domeShell(plan, 0, 0, f, p.r, 8);
        VillageParts.domeShell(plan, p.greenCx(), p.greenCz(), f, p.greenRadius, 8);
        if (p.hasAnnex()) {
            VillageParts.domeShell(plan, p.annexCx(), p.annexCz(), f, p.annexRadius, 8);
        }
        VillageParts.lock(plan, p.greenDir.getStepX() * p.r, p.greenDir.getStepZ() * p.r, f, p.greenDir, p.greenLen);
        for (int t = 0; t <= p.greenLen; t++) {
            Direction across = VillagePlan.right(p.greenDir);
            for (int u = -2; u <= 2; u++) {
                plan.column(p.greenDir.getStepX() * (p.r + t) + across.getStepX() * u, p.greenDir.getStepZ() * (p.r + t) + across.getStepZ() * u, f - 1);
            }
        }
        if (p.hasAnnex()) {
            VillageParts.lock(plan, p.annexDir.getStepX() * p.r, p.annexDir.getStepZ() * p.r, f, p.annexDir, p.annexLen);
            for (int t = 0; t <= p.annexLen; t++) {
                Direction across = VillagePlan.right(p.annexDir);
                for (int u = -2; u <= 2; u++) {
                    plan.column(p.annexDir.getStepX() * (p.r + t) + across.getStepX() * u, p.annexDir.getStepZ() * (p.r + t) + across.getStepZ() * u, f - 1);
                }
            }
        }
        int[] lockEnd = VillageParts.lock(plan, p.lockDir.getStepX() * p.r, p.lockDir.getStepZ() * p.r, f, p.lockDir, 4);
        for (int t = 0; t <= 4; t++) {
            Direction across = VillagePlan.right(p.lockDir);
            for (int u = -2; u <= 2; u++) {
                plan.column(p.lockDir.getStepX() * (p.r + t) + across.getStepX() * u, p.lockDir.getStepZ() * (p.r + t) + across.getStepZ() * u, f - 1);
            }
        }

        // the main dome: plaza, streets, houses, stalls, fields, lawns, trees
        int r = p.r;
        Layout lay = new Layout(random, plan, f, -r - 1, -r - 1, r + 1, r + 1, (x, z) -> VillageParts.domeHeadroom(x, z, r) >= 5,
                (x, z) -> VillageParts.domeHeadroom(x, z, r));
        int cx = VillagePlan.between(random, -3, 3);
        int cz = VillagePlan.between(random, -3, 3);
        int pr = VillagePlan.between(random, 4, 6);
        lay.plaza(cx, cz, pr);
        java.util.Set<Direction> ways = new java.util.LinkedHashSet<>(List.of(p.lockDir, p.greenDir));
        if (p.hasAnnex()) {
            ways.add(p.annexDir);
        }
        for (Direction d : ways) {
            lay.connect(cx, cz, d.getStepX() * (r - 3), d.getStepZ() * (r - 3), 3);
        }
        List<Direction> dirs = new ArrayList<>(List.of(VillagePlan.HORIZONTAL));
        java.util.Collections.shuffle(dirs, random);
        for (int i = 0; i < VillagePlan.between(random, 1, 2); i++) {
            Direction d = dirs.get(i);
            lay.street(cx + d.getStepX() * pr, cz + d.getStepZ() * pr, d, 3, VillagePlan.between(random, 14, 26));
        }
        lay.branches(VillagePlan.between(random, 2, 4), 8, 16);
        List<VillageParts.Style> styles = List.of(VillageParts.hullStyle(random), VillageParts.hullStyle(random));
        int target = 4 + (r - 16) / 2 + random.nextInt(3);
        int houses = lay.placeHouses(target, styles, 40, 0, 50);
        // market stalls round the plaza
        int stalls = 0;
        for (int attempt = 0; attempt < 40 && stalls < VillagePlan.between(random, 2, 4); attempt++) {
            double ang = random.nextDouble() * Math.PI * 2;
            int sx = cx + (int) Math.round(Math.cos(ang) * (pr + 2.5));
            int sz = cz + (int) Math.round(Math.sin(ang) * (pr + 2.5));
            if (lay.rectFree(sx - 1, sz - 1, sx + 2, sz + 2, 5)) {
                lay.markRect(sx - 1, sz - 1, sx + 2, sz + 2, Layout.OTHER);
                for (int dx = 0; dx <= 1; dx++) {
                    for (int dz = 0; dz <= 1; dz++) {
                        plan.set(sx + dx, f + 3, sz + dz, Blocks.DARK_OAK_SLAB.defaultBlockState());
                        if (dx == dz) {
                            plan.set(sx + dx, f + 1, sz + dz, Blocks.OAK_FENCE.defaultBlockState());
                            plan.set(sx + dx, f + 2, sz + dz, Blocks.OAK_FENCE.defaultBlockState());
                        }
                    }
                }
                plan.set(sx + 1, f + 1, sz, VillageParts.jobBlock(random, Direction.NORTH));
                plan.spot(sx, f + 1, sz + 1, "villager:vanilla");
                stalls++;
            }
        }
        if (r >= 18 && random.nextBoolean()) {
            lay.placeFields(1, 4);
        }
        lay.decorate(VillagePlan.between(random, 8, 14));
        lay.paint(VillageParts.path(random), VillageParts.plazaPath(random));
        VillageParts.fountain(plan, cx, cz, f, random.nextBoolean() ? 1 : 2);
        for (int i = 0; i < VillagePlan.between(random, 2, 4); i++) {
            double ang = random.nextDouble() * Math.PI * 2;
            plan.spot(cx + (int) Math.round(Math.cos(ang) * (pr - 1)), f + 1, cz + (int) Math.round(Math.sin(ang) * (pr - 1)), "villager:survivor");
        }
        // lawns and trees on what is left
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (lay.code(x, z) == Layout.FREE && VillageParts.domeHeadroom(x, z, r) >= 3 && VillagePlan.hash(x / 3, 1, z / 3, 5) < 0.45) {
                    plan.set(x, f, z, Blocks.GRASS_BLOCK.defaultBlockState());
                    if (VillagePlan.hash(x, 2, z, 9) < 0.12) {
                        plan.set(x, f + 1, z, (random.nextBoolean() ? Blocks.POPPY : Blocks.DANDELION).defaultBlockState());
                    }
                }
            }
        }
        for (int i = 0, trees = 0; i < 60 && trees < VillagePlan.between(random, 2, 4); i++) {
            int tx = VillagePlan.between(random, -r + 3, r - 3);
            int tz = VillagePlan.between(random, -r + 3, r - 3);
            int h = VillagePlan.between(random, 3, 4);
            if (lay.rectFree(tx - 2, tz - 2, tx + 2, tz + 2, h + 4)) {
                lay.markRect(tx - 2, tz - 2, tx + 2, tz + 2, Layout.OTHER);
                plan.set(tx, f, tz, Blocks.GRASS_BLOCK.defaultBlockState());
                VillageParts.tree(plan, tx, f, tz, h);
                trees++;
            }
        }
        // lamps under the white ribs
        for (int ang = 0; ang < 360; ang += 360 / 8) {
            int lx = (int) Math.round(Math.cos(Math.toRadians(ang + 15)) * r * 0.7);
            int lz = (int) Math.round(Math.sin(Math.toRadians(ang + 15)) * r * 0.7);
            for (int y = f + r; y > f + 4; y--) {
                if (VillageParts.domeInside(lx, y - f - 1, lz, r) && plan.get(lx, y + 1, lz) != null && plan.get(lx, y + 1, lz).is(Blocks.WHITE_CONCRETE)) {
                    plan.set(lx, y, lz, VillageParts.lamp("ceiling"));
                    break;
                }
            }
        }

        // the greenhouse and the garden
        annex(plan, random, p.greenCx(), p.greenCz(), p.greenRadius, f, p.greenDir.getOpposite(), true);
        if (p.hasAnnex()) {
            annex(plan, random, p.annexCx(), p.annexCz(), p.annexRadius, f, p.annexDir.getOpposite(), random.nextBoolean());
        }
        VillageParts.stash(plan, random);
        plan.zones = lay.zoneMap();
        plan.notes.add("r " + r + " green " + p.greenRadius + (p.hasAnnex() ? " annex " + p.annexRadius : "") + " houses " + houses + " stalls " + stalls);
        return plan;
    }

    /** A small dome: a path from the door, fields (greenhouse) or lawn, trees and a pond (garden). */
    private static void annex(VillagePlan plan, Random random, int cx, int cz, int r, int f, Direction doorSide, boolean crops) {
        Layout lay = new Layout(random, plan, f, cx - r - 1, cz - r - 1, cx + r + 1, cz + r + 1,
                (x, z) -> VillageParts.domeHeadroom(x - cx, z - cz, r) >= 4, (x, z) -> VillageParts.domeHeadroom(x - cx, z - cz, r));
        lay.connect(cx + doorSide.getStepX() * (r - 3), cz + doorSide.getStepZ() * (r - 3), cx, cz, 3);
        lay.plaza(cx, cz, 2);
        if (crops) {
            lay.placeFields(VillagePlan.between(random, 2, 4), 3, 0);
        } else {
            for (int x = cx - r; x <= cx + r; x++) {
                for (int z = cz - r; z <= cz + r; z++) {
                    if (lay.code(x, z) == Layout.FREE && VillageParts.domeHeadroom(x - cx, z - cz, r) >= 3) {
                        plan.set(x, f, z, Blocks.GRASS_BLOCK.defaultBlockState());
                    }
                }
            }
            for (int i = 0, trees = 0; i < 40 && trees < 2; i++) {
                int tx = cx + VillagePlan.between(random, -r + 3, r - 3);
                int tz = cz + VillagePlan.between(random, -r + 3, r - 3);
                if (lay.rectFree(tx - 2, tz - 2, tx + 2, tz + 2, 6)) {
                    lay.markRect(tx - 2, tz - 2, tx + 2, tz + 2, Layout.OTHER);
                    VillageParts.tree(plan, tx, f, tz, 3);
                    trees++;
                }
            }
            plan.spot(cx + 1, f + 1, cz + 1, "villager:survivor");
        }
        lay.decorate(3);
        lay.paint(VillageParts.path(random), VillageParts.plazaPath(random));
        if (crops) {
            plan.spot(cx, f + 1, cz, "villager:vanilla");
        }
    }
}
