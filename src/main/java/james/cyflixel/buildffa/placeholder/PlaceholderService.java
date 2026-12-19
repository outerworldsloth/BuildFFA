package james.cyflixel.buildffa.placeholder;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.data.Rank;
import james.cyflixel.buildffa.data.Stat;
import james.cyflixel.buildffa.data.TopEntry;
import james.cyflixel.buildffa.event.FfaEvent;
import james.cyflixel.buildffa.kit.Kit;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Single source of truth for every {@code %buildffa_*%} placeholder. The same
 * resolver backs the built-in scoreboard and the PlaceholderAPI expansion, so
 * both always agree and the scoreboard works even without PlaceholderAPI.
 */
public final class PlaceholderService {

    private static final Pattern TOKEN = Pattern.compile("%buildffa_([a-z0-9_]+)%", Pattern.CASE_INSENSITIVE);
    private static final String NONE = "-";

    private final BuildFFAPlugin plugin;
    private final boolean papiPresent;

    public PlaceholderService(BuildFFAPlugin plugin) {
        this.plugin = plugin;
        this.papiPresent = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
    }

    /** Replaces our own tokens first, then hands the result to PlaceholderAPI when it is installed. */
    public String apply(Player player, String text) {
        Matcher matcher = TOKEN.matcher(text);
        StringBuffer out = new StringBuffer();
        while (matcher.find()) {
            String value = resolve(player, matcher.group(1));
            matcher.appendReplacement(out, Matcher.quoteReplacement(value == null ? matcher.group() : value));
        }
        matcher.appendTail(out);

        String result = out.toString();
        return papiPresent ? PapiBridge.set(player, result) : result;
    }

    /**
     * Resolves one placeholder, without the {@code buildffa_} prefix.
     *
     * @return the value, or {@code null} when the key is unknown
     */
    public String resolve(OfflinePlayer player, String rawKey) {
        String key = rawKey.toLowerCase(Locale.ROOT);
        if (key.startsWith("top_")) {
            return top(key);
        }
        String global = global(key);
        if (global != null) {
            return global;
        }
        if (player == null) {
            return null;
        }
        return personal(player, plugin.profiles().get(player.getUniqueId()), key);
    }

    private String global(String key) {
        Arena arena = plugin.arenas().current();
        FfaEvent event = plugin.events().active();
        switch (key) {
            case "arena":
                return arena == null ? NONE : arena.id();
            case "arena_name":
                return arena == null ? NONE : Text.color(arena.displayName());
            case "next_map_in":
                return String.valueOf(plugin.rotation().secondsRemaining());
            case "next_map_clock":
                return Text.clock(plugin.rotation().secondsRemaining());
            case "voting":
                return String.valueOf(plugin.rotation().isVoting());
            case "players":
                return String.valueOf(Bukkit.getOnlinePlayers().size());
            case "builders":
                return String.valueOf(plugin.buildMode().count());
            case "temp_blocks":
                return String.valueOf(plugin.blocks().size());
            case "event":
                return event == null ? NONE : Text.color(event.display());
            case "event_active":
                return String.valueOf(event != null);
            case "event_time_left":
                return event == null ? "0" : String.valueOf(plugin.events().remainingSeconds());
            case "event_clock":
                return event == null ? "00:00" : Text.clock(plugin.events().remainingSeconds());
            case "next_event_in":
                return Text.clock(plugin.events().secondsUntilNext());
            case "coin_multiplier":
                return Text.ratio(plugin.events().coinMultiplier());
            case "date":
                return new SimpleDateFormat("dd/MM/yy").format(new Date());
            default:
                return null;
        }
    }

    private String personal(OfflinePlayer player, PlayerProfile profile, String key) {
        switch (key) {
            case "kills":
                return profile == null ? "0" : String.valueOf(profile.kills());
            case "kills_formatted":
                return profile == null ? "0" : Text.number(profile.kills());
            case "deaths":
                return profile == null ? "0" : String.valueOf(profile.deaths());
            case "deaths_formatted":
                return profile == null ? "0" : Text.number(profile.deaths());
            case "assists":
                return profile == null ? "0" : String.valueOf(profile.assists());
            case "coins":
                return profile == null ? "0" : String.valueOf(profile.coins());
            case "coins_formatted":
                return profile == null ? "0" : Text.number(profile.coins());
            case "killstreak":
                return profile == null ? "0" : String.valueOf(profile.killstreak());
            case "best_killstreak":
                return profile == null ? "0" : String.valueOf(profile.bestKillstreak());
            case "rating":
                return profile == null ? "0" : String.valueOf(profile.rating());
            case "rank":
                return profile == null ? Rank.NEWBIE.display() : Rank.fromRating(profile.rating()).display();
            case "rank_prefix": {
                Player online = Bukkit.getPlayer(player.getUniqueId());
                return online == null ? plugin.ranks().prefix(player.getUniqueId()) : plugin.ranks().prefix(online);
            }
            case "rank_name": {
                Player online = Bukkit.getPlayer(player.getUniqueId());
                return online == null ? plugin.ranks().display(player.getUniqueId()) : plugin.ranks().display(online);
            }
            case "rank_format": {
                Player online = Bukkit.getPlayer(player.getUniqueId());
                String prefix = online == null ? plugin.ranks().prefix(player.getUniqueId()) : plugin.ranks().prefix(online);
                return prefix + player.getName();
            }
            case "kdr":
                return profile == null ? "0.00" : Text.ratio(profile.kdr());
            case "blocks_placed":
                return profile == null ? "0" : Text.number(profile.blocksPlaced());
            case "kit":
                return kitDisplay(player, profile);
            case "build_mode":
                return String.valueOf(player.getPlayer() != null && plugin.buildMode().isBuilder(player.getUniqueId()));
            case "build_mode_status":
                return plugin.messages().get(player.getPlayer() != null
                        && plugin.buildMode().isBuilder(player.getUniqueId())
                        ? "placeholder.build-mode-on" : "placeholder.build-mode-off");
            case "spawn_protected":
                return String.valueOf(plugin.tracker().isProtected(player.getUniqueId()));
            default:
                return null;
        }
    }

    private String kitDisplay(OfflinePlayer offline, PlayerProfile profile) {
        Player online = offline.getPlayer();
        if (online == null || profile == null) {
            return NONE;
        }
        Kit kit = plugin.kits().resolveSelected(online, profile);
        return kit == null ? NONE : Text.color(kit.display());
    }

    private String rankedName(TopEntry entry) {
        String prefix = entry.uuid() == null ? "" : plugin.ranks().prefixFor(entry.uuid());
        return prefix + entry.name();
    }

    /** {@code top_<stat>_<position>} with an optional {@code _name} or {@code _value} suffix. */
    private String top(String key) {
        String[] parts = key.split("_");
        if (parts.length < 3) {
            return null;
        }
        Stat stat = Stat.fromKey(parts[1]);
        if (stat == null) {
            return null;
        }
        int position;
        try {
            position = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            return null;
        }
        String part = parts.length > 3 ? parts[3] : "";
        TopEntry entry = plugin.leaderboards().at(stat, position);
        switch (part) {
            case "name":
                return entry == null ? NONE : rankedName(entry);
            case "value":
                return entry == null ? "0" : stat.format(entry.value());
            case "":
                return entry == null ? NONE : rankedName(entry) + " - " + stat.format(entry.value());
            default:
                return null;
        }
    }
}
