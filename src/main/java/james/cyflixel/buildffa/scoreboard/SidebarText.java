package james.cyflixel.buildffa.scoreboard;

/**
 * Splits a sidebar line into the prefix and suffix of a scoreboard team.
 * Minecraft 1.8 limits each half to 16 characters, so a line is cut without
 * breaking a colour code and the active colours are carried into the suffix.
 */
public final class SidebarText {

    public static final int HALF = 16;
    private static final char SECTION = '\u00A7';

    private SidebarText() {
    }

    /** @return a two element array: prefix, suffix. Text beyond 32 characters is dropped. */
    public static String[] split(String line) {
        if (line.length() <= HALF) {
            return new String[]{line, ""};
        }
        int cut = HALF;
        if (line.charAt(cut - 1) == SECTION) {
            cut--;
        }
        String prefix = line.substring(0, cut);
        String rest = lastColors(prefix) + line.substring(cut);

        if (rest.length() > HALF) {
            rest = rest.substring(0, HALF);
            if (rest.charAt(HALF - 1) == SECTION) {
                rest = rest.substring(0, HALF - 1);
            }
        }
        return new String[]{prefix, rest};
    }

    /** The colour and formatting codes still active at the end of {@code text}. */
    static String lastColors(String text) {
        String result = "";
        for (int i = text.length() - 2; i >= 0; i--) {
            if (text.charAt(i) != SECTION) {
                continue;
            }
            char code = Character.toLowerCase(text.charAt(i + 1));
            if ("0123456789abcdefr".indexOf(code) >= 0) {
                return SECTION + String.valueOf(code) + result;
            }
            if ("klmno".indexOf(code) >= 0) {
                result = SECTION + String.valueOf(code) + result;
            }
        }
        return result;
    }
}
