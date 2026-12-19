package james.cyflixel.buildffa.command;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.data.Rank;
import james.cyflixel.buildffa.data.Stat;
import james.cyflixel.buildffa.data.TopEntry;
import james.cyflixel.buildffa.gui.CosmeticsMenu;
import james.cyflixel.buildffa.gui.KitEditorMenu;
import james.cyflixel.buildffa.gui.KitMenu;
import james.cyflixel.buildffa.gui.MapVoteMenu;
import james.cyflixel.buildffa.gui.ShopMenu;
import james.cyflixel.buildffa.kit.Kit;
import james.cyflixel.buildffa.rotation.MapVote;
import james.cyflixel.buildffa.rotation.RotationService;
import james.cyflixel.buildffa.util.Suggestions;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Commands available to regular players: menus, stats, leaderboards, map voting and the build toggle. */
public final class PlayerCommands implements CommandExecutor, TabCompleter {

    private final BuildFFAPlugin plugin;

    public PlayerCommands(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "kits": {
                Player player = requirePlayer(sender);
                if (player != null) {
                    new KitMenu(plugin, player).open();
                }
                return true;
            }
            case "kiteditor":
                kitEditor(sender, args);
                return true;
            case "shop": {
                Player player = requirePlayer(sender);
                if (player != null) {
                    new ShopMenu(plugin, player).open();
                }
                return true;
            }
            case "cosmetics": {
                Player player = requirePlayer(sender);
                if (player != null) {
                    new CosmeticsMenu(plugin, player).open();
                }
                return true;
            }
            case "stats":
                stats(sender, args);
                return true;
            case "top":
                top(sender, args);
                return true;
            case "vote":
                vote(sender, args);
                return true;
            case "build":
                build(sender, args);
                return true;
            default:
                return false;
        }
    }

    /** @return the sender as a player, or {@code null} after telling a non-player that the command is players only */
    private Player requirePlayer(CommandSender sender) {
        if (sender instanceof Player) {
            return (Player) sender;
        }
        plugin.messages().send(sender, "command.players-only");
        return null;
    }

    private void kitEditor(CommandSender sender, String[] args) {
        Player player = requirePlayer(sender);
        if (player == null) {
            return;
        }
        PlayerProfile profile = plugin.profiles().require(player);
        Kit kit;
        if (args.length > 0) {
            kit = plugin.kits().get(args[0]);
            if (kit == null) {
                sendUnknown(sender, "kit", args[0], plugin.kits().ids());
                return;
            }
        } else {
            kit = plugin.kits().resolveSelected(player, profile);
        }
        if (kit == null || !plugin.kits().isUnlocked(player, profile, kit)) {
            plugin.messages().send(sender, "kit.locked", "kit", kit == null ? "?" : kit.display());
            return;
        }
        new KitEditorMenu(plugin, player, kit).open();
    }

    private void stats(CommandSender sender, String[] args) {
        Player target;
        if (args.length > 0) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                List<String> names = new ArrayList<>(Completers.players());
                sendUnknown(sender, "player", args[0], names);
                return;
            }
        } else if (sender instanceof Player) {
            target = (Player) sender;
        } else {
            plugin.messages().send(sender, "command.players-only");
            return;
        }

        PlayerProfile profile = plugin.profiles().require(target);
        for (String line : plugin.messages().getList("stats.lines",
                "player", target.getName(),
                "kills", Text.number(profile.kills()),
                "deaths", Text.number(profile.deaths()),
                "assists", Text.number(profile.assists()),
                "kdr", Text.ratio(profile.kdr()),
                "streak", String.valueOf(profile.killstreak()),
                "best", String.valueOf(profile.bestKillstreak()),
                "rating", String.valueOf(profile.rating()),
                "rank", Text.color(Rank.fromRating(profile.rating()).display()),
                "coins", Text.number(profile.coins()),
                "blocks", Text.number(profile.blocksPlaced()))) {
            sender.sendMessage(line);
        }
    }

    private void top(CommandSender sender, String[] args) {
        Stat stat = Stat.KILLS;
        if (args.length > 0) {
            stat = Stat.fromKey(args[0]);
            if (stat == null) {
                List<String> keys = new ArrayList<>();
                for (Stat s : Stat.values()) {
                    keys.add(s.key());
                }
                sendUnknown(sender, "statistic", args[0], keys);
                return;
            }
        }
        List<TopEntry> entries = plugin.leaderboards().top(stat);
        plugin.messages().send(sender, "top.header", "stat", stat.title());
        if (entries.isEmpty()) {
            plugin.messages().send(sender, "top.empty");
            return;
        }
        for (int i = 0; i < entries.size(); i++) {
            TopEntry entry = entries.get(i);
            plugin.messages().send(sender, "top.entry", "position", String.valueOf(i + 1),
                    "player", (entry.uuid() == null ? "" : plugin.ranks().prefixFor(entry.uuid())) + entry.name(), "value", stat.format(entry.value()));
        }
    }

    private void vote(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            plugin.messages().send(sender, "command.players-only");
            return;
        }
        Player player = (Player) sender;
        MapVote vote = plugin.rotation().currentVote();
        if (vote == null) {
            plugin.messages().send(player, "vote.none");
            return;
        }
        if (args.length == 0) {
            new MapVoteMenu(plugin, player).open();
            return;
        }

        String id = args[0].toLowerCase(Locale.ROOT);
        RotationService.VoteResult result = plugin.rotation().vote(player, id);
        if (result == RotationService.VoteResult.CAST) {
            Arena arena = plugin.arenas().get(id);
            plugin.messages().send(player, "vote.cast", "arena", arena == null ? id : arena.displayName());
        } else {
            List<String> ids = new ArrayList<>();
            for (Arena arena : vote.candidates()) {
                ids.add(arena.id());
            }
            sendUnknown(sender, "map", args[0], ids);
        }
    }

    private void build(CommandSender sender, String[] args) {
        Player target;
        if (args.length > 0) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sendUnknown(sender, "player", args[0], Completers.players());
                return;
            }
        } else if (sender instanceof Player) {
            target = (Player) sender;
        } else {
            plugin.messages().send(sender, "command.players-only");
            return;
        }
        plugin.buildMode().toggle(sender, target);
    }

    private void sendUnknown(CommandSender sender, String kind, String input, java.util.Collection<String> options) {
        plugin.messages().send(sender, "command.unknown-argument", "kind", kind, "input", input);
        List<String> matches = Suggestions.closest(input, options, 3);
        if (!matches.isEmpty()) {
            plugin.messages().send(sender, "command.did-you-mean", "suggestions", Text.join(matches, ", "));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1) {
            return Collections.emptyList();
        }
        List<String> options = new ArrayList<>();
        switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "kiteditor":
                options.addAll(plugin.kits().ids());
                break;
            case "stats":
                options.addAll(Completers.players());
                break;
            case "build":
                if (sender.hasPermission("buildffa.build.others")) {
                    options.addAll(Completers.players());
                }
                break;
            case "top":
                for (Stat stat : Stat.values()) {
                    options.add(stat.key());
                }
                break;
            case "vote":
                MapVote vote = plugin.rotation().currentVote();
                if (vote != null) {
                    for (Arena arena : vote.candidates()) {
                        options.add(arena.id());
                    }
                }
                break;
            default:
                break;
        }
        String partial = args[0].toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(partial)) {
                out.add(option);
            }
        }
        return out;
    }
}
