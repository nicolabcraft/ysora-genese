package fr.galacticscience.gscore.civilization;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.archive.RuinGuards;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Warden of the Vault: a husk of the Architects, one and a half times bigger, in armor, that keeps the sealed vault. It is
 * a vanilla husk with the data of a boss on purpose (the pack's mob tweaks keep working) and three mechanics:
 * <ul>
 * <li>every 10 seconds, when a player is close, a stone pulse (ring of dust, then damage, knockback and slowness);</li>
 * <li>at 66 % and 33 % health, the Stone Echoes of the vault wake up around it;</li>
 * <li>below 33 %, it gets faster.</li>
 * </ul>
 * Its health grows with the players around it when the fight begins. It never despawns and has its own boss bar.
 */
public class VaultWarden extends Husk {
    private static final ResourceLocation ENRAGED_ID = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "vault_warden_enraged");
    private static final int PULSE_EVERY = 200;
    private static final int WINDUP = 25;
    private static final double PULSE_RADIUS = 6.5;
    private static final double BASE_HEALTH = 240.0;

    private final ServerBossEvent bossEvent = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_6);
    private int pulseCooldown = PULSE_EVERY / 2;
    private int windup;
    private int echoStage;
    private boolean scaled;
    private boolean enraged;

    public VaultWarden(EntityType<? extends VaultWarden> type, Level level) {
        super(type, level);
        this.xpReward = 150;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, BASE_HEALTH)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ARMOR_TOUGHNESS, 2.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.SCALE, 1.5);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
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
        bossEvent.setName(getDisplayName());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossEvent.setProgress(getHealth() / getMaxHealth());
        LivingEntity target = getTarget();
        if (target == null || !(level() instanceof ServerLevel server)) {
            return;
        }
        if (!scaled) {
            scaled = true;
            int players = server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(32.0),
                    p -> !p.isSpectator() && !p.isCreative()).size();
            if (players > 1) {
                double health = BASE_HEALTH * (1.0 + 0.5 * (players - 1));
                getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
                setHealth((float) health);
            }
        }
        float share = getHealth() / getMaxHealth();
        if (echoStage == 0 && share <= 0.66F || echoStage == 1 && share <= 0.33F) {
            echoStage++;
            ServerPlayer near = target instanceof ServerPlayer p ? p : null;
            RuinGuards.wake(server, blockPosition().below(), near);
        }
        if (!enraged && share <= 0.33F) {
            enraged = true;
            getAttribute(Attributes.MOVEMENT_SPEED).addTransientModifier(
                    new AttributeModifier(ENRAGED_ID, 0.06, AttributeModifier.Operation.ADD_VALUE));
            server.playSound(null, blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 2.0F, 0.5F);
        }
        pulse(server, target);
    }

    private void pulse(ServerLevel server, LivingEntity target) {
        if (windup > 0) {
            windup--;
            double radius = PULSE_RADIUS * (1.0 - windup / (double) WINDUP);
            for (int i = 0; i < 24; i++) {
                double angle = i * Math.PI / 12.0;
                server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX() + Math.cos(angle) * radius, getY() + 0.2,
                        getZ() + Math.sin(angle) * radius, 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (windup == 0) {
                strike(server);
            }
        } else if (--pulseCooldown <= 0 && distanceToSqr(target) < 100.0) {
            windup = WINDUP;
            pulseCooldown = PULSE_EVERY;
            server.playSound(null, blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 2.0F, 0.4F);
        }
    }

    private void strike(ServerLevel server) {
        server.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5F, 0.6F);
        server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.3, getZ(), 6, PULSE_RADIUS / 3.0, 0.1,
                PULSE_RADIUS / 3.0, 0.0);
        List<Player> hit = server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(PULSE_RADIUS, 1.5, PULSE_RADIUS),
                p -> !p.isSpectator() && !p.isCreative() && p.onGround());
        for (Player player : hit) {
            player.hurt(damageSources().mobAttack(this), 7.0F);
            Vec3 away = player.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
            player.push(away.x * 1.1, 0.55, away.z * 1.1);
            player.hurtMarked = true;
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        bossEvent.setProgress(0.0F);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        bossEvent.removeAllPlayers();
    }
}
