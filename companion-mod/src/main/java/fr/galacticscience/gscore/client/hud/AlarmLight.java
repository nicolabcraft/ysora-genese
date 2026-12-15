package fr.galacticscience.gscore.client.hud;

import java.lang.reflect.Method;

import org.slf4j.Logger;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.client.SoundSettings;
import fr.galacticscience.gscore.oxygen.AlarmPulse;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The light of the room during an air alarm. While the player stands in the room of an alert (see {@link AirAlarmHud#level()}), the
 * light map of the game (the 16 x 16 table that turns a block light and a sky light into a colour, see the {@code LightTextureMixin})
 * is turned red, or amber for low oxygen, and flashes with the pulse of the alert ({@link AlarmPulse}, read from the game time like the
 * alarm lamps of the server, so the room and the lamps flash together). Two things happen to every pixel of the table: what is lit
 * is tinted (green and blue fall, so white light turns red), and a red light is added on top, so that even a dark corner of the
 * room glows red at the top of the pulse and goes back to dark at the bottom of it: the whole room blinks, lamps or not. Walls, floor,
 * the lamps themselves, whatever lights it. It works in any base with an Oxygen Distributor. "Alarm flashes" off removes it. The
 * personal alarm of the player (out of breath) does not stop it: the room is still red.
 *
 * <p>A shader pack (Iris) draws the world with its own lighting and may not read the light map the same way: while one is on, a very
 * light red wash over the whole picture, with the same pulse, takes over ({@link #washAlpha}). Client only.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class AlarmLight {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation WASH_LAYER = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "air_alarm_wash");

    /** How strong the tint gets at the top of the pulse, by level (1 low, 2 leak, 3 out). */
    private static final float[] PEAK = {0.0F, 0.6F, 0.9F, 0.95F};
    /** The tint between two flashes, as a share of its peak: none, the room blinks like the alarm of a film instead of turning red. */
    private static final float FLOOR = 0.0F;
    /** How much darker the room is between two flashes, at the peak strength (the white light is cut, the red one blinks). */
    private static final float DIP = 0.25F;
    /** Light that is added at the top of the pulse, at the peak strength: red for a leak, amber for low oxygen. */
    private static final float[] ADD_RED = {0.0F, 0.30F, 0.34F, 0.36F};
    private static final float[] ADD_GREEN = {0.0F, 0.15F, 0.01F, 0.01F};
    private static final float[] ADD_BLUE = {0.0F, 0.01F, 0.0F, 0.0F};
    /** What a lit pixel is multiplied by at full tint (green and blue fall). */
    private static final float[] MUL_GREEN = {1.0F, 0.58F, 0.22F, 0.20F};
    private static final float[] MUL_BLUE = {1.0F, 0.20F, 0.14F, 0.12F};

    private static float fade;
    /** The level of the last alert, kept for the fade out after it ended. */
    private static int lastLevel = 2;
    private static boolean wasOn;
    /** Strength of the alarm for the wash over a shader pack (0 to 1), written by {@link #tint}. */
    private static float washStrength;

    /** True when the room tint should show: the player is in an alert and does not switch the flashes off. */
    private static boolean active(Minecraft minecraft) {
        return minecraft.level != null && SoundSettings.alarmFlashes() && AirAlarmHud.roomAlarm(minecraft);
    }

    /** Called by the mixin just before the light map is uploaded (about 20 times a second): tints its pixels. */
    public static void tint(NativeImage pixels, float partialTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        int level = AirAlarmHud.level();
        boolean on = active(minecraft);
        if (on != wasOn) {
            wasOn = on;
            LOGGER.info("[GS-ALARM] room light {} (alert level {})", on ? "tinted" : "back to normal", on ? level : lastLevel);
        }
        // quick in and out when the alert starts and stops (the lightmap is rebuilt each tick): the first flash is a full one
        fade += ((on ? 1.0F : 0.0F) - fade) * 0.6F;
        if (fade < 0.01F) {
            fade = 0.0F;
            washStrength = 0.0F;
            return;
        }
        if (on) {
            lastLevel = level;
        } else {
            level = lastLevel;
        }
        level = Mth.clamp(level, 1, 3);
        double time = minecraft.level == null ? 0.0 : minecraft.level.getGameTime() + partialTicks;
        float swell = AlarmPulse.flash(level, time);
        float strength = PEAK[level] * fade;
        float t = strength * (FLOOR + (1.0F - FLOOR) * swell);
        washStrength = t;
        if (shaderPackInUse()) {
            return;
        }
        float dim = 1.0F - DIP * strength * (1.0F - swell);
        float mulGreen = 1.0F - (1.0F - MUL_GREEN[level]) * t;
        float mulBlue = 1.0F - (1.0F - MUL_BLUE[level]) * t;
        float mulRed = 1.0F + 0.06F * t;
        float glow = strength * swell;
        float addRed = ADD_RED[level] * glow;
        float addGreen = ADD_GREEN[level] * glow;
        float addBlue = ADD_BLUE[level] * glow;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int pixel = pixels.getPixelRGBA(x, y);
                int r = Mth.clamp((int) (((pixel & 0xFF) * mulRed * dim) + 255.0F * addRed), 0, 255);
                int g = Mth.clamp((int) ((((pixel >> 8) & 0xFF) * mulGreen * dim) + 255.0F * addGreen), 0, 255);
                int b = Mth.clamp((int) ((((pixel >> 16) & 0xFF) * mulBlue * dim) + 255.0F * addBlue), 0, 255);
                pixels.setPixelRGBA(x, y, 0xFF000000 | b << 16 | g << 8 | r);
            }
        }
    }

    // ------------------------------------------------------------------ shader pack fallback

    private static Method irisInstance;
    private static Method irisInUse;
    private static boolean irisLooked;

    /** True while an Iris shader pack renders the world (asked by reflection: Iris is not a dependency). */
    public static boolean shaderPackInUse() {
        if (!irisLooked) {
            irisLooked = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisInstance = api.getMethod("getInstance");
                irisInUse = api.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | LinkageError e) {
                irisInstance = null;
                irisInUse = null;
            }
        }
        if (irisInstance == null) {
            return false;
        }
        try {
            return (boolean) irisInUse.invoke(irisInstance.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            irisInstance = null;
            return false;
        }
    }

    /** Leaving or joining a world forgets the last alert: no red or amber light is carried into the next world. */
    public static void reset() {
        fade = 0.0F;
        washStrength = 0.0F;
        wasOn = false;
        lastLevel = 2;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        reset();
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, WASH_LAYER, AlarmLight::renderWash);
    }

    /** Over a shader pack only: a red (or amber) veil over the picture, as strong as the tint would have been, never above 22 %. */
    private static void renderWash(GuiGraphics graphics, DeltaTracker delta) {
        if (washStrength < 0.02F || !shaderPackInUse()) {
            return;
        }
        boolean amber = lastLevel == 1;
        int alpha = Mth.clamp((int) (washStrength * 0.22F * 255.0F), 0, 56);
        int color = alpha << 24 | (amber ? 0xFF9A14 : 0xE01414);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), color);
    }

    private AlarmLight() {
    }
}
