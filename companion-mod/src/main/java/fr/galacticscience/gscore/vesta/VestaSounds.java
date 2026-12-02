package fr.galacticscience.gscore.vesta;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * One sound event per line and per language ({@code vesta.fr.wake}, {@code vesta.en.wake}...), registered from the list of
 * {@link VestaLines}. The files are in {@code assets/gscore/sounds/vesta/<language>}; sources and licences in {@code docs/credits-sons.md}.
 */
public final class VestaSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, GsCore.MOD_ID);

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> BY_KEY = new HashMap<>();

    static {
        for (String language : VestaLines.languages()) {
            for (String id : VestaLines.ids()) {
                String path = VestaLines.soundPath(language, id);
                BY_KEY.put(language + "/" + id, SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(
                        ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, path))));
            }
        }
    }

    /** The sound of a line in a language, null when there is none (unknown language or line). */
    @Nullable
    public static SoundEvent get(String language, String id) {
        DeferredHolder<SoundEvent, SoundEvent> holder = BY_KEY.get(language + "/" + id);
        return holder == null ? null : holder.get();
    }

    private VestaSounds() {
    }
}
