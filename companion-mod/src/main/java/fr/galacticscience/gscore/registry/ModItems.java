package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.core.GenesisCoreItem;
import fr.galacticscience.gscore.engine.StellarEngineItem;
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

    public static final DeferredItem<StellarEngineItem> STELLAR_ENGINE_CORE = ITEMS.registerItem("stellar_engine_core",
            properties -> new StellarEngineItem(ModBlocks.STELLAR_ENGINE_CORE.get(), properties.rarity(Rarity.EPIC)));
    public static final DeferredItem<BlockItem> STELLAR_CASING = ITEMS.registerSimpleBlockItem(ModBlocks.STELLAR_CASING);
    public static final DeferredItem<BlockItem> STELLAR_RING = ITEMS.registerSimpleBlockItem(ModBlocks.STELLAR_RING);

    /** The blocks of the Silence only exist as items for builders and maps: they are unbreakable in survival. */
    public static final DeferredItem<BlockItem> SILENT_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.SILENT_STONE);
    public static final DeferredItem<BlockItem> SILENT_GLYPH = ITEMS.registerSimpleBlockItem(ModBlocks.SILENT_GLYPH);
    public static final DeferredItem<BlockItem> SILENCE_ALTAR = ITEMS.registerSimpleBlockItem(ModBlocks.SILENCE_ALTAR);

    /** Dropped by the Heart of the Silence: the proof that the star of Ysora burns again. */
    public static final DeferredItem<Item> STAR_HEART = ITEMS.registerSimpleItem("star_heart",
            new Item.Properties().rarity(Rarity.EPIC).fireResistant().stacksTo(16));
    public static final DeferredItem<BlockItem> SILENCE_TROPHY = ITEMS.registerSimpleBlockItem(ModBlocks.SILENCE_TROPHY,
            new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<BlockItem> STELLAR_LANTERN = ITEMS.registerSimpleBlockItem(ModBlocks.STELLAR_LANTERN);
    /** Only the look of the orbs the Heart throws. Not in any tab. */
    public static final DeferredItem<Item> SHADOW_ORB = ITEMS.registerSimpleItem("shadow_orb", new Item.Properties());

    public static final DeferredItem<BlockItem> ARCHIVE_GLYPH = ITEMS.registerSimpleBlockItem(ModBlocks.ARCHIVE_GLYPH);
    public static final DeferredItem<BlockItem> ARCHIVE_CORE = ITEMS.registerSimpleBlockItem(ModBlocks.ARCHIVE_CORE);
    public static final DeferredItem<BlockItem> ARCHIVE_TERMINAL = ITEMS.registerSimpleBlockItem(ModBlocks.ARCHIVE_TERMINAL);
    public static final DeferredItem<BlockItem> DECODER = ITEMS.registerSimpleBlockItem(ModBlocks.DECODER);

    private ModItems() {
    }
}
