package fr.galacticscience.gscore.oxygen;

import java.util.Collection;

import com.mojang.brigadier.context.CommandContext;

import earth.terrarium.adastra.api.systems.OxygenApi;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Test commands: {@code /gscore oxygen at <pos>}, {@code /gscore oxygen entity <targets>}, {@code /gscore oxygen breath <targets>},
 * {@code /gscore oxygen dome [watch <seconds> | doors [close]]}, {@code /gscore oxygen zones [drain <pos> <mB>]} and {@code /gscore oxygen recipe <id>}. They ask Ad Astra the same
 * questions the game asks.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class OxygenCommands {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(GsCore.MOD_ID)
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("oxygen")
                        .then(Commands.literal("at")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(OxygenCommands::at)))
                        .then(Commands.literal("entity")
                                .then(Commands.argument("targets", EntityArgument.entities()).executes(OxygenCommands::entities)))
                        .then(Commands.literal("breath")
                                .then(Commands.argument("targets", EntityArgument.entities()).executes(OxygenCommands::breath)))
                        .then(Commands.literal("dome")
                                .executes(OxygenCommands::dome)
                                .then(Commands.literal("watch")
                                        .then(Commands.argument("seconds", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 7200))
                                                .executes(OxygenCommands::domeWatch)))
                                .then(Commands.literal("doors").executes(OxygenCommands::domeDoors)
                                        .then(Commands.literal("close").executes(OxygenCommands::domeDoorsClose))))
                        .then(Commands.literal("zones")
                                .executes(OxygenCommands::zones)
                                .then(Commands.literal("drain")
                                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                                .then(Commands.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                                        .executes(OxygenCommands::zonesDrain)))))
                        .then(Commands.literal("recipe")
                                .then(Commands.argument("id", net.minecraft.commands.arguments.ResourceLocationArgument.id())
                                        .executes(OxygenCommands::recipe)))));
    }

    private static int at(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        BlockPos pos = BlockPosArgument.getBlockPos(context, "pos");
        boolean planet = OxygenApi.API.hasOxygen(level);
        boolean block = OxygenApi.API.hasOxygen(level, pos);
        context.getSource().sendSuccess(() -> Component.literal("oxygen at " + pos.toShortString()
                + ": air=" + block + ", planet=" + planet + ", stage=" + GenesisApi.getStage(context.getSource().getServer())
                + ", terraformedBiome=" + OxygenRules.isTerraformed(level, pos)
                + ", biome=" + level.getBiome(pos).unwrapKey().map(key -> key.location().toString()).orElse("?")), false);
        return block ? 1 : 0;
    }

    private static int entities(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        Collection<? extends Entity> targets = EntityArgument.getEntities(context, "targets");
        int breathing = 0;
        for (Entity entity : targets) {
            boolean air = OxygenApi.API.hasOxygen(entity);
            breathing += air ? 1 : 0;
            context.getSource().sendSuccess(() -> Component.literal(entity.getName().getString() + " (" + entity.getType().builtInRegistryHolder().key().location()
                    + "): breathes=" + air + ", needsAir=" + OxygenRules.followsPlayerRule(entity)
                    + ", origin=" + entity.getData(OxygenAttachments.ORIGIN.get())), false);
        }
        return breathing;
    }

    /** Reserve of breath of each target: seconds left, size of the reserve, seconds of suffocation, and the damage of the next second. */
    private static int breath(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        Collection<? extends Entity> targets = EntityArgument.getEntities(context, "targets");
        int suffocating = 0;
        for (Entity entity : targets) {
            BreathState state = entity.hasData(OxygenAttachments.BREATH.get()) ? entity.getData(OxygenAttachments.BREATH.get()) : null;
            String text;
            if (state == null) {
                text = "full (never lacked air), reserve " + OxygenConfig.BREATH_RESERVE_SECONDS.get() + " s";
            } else {
                suffocating += state.suffocating() ? 1 : 0;
                text = "reserve=" + state.reserve() + "/" + state.max() + " s, choke=" + state.choke() + " s, distress=" + state.distress()
                        + ", nextDamage=" + (state.reserve() > 0 ? 0.0F : BreathSystem.damageFor(state.choke() + 1));
            }
            String line = entity.getName().getString() + " (" + entity.getType().builtInRegistryHolder().key().location()
                    + "): breath " + text + ", health=" + (entity instanceof net.minecraft.world.entity.LivingEntity living ? living.getHealth() : -1.0F);
            context.getSource().sendSuccess(() -> Component.literal(line), false);
        }
        return suffocating;
    }

    /** The air zones the alarm watches: state, size of the flooded room against its limit, tank, drain; and the players inside an alert. */
    private static int zones(CommandContext<CommandSourceStack> context) {
        java.util.List<String> lines = AirZones.describe(context.getSource().getServer());
        if (lines.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.literal("[GS-ZONES] no zone yet (no oxygen distributor has ticked)"), false);
        }
        for (String line : lines) {
            context.getSource().sendSuccess(() -> Component.literal("[GS-ZONES] " + line), false);
        }
        return lines.size();
    }

    /** Takes oxygen out of the tank of the distributor at the position, to test the low and out alerts. */
    private static int zonesDrain(CommandContext<CommandSourceStack> context) {
        BlockPos pos = BlockPosArgument.getBlockPos(context, "pos");
        int amount = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "amount");
        int taken = AirZones.drain(context.getSource().getLevel(), pos, amount);
        context.getSource().sendSuccess(() -> Component.literal("[GS-ZONES] drained " + taken + " mB at " + pos.toShortString()
                + (taken < 0 ? " (no fluid handler there)" : "")), false);
        return Math.max(taken, 0);
    }

    /** The emergency module now: air, leaves, machines, airlock (see {@link DomeProbe}). */
    private static int dome(CommandContext<CommandSourceStack> context) {
        String line = DomeProbe.describe(context.getSource().getServer());
        return answer(context, line);
    }

    /** A fake player in a full suit waits in the dome for that many seconds; a {@code [GS-DOME]} line every 30 s in the log. */
    private static int domeWatch(CommandContext<CommandSourceStack> context) {
        int seconds = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "seconds");
        String line = DomeProbe.start(context.getSource().getServer(), seconds);
        return answer(context, line);
    }

    /** Opens both doors of the airlock, as a player who leaves them behind: the air of the dome leaks. */
    private static int domeDoors(CommandContext<CommandSourceStack> context) {
        BlockPos dome = fr.galacticscience.gscore.state.PlanetState.get(context.getSource().getServer()).getDomePos();
        if (dome == null) {
            return answer(context, null);
        }
        int opened = fr.galacticscience.gscore.wreck.AirlockDoors.openAll(context.getSource().getServer().overworld(), dome);
        context.getSource().sendSuccess(() -> Component.literal("[GS-DOME] airlock doors opened: " + opened), false);
        return opened;
    }

    /** Closes both doors of the airlock again. */
    private static int domeDoorsClose(CommandContext<CommandSourceStack> context) {
        BlockPos dome = fr.galacticscience.gscore.state.PlanetState.get(context.getSource().getServer()).getDomePos();
        if (dome == null) {
            return answer(context, null);
        }
        int closed = fr.galacticscience.gscore.wreck.AirlockDoors.closeAll(context.getSource().getServer().overworld(), dome);
        context.getSource().sendSuccess(() -> Component.literal("[GS-DOME] airlock doors closed: " + closed), false);
        return closed;
    }

    private static int answer(CommandContext<CommandSourceStack> context, @org.jetbrains.annotations.Nullable String line) {
        if (line == null) {
            context.getSource().sendFailure(Component.literal("[GS-DOME] this world has no emergency module"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.literal("[GS-DOME] " + line), false);
        return 1;
    }

    private static int recipe(CommandContext<CommandSourceStack> context) {
        ResourceLocation id = net.minecraft.commands.arguments.ResourceLocationArgument.getId(context, "id");
        boolean present = context.getSource().getServer().getRecipeManager().byKey(id).isPresent();
        context.getSource().sendSuccess(() -> Component.literal("recipe " + id + ": " + (present ? "present" : "absent")), false);
        return present ? 1 : 0;
    }

    private OxygenCommands() {
    }
}
