package fr.galacticscience.gscore.oxygen;

import com.mojang.serialization.Codec;

import fr.galacticscience.gscore.GsCore;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/** Data attachments of the oxygen system. */
public final class OxygenAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, GsCore.MOD_ID);

    /** How an animal came to Ysora: {@link #WILD} spawned on its own, {@link #BRED} was born on a farm. 0 means unknown. */
    public static final Supplier<AttachmentType<Integer>> ORIGIN = ATTACHMENTS.register("origin", () ->
            AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

    /**
     * Breath reserve of a creature outside the air (see {@link BreathSystem}). Absent while the creature has never lacked air.
     * Synced to the player it belongs to, for the HUD; saved with the entity.
     */
    public static final Supplier<AttachmentType<BreathState>> BREATH = ATTACHMENTS.register("breath", () ->
            AttachmentType.builder(() -> BreathState.full(OxygenConfig.BREATH_RESERVE_SECONDS.get()))
                    .serialize(BreathState.CODEC)
                    .sync((holder, to) -> holder == to, BreathState.STREAM_CODEC)
                    .build());

    public static final int WILD = 1;
    public static final int BRED = 2;

    private OxygenAttachments() {
    }
}
