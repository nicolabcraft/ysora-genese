package fr.galacticscience.gscore.client.hud;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.client.SoundSettings;
import fr.galacticscience.gscore.oxygen.AirZones;
import fr.galacticscience.gscore.oxygen.AlarmPulse;
import fr.galacticscience.gscore.oxygen.OxygenRegistry;
import fr.galacticscience.gscore.oxygen.OxygenScreenBlock;
import fr.galacticscience.gscore.oxygen.OxygenScreenBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * What an {@link OxygenScreenBlock} shows on its glass, drawn on top of the dark block model: the oxygen left in the tank of the zone
 * as a percentage and a ten cell gauge, a word for the state (OK, LOW, LEAK, EMPTY, NO ZONE), all at full brightness like a lit
 * screen. Green while the air is fine, amber for low oxygen, red for a leak or an empty tank. Amber and red flash in step with the
 * alarm lamps and the light of the room ({@link AlarmPulse}, read from the game time): in the bright half the glass fills with the
 * colour and the figures turn pale, in the dim half the glass is dark and the figures take the colour. "Alarm flashes" off
 * (Options, Music and Sounds) keeps the dim half, steady. The numbers come from the block entity, nothing is asked of the server
 * between two readings. Client only.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class OxygenScreenRenderer implements BlockEntityRenderer<OxygenScreenBlockEntity> {
    /** A plain white square: every flat colour is this texture times a vertex colour. */
    private static final ResourceLocation CELL = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "textures/block/part/screen_cell.png");

    private static final int FULL = LightTexture.FULL_BRIGHT;

    // palette (RGB)
    private static final int GREEN = 0x5AE882;
    private static final int GREEN_CELL_OFF = 0x1E3A2A;
    private static final int AMBER = 0xFFAA1E;
    private static final int AMBER_BRIGHT_GLASS = 0xC87A0A;
    private static final int AMBER_DIM_GLASS = 0x2E1A04;
    private static final int RED = 0xFF4038;
    private static final int RED_BRIGHT_GLASS = 0xC41616;
    private static final int RED_DIM_GLASS = 0x2A0606;
    private static final int PALE = 0xFFF0E6;
    private static final int GREY = 0x8C98A4;
    private static final int GAUGE_OFF = 0x1F2A33;

    // layout, in pixels of the block, centred on the glass: x to the right, y up. The lit part of the glass is 13 x 9 (the cyan edge of the model hides the rest).
    private static final float HALF_W = 6.5F;
    private static final float GLASS_TOP = 4.5F;
    private static final float GLASS_BOTTOM = -4.5F;
    /** Distance of the drawing plane in front of the centre of the block, in pixels (the glass of the model is 2.5 px from the wall, this plane 2.65 px: a hair in front of it). */
    private static final float PLANE_Z = -5.35F;
    /** Gap between layers drawn on the same plane, in blocks. */
    private static final float LAYER = 0.004F;
    private static final int CELLS = 10;

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(OxygenRegistry.OXYGEN_SCREEN_BE.get(), context -> new OxygenScreenRenderer());
    }

    @Override
    public void render(OxygenScreenBlockEntity screen, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Level level = screen.getLevel();
        BlockState state = screen.getBlockState();
        if (level == null || !state.is(OxygenRegistry.OXYGEN_SCREEN.get())) {
            return;
        }
        Direction facing = state.getValue(OxygenScreenBlock.FACING);
        AirZones.Alert alert = screen.hasZone() ? screen.alert() : AirZones.Alert.NONE;
        int percent = screen.hasZone() ? screen.percent() : -1;

        int pulseLevel = alert == AirZones.Alert.LOW ? 1 : 2;
        boolean flashing = alert != AirZones.Alert.NONE;
        boolean bright = flashing && SoundSettings.alarmFlashes() && AlarmPulse.bright(pulseLevel, level.getGameTime());

        int ink;
        int cellOn;
        int glass = -1;
        String word;
        if (!screen.hasZone()) {
            ink = GREY;
            cellOn = GREY;
            word = "gscore.oxygen_screen.none";
        } else if (alert == AirZones.Alert.NONE) {
            ink = GREEN;
            cellOn = GREEN;
            word = "gscore.oxygen_screen.ok";
        } else {
            boolean amber = alert == AirZones.Alert.LOW;
            if (bright) {
                glass = amber ? AMBER_BRIGHT_GLASS : RED_BRIGHT_GLASS;
                ink = PALE;
                cellOn = PALE;
            } else {
                glass = amber ? AMBER_DIM_GLASS : RED_DIM_GLASS;
                ink = amber ? AMBER : RED;
                cellOn = ink;
            }
            word = alert == AirZones.Alert.LOW ? "gscore.oxygen_screen.low"
                    : alert == AirZones.Alert.LEAK ? "gscore.oxygen_screen.leak" : "gscore.oxygen_screen.out";
        }

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // after this turn the glass looks toward +Z, x runs to the right of someone who reads it, y up
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        float z = PLANE_Z / 16.0F;
        VertexConsumer flat = buffer.getBuffer(RenderType.entityCutoutNoCull(CELL));

        if (glass != -1) {
            quad(flat, pose, -HALF_W, GLASS_BOTTOM, HALF_W, GLASS_TOP, z, glass);
        }
        // gauge: ten cells along the bottom
        int lit = percent < 0 ? 0 : Math.min(CELLS, (percent * CELLS + 99) / 100);
        float cell = 1.12F;
        float gap = (2 * HALF_W - CELLS * cell) / (CELLS - 1);
        for (int i = 0; i < CELLS; i++) {
            float x0 = -HALF_W + i * (cell + gap);
            int color = i < lit ? cellOn : (glass != -1 && !bright ? 0x3A1A1A : GAUGE_OFF);
            if (alert == AirZones.Alert.NONE && screen.hasZone() && i >= lit) {
                color = GREEN_CELL_OFF;
            }
            quad(flat, pose, x0, -4.2F, x0 + cell, -3.0F, z + LAYER, color);
        }

        Font font = Minecraft.getInstance().font;
        // top row: O2 on the left, the state on the right (shrunk if the two would meet)
        Component label = Component.translatable("gscore.oxygen_screen.label");
        Component stateText = Component.translatable(word);
        float topSize = 0.28F;
        float room = 2 * HALF_W - 1.0F - font.width(label) * topSize;
        if (font.width(stateText) * topSize > room) {
            topSize = room / font.width(stateText);
        }
        text(font, pose, buffer, label, -HALF_W, 3.2F, 0.28F, ink, false, 0.0F, z + 2 * LAYER);
        text(font, pose, buffer, stateText, HALF_W, 3.2F, topSize, ink, true, 0.0F, z + 2 * LAYER);
        // the figure
        String figure = percent < 0 ? "--" : percent + "%";
        text(font, pose, buffer, Component.literal(figure), 0.0F, -0.2F, 0.56F, ink, false, 2 * HALF_W - 1.0F, z + 2 * LAYER);
        pose.popPose();
    }

    /** A flat coloured rectangle on the plane, corners in pixels of the block. */
    private static void quad(VertexConsumer consumer, PoseStack pose, float x0, float y0, float x1, float y1, float z, int rgb) {
        PoseStack.Pose last = pose.last();
        int argb = 0xFF000000 | rgb;
        float a = x0 / 16.0F;
        float b = y0 / 16.0F;
        float c = x1 / 16.0F;
        float d = y1 / 16.0F;
        consumer.addVertex(last, a, b, z).setColor(argb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(last, 0, 0, 1);
        consumer.addVertex(last, c, b, z).setColor(argb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(last, 0, 0, 1);
        consumer.addVertex(last, c, d, z).setColor(argb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(last, 0, 0, 1);
        consumer.addVertex(last, a, d, z).setColor(argb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(last, 0, 0, 1);
    }

    /**
     * Text on the plane. {@code size} is the height in block pixels of one font unit (a letter is 8 units tall); {@code x} is the left
     * edge, or the right edge when {@code rightAligned}, or the centre when {@code fit} is set and {@code x} is 0 (the text is then
     * shrunk to at most {@code fit} pixels wide). {@code y} is the middle of the line.
     */
    private static void text(Font font, PoseStack pose, MultiBufferSource buffer, Component text, float x, float y, float size, int rgb,
            boolean rightAligned, float fit, float z) {
        float width = font.width(text);
        if (fit > 0.0F && width * size > fit) {
            size = fit / width;
        }
        float scale = size / 16.0F;
        float left;
        if (fit > 0.0F) {
            left = -width / 2.0F;
        } else {
            left = rightAligned ? -width : 0.0F;
        }
        pose.pushPose();
        pose.translate(x / 16.0F, y / 16.0F + 4.0F * scale, z);
        pose.scale(scale, -scale, scale);
        font.drawInBatch(text, left, 0.0F, 0xFF000000 | rgb, false, pose.last().pose(), buffer, Font.DisplayMode.NORMAL, 0, FULL);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
