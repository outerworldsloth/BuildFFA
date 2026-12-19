package james.cyflixel.buildffa.rotation;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.config.RotationMode;
import james.cyflixel.buildffa.config.Settings;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Rotates the active arena on a timer. In {@link RotationMode#VOTE} mode the
 * next arena is chosen by player vote during the last seconds of the round.
 */
public final class RotationService {

    private static final int VOTE_CANDIDATES = 3;

    public enum VoteResult { NO_VOTE_RUNNING, NOT_A_CANDIDATE, CAST }

    private final BuildFFAPlugin plugin;
    private BukkitTask task;
    private int secondsRemaining;
    private MapVote vote;

    public RotationService(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        secondsRemaining = plugin.settings().rotationIntervalSeconds;
        task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                tick();
            }
        }, 20L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        vote = null;
    }

    private void tick() {
        if (plugin.mapPaster() != null && plugin.mapPaster().isBusy()) return;
        Settings settings = plugin.settings();
        if (!settings.rotationEnabled) {
            return;
        }
        if (plugin.arenas().playable().size() < 2) {
            // Nothing to rotate to, keep the clock parked.
            secondsRemaining = settings.rotationIntervalSeconds;
            vote = null;
            return;
        }

        secondsRemaining--;
        if (settings.rotationMode == RotationMode.VOTE && vote == null && secondsRemaining <= settings.voteSeconds
                && secondsRemaining > 0) {
            startVote();
        }
        if (secondsRemaining <= 0) {
            advance();
            return;
        }
        if (secondsRemaining == 10 || secondsRemaining <= 5) {
            plugin.messages().broadcast("rotation.countdown", "seconds", String.valueOf(secondsRemaining),
                    "unit", secondsRemaining == 1 ? "second" : "seconds");
        }
    }

    /** Switches to the next arena right now, honouring a running vote. */
    public void advance() {
        Arena next = vote != null ? vote.winner() : pickNext();
        vote = null;
        if (next != null) {
            switchTo(next);
        } else {
            secondsRemaining = plugin.settings().rotationIntervalSeconds;
        }
    }

    /**
     * Makes {@code next} active. Imported in-place maps are pasted as blocks
     * into their configured region of the existing lobby world first; the
     * destination world's entities (Citizens NPCs and holograms) are untouched.
     */
    public void switchTo(final Arena next) {
        if (next == null || !next.isPlayable()) {
            plugin.messages().broadcast("rotation.error", "reason", "That map is not ready yet.");
            return;
        }
        if (plugin.mapPaster() != null && plugin.mapPaster().isBusy()) {
            plugin.messages().broadcast("rotation.error", "reason", "A map change is already in progress.");
            return;
        }
        if (next.usesInPlaceTemplate()) {
            if (!next.isReadyToPaste()) {
                plugin.messages().broadcast("rotation.error", "reason",
                        "Set template POS1, template POS2 and the paste location in the map editor first.");
                return;
            }
            plugin.mapPaster().paste(next, error -> {
                if (error != null) {
                    plugin.messages().broadcast("rotation.error", "reason", error);
                    return;
                }
                activate(next);
            });
            return;
        }
        activate(next);
    }

    private void activate(Arena next) {
        plugin.arenas().setCurrent(next);
        plugin.blocks().clearAll();
        vote = null;
        secondsRemaining = plugin.settings().rotationIntervalSeconds;

        plugin.messages().broadcast("rotation.changed", "arena", next.displayName());
        for (Player player : Bukkit.getOnlinePlayers()) {
            plugin.game().enter(player, true);
        }
    }

    public boolean startVote() {
        List<Arena> pool = new ArrayList<>(plugin.arenas().playable());
        pool.remove(plugin.arenas().current());
        if (pool.isEmpty()) {
            return false;
        }
        Collections.shuffle(pool);
        vote = new MapVote(pool.subList(0, Math.min(VOTE_CANDIDATES, pool.size())));
        announceVote();
        return true;
    }

    public void cancelVote() {
        vote = null;
    }

    public VoteResult vote(Player player, String arenaId) {
        if (vote == null) {
            return VoteResult.NO_VOTE_RUNNING;
        }
        return vote.cast(player.getUniqueId(), arenaId) ? VoteResult.CAST : VoteResult.NOT_A_CANDIDATE;
    }

    public MapVote currentVote() {
        return vote;
    }

    public boolean isVoting() {
        return vote != null;
    }

    public int secondsRemaining() {
        return secondsRemaining;
    }

    public void setSecondsRemaining(int seconds) {
        this.secondsRemaining = Math.max(1, seconds);
    }

    private Arena pickNext() {
        List<Arena> playable = plugin.arenas().playable();
        Arena current = plugin.arenas().current();
        if (playable.isEmpty()) {
            return null;
        }
        if (plugin.settings().rotationMode == RotationMode.ORDERED) {
            int index = playable.indexOf(current);
            return playable.get((index + 1) % playable.size());
        }
        List<Arena> others = new ArrayList<>(playable);
        others.remove(current);
        if (others.isEmpty()) {
            return current;
        }
        return others.get(ThreadLocalRandom.current().nextInt(others.size()));
    }

    private void announceVote() {
        plugin.messages().broadcast("rotation.vote-header", "seconds", String.valueOf(secondsRemaining));
        for (Arena arena : vote.candidates()) {
            TextComponent line = new TextComponent(plugin.messages().get("rotation.vote-option",
                    "arena", arena.displayName(), "id", arena.id()));
            line.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/vote " + arena.id()));
            line.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                    new BaseComponent[]{new TextComponent(plugin.messages().get("rotation.vote-hover"))}));
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.spigot().sendMessage(line);
            }
        }
    }
}
