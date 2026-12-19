package james.cyflixel.buildffa.rank;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;

/** Applies the configured rank prefix to normal chat without a plugin tag. */
public final class RankChatListener implements Listener {

    private final BuildFFAPlugin plugin;

    public RankChatListener(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String prefix = plugin.ranks().prefix(player);
        event.setFormat(prefix + player.getName() + "§7: §f%2$s");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.ranks().apply(player);
    }
}
