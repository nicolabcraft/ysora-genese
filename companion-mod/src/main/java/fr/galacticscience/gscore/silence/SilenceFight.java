package fr.galacticscience.gscore.silence;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModEntities;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The bookkeeping of the fight against the Heart of the Silence: who is in the arena, the summoning scene at the altar
 * (ten seconds, kept in the planet state so that a restart does not lose it), the chunks held loaded while the fight lasts
 * and the check that a fight marked as running still has its Heart.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SilenceFight {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The platform spans the chunks -2 to 2 on both axes. */
    private static final int CHUNK_MIN = -2;
    private static final int CHUNK_MAX = 2;
    private static final int MISSING_LIMIT = 15;

    /** The chunks stay loaded for ten seconds after a fight: the Heart finishes dying and its loot lies there. */
    private static final int RELEASE_DELAY_TICKS = 200;

    private static int missing;
    private static long releaseAtTick = -1;

    @Nullable
    public static ServerLevel silence(MinecraftServer server) {
        return server.getLevel(SilenceArena.DIMENSION);
    }

    /** Living players who stand in the arena. */
    public static List<ServerPlayer> arenaPlayers(ServerLevel silence) {
        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer player : silence.players()) {
            if (SilenceArena.inArena(player)) {
                players.add(player);
            }
        }
        return players;
    }

    /** Tells everybody who is in the dimension of the Silence. */
    public static void tell(ServerLevel silence, Component message) {
        for (ServerPlayer player : silence.players()) {
            player.sendSystemMessage(message);
        }
    }

    public static AABB arenaBox() {
        return new AABB(SilenceArena.CENTER_X, SilenceArena.FLOOR_Y, SilenceArena.CENTER_Z, SilenceArena.CENTER_X, SilenceArena.FLOOR_Y + 30,
                SilenceArena.CENTER_Z).inflate(SilenceArena.RADIUS + 12.0, 40.0, SilenceArena.RADIUS + 12.0);
    }

    @Nullable
    public static SilenceHeart findHeart(ServerLevel silence) {
        List<SilenceHeart> hearts = silence.getEntitiesOfClass(SilenceHeart.class, arenaBox(), SilenceHeart::isAlive);
        return hearts.isEmpty() ? null : hearts.get(0);
    }

    /** Keeps the chunks of the arena loaded, so that the fight goes on (and ends) with nobody there. */
    public static void setForced(ServerLevel silence, boolean forced) {
        for (int x = CHUNK_MIN; x <= CHUNK_MAX; x++) {
            for (int z = CHUNK_MIN; z <= CHUNK_MAX; z++) {
                silence.setChunkForced(x, z, forced);
            }
        }
    }

    public static boolean isBusy(MinecraftServer server) {
        PlanetState state = PlanetState.get(server);
        return state.isFightActive() || state.getRitualTicks() > 0;
    }

    /** The fight is over, won or lost: nothing is running any more. */
    public static void endFight(MinecraftServer server) {
        PlanetState state = PlanetState.get(server);
        state.setFightActive(false);
        state.setRitualTicks(0);
        missing = 0;
        releaseAtTick = server.getTickCount() + RELEASE_DELAY_TICKS;
    }

    /**
     * Starts the summoning scene at the altar. False if a fight or a scene is already running or the dimension is missing,
     * in which case nothing changes.
     */
    public static boolean startRitual(MinecraftServer server) {
        ServerLevel silence = silence(server);
        if (silence == null || isBusy(server)) {
            return false;
        }
        PlanetState state = PlanetState.get(server);
        SilenceArena.ensureBuilt(silence);
        prepare(silence, state);
        state.setRitualTicks(SilenceConfig.RITUAL_SECONDS.get() * 20);
        LOGGER.info("[gscore] Summoning scene of the Heart of the Silence starts: {} s, level {}",
                SilenceConfig.RITUAL_SECONDS.get(), state.getSilenceLevel());
        tell(silence, Component.translatable("message.gscore.silence.ritual_start"));
        return true;
    }

    /** The Heart at once, without the scene. Null if a fight is already running or the dimension is missing. */
    @Nullable
    public static SilenceHeart summonNow(MinecraftServer server) {
        ServerLevel silence = silence(server);
        if (silence == null || isBusy(server)) {
            return null;
        }
        PlanetState state = PlanetState.get(server);
        SilenceArena.ensureBuilt(silence);
        prepare(silence, state);
        return spawn(silence, state);
    }

    private static void prepare(ServerLevel silence, PlanetState state) {
        releaseAtTick = -1;
        state.setFightActive(true);
        setForced(silence, true);
        for (int index = 0; index < SilenceArena.LANTERN_COUNT; index++) {
            SilenceArena.setLantern(silence, index, false);
        }
    }

    private static SilenceHeart spawn(ServerLevel silence, PlanetState state) {
        SilenceHeart heart = ModEntities.SILENCE_HEART.get().create(silence);
        heart.moveTo(SilenceArena.CENTER_X, SilenceArena.FLOOR_Y + 3.5, SilenceArena.CENTER_Z, 0.0F, 0.0F);
        heart.initFight(silence, state.getSilenceLevel(), arenaPlayers(silence).size());
        heart.finalizeSpawn(silence, silence.getCurrentDifficultyAt(heart.blockPosition()), MobSpawnType.EVENT, null);
        silence.addFreshEntity(heart);
        return heart;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        PlanetState state = PlanetState.get(server);
        ServerLevel silence = silence(server);
        if (silence == null) {
            return;
        }
        if (releaseAtTick >= 0 && !state.isFightActive() && state.getRitualTicks() == 0 && server.getTickCount() >= releaseAtTick) {
            setForced(silence, false);
            releaseAtTick = -1;
        }
        int ritual = state.getRitualTicks();
        if (ritual > 0) {
            tickRitual(silence, state, ritual);
        } else if (state.isFightActive() && server.getTickCount() % 20 == 0) {
            watch(silence, state);
        }
        SilenceVictory.tickEnding(server);
    }

    /** Light going out, a heartbeat that speeds up, a spiral of shadow towards the altar, then the Heart. */
    private static void tickRitual(ServerLevel silence, PlanetState state, int ticksLeft) {
        int total = SilenceConfig.RITUAL_SECONDS.get() * 20;
        int done = Math.max(0, total - ticksLeft);
        double progress = Math.min(1.0, done / (double) Math.max(1, total));
        state.setRitualTicks(ticksLeft - 1);

        double angle = done * 0.33;
        double radius = 7.0 * (1.0 - progress) + 0.8;
        double y = SilenceArena.FLOOR_Y + 1.2 + progress * 4.5;
        for (int arm = 0; arm < 3; arm++) {
            double a = angle + arm * Math.PI * 2.0 / 3.0;
            silence.sendParticles(ParticleTypes.REVERSE_PORTAL, SilenceArena.CENTER_X + Math.cos(a) * radius, y,
                    SilenceArena.CENTER_Z + Math.sin(a) * radius, 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (done % 4 == 0) {
            silence.sendParticles(ParticleTypes.SQUID_INK, SilenceArena.CENTER_X, SilenceArena.FLOOR_Y + 2.5, SilenceArena.CENTER_Z, 6, 2.5, 1.5, 2.5, 0.0);
        }
        if (done % 20 == 0) {
            float pitch = (float) (0.6 + progress * 0.9);
            silence.playSound(null, SilenceArena.CENTER_X, SilenceArena.FLOOR_Y + 2, SilenceArena.CENTER_Z, SoundEvents.WARDEN_HEARTBEAT,
                    SoundSource.HOSTILE, 5.0F, pitch);
            silence.playSound(null, SilenceArena.CENTER_X, SilenceArena.FLOOR_Y + 2, SilenceArena.CENTER_Z, SoundEvents.PORTAL_AMBIENT,
                    SoundSource.HOSTILE, 2.0F, 0.5F);
            for (ServerPlayer player : arenaPlayers(silence)) {
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0, false, false));
            }
        }
        if (ticksLeft <= 1) {
            state.setRitualTicks(0);
            SilenceHeart heart = spawn(silence, state);
            LOGGER.info("[gscore] Summoning scene over: the Heart of the Silence appears (level {}, {} health)",
                    heart.getFightLevel(), heart.effectiveMaxHealth());
        }
    }

    /** Every second while a fight is marked as running: the Heart must still be there, or the fight is closed. */
    private static void watch(ServerLevel silence, PlanetState state) {
        setForced(silence, true);
        if (findHeart(silence) != null) {
            missing = 0;
            return;
        }
        missing++;
        if (missing >= MISSING_LIMIT) {
            LOGGER.warn("[gscore] A fight of the Silence was running but the Heart is gone: closing it, the arena is repaired");
            int changed = SilenceArena.build(silence);
            LOGGER.info("[gscore] Arena of the Silence repaired: {} blocks put back", changed);
            endFight(silence.getServer());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        missing = 0;
        releaseAtTick = -1;
    }

    private SilenceFight() {
    }
}
