package fr.galacticscience.gscore.archive;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisApi;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Entry point of the research system. Players are addressed by id so that everything also works for offline players
 * (commands) and without a player (tests). A research is stored under the scope of the player (the FTB Teams team when
 * there is one) and a player knows what their scope knows plus what they learned on their own.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class ResearchApi {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CRITERION = "known";

    /** Every research the player knows (their scope and their own). */
    public static Set<ResourceLocation> known(MinecraftServer server, UUID player) {
        ResearchData data = ResearchData.get(server);
        Set<ResourceLocation> result = new LinkedHashSet<>(data.of(TeamBridge.teamOf(player)));
        result.addAll(data.of(player));
        return result;
    }

    public static boolean isKnown(MinecraftServer server, UUID player, ResourceLocation id) {
        return known(server, player).contains(id);
    }

    /** Teaches a research to the scope of the player. Returns false when it was already known. */
    public static boolean grant(MinecraftServer server, UUID player, ResourceLocation id) {
        if (isKnown(server, player, id)) {
            return false;
        }
        ResearchData.get(server).add(TeamBridge.teamOf(player), id);
        syncAudience(server, player);
        return true;
    }

    /** Makes the player forget a research, in their scope and on their own. Returns false when they did not know it. */
    public static boolean revoke(MinecraftServer server, UUID player, ResourceLocation id) {
        ResearchData data = ResearchData.get(server);
        boolean removed = data.remove(TeamBridge.teamOf(player), id);
        removed |= data.remove(player, id);
        if (removed) {
            syncAudience(server, player);
        }
        return removed;
    }

    /** True when the research can be learned now: defined, unknown, planet stage reached, prerequisites known. */
    public static boolean canLearn(MinecraftServer server, UUID player, ResearchDefinition definition) {
        Set<ResourceLocation> known = known(server, player);
        return !known.contains(definition.id())
                && definition.minStage() <= GenesisApi.getStage(server)
                && known.containsAll(definition.requires());
    }

    /** Research the player can learn right now. */
    public static List<ResearchDefinition> learnable(MinecraftServer server, UUID player) {
        List<ResearchDefinition> result = new ArrayList<>();
        for (ResearchDefinition definition : ResearchRegistry.all()) {
            if (canLearn(server, player, definition)) {
                result.add(definition);
            }
        }
        return result;
    }

    /** Research that locks {@code stack} and that the player does not know yet. Empty when nothing stands in the way. */
    public static List<ResearchDefinition> missingFor(MinecraftServer server, UUID player, ItemStack stack) {
        List<ResearchDefinition> missing = new ArrayList<>();
        if (stack.isEmpty()) {
            return missing;
        }
        Set<ResourceLocation> known = null;
        for (ResearchDefinition definition : ResearchRegistry.all()) {
            if (stack.is(definition.lockTag())) {
                if (known == null) {
                    known = known(server, player);
                }
                if (!known.contains(definition.id())) {
                    missing.add(definition);
                }
            }
        }
        return missing;
    }

    /** Aligns the research advancements of every online player that shares the scope of {@code player}. */
    private static void syncAudience(MinecraftServer server, UUID player) {
        UUID scope = TeamBridge.teamOf(player);
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            if (online.getUUID().equals(player) || online.getUUID().equals(scope) || TeamBridge.teamOf(online.getUUID()).equals(scope)) {
                syncAdvancements(online);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncAdvancements(player);
        }
    }

    /** Grants the advancement of every known research and takes back the others, like the stage advancements. */
    public static void syncAdvancements(ServerPlayer player) {
        MinecraftServer server = player.server;
        Set<ResourceLocation> known = known(server, player.getUUID());
        for (ResearchDefinition definition : ResearchRegistry.all()) {
            AdvancementHolder holder = server.getAdvancements().get(definition.advancementId());
            if (holder == null) {
                continue;
            }
            boolean done = player.getAdvancements().getOrStartProgress(holder).isDone();
            if (known.contains(definition.id())) {
                if (!done) {
                    player.getAdvancements().award(holder, CRITERION);
                }
            } else if (player.getAdvancements().getOrStartProgress(holder).hasProgress()) {
                player.getAdvancements().revoke(holder, CRITERION);
            }
        }
    }

    /** The advancement ids a pack still has to ship, for the log and the commands. */
    public static List<ResourceLocation> missingAdvancements(MinecraftServer server) {
        List<ResourceLocation> missing = new ArrayList<>();
        for (ResearchDefinition definition : ResearchRegistry.all()) {
            if (server.getAdvancements().get(definition.advancementId()) == null) {
                missing.add(definition.advancementId());
            }
        }
        if (!missing.isEmpty()) {
            LOGGER.warn("Research without advancement (their progress cannot be read by quests): {}", missing);
        }
        return missing;
    }

    private ResearchApi() {
    }
}
