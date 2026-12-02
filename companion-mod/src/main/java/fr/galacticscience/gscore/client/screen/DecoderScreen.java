package fr.galacticscience.gscore.client.screen;

import java.util.List;

import fr.galacticscience.gscore.archive.DecoderBlockEntity;
import fr.galacticscience.gscore.menu.DecoderMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The Decoder: the fragment, an arrow, the result, the energy tube on the right, and the last research found. */
public class DecoderScreen extends MachineScreen<DecoderMenu> {
    private static final ResourceLocation BACKGROUND = texture("decoder");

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
        boolean done = status == DecoderBlockEntity.STATUS_DONE;
        int shown = running ? progress : done ? 100 : 0;

        // The display: name, progress, state.
        display(graphics, 0, title);
        display(graphics, 1, t("gscore.menu.decoder.progress", shown));
        display(graphics, 2, t("gscore.menu.decoder.state." + status));
        lamp(graphics, LAMP_X, LAMP_Y, running || done ? Lamp.GREEN : Lamp.AMBER);

        tube(graphics, 150, 38, TUBE_BLUE, (double) energy / capacity);
        tip(150, 38, TUBE_WIDTH, TUBE_HEIGHT, () -> List.of(t("gscore.menu.tip.energy"),
                gray("gscore.menu.tip.fe", MenuText.num(energy), MenuText.num(capacity))));

        int arrow = (int) Math.round(ARROW_WIDTH * (shown / 100.0));
        if (arrow > 0) {
            graphics.blit(background(), 48, 51, ARROW_U, ARROW_V, arrow, ARROW_HEIGHT, 256, 256);
        }
        tip(48, 51, ARROW_WIDTH, ARROW_HEIGHT, () -> List.of(t("gscore.menu.decoder.tip.progress", shown),
                gray("gscore.menu.decoder.tip.energy", MenuText.num(needed))));

        if (menu.getSlot(0).getItem().isEmpty()) {
            tip(20, 48, 18, 18, () -> List.of(t("gscore.menu.decoder.tip.input"), gray("gscore.menu.decoder.tip.input2")));
        }
        if (menu.getSlot(1).getItem().isEmpty()) {
            tip(80, 48, 18, 18, () -> List.of(t("gscore.menu.decoder.tip.output"), gray("gscore.menu.decoder.tip.output2")));
        }

        Component research = menu.lastResearch().isEmpty() ? t("gscore.menu.decoder.none") : Component.translatable(menu.lastResearch());
        text(graphics, t("gscore.menu.decoder.research"), 12, 77, DIM);
        textFit(graphics, research, 12, 87, 154, ACCENT);
        tip(12, 75, 154, 20, () -> List.of(t("gscore.menu.decoder.tip.research", research)));
    }
}
