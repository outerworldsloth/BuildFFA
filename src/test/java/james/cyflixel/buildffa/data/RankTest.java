package james.cyflixel.buildffa.data;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class RankTest {
    @Test public void usesConfiguredDivisionThresholds() {
        assertEquals(Rank.NEWBIE, Rank.fromRating(0));
        assertEquals(Rank.BRONZE_I, Rank.fromRating(100));
        assertEquals(Rank.BRONZE_II, Rank.fromRating(300));
        assertEquals(Rank.BRONZE_III, Rank.fromRating(850));
        assertEquals(Rank.METAL_I, Rank.fromRating(2100));
        assertEquals(Rank.GOLD_III, Rank.fromRating(14500));
        assertEquals(Rank.EMERALD_III, Rank.fromRating(28000));
        assertEquals(Rank.RUBY, Rank.fromRating(35000));
    }

    @Test public void usesScreenshotColours() {
        assertEquals("&6&lNewbie", Rank.NEWBIE.display());
        assertEquals("&e&lBronze II", Rank.BRONZE_II.display());
        assertEquals("&5&lMetal III", Rank.METAL_III.display());
        assertEquals("&6&lGold III", Rank.GOLD_III.display());
        assertEquals("&2&lEmerald I", Rank.EMERALD_I.display());
        assertEquals("&4&lRuby", Rank.RUBY.display());
        assertEquals("&67500+ &frating &f- &6&lGold I", Rank.GOLD_I.divisionLine());
    }
}
