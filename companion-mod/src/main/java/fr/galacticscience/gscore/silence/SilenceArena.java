package fr.galacticscience.gscore.silence;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The arena of the Silence, built in code the first time anyone arrives in the dimension {@code gscore:silence}: a round
 * platform of dark stone, eight pillars, extinguished cyan patterns, the altar in the middle and an arch that leads back.
 * Everything is deterministic and unbreakable in survival. The Heart of the Silence is summoned from the altar, see
 * {@link #altarPos(MinecraftServer)}. Four of the eight pillars carry a stellar lantern on their top, and the edge of the
 * platform can collapse ring by ring during the fight, see {@link #collapseBand}; {@link #build} puts everything back.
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
    /** The four lanterns of phase 1, on every other pillar. */
    public static final int LANTERN_COUNT = 4;
    /** Width of a ring of the platform that collapses in phase 3, in blocks. */
    public static final int BAND_WIDTH = 3;
    /** Below this height a player has fallen off the platform. */
    public static final int VOID_Y = FLOOR_Y - 14;
    /** Where the Heart hovers: above the altar, in the middle of the arena. */
    public static final double CENTER_X = 0.5;
    public static final double CENTER_Z = 0.5;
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

    /** The point under the Heart, on the floor, as a vector. */
    public static Vec3 center() {
        return new Vec3(CENTER_X, FLOOR_Y + 1, CENTER_Z);
    }

    /** Horizontal centres of the eight pillars. */
    public static List<int[]> pillarCentres() {
        List<int[]> centres = new ArrayList<>();
        for (int index = 0; index < PILLAR_COUNT; index++) {
            double angle = Math.toRadians(22.5 + 45.0 * index);
            centres.add(new int[] {(int) Math.round(PILLAR_RADIUS * Math.cos(angle)), (int) Math.round(PILLAR_RADIUS * Math.sin(angle))});
        }
        return centres;
    }

    /** The spot of lantern {@code index} (0 to 3): on the top glyph of every other pillar. */
    public static BlockPos lanternPos(int index) {
        int[] centre = pillarCentres().get(index * 2);
        return new BlockPos(centre[0], FLOOR_Y + PILLAR_HEIGHT + 2, centre[1]);
    }

    /** Lights or puts out one lantern, putting it back in place if it is missing. Returns true if the block changed. */
    public static boolean setLantern(ServerLevel level, int index, boolean lit) {
        BlockPos pos = lanternPos(index);
        BlockState wanted = ModBlocks.STELLAR_LANTERN.get().defaultBlockState().setValue(StellarLanternBlock.LIT, lit);
        if (level.getBlockState(pos).equals(wanted)) {
            return false;
        }
        level.setBlock(pos, wanted, Block.UPDATE_ALL);
        return true;
    }

    public static boolean isLanternLit(ServerLevel level, int index) {
        BlockState state = level.getBlockState(lanternPos(index));
        return state.is(ModBlocks.STELLAR_LANTERN.get()) && state.getValue(StellarLanternBlock.LIT);
    }

    /** True for a player standing on the platform (or just fallen from it), alive and not a spectator. */
    public static boolean inArena(ServerPlayer player) {
        double dx = player.getX() - CENTER_X;
        double dz = player.getZ() - CENTER_Z;
        return player.level().dimension() == DIMENSION && player.isAlive() && !player.isSpectator()
                && player.getY() >= VOID_Y && dx * dx + dz * dz <= (RADIUS + 4.0) * (RADIUS + 4.0);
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
        for (int[] centre : pillarCentres()) {
            pillar(builder, centre[0], centre[1]);
        }
        for (int index = 0; index < LANTERN_COUNT; index++) {
            builder.set(lanternPos(index), ModBlocks.STELLAR_LANTERN.get().defaultBlockState());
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

    /** Number of the ring of the platform, from the rim inwards (0 is the rim), that a column at this distance belongs to. */
    public static int bandOf(double distance) {
        return (int) Math.floor((RADIUS + 0.5 - distance) / BAND_WIDTH);
    }

    /** The columns under a pillar stay standing when the platform collapses around them. */
    private static boolean isPillarColumn(int x, int z) {
        for (int[] centre : pillarCentres()) {
            if (Math.abs(x - centre[0]) <= 1 && Math.abs(z - centre[1]) <= 1) {
                return true;
            }
        }
        return false;
    }

    /**
     * Phase 3: the ring {@code band} (0 is the rim) of the platform falls: the silent stone of its columns, from the floor
     * down to the tip of the cone, becomes air. The pillars keep the column under them. Returns the number of blocks removed.
     * {@link #build} puts them back.
     */
    public static int collapseBand(ServerLevel level, int band) {
        int removed = 0;
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                double distance = Math.sqrt((double) x * x + (double) z * z);
                if (distance > RADIUS + 0.5 || bandOf(distance) != band || isPillarColumn(x, z)) {
                    continue;
                }
                for (int y = FLOOR_Y; y >= FLOOR_Y - 2 - TAPER.length; y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(ModBlocks.SILENT_STONE.get()) || state.is(ModBlocks.SILENT_GLYPH.get())) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        removed++;
                    }
                }
            }
        }
        return removed;
    }

    /** The warning before a collapse: a flickering ring on the floor, where the ring is about to go. */
    public static void warnBand(ServerLevel level, int band, ParticleOptions particle) {
        double radius = RADIUS + 0.5 - BAND_WIDTH * (band + 0.5);
        int points = (int) Math.ceil(radius * 3.0);
        for (int i = 0; i < points; i++) {
            double angle = 2.0 * Math.PI * i / points;
            level.sendParticles(particle, CENTER_X + Math.cos(angle) * radius, FLOOR_Y + 1.15, CENTER_Z + Math.sin(angle) * radius,
                    1, 0.6, 0.0, 0.6, 0.0);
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
