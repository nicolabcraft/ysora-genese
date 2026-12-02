package fr.galacticscience.gscore.side;

/** What a face of a machine does for one kind of thing (items, fluids or energy). The order is the order of the two bits that are saved. */
public enum SideMode {
    /** Nothing goes through: the face exposes no capability. */
    OFF,
    /** Pipes and cables can put things in. */
    INPUT,
    /** Pipes and cables can take things out, and the machine pushes them out by itself into what touches the face. */
    OUTPUT,
    /** Both ways, but the machine never pushes by itself. */
    BOTH;

    public boolean canInsert() {
        return this == INPUT || this == BOTH;
    }

    public boolean canExtract() {
        return this == OUTPUT || this == BOTH;
    }

    /** True for the single direction output, which ejects by itself. */
    public boolean ejects() {
        return this == OUTPUT;
    }

    /** The bit of this mode in a mask of allowed modes. */
    public int bit() {
        return 1 << ordinal();
    }

    public static SideMode byId(int id) {
        return values()[id & 3];
    }
}
