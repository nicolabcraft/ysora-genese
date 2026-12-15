package fr.galacticscience.gscore.oxygen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import earth.terrarium.adastra.api.systems.OxygenApi;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.advancement.HumorAdvancements;
import fr.galacticscience.gscore.vesta.VestaVoice;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The alarm of an air zone, server side. A zone is the room one Ad Astra Oxygen Distributor fills. Ad Astra floods the room from
 * the distributor every 5 seconds (up to {@code maxDistributionBlocks}, 6000 by default) and marks it breathable; the mixin
 * {@code OxygenDistributorMixin} hands each distributor to {@link #sample} once per second, and this class keeps one state per zone:
 * <ul>
 * <li>{@link Alert#LEAK}: the flooded room reached the block limit. A closed room is far smaller, so the air runs out through an
 * open door or a breach into the open (the same condition under which Ad Astra spawns its air vortex). The zone then looks for
 * the spots where the air gets out ({@link #findLeaks}) and shows them to the players inside: coordinates in the chat and on the
 * action bar, a column of white smoke on each spot;</li>
 * <li>{@link Alert#OUT}: the distributor ran before and has stopped (no oxygen left in its tank, no power, or switched off):
 * the room is airless again;</li>
 * <li>{@link Alert#LOW}: the tank loses oxygen (the production does not cover the consumption) and, at the rate it is losing it
 * now, would be empty in less than {@code alarm.lowSeconds} (120 s by default). A tank that holds steady never raises it: while a
 * collector keeps up, the distributor stays full.</li>
 * </ul>
 * Once per second the players are checked against the room each zone had when it last held air (a snapshot, since an airless zone
 * has no blocks left): a player inside the room of an alerting zone gets the alert (the worst of the zones) and
 * {@link AirAlarmNetwork} tells the client to flash and sound the siren. VESTA says the line of the alert once when it starts, and
 * again every {@code alarm.reminderSeconds} while it lasts. Nothing is raised where the air is breathable anyway (the stage of
 * the planet, a colony dome, a safe civilization), and a distributor that never ran, was removed or whose chunk is unloaded
 * raises nothing. The air of a colony dome belongs to its structure, not to a machine, so it has no zone.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class AirZones {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** The alerts, from the quietest to the loudest (the order is the severity). */
    public enum Alert {
        NONE(null), LOW("zone_low"), LEAK("zone_leak"), OUT("zone_out");

        private final String voiceLine;

        Alert(@Nullable String voiceLine) {
            this.voiceLine = voiceLine;
        }

        /** The VESTA line of the alert, null for NONE. */
        @Nullable
        public String voiceLine() {
            return voiceLine;
        }

        public static Alert of(int ordinal) {
            Alert[] all = values();
            return ordinal < 0 || ordinal >= all.length ? NONE : all[ordinal];
        }
    }

    /** What is remembered of one distributor. */
    private static final class Zone {
        Alert alert = Alert.NONE;
        /** Last game time a sample came in: a zone that stops reporting (removed, chunk unloaded) is dropped. */
        long seen;
        /** The distributor has distributed air since this zone was created. */
        boolean everRan;
        /** The room as it was when it last held air (or the leaking flood, if it never was sealed). Null before the first air. */
        @Nullable
        LongOpenHashSet room;
        int roomSize;
        long roomTime;
        boolean roomIsLeak;
        /** Where the air gets out, nearest to the distributor first (at most {@link #LEAK_SPOTS}); empty while the room holds or the spot is unknown. */
        List<BlockPos> leaks = List.of();
        /** Game time the spots were last searched, -1 when they never were. */
        long leakTime = -1;
        int blocks;
        int limit;
        long tank = -1;
        /** Capacity of the distribution tank, in mB (-1 when unknown). */
        long capacity = -1;
        /** The tank at the start of the current measuring window, -1 before the first one. */
        long windowTank = -1;
        long windowTime;
        /** Oxygen lost per second by the tank over the last full window (negative: it gains). */
        double drain;
        boolean drainKnown;
        String why = "";
    }

    /** Where a player stands in the alerts, for the voice and the packets. */
    private record Seen(Alert alert, long voiceTime) {
    }

    private static final Map<GlobalPos, Zone> ZONES = new HashMap<>();
    private static final Map<UUID, Seen> SEEN = new HashMap<>();

    private static final int SAMPLE_EVERY = 20;
    /** Ticks without a sample after which a zone is forgotten. */
    private static final int STALE = 100;
    /** The loss of the tank is measured over this many ticks: the collector pushes oxygen in bursts, a shorter window would flicker. */
    private static final int DRAIN_WINDOW = 200;
    /** The room is copied again at most this often (Ad Astra refreshes it every 100 ticks). */
    private static final int ROOM_REFRESH = 100;
    /** Oxygen lost per second under which the tank counts as steady. */
    private static final double STEADY = 0.2;
    /** An alert of low oxygen ends only when the autonomy is back over this many times the threshold. */
    private static final double LOW_EXIT = 1.5;
    /** Most spots of leak kept for one zone (a door, a window, a hole: more than that is a ruin, not a leak). */
    private static final int LEAK_SPOTS = 3;
    /** Two spots of leak closer than this many blocks are one and the same hole. */
    private static final int LEAK_APART = 6;
    /** The spots of leak are searched again at most this often, in ticks (the flood is a few thousand blocks). */
    private static final int LEAK_REFRESH = 100;

    /**
     * Called every tick at the end of the distributor's own tick, with the time Ad Astra gives it, its set of flooded blocks (Ad Astra's
     * own set, read only here) and its block limit. Does its work once per second per distributor.
     */
    public static void sample(ServerLevel level, long time, BlockPos pos, Set<BlockPos> flooded, int limit) {
        // Ad Astra hands each machine its own time (game time minus the hash of its position): every machine has a different second
        if (time % SAMPLE_EVERY != 0 || !OxygenConfig.ALARM_ENABLED.get()) {
            return;
        }
        time = level.getGameTime();
        Zone zone = ZONES.computeIfAbsent(GlobalPos.of(level.dimension(), pos.immutable()), key -> new Zone());
        zone.seen = time;
        int size = flooded.size();
        long tank = oxygenInTank(level, pos);
        zone.capacity = oxygenCapacity(level, pos);
        zone.blocks = size;
        zone.limit = limit;
        Alert next;
        if (size > 0) {
            zone.everRan = true;
            boolean leak = size >= limit;
            if (zone.room == null || !leak && (zone.roomIsLeak || size != zone.roomSize || time - zone.roomTime >= ROOM_REFRESH)) {
                LongOpenHashSet room = new LongOpenHashSet(size);
                for (BlockPos block : flooded) {
                    room.add(block.asLong());
                }
                zone.room = room;
                zone.roomSize = size;
                zone.roomTime = time;
                zone.roomIsLeak = leak;
            }
            trackDrain(zone, tank, time);
            if (leak) {
                next = Alert.LEAK;
                zone.why = "the flood reached the block limit";
                if (zone.leakTime < 0 || time - zone.leakTime >= LEAK_REFRESH) {
                    zone.leaks = findLeaks(level, pos, flooded, zone.roomIsLeak ? null : zone.room);
                    zone.leakTime = time;
                }
            } else if (isLow(zone)) {
                next = Alert.LOW;
                zone.why = String.format("tank %d mB, losing %.1f mB/s, empty in %.0f s", zone.tank, zone.drain, zone.tank / zone.drain);
            } else {
                next = Alert.NONE;
                zone.why = "";
            }
        } else if (zone.everRan) {
            next = Alert.OUT;
            zone.drainKnown = false;
            zone.windowTank = -1;
            zone.tank = tank;
            zone.why = tank < 1 ? "no oxygen left in the tank" : "no power, or switched off (tank " + tank + " mB)";
        } else {
            next = Alert.NONE;
        }
        if (next != Alert.LEAK && zone.leakTime >= 0) {
            zone.leaks = List.of();
            zone.leakTime = -1;
        }
        if (next != zone.alert) {
            LOGGER.info("[GS-ALARM] zone {} {}: {} -> {} ({} blocks of {}, {})", level.dimension().location(), pos.toShortString(),
                    zone.alert, next, size, limit, zone.why.isEmpty() ? "all clear" : zone.why);
            zone.alert = next;
        }
    }

    private static void trackDrain(Zone zone, long tank, long time) {
        zone.tank = tank;
        if (tank < 0) {
            zone.drainKnown = false;
            zone.windowTank = -1;
            return;
        }
        if (zone.windowTank < 0) {
            zone.windowTank = tank;
            zone.windowTime = time;
        } else if (time - zone.windowTime >= DRAIN_WINDOW) {
            zone.drain = (zone.windowTank - tank) / ((time - zone.windowTime) / 20.0);
            zone.drainKnown = true;
            zone.windowTank = tank;
            zone.windowTime = time;
        }
    }

    /**
     * Where the air of a leaking room gets out. The flood of the distributor is walked from the machine, nearest block first. With the
     * room as it was when it held ({@code sealed}), a mouth is a flooded block that was not in that room and touches it: the open door, the
     * broken pane. Without it (the room never held), or when nothing of the kind is found, a mouth is a flooded block under open sky.
     * At most {@link #LEAK_SPOTS} spots come back, the nearest to the machine first, none closer than {@link #LEAK_APART} blocks to another.
     */
    private static List<BlockPos> findLeaks(ServerLevel level, BlockPos distributor, Set<BlockPos> flooded, @Nullable LongOpenHashSet sealed) {
        Long2IntOpenHashMap seen = new Long2IntOpenHashMap(flooded.size() * 2);
        seen.defaultReturnValue(-1);
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.put(distributor.asLong(), 0);
        queue.add(distributor);
        List<BlockPos> doors = new ArrayList<>();
        List<BlockPos> sky = new ArrayList<>();
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            int depth = seen.get(at.asLong());
            if (sealed != null && !sealed.contains(at.asLong())) {
                for (Direction side : Direction.values()) {
                    if (sealed.contains(at.relative(side).asLong())) {
                        doors.add(at);
                        break;
                    }
                }
            }
            if (level.isLoaded(at) && level.canSeeSky(at)) {
                sky.add(at);
            }
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (!seen.containsKey(next.asLong()) && flooded.contains(next)) {
                    seen.put(next.asLong(), depth + 1);
                    queue.add(next);
                }
            }
        }
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos candidate : doors.isEmpty() ? sky : doors) {
            boolean apart = true;
            for (BlockPos spot : spots) {
                apart &= spot.distSqr(candidate) >= LEAK_APART * LEAK_APART;
            }
            if (apart) {
                spots.add(candidate.immutable());
                if (spots.size() >= LEAK_SPOTS) {
                    break;
                }
            }
        }
        return List.copyOf(spots);
    }

    /** The spots of leak of the zone that raises the leak alert for someone whose eyes are at {@code eye} and feet at {@code feet}. */
    private static List<BlockPos> leaksAt(ServerLevel level, BlockPos eye, BlockPos feet) {
        long eyeKey = eye.asLong();
        long feetKey = feet.asLong();
        for (Map.Entry<GlobalPos, Zone> entry : ZONES.entrySet()) {
            Zone zone = entry.getValue();
            if (zone.alert == Alert.LEAK && entry.getKey().dimension() == level.dimension() && zone.room != null
                    && (zone.room.contains(eyeKey) || zone.room.contains(feetKey))) {
                return zone.leaks;
            }
        }
        return List.of();
    }

    /**
     * Shows a player inside a leaking room where the air gets out: once in the chat when the alert starts, then every second on the action bar
     * and as a column of white smoke on each spot. Nothing but a line in the chat when the spot is unknown.
     */
    private static void showLeak(ServerPlayer player, boolean start) {
        ServerLevel level = player.serverLevel();
        List<BlockPos> spots = leaksAt(level, BlockPos.containing(player.getX(), player.getEyeY(), player.getZ()), player.blockPosition());
        if (spots.isEmpty()) {
            if (start) {
                player.sendSystemMessage(Component.translatable("message.gscore.leak.unknown").withStyle(ChatFormatting.GOLD));
            }
            return;
        }
        BlockPos nearest = spots.get(0);
        double best = Double.MAX_VALUE;
        for (BlockPos spot : spots) {
            double distance = player.distanceToSqr(Vec3.atCenterOf(spot));
            if (distance < best) {
                best = distance;
                nearest = spot;
            }
            level.sendParticles(player, ParticleTypes.CLOUD, true, spot.getX() + 0.5, spot.getY() + 0.5, spot.getZ() + 0.5, 12, 0.4, 0.7, 0.4, 0.03);
            for (int step = 0; step < 6; step++) {
                level.sendParticles(player, ParticleTypes.END_ROD, true, spot.getX() + 0.5, spot.getY() + 0.5 + step * 0.5, spot.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        Component where = Component.literal(nearest.getX() + " " + nearest.getY() + " " + nearest.getZ()).withStyle(ChatFormatting.YELLOW);
        long meters = Math.round(Math.sqrt(best));
        if (start) {
            player.sendSystemMessage(Component.translatable("message.gscore.leak.found", where, meters).withStyle(ChatFormatting.GOLD));
        }
        player.displayClientMessage(Component.translatable("message.gscore.leak.bar", where, meters).withStyle(ChatFormatting.RED), true);
    }

    private static boolean isLow(Zone zone) {
        if (!zone.drainKnown || zone.drain <= STEADY) {
            return false;
        }
        double autonomy = zone.tank / zone.drain;
        double threshold = OxygenConfig.ALARM_LOW_SECONDS.get();
        return autonomy < threshold || zone.alert == Alert.LOW && autonomy < threshold * LOW_EXIT;
    }

    /** Oxygen in the distribution tank of the distributor (the second one), in mB, -1 when it cannot be read. */
    private static long oxygenInTank(ServerLevel level, BlockPos pos) {
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
        if (fluids == null || fluids.getTanks() == 0) {
            return -1;
        }
        return fluids.getFluidInTank(fluids.getTanks() > 1 ? 1 : 0).getAmount();
    }

    /** Capacity of the distribution tank of the distributor (the second one), in mB, -1 when it cannot be read. */
    private static long oxygenCapacity(ServerLevel level, BlockPos pos) {
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
        if (fluids == null || fluids.getTanks() == 0) {
            return -1;
        }
        return fluids.getTankCapacity(fluids.getTanks() > 1 ? 1 : 0);
    }

    // ------------------------------------------------------------------ players

    /** The alert of a player: the worst of the zones whose room he stands in, nothing where the air is breathable anyway. */
    public static Alert alertFor(ServerPlayer player) {
        if (ZONES.isEmpty() || player.isSpectator()) {
            return Alert.NONE;
        }
        return alertAt(player.serverLevel(), BlockPos.containing(player.getX(), player.getEyeY(), player.getZ()), player.blockPosition());
    }

    /** The alert of someone whose eyes are at {@code eye} and feet at {@code feet} (what {@link #alertFor} asks, and {@code /gscore oxygen zones at}). */
    public static Alert alertAt(ServerLevel level, BlockPos eye, BlockPos feet) {
        long eyeKey = eye.asLong();
        long feetKey = feet.asLong();
        Alert worst = Alert.NONE;
        for (Map.Entry<GlobalPos, Zone> entry : ZONES.entrySet()) {
            Zone zone = entry.getValue();
            if (zone.alert.ordinal() > worst.ordinal() && entry.getKey().dimension() == level.dimension() && zone.room != null
                    && (zone.room.contains(eyeKey) || zone.room.contains(feetKey))) {
                worst = zone.alert;
            }
        }
        if (worst != Alert.NONE && (OxygenApi.API.hasOxygen(level) || OxygenRules.airAt(level, eye))) {
            return Alert.NONE;
        }
        return worst;
    }

    /**
     * The alert of an {@link AlarmLampBlock}: the worst alert of the zones whose room holds the lamp or one of the six cells around
     * it (a lamp is a thin block on a wall or the ceiling, the air of the room is next to it). Nothing where the air is breathable
     * anyway, as for a player. The lamp does not need a player to be near: it flashes for an empty room as well.
     */
    public static Alert alertAround(ServerLevel level, BlockPos pos) {
        if (ZONES.isEmpty() || !OxygenConfig.ALARM_ENABLED.get()) {
            return Alert.NONE;
        }
        long[] keys = new long[7];
        keys[0] = pos.asLong();
        int i = 1;
        for (Direction side : Direction.values()) {
            keys[i++] = pos.relative(side).asLong();
        }
        Alert worst = Alert.NONE;
        for (Map.Entry<GlobalPos, Zone> entry : ZONES.entrySet()) {
            Zone zone = entry.getValue();
            if (zone.alert.ordinal() <= worst.ordinal() || entry.getKey().dimension() != level.dimension() || zone.room == null) {
                continue;
            }
            for (long key : keys) {
                if (zone.room.contains(key)) {
                    worst = zone.alert;
                    break;
                }
            }
        }
        if (worst != Alert.NONE && (OxygenApi.API.hasOxygen(level) || OxygenRules.airAt(level, pos))) {
            return Alert.NONE;
        }
        return worst;
    }

    /**
     * What an {@link OxygenScreenBlock} shows: the alert of the zone whose room holds the screen or one of the six cells around it
     * (as for {@link #alertAround}: none where the air is breathable anyway), the oxygen left in the distribution tank of that zone in
     * percent of its capacity (-1 when unknown) and the seconds the tank would last at the present loss (-1 when it holds steady
     * or unknown). Null when the screen stands in no zone: no distributor ever ran in its room.
     */
    @Nullable
    public static Reading readingAround(ServerLevel level, BlockPos pos) {
        if (ZONES.isEmpty() || !OxygenConfig.ALARM_ENABLED.get()) {
            return null;
        }
        long[] keys = new long[7];
        keys[0] = pos.asLong();
        int i = 1;
        for (Direction side : Direction.values()) {
            keys[i++] = pos.relative(side).asLong();
        }
        Zone found = null;
        for (Map.Entry<GlobalPos, Zone> entry : ZONES.entrySet()) {
            Zone zone = entry.getValue();
            if (entry.getKey().dimension() != level.dimension() || zone.room == null || found != null && zone.alert.ordinal() <= found.alert.ordinal()) {
                continue;
            }
            for (long key : keys) {
                if (zone.room.contains(key)) {
                    found = zone;
                    break;
                }
            }
        }
        if (found == null) {
            return null;
        }
        Alert alert = found.alert;
        if (alert != Alert.NONE && (OxygenApi.API.hasOxygen(level) || OxygenRules.airAt(level, pos))) {
            alert = Alert.NONE;
        }
        int percent = found.tank < 0 || found.capacity <= 0 ? -1 : (int) Math.min(100, Math.round(found.tank * 100.0 / found.capacity));
        int seconds = found.drainKnown && found.drain > STEADY && found.tank >= 0 ? (int) Math.min(99999, found.tank / found.drain) : -1;
        return new Reading(alert, percent, seconds);
    }

    /** One reading of a zone for an oxygen screen, see {@link #readingAround}. */
    public record Reading(Alert alert, int percent, int seconds) {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 3 || ZONES.isEmpty() && SEEN.isEmpty()) {
            return;
        }
        long now = server.overworld().getGameTime();
        for (Iterator<Zone> it = ZONES.values().iterator(); it.hasNext();) {
            if (now - it.next().seen > STALE) {
                it.remove();
            }
        }
        long reminder = OxygenConfig.ALARM_REMINDER_SECONDS.get() * 20L;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Alert alert = OxygenConfig.ALARM_ENABLED.get() ? alertFor(player) : Alert.NONE;
            Seen before = SEEN.get(player.getUUID());
            Alert previous = before == null ? Alert.NONE : before.alert();
            boolean real = !(player instanceof FakePlayer) && player.connection != null;
            if (alert != previous) {
                LOGGER.info("[GS-ALARM] {} {} -> {}", player.getGameProfile().getName(), previous, alert);
                if (real) {
                    PacketDistributor.sendToPlayer(player, new AirAlarmNetwork.Alert(alert.ordinal()));
                    if (alert.voiceLine() != null) {
                        VestaVoice.say(player, alert.voiceLine());
                    }
                    if (alert == Alert.LEAK) {
                        HumorAdvancements.grant(player, HumorAdvancements.LEAK);
                    }
                }
                if (alert == Alert.NONE) {
                    SEEN.remove(player.getUUID());
                } else {
                    SEEN.put(player.getUUID(), new Seen(alert, now));
                }
            } else if (alert != Alert.NONE && now - before.voiceTime() >= reminder) {
                if (real && alert.voiceLine() != null) {
                    VestaVoice.say(player, alert.voiceLine());
                }
                SEEN.put(player.getUUID(), new Seen(alert, now));
            }
            if (alert == Alert.LEAK && real) {
                showLeak(player, alert != previous);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SEEN.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ZONES.clear();
        SEEN.clear();
    }

    // ------------------------------------------------------------------ test commands

    /** One line per zone, then one per player that stands in an alert: the probe of {@code /gscore oxygen zones}. */
    public static List<String> describe(MinecraftServer server) {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<GlobalPos, Zone> entry : ZONES.entrySet()) {
            Zone zone = entry.getValue();
            lines.add(entry.getKey().dimension().location() + " " + entry.getKey().pos().toShortString() + ": " + zone.alert
                    + " blocks=" + zone.blocks + "/" + zone.limit + " room=" + (zone.room == null ? "-" : zone.room.size() + (zone.roomIsLeak ? "(leak)" : ""))
                    + " tank=" + zone.tank + "/" + zone.capacity + "mB drain=" + String.format("%.1f", zone.drain) + "/s ran=" + zone.everRan
                    + (zone.leaks.isEmpty() ? "" : " leaks=" + zone.leaks.stream().map(BlockPos::toShortString).toList())
                    + (zone.why.isEmpty() ? "" : " why=" + zone.why));
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Alert alert = alertFor(player);
            if (alert != Alert.NONE) {
                lines.add("player " + player.getGameProfile().getName() + ": " + alert);
            }
        }
        return lines;
    }

    /** Takes oxygen out of the tank of every watched distributor until it holds only {@code leave} mB (test command). Returns the mB taken. */
    public static int leave(MinecraftServer server, int leave) {
        int total = 0;
        for (Map.Entry<GlobalPos, Zone> entry : ZONES.entrySet()) {
            ServerLevel level = server.getLevel(entry.getKey().dimension());
            IFluidHandler fluids = level == null ? null : level.getCapability(Capabilities.FluidHandler.BLOCK, entry.getKey().pos(), null);
            if (fluids == null || fluids.getTanks() < 2) {
                continue;
            }
            int excess = fluids.getFluidInTank(1).getAmount() - leave;
            if (excess > 0) {
                FluidStack taken = fluids.drain(new FluidStack(fluids.getFluidInTank(1).getFluid(), excess), IFluidHandler.FluidAction.EXECUTE);
                total += taken.getAmount();
            }
        }
        return total;
    }

    private AirZones() {
    }
}
