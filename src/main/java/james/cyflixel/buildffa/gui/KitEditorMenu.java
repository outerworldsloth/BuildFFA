package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.kit.Kit;
import james.cyflixel.buildffa.util.ItemBuilder;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lets a player rearrange where a kit's items sit in their inventory. The menu
 * mirrors the player inventory: three rows of storage on top, the hotbar below.
 * Click an item to pick it up, then click any slot to swap or move it there.
 * Every change is stored immediately.
 */
public final class KitEditorMenu extends Gui {

    private static final int POSITIONS = Kit.INVENTORY_SLOTS;
    private static final int SLOT_RESET = 39;
    private static final int SLOT_INFO = 40;
    private static final int SLOT_BACK = 41;

    private final Kit kit;
    private final int returnPage;
    /** Index is the inventory position; value is the item's original slot in the kit, or -1 when empty. */
    private final int[] content = new int[POSITIONS];
    private int selected = -1;

    public KitEditorMenu(BuildFFAPlugin plugin, Player viewer, Kit kit) {
        this(plugin, viewer, kit, 0);
    }

    public KitEditorMenu(BuildFFAPlugin plugin, Player viewer, Kit kit, int returnPage) {
        super(plugin, viewer, plugin.messages().get("gui.editor.title", "kit", Text.strip(kit.display())), 5);
        this.kit = kit;
        this.returnPage = returnPage;
        loadFromProfile();
    }

    private void loadFromProfile() {
        Arrays.fill(content, -1);
        PlayerProfile profile = plugin.profiles().require(viewer);
        for (Map.Entry<Integer, Integer> entry : kit.resolveSlots(profile.layout(kit.id())).entrySet()) {
            content[entry.getValue()] = entry.getKey();
        }
    }

    @Override
    protected void render() {
        for (int position = 0; position < POSITIONS; position++) {
            set(guiSlot(position), itemAt(position), clickHandler(position));
        }
        set(SLOT_RESET, new ItemBuilder(Material.BARRIER).name(msg("gui.editor.reset-name"))
                .lore(msg("gui.editor.reset-lore")).build(), new Consumer<InventoryClickEvent>() {
            @Override
            public void accept(InventoryClickEvent event) {
                plugin.profiles().require(viewer).clearLayout(kit.id());
                selected = -1;
                loadFromProfile();
                success();
                refresh();
            }
        });
        set(SLOT_INFO, new ItemBuilder(Material.PAPER).name(msg("gui.editor.info-name"))
                .lore(plugin.messages().getList("gui.editor.info-lore")).build());
        set(SLOT_BACK, new ItemBuilder(Material.ARROW).name(msg("gui.editor.back")).build(),
                new Consumer<InventoryClickEvent>() {
                    @Override
                    public void accept(InventoryClickEvent event) {
                        new KitMenu(plugin, viewer, returnPage).open();
                    }
                });
        fillEmpty(15);
    }

    private ItemStack itemAt(int position) {
        int original = content[position];
        if (original == -1) {
            // Green pane for empty hotbar slots, grey for empty storage slots.
            return new ItemBuilder(Material.STAINED_GLASS_PANE).data(position < 9 ? 5 : 7)
                    .name(msg(position < 9 ? "gui.editor.empty-hotbar" : "gui.editor.empty-storage")).build();
        }
        ItemBuilder builder = new ItemBuilder(kit.items().get(original));
        if (position == selected) {
            builder.glow();
        }
        return builder.build();
    }

    private Consumer<InventoryClickEvent> clickHandler(final int position) {
        return new Consumer<InventoryClickEvent>() {
            @Override
            public void accept(InventoryClickEvent event) {
                if (selected == -1) {
                    if (content[position] != -1) {
                        selected = position;
                    }
                } else if (selected == position) {
                    selected = -1;
                } else {
                    int moved = content[selected];
                    content[selected] = content[position];
                    content[position] = moved;
                    selected = -1;
                    persist();
                }
                refresh();
            }
        };
    }

    private void persist() {
        Map<Integer, Integer> layout = new HashMap<>();
        for (int position = 0; position < POSITIONS; position++) {
            if (content[position] != -1) {
                layout.put(content[position], position);
            }
        }
        plugin.profiles().require(viewer).setLayout(kit.id(), layout);
    }

    /** Storage rows (inventory slots 9-35) sit on top, the hotbar (0-8) on the fourth row. */
    private static int guiSlot(int position) {
        return position >= 9 ? position - 9 : 27 + position;
    }
}
