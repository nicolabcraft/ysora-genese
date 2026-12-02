package fr.galacticscience.gscore.side;

import net.minecraft.core.Direction;

/** A block entity whose faces can be configured from its screen. */
public interface SideHost {
    SideConfig getSides();

    /** The way the block looks, which turns the faces. North for a block that has no facing. */
    Direction getFacing();

    /** Called after a face changed: save, and tell pipes and cables to look again. */
    void sidesChanged();
}
