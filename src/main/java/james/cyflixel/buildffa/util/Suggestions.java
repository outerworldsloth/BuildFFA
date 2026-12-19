package james.cyflixel.buildffa.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * "Did you mean" support. Uses the optimal string alignment distance, which
 * treats a swap of two neighbouring characters as a single edit, so typos such
 * as {@code bulid} still resolve to {@code build}.
 */
public final class Suggestions {

    private Suggestions() {
    }

    public static List<String> closest(String input, Collection<String> candidates, int limit) {
        if (input == null || input.isEmpty() || limit <= 0) {
            return Collections.emptyList();
        }
        String needle = input.toLowerCase(Locale.ROOT);
        int threshold = Math.max(2, needle.length() / 3);

        List<Scored> scored = new ArrayList<>();
        for (String candidate : candidates) {
            String hay = candidate.toLowerCase(Locale.ROOT);
            int score = distance(needle, hay);
            if (needle.length() >= 2 && hay.contains(needle)) {
                score = Math.min(score, 1);
            }
            if (score <= threshold) {
                scored.add(new Scored(candidate, score));
            }
        }

        Collections.sort(scored);
        List<String> result = new ArrayList<>();
        for (Scored s : scored) {
            if (result.size() >= limit) {
                break;
            }
            result.add(s.value);
        }
        return result;
    }

    static int distance(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) {
            d[i][0] = i;
        }
        for (int j = 0; j <= b.length(); j++) {
            d[0][j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int best = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost);
                if (i > 1 && j > 1
                        && a.charAt(i - 1) == b.charAt(j - 2)
                        && a.charAt(i - 2) == b.charAt(j - 1)) {
                    best = Math.min(best, d[i - 2][j - 2] + 1);
                }
                d[i][j] = best;
            }
        }
        return d[a.length()][b.length()];
    }

    private static final class Scored implements Comparable<Scored> {
        private final String value;
        private final int score;

        private Scored(String value, int score) {
            this.value = value;
            this.score = score;
        }

        @Override
        public int compareTo(Scored other) {
            int byScore = Integer.compare(score, other.score);
            return byScore != 0 ? byScore : value.compareToIgnoreCase(other.value);
        }
    }
}
