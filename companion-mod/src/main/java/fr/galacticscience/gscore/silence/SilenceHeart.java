package fr.galacticscience.gscore.silence;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModEntities;
import fr.galacticscience.gscore.registry.ModItems;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Heart of the Silence, final boss of the pack: a dark heart four blocks across, with rings turning around it, floating
 * above the altar of the Silence. It fights in three phases.
 * <ul>
 * <li>Phase 1, 100 to 70 % health, the eclipse: it cannot be hurt while a stellar lantern is out. Players light the lanterns
 * by standing in their circle; a lit lantern goes out again after 30 seconds unless all four are lit at once. It throws slow
 * homing orbs, which a blow destroys.</li>
 * <li>Phase 2, 70 to 35 %, gravity: a telegraphed pull towards the centre, sweeping rays and falling void fragments.</li>
 * <li>Phase 3, below 35 %, the implosion: the edge of the platform collapses ring by ring, two shadows (copies of players)
 * fight beside it and it attacks faster.</li>
 * </ul>
 * It stays over the altar, never despawns, and vanishes (the arena is repaired, the offering is lost) when no living player
 * has been in the arena for a minute. It is summoned at the altar, see {@link SilenceAltarBlock}.
 */
public class SilenceHeart extends Monster implements GeoEntity {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(SilenceHeart.class, EntityDataSerializers.INT);

    /** Health shares at which phases 2 and 3 begin. */
    public static final float PHASE_2_AT = 0.70F;
    public static final float PHASE_3_AT = 0.35F;
    private static final int DEATH_TICKS = 80;
    private static final int LANTERNS = SilenceArena.LANTERN_COUNT;
    private static final double LANTERN_RADIUS = 3.0;
    private static final int NO_LIGHT = -1;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.silence_heart.idle");

    private static final DustParticleOptions SHADOW_DUST = new DustParticleOptions(new Vector3f(0.45F, 0.15F, 0.8F), 1.5F);
    private static final DustParticleOptions DANGER_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.2F, 0.35F), 1.5F);
    private static final DustParticleOptions LIGHT_DUST = new DustParticleOptions(new Vector3f(0.4F, 0.95F, 1.0F), 1.4F);

    /** The attacks, each with its own cooldown. */
    public enum Move {
        ORBS, PULL, BEAMS, FRAGMENTS;

        int duration() {
            return switch (this) {
                case ORBS -> 40;
                case PULL -> 120;
                case BEAMS -> 100;
                case FRAGMENTS -> 20;
            };
        }

        /** Ticks before the same attack can come again, in the given phase. */
        int cooldown(int phase) {
            return switch (this) {
                case ORBS -> phase == 1 ? 120 : phase == 2 ? 100 : 70;
                case PULL -> phase == 2 ? 420 : 280;
                case BEAMS -> phase == 2 ? 320 : 200;
                case FRAGMENTS -> phase == 2 ? 260 : 160;
            };
        }
    }

    /** A void fragment waiting to fall: a ring on the floor, then the impact. */
    private static final class Strike {
        final Vec3 pos;
        int ticksLeft;

        Strike(Vec3 pos, int ticksLeft) {
            this.pos = pos;
            this.ticksLeft = ticksLeft;
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10);
    private final long[] readyAt = new long[Move.values().length];
    private final long[] litAt = new long[LANTERNS];
    private final int[] progress = new int[LANTERNS];
    private final List<Strike> strikes = new ArrayList<>();

    /** The game caps the health attribute at 1024: above that, the health stays at 1024 and the damage taken is scaled down. */
    private static final double ATTRIBUTE_CAP = 1024.0;

    private boolean ready;
    /** The health the fight is sized for (1500 at level 0 for one player), which may be above the cap of the attribute. */
    private double healthTarget = 1500.0;
    private int fightLevel;
    private int scaledPlayers = 1;
    private int absentTicks;
    private int collapsedBands;
    private long nextCollapse;
    private boolean shadowsSummoned;
    private long shadowsAt;
    private long idleUntil;
    private long lastShieldHint;
    private int lastBarKey = -1;
    @Nullable
    private Move current;
    private int moveTick;
    private double beamAngle;
    private int beamDirection = 1;
    private int beamCount = 2;

    public SilenceHeart(EntityType<? extends SilenceHeart> type, Level level) {
        super(type, level);
        this.xpReward = 1000;
        this.setPersistenceRequired();
        this.setNoGravity(true);
        Arrays.fill(litAt, NO_LIGHT);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1500.0)
                .add(Attributes.ARMOR, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    // ------------------------------------------------------------------ setup

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, 1);
    }

    @Override
    protected void registerGoals() {
        // no goals: the fight is run by customServerAiStep
    }

    /** Called once when the Heart is brought into the world: health for the players present and for the level of the Silence. */
    public void initFight(ServerLevel level, int fightLevel, int players) {
        if (ready) {
            return;
        }
        ready = true;
        this.fightLevel = Math.max(0, fightLevel);
        this.scaledPlayers = Math.max(1, players);
        healthTarget = healthFor(scaledPlayers);
        double max = Math.min(ATTRIBUTE_CAP, healthTarget);
        setAttribute(Attributes.MAX_HEALTH, max);
        setHealth((float) max);
        Arrays.fill(litAt, NO_LIGHT);
        for (int index = 0; index < LANTERNS; index++) {
            SilenceArena.setLantern(level, index, false);
        }
        long now = level.getGameTime();
        idleUntil = now + 100;
        Arrays.fill(readyAt, now + 60);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 4.0F, 0.6F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 2.0, getZ(), 1, 0, 0, 0, 0);
        updateBar();
        LOGGER.info("[gscore] Heart of the Silence awakens for {} player(s) at level {}: {} health ({} on the health bar), {} lanterns out",
                scaledPlayers, this.fightLevel, healthTarget, max, LANTERNS);
        SilenceFight.tell(level, Component.translatable("message.gscore.silence.awake", LANTERNS));
    }

    private double healthFor(int players) {
        return SilenceConfig.HEALTH.get() * (1.0 + SilenceConfig.EXTRA_PLAYER_HEALTH.get() * Math.max(0, players - 1))
                * SilenceConfig.levelFactor(fightLevel);
    }

    /** Share of a blow that lands: 1 while the health fits in the attribute, less when it is capped. */
    private double damageScale() {
        return Math.min(1.0, getMaxHealth() / healthTarget);
    }

    /** The health that is left, in the units of the fight (the config value), whatever the cap of the attribute. */
    public double effectiveHealth() {
        return getHealth() / damageScale();
    }

    public double effectiveMaxHealth() {
        return healthTarget;
    }

    private float damage(double base) {
        return (float) (base * SilenceConfig.levelFactor(fightLevel));
    }

    private void setAttribute(Holder<Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    // ------------------------------------------------------------------ state

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    public int getFightLevel() {
        return fightLevel;
    }

    public int litCount() {
        int count = 0;
        for (long at : litAt) {
            if (at != NO_LIGHT) {
                count++;
            }
        }
        return count;
    }

    public int collapsedBands() {
        return collapsedBands;
    }

    /** Phase 1 and a lantern is out: nothing but a command that kills can hurt it. */
    public boolean isShielded() {
        return getPhase() == 1 && litCount() < LANTERNS;
    }

    public ServerLevel serverLevel() {
        return (ServerLevel) level();
    }

    public List<SilenceShadow> shadows() {
        return level().getEntitiesOfClass(SilenceShadow.class, SilenceFight.arenaBox(), shadow -> shadow.belongsTo(getUUID()));
    }

    // ------------------------------------------------------------------ server tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = serverLevel();
        if (!ready) {
            PlanetState state = PlanetState.get(level.getServer());
            state.setFightActive(true);
            initFight(level, state.getSilenceLevel(), SilenceFight.arenaPlayers(level).size());
        }
        long now = level.getGameTime();
        hover();
        List<ServerPlayer> players = SilenceFight.arenaPlayers(level);
        if (tickCount % 20 == 0) {
            SilenceFight.setForced(level, true);
            rescale(players.size());
            syncLanterns(level);
        }
        if (tickCount % 5 == 0) {
            rescueFallen(level);
        }
        updatePhase();
        if (getPhase() == 1) {
            tickLanterns(level, now, players);
        }
        if (tickAbandon(level, players)) {
            return;
        }
        if (getPhase() == 3) {
            tickCollapse(level, now);
            tickShadows(level, now, players);
        }
        tickMoves(level, now, players);
        tickStrikes(level);
        ambient(level);
        updateBar();
    }

    /** A slow drift in a small circle above the altar. */
    private void hover() {
        double t = tickCount;
        double wantX = SilenceArena.CENTER_X + 3.0 * Math.cos(t / 110.0);
        double wantZ = SilenceArena.CENTER_Z + 3.0 * Math.sin(t / 110.0);
        double wantY = SilenceArena.FLOOR_Y + 3.4 + 0.5 * Math.sin(t / 37.0);
        Vec3 pull = new Vec3(wantX - getX(), wantY - getY(), wantZ - getZ()).scale(0.04);
        setDeltaMovement(getDeltaMovement().scale(0.8).add(pull));
        setYRot(getYRot() + 1.2F);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    private void ambient(ServerLevel level) {
        if (tickCount % 3 == 0) {
            level.sendParticles(isShielded() ? SHADOW_DUST : ParticleTypes.PORTAL, getX(), getY() + 2.0, getZ(), 6, 2.2, 2.0, 2.2, 0.05);
        }
        if (tickCount % 10 == 0) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 2.0, getZ(), 3, 1.8, 1.6, 1.8, 0.0);
        }
    }

    /** More players in the arena than the health was sized for: it grows, and the extra is added to the current health. */
    private void rescale(int players) {
        if (players > scaledPlayers) {
            double effective = effectiveHealth();
            double before = healthTarget;
            scaledPlayers = players;
            healthTarget = healthFor(players);
            double max = Math.min(ATTRIBUTE_CAP, healthTarget);
            setAttribute(Attributes.MAX_HEALTH, max);
            setHealth((float) Math.min(max, (effective + (healthTarget - before)) * damageScale()));
            LOGGER.info("[gscore] Heart of the Silence: health scaled to {} for {} players", healthTarget, players);
        }
    }

    /** A player who fell off the platform comes back to the arrival point, hurt but alive. */
    private void rescueFallen(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && player.getY() < SilenceArena.VOID_Y) {
                BlockPos arrival = SilenceArena.arrivalPos();
                player.teleportTo(level, arrival.getX() + 0.5, arrival.getY(), arrival.getZ() + 0.5, 180.0F, 0.0F);
                player.fallDistance = 0.0F;
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;
                float hurt = (float) Math.min(SilenceConfig.VOID_FALL_DAMAGE.get(), Math.max(0.0F, player.getHealth() - 1.0F));
                if (hurt > 0.0F) {
                    player.hurt(damageSources().indirectMagic(this, this), hurt);
                }
                player.displayClientMessage(Component.translatable("message.gscore.silence.fell"), true);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.6F);
                LOGGER.info("[gscore] {} fell off the platform of the Silence and was sent back to the arrival ({} damage)",
                        player.getGameProfile().getName(), hurt);
            }
        }
    }

    // ------------------------------------------------------------------ phases

    /** Phases only ever advance. */
    private void updatePhase() {
        if (isDeadOrDying() || !ready) {
            return;
        }
        float share = getHealth() / getMaxHealth();
        int computed = share <= PHASE_3_AT + 0.0005F ? 3 : share <= PHASE_2_AT + 0.0005F ? 2 : 1;
        if (computed > getPhase()) {
            enterPhase(computed);
        }
    }

    private void enterPhase(int phase) {
        int old = getPhase();
        this.entityData.set(DATA_PHASE, phase);
        ServerLevel level = serverLevel();
        long now = level.getGameTime();
        LOGGER.info("[gscore] Heart of the Silence phase {} -> {} at {}/{} health", old, phase, getHealth(), getMaxHealth());
        triggerAnim("attack", "cast");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 5.0F, 0.5F);
        SilenceFight.tell(level, Component.translatable("message.gscore.silence.phase_" + phase));
        current = null;
        strikes.clear();
        idleUntil = now + 60;
        if (phase >= 2) {
            Arrays.fill(litAt, NO_LIGHT);
            Arrays.fill(progress, 0);
            for (int index = 0; index < LANTERNS; index++) {
                SilenceArena.setLantern(level, index, false);
            }
        }
        if (phase == 3) {
            nextCollapse = now + SilenceConfig.COLLAPSE_INTERVAL_SECONDS.get() * 20L;
            summonShadows(level, SilenceFight.arenaPlayers(level));
        }
    }

    // ------------------------------------------------------------------ phase 1: the lanterns

    private void tickLanterns(ServerLevel level, long now, List<ServerPlayer> players) {
        int need = (players.size() <= 1 ? SilenceConfig.SOLO_RELIGHT_SECONDS.get() : SilenceConfig.RELIGHT_SECONDS.get()) * 20;
        long hold = SilenceConfig.LANTERN_HOLD_SECONDS.get() * 20L;
        boolean allLit = litCount() == LANTERNS;
        for (int index = 0; index < LANTERNS; index++) {
            BlockPos pos = SilenceArena.lanternPos(index);
            double cx = pos.getX() + 0.5;
            double cz = pos.getZ() + 0.5;
            if (litAt[index] != NO_LIGHT) {
                if (!allLit && now - litAt[index] >= hold) {
                    extinguish(level, index);
                }
                continue;
            }
            List<ServerPlayer> inside = new ArrayList<>();
            for (ServerPlayer player : players) {
                double dx = player.getX() - cx;
                double dz = player.getZ() - cz;
                if (dx * dx + dz * dz <= LANTERN_RADIUS * LANTERN_RADIUS && player.getY() < SilenceArena.FLOOR_Y + 8) {
                    inside.add(player);
                }
            }
            if (inside.isEmpty()) {
                progress[index] = Math.max(0, progress[index] - 2);
            } else {
                progress[index]++;
                if (tickCount % 4 == 0) {
                    int percent = Math.min(99, progress[index] * 100 / Math.max(1, need));
                    for (ServerPlayer player : inside) {
                        player.displayClientMessage(Component.translatable("message.gscore.silence.lantern_progress", index + 1, percent), true);
                    }
                }
            }
            if (tickCount % 4 == 0) {
                drawLanternCircle(level, cx, cz, progress[index] / (double) Math.max(1, need));
            }
            if (progress[index] >= need) {
                light(level, index, now);
            }
        }
    }

    private void drawLanternCircle(ServerLevel level, double cx, double cz, double done) {
        int points = 28;
        for (int i = 0; i < points; i++) {
            double angle = 2.0 * Math.PI * i / points;
            boolean lit = i < points * done;
            level.sendParticles(lit ? LIGHT_DUST : SHADOW_DUST, cx + Math.cos(angle) * LANTERN_RADIUS, SilenceArena.FLOOR_Y + 1.1,
                    cz + Math.sin(angle) * LANTERN_RADIUS, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private void light(ServerLevel level, int index, long now) {
        litAt[index] = now;
        progress[index] = 0;
        SilenceArena.setLantern(level, index, true);
        BlockPos pos = SilenceArena.lanternPos(index);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 4.0F, 1.2F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 30, 0.4, 0.4, 0.4, 0.1);
        int lit = litCount();
        LOGGER.info("[gscore] Lantern {} lit, {} of {} lit", index + 1, lit, LANTERNS);
        if (lit == LANTERNS) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 4.0F, 0.6F);
            SilenceFight.tell(level, Component.translatable("message.gscore.silence.exposed"));
            LOGGER.info("[gscore] All lanterns lit: the Heart can be hurt");
        } else {
            SilenceFight.tell(level, Component.translatable("message.gscore.silence.lantern_lit", index + 1, lit, LANTERNS,
                    SilenceConfig.LANTERN_HOLD_SECONDS.get()));
        }
    }

    private void extinguish(ServerLevel level, int index) {
        litAt[index] = NO_LIGHT;
        progress[index] = 0;
        SilenceArena.setLantern(level, index, false);
        BlockPos pos = SilenceArena.lanternPos(index);
        level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 4.0F, 0.8F);
        Vec3 from = new Vec3(getX(), getY() + 2.0, getZ());
        Vec3 to = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        for (int step = 0; step <= 30; step++) {
            Vec3 point = from.lerp(to, step / 30.0);
            level.sendParticles(SHADOW_DUST, point.x, point.y, point.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
        LOGGER.info("[gscore] Lantern {} put out by the Heart, {} of {} lit", index + 1, litCount(), LANTERNS);
        SilenceFight.tell(level, Component.translatable("message.gscore.silence.lantern_out", index + 1));
    }

    /** Test command and safety: lights every lantern at once, or puts them all out. */
    public void forceLanterns(boolean lit) {
        ServerLevel level = serverLevel();
        long now = level.getGameTime();
        for (int index = 0; index < LANTERNS; index++) {
            boolean was = litAt[index] != NO_LIGHT;
            if (lit && !was) {
                light(level, index, now);
            } else if (!lit && was) {
                extinguish(level, index);
            }
        }
    }

    /** The blocks follow the state of the Heart, once a second. */
    private void syncLanterns(ServerLevel level) {
        for (int index = 0; index < LANTERNS; index++) {
            SilenceArena.setLantern(level, index, litAt[index] != NO_LIGHT);
        }
    }

    // ------------------------------------------------------------------ abandon

    /** No living player in the arena for the configured time: the Heart vanishes, the arena is repaired. True if it did. */
    private boolean tickAbandon(ServerLevel level, List<ServerPlayer> players) {
        if (!players.isEmpty()) {
            absentTicks = 0;
            return false;
        }
        absentTicks++;
        if (absentTicks < SilenceConfig.ABANDON_SECONDS.get() * 20) {
            return false;
        }
        LOGGER.info("[gscore] Heart of the Silence abandoned: no living player in the arena for {} s", SilenceConfig.ABANDON_SECONDS.get());
        vanish(level, "message.gscore.silence.abandoned");
        return true;
    }

    /** The Heart leaves without a victory: shadows gone, arena repaired, fight closed. */
    public void vanish(ServerLevel level, @Nullable String broadcastKey) {
        discardShadows();
        int changed = SilenceArena.build(level);
        LOGGER.info("[gscore] Arena of the Silence repaired: {} blocks put back", changed);
        SilenceFight.endFight(level.getServer());
        if (broadcastKey != null) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable(broadcastKey), false);
        }
        level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 2.0, getZ(), 60, 1.5, 1.5, 1.5, 0.05);
        discard();
    }

    // ------------------------------------------------------------------ phase 3: collapse and shadows

    private void tickCollapse(ServerLevel level, long now) {
        int bands = SilenceConfig.COLLAPSE_BANDS.get();
        if (collapsedBands >= bands) {
            return;
        }
        long left = nextCollapse - now;
        if (left <= 60 && left > 0 && left % 4 == 0) {
            SilenceArena.warnBand(level, collapsedBands, left % 8 == 0 ? DANGER_DUST : ParticleTypes.SMOKE);
            if (left % 20 == 0) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F);
            }
        }
        if (left <= 0) {
            int band = collapsedBands;
            int removed = SilenceArena.collapseBand(level, band);
            collapsedBands++;
            nextCollapse = now + SilenceConfig.COLLAPSE_INTERVAL_SECONDS.get() * 20L;
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 6.0F, 0.5F);
            LOGGER.info("[gscore] Edge of the arena collapses: ring {} of {} gone ({} blocks), the platform now reaches {} blocks",
                    band + 1, bands, removed, SilenceArena.RADIUS - SilenceArena.BAND_WIDTH * collapsedBands);
            SilenceFight.tell(level, Component.translatable("message.gscore.silence.collapse", collapsedBands, bands));
        }
    }

    private void tickShadows(ServerLevel level, long now, List<ServerPlayer> players) {
        if (tickCount % 20 != 0) {
            return;
        }
        if (!shadowsSummoned) {
            summonShadows(level, players);
            return;
        }
        int respawn = SilenceConfig.SHADOW_RESPAWN_SECONDS.get();
        if (respawn <= 0 || !shadows().isEmpty()) {
            shadowsAt = 0;
            return;
        }
        if (shadowsAt == 0) {
            shadowsAt = now + respawn * 20L;
        } else if (now >= shadowsAt) {
            shadowsAt = 0;
            summonShadows(level, players);
        }
    }

    /** Two shadows, each a copy of a player (the same one twice if there is only one), at the foot of the pillars. */
    private void summonShadows(ServerLevel level, List<ServerPlayer> players) {
        shadowsSummoned = true;
        double health = SilenceConfig.SHADOW_HEALTH.get() * SilenceConfig.levelFactor(fightLevel);
        double hit = SilenceConfig.SHADOW_DAMAGE.get() * SilenceConfig.levelFactor(fightLevel);
        double start = random.nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < 2; i++) {
            SilenceShadow shadow = ModEntities.SILENCE_SHADOW.get().create(level);
            if (shadow == null) {
                continue;
            }
            double angle = start + i * Math.PI;
            shadow.moveTo(SilenceArena.CENTER_X + Math.cos(angle) * 9.0, SilenceArena.FLOOR_Y + 1, SilenceArena.CENTER_Z + Math.sin(angle) * 9.0,
                    (float) Math.toDegrees(angle) + 90.0F, 0.0F);
            ServerPlayer copied = players.isEmpty() ? null : players.get(random.nextInt(players.size()));
            shadow.copy(copied, this, health, hit);
            shadow.finalizeSpawn(level, level.getCurrentDifficultyAt(shadow.blockPosition()), MobSpawnType.EVENT, null);
            level.addFreshEntity(shadow);
            level.sendParticles(ParticleTypes.SOUL, shadow.getX(), shadow.getY() + 1.0, shadow.getZ(), 25, 0.3, 0.8, 0.3, 0.03);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.5F);
        LOGGER.info("[gscore] Heart of the Silence summons 2 shadows ({} health, {} damage)", health, hit);
        SilenceFight.tell(level, Component.translatable("message.gscore.silence.shadows"));
    }

    private void discardShadows() {
        if (level().isClientSide) {
            return;
        }
        for (SilenceShadow shadow : shadows()) {
            serverLevel().sendParticles(ParticleTypes.SMOKE, shadow.getX(), shadow.getY() + 1.0, shadow.getZ(), 14, 0.3, 0.7, 0.3, 0.03);
            shadow.discard();
        }
    }

    // ------------------------------------------------------------------ attacks

    private void tickMoves(ServerLevel level, long now, List<ServerPlayer> players) {
        if (current != null) {
            stepMove(level, players);
            return;
        }
        if (players.isEmpty() || now < idleUntil) {
            return;
        }
        List<Move> options = new ArrayList<>();
        for (Move move : Move.values()) {
            if ((getPhase() >= 2 || move == Move.ORBS) && now >= readyAt[move.ordinal()]) {
                options.add(move);
            }
        }
        if (!options.isEmpty()) {
            startMove(options.get(random.nextInt(options.size())), level);
        }
    }

    /** Starts an attack right now, whoever is in the arena. For the test command. */
    public void forceMove(Move move) {
        current = null;
        startMove(move, serverLevel());
    }

    @Nullable
    public Move currentMove() {
        return current;
    }

    private void startMove(Move move, ServerLevel level) {
        current = move;
        moveTick = 0;
        LOGGER.info("[gscore] Heart of the Silence attack: {} (phase {})", move, getPhase());
    }

    private void stepMove(ServerLevel level, List<ServerPlayer> players) {
        moveTick++;
        switch (current) {
            case ORBS -> stepOrbs(level, players);
            case PULL -> stepPull(level, players);
            case BEAMS -> stepBeams(level, players);
            case FRAGMENTS -> stepFragments(level, players);
            default -> {
            }
        }
        if (moveTick >= current.duration()) {
            long now = level.getGameTime();
            double speed = getPhase() == 3 ? 0.6 : 1.0;
            readyAt[current.ordinal()] = now + (long) (current.cooldown(getPhase()) * speed);
            idleUntil = now + (getPhase() == 1 ? 100 : getPhase() == 2 ? 60 : 40);
            current = null;
        }
    }

    private void stepOrbs(ServerLevel level, List<ServerPlayer> players) {
        if (moveTick == 1) {
            triggerAnim("attack", "cast");
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 4.0F, 0.6F);
        }
        if (moveTick == 20) {
            int count = getPhase() == 1 ? (players.size() >= 3 ? 2 : 1) : getPhase() == 2 ? 2 : 3;
            double start = random.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < count; i++) {
                double angle = start + i * Math.PI * 2.0 / count;
                ShadowOrb orb = new ShadowOrb(level, this, damage(SilenceConfig.ORB_DAMAGE.get()));
                orb.setPos(getX() + Math.cos(angle) * 2.4, getY() + 1.6, getZ() + Math.sin(angle) * 2.4);
                orb.setDeltaMovement(Math.cos(angle) * 0.24, 0.0, Math.sin(angle) * 0.24);
                if (!players.isEmpty()) {
                    orb.setTarget(players.get(random.nextInt(players.size())));
                }
                level.addFreshEntity(orb);
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHULKER_SHOOT, SoundSource.HOSTILE, 3.0F, 0.5F);
            LOGGER.info("[gscore] Heart of the Silence throws {} shadow orb(s)", count);
        }
    }

    /** 2.5 s of warning (the ring closes in), 3 s of pull towards the middle, then a burst around the Heart. */
    private void stepPull(ServerLevel level, List<ServerPlayer> players) {
        double cx = SilenceArena.CENTER_X;
        double cz = SilenceArena.CENTER_Z;
        double y = SilenceArena.FLOOR_Y + 1.2;
        if (moveTick == 1) {
            triggerAnim("attack", "cast");
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 5.0F, 0.6F);
            for (ServerPlayer player : players) {
                player.displayClientMessage(Component.translatable("message.gscore.silence.pull_warning"), true);
            }
        }
        if (moveTick < 50) {
            if (moveTick % 2 == 0) {
                ring(level, SHADOW_DUST, cx, y, cz, 22.0 * (1.0 - moveTick / 50.0) + 2.0, 40);
            }
        } else if (moveTick < 110) {
            if (moveTick == 50) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 4.0F, 0.4F);
            }
            for (ServerPlayer player : players) {
                double dx = cx - player.getX();
                double dz = cz - player.getZ();
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > 3.5) {
                    player.setDeltaMovement(player.getDeltaMovement().add(dx / distance * 0.11, 0.0, dz / distance * 0.11));
                    player.hurtMarked = true;
                }
            }
            if (moveTick % 4 == 0) {
                for (int i = 0; i < 12; i++) {
                    double angle = random.nextDouble() * Math.PI * 2.0;
                    double radius = 8.0 + random.nextDouble() * 18.0;
                    level.sendParticles(ParticleTypes.PORTAL, cx + Math.cos(angle) * radius, y + 0.3, cz + Math.sin(angle) * radius, 3, 0.0, 0.0, 0.0, 0.6);
                }
            }
        } else if (moveTick == 110) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 6.0F, 0.6F);
            ring(level, DANGER_DUST, cx, y, cz, 6.0, 40);
            level.sendParticles(ParticleTypes.EXPLOSION, cx, y + 0.5, cz, 8, 3.0, 0.2, 3.0, 0.0);
            for (ServerPlayer player : players) {
                double dx = player.getX() - cx;
                double dz = player.getZ() - cz;
                double distance = Math.max(0.001, Math.sqrt(dx * dx + dz * dz));
                if (distance <= 6.5 && player.getY() < SilenceArena.FLOOR_Y + 9) {
                    player.hurt(damageSources().mobAttack(this), damage(SilenceConfig.PULL_DAMAGE.get()));
                    player.setDeltaMovement(player.getDeltaMovement().add(dx / distance * 1.6, 0.6, dz / distance * 1.6));
                    player.hurtMarked = true;
                }
            }
        }
    }

    /** Lines of particles from the Heart: 1.5 s of warning, then they sweep round the platform and hurt what they touch. */
    private void stepBeams(ServerLevel level, List<ServerPlayer> players) {
        if (moveTick == 1) {
            beamCount = getPhase() == 3 ? 3 : 2;
            beamAngle = random.nextDouble() * Math.PI * 2.0;
            beamDirection = random.nextBoolean() ? 1 : -1;
            triggerAnim("attack", "cast");
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 5.0F, 0.5F);
            LOGGER.info("[gscore] Heart of the Silence beams: {} rays", beamCount);
        }
        boolean sweeping = moveTick > 30;
        if (sweeping) {
            beamAngle += beamDirection * 0.028;
            if (moveTick == 31) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 5.0F, 0.9F);
            }
        }
        double length = SilenceArena.RADIUS + 2.0;
        if (moveTick % 2 == 0) {
            for (int beam = 0; beam < beamCount; beam++) {
                double angle = beamAngle + beam * Math.PI * 2.0 / beamCount;
                double dx = Math.cos(angle);
                double dz = Math.sin(angle);
                for (double along = 2.0; along <= length; along += 1.6) {
                    level.sendParticles(sweeping ? ParticleTypes.END_ROD : DANGER_DUST,
                            SilenceArena.CENTER_X + dx * along, SilenceArena.FLOOR_Y + 1.3, SilenceArena.CENTER_Z + dz * along, 1, 0.0, 0.1, 0.0, 0.0);
                }
            }
        }
        if (sweeping) {
            for (ServerPlayer player : players) {
                if (beamTouches(player)) {
                    player.hurt(damageSources().mobAttack(this), damage(SilenceConfig.BEAM_DAMAGE.get()));
                }
            }
        }
    }

    /** The ray is a hand high above the floor: a jump goes over it. */
    private boolean beamTouches(ServerPlayer player) {
        if (player.getY() >= SilenceArena.FLOOR_Y + 1.9 || player.getY() + player.getBbHeight() <= SilenceArena.FLOOR_Y + 1.0) {
            return false;
        }
        double px = player.getX() - SilenceArena.CENTER_X;
        double pz = player.getZ() - SilenceArena.CENTER_Z;
        for (int beam = 0; beam < beamCount; beam++) {
            double angle = beamAngle + beam * Math.PI * 2.0 / beamCount;
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            double along = px * dx + pz * dz;
            double across = Math.abs(px * dz - pz * dx);
            if (along >= 0.0 && along <= SilenceArena.RADIUS + 2.0 && across <= 1.3) {
                return true;
            }
        }
        return false;
    }

    private void stepFragments(ServerLevel level, List<ServerPlayer> players) {
        if (moveTick == 1) {
            triggerAnim("attack", "cast");
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 5.0F, 0.5F);
        }
        if (moveTick == 5) {
            int count = getPhase() == 2 ? Math.min(10, 5 + players.size()) : Math.min(16, 8 + 2 * players.size());
            int reach = Math.max(8, SilenceArena.RADIUS - 3 - SilenceArena.BAND_WIDTH * collapsedBands);
            for (int i = 0; i < count; i++) {
                double x;
                double z;
                if (!players.isEmpty() && random.nextFloat() < 0.55F) {
                    ServerPlayer player = players.get(random.nextInt(players.size()));
                    x = player.getX() + (random.nextDouble() - 0.5) * 5.0;
                    z = player.getZ() + (random.nextDouble() - 0.5) * 5.0;
                } else {
                    double angle = random.nextDouble() * Math.PI * 2.0;
                    double radius = Math.sqrt(random.nextDouble()) * reach;
                    x = SilenceArena.CENTER_X + Math.cos(angle) * radius;
                    z = SilenceArena.CENTER_Z + Math.sin(angle) * radius;
                }
                strikes.add(new Strike(new Vec3(x, SilenceArena.FLOOR_Y + 1.0, z), 36));
            }
            LOGGER.info("[gscore] Heart of the Silence drops {} void fragments", count);
        }
    }

    private void tickStrikes(ServerLevel level) {
        Iterator<Strike> it = strikes.iterator();
        while (it.hasNext()) {
            Strike strike = it.next();
            strike.ticksLeft--;
            if (strike.ticksLeft % 2 == 0) {
                ring(level, DANGER_DUST, strike.pos.x, strike.pos.y + 0.1, strike.pos.z, 2.3, 18);
            }
            if (strike.ticksLeft > 0 && strike.ticksLeft <= 14 && strike.ticksLeft % 2 == 0) {
                double top = strike.pos.y + 4.0 + strike.ticksLeft * 0.8;
                for (int i = 0; i < 4; i++) {
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, strike.pos.x, top - i * 1.2, strike.pos.z, 2, 0.15, 0.1, 0.15, 0.0);
                }
            }
            if (strike.ticksLeft > 0) {
                continue;
            }
            it.remove();
            level.sendParticles(ParticleTypes.EXPLOSION, strike.pos.x, strike.pos.y + 0.4, strike.pos.z, 2, 0.5, 0.2, 0.5, 0.0);
            level.sendParticles(ParticleTypes.PORTAL, strike.pos.x, strike.pos.y + 0.6, strike.pos.z, 24, 0.8, 0.6, 0.8, 0.3);
            level.playSound(null, strike.pos.x, strike.pos.y, strike.pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4F, 1.4F);
            for (ServerPlayer player : level.players()) {
                if (player.isAlive() && !player.isSpectator()) {
                    double dx = player.getX() - strike.pos.x;
                    double dz = player.getZ() - strike.pos.z;
                    if (dx * dx + dz * dz <= 2.3 * 2.3 && Math.abs(player.getY() - strike.pos.y) < 3.0) {
                        player.hurt(damageSources().mobAttack(this), damage(SilenceConfig.FRAGMENT_DAMAGE.get()));
                    }
                }
            }
        }
    }

    /** A circle of particles on a horizontal plane. */
    private static void ring(ServerLevel level, ParticleOptions particle, double x, double y, double z, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = 2.0 * Math.PI * i / points;
            level.sendParticles(particle, x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    // ------------------------------------------------------------------ damage

    /**
     * Phase rules applied to the damage that is about to land: one blow never skips a phase. Called by {@link SilenceEvents}
     * from {@code LivingDamageEvent.Pre}.
     */
    public float adjustDamage(DamageSource source, float damage) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return damage;
        }
        damage *= (float) damageScale();
        int phase = getPhase();
        if (phase < 3) {
            float floor = getMaxHealth() * (phase == 1 ? PHASE_2_AT : PHASE_3_AT);
            damage = Math.min(damage, Math.max(0.0F, getHealth() - floor));
        }
        return damage;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && isShielded()) {
            hintShield(source);
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            updatePhase();
        }
        return hurt;
    }

    private void hintShield(DamageSource source) {
        ServerLevel level = serverLevel();
        if (level.getGameTime() - lastShieldHint > 20) {
            lastShieldHint = level.getGameTime();
            level.sendParticles(SHADOW_DUST, getX(), getY() + 2.0, getZ(), 12, 1.6, 1.6, 1.6, 0.0);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 0.5F);
        }
        if (source.getEntity() instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.gscore.silence.shielded", litCount(), LANTERNS), true);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypeTags.IS_DROWNING) || source.getDirectEntity() instanceof ThrownEnderpearl
                || source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    // ------------------------------------------------------------------ death

    @Override
    public void die(DamageSource source) {
        boolean wasDead = this.dead;
        super.die(source);
        if (wasDead || !this.dead || level().isClientSide) {
            return;
        }
        ServerLevel level = serverLevel();
        triggerAnim("attack", "death");
        current = null;
        strikes.clear();
        discardShadows();
        SilenceVictory.onDefeated(level, fightLevel);
    }

    @Override
    protected void dropFromLootTable(DamageSource source, boolean recentlyHit) {
        LOGGER.info("[gscore] Heart of the Silence drops its loot table {}", getLootTable().location());
        super.dropFromLootTable(source, recentlyHit);
    }

    /** The trophy of the victories after the end of the story (the loot table gives the Star Heart every time). */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (PlanetState.get(level.getServer()).isStarRekindled()) {
            ItemEntity trophy = new ItemEntity(level, getX(), getY() + 1.0, getZ(), new ItemStack(ModItems.SILENCE_TROPHY.get()));
            trophy.setUnlimitedLifetime();
            level.addFreshEntity(trophy);
            LOGGER.info("[gscore] Heart of the Silence drops a Trophy of the Silence (victory after the end of the story)");
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (level() instanceof ServerLevel level) {
            if (deathTime % 4 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.0, getZ(), 12, 1.6, 1.6, 1.6, 0.15);
            }
            if (deathTime % 20 == 0 && deathTime < DEATH_TICKS) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 5.0F, 0.5F + deathTime / 100.0F);
            }
            if (this.deathTime >= DEATH_TICKS && !isRemoved()) {
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 2.0, getZ(), 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.FLASH, getX(), getY() + 2.0, getZ(), 1, 0, 0, 0, 0);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 8.0F, 0.6F);
                level.broadcastEntityEvent(this, (byte) 60);
                remove(Entity.RemovalReason.KILLED);
            }
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (reason.shouldDestroy()) {
            discardShadows();
        }
        super.remove(reason);
    }

    @Override
    protected boolean isAlwaysExperienceDropper() {
        return true;
    }

    // ------------------------------------------------------------------ never leaves, never despawns

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    // ------------------------------------------------------------------ boss bar

    private void updateBar() {
        bossEvent.setProgress(Math.max(0.0F, Math.min(1.0F, getHealth() / getMaxHealth())));
        int phase = getPhase();
        int lit = phase == 1 ? litCount() : 0;
        int key = phase * 100 + lit * 10 + (fightLevel > 0 ? 1 : 0);
        if (key == lastBarKey) {
            return;
        }
        lastBarKey = key;
        bossEvent.setColor(phase == 1 ? BossEvent.BossBarColor.PURPLE : phase == 2 ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.RED);
        Component name = getDisplayName();
        if (fightLevel > 0) {
            name = Component.translatable("bossbar.gscore.silence_heart.level", name, fightLevel);
        }
        bossEvent.setName(phase == 1
                ? Component.translatable("bossbar.gscore.silence_heart.phase_1", name, lit, LANTERNS)
                : Component.translatable("bossbar.gscore.silence_heart.phase_" + phase, name));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        lastBarKey = -1;
    }

    // ------------------------------------------------------------------ save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Ready", ready);
        tag.putDouble("HealthTarget", healthTarget);
        tag.putInt("Phase", getPhase());
        tag.putInt("FightLevel", fightLevel);
        tag.putInt("ScaledPlayers", scaledPlayers);
        tag.putInt("Absent", absentTicks);
        tag.putInt("Collapsed", collapsedBands);
        tag.putLong("NextCollapse", nextCollapse);
        tag.putBoolean("ShadowsSummoned", shadowsSummoned);
        tag.putLongArray("LitAt", litAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ready = tag.getBoolean("Ready");
        healthTarget = tag.contains("HealthTarget") ? Math.max(1.0, tag.getDouble("HealthTarget")) : getMaxHealth();
        this.entityData.set(DATA_PHASE, Math.max(1, Math.min(3, tag.getInt("Phase"))));
        fightLevel = Math.max(0, tag.getInt("FightLevel"));
        scaledPlayers = Math.max(1, tag.getInt("ScaledPlayers"));
        absentTicks = tag.getInt("Absent");
        collapsedBands = tag.getInt("Collapsed");
        nextCollapse = tag.getLong("NextCollapse");
        shadowsSummoned = tag.getBoolean("ShadowsSummoned");
        long[] saved = tag.getLongArray("LitAt");
        for (int index = 0; index < LANTERNS; index++) {
            litAt[index] = index < saved.length ? saved[index] : NO_LIGHT;
        }
        if (hasCustomName()) {
            bossEvent.setName(getDisplayName());
        }
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_RESONATE;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    // ------------------------------------------------------------------ GeckoLib

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 4, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return state.setAndContinue(IDLE);
        }));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> PlayState.STOP)
                .triggerableAnim("cast", RawAnimation.begin().thenPlay("animation.silence_heart.cast"))
                .triggerableAnim("death", RawAnimation.begin().thenPlayAndHold("animation.silence_heart.death")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
