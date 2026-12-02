package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.archive.ArchiveCoreBlock;
import fr.galacticscience.gscore.archive.ArchiveGlyphBlock;
import fr.galacticscience.gscore.archive.ArchiveTerminalBlock;
import fr.galacticscience.gscore.archive.DecoderBlock;
import fr.galacticscience.gscore.boss.CraterBeaconBlock;
import fr.galacticscience.gscore.boss.CrumblingRegolithBlock;
import fr.galacticscience.gscore.core.GenesisCoreBlock;
import fr.galacticscience.gscore.engine.StellarEngineCoreBlock;
import fr.galacticscience.gscore.engine.StellarRingBlock;
import fr.galacticscience.gscore.gate.GateControllerBlock;
import fr.galacticscience.gscore.gate.GateFrameBlock;
import fr.galacticscience.gscore.gate.GatePortalBlock;
import fr.galacticscience.gscore.silence.RiftPortalBlock;
import fr.galacticscience.gscore.silence.SilenceAltarBlock;
import fr.galacticscience.gscore.silence.StellarLanternBlock;
import fr.galacticscience.gscore.terraform.TerraformingPylonBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(GsCore.MOD_ID);

    /** The trophy is a statuette on a plinth, narrower than a cube. */
    private static final VoxelShape TROPHY_SHAPE = Block.box(2, 0, 2, 14, 15, 14);

    public static final DeferredBlock<ColoredFallingBlock> REGOLITH = BLOCKS.registerBlock("regolith",
            props -> new ColoredFallingBlock(new ColorRGBA(0x8A8A8C), props),
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(0.5F)
                    .sound(SoundType.SAND));

    public static final DeferredBlock<Block> REGOLITH_STONE = BLOCKS.registerSimpleBlock("regolith_stone",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.STONE));

    public static final DeferredBlock<Block> COBBLED_REGOLITH_STONE = BLOCKS.registerSimpleBlock("cobbled_regolith_stone",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE));

    public static final DeferredBlock<GenesisCoreBlock> GENESIS_CORE = BLOCKS.registerBlock("genesis_core",
            GenesisCoreBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 1200.0F)
                    .lightLevel(state -> 7)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<TerraformingPylonBlock> TERRAFORMING_PYLON = BLOCKS.registerBlock("terraforming_pylon",
            TerraformingPylonBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(4.0F, 20.0F)
                    .lightLevel(state -> 5)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<GateFrameBlock> GATE_FRAME = BLOCKS.registerBlock("gate_frame",
            GateFrameBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .requiresCorrectToolForDrops()
                    .strength(25.0F, 1200.0F)
                    .lightLevel(state -> state.getValue(GateFrameBlock.LIT) ? 12 : 0)
                    .sound(SoundType.DEEPSLATE_BRICKS));

    public static final DeferredBlock<GateControllerBlock> GATE_CONTROLLER = BLOCKS.registerBlock("gate_controller",
            GateControllerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(25.0F, 1200.0F)
                    .lightLevel(state -> state.getValue(GateControllerBlock.ACTIVE) ? 14 : 3)
                    .sound(SoundType.DEEPSLATE_BRICKS));

    public static final DeferredBlock<GatePortalBlock> GATE_PORTAL = BLOCKS.registerBlock("gate_portal",
            GatePortalBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .noCollission()
                    .noOcclusion()
                    .noLootTable()
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(state -> 11)
                    .pushReaction(PushReaction.BLOCK)
                    .sound(SoundType.GLASS));

    /** One of the four pillars that hold the shell of the Crater Guardian. No drop. */
    public static final DeferredBlock<Block> REGOLITH_PILLAR = BLOCKS.registerSimpleBlock("regolith_pillar",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(3.0F, 4.0F)
                    .lightLevel(state -> 6)
                    .noLootTable()
                    .sound(SoundType.STONE));

    /** Regolith thrown by the Guardian, gone a few seconds after it lands. No drop. */
    public static final DeferredBlock<CrumblingRegolithBlock> CRUMBLING_REGOLITH = BLOCKS.registerBlock("crumbling_regolith",
            CrumblingRegolithBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(0.5F)
                    .noLootTable()
                    .sound(SoundType.SAND));

    public static final DeferredBlock<CraterBeaconBlock> CRATER_BEACON = BLOCKS.registerBlock("crater_beacon",
            CraterBeaconBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(4.0F, 1200.0F)
                    .lightLevel(state -> state.getValue(CraterBeaconBlock.CHARGING) ? 15 : 8)
                    .sound(SoundType.METAL));

    /** Master block of the Stellar Engine, at the middle of its base. */
    public static final DeferredBlock<StellarEngineCoreBlock> STELLAR_ENGINE_CORE = BLOCKS.registerBlock("stellar_engine_core",
            StellarEngineCoreBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(10.0F, 1200.0F)
                    .lightLevel(state -> 12)
                    .sound(SoundType.NETHERITE_BLOCK));

    /** The 9 x 9 base and the pillars of the Stellar Engine. */
    public static final DeferredBlock<Block> STELLAR_CASING = BLOCKS.registerSimpleBlock("stellar_casing",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(8.0F, 1200.0F)
                    .sound(SoundType.NETHERITE_BLOCK));

    /** The blocks of the five rings of the Stellar Engine. */
    public static final DeferredBlock<StellarRingBlock> STELLAR_RING = BLOCKS.registerBlock("stellar_ring",
            StellarRingBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .requiresCorrectToolForDrops()
                    .strength(8.0F, 1200.0F)
                    .lightLevel(state -> state.getValue(StellarRingBlock.LIT) ? 13 : 0)
                    .sound(SoundType.NETHERITE_BLOCK));

    /** The surface of the Rift: above the engine core, and in the return arch of the Silence. */
    public static final DeferredBlock<RiftPortalBlock> RIFT_PORTAL = BLOCKS.registerBlock("rift_portal",
            RiftPortalBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .noCollission()
                    .noOcclusion()
                    .noLootTable()
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(state -> 12)
                    .pushReaction(PushReaction.BLOCK)
                    .sound(SoundType.GLASS));

    /** Dark stone of the Silence. Unbreakable in survival: the arena is a boss fight. */
    public static final DeferredBlock<Block> SILENT_STONE = BLOCKS.registerSimpleBlock("silent_stone",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .sound(SoundType.DEEPSLATE));

    /** Silent stone engraved with an extinguished cyan pattern. A very faint light. */
    public static final DeferredBlock<Block> SILENT_GLYPH = BLOCKS.registerSimpleBlock("silent_glyph",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(state -> 2)
                    .noLootTable()
                    .sound(SoundType.DEEPSLATE));

    /** The altar in the middle of the arena, where the boss of the Silence will be summoned. */
    public static final DeferredBlock<SilenceAltarBlock> SILENCE_ALTAR = BLOCKS.registerBlock("silence_altar",
            SilenceAltarBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .noOcclusion()
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(state -> 5)
                    .noLootTable()
                    .sound(SoundType.DEEPSLATE));

    /** One of the four lanterns on the pillars of the arena. Unbreakable: the fight depends on them. */
    public static final DeferredBlock<StellarLanternBlock> STELLAR_LANTERN = BLOCKS.registerBlock("stellar_lantern",
            StellarLanternBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .noOcclusion()
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(state -> state.getValue(StellarLanternBlock.LIT) ? 15 : 1)
                    .noLootTable()
                    .sound(SoundType.LANTERN));

    /** The trophy of the victories after the end of the story: a decorative block. */
    public static final DeferredBlock<Block> SILENCE_TROPHY = BLOCKS.registerBlock("silence_trophy",
            props -> new Block(props) {
                @Override
                protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
                    return TROPHY_SHAPE;
                }
            },
            BlockBehaviour.Properties.of()
                    .noOcclusion()
                    .mapColor(MapColor.GOLD)
                    .strength(2.0F, 6.0F)
                    .lightLevel(state -> 9)
                    .sound(SoundType.AMETHYST));

    /** An engraved block of the ruins of the Architects, woken in the right order. Unbreakable: the trial is part of the ruin. */
    public static final DeferredBlock<ArchiveGlyphBlock> ARCHIVE_GLYPH = BLOCKS.registerBlock("archive_glyph",
            ArchiveGlyphBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(state -> state.getValue(ArchiveGlyphBlock.LIT) ? 10 : 2)
                    .noLootTable()
                    .sound(SoundType.DEEPSLATE));

    /** The paving stone at the middle of a ruin that remembers how the trial goes. */
    public static final DeferredBlock<ArchiveCoreBlock> ARCHIVE_CORE = BLOCKS.registerBlock("archive_core",
            ArchiveCoreBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(state -> 3)
                    .noLootTable()
                    .sound(SoundType.DEEPSLATE));

    /** Replays an Echo of the Architects. In the vault of a ruin. */
    public static final DeferredBlock<ArchiveTerminalBlock> ARCHIVE_TERMINAL = BLOCKS.registerBlock("archive_terminal",
            ArchiveTerminalBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .noOcclusion()
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(state -> 7)
                    .noLootTable()
                    .sound(SoundType.METAL));

    /** Turns fragments of the Architects into research. */
    public static final DeferredBlock<DecoderBlock> DECODER = BLOCKS.registerBlock("decoder",
            DecoderBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(3.5F, 12.0F)
                    .lightLevel(state -> state.getValue(DecoderBlock.LIT) ? 9 : 2)
                    .sound(SoundType.METAL));

    private ModBlocks() {
    }
}
