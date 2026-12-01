package fr.galacticscience.gscore.gate;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class GateTags {
    /** Items that attune a controller to a destination: {@code gscore:gate_attunement/<destination>}. */
    public static TagKey<Item> attunement(String destination) {
        return TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "gate_attunement/" + destination));
    }

    private GateTags() {
    }
}
