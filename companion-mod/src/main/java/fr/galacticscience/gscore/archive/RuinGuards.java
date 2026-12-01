package fr.galacticscience.gscore.archive;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/**
 * The Stone Echoes: husks renamed and equipped, woken by a wrong glyph. They are vanilla mobs on purpose: the pack's
 * mob tweaks and mods that react to husks keep working. They carry the tag {@link #TAG} and drop nothing of their gear.
 */
public final class RuinGuards {
    public static final String TAG = "gscore_ruin_guard";
    private static final double RADIUS = 24.0;

    /** Wakes 2 to 4 Echoes (config) around the core, unless the ruin already has too many awake. */
    public static int wake(ServerLevel level, BlockPos core, @Nullable ServerPlayer target) {
        AABB area = new AABB(core).inflate(RADIUS);
        int alive = level.getEntitiesOfClass(Husk.class, area, husk -> husk.getTags().contains(TAG)).size();
        int limit = ArchiveConfig.GUARDS_AROUND_LIMIT.get();
        int min = ArchiveConfig.GUARDS_MIN.get();
        int max = Math.max(min, ArchiveConfig.GUARDS_MAX.get());
        int wanted = min + level.random.nextInt(max - min + 1);
        int spawned = 0;
        for (int i = 0; i < wanted && alive + spawned < limit; i++) {
            if (spawn(level, core, target)) {
                spawned++;
            }
        }
        if (spawned > 0) {
            level.playSound(null, core, SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 1.5F, 0.5F);
            for (ServerPlayer near : level.players()) {
                if (near.blockPosition().closerThan(core, RADIUS)) {
                    near.sendSystemMessage(Component.translatable("message.gscore.ruin.guards_awake"));
                }
            }
        }
        return spawned;
    }

    private static boolean spawn(ServerLevel level, BlockPos core, @Nullable ServerPlayer target) {
        for (int attempt = 0; attempt < 12; attempt++) {
            int dx = level.random.nextInt(11) - 5;
            int dz = level.random.nextInt(11) - 5;
            if (Math.abs(dx) < 2 && Math.abs(dz) < 2) {
                continue;
            }
            BlockPos pos = core.offset(dx, 1, dz);
            if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()
                    || level.getBlockState(pos.below()).isAir()) {
                continue;
            }
            Husk husk = EntityType.HUSK.create(level);
            if (husk == null) {
                return false;
            }
            husk.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            husk.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            husk.setBaby(false);
            husk.setCustomName(Component.translatable("entity.gscore.stone_echo"));
            husk.setCustomNameVisible(true);
            husk.addTag(TAG);
            husk.setPersistenceRequired();
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(ArchiveConfig.GUARD_HEALTH.get());
            husk.setHealth((float) (double) ArchiveConfig.GUARD_HEALTH.get());
            husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.6);
            husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
            husk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            husk.setItemSlot(EquipmentSlot.CHEST, new ItemStack(level.random.nextBoolean() ? Items.IRON_CHESTPLATE : Items.CHAINMAIL_CHESTPLATE));
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                husk.setDropChance(slot, 0.0F);
            }
            if (target != null) {
                husk.setTarget(target);
            }
            level.addFreshEntity(husk);
            level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 12, 0.3, 0.5, 0.3, 0.02);
            return true;
        }
        return false;
    }

    /** The Echoes still standing turn to dust when the trial is solved. */
    public static void crumble(ServerLevel level, BlockPos core) {
        if (!ArchiveConfig.GUARDS_CRUMBLE_ON_SOLVE.get()) {
            return;
        }
        List<Husk> guards = level.getEntitiesOfClass(Husk.class, new AABB(core).inflate(RADIUS),
                husk -> husk.getTags().contains(TAG));
        for (Husk guard : guards) {
            level.sendParticles(ParticleTypes.POOF, guard.getX(), guard.getY() + 1.0, guard.getZ(), 15, 0.3, 0.6, 0.3, 0.02);
            guard.discard();
        }
    }

    private RuinGuards() {
    }
}
