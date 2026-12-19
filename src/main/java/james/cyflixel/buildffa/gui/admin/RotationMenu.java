package james.cyflixel.buildffa.gui.admin;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.gui.Gui;
import james.cyflixel.buildffa.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public final class RotationMenu extends Gui {

    public RotationMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, "&8Map Rotation", 3);
    }

    @Override
    protected void render() {
        Arena current = plugin.arenas().current();
        set(10, new ItemBuilder(Material.MAP).name("&bCurrent map")
                .lore("&7" + (current == null ? "None" : current.displayName()), "&7Time remaining: &f" + plugin.rotation().secondsRemaining() + "s").build());
        set(12, new ItemBuilder(Material.EMERALD).name("&aSwitch to next map")
                .lore("&7Advance the rotation immediately.").build(), event -> {
            plugin.rotation().advance();
            viewer.sendMessage("§aMap rotation advanced."); refresh();
        });
        set(14, new ItemBuilder(Material.PAPER).name("&eStart map vote")
                .lore("&7Open a vote for the next map.").build(), event -> {
            if (plugin.rotation().startVote()) viewer.sendMessage("§aMap vote started.");
            else viewer.sendMessage("§cThere are no other playable maps to vote for.");
            refresh();
        });
        set(16, new ItemBuilder(Material.BARRIER).name("&cCancel map vote")
                .lore("&7Close the current map vote.").build(), event -> {
            plugin.rotation().cancelVote();
            viewer.sendMessage("§aMap vote cancelled."); refresh();
        });
        set(22, new ItemBuilder(Material.WATCH).name("&dSet map timer")
                .lore("&7Enter seconds until the next map.", "", "&eClick and type a number.").build(), event -> {
            plugin.prompts().begin(viewer, "§eEnter seconds until the map changes:", input -> {
                try {
                    plugin.rotation().setSecondsRemaining(Integer.parseInt(input.trim()));
                    viewer.sendMessage("§aMap timer set to §f" + plugin.rotation().secondsRemaining() + "§a seconds.");
                    new RotationMenu(plugin, viewer).open();
                } catch (NumberFormatException ex) { viewer.sendMessage("§cEnter a whole number."); }
            });
        });
        set(26, new ItemBuilder(Material.ARROW).name("&eBack").build(), event -> new AdminMenu(plugin, viewer).open());
        fillEmpty(15);
    }
}
