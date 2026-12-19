package james.cyflixel.buildffa.arena;

import james.cyflixel.buildffa.BuildFFAPlugin;
import org.bukkit.Bukkit;
import org.bukkit.WorldCreator;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Imports maps from {@code plugins/BuildFFA/maps}. An entry is either a world
 * folder or a .zip file; the zip may hold the world at its root or inside one folder.
 * Copying happens off the main thread so the server never lags.
 */
public final class MapImporter {

    private final BuildFFAPlugin plugin;

    public MapImporter(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public File folder() {
        File maps = new File(plugin.getDataFolder(), "maps");
        maps.mkdirs();
        return maps;
    }

    /** Zip files and world folders that can be imported. */
    public List<File> available() {
        List<File> out = new ArrayList<>();
        File[] files = folder().listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory() ? findRoot(file, 2) != null : file.getName().toLowerCase(Locale.ROOT).endsWith(".zip")) {
                    out.add(file);
                }
            }
        }
        Collections.sort(out);
        return out;
    }

    public File find(String name) {
        for (File file : available()) {
            if (file.getName().equalsIgnoreCase(name)) {
                return file;
            }
        }
        return null;
    }

    /** A safe arena id derived from a file name, for example {@code Summer Map.zip} becomes {@code summer-map}. */
    public static String idFor(File file) {
        String name = file.getName();
        if (name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            name = name.substring(0, name.length() - 4);
        }
        name = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "-").replaceAll("^-+|-+$", "");
        if (name.isEmpty()) {
            name = "map";
        }
        return name.length() > 24 ? name.substring(0, 24) : name;
    }

    /**
     * @param done   called on the main thread with the new arena, or {@code null} on failure
     * @param failed called on the main thread with the reason
     */
    public void importMap(final File source, final String id, final Consumer<Arena> done, final Consumer<String> failed) {
        final File target = new File(Bukkit.getWorldContainer(), id);
        if (target.exists()) {
            failed.accept("a world folder named " + id + " already exists");
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String error = null;
            try {
                copyWorld(source, target, id);
            } catch (Exception e) {
                error = e.getMessage() == null ? e.toString() : e.getMessage();
                deleteTree(target);
            }
            final String reason = error;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (reason != null) {
                    failed.accept(reason);
                    return;
                }
                Bukkit.createWorld(new WorldCreator(id));
                Arena arena = plugin.arenas().create(id, id);
                if (arena == null) {
                    failed.accept("a map called " + id + " already exists");
                } else {
                    done.accept(arena);
                }
            });
        });
    }

    private void copyWorld(File source, File target, String id) throws IOException {
        File root;
        File temp = null;
        if (source.isDirectory()) {
            root = findRoot(source, 2);
        } else {
            temp = new File(Bukkit.getWorldContainer(), ".ffa-import-" + id);
            deleteTree(temp);
            unzip(source, temp);
            root = findRoot(temp, 3);
        }
        if (root == null) {
            if (temp != null) {
                deleteTree(temp);
            }
            throw new IOException("no level.dat found, this is not a world");
        }
        try {
            copyTree(root.toPath(), target.toPath());
        } finally {
            if (temp != null) {
                deleteTree(temp);
            }
        }
        new File(target, "uid.dat").delete();
        new File(target, "session.lock").delete();
    }

    private static File findRoot(File dir, int depth) {
        if (new File(dir, "level.dat").isFile()) {
            return dir;
        }
        if (depth <= 0) {
            return null;
        }
        File[] children = dir.listFiles();
        if (children != null) {
            for (File child : children) {
                if (child.isDirectory()) {
                    File found = findRoot(child, depth - 1);
                    if (found != null) {
                        return found;
                    }
                }
            }
        }
        return null;
    }

    private static void unzip(File zip, File into) throws IOException {
        String base = into.getCanonicalPath() + File.separator;
        into.mkdirs();
        try (ZipFile file = new ZipFile(zip)) {
            Enumeration<? extends ZipEntry> entries = file.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                File out = new File(into, entry.getName());
                if (!out.getCanonicalPath().startsWith(base)) {
                    throw new IOException("unsafe path in zip: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    out.mkdirs();
                    continue;
                }
                out.getParentFile().mkdirs();
                try (InputStream in = file.getInputStream(entry)) {
                    Files.copy(in, out.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static void copyTree(final Path from, final Path to) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(to.resolve(from.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, to.resolve(from.relativize(file).toString()), StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void deleteTree(File file) {
        if (!file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteTree(child);
            }
        }
        file.delete();
    }
}
