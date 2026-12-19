package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Harmless lightning effects (no damage, no fire) near random players. Purely atmospheric. */
public final class LightningShowEvent extends FfaEvent {

    private final int intervalSeconds;
    private BukkitTask task;

    public LightningShowEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        this.intervalSeconds = Math.max(1, config.getInt("interval-seconds", 4));
    }

    @Override
    public void onStart() {
        long period = intervalSeconds * 20L;
        task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                strike();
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

    private void strike() {
        List<Player> candidates = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isDead() && !plugin.buildMode().isBuilder(player)) {
                candidates.add(player);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Player target = candidates.get(random.nextInt(candidates.size()));
        Location at = target.getLocation().add(random.nextInt(17) - 8, 0, random.nextInt(17) - 8);
        at.getWorld().strikeLightningEffect(at);
    }
}
