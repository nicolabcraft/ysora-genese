package fr.galacticscience.gscore.oxygen;

import fr.galacticscience.gscore.side.SideAccess;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModCreativeTabs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks, items and block entities of the oxygen system. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class OxygenRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(GsCore.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GsCore.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GsCore.MOD_ID);

    public static final DeferredBlock<OxygenCollectorBlock> OXYGEN_COLLECTOR = BLOCKS.registerBlock("oxygen_collector",
            OxygenCollectorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(3.0F, 8.0F)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<StellarHarvesterBlock> STELLAR_HARVESTER = BLOCKS.registerBlock("stellar_harvester",
            StellarHarvesterBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(3.5F, 10.0F)
                    .lightLevel(state -> state.getValue(StellarHarvesterBlock.LIT) ? 10 : 0)
                    .sound(SoundType.METAL));

    /** The alarm lamp of a base: flashes while the air zone of its room is in alert (see {@link AirZones}). */
    public static final DeferredBlock<AlarmLampBlock> ALARM_LAMP = BLOCKS.registerBlock("alarm_lamp",
            AlarmLampBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .noOcclusion()
                    .strength(1.5F, 6.0F)
                    .lightLevel(AlarmLampBlock::light)
                    .sound(SoundType.METAL));

    /** The oxygen screen of a base: the air of its room in percent and a gauge, amber when low, red and flashing in a leak (see {@link AirZones}). */
    public static final DeferredBlock<OxygenScreenBlock> OXYGEN_SCREEN = BLOCKS.registerBlock("oxygen_screen",
            OxygenScreenBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .noOcclusion()
                    .strength(1.5F, 6.0F)
                    .lightLevel(state -> 5)
                    .sound(SoundType.METAL));

    public static final DeferredItem<BlockItem> OXYGEN_COLLECTOR_ITEM = ITEMS.registerItem("oxygen_collector",
            properties -> new TooltipBlockItem(OXYGEN_COLLECTOR.get(), properties, "tooltip.gscore.oxygen_collector", 3));
    public static final DeferredItem<BlockItem> STELLAR_HARVESTER_ITEM = ITEMS.registerItem("stellar_harvester",
            properties -> new TooltipBlockItem(STELLAR_HARVESTER.get(), properties, "tooltip.gscore.stellar_harvester", 3));

    public static final DeferredItem<BlockItem> ALARM_LAMP_ITEM = ITEMS.registerItem("alarm_lamp",
            properties -> new TooltipBlockItem(ALARM_LAMP.get(), properties, "tooltip.gscore.alarm_lamp", 2));

    public static final DeferredItem<BlockItem> OXYGEN_SCREEN_ITEM = ITEMS.registerItem("oxygen_screen",
            properties -> new TooltipBlockItem(OXYGEN_SCREEN.get(), properties, "tooltip.gscore.oxygen_screen", 2));

    /** Number of durability steps of the bar of a Star Shard. */
    public static final int SHARD_STEPS = 1000;
    public static final DeferredItem<StellarShardItem> STELLAR_SHARD = ITEMS.registerItem("stellar_shard",
            properties -> new StellarShardItem(properties.durability(SHARD_STEPS).rarity(Rarity.RARE).fireResistant()));
    public static final DeferredItem<Item> DEAD_STAR_SHARD = ITEMS.registerSimpleItem("dead_star_shard", new Item.Properties());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OxygenCollectorBlockEntity>> OXYGEN_COLLECTOR_BE =
            BLOCK_ENTITIES.register("oxygen_collector", () ->
                    BlockEntityType.Builder.of(OxygenCollectorBlockEntity::new, OXYGEN_COLLECTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StellarHarvesterBlockEntity>> STELLAR_HARVESTER_BE =
            BLOCK_ENTITIES.register("stellar_harvester", () ->
                    BlockEntityType.Builder.of(StellarHarvesterBlockEntity::new, STELLAR_HARVESTER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlarmLampBlockEntity>> ALARM_LAMP_BE =
            BLOCK_ENTITIES.register("alarm_lamp", () ->
                    BlockEntityType.Builder.of(AlarmLampBlockEntity::new, ALARM_LAMP.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OxygenScreenBlockEntity>> OXYGEN_SCREEN_BE =
            BLOCK_ENTITIES.register("oxygen_screen", () ->
                    BlockEntityType.Builder.of(OxygenScreenBlockEntity::new, OXYGEN_SCREEN.get()).build(null));

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        OxygenAttachments.ATTACHMENTS.register(modBus);
        OxygenSounds.SOUNDS.register(modBus);
    }

    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, OXYGEN_COLLECTOR_BE.get(),
                (collector, side) -> SideAccess.fluids(collector.getTank(), collector, side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, OXYGEN_COLLECTOR_BE.get(),
                (collector, side) -> SideAccess.energy(collector.getEnergy(), collector, side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, STELLAR_HARVESTER_BE.get(),
                (harvester, side) -> SideAccess.energy(harvester.getEnergyView(), harvester, side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, STELLAR_HARVESTER_BE.get(),
                (harvester, side) -> SideAccess.items(harvester.getShardItems(), harvester, side));
    }

    @SubscribeEvent
    public static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModCreativeTabs.MAIN.getKey())) {
            event.accept(OXYGEN_COLLECTOR_ITEM.get());
            event.accept(STELLAR_HARVESTER_ITEM.get());
            event.accept(ALARM_LAMP_ITEM.get());
            event.accept(OXYGEN_SCREEN_ITEM.get());
            event.accept(STELLAR_SHARD.get());
            event.accept(DEAD_STAR_SHARD.get());
        }
    }

    private OxygenRegistry() {
    }
}
