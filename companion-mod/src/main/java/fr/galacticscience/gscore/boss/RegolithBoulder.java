package fr.galacticscience.gscore.boss;

import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModEntities;
import fr.galacticscience.gscore.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A boulder thrown by the Crater Guardian. It hurts what it lands near and leaves a few blocks of
 * crumbling regolith where it fell, which disappear on their own.
 */
public class RegolithBoulder extends ThrowableItemProjectile {
    private static final double BLAST_RADIUS = 2.0;
    private static final int LIFETIME = 200;

    public RegolithBoulder(EntityType<? extends RegolithBoulder> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.REGOLITH.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > LIFETIME) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !(entity instanceof CraterGuardian) && !CraterGuardian.isEcho(entity);
    }

    @Override
    protected void onHit(HitResult result) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        double x = result.getLocation().x;
        double y = result.getLocation().y;
        double z = result.getLocation().z;
        BlockState rock = ModBlocks.REGOLITH.get().defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, rock), x, y, z, 30, 0.4, 0.3, 0.4, 0.15);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.0F, 1.4F);

        float damage = GuardianConfig.THROW_DAMAGE.get().floatValue();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(x, y, z, x, y, z).inflate(BLAST_RADIUS),
                entity -> !(entity instanceof CraterGuardian) && !CraterGuardian.isEcho(entity) && !entity.isSpectator())) {
            victim.hurt(damageSources().thrown(this, getOwner()), damage);
        }

        BlockPos landing = result instanceof BlockHitResult block ? block.getBlockPos().relative(block.getDirection())
                : result instanceof EntityHitResult entity ? entity.getEntity().blockPosition() : BlockPos.containing(x, y, z);
        placeCrumbling(level, landing);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (random.nextBoolean()) {
                placeCrumbling(level, landing.relative(side));
            }
        }
        discard();
    }

    private static void placeCrumbling(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.canBeReplaced()) {
            level.setBlock(pos, ModBlocks.CRUMBLING_REGOLITH.get().defaultBlockState(), 3);
        }
    }
}
