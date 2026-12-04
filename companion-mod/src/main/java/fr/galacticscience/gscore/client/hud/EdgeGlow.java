package fr.galacticscience.gscore.client.hud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** A coloured light on the four edges of the screen that fades towards the middle: the vignette of the air alarms. Client only. */
final class EdgeGlow {
    /** Draws the light with {@code glow} (0 to 1) as the strength at the very edge. */
    static void draw(GuiGraphics graphics, float glow, int r, int g, int b) {
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int edge = Math.max(30, (int) (Math.min(width, height) * 0.30F));
        int solid = argb(glow, r, g, b);
        int clear = argb(0.0F, r, g, b);
        graphics.fillGradient(0, 0, width, edge, solid, clear);
        graphics.fillGradient(0, height - edge, width, height, clear, solid);
        int strips = Math.max(14, edge / 2);
        for (int i = 0; i < strips; i++) {
            float fade = 1.0F - (float) i / strips;
            int color = argb(glow * fade * fade, r, g, b);
            int x0 = i * edge / strips;
            int x1 = (i + 1) * edge / strips;
            graphics.fill(x0, 0, x1, height, color);
            graphics.fill(width - x1, 0, width - x0, height, color);
        }
    }

    private static int argb(float alpha, int r, int g, int b) {
        return (Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24) | (r << 16) | (g << 8) | b;
    }

    private EdgeGlow() {
    }
}
