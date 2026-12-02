package fr.galacticscience.gscore.wreck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import earth.terrarium.adastra.common.blocks.SlidingDoorBlock;
import earth.terrarium.adastra.common.blocks.properties.SlidingDoorPartProperty;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The airlock of the emergency module closes behind the player. Its two Ad Astra sliding doors stay open until clicked again, and
 * a player who walks in from the wreck and leaves both open opens the dome to the whole crater: the distributor then floods up to
 * 6000 blocks, burns four times the oxygen the collector makes, and the bubble dies within a minute (and the oaks with it).
 *
 * <p>A door of the airlock that has stood open for {@link #CLOSE_AFTER} ticks with nobody in its frame slides shut, and when both
 * doors stand open the one opened first shuts at once. Doors held open by redstone are left alone. Only the airlock of the module
 * is concerned; doors the players place elsewhere are theirs.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class AirlockDoors {
    private static final int CHECK_INTERVAL = 10;
    /** Ticks a door stays open before it closes by itself (4 seconds). */
    static final int CLOSE_AFTER = 80;
    /** How far from the spawn cell of the dome the doors are looked for (the outer one stands 11 blocks away). */
    private static final int SEARCH = 14;
    private static final int RETRY = 200;

    @Nullable
    private static BlockPos knownDome;
    private static List<BlockPos> doors = List.of();
    private static long lastSearch = Long.MIN_VALUE;
    /** Controller of each open door, with the game time it was first seen open. */
    private static final Map<BlockPos, Long> OPEN_SINCE = new HashMap<>();

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        long time = level.getGameTime();
        if (time % CHECK_INTERVAL != 0) {
            return;
        }
        BlockPos dome = PlanetState.get(level.getServer()).getDomePos();
        if (dome == null) {
            return;
        }
        if (!dome.equals(knownDome) || doors.isEmpty() && time - lastSearch >= RETRY) {
            knownDome = dome;
            lastSearch = time;
            OPEN_SINCE.clear();
            doors = find(level, dome);
        }
        for (BlockPos door : doors) {
            watch(level, door, time);
        }
        if (doors.size() >= 2 && OPEN_SINCE.size() >= 2) {
            interlock(level);
        }
    }

    /** Both doors open: the one opened first shuts at once (when its frame is clear), as in a real airlock. */
    private static void interlock(ServerLevel level) {
        BlockPos oldest = null;
        long oldestTime = Long.MAX_VALUE;
        for (Map.Entry<BlockPos, Long> entry : OPEN_SINCE.entrySet()) {
            if (entry.getValue() < oldestTime) {
                oldestTime = entry.getValue();
                oldest = entry.getKey();
            }
        }
        if (oldest == null) {
            return;
        }
        BlockState state = level.getBlockState(oldest);
        if (state.getBlock() instanceof SlidingDoorBlock && !someoneInFrame(level, oldest, state)) {
            close(level, oldest, state);
            OPEN_SINCE.remove(oldest);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        knownDome = null;
        doors = List.of();
        lastSearch = Long.MIN_VALUE;
        OPEN_SINCE.clear();
    }

    /** The controllers of the sliding doors met on a straight line from the spawn cell of the dome (the airlock axis). */
    public static List<BlockPos> find(ServerLevel level, BlockPos dome) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            List<BlockPos> found = new ArrayList<>();
            for (int step = 1; step <= SEARCH; step++) {
                BlockPos pos = dome.relative(direction, step);
                if (!level.isLoaded(pos)) {
                    return List.of();
                }
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof SlidingDoorBlock && state.getValue(SlidingDoorBlock.PART).isController()) {
                    found.add(pos);
                }
            }
            if (!found.isEmpty()) {
                return List.copyOf(found);
            }
        }
        return List.of();
    }

    private static void watch(ServerLevel level, BlockPos door, long time) {
        if (!level.isLoaded(door)) {
            return;
        }
        BlockState state = level.getBlockState(door);
        if (!(state.getBlock() instanceof SlidingDoorBlock) || !state.getValue(SlidingDoorBlock.OPEN)
                || state.getValue(SlidingDoorBlock.POWERED)) {
            OPEN_SINCE.remove(door);
            return;
        }
        long since = OPEN_SINCE.computeIfAbsent(door, key -> time);
        if (time - since < CLOSE_AFTER || someoneInFrame(level, door, state)) {
            return;
        }
        close(level, door, state);
        OPEN_SINCE.remove(door);
    }

    /** The frame of the door: three blocks wide (across its facing), three high, with half a block of margin. */
    private static boolean someoneInFrame(ServerLevel level, BlockPos door, BlockState state) {
        Direction across = state.getValue(SlidingDoorBlock.FACING).getClockWise();
        AABB frame = new AABB(door.relative(across, -1)).minmax(new AABB(door.relative(across, 1).above(2))).inflate(0.5);
        return !level.getEntitiesOfClass(LivingEntity.class, frame, LivingEntity::isAlive).isEmpty();
    }

    /** Shuts every part of the door, as a click on it does (the door plays its own sound). */
    static void close(ServerLevel level, BlockPos door, BlockState state) {
        setOpen(level, door, state, false);
    }

    /** Opens both doors of the airlock of the module, as a careless player would leave them (test command). Returns the doors opened. */
    public static int openAll(ServerLevel level, BlockPos dome) {
        int opened = 0;
        for (BlockPos door : find(level, dome)) {
            BlockState state = level.getBlockState(door);
            if (!state.getValue(SlidingDoorBlock.OPEN)) {
                setOpen(level, door, state, true);
                opened++;
            }
        }
        return opened;
    }

    private static void setOpen(ServerLevel level, BlockPos door, BlockState state, boolean open) {
        Direction across = state.getValue(SlidingDoorBlock.FACING).getClockWise();
        for (SlidingDoorPartProperty part : SlidingDoorPartProperty.values()) {
            BlockPos partPos = door.relative(across, part.xOffset()).above(part.yOffset());
            BlockState partState = level.getBlockState(partPos);
            if (partState.getBlock() instanceof SlidingDoorBlock && partState.getValue(SlidingDoorBlock.OPEN) != open) {
                level.setBlockAndUpdate(partPos, partState.setValue(SlidingDoorBlock.OPEN, open));
            }
        }
    }

    private AirlockDoors() {
    }
}
