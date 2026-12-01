package fr.galacticscience.gscore.silence;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.engine.StellarEngine;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Commands of the Heart of the Silence, permission level 2, next to the other {@code /gscore silence} commands:
 * {@code summon [ritual]}, {@code level [set <n>]}, {@code status}, {@code lanterns light|dark},
 * {@code attack orbs|pull|beams|fragments} and {@code abort}. The test ones work without any player in the arena.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SilenceCommands {
    private static final int PERMISSION_LEVEL = 2;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(GsCore.MOD_ID)
                .requires(source -> source.hasPermission(PERMISSION_LEVEL))
                .then(Commands.literal("silence")
                        .then(Commands.literal("summon")
                                .executes(SilenceCommands::summonNow)
                                .then(Commands.literal("ritual").executes(SilenceCommands::summonRitual)))
                        .then(Commands.literal("level")
                                .executes(SilenceCommands::getLevel)
                                .then(Commands.literal("set")
                                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 1000))
                                                .executes(SilenceCommands::setLevel))))
                        .then(Commands.literal("status").executes(SilenceCommands::status))
                        .then(Commands.literal("lanterns")
                                .then(Commands.literal("light").executes(context -> lanterns(context, true)))
                                .then(Commands.literal("dark").executes(context -> lanterns(context, false))))
                        .then(Commands.literal("attack")
                                .then(Commands.literal("orbs").executes(context -> attack(context, SilenceHeart.Move.ORBS)))
                                .then(Commands.literal("pull").executes(context -> attack(context, SilenceHeart.Move.PULL)))
                                .then(Commands.literal("beams").executes(context -> attack(context, SilenceHeart.Move.BEAMS)))
                                .then(Commands.literal("fragments").executes(context -> attack(context, SilenceHeart.Move.FRAGMENTS))))
                        .then(Commands.literal("abort").executes(SilenceCommands::abort))));
    }

    /** The Heart at once, without the offering or the scene. */
    private static int summonNow(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        if (SilenceFight.silence(server) == null) {
            source.sendFailure(Component.translatable("commands.gscore.silence.missing"));
            return 0;
        }
        SilenceHeart heart = SilenceFight.summonNow(server);
        if (heart == null) {
            source.sendFailure(Component.translatable("message.gscore.silence.busy"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.gscore.silence.summoned", heart.getFightLevel(), (int) heart.effectiveMaxHealth()), true);
        return 1;
    }

    /** The whole scene of the altar, as if the offering had been made. */
    private static int summonRitual(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (SilenceFight.silence(source.getServer()) == null) {
            source.sendFailure(Component.translatable("commands.gscore.silence.missing"));
            return 0;
        }
        if (!SilenceFight.startRitual(source.getServer())) {
            source.sendFailure(Component.translatable("message.gscore.silence.busy"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.gscore.silence.ritual", SilenceConfig.RITUAL_SECONDS.get()), true);
        return 1;
    }

    private static int getLevel(CommandContext<CommandSourceStack> context) {
        int level = PlanetState.get(context.getSource().getServer()).getSilenceLevel();
        context.getSource().sendSuccess(() -> Component.translatable("commands.gscore.silence.level", level,
                (int) Math.round(SilenceConfig.LEVEL_BONUS.get() * level * 100)), false);
        return level;
    }

    private static int setLevel(CommandContext<CommandSourceStack> context) {
        int level = IntegerArgumentType.getInteger(context, "level");
        PlanetState.get(context.getSource().getServer()).setSilenceLevel(level);
        context.getSource().sendSuccess(() -> Component.translatable("commands.gscore.silence.level_set", level), true);
        return level;
    }

    private static int status(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        PlanetState state = PlanetState.get(server);
        source.sendSuccess(() -> Component.translatable("commands.gscore.silence.status", state.isFightActive(), state.getRitualTicks(),
                state.getSilenceLevel(), state.isStarRekindled(), StellarEngine.starRekindled()), false);
        ServerLevel silence = SilenceFight.silence(server);
        SilenceHeart heart = silence == null ? null : SilenceFight.findHeart(silence);
        if (heart == null) {
            source.sendSuccess(() -> Component.translatable("commands.gscore.silence.no_heart"), false);
        } else {
            source.sendSuccess(() -> Component.translatable("commands.gscore.silence.heart", (int) heart.effectiveHealth(), (int) heart.effectiveMaxHealth(),
                    heart.getPhase(), heart.litCount(), heart.isShielded(), heart.collapsedBands(), heart.shadows().size(),
                    heart.getFightLevel(), String.valueOf(heart.currentMove())), false);
        }
        return heart == null ? 0 : heart.getPhase();
    }

    private static int lanterns(CommandContext<CommandSourceStack> context, boolean lit) {
        SilenceHeart heart = requireHeart(context.getSource());
        if (heart == null) {
            return 0;
        }
        heart.forceLanterns(lit);
        context.getSource().sendSuccess(() -> Component.translatable(lit ? "commands.gscore.silence.lanterns_lit" : "commands.gscore.silence.lanterns_dark"), true);
        return 1;
    }

    private static int attack(CommandContext<CommandSourceStack> context, SilenceHeart.Move move) {
        SilenceHeart heart = requireHeart(context.getSource());
        if (heart == null) {
            return 0;
        }
        heart.forceMove(move);
        context.getSource().sendSuccess(() -> Component.translatable("commands.gscore.silence.attack", move.name()), true);
        return 1;
    }

    /** Ends the fight without a victory: no loot, no progress. The arena is repaired. */
    private static int abort(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        ServerLevel silence = SilenceFight.silence(server);
        if (silence == null) {
            source.sendFailure(Component.translatable("commands.gscore.silence.missing"));
            return 0;
        }
        SilenceHeart heart = SilenceFight.findHeart(silence);
        if (heart != null) {
            heart.vanish(silence, null);
        } else {
            SilenceArena.build(silence);
            SilenceFight.endFight(server);
        }
        source.sendSuccess(() -> Component.translatable("commands.gscore.silence.aborted"), true);
        return 1;
    }

    private static SilenceHeart requireHeart(CommandSourceStack source) {
        ServerLevel silence = SilenceFight.silence(source.getServer());
        SilenceHeart heart = silence == null ? null : SilenceFight.findHeart(silence);
        if (heart == null) {
            source.sendFailure(Component.translatable("commands.gscore.silence.no_heart"));
        }
        return heart;
    }

    private SilenceCommands() {
    }
}
