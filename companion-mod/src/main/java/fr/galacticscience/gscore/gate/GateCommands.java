package fr.galacticscience.gscore.gate;

import java.util.Arrays;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /gscore gate attune <pos> <destination>} opens a gate as an attunement item would, without
 * the item and the key (the stage, the frame and the energy are still checked), and
 * {@code /gscore gate close <pos>} shuts it. Registered next to the other {@code /gscore} commands.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class GateCommands {
    private static final int PERMISSION_LEVEL = 2;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(GsCore.MOD_ID)
                .requires(source -> source.hasPermission(PERMISSION_LEVEL))
                .then(Commands.literal("gate")
                        .then(Commands.literal("attune")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .then(Commands.argument("destination", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                        Arrays.stream(GateDestination.values()).map(GateDestination::id), builder))
                                                .executes(GateCommands::attune))))
                        .then(Commands.literal("close")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(GateCommands::close)))));
    }

    private static int attune(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        GateDestination destination = GateDestination.fromId(StringArgumentType.getString(context, "destination"));
        if (destination == null) {
            source.sendFailure(Component.translatable("commands.gscore.gate.unknown_destination"));
            return 0;
        }
        GateControllerBlockEntity gate = controllerAt(context);
        if (gate == null) {
            return 0;
        }
        Component refusal = gate.activate(source.getLevel(), destination, null, null);
        if (refusal != null) {
            source.sendFailure(refusal);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("message.gscore.gate.opened",
                GateDestination.dimensionName(destination.dimension())), true);
        return 1;
    }

    private static int close(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GateControllerBlockEntity gate = controllerAt(context);
        if (gate == null) {
            return 0;
        }
        gate.close(context.getSource().getLevel(), true);
        context.getSource().sendSuccess(() -> Component.translatable("message.gscore.gate.closed"), true);
        return 1;
    }

    private static GateControllerBlockEntity controllerAt(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = context.getSource().getLevel();
        if (level.getBlockEntity(pos) instanceof GateControllerBlockEntity gate) {
            return gate;
        }
        context.getSource().sendFailure(Component.translatable("commands.gscore.gate.no_controller"));
        return null;
    }

    private GateCommands() {
    }
}
