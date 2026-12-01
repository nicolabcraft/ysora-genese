package fr.galacticscience.gscore;

import fr.galacticscience.gscore.archive.ArchiveConfig;
import fr.galacticscience.gscore.boss.GuardianConfig;
import fr.galacticscience.gscore.engine.EngineConfig;
import fr.galacticscience.gscore.gate.GateConfig;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import fr.galacticscience.gscore.registry.ModBlocks;
import fr.galacticscience.gscore.registry.ModCreativeTabs;
import fr.galacticscience.gscore.registry.ModEntities;
import fr.galacticscience.gscore.registry.ModItems;
import fr.galacticscience.gscore.registry.ModStructures;
import fr.galacticscience.gscore.silence.SilenceConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(GsCore.MOD_ID)
public final class GsCore {
    public static final String MOD_ID = "gscore";

    public GsCore(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModStructures.TYPES.register(modBus);
        ModStructures.PIECES.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, GsConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, GateConfig.SPEC, "gscore-gate-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, GuardianConfig.SPEC, "gscore-boss-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, EngineConfig.SPEC, "gscore-engine-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, SilenceConfig.SPEC, "gscore-silence-server.toml");
        container.registerConfig(ModConfig.Type.SERVER, ArchiveConfig.SPEC, "gscore-archives-server.toml");
    }
}
