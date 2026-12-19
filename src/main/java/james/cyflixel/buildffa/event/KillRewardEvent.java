package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.PlayerProfile;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/** Every kill pays extra coins on top of the normal reward. */
public final class KillRewardEvent extends FfaEvent {

    private final int bonus;

    public KillRewardEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        this.bonus = Math.max(1, config.getInt("bonus-coins", 15));
    }

    @Override
    public void onStart() {
        // The bonus is paid from onKill.
    }

    @Override
    public void onKill(Player killer, Player victim) {
        PlayerProfile profile = plugin.profiles().get(killer.getUniqueId());
        if (profile == null) {
            return;
        }
        profile.addCoins(bonus);
        plugin.messages().send(killer, "event.bonus", "coins", String.valueOf(bonus), "event", display());
    }
}
