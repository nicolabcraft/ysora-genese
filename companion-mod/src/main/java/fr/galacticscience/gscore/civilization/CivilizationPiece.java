package fr.galacticscience.gscore.civilization;

import java.util.ArrayList;
import java.util.List;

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
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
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
    protected final Rotation rotation;

    public CivilizationPiece(StructureTemplateManager manager, ResourceLocation template, BlockPos pos, Rotation rotation) {
        this(ModStructures.CIVILIZATION_PIECE.get(), manager, template, pos, rotation);
    }

    public CivilizationPiece(StructureTemplateManager manager, CompoundTag tag) {
        this(ModStructures.CIVILIZATION_PIECE.get(), manager, tag);
    }

    protected CivilizationPiece(StructurePieceType type, StructureTemplateManager manager, ResourceLocation template, BlockPos pos,
            Rotation rotation) {
        super(type, 0, manager, template, template.toString(), settings(manager.getOrCreate(template), rotation), pos);
        this.rotation = rotation;
    }

    protected CivilizationPiece(StructurePieceType type, StructureTemplateManager manager, CompoundTag tag) {
        super(type, tag, manager, id -> settings(manager.getOrCreate(id), Rotation.valueOf(tag.getString("Rot"))));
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

    /** A DATA marker of the template: where it stands in the world and what it says. */
    public record Marker(BlockPos pos, String text) {
    }

    /**
     * The DATA markers whose text is {@code name} or starts with {@code name:}, in the world (turned with the piece). All of them, whichever
     * chunk is being drawn: {@code postProcess} leaves the box of its chunk in {@code placeSettings}, and the template keeps only the
     * markers inside that box, so asking later (the air of the entrance, the well) would find none or one.
     */
    public List<Marker> markers(String name) {
        List<Marker> out = new ArrayList<>();
        for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(templatePosition, settings(template, rotation), Blocks.STRUCTURE_BLOCK)) {
            CompoundTag nbt = info.nbt();
            if (nbt != null && StructureMode.valueOf(nbt.getString("mode")) == StructureMode.DATA) {
                String text = nbt.getString("metadata");
                if (text.equals(name) || text.startsWith(name + ":")) {
                    out.add(new Marker(info.pos(), text));
                }
            }
        }
        return out;
    }

    /** World position of the first DATA marker of this name, or null. */
    @Nullable
    public BlockPos findMarker(String name) {
        List<Marker> found = markers(name);
        return found.isEmpty() ? null : found.get(0).pos();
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
        if (name.equals("shaft") || name.startsWith("shaft:") || name.equals("air") || name.startsWith("door")) {
            return;
        }
        // `level` is the region being generated: entities and blocks go through it, never through the real ServerLevel
        CivilizationMobs.handle(name, pos, level, random, rotation);
    }
}
