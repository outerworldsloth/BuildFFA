package james.cyflixel.buildffa.data;

/** Rating divisions shown in the BuildFFA lobby and player statistics. */
public enum Rank {
    // Colours sampled from the reference screenshot: Newbie/Gold gold (&6), Bronze yellow (&e),
    // Metal dark purple (&5), Emerald dark green (&2), Ruby dark red (&4). All names are bold.
    NEWBIE(0, "&6&lNewbie"), BRONZE_I(100, "&e&lBronze I"), BRONZE_II(300, "&e&lBronze II"),
    BRONZE_III(850, "&e&lBronze III"), METAL_I(2100, "&5&lMetal I"), METAL_II(3450, "&5&lMetal II"),
    METAL_III(5200, "&5&lMetal III"), GOLD_I(7500, "&6&lGold I"), GOLD_II(10000, "&6&lGold II"),
    GOLD_III(14500, "&6&lGold III"), EMERALD_I(18000, "&2&lEmerald I"), EMERALD_II(23000, "&2&lEmerald II"),
    EMERALD_III(28000, "&2&lEmerald III"), RUBY(35000, "&4&lRuby");

    private final int minimum;
    private final String display;
    Rank(int minimum, String display) { this.minimum = minimum; this.display = display; }
    public int minimum() { return minimum; }
    public String display() { return display; }
    /** One line of the Division Leaderboard hologram, e.g. {@code &67500+ &frating &f- &6&lGold I}. */
    public String divisionLine() { return "&6" + minimum + "+ &frating &f- " + display; }
    public static Rank fromRating(int rating) {
        Rank result = NEWBIE;
        for (Rank rank : values()) if (rating >= rank.minimum) result = rank;
        return result;
    }
}
