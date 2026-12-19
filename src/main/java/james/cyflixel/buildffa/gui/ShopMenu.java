package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.shop.PurchaseResult;
import james.cyflixel.buildffa.shop.ShopItem;
import james.cyflixel.buildffa.util.ItemBuilder;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.function.Consumer;

/** Coin shop for consumables and short-lived boosts. */
public final class ShopMenu extends Gui {

    public ShopMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, plugin.shop().title(), plugin.shop().rows());
    }

    @Override
    protected void render() {
        PlayerProfile profile = plugin.profiles().require(viewer);
        for (final ShopItem item : plugin.shop().all()) {
            ItemBuilder builder = new ItemBuilder(item.icon());
            builder.addLore(java.util.Arrays.asList("", msg("gui.shop.price", "price", Text.number(item.price())),
                    msg(profile.coins() >= item.price() ? "gui.shop.click-buy" : "gui.shop.cannot-afford")));
            set(item.slot(), builder.build(), new Consumer<InventoryClickEvent>() {
                @Override
                public void accept(InventoryClickEvent event) {
                    purchase(item);
                }
            });
        }

        int balanceSlot = size() - 5;
        set(balanceSlot, new ItemBuilder(Material.GOLD_INGOT)
                .name(msg("gui.shop.balance", "coins", Text.number(profile.coins()))).build());
        fillEmpty(15);
    }

    private void purchase(ShopItem item) {
        PlayerProfile profile = plugin.profiles().require(viewer);
        if (plugin.buildMode().isBuilder(viewer)) {
            plugin.messages().send(viewer, "shop.build-mode");
            failure();
            return;
        }
        PurchaseResult result = plugin.shop().buy(viewer, profile, item);
        switch (result) {
            case SUCCESS:
                plugin.messages().send(viewer, "shop.bought", "price", Text.number(item.price()));
                success();
                break;
            case NOT_ENOUGH_COINS:
                plugin.messages().send(viewer, "shop.not-enough-coins", "price", Text.number(item.price()),
                        "coins", Text.number(profile.coins()));
                failure();
                break;
            case INVENTORY_FULL:
                plugin.messages().send(viewer, "shop.inventory-full");
                failure();
                break;
            default:
                failure();
                break;
        }
        refresh();
    }
}
