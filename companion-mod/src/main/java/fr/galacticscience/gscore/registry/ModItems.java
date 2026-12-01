package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GsCore.MOD_ID);

    public static final DeferredItem<BlockItem> REGOLITH = ITEMS.registerSimpleBlockItem(ModBlocks.REGOLITH);
    public static final DeferredItem<BlockItem> REGOLITH_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.REGOLITH_STONE);
    public static final DeferredItem<BlockItem> COBBLED_REGOLITH_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.COBBLED_REGOLITH_STONE);
    public static final DeferredItem<BlockItem> GENESIS_CORE = ITEMS.registerSimpleBlockItem(ModBlocks.GENESIS_CORE);

    private ModItems() {
    }
}
