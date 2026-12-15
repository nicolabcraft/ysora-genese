package fr.galacticscience.gscore.client.hud;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.suit.SuitTankItem;
import fr.galacticscience.gscore.suit.SuitTanks;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The oxygen tanks the player wears, on the right edge of the screen: the two items with their level bar and the units they
 * still hold. Only with a full Ad Astra suit on and outside breathable air, which is when the tanks are being used. Client only.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class TankHud {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "oxygen_tanks");
    private static final int PLATE = 0x99101218;
    private static final int TEXT = 0xFFD8D4DC;
    private static final int EMPTY_TEXT = 0xFFE24638;

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, LAYER, TankHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || player.isSpectator() || player.isCreative() || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        SuitTanks tanks = SuitTanks.peek(player);
        if (tanks.isEmpty() || SuitReader.read(player) == null || SuitReader.breathableHere()) {
            return;
        }
        Font font = minecraft.font;
        int rows = 0;
        int widest = 0;
        for (ItemStack stack : tanks.stacks()) {
            if (stack.getItem() instanceof SuitTankItem) {
                rows++;
                widest = Math.max(widest, font.width(Integer.toString(SuitTankItem.content(stack))));
            }
        }
        int width = 6 + widest + 4 + 16;
        int height = 4 + rows * 18;
        int x = graphics.guiWidth() - width - 4;
        int y = graphics.guiHeight() / 2 - height / 2;
        graphics.fill(x, y, x + width, y + height, PLATE);
        int row = 0;
        for (ItemStack stack : tanks.stacks()) {
            if (!(stack.getItem() instanceof SuitTankItem)) {
                continue;
            }
            int top = y + 2 + row * 18;
            int units = SuitTankItem.content(stack);
            String text = Integer.toString(units);
            graphics.drawString(font, text, x + 4 + widest - font.width(text), top + 4, units > 0 ? TEXT : EMPTY_TEXT, true);
            graphics.renderItem(stack, x + width - 18, top);
            graphics.renderItemDecorations(font, stack, x + width - 18, top);
            row++;
        }
    }

    private TankHud() {
    }
}
