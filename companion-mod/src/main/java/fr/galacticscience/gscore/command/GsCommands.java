package fr.galacticscience.gscore.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.api.GenesisStage;
import fr.galacticscience.gscore.wreck.WreckBuilder;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /gscore stage get}, {@code /gscore stage set <0-6>} and {@code /gscore wreck place [pos]}. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class GsCommands {
    private static final int PERMISSION_LEVEL = 2;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(GsCore.MOD_ID)
                .requires(source -> source.hasPermission(PERMISSION_LEVEL))
                .then(Commands.literal("stage")
                        .then(Commands.literal("get").executes(GsCommands::getStage))
                        .then(Commands.literal("set")
                                .then(Commands.argument("stage", IntegerArgumentType.integer(GenesisStage.MIN, GenesisStage.MAX))
                                        .executes(GsCommands::setStage))))
                .then(Commands.literal("wreck")
                        .then(Commands.literal("place")
                                .executes(context -> placeWreck(context, BlockPos.containing(context.getSource().getPosition())))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> placeWreck(context, BlockPosArgument.getBlockPos(context, "pos"))))));
        event.getDispatcher().register(root);
    }

    private static int getStage(CommandContext<CommandSourceStack> context) {
        int stage = GenesisApi.getStage(context.getSource().getServer());
        context.getSource().sendSuccess(
                () -> Component.translatable("commands.gscore.stage.get", stage, GenesisStage.displayName(stage)), false);
        return stage;
    }

    private static int setStage(CommandContext<CommandSourceStack> context) {
        int stage = IntegerArgumentType.getInteger(context, "stage");
        GenesisApi.setStage(context.getSource().getServer(), stage);
        context.getSource().sendSuccess(
                () -> Component.translatable("commands.gscore.stage.set", stage, GenesisStage.displayName(stage)), true);
        return stage;
    }

    /** Builds the wreck of the Meridian around a column, for tests and for maps. It does not touch the world spawn. */
    private static int placeWreck(CommandContext<CommandSourceStack> context, BlockPos pos) {
        CommandSourceStack source = context.getSource();
        WreckBuilder.Result result = WreckBuilder.build(source.getLevel(), pos, source.getLevel().getSeed());
        source.sendSuccess(() -> Component.translatable("commands.gscore.wreck.placed", result.changed(),
                result.capsule().getX(), result.capsule().getY(), result.capsule().getZ(), result.barrels().size()), true);
        return result.changed();
    }

    private GsCommands() {
    }
}
