package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.core.GenesisCoreItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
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

    public static final DeferredItem<BlockItem> CRATER_BEACON = ITEMS.registerSimpleBlockItem(ModBlocks.CRATER_BEACON);
    /** Dropped by the Crater Guardian: what stage 4 asks for. */
    public static final DeferredItem<Item> GUARDIAN_CORE = ITEMS.registerSimpleItem("guardian_core",
            new Item.Properties().rarity(Rarity.RARE).fireResistant().stacksTo(16));

    private ModItems() {
    }
}
