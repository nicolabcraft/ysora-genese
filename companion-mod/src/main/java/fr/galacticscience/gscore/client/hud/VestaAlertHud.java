package fr.galacticscience.gscore.client.hud;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.oxygen.BreathState;
import fr.galacticscience.gscore.oxygen.OxygenAttachments;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * "VESTA alert": the HUD of a lack of air. No permanent gauge. Under half of the breath reserve a white and orange banner drops
 * from the top with a countdown in seconds, the edges of the screen fog up, and the vanilla bubble bar stays hidden (it is
 * for water). With an Ad Astra space suit on, the banner also follows the oxygen of the suit, with the bottle of Ad Astra drawn
 * from its own sprites. Client only: the dedicated server never loads this class.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class VestaAlertHud {
    private static final ResourceLocation FOG_LAYER = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "vesta_fog");
    private static final ResourceLocation ALERT_LAYER = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "vesta_alert");

    /** The bottle sprites of Ad Astra, referenced by name, never copied. */
    private static final ResourceLocation BOTTLE_EMPTY = ResourceLocation.fromNamespaceAndPath("ad_astra", "overlay/oxygen_tank_empty");
    private static final ResourceLocation BOTTLE_FULL = ResourceLocation.fromNamespaceAndPath("ad_astra", "textures/gui/sprites/overlay/oxygen_tank.png");
    private static final int BOTTLE_W = 62;
    private static final int BOTTLE_H = 52;
    private static final float BOTTLE_SCALE = 0.4F;

    private static final int INK = 0xFF1B1B1B;
    private static final int PAPER = 0xFFF4F4F2;
    private static final int TEXT = 0xFF1D2126;
    private static final int ORANGE = 0xFFD8561A;
    private static final int DEEP_ORANGE = 0xFF7A2410;
    private static final int WHITE = 0xFFFFFFFF;

    private static float fog;

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, FOG_LAYER, VestaAlertHud::renderFog);
        event.registerAboveAll(ALERT_LAYER, VestaAlertHud::renderAlert);
    }

    /** The vanilla bubbles are for water: while the breath alert is on, a lack of air shows no bubbles. */
    @SubscribeEvent
    public static void onLayerPre(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.AIR_LEVEL)) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isEyeInFluid(FluidTags.WATER)) {
            return;
        }
        BreathState state = breath(player);
        if (state != null && !state.isRested()) {
            event.setCanceled(true);
        }
    }

    @Nullable
    private static BreathState breath(LocalPlayer player) {
        return player.hasData(OxygenAttachments.BREATH.get()) ? player.getData(OxygenAttachments.BREATH.get()) : null;
    }

    // ------------------------------------------------------------------ fog

    private static void renderFog(GuiGraphics graphics, DeltaTracker delta) {
        LocalPlayer player = Minecraft.getInstance().player;
        float target = 0.0F;
        if (player != null && !player.isSpectator() && !player.isEyeInFluid(FluidTags.WATER)) {
            BreathState state = breath(player);
            if (state != null && state.distress()) {
                target = state.suffocating() ? 1.0F : Mth.clamp((0.5F - state.level()) / 0.5F, 0.0F, 1.0F);
            }
        }
        fog += (target - fog) * Math.min(1.0F, 0.12F * delta.getRealtimeDeltaTicks());
        if (fog < 0.02F) {
            return;
        }
        float pulse = target >= 1.0F ? 0.88F + 0.12F * Mth.sin(Util.getMillis() / 240.0F) : 1.0F;
        float strength = (0.15F + fog * 0.5F) * pulse;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int edge = Math.max(24, (int) (Math.min(width, height) * 0.26F));
        int solid = argb(strength, 200, 215, 225);
        int clear = argb(0.0F, 200, 215, 225);
        graphics.fillGradient(0, 0, width, edge, solid, clear);
        graphics.fillGradient(0, height - edge, width, height, clear, solid);
        int strips = Math.max(12, edge / 2);
        for (int i = 0; i < strips; i++) {
            float fade = 1.0F - (float) i / strips;
            int color = argb(strength * fade * fade, 200, 215, 225);
            int x0 = i * edge / strips;
            int x1 = (i + 1) * edge / strips;
            graphics.fill(x0, 0, x1, height, color);
            graphics.fill(width - x1, 0, width - x0, height, color);
        }
    }

    private static int argb(float alpha, int r, int g, int b) {
        return (Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24) | (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ banner

    /** What the banner says: two lines, the countdown, the level for the strip, and whether it is urgent. */
    private record Alert(Component title, Component hint, int seconds, float level, boolean urgent, @Nullable SuitReader.Suit suit) {
    }

    private static void renderAlert(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || player.isSpectator() || player.isCreative() || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        Alert alert = alertFor(player);
        if (alert == null) {
            return;
        }
        Font font = minecraft.font;
        boolean blink = alert.urgent && (Util.getMillis() / 250) % 2 == 0;
        boolean filled = alert.urgent && (alert.level <= 0.0F || blink);
        int background = filled ? ORANGE : PAPER;
        int ink = filled ? WHITE : TEXT;
        int accent = filled ? DEEP_ORANGE : ORANGE;

        String count = Integer.toString(alert.seconds);
        int countWidth = font.width(count) * 2;
        int bottle = alert.suit != null ? 34 : 0;
        int textWidth = Math.max(font.width(alert.title), font.width(alert.hint));
        int width = Math.max(200, 12 + bottle + textWidth + 14 + countWidth + 10);
        int height = 28;
        int x = (graphics.guiWidth() - width) / 2;
        int y = 8;

        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, INK);
        graphics.fill(x, y, x + width, y + height, background);
        graphics.fill(x, y, x + 4, y + height, accent);

        int textX = x + 10;
        if (alert.suit != null) {
            drawBottle(graphics, x + 9, y + 3, alert.suit.suitLevel());
            textX += bottle;
        }
        graphics.drawString(font, alert.title, textX, y + 5, ink, false);
        graphics.drawString(font, alert.hint, textX, y + 16, ink, false);

        graphics.pose().pushPose();
        graphics.pose().translate(x + width - 10 - countWidth, y + 6, 0);
        graphics.pose().scale(2.0F, 2.0F, 1.0F);
        graphics.drawString(font, count, 0, 0, ink, false);
        graphics.pose().popPose();

        int strip = Math.round(width * Mth.clamp(alert.level, 0.0F, 1.0F));
        graphics.fill(x, y + height - 2, x + strip, y + height, alert.urgent ? DEEP_ORANGE : ORANGE);
    }

    /** The bottle of Ad Astra, small: its empty sprite, then the full texture cropped from the bottom to the level. */
    private static void drawBottle(GuiGraphics graphics, int x, int y, float level) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(BOTTLE_SCALE, BOTTLE_SCALE, 1.0F);
        graphics.blitSprite(BOTTLE_EMPTY, 0, 0, BOTTLE_W, BOTTLE_H);
        int filled = Mth.clamp(Math.round(BOTTLE_H * level), 0, BOTTLE_H);
        if (filled > 0) {
            graphics.blit(BOTTLE_FULL, 0, BOTTLE_H - filled, 0.0F, BOTTLE_H - filled, BOTTLE_W, filled, BOTTLE_W, BOTTLE_H);
        }
        graphics.pose().popPose();
    }

    /**
     * How loud the lack of air is, for the alarm: 0 nothing, 1 the banner is up (reserve or suit under half), 2 urgent (under a
     * quarter), 3 no air left. Same conditions as the banner, so the alarm and the banner always agree.
     */
    static int alarmLevel(LocalPlayer player) {
        Alert alert = alertFor(player);
        if (alert == null) {
            return 0;
        }
        if (alert.level <= 0.0F) {
            return 3;
        }
        return alert.urgent ? 2 : 1;
    }

    @Nullable
    private static Alert alertFor(LocalPlayer player) {
        SuitReader.Suit suit = SuitReader.read(player);
        BreathState state = breath(player);
        if (state != null && state.distress()) {
            if (state.suffocating() || state.reserve() <= 0) {
                return new Alert(Component.translatable("gscore.hud.vesta.air_out"),
                        Component.translatable("gscore.hud.vesta.air_out.hint"), 0, 0.0F, true, suit);
            }
            boolean urgent = state.level() <= 0.25F;
            return new Alert(Component.translatable("gscore.hud.vesta.air_low"),
                    Component.translatable("gscore.hud.vesta.air_low.hint"), state.reserve(), state.level(), urgent, suit);
        }
        if (suit != null && suit.level() <= 0.5F && !SuitReader.breathableHere()) {
            return new Alert(Component.translatable("gscore.hud.vesta.suit_low"),
                    Component.translatable("gscore.hud.vesta.suit_low.hint"), suit.seconds(), suit.level(), suit.level() <= 0.25F, suit);
        }
        return null;
    }

    private VestaAlertHud() {
    }
}
