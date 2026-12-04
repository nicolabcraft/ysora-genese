package fr.galacticscience.gscore.oxygen;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The brain of an {@link OxygenScreenBlock}. On the server, every {@value #CHECK} ticks it reads what the air zone of its room says
 * ({@link AirZones#readingAround}) and, when that changed, saves it and sends it to the players who see the block. On the client it
 * only keeps the last reading for the renderer, which draws the percentage, the gauge and the flashing by itself from the game time
 * (so the screen flashes in step with the alarm lamps and the light of the room, see {@link AlarmPulse}), with nothing sent between two
 * readings.
 */
public class OxygenScreenBlockEntity extends BlockEntity {
    /** Ticks between two readings of the zones (they change once a second at most). */
    private static final int CHECK = 10;

    /** Oxygen left in the tank in percent, -1 when unknown or when the room is in no zone. */
    private int percent = -1;
    private AirZones.Alert alert = AirZones.Alert.NONE;
    /** True when a zone was found: false shows "no zone" instead of a reading. */
    private boolean zone;
    /** Seconds the tank would last at the present loss, -1 when it holds steady or unknown. */
    private int seconds = -1;

    public OxygenScreenBlockEntity(BlockPos pos, BlockState state) {
        super(OxygenRegistry.OXYGEN_SCREEN_BE.get(), pos, state);
    }

    void serverTick(ServerLevel level, BlockPos pos) {
        // spread the readings over the ticks: a base with many screens does not read them all together
        if (Math.floorMod(level.getGameTime() + pos.hashCode(), CHECK) != 0) {
            return;
        }
        AirZones.Reading reading = AirZones.readingAround(level, pos);
        boolean nextZone = reading != null;
        int nextPercent = reading == null ? -1 : reading.percent();
        AirZones.Alert nextAlert = reading == null ? AirZones.Alert.NONE : reading.alert();
        int nextSeconds = reading == null ? -1 : reading.seconds();
        if (nextZone != zone || nextPercent != percent || nextAlert != alert || nextSeconds != seconds) {
            zone = nextZone;
            percent = nextPercent;
            alert = nextAlert;
            seconds = nextSeconds;
            setChanged();
            level.sendBlockUpdated(pos, getBlockState(), getBlockState(), 2);
        }
    }

    /** True when the room of the screen belongs to an air zone. */
    public boolean hasZone() {
        return zone;
    }

    /** Oxygen left in the tank of the zone, 0 to 100, or -1 when unknown. */
    public int percent() {
        return percent;
    }

    public AirZones.Alert alert() {
        return alert;
    }

    /** Seconds the tank would last at the present loss, or -1. */
    public int seconds() {
        return seconds;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Zone", zone);
        tag.putInt("Percent", percent);
        tag.putInt("Alert", alert.ordinal());
        tag.putInt("Seconds", seconds);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        zone = tag.getBoolean("Zone");
        percent = tag.contains("Percent") ? tag.getInt("Percent") : -1;
        alert = AirZones.Alert.of(tag.getInt("Alert"));
        seconds = tag.contains("Seconds") ? tag.getInt("Seconds") : -1;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
