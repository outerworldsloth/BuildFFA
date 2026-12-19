package james.cyflixel.buildffa.command;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.util.Suggestions;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Arguments of one command invocation (everything after the matched node) plus
 * lookup helpers. A failed lookup throws a {@link CommandException} carrying a
 * "Did you mean" hint, so handlers never format error messages themselves.
 */
public final class CommandContext {

    private final BuildFFAPlugin plugin;
    private final CommandSender sender;
    private final String[] args;

    public CommandContext(BuildFFAPlugin plugin, CommandSender sender, String[] args) {
        this.plugin = plugin;
        this.sender = sender;
        this.args = args;
    }

    public BuildFFAPlugin plugin() {
        return plugin;
    }

    public CommandSender sender() {
        return sender;
    }

    public int size() {
        return args.length;
    }

    public String arg(int index) {
        return args[index];
    }

    /** Requires at least {@code count} arguments. */
    public void require(int count) throws UsageException {
        if (args.length < count) {
            throw new UsageException();
        }
    }

    /** Arguments from {@code from} onwards joined with spaces. */
    public String rest(int from) {
        StringBuilder out = new StringBuilder();
        for (int i = from; i < args.length; i++) {
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(args[i]);
        }
        return out.toString();
    }

    public Player player() throws CommandException {
        if (sender instanceof Player) {
            return (Player) sender;
        }
        throw new CommandException(plugin.messages().get("command.players-only"));
    }

    public Player onlinePlayer(int index) throws CommandException {
        String name = args[index];
        Player exact = Bukkit.getPlayerExact(name);
        if (exact != null) {
            return exact;
        }
        List<String> names = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            names.add(online.getName());
        }
        throw unknown("player", name, names);
    }

    public Arena arena(int index) throws CommandException {
        Arena arena = plugin.arenas().get(args[index]);
        if (arena == null) {
            throw unknown("arena", args[index], plugin.arenas().ids());
        }
        return arena;
    }

    /** Case-insensitive pick from a fixed set of valid values. */
    public String choice(int index, String kind, Collection<String> options) throws CommandException {
        for (String option : options) {
            if (option.equalsIgnoreCase(args[index])) {
                return option;
            }
        }
        throw unknown(kind, args[index], options);
    }

    public int integer(int index) throws CommandException {
        try {
            return Integer.parseInt(args[index]);
        } catch (NumberFormatException e) {
            throw new CommandException(plugin.messages().get("command.invalid-number", "input", args[index]));
        }
    }

    public long number(int index) throws CommandException {
        try {
            return Long.parseLong(args[index]);
        } catch (NumberFormatException e) {
            throw new CommandException(plugin.messages().get("command.invalid-number", "input", args[index]));
        }
    }

    public CommandException unknown(String kind, String input, Collection<String> options) {
        String message = plugin.messages().get("command.unknown-argument", "kind", kind, "input", input);
        List<String> suggestions = Suggestions.closest(input, options, 3);
        if (!suggestions.isEmpty()) {
            message += " " + plugin.messages().get("command.did-you-mean", "suggestions", Text.join(suggestions, ", "));
        }
        return new CommandException(message);
    }
}
