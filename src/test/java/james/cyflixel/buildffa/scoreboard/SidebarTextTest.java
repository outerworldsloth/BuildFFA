package james.cyflixel.buildffa.scoreboard;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SidebarTextTest {

    @Test
    public void shortLinesStayInThePrefix() {
        String[] parts = SidebarText.split("Kills: 5");
        assertEquals("Kills: 5", parts[0]);
        assertEquals("", parts[1]);
    }

    @Test
    public void colourIsCarriedIntoTheSuffix() {
        String[] parts = SidebarText.split("\u00A76\u00A7lBUILD FFA STATS HERE!!");
        assertEquals("\u00A76\u00A7lBUILD FFA ST", parts[0]);
        assertEquals("\u00A76\u00A7lATS HERE!!", parts[1]);
    }

    @Test
    public void neverSplitsInsideAColourCode() {
        String[] parts = SidebarText.split("abcdefghijklmno\u00A7axyz");
        assertEquals("abcdefghijklmno", parts[0]);
        assertEquals("\u00A7axyz", parts[1]);
    }

    @Test
    public void bothHalvesStayWithinTheLimit() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            text.append(i % 2 == 0 ? "\u00A7a" : "x");
        }
        String[] parts = SidebarText.split(text.toString());
        assertTrue(parts[0].length() <= SidebarText.HALF);
        assertTrue(parts[1].length() <= SidebarText.HALF);
    }

    @Test
    public void lastColorsFindsActiveFormatting() {
        assertEquals("\u00A7a\u00A7l", SidebarText.lastColors("x\u00A7a y\u00A7l z"));
        assertEquals("\u00A7r", SidebarText.lastColors("\u00A7a\u00A7lx\u00A7r"));
        assertEquals("", SidebarText.lastColors("plain"));
    }
}
