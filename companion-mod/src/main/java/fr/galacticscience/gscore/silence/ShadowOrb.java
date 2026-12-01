package fr.galacticscience.gscore.silence;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.registry.ModEntities;
import fr.galacticscience.gscore.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * An orb of shadow thrown by the Heart of the Silence: slow, it follows a player and bursts on contact. A blow from a player
 * (or an arrow) destroys it before it arrives, and then it does nothing.
 */
public class ShadowOrb extends ThrowableItemProjectile {
    private static final int LIFETIME = 260;
    private static final double SPEED = 0.24;
    private static final double TURN = 0.1;
    private static final double BLAST_RADIUS = 1.9;

    private float damage = 10.0F;
    @Nullable
    private UUID targetId;

    public ShadowOrb(EntityType<? extends ShadowOrb> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public ShadowOrb(Level level, SilenceHeart owner, float damage) {
        this(ModEntities.SHADOW_ORB.get(), level);
        setOwner(owner);
        this.damage = damage;
    }

    public void setTarget(@Nullable Entity target) {
        this.targetId = target == null ? null : target.getUUID();
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.SHADOW_ORB.get();
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public float getPickRadius() {
        return 0.3F;
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel server) {
            if (tickCount > LIFETIME) {
                server.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.02);
                discard();
                return;
            }
            steer(server);
            if (tickCount % 2 == 0) {
                server.sendParticles(ParticleTypes.PORTAL, getX(), getY(), getZ(), 4, 0.25, 0.25, 0.25, 0.1);
                server.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(), getZ(), 1, 0.15, 0.15, 0.15, 0.0);
            }
        }
        super.tick();
    }

    /** Turns a little towards the chosen player every tick, at a constant slow speed. */
    private void steer(ServerLevel server) {
        Player target = null;
        if (targetId != null && server.getEntity(targetId) instanceof Player chosen && chosen.isAlive() && !chosen.isSpectator()) {
            target = chosen;
        }
        if (target == null) {
            target = server.getNearestPlayer(this, 40.0);
        }
        Vec3 current = getDeltaMovement();
        if (target == null) {
            if (current.lengthSqr() > 1.0E-6) {
                setDeltaMovement(current.normalize().scale(SPEED));
            }
            return;
        }
        Vec3 want = target.getBoundingBox().getCenter().subtract(position()).normalize();
        if (current.lengthSqr() < 1.0E-6) {
            current = want;
        }
        Vec3 direction = current.normalize().scale(1.0 - TURN).add(want.scale(TURN)).normalize();
        setDeltaMovement(direction.scale(SPEED));
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !(entity instanceof SilenceHeart) && !(entity instanceof SilenceShadow)
                && !(entity instanceof ShadowOrb);
    }

    /** Hit by a player or an arrow: the orb is destroyed, harmlessly. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || source.getEntity() instanceof SilenceHeart || source.getEntity() instanceof SilenceShadow) {
            return false;
        }
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 18, 0.3, 0.3, 0.3, 0.08);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.6F, 0.7F);
            discard();
        }
        return true;
    }

    @Override
    protected void onHit(HitResult result) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        Vec3 at = result.getLocation();
        server.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 22, 0.5, 0.5, 0.5, 0.05);
        server.sendParticles(ParticleTypes.PORTAL, at.x, at.y, at.z, 40, 0.6, 0.6, 0.6, 0.4);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.3F, 1.5F);
        Entity owner = getOwner();
        for (Player victim : server.getEntitiesOfClass(Player.class, new AABB(at, at).inflate(BLAST_RADIUS), player -> !player.isSpectator())) {
            victim.hurt(owner instanceof SilenceHeart heart ? heart.damageSources().mobAttack(heart) : damageSources().magic(), damage);
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
        if (targetId != null) {
            tag.putUUID("Target", targetId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.contains("Damage") ? tag.getFloat("Damage") : 10.0F;
        targetId = tag.hasUUID("Target") ? tag.getUUID("Target") : null;
    }
}
