package fr.galacticscience.gscore.engine;

import java.util.function.IntSupplier;

import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Energy of the engine core, one object for every side. It takes FE for the ring that is being activated (up to what that
 * ring asks) and gives FE from a buffer that ring 4 fills every tick. Pipes and cables can use either direction.
 */
public final class StellarEnergy implements IEnergyStorage {
    /** The output buffer holds this many ticks of production. */
    public static final int BUFFER_TICKS = 20;

    private final IntSupplier deliveryCapacity;
    private final IntSupplier outputCapacity;
    private final Runnable onChanged;
    private int delivered;
    private int output;

    public StellarEnergy(IntSupplier deliveryCapacity, IntSupplier outputCapacity, Runnable onChanged) {
        this.deliveryCapacity = deliveryCapacity;
        this.outputCapacity = outputCapacity;
        this.onChanged = onChanged;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int accepted = Math.min(Math.max(maxReceive, 0), Math.max(deliveryCapacity.getAsInt() - delivered, 0));
        if (accepted > 0 && !simulate) {
            delivered += accepted;
            onChanged.run();
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        int given = Math.min(Math.max(maxExtract, 0), output);
        if (given > 0 && !simulate) {
            output -= given;
        }
        return given;
    }

    @Override
    public int getEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, (long) Math.min(delivered, deliveryCapacity.getAsInt()) + output);
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, (long) deliveryCapacity.getAsInt() + outputCapacity.getAsInt());
    }

    @Override
    public boolean canExtract() {
        return output > 0;
    }

    @Override
    public boolean canReceive() {
        return delivered < deliveryCapacity.getAsInt();
    }

    /** FE delivered for the ring being activated. */
    public int delivered() {
        return Math.min(delivered, deliveryCapacity.getAsInt());
    }

    public int rawDelivered() {
        return delivered;
    }

    public void setRawDelivered(int delivered) {
        this.delivered = Math.max(delivered, 0);
    }

    /** FE waiting in the output buffer. */
    public int output() {
        return output;
    }

    public void setOutput(int output) {
        this.output = Math.max(output, 0);
    }

    /** Adds production to the output buffer, up to its capacity. */
    public void produce(int amount) {
        output = (int) Math.min(Math.max(outputCapacity.getAsInt(), 0), (long) output + Math.max(amount, 0));
    }

    /** Removes {@code amount} delivered FE. Returns false and changes nothing if there is not enough. */
    public boolean consumeDelivered(int amount) {
        if (delivered() < amount) {
            return false;
        }
        delivered -= amount;
        onChanged.run();
        return true;
    }
}
