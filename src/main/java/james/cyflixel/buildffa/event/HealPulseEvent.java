package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/** Heals every player a number of hearts at a fixed interval. */
public final class HealPulseEvent extends FfaEvent {

    private final double hearts;
    private final int intervalSeconds;
    private BukkitTask task;

    public HealPulseEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        this.hearts = Math.max(0.5, config.getDouble("heal-hearts", 3));
        this.intervalSeconds = Math.max(1, config.getInt("interval-seconds", 10));
    }

    @Override
    public void onStart() {
        long period = intervalSeconds * 20L;
        task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                pulse();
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

    private void pulse() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.isDead() || plugin.buildMode().isBuilder(player)) {
                continue;
            }
            player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + hearts * 2));
        }
    }
}
