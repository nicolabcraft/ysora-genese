package fr.galacticscience.gscore.wreck;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import earth.terrarium.adastra.api.events.AdAstraEvents;
import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * The fires of a ship that has just crashed. A fire burns on a block that burns for ever (netherrack, magma block: the infiniburn tag of
 * the dimension), hidden in the ground or in the floor, so it never spreads to the hull (concrete, iron and stone do not catch) and
 * never eats the furniture (no flammable block is used in the wreck, see {@link WreckInterior}). They stand around and on the pieces and
 * in the crater, never on the wake cell, in the aisle of a piece or on the way to the emergency module.
 *
 * <p>The overworld of Ysora is airless (Ad Astra): its random tick puts out every fire and every campfire within seconds. {@link
 * #environmentTick} spares the fires that stand on fuel for a few minutes, so that the wreck still burns when the player wakes up, and
 * lets them go out one after the other afterwards: a fire that has aged out is put out with one chance in four each time the tick finds it,
 * the others start again.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class WreckFire {
    /** Out of ten, the share of fires that stand on netherrack (the others on a magma block, which glows through the flames). */
    private static final double NETHERRACK = 0.6;
    /** Radius around the wake cell where nothing burns, and distance to the way to the module. */
    private static final double WAKE_CLEAR = 18.0;
    private static final double ROUTE_BAND = 15.0;
    private static final double ROUTE_BEYOND = 12.0;
    /** Cosine of the angle (from the direction of the module) under which a column is on the side that faces the module. */
    private static final double FACING = 0.15;

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> AdAstraEvents.EnvironmentTickEvent.register(WreckFire::environmentTick));
    }

    /**
     * Listener of {@code EnvironmentTickEvent}: false spares the block. A fire on a block that burns for ever is spared while it is
     * young, then put out with one chance in four each time it is found old (the others start again); a lit campfire on hay or on fuel
     * (a signal fire) is put out with one chance in 24. Anything else keeps the rule of the planet.
     */
    private static boolean environmentTick(ServerLevel level, BlockPos pos, BlockState state, short temperature) {
        if (state.getBlock() instanceof FireBlock) {
            if (!level.getBlockState(pos.below()).is(level.dimensionType().infiniburn())) {
                return true;
            }
            if (state.getValue(FireBlock.AGE) < 15) {
                return false;
            }
            if (level.random.nextInt(4) == 0) {
                return true;
            }
            level.setBlock(pos, state.setValue(FireBlock.AGE, 0), Block.UPDATE_CLIENTS);
            return false;
        }
        if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) {
            BlockState below = level.getBlockState(pos.below());
            return !(below.is(Blocks.HAY_BLOCK) || below.is(level.dimensionType().infiniburn())) || level.random.nextInt(24) == 0;
        }
        return true;
    }

    // ------------------------------------------------------------------ placing the fires

    private final WreckBuilder b;
    private final WreckPlan plan;
    private final WreckInterior interior;
    private final BlockPos wake;
    @Nullable
    private final BlockPos pad;
    private final List<BlockPos> fires = new ArrayList<>();

    WreckFire(WreckBuilder builder, WreckInterior interior, BlockPos wake, @Nullable BlockPos pad) {
        this.b = builder;
        this.plan = builder.plan;
        this.interior = interior;
        this.wake = wake;
        this.pad = pad;
    }

    /** The cells where a fire stands (feet level), for the logs. */
    List<BlockPos> fires() {
        return fires;
    }

    /**
     * Fires around the pieces and in the crater, a few in the hollow of each piece (the torn end, the engine room, the hold), and two more
     * smoke columns from signal fires, so that the wreck smokes from far away.
     */
    void place(WreckSection main, WreckSection rear) {
        // inside: along the flanks of the engine room and of the hold, out of the aisle
        // (the section the player wakes in stays clear: its torn end is the way out)
        for (int i = 0; i < 8; i++) {
            interiorFire(rear, 11.0 + b.random.nextDouble() * 12.0, side(i) * (3.2 + b.random.nextDouble() * 1.2));
        }
        // outside: along both pieces, on both sides, near the torn ends, and in the crater
        for (WreckSection s : List.of(main, rear)) {
            for (int i = 0; i < 60; i++) {
                double t = -3.0 + b.random.nextDouble() * (s.length + 6.0);
                double rs = side(i) * (6.5 + b.random.nextDouble() * 5.0);
                Vec3 p = s.at(t, rs, 0);
                groundFire(Mth.floor(p.x), Mth.floor(p.z));
            }
        }
        for (int i = 0; i < 80; i++) {
            double angle = b.random.nextDouble() * Math.PI * 2;
            double distance = 4 + b.random.nextDouble() * 15;
            groundFire(b.cx + (int) Math.round(Math.cos(angle) * distance), b.cz + (int) Math.round(Math.sin(angle) * distance));
        }
        // signal fires: one at the nose, one at the stern
        for (WreckSection s : List.of(main, rear)) {
            Vec3 p = s.at(s.length * (s == main ? 0.85 : 0.2), s == main ? 9.0 : -9.0, 0);
            int[] spot = b.findFree(Mth.floor(p.x), Mth.floor(p.z), 9);
            if (spot != null && clearOfWay(spot[0], spot[1])) {
                b.buildVent(spot[0], spot[1]);
            }
        }
    }

    private static int side(int i) {
        return (i & 1) == 0 ? 1 : -1;
    }

    /**
     * True when the column is out of the way from the wake cell to the module. The player does not walk the straight line: the hull and
     * the crater send the way round, and it often leaves the wreck by the torn end behind the wake cell. So three things stay clear:
     * the disc of {@link #WAKE_CLEAR} blocks round the wake cell, the whole half of the plane that faces the module (the way goes through
     * it whatever the terrain does), and a band of {@link #ROUTE_BAND} blocks on each side of the line to the module. Fires burn on the
     * other half, all round the pieces and in the far half of the crater.
     */
    private boolean clearOfWay(int x, int z) {
        double dx = x + 0.5 - (wake.getX() + 0.5);
        double dz = z + 0.5 - (wake.getZ() + 0.5);
        double distance = Math.hypot(dx, dz);
        if (distance < WAKE_CLEAR) {
            return false;
        }
        if (pad == null) {
            return true;
        }
        double ex = pad.getX() - wake.getX();
        double ez = pad.getZ() - wake.getZ();
        double length = Math.hypot(ex, ez);
        if (length < 1.0) {
            return true;
        }
        double along = (dx * ex + dz * ez) / length;
        double lateral = Math.abs(dx * ez - dz * ex) / length;
        boolean facing = along / distance > FACING && along <= length + ROUTE_BEYOND;
        boolean band = lateral < ROUTE_BAND && along > -ROUTE_BEYOND && along <= length + ROUTE_BEYOND;
        return !facing && !band;
    }

    /** A fire on the ground at the column, on the hidden fuel that replaces the top block. Not on the hull, the debris or the module. */
    private void groundFire(int x, int z) {
        if (!b.free(x, z) || !clearOfWay(x, z)) {
            return;
        }
        int g = b.groundAt(x, z);
        if (g + 2 >= b.level.getMaxBuildHeight() || !plan.get(x, g + 1, z).isAir() || !plan.get(x, g + 2, z).isAir() || !safeAround(x, g + 1, z)) {
            return;
        }
        light(x, g, z);
        b.occupied.add(BlockPos.asLong(x, 0, z));
    }

    /** A fire on the floor of a piece (the floor block becomes the fuel), clear of the aisle and of the wake cell. */
    private void interiorFire(WreckSection s, double t, double rs) {
        WreckInterior.Spot spot = interior.spot(s, t, rs);
        if (spot == null || Math.abs(rs) < WreckInterior.AISLE + 1.0 || !clearOfWay(spot.x(), spot.z()) || !safeAround(spot.x(), spot.y(), spot.z())) {
            return;
        }
        light(spot.x(), spot.y() - 1, spot.z());
    }

    /** True when no flammable block touches the cell or the cells around it: nothing the fire could catch. */
    private boolean safeAround(int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (plan.get(x + dx, y + dy, z + dz).getFlammability(b.level, new BlockPos(x + dx, y + dy, z + dz), Direction.UP) > 0) {
                        return false;
                    }
                }
            }
        }
        return plan.get(x, y, z).isAir();
    }

    private void light(int x, int y, int z) {
        boolean netherrack = b.hash(x, y, z, 81) < NETHERRACK;
        plan.put(x, y, z, (netherrack ? Blocks.NETHERRACK : Blocks.MAGMA_BLOCK).defaultBlockState());
        plan.put(x, y + 1, z, Blocks.FIRE.defaultBlockState());
        fires.add(new BlockPos(x, y + 1, z));
    }
}
