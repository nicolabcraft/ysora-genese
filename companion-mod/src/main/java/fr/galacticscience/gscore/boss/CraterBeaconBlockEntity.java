package fr.galacticscience.gscore.boss;

import java.util.List;

import org.joml.Vector3f;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The countdown of a Crater Beacon: light and sound every second, a last check, then the Guardian. */
public class CraterBeaconBlockEntity extends BlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String COUNTDOWN_KEY = "countdown";
    private static final DustParticleOptions ARENA_DUST = new DustParticleOptions(new Vector3f(0.3F, 0.9F, 1.0F), 1.2F);

    /** Ticks left before the Guardian rises, -1 while the beacon is idle. */
    private int countdown = -1;

    public CraterBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRATER_BEACON.get(), pos, state);
    }

    public void start() {
        countdown = GuardianConfig.WARNING_SECONDS.get() * 20;
        setChanged();
    }

    public void serverTick(ServerLevel level) {
        if (countdown < 0) {
            return;
        }
        BlockPos pos = getBlockPos();
        countdown--;
        if (countdown % 20 == 0 && countdown > 0) {
            float progress = 1.0F - countdown / (float) (GuardianConfig.WARNING_SECONDS.get() * 20);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.BLOCKS, 3.0F, 0.5F + progress);
            level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 2.0F, 0.5F + progress);
        }
        if (countdown % 2 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2 + (countdown % 20) / 8.0, pos.getZ() + 0.5, 2, 0.1, 0.0, 0.1, 0.02);
            for (BlockPos base : GuardianArena.pillarBases(level, pos)) {
                level.sendParticles(ParticleTypes.END_ROD, base.getX() + 0.5, base.getY() + (countdown % 20) / 5.0, base.getZ() + 0.5, 1, 0.1, 0.0, 0.1, 0.0);
            }
        }
        if (countdown % 4 == 0) {
            GuardianGoals.ring(level, ARENA_DUST, pos.getX() + 0.5, pos.getY() + 0.15, pos.getZ() + 0.5, GuardianConfig.ARENA_FREE_RADIUS.get(), 48);
        }
        if (countdown <= 0) {
            finish(level);
        }
    }

    private void finish(ServerLevel level) {
        BlockPos pos = getBlockPos();
        countdown = -1;
        List<Component> problems = GuardianArena.problems(level, pos);
        if (!problems.isEmpty()) {
            level.setBlock(pos, getBlockState().setValue(CraterBeaconBlock.CHARGING, false), 3);
            LOGGER.info("[gscore] Crater Beacon at {} goes dark: {} condition(s) failed at the end of the countdown",
                    pos.toShortString(), problems.size());
            GuardianArena.tell(level, pos, Component.translatable("message.gscore.beacon.aborted"));
            problems.forEach(line -> GuardianArena.tell(level, pos, Component.literal("- ").append(line)));
            return;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 5.0F, 0.6F);
        GuardianArena.summon(level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(COUNTDOWN_KEY, countdown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        countdown = tag.contains(COUNTDOWN_KEY) ? tag.getInt(COUNTDOWN_KEY) : -1;
    }
}
