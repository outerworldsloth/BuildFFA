package james.cyflixel.buildffa.listener;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public final class ConnectionListener implements Listener {

    private final BuildFFAPlugin plugin;

    public ConnectionListener(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    /** Runs off the main thread, so the database read never stalls the server. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        plugin.profiles().preload(event.getUniqueId(), event.getName());
    }

    /** A login that was refused after pre-login would otherwise leave its profile cached. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(PlayerLoginEvent event) {
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED) {
            plugin.profiles().unload(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (plugin.settings().silentJoinQuit) {
            event.setJoinMessage(null);
        }
        plugin.profiles().require(player);
        plugin.game().enter(player, plugin.settings().joinTeleport);
        plugin.scoreboards().show(player);

        if (plugin.arenas().current() == null && player.hasPermission("buildffa.admin")) {
            plugin.messages().send(player, "setup.no-arena");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        if (plugin.settings().silentJoinQuit) {
            event.setQuitMessage(null);
        }

        // Leaving mid-fight counts as a death so players cannot escape a kill by logging out.
        boolean fighting = !plugin.buildMode().isBuilder(id) && plugin.tracker().resolve(id).killer() != null;
        if (fighting) {
            plugin.combat().handleDeath(player);
        }

        plugin.events().onQuit(player);
        plugin.scoreboards().hide(player);
        plugin.buildMode().forget(id);
        plugin.game().forget(player);
        plugin.tracker().forget(id);
        plugin.cosmetics().forget(id);
        plugin.profiles().unload(id);
    }
}
