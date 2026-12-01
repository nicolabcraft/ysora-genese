package fr.galacticscience.gscore.boss;

import java.util.ArrayList;
import java.util.List;

import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.api.GenesisStage;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Geometry of the arena, the conditions of a summoning and the summoning itself (beacon and test command alike). */
public final class GuardianArena {
    public static final int PILLAR_COUNT = 4;
    public static final int PILLAR_HEIGHT = 4;
    /** The arena must be free from the block above the beacon up to this many blocks above it. */
    public static final int ARENA_HEIGHT = 5;
    /** Players this close to the beacon, or to the Guardian, hear and see the fight. */
    public static final int NEWS_RADIUS = 64;

    /** Distance of the pillars from the centre, kept inside the free arena. */
    public static int pillarRadius() {
        return Math.min(9, GuardianConfig.ARENA_FREE_RADIUS.get() - 3);
    }

    /** Bottom block of each pillar: the surface at four points of the ring, at 45 degrees from the axes. */
    public static List<BlockPos> pillarBases(ServerLevel level, BlockPos center) {
        List<BlockPos> bases = new ArrayList<>();
        int radius = pillarRadius();
        for (int i = 0; i < PILLAR_COUNT; i++) {
            double angle = Math.PI / 4.0 + i * Math.PI / 2.0;
            int x = center.getX() + (int) Math.round(Math.cos(angle) * radius);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * radius);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            bases.add(new BlockPos(x, Math.max(level.getMinBuildHeight() + 1, y), z));
        }
        return bases;
    }

    /** What stops a summoning, as translated lines. An empty list means everything is in place. */
    public static List<Component> problems(ServerLevel level, BlockPos beacon) {
        List<Component> lines = new ArrayList<>();
        int stage = GenesisApi.getStage(level.getServer());
        int minStage = GuardianConfig.MIN_STAGE.get();
        if (stage < minStage) {
            lines.add(Component.translatable("message.gscore.beacon.stage", minStage, GenesisStage.displayName(minStage), stage));
        }
        if (level.dimension() != Level.OVERWORLD) {
            lines.add(Component.translatable("message.gscore.beacon.dimension"));
        }
        if (!level.canSeeSky(beacon.above())) {
            lines.add(Component.translatable("message.gscore.beacon.sky"));
        }
        int radius = GuardianConfig.ARENA_FREE_RADIUS.get();
        int blocked = 0;
        BlockPos first = null;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                for (int dy = 1; dy <= ARENA_HEIGHT; dy++) {
                    cursor.set(beacon.getX() + dx, beacon.getY() + dy, beacon.getZ() + dz);
                    if (!isFree(level, cursor)) {
                        blocked++;
                        if (first == null) {
                            first = cursor.immutable();
                        }
                    }
                }
            }
        }
        if (blocked > 0) {
            lines.add(Component.translatable("message.gscore.beacon.arena", radius, ARENA_HEIGHT, blocked,
                    first.getX(), first.getY(), first.getZ()));
        }
        if (isGuardianAlive(level, beacon)) {
            lines.add(Component.translatable("message.gscore.beacon.already"));
        }
        return lines;
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return true;
        }
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced() || state.getCollisionShape(level, pos).isEmpty();
    }

    /** A living Guardian anywhere near this spot: there is only one fight at a time. */
    public static boolean isGuardianAlive(ServerLevel level, BlockPos pos) {
        AABB area = new AABB(pos).inflate(GuardianConfig.LEASH_RADIUS.get() * 2.0 + 16.0);
        return !level.getEntitiesOfClass(CraterGuardian.class, area, guardian -> guardian.isAlive()).isEmpty();
    }

    public static int countPlayers(ServerLevel level, BlockPos center) {
        AABB area = new AABB(center).inflate(GuardianConfig.LEASH_RADIUS.get(), 16.0, GuardianConfig.LEASH_RADIUS.get());
        return Math.max(1, level.getEntitiesOfClass(Player.class, area, EntitySelector.NO_SPECTATORS).size());
    }

    /**
     * Brings the Guardian into the world at the centre of the arena: pillars, health for the players
     * present, bar. The same path serves the beacon and {@code /gscore guardian summon}.
     */
    public static CraterGuardian summon(ServerLevel level, BlockPos center) {
        CraterGuardian guardian = ModEntities.CRATER_GUARDIAN.get().create(level);
        guardian.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        guardian.initArena(level, center, countPlayers(level, center));
        guardian.finalizeSpawn(level, level.getCurrentDifficultyAt(center), MobSpawnType.EVENT, null);
        level.addFreshEntity(guardian);
        return guardian;
    }

    /** Sends a translated line to every player who can see the fight. */
    public static void tell(ServerLevel level, BlockPos near, Component message) {
        double radius = NEWS_RADIUS;
        for (Player player : level.players()) {
            if (player.distanceToSqr(near.getX() + 0.5, near.getY(), near.getZ() + 0.5) <= radius * radius) {
                player.sendSystemMessage(message);
            }
        }
    }

    public static boolean isPillar(BlockState state) {
        return state.is(ModBlocks.REGOLITH_PILLAR.get());
    }

    private GuardianArena() {
    }

    static double sq(double value) {
        return Mth.square(value);
    }
}
