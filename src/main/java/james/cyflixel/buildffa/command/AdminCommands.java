package james.cyflixel.buildffa.command;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.arena.ArenaManager;
import james.cyflixel.buildffa.arena.MapImporter;
import james.cyflixel.buildffa.arena.SpawnPoint;
import james.cyflixel.buildffa.config.Messages;
import james.cyflixel.buildffa.event.FfaEvent;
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

/** General administration: menu, reload, maps, map rotation and events. */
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

        root.add(CommandNode.leaf("wand", "", "Get the selection wand (left click = pos1, right click = pos2)", ctx -> {
            ctx.player().getInventory().addItem(james.cyflixel.buildffa.arena.SelectionManager.wand());
            plugin.messages().send(ctx.sender(), "selection.wand-given");
        }));
        root.add(CommandNode.leaf("pos1", "", "Set selection position 1 to your block", ctx -> {
            Player p = ctx.player();
            plugin.selection().setFirst(p.getUniqueId(), p.getLocation());
            plugin.messages().send(ctx.sender(), "selection.pos1", "pos", p.getLocation().getBlockX() + ", "
                    + p.getLocation().getBlockY() + ", " + p.getLocation().getBlockZ());
        }));
        root.add(CommandNode.leaf("pos2", "", "Set selection position 2 to your block", ctx -> {
            Player p = ctx.player();
            plugin.selection().setSecond(p.getUniqueId(), p.getLocation());
            plugin.messages().send(ctx.sender(), "selection.pos2", "pos", p.getLocation().getBlockX() + ", "
                    + p.getLocation().getBlockY() + ", " + p.getLocation().getBlockZ());
        }));
        root.add(CommandNode.leaf("menu", "", "Open the admin menu", ctx -> {
            new james.cyflixel.buildffa.gui.AdminMenu(plugin, ctx.player()).open();
        }));

        root.add(arenaGroup(plugin));
        root.add(mapGroup(plugin));
        root.add(eventGroup(plugin));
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
            int[] area = arena.platformBounds();
            String mainSpawn = arena.spawns().isEmpty() ? "not set" : describe(arena.spawns());
            String areaText = area == null ? "not set" : area[0] + ", " + area[1] + ", " + area[2]
                    + "  ->  " + area[3] + ", " + area[4] + ", " + area[5];
            String platform = arena.launchPlatform() == null ? "automatic" : coords(arena.launchPlatform());
            String release = arena.releaseY() < 0 ? "not set" : String.valueOf(arena.releaseY());
            for (String line : m.getList("arena.info-extra", "id", arena.id(), "spawn", mainSpawn,
                    "area", areaText, "platform", platform, "release", release,
                    "void", String.valueOf(arena.voidY()))) {
                ctx.sender().sendMessage(line);
            }
            sendWarnings(m, ctx.sender(), arena);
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

        group.add(CommandNode.leaf("setspawn", "<id>", "Set the main spawn (where players respawn after dying) to your position", ctx -> {
            ctx.require(1);
            Player player = ctx.player();
            Arena arena = ctx.arena(0);
            if (!player.getWorld().getName().equals(arena.worldName())) {
                throw new CommandException(m.get("arena.wrong-world", "world", arena.worldName()));
            }
            arena.clearSpawns();
            arena.addSpawn(SpawnPoint.of(player.getLocation()));
            if (arenas.current() == null) {
                arenas.setCurrent(arena);
            }
            arenas.save();
            m.send(ctx.sender(), "arena.spawn-set", "arena", arena.id());
            sendWarnings(m, ctx.sender(), arena);
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("setvoid", "<id> [y]", "Set the void kill height: players below this Y die", ctx -> {
            ctx.require(1);
            Arena arena = ctx.arena(0);
            arena.setVoidY(ctx.size() > 1 ? ctx.integer(1) : ctx.player().getLocation().getBlockY());
            arenas.save();
            m.send(ctx.sender(), "arena.void-set", "arena", arena.id(), "y", String.valueOf(arena.voidY()));
            sendWarnings(m, ctx.sender(), arena);
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("setheight", "<id> [y]", "Set the highest block players may build at", ctx -> {
            ctx.require(1);
            Arena arena = ctx.arena(0);
            arena.setMaxBuildY(ctx.size() > 1 ? ctx.integer(1) : ctx.player().getLocation().getBlockY());
            arenas.save();
            m.send(ctx.sender(), "arena.height-set", "arena", arena.id(), "y", String.valueOf(arena.maxBuildY()));
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("setplatform", "<id>", "Set the standing height and direction inside the waiting area to your position", ctx -> {
            ctx.require(1);
            Player player = ctx.player();
            Arena arena = ctx.arena(0);
            if (!player.getWorld().getName().equals(arena.worldName())) {
                throw new CommandException(m.get("arena.wrong-world", "world", arena.worldName()));
            }
            arena.setLaunchPlatform(SpawnPoint.of(player.getLocation()));
            arenas.save();
            m.send(ctx.sender(), "arena.platform-set", "arena", arena.id());
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("setrelease", "<id> [y]", "Set the kit release height: waiting players get their kit when they fall below this Y", ctx -> {
            ctx.require(1);
            Arena arena = ctx.arena(0);
            arena.setReleaseY(ctx.size() > 1 ? ctx.integer(1) : ctx.player().getLocation().getBlockY());
            arenas.save();
            m.send(ctx.sender(), "arena.release-set", "arena", arena.id(), "y", String.valueOf(arena.releaseY()));
            sendWarnings(m, ctx.sender(), arena);
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("setarea", "<id> [pos1|pos2|save|clear]", "Save your wand selection as the protected waiting area (no kit, no PvP, no building)", ctx -> {
            ctx.require(1);
            Arena arena = ctx.arena(0);
            String mode = ctx.size() > 1 ? ctx.arg(1).toLowerCase(Locale.ROOT) : "save";
            Player player = ctx.player();
            if (mode.equals("clear")) {
                arena.clearPlatformBounds();
                arenas.save();
                m.send(ctx.sender(), "arena.area-cleared", "arena", arena.id());
                return;
            }
            if (mode.equals("pos1") || mode.equals("pos2")) {
                if (mode.equals("pos1")) {
                    plugin.selection().setFirst(player.getUniqueId(), player.getLocation());
                } else {
                    plugin.selection().setSecond(player.getUniqueId(), player.getLocation());
                }
                m.send(ctx.sender(), "selection." + mode, "pos", player.getLocation().getBlockX() + ", "
                        + player.getLocation().getBlockY() + ", " + player.getLocation().getBlockZ());
                return;
            }
            if (!mode.equals("save")) {
                throw new CommandException("Use pos1, pos2, save or clear.");
            }
            String problem = plugin.selection().saveArea(player, arena);
            if (problem != null) {
                throw new CommandException(m.get(problem, "world", arena.worldName()));
            }
            arenas.save();
            m.send(ctx.sender(), "arena.area-set", "arena", arena.id());
            if (arena.releaseY() < 0) {
                ctx.sender().sendMessage("\u00a7eNow set the kit height: /buildffa arena setrelease " + arena.id() + " [y]");
            }
        }).completer(Completers.first(ids)));

        group.add(CommandNode.leaf("rename", "<id> <name...>", "Change the name of a map", ctx -> {
            ctx.require(2);
            Arena arena = ctx.arena(0);
            arena.setDisplayName(ctx.rest(1));
            arenas.save();
            m.send(ctx.sender(), "arena.name-set", "arena", arena.id(), "name", arena.displayName());
        }).aliases("setname").completer(Completers.first(ids)));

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

    private static void sendWarnings(Messages m, org.bukkit.command.CommandSender to, Arena arena) {
        for (String key : arena.warningKeys()) {
            m.send(to, key, "arena", arena.id(), "release", String.valueOf(arena.releaseY()),
                    "void", String.valueOf(arena.voidY()));
        }
    }

    private static String describe(List<SpawnPoint> points) {
        StringBuilder out = new StringBuilder(coords(points.get(0)));
        if (points.size() > 1) {
            out.append(" (+").append(points.size() - 1).append(" more)");
        }
        return out.toString();
    }

    private static String coords(SpawnPoint p) {
        return String.format(Locale.US, "%.1f, %.1f, %.1f", p.x(), p.y(), p.z());
    }

    // ---- map rotation ---------------------------------------------------

    private static CommandNode mapGroup(final BuildFFAPlugin plugin) {
        final Messages m = plugin.messages();
        CommandNode group = CommandNode.group("map", "Control the active map and rotation");

        group.add(CommandNode.leaf("import", "<zip or folder> [id]", "Import a map from plugins/BuildFFA/maps", ctx -> {
            ctx.require(1);
            final Player sender = ctx.sender() instanceof Player ? (Player) ctx.sender() : null;
            File source = plugin.importer().find(ctx.arg(0));
            if (source == null) {
                throw new CommandException(m.get("gui.import.empty"));
            }
            String id = (ctx.size() > 1 ? ctx.arg(1) : MapImporter.idFor(source)).toLowerCase(Locale.ROOT);
            if (!id.matches(ID_PATTERN)) {
                throw new CommandException(m.get("arena.invalid-id"));
            }
            if (plugin.arenas().get(id) != null) {
                throw new CommandException(m.get("gui.import.exists", "arena", id));
            }
            final org.bukkit.command.CommandSender who = ctx.sender();
            m.send(who, "gui.import.done", "name", source.getName());
            plugin.importer().importMap(source, id, arena -> {
                m.send(who, "arena.created", "arena", arena.id());
                if (sender != null && sender.isOnline() && arena.world() != null) {
                    sender.teleport(arena.world().getSpawnLocation().add(0.5, 0, 0.5));
                }
            }, reason -> m.send(who, "gui.import.failed", "reason", reason));
        }).completer(Completers.first(new Supplier<Collection<String>>() {
            @Override
            public Collection<String> get() {
                List<String> names = new ArrayList<>();
                for (File f : plugin.importer().available()) {
                    names.add(f.getName());
                }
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
                    "unit", james.cyflixel.buildffa.rotation.RotationService.unit(plugin.rotation().secondsRemaining()));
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
