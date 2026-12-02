package fr.galacticscience.gscore.client.screen;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.menu.MachineMenu;
import fr.galacticscience.gscore.side.SideChannel;
import fr.galacticscience.gscore.side.SideConfig;
import fr.galacticscience.gscore.side.SideMode;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/**
 * The faces window of the machine screens, laid out like the side configuration of Mekanism: a tab on the left edge of the
 * screen opens a window with the block drawn as a cross (top over front, left and right, bottom and back), one coloured
 * square per face, a tab per kind of thing on its left, an automatic ejection switch and a clear button on its right.
 *
 * <p>Left click moves a face to the next mode, right click to the previous one, shift click puts it to zero (closed). The
 * colours are those of Mekanism: grey closed, red input, blue output, purple both. The sizes and the places of the squares,
 * buttons and tabs follow it too, and the icons are Mekanism's own textures (MIT, see docs/credits-interface.md). Everything here is in screen coordinates (0,0 is the top left of the
 * machine screen).
 */
final class SideWindow {
    // The window, in the order Mekanism lays it out: 156 wide, centred, with the cross of the squares inside.
    static final int WIDTH = 156;
    static final int HEIGHT = 140;
    static final int LEFT = (MachineScreen.WIDTH - WIDTH) / 2;
    /** Where the window starts when nothing is in its way. */
    static final int DEFAULT_TOP = 15;

    private static final int SQUARE = 22;
    /** The faces in the order of the machine (front, right, back, left, top, bottom), their place in the window. */
    private static final int[][] FACE_AT = {{67, 69}, {90, 69}, {44, 92}, {44, 69}, {67, 46}, {67, 92}};

    private static final int INNER_X = 38;
    private static final int INNER_Y = 25;
    private static final int INNER_WIDTH = 80;
    private static final int INNER_HEIGHT = 12;
    private static final int BUTTON = 14;
    private static final int EJECT_X = 136;
    private static final int EJECT_Y = 6;
    private static final int CLEAR_X = 136;
    private static final int CLEAR_Y = 95;
    private static final int CLOSE_X = 3;
    private static final int CLOSE_Y = 3;
    private static final int CLOSE_SIZE = 12;

    // The tab that opens the window sits on the left edge of the screen; the tabs of the kinds sit on the left of the window.
    static final int TAB_WIDTH = 26;
    static final int TAB_HEIGHT = 18;
    static final int OPEN_TAB_X = -TAB_WIDTH;
    /** Under the display hung above the screen (inset by 4 pixels), against the graphite panel that starts at y = 32. */
    static final int OPEN_TAB_Y = 36;
    private static final int TYPE_TAB_FIRST = 14;
    private static final int TYPE_TAB_PITCH = 28;

    private static final int BODY = 0xFF2A272C;
    private static final int FRAME = 0xFF111016;
    private static final int SHINE = 0x4DFFFFFF;
    private static final int SHADE = 0x66000000;
    private static final int LCD_BACK = 0xFF0E1612;
    /** The icons are dark on light, as in Mekanism, so the tabs and buttons that carry them are light. */
    private static final int TAB_ON = 0xFF9CC4DC;
    private static final int TAB_OFF = 0xFFA7A3AD;
    private static final int BUTTON_BG = 0xFFB4B0BA;
    private static final int BUTTON_ON = 0xFF8FD3A4;

    /** Mekanism's colours: closed grey, input red, output blue, both purple. */
    private static final int[] MODE_COLOR = {0xFFCFCFCF, 0xFFC9071F, 0xFF366BD0, 0xFFA460D9};
    private static final int[] CHANNEL_COLOR = {0xFFE3B06A, 0xFF8DB5D6, 0xFF8FD3A4};

    private final MachineMenu menu;
    private SideChannel channel;

    SideWindow(MachineMenu menu) {
        this.menu = menu;
    }

    private static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "textures/gui/side/" + name + ".png");
    }

    boolean isOpen() {
        return menu.sidesOpen();
    }

    void toggle() {
        menu.setSidesOpen(!menu.sidesOpen());
    }

    void close() {
        menu.setSidesOpen(false);
    }

    private List<SideChannel> channels() {
        List<SideChannel> channels = new ArrayList<>();
        for (SideChannel each : SideChannel.values()) {
            if (menu.sideSpec().has(each)) {
                channels.add(each);
            }
        }
        return channels;
    }

    private SideChannel channel() {
        List<SideChannel> channels = channels();
        if (channel == null || !channels.contains(channel)) {
            channel = channels.isEmpty() ? SideChannel.ITEM : channels.get(0);
        }
        return channel;
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private int typeTabY(int top, int index) {
        return top + TYPE_TAB_FIRST + index * TYPE_TAB_PITCH;
    }

    /** True when the point is on the window or on one of its tabs: nothing under it can be reached. */
    boolean covers(double x, double y, int top) {
        if (!isOpen()) {
            return false;
        }
        if (inside(x, y, LEFT, top, WIDTH, HEIGHT)) {
            return true;
        }
        for (int i = 0; i < channels().size(); i++) {
            if (inside(x, y, LEFT - TAB_WIDTH, typeTabY(top, i), TAB_WIDTH, TAB_HEIGHT)) {
                return true;
            }
        }
        return false;
    }

    boolean onOpenTab(double x, double y) {
        return inside(x, y, OPEN_TAB_X, OPEN_TAB_Y, TAB_WIDTH, TAB_HEIGHT);
    }

    private static void bevel(GuiGraphics graphics, int x, int y, int width, int height, int fill) {
        graphics.fill(x, y, x + width, y + height, fill);
        graphics.fill(x, y, x + width, y + 1, SHINE);
        graphics.fill(x, y, x + 1, y + height, SHINE);
        graphics.fill(x, y + height - 1, x + width, y + height, SHADE);
        graphics.fill(x + width - 1, y, x + width, y + height, SHADE);
    }

    /** A texture of {@code size} pixels square, drawn as it is (the icons are Mekanism's, in their own colours). */
    private static void icon(GuiGraphics graphics, String name, int x, int y, int size) {
        RenderSystem.enableBlend();
        graphics.blit(icon(name), x, y, 0, 0, size, size, size, size);
    }

    /** The tab that opens the window, on the left edge of the screen. Drawn with the background. */
    void drawOpenTab(GuiGraphics graphics) {
        boolean on = isOpen();
        graphics.fill(OPEN_TAB_X - 1, OPEN_TAB_Y - 1, 0, OPEN_TAB_Y + TAB_HEIGHT + 1, FRAME);
        bevel(graphics, OPEN_TAB_X, OPEN_TAB_Y, TAB_WIDTH, TAB_HEIGHT, on ? TAB_ON : TAB_OFF);
        icon(graphics, "faces", OPEN_TAB_X + 4, OPEN_TAB_Y, 18);
    }

    /** Draws the window over everything, with its tooltip. {@code top} is where it starts. */
    void render(GuiGraphics graphics, Font font, int left, int topScreen, int top, int mouseX, int mouseY) {
        int mx = mouseX - left;
        int my = mouseY - topScreen;
        SideChannel channel = channel();
        SideConfig sides = menu.sides();
        boolean rotates = menu.sideSpec().rotates();
        List<SideChannel> channels = channels();
        List<Component> tooltip = null;

        graphics.pose().pushPose();
        // Over the items of the slots (flat items sit at z 250, their counts at 300), under the tooltips (400).
        graphics.pose().translate(left, topScreen, 350);

        // The tabs of the kinds, on the left of the window.
        for (int i = 0; i < channels.size(); i++) {
            SideChannel each = channels.get(i);
            int x = LEFT - TAB_WIDTH;
            int y = typeTabY(top, i);
            boolean on = each == channel;
            graphics.fill(x - 1, y - 1, LEFT + 1, y + TAB_HEIGHT + 1, FRAME);
            bevel(graphics, x, y, TAB_WIDTH, TAB_HEIGHT, on ? CHANNEL_COLOR[each.ordinal()] : TAB_OFF);
            icon(graphics, each.key(), x + 4, y, 18);
            if (inside(mx, my, x, y, TAB_WIDTH, TAB_HEIGHT)) {
                tooltip = List.of(MachineScreen.t("gscore.menu.sides.channel." + each.key()),
                        MachineScreen.gray("gscore.menu.sides.channel.tip"));
            }
        }

        // The window.
        graphics.fill(LEFT - 1, top - 1, LEFT + WIDTH + 1, top + HEIGHT + 1, FRAME);
        bevel(graphics, LEFT, top, WIDTH, HEIGHT, BODY);

        // The close button on the left, the title between it and the ejection switch.
        boolean overClose = inside(mx, my, LEFT + CLOSE_X, top + CLOSE_Y, CLOSE_SIZE, CLOSE_SIZE);
        bevel(graphics, LEFT + CLOSE_X, top + CLOSE_Y, CLOSE_SIZE, CLOSE_SIZE, overClose ? 0xFFD08A8A : BUTTON_BG);
        icon(graphics, "close", LEFT + CLOSE_X, top + CLOSE_Y, 12);
        Component title = MachineScreen.t("gscore.menu.sides.window", MachineScreen.t("gscore.menu.sides.channel." + channel.key()));
        graphics.drawString(font, MenuText.fit(font, title, 112), LEFT + 16 + (112 - Math.min(112, font.width(title))) / 2, top + 6,
                MachineScreen.LITE, true);

        // The inner screen: whether the machine pushes by itself.
        graphics.fill(LEFT + INNER_X - 1, top + INNER_Y - 1, LEFT + INNER_X + INNER_WIDTH + 1, top + INNER_Y + INNER_HEIGHT + 1, FRAME);
        graphics.fill(LEFT + INNER_X, top + INNER_Y, LEFT + INNER_X + INNER_WIDTH, top + INNER_Y + INNER_HEIGHT, LCD_BACK);
        boolean canEject = menu.sideSpec().canEject(channel);
        Component state = canEject
                ? MachineScreen.t(sides.autoEject(channel) ? "gscore.menu.sides.eject.on" : "gscore.menu.sides.eject.off")
                : MachineScreen.t("gscore.menu.sides.eject.none");
        graphics.drawString(font, MenuText.fit(font, state, INNER_WIDTH - 6), LEFT + INNER_X + 3, top + INNER_Y + 2,
                canEject && !sides.autoEject(channel) ? MachineScreen.DIM : MachineScreen.LCD, false);

        // The buttons on the right: ejection (only when the machine can push) and clear.
        if (canEject) {
            boolean on = sides.autoEject(channel);
            bevel(graphics, LEFT + EJECT_X, top + EJECT_Y, BUTTON, BUTTON, on ? BUTTON_ON : BUTTON_BG);
            icon(graphics, "eject", LEFT + EJECT_X, top + EJECT_Y, 14);
            if (inside(mx, my, LEFT + EJECT_X, top + EJECT_Y, BUTTON, BUTTON)) {
                tooltip = List.of(MachineScreen.t("gscore.menu.sides.eject.tip"),
                        MachineScreen.t(on ? "gscore.menu.sides.eject.state.on" : "gscore.menu.sides.eject.state.off")
                                .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED),
                        MachineScreen.gray("gscore.menu.sides.eject.tip2"), MachineScreen.gray("gscore.menu.sides.eject.tip3"));
            }
        }
        bevel(graphics, LEFT + CLEAR_X, top + CLEAR_Y, BUTTON, BUTTON, BUTTON_BG);
        icon(graphics, "clear", LEFT + CLEAR_X, top + CLEAR_Y, 14);
        if (inside(mx, my, LEFT + CLEAR_X, top + CLEAR_Y, BUTTON, BUTTON)) {
            tooltip = List.of(MachineScreen.t("gscore.menu.sides.clear"), MachineScreen.gray("gscore.menu.sides.clear.tip"),
                    MachineScreen.gray("gscore.menu.sides.clear.tip2"));
        }

        // The cross of the faces.
        for (int face = 0; face < SideConfig.FACES; face++) {
            SideMode mode = sides.mode(channel, face);
            int x = LEFT + FACE_AT[face][0];
            int y = top + FACE_AT[face][1];
            graphics.fill(x, y, x + SQUARE, y + SQUARE, FRAME);
            bevel(graphics, x + 1, y + 1, SQUARE - 2, SQUARE - 2, MODE_COLOR[mode.ordinal()]);
            if (inside(mx, my, x, y, SQUARE, SQUARE)) {
                graphics.fill(x + 2, y + 2, x + SQUARE - 2, y + 3, 0xCCFFFFFF);
                graphics.fill(x + 2, y + SQUARE - 3, x + SQUARE - 2, y + SQUARE - 2, 0xCCFFFFFF);
                graphics.fill(x + 2, y + 3, x + 3, y + SQUARE - 3, 0xCCFFFFFF);
                graphics.fill(x + SQUARE - 3, y + 3, x + SQUARE - 2, y + SQUARE - 3, 0xCCFFFFFF);
                Component faceName = MachineScreen.t("gscore.menu.sides.face." + (rotates ? "rel." : "abs.") + face);
                tooltip = List.of(faceName,
                        MachineScreen.t("gscore.menu.sides.mode.long." + mode.ordinal()).withColor(MODE_COLOR[mode.ordinal()] & 0xFFFFFF),
                        MachineScreen.gray("gscore.menu.sides.mode.desc." + mode.ordinal()),
                        MachineScreen.gray("gscore.menu.sides.tip.click"), MachineScreen.gray("gscore.menu.sides.tip.shift"));
            }
        }

        // The legend: only the modes this machine offers for this kind.
        int entry = 0;
        for (SideMode mode : SideMode.values()) {
            if (!menu.sideSpec().allows(channel, mode)) {
                continue;
            }
            int x = LEFT + 8 + (entry % 2) * 74;
            int y = top + 119 + (entry / 2) * 10;
            graphics.fill(x, y, x + 7, y + 7, FRAME);
            graphics.fill(x + 1, y + 1, x + 6, y + 6, MODE_COLOR[mode.ordinal()]);
            graphics.drawString(font, MenuText.fit(font, MachineScreen.t("gscore.menu.sides.mode." + mode.ordinal()), 56), x + 10, y,
                    MachineScreen.DIM, true);
            entry++;
        }

        graphics.pose().popPose();
        if (tooltip != null) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (Component line : tooltip) {
                lines.addAll(font.split(line, 170));
            }
            graphics.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    /** A click in screen coordinates while the window is open. Returns true when it was taken (it never goes below the window). */
    boolean mouseClicked(double x, double y, int button, int top) {
        if (!isOpen() || button != 0 && button != 1) {
            return isOpen() && covers(x, y, top);
        }
        SideChannel channel = channel();
        List<SideChannel> channels = channels();
        for (int i = 0; i < channels.size(); i++) {
            if (inside(x, y, LEFT - TAB_WIDTH, typeTabY(top, i), TAB_WIDTH, TAB_HEIGHT)) {
                this.channel = channels.get(i);
                click();
                return true;
            }
        }
        if (!inside(x, y, LEFT, top, WIDTH, HEIGHT)) {
            return false;
        }
        if (inside(x, y, LEFT + CLOSE_X, top + CLOSE_Y, CLOSE_SIZE, CLOSE_SIZE)) {
            close();
            click();
            return true;
        }
        if (menu.sideSpec().canEject(channel) && inside(x, y, LEFT + EJECT_X, top + EJECT_Y, BUTTON, BUTTON)) {
            send(MachineMenu.sideEjectButton(channel));
            return true;
        }
        if (inside(x, y, LEFT + CLEAR_X, top + CLEAR_Y, BUTTON, BUTTON)) {
            send(MachineMenu.sideClearButton(channel, Screen.hasShiftDown()));
            return true;
        }
        for (int face = 0; face < SideConfig.FACES; face++) {
            if (inside(x, y, LEFT + FACE_AT[face][0], top + FACE_AT[face][1], SQUARE, SQUARE)) {
                send(Screen.hasShiftDown() ? MachineMenu.sideResetButton(channel, face)
                        : MachineMenu.sideButton(channel, face, button == 1));
                return true;
            }
        }
        return true;
    }

    private void send(int id) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
        click();
    }

    static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
