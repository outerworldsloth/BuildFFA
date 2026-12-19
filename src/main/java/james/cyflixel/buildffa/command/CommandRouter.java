package james.cyflixel.buildffa.command;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.gui.admin.AdminMenu;
import org.bukkit.entity.Player;
import james.cyflixel.buildffa.util.Suggestions;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Entry point of {@code /buildffa}. Walks the command tree, and turns mistakes
 * into helpful output: the correct usage for a wrong argument count, and
 * "Did you mean" suggestions for a misspelt subcommand or value.
 *
 * <p>The whole command is staff only. Anyone without the permission gets the
 * same reply as for a command that does not exist, so its presence is not
 * advertised to regular players.
 */
public final class CommandRouter implements CommandExecutor, TabCompleter {

    public static final String PERMISSION = "buildffa.admin";

    private final BuildFFAPlugin plugin;
    private final CommandNode root;
    private final HelpRenderer help;

    public CommandRouter(BuildFFAPlugin plugin, CommandNode root, HelpRenderer help) {
        this.plugin = plugin;
        this.root = root;
        this.help = help;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            plugin.messages().send(sender, "command.unknown");
            return true;
        }

        if (args.length == 0) {
            if (sender instanceof Player) new AdminMenu(plugin, (Player) sender).open();
            else help.show(sender, root, command.getName(), 1);
            return true;
        }

        String base = command.getName();
        CommandNode node = root;
        StringBuilder path = new StringBuilder(base);
        int index = 0;

        while (node.isGroup()) {
            if (index >= args.length) {
                help.show(sender, node, path.toString(), 1);
                return true;
            }
            if ("help".equalsIgnoreCase(args[index]) || "?".equalsIgnoreCase(args[index])) {
                int page = index + 1 < args.length ? parsePage(args[index + 1]) : 1;
                help.show(sender, node, path.toString(), page);
                return true;
            }
            CommandNode next = node.find(args[index]);
            if (next == null || !next.canUse(sender)) {
                unknownSubcommand(sender, node, path.toString(), args[index]);
                return true;
            }
            node = next;
            path.append(' ').append(next.name());
            index++;
        }

        String[] rest = new String[args.length - index];
        System.arraycopy(args, index, rest, 0, rest.length);
        try {
            node.run(new CommandContext(plugin, sender, rest));
        } catch (UsageException e) {
            String usage = "/" + path + (node.usage().isEmpty() ? "" : " " + node.usage());
            plugin.messages().send(sender, "command.usage", "usage", usage);
        } catch (CommandException e) {
            sender.sendMessage(e.getMessage());
        }
        return true;
    }

    private int parsePage(String value) {
        try { return Math.max(1, Integer.parseInt(value)); }
        catch (NumberFormatException ignored) { return 1; }
    }

    private void unknownSubcommand(CommandSender sender, CommandNode node, String path, String input) {
        plugin.messages().send(sender, "command.unknown-subcommand", "input", input);
        List<String> matches = Suggestions.closest(input, node.visibleNames(sender), 3);
        if (!matches.isEmpty()) {
            List<String> formatted = new ArrayList<>();
            for (String match : matches) {
                formatted.add("/" + path + " " + match);
            }
            plugin.messages().send(sender, "command.did-you-mean", "suggestions", Text.join(formatted, ", "));
        }
        plugin.messages().send(sender, "command.help-hint", "command", "/" + path + " help");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION) || args.length == 0) {
            return Collections.emptyList();
        }
        CommandNode node = root;
        int index = 0;
        while (node.isGroup() && index < args.length - 1) {
            CommandNode next = node.find(args[index]);
            if (next == null || !next.canUse(sender)) {
                return Collections.emptyList();
            }
            node = next;
            index++;
        }

        String partial = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> candidates;
        if (node.isGroup()) {
            candidates = node.visibleNames(sender);
        } else {
            String[] typed = new String[args.length - index];
            System.arraycopy(args, index, typed, 0, typed.length);
            candidates = node.complete(sender, typed);
        }

        List<String> out = new ArrayList<>();
        for (String candidate : candidates) {
            if (candidate.toLowerCase(Locale.ROOT).startsWith(partial)) {
                out.add(candidate);
            }
        }
        return out;
    }
}
