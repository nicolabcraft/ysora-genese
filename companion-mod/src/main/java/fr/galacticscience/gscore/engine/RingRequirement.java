package fr.galacticscience.gscore.engine;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.galacticscience.gscore.core.DeliveryRequirement;
import fr.galacticscience.gscore.core.StageRequirement;
import net.minecraft.util.ExtraCodecs;

/**
 * What the Stellar Engine needs to activate ring {@code ring}: items, energy and a countdown, in the same format as a
 * stage of the Genesis Core. Loaded from {@code data/<namespace>/gscore/stellar_ring/<n>.json}.
 */
public record RingRequirement(int ring, List<StageRequirement.ItemRequirement> items, int energy, int duration)
        implements DeliveryRequirement {

    public static final Codec<RingRequirement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, EngineStructure.RING_COUNT).fieldOf("ring").forGetter(RingRequirement::ring),
            StageRequirement.ItemRequirement.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(RingRequirement::items),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("energy", 0).forGetter(RingRequirement::energy),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("duration", 0).forGetter(RingRequirement::duration)
    ).apply(instance, RingRequirement::new));
}
