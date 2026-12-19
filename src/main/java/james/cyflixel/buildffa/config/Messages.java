package james.cyflixel.buildffa.config;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Access to {@code messages.yml}. Keys missing from the server's copy fall back
 * to the bundled defaults, so upgrading the plugin never leaves a blank message.
 */
public final class Messages {

    private final BuildFFAPlugin plugin;
    private FileConfiguration config = new YamlConfiguration();
    private String prefix = "";

    public Messages(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(file);

        InputStream bundled = plugin.getResource("messages.yml");
        if (bundled != null) {
            config.setDefaults(YamlConfiguration.loadConfiguration(
                    new InputStreamReader(bundled, StandardCharsets.UTF_8)));
        }
        // Keep chat output clean even when upgrading a server with an older
        // messages.yml that still contains the legacy [BuildFFA] prefix.
        prefix = "";
        boolean migrated = false;
        String countdown = config.getString("rotation.countdown", "");
        if (countdown.toLowerCase(java.util.Locale.ROOT).contains("second(s)")) {
            config.set("rotation.countdown", "&7Map changing in &e{seconds} {unit}.");
            migrated = true;
        }
        String timer = config.getString("map.timer-set", "");
        if (timer.toLowerCase(java.util.Locale.ROOT).contains("second(s)")) {
            config.set("map.timer-set", "&aMap changing in &e{seconds} {unit}&a.");
            migrated = true;
        }
        String setup = config.getString("setup.no-arena", "");
        if (setup.contains("/buildffa arena create")) {
            config.set("setup.no-arena", "&eNo map is ready yet. Open &6/buildffa &eto import a map and set its spawn.");
            migrated = true;
        }
        if (migrated) {
            try { config.save(file); } catch (java.io.IOException ignored) { /* defaults still work in memory */ }
        }
    }

    /**
     * Returns the coloured message. Replacement pairs are key, value, key, value
     * and fill {@code {key}} tokens.
     */
    public String get(String key, String... pairs) {
        String raw = config.getString(key);
        if (raw == null) {
            return Text.color("&cMissing message: " + key);
        }
        return Text.color(Text.replace(raw.replace("{prefix}", prefix), pairs));
    }

    public List<String> getList(String key, String... pairs) {
        List<String> out = new ArrayList<>();
        for (String raw : config.getStringList(key)) {
            out.add(Text.color(Text.replace(raw.replace("{prefix}", prefix), pairs)));
        }
        return out;
    }

    public void send(CommandSender to, String key, String... pairs) {
        String message = get(key, pairs);
        if (!message.isEmpty()) {
            to.sendMessage(message);
        }
    }

    public void broadcast(String key, String... pairs) {
        String message = get(key, pairs);
        if (!message.isEmpty()) {
            Bukkit.broadcastMessage(message);
        }
    }
}
