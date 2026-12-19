package james.cyflixel.buildffa.gui.admin;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.gui.Gui;
import james.cyflixel.buildffa.rank.RankManager;
import james.cyflixel.buildffa.util.ItemBuilder;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.entity.Player;

import java.util.List;

/** Create rank prefixes and assign them to online players from a simple GUI. */
public final class RankMenu extends Gui {

    private static final int[] SLOTS = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34};

    public RankMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, "&8Rank Manager", 6);
    }

    @Override
    protected void render() {
        List<RankManager.RankEntry> ranks = plugin.ranks().all();
        for (int i = 0; i < Math.min(ranks.size(), SLOTS.length); i++) {
            final RankManager.RankEntry rank = ranks.get(i);
            set(SLOTS[i], new ItemBuilder(Material.NAME_TAG).name(Text.color(rank.prefix + "&f" + rank.display))
                    .lore("&7ID: &f" + rank.id,
                            rank.permission.isEmpty() ? "&7Assigned manually" : "&7Permission: &f" + rank.permission,
                            "&7Priority: &f" + rank.priority,
                            "", "&eClick to assign to an online player.",
                            rank.custom ? "&cRight-click to remove this custom rank." : "&8Default rank").build(), event -> {
                if (event.getClick() == ClickType.RIGHT && rank.custom) {
                    plugin.prompts().begin(viewer, "§cType REMOVE to delete custom rank §f" + rank.id + "§c:", input -> {
                        if (!"REMOVE".equals(input.trim())) { viewer.sendMessage("§7Rank removal cancelled."); return; }
                        if (plugin.ranks().remove(rank.id)) viewer.sendMessage("§aRemoved rank " + rank.id + ".");
                        new RankMenu(plugin, viewer).open();
                    });
                    return;
                }
                plugin.prompts().begin(viewer, "§eEnter the exact name of an online player to assign §f" + rank.id + "§e:", input -> {
                    Player target = Bukkit.getPlayerExact(input.trim());
                    if (target == null) { viewer.sendMessage("§cThat player is not online."); return; }
                    plugin.ranks().set(target, rank.id);
                    target.sendMessage("§aYour server rank is now " + Text.color(rank.display) + "§a.");
                    viewer.sendMessage("§aAssigned " + rank.id + " to " + target.getName() + ".");
                    new RankMenu(plugin, viewer).open();
                });
            });
        }
        set(45, new ItemBuilder(Material.EMERALD).name("&aCreate custom rank")
                .lore("&7Format: id|display|prefix", "&7Example: owner|Owner|&6[Owner]", "", "&eClick and type in chat.").build(), event -> {
            plugin.prompts().begin(viewer, "§eEnter rank details as §fID|Display|Prefix§e:", input -> {
                String[] parts = input.split("\\|", 3);
                if (parts.length != 3) { viewer.sendMessage("§cUse ID|Display|Prefix. Example: owner|Owner|&6[Owner]"); return; }
                try {
                    plugin.ranks().create(parts[0].trim(), parts[1].trim(), parts[2].trim());
                    viewer.sendMessage("§aCreated rank " + parts[0].trim() + ".");
                    new RankMenu(plugin, viewer).open();
                } catch (IllegalArgumentException ex) { viewer.sendMessage("§c" + ex.getMessage()); }
            });
        });
        set(49, new ItemBuilder(Material.BOOK).name("&bRank placeholders")
                .lore("&7%buildffa_rank_prefix%", "&7%buildffa_rank_name%", "&7Use the prefix placeholder", "&7in your TAB plugin format.").build());
        set(53, new ItemBuilder(Material.ARROW).name("&eBack").build(), event -> new AdminMenu(plugin, viewer).open());
        fillEmpty(15);
    }
}
