package james.cyflixel.buildffa.gui.admin;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.event.FfaEvent;
import james.cyflixel.buildffa.gui.Gui;
import james.cyflixel.buildffa.util.ItemBuilder;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Event controls: click an event to start it, or use the stop button. */
public final class EventMenu extends Gui {

    private static final int[] SLOTS = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};

    public EventMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, "&8Event Manager", 6);
    }

    @Override
    protected void render() {
        List<FfaEvent> events = new ArrayList<>(plugin.events().all());
        for (int i = 0; i < Math.min(events.size(), SLOTS.length); i++) {
            final FfaEvent event = events.get(i);
            boolean active = plugin.events().active() != null && plugin.events().active().id().equals(event.id());
            set(SLOTS[i], new ItemBuilder(active ? Material.REDSTONE_BLOCK : Material.FIREWORK)
                    .name((active ? "&a" : "&e") + Text.color(event.display()))
                    .lore("&7ID: &f" + event.id(), "&7Duration: &f" + event.durationSeconds() + "s",
                            "&7" + event.description(), "", active ? "&aCurrently running" : "&eClick to start").build(),
                    click -> {
                        if (plugin.events().start(event.id())) {
                            viewer.sendMessage("§aStarted event: " + Text.color(event.display()));
                            success();
                        } else {
                            viewer.sendMessage("§cThat event cannot start right now."); failure();
                        }
                        refresh();
                    });
        }
        set(45, new ItemBuilder(Material.REDSTONE).name("&cStop active event")
                .lore("&7Stop the current event.").build(), click -> {
            if (plugin.events().active() == null) viewer.sendMessage("§cNo event is currently running.");
            else { plugin.events().stop(false); viewer.sendMessage("§aEvent stopped."); }
            refresh();
        });
        set(49, new ItemBuilder(Material.PAPER).name("&bEvents: &f" + events.size())
                .lore("&7More than 20 events are configured.", "&7Only one event runs at a time.").build());
        set(53, new ItemBuilder(Material.ARROW).name("&eBack").build(), click -> new AdminMenu(plugin, viewer).open());
        fillEmpty(15);
    }
}
