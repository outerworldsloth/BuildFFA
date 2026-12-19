package james.cyflixel.buildffa.data;

/** One row of a leaderboard. */
public final class TopEntry {

    private final String name;
    private final double value;

    public TopEntry(String name, double value) {
        this.name = name;
        this.value = value;
    }

    public String name() {
        return name;
    }

    public double value() {
        return value;
    }
}
