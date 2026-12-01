package fr.galacticscience.gscore.core;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.galacticscience.gscore.api.GenesisStage;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * What the Genesis Core needs to reach {@code stage}: items, energy and a countdown.
 * Loaded from {@code data/<namespace>/gscore/genesis_stage/<n>.json}.
 */
public record StageRequirement(int stage, List<ItemRequirement> items, int energy, int duration) {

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

    /**
     * Allocates the stored stacks to the entries in order and returns how many items
     * are still missing for each entry. {@code consumed[i]} receives how many items of
     * stack {@code i} the allocation uses.
     */
    public int[] allocate(List<ItemStack> stored, int[] consumed) {
        int[] available = new int[stored.size()];
        for (int slot = 0; slot < available.length; slot++) {
            available[slot] = stored.get(slot).getCount();
        }
        int[] missing = new int[items.size()];
        for (int entry = 0; entry < missing.length; entry++) {
            ItemRequirement requirement = items.get(entry);
            int needed = requirement.count();
            for (int slot = 0; slot < available.length && needed > 0; slot++) {
                if (available[slot] > 0 && requirement.ingredient().test(stored.get(slot))) {
                    int taken = Math.min(available[slot], needed);
                    available[slot] -= taken;
                    consumed[slot] += taken;
                    needed -= taken;
                }
            }
            missing[entry] = needed;
        }
        return missing;
    }

    public int[] missing(List<ItemStack> stored) {
        return allocate(stored, new int[stored.size()]);
    }

    /** How many items of {@code stack} the core still accepts for this requirement. */
    public int acceptableCount(ItemStack stack, List<ItemStack> stored) {
        int[] missing = missing(stored);
        int accepted = 0;
        for (int entry = 0; entry < missing.length; entry++) {
            if (items.get(entry).ingredient().test(stack)) {
                accepted += missing[entry];
            }
        }
        return accepted;
    }

    public boolean itemsSatisfied(List<ItemStack> stored) {
        for (int missing : missing(stored)) {
            if (missing > 0) {
                return false;
            }
        }
        return true;
    }
}
