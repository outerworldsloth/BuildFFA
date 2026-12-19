package james.cyflixel.buildffa.util;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Locale;
import java.util.logging.Logger;

/**
 * Builds items and potion effects from configuration sections so that kits, the
 * shop and the cosmetics menu share one item format:
 *
 * <pre>
 * material: DIAMOND_SWORD     # or SANDSTONE:2 (data value after the colon)
 * amount: 1
 * name: "&amp;bSword"
 * lore: ["&amp;7line one"]
 * enchants: { DAMAGE_ALL: 2 }
 * unbreakable: true
 * glow: false
 * color: "255,0,0"            # leather armour only
 * </pre>
 */
public final class ItemParser {

    private ItemParser() {
    }

    public static ItemStack parse(ConfigurationSection section, Logger log) {
        if (section == null) {
            return new ItemStack(Material.STONE);
        }
        String raw = section.getString("material", "STONE");
        Material material = material(raw);
        if (material == null) {
            log.warning("Unknown material '" + raw + "' at " + section.getCurrentPath() + ", using STONE");
            material = Material.STONE;
        }

        ItemBuilder builder = new ItemBuilder(material, section.getInt("amount", 1));
        builder.data(section.contains("data") ? section.getInt("data") : data(raw));

        if (section.contains("name")) {
            builder.name(section.getString("name"));
        }
        if (section.contains("lore")) {
            builder.lore(section.getStringList("lore"));
        }

        ConfigurationSection enchants = section.getConfigurationSection("enchants");
        if (enchants != null) {
            for (String key : enchants.getKeys(false)) {
                Enchantment enchantment = Enchantment.getByName(key.toUpperCase(Locale.ROOT));
                if (enchantment == null) {
                    log.warning("Unknown enchantment '" + key + "' at " + section.getCurrentPath());
                    continue;
                }
                builder.enchant(enchantment, enchants.getInt(key, 1));
            }
        }

        if (section.getBoolean("unbreakable", false)) {
            builder.unbreakable();
        }
        if (section.getBoolean("glow", false)) {
            builder.glow();
        }
        if (section.getBoolean("hide-attributes", true)) {
            builder.hideAttributes();
        }
        if (section.contains("color")) {
            Color color = color(section.getString("color"));
            if (color != null) {
                builder.color(color);
            } else {
                log.warning("Invalid colour at " + section.getCurrentPath() + ", expected \"r,g,b\"");
            }
        }
        return builder.build();
    }

    /** Resolves {@code NAME} or {@code NAME:data}; returns {@code null} when the material does not exist. */
    public static Material material(String raw) {
        if (raw == null) {
            return null;
        }
        String name = raw.contains(":") ? raw.substring(0, raw.indexOf(':')) : raw;
        return Material.matchMaterial(name.trim());
    }

    /** Data value from {@code NAME:data}, or 0. */
    public static int data(String raw) {
        if (raw == null || !raw.contains(":")) {
            return 0;
        }
        try {
            return Integer.parseInt(raw.substring(raw.indexOf(':') + 1).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static Color color(String raw) {
        if (raw == null) {
            return null;
        }
        String[] parts = raw.split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            return Color.fromRGB(clamp(parts[0]), clamp(parts[1]), clamp(parts[2]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Parses {@code TYPE:amplifier:seconds}, for example {@code SPEED:1:30}.
     * A duration of {@code 0} or less means "until removed".
     */
    public static PotionEffect effect(String raw, Logger log) {
        String[] parts = raw.split(":");
        PotionEffectType type = PotionEffectType.getByName(parts[0].trim().toUpperCase(Locale.ROOT));
        if (type == null) {
            log.warning("Unknown potion effect '" + parts[0] + "'");
            return null;
        }
        try {
            int amplifier = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0;
            int seconds = parts.length > 2 ? Integer.parseInt(parts[2].trim()) : 0;
            int ticks = seconds <= 0 ? Integer.MAX_VALUE : seconds * 20;
            return new PotionEffect(type, ticks, amplifier, true);
        } catch (NumberFormatException e) {
            log.warning("Invalid potion effect '" + raw + "', expected TYPE:amplifier:seconds");
            return null;
        }
    }

    private static int clamp(String value) {
        return Math.max(0, Math.min(255, Integer.parseInt(value.trim())));
    }
}
