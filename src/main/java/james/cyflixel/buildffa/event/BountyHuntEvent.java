package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Marks one random player; whoever eliminates them collects the bounty and the event ends. */
public final class BountyHuntEvent extends FfaEvent {

    private final int bounty;
    private UUID target;

    public BountyHuntEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        this.bounty = Math.max(1, config.getInt("bounty-coins", 100));
    }

    @Override
    public boolean canStart() {
        return !candidates().isEmpty();
    }

    @Override
    public void onStart() {
        List<Player> candidates = candidates();
        if (candidates.isEmpty()) {
            return;
        }
        Player chosen = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        target = chosen.getUniqueId();
        plugin.messages().broadcast("event.bounty-target", "player", chosen.getName(), "coins", String.valueOf(bounty));
    }

    @Override
    public void onEnd() {
        target = null;
    }

    @Override
    public void onKill(Player killer, Player victim) {
        if (target == null || !victim.getUniqueId().equals(target)) {
            return;
        }
        PlayerProfile profile = plugin.profiles().get(killer.getUniqueId());
        if (profile != null) {
            profile.addCoins(bounty);
        }
        plugin.messages().broadcast("event.bounty-claimed", "player", killer.getName(),
                "victim", victim.getName(), "coins", String.valueOf(bounty));
        plugin.events().stop(false);
    }

    @Override
    public void onQuit(Player player) {
        if (target != null && player.getUniqueId().equals(target)) {
            plugin.messages().broadcast("event.bounty-left", "player", player.getName());
            plugin.events().stop(false);
        }
    }

    private List<Player> candidates() {
        List<Player> out = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!plugin.buildMode().isBuilder(player)) {
                out.add(player);
            }
        }
        return out;
    }
}
