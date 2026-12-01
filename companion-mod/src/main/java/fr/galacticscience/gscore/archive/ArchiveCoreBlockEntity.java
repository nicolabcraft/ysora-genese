package fr.galacticscience.gscore.archive;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.registry.ModBlockEntities;
import fr.galacticscience.gscore.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The brain of a ruin, hidden in the floor at the middle of the room. It knows the order the four glyphs must be woken in,
 * how far the player got, the blocks of the vault door, and whether the trial is solved. The state is saved with the chunk,
 * so a ruin remembers for good that it was solved.
 *
 * <p>NBT: {@code Order} (4 symbols), {@code Progress}, {@code Solved}, {@code Glyphs} and {@code Door} (block positions as longs).
 */
public class ArchiveCoreBlockEntity extends BlockEntity {
    public static final int GLYPHS = 4;

    /** What a click on a glyph did. */
    public enum Press { DORMANT, ALREADY_SOLVED, REPEAT, CORRECT, SOLVED, WRONG }

    private int[] order = {0, 1, 2, 3};
    private int progress;
    private boolean solved;
    private long[] glyphs = new long[0];
    private long[] door = new long[0];

    public ArchiveCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCHIVE_CORE.get(), pos, state);
    }

    public void configure(int[] order, List<BlockPos> glyphs, List<BlockPos> door) {
        this.order = order.clone();
        this.glyphs = glyphs.stream().mapToLong(BlockPos::asLong).toArray();
        this.door = door.stream().mapToLong(BlockPos::asLong).toArray();
        setChanged();
    }

    public int[] getOrder() {
        return order.clone();
    }

    public int getProgress() {
        return progress;
    }

    public boolean isSolved() {
        return solved;
    }

    public List<BlockPos> getGlyphs() {
        List<BlockPos> list = new ArrayList<>();
        for (long packed : glyphs) {
            list.add(BlockPos.of(packed));
        }
        return list;
    }

    public List<BlockPos> getDoor() {
        List<BlockPos> list = new ArrayList<>();
        for (long packed : door) {
            list.add(BlockPos.of(packed));
        }
        return list;
    }

    /** A glyph was activated: the order is checked here, nowhere else. */
    public Press press(ServerLevel level, @Nullable ServerPlayer player, int symbol) {
        if (glyphs.length == 0) {
            return Press.DORMANT;
        }
        if (solved) {
            return Press.ALREADY_SOLVED;
        }
        if (progress > 0 && symbol == order[progress - 1]) {
            return Press.REPEAT;
        }
        if (symbol == order[progress]) {
            progress++;
            setChanged();
            if (progress >= GLYPHS) {
                solve(level, player);
                return Press.SOLVED;
            }
            return Press.CORRECT;
        }
        progress = 0;
        setChanged();
        setGlyphsLit(level, false);
        level.playSound(null, worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
        RuinGuards.wake(level, worldPosition, player);
        return Press.WRONG;
    }

    /** Opens the vault, lights the glyphs for good and lets the ruin rest. */
    public void solve(ServerLevel level, @Nullable ServerPlayer player) {
        solved = true;
        progress = GLYPHS;
        setChanged();
        setGlyphsLit(level, true);
        for (long packed : door) {
            BlockPos pos = BlockPos.of(packed);
            if (!level.getBlockState(pos).isAir()) {
                level.destroyBlock(pos, false);
            }
        }
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5F, 0.8F);
        level.playSound(null, worldPosition, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.5F, 0.5F);
        level.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.5,
                worldPosition.getZ() + 0.5, 40, 2.0, 1.0, 2.0, 0.02);
        RuinGuards.crumble(level, worldPosition);
        for (ServerPlayer near : level.players()) {
            if (near.blockPosition().closerThan(worldPosition, 24.0)) {
                near.sendSystemMessage(Component.translatable("message.gscore.ruin.solved"));
            }
        }
    }

    public void setGlyphsLit(ServerLevel level, boolean lit) {
        for (long packed : glyphs) {
            BlockPos pos = BlockPos.of(packed);
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.ARCHIVE_GLYPH.get())) {
                level.setBlock(pos, state.setValue(ArchiveGlyphBlock.LIT, lit), 3);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putIntArray("Order", order);
        tag.putInt("Progress", progress);
        tag.putBoolean("Solved", solved);
        tag.putLongArray("Glyphs", glyphs);
        tag.putLongArray("Door", door);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int[] loaded = tag.getIntArray("Order");
        order = loaded.length == GLYPHS ? loaded : new int[] {0, 1, 2, 3};
        progress = Math.max(0, Math.min(GLYPHS, tag.getInt("Progress")));
        solved = tag.getBoolean("Solved");
        glyphs = tag.getLongArray("Glyphs");
        door = tag.getLongArray("Door");
    }
}
