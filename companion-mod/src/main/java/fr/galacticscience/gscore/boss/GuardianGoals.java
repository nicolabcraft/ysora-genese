package fr.galacticscience.gscore.boss;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.joml.Vector3f;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The goals of the Crater Guardian. Every attack is its own goal with a windup that the players can
 * read (particles on the ground, a sound, an animation), a moment of impact and a short recovery.
 */
public final class GuardianGoals {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final DustParticleOptions DANGER = new DustParticleOptions(new Vector3f(1.0F, 0.4F, 0.1F), 1.4F);
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.3F, 0.9F, 1.0F), 1.3F);

    /** A circle of particles on a horizontal plane. */
    static void ring(ServerLevel level, ParticleOptions particle, double x, double y, double z, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = 2.0 * Math.PI * i / points;
            level.sendParticles(particle, x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** Common shape: runs for a fixed number of ticks, never interrupted, the Guardian stands still in it. */
    abstract static class TimedAttack extends Goal {
        protected final CraterGuardian boss;
        protected int tick;

        TimedAttack(CraterGuardian boss) {
            this.boss = boss;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        abstract int duration();

        abstract void begin();

        abstract void step();

        abstract void finish();

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return tick < duration() && boss.isAlive();
        }

        @Override
        public void start() {
            tick = 0;
            boss.getNavigation().stop();
            LOGGER.debug("[gscore] Guardian goal {} starts in phase {}", getClass().getSimpleName(), boss.getPhase());
            begin();
        }

        @Override
        public void tick() {
            tick++;
            step();
        }

        @Override
        public void stop() {
            finish();
        }

        protected LivingEntity target() {
            return boss.getTarget();
        }

        protected void face(LivingEntity target) {
            boss.getLookControl().setLookAt(target, 60.0F, 60.0F);
        }
    }

    // ---------------------------------------------------------------------------------- arena

    /** Outside the leash, or fallen into a pit, the Guardian drops everything and goes back to the centre (teleported if stuck or fallen). */
    public static final class ReturnToArenaGoal extends Goal {
        private final CraterGuardian boss;
        private int stuck;

        public ReturnToArenaGoal(CraterGuardian boss) {
            this.boss = boss;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private static final double MAX_FALL = 12.0;

        private double leash() {
            return GuardianConfig.LEASH_RADIUS.get();
        }

        /** Far above or below the arena: it fell into a pit or was pushed up a cliff. */
        private boolean offLevel() {
            BlockPos centre = boss.getArena();
            return centre != null && Math.abs(boss.getY() - centre.getY()) > MAX_FALL;
        }

        @Override
        public boolean canUse() {
            return boss.hasArena() && (boss.distanceToArenaSqr(boss) > GuardianArena.sq(leash()) || offLevel());
        }

        @Override
        public boolean canContinueToUse() {
            return boss.hasArena() && (boss.distanceToArenaSqr(boss) > GuardianArena.sq(leash() * 0.6) || offLevel());
        }

        @Override
        public void start() {
            stuck = 0;
            LivingEntity target = boss.getTarget();
            if (target != null && boss.distanceToArenaSqr(target) > GuardianArena.sq(leash())) {
                boss.setTarget(null);
            }
        }

        @Override
        public void tick() {
            BlockPos centre = boss.getArena();
            if (centre == null) {
                return;
            }
            stuck++;
            if (stuck % 10 == 1) {
                boss.getNavigation().moveTo(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5, 1.3);
            }
            if (boss.distanceToArenaSqr(boss) > GuardianArena.sq(leash() + 10.0) || stuck > 120 || offLevel()) {
                boss.teleportTo(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5);
                boss.getNavigation().stop();
                stuck = 0;
            }
        }
    }

    // ---------------------------------------------------------------------------------- slam

    /** The ground slam: a ring on the ground for one second, then damage and knockback inside it. */
    public static final class SlamGoal extends TimedAttack {
        private static final double RADIUS = 5.0;
        private static final int WINDUP = 20;

        public SlamGoal(CraterGuardian boss) {
            super(boss);
        }

        @Override
        public boolean canUse() {
            LivingEntity target = boss.getTarget();
            return target != null && boss.ready(CraterGuardian.Attack.SLAM) && boss.distanceTo(target) <= RADIUS + 0.5;
        }

        @Override
        int duration() {
            return WINDUP + 10;
        }

        @Override
        void begin() {
            boss.triggerAnim("attack", "slam");
            boss.level().playSound(null, boss.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 0.6F);
        }

        @Override
        void step() {
            ServerLevel level = boss.serverLevel();
            if (tick < WINDUP) {
                if (target() != null && tick < 12) {
                    face(target());
                }
                ring(level, DANGER, boss.getX(), boss.getY() + 0.1, boss.getZ(), RADIUS, 28);
                ring(level, DANGER, boss.getX(), boss.getY() + 0.1, boss.getZ(), RADIUS * tick / WINDUP, 14);
            } else if (tick == WINDUP) {
                level.playSound(null, boss.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0F, 0.6F);
                boss.dustCloud(level, boss.getX(), boss.getY() + 0.2, boss.getZ(), 80);
                level.sendParticles(ParticleTypes.EXPLOSION, boss.getX(), boss.getY() + 0.3, boss.getZ(), 6, RADIUS / 2, 0.1, RADIUS / 2, 0.0);
                AABB box = boss.getBoundingBox().inflate(RADIUS, 1.0, RADIUS);
                for (LivingEntity victim : boss.victimsIn(box)) {
                    double dx = victim.getX() - boss.getX();
                    double dz = victim.getZ() - boss.getZ();
                    if (dx * dx + dz * dz <= RADIUS * RADIUS && victim.getY() < boss.getY() + 2.5) {
                        boss.hurtVictim(victim, GuardianConfig.SLAM_DAMAGE.get(), 1.6, 0.5);
                    }
                }
            }
        }

        @Override
        void finish() {
            boss.cooldown(CraterGuardian.Attack.SLAM, boss.getPhase() == 3 ? 50 : 90);
        }
    }

    // ---------------------------------------------------------------------------------- throw

    /** Throws regolith boulders that burst into blocks which crumble away a few seconds later. */
    public static final class ThrowGoal extends TimedAttack {
        public ThrowGoal(CraterGuardian boss) {
            super(boss);
        }

        @Override
        public boolean canUse() {
            LivingEntity target = boss.getTarget();
            if (target == null || !boss.ready(CraterGuardian.Attack.THROW)) {
                return false;
            }
            double distance = boss.distanceTo(target);
            return distance >= 6.0 && distance <= 26.0 && boss.hasLineOfSight(target);
        }

        @Override
        int duration() {
            return 24;
        }

        @Override
        void begin() {
            boss.triggerAnim("attack", "throw");
            boss.level().playSound(null, boss.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 2.0F, 0.5F);
        }

        @Override
        void step() {
            if (target() != null && tick < 12) {
                face(target());
            }
            if (tick == 12 && target() != null) {
                int count = boss.getPhase() == 3 ? 3 : boss.getPhase() == 2 ? 2 : 1;
                LivingEntity target = target();
                for (int i = 0; i < count; i++) {
                    RegolithBoulder boulder = new RegolithBoulder(ModEntities.REGOLITH_BOULDER.get(), boss.level());
                    boulder.setOwner(boss);
                    boulder.setPos(boss.getX(), boss.getY() + 2.6, boss.getZ());
                    double dx = target.getX() - boss.getX() + (i - (count - 1) / 2.0) * 2.5;
                    double dz = target.getZ() - boss.getZ();
                    double dy = target.getEyeY() - 0.3 - boulder.getY();
                    boulder.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.5F, 2.0F);
                    boss.level().addFreshEntity(boulder);
                }
                boss.level().playSound(null, boss.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 2.0F, 0.4F);
            }
        }

        @Override
        void finish() {
            boss.cooldown(CraterGuardian.Attack.THROW, boss.getPhase() == 1 ? 80 : boss.getPhase() == 2 ? 130 : 60);
        }
    }

    // ---------------------------------------------------------------------------------- storm

    /** Phase 2 and later: marks players with rings of light, bolts fall on them 1.5 seconds later. */
    public static final class StormGoal extends TimedAttack {
        public StormGoal(CraterGuardian boss) {
            super(boss);
        }

        private List<Player> players() {
            double range = 28.0;
            return boss.level().getEntitiesOfClass(Player.class, boss.getBoundingBox().inflate(range),
                    player -> boss.isVictim(player) && boss.distanceTo(player) <= range);
        }

        @Override
        public boolean canUse() {
            return boss.getPhase() >= 2 && boss.getTarget() != null && boss.ready(CraterGuardian.Attack.STORM)
                    && !players().isEmpty();
        }

        @Override
        int duration() {
            return 22;
        }

        @Override
        void begin() {
            boss.triggerAnim("attack", "cast");
            boss.level().playSound(null, boss.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.5F, 1.4F);
        }

        @Override
        void step() {
            if (tick == 10) {
                List<Player> players = players();
                int marks = Math.min(players.size(), 1 + boss.getPhase());
                for (int i = 0; i < marks; i++) {
                    Player player = players.get(boss.getRandom().nextInt(players.size()));
                    boss.addStrike(player.position(), 30);
                }
            }
        }

        @Override
        void finish() {
            boss.cooldown(CraterGuardian.Attack.STORM, boss.getPhase() == 2 ? 130 : 200);
        }
    }

    // ---------------------------------------------------------------------------------- pulse

    /** A short wave of darkness: the ring grows for a second, everyone inside it is blinded briefly. */
    public static final class PulseGoal extends TimedAttack {
        private static final double RADIUS = 14.0;
        private static final int WINDUP = 24;

        public PulseGoal(CraterGuardian boss) {
            super(boss);
        }

        @Override
        public boolean canUse() {
            LivingEntity target = boss.getTarget();
            return boss.getPhase() >= 2 && target != null && boss.ready(CraterGuardian.Attack.PULSE)
                    && boss.distanceTo(target) <= RADIUS;
        }

        @Override
        int duration() {
            return WINDUP + 8;
        }

        @Override
        void begin() {
            boss.triggerAnim("attack", "cast");
            boss.level().playSound(null, boss.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 3.0F, 0.8F);
        }

        @Override
        void step() {
            ServerLevel level = boss.serverLevel();
            if (tick <= WINDUP) {
                ring(level, CYAN, boss.getX(), boss.getY() + 1.0, boss.getZ(), RADIUS * tick / WINDUP, 40);
            }
            if (tick == WINDUP) {
                level.playSound(null, boss.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3.0F, 0.9F);
                for (Player player : level.getEntitiesOfClass(Player.class, boss.getBoundingBox().inflate(RADIUS), boss::isVictim)) {
                    if (boss.distanceTo(player) <= RADIUS) {
                        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
                    }
                }
            }
        }

        @Override
        void finish() {
            boss.cooldown(CraterGuardian.Attack.PULSE, 360);
        }
    }

    // ---------------------------------------------------------------------------------- echoes

    /** Phase 2 and later: two to four extinguished echoes rise around the Guardian, when few are left. */
    public static final class EchoGoal extends TimedAttack {
        private static final int MAX_ALIVE = 6;

        public EchoGoal(CraterGuardian boss) {
            super(boss);
        }

        @Override
        public boolean canUse() {
            return boss.getPhase() >= 2 && boss.getTarget() != null && boss.ready(CraterGuardian.Attack.ECHOES)
                    && boss.echoes().size() < 2;
        }

        @Override
        int duration() {
            return 30;
        }

        @Override
        void begin() {
            boss.triggerAnim("attack", "cast");
            boss.level().playSound(null, boss.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 2.0F, 0.6F);
        }

        @Override
        void step() {
            if (tick == 20) {
                int count = Math.min(2 + boss.getRandom().nextInt(3), MAX_ALIVE - boss.echoes().size());
                ServerLevel level = boss.serverLevel();
                for (int i = 0; i < count; i++) {
                    double angle = boss.getRandom().nextDouble() * Math.PI * 2.0;
                    double distance = 3.0 + boss.getRandom().nextDouble() * 3.0;
                    boss.spawnEcho(level, new Vec3(boss.getX() + Math.cos(angle) * distance, boss.getY(), boss.getZ() + Math.sin(angle) * distance));
                }
            }
        }

        @Override
        void finish() {
            boss.cooldown(CraterGuardian.Attack.ECHOES, 500);
        }
    }

    // ---------------------------------------------------------------------------------- charge

    /** Phase 3: a line on the ground for 1.25 seconds, then a charge along it that hurts everything it meets. */
    public static final class ChargeGoal extends TimedAttack {
        private static final int WINDUP = 25;
        private static final int RUN = 16;
        private static final double LENGTH = 16.0;
        private static final double SPEED = 0.85;

        private Vec3 direction = Vec3.ZERO;
        private final Set<Integer> hit = new HashSet<>();

        public ChargeGoal(CraterGuardian boss) {
            super(boss);
        }

        @Override
        public boolean canUse() {
            LivingEntity target = boss.getTarget();
            if (boss.getPhase() < 3 || target == null || !boss.ready(CraterGuardian.Attack.CHARGE)) {
                return false;
            }
            double distance = boss.distanceTo(target);
            return distance >= 7.0 && distance <= 22.0 && boss.hasLineOfSight(target);
        }

        @Override
        int duration() {
            return WINDUP + RUN + 15;
        }

        @Override
        void begin() {
            hit.clear();
            LivingEntity target = target();
            Vec3 toward = target == null ? boss.getLookAngle() : target.position().subtract(boss.position());
            direction = new Vec3(toward.x, 0.0, toward.z).normalize();
            boss.triggerAnim("attack", "charge");
            boss.level().playSound(null, boss.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.5F);
        }

        @Override
        void step() {
            ServerLevel level = boss.serverLevel();
            if (tick <= WINDUP) {
                boss.getLookControl().setLookAt(boss.getX() + direction.x * 8, boss.getEyeY(), boss.getZ() + direction.z * 8);
                if (tick % 2 == 0) {
                    for (double along = 1.0; along <= LENGTH; along += 1.0) {
                        level.sendParticles(DANGER, boss.getX() + direction.x * along, boss.getY() + 0.1, boss.getZ() + direction.z * along,
                                1, 0.9, 0.0, 0.9, 0.0);
                    }
                }
                return;
            }
            if (tick <= WINDUP + RUN) {
                boolean outside = boss.distanceToArenaSqr(boss) > GuardianArena.sq(GuardianConfig.LEASH_RADIUS.get() - 2.0);
                if (outside || (boss.horizontalCollision && tick > WINDUP + 3)) {
                    tick = WINDUP + RUN;
                    return;
                }
                boss.setDeltaMovement(direction.x * SPEED, boss.getDeltaMovement().y, direction.z * SPEED);
                boss.setYRot((float) (Math.toDegrees(Math.atan2(-direction.x, direction.z))));
                boss.yBodyRot = boss.getYRot();
                level.sendParticles(ParticleTypes.POOF, boss.getX(), boss.getY() + 0.2, boss.getZ(), 4, 0.6, 0.1, 0.6, 0.02);
                for (LivingEntity victim : boss.victimsIn(boss.getBoundingBox().inflate(0.7, 0.2, 0.7))) {
                    if (hit.add(victim.getId())) {
                        boss.hurtVictim(victim, GuardianConfig.CHARGE_DAMAGE.get(), 1.8, 0.45);
                    }
                }
            }
        }

        @Override
        void finish() {
            boss.cooldown(CraterGuardian.Attack.CHARGE, 140);
        }
    }

    private GuardianGoals() {
    }
}
