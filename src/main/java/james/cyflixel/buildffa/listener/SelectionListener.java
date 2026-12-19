package james.cyflixel.buildffa.listener;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.SelectionManager;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** The selection wand: left click sets pos1, right click sets pos2. */
public final class SelectionListener implements Listener {

    private final BuildFFAPlugin plugin;

    public SelectionListener(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!SelectionManager.isWand(event.getItem())) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission("buildffa.admin")) {
            return;
        }
        event.setCancelled(true);
        Location at = event.getClickedBlock().getLocation();
        String position = at.getBlockX() + ", " + at.getBlockY() + ", " + at.getBlockZ();
        if (action == Action.LEFT_CLICK_BLOCK) {
            plugin.selection().setFirst(player.getUniqueId(), at);
            plugin.messages().send(player, "selection.pos1", "pos", position);
        } else {
            plugin.selection().setSecond(player.getUniqueId(), at);
            plugin.messages().send(player, "selection.pos2", "pos", position);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.selection().forget(event.getPlayer().getUniqueId());
    }
}
