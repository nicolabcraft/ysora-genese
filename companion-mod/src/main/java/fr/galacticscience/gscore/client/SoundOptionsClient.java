package fr.galacticscience.gscore.client;

import com.mojang.serialization.Codec;
import fr.galacticscience.gscore.GsCore;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.List;

/**
 * Client only: "Voice language" and "Voice subtitles" buttons at the bottom of the vanilla Music and Sounds screen. The first cycles the
 * {@code vesta.language} value of {@code gscore-client.toml} (auto, fr, en), used by VESTA and the crash intro; the second switches
 * {@code vesta.subtitles}.
 * The button is added to the screen's option list after its init, so the vanilla rows keep their place.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class SoundOptionsClient {
    private static final List<String> VALUES = List.of("auto", "fr", "en");

    private SoundOptionsClient() {
    }

    @SubscribeEvent
    public static void onInitPost(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof SoundOptionsScreen)) {
            return;
        }
        for (GuiEventListener widget : event.getListenersList()) {
            if (widget instanceof OptionsList list) {
                list.addSmall(voiceLanguage(), voiceSubtitles());
                return;
            }
        }
    }

    private static OptionInstance<Boolean> voiceSubtitles() {
        return OptionInstance.createBoolean(
                "gscore.options.voice_subtitles",
                OptionInstance.cachedConstantTooltip(Component.translatable("gscore.options.voice_subtitles.tooltip")),
                ClientConfig.VESTA_SUBTITLES.get(),
                value -> {
                    ClientConfig.VESTA_SUBTITLES.set(value);
                    ClientConfig.VESTA_SUBTITLES.save();
                });
    }

    private static OptionInstance<String> voiceLanguage() {
        String current = ClientConfig.VESTA_LANGUAGE.get();
        if (!VALUES.contains(current)) {
            current = "auto";
        }
        return new OptionInstance<>(
                "gscore.options.voice_language",
                OptionInstance.cachedConstantTooltip(Component.translatable("gscore.options.voice_language.tooltip")),
                (caption, value) -> Options.genericValueLabel(caption, Component.translatable("gscore.options.voice_language." + value)),
                new OptionInstance.Enum<>(VALUES, Codec.STRING),
                current,
                value -> {
                    ClientConfig.VESTA_LANGUAGE.set(value);
                    ClientConfig.VESTA_LANGUAGE.save();
                });
    }
}
