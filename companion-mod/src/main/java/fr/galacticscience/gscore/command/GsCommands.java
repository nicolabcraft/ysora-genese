package fr.galacticscience.gscore.command;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.api.GenesisStage;
import fr.galacticscience.gscore.boss.CraterGuardian;
import fr.galacticscience.gscore.boss.GuardianArena;
import fr.galacticscience.gscore.intro.IntroSequence;
import fr.galacticscience.gscore.state.PlanetState;
import fr.galacticscience.gscore.vesta.VestaLines;
import fr.galacticscience.gscore.vesta.VestaVoice;
import fr.galacticscience.gscore.wreck.WreckBuilder;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /gscore stage get|set}, {@code /gscore wreck place [pos]}, {@code /gscore wreck probe <start> [raw]}, {@code /gscore guardian summon <pos>},
 * {@code /gscore colony probe <pos>} (describes a domed colony), {@code /gscore vesta <id> [players]} (VESTA says a line, ignoring the anti-repetition rules) and
 * {@code /gscore intro [players]} (plays the crash cinematic again; {@code intro test} checks the first arrival with a fake player).
 */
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
                                        .executes(context -> placeWreck(context, BlockPosArgument.getBlockPos(context, "pos")))))
                        .then(Commands.literal("probe")
                                .then(Commands.argument("start", BlockPosArgument.blockPos())
                                        .executes(context -> probeWreck(context, BlockPosArgument.getBlockPos(context, "start"), false))
                                        .then(Commands.literal("raw")
                                                .executes(context -> probeWreck(context, BlockPosArgument.getBlockPos(context, "start"), true))))))
                .then(Commands.literal("colony")
                        .then(Commands.literal("probe")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> probeColony(context, BlockPosArgument.getBlockPos(context, "pos"))))))
                .then(Commands.literal("village")
                        .then(Commands.literal("probe")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> probeVillage(context, BlockPosArgument.getBlockPos(context, "pos"))))))
                .then(Commands.literal("dump")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .then(Commands.argument("radius", IntegerArgumentType.integer(1, 40))
                                        .executes(context -> dump(context, BlockPosArgument.getBlockPos(context, "pos"),
                                                IntegerArgumentType.getInteger(context, "radius"))))))
                .then(Commands.literal("vesta")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(VestaLines.ids(), builder))
                                .executes(context -> vesta(context, List.of(context.getSource().getPlayerOrException())))
                                .then(Commands.argument("players", EntityArgument.players())
                                        .executes(context -> vesta(context, EntityArgument.getPlayers(context, "players"))))))
                .then(Commands.literal("intro")
                        .executes(context -> intro(context, List.of(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("test").executes(GsCommands::introTest))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(context -> intro(context, EntityArgument.getPlayers(context, "players")))))
                .then(Commands.literal("guardian")
                        .then(Commands.literal("summon")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> summonGuardian(context, BlockPosArgument.getBlockPos(context, "pos"))))));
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

    /**
     * Builds the wreck of the Meridian around a column, for tests and for maps. It does not touch the world spawn, but it records
     * the wake cell, the crash site and the dome as the sites of the intro (so {@code /gscore intro} works on this wreck).
     */
    private static int placeWreck(CommandContext<CommandSourceStack> context, BlockPos pos) {
        CommandSourceStack source = context.getSource();
        WreckBuilder.Result result = WreckBuilder.build(source.getLevel(), pos, source.getLevel().getSeed());
        PlanetState.get(source.getServer()).setWreckSites(result.spawn(), result.spawnYaw(), result.crash(), result.crashHeading(),
                result.domeSpawn());
        source.sendSuccess(() -> Component.translatable("commands.gscore.wreck.placed", result.changed(),
                result.capsule().getX(), result.capsule().getY(), result.capsule().getZ(), result.barrels().size()), true);
        return result.changed();
    }

    /**
     * Test of the start of a world on any terrain: the same steps as the first start (the site near {@code start}, then the build and
     * the check of the wake cell), then one line with where the player would wake and the blocks around. {@code raw} builds at the
     * start itself, without choosing a site. Builds for real and records nothing in the planet state.
     */
    private static int probeWreck(CommandContext<CommandSourceStack> context, BlockPos start, boolean raw) {
        CommandSourceStack source = context.getSource();
        net.minecraft.server.level.ServerLevel level = source.getLevel();
        BlockPos site = raw ? start : WreckBuilder.findSite(level, start);
        WreckBuilder.Result result = WreckBuilder.build(level, site, level.getSeed());
        String line = "[GS-PROBE] start " + start.toShortString() + " (" + level.getBiome(start).unwrapKey().map(k -> k.location().toString()).orElse("?") + ") site " + site.toShortString() + " (" + (raw ? "raw" : "chosen")
                + ") planned_wake_standable=" + WreckBuilder.plannedWakeStandable + " wake: " + WreckBuilder.describe(level, result.spawn())
                + (result.domeSpawn() != null ? " | dome: " + WreckBuilder.describe(level, result.domeSpawn()) : " | no dome");
        com.mojang.logging.LogUtils.getLogger().info(line);
        source.sendSuccess(() -> Component.literal(line), false);
        return 1;
    }

    /** Test of a domed colony: describes the one around the column of the position (height ignored) (see {@code ColonyPiece#describe}). */
    private static int probeColony(CommandContext<CommandSourceStack> context, BlockPos pos) {
        CommandSourceStack source = context.getSource();
        net.minecraft.server.level.ServerLevel level = source.getLevel();
        // the centre of a colony lies up to 24 blocks from the middle of its chunk, at any height: look around the position
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
              for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y += 16) {
                net.minecraft.world.level.levelgen.structure.StructureStart start = level.structureManager().getStructureWithPieceAt(
                        new BlockPos(pos.getX() + dx * 24, y, pos.getZ() + dz * 24), fr.galacticscience.gscore.oxygen.OxygenRules.BREATHABLE_DOMES);
                if (!start.isValid()) {
                    continue;
                }
                for (net.minecraft.world.level.levelgen.structure.StructurePiece piece : start.getPieces()) {
                    if (piece instanceof fr.galacticscience.gscore.colony.ColonyPiece colony) {
                        String line = colony.describe(level);
                        com.mojang.logging.LogUtils.getLogger().info(line);
                        source.sendSuccess(() -> Component.literal(line), false);
                        return 1;
                    }
                }
              }
            }
        }
        String none = "[GS-COLONY] no colony near " + pos.toShortString() + " (chunk loaded: " + level.hasChunkAt(pos) + ")";
        com.mojang.logging.LogUtils.getLogger().info(none);
        source.sendFailure(Component.literal(none));
        return 0;
    }

    /** Test of a village (troglodyte, dome or gallery): describes the one that holds the position, at any height (see {@code VillagePiece#describe}). */
    private static int probeVillage(CommandContext<CommandSourceStack> context, BlockPos pos) {
        CommandSourceStack source = context.getSource();
        net.minecraft.server.level.ServerLevel level = source.getLevel();
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y += 8) {
            net.minecraft.world.level.levelgen.structure.StructureStart start = level.structureManager().getStructureWithPieceAt(
                    new BlockPos(pos.getX(), y, pos.getZ()), fr.galacticscience.gscore.oxygen.OxygenRules.BREATHABLE_DOMES);
            if (!start.isValid()) {
                continue;
            }
            for (net.minecraft.world.level.levelgen.structure.StructurePiece piece : start.getPieces()) {
                if (piece instanceof fr.galacticscience.gscore.village.VillagePiece village) {
                    String line = village.describe(level);
                    com.mojang.logging.LogUtils.getLogger().info(line);
                    source.sendSuccess(() -> Component.literal(line), false);
                    return 1;
                }
            }
        }
        String none = "[GS-VILLAGE] no village at " + pos.toShortString() + " (chunk loaded: " + level.hasChunkAt(pos) + ")";
        com.mojang.logging.LogUtils.getLogger().info(none);
        source.sendFailure(Component.literal(none));
        return 0;
    }

    /**
     * Test aid: writes {@code gs-dump-<x>_<y>_<z>.txt} in the server directory, a map of the blocks round the position (layers from one block
     * under it to three over it, a letter per block id) and the villagers in the square with their air. Used to see what stands where a villager died.
     */
    private static int dump(CommandContext<CommandSourceStack> context, BlockPos pos, int radius) {
        net.minecraft.server.level.ServerLevel level = context.getSource().getLevel();
        String nl = System.lineSeparator();
        java.util.Map<String, Character> legend = new java.util.TreeMap<>();
        String letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder out = new StringBuilder();
        for (int y = pos.getY() - 1; y <= pos.getY() + 3; y++) {
            out.append("## y ").append(y).append(" (x ").append(pos.getX() - radius).append(" to ").append(pos.getX() + radius).append(", z down)").append(nl);
            for (int z = pos.getZ() - radius; z <= pos.getZ() + radius; z++) {
                for (int x = pos.getX() - radius; x <= pos.getX() + radius; x++) {
                    net.minecraft.world.level.block.state.BlockState state = level.getBlockState(new BlockPos(x, y, z));
                    if (state.isAir()) {
                        out.append('.');
                        continue;
                    }
                    String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                    Character c = legend.get(id);
                    if (c == null) {
                        c = letters.charAt(Math.min(letters.length() - 1, legend.size()));
                        legend.put(id, c);
                    }
                    out.append(c);
                }
                out.append(nl);
            }
        }
        StringBuilder head = new StringBuilder();
        legend.forEach((id, c) -> head.append(c).append(' ').append(id).append(nl));
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(pos).inflate(radius, 6, radius);
        for (net.minecraft.world.entity.npc.Villager v : level.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, box)) {
            head.append(String.format("villager %s at %.1f %.1f %.1f alive %s air %s", net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION
                    .getKey(v.getVillagerData().getProfession()).getPath(), v.getX(), v.getY(), v.getZ(), v.isAlive(),
                    fr.galacticscience.gscore.oxygen.OxygenRules.airAt(level, BlockPos.containing(v.getX(), v.getEyeY(), v.getZ())))).append(nl);
        }
        String name = "gs-dump-" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ() + ".txt";
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of(name), head + nl + out);
        } catch (java.io.IOException e) {
            context.getSource().sendFailure(Component.literal(e.toString()));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.literal("[GS-DUMP] " + name), false);
        return 1;
    }

    private static int vesta(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> players) {
        String id = StringArgumentType.getString(context, "id");
        if (VestaLines.get(id) == null) {
            context.getSource().sendFailure(Component.translatable("commands.gscore.vesta.unknown", id));
            return 0;
        }
        int said = 0;
        for (ServerPlayer player : players) {
            if (VestaVoice.say(player, id, true)) {
                said++;
            }
        }
        int count = said;
        context.getSource().sendSuccess(() -> Component.translatable("commands.gscore.vesta.said", id, count), true);
        return said;
    }

    private static int intro(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> players) {
        int started = 0;
        for (ServerPlayer player : players) {
            if (IntroSequence.replay(player)) {
                started++;
            }
        }
        if (started == 0) {
            context.getSource().sendFailure(Component.translatable("commands.gscore.intro.none"));
            return 0;
        }
        int count = started;
        context.getSource().sendSuccess(() -> Component.translatable("commands.gscore.intro.started", count), true);
        return started;
    }

    /** The first arrival, on a fake player: where it stands, what it wears, how full the suit is. Nothing is sent over the network. */
    private static int introTest(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        FakePlayer fake = FakePlayerFactory.get(source.getLevel(),
                new GameProfile(UUID.nameUUIDFromBytes("gscore-intro-test".getBytes()), "GsIntroTest"));
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (EquipmentSlot slot : slots) {
            fake.setItemSlot(slot, ItemStack.EMPTY);
        }
        boolean arrived = IntroSequence.arrive(fake, false);
        StringBuilder report = new StringBuilder("arrived=" + arrived + " pos=" + fake.blockPosition() + " yaw=" + fake.getYRot());
        for (EquipmentSlot slot : slots) {
            ItemStack stack = fake.getItemBySlot(slot);
            report.append(' ').append(slot.getName()).append('=')
                    .append(stack.isEmpty() ? "empty" : stack.getItem().builtInRegistryHolder().key().location());
            if (slot == EquipmentSlot.CHEST && !stack.isEmpty()) {
                report.append("(tank ").append(stack.getBarWidth()).append("/13)");
            }
        }
        BlockPos feet = fake.blockPosition();
        report.append(" feetBlock=").append(source.getLevel().getBlockState(feet).getBlock().getDescriptionId())
                .append(" headBlock=").append(source.getLevel().getBlockState(feet.above()).getBlock().getDescriptionId())
                .append(" floorBlock=").append(source.getLevel().getBlockState(feet.below()).getBlock().getDescriptionId());
        String text = report.toString();
        source.sendSuccess(() -> Component.literal("[GS-INTRO] " + text), false);
        return arrived ? 1 : 0;
    }

    /** What the beacon does when its countdown ends, without the conditions or the wait: for tests and for maps. */
    private static int summonGuardian(CommandContext<CommandSourceStack> context, BlockPos pos) {
        CommandSourceStack source = context.getSource();
        if (GuardianArena.isGuardianAlive(source.getLevel(), pos)) {
            source.sendFailure(Component.translatable("message.gscore.beacon.already"));
            return 0;
        }
        CraterGuardian guardian = GuardianArena.summon(source.getLevel(), pos);
        source.sendSuccess(() -> Component.translatable("commands.gscore.guardian.summoned", pos.getX(), pos.getY(), pos.getZ(),
                guardian.getMaxHealth()), true);
        return 1;
    }

    private GsCommands() {
    }
}
