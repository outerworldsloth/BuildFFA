package james.cyflixel.buildffa.command;

import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * One node of the admin command tree. A node is either a group with children
 * (such as {@code arena}) or a leaf that runs a handler (such as
 * {@code arena create}).
 */
public final class CommandNode {

    @FunctionalInterface
    public interface Handler {
        void run(CommandContext context) throws CommandException;
    }

    @FunctionalInterface
    public interface Completer {
        /** @param args the arguments typed after this node, the last one being the partial word */
        List<String> complete(CommandSender sender, String[] args);
    }

    private final String name;
    private final String usage;
    private final String description;
    private final Handler handler;
    private final Map<String, CommandNode> children = new TreeMap<>();
    private final Map<String, CommandNode> lookup = new HashMap<>();
    private final List<String> aliases = new ArrayList<>();
    private String permission;
    private Completer completer;

    private CommandNode(String name, String usage, String description, Handler handler) {
        this.name = name;
        this.usage = usage;
        this.description = description;
        this.handler = handler;
    }

    public static CommandNode group(String name, String description) {
        return new CommandNode(name, "", description, null);
    }

    public static CommandNode leaf(String name, String usage, String description, Handler handler) {
        return new CommandNode(name, usage, description, handler);
    }

    public CommandNode aliases(String... values) {
        for (String alias : values) {
            aliases.add(alias.toLowerCase(Locale.ROOT));
        }
        return this;
    }

    public CommandNode permission(String value) {
        this.permission = value;
        return this;
    }

    public CommandNode completer(Completer value) {
        this.completer = value;
        return this;
    }

    /** Adds a child. Aliases must be set on the child before it is added. */
    public CommandNode add(CommandNode child) {
        children.put(child.name, child);
        lookup.put(child.name, child);
        for (String alias : child.aliases) {
            lookup.put(alias, child);
        }
        return this;
    }

    public String name() {
        return name;
    }

    public String usage() {
        return usage;
    }

    public String description() {
        return description;
    }

    public boolean isGroup() {
        return handler == null;
    }

    public Collection<CommandNode> children() {
        return Collections.unmodifiableCollection(children.values());
    }

    public CommandNode find(String token) {
        return lookup.get(token.toLowerCase(Locale.ROOT));
    }

    /** Names and aliases a sender may use at this level. */
    public List<String> visibleNames(CommandSender sender) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, CommandNode> entry : lookup.entrySet()) {
            if (entry.getValue().canUse(sender)) {
                out.add(entry.getKey());
            }
        }
        Collections.sort(out);
        return out;
    }

    public boolean canUse(CommandSender sender) {
        return permission == null || sender.hasPermission(permission);
    }

    public void run(CommandContext context) throws CommandException {
        handler.run(context);
    }

    public List<String> complete(CommandSender sender, String[] args) {
        return completer == null ? Collections.<String>emptyList() : completer.complete(sender, args);
    }
}
