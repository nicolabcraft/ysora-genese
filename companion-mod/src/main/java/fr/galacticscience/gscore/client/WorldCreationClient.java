package fr.galacticscience.gscore.client;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Client only: the world creation of the pack.
 * <ul>
 *     <li>Only the Game tab (name, game mode, difficulty, commands), with the seed field of the World tab added under its buttons.
 *     The World tab (world type, seed, structures, bonus chest) and
 *     the More tab (game rules, data packs, experiments) are hidden: the planet, the wreck and the quests only work on the world
 *     the pack generates, and a superflat or amplified world, a missing data pack or a changed game rule breaks the start.</li>
 *     <li>No "experimental settings" warning when the world is created: the worldgen of the mods marks the world experimental,
 *     the player can do nothing about it, and the warning only frightens. It is answered "yes" for them.</li>
 * </ul>
 * Tabs and screens are recognised by their translation keys, so nothing breaks if another mod adds its own.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class WorldCreationClient {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> HIDDEN_TABS = Set.of("createWorld.tab.world.title", "createWorld.tab.more.title");
    private static final String EXPERIMENTAL_TITLE = "selectWorld.warning.experimental.title";
    private static final Component SEED_LABEL = Component.translatable("selectWorld.enterSeed");
    private static final int SEED_WIDTH = 208;

    /** The seed field and its label on the screen open now (one create world screen at a time). */
    @Nullable
    private static EditBox seedEdit;
    @Nullable
    private static StringWidget seedLabel;

    private WorldCreationClient() {
    }

    @Nullable
    private static String key(Component component) {
        return component.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : null;
    }

    @Nullable
    private static TabNavigationBar tabBar(Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof TabNavigationBar bar) {
                return bar;
            }
        }
        return null;
    }

    /** The tab buttons left visible, with the hidden ones switched off. */
    private static List<TabButton> keptTabs(TabNavigationBar bar) {
        List<TabButton> kept = new ArrayList<>();
        for (GuiEventListener child : bar.children()) {
            if (child instanceof TabButton button) {
                if (HIDDEN_TABS.contains(key(button.tab().getTabTitle()))) {
                    button.visible = false;
                    button.active = false;
                } else {
                    kept.add(button);
                }
            }
        }
        return kept;
    }

    @SubscribeEvent
    public static void onInitPost(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof CreateWorldScreen screen) {
            seedLabel = new StringWidget(SEED_LABEL, Minecraft.getInstance().font);
            seedEdit = new EditBox(Minecraft.getInstance().font, SEED_WIDTH, 20, SEED_LABEL);
            seedEdit.setHint(Component.translatable("selectWorld.seedInfo").withStyle(ChatFormatting.DARK_GRAY));
            seedEdit.setValue(screen.getUiState().getSeed());
            seedEdit.setResponder(screen.getUiState()::setSeed);
            event.addListener(seedLabel);
            event.addListener(seedEdit);
            arrange(screen);
        }
    }

    /** The layout of the bar puts the tabs back in a row on a resize: the kept ones are centred again before each frame. */
    @SubscribeEvent
    public static void onRenderPre(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof CreateWorldScreen screen) {
            arrange(screen);
        }
    }

    private static void arrange(CreateWorldScreen screen) {
        TabNavigationBar bar = tabBar(screen);
        if (bar == null) {
            return;
        }
        List<TabButton> kept = keptTabs(bar);
        if (kept.isEmpty() || kept.size() == bar.children().size()) {
            return;
        }
        int width = kept.get(0).getWidth();
        int x = (screen.width - width * kept.size()) / 2;
        for (TabButton button : kept) {
            button.setX(x);
            x += width;
        }
        placeSeed(screen);
    }

    /** The seed field goes under the lowest field or button of the Game tab, labelled like the other fields. */
    private static void placeSeed(CreateWorldScreen screen) {
        if (seedEdit == null || seedLabel == null || !screen.children().contains(seedEdit)) {
            return;
        }
        AbstractWidget lowest = null;
        for (GuiEventListener child : screen.children()) {
            if ((child instanceof CycleButton<?> || child instanceof EditBox) && child != seedEdit) {
                AbstractWidget widget = (AbstractWidget) child;
                if (lowest == null || widget.getBottom() > lowest.getBottom()) {
                    lowest = widget;
                }
            }
        }
        if (lowest == null) {
            return;
        }
        int x = lowest.getX() + (lowest.getWidth() - SEED_WIDTH) / 2;
        int labelY = lowest.getBottom() + 8;
        seedLabel.setPosition(x, labelY);
        seedEdit.setPosition(x, labelY + seedLabel.getHeight() + 4);
    }

    /** Ctrl+Tab and Ctrl+number switch tabs by their place in the row, hidden ones included: not on this screen. */
    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (event.getScreen() instanceof CreateWorldScreen && Screen.hasControlDown()
                && (event.getKeyCode() == InputConstants.KEY_TAB
                        || event.getKeyCode() >= InputConstants.KEY_1 && event.getKeyCode() <= InputConstants.KEY_9)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof ConfirmScreen confirm) || !EXPERIMENTAL_TITLE.equals(key(confirm.getTitle()))) {
            return;
        }
        BooleanConsumer callback = callback(confirm);
        if (callback == null) {
            return; // the warning stays: better asked than stuck
        }
        event.setCanceled(true);
        // next tick, out of the screen change under way
        Minecraft.getInstance().tell(() -> callback.accept(true));
    }

    @Nullable
    private static BooleanConsumer callback(ConfirmScreen screen) {
        for (Field field : ConfirmScreen.class.getDeclaredFields()) {
            if (BooleanConsumer.class.isAssignableFrom(field.getType())) {
                try {
                    field.setAccessible(true);
                    return (BooleanConsumer) field.get(screen);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    LOGGER.warn("Could not answer the experimental settings warning", e);
                    return null;
                }
            }
        }
        return null;
    }
}
