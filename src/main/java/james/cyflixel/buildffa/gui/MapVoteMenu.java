package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.rotation.MapVote;
import james.cyflixel.buildffa.util.ItemBuilder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.List;
import java.util.function.Consumer;

/** Shows the candidates of the running map vote and lets the player pick one. */
public final class MapVoteMenu extends Gui {

    private static final int[] SLOTS = {11, 13, 15};

    public MapVoteMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, plugin.messages().get("gui.vote.title"), 3);
    }

    @Override
    protected void render() {
        MapVote vote = plugin.rotation().currentVote();
        if (vote == null) {
            fillEmpty(15);
            return;
        }
        List<Arena> candidates = vote.candidates();
        String chosen = vote.votedFor(viewer.getUniqueId());
        for (int i = 0; i < candidates.size() && i < SLOTS.length; i++) {
            final Arena arena = candidates.get(i);
            boolean mine = arena.id().equals(chosen);
            ItemBuilder builder = new ItemBuilder(arena.icon())
                    .name(arena.displayName())
                    .lore(msg("gui.vote.votes", "votes", String.valueOf(vote.count(arena.id()))),
                            msg(mine ? "gui.vote.your-vote" : "gui.vote.click"));
            if (mine) {
                builder.glow();
            }
            set(SLOTS[i], builder.build(), new Consumer<InventoryClickEvent>() {
                @Override
                public void accept(InventoryClickEvent event) {
                    plugin.rotation().vote(viewer, arena.id());
                    plugin.messages().send(viewer, "vote.cast", "arena", arena.displayName());
                    success();
                    refresh();
                }
            });
        }
        fillEmpty(15);
    }
}
