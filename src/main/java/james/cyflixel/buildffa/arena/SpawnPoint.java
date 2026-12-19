package james.cyflixel.buildffa.arena;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.Locale;

/** A world-independent spawn position, stored as {@code x,y,z,yaw,pitch}. */
public final class SpawnPoint {

    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;

    public SpawnPoint(double x, double y, double z, float yaw, float pitch) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static SpawnPoint of(Location location) {
        return new SpawnPoint(location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch());
    }

    /** @return the parsed point, or {@code null} when the string is malformed. */
    public static SpawnPoint parse(String raw) {
        if (raw == null) {
            return null;
        }
        String[] p = raw.split(",");
        if (p.length != 5) {
            return null;
        }
        try {
            return new SpawnPoint(Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]),
                    Float.parseFloat(p[3]), Float.parseFloat(p[4]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public Location at(World world) {
        return new Location(world, x, y, z, yaw, pitch);
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double z() {
        return z;
    }

    public String serialize() {
        return String.format(Locale.US, "%.2f,%.2f,%.2f,%.1f,%.1f", x, y, z, yaw, pitch);
    }
}
