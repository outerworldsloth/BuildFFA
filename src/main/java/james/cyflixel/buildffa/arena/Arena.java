package james.cyflixel.buildffa.arena;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** A playable map: a world, its spawn points and the vertical limits for building and falling. */
public final class Arena {

    private final String id;
    private final String worldName;
    private String displayName;
    private Material icon = Material.GRASS;
    private int voidY = 0;
    private int maxBuildY = 200;
    private final List<SpawnPoint> spawns = new ArrayList<>();
    private SpawnPoint launchPlatform;
    private int releaseY = -1;
    private int[] platformBounds;

    public Arena(String id, String worldName) {
        this.id = id;
        this.worldName = worldName;
        this.displayName = id;
    }

    public String id() {
        return id;
    }

    public String worldName() {
        return worldName;
    }

    /** The loaded world, or {@code null} if it is not loaded. */
    public World world() {
        return Bukkit.getWorld(worldName);
    }

    public String displayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Material icon() {
        return icon;
    }

    public void setIcon(Material icon) {
        this.icon = icon;
    }

    public int voidY() {
        return voidY;
    }

    public void setVoidY(int voidY) {
        this.voidY = voidY;
    }

    public int maxBuildY() {
        return maxBuildY;
    }

    public void setMaxBuildY(int maxBuildY) {
        this.maxBuildY = maxBuildY;
    }

    public List<SpawnPoint> spawns() {
        return Collections.unmodifiableList(spawns);
    }

    public void addSpawn(SpawnPoint spawn) {
        spawns.add(spawn);
    }

    public void clearSpawns() {
        spawns.clear();
    }

    public SpawnPoint launchPlatform() { return launchPlatform; }
    public void setLaunchPlatform(SpawnPoint point) { this.launchPlatform = point; }
    public int releaseY() { return releaseY; }
    public void setReleaseY(int y) { this.releaseY = y; }
    public boolean hasJumpStart() { return launchPlatform != null && releaseY >= 0; }

    public void setPlatformBounds(int x1, int y1, int z1, int x2, int y2, int z2) {
        platformBounds = new int[] { Math.min(x1,x2), Math.min(y1,y2), Math.min(z1,z2),
                Math.max(x1,x2), Math.max(y1,y2), Math.max(z1,z2) };
    }
    public int[] platformBounds() { return platformBounds == null ? null : platformBounds.clone(); }
    public void clearPlatformBounds() { platformBounds = null; }
    public boolean isInsidePlatform(Location l) {
        if (platformBounds == null || l == null || l.getWorld() == null || !worldName.equals(l.getWorld().getName())) return false;
        return l.getBlockX() >= platformBounds[0] && l.getBlockX() <= platformBounds[3]
                && l.getBlockY() >= platformBounds[1] && l.getBlockY() <= platformBounds[4]
                && l.getBlockZ() >= platformBounds[2] && l.getBlockZ() <= platformBounds[5];
    }

    public boolean isPlayable() {
        return world() != null && !spawns.isEmpty();
    }

    /** A random spawn location, or {@code null} when the arena is not playable. */
    public Location randomSpawn() {
        World world = world();
        if (world == null || spawns.isEmpty()) {
            return null;
        }
        return spawns.get(ThreadLocalRandom.current().nextInt(spawns.size())).at(world);
    }

    /** Whether the location lies within {@code radius} blocks of any spawn point. */
    public boolean isNearSpawn(Location location, int radius) {
        if (radius <= 0) {
            return false;
        }
        List<SpawnPoint> protectedPoints = new ArrayList<>(spawns);
        if (launchPlatform != null) protectedPoints.add(launchPlatform);
        for (SpawnPoint spawn : protectedPoints) {
            if (Math.abs(location.getX() - spawn.x()) <= radius
                    && Math.abs(location.getY() - spawn.y()) <= radius
                    && Math.abs(location.getZ() - spawn.z()) <= radius) {
                return true;
            }
        }
        return false;
    }
}
