package fr.galacticscience.gscore.client;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import com.mojang.realmsclient.RealmsMainScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.List;

/**
 * Client only: the title screen of the pack. Adventure labels on Singleplayer and Multiplayer, a Website button where
 * Realms and Mods used to stack, and Realms moved to a small icon next to the language and accessibility buttons.
 * Buttons are found by their translation key, never by index, so a button added by another mod stays where it is.
 * The dedicated server never loads this class.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class TitleScreenClient {
    public static final String WEBSITE = "https://nicolabcraft.xyz";
    private static final ResourceLocation REALMS_ICON = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "icon/realms");

    private TitleScreenClient() {
    }

    @SubscribeEvent
    public static void onInitPost(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen screen) || !enabled()) {
            return;
        }
        List<net.minecraft.client.gui.components.events.GuiEventListener> widgets = event.getListenersList();
        Button single = find(widgets, "menu.singleplayer");
        Button multi = find(widgets, "menu.multiplayer");
        Button realms = find(widgets, "menu.online");
        Button mods = find(widgets, "fml.menu.mods");
        if (single == null) {
            return; // not the screen we know: leave it alone
        }
        single.setMessage(Component.translatable("gscore.title.singleplayer"));
        if (multi != null) {
            multi.setMessage(Component.translatable("gscore.title.multiplayer"));
        }

        // Rows: Singleplayer, Multiplayer, Mods, Website. Realms leaves the stack.
        int row = 24;
        if (mods != null) {
            mods.setY(single.getY() + row * 2);
        }
        Button website = Button.builder(Component.translatable("gscore.title.website"),
                        button -> ConfirmLinkScreen.confirmLinkNow(screen, WEBSITE))
                .bounds(single.getX(), single.getY() + row * 3, single.getWidth(), 20)
                .tooltip(Tooltip.create(Component.literal(WEBSITE)))
                .build();
        event.addListener(website);

        if (realms != null) {
            boolean active = realms.active;
            event.removeListener(realms);
            Button anchor = find(widgets, "options.accessibility");
            if (anchor == null) {
                anchor = find(widgets, "menu.options");
            }
            if (anchor != null) {
                int x = anchor.getX() + anchor.getWidth() + 4;
                SpriteIconButton icon = SpriteIconButton.builder(Component.translatable("gscore.title.realms"),
                                button -> Minecraft.getInstance().setScreen(new RealmsMainScreen(screen)), true)
                        .width(20)
                        .sprite(REALMS_ICON, 15, 15)
                        .build();
                icon.setPosition(x, anchor.getY());
                icon.active = active;
                icon.setTooltip(Tooltip.create(Component.translatable("gscore.title.realms")));
                event.addListener(icon);
            }
        }
    }

    private static boolean enabled() {
        try {
            return ClientConfig.TITLE_SCREEN_BUTTONS.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** The first button whose message is the given translation key. */
    private static Button find(List<net.minecraft.client.gui.components.events.GuiEventListener> widgets, String key) {
        for (var widget : widgets) {
            if (widget instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents tc
                    && tc.getKey().equals(key)) {
                return button;
            }
        }
        return null;
    }
}
