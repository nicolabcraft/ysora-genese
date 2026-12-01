package fr.galacticscience.gscore.engine;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.silence.SilenceArena;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Test commands of the end game, permission level 2, registered next to the other {@code /gscore} commands:
 * {@code engine build <pos> [rings]}, {@code engine ring set <0-5>}, {@code engine status} and {@code silence build}.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class EngineCommands {
    private static final int PERMISSION_LEVEL = 2;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(GsCore.MOD_ID)
                .requires(source -> source.hasPermission(PERMISSION_LEVEL))
                .then(Commands.literal("engine")
                        .then(Commands.literal("build")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> build(context, EngineStructure.RING_COUNT))
                                        .then(Commands.argument("rings", IntegerArgumentType.integer(0, EngineStructure.RING_COUNT))
                                                .executes(context -> build(context, IntegerArgumentType.getInteger(context, "rings"))))))
                        .then(Commands.literal("ring")
                                .then(Commands.literal("set")
                                        .then(Commands.argument("rings", IntegerArgumentType.integer(0, EngineStructure.RING_COUNT))
                                                .executes(EngineCommands::setRings))))
                        .then(Commands.literal("status").executes(EngineCommands::status)))
                .then(Commands.literal("silence")
                        .then(Commands.literal("build").executes(EngineCommands::buildSilence))));
    }

    /** Places the whole engine around a core position, with the refusals of a real placement. */
    private static int build(CommandContext<CommandSourceStack> context, int rings) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        EngineSite.Refusal refusal = EngineSite.refusal(level, pos);
        if (refusal != null) {
            source.sendFailure(StellarEngineItem.message(level, refusal));
            return 0;
        }
        EngineStructure.build(level, pos, rings);
        source.sendSuccess(() -> Component.translatable("commands.gscore.engine.built", rings, pos.getX(), pos.getY(), pos.getZ()), true);
        return 1;
    }

    /** Sets the rings activated, as if they had been delivered. Moves the advancements with them. */
    private static int setRings(CommandContext<CommandSourceStack> context) {
        int rings = IntegerArgumentType.getInteger(context, "rings");
        MinecraftServer server = context.getSource().getServer();
        PlanetState.get(server).setEngineRings(rings);
        EngineAdvancements.syncAll(server, rings);
        context.getSource().sendSuccess(() -> Component.translatable("commands.gscore.engine.rings_set", rings), true);
        return rings;
    }

    /** What the engine does right now, from the same code paths as the effects. */
    private static int status(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        int stage = GenesisApi.getStage(server);
        int earned = PlanetState.get(server).getEngineRings();
        int working = StellarEngine.effectiveRings();
        source.sendSuccess(() -> Component.translatable("commands.gscore.engine.status", earned, working, stage,
                StellarEngine.minStage()), false);
        int baseRadius = GsConfig.pylonBaseMaxRadius(stage);
        int baseInterval = GsConfig.PYLON_OPERATION_INTERVAL_TICKS.get();
        int baseCost = GsConfig.PYLON_ENERGY_PER_OPERATION.get();
        source.sendSuccess(() -> Component.translatable("commands.gscore.engine.effects",
                StellarEngine.pylonRadius(baseRadius), baseRadius,
                StellarEngine.pylonInterval(baseInterval), baseInterval,
                StellarEngine.pylonCost(baseCost), baseCost,
                StellarEngine.dayLengthMultiplier(), StellarEngine.cropBonus(),
                StellarEngine.energyPerTick(), StellarEngine.riftOpen()), false);
        return working;
    }

    private static int buildSilence(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel silence = source.getServer().getLevel(SilenceArena.DIMENSION);
        if (silence == null) {
            source.sendFailure(Component.translatable("commands.gscore.silence.missing"));
            return 0;
        }
        int changed = SilenceArena.build(silence);
        PlanetState.get(source.getServer()).setSilenceBuilt(true);
        BlockPos altar = SilenceArena.altarPos(source.getServer());
        source.sendSuccess(() -> Component.translatable("commands.gscore.silence.built", changed,
                altar.getX(), altar.getY(), altar.getZ()), true);
        return changed;
    }

    private EngineCommands() {
    }
}
