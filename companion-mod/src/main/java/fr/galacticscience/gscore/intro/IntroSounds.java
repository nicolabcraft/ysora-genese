package fr.galacticscience.gscore.intro;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sounds of the crash cinematic, synthesized by {@code tools/gen_intro_sounds.py} (see {@code docs/credits-sons.md}). */
public final class IntroSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, GsCore.MOD_ID);

    /** The Meridian falling through the atmosphere, 9.5 s, in crescendo. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCENT = register("intro.descent");
    /** The impact, 5 s. */
    public static final DeferredHolder<SoundEvent, SoundEvent> IMPACT = register("intro.impact");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, name)));
    }

    private IntroSounds() {
    }
}
