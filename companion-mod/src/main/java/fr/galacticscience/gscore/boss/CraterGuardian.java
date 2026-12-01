package fr.galacticscience.gscore.boss;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModTags;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Crater Guardian: a regolith golem in three phases.
 * <ul>
 * <li>Phase 1, 100 to 66 % health: a shell of regolith keeps it at 20 % damage while four pillars stand.</li>
 * <li>Phase 2, 66 to 33 %: a local storm (telegraphed bolts), a blinding pulse, extinguished echoes.</li>
 * <li>Phase 3, below 33 %: enraged, charges, and it heals while it touches regolith.</li>
 * </ul>
 * It stays inside its arena, never despawns and removes its echoes when it dies.
 */
public class CraterGuardian extends Monster implements GeoEntity {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final String ECHO_TAG_PREFIX = "gscore_echo:";
    public static final ResourceLocation VICTORY_ADVANCEMENT =
            ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "boss/crater_guardian");
    private static final ResourceLocation ENRAGED_ID = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "enraged");
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(CraterGuardian.class, EntityDataSerializers.INT);

    /** Health shares at which phases 2 and 3 begin. */
    public static final float PHASE_2_AT = 0.66F;
    public static final float PHASE_3_AT = 0.33F;
    private static final int DEATH_TICKS = 40;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.crater_guardian.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.crater_guardian.walk");

    private static final DustParticleOptions STORM_DUST = new DustParticleOptions(new Vector3f(0.3F, 0.9F, 1.0F), 1.3F);

    /** The attacks that have their own cooldown. */
    public enum Attack { SLAM, THROW, STORM, ECHOES, PULSE, CHARGE }

    /** A bolt waiting to fall: a ring on the ground, then the strike. */
    private static final class Strike {
        final Vec3 pos;
        int ticksLeft;

        Strike(Vec3 pos, int ticksLeft) {
            this.pos = pos;
            this.ticksLeft = ticksLeft;
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarOverlay.NOTCHED_6);
    private final long[] readyAt = new long[Attack.values().length];
    private final List<BlockPos> pillarBases = new ArrayList<>();
    private final List<Strike> strikes = new ArrayList<>();

    @Nullable
    private BlockPos arena;
    private boolean arenaReady;
    private int brokenMask;
    private int scaledPlayers = 1;
    private long lastShellHint;
    private long lastRegenNotice;
    private int lastBarShell = -1;
    private int lastBarPhase;

    public CraterGuardian(EntityType<? extends CraterGuardian> type, Level level) {
        super(type, level);
        this.xpReward = 300;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    // ------------------------------------------------------------------ setup

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, 1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new GuardianGoals.ReturnToArenaGoal(this));
        this.goalSelector.addGoal(2, new GuardianGoals.ChargeGoal(this));
        this.goalSelector.addGoal(2, new GuardianGoals.SlamGoal(this));
        this.goalSelector.addGoal(3, new GuardianGoals.StormGoal(this));
        this.goalSelector.addGoal(3, new GuardianGoals.EchoGoal(this));
        this.goalSelector.addGoal(3, new GuardianGoals.PulseGoal(this));
        this.goalSelector.addGoal(4, new GuardianGoals.ThrowGoal(this));
        this.goalSelector.addGoal(5, new MeleeAttackGoal(this, 1.1, false));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Called once when the Guardian is brought into the world: arena, pillars, health for the players present. */
    public void initArena(ServerLevel level, BlockPos center, int players) {
        if (arenaReady) {
            return;
        }
        arenaReady = true;
        arena = center;
        scaledPlayers = Math.max(1, players);
        setAttribute(Attributes.ARMOR, GuardianConfig.ARMOR.get());
        setAttribute(Attributes.ATTACK_DAMAGE, GuardianConfig.MELEE_DAMAGE.get());
        double max = healthFor(scaledPlayers);
        setAttribute(Attributes.MAX_HEALTH, max);
        setHealth((float) max);

        pillarBases.clear();
        brokenMask = 0;
        for (BlockPos base : GuardianArena.pillarBases(level, center)) {
            pillarBases.add(base);
            for (int i = 0; i < GuardianArena.PILLAR_HEIGHT; i++) {
                level.setBlock(base.above(i), ModBlocks.REGOLITH_PILLAR.get().defaultBlockState(), 3);
            }
        }
        long now = level.getGameTime();
        for (Attack attack : Attack.values()) {
            readyAt[attack.ordinal()] = now + 40 + random.nextInt(60);
        }
        level.playSound(null, center, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 4.0F, 0.6F);
        level.playSound(null, center, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3.0F, 0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.getX() + 0.5, center.getY() + 1, center.getZ() + 0.5, 1, 0, 0, 0, 0);
        updateBar();
        LOGGER.info("[gscore] Crater Guardian awakens at {} for {} player(s): {} health, {} pillars",
                center.toShortString(), scaledPlayers, max, pillarBases.size());
        GuardianArena.tell(level, center, Component.translatable("message.gscore.guardian.awake", pillarBases.size()));
    }

    private double healthFor(int players) {
        return GuardianConfig.HEALTH.get() * (1.0 + GuardianConfig.EXTRA_PLAYER_HEALTH.get() * Math.max(0, players - 1));
    }

    private void setAttribute(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    // ------------------------------------------------------------------ state

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    @Nullable
    public BlockPos getArena() {
        return arena;
    }

    public boolean hasArena() {
        return arena != null;
    }

    public double distanceToArenaSqr(Entity entity) {
        if (arena == null) {
            return 0.0;
        }
        double dx = entity.getX() - (arena.getX() + 0.5);
        double dz = entity.getZ() - (arena.getZ() + 0.5);
        return dx * dx + dz * dz;
    }

    public boolean ready(Attack attack) {
        return level().getGameTime() >= readyAt[attack.ordinal()];
    }

    public void cooldown(Attack attack, int ticks) {
        readyAt[attack.ordinal()] = level().getGameTime() + ticks;
    }

    public int intactPillars() {
        return pillarBases.size() - Integer.bitCount(brokenMask);
    }

    public static boolean isEcho(Entity entity) {
        for (String tag : entity.getTags()) {
            if (tag.startsWith(ECHO_TAG_PREFIX)) {
                return true;
            }
        }
        return false;
    }

    /** Something the Guardian's attacks may hurt: not itself, not its echoes, not spectators. */
    public boolean isVictim(Entity entity) {
        return entity instanceof LivingEntity && entity != this && !(entity instanceof CraterGuardian)
                && !isEcho(entity) && !entity.isSpectator() && entity.isAlive();
    }

    public List<LivingEntity> victimsIn(AABB box) {
        return level().getEntitiesOfClass(LivingEntity.class, box, EntitySelector.NO_SPECTATORS.and(this::isVictim));
    }

    public void hurtVictim(LivingEntity victim, double damage, double knockback, double lift) {
        victim.hurt(damageSources().mobAttack(this), (float) damage);
        double dx = victim.getX() - getX();
        double dz = victim.getZ() - getZ();
        double length = Math.max(0.001, Math.sqrt(dx * dx + dz * dz));
        victim.setDeltaMovement(victim.getDeltaMovement().add(dx / length * knockback, lift, dz / length * knockback));
        victim.hurtMarked = true;
    }

    public ServerLevel serverLevel() {
        return (ServerLevel) level();
    }

    // ------------------------------------------------------------------ server tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = serverLevel();
        if (!arenaReady) {
            initArena(level, blockPosition(), GuardianArena.countPlayers(level, blockPosition()));
        }
        if (tickCount % 5 == 0) {
            checkPillars(level);
            updatePhase();
        }
        if (tickCount % 20 == 0) {
            regenerate(level);
            rescale(level);
        }
        tickStrikes(level);
        updateBar();
    }

    private void checkPillars(ServerLevel level) {
        for (int i = 0; i < pillarBases.size(); i++) {
            if ((brokenMask & (1 << i)) != 0) {
                continue;
            }
            BlockPos base = pillarBases.get(i);
            if (!level.isLoaded(base) || pillarStands(level, base)) {
                continue;
            }
            brokenMask |= 1 << i;
            for (int h = 0; h < GuardianArena.PILLAR_HEIGHT; h++) {
                BlockPos pos = base.above(h);
                if (GuardianArena.isPillar(level.getBlockState(pos))) {
                    level.levelEvent(2001, pos, net.minecraft.world.level.block.Block.getId(level.getBlockState(pos)));
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
            level.playSound(null, base, SoundEvents.ANVIL_DESTROY, SoundSource.HOSTILE, 2.0F, 0.6F);
            int left = intactPillars();
            LOGGER.info("[gscore] Crater Guardian pillar {} broken, {} left", i + 1, left);
            GuardianArena.tell(level, arena != null ? arena : blockPosition(), Component.translatable(
                    left > 0 ? "message.gscore.guardian.pillar" : "message.gscore.guardian.shell_down", left, pillarBases.size()));
        }
    }

    private static boolean pillarStands(ServerLevel level, BlockPos base) {
        for (int h = 0; h < GuardianArena.PILLAR_HEIGHT; h++) {
            if (!GuardianArena.isPillar(level.getBlockState(base.above(h)))) {
                return false;
            }
        }
        return true;
    }

    /** Phases only ever advance: healing in phase 3 does not bring phase 2 back. */
    private void updatePhase() {
        if (isDeadOrDying()) {
            return;
        }
        float share = getHealth() / getMaxHealth();
        int computed = share <= PHASE_3_AT + 0.0005F ? 3 : share <= PHASE_2_AT + 0.0005F ? 2 : 1;
        if (computed > getPhase()) {
            int old = getPhase();
            this.entityData.set(DATA_PHASE, computed);
            applyPhaseModifiers();
            LOGGER.info("[gscore] Crater Guardian phase {} -> {} at {}/{} health", old, computed, getHealth(), getMaxHealth());
            ServerLevel level = serverLevel();
            triggerAnim("attack", "cast");
            level.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2.5F, 0.7F);
            GuardianArena.tell(level, blockPosition(), Component.translatable("message.gscore.guardian.phase_" + computed));
        }
    }

    private void applyPhaseModifiers() {
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(ENRAGED_ID);
        if (getPhase() >= 3) {
            speed.addTransientModifier(new AttributeModifier(ENRAGED_ID, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Phase 3: one health per second (configurable) while the feet touch regolith. */
    private void regenerate(ServerLevel level) {
        if (getPhase() < 3 || getHealth() >= getMaxHealth() || !onGround() || !standsOnRegolith(level)) {
            return;
        }
        heal(GuardianConfig.REGEN_PER_SECOND.get().floatValue());
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.6, getZ(), 6, 0.7, 0.9, 0.7, 0.0);
        if (level.getGameTime() - lastRegenNotice > 300) {
            lastRegenNotice = level.getGameTime();
            GuardianArena.tell(level, blockPosition(), Component.translatable("message.gscore.guardian.regen"));
        }
    }

    private boolean standsOnRegolith(ServerLevel level) {
        AABB box = getBoundingBox();
        int y = (int) Math.floor(box.minY - 0.2);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = (int) Math.floor(box.minX); x <= (int) Math.floor(box.maxX); x++) {
            for (int z = (int) Math.floor(box.minZ); z <= (int) Math.floor(box.maxZ); z++) {
                BlockState state = level.getBlockState(cursor.set(x, y, z));
                if (state.is(ModTags.REGOLITH_GROUND)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** More players in the arena than the health was sized for: it grows, and the extra is added to the current health. */
    private void rescale(ServerLevel level) {
        if (arena == null) {
            return;
        }
        int players = GuardianArena.countPlayers(level, arena);
        if (players > scaledPlayers) {
            double before = getMaxHealth();
            scaledPlayers = players;
            double max = healthFor(players);
            setAttribute(Attributes.MAX_HEALTH, max);
            setHealth((float) Math.min(max, getHealth() + (max - before)));
            LOGGER.info("[gscore] Crater Guardian health scaled to {} for {} players", max, players);
        }
    }

    // ------------------------------------------------------------------ bolts

    public void addStrike(Vec3 pos, int delay) {
        strikes.add(new Strike(pos, delay));
    }

    private void tickStrikes(ServerLevel level) {
        Iterator<Strike> it = strikes.iterator();
        while (it.hasNext()) {
            Strike strike = it.next();
            strike.ticksLeft--;
            if (strike.ticksLeft % 2 == 0) {
                GuardianGoals.ring(level, STORM_DUST, strike.pos.x, strike.pos.y + 0.1, strike.pos.z, 2.5, 20);
            }
            if (strike.ticksLeft > 0) {
                continue;
            }
            it.remove();
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(strike.pos);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
            AABB box = new AABB(strike.pos, strike.pos).inflate(2.5, 3.0, 2.5);
            for (LivingEntity victim : victimsIn(box)) {
                victim.hurt(damageSources().mobAttack(this), GuardianConfig.LIGHTNING_DAMAGE.get().floatValue());
            }
        }
    }

    // ------------------------------------------------------------------ echoes

    public List<Husk> echoes() {
        String tag = ECHO_TAG_PREFIX + getUUID();
        return level().getEntitiesOfClass(Husk.class, getBoundingBox().inflate(96.0), husk -> husk.getTags().contains(tag));
    }

    /** One extinguished echo: a vanilla husk with another name, tied to this Guardian by a tag. */
    public void spawnEcho(ServerLevel level, Vec3 pos) {
        Husk echo = EntityType.HUSK.create(level);
        if (echo == null) {
            return;
        }
        echo.moveTo(pos.x, pos.y, pos.z, random.nextFloat() * 360.0F, 0.0F);
        echo.setCustomName(Component.translatable("entity.gscore.extinguished_echo"));
        echo.setCustomNameVisible(true);
        echo.setPersistenceRequired();
        echo.addTag(ECHO_TAG_PREFIX + getUUID());
        if (getTarget() != null) {
            echo.setTarget(getTarget());
        }
        level.addFreshEntity(echo);
        level.sendParticles(ParticleTypes.SOUL, pos.x, pos.y + 1.0, pos.z, 12, 0.3, 0.6, 0.3, 0.02);
    }

    private void discardEchoes() {
        if (level().isClientSide) {
            return;
        }
        for (Husk echo : echoes()) {
            serverLevel().sendParticles(ParticleTypes.SOUL, echo.getX(), echo.getY() + 1.0, echo.getZ(), 10, 0.3, 0.6, 0.3, 0.02);
            echo.discard();
        }
    }

    // ------------------------------------------------------------------ damage

    /**
     * Phase rules applied to the damage that is about to land (after armor): the shell of phase 1, and the
     * rule that one blow never skips a phase. Called by {@link GuardianEvents} from {@code LivingDamageEvent.Pre}.
     */
    public float adjustDamage(DamageSource source, float damage) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return damage;
        }
        int phase = getPhase();
        int intact = intactPillars();
        if (phase == 1 && intact > 0) {
            float shell = intact / (float) Math.max(1, pillarBases.size());
            damage *= 1.0F - (1.0F - GuardianConfig.SHELL_DAMAGE_MULTIPLIER.get().floatValue()) * shell;
            hintShell(source, intact);
        }
        if (phase < 3) {
            float floor = getMaxHealth() * (phase == 1 ? PHASE_2_AT : PHASE_3_AT);
            damage = Math.min(damage, Math.max(0.0F, getHealth() - floor));
        }
        return damage;
    }

    private void hintShell(DamageSource source, int intact) {
        if (source.getEntity() instanceof ServerPlayer player && level().getGameTime() - lastShellHint > 60) {
            lastShellHint = level().getGameTime();
            player.displayClientMessage(Component.translatable("message.gscore.guardian.shell_hint", intact, pillarBases.size()), true);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            updatePhase();
        }
        return hurt;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && arena != null && distanceToArenaSqr(target) > GuardianArena.sq(GuardianConfig.LEASH_RADIUS.get() + 4.0)) {
            target = null;
        }
        super.setTarget(target);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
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
        discardEchoes();
        strikes.clear();
        int awarded = 0;
        AdvancementHolder advancement = level.getServer().getAdvancements().get(VICTORY_ADVANCEMENT);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) <= GuardianArena.sq(GuardianArena.NEWS_RADIUS)) {
                awarded++;
                if (advancement != null) {
                    player.getAdvancements().award(advancement, "killed");
                }
            }
        }
        LOGGER.info("[gscore] Crater Guardian defeated, {} player(s) credited", awarded);
        GuardianArena.tell(level, blockPosition(), Component.translatable("message.gscore.guardian.defeated"));
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= DEATH_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (reason.shouldDestroy()) {
            discardEchoes();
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
        int shell = phase == 1 ? intactPillars() : 0;
        if (phase != lastBarPhase || shell != lastBarShell) {
            lastBarPhase = phase;
            lastBarShell = shell;
            bossEvent.setColor(phase == 1 ? BossEvent.BossBarColor.WHITE
                    : phase == 2 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
            Component name = getDisplayName();
            bossEvent.setName(shell > 0
                    ? Component.translatable("bossbar.gscore.crater_guardian.shell", name, shell, pillarBases.size())
                    : name);
        }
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
        lastBarShell = -1;
    }

    // ------------------------------------------------------------------ save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("ArenaReady", arenaReady);
        if (arena != null) {
            tag.putIntArray("Arena", new int[] {arena.getX(), arena.getY(), arena.getZ()});
        }
        tag.putInt("Phase", getPhase());
        tag.putInt("BrokenMask", brokenMask);
        tag.putInt("ScaledPlayers", scaledPlayers);
        long[] bases = new long[pillarBases.size()];
        for (int i = 0; i < bases.length; i++) {
            bases[i] = pillarBases.get(i).asLong();
        }
        tag.putLongArray("Pillars", bases);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        arenaReady = tag.getBoolean("ArenaReady");
        int[] centre = tag.getIntArray("Arena");
        arena = centre.length == 3 ? new BlockPos(centre[0], centre[1], centre[2]) : null;
        this.entityData.set(DATA_PHASE, Math.max(1, Math.min(3, tag.getInt("Phase"))));
        brokenMask = tag.getInt("BrokenMask");
        scaledPlayers = Math.max(1, tag.getInt("ScaledPlayers"));
        pillarBases.clear();
        for (long packed : tag.getLongArray("Pillars")) {
            pillarBases.add(BlockPos.of(packed));
        }
        applyPhaseModifiers();
        if (hasCustomName()) {
            bossEvent.setName(getDisplayName());
        }
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_DAMAGE;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.6F);
    }

    // ------------------------------------------------------------------ GeckoLib

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 6, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return state.setAndContinue(state.isMoving() ? WALK : IDLE);
        }));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> PlayState.STOP)
                .triggerableAnim("slam", RawAnimation.begin().thenPlay("animation.crater_guardian.slam"))
                .triggerableAnim("throw", RawAnimation.begin().thenPlay("animation.crater_guardian.throw"))
                .triggerableAnim("charge", RawAnimation.begin().thenPlay("animation.crater_guardian.charge"))
                .triggerableAnim("cast", RawAnimation.begin().thenPlay("animation.crater_guardian.cast"))
                .triggerableAnim("death", RawAnimation.begin().thenPlayAndHold("animation.crater_guardian.death")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    /** Particles shared by the goals: a cloud of regolith at a spot. */
    public void dustCloud(ServerLevel level, double x, double y, double z, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.REGOLITH.get().defaultBlockState()),
                x, y, z, count, 1.2, 0.2, 1.2, 0.1);
    }
}
