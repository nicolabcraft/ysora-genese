package fr.galacticscience.gscore.archive;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.galacticscience.gscore.api.GenesisStage;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * One research, loaded from {@code data/<namespace>/gscore/research/<path>.json}. The id is {@code <namespace>:<path>}.
 * Everything that hangs on the id is derived from it, so a pack only writes the JSON, the lang keys and one advancement:
 * <ul>
 * <li>title and description: {@code research.<namespace>.<path>.title} and {@code .description} ({@code /} becomes {@code .});</li>
 * <li>advancement granted when it is known: {@code <namespace>:research/<path>};</li>
 * <li>item tag of the locked items: {@code <namespace>:requires_research/<path>}.</li>
 * </ul>
 */
public record ResearchDefinition(ResourceLocation id, int minStage, List<ResourceLocation> requires) {
    /** The file content: the id comes from the file name. */
    public record Body(int minStage, List<ResourceLocation> requires) {
        public static final Codec<Body> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(GenesisStage.MIN, GenesisStage.MAX).optionalFieldOf("min_stage", 0).forGetter(Body::minStage),
                ResourceLocation.CODEC.listOf().optionalFieldOf("requires", List.of()).forGetter(Body::requires)
        ).apply(instance, Body::new));
    }

    private String dotted() {
        return id.getNamespace() + "." + id.getPath().replace('/', '.');
    }

    public String titleKey() {
        return "research." + dotted() + ".title";
    }

    public String descriptionKey() {
        return "research." + dotted() + ".description";
    }

    public Component title() {
        return Component.translatable(titleKey());
    }

    public ResourceLocation advancementId() {
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "research/" + id.getPath());
    }

    public TagKey<Item> lockTag() {
        return TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "requires_research/" + id.getPath()));
    }
}
