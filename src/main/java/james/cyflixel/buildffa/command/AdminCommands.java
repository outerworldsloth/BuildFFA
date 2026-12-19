package james.cyflixel.buildffa.command;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.arena.ArenaManager;
import james.cyflixel.buildffa.arena.SpawnPoint;
import james.cyflixel.buildffa.config.Messages;
import james.cyflixel.buildffa.event.FfaEvent;
import james.cyflixel.buildffa.gui.admin.AdminMenu;
import james.cyflixel.buildffa.gui.admin.ArenaEditMenu;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.io.File;
import java.util.function.Supplier;

/** General administration: help, reload, arenas, map rotation and events. */
public final class AdminCommands {

    private static final String ID_PATTERN = "[a-z0-9_-]{1,24}";

    private AdminCommands() {
    }

    public static void register(final CommandNode root, final BuildFFAPlugin plugin, final HelpRenderer help) {
        final Messages m = plugin.messages();

        root.add(CommandNode.leaf("help", "[page]", "Show the list of admin commands", ctx -> {
            int page = ctx.size() > 0 ? ctx.integer(0) : 1;
            help.show(ctx.sender(), root, "buildffa", page);
        }).aliases("?"));

        root.add(CommandNode.leaf("reload", "", "Reload every configuration file", ctx -> {
            plugin.reloadAll();
            m.send(ctx.sender(), "admin.reloaded");
        }));

        root.add(CommandNode.leaf("save", "", "Save all player data and refresh the leaderboards", ctx -> {
            plugin.profiles().saveAllAsync();
            plugin.leaderboards().refresh();
            m.send(ctx.sender(), "admin.saved");
        }));

        root.add(CommandNode.leaf("info", "", "Show the plugin status", ctx -> {
            Arena current = plugin.arenas().current();
            FfaEvent event = plugin.events().active();
            for (String line : m.getList("admin.info",
                    "version", plugin.getDescription().getVersion(),
                    "arena", current == null ? "none" : current.id(),
                    "arenas", String.valueOf(plugin.arenas().all().size()),
                    "players", String.valueOf(Bukkit.getOnlinePlayers().size()),
                    "builders", String.valueOf(plugin.buildMode().count()),
                    "blocks", String.valueOf(plugin.blocks().size()),
                    "kits", String.valueOf(plugin.kits().all().size()),
                    "event", event == null ? "none" : event.id())) {
                ctx.sender().sendMessage(line);
            }
        }));

        root.add(CommandNode.leaf("build", "[player]", "Toggle build mode for yourself or another player", ctx -> {
            Player target = ctx.size() > 0 ? ctx.onlinePlayer(0) : ctx.player();
            plugin.buildMode().toggle(ctx.sender(), target);
        }).completer(Completers.playerOnly()));

        root.add(CommandNode.leaf("clearblocks", "", "Remove every temporary block right now", ctx -> {
            int count = plugin.blocks().size();
            plugin.blocks().clearAll();
            m.send(ctx.sender(), "admin.blocks-cleared", "count", String.valueOf(count));
        }));

        root.add(CommandNode.leaf("menu", "", "Open the visual admin menu", ctx -> {
            new AdminMenu(plugin, ctx.player()).open();
        }).aliases("gui", "panel"));

        root.add(arenaGroup(plugin));
        root.add(mapGroup(plugin));
        root.add(eventGroup(plugin));
        root.add(rankGroup(plugin));
        root.add(hologramGroup(plugin));
    }

    // ---- arena ----------------------------------------------------------

    private static CommandNode arenaGroup(final BuildFFAPlugin plugin) {
        final Messages m = plugin.messages();
        final ArenaManager arenas = plugin.arenas();
        final Supplier<Collection<String>> ids = new Supplier<Collection<String>>() {
            @Override
            public Collection<String> get() {
                return arenas.ids();
            }
        };

        CommandNode group = CommandNode.group("arena", "Manage arenas");

        group.add(CommandNode.leaf("create", "<id> [world]", "Create an arena in a world", ctx -> {
            ctx.require(1);
            String id = ctx.arg(0).toLowerCase(Locale.ROOT);
            if (!id.matches(ID_PATTERN)) {
                throw new CommandException(m.get("arena.invalid-id"));
            }
            String world = ctx.size() > 1 ? ctx.arg(1) : ctx.player().getWorld().getName();
            if (Bukkit.getWorld(world) == null) {
                List<String> worlds = new ArrayList<>();
                for (World w : Bukkit.getWorlds()) {
                    worlds.add(w.getName());
                }
                throw ctx.unknown("world", world, worlds);
            }
            if (arenas.create(id, world) == null) {
                throw new CommandException(m.get("arena.exists", "arena", id));
            }
            m.send(ctx.sender(), "arena.created", "arena", id, "world", world);
        }));

        group.add(CommandNode.leaf("delete", "<id>", "Delete an arena", ctx -> {
            ctx.require(1);
            Arena arena = ctx.arena(0);
            if (arena.equals(arenas.current())) {
                throw new CommandException(m.get("arena.is-current", "arena", arena.id()));
            }
            arenas.delete(arena.id());
            m.send(ctx.sender(), "arena.deleted", "arena", arena.id());
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("list", "", "List all arenas", ctx -> {
            if (arenas.all().isEmpty()) {
                m.send(ctx.sender(), "arena.none");
                return;
            }
            for (Arena arena : arenas.all()) {
                String state = arena.equals(arenas.current()) ? m.get("arena.state-active")
                        : arena.isPlayable() ? "" : m.get("arena.state-unplayable");
                m.send(ctx.sender(), "arena.list-entry", "id", arena.id(), "name", arena.displayName(),
                        "world", arena.worldName(), "spawns", String.valueOf(arena.spawns().size()), "state", state);
            }
        }));

        group.add(CommandNode.leaf("info", "<id>", "Show the details of an arena", ctx -> {
            ctx.require(1);
            Arena arena = ctx.arena(0);
            for (String line : m.getList("arena.info", "id", arena.id(), "name", arena.displayName(),
                    "world", arena.worldName(), "spawns", String.valueOf(arena.spawns().size()),
                    "void", String.valueOf(arena.voidY()), "height", String.valueOf(arena.maxBuildY()),
                    "icon", arena.icon().name())) {
                ctx.sender().sendMessage(line);
            }
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("addspawn", "<id>", "Add a spawn point at your position", ctx -> {
            ctx.require(1);
            Player player = ctx.player();
            Arena arena = ctx.arena(0);
            if (!player.getWorld().getName().equals(arena.worldName())) {
                throw new CommandException(m.get("arena.wrong-world", "world", arena.worldName()));
            }
            arena.addSpawn(SpawnPoint.of(player.getLocation()));
            if (arenas.current() == null && arena.isPlayable()) {
                arenas.setCurrent(arena);
                m.send(ctx.sender(), "arena.now-active", "arena", arena.id());
            }
            arenas.save();
            m.send(ctx.sender(), "arena.spawn-added", "arena", arena.id(), "count", String.valueOf(arena.spawns().size()));
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("clearspawns", "<id>", "Remove every spawn point of an arena", ctx -> {
            ctx.require(1);
            Arena arena = ctx.arena(0);
            arena.clearSpawns();
            arenas.save();
            m.send(ctx.sender(), "arena.spawns-cleared", "arena", arena.id());
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("setvoid", "<id> [y]", "Set the height below which players die", ctx -> {
            ctx.require(1);
            Arena arena = ctx.arena(0);
            arena.setVoidY(ctx.size() > 1 ? ctx.integer(1) : ctx.player().getLocation().getBlockY());
            arenas.save();
            m.send(ctx.sender(), "arena.void-set", "arena", arena.id(), "y", String.valueOf(arena.voidY()));
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("setheight", "<id> [y]", "Set the highest block players may build at", ctx -> {
            ctx.require(1);
            Arena arena = ctx.arena(0);
            arena.setMaxBuildY(ctx.size() > 1 ? ctx.integer(1) : ctx.player().getLocation().getBlockY());
            arenas.save();
            m.send(ctx.sender(), "arena.height-set", "arena", arena.id(), "y", String.valueOf(arena.maxBuildY()));
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("setname", "<id> <name...>", "Set the display name of an arena", ctx -> {
            ctx.require(2);
            Arena arena = ctx.arena(0);
            arena.setDisplayName(ctx.rest(1));
            arenas.save();
            m.send(ctx.sender(), "arena.name-set", "arena", arena.id(), "name", arena.displayName());
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("seticon", "<id> <material>", "Set the icon shown in the map vote", ctx -> {
            ctx.require(2);
            Arena arena = ctx.arena(0);
            Material material = Material.matchMaterial(ctx.arg(1));
            if (material == null) {
                List<String> names = new ArrayList<>();
                for (Material candidate : Material.values()) {
                    names.add(candidate.name());
                }
                throw ctx.unknown("material", ctx.arg(1), names);
            }
            arena.setIcon(material);
            arenas.save();
            m.send(ctx.sender(), "arena.icon-set", "arena", arena.id(), "icon", material.name());
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("tp", "<id>", "Teleport to an arena spawn", ctx -> {
            ctx.require(1);
            Player player = ctx.player();
            Arena arena = ctx.arena(0);
            Location target = arena.randomSpawn();
            if (target == null) {
                throw new CommandException(m.get("arena.not-playable", "arena", arena.id()));
            }
            player.teleport(target);
        }).completer(Completers.first(ids)));

        return group;
    }

    // ---- map rotation ---------------------------------------------------

    private static CommandNode mapGroup(final BuildFFAPlugin plugin) {
        final Messages m = plugin.messages();
        CommandNode group = CommandNode.group("map", "Control the active map and rotation");

        group.add(CommandNode.leaf("import", "<source>", "Import a folder or ZIP from plugins/BuildFFA/maps", ctx -> {
            ctx.require(1);
            final Player player = ctx.player();
            File source = new File(new File(plugin.getDataFolder(), "maps"), ctx.arg(0));
            plugin.mapImporter().importAsync(player, source, arena -> {
                player.sendMessage("§aMap template imported: §f" + arena.displayName()
                        + "§a. Use the editor to select POS1/POS2 and paste it into the existing world.");
                new ArenaEditMenu(plugin, player, arena.id()).open();
            }, error -> player.sendMessage("§c" + error));
        }).completer(Completers.first(new Supplier<Collection<String>>() {
            @Override public Collection<String> get() {
                List<String> names = new ArrayList<>();
                for (File file : plugin.mapImporter().availableSources()) names.add(file.getName());
                return names;
            }
        })));

        group.add(CommandNode.leaf("set", "<arena>", "Switch to an arena right now", ctx -> {
            ctx.require(1);
            Arena arena = ctx.arena(0);
            if (!arena.isPlayable()) {
                throw new CommandException(m.get("arena.not-playable", "arena", arena.id()));
            }
            plugin.rotation().switchTo(arena);
        }).completer(Completers.first(new Supplier<Collection<String>>() {
            @Override
            public Collection<String> get() {
                return plugin.arenas().ids();
            }
        })));

        group.add(CommandNode.leaf("next", "", "Skip to the next map (uses the vote result if one is running)", ctx -> {
            plugin.rotation().advance();
        }));

        group.add(CommandNode.leaf("vote", "", "Start a map vote now", ctx -> {
            if (!plugin.rotation().startVote()) {
                throw new CommandException(m.get("map.cannot-vote"));
            }
        }));

        group.add(CommandNode.leaf("cancelvote", "", "Cancel the running map vote", ctx -> {
            plugin.rotation().cancelVote();
            m.send(ctx.sender(), "map.vote-cancelled");
        }));

        group.add(CommandNode.leaf("timer", "<seconds>", "Set the time left until the map changes", ctx -> {
            ctx.require(1);
            plugin.rotation().setSecondsRemaining(ctx.integer(0));
            m.send(ctx.sender(), "map.timer-set", "seconds", String.valueOf(plugin.rotation().secondsRemaining()),
                    "unit", plugin.rotation().secondsRemaining() == 1 ? "second" : "seconds");
        }));
        return group;
    }


    private static CommandNode hologramGroup(final BuildFFAPlugin plugin) {
        CommandNode group = CommandNode.group("hologram", "Manage floating leaderboard displays");
        group.add(CommandNode.leaf("set", "<kills|rating|killstreak|division>", "Place a leaderboard hologram at your position", ctx -> {
            ctx.require(1);
            String key = ctx.arg(0).toLowerCase(Locale.ROOT);
            if (!(key.equals("kills") || key.equals("rating") || key.equals("killstreak") || key.equals("division"))) {
                throw new CommandException("Choose kills, rating, killstreak or division.");
            }
            Player player = ctx.player();
            plugin.holograms().set(key, player.getLocation());
            ctx.sender().sendMessage("&aPlaced the " + key + " leaderboard hologram.".replace('&', '\u00a7'));
        }));
        return group;
    }

    // ---- ranks ----------------------------------------------------------

    private static CommandNode rankGroup(final BuildFFAPlugin plugin) {
        CommandNode group = CommandNode.group("rank", "Manage rank prefixes and player assignments");
        group.add(CommandNode.leaf("list", "", "List configured ranks", ctx -> {
            for (james.cyflixel.buildffa.rank.RankManager.RankEntry rank : plugin.ranks().all()) {
                ctx.sender().sendMessage("§e" + rank.id + " §7- " + org.bukkit.ChatColor.translateAlternateColorCodes('&', rank.prefix)
                        + " §8(priority " + rank.priority + ")");
            }
        }));
        group.add(CommandNode.leaf("add", "<id> <display> <prefix...>", "Create a custom rank", ctx -> {
            ctx.require(3);
            try {
                plugin.ranks().create(ctx.arg(0), ctx.arg(1), ctx.rest(2));
                ctx.sender().sendMessage("§aCreated rank §f" + ctx.arg(0) + "§a.");
            } catch (IllegalArgumentException ex) {
                throw new CommandException("§c" + ex.getMessage());
            }
        }));
        group.add(CommandNode.leaf("set", "<player> <rank|none>", "Assign a rank to an online player", ctx -> {
            ctx.require(2);
            Player target = ctx.onlinePlayer(0);
            String rank = ctx.arg(1);
            if (!"none".equalsIgnoreCase(rank) && plugin.ranks().get(rank) == null) {
                throw ctx.unknown("rank", rank, plugin.ranks().all().stream()
                        .map(entry -> entry.id).collect(java.util.stream.Collectors.toList()));
            }
            plugin.ranks().set(target, rank);
            ctx.sender().sendMessage("§aUpdated rank for §f" + target.getName() + "§a.");
        }));
        group.add(CommandNode.leaf("remove", "<rank>", "Remove a custom rank", ctx -> {
            ctx.require(1);
            if (!plugin.ranks().remove(ctx.arg(0))) throw new CommandException("§cThat rank does not exist or is a built-in rank.");
            ctx.sender().sendMessage("§aCustom rank removed.");
        }));
        return group;
    }

    // ---- events ---------------------------------------------------------

    private static CommandNode eventGroup(final BuildFFAPlugin plugin) {
        final Messages m = plugin.messages();
        CommandNode group = CommandNode.group("event", "Start and stop random events");

        group.add(CommandNode.leaf("list", "", "List the configured events", ctx -> {
            for (FfaEvent event : plugin.events().all()) {
                m.send(ctx.sender(), "event.list-entry", "id", event.id(), "name", event.display(),
                        "time", String.valueOf(event.durationSeconds()));
            }
        }));

        group.add(CommandNode.leaf("start", "<event>", "Start an event now", ctx -> {
            ctx.require(1);
            String id = ctx.choice(0, "event", plugin.events().ids());
            if (!plugin.events().start(id)) {
                throw new CommandException(m.get("event.cannot-start", "event", id));
            }
        }).completer(Completers.first(new Supplier<Collection<String>>() {
            @Override
            public Collection<String> get() {
                return plugin.events().ids();
            }
        })));

        group.add(CommandNode.leaf("random", "", "Start a random event now", ctx -> {
            if (!plugin.events().startRandom()) {
                throw new CommandException(m.get("event.none-available"));
            }
        }));

        group.add(CommandNode.leaf("stop", "", "Stop the running event", ctx -> {
            if (plugin.events().active() == null) {
                throw new CommandException(m.get("event.not-running"));
            }
            plugin.events().stop(false);
        }));
        return group;
    }
}
