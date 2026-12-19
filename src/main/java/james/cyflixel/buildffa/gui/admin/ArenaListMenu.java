package james.cyflixel.buildffa.gui.admin;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.gui.Gui;
import james.cyflixel.buildffa.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Paginated list of imported and configured arenas. */
public final class ArenaListMenu extends Gui {

    private static final int[] SLOTS = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34};
    private final int page;

    public ArenaListMenu(BuildFFAPlugin plugin, Player viewer) { this(plugin, viewer, 0); }
    public ArenaListMenu(BuildFFAPlugin plugin, Player viewer, int page) {
        super(plugin, viewer, "&8Manage Maps", 6);
        this.page = Math.max(0, page);
    }

    @Override
    protected void render() {
        List<Arena> arenas = new ArrayList<>(plugin.arenas().all());
        int pages = Math.max(1, (arenas.size() + SLOTS.length - 1) / SLOTS.length);
        int from = page * SLOTS.length;
        if (arenas.isEmpty()) {
            set(22, new ItemBuilder(Material.BARRIER).name("&cNo maps configured")
                    .lore("&7Import a map from the dashboard.").build());
        }
        for (int i = from; i < Math.min(arenas.size(), from + SLOTS.length); i++) {
            final Arena arena = arenas.get(i);
            boolean active = arena.equals(plugin.arenas().current());
            Material icon = arena.icon() == null ? Material.GRASS : arena.icon();
            set(SLOTS[i - from], new ItemBuilder(icon).name((active ? "&a" : "&e") + arena.displayName())
                    .lore("&7ID: &f" + arena.id(), "&7Play world: &f" + arena.worldName(),
                            arena.usesInPlaceTemplate() ? "&7Mode: &bIn-place template" : "&7Mode: &eWorld arena",
                            "&7Spawn points: &f" + arena.spawns().size(),
                            active ? "&aCurrently active" : "&7Click to manage").build(),
                    event -> new ArenaEditMenu(plugin, viewer, arena.id()).open());
        }
        if (page > 0) set(45, new ItemBuilder(Material.ARROW).name("&ePrevious page").build(),
                event -> new ArenaListMenu(plugin, viewer, page - 1).open());
        set(49, new ItemBuilder(Material.BOOK).name("&bMaps: &f" + arenas.size())
                .lore("&7Select a map to manage it.").build());
        if (page + 1 < pages) set(53, new ItemBuilder(Material.ARROW).name("&eNext page").build(),
                event -> new ArenaListMenu(plugin, viewer, page + 1).open());
        set(48, new ItemBuilder(Material.WOOD_DOOR).name("&cBack").build(), event -> new AdminMenu(plugin, viewer).open());
        fillEmpty(15);
    }
}
