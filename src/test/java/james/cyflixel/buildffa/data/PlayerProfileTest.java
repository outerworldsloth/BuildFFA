package james.cyflixel.buildffa.data;

import james.cyflixel.buildffa.cosmetic.CosmeticType;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PlayerProfileTest {

    @Test
    public void survivesARoundTripThroughARow() {
        PlayerProfile profile = PlayerProfile.create(UUID.randomUUID(), "Steve");
        profile.recordKill();
        profile.recordKill();
        profile.recordKill();
        profile.recordDeath();
        profile.addCoins(50);
        profile.unlockKit("builder");
        profile.unlockKit("archer");
        profile.selectKit("archer");
        profile.unlockCosmetic("flame-trail");
        profile.equip(CosmeticType.TRAIL, "flame-trail");
        Map<Integer, Integer> layout = new HashMap<>();
        layout.put(0, 3);
        layout.put(3, 0);
        profile.setLayout("builder", layout);

        PlayerProfile loaded = PlayerProfile.fromRow(profile.toRow());

        assertEquals("Steve", loaded.name());
        assertEquals(3, loaded.kills());
        assertEquals(1, loaded.deaths());
        assertEquals(3, loaded.bestKillstreak());
        assertEquals(50, loaded.coins());
        assertTrue(loaded.ownsKit("builder"));
        assertTrue(loaded.ownsKit("archer"));
        assertEquals("archer", loaded.selectedKit());
        assertTrue(loaded.ownsCosmetic("flame-trail"));
        assertEquals("flame-trail", loaded.equipped(CosmeticType.TRAIL));
        assertNull(loaded.equipped(CosmeticType.KILL_EFFECT));
        assertEquals(layout, loaded.layout("builder"));
    }

    @Test
    public void currentStreakIsNotPersisted() {
        PlayerProfile profile = PlayerProfile.create(UUID.randomUUID(), "Alex");
        profile.recordKill();
        profile.recordKill();
        assertEquals(2, profile.killstreak());
        assertEquals(0, PlayerProfile.fromRow(profile.toRow()).killstreak());
    }

    @Test
    public void deathResetsTheStreakButKeepsTheBest() {
        PlayerProfile profile = PlayerProfile.create(UUID.randomUUID(), "Alex");
        profile.recordKill();
        profile.recordKill();
        profile.recordDeath();
        profile.recordKill();
        assertEquals(1, profile.killstreak());
        assertEquals(2, profile.bestKillstreak());
    }

    @Test
    public void coinsCannotGoNegative() {
        PlayerProfile profile = PlayerProfile.create(UUID.randomUUID(), "Alex");
        profile.addCoins(10);
        assertFalse(profile.takeCoins(11));
        assertEquals(10, profile.coins());
        assertTrue(profile.takeCoins(10));
        profile.addCoins(-5);
        assertEquals(0, profile.coins());
    }

    @Test
    public void corruptLayoutEntriesAreSkipped() {
        ProfileRow row = new ProfileRow(UUID.randomUUID(), "Alex", 0, 0, 0, 0, 0, 0L,
                "", "", "", "", "builder:0>x,1>2,bad,3>4");
        Map<Integer, Integer> layout = PlayerProfile.fromRow(row).layout("builder");
        assertEquals(2, layout.size());
        assertEquals(Integer.valueOf(2), layout.get(1));
        assertEquals(Integer.valueOf(4), layout.get(3));
    }

    @Test
    public void lockingAKitClearsItAsSelection() {
        PlayerProfile profile = PlayerProfile.create(UUID.randomUUID(), "Alex");
        profile.unlockKit("tank");
        profile.selectKit("tank");
        profile.lockKit("tank");
        assertFalse(profile.ownsKit("tank"));
        assertNull(profile.selectedKit());
    }

    @Test
    public void statLookupAndFormatting() {
        assertEquals(Stat.KDR, Stat.fromKey("KDR"));
        assertNull(Stat.fromKey("nope"));
        assertEquals("1.50", Stat.KDR.format(1.5));
        assertEquals("1,234", Stat.KILLS.format(1234));
    }
}
