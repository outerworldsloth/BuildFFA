package james.cyflixel.buildffa.build;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.config.Settings;
import james.cyflixel.buildffa.util.ItemParser;
import org.bukkit.Bukkit;
import org.bukkit.Effect;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks blocks placed by regular players and removes them after the configured
 * decay time. Shortly before removal a block can switch to a warning material
 * (red clay by default) so players see it is about to vanish.
 *
 * <p>A single repeating task scans the pending blocks, which is cheaper and
 * simpler than scheduling one task per block. Everything runs on the main
 * thread.
 */
public final class BlockTracker {

    private static final long TICK_PERIOD = 5L;

    private final BuildFFAPlugin plugin;
    private final Map<BlockKey, Long> pendingWarning = new HashMap<>();
    private final Map<BlockKey, Long> pendingRemoval = new HashMap<>();
    private BukkitTask task;

    private Material warningMaterial;
    private int warningData;
    private int decayMillis;
    private int warningPercent;

    public BlockTracker(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        reloadSettings();
        task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                tick();
            }
        }, TICK_PERIOD, TICK_PERIOD);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public void reloadSettings() {
        Settings s = plugin.settings();
        decayMillis = s.decaySeconds * 1000;
        warningPercent = s.decayWarningPercent;
        warningMaterial = ItemParser.material(s.decayWarningBlock);
        warningData = ItemParser.data(s.decayWarningBlock);
        if (warningMaterial == null && warningPercent < 100) {
            plugin.getLogger().warning("build.decay.warning-block '" + s.decayWarningBlock
                    + "' is not a material; the warning stage is disabled");
        }
    }

    /** Starts (or restarts) the decay timer for a block that has just been placed. */
    public void track(Block block) {
        BlockKey key = BlockKey.of(block);
        long now = System.currentTimeMillis();
        pendingWarning.remove(key);
        pendingRemoval.put(key, now + decayMillis);
        if (warningMaterial != null && warningPercent > 0 && warningPercent < 100) {
            pendingWarning.put(key, now + (long) decayMillis * warningPercent / 100L);
        }
    }

    public boolean isTracked(Block block) {
        return pendingRemoval.containsKey(BlockKey.of(block));
    }

    public void untrack(Block block) {
        BlockKey key = BlockKey.of(block);
        pendingWarning.remove(key);
        pendingRemoval.remove(key);
    }

    public int size() {
        return pendingRemoval.size();
    }

    /** Removes every tracked block immediately, without effects. */
    public void clearAll() {
        for (BlockKey key : pendingRemoval.keySet()) {
            Block block = key.resolve();
            if (block != null && block.getType() != Material.AIR) {
                block.setType(Material.AIR);
            }
        }
        pendingRemoval.clear();
        pendingWarning.clear();
    }

    @SuppressWarnings("deprecation")
    private void tick() {
        long now = System.currentTimeMillis();

        Iterator<Map.Entry<BlockKey, Long>> warnings = pendingWarning.entrySet().iterator();
        while (warnings.hasNext()) {
            Map.Entry<BlockKey, Long> entry = warnings.next();
            if (entry.getValue() > now) {
                continue;
            }
            warnings.remove();
            Block block = entry.getKey().resolve();
            if (block != null && block.getType() != Material.AIR && warningMaterial != null) {
                block.setTypeIdAndData(warningMaterial.getId(), (byte) warningData, false);
            }
        }

        Iterator<Map.Entry<BlockKey, Long>> removals = pendingRemoval.entrySet().iterator();
        while (removals.hasNext()) {
            Map.Entry<BlockKey, Long> entry = removals.next();
            if (entry.getValue() > now) {
                continue;
            }
            removals.remove();
            Block block = entry.getKey().resolve();
            if (block != null && block.getType() != Material.AIR) {
                block.getWorld().playEffect(block.getLocation(), Effect.STEP_SOUND, block.getTypeId());
                block.setType(Material.AIR);
            }
        }
    }

    /** Immutable world and coordinate key. */
    static final class BlockKey {
        private final UUID world;
        private final int x;
        private final int y;
        private final int z;

        private BlockKey(UUID world, int x, int y, int z) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        static BlockKey of(Block block) {
            return new BlockKey(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
        }

        Block resolve() {
            World w = Bukkit.getWorld(world);
            return w == null ? null : w.getBlockAt(x, y, z);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof BlockKey)) {
                return false;
            }
            BlockKey other = (BlockKey) o;
            return x == other.x && y == other.y && z == other.z && world.equals(other.world);
        }

        @Override
        public int hashCode() {
            int result = world.hashCode();
            result = 31 * result + x;
            result = 31 * result + y;
            result = 31 * result + z;
            return result;
        }
    }
}
