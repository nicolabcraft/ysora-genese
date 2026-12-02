package fr.galacticscience.gscore.client.screen;

import java.util.List;

import fr.galacticscience.gscore.menu.HarvesterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The Stellar Harvester: the shard on the left, its remaining energy on a gold bar, the output tube on the right. */
public class HarvesterScreen extends MachineScreen<HarvesterMenu> {
    private static final ResourceLocation BACKGROUND = texture("harvester");
    /** Length of a Minecraft day in ticks, to tell how long the shard lasts. */
    private static final double DAY_TICKS = 24000.0;

    public HarvesterScreen(HarvesterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, HarvesterMenu.HEIGHT);
    }

    @Override
    protected ResourceLocation background() {
        return BACKGROUND;
    }

    @Override
    protected void drawWidgets(GuiGraphics graphics, int mouseX, int mouseY) {
        int state = menu.value(HarvesterMenu.STATE);
        int remaining = menu.value(HarvesterMenu.REMAINING);
        int total = Math.max(1, menu.value(HarvesterMenu.TOTAL));
        int rate = menu.value(HarvesterMenu.RATE);
        int maxOutput = Math.max(1, menu.value(HarvesterMenu.MAX_OUTPUT));
        int machines = menu.value(HarvesterMenu.MACHINES);
        int radius = menu.value(HarvesterMenu.RADIUS);
        boolean live = state == 2;
        int visibleRate = live ? rate : 0;
        double shardFraction = live ? Math.min(1.0, (double) remaining / total) : 0;
        long percent = Math.round(shardFraction * 100);

        // The display: name, output, state.
        display(graphics, 0, title);
        display(graphics, 1, t("gscore.menu.harvester.out", MenuText.num(visibleRate)));
        display(graphics, 2, t(state == 0 ? "gscore.menu.harvester.state.empty" : state == 1 ? "gscore.menu.harvester.state.dead"
                : visibleRate > 0 ? "gscore.menu.harvester.state.run" : "gscore.menu.harvester.state.idle"));
        lamp(graphics, LAMP_X, LAMP_Y, state == 0 ? Lamp.OFF : state == 1 ? Lamp.RED : visibleRate > 0 ? Lamp.GREEN : Lamp.AMBER);

        tube(graphics, 150, 38, TUBE_BLUE, (double) visibleRate / maxOutput);
        tip(150, 38, TUBE_WIDTH, TUBE_HEIGHT, () -> List.of(
                t("gscore.menu.harvester.tip.output", MenuText.num(visibleRate), MenuText.num(maxOutput)),
                gray("gscore.menu.harvester.tip.output2", machines, radius)));

        if (state == 0) {
            tip(20, 50, 18, 18, () -> List.of(t("gscore.menu.harvester.tip.empty"), gray("gscore.menu.harvester.tip.empty2")));
        }

        text(graphics, t("gscore.menu.harvester.shard", percent), 54, 44, LITE);
        bar(graphics, 54, 56, 86, 12, shardFraction, GOLD, GOLD_LIGHT);
        tip(54, 56, 86, 12, () -> List.of(t("gscore.menu.harvester.tip.shard"),
                gray("gscore.menu.harvester.tip.left", MenuText.num(live ? remaining : 0), MenuText.num(total))));

        text(graphics, remainText(live, remaining, visibleRate), 54, 72, DIM);
    }

    /** "Reste : 2,5 j": the energy left over what the machines take now, in Minecraft days, or hours under one day. */
    private static Component remainText(boolean live, int remaining, int rate) {
        if (!live) {
            return t("gscore.menu.harvester.remain", "-");
        }
        if (rate <= 0) {
            return t("gscore.menu.harvester.remain_idle");
        }
        double days = remaining / (double) rate / DAY_TICKS;
        return days >= 1 ? t("gscore.menu.harvester.remain", t("gscore.menu.days", MenuText.dec(days, 1)))
                : t("gscore.menu.harvester.remain", t("gscore.menu.hours", MenuText.dec(days * 24, 1)));
    }
}
