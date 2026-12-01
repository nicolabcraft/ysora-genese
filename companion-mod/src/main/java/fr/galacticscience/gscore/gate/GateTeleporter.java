package fr.galacticscience.gscore.gate;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPlatformFeature;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Decides where an entity that walks into an open gate arrives, and builds the return gate there when
 * there is none. Chunks are only touched where the entity lands and where the return gate stands.
 */
public final class GateTeleporter {
    /** Feet position of the vanilla End arrival: obsidian at y 48, air above. */
    private static final BlockPos END_PLATFORM = new BlockPos(100, 49, 0);
    /** Return gate layout: the controller stands this many blocks in front of the arrival spot, frame along X. */
    private static final int GATE_DISTANCE = 3;
    private static final int SEARCH_RADIUS = 16;
    private static final int SAFE_SEARCH_HEIGHT = 24;
    /** Dimensions with a ceiling (the Mantle): the search for a floor starts here, at the level of the lava sea. */
    private static final int LOWEST_SAFE_Y = 32;
    /** Blocks above the arrival spot that the gate and its clearing need. */
    private static final int GATE_CLEARANCE = 7;

    /** The transition for an entity inside the interior of an open gate, null if it cannot go. */
    @Nullable
    public static DimensionTransition destination(ServerLevel from, GateControllerBlockEntity gate, Entity entity) {
        MinecraftServer server = from.getServer();
        ResourceKey<Level> targetKey = gate.getTarget();
        ServerLevel to = targetKey == null ? null : server.getLevel(targetKey);
        if (to == null || !GateGeometry.frameComplete(from, gate.getBlockPos(), gate.getAxis())) {
            return null;
        }
        BlockPos controller = gate.getBlockPos();
        Direction normal = GateGeometry.normal(gate.getAxis());
        double offset = (entity.getX() - (controller.getX() + 0.5)) * normal.getStepX()
                + (entity.getZ() - (controller.getZ() + 0.5)) * normal.getStepZ();
        BlockPos originSpot = controller.relative(normal, offset >= 0 ? 2 : -2);

        BlockPos feet;
        float yaw;
        if (gate.isReturnGate()) {
            feet = makeSafe(to, returnTarget(to, gate, entity));
            yaw = Mth.wrapDegrees(entity.getYRot() + 180.0F);
        } else {
            if (entity instanceof ServerPlayer player) {
                GateData.get(server).rememberOrigin(player.getUUID(), GlobalPos.of(from.dimension(), originSpot));
            }
            feet = forwardArrival(to, from, controller, originSpot);
            yaw = yawTowards(feet, nearestGateCenter(to, feet, feet));
        }
        return new DimensionTransition(to, Vec3.atBottomCenterOf(feet), Vec3.ZERO, yaw, 0.0F,
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /** Where a return gate sends this entity: its own memory first, then where the gate leads, then the spawn. */
    private static BlockPos returnTarget(ServerLevel to, GateControllerBlockEntity gate, Entity entity) {
        if (entity instanceof ServerPlayer player) {
            GlobalPos remembered = GateData.get(to.getServer()).origin(player.getUUID());
            if (remembered != null && remembered.dimension() == to.dimension()) {
                return remembered.pos();
            }
        }
        if (gate.getHome() != null) {
            return gate.getHome();
        }
        return entity.adjustSpawnLocation(to, to.getSharedSpawnPos());
    }

    /** Feet position of the arrival in {@code to}, after finding or building the return gate. */
    private static BlockPos forwardArrival(ServerLevel to, ServerLevel from, BlockPos controller, BlockPos originSpot) {
        BlockPos point;
        if (to.dimension() == Level.END) {
            EndPlatformFeature.createEndPlatform(to, END_PLATFORM, true);
            point = END_PLATFORM;
        } else {
            double scale = DimensionType.getTeleportationScale(from.dimensionType(), to.dimensionType());
            point = to.getWorldBorder().clampToBounds(controller.getX() * scale, controller.getY(), controller.getZ() * scale);
        }

        Optional<BlockPos> existing = findReturnGate(to, point);
        if (existing.isPresent() && to.getBlockEntity(existing.get()) instanceof GateControllerBlockEntity gate) {
            return frontSpot(to, existing.get(), gate.getAxis());
        }
        BlockPos spot = to.dimension() == Level.END ? END_PLATFORM : findStanding(to, point.getX(), point.getZ());
        buildReturnGate(to, spot, from.dimension(), originSpot);
        return spot;
    }

    /** A registered return gate near the point that still stands, open, with a complete frame. Stale entries are dropped. */
    private static Optional<BlockPos> findReturnGate(ServerLevel level, BlockPos point) {
        GateData data = GateData.get(level.getServer());
        int radius = GateConfig.RETURN_GATE_SEARCH_RADIUS.get();
        while (true) {
            Optional<BlockPos> candidate = data.nearestReturnGate(level.dimension(), point, radius);
            if (candidate.isEmpty()) {
                return candidate;
            }
            BlockPos pos = candidate.get();
            if (level.getBlockEntity(pos) instanceof GateControllerBlockEntity gate && gate.isActive() && gate.isReturnGate()
                    && GateGeometry.frameComplete(level, pos, gate.getAxis())) {
                return candidate;
            }
            data.removeReturnGate(level.dimension(), pos);
        }
    }

    private static Vec3 nearestGateCenter(ServerLevel level, BlockPos feet, BlockPos fallback) {
        Optional<BlockPos> gate = GateData.get(level.getServer()).nearestReturnGate(level.dimension(), feet, 8);
        return Vec3.atCenterOf(gate.orElse(fallback.relative(Direction.SOUTH, GATE_DISTANCE)));
    }

    private static float yawTowards(BlockPos from, Vec3 target) {
        return (float) (Mth.atan2(-(target.x - (from.getX() + 0.5)), target.z - (from.getZ() + 0.5)) * (180.0F / Math.PI));
    }

    /** The spot in front of an existing gate where an arrival stands: two blocks from the controller. */
    private static BlockPos frontSpot(ServerLevel level, BlockPos controller, Direction.Axis axis) {
        Direction normal = GateGeometry.normal(axis);
        BlockPos back = controller.relative(normal, -2);
        BlockPos front = controller.relative(normal, 2);
        return !standable(level, back) && standable(level, front) ? front : back;
    }

    /** A spot an entity can stand on at this position or close to it; the floor is made if nothing fits. */
    private static BlockPos makeSafe(ServerLevel level, BlockPos feet) {
        if (standable(level, feet)) {
            return feet;
        }
        for (int step = 1; step <= SAFE_SEARCH_HEIGHT; step++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                BlockPos candidate = feet.above(step * sign);
                if (level.isInWorldBounds(candidate) && standable(level, candidate)) {
                    return candidate;
                }
            }
        }
        level.setBlock(feet.below(), padBlock(level).defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(feet, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(feet.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        return feet;
    }

    private static boolean passable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty()
                && !state.is(BlockTags.FIRE) && !state.is(Blocks.SWEET_BERRY_BUSH);
    }

    /** Solid dry floor under the feet, room for the body, nothing that hurts. */
    private static boolean standable(ServerLevel level, BlockPos feet) {
        BlockPos floor = feet.below();
        BlockState below = level.getBlockState(floor);
        return below.isFaceSturdy(level, floor, Direction.UP) && below.getFluidState().isEmpty()
                && !below.is(Blocks.MAGMA_BLOCK) && !below.is(BlockTags.FIRE)
                && passable(level, feet) && passable(level, feet.above());
    }

    /** The first standable spot found in rings around the column, closest first. */
    private static BlockPos findStanding(ServerLevel level, int centerX, int centerZ) {
        for (int radius = 0; radius <= SEARCH_RADIUS; radius += 2) {
            for (int dx = -radius; dx <= radius; dx += 2) {
                for (int dz = -radius; dz <= radius; dz += 2) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    int x = centerX + dx;
                    int z = centerZ + dz;
                    if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, level.getMinBuildHeight(), z))) {
                        continue;
                    }
                    int y = standingHeight(level, x, z);
                    if (y != Integer.MIN_VALUE) {
                        return new BlockPos(x, y, z);
                    }
                }
            }
        }
        int y = level.dimensionType().hasCeiling()
                ? level.getSeaLevel() + 8
                : Math.max(level.getSeaLevel() + 1, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centerX, centerZ));
        return new BlockPos(centerX, y, centerZ);
    }

    /** Height of the feet of a standable spot in this column, {@link Integer#MIN_VALUE} if there is none. */
    private static int standingHeight(ServerLevel level, int x, int z) {
        if (level.dimensionType().hasCeiling()) {
            // Search from the bottom up: the lowest safe floor above the lava sea, not the first one under the roof.
            int top = Math.min(level.getMaxBuildHeight(), level.dimensionType().logicalHeight()) - GATE_CLEARANCE - 2;
            for (int y = Math.max(LOWEST_SAFE_Y, level.getMinBuildHeight() + 1); y <= top; y++) {
                if (standable(level, new BlockPos(x, y, z))) {
                    return y;
                }
            }
            return Integer.MIN_VALUE;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        boolean fits = y + GATE_CLEARANCE < level.getMaxBuildHeight();
        return fits && standable(level, new BlockPos(x, y, z)) ? y : Integer.MIN_VALUE;
    }

    private static Block padBlock(ServerLevel level) {
        if (level.dimension() == Level.END) {
            return Blocks.OBSIDIAN;
        }
        return level.dimension() == Level.NETHER ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.STONE_BRICKS;
    }

    /**
     * Builds a return gate: a floor where there is none, a cleared box, the frame along X with its
     * controller {@link #GATE_DISTANCE} blocks south of the arrival spot, already open towards the origin.
     */
    private static void buildReturnGate(ServerLevel level, BlockPos spot, ResourceKey<Level> origin, BlockPos originSpot) {
        BlockState pad = padBlock(level).defaultBlockState();
        for (int x = spot.getX() - 4; x <= spot.getX() + 4; x++) {
            for (int z = spot.getZ() - 1; z <= spot.getZ() + GATE_DISTANCE + 1; z++) {
                BlockPos floor = new BlockPos(x, spot.getY() - 1, z);
                BlockState state = level.getBlockState(floor);
                if (!state.isFaceSturdy(level, floor, Direction.UP) || !state.getFluidState().isEmpty()) {
                    level.setBlock(floor, pad, Block.UPDATE_CLIENTS);
                }
            }
        }
        for (int x = spot.getX() - 3; x <= spot.getX() + 3; x++) {
            for (int y = spot.getY(); y < spot.getY() + GATE_CLEARANCE; y++) {
                for (int z = spot.getZ() - 1; z <= spot.getZ() + GATE_DISTANCE + 1; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        BlockPos controller = spot.relative(Direction.SOUTH, GATE_DISTANCE);
        BlockState frame = ModBlocks.GATE_FRAME.get().defaultBlockState();
        for (BlockPos pos : GateGeometry.frame(controller, Direction.Axis.X)) {
            level.setBlock(pos, frame, Block.UPDATE_CLIENTS);
        }
        level.setBlock(controller, ModBlocks.GATE_CONTROLLER.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(controller) instanceof GateControllerBlockEntity gate) {
            gate.open(level, Direction.Axis.X, origin, originSpot, true);
        }
        GateData.get(level.getServer()).addReturnGate(level.dimension(), controller);
    }

    private GateTeleporter() {
    }
}
