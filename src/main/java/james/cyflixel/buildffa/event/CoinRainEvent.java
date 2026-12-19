package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.util.ActionBar;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/** Pays every player some coins at a fixed interval. */
public final class CoinRainEvent extends FfaEvent {

    private final int coins;
    private final int intervalSeconds;
    private BukkitTask task;

    public CoinRainEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        this.coins = Math.max(1, config.getInt("coins", 25));
        this.intervalSeconds = Math.max(1, config.getInt("interval-seconds", 10));
    }

    @Override
    public void onStart() {
        long period = intervalSeconds * 20L;
        task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                payout();
            }
        }, period, period);
    }

    @Override
    public void onEnd() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void payout() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerProfile profile = plugin.profiles().get(player.getUniqueId());
            if (profile == null || plugin.buildMode().isBuilder(player)) {
                continue;
            }
            profile.addCoins(coins);
            ActionBar.send(player, Text.color("&6+" + coins + " coins &7(" + display() + "&7)"));
        }
    }
}
