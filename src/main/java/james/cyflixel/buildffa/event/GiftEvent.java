package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.util.ItemParser;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** One-off event: everyone receives items and/or a full heal when it starts. */
public final class GiftEvent extends FfaEvent {

    private final List<ItemStack> items = new ArrayList<>();
    private final boolean heal;

    public GiftEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        this.heal = config.getBoolean("heal", false);
        ConfigurationSection section = config.getConfigurationSection("items");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                items.add(ItemParser.parse(section.getConfigurationSection(key), plugin.getLogger()));
            }
        }
    }

    @Override
    public void onStart() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (plugin.buildMode().isBuilder(player)) {
                continue;
            }
            if (heal) {
                player.setHealth(player.getMaxHealth());
                player.setFoodLevel(20);
            }
            for (ItemStack item : items) {
                player.getInventory().addItem(item.clone());
            }
        }
    }
}
