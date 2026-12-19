package james.cyflixel.buildffa.data;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * Keeps a cached top list for every {@link Stat}. Each refresh first flushes
 * the online profiles so the rankings include players that are currently
 * playing, then queries the database off-thread.
 */
public final class LeaderboardService {

    private final BuildFFAPlugin plugin;
    private final ProfileRepository repository;
    private volatile Map<Stat, List<TopEntry>> cache = Collections.emptyMap();
    private BukkitTask task;

    public LeaderboardService(BuildFFAPlugin plugin, ProfileRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
    }

    public void start() {
        stop();
        long ticks = Math.max(5, plugin.settings().leaderboardRefreshSeconds) * 20L;
        task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                refresh();
            }
        }, 20L, ticks);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public void refresh() {
        final List<ProfileRow> rows = plugin.profiles().snapshot();
        final int size = plugin.settings().leaderboardSize;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, new Runnable() {
            @Override
            public void run() {
                try {
                    repository.saveAll(rows);
                    Map<Stat, List<TopEntry>> next = new EnumMap<>(Stat.class);
                    for (Stat stat : Stat.values()) {
                        next.put(stat, Collections.unmodifiableList(repository.top(stat, size)));
                    }
                    cache = next;
                } catch (SQLException e) {
                    plugin.getLogger().log(Level.WARNING, "Leaderboard refresh failed", e);
                }
            }
        });
    }

    public List<TopEntry> top(Stat stat) {
        List<TopEntry> entries = cache.get(stat);
        return entries == null ? Collections.<TopEntry>emptyList() : entries;
    }

    /** One-based position, or {@code null} if the list is shorter. */
    public TopEntry at(Stat stat, int position) {
        List<TopEntry> entries = top(stat);
        return position >= 1 && position <= entries.size() ? entries.get(position - 1) : null;
    }
}
