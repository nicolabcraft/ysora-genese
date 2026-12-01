package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.archive.ArchitectRuinStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Worldgen registrations of the mod: the structure type and piece type of the ruins of the Architects. */
public final class ModStructures {
    public static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, GsCore.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, GsCore.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<ArchitectRuinStructure>> ARCHITECT_RUIN =
            TYPES.register("architect_ruin", () -> () -> ArchitectRuinStructure.CODEC);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> ARCHITECT_RUIN_PIECE =
            PIECES.register("architect_ruin", () -> (StructurePieceType.ContextlessType) fr.galacticscience.gscore.archive.ArchitectRuinPiece::new);

    private ModStructures() {
    }
}
