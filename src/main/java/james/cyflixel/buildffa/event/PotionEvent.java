package james.cyflixel.buildffa.event;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Event that gives every player one potion effect for its whole duration.
 * Low Gravity and Speed Frenzy are both configured instances of this class.
 */
public final class PotionEvent extends FfaEvent {

    private final PotionEffectType type;
    private final int amplifier;
    private final boolean noFallDamage;

    public PotionEvent(BuildFFAPlugin plugin, String id, ConfigurationSection config) {
        super(plugin, id, config);
        PotionEffectType resolved = PotionEffectType.getByName(config.getString("effect", "SPEED"));
        this.type = resolved == null ? PotionEffectType.SPEED : resolved;
        this.amplifier = Math.max(0, config.getInt("amplifier", 1));
        this.noFallDamage = config.getBoolean("cancel-fall-damage", false);
    }

    @Override
    public void onStart() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!plugin.buildMode().isBuilder(player)) {
                apply(player);
            }
        }
    }

    @Override
    public void onEnd() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.removePotionEffect(type);
        }
    }

    @Override
    public void onPlayerSpawn(Player player) {
        apply(player);
    }

    @Override
    public boolean cancelsFallDamage() {
        return noFallDamage;
    }

    private void apply(Player player) {
        int ticks = (durationSeconds() + 1) * 20;
        player.addPotionEffect(new PotionEffect(type, ticks, amplifier, true), true);
    }
}
