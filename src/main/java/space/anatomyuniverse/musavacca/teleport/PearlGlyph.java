package space.anatomyuniverse.musavacca.teleport;

public enum PearlGlyph {
    G("g"),
    TWO("2"),
    H("h"),
    C("c");

    private static final PearlGlyph[] VALUES = values();
    private final String suffix;

    PearlGlyph(String suffix) {
        this.suffix = suffix;
    }

    public int id() {
        return this.ordinal();
    }

    public String suffix() {
        return this.suffix;
    }

    public static PearlGlyph byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : null;
    }
}
