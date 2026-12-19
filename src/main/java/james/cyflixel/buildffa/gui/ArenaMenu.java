package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.arena.SpawnPoint;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/** Settings of one map: spawn, name, icon, limits, switching and deleting. */
public final class ArenaMenu extends Gui {

    private final Arena arena;

    public ArenaMenu(BuildFFAPlugin plugin, Player viewer, Arena arena) {
        super(plugin, viewer, plugin.messages().get("gui.map.title", "arena", arena.id()), 4);
        this.arena = arena;
    }

    @Override
    protected void render() {
        set(10, AdminMenu.item(Material.COMPASS, "&aSet spawn here",
                "&7Spawns: &f" + arena.spawns().size(),
                "&eLeft click: &7spawn = your position",
                "&eRight click: &7add another spawn"), e -> {
            if (!inWorld()) {
                return;
            }
            if (e.getClick() == ClickType.RIGHT) {
                arena.addSpawn(SpawnPoint.of(viewer.getLocation()));
                plugin.messages().send(viewer, "arena.spawn-added", "arena", arena.id(),
                        "count", String.valueOf(arena.spawns().size()));
            } else {
                arena.clearSpawns();
                arena.addSpawn(SpawnPoint.of(viewer.getLocation()));
                plugin.messages().send(viewer, "arena.spawn-set", "arena", arena.id());
            }
            if (plugin.arenas().current() == null && arena.isPlayable()) {
                plugin.arenas().setCurrent(arena);
            }
            plugin.arenas().save();
            success();
            refresh();
        });
        set(11, AdminMenu.item(Material.ENDER_PEARL, "&bTeleport to map", "&7Go to the spawn or world spawn"), e -> {
            Location target = arena.randomSpawn();
            if (target == null && arena.world() != null) {
                target = arena.world().getSpawnLocation();
            }
            if (target == null) {
                failure();
                return;
            }
            viewer.teleport(target);
        });
        set(12, AdminMenu.item(Material.NAME_TAG, "&eRename map", "&7Now: &f" + arena.displayName(), "&7Click, then type the name in chat"), e -> {
            viewer.closeInventory();
            plugin.messages().send(viewer, "arena.rename-prompt", "arena", arena.id());
            plugin.prompts().ask(viewer, text -> {
                if (!text.equalsIgnoreCase("cancel") && !text.trim().isEmpty()) {
                    arena.setDisplayName(text.trim());
                    plugin.arenas().save();
                    plugin.messages().send(viewer, "arena.name-set", "arena", arena.id(), "name", arena.displayName());
                } else {
                    plugin.messages().send(viewer, "arena.cancelled");
                }
                new ArenaMenu(plugin, viewer, arena).open();
            });
        });
        set(13, AdminMenu.item(arena.icon(), "&eSet icon", "&7Hold an item and click", "&7Now: &f" + arena.icon().name()), e -> {
            ItemStack hand = viewer.getItemInHand();
            if (hand == null || hand.getType() == Material.AIR) {
                failure();
                return;
            }
            arena.setIcon(hand.getType());
            plugin.arenas().save();
            success();
            refresh();
        });
        set(14, AdminMenu.item(Material.EMERALD, "&aMake active", "&7Switch everyone to this map now"), e -> {
            if (!arena.isPlayable()) {
                plugin.messages().send(viewer, "arena.not-playable", "arena", arena.id());
                failure();
                return;
            }
            viewer.closeInventory();
            plugin.rotation().switchTo(arena);
        });
        set(15, AdminMenu.item(Material.LAVA_BUCKET, "&cClear spawns", "&7Remove every spawn of this map"), e -> {
            arena.clearSpawns();
            plugin.arenas().save();
            plugin.messages().send(viewer, "arena.spawns-cleared", "arena", arena.id());
            refresh();
        });
        set(16, AdminMenu.item(Material.TNT, "&4Delete map", "&7Shift-click to delete", "&7(the world folder is kept)"), e -> {
            if (!e.isShiftClick()) {
                return;
            }
            if (arena.equals(plugin.arenas().current())) {
                plugin.messages().send(viewer, "arena.is-current", "arena", arena.id());
                failure();
                return;
            }
            plugin.arenas().delete(arena.id());
            plugin.messages().send(viewer, "arena.deleted", "arena", arena.id());
            new MapsMenu(plugin, viewer).open();
        });
        set(20, AdminMenu.item(Material.FEATHER, "&eVoid height: &f" + arena.voidY(), "&7Click to use your current Y"), e -> {
            if (!inWorld()) {
                return;
            }
            arena.setVoidY(viewer.getLocation().getBlockY());
            plugin.arenas().save();
            plugin.messages().send(viewer, "arena.void-set", "arena", arena.id(), "y", String.valueOf(arena.voidY()));
            refresh();
        });
        set(21, AdminMenu.item(Material.SANDSTONE, "&eBuild limit: &f" + arena.maxBuildY(), "&7Click to use your current Y"), e -> {
            if (!inWorld()) {
                return;
            }
            arena.setMaxBuildY(viewer.getLocation().getBlockY());
            plugin.arenas().save();
            plugin.messages().send(viewer, "arena.height-set", "arena", arena.id(), "y", String.valueOf(arena.maxBuildY()));
            refresh();
        });
        set(31, AdminMenu.item(Material.ARROW, "&7Back"), e -> new MapsMenu(plugin, viewer).open());
        fillEmpty(15);
    }

    private boolean inWorld() {
        if (viewer.getWorld().getName().equals(arena.worldName())) {
            return true;
        }
        plugin.messages().send(viewer, "arena.wrong-world", "world", arena.worldName());
        failure();
        return false;
    }
}
