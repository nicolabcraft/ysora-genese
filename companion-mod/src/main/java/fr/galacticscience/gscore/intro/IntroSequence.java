package fr.galacticscience.gscore.intro;

import java.util.HashMap;
import java.util.Map;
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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The first arrival of a player: wake up inside the wreck, space suit already on with its tank full, crash cinematic on the
 * client, then VESTA says her first line. A player who has never played on the world is a new player (no play time yet); the
 * wreck sites come from {@link PlanetState}. During the cinematic the player cannot be hurt; the client tells the server when it
 * is over, with a time limit in case it never does.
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

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !GsConfig.INTRO_ENABLED.get()) {
            return;
        }
        if (player.getData(VestaAttachments.INTRO_DONE.get()) || player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 0) {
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
        // the cell is checked on the real blocks at the moment of the arrival: a world built by an older version, or terrain that
        // closed over the wreck, never puts the player inside blocks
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
        if (network && !replay(player)) {
            VestaVoice.say(player, "wake");
        }
        return true;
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
        PacketDistributor.sendToPlayer(player, new IntroNetwork.Start(crash, state.getCrashHeading(), wake, state.getWakeYaw()));
        return true;
    }

    /** The client finished (or skipped, or switched off) the cinematic. */
    static void onClientDone(ServerPlayer player) {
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
