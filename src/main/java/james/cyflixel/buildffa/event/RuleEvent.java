package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.configuration.ConfigurationSection;

/** Changes a rule of the game for a while (currently: fall damage). */
public final class RuleEvent extends FfaEvent {

    private final boolean noFallDamage;

    public RuleEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        this.noFallDamage = config.getBoolean("cancel-fall-damage", false);
    }

    @Override
    public void onStart() {
        // Rules are read through the hooks below.
    }

    @Override
    public boolean cancelsFallDamage() {
        return noFallDamage;
    }
}
