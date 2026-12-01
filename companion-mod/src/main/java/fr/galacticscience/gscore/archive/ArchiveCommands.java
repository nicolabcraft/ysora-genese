package fr.galacticscience.gscore.archive;

import java.util.Collection;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModBlocks;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Test and admin commands of the Archives (permission 2):
 * {@code /gscore ruin place|info|press|solve <pos>} and
 * {@code /gscore research list|grant|revoke|crafttest}.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class ArchiveCommands {
    private static final int PERMISSION_LEVEL = 2;
    private static final int SCAN = 12;
    private static final SuggestionProvider<CommandSourceStack> RESEARCH_IDS =
            (context, builder) -> SharedSuggestionProvider.suggestResource(ResearchRegistry.ids(), builder);

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(GsCore.MOD_ID)
                .requires(source -> source.hasPermission(PERMISSION_LEVEL))
                .then(Commands.literal("ruin")
                        .then(Commands.literal("place")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> place(context, Rotation.NONE))
                                        .then(Commands.argument("rotation", IntegerArgumentType.integer(0, 3))
                                                .executes(context -> place(context,
                                                        Rotation.values()[IntegerArgumentType.getInteger(context, "rotation")])))))
                        .then(Commands.literal("info")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(ArchiveCommands::info)))
                        .then(Commands.literal("press")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(ArchiveCommands::press)))
                        .then(Commands.literal("solve")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(ArchiveCommands::solve))))
                .then(Commands.literal("research")
                        .then(Commands.literal("list")
                                .executes(ArchiveCommands::listDefined)
                                .then(Commands.argument("targets", GameProfileArgument.gameProfile()).executes(ArchiveCommands::listKnown)))
                        .then(Commands.literal("grant")
                                .then(Commands.argument("targets", GameProfileArgument.gameProfile())
                                        .then(Commands.argument("id", ResourceLocationArgument.id()).suggests(RESEARCH_IDS)
                                                .executes(context -> change(context, true)))))
                        .then(Commands.literal("revoke")
                                .then(Commands.argument("targets", GameProfileArgument.gameProfile())
                                        .then(Commands.argument("id", ResourceLocationArgument.id()).suggests(RESEARCH_IDS)
                                                .executes(context -> change(context, false)))))
                        .then(Commands.literal("crafttest")
                                .then(Commands.argument("id", ResourceLocationArgument.id()).suggests(RESEARCH_IDS)
                                        .executes(ArchiveCommands::craftTest))));
        event.getDispatcher().register(root);
    }

    // ---- ruins

    private static int place(CommandContext<CommandSourceStack> context, Rotation rotation) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos origin = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        RuinLayout.build(level, origin, rotation, RuinLayout.boundsOf(origin, rotation));
        RuinLayout.Plan plan = RuinLayout.plan(origin, rotation, level.getSeed());
        source.sendSuccess(() -> Component.translatable("commands.gscore.ruin.placed", plan.core().getX(), plan.core().getY(),
                plan.core().getZ(), plan.chest().getX(), plan.chest().getY(), plan.chest().getZ()), true);
        return 1;
    }

    private static ArchiveCoreBlockEntity findCore(ServerLevel level, BlockPos around) {
        for (int dx = -SCAN; dx <= SCAN; dx++) {
            for (int dz = -SCAN; dz <= SCAN; dz++) {
                // the height of the ruin is unknown to the caller: look at the whole column
                for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
                    BlockPos pos = new BlockPos(around.getX() + dx, y, around.getZ() + dz);
                    if (level.getBlockState(pos).is(ModBlocks.ARCHIVE_CORE.get())
                            && level.getBlockEntity(pos) instanceof ArchiveCoreBlockEntity core) {
                        return core;
                    }
                }
            }
        }
        return null;
    }

    private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        ArchiveCoreBlockEntity core = findCore(level, BlockPosArgument.getLoadedBlockPos(context, "pos"));
        if (core == null) {
            source.sendFailure(Component.translatable("commands.gscore.ruin.none"));
            return 0;
        }
        StringBuilder order = new StringBuilder();
        for (int symbol : core.getOrder()) {
            order.append(symbol).append(' ');
        }
        StringBuilder glyphs = new StringBuilder();
        for (BlockPos pos : core.getGlyphs()) {
            BlockState state = level.getBlockState(pos);
            glyphs.append(pos.getX()).append(' ').append(pos.getY()).append(' ').append(pos.getZ()).append(" symbol=")
                    .append(state.hasProperty(ArchiveGlyphBlock.SYMBOL) ? (int) state.getValue(ArchiveGlyphBlock.SYMBOL) : -1)
                    .append(" lit=").append(state.hasProperty(ArchiveGlyphBlock.LIT) && state.getValue(ArchiveGlyphBlock.LIT))
                    .append("; ");
        }
        BlockPos at = core.getBlockPos();
        source.sendSuccess(() -> Component.literal("Ruin core " + at.toShortString() + ": order [" + order.toString().trim()
                + "] progress " + core.getProgress() + "/4 solved=" + core.isSolved() + " glyphs " + glyphs + "door "
                + core.getDoor().stream().map(BlockPos::toShortString).toList()), false);
        return 1;
    }

    private static int press(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        BlockState state = source.getLevel().getBlockState(pos);
        if (!state.is(ModBlocks.ARCHIVE_GLYPH.get())) {
            source.sendFailure(Component.translatable("commands.gscore.ruin.no_glyph"));
            return 0;
        }
        ServerPlayer player = source.getEntity() instanceof ServerPlayer found ? found : null;
        ArchiveCoreBlockEntity.Press result = ArchiveGlyphBlock.activate(source.getLevel(), pos, state, player);
        source.sendSuccess(() -> Component.literal("Glyph " + pos.toShortString() + " symbol "
                + state.getValue(ArchiveGlyphBlock.SYMBOL) + ": " + result), false);
        return 1;
    }

    private static int solve(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ArchiveCoreBlockEntity core = findCore(source.getLevel(), BlockPosArgument.getLoadedBlockPos(context, "pos"));
        if (core == null) {
            source.sendFailure(Component.translatable("commands.gscore.ruin.none"));
            return 0;
        }
        core.solve(source.getLevel(), source.getEntity() instanceof ServerPlayer found ? found : null);
        source.sendSuccess(() -> Component.translatable("commands.gscore.ruin.solved"), true);
        return 1;
    }

    // ---- research

    private static int listDefined(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        for (ResearchDefinition definition : ResearchRegistry.all()) {
            source.sendSuccess(() -> Component.literal(definition.id() + " (stage " + definition.minStage() + ", requires "
                    + definition.requires() + ") ").append(definition.title()), false);
        }
        int missing = ResearchApi.missingAdvancements(source.getServer()).size();
        if (missing > 0) {
            source.sendSuccess(() -> Component.literal(missing + " research have no advancement (see the server log)"), false);
        }
        return ResearchRegistry.all().size();
    }

    private static int listKnown(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Collection<GameProfile> profiles = GameProfileArgument.getGameProfiles(context, "targets");
        for (GameProfile profile : profiles) {
            var known = ResearchApi.known(source.getServer(), profile.getId());
            var learnable = ResearchApi.learnable(source.getServer(), profile.getId()).stream().map(ResearchDefinition::id).toList();
            source.sendSuccess(() -> Component.literal(profile.getName() + " knows " + known + ", can learn now " + learnable), false);
        }
        return profiles.size();
    }

    private static int change(CommandContext<CommandSourceStack> context, boolean grant) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ResourceLocation id = ResourceLocationArgument.getId(context, "id");
        ResearchDefinition definition = ResearchRegistry.get(id);
        if (definition == null) {
            source.sendFailure(Component.translatable("commands.gscore.research.unknown", id.toString()));
            return 0;
        }
        int changed = 0;
        for (GameProfile profile : GameProfileArgument.getGameProfiles(context, "targets")) {
            boolean done = grant ? ResearchApi.grant(source.getServer(), profile.getId(), id)
                    : ResearchApi.revoke(source.getServer(), profile.getId(), id);
            if (done) {
                changed++;
            }
            String key = (grant ? "commands.gscore.research.granted" : "commands.gscore.research.revoked") + (done ? "" : ".nothing");
            source.sendSuccess(() -> Component.translatable(key, id.toString(), profile.getName()), true);
        }
        return changed;
    }

    /**
     * Crafts for a fake player in a real crafting menu: four oak planks in the 2 x 2 corner (a crafting table) with the research
     * unknown, then known. It reports what the result slot shows and what a shift click gives. The research must lock the result
     * through its tag (for example {@code <ns>:requires_research/<path>} containing {@code minecraft:crafting_table}).
     */
    private static int craftTest(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ResourceLocation id = ResourceLocationArgument.getId(context, "id");
        ServerLevel level = source.getLevel();
        UUID uuid = UUID.nameUUIDFromBytes("gscore-crafttest".getBytes());
        ServerPlayer fake = FakePlayerFactory.get(level, new GameProfile(uuid, "[GS-Test]"));
        ResearchApi.revoke(source.getServer(), uuid, id);
        report(source, "research " + id + " unknown: " + craftOnce(level, fake));
        ResearchApi.grant(source.getServer(), uuid, id);
        ResearchApi.syncAdvancements(fake);
        ResearchDefinition definition = ResearchRegistry.get(id);
        var holder = definition == null ? null : source.getServer().getAdvancements().get(definition.advancementId());
        report(source, "advancement " + (definition == null ? "?" : definition.advancementId()) + " done for the fake player: "
                + (holder != null && fake.getAdvancements().getOrStartProgress(holder).isDone()));
        report(source, "research " + id + " known: " + craftOnce(level, fake));
        ResearchApi.revoke(source.getServer(), uuid, id);
        return 1;
    }

    private static String craftOnce(ServerLevel level, ServerPlayer fake) {
        try {
            return craftOnceUnchecked(level, fake);
        } catch (RuntimeException failure) {
            org.slf4j.LoggerFactory.getLogger(ArchiveCommands.class).error("crafttest failed", failure);
            return "FAILED " + failure;
        }
    }

    private static String craftOnceUnchecked(ServerLevel level, ServerPlayer fake) {
        fake.getInventory().clearContent();
        CraftingMenu menu = new CraftingMenu(1, fake.getInventory(), ContainerLevelAccess.create(level, BlockPos.ZERO));
        fake.containerMenu = menu;
        // what the PlayerContainerEvent.Open handler does for a real player (the event itself is not posted: a fake player
        // has no network connection and other mods listening to it fail on that)
        CraftingLock.install(menu, fake);
        CraftingContainer grid = (CraftingContainer) menu.slots.get(1).container;
        for (int slot : new int[] {0, 1, 3, 4}) {
            grid.setItem(slot, new ItemStack(Items.OAK_PLANKS));
        }
        boolean locked = menu.slots.get(0) instanceof LockedResultSlot;
        ItemStack shown = menu.slots.get(0).getItem().copy();
        boolean mayPickup = menu.slots.get(0).mayPickup(fake);
        menu.clicked(0, 0, ClickType.QUICK_MOVE, fake);
        int crafted = fake.getInventory().countItem(Items.CRAFTING_TABLE);
        String raw = menu.slots.get(0).container.getItem(0).isEmpty() ? "empty" : menu.slots.get(0).container.getItem(0).getHoverName().getString();
        String text = "raw result=" + raw + ", lock slot installed=" + locked + ", result shown=" + (shown.isEmpty() ? "empty" : shown.getHoverName().getString())
                + ", mayPickup=" + mayPickup + ", crafting_table in inventory after shift click=" + crafted;
        fake.containerMenu = fake.inventoryMenu;
        return text;
    }

    private static void report(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }

    private ArchiveCommands() {
    }
}
