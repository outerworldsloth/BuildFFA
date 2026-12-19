package james.cyflixel.buildffa.arena;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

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
    public boolean hasJumpStart() { return (launchPlatform != null || platformBounds != null) && releaseY >= 0; }

    /**
     * Where a player waits before the kit is given: a random <em>safe</em> spot
     * inside the waiting area (pos1/pos2) when one is set, otherwise the launch
     * platform point.
     *
     * <p>This is only used for the <b>initial spawn</b> (join, map change,
     * leaving build mode). It is never a death-respawn destination; see
     * {@link #respawnLocation()}.
     */
    public Location jumpSpawn(World world) {
        Location base = launchPlatform != null ? launchPlatform.at(world) : null;
        if (platformBounds == null) {
            return base;
        }
        ThreadLocalRandom r = ThreadLocalRandom.current();
        // A circular platform inside a rectangular selection has void in its
        // corners, so several random columns are tried until one has a floor.
        for (int attempt = 0; attempt < 40; attempt++) {
            int bx = platformBounds[0] + r.nextInt(platformBounds[3] - platformBounds[0] + 1);
            int bz = platformBounds[2] + r.nextInt(platformBounds[5] - platformBounds[2] + 1);
            Location spot = standingSpot(world, bx, bz, base);
            if (spot != null) {
                return spot;
            }
        }
        if (base != null) {
            return base;
        }
        Location centre = new Location(world, (platformBounds[0] + platformBounds[3]) / 2.0 + 0.5,
                platformBounds[1] + 1, (platformBounds[2] + platformBounds[5]) / 2.0 + 0.5);
        return centre;
    }

    /** A standing position in the block column {@code bx,bz}, or {@code null} when it has no floor. */
    private Location standingSpot(World world, int bx, int bz, Location base) {
        int top;
        int bottom;
        if (base != null) {
            // The admin chose the standing height: only accept columns that have a floor there.
            top = base.getBlockY();
            bottom = top;
        } else {
            top = platformBounds[4] + 1;
            bottom = platformBounds[1];
        }
        for (int y = top; y >= bottom; y--) {
            Block floor = world.getBlockAt(bx, y - 1, bz);
            if (floor.getType().isSolid() && isFree(world.getBlockAt(bx, y, bz))
                    && isFree(world.getBlockAt(bx, y + 1, bz))) {
                Location result = new Location(world, bx + 0.5, base != null ? base.getY() : y, bz + 0.5);
                if (base != null) {
                    result.setYaw(base.getYaw());
                    result.setPitch(base.getPitch());
                }
                return result;
            }
        }
        return null;
    }

    private static boolean isFree(Block block) {
        Material type = block.getType();
        return !type.isSolid() && type != Material.WATER && type != Material.STATIONARY_WATER
                && type != Material.LAVA && type != Material.STATIONARY_LAVA && type != Material.FIRE;
    }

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

    /**
     * Whether the location is in the protected waiting area, including a little
     * headroom above it so a player standing on the floor of the area counts.
     */
    public boolean isInWaitingArea(Location l) {
        if (platformBounds == null || l == null || l.getWorld() == null || !worldName.equals(l.getWorld().getName())) {
            return false;
        }
        return boxContains(platformBounds, l.getBlockX(), l.getBlockY(), l.getBlockZ());
    }

    /** Pure box test used by {@link #isInWaitingArea(Location)}; 1 block of slack below, 3 above. */
    static boolean boxContains(int[] b, int x, int y, int z) {
        return x >= b[0] && x <= b[3] && z >= b[2] && z <= b[5]
                && y >= b[1] - 1 && y <= b[4] + 3;
    }

    /**
     * Where a player comes back after dying: the configured main spawn
     * ({@code setspawn}). When several points were added with {@code addspawn}
     * one of those is used. The waiting area is never involved.
     */
    public Location respawnLocation() {
        return randomSpawn();
    }

    /**
     * Message keys describing settings that cannot work together; empty when the
     * arena is consistent. Players could otherwise get stuck without a kit.
     */
    public List<String> warningKeys() {
        List<String> keys = new ArrayList<>();
        if (!hasJumpStart()) {
            return keys;
        }
        if (releaseY <= voidY) {
            keys.add("arena.warn-release-below-void");
        }
        for (SpawnPoint spawn : spawns) {
            if (spawn.y() <= releaseY) {
                keys.add("arena.warn-spawn-below-release");
                break;
            }
        }
        return keys;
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
