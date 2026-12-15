package fr.galacticscience.gscore.suit.client;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.suit.SuitNetwork;
import fr.galacticscience.gscore.suit.SuitRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client only: binds the space equipment menu to its screen and puts, in the inventory screen, the button that opens it. The
 * dedicated server never loads this class.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class SuitClient {
    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(SuitRegistry.MENU.get(), SuitScreen::new);
    }

    /** The button sits in the free area under the crafting grid and follows the screen when the recipe book moves it. */
    @SubscribeEvent
    public static void onInventoryInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen screen) {
            event.addListener(new PageButton(screen));
        }
    }

    /** The graphite button with a small oxygen tank on it. */
    private static final class PageButton extends AbstractWidget {
        private static final int WIDTH = 20;
        private static final int HEIGHT = 18;
        private final InventoryScreen screen;
        private final ItemStack icon = new ItemStack(SuitRegistry.SMALL_TANK.get());

        PageButton(InventoryScreen screen) {
            super(screen.getGuiLeft() + 126, screen.getGuiTop() + 61, WIDTH, HEIGHT, Component.translatable("gscore.button.suit"));
            this.screen = screen;
            setTooltip(Tooltip.create(Component.translatable("gscore.button.suit")));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            setX(screen.getGuiLeft() + 126);
            setY(screen.getGuiTop() + 61);
            boolean hot = isHoveredOrFocused();
            graphics.fill(getX(), getY(), getX() + width, getY() + height, 0xFF0E1118);
            graphics.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, hot ? 0xFF4D4A4E : 0xFF3F3A41);
            graphics.fill(getX() + 1, getY() + height - 2, getX() + width - 1, getY() + height - 1, 0xFF2C282E);
            graphics.renderItem(icon, getX() + 2, getY() + 1);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            if (Minecraft.getInstance().player != null) {
                PacketDistributor.sendToServer(new SuitNetwork.OpenPage());
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private SuitClient() {
    }
}
