package fr.galacticscience.gscore.side;

/** The three kinds of things a machine can move through its faces. Each has its own mode per face. */
public enum SideChannel {
    ITEM("item"),
    FLUID("fluid"),
    ENERGY("energy");

    private final String key;

    SideChannel(String key) {
        this.key = key;
    }

    /** Name used in the save file and in the language files. */
    public String key() {
        return key;
    }
}
