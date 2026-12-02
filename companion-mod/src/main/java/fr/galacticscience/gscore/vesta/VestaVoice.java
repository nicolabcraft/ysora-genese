package fr.galacticscience.gscore.vesta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * VESTA, server side: {@link #say} sends a line to one player. Callable from anywhere on the server (the breath system, the
 * intro, the commands), and from KubeJS and the quests through {@code /gscore vesta <id> [player]}.
 *
 * <p>Anti-repetition: a {@code once} line is never said twice to a player (remembered with the player), and any other line waits
 * for its {@code cooldown}. Overlap is handled on the client, which queues the lines and speaks them one after the other.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class VestaVoice {
    /** Game time (ticks) before which a player must not hear a line again. */
    private static final Map<UUID, Map<String, Long>> NOT_BEFORE = new HashMap<>();

    /** Says the line to the player unless the rules forbid it. Returns true when it was sent. */
    public static boolean say(ServerPlayer player, String id) {
        return say(player, id, false);
    }

    /** With {@code force}, the anti-repetition rules are ignored (the command uses it). Unknown ids are never sent. */
    public static boolean say(ServerPlayer player, String id, boolean force) {
        VestaLines.Line line = VestaLines.get(id);
        if (line == null || player.connection == null) {
            return false;
        }
        long now = player.level().getGameTime();
        if (!force) {
            if (line.once() && heard(player).contains(id)) {
                return false;
            }
            Long notBefore = NOT_BEFORE.getOrDefault(player.getUUID(), Map.of()).get(id);
            if (notBefore != null && now < notBefore) {
                return false;
            }
        }
        if (line.once()) {
            List<String> heard = new ArrayList<>(heard(player));
            if (!heard.contains(id)) {
                heard.add(id);
                player.setData(VestaAttachments.HEARD.get(), List.copyOf(heard));
            }
        }
        if (line.cooldown() > 0) {
            NOT_BEFORE.computeIfAbsent(player.getUUID(), key -> new HashMap<>()).put(id, now + line.cooldown() * 20L);
        }
        PacketDistributor.sendToPlayer(player, new VestaNetwork.Say(id));
        return true;
    }

    /** True when the player has already heard this {@code once} line. */
    public static boolean hasHeard(ServerPlayer player, String id) {
        return heard(player).contains(id);
    }

    private static List<String> heard(ServerPlayer player) {
        return player.getData(VestaAttachments.HEARD.get());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NOT_BEFORE.remove(event.getEntity().getUUID());
    }

    private VestaVoice() {
    }
}
