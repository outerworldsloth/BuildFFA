package james.cyflixel.buildffa.shop;

import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

/** One entry of the coin shop. Exactly one of item, effect or heal is the thing being sold. */
public final class ShopItem {

    private final String id;
    private final int slot;
    private final int price;
    private final ItemStack icon;
    private final ItemStack give;
    private final PotionEffect effect;
    private final boolean heal;

    public ShopItem(String id, int slot, int price, ItemStack icon, ItemStack give, PotionEffect effect, boolean heal) {
        this.id = id;
        this.slot = slot;
        this.price = price;
        this.icon = icon;
        this.give = give;
        this.effect = effect;
        this.heal = heal;
    }

    public String id() {
        return id;
    }

    public int slot() {
        return slot;
    }

    public int price() {
        return price;
    }

    public ItemStack icon() {
        return icon.clone();
    }

    /** Item handed to the buyer, or {@code null}. */
    public ItemStack give() {
        return give == null ? null : give.clone();
    }

    /** Potion effect applied to the buyer, or {@code null}. */
    public PotionEffect effect() {
        return effect;
    }

    public boolean heal() {
        return heal;
    }
}
