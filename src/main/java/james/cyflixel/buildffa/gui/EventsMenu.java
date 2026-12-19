package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.event.FfaEvent;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Click an event to start it. */
public final class EventsMenu extends Gui {

    public EventsMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, plugin.messages().get("gui.events.title"), 6);
    }

    @Override
    protected void render() {
        int slot = 0;
        FfaEvent running = plugin.events().active();
        for (final FfaEvent event : plugin.events().all()) {
            if (slot >= 45) {
                break;
            }
            boolean on = running != null && running.id().equals(event.id());
            set(slot++, AdminMenu.item(on ? Material.EMERALD : Material.NETHER_STAR, event.display(),
                    "&7" + event.description(),
                    "&7Duration: &f" + event.durationSeconds() + "s",
                    on ? "&aRunning now" : "&eClick to start"), e -> {
                if (!plugin.events().start(event.id())) {
                    plugin.messages().send(viewer, "event.cannot-start", "event", event.id());
                    failure();
                }
                refresh();
            });
        }
        set(45, AdminMenu.item(Material.ARROW, "&7Back"), e -> new AdminMenu(plugin, viewer).open());
        set(48, AdminMenu.item(Material.DIAMOND, "&bRandom event"), e -> {
            if (!plugin.events().startRandom()) {
                plugin.messages().send(viewer, "event.none-available");
            }
            refresh();
        });
        set(50, AdminMenu.item(Material.BARRIER, "&cStop event"), e -> {
            if (plugin.events().active() != null) {
                plugin.events().stop(false);
            }
            refresh();
        });
        fillEmpty(15);
    }
}
