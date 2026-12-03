package fr.galacticscience.gscore.client.hud;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.client.ClientConfig;
import fr.galacticscience.gscore.client.SoundSettings;
import fr.galacticscience.gscore.client.intro.IntroCinematic;
import fr.galacticscience.gscore.oxygen.OxygenSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The alarm of a lack of air: while the VESTA banner is up (breath reserve or suit under half) a soft two-pulse alarm repeats in a
 * slow loop, and a red light pulses on the edges of the screen with each pulse. The slower the loop, the more room left:
 * every 3 s under half, 1.8 s under a quarter, 1.2 s with no air. It stops by itself when the air comes back. Both parts can be
 * switched off in the client config. Client only.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class OxygenAlarmHud {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "oxygen_alarm");
    /** Milliseconds between two pulses, by alarm level (1 to 3). */
    private static final long[] INTERVAL = {0, 3000, 1800, 1200};
    /** Strength of the red light at the peak of a pulse, by level. */
    private static final float[] PEAK = {0.0F, 0.42F, 0.62F, 0.85F};

    private static int level;
    private static long lastPulse;
    private static float glow;

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, LAYER, OxygenAlarmHud::render);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused() || player.isSpectator() || player.isCreative() || IntroCinematic.isActive()) {
            level = 0;
            return;
        }
        int now = VestaAlertHud.alarmLevel(player);
        long time = Util.getMillis();
        if (now == 0) {
            level = 0;
            return;
        }
        if (level == 0 || time - lastPulse >= INTERVAL[now]) {
            lastPulse = time;
            if (SoundSettings.alarmSound()) {
                minecraft.getSoundManager().play(new SimpleSoundInstance(OxygenSounds.ALARM.get().getLocation(), SoundSource.VOICE,
                        0.8F, 1.0F, RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
            }
        }
        level = now;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        level = 0;
        glow = 0.0F;
    }

    /** Red light on the four edges: a low glow all the time, a flash with each pulse of the alarm that dies down before the next one. */
    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        float target = 0.0F;
        if (level > 0 && ClientConfig.ALARM_VIGNETTE.get()) {
            float phase = Mth.clamp((Util.getMillis() - lastPulse) / (float) INTERVAL[level], 0.0F, 1.0F);
            float flash = (float) Math.exp(-5.0 * phase);
            target = PEAK[level] * (0.3F + 0.7F * flash);
        }
        glow += (target - glow) * Math.min(1.0F, 0.35F * delta.getRealtimeDeltaTicks());
        if (glow < 0.015F) {
            return;
        }
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int edge = Math.max(30, (int) (Math.min(width, height) * 0.30F));
        int solid = argb(glow, 205, 20, 18);
        int clear = argb(0.0F, 205, 20, 18);
        graphics.fillGradient(0, 0, width, edge, solid, clear);
        graphics.fillGradient(0, height - edge, width, height, clear, solid);
        int strips = Math.max(14, edge / 2);
        for (int i = 0; i < strips; i++) {
            float fade = 1.0F - (float) i / strips;
            int color = argb(glow * fade * fade, 205, 20, 18);
            int x0 = i * edge / strips;
            int x1 = (i + 1) * edge / strips;
            graphics.fill(x0, 0, x1, height, color);
            graphics.fill(width - x1, 0, width - x0, height, color);
        }
    }

    private static int argb(float alpha, int r, int g, int b) {
        return (Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24) | (r << 16) | (g << 8) | b;
    }

    private OxygenAlarmHud() {
    }
}
