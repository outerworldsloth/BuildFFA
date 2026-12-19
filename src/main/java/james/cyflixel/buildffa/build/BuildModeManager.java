package james.cyflixel.buildffa.build;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Build mode lets staff place and break blocks that never decay, for editing
 * arenas live. Players in build mode are not part of the fight: they cannot be
 * damaged (configurable) and receive no kit.
 */
public final class BuildModeManager {

    public static final String PERMISSION = "buildffa.build";
    public static final String PERMISSION_OTHERS = "buildffa.build.others";

    private final BuildFFAPlugin plugin;
    private final Set<UUID> builders = new HashSet<>();

    public BuildModeManager(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isBuilder(Player player) {
        return builders.contains(player.getUniqueId());
    }

    public boolean isBuilder(UUID uuid) {
        return builders.contains(uuid);
    }

    /**
     * Toggles build mode for {@code target} on behalf of {@code actor},
     * enforcing permissions and informing both parties.
     */
    public void toggle(CommandSender actor, Player target) {
        boolean self = actor instanceof Player && ((Player) actor).getUniqueId().equals(target.getUniqueId());
        String needed = self ? PERMISSION : PERMISSION_OTHERS;
        if (!actor.hasPermission(needed)) {
            plugin.messages().send(actor, "command.no-permission");
            return;
        }

        boolean enabled;
        if (isBuilder(target)) {
            disable(target);
            enabled = false;
        } else {
            enable(target);
            enabled = true;
        }

        String key = enabled ? "build-mode.enabled" : "build-mode.disabled";
        plugin.messages().send(target, key);
        if (!self) {
            plugin.messages().send(actor, enabled ? "build-mode.enabled-other" : "build-mode.disabled-other",
                    "player", target.getName());
        }
    }

    public void enable(Player player) {
        builders.add(player.getUniqueId());
        plugin.tracker().unprotect(player.getUniqueId());
        player.setGameMode(parseGameMode(plugin.settings().buildModeGamemode));
    }

    /** Leaves build mode and puts the player back into the game with a fresh kit. */
    public void disable(Player player) {
        builders.remove(player.getUniqueId());
        player.setGameMode(GameMode.SURVIVAL);
        plugin.game().enter(player, true);
    }

    /** Forgets a player without touching their state, used when they leave the server. */
    public void forget(UUID uuid) {
        builders.remove(uuid);
    }

    public int count() {
        return builders.size();
    }

    private static GameMode parseGameMode(String raw) {
        try {
            return GameMode.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return GameMode.CREATIVE;
        }
    }

    /** Players currently in build mode, resolved against who is online. */
    public Set<Player> online() {
        Set<Player> out = new HashSet<>();
        for (UUID id : builders) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }
}
