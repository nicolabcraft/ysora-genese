package fr.galacticscience.gscore.client.hud;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.client.SoundSettings;
import fr.galacticscience.gscore.client.intro.IntroCinematic;
import fr.galacticscience.gscore.oxygen.OxygenSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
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
 * The air zone alarm, on the screen of a player who stands in the room of an Oxygen Distributor that raised an alert (the server
 * decides, see {@code AirZones}, and sends the level): a sci-fi ship siren (one 1.1 s loop unit, played again for each pulse) for an air leak or no oxygen left, soft beeps for low oxygen, and a
 * small steady line of text under the VESTA banner. The light is the base's own: the alarm lamps flash on the server
 * and the light of the room pulses red or amber (see {@link AlarmLight}, which reads {@link #level()}). The old glow on the edges of
 * the screen only shows when "Alarm outline" is on (Options, Music and Sounds, off by default). The sound repeats with each pulse
 * while the alert lasts and stops the moment it ends. "Alarm flashes" off removes every flashing light (the tint of the room and the
 * outline); "Air alarm" off removes the sound only. While the personal alarm of {@link OxygenAlarmHud} is up (the player is out of
 * air himself), it speaks alone: this one keeps only its line of text. Client only.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class AirAlarmHud {
    private static final ResourceLocation GLOW_LAYER = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "air_alarm_glow");
    private static final ResourceLocation TEXT_LAYER = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "air_alarm_text");

    /** Alert levels, as sent by the server: 1 oxygen low, 2 air leak, 3 oxygen out. Milliseconds between two pulses, by level. */
    private static final long[] PERIOD_MS = {1000, 2400, 2000, 1500};
    /** Strength of the light at the peak of a pulse, by level. */
    private static final float[] PEAK = {0.0F, 0.42F, 0.55F, 0.62F};
    private static final int[][] COLOR = {{205, 20, 18}, {255, 168, 20}, {205, 20, 18}, {205, 20, 18}};
    private static final String[] TEXT = {"", "gscore.hud.zone.low", "gscore.hud.zone.leak", "gscore.hud.zone.out"};

    private static final int INK = 0xFF1B1B1B;
    private static final int PAPER = 0xFFF4F4F2;
    private static final int TEXT_COLOR = 0xFF1D2126;
    private static final int[] ACCENT = {0, 0xFFE08A00, 0xFFC4201A, 0xFFC4201A};

    private static int level;
    private static long since;
    private static long lastPulse;
    private static float glow;
    private static SoundInstance playing;

    /** The alert the player stands in: 0 none, 1 oxygen low, 2 air leak, 3 oxygen out. */
    public static int level() {
        return level;
    }

    /** True when the zone alarm may light up the world and the screen: the player is in an alert and it is not his own breath alarm that speaks. */
    public static boolean lightsUp(Minecraft minecraft) {
        return level > 0 && !quiet(minecraft) && OxygenAlarmHud.level() == 0;
    }

    /** True when the light of the room may turn red: the player is in an alert, whatever his own breath alarm does (the room is red all the same). */
    public static boolean roomAlarm(Minecraft minecraft) {
        return level > 0 && !quiet(minecraft);
    }

    /** The server says which alert the player is in now (0 none). Called on the main thread. */
    public static void set(int value) {
        int next = Mth.clamp(value, 0, 3);
        if (next != level) {
            level = next;
            since = Util.getMillis();
            lastPulse = 0;
        }
        if (next == 0) {
            stopSound();
        }
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, GLOW_LAYER, AirAlarmHud::renderGlow);
        event.registerAboveAll(TEXT_LAYER, AirAlarmHud::renderText);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        level = 0;
        glow = 0.0F;
        stopSound();
    }

    /** A new world starts without the alert of the last one (the server sends the present one again if there is one). */
    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        level = 0;
        glow = 0.0F;
        stopSound();
    }

    private static boolean quiet(Minecraft minecraft) {
        return minecraft.player == null || minecraft.player.isDeadOrDying() || minecraft.player.isSpectator() || IntroCinematic.isActive();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean personal = OxygenAlarmHud.level() > 0;
        if (level == 0 || personal || !SoundSettings.alarmSound()) {
            stopSound();
            return;
        }
        if (quiet(minecraft) || minecraft.isPaused()) {
            return;
        }
        long time = Util.getMillis();
        if (lastPulse == 0 || time - lastPulse >= PERIOD_MS[level]) {
            lastPulse = time;
            SoundEvent sound = (level == 1 ? OxygenSounds.ZONE_WARNING : level == 3 ? OxygenSounds.ZONE_OUT : OxygenSounds.ZONE_ALARM).get();
            playing = new SimpleSoundInstance(sound.getLocation(), SoundSource.VOICE, 0.8F, 1.0F, RandomSource.create(), false, 0,
                    SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true);
            minecraft.getSoundManager().play(playing);
        }
    }

    private static void stopSound() {
        if (playing != null) {
            Minecraft.getInstance().getSoundManager().stop(playing);
            playing = null;
        }
    }

    /** The old outline: a smooth swell once per period, from a low glow to the peak and back. Only with "Alarm outline" on. */
    private static void renderGlow(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        float target = 0.0F;
        if (SoundSettings.alarmEdge() && SoundSettings.alarmFlashes() && lightsUp(minecraft)) {
            float phase = ((Util.getMillis() - since) % PERIOD_MS[level]) / (float) PERIOD_MS[level];
            float swell = 0.5F + 0.5F * Mth.cos(phase * Mth.TWO_PI);
            target = PEAK[level] * (0.25F + 0.75F * swell);
        }
        glow += (target - glow) * Math.min(1.0F, 0.4F * delta.getRealtimeDeltaTicks());
        if (glow < 0.015F) {
            return;
        }
        int[] color = COLOR[level];
        EdgeGlow.draw(graphics, glow, color[0], color[1], color[2]);
    }

    /** One steady line under the VESTA banner, so the alert is readable with the flashes and the sound switched off. */
    private static void renderText(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (level == 0 || quiet(minecraft) || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        Font font = minecraft.font;
        Component text = Component.translatable(TEXT[level]);
        int width = font.width(text) + 20;
        int height = 15;
        int x = (graphics.guiWidth() - width) / 2;
        int y = 40;
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, INK);
        graphics.fill(x, y, x + width, y + height, PAPER);
        graphics.fill(x, y, x + 4, y + height, ACCENT[level]);
        graphics.drawString(font, text, x + 10, y + 4, TEXT_COLOR, false);
    }

    private AirAlarmHud() {
    }
}
