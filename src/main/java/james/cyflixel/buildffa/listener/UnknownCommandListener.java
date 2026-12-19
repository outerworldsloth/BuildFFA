package james.cyflixel.buildffa.listener;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.util.Suggestions;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Staff only: when an admin mistypes one of this plugin's commands (for example
 * {@code /buildff}), point them at the closest real command.
 */
public final class UnknownCommandListener implements Listener {

    private static final List<String> OWN_COMMANDS = Arrays.asList(
            "buildffa", "bffa", "build", "buildmode", "kits", "kit", "kiteditor", "shop", "cosmetics",
            "stats", "top", "vote");

    private final BuildFFAPlugin plugin;

    public UnknownCommandListener(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        final Player player = event.getPlayer();
        if (!player.hasPermission("buildffa.admin")) {
            return;
        }
        String message = event.getMessage();
        int space = message.indexOf(' ');
        String label = (space == -1 ? message.substring(1) : message.substring(1, space)).toLowerCase(Locale.ROOT);
        if (label.isEmpty() || label.indexOf(':') != -1 || Bukkit.getHelpMap().getHelpTopic("/" + label) != null) {
            return;
        }

        List<String> matches = Suggestions.closest(label, OWN_COMMANDS, 3);
        if (matches.isEmpty()) {
            return;
        }
        List<String> formatted = new ArrayList<>();
        for (String match : matches) {
            formatted.add("/" + match);
        }
        final String line = plugin.messages().get("command.did-you-mean",
                "suggestions", Text.join(formatted, ", "));
        // Sent a tick later so it lands after the server's own "unknown command" line.
        Bukkit.getScheduler().runTask(plugin, new Runnable() {
            @Override
            public void run() {
                player.sendMessage(line);
            }
        });
    }
}
