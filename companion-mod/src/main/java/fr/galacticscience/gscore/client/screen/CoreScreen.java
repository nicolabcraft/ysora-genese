package fr.galacticscience.gscore.client.screen;

import java.util.List;

import fr.galacticscience.gscore.api.GenesisStage;
import fr.galacticscience.gscore.core.DeliveryRequirement;
import fr.galacticscience.gscore.core.StageRequirement;
import fr.galacticscience.gscore.menu.CoreMenu;
import fr.galacticscience.gscore.menu.PlanetEffects;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The Genesis Core, on a cyan display read by a human terminal: three tabs, the stage and what the next one asks for, the effects
 * in force, and the hold.
 */
public class CoreScreen extends MachineScreen<CoreMenu> {
    private static final ResourceLocation STAGE_BACKGROUND = texture("core_pal");
    private static final ResourceLocation EFFECTS_BACKGROUND = texture("core_eff");
    private static final ResourceLocation VAULT_BACKGROUND = texture("core_vault");

    private static final String[] TAB_KEYS = {"pal", "eff", "vault"};
    private static final String[] EFFECT_KEYS = {"rain", "water", "fauna", "storm", "air", "gate"};
    private static final int TAB_X = 8;
    private static final int TAB_Y = 38;
    private static final int TAB_WIDTH = 52;
    private static final int TAB_HEIGHT = 12;
    private static final int TAB_GAP = 2;

    private static final int DONE = 0xFF4A9A6A;
    private static final int TODO = 0xFF3F3A41;
    private static final int WARN = 0xFFC0503A;
    private static final int CURRENT = 0xFF8BF5F5;
    private static final int RING = 0xFFFFFFFF;
    private static final int SHINE = 0x59FFFFFF;
    private static final int SHADE = 0x59000000;

    public CoreScreen(CoreMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, CoreMenu.HEIGHT);
    }

    @Override
    protected ResourceLocation background() {
        return switch (menu.tab()) {
            case CoreMenu.TAB_EFFECTS -> EFFECTS_BACKGROUND;
            case CoreMenu.TAB_VAULT -> VAULT_BACKGROUND;
            default -> STAGE_BACKGROUND;
        };
    }

    /** The faces window starts under the tabs, which stay in view and in reach. */
    @Override
    protected int windowTop() {
        return TAB_Y + TAB_HEIGHT + 3;
    }

    @Override
    protected int displayColor() {
        return LCD_CYAN;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        if (button == 0 && !windowCovers(x, y)) {
            for (int tab = 0; tab < TAB_KEYS.length; tab++) {
                int left = TAB_X + tab * (TAB_WIDTH + TAB_GAP);
                if (x >= left && x < left + TAB_WIDTH && y >= TAB_Y && y < TAB_Y + TAB_HEIGHT) {
                    if (menu.tab() != tab) {
                        menu.setTab(tab);
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void drawWidgets(GuiGraphics graphics, int mouseX, int mouseY) {
        int stage = menu.value(CoreMenu.STAGE);
        int progress = menu.value(CoreMenu.PROGRESS);
        int duration = menu.value(CoreMenu.DURATION);
        int energy = menu.value(CoreMenu.ENERGY);
        int energyNeeded = menu.value(CoreMenu.ENERGY_NEEDED);
        StageRequirement requirement = menu.requirement();
        boolean ready = requirement != null && requirement.itemsSatisfied(menu.held()) && energy >= energyNeeded;

        // The display: name, stage, sequence.
        display(graphics, 0, title);
        display(graphics, 1, t("gscore.menu.core.stage", stage, GenesisStage.displayName(stage)));
        display(graphics, 2, t("gscore.menu.core.seq", progress > 0 && stage < GenesisStage.MAX
                ? Math.min(99, progress * 100 / Math.max(1, duration)) : 0));
        lamp(graphics, LAMP_X, LAMP_Y, progress > 0 || stage >= GenesisStage.MAX ? Lamp.GREEN : ready ? Lamp.AMBER : Lamp.OFF);
        drawTabs(graphics);

        switch (menu.tab()) {
            case CoreMenu.TAB_EFFECTS -> drawEffects(graphics);
            case CoreMenu.TAB_VAULT -> drawVault(graphics);
            default -> {
                drawTrack(graphics, stage);
                drawRequirements(graphics, stage, requirement, energy);
            }
        }
    }

    private void drawTabs(GuiGraphics graphics) {
        for (int tab = 0; tab < TAB_KEYS.length; tab++) {
            int x = TAB_X + tab * (TAB_WIDTH + TAB_GAP);
            boolean on = menu.tab() == tab;
            graphics.fill(x, TAB_Y, x + TAB_WIDTH, TAB_Y + TAB_HEIGHT, on ? TAB_ON : TAB_OFF);
            graphics.fill(x, TAB_Y, x + TAB_WIDTH, TAB_Y + 1, SHINE);
            graphics.fill(x, TAB_Y + TAB_HEIGHT - 1, x + TAB_WIDTH, TAB_Y + TAB_HEIGHT, SHADE);
            textCenter(graphics, t("gscore.menu.core.tab." + TAB_KEYS[tab]).getString(), x + TAB_WIDTH / 2, TAB_Y + 2, on ? ON_FILL : DIM);
        }
    }

    /** Seven nodes, one per stage: reached, current (ringed), to come. */
    private void drawTrack(GuiGraphics graphics, int stage) {
        int originX = 14;
        int y = 58;
        int step = 24;
        int size = 10;
        for (int node = 0; node <= GenesisStage.MAX; node++) {
            int x = originX + node * step;
            if (node > 0) {
                graphics.fill(x - (step - size), y + size / 2, x, y + size / 2 + 2, node <= stage ? DONE : TODO);
            }
            graphics.fill(x, y, x + size, y + size, node < stage ? DONE : node == stage ? CURRENT : TODO);
            graphics.fill(x, y, x + size, y + 1, SHINE);
            graphics.fill(x, y + size - 1, x + size, y + size, SHADE);
            if (node == stage) {
                int ring = RING;
                graphics.fill(x - 2, y - 2, x + size + 2, y - 1, ring);
                graphics.fill(x - 2, y + size + 1, x + size + 2, y + size + 2, ring);
                graphics.fill(x - 2, y - 1, x - 1, y + size + 1, ring);
                graphics.fill(x + size + 1, y - 1, x + size + 2, y + size + 1, ring);
            }
            textCenter(graphics, Integer.toString(node), x + size / 2 + 1, y + 1, node <= stage ? ON_FILL : DIM);
            int shown = node;
            tip(x - 1, y - 1, size + 2, size + 2, () -> List.of(t("gscore.menu.core.tip.node", shown, GenesisStage.displayName(shown)),
                    gray(shown < stage ? "gscore.menu.core.tip.reached" : shown == stage ? "gscore.menu.core.tip.current"
                            : "gscore.menu.core.tip.upcoming")));
        }
    }

    /** What the next stage asks for, one row per item, then the energy and the sequence time. */
    private void drawRequirements(GuiGraphics graphics, int stage, StageRequirement requirement, int energy) {
        int x = 10;
        int right = 166;
        if (stage >= GenesisStage.MAX) {
            text(graphics, t("gscore.menu.core.complete"), x, 80, LITE);
            return;
        }
        if (!menu.requirementKnown()) {
            return;
        }
        if (requirement == null) {
            text(graphics, t("gscore.menu.core.no_requirement"), x, 80, DIM);
            return;
        }
        int[] missing = requirement.missing(menu.held());
        boolean showEnergy = requirement.energy() > 0;
        boolean showTime = requirement.duration() > 0;
        int rows = requirement.items().size() + (showEnergy ? 1 : 0) + (showTime ? 1 : 0);
        int step = Math.max(7, Math.min(10, 68 / Math.max(1, rows)));
        int y = 78;
        for (int entry = 0; entry < requirement.items().size(); entry++) {
            StageRequirement.ItemRequirement item = requirement.items().get(entry);
            int need = item.count();
            int have = need - missing[entry];
            boolean full = missing[entry] == 0;
            ItemStack[] options = item.ingredient().getItems();
            if (options.length > 0) {
                smallItem(graphics, options[(int) (Util.getMillis() / 1000 % options.length)], x - 1, y - 1);
            }
            square(graphics, x + 12, y + 2, full);
            String count = have + "/" + need;
            textRight(graphics, count, right, y, full ? ACCENT : LITE);
            Component label = options.length > 0 ? options[0].getHoverName() : Component.literal("?");
            textFit(graphics, label, x + 20, y, right - x - 20 - font.width(count) - 4, full ? LITE : DIM);
            Component fullName = DeliveryRequirement.ingredientName(item.ingredient());
            int shownHave = have;
            tip(x, y - 1, right - x, step, () -> List.of(t("gscore.menu.core.tip.item", fullName, shownHave, need)));
            y += step;
        }
        if (showEnergy) {
            boolean full = energy >= requirement.energy();
            square(graphics, x + 12, y + 2, full);
            text(graphics, t("gscore.menu.core.energy"), x + 20, y, full ? LITE : DIM);
            textRight(graphics, MenuText.compact(Math.min(energy, requirement.energy())) + " / " + MenuText.compact(requirement.energy())
                    + " FE", right, y, full ? ACCENT : LITE);
            int delivered = Math.min(energy, requirement.energy());
            tip(x, y - 1, right - x, step, () -> List.of(t("gscore.menu.core.tip.energy", MenuText.num(delivered),
                    MenuText.num(requirement.energy()))));
            y += step;
        }
        if (showTime) {
            text(graphics, t("gscore.menu.core.time"), x + 20, y, DIM);
            textRight(graphics, t("gscore.menu.core.seconds", MenuText.num(requirement.duration() / 20)).getString(), right, y, LITE);
            tip(x, y - 1, right - x, step, () -> List.of(gray("gscore.menu.core.tip.time", MenuText.num(requirement.duration() / 20))));
        }
    }

    private void drawEffects(GuiGraphics graphics) {
        int x = 10;
        int right = 166;
        for (int effect = 0; effect < PlanetEffects.COUNT; effect++) {
            int y = 58 + effect * 11;
            int code = menu.value(CoreMenu.EFFECTS + effect);
            boolean on = code > 0;
            graphics.fill(x, y + 1, x + 5, y + 6, on ? DONE : WARN);
            graphics.fill(x, y + 1, x + 5, y + 2, SHINE);
            Component name = t("gscore.menu.core.effect." + EFFECT_KEYS[effect]);
            Component value = t("gscore.menu.core.value." + EFFECT_KEYS[effect] + "." + code);
            text(graphics, name, x + 10, y, LITE);
            textRight(graphics, value.getString(), right, y, on ? ACCENT : DIM);
            tip(x, y - 1, right - x, 11, () -> List.of(t("gscore.menu.core.tip.effect", name, value)));
        }
    }

    private void drawVault(GuiGraphics graphics) {
        text(graphics, t("gscore.menu.core.vault", menu.held().size()), 8, 130, DIM);
        tip(8, 56, 162, 84, () -> List.of(t("gscore.menu.core.tip.vault"), gray("gscore.menu.core.tip.vault2")));
    }

    private static void square(GuiGraphics graphics, int x, int y, boolean full) {
        graphics.fill(x, y, x + 4, y + 4, full ? DONE : TODO);
    }

    /** An item at 10 pixels, so that rows 10 pixels apart do not cover each other. */
    private static void smallItem(GuiGraphics graphics, ItemStack stack, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(0.625F, 0.625F, 1.0F);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
    }
}
