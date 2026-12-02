package fr.galacticscience.gscore.client.screen;

import java.util.List;

import fr.galacticscience.gscore.menu.CollectorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The Oxygen Collector: the oxygen tube and the energy tube on the left, display with the flow and the leaves seen. */
public class CollectorScreen extends MachineScreen<CollectorMenu> {
    private static final ResourceLocation BACKGROUND = texture("collector");
    private static final ItemStack LEAF = new ItemStack(Items.OAK_LEAVES);

    public CollectorScreen(CollectorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, CollectorMenu.HEIGHT);
    }

    @Override
    protected ResourceLocation background() {
        return BACKGROUND;
    }

    @Override
    protected void drawWidgets(GuiGraphics graphics, int mouseX, int mouseY) {
        int leaves = menu.value(CollectorMenu.LEAVES);
        int energy = menu.value(CollectorMenu.ENERGY);
        int energyMax = Math.max(1, menu.value(CollectorMenu.ENERGY_MAX));
        int tank = menu.value(CollectorMenu.TANK);
        int tankMax = Math.max(1, menu.value(CollectorMenu.TANK_MAX));
        int status = menu.value(CollectorMenu.STATUS);
        double perLeaf = menu.value(CollectorMenu.PER_LEAF) / 10_000.0;
        int cost = menu.value(CollectorMenu.COST);
        int cube = menu.value(CollectorMenu.RADIUS) * 2 + 1;
        double flow = status == 0 ? leaves * perLeaf * 20 : 0;

        lamp(graphics, 160, 4, status == 0 ? Lamp.GREEN : status == 2 ? Lamp.AMBER : Lamp.RED);

        tube(graphics, 8, 24, TUBE_CYAN, (double) tank / tankMax);
        tip(8, 24, TUBE_WIDTH, TUBE_HEIGHT, () -> List.of(t("gscore.menu.tip.oxygen"),
                gray("gscore.menu.tip.mb", MenuText.num(tank), MenuText.num(tankMax))));
        tube(graphics, 28, 24, TUBE_BLUE, (double) energy / energyMax);
        tip(28, 24, TUBE_WIDTH, TUBE_HEIGHT, () -> List.of(t("gscore.menu.tip.energy"),
                gray("gscore.menu.tip.fe", MenuText.num(energy), MenuText.num(energyMax)),
                gray("gscore.menu.collector.tip.cost", cost)));

        text(graphics, t("gscore.menu.collector.flow", MenuText.dec(flow, 1)), 58, 26, LCD);
        text(graphics, t("gscore.menu.collector.leaves", leaves), 58, 36, LCD);
        textFit(graphics, t("gscore.menu.collector.state." + status), 58, 46, 106, LCD);

        graphics.renderItem(LEAF, 57, 63);
        text(graphics, Integer.toString(leaves), 90, 66, LITE);
        tip(52, 60, 30, 22, () -> List.of(t("gscore.menu.collector.tip.leaves", leaves),
                gray("gscore.menu.collector.tip.leaves2", cube), gray("gscore.menu.collector.tip.flow", MenuText.dec(perLeaf, 3))));
    }
}
