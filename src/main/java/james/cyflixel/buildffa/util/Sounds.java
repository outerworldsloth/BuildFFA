package james.cyflixel.buildffa.util;

import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Locale;

/** Plays sounds by their configured name, ignoring names that do not exist on this server version. */
public final class Sounds {

    private Sounds() {
    }

    public static void play(Player player, String name) {
        play(player, name, 1.0f, 1.0f);
    }

    public static void play(Player player, String name, float volume, float pitch) {
        if (name == null || name.isEmpty() || name.equalsIgnoreCase("none")) {
            return;
        }
        try {
            player.playSound(player.getLocation(), Sound.valueOf(name.toUpperCase(Locale.ROOT)), volume, pitch);
        } catch (IllegalArgumentException ignored) {
            // Unknown sound name in config; nothing sensible to play.
        }
    }
}
