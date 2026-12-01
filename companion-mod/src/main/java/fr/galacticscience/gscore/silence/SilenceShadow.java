package fr.galacticscience.gscore.silence;

import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A shadow: the weakened copy of a player that the Heart of the Silence summons in phase 3. It wears the skin, the name, the
 * armor and the weapon of the player it copies, and hits like a plain monster. It leaves when the Heart is gone.
 */
public class SilenceShadow extends Monster {
    private static final EntityDataAccessor<Optional<UUID>> DATA_COPY =
            SynchedEntityData.defineId(SilenceShadow.class, EntityDataSerializers.OPTIONAL_UUID);

    @Nullable
    private UUID bossId;

    public SilenceShadow(EntityType<? extends SilenceShadow> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COPY, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Dresses the shadow as the player: skin (by id, the client looks it up), name, armor and what is in the hands. */
    public void copy(@Nullable ServerPlayer player, SilenceHeart boss, double health, double damage) {
        this.bossId = boss.getUUID();
        if (player != null) {
            this.entityData.set(DATA_COPY, Optional.of(player.getUUID()));
            setCustomName(Component.translatable("entity.gscore.silence_shadow.of", player.getDisplayName()));
            setCustomNameVisible(true);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot.getType() == EquipmentSlot.Type.HAND) {
                    setItemSlot(slot, player.getItemBySlot(slot).copy());
                    setDropChance(slot, 0.0F);
                }
            }
        }
        setAttribute(Attributes.MAX_HEALTH, health);
        setAttribute(Attributes.ATTACK_DAMAGE, damage);
        setHealth((float) health);
    }

    private void setAttribute(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    /** The player this shadow imitates, for the client to pick the skin. */
    public Optional<UUID> getCopiedPlayer() {
        return this.entityData.get(DATA_COPY);
    }

    public boolean belongsTo(UUID boss) {
        return boss.equals(bossId);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel server) {
            if (tickCount % 4 == 0) {
                server.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.9, getZ(), 1, 0.25, 0.7, 0.25, 0.01);
            }
            if (tickCount % 20 == 0 && !bossStillThere(server)) {
                server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.0, getZ(), 16, 0.3, 0.7, 0.3, 0.03);
                discard();
            }
        }
    }

    private boolean bossStillThere(ServerLevel server) {
        return bossId != null && server.getEntity(bossId) instanceof SilenceHeart heart && heart.isAlive();
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.getEntity() instanceof SilenceHeart;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (bossId != null) {
            tag.putUUID("Boss", bossId);
        }
        getCopiedPlayer().ifPresent(id -> tag.putUUID("Copy", id));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        bossId = tag.hasUUID("Boss") ? tag.getUUID("Boss") : null;
        this.entityData.set(DATA_COPY, tag.hasUUID("Copy") ? Optional.of(tag.getUUID("Copy")) : Optional.empty());
    }
}
