package james.cyflixel.buildffa.config;

import java.util.Locale;

public enum RotationMode {
    /** Pick any other arena at random. */
    RANDOM,
    /** Cycle through arenas in the order they were created. */
    ORDERED,
    /** Players vote for the next arena shortly before the switch. */
    VOTE;

    public static RotationMode parse(String raw, RotationMode fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
