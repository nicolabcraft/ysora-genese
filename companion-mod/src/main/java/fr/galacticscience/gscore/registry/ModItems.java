package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.core.GenesisCoreItem;
import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GsCore.MOD_ID);

    public static final DeferredItem<BlockItem> REGOLITH = ITEMS.registerSimpleBlockItem(ModBlocks.REGOLITH);
    public static final DeferredItem<BlockItem> REGOLITH_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.REGOLITH_STONE);
    public static final DeferredItem<BlockItem> COBBLED_REGOLITH_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.COBBLED_REGOLITH_STONE);
    public static final DeferredItem<GenesisCoreItem> GENESIS_CORE = ITEMS.registerItem("genesis_core",
            properties -> new GenesisCoreItem(ModBlocks.GENESIS_CORE.get(), properties));
    public static final DeferredItem<BlockItem> TERRAFORMING_PYLON = ITEMS.registerSimpleBlockItem(ModBlocks.TERRAFORMING_PYLON);

    public static final DeferredItem<BlockItem> GATE_FRAME = ITEMS.registerSimpleBlockItem(ModBlocks.GATE_FRAME);
    public static final DeferredItem<BlockItem> GATE_CONTROLLER = ITEMS.registerSimpleBlockItem(ModBlocks.GATE_CONTROLLER);

    private ModItems() {
    }
}
