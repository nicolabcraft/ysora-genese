package fr.galacticscience.gscore.oxygen;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.vesta.VestaVoice;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * The breath reserve that replaces the brutal answer of Ad Astra to a lack of air (2 hit points at once, every second).
 *
 * <p>Ad Astra calls {@code OxygenApi.entityTick} once per second for every living creature that is not in creative or
 * spectator mode. {@code AdAstraOxygenApiMixin} wraps that call: {@link #begin} at its start, {@link #suffocate} in place of
 * its damage (only reached when the creature has no air, no suit that works and no immunity), {@link #end} at its end. If the
 * damage was not reached the creature had air (or an exemption), so its reserve fills back up.
 *
 * <p>With no air, a creature spends one second of reserve per call (the HUD shows the countdown). Once the reserve is empty it
 * suffocates: damage per second grows (see {@code OxygenConfig}). The damage keeps the source Ad Astra gives
 * ({@code ad_astra:oxygen}).
 */
public final class BreathSystem {
    /** The creature Ad Astra is ticking, null outside that call. Server thread only. */
    @Nullable
    private static LivingEntity ticking;
    private static boolean lackedAir;

    public static boolean enabled() {
        return OxygenConfig.BREATH_ENABLED.get();
    }

    /** Start of {@code OxygenApi.entityTick}. */
    public static void begin(LivingEntity entity) {
        ticking = enabled() ? entity : null;
        lackedAir = false;
    }

    /**
     * Replaces the damage of Ad Astra. Returns what {@code LivingEntity.hurt} would have returned.
     * When the breath system is off, behaves exactly like Ad Astra.
     */
    public static boolean suffocate(LivingEntity entity, DamageSource source, float adAstraDamage) {
        if (ticking != entity) {
            return entity.hurt(source, adAstraDamage);
        }
        // a dead player stays in the world until he respawns: no more rasp nor damage on the death screen
        if (entity.isDeadOrDying()) {
            lackedAir = true; // and end() leaves the breath alone: no "air is back" over a corpse
            return false;
        }
        lackedAir = true;
        int configured = OxygenConfig.BREATH_RESERVE_SECONDS.get();
        BreathState state = entity.hasData(OxygenAttachments.BREATH.get())
                ? entity.getData(OxygenAttachments.BREATH.get()) : BreathState.full(configured);
        ServerPlayer player = entity instanceof ServerPlayer p ? p : null;

        if (state.reserve() > 0) {
            int reserve = state.reserve() - 1;
            float level = state.max() <= 0 ? 0.0F : (float) reserve / state.max();
            boolean wasDistress = state.distress();
            entity.setData(OxygenAttachments.BREATH.get(), new BreathState(reserve, state.max(), 0, wasDistress || level <= 0.5F));
            if (player != null) {
                warn(player, reserve, level, wasDistress);
            }
            return false;
        }

        int choke = state.choke() + 1;
        entity.setData(OxygenAttachments.BREATH.get(), new BreathState(0, state.max(), choke, true));
        if (player != null) {
            choking(player, choke);
        }
        return entity.hurt(source, damageFor(choke));
    }

    /** End of {@code OxygenApi.entityTick}. */
    public static void end(LivingEntity entity) {
        boolean mine = ticking == entity;
        boolean lacked = lackedAir;
        ticking = null;
        lackedAir = false;
        if (!mine || lacked || !entity.hasData(OxygenAttachments.BREATH.get())) {
            return;
        }
        BreathState state = entity.getData(OxygenAttachments.BREATH.get());
        if (state.distress() && entity instanceof ServerPlayer player) {
            publicSound(player, OxygenSounds.BREATH_DEEP.get(), 0.9F);
            VestaVoice.say(player, "air_back");
        }
        int max = OxygenConfig.BREATH_RESERVE_SECONDS.get();
        int step = Math.max(1, Mth.ceil(max / (float) OxygenConfig.BREATH_REFILL_SECONDS.get()));
        BreathState next = new BreathState(Math.min(max, Math.max(state.reserve(), 0) + step), max, 0, false);
        if (next.isRested()) {
            entity.removeData(OxygenAttachments.BREATH.get());
        } else {
            entity.setData(OxygenAttachments.BREATH.get(), next);
        }
    }

    /** Hit points lost during second {@code choke} of suffocation (1 is the first). */
    public static float damageFor(int choke) {
        int steps = (Math.max(1, choke) - 1) / OxygenConfig.BREATH_DAMAGE_STEP_SECONDS.get();
        double damage = OxygenConfig.BREATH_DAMAGE_START.get() + steps * OxygenConfig.BREATH_DAMAGE_STEP.get();
        return (float) Math.min(damage, OxygenConfig.BREATH_DAMAGE_MAX.get());
    }

    // ------------------------------------------------------------------ sounds

    /**
     * One second of reserve spent: laboured breathing under half (with the VESTA chime and her spoken warning the first time),
     * panting under a quarter, a gasp at the end. The alarm that used to beep here every second is now played by the client
     * (see {@code OxygenAlarmHud}): a slow loop under half the reserve, with the red pulse on the edges of the screen.
     */
    private static void warn(ServerPlayer player, int reserve, float level, boolean wasDistress) {
        if (reserve <= 0) {
            publicSound(player, OxygenSounds.GASP.get(), 1.0F);
        } else if (level <= 0.25F) {
            publicSound(player, OxygenSounds.PANT.get(), 0.9F);
        } else if (level <= 0.5F) {
            publicSound(player, OxygenSounds.BREATH_SHORT.get(), 0.8F);
            if (!wasDistress) {
                privateSound(player, OxygenSounds.VESTA_CHIME.get(), 0.8F);
                VestaVoice.say(player, "breath_low");
            }
        }
    }

    /** Suffocating: the rasp every other second, VESTA says it once at the start. */
    private static void choking(ServerPlayer player, int choke) {
        if (choke % 2 == 1) {
            publicSound(player, OxygenSounds.SUFFOCATE.get(), 1.0F);
        }
        if (choke == 1) {
            VestaVoice.say(player, "suffocate");
        }
    }

    private static void publicSound(Entity entity, SoundEvent sound, float volume) {
        float pitch = 0.95F + entity.getRandom().nextFloat() * 0.1F;
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Heard by the player only. */
    private static void privateSound(ServerPlayer player, SoundEvent sound, float volume) {
        player.playNotifySound(sound, SoundSource.VOICE, volume, 1.0F);
    }

    private BreathSystem() {
    }
}
