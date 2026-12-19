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
        } else if (YamlConfiguration.loadConfiguration(file).getInt("messages-version", 1) < 2) {
            // Old layout (with the [BuildFFA] prefix): keep a backup and install the new one.
            File backup = new File(plugin.getDataFolder(), "messages.old.yml");
            if (backup.exists()) {
                backup.delete();
            }
            file.renameTo(backup);
            plugin.saveResource("messages.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(file);

        InputStream bundled = plugin.getResource("messages.yml");
        if (bundled != null) {
            config.setDefaults(YamlConfiguration.loadConfiguration(
                    new InputStreamReader(bundled, StandardCharsets.UTF_8)));
        }
        prefix = config.getString("prefix", "");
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
