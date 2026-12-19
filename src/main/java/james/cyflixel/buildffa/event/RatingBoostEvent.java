package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.configuration.ConfigurationSection;

/** Rating gained from kills is multiplied. */
public final class RatingBoostEvent extends FfaEvent {

    private final double multiplier;

    public RatingBoostEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        this.multiplier = Math.max(1.0, config.getDouble("multiplier", 2.0));
    }

    @Override
    public void onStart() {
        // The multiplier is read whenever rating is awarded.
    }

    @Override
    public double ratingMultiplier() {
        return multiplier;
    }
}
