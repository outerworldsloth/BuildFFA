package james.cyflixel.buildffa.cosmetic;

import java.util.Locale;

public enum CosmeticType {

    KILL_EFFECT("Kill Effect"),
    TRAIL("Trail");

    private final String title;

    CosmeticType(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }

    public static CosmeticType parse(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
