package fr.galacticscience.gscore.engine;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.api.GenesisStage;
import fr.galacticscience.gscore.core.DeliveryRequirement;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Builds the chat lines shown when a player right clicks the engine core with an empty hand. */
final class EngineStatus {

    static List<Component> describe(int stage, int earned, int working, EngineStructure.Missing casing,
                                    @Nullable EngineStructure.Missing ring, @Nullable RingRequirement next,
                                    List<ItemStack> stored, int energyDelivered, int progress) {
        int minStage = StellarEngine.minStage();
        List<Component> lines = new ArrayList<>();
        if (stage < minStage) {
            lines.add(Component.translatable("message.gscore.engine.asleep", minStage, GenesisStage.displayName(minStage), stage)
                    .withStyle(ChatFormatting.RED));
            return lines;
        }
        lines.add(Component.translatable("message.gscore.engine.header", working, EngineStructure.RING_COUNT, earned)
                .withStyle(ChatFormatting.GOLD));
        if (!casing.isComplete()) {
            lines.add(missingBlocks("message.gscore.engine.missing_casing", casing, 0).withStyle(ChatFormatting.YELLOW));
            return lines;
        }
        if (earned >= EngineStructure.RING_COUNT) {
            if (working < earned) {
                lines.add(Component.translatable("message.gscore.engine.damaged").withStyle(ChatFormatting.YELLOW));
            } else {
                lines.add(Component.translatable("message.gscore.engine.complete").withStyle(ChatFormatting.GREEN));
            }
            return lines;
        }
        int target = earned + 1;
        lines.add(Component.translatable("message.gscore.engine.next_ring", target, EngineStructure.RING_COUNT)
                .withStyle(ChatFormatting.AQUA));
        if (ring != null && !ring.isComplete()) {
            lines.add(missingBlocks("message.gscore.engine.missing_ring", ring, target).withStyle(ChatFormatting.YELLOW));
        }
        if (next == null) {
            lines.add(Component.translatable("message.gscore.engine.no_requirement", target).withStyle(ChatFormatting.RED));
            return lines;
        }
        if (progress > 0) {
            int percent = Math.min(99, progress * 100 / Math.max(1, next.duration()));
            lines.add(Component.translatable("message.gscore.engine.running", target, percent).withStyle(ChatFormatting.AQUA));
            return lines;
        }
        List<Component> needs = new ArrayList<>();
        int[] missing = next.missing(stored);
        for (int entry = 0; entry < missing.length; entry++) {
            if (missing[entry] > 0) {
                needs.add(Component.translatable("message.gscore.core.missing_item", missing[entry],
                        DeliveryRequirement.ingredientName(next.items().get(entry).ingredient())));
            }
        }
        int missingEnergy = next.energy() - energyDelivered;
        if (missingEnergy > 0) {
            needs.add(Component.translatable("message.gscore.core.missing_energy", missingEnergy));
        }
        if (needs.isEmpty()) {
            if (ring != null && ring.isComplete()) {
                lines.add(Component.translatable("message.gscore.engine.ready", target).withStyle(ChatFormatting.GREEN));
            }
        } else {
            lines.add(Component.translatable("message.gscore.engine.missing_header", target).withStyle(ChatFormatting.YELLOW));
            lines.addAll(needs);
        }
        return lines;
    }

    private static net.minecraft.network.chat.MutableComponent missingBlocks(String key, EngineStructure.Missing missing, int ring) {
        BlockPos first = missing.first();
        return ring == 0
                ? Component.translatable(key, missing.count(), first.getX(), first.getY(), first.getZ())
                : Component.translatable(key, ring, missing.count(), first.getX(), first.getY(), first.getZ());
    }

    private EngineStatus() {
    }
}
