package james.cyflixel.buildffa.game;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.kit.Kit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Puts players into the fight: spawn point, clean state, kit and protection. */
public final class GameService {

    private final BuildFFAPlugin plugin;
    private final Set<UUID> waitingForJump = new HashSet<>();

    public GameService(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Prepares a player for play.
     *
     * @param teleport whether to move them to a random spawn of the active arena
     */
    public void enter(Player player, boolean teleport) {
        if (teleport) {
            Location spawn = plugin.arenas().randomSpawn();
            if (spawn != null) {
                player.teleport(spawn);
            }
        }
        if (plugin.buildMode().isBuilder(player)) {
            return;
        }

        resetState(player);
        if (plugin.arenas().current() != null && plugin.arenas().current().hasJumpStart()) {
            org.bukkit.World world = plugin.arenas().current().world();
            Location platform = plugin.arenas().current().launchPlatform().at(world);
            player.teleport(platform);
            player.getInventory().clear(); player.getInventory().setArmorContents(null);
            waitingForJump.add(player.getUniqueId());
            return;
        }
        equip(player);
    }

    public boolean isWaitingForJump(Player player) { return waitingForJump.contains(player.getUniqueId()); }

    public void launch(Player player) {
        if (waitingForJump.remove(player.getUniqueId())) equip(player);
    }

    public void forget(Player player) { waitingForJump.remove(player.getUniqueId()); }

    private void equip(Player player) {
        PlayerProfile profile = plugin.profiles().require(player);
        Kit kit = plugin.kits().resolveSelected(player, profile);
        plugin.kits().apply(player, kit, profile);
        plugin.tracker().protect(player.getUniqueId(), plugin.settings().spawnProtectionSeconds);
        plugin.events().applyTo(player);
    }

    private void resetState(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        player.setFallDistance(0f);
        player.setVelocity(new Vector(0, 0, 0));
        player.setLevel(0);
        player.setExp(0f);
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
    }
}
