package fr.galacticscience.gscore.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.menu.MachineMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/**
 * Base of the machine screens, option C of the mock-ups: light steel, orange header of the Meridian hull, dark inset display.
 * The backgrounds are 256 x 256 files whose top left 176 pixels are the screen; the tubes, the arrow and the lamps are cut
 * out of the free area on the right of the same file. Everything is drawn in screen coordinates (0,0 is the top left of the
 * screen) because the pose is moved there while the widgets are drawn.
 */
abstract class MachineScreen<T extends MachineMenu> extends AbstractContainerScreen<T> {
    static final int WIDTH = 176;

    // Colours of the light theme
    static final int LCD = 0xFF4AF09A;
    static final int LCD_CYAN = 0xFF5AEBF5;
    static final int LITE = 0xFF26232A;
    static final int DIM = 0xFF4D4A55;
    static final int ACCENT = 0xFF9A3F08;
    static final int ON_FILL = 0xFFFFFFFF;
    static final int GOLD = 0xFFE9B640;
    static final int GOLD_LIGHT = 0xFFFFE79A;

    // Sprites in the free area of the background file
    static final int TUBE_BLUE = 180;
    static final int TUBE_CYAN = 199;
    static final int TUBE_WIDTH = 16;
    static final int TUBE_HEIGHT = 56;
    static final int ARROW_U = 180;
    static final int ARROW_V = 60;
    static final int ARROW_WIDTH = 22;
    static final int ARROW_HEIGHT = 15;
    static final int LAMP_V = 80;

    /** Lamp colours, in the order they sit in the file. */
    enum Lamp { GREEN, AMBER, OFF, RED }

    private record Tip(int x, int y, int width, int height, Supplier<List<Component>> lines) {
    }

    private final List<Tip> tips = new ArrayList<>();

    protected MachineScreen(T menu, Inventory inventory, Component title, int height) {
        super(menu, inventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = height;
        this.inventoryLabelY = height - 94;
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "textures/gui/container/" + name + ".png");
    }

    /** The background file of the screen as it is now. */
    protected abstract ResourceLocation background();

    /** Draws the widgets of the screen over its background. Mouse position is in screen coordinates. */
    protected abstract void drawWidgets(GuiGraphics graphics, int mouseX, int mouseY);

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        tips.clear();
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0);
        graphics.blit(background(), 0, 0, 0, 0, WIDTH, imageHeight, 256, 256);
        drawWidgets(graphics, mouseX - leftPos, mouseY - topPos);
        graphics.pose().popPose();
    }

    /** The title in the orange header and the inventory label, in the colours of the theme. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 4, ON_FILL, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, DIM, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    /** Item tooltips as usual; over a widget with a tooltip, its lines. */
    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (!menu.getCarried().isEmpty() || hoveredSlot != null && hoveredSlot.hasItem()) {
            return;
        }
        int x = mouseX - leftPos;
        int y = mouseY - topPos;
        for (int i = tips.size() - 1; i >= 0; i--) {
            Tip tip = tips.get(i);
            if (x >= tip.x && x < tip.x + tip.width && y >= tip.y && y < tip.y + tip.height) {
                graphics.renderComponentTooltip(font, tip.lines.get(), mouseX, mouseY);
                return;
            }
        }
    }

    // ---- widgets, all in screen coordinates

    /** Registers a tooltip zone. Called while the widgets are drawn, once per frame. */
    protected void tip(int x, int y, int width, int height, Supplier<List<Component>> lines) {
        tips.add(new Tip(x, y, width, height, lines));
    }

    protected static Component t(String key, Object... args) {
        return Component.translatable(key, args);
    }

    protected static Component gray(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.GRAY);
    }

    protected void text(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, false);
    }

    protected void text(GuiGraphics graphics, String text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, false);
    }

    protected void textRight(GuiGraphics graphics, String text, int right, int y, int color) {
        graphics.drawString(font, text, right - font.width(text), y, color, false);
    }

    protected void textCenter(GuiGraphics graphics, String text, int centerX, int y, int color) {
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    /** A line cut to {@code width} pixels. */
    protected void textFit(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        FormattedCharSequence line = MenuText.fit(font, text, width);
        graphics.drawString(font, line, x, y, color, false);
    }

    /** A tube filled from the bottom with the sprite at {@code spriteU}, {@code fraction} from 0 to 1. */
    protected void tube(GuiGraphics graphics, int x, int y, int spriteU, double fraction) {
        int fill = (int) Math.round(TUBE_HEIGHT * Math.max(0, Math.min(1, fraction)));
        if (fill > 0) {
            graphics.blit(background(), x, y + TUBE_HEIGHT - fill, spriteU, TUBE_HEIGHT - fill, TUBE_WIDTH, fill, 256, 256);
        }
    }

    /** A horizontal bar of the dark rail, filled from the left. */
    protected void bar(GuiGraphics graphics, int x, int y, int width, int height, double fraction, int color, int light) {
        int fill = (int) Math.round((width - 2) * Math.max(0, Math.min(1, fraction)));
        if (fill > 0) {
            graphics.fill(x + 1, y + 1, x + 1 + fill, y + height - 1, color);
            graphics.fill(x + 1, y + 1, x + 1 + fill, y + 2, light);
        }
    }

    protected void lamp(GuiGraphics graphics, int x, int y, Lamp lamp) {
        graphics.blit(background(), x, y, 180 + 10 * lamp.ordinal(), LAMP_V, 8, 8, 256, 256);
    }
}
