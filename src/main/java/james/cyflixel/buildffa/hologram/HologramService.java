package james.cyflixel.buildffa.hologram;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.Rank;
import james.cyflixel.buildffa.data.Stat;
import james.cyflixel.buildffa.data.TopEntry;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;

/** Configurable floating top-10 holograms, implemented with invisible 1.8 ArmorStands. */
public final class HologramService {
    private final BuildFFAPlugin plugin;
    private final Map<String, List<UUID>> spawned = new HashMap<>();
    private BukkitTask task;
    public HologramService(BuildFFAPlugin plugin) { this.plugin = plugin; }
    public void start() {
        stop();
        update();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::update, 100L, 100L);
    }
    public void stop() {
        if (task != null) { task.cancel(); task = null; }
        for (List<UUID> ids : spawned.values()) for (UUID id : ids) {
            Entity e = find(id); if (e != null) e.remove();
        }
        spawned.clear();
    }
    public void set(String key, Location location) {
        YamlConfiguration y = load();
        y.set("holograms." + key, location.getWorld().getName() + "," + location.getX() + "," + location.getY() + "," + location.getZ());
        save(y); update();
    }
    private void update() {
        YamlConfiguration y = load();
        ConfigurationSection root = y.getConfigurationSection("holograms");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            String raw = y.getString("holograms." + key, ""); String[] p = raw.split(",");
            if (p.length != 4) continue;
            World world = Bukkit.getWorld(p[0]); if (world == null) continue;
            Location base;
            try { base = new Location(world, Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3])); }
            catch (NumberFormatException ex) { continue; }
            remove(key);
            List<UUID> ids = new ArrayList<>();
            if (key.equals("division")) {
                // Division Leaderboard: static list of every rank and its rating threshold.
                spawn(base.clone().add(0, 0.25, 0), "&6&lDivision Leaderboard", ids);
                int row = 0;
                for (Rank rank : Rank.values()) {
                    row++; spawn(base.clone().subtract(0, row * 0.25 - 0.25, 0), rank.divisionLine(), ids);
                }
                spawned.put(key, ids);
                continue;
            }
            Stat stat = Stat.fromKey(key); if (stat == null) continue;
            spawn(base.clone().add(0, 0.5, 0), "&b&nBuildFFA", ids);
            spawn(base.clone().add(0, 0.25, 0), "&7Top " + label(stat) + " lifetime", ids);
            int n = 0;
            for (TopEntry entry : plugin.leaderboards().top(stat)) {
                n++; String prefix = entry.uuid() == null ? "" : plugin.ranks().prefixFor(entry.uuid());
                spawn(base.clone().subtract(0, n * 0.25 - 0.25, 0), "&a" + n + ". " + prefix + entry.name() + " &7- &e" + stat.format(entry.value()), ids);
            }
            spawned.put(key, ids);
        }
    }
    private static String label(Stat stat) {
        switch (stat) {
            case KILLS: return "Kills";
            case RATING: return "Rating";
            case KILLSTREAK: return "Killstreak";
            default: return stat.title();
        }
    }
    private void spawn(Location at, String name, List<UUID> ids) {
        ArmorStand stand = at.getWorld().spawn(at, ArmorStand.class);
        stand.setVisible(false); stand.setGravity(false); stand.setBasePlate(false); stand.setArms(false);
        stand.setCustomName(Text.color(name)); stand.setCustomNameVisible(true); stand.setSmall(true);
        ids.add(stand.getUniqueId());
    }
    private void remove(String key) {
        List<UUID> ids = spawned.remove(key); if (ids != null) for (UUID id : ids) { Entity e = find(id); if (e != null) e.remove(); }
    }
    private Entity find(UUID id) {
        for (World w : Bukkit.getWorlds()) for (Entity e : w.getEntities()) if (e.getUniqueId().equals(id)) return e;
        return null;
    }
    private YamlConfiguration load() { return YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "holograms.yml")); }
    private void save(YamlConfiguration y) { try { y.save(new File(plugin.getDataFolder(), "holograms.yml")); } catch (IOException e) { plugin.getLogger().warning("Could not save holograms.yml: " + e.getMessage()); } }
}
