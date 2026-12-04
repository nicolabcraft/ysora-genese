package fr.galacticscience.gscore.client;

import fr.galacticscience.gscore.client.hud.AirAlarmHud;
import fr.galacticscience.gscore.client.intro.IntroCinematic;
import fr.galacticscience.gscore.client.vesta.VestaClient;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;

/**
 * Where the network handlers of the common code reach the client. This class (and everything it touches) is only ever loaded on a
 * client: the handlers run only when a packet arrives at a client, never on a dedicated server.
 */
public final class ClientBridge {
    public static void vestaSay(String id) {
        VestaClient.say(id);
    }

    public static void airAlarm(int level) {
        AirAlarmHud.set(level);
    }

    public static void introStart(BlockPos crash, float heading, BlockPos wake, float wakeYaw, @Nullable BlockPos dome) {
        IntroCinematic.start(crash, heading, wake, wakeYaw, dome);
    }

    private ClientBridge() {
    }
}
