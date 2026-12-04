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

import java.util.function.Consumer;

/**
 * Client only: the sound settings of the pack at the bottom of the vanilla Music and Sounds screen, and nowhere else: VESTA's voice
 * (on or off), the voice language (auto, fr, en, used by VESTA and the crash intro), the voice subtitles, the air alarm sound and
 * the alarm flashes.
 * They are kept by {@link SoundSettings}. The rows are added to the screen's option list after its init, so the vanilla rows keep
 * their place.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class SoundOptionsClient {
    private SoundOptionsClient() {
    }

    @SubscribeEvent
    public static void onInitPost(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof SoundOptionsScreen)) {
            return;
        }
        for (GuiEventListener widget : event.getListenersList()) {
            if (widget instanceof OptionsList list) {
                list.addSmall(voice(), voiceLanguage());
                list.addSmall(voiceSubtitles(), alarmSound());
                list.addSmall(alarmFlashes(), alarmEdge());
                return;
            }
        }
    }

    private static OptionInstance<Boolean> toggle(String key, boolean current, Consumer<Boolean> set) {
        return OptionInstance.createBoolean(key, OptionInstance.cachedConstantTooltip(Component.translatable(key + ".tooltip")),
                current, set);
    }

    private static OptionInstance<Boolean> voice() {
        return toggle("gscore.options.voice", SoundSettings.voice(), SoundSettings::setVoice);
    }

    private static OptionInstance<Boolean> voiceSubtitles() {
        return toggle("gscore.options.voice_subtitles", SoundSettings.subtitles(), SoundSettings::setSubtitles);
    }

    private static OptionInstance<Boolean> alarmSound() {
        return toggle("gscore.options.air_alarm", SoundSettings.alarmSound(), SoundSettings::setAlarmSound);
    }

    private static OptionInstance<Boolean> alarmEdge() {
        return toggle("gscore.options.alarm_edge", SoundSettings.alarmEdge(), SoundSettings::setAlarmEdge);
    }

    private static OptionInstance<Boolean> alarmFlashes() {
        return toggle("gscore.options.alarm_flashes", SoundSettings.alarmFlashes(), SoundSettings::setAlarmFlashes);
    }

    private static OptionInstance<String> voiceLanguage() {
        return new OptionInstance<>(
                "gscore.options.voice_language",
                OptionInstance.cachedConstantTooltip(Component.translatable("gscore.options.voice_language.tooltip")),
                (caption, value) -> Options.genericValueLabel(caption, Component.translatable("gscore.options.voice_language." + value)),
                new OptionInstance.Enum<>(SoundSettings.LANGUAGES, Codec.STRING),
                SoundSettings.language(),
                SoundSettings::setLanguage);
    }
}
