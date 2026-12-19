package james.cyflixel.buildffa.kit;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.data.Rank;
import james.cyflixel.buildffa.shop.PurchaseResult;
import james.cyflixel.buildffa.util.ItemParser;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Loads kits, decides who may use them and equips players. */
public final class KitManager {

    private static final String[] ARMOR_KEYS = {"boots", "leggings", "chestplate", "helmet"};

    private final BuildFFAPlugin plugin;
    private final Map<String, Kit> kits = new LinkedHashMap<>();
    private String defaultKitId = "";

    public KitManager(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        kits.clear();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "kits.yml"));
        defaultKitId = yaml.getString("default-kit", "").toLowerCase(Locale.ROOT);

        ConfigurationSection root = yaml.getConfigurationSection("kits");
        if (root != null) {
            for (String key : root.getKeys(false)) {
                ConfigurationSection section = root.getConfigurationSection(key);
                if (section != null) {
                    Kit kit = parse(key.toLowerCase(Locale.ROOT), section);
                    kits.put(kit.id(), kit);
                }
            }
        }
        if (!kits.containsKey(defaultKitId) && !kits.isEmpty()) {
            defaultKitId = kits.keySet().iterator().next();
            plugin.getLogger().warning("default-kit is not defined in kits.yml, using '" + defaultKitId + "'");
        }
        plugin.getLogger().info("Loaded " + kits.size() + " kit(s)");
    }

    private Kit parse(String id, ConfigurationSection s) {
        ItemStack icon = ItemParser.parse(s.getConfigurationSection("icon"), plugin.getLogger());

        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        ConfigurationSection itemSection = s.getConfigurationSection("items");
        if (itemSection != null) {
            for (String slotKey : itemSection.getKeys(false)) {
                try {
                    int slot = Integer.parseInt(slotKey);
                    if (slot < 0 || slot >= Kit.INVENTORY_SLOTS) {
                        throw new NumberFormatException();
                    }
                    items.put(slot, ItemParser.parse(itemSection.getConfigurationSection(slotKey), plugin.getLogger()));
                } catch (NumberFormatException e) {
                    plugin.getLogger().warning("Kit " + id + ": item slot '" + slotKey + "' must be 0-35");
                }
            }
        }

        ItemStack[] armor = new ItemStack[4];
        ConfigurationSection armorSection = s.getConfigurationSection("armor");
        if (armorSection != null) {
            for (int i = 0; i < ARMOR_KEYS.length; i++) {
                if (armorSection.isConfigurationSection(ARMOR_KEYS[i])) {
                    armor[i] = ItemParser.parse(armorSection.getConfigurationSection(ARMOR_KEYS[i]), plugin.getLogger());
                }
            }
        }

        List<PotionEffect> effects = new ArrayList<>();
        for (String raw : s.getStringList("effects")) {
            PotionEffect effect = ItemParser.effect(raw, plugin.getLogger());
            if (effect != null) {
                effects.add(effect);
            }
        }

        String permission = s.getString("permission");
        return new Kit(id, s.getString("display", id), icon, Math.max(0, s.getInt("price", 0)),
                permission == null || permission.isEmpty() ? null : permission,
                s.getStringList("description"), items, armor, effects);
    }

    public Kit get(String id) {
        return id == null ? null : kits.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<Kit> all() {
        return kits.values();
    }

    public Collection<String> ids() {
        return kits.keySet();
    }

    public Kit defaultKit() {
        return kits.get(defaultKitId);
    }

    /** The kit the player should spawn with: their selection if still usable, otherwise the default. */
    public Kit resolveSelected(Player player, PlayerProfile profile) {
        Kit selected = get(profile.selectedKit());
        if (selected != null && isUnlocked(player, profile, selected)) {
            return selected;
        }
        return defaultKit();
    }

    public boolean isUnlocked(Player player, PlayerProfile profile, Kit kit) {
        if (profile.ownsKit(kit.id())) {
            return true;
        }
        if (kit.permission() != null && player.hasPermission(kit.permission())) {
            return true;
        }
        Rank rank = Rank.fromRating(profile.rating());
        if ("buildffa.rank.ruby".equals(kit.permission()) && rank == Rank.RUBY) {
            return true;
        }
        if ("buildffa.rank.emerald".equals(kit.permission())
                && rank.ordinal() >= Rank.EMERALD_I.ordinal()) {
            return true;
        }
        return kit.price() <= 0 && kit.permission() == null;
    }

    public PurchaseResult buy(Player player, PlayerProfile profile, Kit kit) {
        if (isUnlocked(player, profile, kit)) {
            return PurchaseResult.ALREADY_OWNED;
        }
        if (kit.price() <= 0) {
            return PurchaseResult.NOT_PURCHASABLE;
        }
        if (!profile.takeCoins(kit.price())) {
            return PurchaseResult.NOT_ENOUGH_COINS;
        }
        profile.unlockKit(kit.id());
        return PurchaseResult.SUCCESS;
    }

    /** Replaces the player's inventory, armour and kit effects with the given kit, honouring their layout. */
    public void apply(Player player, Kit kit, PlayerProfile profile) {
        if (kit == null) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setArmorContents(kit.armor());

        Map<Integer, Integer> slots = kit.resolveSlots(profile.layout(kit.id()));
        for (Map.Entry<Integer, ItemStack> entry : kit.items().entrySet()) {
            Integer slot = slots.get(entry.getKey());
            if (slot != null) {
                inventory.setItem(slot, entry.getValue().clone());
            }
        }
        inventory.setHeldItemSlot(0);

        for (PotionEffect active : player.getActivePotionEffects()) {
            player.removePotionEffect(active.getType());
        }
        for (PotionEffect effect : kit.effects()) {
            player.addPotionEffect(effect, true);
        }
        player.updateInventory();
    }
}
