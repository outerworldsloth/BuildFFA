package james.cyflixel.buildffa.util;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SuggestionsTest {

    private static final List<String> COMMANDS = Arrays.asList("build", "arena", "event", "map", "reload");

    @Test
    public void transpositionCountsAsOneEdit() {
        assertEquals(1, Suggestions.distance("ab", "ba"));
        assertEquals(1, Suggestions.distance("bulid", "build"));
        assertEquals(3, Suggestions.distance("kitten", "sitting"));
    }

    @Test
    public void suggestsClosestMatchFirst() {
        List<String> result = Suggestions.closest("bulid", COMMANDS, 3);
        assertEquals("build", result.get(0));
        assertEquals("arena", Suggestions.closest("arnea", COMMANDS, 3).get(0));
    }

    @Test
    public void matchingIsCaseInsensitive() {
        assertEquals("reload", Suggestions.closest("RELAOD", COMMANDS, 1).get(0));
    }

    @Test
    public void substringsAreSuggested() {
        List<String> result = Suggestions.closest("ar", Arrays.asList("arena", "armor", "build"), 5);
        assertTrue(result.contains("arena"));
        assertTrue(result.contains("armor"));
        assertTrue(!result.contains("build"));
    }

    @Test
    public void unrelatedInputGivesNoSuggestions() {
        assertTrue(Suggestions.closest("xyzxyz", COMMANDS, 3).isEmpty());
    }

    @Test
    public void limitIsRespected() {
        List<String> many = Arrays.asList("map1", "map2", "map3", "map4");
        assertEquals(2, Suggestions.closest("map", many, 2).size());
        assertTrue(Suggestions.closest("map", many, 0).isEmpty());
        assertTrue(Suggestions.closest("", many, 3).isEmpty());
        assertTrue(Suggestions.closest("map", Collections.<String>emptyList(), 3).isEmpty());
    }
}
