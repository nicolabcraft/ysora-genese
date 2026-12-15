package fr.galacticscience.gscore.vesta;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.api.GenesisStageChangedEvent;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What makes VESTA speak on her own, besides the breath system (which calls {@link VestaVoice} itself): leaving the wreck,
 * walking into the dome (and the warning about its first oak), leaving the dome, placing the first machine, the Genesis Core or a
 * pylon, each stage of the Genesis Core. The same lines can be said by hand
 * with {@code /gscore vesta <id> [player]}, which KubeJS and the quests use.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class VestaTriggers {
    /** Blocks of the wreck the player is "still in": further than this from the wake cell, they have left it. */
    private static final double LEFT_WRECK = 10.0;
    /** Horizontal distance from the middle of the dome under which the player counts as inside. */
    private static final double IN_DOME = 6.0;
    /** Horizontal distance from the middle of the dome over which a player who has been inside has left the bubble. */
    private static final double LEFT_DOME = 14.0;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 7 || player.isSpectator()) {
            return;
        }
        if (player.level() != player.server.overworld()) {
            return;
        }
        PlanetState state = PlanetState.get(player.server);
        BlockPos wake = state.getWakePos();
        BlockPos dome = state.getDomePos();
        // Issue #11: right after waking up, VESTA tells why the player is here and what to do (queued behind "wake").
        if (VestaVoice.hasHeard(player, "wake") && !VestaVoice.hasHeard(player, "vesta_intro")) {
            VestaVoice.say(player, "vesta_intro");
        }
        if (wake != null && VestaVoice.hasHeard(player, "wake") && !VestaVoice.hasHeard(player, "exit_wreck")
                && player.distanceToSqr(wake.getX() + 0.5, wake.getY(), wake.getZ() + 0.5) > LEFT_WRECK * LEFT_WRECK) {
            VestaVoice.say(player, "exit_wreck");
        }
        if (dome != null && !VestaVoice.hasHeard(player, "enter_dome")) {
            double dx = player.getX() - (dome.getX() + 0.5);
            double dz = player.getZ() - (dome.getZ() + 0.5);
            if (dx * dx + dz * dz <= IN_DOME * IN_DOME && Math.abs(player.getY() - dome.getY()) <= 4.0) {
                VestaVoice.say(player, "enter_dome");
                // Issue #2: the first oak feeds the collector. Said right after, so nobody cuts it without knowing.
                VestaVoice.say(player, "dome_trees");
            }
        }
        if (dome != null && VestaVoice.hasHeard(player, "enter_dome") && !VestaVoice.hasHeard(player, "leave_dome")) {
            double dx = player.getX() - (dome.getX() + 0.5);
            double dz = player.getZ() - (dome.getZ() + 0.5);
            if (dx * dx + dz * dz > LEFT_DOME * LEFT_DOME) {
                VestaVoice.say(player, "leave_dome");
            }
        }
    }

    /** The first machine a player puts down: one of ours, or an Ad Astra machine (anything with a block entity but doors, flags, globes). */
    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockState state = event.getPlacedBlock();
        ResourceLocation placed = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (placed.getNamespace().equals(GsCore.MOD_ID)) {
            if (placed.getPath().equals("genesis_core")) {
                VestaVoice.say(player, "core_explain");
            } else if (placed.getPath().equals("terraforming_pylon")) {
                VestaVoice.say(player, "first_pylon");
            }
        }
        if (VestaVoice.hasHeard(player, "first_machine")) {
            return;
        }
        if (!state.hasBlockEntity()) {
            return;
        }
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String path = key.getPath();
        boolean ours = key.getNamespace().equals(GsCore.MOD_ID) && !path.equals("genesis_core") && !path.equals("terraforming_pylon");
        boolean adAstra = key.getNamespace().equals("ad_astra") && !path.contains("door") && !path.contains("flag")
                && !path.contains("globe") && !path.contains("launch_pad");
        if (ours || adAstra) {
            VestaVoice.say(player, "first_machine");
        }
    }

    /** Each new stage of the Genesis Core: every player online hears its piece of lore (core_stage1 to core_stage6). */
    @SubscribeEvent
    public static void onStageChanged(GenesisStageChangedEvent event) {
        int stage = event.getNewStage();
        if (stage > event.getOldStage() && stage >= 1 && stage <= 6) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                VestaVoice.say(player, "core_stage" + stage);
            }
        }
    }

    private VestaTriggers() {
    }
}
