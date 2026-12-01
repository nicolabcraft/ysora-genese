package fr.galacticscience.gscore.core;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Keeps track of the one Genesis Core of the planet, which can only stand in the overworld. */
public final class CoreSite {
    public enum Refusal {
        NOT_OVERWORLD,
        ALREADY_PLACED
    }

    /** Why a core cannot stand at this position, null if it can. */
    @Nullable
    public static Refusal refusal(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) {
            return Refusal.NOT_OVERWORLD;
        }
        GlobalPos existing = existing(level.getServer());
        return existing != null && !existing.equals(GlobalPos.of(level.dimension(), pos)) ? Refusal.ALREADY_PLACED : null;
    }

    /** Registers the core at this position. Returns false and changes nothing if {@link #refusal} says no. */
    public static boolean claim(ServerLevel level, BlockPos pos) {
        if (refusal(level, pos) != null) {
            return false;
        }
        PlanetState.get(level.getServer()).setCorePos(GlobalPos.of(level.dimension(), pos));
        return true;
    }

    /** Frees the slot if the core standing at this position was the registered one. */
    public static void release(ServerLevel level, BlockPos pos) {
        PlanetState state = PlanetState.get(level.getServer());
        if (GlobalPos.of(level.dimension(), pos).equals(state.getCorePos())) {
            state.setCorePos(null);
        }
    }

    /** Position of the registered core. A registration whose core is gone is forgotten. */
    @Nullable
    public static GlobalPos existing(MinecraftServer server) {
        PlanetState state = PlanetState.get(server);
        GlobalPos registered = state.getCorePos();
        if (registered != null && !stillStands(server, registered)) {
            state.setCorePos(null);
            return null;
        }
        return registered;
    }

    /** A core in a chunk that is not loaded is assumed to still be there. */
    private static boolean stillStands(MinecraftServer server, GlobalPos registered) {
        ServerLevel level = server.getLevel(registered.dimension());
        if (level == null) {
            return false;
        }
        return !level.isLoaded(registered.pos()) || level.getBlockState(registered.pos()).is(ModBlocks.GENESIS_CORE.get());
    }

    private CoreSite() {
    }
}
