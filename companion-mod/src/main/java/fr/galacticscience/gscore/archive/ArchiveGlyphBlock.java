package fr.galacticscience.gscore.archive;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import fr.galacticscience.gscore.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * An engraved block of a ruin. Four symbols (circle, triangle, cross, wave); it lights up when it is woken in the right order.
 * It does nothing alone: it reports to the core of its ruin, which judges the order. A glyph placed by hand has no core and sleeps.
 */
public class ArchiveGlyphBlock extends BaseEntityBlock {
    public static final MapCodec<ArchiveGlyphBlock> CODEC = simpleCodec(ArchiveGlyphBlock::new);
    public static final IntegerProperty SYMBOL = IntegerProperty.create("symbol", 0, 3);
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public ArchiveGlyphBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SYMBOL, 0).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SYMBOL, LIT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            activate(serverLevel, pos, state, player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** What a click does, also used by the test command. Returns what the core made of it. */
    public static ArchiveCoreBlockEntity.Press activate(ServerLevel level, BlockPos pos, BlockState state, @Nullable ServerPlayer player) {
        ArchiveCoreBlockEntity core = level.getBlockEntity(pos) instanceof Entity entity && entity.core != null
                && level.getBlockEntity(entity.core) instanceof ArchiveCoreBlockEntity found ? found : null;
        if (core == null) {
            say(player, "message.gscore.glyph.dormant");
            return ArchiveCoreBlockEntity.Press.DORMANT;
        }
        ArchiveCoreBlockEntity.Press result = core.press(level, player, state.getValue(SYMBOL));
        switch (result) {
            case CORRECT -> {
                level.setBlock(pos, state.setValue(LIT, true), 3);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2F, 0.8F + 0.2F * core.getProgress());
                say(player, "message.gscore.glyph.correct");
            }
            case SOLVED -> {
                // the core lit every glyph and opened the vault
            }
            case WRONG -> say(player, "message.gscore.glyph.wrong");
            case ALREADY_SOLVED -> say(player, "message.gscore.glyph.solved");
            case REPEAT -> level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.6F, 0.6F);
            case DORMANT -> say(player, "message.gscore.glyph.dormant");
        }
        return result;
    }

    private static void say(@Nullable ServerPlayer player, String key) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key), true);
        }
    }

    /** Remembers the core of the ruin the glyph belongs to. */
    public static class Entity extends BlockEntity {
        @Nullable
        BlockPos core;

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlockEntities.ARCHIVE_GLYPH.get(), pos, state);
        }

        public void setCore(@Nullable BlockPos core) {
            this.core = core;
            setChanged();
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (core != null) {
                tag.putLong("Core", core.asLong());
            }
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            core = tag.contains("Core") ? BlockPos.of(tag.getLong("Core")) : null;
        }
    }
}
