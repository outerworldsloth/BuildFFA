package james.cyflixel.buildffa.arena;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ArenaTest {

    private static Arena arena(int release, int voidY, double spawnY) {
        Arena arena = new Arena("ffa1", "world");
        arena.setVoidY(voidY);
        arena.setReleaseY(release);
        arena.setPlatformBounds(10, 100, 10, -10, 100, -10);
        arena.addSpawn(new SpawnPoint(0.5, spawnY, 0.5, 0f, 0f));
        return arena;
    }

    @Test
    public void boundsAreNormalisedWhenCornersAreGivenInAnyOrder() {
        int[] b = arena(80, 0, 120).platformBounds();
        assertEquals(-10, b[0]);
        assertEquals(10, b[3]);
        assertEquals(-10, b[2]);
        assertEquals(10, b[5]);
    }

    @Test
    public void waitingAreaIncludesHeadroomButNotTheVoidBelow() {
        int[] b = arena(80, 0, 120).platformBounds();
        assertTrue(Arena.boxContains(b, 0, 101, 0));   // standing on the platform
        assertTrue(Arena.boxContains(b, 0, 103, 0));   // jump headroom
        assertFalse(Arena.boxContains(b, 0, 104, 0));  // clearly above
        assertFalse(Arena.boxContains(b, 0, 90, 0));   // fell off, below the area
        assertFalse(Arena.boxContains(b, 11, 101, 0)); // outside horizontally
    }

    @Test
    public void jumpStartNeedsAReleaseHeight() {
        assertTrue(arena(80, 0, 120).hasJumpStart());
        assertFalse(arena(-1, 0, 120).hasJumpStart());
    }

    @Test
    public void consistentArenaHasNoWarnings() {
        assertTrue(arena(80, 0, 120).warningKeys().isEmpty());
    }

    @Test
    public void releaseAtOrBelowVoidIsReported() {
        assertTrue(arena(0, 0, 120).warningKeys().contains("arena.warn-release-below-void"));
    }

    @Test
    public void mainSpawnAtOrBelowReleaseIsReported() {
        assertTrue(arena(80, 0, 64).warningKeys().contains("arena.warn-spawn-below-release"));
    }

    @Test
    public void arenaWithoutJumpStartNeverWarns() {
        assertTrue(arena(-1, 0, 64).warningKeys().isEmpty());
    }
}
