package james.cyflixel.buildffa.scoreboard;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.util.ActionBar;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player sidebar driven by {@code scoreboard.yml}. Each line is backed by a
 * team so its text can change without flicker; only changed lines are resent.
 */
public final class ScoreboardService {

    private static final int MAX_LINES = 15;

    private final BuildFFAPlugin plugin;
    private final Map<UUID, Sidebar> sidebars = new HashMap<>();
    private BukkitTask task;

    private boolean enabled;
    private int updateTicks;
    private int frameTicks;
    private List<String> titleFrames = new ArrayList<>();
    private List<String> lines = new ArrayList<>();
    private long tick;
    private boolean actionBarEnabled;
    private String actionBarText = "";

    public ScoreboardService(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "scoreboard.yml"));
        enabled = yaml.getBoolean("enabled", true);
        updateTicks = Math.max(2, yaml.getInt("update-ticks", 10));
        frameTicks = Math.max(1, yaml.getInt("title-frame-ticks", 10));
        titleFrames = yaml.getStringList("title-frames");
        if (titleFrames.isEmpty()) {
            titleFrames = new ArrayList<>();
            titleFrames.add("&6&lBUILD FFA");
        }
        actionBarEnabled = yaml.getBoolean("actionbar.enabled", false);
        actionBarText = yaml.getString("actionbar.text", "");
        lines = new ArrayList<>(yaml.getStringList("lines"));
        if (lines.size() > MAX_LINES) {
            plugin.getLogger().warning("scoreboard.yml has more than " + MAX_LINES + " lines, extra lines are ignored");
            lines = new ArrayList<>(lines.subList(0, MAX_LINES));
        }
        if (!enabled) {
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            show(player);
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                update();
            }
        }, updateTicks, updateTicks);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (UUID id : new ArrayList<>(sidebars.keySet())) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                hide(player);
            }
        }
        sidebars.clear();
    }

    public void show(Player player) {
        if (!enabled) {
            return;
        }
        Sidebar sidebar = new Sidebar(lines.size());
        sidebars.put(player.getUniqueId(), sidebar);
        player.setScoreboard(sidebar.board);
        render(player, sidebar);
    }

    public void hide(Player player) {
        if (sidebars.remove(player.getUniqueId()) != null) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    private void update() {
        tick += updateTicks;
        for (Map.Entry<UUID, Sidebar> entry : sidebars.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) {
                render(player, entry.getValue());
                if (actionBarEnabled && !actionBarText.isEmpty()) {
                    ActionBar.send(player, Text.color(plugin.placeholders().apply(player, actionBarText)));
                }
            }
        }
    }

    private void render(Player player, Sidebar sidebar) {
        int frame = (int) ((tick / frameTicks) % titleFrames.size());
        String title = Text.color(plugin.placeholders().apply(player, titleFrames.get(frame)));
        sidebar.setTitle(Text.truncate(title, 32));

        for (int i = 0; i < lines.size(); i++) {
            String text = Text.color(plugin.placeholders().apply(player, lines.get(i)));
            sidebar.setLine(i, SidebarText.split(text));
        }
    }

    private static final class Sidebar {
        private final Scoreboard board;
        private final Objective objective;
        private final Team[] teams;
        private final String[] current;
        private String title = "";

        private Sidebar(int lineCount) {
            board = Bukkit.getScoreboardManager().getNewScoreboard();
            objective = board.registerNewObjective("buildffa", "dummy");
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            teams = new Team[lineCount];
            current = new String[lineCount];
            for (int i = 0; i < lineCount; i++) {
                // A unique, invisible entry per line; colour codes keep the entries distinct.
                String entry = "\u00A7" + Integer.toHexString(i) + "\u00A7r";
                teams[i] = board.registerNewTeam("line" + i);
                teams[i].addEntry(entry);
                objective.getScore(entry).setScore(lineCount - i);
            }
        }

        private void setTitle(String value) {
            if (!value.equals(title)) {
                title = value;
                objective.setDisplayName(value);
            }
        }

        private void setLine(int index, String[] parts) {
            String key = parts[0] + '\u0000' + parts[1];
            if (key.equals(current[index])) {
                return;
            }
            current[index] = key;
            teams[index].setPrefix(parts[0]);
            teams[index].setSuffix(parts[1]);
        }
    }
}
