package james.cyflixel.buildffa.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

public class TextTest {

    @Test
    public void translatesOnlyValidColourCodes() {
        assertEquals("\u00A7aHello \u00A7lWorld &zx", Text.color("&aHello &lWorld &zx"));
        assertEquals("", Text.color((String) null));
    }

    @Test
    public void stripRemovesBothCodeStyles() {
        assertEquals("HiYo", Text.strip("&aHi\u00A7bYo"));
    }

    @Test
    public void replacesTokens() {
        assertEquals("1-2", Text.replace("{a}-{b}", "a", "1", "b", "2"));
        assertEquals("keep {c}", Text.replace("keep {c}", "a", "1"));
    }

    @Test
    public void oddReplacementPairsAreRejected() {
        try {
            Text.replace("{a}", "a");
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    @Test
    public void formatsNumbers() {
        assertEquals("1,234,567", Text.number(1234567));
        assertEquals("1.00", Text.ratio(1.0));
        assertEquals("10.00", Text.kdr(10, 0));
        assertEquals("1.50", Text.kdr(3, 2));
    }

    @Test
    public void formatsDurations() {
        assertEquals("45s", Text.duration(45));
        assertEquals("3m 05s", Text.duration(185));
        assertEquals("2h 03m", Text.duration(7380));
        assertEquals("0s", Text.duration(-5));
        assertEquals("02:05", Text.clock(125));
        assertEquals("00:00", Text.clock(0));
    }

    @Test
    public void truncates() {
        assertEquals("abc", Text.truncate("abcdef", 3));
        assertEquals("ab", Text.truncate("ab", 3));
    }
}
