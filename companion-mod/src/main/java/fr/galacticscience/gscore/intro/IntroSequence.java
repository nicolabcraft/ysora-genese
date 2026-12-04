package fr.galacticscience.gscore.intro;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.state.PlanetState;
import fr.galacticscience.gscore.vesta.VestaAttachments;
import fr.galacticscience.gscore.vesta.VestaVoice;
import fr.galacticscience.gscore.wreck.WreckBuilder;
import fr.galacticscience.gscore.wreck.WreckLifecycle;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The first arrival of a player: wake up inside the wreck, space suit already on with its tank full, crash cinematic on the
 * client, then VESTA says her first line. A player who has never played on the world is a new player (no play time yet); the
 * wreck sites come from {@link PlanetState}. During the cinematic the player cannot be hurt; the client tells the server when it
 * is over, with a time limit in case it never does.
 *
 * <p>While the wreck is still waiting to be written (see {@link WreckLifecycle}) the player stands outside it, on the ground, and the
 * cinematic watches the ship fall on bare terrain. The client tells the server at the impact; the server writes the wreck and
 * puts the player in it. Every other way out of the cinematic (end, skip, time limit, logout, stop) does the same. The dome of the
 * emergency module is written earlier, when the client says its module has touched down.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class IntroSequence {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The cinematic lasts about 28 s, plus up to 8 s waiting for the chunks: 50 s is a safe limit. */
    private static final int LIMIT_TICKS = 50 * 20;

    private static final String HELMET = "{\"id\":\"ad_astra:space_helmet\",\"count\":1}";
    /** Same tank as the locker of the emergency module (1000 is the full tank of the Ad Astra space suit). */
    private static final String SUIT = "{\"id\":\"ad_astra:space_suit\",\"count\":1,\"components\":{\"ad_astra:fluids\":[{\"id\":\"ad_astra:oxygen\",\"amount\":1000}]}}";
    private static final String PANTS = "{\"id\":\"ad_astra:space_pants\",\"count\":1}";
    private static final String BOOTS = "{\"id\":\"ad_astra:space_boots\",\"count\":1}";

    /** Players whose cinematic is running, with the game time at which the server stops waiting for the client. */
    private static final Map<UUID, Long> ACTIVE = new HashMap<>();
    /** Players kept outside the wreck until it is written: they go in at the impact, or when the cinematic ends. */
    private static final Set<UUID> HELD = new HashSet<>();

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !GsConfig.INTRO_ENABLED.get()) {
            return;
        }
        if (player.getData(VestaAttachments.INTRO_DONE.get()) || player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 0) {
            // not a new player: no cinematic will write the wreck for them
            WreckLifecycle.completePending(player.server);
            return;
        }
        arrive(player, true);
    }

    /**
     * Puts the player in the wreck with the suit, and starts the cinematic when {@code network} is true. Returns false (after
     * marking the player as arrived) when the world has no wreck. Public for the commands.
     */
    public static boolean arrive(ServerPlayer player, boolean network) {
        player.setData(VestaAttachments.INTRO_DONE.get(), true);
        PlanetState state = PlanetState.get(player.server);
        BlockPos wake = state.getWakePos();
        if (wake == null) {
            return false;
        }
        equipSuit(player);
        ServerLevel level = player.server.overworld();
        // the wreck is kept back only for a real client that is going to see the cinematic and to say when the ship has hit the ground
        boolean hold = network && WreckLifecycle.isPending() && !(player instanceof FakePlayer) && player.connection != null
                && state.getCrashPos() != null;
        if (hold) {
            BlockPos outside = holdingCell(level, wake);
            player.teleportTo(level, outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5, state.getWakeYaw(), 0.0F);
            HELD.add(player.getUUID());
            if (replay(player)) {
                return true;
            }
            landInWreck(player);
            VestaVoice.say(player, "wake");
            return true;
        }
        // a player who is not held (a command, the probe, a second new player) sees the wreck at once
        WreckLifecycle.completePending(player.server);
        placeInWreck(player, level, state);
        if (network && !replay(player)) {
            VestaVoice.say(player, "wake");
        }
        return true;
    }

    /**
     * Puts the player in the wreck. The cell is checked on the real blocks at the moment of the arrival: a world built by an older
     * version, or terrain that closed over the wreck, never puts the player inside blocks.
     */
    private static void placeInWreck(ServerPlayer player, ServerLevel level, PlanetState state) {
        BlockPos wake = state.getWakePos();
        BlockPos safe = WreckBuilder.standableFeet(level, wake);
        if (!safe.equals(wake)) {
            LOGGER.warn("Wake cell {} is not standable, moved to {}", wake, safe);
            state.setWreckSites(safe, state.getWakeYaw(), state.getCrashPos(), state.getCrashHeading(), state.getDomePos());
            wake = safe;
        }
        if (player instanceof FakePlayer) {
            player.moveTo(wake.getX() + 0.5, wake.getY(), wake.getZ() + 0.5, state.getWakeYaw(), 0.0F);
        } else {
            player.teleportTo(level, wake.getX() + 0.5, wake.getY(), wake.getZ() + 0.5, state.getWakeYaw(), 0.0F);
        }
    }

    /** A standable cell on the bare ground over the planned wake cell, where the player waits for the wreck to be written. */
    private static BlockPos holdingCell(ServerLevel level, BlockPos wake) {
        int surface = level.getChunk(wake.getX() >> 4, wake.getZ() >> 4)
                .getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wake.getX() & 15, wake.getZ() & 15);
        return WreckBuilder.standableFeet(level, new BlockPos(wake.getX(), surface, wake.getZ()));
    }

    /** Writes the wreck when it is waiting and, for a player kept outside, puts them in it. Safe to call again. */
    private static void landInWreck(ServerPlayer player) {
        boolean held = HELD.remove(player.getUUID());
        WreckLifecycle.completePending(player.server);
        PlanetState state = PlanetState.get(player.server);
        if (held && state.getWakePos() != null) {
            placeInWreck(player, player.server.overworld(), state);
        }
    }

    /** Starts the cinematic on the player's client without moving the player. False when the world has no crash site. */
    public static boolean replay(ServerPlayer player) {
        PlanetState state = PlanetState.get(player.server);
        BlockPos crash = state.getCrashPos();
        BlockPos wake = state.getWakePos();
        if (crash == null || wake == null || player.connection == null) {
            return false;
        }
        ACTIVE.put(player.getUUID(), player.level().getGameTime() + LIMIT_TICKS);
        BlockPos dome = state.getDomePos();
        PacketDistributor.sendToPlayer(player, new IntroNetwork.Start(crash, state.getCrashHeading(), wake, state.getWakeYaw(),
                dome != null, dome != null ? dome : BlockPos.ZERO));
        return true;
    }

    /** The module touched the ground in the cinematic (or the cinematic was skipped past that moment): the dome appears under it. */
    static void onClientModuleLanded(ServerPlayer player) {
        if (ACTIVE.containsKey(player.getUUID())) {
            WreckLifecycle.completeDome(player.server);
        }
    }

    /** The ship hit the ground in the cinematic (or the cinematic was skipped past that moment): the wreck appears. */
    static void onClientImpact(ServerPlayer player) {
        if (ACTIVE.containsKey(player.getUUID())) {
            landInWreck(player);
        }
    }

    /** The client finished (or skipped, or switched off) the cinematic. */
    static void onClientDone(ServerPlayer player) {
        landInWreck(player);
        if (ACTIVE.remove(player.getUUID()) != null) {
            VestaVoice.say(player, "wake");
        }
    }

    /** Fills the empty armor slots with the Ad Astra space suit, the chestplate holding a full tank of oxygen. */
    private static void equipSuit(ServerPlayer player) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, player.server.registryAccess());
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        String[] pieces = {HELMET, SUIT, PANTS, BOOTS};
        for (int i = 0; i < slots.length; i++) {
            EquipmentSlot slot = slots[i];
            ItemStack stack = ItemStack.CODEC.parse(ops, JsonParser.parseString(pieces[i])).resultOrPartial(
                    message -> LOGGER.warn("Space suit piece for {} could not be built: {}", slot, message)).orElse(ItemStack.EMPTY);
            if (!stack.isEmpty() && player.getItemBySlot(slot).isEmpty()) {
                player.setItemSlot(slot, stack);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || ACTIVE.isEmpty()) {
            return;
        }
        Long limit = ACTIVE.get(player.getUUID());
        if (limit != null && player.level().getGameTime() >= limit) {
            ACTIVE.remove(player.getUUID());
            landInWreck(player);
            VestaVoice.say(player, "wake");
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!ACTIVE.isEmpty() && event.getEntity() instanceof ServerPlayer player && ACTIVE.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
        if (event.getEntity() instanceof ServerPlayer player) {
            // before the player is saved: they leave inside the wreck, and the wreck is there for the next time
            landInWreck(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (UUID id : Set.copyOf(HELD)) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
                landInWreck(player);
            }
        }
        HELD.clear();
        ACTIVE.clear();
    }

    /**
     * A player who dies with no bed to go back to would come back on top of the wreck (the vanilla spawn goes to the surface
     * above the world spawn). They come back in the emergency module instead, the only place with air.
     */
    @SubscribeEvent
    public static void onRespawnPosition(PlayerRespawnPositionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isFromEndFight()) {
            return;
        }
        PlanetState state = PlanetState.get(player.server);
        BlockPos dome = state.getDomePos();
        DimensionTransition transition = event.getDimensionTransition();
        ServerLevel overworld = player.server.overworld();
        if (dome == null || transition.newLevel() != overworld || transition.missingRespawnBlock()) {
            return;
        }
        BlockPos spawn = overworld.getSharedSpawnPos();
        Vec3 pos = transition.pos();
        if (Math.abs(pos.x - (spawn.getX() + 0.5)) > 1.5 || Math.abs(pos.z - (spawn.getZ() + 0.5)) > 1.5) {
            return;
        }
        dome = WreckBuilder.standableFeet(overworld, dome);
        event.setDimensionTransition(new DimensionTransition(overworld, new Vec3(dome.getX() + 0.5, dome.getY(), dome.getZ() + 0.5),
                Vec3.ZERO, state.getWakeYaw(), 0.0F, DimensionTransition.DO_NOTHING));
    }

    private IntroSequence() {
    }
}
