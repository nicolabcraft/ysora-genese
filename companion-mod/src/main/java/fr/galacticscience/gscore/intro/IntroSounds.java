package fr.galacticscience.gscore.intro;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sounds of the crash cinematic: the descent and the impact (synthesized by {@code tools/gen_intro_sounds.py}) and the cues of
 * {@link IntroCues} (ship announcer, radio, effects, made by {@code tools/gen_crash_audio.py}); see {@code docs/credits-sons.md}.
 */
public final class IntroSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, GsCore.MOD_ID);

    /** The Meridian falling through the atmosphere, 9.5 s, in crescendo. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT = register("intro.descent");
    /** The impact, 5 s. */
    public static final DeferredHolder<SoundEvent, SoundEvent> IMPACT = register("intro.impact");

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> CUE_SOUNDS = new HashMap<>();

    static {
        // one event per cue of the crash soundtrack: a voice per language, an effect once
        for (IntroCues.Cue cue : IntroCues.all()) {
            for (String language : cue.voice() ? IntroCues.languages() : List.of("all")) {
                String path = cue.soundPath(language);
                CUE_SOUNDS.computeIfAbsent(path, IntroSounds::register);
            }
        }
    }

    /** The sound event of a cue for a language (any language for an effect), null when it is not registered. */
    @Nullable
    public static SoundEvent get(IntroCues.Cue cue, String language) {
        DeferredHolder<SoundEvent, SoundEvent> holder = CUE_SOUNDS.get(cue.soundPath(language));
        return holder == null ? null : holder.get();
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, name)));
    }

    private IntroSounds() {
    }
}
