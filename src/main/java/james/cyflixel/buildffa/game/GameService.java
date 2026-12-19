package james.cyflixel.buildffa.game;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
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

/**
 * Puts players into the fight. Three operations are kept strictly apart:
 *
 * <ol>
 *   <li><b>Initial spawn</b> ({@link #enter}): join, map change, leaving build mode.
 *       Moves the player to the waiting area (or a main spawn when the arena has
 *       no jump start) - the only place that teleports to the waiting area.</li>
 *   <li><b>Death respawn</b> ({@link #beginRespawn} / {@link #finishRespawn}):
 *       the location is set by the respawn event to the configured main spawn;
 *       these methods never teleport, they only fix the player's state.</li>
 *   <li><b>Kit release</b> ({@link #launch}): gives the kit exactly once when a
 *       waiting player falls below the release height.</li>
 * </ol>
 */
public final class GameService {

    private final BuildFFAPlugin plugin;
    private final Set<UUID> waitingForJump = new HashSet<>();

    public GameService(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    // ---- 1. initial spawn -------------------------------------------------

    /**
     * Initial spawn: prepares a player for play.
     *
     * @param teleport whether to move them to the arena. With a configured waiting
     *                 area they are moved there (no kit, no PvP until released);
     *                 otherwise they get a random main spawn and the kit at once.
     *                 When {@code false} the player stays where they are and is
     *                 equipped in place.
     */
    public void enter(Player player, boolean teleport) {
        Arena arena = plugin.arenas().current();
        if (plugin.buildMode().isBuilder(player)) {
            if (teleport) {
                Location spawn = plugin.arenas().randomSpawn();
                if (spawn != null) {
                    player.teleport(spawn);
                }
            }
            return;
        }

        if (teleport) {
            // One teleport only: waiting area when the jump start is configured, main spawn otherwise.
            Location target = null;
            boolean waiting = false;
            if (arena != null && arena.hasJumpStart() && arena.world() != null) {
                target = arena.jumpSpawn(arena.world());
                waiting = target != null;
            }
            if (target == null) {
                target = plugin.arenas().randomSpawn();
            }
            if (target != null) {
                player.teleport(target);
            }
            resetState(player);
            if (waiting) {
                startWaiting(player);
                return;
            }
        } else {
            resetState(player);
        }
        waitingForJump.remove(player.getUniqueId());
        equip(player);
    }

    // ---- 2. death respawn -------------------------------------------------

    /**
     * Called from the respawn event, before the player exists at the new
     * location. Marks them as waiting immediately so no damage, void check or
     * hit can reach them in the gap before {@link #finishRespawn}.
     * Does not teleport anything.
     */
    public void beginRespawn(Player player) {
        if (plugin.buildMode().isBuilder(player)) {
            return;
        }
        Arena arena = plugin.arenas().current();
        if (arena != null && arena.hasJumpStart()) {
            waitingForJump.add(player.getUniqueId());
        } else {
            waitingForJump.remove(player.getUniqueId());
        }
    }

    /**
     * Called one tick after the respawn event. Resets the player's state and
     * either keeps them kit-less in the waiting state or, when the arena has no
     * jump start, equips them. Never teleports.
     */
    public void finishRespawn(Player player) {
        if (!player.isOnline() || player.isDead() || plugin.buildMode().isBuilder(player)) {
            return;
        }
        resetState(player);
        if (isWaitingForJump(player)) {
            stripCombatItems(player);
            plugin.tracker().unprotect(player.getUniqueId());
        } else {
            equip(player);
        }
    }

    /** Called when a player dies: forgets everything about their previous life. */
    public void onDeath(Player player) {
        waitingForJump.remove(player.getUniqueId());
        plugin.tracker().unprotect(player.getUniqueId());
        stripCombatItems(player);
    }

    // ---- 3. kit release -----------------------------------------------------

    public boolean isWaitingForJump(Player player) {
        return waitingForJump.contains(player.getUniqueId());
    }

    /** Gives the kit exactly once: only the call that removes the waiting flag equips. */
    public void launch(Player player) {
        if (waitingForJump.remove(player.getUniqueId()) && player.isOnline() && !player.isDead()) {
            equip(player);
        }
    }

    public void forget(Player player) {
        waitingForJump.remove(player.getUniqueId());
    }

    /**
     * Safety net for a waiting player who fell below the void line without ever
     * crossing the release height (misconfigured heights): back to the main spawn.
     */
    public void rescueWaiting(Player player) {
        Location spawn = plugin.arenas().respawnLocation();
        if (spawn != null) {
            player.teleport(spawn);
            player.setFallDistance(0f);
            player.setVelocity(new Vector(0, 0, 0));
        }
    }

    // ---- helpers ------------------------------------------------------------

    private void startWaiting(Player player) {
        stripCombatItems(player);
        plugin.tracker().unprotect(player.getUniqueId());
        waitingForJump.add(player.getUniqueId());
    }

    private void stripCombatItems(Player player) {
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.updateInventory();
    }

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
