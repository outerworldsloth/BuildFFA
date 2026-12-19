package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.util.ItemBuilder;
import james.cyflixel.buildffa.util.Sounds;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Base class for chest menus. Each slot can carry a click handler; every click
 * inside a menu is cancelled centrally by the GUI listener.
 */
public abstract class Gui implements InventoryHolder {

    protected final BuildFFAPlugin plugin;
    protected final Player viewer;
    private final Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();

    protected Gui(BuildFFAPlugin plugin, Player viewer, String title, int rows) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.inventory = Bukkit.createInventory(this, rows * 9, fitTitle(title));
    }

    /** Fills the inventory. Called on open and on every {@link #refresh()}. */
    protected abstract void render();

    public final void open() {
        refresh();
        viewer.openInventory(inventory);
    }

    protected final void refresh() {
        inventory.clear();
        actions.clear();
        render();
    }

    protected final void set(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        inventory.setItem(slot, item);
        if (action != null) {
            actions.put(slot, action);
        }
    }

    protected final void set(int slot, ItemStack item) {
        set(slot, item, null);
    }

    protected final void fillEmpty(int data) {
        ItemStack filler = new ItemBuilder(Material.STAINED_GLASS_PANE).data(data).name(" ").build();
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }

    protected final String msg(String key, String... pairs) {
        return plugin.messages().get(key, pairs);
    }

    protected final void success() {
        Sounds.play(viewer, plugin.settings().soundSuccess);
    }

    protected final void failure() {
        Sounds.play(viewer, plugin.settings().soundError);
    }

    public final void handleClick(InventoryClickEvent event) {
        Consumer<InventoryClickEvent> action = actions.get(event.getRawSlot());
        if (action != null) {
            Sounds.play(viewer, plugin.settings().soundClick, 0.6f, 1.2f);
            action.accept(event);
        }
    }

    public int size() {
        return inventory.getSize();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** Inventory titles are limited to 32 characters on 1.8; cut safely without leaving a dangling colour code. */
    private static String fitTitle(String title) {
        String coloured = Text.truncate(Text.color(title), 32);
        if (coloured.endsWith("\u00A7")) {
            coloured = coloured.substring(0, coloured.length() - 1);
        }
        return coloured;
    }
}
