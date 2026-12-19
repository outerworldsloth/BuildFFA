package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.configuration.ConfigurationSection;

/** Multiplies every coin reward while active. */
public final class DoubleCoinsEvent extends FfaEvent {

    private final double multiplier;

    public DoubleCoinsEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        this.multiplier = Math.max(1.0, config.getDouble("multiplier", 2.0));
    }

    @Override
    public void onStart() {
        // Nothing to set up: the multiplier is read whenever coins are awarded.
    }

    @Override
    public double coinMultiplier() {
        return multiplier;
    }
}
