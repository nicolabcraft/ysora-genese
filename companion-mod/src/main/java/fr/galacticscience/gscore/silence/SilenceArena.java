package fr.galacticscience.gscore.silence;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The arena of the Silence, built in code the first time anyone arrives in the dimension {@code gscore:silence}: a round
 * platform of dark stone, eight pillars, extinguished cyan patterns, the altar in the middle and an arch that leads back.
 * Everything is deterministic and unbreakable in survival. The final boss of the next milestone is summoned from the altar,
 * see {@link #altarPos(MinecraftServer)}.
 *
 * <pre>
 *   y = 64   floor (top of the platform, radius 32 around x 0, z 0)
 *   y = 65   the altar at 0, 65, 0 on a 3 x 3 dais; the arrival at 0, 65, 21 facing the altar; the arch at z = 26
 * </pre>
 */
public final class SilenceArena {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "silence"));

    /** Radius of the platform, in blocks. */
    public static final int RADIUS = 32;
    /** Height of the top layer of the platform. */
    public static final int FLOOR_Y = 64;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int ARCH_Z = 26;
    private static final int ARRIVAL_Z = 21;
    private static final int PILLAR_COUNT = 8;
    private static final int PILLAR_RADIUS = 22;
    private static final int PILLAR_HEIGHT = 12;
    /** Radius of the layers under the top two, from the third down: the platform narrows into a cone. */
    private static final int[] TAPER = {28, 23, 18, 13, 8, 4};

    /**
     * Where the boss of the Silence is summoned: the altar, in the dimension {@link #DIMENSION}. The same position every time,
     * whether or not the arena has been built yet.
     */
    public static BlockPos altarPos(MinecraftServer server) {
        return new BlockPos(0, FLOOR_Y + 1, 0);
    }

    /** Where a player arrives from the Rift: in front of the return arch, facing the altar. */
    public static BlockPos arrivalPos() {
        return new BlockPos(0, FLOOR_Y + 1, ARRIVAL_Z);
    }

    /** Builds the arena if nobody has yet. The first arrival (portal, command or teleport) does it. */
    public static void ensureBuilt(ServerLevel silence) {
        PlanetState state = PlanetState.get(silence.getServer());
        if (state.isSilenceBuilt()) {
            return;
        }
        int changed = build(silence);
        state.setSilenceBuilt(true);
        LOGGER.info("Arena of the Silence built: {} blocks, altar at {}", changed, altarPos(silence.getServer()));
    }

    /** Builds (or repairs) the whole arena. Returns the number of blocks that changed. */
    public static int build(ServerLevel level) {
        Builder builder = new Builder(level);
        platform(builder);
        for (int index = 0; index < PILLAR_COUNT; index++) {
            double angle = Math.toRadians(22.5 + 45.0 * index);
            pillar(builder, (int) Math.round(PILLAR_RADIUS * Math.cos(angle)), (int) Math.round(PILLAR_RADIUS * Math.sin(angle)));
        }
        arch(builder);
        builder.set(altarPos(level.getServer()), ModBlocks.SILENCE_ALTAR.get().defaultBlockState());
        return builder.changed;
    }

    private static void platform(Builder builder) {
        BlockState stone = ModBlocks.SILENT_STONE.get().defaultBlockState();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                double distance = Math.sqrt((double) x * x + (double) z * z);
                if (distance > RADIUS + 0.5) {
                    continue;
                }
                builder.set(new BlockPos(x, FLOOR_Y, z), isGlyph(x, z, distance) ? glyph() : stone);
                builder.set(new BlockPos(x, FLOOR_Y - 1, z), stone);
                for (int depth = 0; depth < TAPER.length; depth++) {
                    if (distance <= TAPER[depth]) {
                        builder.set(new BlockPos(x, FLOOR_Y - 2 - depth, z), stone);
                    }
                }
            }
        }
    }

    /** The extinguished patterns of the floor: a ring around the altar, a dashed ring, the rim and four spokes. */
    private static boolean isGlyph(int x, int z, double distance) {
        if (Math.abs(x) <= 1 && Math.abs(z) <= 1) {
            return true;
        }
        double turn = (Math.atan2(z, x) + Math.PI) / (2 * Math.PI);
        if (distance >= 7.0 && distance < 8.2) {
            return true;
        }
        if (distance >= 15.0 && distance < 16.2) {
            return (int) Math.floor(turn * 24) % 2 == 0;
        }
        if (distance >= 30.5) {
            return (int) Math.floor(turn * 36) % 3 != 0;
        }
        return (x == 0 || z == 0) && distance >= 9.0 && distance <= 29.0 && (Math.abs(x) + Math.abs(z)) % 3 != 0;
    }

    private static BlockState glyph() {
        return ModBlocks.SILENT_GLYPH.get().defaultBlockState();
    }

    private static void pillar(Builder builder, int centerX, int centerZ) {
        BlockState stone = ModBlocks.SILENT_STONE.get().defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= PILLAR_HEIGHT; dy++) {
                    boolean faceCentre = Math.abs(dx) + Math.abs(dz) == 1;
                    boolean band = dy % 3 == 0 && dy < PILLAR_HEIGHT;
                    builder.set(new BlockPos(centerX + dx, FLOOR_Y + dy, centerZ + dz), faceCentre && band ? glyph() : stone);
                }
                builder.set(new BlockPos(centerX + dx, FLOOR_Y + PILLAR_HEIGHT + 1, centerZ + dz), glyph());
            }
        }
    }

    /** The return arch: two stone posts, a lintel of glyphs and the Rift surface between them, along the X axis. */
    private static void arch(Builder builder) {
        BlockState stone = ModBlocks.SILENT_STONE.get().defaultBlockState();
        BlockState portal = ModBlocks.RIFT_PORTAL.get().defaultBlockState().setValue(RiftPortalBlock.AXIS, Direction.Axis.X);
        for (int dy = 1; dy <= 5; dy++) {
            builder.set(new BlockPos(-2, FLOOR_Y + dy, ARCH_Z), stone);
            builder.set(new BlockPos(2, FLOOR_Y + dy, ARCH_Z), stone);
        }
        for (int x = -2; x <= 2; x++) {
            builder.set(new BlockPos(x, FLOOR_Y + 5, ARCH_Z), x == 0 || Math.abs(x) == 1 ? glyph() : stone);
        }
        for (int x = -1; x <= 1; x++) {
            for (int dy = 1; dy <= 4; dy++) {
                builder.set(new BlockPos(x, FLOOR_Y + dy, ARCH_Z), portal);
            }
        }
    }

    /** Places blocks without neighbour updates and counts the ones that changed. */
    private static final class Builder {
        private final ServerLevel level;
        private int changed;

        private Builder(ServerLevel level) {
            this.level = level;
        }

        private void set(BlockPos pos, BlockState state) {
            if (!level.getBlockState(pos).equals(state)) {
                level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                changed++;
            }
        }
    }

    private SilenceArena() {
    }
}
