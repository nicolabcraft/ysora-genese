package fr.galacticscience.gscore.core;

import java.util.function.IntSupplier;

import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * FE buffer that only receives and never gives energy back. The capacity comes from a supplier:
 * what the next stage needs for the Genesis Core, a config value for the terraforming pylons.
 */
public final class GenesisEnergy implements IEnergyStorage {
    private final IntSupplier capacity;
    private final Runnable onChanged;
    private int stored;

    public GenesisEnergy(IntSupplier capacity, Runnable onChanged) {
        this.capacity = capacity;
        this.onChanged = onChanged;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int accepted = Math.min(Math.max(maxReceive, 0), Math.max(capacity.getAsInt() - stored, 0));
        if (accepted > 0 && !simulate) {
            stored += accepted;
            onChanged.run();
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        return Math.min(stored, capacity.getAsInt());
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity.getAsInt();
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return stored < capacity.getAsInt();
    }

    /** Raw stored amount, kept even while no requirement is loaded. */
    public int rawStored() {
        return stored;
    }

    public void setRawStored(int stored) {
        this.stored = Math.max(stored, 0);
    }

    /** Removes {@code amount} FE. Returns false and changes nothing if there is not enough. */
    public boolean consume(int amount) {
        if (getEnergyStored() < amount) {
            return false;
        }
        stored -= amount;
        onChanged.run();
        return true;
    }
}
