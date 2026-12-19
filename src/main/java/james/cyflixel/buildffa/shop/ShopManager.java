package james.cyflixel.buildffa.shop;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.util.ItemParser;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.io.File;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Coin shop: consumables, block refills and short boosts that last for the current life. */
public final class ShopManager {

    private final BuildFFAPlugin plugin;
    private final Map<String, ShopItem> items = new LinkedHashMap<>();
    private String title = "Shop";
    private int rows = 3;

    public ShopManager(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        items.clear();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "shop.yml"));
        title = yaml.getString("title", "&8Coin Shop");
        rows = Math.max(1, Math.min(6, yaml.getInt("rows", 3)));

        ConfigurationSection root = yaml.getConfigurationSection("items");
        if (root != null) {
            for (String key : root.getKeys(false)) {
                ConfigurationSection s = root.getConfigurationSection(key);
                if (s == null) {
                    continue;
                }
                ItemStack give = s.isConfigurationSection("give")
                        ? ItemParser.parse(s.getConfigurationSection("give"), plugin.getLogger()) : null;
                PotionEffect effect = s.isString("effect")
                        ? ItemParser.effect(s.getString("effect"), plugin.getLogger()) : null;
                boolean heal = s.getBoolean("heal", false);
                if (give == null && effect == null && !heal) {
                    plugin.getLogger().warning("Shop item " + key + " sells nothing (needs give, effect or heal)");
                    continue;
                }
                int slot = Math.max(0, Math.min(rows * 9 - 1, s.getInt("slot", items.size())));
                items.put(key, new ShopItem(key, slot, Math.max(0, s.getInt("price", 0)),
                        ItemParser.parse(s.getConfigurationSection("icon"), plugin.getLogger()),
                        give, effect, heal));
            }
        }
        plugin.getLogger().info("Loaded " + items.size() + " shop item(s)");
    }

    public String title() {
        return title;
    }

    public int rows() {
        return rows;
    }

    public Collection<ShopItem> all() {
        return items.values();
    }

    public PurchaseResult buy(Player player, PlayerProfile profile, ShopItem item) {
        if (profile.coins() < item.price()) {
            return PurchaseResult.NOT_ENOUGH_COINS;
        }
        ItemStack give = item.give();
        if (give != null && !player.getInventory().addItem(give).isEmpty()) {
            return PurchaseResult.INVENTORY_FULL;
        }
        profile.takeCoins(item.price());
        if (item.effect() != null) {
            player.addPotionEffect(item.effect(), true);
        }
        if (item.heal()) {
            player.setHealth(player.getMaxHealth());
            player.setFoodLevel(20);
        }
        return PurchaseResult.SUCCESS;
    }
}
