package fr.galacticscience.gscore.client.hud;

import com.mojang.blaze3d.platform.NativeImage;

import fr.galacticscience.gscore.client.SoundSettings;
import fr.galacticscience.gscore.oxygen.AlarmPulse;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * The light of the room during an air alarm. While the player stands in the room of an alert (see {@link AirAlarmHud#level()}), the
 * light map of the game (the 16 x 16 table that turns a block light and a sky light into a colour, see the {@code LightTextureMixin}) is
 * tinted red, or amber for low oxygen, and swells with the pulse of the alert ({@link AlarmPulse}, read from the game time like the
 * alarm lamps of the server, so the room and the lamps flash together). Everything lit in the room goes red: walls, floor, the lamps
 * themselves, whatever lights it. It works in any base with an Oxygen Distributor, lamps or not. "Alarm flashes" off removes it.
 * Client only.
 */
public final class AlarmLight {
    /** How strong the tint gets at the top of the pulse, by level (1 low, 2 leak, 3 out). */
    private static final float[] PEAK = {0.0F, 0.6F, 0.85F, 0.9F};
    /** The tint never drops under this share of its peak: the room stays red in the dim half of the pulse. */
    private static final float FLOOR = 0.25F;
    /** How much darker the room is at the dim moment of the pulse, at the peak strength. */
    private static final float DIP = 0.30F;

    private static float fade;
    /** The level of the last alert, kept for the fade out after it ended. */
    private static int lastLevel = 2;

    /** Called by the mixin just before the light map is uploaded (about 20 times a second): tints its pixels. */
    public static void tint(NativeImage pixels, float partialTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        int level = AirAlarmHud.level();
        boolean on = minecraft.level != null && SoundSettings.alarmFlashes() && AirAlarmHud.lightsUp(minecraft);
        // smooth in and out when the alert starts and stops (the lightmap is rebuilt each tick)
        fade += ((on ? 1.0F : 0.0F) - fade) * 0.25F;
        if (fade < 0.01F) {
            fade = 0.0F;
            return;
        }
        if (on) {
            lastLevel = level;
        } else {
            level = lastLevel;
        }
        double time = minecraft.level == null ? 0.0 : minecraft.level.getGameTime() + partialTicks;
        float swell = AlarmPulse.swell(level, time);
        float strength = PEAK[Mth.clamp(level, 0, 3)] * fade;
        float t = strength * (FLOOR + (1.0F - FLOOR) * swell);
        float dim = 1.0F - DIP * strength * (1.0F - swell);
        boolean amber = level == 1;
        float green = 1.0F - (amber ? 0.40F : 0.80F) * t;
        float blue = 1.0F - 0.88F * t;
        float red = 1.0F + 0.10F * t;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int pixel = pixels.getPixelRGBA(x, y);
                int r = Mth.clamp((int) ((pixel & 0xFF) * red * dim), 0, 255);
                int g = Mth.clamp((int) (((pixel >> 8) & 0xFF) * green * dim), 0, 255);
                int b = Mth.clamp((int) (((pixel >> 16) & 0xFF) * blue * dim), 0, 255);
                pixels.setPixelRGBA(x, y, 0xFF000000 | b << 16 | g << 8 | r);
            }
        }
    }

    private AlarmLight() {
    }
}
