package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.kit.Kit;
import james.cyflixel.buildffa.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.function.Consumer;

/** Read-only kit preview: armour is shown first, followed by the complete loadout. */
public final class KitPreviewMenu extends Gui {
    private final Kit kit;
    private final int returnPage;

    public KitPreviewMenu(BuildFFAPlugin plugin, Player viewer, Kit kit, int returnPage) {
        super(plugin, viewer, "&8Kit Preview: " + kit.display(), 6);
        this.kit = kit;
        this.returnPage = returnPage;
    }

    @Override
    protected void render() {
        ItemStack[] armor = kit.armor();
        String[] names = {"&7Boots", "&7Leggings", "&7Chestplate", "&7Helmet"};
        for (int i = 0; i < armor.length; i++) {
            if (armor[i] != null) set(2 + i, armor[i].clone());
            else set(2 + i, new ItemBuilder(Material.BARRIER).name(names[i] + " &cNone").build());
        }
        set(8, new ItemBuilder(kit.icon()).name(kit.display())
                .lore("&7Price: &e" + kit.price() + " coins",
                        "&7Items: &f" + kit.items().size(),
                        "&7Effects: &f" + kit.effects().size()).build());
        for (Map.Entry<Integer, ItemStack> entry : kit.items().entrySet()) {
            set(9 + entry.getKey(), entry.getValue().clone());
        }
        set(49, new ItemBuilder(Material.ARROW).name("&eBack to Kit Selector").build(),
                new Consumer<InventoryClickEvent>() {
                    @Override public void accept(InventoryClickEvent event) {
                        new KitMenu(plugin, viewer, returnPage).open();
                    }
                });
        fillEmpty(15);
    }
}
