package fr.galacticscience.gscore.civilization;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import fr.galacticscience.gscore.registry.ModStructures;

/**
 * The room complex of a civilization: an NBT template. The structure blocks in DATA mode are markers, handled by
 * {@link CivilizationMobs#handle}: {@code boss}, {@code echo}, {@code drifter:<type>}, {@code mob:<entity id>},
 * {@code villager:<kind>}, {@code book:<id>:<facing>}. The marker "shaft" is read by {@link CivilizationStructure}.
 */
public class CivilizationPiece extends TemplateStructurePiece {
    private final Rotation rotation;

    public CivilizationPiece(StructureTemplateManager manager, ResourceLocation template, BlockPos pos, Rotation rotation) {
        super(ModStructures.CIVILIZATION_PIECE.get(), 0, manager, template, template.toString(),
                settings(manager.getOrCreate(template), rotation), pos);
        this.rotation = rotation;
    }

    public CivilizationPiece(StructureTemplateManager manager, CompoundTag tag) {
        super(ModStructures.CIVILIZATION_PIECE.get(), tag, manager,
                id -> settings(manager.getOrCreate(id), Rotation.valueOf(tag.getString("Rot"))));
        this.rotation = Rotation.valueOf(tag.getString("Rot"));
    }

    static StructurePlaceSettings settings(StructureTemplate template, Rotation rotation) {
        Vec3i size = template.getSize();
        return new StructurePlaceSettings()
                .setRotation(rotation)
                .setMirror(Mirror.NONE)
                .setRotationPivot(new BlockPos(size.getX() / 2, 0, size.getZ() / 2))
                .setIgnoreEntities(false)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
    }

    /** World position of the first DATA marker of this name, or null. */
    @Nullable
    public BlockPos findMarker(String name) {
        for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(templatePosition, placeSettings, Blocks.STRUCTURE_BLOCK)) {
            CompoundTag nbt = info.nbt();
            if (nbt != null && StructureMode.valueOf(nbt.getString("mode")) == StructureMode.DATA
                    && name.equals(nbt.getString("metadata"))) {
                return info.pos();
            }
        }
        return null;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rot", rotation.name());
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
        if (!box.isInside(pos)) {
            return;
        }
        // markers are not placed (BlockIgnoreProcessor): the cell still holds the terrain
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        if (name.equals("shaft")) {
            return;
        }
        // `level` is the region being generated: entities and blocks go through it, never through the real ServerLevel
        CivilizationMobs.handle(name, pos, level, random, rotation);
    }
}
