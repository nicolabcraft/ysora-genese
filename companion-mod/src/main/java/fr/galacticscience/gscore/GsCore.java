package fr.galacticscience.gscore;

import fr.galacticscience.gscore.archive.ArchiveConfig;
import fr.galacticscience.gscore.boss.GuardianConfig;
import fr.galacticscience.gscore.client.ClientConfig;
import fr.galacticscience.gscore.engine.EngineConfig;
import fr.galacticscience.gscore.gate.GateConfig;
import fr.galacticscience.gscore.intro.IntroSounds;
import fr.galacticscience.gscore.oxygen.OxygenConfig;
import fr.galacticscience.gscore.oxygen.OxygenRegistry;
import fr.galacticscience.gscore.oxygen.OxygenRules;
import fr.galacticscience.gscore.oxygen.StageCondition;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModCreativeTabs;
import fr.galacticscience.gscore.registry.ModEntities;
import fr.galacticscience.gscore.registry.ModItems;
import fr.galacticscience.gscore.registry.ModMenus;
import fr.galacticscience.gscore.registry.ModProfessions;
import fr.galacticscience.gscore.registry.ModStructures;
import fr.galacticscience.gscore.silence.SilenceConfig;
import fr.galacticscience.gscore.suit.SuitRegistry;
import fr.galacticscience.gscore.vesta.VestaAttachments;
import fr.galacticscience.gscore.vesta.VestaSounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(GsCore.MOD_ID)
public final class GsCore {
    public static final String MOD_ID = "gscore";

    public GsCore(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModProfessions.PROFESSIONS.register(modBus);
        ModStructures.TYPES.register(modBus);
        ModStructures.PIECES.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        OxygenRegistry.register(modBus);
        SuitRegistry.register(modBus);
        StageCondition.register(modBus);
        VestaSounds.SOUNDS.register(modBus);
        VestaAttachments.ATTACHMENTS.register(modBus);
        IntroSounds.SOUNDS.register(modBus);
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(OxygenRules::register));
        container.registerConfig(ModConfig.Type.SERVER, GsConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, GateConfig.SPEC, "gscore-gate-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, GuardianConfig.SPEC, "gscore-boss-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, EngineConfig.SPEC, "gscore-engine-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, SilenceConfig.SPEC, "gscore-silence-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, ArchiveConfig.SPEC, "gscore-archives-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, OxygenConfig.SPEC, "gscore-oxygen-server.toml");
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC, "gscore-client.toml");
    }
}
