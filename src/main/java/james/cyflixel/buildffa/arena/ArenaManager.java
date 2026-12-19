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
                arena.setTemplateWorldName(s.getString("template-world", ""));
                int[] pos1 = parseBlockPoint(s.getString("template-pos1", ""));
                int[] pos2 = parseBlockPoint(s.getString("template-pos2", ""));
                if (pos1 != null) arena.setTemplatePos1(pos1[0], pos1[1], pos1[2]);
                if (pos2 != null) arena.setTemplatePos2(pos2[0], pos2[1], pos2[2]);
                SpawnPoint pasteOrigin = SpawnPoint.parse(s.getString("paste-origin", ""));
                if (pasteOrigin != null) arena.setPasteOrigin(pasteOrigin);
                if (s.contains("map-bounds.x1")) {
                    arena.setMapBounds(s.getInt("map-bounds.x1"), s.getInt("map-bounds.y1"),
                            s.getInt("map-bounds.z1"), s.getInt("map-bounds.x2"),
                            s.getInt("map-bounds.y2"), s.getInt("map-bounds.z2"));
                }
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
            yaml.set(path + ".template-world", arena.templateWorldName() == null ? "" : arena.templateWorldName());
            int[] templatePos1 = arena.templatePos1();
            int[] templatePos2 = arena.templatePos2();
            yaml.set(path + ".template-pos1", templatePos1 == null ? "" : templatePos1[0] + "," + templatePos1[1] + "," + templatePos1[2]);
            yaml.set(path + ".template-pos2", templatePos2 == null ? "" : templatePos2[0] + "," + templatePos2[1] + "," + templatePos2[2]);
            yaml.set(path + ".paste-origin", arena.pasteOrigin() == null ? "" : arena.pasteOrigin().serialize());
            int[] mapBounds = arena.mapBounds();
            if (mapBounds != null) {
                yaml.set(path + ".map-bounds.x1", mapBounds[0]); yaml.set(path + ".map-bounds.y1", mapBounds[1]);
                yaml.set(path + ".map-bounds.z1", mapBounds[2]); yaml.set(path + ".map-bounds.x2", mapBounds[3]);
                yaml.set(path + ".map-bounds.y2", mapBounds[4]); yaml.set(path + ".map-bounds.z2", mapBounds[5]);
            }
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

    private Arena firstPlayable() {
        for (Arena arena : arenas.values()) {
            if (arena.isPlayable()) {
                return arena;
            }
        }
        return null;
    }

    private void ensureWorldLoaded(Arena arena) {
        if (arena.world() == null) {
            File folder = new File(Bukkit.getWorldContainer(), arena.worldName());
            if (folder.isDirectory()) {
                plugin.getLogger().info("Loading arena world '" + arena.worldName() + "' for " + arena.id());
                Bukkit.createWorld(new WorldCreator(arena.worldName()));
            } else {
                plugin.getLogger().warning("World '" + arena.worldName() + "' of arena " + arena.id() + " does not exist");
            }
        }
        if (arena.usesInPlaceTemplate() && Bukkit.getWorld(arena.templateWorldName()) == null) {
            File templateFolder = new File(Bukkit.getWorldContainer(), arena.templateWorldName());
            if (templateFolder.isDirectory()) {
                plugin.getLogger().info("Loading map template '" + arena.templateWorldName() + "' for " + arena.id());
                Bukkit.createWorld(new WorldCreator(arena.templateWorldName()));
            } else {
                plugin.getLogger().warning("Template world '" + arena.templateWorldName() + "' for " + arena.id() + " does not exist");
            }
        }
    }

    private static int[] parseBlockPoint(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        String[] parts = raw.split(",");
        if (parts.length != 3) return null;
        try {
            return new int[] { Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim()) };
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private File file() {
        return new File(plugin.getDataFolder(), "arenas.yml");
    }
}
