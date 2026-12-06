package fr.galacticscience.gscore.village;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.worldgen.StructureBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The mixed village: a small glass dome on the surface (a greenhouse and an airlock) over a spiral stair that goes down to a vaulted
 * gallery, one straight run or an L, with houses cut into the rock behind stone-brick fronts, free-standing houses where the gallery is
 * wide, a plaza with a fountain, and caves of crops. Length, width, bend, side and number of everything come from the seed.
 */
public final class GalleryVillage {
    private GalleryVillage() {
    }

    public record P(int domeR, Direction d1, int g0, int l1, int half, boolean bend, int sign, int l2, int hmax, Direction lockDir, int chambers) {
        public int aEnd() {
            return g0 + l1 - 1;
        }

        public int aMid() {
            return aEnd() - half;
        }

        public Direction ac() {
            return VillagePlan.right(d1);
        }
    }

    public static P params(long seed) {
        Random r = new Random(seed ^ 0x6A11E4L);
        Direction d1 = VillagePlan.HORIZONTAL[r.nextInt(4)];
        int t = VillagePlan.between(r, 6, 9);
        return new P(VillagePlan.between(r, 6, 10), d1, 2 + t, VillagePlan.between(r, 26, 40), 5 + r.nextInt(4), r.nextInt(100) < 55,
                r.nextBoolean() ? 1 : -1, VillagePlan.between(r, 14, 24), VillagePlan.between(r, 8, 10), VillagePlan.HORIZONTAL[r.nextInt(4)],
                VillagePlan.between(r, 0, 2));
    }

    private static int toX(P p, int a, int l) {
        return p.d1.getStepX() * a + p.ac().getStepX() * l;
    }

    private static int toZ(P p, int a, int l) {
        return p.d1.getStepZ() * a + p.ac().getStepZ() * l;
    }

    public static int[] bounds(P p) {
        int[][] pts = {{p.g0, -p.half - 14}, {p.g0, p.half + 14}, {p.aEnd(), -p.half - 14}, {p.aEnd(), p.half + 14},
                {p.aMid() - p.half - 14, p.sign * (p.half + p.l2 + 14)}, {p.aMid() + p.half + 14, p.sign * (p.half + p.l2 + 14)}};
        int minX = -p.domeR - 6;
        int minZ = minX;
        int maxX = p.domeR + 6;
        int maxZ = maxX;
        for (int i = 0; i < (p.bend ? 6 : 4); i++) {
            int x = toX(p, pts[i][0], pts[i][1]);
            int z = toZ(p, pts[i][0], pts[i][1]);
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
        }
        return new int[] {minX, minZ, maxX, maxZ};
    }

    public static int[] pathStart(P p) {
        return new int[] {p.lockDir.getStepX() * (p.domeR + 5), p.lockDir.getStepZ() * (p.domeR + 5), VillagePlan.horizontalIndex(p.lockDir)};
    }

    private static int vault(P p, double lateral) {
        double u = Math.abs(lateral) / (p.half + 0.5);
        return 6 + (int) ((p.hmax - 6) * (1 - u * u));
    }

    /** Layers of air above the gallery floor at a column, -1 outside the gallery. */
    static int layers(P p, int x, int z) {
        int a = x * p.d1.getStepX() + z * p.d1.getStepZ();
        int l = x * p.ac().getStepX() + z * p.ac().getStepZ();
        int best = -1;
        if (a >= p.g0 && a <= p.aEnd() && Math.abs(l) <= p.half) {
            best = vault(p, l);
        }
        if (p.bend && Math.abs(a - p.aMid()) <= p.half && l >= (p.sign > 0 ? -p.half : -p.half - p.l2) && l <= (p.sign > 0 ? p.half + p.l2 : p.half)) {
            best = Math.max(best, vault(p, a - p.aMid()));
        }
        return best;
    }

    public static int floorY(P p, int domeFloor, int minGround) {
        return Math.min(domeFloor - 13, minGround - 5 - p.hmax);
    }

    private record Leg(int u0, int v0, int ux, int uz, int vx, int vz, Direction lateral, int from, int to) {
        // position of (along, lateral)
        int x(int t, int off) {
            return u0 + ux * t + vx * off;
        }

        int z(int t, int off) {
            return v0 + uz * t + vz * off;
        }
    }

    public static VillagePlan build(long seed, int domeFloor, int minGround) {
        P p = params(seed);
        Random random = new Random(seed);
        VillagePlan plan = new VillagePlan();
        plan.kind = "gallery";
        int f = floorY(p, domeFloor, minGround);
        plan.floorRef = f;
        int[] b = bounds(p);
        BlockState rock = ModBlocks.REGOLITH_STONE.get().defaultBlockState();
        BlockState cobble = ModBlocks.COBBLED_REGOLITH_STONE.get().defaultBlockState();
        // the gallery: air, floor, lining of the roof and walls
        for (int x = b[0]; x <= b[2]; x++) {
            for (int z = b[1]; z <= b[3]; z++) {
                int l = layers(p, x, z);
                if (l < 0) {
                    continue;
                }
                for (int y = f + 1; y <= f + l; y++) {
                    plan.clear(x, y, z);
                }
                plan.set(x, f, z, VillagePlan.hash(x, 0, z, 3) < 0.25 ? cobble : Blocks.SMOOTH_STONE.defaultBlockState());
                plan.column(x, z, f - 1);
                plan.soft(x, f + l + 1, z, rock);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if ((dx != 0 || dz != 0) && layers(p, x + dx, z + dz) < 0) {
                            for (int y = f + 1; y <= f + l + 1; y++) {
                                plan.soft(x + dx, y, z + dz, rock);
                            }
                        }
                    }
                }
            }
        }
        plan.air.add((x, y, z) -> y > f && y <= f + layers(p, x, z) && layers(p, x, z) >= 0);

        // the dome in the surface and its spiral stair
        VillageParts.domeShell(plan, 0, 0, domeFloor, p.domeR, 8);
        for (int x = -p.domeR - 1; x <= p.domeR + 1; x++) {
            for (int z = -p.domeR - 1; z <= p.domeR + 1; z++) {
                double d = Math.hypot(x, z);
                if (d < p.domeR + 1.6) {
                    plan.set(x, domeFloor, z, Blocks.SMOOTH_STONE.defaultBlockState());
                    plan.column(x, z, domeFloor - 1);
                } else if (d <= p.domeR + 5.6) {
                    plan.column(x, z, domeFloor - (int) Math.ceil(d - (p.domeR + 1.6)));
                }
            }
        }
        VillageParts.spiral(plan, 0, 0, domeFloor, f, p.d1, Blocks.STONE_BRICKS.defaultBlockState());
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                plan.clear(x, domeFloor, z);
            }
        }
        plan.air.add((x, y, z) -> Math.abs(x) <= 2 && Math.abs(z) <= 2 && y > f && y <= domeFloor);
        // the tunnel from the shaft to the gallery
        Direction ac = p.ac();
        for (int t = 2; t < p.g0; t++) {
            for (int u = -2; u <= 2; u++) {
                int wx = toX(p, t, u);
                int wz = toZ(p, t, u);
                for (int y = f + 1; y <= f + 5; y++) {
                    plan.set(wx, y, wz, Math.abs(u) == 2 || y == f + 5 ? Blocks.STONE_BRICKS.defaultBlockState() : VillagePlan.AIR);
                }
                plan.set(wx, f, wz, Math.abs(u) == 2 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
            }
            if (t % 3 == 0) {
                plan.set(toX(p, t, 0), f + 4, toZ(p, t, 0), VillageParts.glowBlock());
            }
        }
        plan.air.add((x, y, z) -> {
            int a = x * p.d1.getStepX() + z * p.d1.getStepZ();
            int l = x * ac.getStepX() + z * ac.getStepZ();
            return a >= 2 && a < p.g0 && Math.abs(l) <= 1 && y > f && y <= f + 4;
        });
        // the lock to the surface, with a pad
        VillageParts.lock(plan, p.lockDir.getStepX() * p.domeR, p.lockDir.getStepZ() * p.domeR, domeFloor, p.lockDir, 4);
        for (int t = 0; t <= 4; t++) {
            Direction across = VillagePlan.right(p.lockDir);
            for (int u = -2; u <= 2; u++) {
                plan.column(p.lockDir.getStepX() * (p.domeR + t) + across.getStepX() * u, p.lockDir.getStepZ() * (p.domeR + t) + across.getStepZ() * u, domeFloor - 1);
            }
        }

        // the greenhouse in the dome
        int dr = p.domeR;
        Layout dome = new Layout(random, plan, domeFloor, -dr - 1, -dr - 1, dr + 1, dr + 1, (x, z) -> VillageParts.domeHeadroom(x, z, dr) >= 4,
                (x, z) -> VillageParts.domeHeadroom(x, z, dr));
        dome.plaza(0, 0, 2);
        dome.connect(0, 0, p.lockDir.getStepX() * (dr - 3), p.lockDir.getStepZ() * (dr - 3), 3);
        dome.placeFields(VillagePlan.between(random, 1, 3), 3, 0);
        for (int i = 0, trees = 0; i < 40 && trees < 2; i++) {
            int tx = VillagePlan.between(random, -dr + 3, dr - 3);
            int tz = VillagePlan.between(random, -dr + 3, dr - 3);
            if (dome.rectFree(tx - 2, tz - 2, tx + 2, tz + 2, 6)) {
                dome.markRect(tx - 2, tz - 2, tx + 2, tz + 2, Layout.OTHER);
                VillageParts.tree(plan, tx, domeFloor, tz, 3);
                trees++;
            }
        }
        dome.decorate(3);
        dome.paint(VillageParts.path(random), VillageParts.plazaPath(random));
        // the villager of the dome stands on a path (no tree, plot or lamp post there)
        int[] spotCell = dome.street.isEmpty() ? new int[] {0, 2} : dome.street.get(random.nextInt(dome.street.size()));
        plan.spot(spotCell[0], domeFloor + 1, spotCell[1], "villager:vanilla");

        // streets of the gallery: the axes of the legs, a plaza
        Layout lay = new Layout(random, plan, f, b[0], b[1], b[2], b[3], (x, z) -> layers(p, x, z) >= 5 && gallerySafe(p, x, z), (x, z) -> layers(p, x, z));
        int plazaA = p.g0 + p.l1 / 3 + random.nextInt(Math.max(1, p.l1 / 3));
        int pcx = toX(p, plazaA, 0);
        int pcz = toZ(p, plazaA, 0);
        lay.plaza(pcx, pcz, 3);
        int aStreetEnd = p.bend ? p.aMid() : p.aEnd() - 1;
        lay.connect(toX(p, p.g0 + 1, 0), toZ(p, p.g0 + 1, 0), toX(p, aStreetEnd, 0), toZ(p, aStreetEnd, 0), 3);
        if (p.bend) {
            int le = p.sign * (p.half + p.l2 - 2);
            lay.connect(toX(p, p.aMid(), 0), toZ(p, p.aMid(), 0), toX(p, p.aMid(), le), toZ(p, p.aMid(), le), 3);
        }
        List<VillageParts.Style> styles = List.of(VillageParts.stoneStyle(random), VillageParts.stoneStyle(random));
        // free-standing houses where the gallery is wide
        int freeHouses = p.half >= 7 ? lay.placeHouses(VillagePlan.between(random, 1, 3), styles, 0, 30, 55) : 0;

        // rooms and caves in the rock
        Set<Long> used = new HashSet<>();
        Leg leg1 = new Leg(0, 0, p.d1.getStepX(), p.d1.getStepZ(), ac.getStepX(), ac.getStepZ(), ac, p.g0 + 2, p.aEnd() - 2);
        Leg leg2 = null;
        if (p.bend) {
            // along = distance from the axis of the first leg to the side of l, lateral = along d1 from aMid
            leg2 = new Leg(0, 0, ac.getStepX() * p.sign, ac.getStepZ() * p.sign, p.d1.getStepX(), p.d1.getStepZ(), p.d1, p.half + 2, p.half + p.l2 - 2);
        }
        int caves = 0;
        for (int attempt = 0; attempt < 40 && caves < p.chambers; attempt++) {
            boolean second = leg2 != null && random.nextBoolean();
            Leg leg = second ? leg2 : leg1;
            int s = random.nextBoolean() ? 1 : -1;
            int mid = second ? p.aMid() : 0;
            int t0 = VillagePlan.between(random, leg.from, Math.max(leg.from, leg.to - 12));
            int w = VillagePlan.between(random, 9, 13);
            int dep = VillagePlan.between(random, 7, 9);
            if (cave(plan, random, p, leg, mid, s, t0, w, dep, f, used)) {
                caves++;
            }
        }
        int rooms = 0;
        int wantRooms = VillagePlan.between(random, 4, 9);
        for (int attempt = 0; attempt < 120 && rooms < wantRooms; attempt++) {
            boolean second = leg2 != null && random.nextBoolean();
            Leg leg = second ? leg2 : leg1;
            int mid = second ? p.aMid() : 0;
            int s = random.nextBoolean() ? 1 : -1;
            int w = random.nextBoolean() ? 5 : 7;
            int t0 = VillagePlan.between(random, leg.from, Math.max(leg.from, leg.to - w));
            int dep = VillagePlan.between(random, 4, 5);
            if (room(plan, random, p, leg, mid, s, t0, w, dep, f, used, styles)) {
                rooms++;
            }
        }
        lay.decorate(VillagePlan.between(random, 8, 14));
        lay.paint(VillageParts.path(random), VillageParts.plazaPath(random));
        VillageParts.fountain(plan, pcx, pcz, f, 1);
        plan.spot(pcx + 2, f + 1, pcz, "villager:survivor");
        plan.spot(pcx - 2, f + 1, pcz + 1, "villager:survivor");
        // lamps along the crown of the vault
        for (int a = p.g0 + 2; a <= p.aEnd(); a += 6) {
            int l = layers(p, toX(p, a, 0), toZ(p, a, 0));
            if (l > 0) {
                plan.set(toX(p, a, 0), f + l, toZ(p, a, 0), VillageParts.glowBlock());
            }
        }
        VillageParts.stash(plan, random);
        plan.zones = lay.zoneMap();
        plan.notes.add("floorY " + f + " legs " + (p.bend ? 2 : 1) + " width " + (2 * p.half + 1) + " rooms " + rooms + " free " + freeHouses + " caves " + caves);
        return plan;
    }

    private static boolean gallerySafe(P p, int x, int z) {
        return true;
    }

    private static long cellKey(int x, int z) {
        return ((long) (x + 4096) << 20) | (z + 4096);
    }

    private static boolean rectUsed(Set<Long> used, int x0, int z0, int x1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                if (used.contains(cellKey(x, z))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void useRect(Set<Long> used, int x0, int z0, int x1, int z1) {
        for (int x = Math.min(x0, x1) - 1; x <= Math.max(x0, x1) + 1; x++) {
            for (int z = Math.min(z0, z1) - 1; z <= Math.max(z0, z1) + 1; z++) {
                used.add(cellKey(x, z));
            }
        }
    }

    private static int lx(P p, Leg leg, int mid, int t, int off) {
        // leg 1: x = d1*t... handled by (along t, lateral off): leg1 along = a, lateral = l; leg2 along = sign*l, lateral = a - mid
        return leg.ux() == p.d1.getStepX() && leg.uz() == p.d1.getStepZ() ? p.d1.getStepX() * t + p.ac().getStepX() * off
                : leg.ux() * t + p.d1.getStepX() * (mid + off);
    }

    private static int lz(P p, Leg leg, int mid, int t, int off) {
        return leg.ux() == p.d1.getStepX() && leg.uz() == p.d1.getStepZ() ? p.d1.getStepZ() * t + p.ac().getStepZ() * off
                : leg.uz() * t + p.d1.getStepZ() * (mid + off);
    }

    /** True when no cell of the block (along t0..t1, distance from the axis o0..o1 on the side s) is gallery air: only rock to cut into. */
    private static boolean rockOnly(P p, Leg leg, int mid, int s, int t0, int t1, int o0, int o1) {
        for (int t = t0; t <= t1; t++) {
            for (int o = o0; o <= o1; o++) {
                if (layers(p, lx(p, leg, mid, t, s * o), lz(p, leg, mid, t, s * o)) >= 0) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A room cut in the rock beside a leg, behind a stone-brick front with a door and windows. */
    private static boolean room(VillagePlan plan, Random random, P p, Leg leg, int mid, int s, int t0, int w, int dep, int f, Set<Long> used,
                                List<VillageParts.Style> styles) {
        int wall = s * (p.half + 1);
        int inner0 = s * (p.half + 2);
        int inner1 = s * (p.half + 1 + dep);
        // corners of the interior box in x, z
        int[] xs = {lx(p, leg, mid, t0, inner0), lx(p, leg, mid, t0 + w - 1, inner1)};
        int[] zs = {lz(p, leg, mid, t0, inner0), lz(p, leg, mid, t0 + w - 1, inner1)};
        int x0 = Math.min(xs[0], xs[1]);
        int x1 = Math.max(xs[0], xs[1]);
        int z0 = Math.min(zs[0], zs[1]);
        int z1 = Math.max(zs[0], zs[1]);
        // the facade strip and everything behind it must be rock (not gallery air) and unused
        int fx0 = Math.min(lx(p, leg, mid, t0 - 1, wall), lx(p, leg, mid, t0 + w, wall));
        int fx1 = Math.max(lx(p, leg, mid, t0 - 1, wall), lx(p, leg, mid, t0 + w, wall));
        int fz0 = Math.min(lz(p, leg, mid, t0 - 1, wall), lz(p, leg, mid, t0 + w, wall));
        int fz1 = Math.max(lz(p, leg, mid, t0 - 1, wall), lz(p, leg, mid, t0 + w, wall));
        int bx0 = Math.min(x0, fx0) - 1;
        int bx1 = Math.max(x1, fx1) + 1;
        int bz0 = Math.min(z0, fz0) - 1;
        int bz1 = Math.max(z1, fz1) + 1;
        if (!rockOnly(p, leg, mid, s, t0 - 2, t0 + w + 1, p.half + 1, p.half + 2 + dep)) {
            return false;
        }
        if (rectUsed(used, bx0, bz0, bx1, bz1)) {
            return false;
        }
        useRect(used, bx0, bz0, bx1, bz1);
        VillageParts.Style st = VillagePlan.pick(random, styles);
        Direction wallDir = leg.lateral();
        if (s < 0) {
            wallDir = wallDir.getOpposite();
        }
        Direction toGallery = wallDir.getOpposite();
        // interior
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = f + 1; y <= f + 4; y++) {
                    plan.clear(x, y, z);
                }
                plan.set(x, f, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        // soft rock lining round the room
        for (int x = bx0; x <= bx1; x++) {
            for (int z = bz0; z <= bz1; z++) {
                for (int y = f; y <= f + 5; y++) {
                    plan.soft(x, y, z, ModBlocks.REGOLITH_STONE.get().defaultBlockState());
                }
            }
        }
        // the front
        int doorT = t0 + w / 2;
        for (int t = t0 - 1; t <= t0 + w; t++) {
            int x = lx(p, leg, mid, t, wall);
            int z = lz(p, leg, mid, t, wall);
            boolean edge = t == t0 - 1 || t == t0 + w;
            for (int y = f + 1; y <= f + 5; y++) {
                BlockState s2 = edge || y == f + 5 ? st.trim() : st.wall();
                if (t == doorT && y <= f + 2) {
                    continue;
                }
                if (!edge && (t == t0 + 1 || t == t0 + w - 2) && y == f + 2) {
                    s2 = VillagePlan.facing(VillagePlan.block("mcwwindows:metal_window", Blocks.GLASS_PANE), wallDir);
                }
                plan.set(x, y, z, s2);
            }
            plan.set(x, f, z, st.base());
            if (t != doorT && !edge) {
                // an awning of roof stairs over the front
                int ax = lx(p, leg, mid, t, wall - s);
                int az = lz(p, leg, mid, t, wall - s);
                plan.set(ax, f + 4, az, VillagePlan.facing(st.roof(), wallDir));
            }
        }
        int dx = lx(p, leg, mid, doorT, wall);
        int dz = lz(p, leg, mid, doorT, wall);
        VillageParts.door(plan, dx, f + 1, dz, st.door(), toGallery);
        plan.set(lx(p, leg, mid, doorT, wall - s), f + 4, lz(p, leg, mid, doorT, wall - s), VillagePlan.facing(st.roof(), wallDir));
        plan.set(lx(p, leg, mid, t0 - 1, wall - s), f + 3, lz(p, leg, mid, t0 - 1, wall - s), VillageParts.lamp("floor"));
        plan.houses++;
        int hx0 = Math.min(lx(p, leg, mid, t0 - 1, wall), lx(p, leg, mid, t0 + w, inner1 + s));
        int hx1 = Math.max(lx(p, leg, mid, t0 - 1, wall), lx(p, leg, mid, t0 + w, inner1 + s));
        int hz0 = Math.min(lz(p, leg, mid, t0 - 1, wall), lz(p, leg, mid, t0 + w, inner1 + s));
        int hz1 = Math.max(lz(p, leg, mid, t0 - 1, wall), lz(p, leg, mid, t0 + w, inner1 + s));
        VillageParts.furnish(plan, random, new VillageParts.House(hx0, hz0, hx1 - hx0 + 1, hz1 - hz0 + 1, f, toGallery, dx, dz, 4),
                random.nextInt(100) < 60);
        // the air of the room: the whole interior (beds and furniture included) and the doorway, which the gallery volume does not reach
        final int rx0 = x0;
        final int rx1 = x1;
        final int rz0 = z0;
        final int rz1 = z1;
        plan.air.add((x, y, z) -> y > f && ((y <= f + 4 && x >= rx0 && x <= rx1 && z >= rz0 && z <= rz1) || (y <= f + 2 && x == dx && z == dz)));
        return true;
    }

    /** A cave of crops, joined to the gallery by a short arch. */
    private static boolean cave(VillagePlan plan, Random random, P p, Leg leg, int mid, int s, int t0, int w, int dep, int f, Set<Long> used) {
        int inner0 = s * (p.half + 3);
        int inner1 = s * (p.half + 2 + dep);
        int[] xs = {lx(p, leg, mid, t0, inner0), lx(p, leg, mid, t0 + w - 1, inner1)};
        int[] zs = {lz(p, leg, mid, t0, inner0), lz(p, leg, mid, t0 + w - 1, inner1)};
        int x0 = Math.min(xs[0], xs[1]);
        int x1 = Math.max(xs[0], xs[1]);
        int z0 = Math.min(zs[0], zs[1]);
        int z1 = Math.max(zs[0], zs[1]);
        int tm = t0 + w / 2;
        int ax0 = Math.min(lx(p, leg, mid, tm - 1, s * (p.half + 1)), lx(p, leg, mid, tm + 1, s * (p.half + 2)));
        int ax1 = Math.max(lx(p, leg, mid, tm - 1, s * (p.half + 1)), lx(p, leg, mid, tm + 1, s * (p.half + 2)));
        int az0 = Math.min(lz(p, leg, mid, tm - 1, s * (p.half + 1)), lz(p, leg, mid, tm + 1, s * (p.half + 2)));
        int az1 = Math.max(lz(p, leg, mid, tm - 1, s * (p.half + 1)), lz(p, leg, mid, tm + 1, s * (p.half + 2)));
        if (!rockOnly(p, leg, mid, s, t0 - 1, t0 + w, p.half + 1, p.half + 3 + dep)) {
            return false;
        }
        if (rectUsed(used, Math.min(x0, ax0) - 1, Math.min(z0, az0) - 1, Math.max(x1, ax1) + 1, Math.max(z1, az1) + 1)) {
            return false;
        }
        useRect(used, Math.min(x0, ax0), Math.min(z0, az0), Math.max(x1, ax1), Math.max(z1, az1));
        BlockState rock = ModBlocks.REGOLITH_STONE.get().defaultBlockState();
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                for (int y = f; y <= f + 7; y++) {
                    plan.soft(x, y, z, rock);
                }
            }
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = f + 1; y <= f + 6; y++) {
                    plan.clear(x, y, z);
                }
                plan.set(x, f, z, Blocks.SMOOTH_STONE.defaultBlockState());
                plan.column(x, z, f - 1);
            }
        }
        for (int x = ax0; x <= ax1; x++) {
            for (int z = az0; z <= az1; z++) {
                for (int y = f + 1; y <= f + 4; y++) {
                    plan.clear(x, y, z);
                }
                plan.set(x, f, z, Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        // crops on the inner part, a path round, lamps
        int w2 = x1 - x0 + 1;
        int d2 = z1 - z0 + 1;
        VillageParts.field(plan, random, x0 + 1, z0 + 1, w2 - 2, d2 - 2, f, w2 >= d2);
        for (int x = x0 + 2; x < x1; x += 4) {
            for (int z = z0 + 2; z < z1; z += 4) {
                plan.set(x, f + 6, z, VillageParts.glowBlock());
            }
        }
        plan.set(x0, f + 1, z0, Blocks.COMPOSTER.defaultBlockState());
        plan.spot(x0, f + 1, z0 + (z1 > z0 ? 1 : 0), "villager:vanilla");
        final int cx0 = x0;
        final int cx1 = x1;
        final int cz0 = z0;
        final int cz1 = z1;
        final int fx0 = ax0;
        final int fx1 = ax1;
        final int fz0 = az0;
        final int fz1 = az1;
        plan.air.add((x, y, z) -> y > f && ((y <= f + 6 && x >= cx0 && x <= cx1 && z >= cz0 && z <= cz1) || (y <= f + 4 && x >= fx0 && x <= fx1 && z >= fz0 && z <= fz1)));
        return true;
    }
}
