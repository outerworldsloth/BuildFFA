package james.cyflixel.buildffa.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Small string helpers shared across the plugin. Deliberately free of Bukkit
 * types so they can be unit tested without a server.
 */
public final class Text {

    private static final String COLOR_CODES = "0123456789AaBbCcDdEeFfKkLlMmNnOoRr";
    private static final char SECTION = '\u00A7';

    private Text() {
    }

    /** Translates {@code &} colour codes to section-sign colour codes. */
    public static String color(String input) {
        if (input == null) {
            return "";
        }
        char[] chars = input.toCharArray();
        for (int i = 0; i < chars.length - 1; i++) {
            if (chars[i] == '&' && COLOR_CODES.indexOf(chars[i + 1]) > -1) {
                chars[i] = SECTION;
                chars[i + 1] = Character.toLowerCase(chars[i + 1]);
            }
        }
        return new String(chars);
    }

    public static List<String> color(List<String> input) {
        List<String> out = new ArrayList<>(input.size());
        for (String line : input) {
            out.add(color(line));
        }
        return out;
    }

    /** Removes both {@code &} and section-sign colour codes. */
    public static String strip(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if ((c == '&' || c == SECTION) && i + 1 < input.length()
                    && COLOR_CODES.indexOf(input.charAt(i + 1)) > -1) {
                i++;
                continue;
            }
            out.append(c);
        }
        return out.toString();
    }

    /**
     * Replaces {@code {key}} tokens. Pairs are passed as key, value, key, value...
     */
    public static String replace(String template, String... pairs) {
        if (pairs.length % 2 != 0) {
            throw new IllegalArgumentException("Replacement pairs must be key/value");
        }
        String out = template;
        for (int i = 0; i < pairs.length; i += 2) {
            out = out.replace("{" + pairs[i] + "}", String.valueOf(pairs[i + 1]));
        }
        return out;
    }

    public static String number(long value) {
        return String.format(Locale.US, "%,d", value);
    }

    public static String ratio(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    public static String kdr(int kills, int deaths) {
        return ratio(deaths == 0 ? kills : (double) kills / deaths);
    }

    /** Human readable duration such as {@code 45s}, {@code 3m 05s} or {@code 2h 03m}. */
    public static String duration(long totalSeconds) {
        long seconds = Math.max(0, totalSeconds);
        if (seconds < 60) {
            return seconds + "s";
        }
        if (seconds < 3600) {
            return (seconds / 60) + "m " + pad(seconds % 60) + "s";
        }
        return (seconds / 3600) + "h " + pad((seconds % 3600) / 60) + "m";
    }

    /** Clock style {@code mm:ss}. */
    public static String clock(long totalSeconds) {
        long seconds = Math.max(0, totalSeconds);
        return pad(seconds / 60) + ":" + pad(seconds % 60);
    }

    public static String truncate(String input, int max) {
        if (input == null || input.length() <= max) {
            return input;
        }
        return input.substring(0, max);
    }

    public static String join(Iterable<String> parts, String separator) {
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (out.length() > 0) {
                out.append(separator);
            }
            out.append(part);
        }
        return out.toString();
    }

    private static String pad(long value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }
}
