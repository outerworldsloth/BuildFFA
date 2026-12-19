package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Starts random events on a timer, or on demand from staff, and forwards game
 * hooks to the active one. Only one event runs at a time.
 */
public final class EventManager {

    private final BuildFFAPlugin plugin;
    private final Map<String, FfaEvent> events = new LinkedHashMap<>();
    private FfaEvent active;
    private int remainingSeconds;
    private int secondsUntilNext;
    private BukkitTask task;

    public EventManager(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stopTimer();
        load();
        secondsUntilNext = plugin.settings().eventIntervalSeconds;
        task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                tick();
            }
        }, 20L, 20L);
    }

    public void shutdown() {
        stop(false);
        stopTimer();
    }

    private void stopTimer() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void load() {
        events.clear();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "events.yml"));
        ConfigurationSection root = yaml.getConfigurationSection("events");
        if (root == null) {
            return;
        }
        for (String key : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(key);
            if (s == null) {
                continue;
            }
            String id = key.toLowerCase(Locale.ROOT);
            FfaEvent event = create(id, s.getString("type", id), s);
            if (event == null) {
                plugin.getLogger().warning("Event " + key + " has unknown type '" + s.getString("type") + "'");
            } else if (event.isEnabled()) {
                events.put(id, event);
            }
        }
        plugin.getLogger().info("Loaded " + events.size() + " event(s)");
    }

    private FfaEvent create(String id, String type, ConfigurationSection s) {
        switch (type.toLowerCase(Locale.ROOT)) {
            case "double-coins":
                return new DoubleCoinsEvent(plugin, id, s);
            case "potion":
                return new PotionEvent(plugin, id, s);
            case "gift":
                return new GiftEvent(plugin, id, s);
            case "coin-rain":
                return new CoinRainEvent(plugin, id, s);
            case "kill-reward":
                return new KillRewardEvent(plugin, id, s);
            case "rating-boost":
                return new RatingBoostEvent(plugin, id, s);
            case "heal-pulse":
                return new HealPulseEvent(plugin, id, s);
            case "lifesteal":
                return new LifestealEvent(plugin, id, s);
            case "lightning-show":
                return new LightningShowEvent(plugin, id, s);
            case "rule":
                return new RuleEvent(plugin, id, s);
            case "bounty":
                return new BountyHuntEvent(plugin, id, s);
            default:
                return null;
        }
    }

    private void tick() {
        if (active != null) {
            if (--remainingSeconds <= 0) {
                stop(true);
            }
            return;
        }
        if (!plugin.settings().eventsEnabled) {
            return;
        }
        if (--secondsUntilNext > 0) {
            return;
        }
        secondsUntilNext = plugin.settings().eventIntervalSeconds;
        if (Bukkit.getOnlinePlayers().size() >= plugin.settings().eventMinPlayers) {
            startRandom();
        }
    }

    /** Starts a random event that is able to run right now. @return false if none could start. */
    public boolean startRandom() {
        List<FfaEvent> eligible = new ArrayList<>();
        for (FfaEvent event : events.values()) {
            if (event.canStart()) {
                eligible.add(event);
            }
        }
        if (eligible.isEmpty()) {
            return false;
        }
        return start(eligible.get(ThreadLocalRandom.current().nextInt(eligible.size())));
    }

    public boolean start(String id) {
        FfaEvent event = events.get(id.toLowerCase(Locale.ROOT));
        return event != null && start(event);
    }

    private boolean start(FfaEvent event) {
        if (active != null) {
            stop(false);
        }
        if (!event.canStart()) {
            return false;
        }
        active = event;
        remainingSeconds = event.durationSeconds();
        plugin.messages().broadcast("event.started", "event", event.display(), "description", event.description(),
                "time", String.valueOf(event.durationSeconds()));
        event.onStart();
        return true;
    }

    /** Ends the running event, if any. {@code expired} selects the "event over" message. */
    public void stop(boolean expired) {
        FfaEvent event = active;
        if (event == null) {
            return;
        }
        active = null;
        remainingSeconds = 0;
        event.onEnd();
        plugin.messages().broadcast(expired ? "event.ended" : "event.stopped", "event", event.display());
    }

    public FfaEvent active() {
        return active;
    }

    public int remainingSeconds() {
        return remainingSeconds;
    }

    public int secondsUntilNext() {
        return secondsUntilNext;
    }

    public Collection<FfaEvent> all() {
        return events.values();
    }

    public Collection<String> ids() {
        return events.keySet();
    }

    public double coinMultiplier() {
        return active == null ? 1.0 : active.coinMultiplier();
    }

    public double ratingMultiplier() {
        return active == null ? 1.0 : active.ratingMultiplier();
    }

    public boolean cancelsFallDamage() {
        return active != null && active.cancelsFallDamage();
    }

    public void applyTo(Player player) {
        if (active != null) {
            active.onPlayerSpawn(player);
        }
    }

    public void onKill(Player killer, Player victim) {
        if (active != null) {
            active.onKill(killer, victim);
        }
    }

    public void onQuit(Player player) {
        if (active != null) {
            active.onQuit(player);
        }
    }
}
