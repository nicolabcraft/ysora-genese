package fr.galacticscience.gscore.civilization;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.registry.ModEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class CivilizationEvents {
    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.VAULT_WARDEN.get(), VaultWarden.createAttributes().build());
    }

    /**
     * The merchants of the structures generated before the suits (a toolsmith or a librarian with a gscore name) put on the
     * suit of their people when they load.
     */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Villager villager)) {
            return;
        }
        Component name = villager.getCustomName();
        if (name == null || !(name.getContents() instanceof TranslatableContents translatable)) {
            return;
        }
        boolean watcher = translatable.getKey().equals("entity.gscore.civ.watcher");
        if (!watcher && !translatable.getKey().equals("entity.gscore.civ.survivor")) {
            return;
        }
        var wanted = CivilizationMobs.profession(watcher);
        if (villager.getVillagerData().getProfession() != wanted) {
            villager.setVillagerData(villager.getVillagerData().setProfession(wanted));
        }
    }

    private CivilizationEvents() {
    }
}
