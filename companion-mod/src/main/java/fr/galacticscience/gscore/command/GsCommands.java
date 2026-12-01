package fr.galacticscience.gscore.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.api.GenesisStage;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /gscore stage get} and {@code /gscore stage set <0-6>}. */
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
                                        .executes(GsCommands::setStage))));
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

    private GsCommands() {
    }
}
