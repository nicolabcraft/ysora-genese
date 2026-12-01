package fr.galacticscience.gscore.engine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;

/** Refuses to place a Stellar Engine core before the required stage, outside the overworld or as a second one. */
public class StellarEngineItem extends BlockItem {
    public StellarEngineItem(StellarEngineCoreBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        if (context.getLevel() instanceof ServerLevel level) {
            EngineSite.Refusal refusal = EngineSite.refusal(level, context.getClickedPos());
            if (refusal != null) {
                Player player = context.getPlayer();
                if (player != null) {
                    player.displayClientMessage(message(level, refusal), true);
                }
                return InteractionResult.FAIL;
            }
        }
        return super.place(context);
    }

    /** The reason, as shown to the player and to the commands. */
    public static Component message(ServerLevel level, EngineSite.Refusal refusal) {
        return switch (refusal) {
            case NOT_OVERWORLD -> Component.translatable("message.gscore.engine.only_overworld");
            case STAGE_TOO_LOW -> Component.translatable("message.gscore.engine.stage_too_low", StellarEngine.minStage(),
                    fr.galacticscience.gscore.api.GenesisStage.displayName(StellarEngine.minStage()));
            case ALREADY_PLACED -> {
                // ALREADY_PLACED means a registered engine exists, so the lookup cannot come back empty
                BlockPos existing = EngineSite.existing(level.getServer()).pos();
                yield Component.translatable("message.gscore.engine.already_placed",
                        existing.getX(), existing.getY(), existing.getZ());
            }
        };
    }
}
