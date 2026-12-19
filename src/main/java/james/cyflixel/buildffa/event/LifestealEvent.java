package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/** Killers recover health. */
public final class LifestealEvent extends FfaEvent {

    private final double hearts;

    public LifestealEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        this.hearts = Math.max(0.5, config.getDouble("heal-hearts", 3));
    }

    @Override
    public void onStart() {
        // Healing happens from onKill.
    }

    @Override
    public void onKill(Player killer, Player victim) {
        killer.setHealth(Math.min(killer.getMaxHealth(), killer.getHealth() + hearts * 2.0));
    }
}
