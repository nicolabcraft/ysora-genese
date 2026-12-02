package fr.galacticscience.gscore.side;

import static fr.galacticscience.gscore.side.SideChannel.ENERGY;
import static fr.galacticscience.gscore.side.SideChannel.FLUID;
import static fr.galacticscience.gscore.side.SideChannel.ITEM;
import static fr.galacticscience.gscore.side.SideMode.BOTH;
import static fr.galacticscience.gscore.side.SideMode.INPUT;
import static fr.galacticscience.gscore.side.SideMode.OFF;
import static fr.galacticscience.gscore.side.SideMode.OUTPUT;

/** The configurable faces of each machine. The defaults are what the machines did before the faces could be set. */
public final class MachineSides {
    /** Energy out of every face (cables pull it), no item handler at all. Items can be allowed to put a shard in or take the spent one out. */
    public static final SideSpec HARVESTER = new SideSpec(false)
            .with(ITEM, OFF, INPUT, OUTPUT, BOTH)
            .with(ENERGY, OUTPUT, OFF);

    /** Energy in everywhere, oxygen pushed out of every face. */
    public static final SideSpec COLLECTOR = new SideSpec(false)
            .with(FLUID, OUTPUT, OFF)
            .with(ENERGY, INPUT, OFF);

    /** Fragments in and results out through the same faces, energy in. Turns with the block. */
    public static final SideSpec DECODER = new SideSpec(true)
            .with(ITEM, BOTH, OFF, INPUT, OUTPUT)
            .with(ENERGY, INPUT, OFF);

    /** The hold takes what the stage asks for and gives nothing back, energy in. */
    public static final SideSpec CORE = new SideSpec(false)
            .with(ITEM, INPUT, OFF)
            .with(ENERGY, INPUT, OFF);

    private MachineSides() {
    }
}
