package james.cyflixel.buildffa.prompt;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** One-shot chat input used by admin menus for names and other short values. */
public final class ChatPromptManager implements Listener {

    private final BuildFFAPlugin plugin;
    private final Map<UUID, Consumer<String>> pending = new ConcurrentHashMap<>();

    public ChatPromptManager(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void begin(Player player, String prompt, Consumer<String> response) {
        pending.put(player.getUniqueId(), response);
        player.closeInventory();
        player.sendMessage(prompt);
        player.sendMessage("§7Type §ccancel §7to stop.");
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        final Consumer<String> callback = pending.remove(event.getPlayer().getUniqueId());
        if (callback == null) {
            return;
        }
        event.setCancelled(true);
        final String message = event.getMessage();
        final Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, new Runnable() {
            @Override
            public void run() {
                if ("cancel".equalsIgnoreCase(message.trim())) {
                    player.sendMessage("§7Input cancelled.");
                    return;
                }
                callback.accept(message);
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
    }
}
