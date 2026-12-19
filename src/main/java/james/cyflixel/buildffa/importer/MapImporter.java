package james.cyflixel.buildffa.importer;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Safe map-folder/ZIP importer. Disk copying is asynchronous; Bukkit world loading stays on the main thread. */
public final class MapImporter {

    private static final long MAX_UNZIPPED_BYTES = 2L * 1024L * 1024L * 1024L;
    private final BuildFFAPlugin plugin;
    private final Set<String> importing = Collections.synchronizedSet(new HashSet<String>());

    public MapImporter(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public List<File> availableSources() {
        File maps = mapsFolder();
        File[] files = maps.listFiles();
        List<File> result = new ArrayList<>();
        if (files == null) return result;
        for (File file : files) {
            if (file.isDirectory() && new File(file, "level.dat").isFile()) result.add(file);
            else if (file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".zip")) result.add(file);
        }
        result.sort(Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public void importAsync(final Player player, final File source, final Consumer<Arena> success,
                            final Consumer<String> failure) {
        final File maps = mapsFolder();
        final String id;
        final String displayName;
        try {
            File canonical = source.getCanonicalFile();
            if (!maps.getCanonicalFile().equals(canonical.getParentFile())) {
                failure.accept("Choose a direct folder or ZIP file inside plugins/BuildFFA/maps.");
                return;
            }
            boolean folder = source.isDirectory() && new File(source, "level.dat").isFile();
            boolean zip = source.isFile() && source.getName().toLowerCase(Locale.ROOT).endsWith(".zip");
            if (!folder && !zip) {
                failure.accept("That is not a valid world folder or ZIP archive.");
                return;
            }
            String base = source.getName();
            if (base.toLowerCase(Locale.ROOT).endsWith(".zip")) base = base.substring(0, base.length() - 4);
            id = uniqueId(base);
            displayName = prettify(base);
            if (id.isEmpty()) {
                failure.accept("The map name must contain at least one letter or number.");
                return;
            }
            File templateFolder = new File(Bukkit.getWorldContainer(), templateWorldName(id));
            if (templateFolder.exists()) {
                failure.accept("A template folder for " + id + " already exists. Rename or remove that old template first.");
                return;
            }
            if (!importing.add(id)) {
                failure.accept("That map is already being imported.");
                return;
            }
        } catch (IOException ex) {
            failure.accept("Could not read that map source: " + ex.getMessage());
            return;
        }

        final String templateName = templateWorldName(id);
        final File target = new File(Bukkit.getWorldContainer(), templateName);
        final String destinationWorld = plugin.arenas().current() == null
                ? player.getWorld().getName() : plugin.arenas().current().worldName();
        player.sendMessage("§7Importing §f" + source.getName() + "§7 as a map template. Players will stay in §f" + destinationWorld + "§7.");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, new Runnable() {
            @Override
            public void run() {
                Path tempPath = new File(plugin.getDataFolder(), "map-import-tmp-" + id).toPath();
                String error = null;
                try {
                    copyWorldSource(source, target.toPath(), tempPath);
                } catch (Exception ex) {
                    error = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                    deleteTree(target.toPath());
                    deleteTree(tempPath);
                }
                final String resultError = error;
                Bukkit.getScheduler().runTask(plugin, new Runnable() {
                    @Override
                    public void run() {
                        if (resultError != null) {
                            importing.remove(id);
                            failure.accept("Map import failed: " + resultError);
                            return;
                        }
                        try {
                            World template = Bukkit.createWorld(new WorldCreator(templateName));
                            if (template == null) throw new IllegalStateException("The server could not load the map template.");
                            Arena arena = plugin.arenas().create(id, destinationWorld);
                            if (arena == null) throw new IllegalStateException("An arena with that ID already exists.");
                            arena.setTemplateWorldName(templateName);
                            arena.setDisplayName(displayName);
                            plugin.arenas().save();
                            importing.remove(id);
                            success.accept(arena);
                        } catch (Exception ex) {
                            importing.remove(id);
                            failure.accept("The template was copied but could not be registered: " + ex.getMessage());
                        }
                    }
                });
            }
        });
    }

    private File mapsFolder() {
        File maps = new File(plugin.getDataFolder(), "maps");
        if (!maps.exists()) maps.mkdirs();
        return maps;
    }

    private String uniqueId(String raw) {
        String base = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "-")
                .replaceAll("^[^a-z0-9]+|[^a-z0-9]+$", "");
        if (base.length() > 24) base = base.substring(0, 24);
        if (base.isEmpty()) return "";
        String candidate = base;
        int suffix = 2;
        while (plugin.arenas().get(candidate) != null || new File(Bukkit.getWorldContainer(), templateWorldName(candidate)).exists()) {
            String tail = "-" + suffix++;
            candidate = base.substring(0, Math.min(base.length(), 24 - tail.length())) + tail;
        }
        return candidate;
    }

    private static String templateWorldName(String id) {
        return "buildffa-template-" + id;
    }

    private static String prettify(String raw) {
        String text = raw.replace('_', ' ').replace('-', ' ').trim();
        if (text.isEmpty()) return raw;
        String[] words = text.split("\\s+");
        StringBuilder out = new StringBuilder();
        for (String word : words) {
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0)));
            if (word.length() > 1) out.append(word.substring(1));
        }
        return out.toString();
    }

    private static void copyWorldSource(File source, Path target, Path temp) throws IOException {
        if (source.isDirectory()) {
            copyTree(source.toPath(), target);
        } else {
            deleteTree(temp);
            Files.createDirectories(temp);
            long[] total = {0L};
            try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(source.toPath()))) {
                ZipEntry entry;
                byte[] buffer = new byte[8192];
                while ((entry = zip.getNextEntry()) != null) {
                    String entryName = entry.getName();
                    if (entryName.indexOf('\\') >= 0) {
                        throw new IOException("ZIP contains an unsafe path.");
                    }
                    Path output = temp.resolve(entryName).normalize();
                    if (!output.startsWith(temp.normalize())) {
                        throw new IOException("ZIP contains an unsafe path.");
                    }
                    if (entry.isDirectory()) {
                        Files.createDirectories(output);
                    } else {
                        Files.createDirectories(output.getParent());
                        try (OutputStream out = Files.newOutputStream(output)) {
                            int read;
                            while ((read = zip.read(buffer)) != -1) {
                                total[0] += read;
                                if (total[0] > MAX_UNZIPPED_BYTES) {
                                    throw new IOException("ZIP expands beyond the 2 GB safety limit.");
                                }
                                out.write(buffer, 0, read);
                            }
                        }
                    }
                    zip.closeEntry();
                }
            }

            final List<Path> candidates = new ArrayList<>();
            Files.walkFileTree(temp, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if ("level.dat".equalsIgnoreCase(file.getFileName().toString())) {
                        candidates.add(file.getParent());
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
            if (candidates.isEmpty()) {
                throw new IOException("ZIP does not contain a Minecraft level.dat file.");
            }
            candidates.sort(Comparator.comparingInt(Path::getNameCount));
            copyTree(candidates.get(0), target);
            deleteTree(temp);
        }

        // Each template needs its own world UUID and must not retain a stale lock
        // from the map creator's machine/server.
        Files.deleteIfExists(target.resolve("uid.dat"));
        Files.deleteIfExists(target.resolve("session.lock"));
    }

    private static void copyTree(Path source, Path target) throws IOException {
        if (Files.exists(target)) throw new IOException("The destination world folder already exists.");
        Files.walkFileTree(source, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(target.resolve(source.relativize(dir)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, target.resolve(source.relativize(file)));
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void deleteTree(Path path) {
        if (!Files.exists(path)) return;
        try {
            Files.walkFileTree(path, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.deleteIfExists(file);
                    return FileVisitResult.CONTINUE;
                }
                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException error) throws IOException {
                    Files.deleteIfExists(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ignored) {
            // Best-effort cleanup after a failed import.
        }
    }
}
