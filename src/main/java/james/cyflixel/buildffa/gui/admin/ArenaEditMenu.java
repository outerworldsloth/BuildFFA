package james.cyflixel.buildffa.gui.admin;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.arena.SpawnPoint;
import james.cyflixel.buildffa.gui.Gui;
import james.cyflixel.buildffa.util.ItemBuilder;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** GUI for editing the map template, the pasted arena region, spawns and jump-kit release. */
public final class ArenaEditMenu extends Gui {

    private final String arenaId;

    public ArenaEditMenu(BuildFFAPlugin plugin, Player viewer, String arenaId) {
        super(plugin, viewer, "&8Edit Map: " + arenaId, 4);
        this.arenaId = arenaId;
    }

    @Override
    protected void render() {
        final Arena arena = plugin.arenas().get(arenaId);
        if (arena == null) {
            viewer.sendMessage("§cThat map no longer exists.");
            viewer.closeInventory();
            return;
        }

        set(10, new ItemBuilder(Material.BEACON).name("&aSet spawn here")
                .lore("&7Replace the current spawn points", "&7with your exact location and view.",
                        "&7Must be in the destination world.", "", "&eClick to set.").build(), event -> {
            if (!inDestinationWorld(arena)) return;
            arena.clearSpawns();
            arena.addSpawn(SpawnPoint.of(viewer.getLocation()));
            plugin.arenas().save();
            if (plugin.arenas().current() == null) plugin.arenas().setCurrent(arena);
            viewer.sendMessage("§aSpawn set for §f" + arena.displayName() + "§a.");
            success(); refresh();
        });
        set(11, new ItemBuilder(Material.WOOL).data(5).name("&bAdd another spawn")
                .lore("&7Add your current location as", "&7an extra random spawn point.", "", "&eClick to add.").build(), event -> {
            if (!inDestinationWorld(arena)) return;
            arena.addSpawn(SpawnPoint.of(viewer.getLocation()));
            plugin.arenas().save();
            viewer.sendMessage("§aSpawn point added. Total: §f" + arena.spawns().size());
            success(); refresh();
        });
        set(12, new ItemBuilder(Material.COMPASS).name("&eTeleport to spawn")
                .lore("&7Teleport to a random spawn", "&7point in this map.").build(), event -> {
            Location destination = arena.randomSpawn();
            if (destination == null) {
                viewer.sendMessage("§cSet a spawn for this map first."); failure(); return;
            }
            viewer.teleport(destination);
            viewer.sendMessage("§aTeleported to " + arena.displayName() + ".");
        });
        set(13, new ItemBuilder(Material.EMERALD).name("&aSet as active map")
                .lore("&7Replace the map region in the", "&7existing destination world.", arena.isPlayable() ? "&eClick to activate." : "&cPaste the map and set a spawn first.").build(), event -> {
            if (!arena.isPlayable()) { viewer.sendMessage("§cPaste the map and set a spawn first."); failure(); return; }
            plugin.rotation().switchTo(arena);
            viewer.closeInventory();
        });
        set(14, new ItemBuilder(Material.NAME_TAG).name("&eRename map")
                .lore("&7Current: &f" + arena.displayName(), "&7Set the displayed map name.", "", "&eClick and type a new name.").build(), event -> {
            plugin.prompts().begin(viewer, "§eEnter the new display name for §f" + arena.id() + "§e:", input -> {
                Arena current = plugin.arenas().get(arenaId);
                if (current == null) return;
                if (input.trim().isEmpty()) {
                    viewer.sendMessage("§cThe map name cannot be empty.");
                    new ArenaEditMenu(plugin, viewer, arenaId).open();
                    return;
                }
                current.setDisplayName(Text.color(input.trim()));
                plugin.arenas().save();
                viewer.sendMessage("§aMap name updated to §f" + Text.color(input) + "§a.");
                new ArenaEditMenu(plugin, viewer, arenaId).open();
            });
        });
        set(15, new ItemBuilder(Material.SAND).name("&6Set void height")
                .lore("&7Current: &fY=" + arena.voidY(), "&7Players die below this height.", "", "&eClick and type a Y value.").build(), event -> {
            plugin.prompts().begin(viewer, "§eEnter the void Y value:", input -> {
                try {
                    arena.setVoidY(Integer.parseInt(input.trim()));
                    plugin.arenas().save();
                    viewer.sendMessage("§aVoid height updated.");
                    new ArenaEditMenu(plugin, viewer, arenaId).open();
                } catch (NumberFormatException ex) { viewer.sendMessage("§cEnter a whole number."); }
            });
        });
        set(16, new ItemBuilder(Material.COBBLESTONE).name("&6Set build height")
                .lore("&7Current: &fY=" + arena.maxBuildY(), "&7Maximum build height.", "", "&eClick and type a Y value.").build(), event -> {
            plugin.prompts().begin(viewer, "§eEnter the maximum build Y value:", input -> {
                try {
                    arena.setMaxBuildY(Integer.parseInt(input.trim()));
                    plugin.arenas().save();
                    viewer.sendMessage("§aBuild height updated.");
                    new ArenaEditMenu(plugin, viewer, arenaId).open();
                } catch (NumberFormatException ex) { viewer.sendMessage("§cEnter a whole number."); }
            });
        });
        set(17, new ItemBuilder(Material.ENDER_PEARL).name("&bGo to destination world")
                .lore("&7Teleport to the existing world", "&7where this map will be pasted.", "&7World: &f" + arena.worldName()).build(), event -> {
            World world = arena.world();
            if (world == null) { viewer.sendMessage("§cThe destination world is not loaded."); failure(); return; }
            viewer.teleport(world.getSpawnLocation());
            viewer.sendMessage("§aYou are now in the destination world. Set the paste origin where the map should begin.");
        });

        if (arena.usesInPlaceTemplate()) {
            set(19, new ItemBuilder(Material.MAP).name("&bGo to map template")
                    .lore("&7Temporary source world: ", "&f" + arena.templateWorldName(),
                            "&7Only used to copy map blocks.", "&7Players will fight in the destination world.").build(), event -> {
                World world = Bukkit.getWorld(arena.templateWorldName());
                if (world == null) { viewer.sendMessage("§cThe map template is not loaded."); failure(); return; }
                viewer.teleport(world.getSpawnLocation());
                viewer.sendMessage("§aSelect the map cuboid using Template POS1 and Template POS2 in the menu.");
            });
            set(20, new ItemBuilder(Material.WOOD_AXE).name("&eSet Template POS1")
                    .lore("&7Current: &f" + point(arena.templatePos1()),
                            "&7Stand at the first corner in the", "&7template world, then click.").build(), event -> {
                if (!inTemplateWorld(arena)) return;
                arena.setTemplatePos1(viewer.getLocation());
                plugin.arenas().save();
                viewer.sendMessage("§aTemplate POS1 set to §f" + coordinates(viewer.getLocation()) + "§a.");
                success(); refresh();
            });
            set(21, new ItemBuilder(Material.WOOD_AXE).name("&eSet Template POS2")
                    .lore("&7Current: &f" + point(arena.templatePos2()),
                            "&7Stand at the opposite corner in the", "&7template world, then click.").build(), event -> {
                if (!inTemplateWorld(arena)) return;
                arena.setTemplatePos2(viewer.getLocation());
                plugin.arenas().save();
                viewer.sendMessage("§aTemplate POS2 set to §f" + coordinates(viewer.getLocation()) + "§a.");
                success(); refresh();
            });
            set(22, new ItemBuilder(Material.COMPASS).name("&dSet paste origin")
                    .lore("&7Current: &f" + (arena.pasteOrigin() == null ? "Not set" :
                                    (int) arena.pasteOrigin().x() + ", " + (int) arena.pasteOrigin().y() + ", " + (int) arena.pasteOrigin().z()),
                            "&7Go to the existing destination world", "&7and stand at the map's first block.").build(), event -> {
                if (!inDestinationWorld(arena)) return;
                arena.setPasteOrigin(viewer.getLocation());
                plugin.arenas().save();
                viewer.sendMessage("§aPaste origin set. Map blocks will be copied into this world, not played in a separate world.");
                success(); refresh();
            });
            set(23, new ItemBuilder(Material.STAINED_CLAY).data(5).name("&aPaste map into this world")
                    .lore("&7Copies the selected template cuboid", "&7into the paste origin in &f" + arena.worldName(),
                            "&7Only blocks are replaced. NPCs, holograms", "&7and other entities are not touched.", "",
                            arena.isReadyToPaste() ? "&eClick to paste." : "&cSet POS1, POS2 and paste origin first.").build(), event -> {
                if (!arena.isReadyToPaste()) { viewer.sendMessage("§cSet Template POS1, Template POS2 and paste origin first."); failure(); return; }
                viewer.closeInventory();
                viewer.sendMessage("§ePasting map blocks into the existing world. Do not restart the server during this operation.");
                plugin.mapPaster().paste(arena, error -> {
                    if (error != null) {
                        viewer.sendMessage("§c" + error);
                    } else {
                        viewer.sendMessage("§aMap pasted into the existing world. Adjust the generated spawn with Set spawn here.");
                        if (viewer.isOnline()) new ArenaEditMenu(plugin, viewer, arenaId).open();
                    }
                });
            });
        }

        set(24, new ItemBuilder(Material.GOLD_BOOTS).name("&6Set jump platform here")
                .lore("&7Current: &f" + (arena.launchPlatform() == null ? "Not set" :
                                String.format(java.util.Locale.US, "%.1f, %.1f, %.1f", arena.launchPlatform().x(), arena.launchPlatform().y(), arena.launchPlatform().z())),
                        "&7Players wait here without a kit.", "&7They receive their kit when falling", "&7below the configured release Y.").build(), event -> {
            if (!inDestinationWorld(arena)) return;
            arena.setLaunchPlatform(SpawnPoint.of(viewer.getLocation()));
            plugin.arenas().save();
            viewer.sendMessage("§aJump platform set. Now configure the kit release Y.");
            success(); refresh();
        });
        set(25, new ItemBuilder(Material.FEATHER).name("&bSet kit release height")
                .lore("&7Current release Y: &f" + arena.releaseY(),
                        "&7Kit is given when a staged player", "&7falls down across this Y value.", "", "&eClick and enter a Y value.").build(), event -> {
            plugin.prompts().begin(viewer, "§eEnter the Y height where players should receive their kit as they fall:", input -> {
                try {
                    int y = Integer.parseInt(input.trim());
                    if (arena.launchPlatform() == null) {
                        viewer.sendMessage("§cSet the jump platform first.");
                        new ArenaEditMenu(plugin, viewer, arenaId).open();
                        return;
                    }
                    if (y >= arena.launchPlatform().y()) {
                        viewer.sendMessage("§cRelease Y must be below the jump platform. Platform Y: "
                                + arena.launchPlatform().y());
                        new ArenaEditMenu(plugin, viewer, arenaId).open();
                        return;
                    }
                    arena.setReleaseY(y);
                    plugin.arenas().save();
                    viewer.sendMessage("§aPlayers will receive their selected kit when they fall below Y=" + y + ".");
                    new ArenaEditMenu(plugin, viewer, arenaId).open();
                } catch (NumberFormatException ex) {
                    viewer.sendMessage("§cEnter a whole number.");
                    new ArenaEditMenu(plugin, viewer, arenaId).open();
                }
            });
        });
        set(26, new ItemBuilder(Material.BARRIER).name("&cDisable jump start")
                .lore("&7Players receive their kit", "&7immediately at spawn again.").build(), event -> {
            arena.setLaunchPlatform(null);
            arena.setReleaseY(-1);
            plugin.arenas().save();
            viewer.sendMessage("§aJump start disabled for this map.");
            success(); refresh();
        });
        set(27, new ItemBuilder(Material.BEACON).name("&aSet region center as spawn")
                .lore("&7Create one spawn in the middle", "&7of the pasted map region.", "&7You can fine-tune it with", "&eSet spawn here&7 afterwards.").build(), event -> {
            if (!inDestinationWorld(arena)) return;
            int[] bounds = arena.mapBounds();
            if (bounds == null) { viewer.sendMessage("§cPaste the map region first."); failure(); return; }
            int x = (bounds[0] + bounds[3]) / 2;
            int z = (bounds[2] + bounds[5]) / 2;
            int y = arena.world().getHighestBlockYAt(x, z) + 1;
            if (y < bounds[1] || y > bounds[4]) y = Math.min(255, bounds[1] + 1);
            Location center = new Location(arena.world(), x + 0.5, y, z + 0.5,
                    viewer.getLocation().getYaw(), viewer.getLocation().getPitch());
            arena.clearSpawns();
            arena.addSpawn(SpawnPoint.of(center));
            plugin.arenas().save();
            viewer.sendMessage("§aSpawn set to the center of the map region.");
            success(); refresh();
        });
        set(31, new ItemBuilder(Material.PAPER).name("&bMap information")
                .lore("&7ID: &f" + arena.id(), "&7Play world: &f" + arena.worldName(),
                        "&7Template: &f" + (arena.usesInPlaceTemplate() ? arena.templateWorldName() : "Legacy world arena"),
                        "&7Template selection: " + (arena.hasTemplateSelection() ? "&aPOS1/POS2 set" : "&cNot set"),
                        "&7Paste origin: " + (arena.pasteOrigin() == null ? "&cNot set" : "&aSet"),
                        "&7Pasted area: " + (arena.hasMapBounds() ? "&aYes" : "&cNo"),
                        "&7Spawns: &f" + arena.spawns().size(),
                        "&7Jump start: " + (arena.hasJumpStart() ? "&aEnabled" : "&cDisabled"),
                        "&7Status: " + (arena.isPlayable() ? "&aPlayable" : "&cNeeds setup"),
                        "&7Active: " + (arena.equals(plugin.arenas().current()) ? "&aYes" : "&cNo")).build());
        set(35, new ItemBuilder(Material.ARROW).name("&eBack to maps").build(), event -> new ArenaListMenu(plugin, viewer).open());
        fillEmpty(15);
    }

    private boolean inDestinationWorld(Arena arena) {
        if (!viewer.getWorld().getName().equals(arena.worldName())) {
            viewer.sendMessage("§cGo to the destination world first: §f" + arena.worldName());
            failure();
            return false;
        }
        return true;
    }

    private boolean inTemplateWorld(Arena arena) {
        if (!arena.usesInPlaceTemplate() || !viewer.getWorld().getName().equals(arena.templateWorldName())) {
            viewer.sendMessage("§cGo to the map template first using the Go to map template button.");
            failure();
            return false;
        }
        return true;
    }

    private static String point(int[] point) {
        return point == null ? "Not set" : point[0] + ", " + point[1] + ", " + point[2];
    }

    private static String coordinates(Location location) {
        return location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ();
    }
}
