package fr.galacticscience.gscore.gate;

import java.util.Locale;
import java.util.function.IntSupplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The three places a gate can be attuned to. Their dimension ids are fixed, their attunement items are tags. */
public enum GateDestination {
    THE_END("the_end", Level.END, GateConfig.MIN_STAGE::get),
    TWILIGHT_FOREST("twilight_forest",
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("twilightforest", "twilight_forest")),
            GateConfig.MIN_STAGE::get),
    THE_NETHER("the_nether", Level.NETHER, GateConfig.NETHER_MIN_STAGE::get);

    private final String id;
    private final ResourceKey<Level> dimension;
    private final IntSupplier requiredStage;
    private final TagKey<Item> attunementTag;

    GateDestination(String id, ResourceKey<Level> dimension, IntSupplier requiredStage) {
        this.id = id;
        this.dimension = dimension;
        this.requiredStage = requiredStage;
        this.attunementTag = GateTags.attunement(id);
    }

    public String id() {
        return id;
    }

    public ResourceKey<Level> dimension() {
        return dimension;
    }

    /** Planet stage needed to open a gate to this destination. Server only: reads the config. */
    public int requiredStage() {
        return requiredStage.getAsInt();
    }

    /** The destination this item attunes a gate to, null for any other item. */
    @Nullable
    public static GateDestination fromItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (GateDestination destination : values()) {
            if (stack.is(destination.attunementTag)) {
                return destination;
            }
        }
        return null;
    }

    @Nullable
    public static GateDestination fromId(String id) {
        String wanted = id.toLowerCase(Locale.ROOT);
        for (GateDestination destination : values()) {
            if (destination.id.equals(wanted)) {
                return destination;
            }
        }
        return null;
    }

    /** Translated name of a dimension: the pack renames them, an unknown one shows its id. */
    public static Component dimensionName(ResourceKey<Level> dimension) {
        ResourceLocation id = dimension.location();
        return Component.translatableWithFallback("gscore.dimension." + id.getNamespace() + "." + id.getPath(), id.toString());
    }
}
