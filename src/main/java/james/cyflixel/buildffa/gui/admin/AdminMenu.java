package james.cyflixel.buildffa.gui.admin;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.gui.Gui;
import james.cyflixel.buildffa.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Compact staff dashboard; every common setup action is reachable from this menu. */
public final class AdminMenu extends Gui {

    public AdminMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, "&8BuildFFA Admin", 3);
    }

    @Override
    protected void render() {
        set(10, new ItemBuilder(Material.MAP).name("&aImport a map")
                .lore("&7Choose a world folder or ZIP", "&7from plugins/BuildFFA/maps.", "", "&eClick to browse.").build(),
                event -> new MapImportMenu(plugin, viewer).open());
        set(12, new ItemBuilder(Material.GRASS).name("&bManage maps")
                .lore("&7Set spawns, rename maps,", "&7teleport and switch arenas.", "", "&eClick to open.").build(),
                event -> new ArenaListMenu(plugin, viewer).open());
        set(14, new ItemBuilder(Material.FIREWORK).name("&6Event manager")
                .lore("&7Start or stop server events.", "&7More than 20 presets included.", "", "&eClick to open.").build(),
                event -> new EventMenu(plugin, viewer).open());
        set(16, new ItemBuilder(Material.NAME_TAG).name("&eRank manager")
                .lore("&7Create custom ranks and assign", "&7prefixes such as &6[Owner]&7.", "", "&eClick to open.").build(),
                event -> new RankMenu(plugin, viewer).open());
        set(22, new ItemBuilder(Material.WATCH).name("&dMap rotation")
                .lore("&7Switch maps, start votes,", "&7and control the timer.", "", "&eClick to open.").build(),
                event -> new RotationMenu(plugin, viewer).open());
        set(26, new ItemBuilder(Material.BARRIER).name("&cClose").build(), event -> viewer.closeInventory());
        fillEmpty(15);
    }
}
