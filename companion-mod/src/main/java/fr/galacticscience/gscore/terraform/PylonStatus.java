package fr.galacticscience.gscore.terraform;

import java.util.ArrayList;
import java.util.List;

import fr.galacticscience.gscore.GsConfig;
import fr.galacticscience.gscore.api.GenesisStage;
import fr.galacticscience.gscore.engine.StellarEngine;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Builds the chat lines shown when a player right clicks a pylon. */
final class PylonStatus {
    private static final int FIRST_STAGE = 1;

    static List<Component> describe(int stage, int radius, int energyStored) {
        int max = GsConfig.pylonMaxRadius(stage);
        if (max == 0) {
            return List.of(Component.translatable("message.gscore.pylon.asleep", FIRST_STAGE,
                    GenesisStage.displayName(FIRST_STAGE), stage).withStyle(ChatFormatting.RED));
        }
        int cost = StellarEngine.pylonCost(GsConfig.PYLON_ENERGY_PER_OPERATION.get());
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("message.gscore.pylon.radius", Math.min(radius, max), max)
                .withStyle(ChatFormatting.GREEN));
        lines.add(Component.translatable("message.gscore.pylon.energy", energyStored,
                GsConfig.PYLON_ENERGY_CAPACITY.get(), cost).withStyle(ChatFormatting.AQUA));
        if (energyStored < cost) {
            lines.add(Component.translatable("message.gscore.pylon.no_energy").withStyle(ChatFormatting.YELLOW));
        }
        return lines;
    }

    private PylonStatus() {
    }
}
