package fr.galacticscience.gscore.effect;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Below stage 2 a water bucket emptied in the overworld evaporates, like in the Nether. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class BucketEvaporation {
    private static final int HYDROSPHERE_STAGE = 2;
    private static final int PARTICLES = 8;

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof BucketItem bucket) || !bucket.content.defaultFluidState().is(FluidTags.WATER)) {
            return;
        }
        if (!GsConfig.BUCKET_EVAPORATION.get() || GenesisApi.getStage(level.getServer()) >= HYDROSPHERE_STAGE) {
            return;
        }

        Player player = event.getEntity();
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos target = blockHit.getBlockPos().relative(blockHit.getDirection());
        BlockState targetState = level.getBlockState(target);
        boolean free = targetState.isAir() || targetState.canBeReplaced(Fluids.WATER);
        if (!free || !level.mayInteract(player, blockHit.getBlockPos())
                || !player.mayUseItemAt(target, blockHit.getDirection(), stack)) {
            return;
        }

        evaporate(level, target);
        if (!player.hasInfiniteMaterials()) {
            player.setItemInHand(event.getHand(), BucketItem.getEmptySuccessItem(stack, player));
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    private static void evaporate(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                PARTICLES, 0.3, 0.3, 0.3, 0.0);
    }

    private BucketEvaporation() {
    }
}
