package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.menu.CollectorMenu;
import fr.galacticscience.gscore.menu.CoreMenu;
import fr.galacticscience.gscore.menu.DecoderMenu;
import fr.galacticscience.gscore.menu.HarvesterMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The menu types of the machine screens. The block position travels in the opening packet. */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, GsCore.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<HarvesterMenu>> HARVESTER = MENUS.register("stellar_harvester",
            () -> IMenuTypeExtension.create((id, inventory, buffer) -> new HarvesterMenu(id, inventory, buffer.readBlockPos())));

    public static final DeferredHolder<MenuType<?>, MenuType<CollectorMenu>> COLLECTOR = MENUS.register("oxygen_collector",
            () -> IMenuTypeExtension.create((id, inventory, buffer) -> new CollectorMenu(id, inventory, buffer.readBlockPos())));

    public static final DeferredHolder<MenuType<?>, MenuType<DecoderMenu>> DECODER = MENUS.register("decoder",
            () -> IMenuTypeExtension.create((id, inventory, buffer) -> new DecoderMenu(id, inventory, buffer.readBlockPos())));

    public static final DeferredHolder<MenuType<?>, MenuType<CoreMenu>> GENESIS_CORE = MENUS.register("genesis_core",
            () -> IMenuTypeExtension.create((id, inventory, buffer) -> new CoreMenu(id, inventory, buffer.readBlockPos())));

    private ModMenus() {
    }
}
