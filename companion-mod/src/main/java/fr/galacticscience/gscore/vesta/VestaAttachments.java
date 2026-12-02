package fr.galacticscience.gscore.vesta;

import java.util.List;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import fr.galacticscience.gscore.GsCore;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What a player remembers about VESTA and the intro. Both survive death and are saved with the player. */
public final class VestaAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, GsCore.MOD_ID);

    /** Ids of the {@code once} lines the player has already heard. */
    public static final Supplier<AttachmentType<List<String>>> HEARD = ATTACHMENTS.register("vesta_heard", () ->
            AttachmentType.<List<String>>builder(() -> List.<String>of()).serialize(Codec.STRING.listOf()).copyOnDeath().build());

    /** True once the player has had the first arrival (wake up in the wreck, suit, intro). */
    public static final Supplier<AttachmentType<Boolean>> INTRO_DONE = ATTACHMENTS.register("intro_done", () ->
            AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    private VestaAttachments() {
    }
}
