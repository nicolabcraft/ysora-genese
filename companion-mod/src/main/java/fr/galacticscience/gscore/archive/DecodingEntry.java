package fr.galacticscience.gscore.archive;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * One decoding, loaded from {@code data/<namespace>/gscore/decoding/<id>.json}.
 * Items are named by id, never resolved while loading: an item of a mod that is not there simply never matches, and an
 * output of such an item is skipped, so the files of a pack do not need conditions.
 *
 * @param input    item id ({@code galactic:architect_fragment}) or item tag ({@code #namespace:tag})
 * @param count    items of the input consumed by one decoding
 * @param energy   FE for the whole decoding, drawn evenly over its duration
 * @param duration ticks
 * @param research {@code random} for a research the operator does not know yet, or the id of one research
 * @param outputs  items given back, those that do not exist are skipped
 */
public record DecodingEntry(ResourceLocation id, String input, int count, int energy, int duration, String research,
                            List<Output> outputs) {
    public static final String RANDOM = "random";

    public record Output(ResourceLocation item, int count) {
        public static final Codec<Output> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Output::item),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(Output::count)
        ).apply(instance, Output::new));

        /** The stack, or empty when the item does not exist in this game. */
        public ItemStack stack() {
            Optional<Item> found = BuiltInRegistries.ITEM.getOptional(item);
            return found.map(value -> new ItemStack(value, count)).orElse(ItemStack.EMPTY);
        }
    }

    /** The file content: the id comes from the file name. */
    public record Body(String input, int count, int energy, int duration, String research, List<Output> outputs) {
        public static final Codec<Body> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("input").forGetter(Body::input),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Body::count),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("energy", 20_000).forGetter(Body::energy),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration", 200).forGetter(Body::duration),
                Codec.STRING.optionalFieldOf("research", RANDOM).forGetter(Body::research),
                Output.CODEC.listOf().optionalFieldOf("outputs", List.of()).forGetter(Body::outputs)
        ).apply(instance, Body::new));
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (input.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(input.substring(1));
            return tag != null && stack.is(TagKey.<Item>create(Registries.ITEM, tag));
        }
        ResourceLocation wanted = ResourceLocation.tryParse(input);
        return wanted != null && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(wanted);
    }

    public boolean isRandom() {
        return RANDOM.equals(research);
    }

    /** The fixed research of this decoding, null for a random one or an invalid id. */
    @Nullable
    public ResourceLocation fixedResearch() {
        return isRandom() ? null : ResourceLocation.tryParse(research);
    }
}
