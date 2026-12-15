package fr.galacticscience.gscore.suit;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

import fr.galacticscience.gscore.registry.ModCreativeTabs;

/** Registry of the space equipment: the two oxygen tanks, what they hold, the tank slots of the player and the page's menu. */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class SuitRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GsCore.MOD_ID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, GsCore.MOD_ID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, GsCore.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, GsCore.MOD_ID);

    /** Units of oxygen in a tank. Absent means empty. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> OXYGEN = COMPONENTS.registerComponentType("oxygen",
            builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredItem<SuitTankItem> SMALL_TANK = ITEMS.registerItem("small_oxygen_tank",
            properties -> new SuitTankItem(properties, false));
    public static final DeferredItem<SuitTankItem> LARGE_TANK = ITEMS.registerItem("large_oxygen_tank",
            properties -> new SuitTankItem(properties, true));

    /** The tanks the player wears, saved with him and synced to him. Copied to the new body at death; {@link SuitEvents} drops and empties it first when {@code keepInventory} is off. */
    public static final Supplier<AttachmentType<SuitTanks>> TANKS = ATTACHMENTS.register("suit_tanks", () ->
            AttachmentType.builder(() -> new SuitTanks())
                    .serialize(SuitTanks.CODEC)
                    .copyOnDeath()
                    .sync((holder, to) -> holder == to, SuitTanks.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<MenuType<?>, MenuType<SuitMenu>> MENU = MENUS.register("space_equipment", () ->
            IMenuTypeExtension.create((id, inventory, buffer) -> new SuitMenu(id, inventory)));

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        ATTACHMENTS.register(modBus);
        MENUS.register(modBus);
    }

    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new SuitTankFluids(stack),
                SMALL_TANK.get(), LARGE_TANK.get());
    }

    @SubscribeEvent
    public static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModCreativeTabs.MAIN.getKey())) {
            for (Item tank : new Item[] {SMALL_TANK.get(), LARGE_TANK.get()}) {
                event.accept(tank);
                event.accept(SuitTankItem.full(tank));
            }
        }
    }

    private SuitRegistry() {
    }
}
