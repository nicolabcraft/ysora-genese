package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.archive.ArchiveCoreBlockEntity;
import fr.galacticscience.gscore.archive.ArchiveGlyphBlock;
import fr.galacticscience.gscore.archive.DecoderBlockEntity;
import fr.galacticscience.gscore.boss.CraterBeaconBlockEntity;
import fr.galacticscience.gscore.core.GenesisCoreBlockEntity;
import fr.galacticscience.gscore.engine.StellarEngineCoreBlockEntity;
import fr.galacticscience.gscore.gate.GateControllerBlockEntity;
import fr.galacticscience.gscore.terraform.TerraformingPylonBlockEntity;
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

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TerraformingPylonBlockEntity>> TERRAFORMING_PYLON =
            BLOCK_ENTITIES.register("terraforming_pylon", () ->
                    BlockEntityType.Builder.of(TerraformingPylonBlockEntity::new, ModBlocks.TERRAFORMING_PYLON.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GateControllerBlockEntity>> GATE_CONTROLLER =
            BLOCK_ENTITIES.register("gate_controller", () ->
                    BlockEntityType.Builder.of(GateControllerBlockEntity::new, ModBlocks.GATE_CONTROLLER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CraterBeaconBlockEntity>> CRATER_BEACON =
            BLOCK_ENTITIES.register("crater_beacon", () ->
                    BlockEntityType.Builder.of(CraterBeaconBlockEntity::new, ModBlocks.CRATER_BEACON.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StellarEngineCoreBlockEntity>> STELLAR_ENGINE_CORE =
            BLOCK_ENTITIES.register("stellar_engine_core", () ->
                    BlockEntityType.Builder.of(StellarEngineCoreBlockEntity::new, ModBlocks.STELLAR_ENGINE_CORE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArchiveCoreBlockEntity>> ARCHIVE_CORE =
            BLOCK_ENTITIES.register("archive_core", () ->
                    BlockEntityType.Builder.of(ArchiveCoreBlockEntity::new, ModBlocks.ARCHIVE_CORE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArchiveGlyphBlock.Entity>> ARCHIVE_GLYPH =
            BLOCK_ENTITIES.register("archive_glyph", () ->
                    BlockEntityType.Builder.of(ArchiveGlyphBlock.Entity::new, ModBlocks.ARCHIVE_GLYPH.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DecoderBlockEntity>> DECODER =
            BLOCK_ENTITIES.register("decoder", () ->
                    BlockEntityType.Builder.of(DecoderBlockEntity::new, ModBlocks.DECODER.get()).build(null));

    private ModBlockEntities() {
    }
}
