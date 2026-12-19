package james.cyflixel.buildffa.cosmetic;

import org.bukkit.Effect;
import org.bukkit.inventory.ItemStack;

/** One purchasable cosmetic loaded from {@code cosmetics.yml}. */
public final class Cosmetic {

    private final String id;
    private final CosmeticType type;
    private final String display;
    private final ItemStack icon;
    private final int price;
    private final String permission;
    private final Effect effect;
    private final int count;
    private final double spread;
    private final boolean lightning;

    public Cosmetic(String id, CosmeticType type, String display, ItemStack icon, int price, String permission,
                    Effect effect, int count, double spread, boolean lightning) {
        this.id = id;
        this.type = type;
        this.display = display;
        this.icon = icon;
        this.price = price;
        this.permission = permission;
        this.effect = effect;
        this.count = count;
        this.spread = spread;
        this.lightning = lightning;
    }

    public String id() {
        return id;
    }

    public CosmeticType type() {
        return type;
    }

    public String display() {
        return display;
    }

    public ItemStack icon() {
        return icon.clone();
    }

    public int price() {
        return price;
    }

    public String permission() {
        return permission;
    }

    /** Particle-style effect to play, or {@code null} when the cosmetic only uses lightning. */
    public Effect effect() {
        return effect;
    }

    public int count() {
        return count;
    }

    public double spread() {
        return spread;
    }

    public boolean lightning() {
        return lightning;
    }
}
