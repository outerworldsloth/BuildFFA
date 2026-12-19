package james.cyflixel.buildffa.util;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Fluent wrapper around {@link ItemStack}. Text passed in may contain {@code &} colour codes. */
public final class ItemBuilder {

    private final ItemStack stack;

    public ItemBuilder(Material material) {
        this(material, 1);
    }

    public ItemBuilder(Material material, int amount) {
        this.stack = new ItemStack(material, Math.max(1, amount));
    }

    /** Starts from a copy of an existing stack, keeping its meta. */
    public ItemBuilder(ItemStack base) {
        this.stack = base.clone();
    }

    public ItemBuilder data(int data) {
        stack.setDurability((short) data);
        return this;
    }

    public ItemBuilder name(String name) {
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(Text.color(name));
        stack.setItemMeta(meta);
        return this;
    }

    public ItemBuilder lore(List<String> lines) {
        ItemMeta meta = stack.getItemMeta();
        meta.setLore(Text.color(lines));
        stack.setItemMeta(meta);
        return this;
    }

    public ItemBuilder lore(String... lines) {
        return lore(new ArrayList<>(Arrays.asList(lines)));
    }

    public ItemBuilder addLore(List<String> lines) {
        ItemMeta meta = stack.getItemMeta();
        List<String> current = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<String>();
        current.addAll(Text.color(lines));
        meta.setLore(current);
        stack.setItemMeta(meta);
        return this;
    }

    public ItemBuilder enchant(Enchantment enchantment, int level) {
        stack.addUnsafeEnchantment(enchantment, level);
        return this;
    }

    /** Adds the enchant shimmer without showing the enchantment in the tooltip. */
    public ItemBuilder glow() {
        stack.addUnsafeEnchantment(Enchantment.DURABILITY, 1);
        ItemMeta meta = stack.getItemMeta();
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        stack.setItemMeta(meta);
        return this;
    }

    public ItemBuilder unbreakable() {
        ItemMeta meta = stack.getItemMeta();
        meta.spigot().setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        stack.setItemMeta(meta);
        return this;
    }

    public ItemBuilder hideAttributes() {
        ItemMeta meta = stack.getItemMeta();
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_POTION_EFFECTS);
        stack.setItemMeta(meta);
        return this;
    }

    public ItemBuilder color(Color color) {
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof LeatherArmorMeta) {
            ((LeatherArmorMeta) meta).setColor(color);
            stack.setItemMeta(meta);
        }
        return this;
    }

    public ItemStack build() {
        return stack.clone();
    }
}
