package fr.galacticscience.gscore.registry;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.boss.CraterBeaconBlock;
import fr.galacticscience.gscore.boss.CrumblingRegolithBlock;
import fr.galacticscience.gscore.core.GenesisCoreBlock;
import fr.galacticscience.gscore.gate.GateControllerBlock;
import fr.galacticscience.gscore.gate.GateFrameBlock;
import fr.galacticscience.gscore.gate.GatePortalBlock;
import fr.galacticscience.gscore.terraform.TerraformingPylonBlock;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(GsCore.MOD_ID);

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
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 1200.0F)
                    .lightLevel(state -> 7)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<TerraformingPylonBlock> TERRAFORMING_PYLON = BLOCKS.registerBlock("terraforming_pylon",
            TerraformingPylonBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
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
                    .requiresCorrectToolForDrops()
                    .strength(4.0F, 1200.0F)
                    .lightLevel(state -> state.getValue(CraterBeaconBlock.CHARGING) ? 15 : 8)
                    .sound(SoundType.METAL));

    private ModBlocks() {
    }
}
