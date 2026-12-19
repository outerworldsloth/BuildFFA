package james.cyflixel.buildffa.listener;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public final class CombatListener implements Listener {

    private final BuildFFAPlugin plugin;

    public CombatListener(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getEntity();
        // The launch platform is a staging area: cancel every damage cause,
        // including VOID, until the player crosses the configured release Y.
        if (plugin.game().isWaitingForJump(player)) { event.setCancelled(true); return; }
        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            return;
        }
        if (plugin.buildMode().isBuilder(player) && plugin.settings().buildModeInvulnerable) {
            event.setCancelled(true);
        } else if (plugin.tracker().isProtected(player.getUniqueId())) {
            event.setCancelled(true);
        } else if (event.getCause() == EntityDamageEvent.DamageCause.FALL
                && (!plugin.settings().fallDamage || plugin.events().cancelsFallDamage())) {
            event.setCancelled(true);
        }
    }

    /** Players in build mode are spectators of the fight, not participants. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBuilderAttack(EntityDamageByEntityEvent event) {
        Player attacker = attackerOf(event.getDamager());
        if (attacker != null && (plugin.game().isWaitingForJump(attacker) || plugin.buildMode().isBuilder(attacker))) {
            event.setCancelled(true);
        }
    }

    /** No player-versus-player damage in or into the protected waiting area, whatever the kit state. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAreaPvp(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player attacker = attackerOf(event.getDamager());
        Arena arena = plugin.arenas().current();
        if (attacker == null || arena == null) {
            return;
        }
        if (arena.isInWaitingArea(event.getEntity().getLocation()) || arena.isInWaitingArea(attacker.getLocation())) {
            event.setCancelled(true);
        }
    }

    /** Records the hit only once every other plugin has had its say, so cancelled hits never count. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player attacker = attackerOf(event.getDamager());
        if (attacker == null) {
            return;
        }
        plugin.tracker().unprotect(attacker.getUniqueId());
        plugin.tracker().recordDamage(event.getEntity().getUniqueId(), attacker.getUniqueId(), event.getFinalDamage());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        final Player victim = event.getEntity();
        event.getDrops().clear();
        event.setDroppedExp(0);

        if (!plugin.buildMode().isBuilder(victim)) {
            plugin.combat().handleDeath(victim);
            // Previous life is over: no waiting flag, no protection, no kit items carried over.
            plugin.game().onDeath(victim);
        }
        Bukkit.getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                if (victim.isOnline() && victim.isDead()) {
                    victim.spigot().respawn();
                }
            }
        }, 2L);
    }

    /**
     * The one and only place that decides where a dead player reappears: the
     * configured main spawn. HIGHEST so that plugins that only set a default
     * respawn point at lower priorities cannot win. GameService never teleports
     * after this, so nothing can move the player to the waiting platform.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        final Player player = event.getPlayer();
        Location spawn = plugin.arenas().respawnLocation();
        if (spawn != null) {
            event.setRespawnLocation(spawn);
        }
        plugin.game().beginRespawn(player);
        Bukkit.getScheduler().runTask(plugin, new Runnable() {
            @Override
            public void run() {
                plugin.game().finishRespawn(player);
            }
        });
    }

    /** Falling below the arena's void line is fatal; build-mode players are simply sent back to spawn. */
    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (to.getBlockY() == event.getFrom().getBlockY()) {
            return;
        }
        Arena arena = plugin.arenas().current();
        if (arena == null || !to.getWorld().equals(arena.world())) return;
        Player player = event.getPlayer();
        if (plugin.game().isWaitingForJump(player)) {
            if (arena.hasJumpStart() && event.getFrom().getY() >= arena.releaseY()
                    && to.getY() < arena.releaseY()) {
                plugin.game().launch(player);
            }
            // Never apply the arena void-kill rule while the player is staged
            // on the launch platform. Once released, normal void handling resumes.
            // Only if the heights are misconfigured (release at or below the void
            // line) can a waiting player get this far down; bring them back.
            if (plugin.game().isWaitingForJump(player) && to.getY() < arena.voidY() && !player.isDead()) {
                plugin.game().rescueWaiting(player);
            }
            return;
        }
        if (to.getY() >= arena.voidY()) return;
        if (player.isDead()) {
            return;
        }
        if (plugin.buildMode().isBuilder(player)) {
            Location spawn = arena.randomSpawn();
            if (spawn != null) {
                player.teleport(spawn);
            }
            return;
        }
        player.setHealth(0.0);
    }

    private static Player attackerOf(Entity damager) {
        if (damager instanceof Player) {
            return (Player) damager;
        }
        if (damager instanceof Projectile && ((Projectile) damager).getShooter() instanceof Player) {
            return (Player) ((Projectile) damager).getShooter();
        }
        return null;
    }
}
