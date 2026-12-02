package fr.galacticscience.gscore.client.screen;

import java.util.List;

import fr.galacticscience.gscore.archive.DecoderBlockEntity;
import fr.galacticscience.gscore.menu.DecoderMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/** The Decoder: energy tube, fragment, arrow, result, display with the progress, and the last research found. */
public class DecoderScreen extends MachineScreen<DecoderMenu> {
    private static final ResourceLocation BACKGROUND = texture("decoder");
    private static final int DISPLAY_CENTER = 135;

    public DecoderScreen(DecoderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, DecoderMenu.HEIGHT);
    }

    @Override
    protected ResourceLocation background() {
        return BACKGROUND;
    }

    @Override
    protected void drawWidgets(GuiGraphics graphics, int mouseX, int mouseY) {
        int progress = menu.value(DecoderMenu.PROGRESS);
        int energy = menu.value(DecoderMenu.ENERGY);
        int capacity = Math.max(1, menu.value(DecoderMenu.CAPACITY));
        int status = menu.value(DecoderMenu.STATUS);
        int needed = menu.value(DecoderMenu.NEEDED);
        boolean running = status == DecoderBlockEntity.STATUS_RUNNING;
        boolean ok = running || status == DecoderBlockEntity.STATUS_DONE;

        lamp(graphics, 160, 4, ok ? Lamp.GREEN : Lamp.AMBER);

        tube(graphics, 8, 24, TUBE_BLUE, (double) energy / capacity);
        tip(8, 24, TUBE_WIDTH, TUBE_HEIGHT, () -> List.of(t("gscore.menu.tip.energy"),
                gray("gscore.menu.tip.fe", MenuText.num(energy), MenuText.num(capacity))));

        int arrow = (int) Math.round(ARROW_WIDTH * (running ? progress / 100.0 : 0));
        if (arrow > 0) {
            graphics.blit(background(), 52, 39, ARROW_U, ARROW_V, arrow, ARROW_HEIGHT, 256, 256);
        }
        tip(52, 39, ARROW_WIDTH, ARROW_HEIGHT, () -> List.of(t("gscore.menu.decoder.tip.progress", running ? progress : 0),
                gray("gscore.menu.decoder.tip.energy", MenuText.num(needed))));

        if (menu.getSlot(0).getItem().isEmpty()) {
            tip(30, 36, 18, 18, () -> List.of(t("gscore.menu.decoder.tip.input"), gray("gscore.menu.decoder.tip.input2")));
        }
        if (menu.getSlot(1).getItem().isEmpty()) {
            tip(78, 36, 18, 18, () -> List.of(t("gscore.menu.decoder.tip.output"), gray("gscore.menu.decoder.tip.output2")));
        }

        // Display: the percentage in big digits while it runs, the state in words otherwise.
        if (running) {
            graphics.pose().pushPose();
            graphics.pose().translate(DISPLAY_CENTER, 29, 0);
            graphics.pose().scale(2, 2, 1);
            String percent = progress + "%";
            graphics.drawString(font, percent, -font.width(percent) / 2, 0, LCD, false);
            graphics.pose().popPose();
            textCenter(graphics, t("gscore.menu.decoder.state." + status).getString(), DISPLAY_CENTER, 47, LCD);
        } else {
            List<FormattedCharSequence> lines = font.split(t("gscore.menu.decoder.state." + status), 60);
            int shown = Math.min(lines.size(), 3);
            int y = 43 - (shown * 9 - 1) / 2;
            for (int i = 0; i < shown; i++) {
                FormattedCharSequence line = lines.get(i);
                graphics.drawString(font, line, DISPLAY_CENTER - font.width(line) / 2, y + i * 9, LCD, false);
            }
        }

        Component research = menu.lastResearch().isEmpty() ? t("gscore.menu.decoder.none") : Component.translatable(menu.lastResearch());
        text(graphics, t("gscore.menu.decoder.research"), 35, 66, DIM);
        textFit(graphics, research, 35, 76, 130, ACCENT);
        tip(30, 62, 138, 26, () -> List.of(t("gscore.menu.decoder.tip.research", research)));
    }
}
