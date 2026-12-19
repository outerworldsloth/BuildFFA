package james.cyflixel.buildffa.rank;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** Configurable chat/tab rank prefixes, with permission-based and explicit assignments. */
public final class RankManager {

    private final BuildFFAPlugin plugin;
    private final Map<String, RankEntry> ranks = new LinkedHashMap<>();
    private final Map<UUID, String> assignments = new LinkedHashMap<>();
    private YamlConfiguration yaml = new YamlConfiguration();

    public RankManager(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public synchronized void load() {
        File file = new File(plugin.getDataFolder(), "ranks.yml");
        yaml = YamlConfiguration.loadConfiguration(file);
        ranks.clear();
        assignments.clear();
        ConfigurationSection root = yaml.getConfigurationSection("ranks");
        if (root != null) {
            for (String key : root.getKeys(false)) {
                ConfigurationSection section = root.getConfigurationSection(key);
                if (section == null) continue;
                String id = key.toLowerCase(Locale.ROOT);
                ranks.put(id, new RankEntry(id, section.getString("display", id),
                        section.getString("prefix", ""), section.getString("permission", ""),
                        section.getInt("priority", 0), section.getBoolean("custom", false)));
            }
        }
        ConfigurationSection players = yaml.getConfigurationSection("players");
        if (players != null) {
            for (String uuid : players.getKeys(false)) {
                try {
                    assignments.put(UUID.fromString(uuid), players.getString(uuid, "").toLowerCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    plugin.getLogger().warning("Ignoring invalid UUID in ranks.yml: " + uuid);
                }
            }
        }
    }

    public synchronized List<RankEntry> all() {
        List<RankEntry> result = new ArrayList<>(ranks.values());
        Collections.sort(result, new Comparator<RankEntry>() {
            @Override
            public int compare(RankEntry a, RankEntry b) {
                int priority = Integer.compare(b.priority, a.priority);
                return priority != 0 ? priority : a.id.compareTo(b.id);
            }
        });
        return result;
    }

    public synchronized RankEntry get(String id) {
        return id == null ? null : ranks.get(id.toLowerCase(Locale.ROOT));
    }

    public synchronized RankEntry resolve(Player player) {
        String assigned = assignments.get(player.getUniqueId());
        if (assigned != null) {
            RankEntry explicit = ranks.get(assigned);
            if (explicit != null) return explicit;
        }
        for (RankEntry rank : all()) {
            if (!rank.permission.isEmpty() && player.hasPermission(rank.permission)) return rank;
        }
        return ranks.get("default");
    }


    public synchronized String prefix(UUID uuid) {
        String assigned = assignments.get(uuid);
        RankEntry rank = assigned == null ? null : ranks.get(assigned);
        if (rank == null) rank = ranks.get("default");
        return rank == null ? "" : Text.color(rank.prefix);
    }

    /** Prefix for a leaderboard/offline identity, using live permissions when the player is online. */
    public synchronized String prefixFor(UUID uuid) {
        Player online = Bukkit.getPlayer(uuid);
        if (online == null) return prefix((UUID) uuid);
        return prefix(online);
    }

    public synchronized String display(UUID uuid) {
        String assigned = assignments.get(uuid);
        RankEntry rank = assigned == null ? null : ranks.get(assigned);
        if (rank == null) rank = ranks.get("default");
        return rank == null ? "" : Text.color(rank.display);
    }

    public synchronized String prefix(Player player) {
        RankEntry rank = resolve(player);
        return rank == null ? "" : Text.color(rank.prefix);
    }

    public synchronized String display(Player player) {
        RankEntry rank = resolve(player);
        return rank == null ? "" : Text.color(rank.display);
    }

    public synchronized void set(Player player, String rankId) {
        if (rankId == null || rankId.trim().isEmpty() || "none".equalsIgnoreCase(rankId)) {
            assignments.remove(player.getUniqueId());
        } else {
            RankEntry rank = get(rankId);
            if (rank == null) throw new IllegalArgumentException("Unknown rank: " + rankId);
            assignments.put(player.getUniqueId(), rank.id);
        }
        save();
        apply(player);
    }

    public synchronized void apply(Player player) {
        String formatted = prefix(player) + player.getName();
        player.setDisplayName(formatted);
    }

    public synchronized void refreshOnline() {
        for (Player player : Bukkit.getOnlinePlayers()) apply(player);
    }

    public synchronized void create(String id, String display, String prefix) {
        String key = normalizeId(id);
        if (key == null || ranks.containsKey(key)) {
            throw new IllegalArgumentException("Rank ID must be unique and use 1-20 letters, numbers, _ or -.");
        }
        if (display == null || display.trim().isEmpty()) {
            throw new IllegalArgumentException("Rank display name cannot be empty.");
        }
        ranks.put(key, new RankEntry(key, display.trim(), prefix == null ? "" : prefix, "", 10, true));
        save();
    }

    public synchronized boolean remove(String id) {
        RankEntry old = get(id);
        if (old == null || !old.custom) return false;
        ranks.remove(old.id);
        for (Map.Entry<UUID, String> entry : new ArrayList<>(assignments.entrySet())) {
            if (old.id.equals(entry.getValue())) assignments.remove(entry.getKey());
        }
        save();
        refreshOnline();
        return true;
    }

    private String normalizeId(String raw) {
        if (raw == null) return null;
        String id = raw.trim().toLowerCase(Locale.ROOT);
        return id.matches("[a-z0-9_-]{1,20}") ? id : null;
    }

    private void save() {
        yaml.set("ranks", null);
        for (RankEntry rank : ranks.values()) {
            String path = "ranks." + rank.id;
            yaml.set(path + ".display", rank.display);
            yaml.set(path + ".prefix", rank.prefix);
            yaml.set(path + ".permission", rank.permission);
            yaml.set(path + ".priority", rank.priority);
            yaml.set(path + ".custom", rank.custom);
        }
        yaml.set("players", null);
        for (Map.Entry<UUID, String> entry : assignments.entrySet()) {
            yaml.set("players." + entry.getKey().toString(), entry.getValue());
        }
        try {
            yaml.save(new File(plugin.getDataFolder(), "ranks.yml"));
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not save ranks.yml", ex);
        }
    }

    public static final class RankEntry {
        public final String id;
        public final String display;
        public final String prefix;
        public final String permission;
        public final int priority;
        public final boolean custom;

        private RankEntry(String id, String display, String prefix, String permission, int priority, boolean custom) {
            this.id = id;
            this.display = display;
            this.prefix = prefix;
            this.permission = permission;
            this.priority = priority;
            this.custom = custom;
        }
    }
}
