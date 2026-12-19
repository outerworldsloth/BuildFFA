package james.cyflixel.buildffa.importer;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import james.cyflixel.buildffa.arena.SpawnPoint;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.Skull;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Copies only blocks from an imported template into the selected cuboid of the
 * existing arena world. Entities are deliberately never copied, removed or
 * re-created, so Citizens NPCs and hologram armor stands in the destination
 * world remain untouched.
 */
public final class MapPasteService {

    private static final int BLOCKS_PER_TICK = 1000;
    private static final long MAX_BLOCKS = 1200000L;

    private final BuildFFAPlugin plugin;
    private BukkitTask task;
    private boolean busy;

    public MapPasteService(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isBusy() {
        return busy;
    }

    public void stop() {
        stopTask();
        busy = false;
    }

    /**
     * Pastes the selected source cuboid at the configured destination origin.
     * The callback receives null on success, otherwise a readable error.
     */
    public void paste(final Arena arena, final Consumer<String> completion) {
        if (busy) {
            completion.accept("Another map is currently being pasted. Please wait for it to finish.");
            return;
        }
        if (arena == null || !arena.isReadyToPaste()) {
            completion.accept("Set template POS1, template POS2, and the paste location first.");
            return;
        }

        final World sourceWorld = Bukkit.getWorld(arena.templateWorldName());
        final World destinationWorld = arena.world();
        final int[] sourceBounds = arena.templateBounds();
        final SpawnPoint origin = arena.pasteOrigin();
        if (sourceWorld == null) {
            completion.accept("The imported template world is not loaded. Restart the server or re-import the template.");
            return;
        }
        if (destinationWorld == null) {
            completion.accept("The destination world is not loaded.");
            return;
        }
        if (sourceWorld.equals(destinationWorld)) {
            completion.accept("The template source and destination cannot be the same world.");
            return;
        }

        final int minX = sourceBounds[0];
        final int minY = sourceBounds[1];
        final int minZ = sourceBounds[2];
        final int maxX = sourceBounds[3];
        final int maxY = sourceBounds[4];
        final int maxZ = sourceBounds[5];
        final int width = maxX - minX + 1;
        final int height = maxY - minY + 1;
        final int depth = maxZ - minZ + 1;
        final long volume = (long) width * (long) height * (long) depth;

        final int destX = (int) Math.floor(origin.x());
        final int destY = (int) Math.floor(origin.y());
        final int destZ = (int) Math.floor(origin.z());
        if (minY < 0 || maxY > 255 || destY < 0 || destY + height - 1 > 255) {
            completion.accept("The selected map height is outside the valid 1.8 world range (Y 0-255).");
            return;
        }
        if (volume <= 0 || volume > MAX_BLOCKS) {
            completion.accept("That selection contains " + volume + " blocks. Select a smaller area (maximum " + MAX_BLOCKS + ").");
            return;
        }

        busy = true;
        final int total = (int) volume;
        final int[] cursor = {0};
        final int[] phase = {0}; // 0 = block types/data, 1 = tile-state data
        final List<Integer> tileIndexes = new ArrayList<>();
        final String arenaName = arena.displayName();
        int[] destinationBounds = new int[] { destX, destY, destZ,
                destX + width - 1, destY + height - 1, destZ + depth - 1 };
        Location safe = destinationWorld.getSpawnLocation();
        if (inside(safe, destinationBounds)) {
            // Never send players into the internal template world. Move them to
            // a temporary safe point just outside the paste cuboid, but still
            // inside their normal destination world.
            int safeX = destX + width + 4;
            int safeZ = destZ + depth + 4;
            int safeY = Math.min(250, Math.max(destY + height + 3,
                    destinationWorld.getHighestBlockYAt(safeX, safeZ) + 2));
            safe = new Location(destinationWorld, safeX + 0.5, safeY, safeZ + 0.5);
            if (inside(safe, destinationBounds)) {
                safe = new Location(destinationWorld, destX - 4.5, Math.min(250, Math.max(80, destY + height + 3)), destZ - 4.5);
            }
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getWorld().equals(destinationWorld)) {
                player.sendMessage("§eReplacing the map area for §f" + arenaName + "§e. NPCs and holograms are not touched.");
                if (inside(player.getLocation(), new int[] { destX, destY, destZ,
                        destX + width - 1, destY + height - 1, destZ + depth - 1 })) {
                    player.teleport(safe);
                }
            }
        }

        task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                try {
                    int processed = 0;
                    int limit = phase[0] == 0 ? total : tileIndexes.size();
                    while (processed < BLOCKS_PER_TICK && cursor[0] < limit) {
                        int index = phase[0] == 0 ? cursor[0] : tileIndexes.get(cursor[0]);
                        cursor[0]++;
                        int relX = index % width;
                        int relZ = (index / width) % depth;
                        int relY = index / (width * depth);
                        Block source = sourceWorld.getBlockAt(minX + relX, minY + relY, minZ + relZ);
                        Block destination = destinationWorld.getBlockAt(destX + relX, destY + relY, destZ + relZ);

                        if (phase[0] == 0) {
                            int typeId = source.getTypeId();
                            destination.setTypeIdAndData(typeId, source.getData(), false);
                            if (isTileBlock(typeId)) tileIndexes.add(index);
                        } else {
                            copyTileState(source.getState(), destination.getState());
                        }
                        processed++;
                    }

                    if (phase[0] == 0 && cursor[0] >= total) {
                        phase[0] = 1;
                        cursor[0] = 0;
                    } else if (phase[0] == 1 && cursor[0] >= tileIndexes.size()) {
                        finish(arena, destinationWorld, sourceWorld, sourceBounds,
                                destX, destY, destZ, width, height, depth, completion);
                    }
                } catch (Throwable error) {
                    plugin.getLogger().severe("Could not paste map '" + arena.id() + "': " + error.getMessage());
                    stopTask();
                    busy = false;
                    completion.accept("Map paste stopped because of an error: " + error.getMessage()
                            + ". The selected area may be partially replaced; check the server console.");
                }
            }
        }, 1L, 1L);
    }

    private void finish(Arena arena, World destinationWorld, World sourceWorld, int[] sourceBounds,
                        int destX, int destY, int destZ, int width, int height, int depth,
                        Consumer<String> completion) {
        arena.setMapBounds(destX, destY, destZ,
                destX + width - 1, destY + height - 1, destZ + depth - 1);

        // Translate the template world's spawn when it is inside the selected cuboid.
        Location templateSpawn = sourceWorld.getSpawnLocation();
        Location spawn;
        if (inside(templateSpawn, sourceBounds)) {
            spawn = new Location(destinationWorld,
                    destX + (templateSpawn.getX() - sourceBounds[0]),
                    destY + (templateSpawn.getY() - sourceBounds[1]),
                    destZ + (templateSpawn.getZ() - sourceBounds[2]),
                    templateSpawn.getYaw(), templateSpawn.getPitch());
        } else {
            int x = destX + width / 2;
            int z = destZ + depth / 2;
            int y = destinationWorld.getHighestBlockYAt(x, z) + 1;
            if (y < destY || y > destY + height - 1) y = Math.min(255, destY + 1);
            spawn = new Location(destinationWorld, x + 0.5, y, z + 0.5);
        }
        // Seed a useful first spawn only on first paste. Admin-defined spawn
        // points must remain intact through every later map rotation.
        if (arena.spawns().isEmpty()) {
            arena.addSpawn(SpawnPoint.of(spawn));
        }
        plugin.arenas().save();

        stopTask();
        busy = false;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getWorld().equals(destinationWorld)) {
                player.sendMessage("§aMap area replaced for §f" + arena.displayName()
                        + "§a. NPCs, holograms and other entities were left untouched.");
            }
        }
        completion.accept(null);
    }

    /** Tile-entity block IDs used by common 1.8 map containers and signs. */
    private static boolean isTileBlock(int typeId) {
        switch (typeId) {
            case 23:  // dispenser
            case 54:  // chest
            case 61:  // furnace
            case 62:  // burning furnace
            case 63:  // standing sign
            case 68:  // wall sign
            case 117: // brewing stand
            case 130: // ender chest
            case 138: // beacon
            case 144: // skull
            case 146: // trapped chest
            case 154: // hopper
            case 158: // dropper
                return true;
            default:
                return false;
        }
    }

    private static boolean inside(Location location, int[] bounds) {
        return location.getBlockX() >= bounds[0] && location.getBlockX() <= bounds[3]
                && location.getBlockY() >= bounds[1] && location.getBlockY() <= bounds[4]
                && location.getBlockZ() >= bounds[2] && location.getBlockZ() <= bounds[5];
    }

    private static void copyTileState(BlockState source, BlockState destination) {
        boolean changed = false;
        if (source instanceof Sign && destination instanceof Sign) {
            Sign from = (Sign) source;
            Sign to = (Sign) destination;
            for (int i = 0; i < 4; i++) to.setLine(i, from.getLine(i));
            changed = true;
        }
        if (source instanceof InventoryHolder && destination instanceof InventoryHolder) {
            Inventory from = ((InventoryHolder) source).getInventory();
            Inventory to = ((InventoryHolder) destination).getInventory();
            if (from.getSize() == to.getSize()) {
                ItemStack[] contents = from.getContents();
                ItemStack[] copy = new ItemStack[contents.length];
                for (int i = 0; i < contents.length; i++) {
                    copy[i] = contents[i] == null ? null : contents[i].clone();
                }
                to.setContents(copy);
                changed = true;
            }
        }
        if (source instanceof Skull && destination instanceof Skull) {
            Skull from = (Skull) source;
            Skull to = (Skull) destination;
            to.setSkullType(from.getSkullType());
            if (from.getOwner() != null) to.setOwner(from.getOwner());
            changed = true;
        }
        if (changed) destination.update(true, false);
    }

    private void stopTask() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }
}
