package james.cyflixel.buildffa.gui.admin;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.gui.Gui;
import james.cyflixel.buildffa.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.List;

/** Lets staff import either an extracted map folder or a .zip directly from maps/. */
public final class MapImportMenu extends Gui {

    private static final int[] SLOTS = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34};
    private final int page;

    public MapImportMenu(BuildFFAPlugin plugin, Player viewer) { this(plugin, viewer, 0); }

    public MapImportMenu(BuildFFAPlugin plugin, Player viewer, int page) {
        super(plugin, viewer, "&8Import Maps", 6);
        this.page = Math.max(0, page);
    }

    @Override
    protected void render() {
        List<File> sources = plugin.mapImporter().availableSources();
        int pages = Math.max(1, (sources.size() + SLOTS.length - 1) / SLOTS.length);
        int from = page * SLOTS.length;
        if (sources.isEmpty()) {
            set(22, new ItemBuilder(Material.BARRIER).name("&cNo maps found")
                    .lore("&7Add a world folder containing level.dat", "&7or a .zip file to:", "&fplugins/BuildFFA/maps/", "", "&7Then reopen this menu.").build());
        }
        for (int i = from; i < Math.min(sources.size(), from + SLOTS.length); i++) {
            final File source = sources.get(i);
            boolean zip = source.isFile();
            set(SLOTS[i - from], new ItemBuilder(zip ? Material.BOOK : Material.GRASS)
                    .name("&a" + source.getName())
                    .lore(zip ? "&7ZIP world archive" : "&7Extracted world folder", "&7Click to import this map.", "", "&eThe arena ID is generated automatically.").build(), event -> {
                viewer.closeInventory();
                plugin.mapImporter().importAsync(viewer, source,
                        arena -> {
                            viewer.sendMessage("§aMap template imported: §f" + arena.displayName()
                                    + "§a. It will be pasted into §f" + arena.worldName()
                                    + "§a; players will not be moved to a separate map world.");
                            new ArenaEditMenu(plugin, viewer, arena.id()).open();
                        },
                        error -> viewer.sendMessage("§c" + error));
            });
        }
        if (page > 0) set(45, new ItemBuilder(Material.ARROW).name("&ePrevious page").build(),
                event -> new MapImportMenu(plugin, viewer, page - 1).open());
        set(49, new ItemBuilder(Material.PAPER).name("&bFound: &f" + sources.size())
                .lore("&7Folder and ZIP imports are supported.").build());
        if (page + 1 < pages) set(53, new ItemBuilder(Material.ARROW).name("&eNext page").build(),
                event -> new MapImportMenu(plugin, viewer, page + 1).open());
        set(48, new ItemBuilder(Material.WOOD_DOOR).name("&cBack").build(), event -> new AdminMenu(plugin, viewer).open());
        fillEmpty(15);
    }
}
