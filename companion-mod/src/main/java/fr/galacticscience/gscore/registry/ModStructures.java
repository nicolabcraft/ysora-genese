package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.archive.ArchitectRuinStructure;
import fr.galacticscience.gscore.civilization.CivilizationPiece;
import fr.galacticscience.gscore.civilization.CivilizationStructure;
import fr.galacticscience.gscore.civilization.EntrancePiece;
import fr.galacticscience.gscore.colony.ColonyPiece;
import fr.galacticscience.gscore.colony.ColonyStructure;
import fr.galacticscience.gscore.civilization.ShaftPiece;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Worldgen registrations of the mod: the ruins of the Architects, the underground civilizations and the domed colonies. */
public final class ModStructures {
    public static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, GsCore.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, GsCore.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<ArchitectRuinStructure>> ARCHITECT_RUIN =
            TYPES.register("architect_ruin", () -> () -> ArchitectRuinStructure.CODEC);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> ARCHITECT_RUIN_PIECE =
            PIECES.register("architect_ruin", () -> (StructurePieceType.ContextlessType) fr.galacticscience.gscore.archive.ArchitectRuinPiece::new);

    public static final DeferredHolder<StructureType<?>, StructureType<CivilizationStructure>> CIVILIZATION =
            TYPES.register("civilization", () -> () -> CivilizationStructure.CODEC);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> CIVILIZATION_PIECE =
            PIECES.register("civilization", () -> (StructurePieceType) (context, tag) ->
                    new CivilizationPiece(context.structureTemplateManager(), tag));

    public static final DeferredHolder<StructurePieceType, StructurePieceType> ENTRANCE_PIECE =
            PIECES.register("civilization_entrance", () -> (StructurePieceType) (context, tag) ->
                    new EntrancePiece(context.structureTemplateManager(), tag));

    public static final DeferredHolder<StructurePieceType, StructurePieceType> SHAFT_PIECE =
            PIECES.register("civilization_shaft", () -> (StructurePieceType.ContextlessType) ShaftPiece::new);

    public static final DeferredHolder<StructureType<?>, StructureType<ColonyStructure>> COLONY =
            TYPES.register("domed_colony", () -> () -> ColonyStructure.CODEC);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> COLONY_PIECE =
            PIECES.register("domed_colony", () -> (StructurePieceType.ContextlessType) ColonyPiece::new);

    public static final DeferredHolder<StructureType<?>, StructureType<fr.galacticscience.gscore.village.VillageStructure>> VILLAGE =
            TYPES.register("village", () -> () -> fr.galacticscience.gscore.village.VillageStructure.CODEC);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> VILLAGE_PIECE =
            PIECES.register("village", () -> (StructurePieceType.ContextlessType) fr.galacticscience.gscore.village.VillagePiece::new);

    private ModStructures() {
    }
}
