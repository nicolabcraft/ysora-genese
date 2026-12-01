package fr.galacticscience.gscore.engine;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Keeps track of the one Stellar Engine of the planet: overworld only, planet at the required stage. */
public final class EngineSite {
    public enum Refusal {
        NOT_OVERWORLD,
        STAGE_TOO_LOW,
        ALREADY_PLACED
    }

    /** Why an engine cannot stand at this position, null if it can. */
    @Nullable
    public static Refusal refusal(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) {
            return Refusal.NOT_OVERWORLD;
        }
        if (!StellarEngine.stageReached(level.getServer())) {
            return Refusal.STAGE_TOO_LOW;
        }
        GlobalPos existing = existing(level.getServer());
        return existing != null && !existing.equals(GlobalPos.of(level.dimension(), pos)) ? Refusal.ALREADY_PLACED : null;
    }

    /** Registers the engine at this position. Returns false and changes nothing if {@link #refusal} says no. */
    public static boolean claim(ServerLevel level, BlockPos pos) {
        if (refusal(level, pos) != null) {
            return false;
        }
        PlanetState.get(level.getServer()).setEnginePos(GlobalPos.of(level.dimension(), pos.immutable()));
        return true;
    }

    /** True if the engine standing at this position is the registered one. */
    public static boolean isRegistered(ServerLevel level, BlockPos pos) {
        return GlobalPos.of(level.dimension(), pos).equals(PlanetState.get(level.getServer()).getEnginePos());
    }

    /** Frees the slot if the engine standing at this position was the registered one. */
    public static void release(ServerLevel level, BlockPos pos) {
        PlanetState state = PlanetState.get(level.getServer());
        if (GlobalPos.of(level.dimension(), pos).equals(state.getEnginePos())) {
            state.setEnginePos(null);
        }
    }

    /** Position of the registered engine. A registration whose block is gone is forgotten. */
    @Nullable
    public static GlobalPos existing(MinecraftServer server) {
        PlanetState state = PlanetState.get(server);
        GlobalPos registered = state.getEnginePos();
        if (registered != null && !stillStands(server, registered)) {
            state.setEnginePos(null);
            return null;
        }
        return registered;
    }

    /** An engine in a chunk that is not loaded is assumed to still be there. */
    private static boolean stillStands(MinecraftServer server, GlobalPos registered) {
        ServerLevel level = server.getLevel(registered.dimension());
        if (level == null) {
            return false;
        }
        return !level.isLoaded(registered.pos())
                || level.getBlockState(registered.pos()).is(ModBlocks.STELLAR_ENGINE_CORE.get());
    }

    private EngineSite() {
    }
}
