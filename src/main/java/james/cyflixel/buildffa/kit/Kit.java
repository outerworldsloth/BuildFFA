package james.cyflixel.buildffa.kit;

import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Immutable kit definition loaded from {@code kits.yml}. */
public final class Kit {

    public static final int INVENTORY_SLOTS = 36;

    private final String id;
    private final String display;
    private final ItemStack icon;
    private final int price;
    private final String permission;
    private final List<String> description;
    private final Map<Integer, ItemStack> items;
    /** Boots, leggings, chestplate, helmet: the order {@code setArmorContents} expects. */
    private final ItemStack[] armor;
    private final List<PotionEffect> effects;

    public Kit(String id, String display, ItemStack icon, int price, String permission, List<String> description,
               Map<Integer, ItemStack> items, ItemStack[] armor, List<PotionEffect> effects) {
        this.id = id;
        this.display = display;
        this.icon = icon;
        this.price = price;
        this.permission = permission;
        this.description = Collections.unmodifiableList(new ArrayList<>(description));
        this.items = Collections.unmodifiableMap(new TreeMap<>(items));
        this.armor = armor.clone();
        this.effects = Collections.unmodifiableList(new ArrayList<>(effects));
    }

    public String id() {
        return id;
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

    /** Permission that unlocks the kit, or {@code null}. */
    public String permission() {
        return permission;
    }

    public List<String> description() {
        return description;
    }

    public Map<Integer, ItemStack> items() {
        return items;
    }

    public ItemStack[] armor() {
        ItemStack[] copy = new ItemStack[armor.length];
        for (int i = 0; i < armor.length; i++) {
            copy[i] = armor[i] == null ? null : armor[i].clone();
        }
        return copy;
    }

    public List<PotionEffect> effects() {
        return effects;
    }

    /**
     * Resolves where each item ends up once a player's saved layout is applied.
     * The result maps an item's original slot to its final slot. Items whose
     * saved target is invalid or already taken fall back to the first free slot,
     * so a layout saved before the kit was edited can never lose an item.
     */
    public Map<Integer, Integer> resolveSlots(Map<Integer, Integer> layout) {
        Map<Integer, Integer> result = new LinkedHashMap<>();
        boolean[] taken = new boolean[INVENTORY_SLOTS];
        List<Integer> deferred = new ArrayList<>();

        for (Integer original : items.keySet()) {
            Integer target = layout.get(original);
            if (target == null) {
                target = original;
            }
            if (target >= 0 && target < INVENTORY_SLOTS && !taken[target]) {
                taken[target] = true;
                result.put(original, target);
            } else {
                deferred.add(original);
            }
        }
        for (Integer original : deferred) {
            for (int slot = 0; slot < INVENTORY_SLOTS; slot++) {
                if (!taken[slot]) {
                    taken[slot] = true;
                    result.put(original, slot);
                    break;
                }
            }
        }
        return result;
    }
}
