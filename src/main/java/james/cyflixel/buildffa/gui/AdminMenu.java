package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Main admin menu, opened by typing /buildffa. */
public final class AdminMenu extends Gui {

    public AdminMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, plugin.messages().get("gui.admin.title"), 4);
    }

    @Override
    protected void render() {
        Arena current = plugin.arenas().current();
        set(10, item(Material.GRASS, "&aMaps", "&7Manage spawn, name and icon", "&7Active: &f" + (current == null ? "none" : current.displayName())),
                e -> new MapsMenu(plugin, viewer).open());
        set(12, item(Material.EMERALD, "&aImport a map", "&7Pick a .zip or a folder from", "&7plugins/BuildFFA/maps"),
                e -> new ImportMenu(plugin, viewer).open());
        set(14, item(Material.NETHER_STAR, "&6Events", "&7Start or stop an event", "&7Running: &f" + (plugin.events().active() == null ? "none" : plugin.events().active().id())),
                e -> new EventsMenu(plugin, viewer).open());
        set(16, item(Material.ARROW, "&eNext map", "&7Switch to the next map now"), e -> {
            viewer.closeInventory();
            plugin.rotation().advance();
        });
        set(20, item(Material.PAPER, "&eStart map vote", "&7Let players vote for the next map"), e -> {
            viewer.closeInventory();
            if (!plugin.rotation().startVote()) {
                plugin.messages().send(viewer, "map.cannot-vote");
            }
        });
        set(22, item(Material.REDSTONE, "&cReload", "&7Reload every config file"), e -> {
            plugin.reloadAll();
            plugin.messages().send(viewer, "admin.reloaded");
            success();
        });
        set(24, item(Material.TNT, "&cClear temporary blocks", "&7Remove all placed blocks now"), e -> {
            int count = plugin.blocks().size();
            plugin.blocks().clearAll();
            plugin.messages().send(viewer, "admin.blocks-cleared", "count", String.valueOf(count));
        });
        fillEmpty(15);
    }

    static ItemStack item(Material material, String name, String... lore) {
        return new ItemBuilder(material).name(name).lore(lore).build();
    }
}
