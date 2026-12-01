package fr.galacticscience.gscore.core;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.galacticscience.gscore.api.GenesisStage;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * What the Genesis Core needs to reach {@code stage}: items, energy and a countdown.
 * Loaded from {@code data/<namespace>/gscore/genesis_stage/<n>.json}.
 */
public record StageRequirement(int stage, List<ItemRequirement> items, int energy, int duration)
        implements DeliveryRequirement {

    public static final Codec<StageRequirement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(GenesisStage.MIN + 1, GenesisStage.MAX).fieldOf("stage").forGetter(StageRequirement::stage),
            ItemRequirement.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(StageRequirement::items),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("energy", 0).forGetter(StageRequirement::energy),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("duration", 0).forGetter(StageRequirement::duration)
    ).apply(instance, StageRequirement::new));

    public record ItemRequirement(Ingredient ingredient, int count) {
        public static final Codec<ItemRequirement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ItemRequirement::ingredient),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(ItemRequirement::count)
        ).apply(instance, ItemRequirement::new));
    }
}
