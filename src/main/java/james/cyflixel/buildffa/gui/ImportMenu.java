package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.MapImporter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.List;

/** Shows every zip and world folder inside plugins/BuildFFA/maps. One click imports it. */
public final class ImportMenu extends Gui {

    public ImportMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, plugin.messages().get("gui.import.title"), 6);
    }

    @Override
    protected void render() {
        List<File> files = plugin.importer().available();
        int slot = 0;
        for (final File file : files) {
            if (slot >= 45) {
                break;
            }
            final String id = MapImporter.idFor(file);
            boolean zip = file.isFile();
            set(slot++, AdminMenu.item(zip ? Material.BOOK : Material.CHEST, "&e" + file.getName(),
                    zip ? "&7Type: &fZip file" : "&7Type: &fWorld folder",
                    "&7Map id: &f" + id,
                    "&aClick to import"), e -> start(file, id));
        }
        if (files.isEmpty()) {
            set(22, AdminMenu.item(Material.BARRIER, msg("gui.import.empty")));
        }
        set(45, AdminMenu.item(Material.ARROW, "&7Back"), e -> new AdminMenu(plugin, viewer).open());
        fillEmpty(15);
    }

    private void start(File file, String id) {
        if (plugin.arenas().get(id) != null) {
            plugin.messages().send(viewer, "gui.import.exists", "arena", id);
            failure();
            return;
        }
        viewer.closeInventory();
        plugin.messages().send(viewer, "gui.import.done", "name", file.getName());
        plugin.importer().importMap(file, id, arena -> {
            plugin.messages().send(viewer, "arena.created", "arena", arena.id());
            if (viewer.isOnline() && arena.world() != null) {
                Location spawn = arena.world().getSpawnLocation();
                viewer.teleport(spawn.add(0.5, 0, 0.5));
                new ArenaMenu(plugin, viewer, arena).open();
            }
        }, reason -> plugin.messages().send(viewer, "gui.import.failed", "reason", reason));
    }
}
