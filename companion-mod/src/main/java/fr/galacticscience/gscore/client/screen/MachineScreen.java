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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/**
 * Base of the machine screens, option A of the mock-ups, in the grammar of Ad Astra: a graphite panel, a green display hung
 * above it that says the key figures, a blue energy tube. The backgrounds are 256 x 256 files whose top left 176 pixels are the
 * screen; the tubes, the arrow and the lamps are cut out of the free area on the right of the same file. Everything is drawn in
 * screen coordinates (0,0 is the top left of the screen) because the pose is moved there while the widgets are drawn.
 *
 * <p>A tab on the left edge opens the faces window ({@link SideWindow}), laid out like the side configuration of Mekanism, that sets
 * face by face what goes in and out of the machine. It is drawn over the screen, so the widgets of the screen stay where they are.
 */
abstract class MachineScreen<T extends MachineMenu> extends AbstractContainerScreen<T> {
    static final int WIDTH = 176;

    // Colours of the graphite theme
    static final int LCD = 0xFF4AF09A;
    static final int LCD_CYAN = 0xFF5AEBF5;
    static final int LITE = 0xFFD8D4DC;
    static final int DIM = 0xFF9D98A2;
    static final int ACCENT = 0xFF8BF5F5;
    static final int ON_FILL = 0xFF14121A;
    static final int GOLD = 0xFFE9B640;
    static final int GOLD_LIGHT = 0xFFFFE79A;
    static final int TAB_ON = 0xFF417191;
    static final int TAB_OFF = 0xFF3F3A41;

    // Sprites in the free area of the background file
    static final int TUBE_BLUE = 180;
    static final int TUBE_CYAN = 196;
    static final int TUBE_WIDTH = 13;
    static final int TUBE_HEIGHT = 46;
    static final int ARROW_U = 180;
    static final int ARROW_V = 50;
    static final int ARROW_WIDTH = 22;
    static final int ARROW_HEIGHT = 15;
    static final int LAMP_V = 70;

    /** Where the status lamp sits, inside the display. */
    static final int LAMP_X = 158;
    static final int LAMP_Y = 24;

    /** Lamp colours, in the order they sit in the file. */
    enum Lamp { GREEN, AMBER, OFF, RED }

    private record Tip(int x, int y, int width, int height, Supplier<List<Component>> lines) {
    }

    private final List<Tip> tips = new ArrayList<>();
    private final SideWindow sideWindow;

    protected MachineScreen(T menu, Inventory inventory, Component title, int height) {
        super(menu, inventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = height;
        this.inventoryLabelY = height - 94;
        this.sideWindow = new SideWindow(menu);
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "textures/gui/container/" + name + ".png");
    }

    /** The background file of the screen as it is now. */
    protected abstract ResourceLocation background();

    /** Draws the widgets of the screen over its background. Mouse position is in screen coordinates. */
    protected abstract void drawWidgets(GuiGraphics graphics, int mouseX, int mouseY);

    /** The colour of the three lines of the display: green, cyan for the Genesis Core. */
    protected int displayColor() {
        return LCD;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        tips.clear();
        menu.refreshSides();
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0);
        graphics.blit(background(), 0, 0, 0, 0, WIDTH, imageHeight, 256, 256);
        drawWidgets(graphics, mouseX - leftPos, mouseY - topPos);
        sideWindow.drawOpenTab(graphics);
        tip(SideWindow.OPEN_TAB_X, SideWindow.OPEN_TAB_Y, SideWindow.TAB_WIDTH, SideWindow.TAB_HEIGHT,
                () -> List.of(t("gscore.menu.sides.tip"), gray("gscore.menu.sides.tip2"),
                        gray(menu.sideSpec().rotates() ? "gscore.menu.sides.rotates" : "gscore.menu.sides.fixed")));
        graphics.pose().popPose();
    }

    /** The inventory label, on the graphite. The title is on the display, drawn by the screens. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, DIM, true);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (sideWindow.isOpen()) {
            sideWindow.render(graphics, font, leftPos, topPos, windowTop(), mouseX, mouseY);
        }
    }

    /** Where the faces window starts, in screen coordinates. A screen with tabs of its own moves it under them. */
    protected int windowTop() {
        return SideWindow.DEFAULT_TOP;
    }

    /** True when the point (in screen coordinates) is on the faces window or its tabs, which sit over the rest of the screen. */
    protected final boolean windowCovers(double x, double y) {
        return sideWindow.covers(x, y, windowTop());
    }

    /** Nothing under the faces window can be pointed at: no highlight, no tooltip, no click on a slot. */
    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        return !windowCovers(mouseX - leftPos, mouseY - topPos) && super.isHovering(x, y, width, height, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 && sideWindow.isOpen()) {
            sideWindow.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Item tooltips as usual; over a widget with a tooltip, its lines. */
    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (windowCovers(mouseX - leftPos, mouseY - topPos)) {
            return;
        }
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

    // ---- the faces window

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        // The tabs of the open window lie over the opening tab: they come first.
        if (sideWindow.isOpen() && sideWindow.mouseClicked(x, y, button, windowTop())) {
            return true;
        }
        if (button == 0 && sideWindow.onOpenTab(x, y)) {
            sideWindow.toggle();
            SideWindow.click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    // ---- widgets, all in screen coordinates

    /** Registers a tooltip zone. Called while the widgets are drawn, once per frame. */
    protected void tip(int x, int y, int width, int height, Supplier<List<Component>> lines) {
        tips.add(new Tip(x, y, width, height, lines));
    }

    protected static MutableComponent t(String key, Object... args) {
        return Component.translatable(key, args);
    }

    protected static MutableComponent gray(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.GRAY);
    }

    /**
     * Text on the graphite: the light colours get a soft shadow like the mock-ups, the display colours none, and the display is
     * drawn without any.
     */
    protected void text(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, shadowed(color));
    }

    protected void text(GuiGraphics graphics, Component text, int x, int y, int color, boolean shadow) {
        graphics.drawString(font, text, x, y, color, shadow);
    }

    protected void text(GuiGraphics graphics, String text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, shadowed(color));
    }

    protected void textRight(GuiGraphics graphics, String text, int right, int y, int color) {
        graphics.drawString(font, text, right - font.width(text), y, color, shadowed(color));
    }

    protected void textCenter(GuiGraphics graphics, String text, int centerX, int y, int color) {
        textCenter(graphics, text, centerX, y, color, shadowed(color));
    }

    protected void textCenter(GuiGraphics graphics, String text, int centerX, int y, int color, boolean shadow) {
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, color, shadow);
    }

    private static boolean shadowed(int color) {
        return color == LITE || color == DIM || color == ACCENT;
    }

    /** A line cut to {@code width} pixels. */
    protected void textFit(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        FormattedCharSequence line = MenuText.fit(font, text, width);
        graphics.drawString(font, line, x, y, color, shadowed(color));
    }

    /** One of the three lines of the display (0, 1 or 2), cut to its width. */
    protected void display(GuiGraphics graphics, int line, Component text) {
        FormattedCharSequence cut = MenuText.fit(font, text, 142);
        graphics.drawString(font, cut, 9, 5 + line * 10, displayColor(), false);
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
