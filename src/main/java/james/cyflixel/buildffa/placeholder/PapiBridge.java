package james.cyflixel.buildffa.placeholder;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.entity.Player;

/**
 * Isolates the only direct reference to PlaceholderAPI so the plugin still
 * loads on servers that do not have it. This class is never touched unless the
 * plugin was detected at startup.
 */
final class PapiBridge {

    private PapiBridge() {
    }

    static String set(Player player, String text) {
        return PlaceholderAPI.setPlaceholders(player, text);
    }
}
