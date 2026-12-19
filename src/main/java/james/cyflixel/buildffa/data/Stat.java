package james.cyflixel.buildffa.data;

import james.cyflixel.buildffa.util.Text;

import java.util.Locale;

/**
 * Statistics that can be ranked. The SQL expression is a compile-time constant
 * and never built from user input.
 */
public enum Stat {

    KILLS("kills", "Kills", "kills", "kills > 0", true),
    DEATHS("deaths", "Deaths", "deaths", "deaths > 0", true),
    ASSISTS("assists", "Assists", "assists", "assists > 0", true),
    COINS("coins", "Coins", "coins", "coins > 0", true),
    KILLSTREAK("killstreak", "Best Killstreak", "best_killstreak", "best_killstreak > 0", true),
    RATING("rating", "Lifetime Rating", "rating", "rating > 0", true),
    KDR("kdr", "K/D Ratio",
            "CAST(kills AS REAL) / (CASE WHEN deaths = 0 THEN 1 ELSE deaths END)", "kills >= 10", false);

    private final String key;
    private final String title;
    private final String expression;
    private final String filter;
    private final boolean settable;

    Stat(String key, String title, String expression, String filter, boolean settable) {
        this.key = key;
        this.title = title;
        this.expression = expression;
        this.filter = filter;
        this.settable = settable;
    }

    /** Lower-case key used in commands and placeholders. */
    public String key() {
        return key;
    }

    public String title() {
        return title;
    }

    public String sqlExpression() {
        return expression;
    }

    public String sqlFilter() {
        return filter;
    }

    /** Whether admins can assign this stat directly. */
    public boolean isSettable() {
        return settable;
    }

    public String format(double value) {
        return this == KDR ? Text.ratio(value) : Text.number((long) value);
    }

    public static Stat fromKey(String key) {
        if (key == null) {
            return null;
        }
        String normalized = key.toLowerCase(Locale.ROOT);
        for (Stat stat : values()) {
            if (stat.key.equals(normalized)) {
                return stat;
            }
        }
        return null;
    }
}
