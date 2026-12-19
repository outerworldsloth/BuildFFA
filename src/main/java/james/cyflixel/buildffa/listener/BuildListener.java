package james.cyflixel.buildffa.listener;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.data.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Iterator;

/**
 * Block rules: regular players can only place temporary blocks inside the
 * playable area and may only break blocks that are themselves temporary.
 * Players in build mode bypass all of it and their blocks are permanent.
 */
public final class BuildListener implements Listener {

    private final BuildFFAPlugin plugin;

    public BuildListener(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        final Player player = event.getPlayer();
        if (plugin.game().isWaitingForJump(player)) { event.setCancelled(true); return; }
        if (plugin.buildMode().isBuilder(player)) {
            return;
        }

        Block block = event.getBlockPlaced();
        Arena arena = plugin.arenas().current();
        if (arena == null || !block.getWorld().equals(arena.world())) {
            event.setCancelled(true);
            return;
        }
        if (arena.hasMapBounds() && !arena.isInsideMapBounds(block.getLocation())) {
            event.setCancelled(true);
            return;
        }
        if (arena.isInsidePlatform(block.getLocation())) {
            event.setCancelled(true);
            return;
        }
        if (block.getY() > arena.maxBuildY()) {
            event.setCancelled(true);
            plugin.messages().send(player, "build.too-high");
            return;
        }
        if (arena.isNearSpawn(block.getLocation(), plugin.settings().spawnBuildRadius)) {
            event.setCancelled(true);
            plugin.messages().send(player, "build.near-spawn");
            return;
        }

        plugin.blocks().track(block);
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId());
        if (profile != null) {
            profile.recordBlockPlaced();
        }
        if (plugin.settings().infiniteBlocks) {
            refill(player, event.getItemInHand());
        }
    }

    /**
     * Gives back the block that was just used. Done on the next tick because
     * the server decrements the stack after the event, and the exact ordering
     * differs between server builds. The stack is capped at its maximum size.
     */
    private void refill(final Player player, ItemStack used) {
        final int slot = player.getInventory().getHeldItemSlot();
        final ItemStack template = used.clone();
        template.setAmount(1);
        Bukkit.getScheduler().runTask(plugin, new Runnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    return;
                }
                PlayerInventory inventory = player.getInventory();
                ItemStack current = inventory.getItem(slot);
                if (current == null || current.getType() == Material.AIR) {
                    inventory.setItem(slot, template);
                } else if (current.isSimilar(template)) {
                    current.setAmount(Math.min(current.getMaxStackSize(), current.getAmount() + 1));
                    inventory.setItem(slot, current);
                }
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (plugin.buildMode().isBuilder(player)) {
            return;
        }
        Block block = event.getBlock();
        Arena arena = plugin.arenas().current();
        if (arena != null && arena.isInsidePlatform(block.getLocation())) { event.setCancelled(true); return; }
        event.setCancelled(true);
        if (plugin.settings().breakPlacedBlocks && plugin.blocks().isTracked(block)) {
            // Removed by hand instead of letting the break happen, so nothing drops.
            plugin.blocks().untrack(block);
            block.setType(Material.AIR);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (!plugin.buildMode().isBuilder(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (!plugin.buildMode().isBuilder(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    /** Explosions may destroy temporary blocks but never the map itself. */
    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        Iterator<Block> it = event.blockList().iterator();
        while (it.hasNext()) {
            Block block = it.next();
            if (plugin.blocks().isTracked(block)) {
                plugin.blocks().untrack(block);
            } else {
                it.remove();
            }
        }
        event.setYield(0f);
    }
}
