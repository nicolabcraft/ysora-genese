package fr.galacticscience.gscore.intro;

import java.util.Random;

import org.slf4j.Logger;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.state.PlanetState;
import fr.galacticscience.gscore.wreck.WreckLifecycle;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Test of the camera rule of the crash cinematic ({@link CameraSite}) on the real terrain of a server world, with the very code the client
 * plays: {@code /gscore camera} (the eye of this world's crash, before and after the wreck is written) and {@code /gscore camera scan <n>}
 * (n random crash sites and headings around the spawn point, a third of the chunks pretended not to be loaded: they must never be read).
 * One line per command in the log, tagged {@code [GS-CAMERA]}.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class CameraProbe {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The camera shakes by a fraction of a block: the eye is tested at these offsets too. */
    private static final double[][] SHAKE = {{0, 0, 0}, {0.25, 0, 0}, {-0.25, 0, 0}, {0, 0.25, 0}, {0, -0.25, 0}, {0, 0, 0.25}, {0, 0, -0.25}};

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(GsCore.MOD_ID).requires(source -> source.hasPermission(2))
                .then(Commands.literal("camera")
                        .executes(CameraProbe::world)
                        .then(Commands.literal("scan").then(Commands.argument("count", IntegerArgumentType.integer(1, 500))
                                .executes(CameraProbe::scan)))));
    }

    /** The terrain of a server level; the chunks a test pretends are missing refuse to be read. */
    private static final class Probe implements CameraSite.Terrain {
        private final ServerLevel level;
        private final Random random;
        private final boolean hole;
        int reads;
        int forbidden;

        Probe(ServerLevel level, Random random, boolean hole) {
            this.level = level;
            this.random = random;
            this.hole = hole;
        }

        private boolean missing(int x, int z) {
            if (!hole) {
                return false;
            }
            long h = ((long) (x >> 4) * 341873128712L) ^ ((long) (z >> 4) * 132897987541L);
            h = (h ^ (h >>> 29)) * 0xBF58476D1CE4E5B9L;
            return Math.floorMod(h >>> 8, 3) == 0;
        }

        @Override
        public boolean loaded(int x, int z) {
            return !missing(x, z);
        }

        @Override
        public int top(int x, int z) {
            reads++;
            forbidden += missing(x, z) ? 1 : 0;
            return level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15) + 1;
        }

        @Override
        public boolean solid(int x, int y, int z) {
            reads++;
            forbidden += missing(x, z) ? 1 : 0;
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            return !state.isAir() && (!state.getCollisionShape(level, pos).isEmpty() || state.canOcclude());
        }

        @Override
        public int minY() {
            return level.getMinBuildHeight();
        }

        @Override
        public int maxY() {
            return level.getMaxBuildHeight();
        }
    }

    /** The eye of the crash of this world: planned wreck, then written wreck (the hulls and the crater are there). */
    private static int world(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        PlanetState state = PlanetState.get(source.getServer());
        BlockPos crash = state.getCrashPos();
        if (crash == null) {
            source.sendFailure(Component.literal("[GS-CAMERA] no crash site in this world"));
            return 0;
        }
        ServerLevel level = source.getServer().overworld();
        BlockPos dome = state.getDomePos();
        StringBuilder out = new StringBuilder("[GS-CAMERA] crash " + crash.toShortString() + " heading " + state.getCrashHeading());
        Probe terrain = new Probe(level, new Random(1), false);
        out.append(" | before: ").append(describe(terrain, crash, state.getCrashHeading(), dome));
        boolean domeFirst = WreckLifecycle.isDomePending();
        boolean domeWrote = WreckLifecycle.completeDome(source.getServer());
        out.append(" | dome pending before: ").append(domeFirst).append(", written now: ").append(domeWrote)
                .append(", wreck still pending: ").append(WreckLifecycle.isPending());
        boolean wrote = WreckLifecycle.completePending(source.getServer());
        out.append(" | wreck written now: ").append(wrote).append(" | after: ").append(describe(terrain, crash, state.getCrashHeading(), dome));
        LOGGER.info(out.toString());
        source.sendSuccess(() -> Component.literal(out.toString()), false);
        return 1;
    }

    private static String describe(Probe terrain, BlockPos crash, float heading, BlockPos dome) {
        CameraSite.Eye eye = CameraSite.choose(terrain, crash.getX(), crash.getY(), crash.getZ(), heading, dome != null,
                dome != null ? dome.getX() : 0, dome != null ? dome.getZ() : 0);
        if (eye == null) {
            return "no spot";
        }
        int ground = CameraSite.ground(terrain, (int) Math.floor(eye.x()), (int) Math.floor(eye.z()));
        boolean clear = true;
        for (double[] shake : SHAKE) {
            clear &= CameraSite.clear(terrain, eye.x() + shake[0], eye.y() + shake[1], eye.z() + shake[2]);
        }
        // the tick rule on the final state: the eye is already where the rule wants it
        double lifted = CameraSite.lift(terrain, eye.x(), eye.y(), eye.z());
        return String.format("eye (%.1f, %.1f, %.1f) ground around %d margin %.1f clear %s lift %.1f", eye.x(), eye.y(), eye.z(), ground,
                eye.y() - ground, clear, lifted);
    }

    /** n random sites: the eye must be clear with the shake, over the ground by the margin, and no missing chunk may be read. */
    private static int scan(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getServer().overworld();
        int count = IntegerArgumentType.getInteger(context, "count");
        Random random = new Random(20261204L);
        BlockPos spawn = level.getSharedSpawnPos();
        int placed = 0;
        int noSpot = 0;
        int inBlock = 0;
        int low = 0;
        int forbidden = 0;
        double minMargin = Double.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            int x = spawn.getX() + random.nextInt(1200) - 600;
            int z = spawn.getZ() + random.nextInt(1200) - 600;
            float heading = random.nextFloat() * 360.0F - 180.0F;
            int y = level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15) + 1;
            boolean dome = random.nextBoolean();
            Probe terrain = new Probe(level, random, i % 3 == 0);
            CameraSite.Eye eye = CameraSite.choose(terrain, x, y, z, heading, dome, x + random.nextInt(200) - 100, z + random.nextInt(200) - 100);
            forbidden += terrain.forbidden;
            if (eye == null) {
                noSpot++;
                continue;
            }
            placed++;
            Probe check = new Probe(level, random, false);
            for (double[] shake : SHAKE) {
                if (!CameraSite.clear(check, eye.x() + shake[0], eye.y() + shake[1], eye.z() + shake[2])) {
                    inBlock++;
                    break;
                }
            }
            double margin = eye.y() - CameraSite.ground(check, (int) Math.floor(eye.x()), (int) Math.floor(eye.z()));
            minMargin = Math.min(minMargin, margin);
            if (margin < CameraSite.MARGIN - 1.0E-6) {
                low++;
            }
        }
        String line = String.format("[GS-CAMERA] scan %d sites: %d placed, %d without a spot (chunks missing), %d eyes inside a block, %d under the margin, "
                + "%d reads of a missing chunk, smallest margin over the ground %.1f", count, placed, noSpot, inBlock, low, forbidden,
                minMargin == Double.MAX_VALUE ? 0.0 : minMargin);
        LOGGER.info(line);
        source.sendSuccess(() -> Component.literal(line), false);
        return placed;
    }

    private CameraProbe() {
    }
}
