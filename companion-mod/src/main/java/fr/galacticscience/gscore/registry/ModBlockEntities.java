package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.core.GenesisCoreBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GsCore.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GenesisCoreBlockEntity>> GENESIS_CORE =
            BLOCK_ENTITIES.register("genesis_core", () ->
                    BlockEntityType.Builder.of(GenesisCoreBlockEntity::new, ModBlocks.GENESIS_CORE.get()).build(null));

    private ModBlockEntities() {
    }
}
