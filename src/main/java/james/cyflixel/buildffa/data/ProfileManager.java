package james.cyflixel.buildffa.data;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Owns the in-memory profile cache. Profiles are loaded off-thread during
 * {@code AsyncPlayerPreLoginEvent}, so by the time a player joins the profile is
 * already available and the main thread never blocks on the database.
 */
public final class ProfileManager {

    private final BuildFFAPlugin plugin;
    private final ProfileRepository repository;
    private final Map<UUID, PlayerProfile> cache = new ConcurrentHashMap<>();
    private BukkitTask autosave;

    public ProfileManager(BuildFFAPlugin plugin, ProfileRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
    }

    public void startAutosave() {
        stopAutosave();
        long ticks = Math.max(10, plugin.settings().autosaveSeconds) * 20L;
        autosave = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                saveAllAsync();
            }
        }, ticks, ticks);
    }

    public void stopAutosave() {
        if (autosave != null) {
            autosave.cancel();
            autosave = null;
        }
    }

    /** Safe to call from an async thread. */
    public void preload(UUID uuid, String name) {
        PlayerProfile profile;
        try {
            ProfileRow row = repository.find(uuid);
            profile = row == null ? PlayerProfile.create(uuid, name) : PlayerProfile.fromRow(row);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not load profile of " + name + ", starting empty", e);
            profile = PlayerProfile.create(uuid, name);
        }
        profile.setName(name);
        profile.resetStreak();
        cache.put(uuid, profile);
    }

    /** Cached profile, or {@code null} if the player is not online. */
    public PlayerProfile get(UUID uuid) {
        return cache.get(uuid);
    }

    /** Cached profile; falls back to a blocking load should the pre-login hook have been skipped. */
    public PlayerProfile require(Player player) {
        PlayerProfile profile = cache.get(player.getUniqueId());
        if (profile == null) {
            preload(player.getUniqueId(), player.getName());
            profile = cache.get(player.getUniqueId());
        }
        return profile;
    }

    public void unload(UUID uuid) {
        final PlayerProfile profile = cache.remove(uuid);
        if (profile == null) {
            return;
        }
        final ProfileRow row = profile.toRow();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, new Runnable() {
            @Override
            public void run() {
                try {
                    repository.save(row);
                } catch (SQLException e) {
                    plugin.getLogger().log(Level.SEVERE, "Could not save profile of " + row.name, e);
                }
            }
        });
    }

    /** Snapshots every loaded profile. Main thread only. */
    public List<ProfileRow> snapshot() {
        List<ProfileRow> rows = new ArrayList<>(cache.size());
        for (PlayerProfile profile : cache.values()) {
            rows.add(profile.toRow());
        }
        return rows;
    }

    public Collection<PlayerProfile> loaded() {
        return cache.values();
    }

    public void saveAllAsync() {
        final List<ProfileRow> rows = snapshot();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, new Runnable() {
            @Override
            public void run() {
                write(rows);
            }
        });
    }

    /** Used on shutdown, when the scheduler no longer accepts tasks. */
    public void saveAllBlocking() {
        write(snapshot());
    }

    private void write(List<ProfileRow> rows) {
        try {
            repository.saveAll(rows);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save player profiles", e);
        }
    }
}
