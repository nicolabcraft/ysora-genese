package fr.galacticscience.gscore.village;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.worldgen.StructureBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The troglodyte village: a cavern dug under the surface (an irregular rounded shape, a vaulted roof), reached by a spiral stair
 * under an airlock on the surface. Houses along winding streets, a plaza with a fountain, fields under lamps, a pond, a light well.
 * Everything that varies is drawn from the seed.
 */
public final class CavernVillage {
    private CavernVillage() {
    }

    public record P(int rx, int rz, double exponent, double phase1, double phase2, int heightMax, Direction exit, int shaftX, int shaftZ,
                    Direction lockDir) {
    }

    public static P params(long seed) {
        Random r = new Random(seed ^ 0xA11CE5L);
        int rx = VillagePlan.between(r, 18, 27);
        int rz = VillagePlan.between(r, 15, 22);
        if (r.nextBoolean()) {
            int t = rx;
            rx = rz;
            rz = t;
        }
        Direction exit = VillagePlan.HORIZONTAL[r.nextInt(4)];
        int extent = exit == Direction.EAST || exit == Direction.WEST ? rx : rz;
        int off = VillagePlan.between(r, -4, 4);
        int sx = exit.getStepX() * (extent + 9) + (exit.getStepX() == 0 ? off : 0);
        int sz = exit.getStepZ() * (extent + 9) + (exit.getStepZ() == 0 ? off : 0);
        return new P(rx, rz, 2.2 + r.nextDouble() * 0.8, r.nextDouble() * 6.28, r.nextDouble() * 6.28, VillagePlan.between(r, 11, 15), exit, sx, sz,
                VillagePlan.HORIZONTAL[r.nextInt(4)]);
    }

    /** minX, minZ, maxX, maxZ of everything the village can touch, relative to its origin. */
    public static int[] bounds(P p) {
        return new int[] {Math.min(-p.rx - 4, p.shaftX - 9), Math.min(-p.rz - 4, p.shaftZ - 9), Math.max(p.rx + 4, p.shaftX + 9),
                Math.max(p.rz + 4, p.shaftZ + 9)};
    }

    static double nd(P p, int x, int z) {
        double th = Math.atan2(z, x);
        double f = 1 + 0.07 * Math.sin(2 * th + p.phase1) + 0.05 * Math.sin(5 * th + p.phase2);
        return Math.pow(Math.abs(x) / f / p.rx, p.exponent) + Math.pow(Math.abs(z) / f / p.rz, p.exponent);
    }

    /** Layers of air above the floor block: 3 at least inside the cavern, -1 outside. */
    static int layers(P p, int x, int z) {
        double n = nd(p, x, z);
        if (n >= 1) {
            return -1;
        }
        int l = (int) (5 + (p.heightMax - 5) * Math.sqrt(1 - n)) - 1;
        return l >= 3 ? l : -1;
    }

    /** Height of the floor block of the cavern: the roof keeps 5 blocks of rock under the lowest ground. */
    public static int floorY(P p, int minGround) {
        return minGround - 5 - (p.heightMax - 1);
    }

    public static VillagePlan build(long seed, int minGround, int topY, int oculusTop) {
        P p = params(seed);
        Random random = new Random(seed);
        VillagePlan plan = new VillagePlan();
        plan.kind = "troglodyte";
        int f = floorY(p, minGround);
        plan.floorRef = f;
        int[] b = bounds(p);
        BlockState rock = ModBlocks.REGOLITH_STONE.get().defaultBlockState();
        BlockState cobble = ModBlocks.COBBLED_REGOLITH_STONE.get().defaultBlockState();
        for (int x = b[0]; x <= b[2]; x++) {
            for (int z = b[1]; z <= b[3]; z++) {
                int l = layers(p, x, z);
                if (l < 0) {
                    continue;
                }
                for (int y = f + 1; y <= f + l; y++) {
                    plan.clear(x, y, z);
                }
                plan.set(x, f, z, VillagePlan.hash(x, 0, z, 3) < 0.3 ? cobble : Blocks.SMOOTH_STONE.defaultBlockState());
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

        // the entrance: a spiral stair in a shaft, an airlock room on the surface, a tunnel to the cavern
        Direction toCavern = p.exit.getOpposite();
        int sx = p.shaftX;
        int sz = p.shaftZ;
        VillageParts.spiral(plan, sx, sz, topY, f, toCavern, Blocks.STONE_BRICKS.defaultBlockState());
        BlockState hull = VillageParts.hullPlating();
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState orange = Blocks.ORANGE_CONCRETE.defaultBlockState();
        for (int x = sx - 3; x <= sx + 3; x++) {
            for (int z = sz - 3; z <= sz + 3; z++) {
                boolean wall = Math.abs(x - sx) == 3 || Math.abs(z - sz) == 3;
                boolean corner = Math.abs(x - sx) == 3 && Math.abs(z - sz) == 3;
                boolean hole = Math.abs(x - sx) <= 1 && Math.abs(z - sz) <= 1;
                plan.column(x, z, topY - 1);
                if (!hole) {
                    plan.set(x, topY, z, wall ? hull : Blocks.SMOOTH_STONE.defaultBlockState());
                } else {
                    plan.clear(x, topY, z);
                }
                for (int y = topY + 1; y <= topY + 4; y++) {
                    plan.set(x, y, z, wall ? (corner ? orange : white) : VillagePlan.AIR);
                }
                plan.set(x, topY + 5, z, hole ? StructureBlocks.glass() : Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
            }
        }
        plan.set(sx + 1, topY + 4, sz + 1, VillageParts.lamp("ceiling"));
        plan.air.add((x, y, z) -> Math.abs(x - sx) <= 2 && Math.abs(z - sz) <= 2 && y > f && y <= topY + 4);
        // the lock on the side of the room that faces away from the cavern or anywhere else
        Direction lockDir = p.lockDir;
        VillageParts.lock(plan, sx + lockDir.getStepX() * 3, sz + lockDir.getStepZ() * 3, topY, lockDir, 4);
        for (int t = 0; t <= 4; t++) {
            for (int u = -2; u <= 2; u++) {
                Direction across = VillagePlan.right(lockDir);
                plan.column(sx + lockDir.getStepX() * (3 + t) + across.getStepX() * u, sz + lockDir.getStepZ() * (3 + t) + across.getStepZ() * u, topY - 1);
            }
        }
        // the tunnel from the shaft to the first cell of the cavern
        int mouthX = sx;
        int mouthZ = sz;
        Direction across = VillagePlan.right(toCavern);
        int t = 2;
        for (; t < 40; t++) {
            int cx = sx + toCavern.getStepX() * t;
            int cz = sz + toCavern.getStepZ() * t;
            if (layers(p, cx, cz) >= 4) {
                mouthX = cx;
                mouthZ = cz;
                break;
            }
            for (int u = -2; u <= 2; u++) {
                int wx = cx + across.getStepX() * u;
                int wz = cz + across.getStepZ() * u;
                for (int y = f + 1; y <= f + 5; y++) {
                    boolean wall = Math.abs(u) == 2 || y == f + 5;
                    plan.set(wx, y, wz, wall ? Blocks.STONE_BRICKS.defaultBlockState() : VillagePlan.AIR);
                }
                plan.set(wx, f, wz, Math.abs(u) == 2 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
            }
            if (t % 4 == 0) {
                plan.set(cx, f + 4, cz, VillageParts.glowBlock());
            }
        }
        final int tunnelEnd = t;
        plan.air.add((x, y, z) -> {
            int along = (x - sx) * toCavern.getStepX() + (z - sz) * toCavern.getStepZ();
            int lateral = (x - sx) * across.getStepX() + (z - sz) * across.getStepZ();
            return along >= 2 && along < tunnelEnd && Math.abs(lateral) <= 1 && y > f && y <= f + 4;
        });

        // the ground plan
        Layout lay = new Layout(random, plan, f, b[0], b[1], b[2], b[3], (x, z) -> layers(p, x, z) >= 5, (x, z) -> layers(p, x, z));
        int cx = VillagePlan.between(random, -4, 4);
        int cz = VillagePlan.between(random, -3, 3);
        int pr = VillagePlan.between(random, 4, 6);
        lay.plaza(cx, cz, pr);
        lay.connect(mouthX, mouthZ, cx, cz, 3);
        int arms = VillagePlan.between(random, 2, 3);
        List<Direction> dirs = new ArrayList<>(List.of(VillagePlan.HORIZONTAL));
        java.util.Collections.shuffle(dirs, random);
        for (int i = 0; i < arms; i++) {
            Direction d = dirs.get(i);
            lay.street(cx + d.getStepX() * pr, cz + d.getStepZ() * pr, d, 3, VillagePlan.between(random, 22, 40));
        }
        lay.branches(VillagePlan.between(random, 2, 4), 8, 18);
        List<VillageParts.Style> styles = List.of(VillageParts.stoneStyle(random), VillageParts.stoneStyle(random));
        int houses = lay.placeHouses(VillagePlan.between(random, 7, 12), styles, 25, 40, 55);
        lay.placeFields(VillagePlan.between(random, 1, 2), 5);
        // a pond
        if (random.nextInt(100) < 65 && !lay.street.isEmpty()) {
            for (int attempt = 0; attempt < 30; attempt++) {
                int[] cell = lay.street.get(random.nextInt(lay.street.size()));
                int px = cell[0] + VillagePlan.between(random, -9, 9);
                int pz = cell[1] + VillagePlan.between(random, -9, 9);
                int w = VillagePlan.between(random, 3, 5);
                int d = VillagePlan.between(random, 2, 4);
                if (lay.rectFree(px - w - 1, pz - d - 1, px + w + 1, pz + d + 1, 4)) {
                    lay.markRect(px - w - 1, pz - d - 1, px + w + 1, pz + d + 1, Layout.OTHER);
                    for (int x = px - w; x <= px + w; x++) {
                        for (int z = pz - d; z <= pz + d; z++) {
                            if ((double) (x - px) * (x - px) / (w * w) + (double) (z - pz) * (z - pz) / (d * d) <= 1.0) {
                                plan.set(x, f, z, Blocks.WATER.defaultBlockState());
                                plan.set(x, f - 1, z, Blocks.WATER.defaultBlockState());
                            }
                        }
                    }
                    plan.set(px + w + 1, f + 1, pz, Blocks.BARREL.defaultBlockState());
                    plan.spot(px + w + 1, f + 1, pz + 1, "villager:vanilla");
                    break;
                }
            }
        }
        lay.decorate(VillagePlan.between(random, 10, 18));
        lay.paint(VillageParts.path(random), VillageParts.plazaPath(random));
        VillageParts.fountain(plan, cx, cz, f, 1);
        plan.spot(cx + pr - 1, f + 1, cz, "villager:survivor");
        plan.spot(cx - pr + 1, f + 1, cz + 1, "villager:survivor");
        if (random.nextBoolean()) {
            plan.spot(cx, f + 1, cz + pr - 1, "villager:survivor");
        }
        // lamps hung from the roof over the fields
        for (int[] rect : lay.fieldRects) {
            for (int x = rect[0] + 1; x < rect[0] + rect[2]; x += 4) {
                for (int z = rect[1] + 1; z < rect[1] + rect[3]; z += 4) {
                    int l = layers(p, x, z);
                    if (l >= 4) {
                        plan.set(x, f + l, z, VillageParts.glowBlock());
                    }
                }
            }
        }
        // the light well over the plaza: a 7 x 7 shaft lined in white up to the lowest ground, an oculus of glass
        int ceil = f + layers(p, cx, cz) + 1;
        if (oculusTop > ceil + 1) {
            for (int x = cx - 3; x <= cx + 3; x++) {
                for (int z = cz - 3; z <= cz + 3; z++) {
                    boolean ring = Math.abs(x - cx) == 3 || Math.abs(z - cz) == 3;
                    for (int y = ceil; y <= oculusTop; y++) {
                        plan.set(x, y, z, ring ? white : (y == oculusTop ? StructureBlocks.glass() : VillagePlan.AIR));
                    }
                }
            }
            final int oc = ceil;
            final int ocx = cx;
            final int ocz = cz;
            final int top = oculusTop;
            plan.air.add((x, y, z) -> Math.abs(x - ocx) <= 2 && Math.abs(z - ocz) <= 2 && y >= oc && y < top);
        }
        VillageParts.stash(plan, random);
        plan.zones = lay.zoneMap();
        plan.notes.add("floorY " + f + " layersMax " + (p.heightMax - 1) + " houses " + houses);
        return plan;
    }
}
