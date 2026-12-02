package fr.galacticscience.gscore.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.menu.MachineMenu;
import fr.galacticscience.gscore.side.SideChannel;
import fr.galacticscience.gscore.side.SideConfig;
import fr.galacticscience.gscore.side.SideMode;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/**
 * Base of the machine screens, option A of the mock-ups, in the grammar of Ad Astra: a graphite panel, a green display hung
 * above it that says the key figures, a blue energy tube. The backgrounds are 256 x 256 files whose top left 176 pixels are the
 * screen; the tubes, the arrow and the lamps are cut out of the free area on the right of the same file. Everything is drawn in
 * screen coordinates (0,0 is the top left of the screen) because the pose is moved there while the widgets are drawn.
 *
 * <p>The "Faces" button opens a panel over the machine that sets, face by face, what goes in and out of the machine.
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

    // The faces button, on the row of the inventory label, and the panel it opens
    private static final int SIDES_BUTTON_X = 126;
    private static final int SIDES_BUTTON_WIDTH = 42;
    private static final int SIDES_BUTTON_HEIGHT = 11;
    private static final int PANEL_X = 6;
    private static final int PANEL_Y = 36;
    private static final int PANEL_WIDTH = 164;
    private static final int PANEL_HEIGHT = 59;
    private static final int FACE_WIDTH = 52;
    private static final int FACE_HEIGHT = 19;
    private static final int FACE_ROW_1 = 54;
    private static final int FACE_ROW_2 = 75;
    /** The faces in the order of the grid: front, right, top over back, left, bottom. */
    private static final int[] FACE_ORDER = {0, 1, 4, 2, 3, 5};

    private static final int[] MODE_FILL = {0xFF3F3A41, 0xFF417191, 0xFFC98B2B, 0xFF4A9A6A};
    private static final int[] MODE_TEXT = {0xFF9D98A2, 0xFFF2F0F4, 0xFF14121A, 0xFF14121A};

    /** Lamp colours, in the order they sit in the file. */
    enum Lamp { GREEN, AMBER, OFF, RED }

    private record Tip(int x, int y, int width, int height, Supplier<List<Component>> lines) {
    }

    private final List<Tip> tips = new ArrayList<>();
    private SideChannel sideChannel;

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
        if (menu.sidesOpen()) {
            drawSides(graphics, mouseX - leftPos, mouseY - topPos);
        } else {
            drawWidgets(graphics, mouseX - leftPos, mouseY - topPos);
        }
        drawSidesButton(graphics);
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

    // ---- the faces panel

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private int sidesButtonY() {
        return inventoryLabelY - 1;
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private List<SideChannel> sideChannels() {
        List<SideChannel> channels = new ArrayList<>();
        for (SideChannel channel : SideChannel.values()) {
            if (menu.sideSpec().has(channel)) {
                channels.add(channel);
            }
        }
        return channels;
    }

    private SideChannel currentChannel() {
        List<SideChannel> channels = sideChannels();
        if (sideChannel == null || !channels.contains(sideChannel)) {
            sideChannel = channels.isEmpty() ? SideChannel.ITEM : channels.get(0);
        }
        return sideChannel;
    }

    private int channelTabWidth() {
        return Math.min(54, (PANEL_WIDTH - 4 - 2 * (sideChannels().size() - 1)) / Math.max(1, sideChannels().size()));
    }

    private int faceX(int slot) {
        return PANEL_X + 4 + (slot % 3) * (FACE_WIDTH + 2);
    }

    private int faceY(int slot) {
        return slot < 3 ? FACE_ROW_1 : FACE_ROW_2;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        if ((button == 0 || button == 1) && inside(x, y, SIDES_BUTTON_X, sidesButtonY(), SIDES_BUTTON_WIDTH, SIDES_BUTTON_HEIGHT)) {
            menu.setSidesOpen(!menu.sidesOpen());
            click();
            return true;
        }
        if (menu.sidesOpen() && (button == 0 || button == 1) && inside(x, y, PANEL_X, PANEL_Y, PANEL_WIDTH, PANEL_HEIGHT)) {
            List<SideChannel> channels = sideChannels();
            for (int i = 0; i < channels.size(); i++) {
                if (inside(x, y, PANEL_X + 2 + i * (channelTabWidth() + 2), PANEL_Y + 3, channelTabWidth(), 11)) {
                    sideChannel = channels.get(i);
                    click();
                    return true;
                }
            }
            for (int slot = 0; slot < FACE_ORDER.length; slot++) {
                if (inside(x, y, faceX(slot), faceY(slot), FACE_WIDTH, FACE_HEIGHT) && minecraft != null && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                            MachineMenu.sideButton(currentChannel(), FACE_ORDER[slot], button == 1));
                    click();
                    return true;
                }
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void drawSidesButton(GuiGraphics graphics) {
        int x = SIDES_BUTTON_X;
        int y = sidesButtonY();
        boolean on = menu.sidesOpen();
        graphics.fill(x, y, x + SIDES_BUTTON_WIDTH, y + SIDES_BUTTON_HEIGHT, on ? TAB_ON : TAB_OFF);
        graphics.fill(x, y, x + SIDES_BUTTON_WIDTH, y + 1, 0x4DFFFFFF);
        graphics.fill(x, y + SIDES_BUTTON_HEIGHT - 1, x + SIDES_BUTTON_WIDTH, y + SIDES_BUTTON_HEIGHT, 0x66000000);
        textCenter(graphics, t(on ? "gscore.menu.sides.back" : "gscore.menu.sides").getString(), x + SIDES_BUTTON_WIDTH / 2, y + 2,
                on ? LITE : DIM, false);
        tip(x, y, SIDES_BUTTON_WIDTH, SIDES_BUTTON_HEIGHT, () -> List.of(t("gscore.menu.sides.tip"), gray("gscore.menu.sides.tip2")));
    }

    private void drawSides(GuiGraphics graphics, int mouseX, int mouseY) {
        text(graphics, title, 9, 5, displayColor(), false);
        text(graphics, t("gscore.menu.sides.title"), 9, 15, displayColor(), false);
        text(graphics, t(menu.sideSpec().rotates() ? "gscore.menu.sides.rotates" : "gscore.menu.sides.fixed"), 9, 25,
                displayColor(), false);
        lamp(graphics, LAMP_X, LAMP_Y, Lamp.GREEN);

        graphics.fill(PANEL_X, PANEL_Y, PANEL_X + PANEL_WIDTH, PANEL_Y + PANEL_HEIGHT, 0xFF111016);
        graphics.fill(PANEL_X + 1, PANEL_Y + 1, PANEL_X + PANEL_WIDTH - 1, PANEL_Y + PANEL_HEIGHT - 1, 0xFF2A272C);

        List<SideChannel> channels = sideChannels();
        int tabWidth = channelTabWidth();
        for (int i = 0; i < channels.size(); i++) {
            SideChannel channel = channels.get(i);
            int x = PANEL_X + 2 + i * (tabWidth + 2);
            int y = PANEL_Y + 3;
            boolean on = channel == currentChannel();
            graphics.fill(x, y, x + tabWidth, y + 11, on ? TAB_ON : TAB_OFF);
            graphics.fill(x, y, x + tabWidth, y + 1, 0x4DFFFFFF);
            textCenter(graphics, t("gscore.menu.sides.channel." + channel.key()).getString(), x + tabWidth / 2, y + 2, on ? LITE : DIM, false);
        }

        boolean rotates = menu.sideSpec().rotates();
        SideChannel channel = currentChannel();
        for (int slot = 0; slot < FACE_ORDER.length; slot++) {
            int face = FACE_ORDER[slot];
            SideMode mode = menu.sides().mode(channel, face);
            int x = faceX(slot);
            int y = faceY(slot);
            graphics.fill(x, y, x + FACE_WIDTH, y + FACE_HEIGHT, MODE_FILL[mode.ordinal()]);
            graphics.fill(x, y, x + FACE_WIDTH, y + 1, 0x4DFFFFFF);
            graphics.fill(x, y + FACE_HEIGHT - 1, x + FACE_WIDTH, y + FACE_HEIGHT, 0x66000000);
            Component faceName = t("gscore.menu.sides.face." + (rotates ? "rel." : "abs.") + face);
            textCenter(graphics, faceName.getString(), x + FACE_WIDTH / 2, y + 2, MODE_TEXT[mode.ordinal()], false);
            textCenter(graphics, t("gscore.menu.sides.mode." + mode.ordinal()).getString(), x + FACE_WIDTH / 2, y + 10,
                    MODE_TEXT[mode.ordinal()], false);
            tip(x, y, FACE_WIDTH, FACE_HEIGHT, () -> List.of(
                    t("gscore.menu.sides.tip.face", faceName, t("gscore.menu.sides.mode.long." + mode.ordinal())),
                    gray("gscore.menu.sides.mode.desc." + mode.ordinal()),
                    gray("gscore.menu.sides.tip.click")));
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
