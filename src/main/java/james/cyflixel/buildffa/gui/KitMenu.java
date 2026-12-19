package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.kit.Kit;
import james.cyflixel.buildffa.shop.PurchaseResult;
import james.cyflixel.buildffa.util.ItemBuilder;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Kit selector. Left click selects or buys a kit, right click opens the layout editor. */
public final class KitMenu extends Gui {

    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
    private static final int SLOT_PREVIOUS = 27;
    private static final int SLOT_PAGE = 31;
    private static final int SLOT_NEXT = 35;
    private int page = 0;

    public KitMenu(BuildFFAPlugin plugin, Player viewer) {
        this(plugin, viewer, 0);
    }

    public KitMenu(BuildFFAPlugin plugin, Player viewer, int page) {
        super(plugin, viewer, plugin.messages().get("gui.kit.title"), 4);
        this.page = Math.max(0, page);
    }

    @Override
    protected void render() {
        PlayerProfile profile = plugin.profiles().require(viewer);
        Kit selected = plugin.kits().resolveSelected(viewer, profile);
        List<Kit> all = new ArrayList<>(plugin.kits().all());
        int pages = Math.max(1, (all.size() + SLOTS.length - 1) / SLOTS.length);
        page = Math.max(0, Math.min(page, pages - 1));
        int from = page * SLOTS.length;
        int to = Math.min(all.size(), from + SLOTS.length);
        for (int i = from; i < to; i++) {
            final Kit kit = all.get(i);
            set(SLOTS[i - from], describe(kit, profile, kit.equals(selected)), onClick(kit));
        }
        if (page > 0) {
            set(SLOT_PREVIOUS, new ItemBuilder(org.bukkit.Material.ARROW).name("&ePrevious page").build(),
                    event -> { page--; refresh(); });
        }
        set(SLOT_PAGE, new ItemBuilder(org.bukkit.Material.PAPER)
                .name("&bPage &f" + (page + 1) + "&7/&f" + pages)
                .lore("&7Left-click: select / buy", "&7Right-click: edit layout", "&7Shift-left: preview kit").build());
        if (page + 1 < pages) {
            set(SLOT_NEXT, new ItemBuilder(org.bukkit.Material.ARROW).name("&eNext page").build(),
                    event -> { page++; refresh(); });
        }
        fillEmpty(15);
    }

    private ItemStack describe(Kit kit, PlayerProfile profile, boolean selected) {
        boolean unlocked = plugin.kits().isUnlocked(viewer, profile, kit);
        List<String> lore = new ArrayList<>(Text.color(kit.description()));
        lore.add("");
        if (selected) {
            lore.add(msg("gui.kit.state-selected"));
        } else if (unlocked) {
            lore.add(msg("gui.kit.state-unlocked"));
        } else if (kit.price() > 0) {
            lore.add(msg("gui.kit.state-buy", "price", Text.number(kit.price())));
        } else {
            lore.add(msg("gui.kit.state-locked"));
        }
        if (unlocked) {
            lore.add(msg("gui.kit.edit-hint"));
        }
        lore.add("&eShift-click to preview this kit.");

        ItemBuilder builder = new ItemBuilder(kit.icon()).name(kit.display()).lore(lore);
        if (selected) {
            builder.glow();
        }
        return builder.build();
    }

    private Consumer<InventoryClickEvent> onClick(final Kit kit) {
        return new Consumer<InventoryClickEvent>() {
            @Override
            public void accept(InventoryClickEvent event) {
                PlayerProfile profile = plugin.profiles().require(viewer);
                if (event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT) {
                    new KitPreviewMenu(plugin, viewer, kit, page).open();
                    return;
                }
                if (plugin.kits().isUnlocked(viewer, profile, kit)) {
                    if (event.getClick() == ClickType.RIGHT) {
                        new KitEditorMenu(plugin, viewer, kit, page).open();
                        return;
                    }
                    profile.selectKit(kit.id());
                    plugin.messages().send(viewer, "kit.selected", "kit", kit.display());
                    success();
                    refresh();
                    return;
                }
                buy(profile, kit);
            }
        };
    }

    private void buy(PlayerProfile profile, Kit kit) {
        PurchaseResult result = plugin.kits().buy(viewer, profile, kit);
        switch (result) {
            case SUCCESS:
                plugin.messages().send(viewer, "kit.bought", "kit", kit.display(), "price", Text.number(kit.price()));
                success();
                break;
            case NOT_ENOUGH_COINS:
                plugin.messages().send(viewer, "shop.not-enough-coins", "price", Text.number(kit.price()),
                        "coins", Text.number(profile.coins()));
                failure();
                break;
            default:
                plugin.messages().send(viewer, "kit.locked", "kit", kit.display());
                failure();
                break;
        }
        refresh();
    }
}
