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
 * Test commands: {@code /gscore oxygen at <pos>}, {@code /gscore oxygen entity <targets>}, {@code /gscore oxygen breath <targets>}
 * and {@code /gscore oxygen recipe <id>}. They ask Ad Astra the same questions the game asks.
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

    private static int recipe(CommandContext<CommandSourceStack> context) {
        ResourceLocation id = net.minecraft.commands.arguments.ResourceLocationArgument.getId(context, "id");
        boolean present = context.getSource().getServer().getRecipeManager().byKey(id).isPresent();
        context.getSource().sendSuccess(() -> Component.literal("recipe " + id + ": " + (present ? "present" : "absent")), false);
        return present ? 1 : 0;
    }

    private OxygenCommands() {
    }
}
