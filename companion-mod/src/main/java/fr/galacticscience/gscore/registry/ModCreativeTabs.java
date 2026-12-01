package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.archive.ArchiveGlyphBlock;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GsCore.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + GsCore.MOD_ID))
                    .icon(() -> new ItemStack(ModItems.GENESIS_CORE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.GENESIS_CORE.get());
                        output.accept(ModItems.TERRAFORMING_PYLON.get());
                        output.accept(ModItems.GATE_CONTROLLER.get());
                        output.accept(ModItems.GATE_FRAME.get());
                        output.accept(ModItems.CRATER_BEACON.get());
                        output.accept(ModItems.GUARDIAN_CORE.get());
                        output.accept(ModItems.STELLAR_ENGINE_CORE.get());
                        output.accept(ModItems.STELLAR_CASING.get());
                        output.accept(ModItems.STELLAR_RING.get());
                        output.accept(ModItems.SILENT_STONE.get());
                        output.accept(ModItems.SILENT_GLYPH.get());
                        output.accept(ModItems.SILENCE_ALTAR.get());
                        output.accept(ModItems.STELLAR_LANTERN.get());
                        output.accept(ModItems.STAR_HEART.get());
                        output.accept(ModItems.SILENCE_TROPHY.get());
                        output.accept(ModItems.DECODER.get());
                        for (int symbol = 0; symbol < 4; symbol++) {
                            ItemStack glyph = new ItemStack(ModItems.ARCHIVE_GLYPH.get());
                            glyph.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(ArchiveGlyphBlock.SYMBOL, symbol));
                            output.accept(glyph);
                        }
                        output.accept(ModItems.ARCHIVE_CORE.get());
                        output.accept(ModItems.ARCHIVE_TERMINAL.get());
                        output.accept(ModItems.REGOLITH.get());
                        output.accept(ModItems.REGOLITH_STONE.get());
                        output.accept(ModItems.COBBLED_REGOLITH_STONE.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
