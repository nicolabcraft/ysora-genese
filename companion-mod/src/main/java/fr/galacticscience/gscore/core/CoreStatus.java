package fr.galacticscience.gscore.core;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.api.GenesisStage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Builds the chat lines shown when a player right clicks the Genesis Core. */
final class CoreStatus {

    static List<Component> describe(int stage, @Nullable StageRequirement next, List<ItemStack> stored,
                                    int energyStored, int progress) {
        if (stage >= GenesisStage.MAX) {
            return List.of(Component.translatable("message.gscore.core.complete").withStyle(ChatFormatting.GREEN));
        }
        int target = stage + 1;
        if (next == null) {
            return List.of(Component.translatable("message.gscore.core.no_requirement", target)
                    .withStyle(ChatFormatting.RED));
        }
        if (progress > 0) {
            int percent = Math.min(99, progress * 100 / Math.max(1, next.duration()));
            return List.of(Component.translatable("message.gscore.core.running", target, GenesisStage.displayName(target), percent)
                    .withStyle(ChatFormatting.AQUA));
        }

        List<Component> lines = new ArrayList<>();
        int[] missing = next.missing(stored);
        for (int entry = 0; entry < missing.length; entry++) {
            if (missing[entry] > 0) {
                lines.add(Component.translatable("message.gscore.core.missing_item", missing[entry],
                        ingredientName(next.items().get(entry).ingredient())));
            }
        }
        int missingEnergy = next.energy() - energyStored;
        if (missingEnergy > 0) {
            lines.add(Component.translatable("message.gscore.core.missing_energy", missingEnergy));
        }
        if (lines.isEmpty()) {
            return List.of(Component.translatable("message.gscore.core.ready", target, GenesisStage.displayName(target))
                    .withStyle(ChatFormatting.GREEN));
        }
        List<Component> result = new ArrayList<>();
        result.add(Component.translatable("message.gscore.core.missing_header", target, GenesisStage.displayName(target))
                .withStyle(ChatFormatting.YELLOW));
        result.addAll(lines);
        return result;
    }

    private static Component ingredientName(Ingredient ingredient) {
        ItemStack[] options = ingredient.getItems();
        if (options.length == 0) {
            return Component.literal("?");
        }
        Component name = options[0].getHoverName();
        return options.length > 1 ? Component.translatable("message.gscore.core.or_equivalent", name) : name;
    }

    private CoreStatus() {
    }
}
