package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Lists every map; clicking one opens its settings. */
public final class MapsMenu extends Gui {

    public MapsMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, plugin.messages().get("gui.maps.title"), 6);
    }

    @Override
    protected void render() {
        int slot = 0;
        for (final Arena arena : plugin.arenas().all()) {
            if (slot >= 45) {
                break;
            }
            boolean active = arena.equals(plugin.arenas().current());
            ItemBuilder builder = new ItemBuilder(arena.icon())
                    .name("&e" + arena.displayName())
                    .lore("&7Id: &f" + arena.id(),
                            "&7World: &f" + arena.worldName(),
                            "&7Spawns: &f" + arena.spawns().size(),
                            active ? "&aActive map" : arena.isPlayable() ? "&7Playable" : "&cNeeds a spawn",
                            "&eClick to manage");
            if (active) {
                builder.glow();
            }
            set(slot++, builder.build(), e -> new ArenaMenu(plugin, viewer, arena).open());
        }
        set(45, AdminMenu.item(Material.ARROW, "&7Back"), e -> new AdminMenu(plugin, viewer).open());
        set(49, AdminMenu.item(Material.EMERALD, "&aImport a map"), e -> new ImportMenu(plugin, viewer).open());
        fillEmpty(15);
    }
}
