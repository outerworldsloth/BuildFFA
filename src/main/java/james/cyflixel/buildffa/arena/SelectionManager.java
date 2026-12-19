package james.cyflixel.buildffa.arena;

import james.cyflixel.buildffa.util.ItemBuilder;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per-admin pos1/pos2 selection (WorldEdit style), used to mark a map's spawn area. */
public final class SelectionManager {

    public static final String WAND_NAME = "&6&lSelection Wand";

    private final Map<UUID, Location> first = new HashMap<>();
    private final Map<UUID, Location> second = new HashMap<>();

    public static ItemStack wand() {
        return new ItemBuilder(Material.WOOD_AXE).name(WAND_NAME)
                .lore("&7Left click a block: &fpos1", "&7Right click a block: &fpos2").glow().build();
    }

    public static boolean isWand(ItemStack item) {
        if (item == null || item.getType() != Material.WOOD_AXE || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.hasDisplayName() && meta.getDisplayName().equals(Text.color(WAND_NAME));
    }

    public void setFirst(UUID id, Location location) {
        first.put(id, location.clone());
    }

    public void setSecond(UUID id, Location location) {
        second.put(id, location.clone());
    }

    public Location first(UUID id) {
        return first.get(id);
    }

    public Location second(UUID id) {
        return second.get(id);
    }

    public boolean complete(UUID id) {
        return first.containsKey(id) && second.containsKey(id);
    }

    public void forget(UUID id) {
        first.remove(id);
        second.remove(id);
    }

    /**
     * Stores the player's selection as the spawn area of the arena.
     *
     * @return a message key describing the problem, or {@code null} on success
     */
    public String saveArea(Player player, Arena arena) {
        UUID id = player.getUniqueId();
        if (!complete(id)) {
            return "selection.incomplete";
        }
        Location a = first.get(id);
        Location b = second.get(id);
        if (a.getWorld() == null || b.getWorld() == null
                || !a.getWorld().getName().equals(arena.worldName())
                || !b.getWorld().getName().equals(arena.worldName())) {
            return "selection.wrong-world";
        }
        arena.setPlatformBounds(a.getBlockX(), a.getBlockY(), a.getBlockZ(), b.getBlockX(), b.getBlockY(), b.getBlockZ());
        return null;
    }
}
