package fr.galacticscience.gscore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.galacticscience.gscore.worldgen.SpawnZone;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * Keeps the structures of every mod away from the place where players start (see {@link SpawnZone}). The generator calls
 * {@code tryGenerateStructure} once per structure it wants to start on a chunk; answering false is what it does itself when a
 * structure has no valid place, so a set with several structures falls back on the next one. {@code /place structure} and the
 * structures already in the world do not go through here.
 */
@Mixin(value = ChunkGenerator.class, remap = false)
public abstract class ChunkGeneratorMixin {
    @Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true, remap = false)
    private void gscore$spawnZone(StructureSet.StructureSelectionEntry entry, StructureManager structures, RegistryAccess registries,
            RandomState random, StructureTemplateManager templates, long seed, ChunkAccess chunk, ChunkPos pos, SectionPos section,
            CallbackInfoReturnable<Boolean> cir) {
        if (SpawnZone.blocks((ChunkGenerator) (Object) this, entry.structure(), pos)) {
            cir.setReturnValue(false);
        }
    }
}
