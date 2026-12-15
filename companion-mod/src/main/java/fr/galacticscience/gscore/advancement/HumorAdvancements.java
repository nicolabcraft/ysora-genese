package fr.galacticscience.gscore.advancement;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import earth.terrarium.adastra.common.blocks.SlidingDoorBlock;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.oxygen.BreathState;
import fr.galacticscience.gscore.oxygen.OxygenAttachments;
import fr.galacticscience.gscore.state.PlanetState;
import fr.galacticscience.gscore.wreck.AirlockDoors;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The silly advancements of the tab {@code gscore:humor/root} (issue #18): dying of asphyxia, cutting the tree of the dome against the
 * advice of VESTA, going out without a suit, dying a few blocks from the dome, holding the breath, opening both doors of the airlock.
 * They are plain {@code minecraft:impossible} advancements granted from here, like the other advancements of the mod; the ones that
 * come from another class (the tree, the leak alarm) are granted through {@link #grant}.
 *
 * <p>Once per second each player's breath state (see {@code BreathSystem}) is read: it exists while the player spends the reserve
 * and while it fills back up, so the longest stretch without air and the longest suffocation of a player are known without
 * touching the breath system.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class HumorAdvancements {
    public static final String ASPHYXIA = "asphyxia";
    public static final String TREE = "tree_defiance";
    public static final String NO_SUIT = "no_suit";
    public static final String NEAR_DOME = "near_dome_death";
    public static final String APNEA = "apnea";
    public static final String AIRLOCK = "airlock_both";
    public static final String LEAK = "leak";
    public static final String LAST_BREATH = "last_breath";

    /** Seconds without air, outside the dome and without a suit, before the player counts as gone out in his shirt. */
    private static final int NO_SUIT_SECONDS = 3;
    /** Seconds without air to hold and survive. */
    private static final int APNEA_SECONDS = 10;
    /** Seconds of suffocation (the reserve is empty) to survive. */
    private static final int LAST_BREATH_SECONDS = 5;
    /** Horizontal distance from the middle of the dome under which the player is in it or within 5 blocks of its shell (radius 10). */
    private static final double NEAR_DOME_RADIUS = 16.0;
    /** Horizontal distance from the middle of the dome under which a player is inside the glass. */
    private static final double INSIDE_DOME_RADIUS = 10.0;
    /** The players near the airlock are looked at when they are this close (blocks) to the middle of the dome. */
    private static final double AIRLOCK_RANGE = 20.0;

    private static final String CRITERION = "done";
    private static final ResourceKey<DamageType> OXYGEN_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("ad_astra", "oxygen"));
    private static final Logger LOGGER = LogUtils.getLogger();

    /** Longest stretch without air of each player, in seconds, since the last time he had air for good. */
    private static final Map<UUID, Integer> LONGEST_LACK = new HashMap<>();
    /** Longest suffocation of each player, in seconds. */
    private static final Map<UUID, Integer> LONGEST_CHOKE = new HashMap<>();
    private static final Set<String> MISSING = new HashSet<>();

    public static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "humor/" + name);
    }

    /** Grants the advancement {@code gscore:humor/<name>} to the player if he does not have it yet. Does nothing for a fake player. */
    public static void grant(ServerPlayer player, String name) {
        if (player instanceof FakePlayer || player.connection == null) {
            return;
        }
        AdvancementHolder holder = player.server.getAdvancements().get(id(name));
        if (holder == null) {
            if (MISSING.add(name)) {
                LOGGER.warn("Advancement {} is missing, it cannot be granted", id(name));
            }
        } else if (!player.getAdvancements().getOrStartProgress(holder).isDone()) {
            player.getAdvancements().award(holder, CRITERION);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        forget(player);
        if (!event.getSource().is(OXYGEN_DAMAGE)) {
            return;
        }
        grant(player, ASPHYXIA);
        BlockPos dome = PlanetState.get(player.server).getDomePos();
        if (dome != null && player.level().dimension() == Level.OVERWORLD && Math.abs(player.getY() - dome.getY()) <= 12
                && Math.hypot(player.getX() - (dome.getX() + 0.5), player.getZ() - (dome.getZ() + 0.5)) <= NEAR_DOME_RADIUS) {
            grant(player, NEAR_DOME);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        forget(event.getEntity());
    }

    private static void forget(net.minecraft.world.entity.player.Player player) {
        LONGEST_LACK.remove(player.getUUID());
        LONGEST_CHOKE.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 7) {
            return;
        }
        BlockPos dome = PlanetState.get(server).getDomePos();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player instanceof FakePlayer || player.connection == null || player.isDeadOrDying() || player.isSpectator()) {
                continue;
            }
            watchBreath(player, dome);
            if (dome != null && player.level().dimension() == Level.OVERWORLD) {
                watchAirlock(player, dome);
            }
        }
    }

    private static void watchBreath(ServerPlayer player, BlockPos dome) {
        BreathState state = player.hasData(OxygenAttachments.BREATH.get()) ? player.getData(OxygenAttachments.BREATH.get()) : null;
        int lack = state == null ? 0 : Math.max(0, state.max() - state.reserve()) + state.choke();
        int choke = state == null ? 0 : state.choke();
        int longestLack = LONGEST_LACK.getOrDefault(player.getUUID(), 0);
        int longestChoke = LONGEST_CHOKE.getOrDefault(player.getUUID(), 0);
        if (lack >= NO_SUIT_SECONDS && (dome == null || !insideDome(player, dome))) {
            grant(player, NO_SUIT);
        }
        if (lack < longestLack) {
            // the air is back (the reserve fills up): what was held counts now that the player lives
            if (longestLack >= APNEA_SECONDS) {
                grant(player, APNEA);
            }
            if (longestChoke >= LAST_BREATH_SECONDS) {
                grant(player, LAST_BREATH);
            }
            if (lack == 0) {
                LONGEST_LACK.remove(player.getUUID());
                LONGEST_CHOKE.remove(player.getUUID());
                return;
            }
            // still filling up: the stretch is over, a new one starts from here
            longestLack = lack;
            longestChoke = choke;
        }
        if (lack > 0) {
            LONGEST_LACK.put(player.getUUID(), Math.max(longestLack, lack));
            LONGEST_CHOKE.put(player.getUUID(), Math.max(longestChoke, choke));
        }
    }

    private static boolean insideDome(ServerPlayer player, BlockPos dome) {
        return player.level().dimension() == Level.OVERWORLD && Math.abs(player.getY() - dome.getY()) <= 12
                && Math.hypot(player.getX() - (dome.getX() + 0.5), player.getZ() - (dome.getZ() + 0.5)) <= INSIDE_DOME_RADIUS;
    }

    /** Both doors of the airlock open at once, with the player near them. */
    private static void watchAirlock(ServerPlayer player, BlockPos dome) {
        if (Math.hypot(player.getX() - (dome.getX() + 0.5), player.getZ() - (dome.getZ() + 0.5)) > AIRLOCK_RANGE) {
            return;
        }
        ServerLevel level = player.serverLevel();
        java.util.List<BlockPos> doors = AirlockDoors.find(level, dome);
        if (doors.size() < 2) {
            return;
        }
        for (BlockPos door : doors) {
            BlockState state = level.getBlockState(door);
            if (!(state.getBlock() instanceof SlidingDoorBlock) || !state.getValue(SlidingDoorBlock.OPEN) && !state.getValue(SlidingDoorBlock.POWERED)) {
                return;
            }
        }
        grant(player, AIRLOCK);
    }

    private HumorAdvancements() {
    }
}
