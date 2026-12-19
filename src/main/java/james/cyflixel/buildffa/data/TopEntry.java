package james.cyflixel.buildffa.data;

import java.util.UUID;

/** One row of a leaderboard, including the player's stable identity for rank formatting. */
public final class TopEntry {

    private final UUID uuid;
    private final String name;
    private final double value;

    public TopEntry(UUID uuid, String name, double value) {
        this.uuid = uuid;
        this.name = name;
        this.value = value;
    }

    /** Backwards-compatible constructor for callers that do not have a UUID. */
    public TopEntry(String name, double value) {
        this(null, name, value);
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public double value() {
        return value;
    }
}
