package fr.galacticscience.gscore.oxygen;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sounds of the breath system. The files are in {@code assets/gscore/sounds/oxygen}, declared in {@code sounds.json} with their
 * subtitles; their sources and licences are in {@code docs/credits-sons.md}.
 */
public final class OxygenSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, GsCore.MOD_ID);

    /** One short, laboured breath: the reserve is under half. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_SHORT = register("oxygen.breath_short");
    /** Fast panting: the reserve is under a quarter. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PANT = register("oxygen.pant");
    /** The strained gasp when the last second of breath is gone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GASP = register("oxygen.gasp");
    /** Real suffocation: rasping, choking. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SUFFOCATE = register("oxygen.suffocate");
    /** The deep breath of someone who is back in the air. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_DEEP = register("oxygen.breath_deep");
    /** VESTA, two soft notes: the air is out of the safe range. */
    public static final DeferredHolder<SoundEvent, SoundEvent> VESTA_CHIME = register("oxygen.vesta_chime");
    /** VESTA, one short beep. No longer played by the server (the alarm below replaced it); kept so that old scripts can still play it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> VESTA_BEEP = register("oxygen.vesta_beep");
    /** VESTA, the two stroke alarm. No longer played by the server; kept for old scripts. */
    public static final DeferredHolder<SoundEvent, SoundEvent> VESTA_ALARM = register("oxygen.vesta_alarm");
    /** The soft two-pulse alarm the client loops slowly while the breath reserve is under half (client side, see OxygenAlarmHud). */
    public static final DeferredHolder<SoundEvent, SoundEvent> ALARM = register("oxygen.alarm");

    /** The zone alarm for an air leak: two deep pulsing tones, like a blue alert, repeated by the client while it lasts (see AirAlarmHud). */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_ALARM = register("oxygen.zone_alarm");
    /** The zone alarm when no oxygen is left: a rising klaxon, like a red alert, repeated by the client (and the breath alarm at its end). */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_OUT = register("oxygen.zone_out");
    /** The zone alarm in orange (oxygen low): three soft beeps, repeated slowly while the alert lasts. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_WARNING = register("oxygen.zone_warning");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, name)));
    }

    private OxygenSounds() {
    }
}
