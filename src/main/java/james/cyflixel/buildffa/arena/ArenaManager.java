package james.cyflixel.buildffa.arena;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.WorldCreator;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/** Registry of arenas, persisted in {@code arenas.yml}, and the currently active one. */
public final class ArenaManager {

    private final BuildFFAPlugin plugin;
    private final Map<String, Arena> arenas = new LinkedHashMap<>();
    private Arena current;

    public ArenaManager(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        arenas.clear();
        File file = file();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);

        ConfigurationSection root = yaml.getConfigurationSection("arenas");
        if (root != null) {
            for (String key : root.getKeys(false)) {
                ConfigurationSection s = root.getConfigurationSection(key);
                if (s == null) {
                    continue;
                }
                Arena arena = new Arena(key.toLowerCase(Locale.ROOT), s.getString("world", "world"));
                arena.setDisplayName(s.getString("display-name", key));
                Material icon = Material.matchMaterial(s.getString("icon", "GRASS"));
                arena.setIcon(icon == null ? Material.GRASS : icon);
                arena.setVoidY(s.getInt("void-y", 0));
                arena.setMaxBuildY(s.getInt("max-build-y", 200));
                SpawnPoint platform = SpawnPoint.parse(s.getString("launch-platform", ""));
                if (platform != null) arena.setLaunchPlatform(platform);
                arena.setReleaseY(s.getInt("release-y", -1));
                if (s.contains("platform-bounds.x1")) {
                    arena.setPlatformBounds(s.getInt("platform-bounds.x1"), s.getInt("platform-bounds.y1"),
                            s.getInt("platform-bounds.z1"), s.getInt("platform-bounds.x2"),
                            s.getInt("platform-bounds.y2"), s.getInt("platform-bounds.z2"));
                }
                for (String raw : s.getStringList("spawns")) {
                    SpawnPoint point = SpawnPoint.parse(raw);
                    if (point == null) {
                        plugin.getLogger().warning("Arena " + key + " has a malformed spawn '" + raw + "'");
                    } else {
                        arena.addSpawn(point);
                    }
                }
                ensureWorldLoaded(arena);
                arenas.put(arena.id(), arena);
            }
        }

        current = arenas.get(yaml.getString("current", ""));
        if (current == null || !current.isPlayable()) {
            current = firstPlayable();
        }
        plugin.getLogger().info("Loaded " + arenas.size() + " arena(s); active: "
                + (current == null ? "none" : current.id()));
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("current", current == null ? "" : current.id());
        for (Arena arena : arenas.values()) {
            String path = "arenas." + arena.id();
            yaml.set(path + ".world", arena.worldName());
            yaml.set(path + ".display-name", arena.displayName());
            yaml.set(path + ".icon", arena.icon().name());
            yaml.set(path + ".void-y", arena.voidY());
            yaml.set(path + ".max-build-y", arena.maxBuildY());
            yaml.set(path + ".launch-platform", arena.launchPlatform() == null ? "" : arena.launchPlatform().serialize());
            yaml.set(path + ".release-y", arena.releaseY());
            int[] bounds = arena.platformBounds();
            if (bounds != null) {
                yaml.set(path + ".platform-bounds.x1", bounds[0]); yaml.set(path + ".platform-bounds.y1", bounds[1]);
                yaml.set(path + ".platform-bounds.z1", bounds[2]); yaml.set(path + ".platform-bounds.x2", bounds[3]);
                yaml.set(path + ".platform-bounds.y2", bounds[4]); yaml.set(path + ".platform-bounds.z2", bounds[5]);
            }
            List<String> spawns = new ArrayList<>();
            for (SpawnPoint spawn : arena.spawns()) {
                spawns.add(spawn.serialize());
            }
            yaml.set(path + ".spawns", spawns);
        }
        try {
            yaml.save(file());
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save arenas.yml", e);
        }
    }

    /** @return the new arena, or {@code null} if the id is already taken. */
    public Arena create(String id, String worldName) {
        String key = id.toLowerCase(Locale.ROOT);
        if (arenas.containsKey(key)) {
            return null;
        }
        Arena arena = new Arena(key, worldName);
        arenas.put(key, arena);
        save();
        return arena;
    }

    public boolean delete(String id) {
        boolean removed = arenas.remove(id.toLowerCase(Locale.ROOT)) != null;
        if (removed) {
            save();
        }
        return removed;
    }

    public Arena get(String id) {
        return id == null ? null : arenas.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<Arena> all() {
        return arenas.values();
    }

    public Collection<String> ids() {
        return arenas.keySet();
    }

    public List<Arena> playable() {
        List<Arena> out = new ArrayList<>();
        for (Arena arena : arenas.values()) {
            if (arena.isPlayable()) {
                out.add(arena);
            }
        }
        return out;
    }

    /** The arena everyone is currently playing on; may be {@code null} before any is set up. */
    public Arena current() {
        return current;
    }

    public void setCurrent(Arena arena) {
        this.current = arena;
        save();
    }

    public Location randomSpawn() {
        return current == null ? null : current.randomSpawn();
    }

    /** Where a player returns after dying: the configured main spawn of the active arena. */
    public Location respawnLocation() {
        return current == null ? null : current.respawnLocation();
    }

    private Arena firstPlayable() {
        for (Arena arena : arenas.values()) {
            if (arena.isPlayable()) {
                return arena;
            }
        }
        return null;
    }

    private void ensureWorldLoaded(Arena arena) {
        if (arena.world() != null) {
            return;
        }
        File folder = new File(Bukkit.getWorldContainer(), arena.worldName());
        if (folder.isDirectory()) {
            plugin.getLogger().info("Loading world '" + arena.worldName() + "' for arena " + arena.id());
            Bukkit.createWorld(new WorldCreator(arena.worldName()));
        } else {
            plugin.getLogger().warning("World '" + arena.worldName() + "' of arena " + arena.id() + " does not exist");
        }
    }

    private File file() {
        return new File(plugin.getDataFolder(), "arenas.yml");
    }
}
