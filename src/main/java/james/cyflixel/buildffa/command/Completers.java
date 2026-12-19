package james.cyflixel.buildffa.command;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** Reusable tab completion sources. */
final class Completers {

    private Completers() {
    }

    static List<String> players() {
        List<String> names = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            names.add(player.getName());
        }
        return names;
    }

    /** Completes the first argument from {@code supplier}. */
    static CommandNode.Completer first(final Supplier<? extends Collection<String>> supplier) {
        return new CommandNode.Completer() {
            @Override
            public List<String> complete(CommandSender sender, String[] args) {
                if (args.length == 1) {
                    return new ArrayList<>(supplier.get());
                }
                return Collections.emptyList();
            }
        };
    }

    /** Completes an online player first, then a value from {@code supplier}. */
    static CommandNode.Completer playerThen(final Supplier<? extends Collection<String>> supplier) {
        return new CommandNode.Completer() {
            @Override
            public List<String> complete(CommandSender sender, String[] args) {
                if (args.length == 1) {
                    return players();
                }
                if (args.length == 2) {
                    return new ArrayList<>(supplier.get());
                }
                return Collections.emptyList();
            }
        };
    }

    static CommandNode.Completer playerOnly() {
        return new CommandNode.Completer() {
            @Override
            public List<String> complete(CommandSender sender, String[] args) {
                return args.length == 1 ? players() : Collections.<String>emptyList();
            }
        };
    }
}
