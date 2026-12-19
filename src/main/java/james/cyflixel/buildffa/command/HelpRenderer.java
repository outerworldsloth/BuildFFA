package james.cyflixel.buildffa.command;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Prints the paged command list. Only commands the sender is allowed to run are
 * listed, so the help doubles as a permission-aware reference for staff.
 */
public final class HelpRenderer {

    private static final int PAGE_SIZE = 9;

    private final BuildFFAPlugin plugin;

    public HelpRenderer(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * @param scope    the node whose subtree is listed
     * @param basePath the text typed to reach it, for example {@code buildffa arena}
     */
    public void show(CommandSender sender, CommandNode scope, String basePath, int page) {
        List<Entry> entries = new ArrayList<>();
        collect(sender, scope, basePath, entries);
        Collections.sort(entries, new Comparator<Entry>() {
            @Override
            public int compare(Entry a, Entry b) {
                return a.command.compareToIgnoreCase(b.command);
            }
        });

        int pages = Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.max(1, Math.min(pages, page));
        int from = (current - 1) * PAGE_SIZE;
        int to = Math.min(entries.size(), from + PAGE_SIZE);

        sender.sendMessage(plugin.messages().get("help.line"));
        sender.sendMessage(plugin.messages().get("help.title", "scope", basePath));
        for (Entry entry : entries.subList(from, to)) {
            sender.sendMessage(plugin.messages().get("help.entry", "command", entry.command,
                    "description", entry.description));
        }
        if (pages > 1) {
            sender.sendMessage(plugin.messages().get("help.page", "page", String.valueOf(current),
                    "pages", String.valueOf(pages), "command", "/" + basePath + " help"));
        }
        sender.sendMessage(plugin.messages().get("help.line"));
    }

    private void collect(CommandSender sender, CommandNode node, String path, List<Entry> out) {
        for (CommandNode child : node.children()) {
            if (!child.canUse(sender)) {
                continue;
            }
            String childPath = path + " " + child.name();
            if (child.isGroup()) {
                collect(sender, child, childPath, out);
            } else {
                String usage = child.usage().isEmpty() ? "" : " " + child.usage();
                out.add(new Entry("/" + childPath + usage, child.description()));
            }
        }
    }

    private static final class Entry {
        private final String command;
        private final String description;

        private Entry(String command, String description) {
            this.command = command;
            this.description = description;
        }
    }
}
