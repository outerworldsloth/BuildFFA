package james.cyflixel.buildffa.command;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.config.Messages;
import james.cyflixel.buildffa.cosmetic.Cosmetic;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.data.Stat;
import james.cyflixel.buildffa.kit.Kit;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/** Admin commands that edit player data: coins, stats, kits and cosmetics. Targets must be online. */
public final class DataCommands {

    private DataCommands() {
    }

    public static void register(CommandNode root, final BuildFFAPlugin plugin) {
        root.add(coinsGroup(plugin));
        root.add(statsGroup(plugin));
        root.add(kitGroup(plugin));
        root.add(cosmeticGroup(plugin));
    }

    private static CommandNode coinsGroup(final BuildFFAPlugin plugin) {
        final Messages m = plugin.messages();
        CommandNode group = CommandNode.group("coins", "Edit player coin balances");

        group.add(CommandNode.leaf("give", "<player> <amount>", "Give coins to a player", ctx -> {
            ctx.require(2);
            Player target = ctx.onlinePlayer(0);
            long amount = positive(ctx, 1);
            PlayerProfile profile = plugin.profiles().require(target);
            profile.addCoins(amount);
            report(ctx, m, target, profile);
        }).completer(Completers.playerOnly()));

        group.add(CommandNode.leaf("take", "<player> <amount>", "Take coins from a player", ctx -> {
            ctx.require(2);
            Player target = ctx.onlinePlayer(0);
            long amount = positive(ctx, 1);
            PlayerProfile profile = plugin.profiles().require(target);
            profile.addCoins(-amount);
            report(ctx, m, target, profile);
        }).completer(Completers.playerOnly()));

        group.add(CommandNode.leaf("set", "<player> <amount>", "Set a player's coin balance", ctx -> {
            ctx.require(2);
            Player target = ctx.onlinePlayer(0);
            long amount = ctx.number(1);
            if (amount < 0) {
                throw new CommandException(m.get("command.invalid-number", "input", ctx.arg(1)));
            }
            PlayerProfile profile = plugin.profiles().require(target);
            profile.setCoins(amount);
            report(ctx, m, target, profile);
        }).completer(Completers.playerOnly()));
        return group;
    }

    private static CommandNode statsGroup(final BuildFFAPlugin plugin) {
        final Messages m = plugin.messages();
        final List<String> settable = new ArrayList<>();
        for (Stat stat : Stat.values()) {
            if (stat.isSettable()) {
                settable.add(stat.key());
            }
        }
        CommandNode group = CommandNode.group("stats", "Edit player statistics");

        group.add(CommandNode.leaf("set", "<player> <stat> <value>", "Set a statistic of a player", ctx -> {
            ctx.require(3);
            Player target = ctx.onlinePlayer(0);
            Stat stat = Stat.fromKey(ctx.choice(1, "stat", settable));
            long value = ctx.number(2);
            if (value < 0) {
                throw new CommandException(m.get("command.invalid-number", "input", ctx.arg(2)));
            }
            plugin.profiles().require(target).set(stat, value);
            m.send(ctx.sender(), "data.stat-set", "player", target.getName(), "stat", stat.title(),
                    "value", Text.number(value));
        }).completer(new CommandNode.Completer() {
            @Override
            public List<String> complete(org.bukkit.command.CommandSender sender, String[] args) {
                if (args.length == 1) {
                    return Completers.players();
                }
                return args.length == 2 ? settable : new ArrayList<String>();
            }
        }));

        group.add(CommandNode.leaf("reset", "<player>", "Reset kills, deaths, assists and streaks", ctx -> {
            ctx.require(1);
            Player target = ctx.onlinePlayer(0);
            plugin.profiles().require(target).resetStats();
            m.send(ctx.sender(), "data.stats-reset", "player", target.getName());
        }).completer(Completers.playerOnly()));
        return group;
    }

    private static CommandNode kitGroup(final BuildFFAPlugin plugin) {
        final Messages m = plugin.messages();
        final Supplier<Collection<String>> ids = new Supplier<Collection<String>>() {
            @Override
            public Collection<String> get() {
                return plugin.kits().ids();
            }
        };
        CommandNode group = CommandNode.group("kit", "Manage kits");

        group.add(CommandNode.leaf("list", "", "List the configured kits", ctx -> {
            for (Kit kit : plugin.kits().all()) {
                m.send(ctx.sender(), "data.kit-entry", "id", kit.id(), "name", kit.display(),
                        "price", Text.number(kit.price()));
            }
        }));

        group.add(CommandNode.leaf("give", "<player> <kit>", "Equip a kit on a player right now", ctx -> {
            ctx.require(2);
            Player target = ctx.onlinePlayer(0);
            Kit kit = kit(ctx, plugin, 1);
            plugin.kits().apply(target, kit, plugin.profiles().require(target));
            m.send(ctx.sender(), "data.kit-given", "player", target.getName(), "kit", kit.display());
        }).completer(Completers.playerThen(ids)));

        group.add(CommandNode.leaf("unlock", "<player> <kit>", "Unlock a kit for a player", ctx -> {
            ctx.require(2);
            Player target = ctx.onlinePlayer(0);
            Kit kit = kit(ctx, plugin, 1);
            plugin.profiles().require(target).unlockKit(kit.id());
            m.send(ctx.sender(), "data.kit-unlocked", "player", target.getName(), "kit", kit.display());
        }).completer(Completers.playerThen(ids)));

        group.add(CommandNode.leaf("lock", "<player> <kit>", "Take a purchased kit away again", ctx -> {
            ctx.require(2);
            Player target = ctx.onlinePlayer(0);
            Kit kit = kit(ctx, plugin, 1);
            plugin.profiles().require(target).lockKit(kit.id());
            m.send(ctx.sender(), "data.kit-locked", "player", target.getName(), "kit", kit.display());
        }).completer(Completers.playerThen(ids)));
        return group;
    }

    private static CommandNode cosmeticGroup(final BuildFFAPlugin plugin) {
        final Messages m = plugin.messages();
        final Supplier<Collection<String>> ids = new Supplier<Collection<String>>() {
            @Override
            public Collection<String> get() {
                return plugin.cosmetics().ids();
            }
        };
        CommandNode group = CommandNode.group("cosmetic", "Manage cosmetics");

        group.add(CommandNode.leaf("list", "", "List the configured cosmetics", ctx -> {
            for (Cosmetic cosmetic : plugin.cosmetics().all()) {
                m.send(ctx.sender(), "data.cosmetic-entry", "id", cosmetic.id(), "name", cosmetic.display(),
                        "type", cosmetic.type().title(), "price", Text.number(cosmetic.price()));
            }
        }));

        group.add(CommandNode.leaf("unlock", "<player> <cosmetic>", "Unlock a cosmetic for a player", ctx -> {
            ctx.require(2);
            Player target = ctx.onlinePlayer(0);
            Cosmetic cosmetic = cosmetic(ctx, plugin, 1);
            plugin.profiles().require(target).unlockCosmetic(cosmetic.id());
            m.send(ctx.sender(), "data.cosmetic-unlocked", "player", target.getName(), "cosmetic", cosmetic.display());
        }).completer(Completers.playerThen(ids)));

        group.add(CommandNode.leaf("lock", "<player> <cosmetic>", "Take a cosmetic away again", ctx -> {
            ctx.require(2);
            Player target = ctx.onlinePlayer(0);
            Cosmetic cosmetic = cosmetic(ctx, plugin, 1);
            plugin.profiles().require(target).lockCosmetic(cosmetic.id());
            m.send(ctx.sender(), "data.cosmetic-locked", "player", target.getName(), "cosmetic", cosmetic.display());
        }).completer(Completers.playerThen(ids)));
        return group;
    }

    private static long positive(CommandContext ctx, int index) throws CommandException {
        long value = ctx.number(index);
        if (value <= 0) {
            throw new CommandException(ctx.plugin().messages().get("command.invalid-number", "input", ctx.arg(index)));
        }
        return value;
    }

    private static Kit kit(CommandContext ctx, BuildFFAPlugin plugin, int index) throws CommandException {
        return plugin.kits().get(ctx.choice(index, "kit", plugin.kits().ids()));
    }

    private static Cosmetic cosmetic(CommandContext ctx, BuildFFAPlugin plugin, int index) throws CommandException {
        return plugin.cosmetics().get(ctx.choice(index, "cosmetic", plugin.cosmetics().ids()));
    }

    private static void report(CommandContext ctx, Messages m, Player target, PlayerProfile profile) {
        m.send(ctx.sender(), "data.coins-now", "player", target.getName(), "coins", Text.number(profile.coins()));
    }
}
