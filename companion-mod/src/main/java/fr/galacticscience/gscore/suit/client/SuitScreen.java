package fr.galacticscience.gscore.suit.client;

import java.util.List;
import java.util.Locale;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.client.hud.SuitReader;
import fr.galacticscience.gscore.suit.SpaceSuitCompat;
import fr.galacticscience.gscore.suit.SuitMenu;
import fr.galacticscience.gscore.suit.SuitTankItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The space equipment page, in the graphite style of the gscore machine screens: a green display on top that says the state of
 * the suit, the four pieces of the suit on the left, the player in the middle, the two oxygen tanks and the reserve of the suit
 * on the right. The background is a 256 x 256 file whose top left 176 x 208 pixels are the screen (the lamps are cut out of the
 * free area on the right, like the machine screens).
 */
public class SuitScreen extends AbstractContainerScreen<SuitMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "textures/gui/container/space_equipment.png");

    private static final int LCD = 0xFF4AF09A;
    private static final int LITE = 0xFFD8D4DC;
    private static final int DIM = 0xFF9D98A2;
    private static final int RAIL = 0xFF0E1118;
    private static final int RAIL_FILL = 0xFF1C1A20;
    private static final int OXYGEN = 0xFF3C96BE;
    private static final int OXYGEN_LIGHT = 0xFF8BF5F5;
    private static final int OXYGEN_LOW = 0xFFE9B640;
    private static final int OXYGEN_OUT = 0xFFE24638;

    /** Lamp sprites in the free area of the background, in the order of the machine screens. */
    private static final int LAMP_U = 180;
    private static final int LAMP_V = 70;
    private static final int GREEN = 0;
    private static final int AMBER = 1;
    private static final int OFF = 2;
    private static final int RED = 3;

    private static final int TANK_BAR_X = 124;
    private static final int TANK_BAR_WIDTH = 44;
    private static final int RESERVE_X = 102;
    private static final int RESERVE_Y = 99;
    private static final int RESERVE_WIDTH = 66;

    public SuitScreen(SuitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = SuitMenu.HEIGHT;
        this.inventoryLabelY = SuitMenu.HEIGHT - 94;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new FlatButton(leftPos + 128, topPos + 113, 40, 11, Component.translatable("gscore.menu.suit.back"),
                button -> backToInventory()));
    }

    /** Closes the page and opens the inventory screen the player came from. */
    private void backToInventory() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player != null) {
            player.closeContainer();
            minecraft.setScreen(new InventoryScreen(player));
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        SuitReader.Suit suit = SuitReader.read(player);
        int pieces = SpaceSuitCompat.pieces(player);

        // The display: name, pieces worn, state of the air.
        display(graphics, 0, Component.translatable("gscore.menu.suit.title"));
        display(graphics, 1, Component.translatable("gscore.menu.suit.pieces", pieces));
        Component state;
        int lamp;
        if (suit == null) {
            state = Component.translatable(pieces == 0 ? "gscore.menu.suit.none" : "gscore.menu.suit.incomplete");
            lamp = pieces == 0 ? OFF : AMBER;
        } else if (suit.level() <= 0.0F && suit.suitUnits() + suit.tankUnits() <= 0) {
            state = Component.translatable("gscore.menu.suit.out");
            lamp = RED;
        } else {
            state = Component.translatable("gscore.menu.suit.air", number(suit.suitUnits() + suit.tankUnits()), duration(suit.seconds()));
            lamp = suit.level() <= 0.25F ? AMBER : GREEN;
        }
        display(graphics, 2, state);
        graphics.blit(BACKGROUND, leftPos + 158, topPos + 24, LAMP_U + 10 * lamp, LAMP_V, 8, 8, 256, 256);

        // The player, in the box between the pieces and the tanks.
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, leftPos + 33, topPos + 42, leftPos + 91, topPos + 114, 32,
                0.0625F, mouseX, mouseY, player);

        graphics.drawString(font, Component.translatable("gscore.menu.suit.tanks"), leftPos + 102, topPos + 39, DIM, true);
        for (int i = 0; i < 2; i++) {
            ItemStack stack = tankStack(i);
            int y = topPos + SuitMenu.TANK_Y + i * SuitMenu.TANK_STEP + 3;
            if (stack.getItem() instanceof SuitTankItem) {
                int units = SuitTankItem.content(stack);
                int capacity = SuitTankItem.capacityOf(stack);
                gauge(graphics, leftPos + TANK_BAR_X, y, TANK_BAR_WIDTH, (double) units / Math.max(1, capacity), units + "/" + capacity);
            } else {
                gauge(graphics, leftPos + TANK_BAR_X, y, TANK_BAR_WIDTH, 0.0, null);
            }
        }

        graphics.drawString(font, Component.translatable("gscore.menu.suit.reserve"), leftPos + RESERVE_X, topPos + 89, DIM, true);
        if (suit != null && suit.suitCapacity() > 0) {
            gauge(graphics, leftPos + RESERVE_X, topPos + RESERVE_Y, RESERVE_WIDTH, suit.suitLevel(), suit.suitUnits() + "/" + suit.suitCapacity());
        } else {
            gauge(graphics, leftPos + RESERVE_X, topPos + RESERVE_Y, RESERVE_WIDTH, 0.0, null);
        }
    }

    private ItemStack tankStack(int index) {
        return menu.getSlot(SuitMenu.TANK_FIRST + index).getItem();
    }

    /** One of the three lines of the display, cut to its width. */
    private void display(GuiGraphics graphics, int line, Component text) {
        graphics.drawString(font, fit(text, 142), leftPos + 9, topPos + 5 + line * 10, LCD, false);
    }

    private FormattedCharSequence fit(Component text, int width) {
        if (font.width(text) <= width) {
            return text.getVisualOrderText();
        }
        FormattedText cut = font.substrByWidth(text, width - font.width("..."));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("...")));
    }

    /** A horizontal gauge on a dark rail, filled from the left, with its figures over it. */
    private void gauge(GuiGraphics graphics, int x, int y, int width, double fraction, String figures) {
        graphics.fill(x, y, x + width, y + 10, RAIL);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 9, RAIL_FILL);
        int fill = (int) Math.round((width - 2) * Mth.clamp(fraction, 0.0, 1.0));
        if (fill > 0) {
            int color = fraction <= 0.1 ? OXYGEN_OUT : fraction <= 0.25 ? OXYGEN_LOW : OXYGEN;
            graphics.fill(x + 1, y + 1, x + 1 + fill, y + 9, color);
            graphics.fill(x + 1, y + 1, x + 1 + fill, y + 2, OXYGEN_LIGHT);
        }
        if (figures != null) {
            graphics.drawString(font, figures, x + (width - font.width(figures)) / 2, y + 1, 0xFFFFFFFF, true);
        }
    }

    /** The inventory label only: the title is on the display. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, DIM, true);
    }

    // ------------------------------------------------------------------ tooltips

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        Slot slot = hoveredSlot;
        if (slot != null && !slot.hasItem() && slot.index < SuitMenu.INVENTORY_FIRST) {
            boolean tank = slot.index >= SuitMenu.TANK_FIRST;
            graphics.renderComponentTooltip(font, List.of(
                    Component.translatable(tank ? "gscore.menu.suit.tip.tank" : "gscore.menu.suit.tip.piece"),
                    gray(tank ? "gscore.menu.suit.tip.tank2" : "gscore.menu.suit.tip.piece2")), mouseX, mouseY);
            return;
        }
        if (slot != null) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        SuitReader.Suit suit = player == null ? null : SuitReader.read(player);
        int x = mouseX - leftPos;
        int y = mouseY - topPos;
        if (suit != null && x >= RESERVE_X && x < RESERVE_X + RESERVE_WIDTH && y >= RESERVE_Y && y < RESERVE_Y + 10) {
            graphics.renderComponentTooltip(font, List.of(Component.translatable("gscore.menu.suit.tip.reserve"),
                    gray("gscore.menu.suit.tip.units", number(suit.suitUnits()), number(suit.suitCapacity())),
                    gray("gscore.menu.suit.tip.reserve2")), mouseX, mouseY);
        }
    }

    private static MutableComponent gray(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.GRAY);
    }

    // ------------------------------------------------------------------ numbers

    private static boolean french() {
        return Minecraft.getInstance().options.languageCode.toLowerCase(Locale.ROOT).startsWith("fr");
    }

    /** 1234 gives "1 234" in French and "1,234" otherwise. A plain space: the game font has no thin one. */
    private static String number(int value) {
        String digits = Integer.toString(Math.abs(value));
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) {
                out.append(french() ? ' ' : ',');
            }
            out.append(digits.charAt(i));
        }
        return (value < 0 ? "-" : "") + out;
    }

    private static Component duration(int seconds) {
        return seconds >= 60 ? Component.translatable("gscore.menu.suit.minutes", seconds / 60, seconds % 60)
                : Component.translatable("gscore.menu.suit.seconds", seconds);
    }

    /** A flat graphite button, like the ones of the machine screens. */
    private static final class FlatButton extends Button {
        FlatButton(int x, int y, int width, int height, Component message, OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(getX(), getY(), getX() + width, getY() + height, 0xFF0E1118);
            graphics.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, isHoveredOrFocused() ? 0xFF4D4A4E : 0xFF3F3A41);
            Font font = Minecraft.getInstance().font;
            graphics.drawString(font, getMessage(), getX() + (width - font.width(getMessage())) / 2, getY() + (height - 8) / 2 + 1,
                    isHoveredOrFocused() ? 0xFFFFFFFF : LITE, true);
        }
    }
}
