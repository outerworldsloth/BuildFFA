package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/**
 * A timed server-wide event. Subclasses react to the lifecycle hooks they care
 * about; the {@link EventManager} owns scheduling and the countdown.
 */
public abstract class FfaEvent {

    protected final BuildFFAPlugin plugin;
    private final String id;
    private final String display;
    private final String description;
    private final int durationSeconds;
    private final boolean enabled;

    protected FfaEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        this.plugin = plugin;
        this.id = id;
        this.display = config.getString("display", id);
        this.description = config.getString("description", "");
        this.durationSeconds = Math.max(5, config.getInt("duration-seconds", 60));
        this.enabled = config.getBoolean("enabled", true);
    }

    public final String id() {
        return id;
    }

    public final String display() {
        return display;
    }

    public final String description() {
        return description;
    }

    public final int durationSeconds() {
        return durationSeconds;
    }

    public final boolean isEnabled() {
        return enabled;
    }

    /** Whether the event can start right now (for example it may need a target player). */
    public boolean canStart() {
        return true;
    }

    public abstract void onStart();

    public void onEnd() {
    }

    /** A player has just been (re)equipped and is about to fight, so per-life effects can be applied. */
    public void onPlayerSpawn(Player player) {
    }

    public void onKill(Player killer, Player victim) {
    }

    public void onQuit(Player player) {
    }

    public boolean cancelsFallDamage() {
        return false;
    }

    public double coinMultiplier() {
        return 1.0;
    }

    public double ratingMultiplier() {
        return 1.0;
    }
}
