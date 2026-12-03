package fr.galacticscience.gscore.registry;

import com.google.common.collect.ImmutableSet;

import fr.galacticscience.gscore.GsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The two jobs of the people of Ysora: the survivors of the Meridian and the Watchers. They have no work station and are never
 * given to a villager on its own (no job site accepts them): the structures hand them out. The client looks the skin up by the
 * name of the profession ({@code textures/entity/villager/profession/survivor.png} and {@code watcher.png}), so the merchants
 * wear a worn space suit instead of the apron of a vanilla trade.
 */
public final class ModProfessions {
    public static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION,
            GsCore.MOD_ID);

    public static final DeferredHolder<VillagerProfession, VillagerProfession> SURVIVOR = PROFESSIONS.register("survivor",
            () -> new VillagerProfession("survivor", holder -> false, holder -> false, ImmutableSet.of(), ImmutableSet.of(), null));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> WATCHER = PROFESSIONS.register("watcher",
            () -> new VillagerProfession("watcher", holder -> false, holder -> false, ImmutableSet.of(), ImmutableSet.of(), null));

    private ModProfessions() {
    }
}
