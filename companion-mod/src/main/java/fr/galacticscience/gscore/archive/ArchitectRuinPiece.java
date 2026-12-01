package fr.galacticscience.gscore.archive;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import fr.galacticscience.gscore.registry.ModStructures;

/** The single piece of a ruin of the Architects: the room drawn by {@link RuinLayout}. */
public class ArchitectRuinPiece extends StructurePiece {
    private final BlockPos origin;
    private final Rotation rotation;

    public ArchitectRuinPiece(BlockPos origin, Rotation rotation) {
        super(ModStructures.ARCHITECT_RUIN_PIECE.get(), 0, RuinLayout.boundsOf(origin, rotation));
        this.origin = origin;
        this.rotation = rotation;
    }

    public ArchitectRuinPiece(CompoundTag tag) {
        super(ModStructures.ARCHITECT_RUIN_PIECE.get(), tag);
        this.origin = new BlockPos(tag.getInt("OriginX"), tag.getInt("OriginY"), tag.getInt("OriginZ"));
        this.rotation = Rotation.valueOf(tag.getString("Rotation"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("OriginX", origin.getX());
        tag.putInt("OriginY", origin.getY());
        tag.putInt("OriginZ", origin.getZ());
        tag.putString("Rotation", rotation.name());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        RuinLayout.build(level, origin, rotation, chunkBox);
    }
}
