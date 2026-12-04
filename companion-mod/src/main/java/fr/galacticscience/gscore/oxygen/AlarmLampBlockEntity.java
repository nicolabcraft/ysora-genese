package fr.galacticscience.gscore.oxygen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The brain of an {@link AlarmLampBlock}, on the server only and with nothing to save: every {@value #CHECK} ticks it asks the air
 * zones ({@link AirZones#alertAround}) which alert its room is in, and every tick it puts the block in the state that the pulse
 * of that alert ({@link AlarmPulse}, from the game time) asks for. A state that is already right is not written, so an idle lamp costs
 * one cheap test per tick. Being a ticker of a loaded chunk, it needs no registry of lamps and resumes by itself after a restart.
 */
public class AlarmLampBlockEntity extends BlockEntity {
    /** Ticks between two questions to the zones (they change once a second at most). */
    private static final int CHECK = 10;

    private AirZones.Alert alert = AirZones.Alert.NONE;

    public AlarmLampBlockEntity(BlockPos pos, BlockState state) {
        super(OxygenRegistry.ALARM_LAMP_BE.get(), pos, state);
    }

    void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        long time = level.getGameTime();
        // spread the questions over the ticks: a base with many lamps does not ask them all together
        if (Math.floorMod(time + pos.hashCode(), CHECK) == 0) {
            alert = AirZones.alertAround(level, pos);
        }
        AlarmLampBlock.Mode mode = AlarmLampBlock.Mode.of(alert);
        boolean lit = mode != AlarmLampBlock.Mode.IDLE
                && (!OxygenConfig.ALARM_LAMPS_BLINK.get() || AlarmPulse.bright(mode.level(), time));
        if (state.getValue(AlarmLampBlock.MODE) != mode || state.getValue(AlarmLampBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(AlarmLampBlock.MODE, mode).setValue(AlarmLampBlock.LIT, lit), Block.UPDATE_CLIENTS);
        }
    }

    /** What the lamp last heard from the zones. */
    public AirZones.Alert alert() {
        return alert;
    }
}
