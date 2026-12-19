package james.cyflixel.buildffa.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable snapshot of {@code config.yml}. A new instance is created on every
 * reload, so readers never observe a half-applied configuration. The fields are
 * public and final on purpose: this is a plain value object.
 */
public final class Settings {

    // storage / leaderboards
    public final int autosaveSeconds;
    public final int leaderboardRefreshSeconds;
    public final int leaderboardSize;

    // join behaviour
    public final boolean joinTeleport;
    public final boolean silentJoinQuit;

    // block decay
    public final int decaySeconds;
    public final int decayWarningPercent;
    public final String decayWarningBlock;
    public final boolean infiniteBlocks;
    public final int spawnBuildRadius;
    public final boolean breakPlacedBlocks;

    // build mode
    public final String buildModeGamemode;
    public final boolean buildModeInvulnerable;

    // combat
    public final int spawnProtectionSeconds;
    public final int lastDamagerSeconds;
    public final int assistWindowSeconds;
    public final double assistMinDamage;
    public final boolean fallDamage;

    // rewards
    public final int killCoins;
    public final int assistCoins;
    public final int streakBonusEvery;
    public final int streakBonusCoins;
    public final List<Integer> streakMilestones;
    public final int shutdownMinStreak;
    public final boolean healOnKill;

    // map rotation
    public final boolean rotationEnabled;
    public final int rotationIntervalSeconds;
    public final RotationMode rotationMode;
    public final int voteSeconds;

    // random events
    public final boolean eventsEnabled;
    public final int eventIntervalSeconds;
    public final int eventMinPlayers;

    // sounds
    public final String soundKill;
    public final String soundDeath;
    public final String soundSuccess;
    public final String soundError;
    public final String soundClick;

    public Settings(FileConfiguration c) {
        autosaveSeconds = c.getInt("storage.autosave-seconds", 120);
        leaderboardRefreshSeconds = c.getInt("leaderboard.refresh-seconds", 60);
        leaderboardSize = Math.max(1, Math.min(50, c.getInt("leaderboard.size", 10)));

        joinTeleport = c.getBoolean("join.teleport-to-arena", true);
        silentJoinQuit = c.getBoolean("join.silent-join-quit", true);

        decaySeconds = Math.max(1, c.getInt("build.decay.seconds", 8));
        decayWarningPercent = Math.max(0, Math.min(100, c.getInt("build.decay.warning-percent", 60)));
        decayWarningBlock = c.getString("build.decay.warning-block", "STAINED_CLAY:14");
        infiniteBlocks = c.getBoolean("build.infinite-blocks", true);
        spawnBuildRadius = Math.max(0, c.getInt("build.spawn-radius", 5));
        breakPlacedBlocks = c.getBoolean("build.break-placed-blocks", true);

        buildModeGamemode = c.getString("build-mode.gamemode", "CREATIVE");
        buildModeInvulnerable = c.getBoolean("build-mode.invulnerable", true);

        spawnProtectionSeconds = Math.max(0, c.getInt("combat.spawn-protection-seconds", 5));
        lastDamagerSeconds = Math.max(1, c.getInt("combat.last-damager-seconds", 12));
        assistWindowSeconds = Math.max(1, c.getInt("combat.assist-window-seconds", 15));
        assistMinDamage = Math.max(0.0, c.getDouble("combat.assist-min-damage", 4.0));
        fallDamage = c.getBoolean("combat.fall-damage", false);

        killCoins = Math.max(0, c.getInt("rewards.kill-coins", 10));
        assistCoins = Math.max(0, c.getInt("rewards.assist-coins", 3));
        streakBonusEvery = Math.max(0, c.getInt("rewards.streak-bonus-every", 5));
        streakBonusCoins = Math.max(0, c.getInt("rewards.streak-bonus-coins", 5));
        List<Integer> milestones = new ArrayList<>(c.getIntegerList("rewards.streak-milestones"));
        Collections.sort(milestones);
        streakMilestones = Collections.unmodifiableList(milestones);
        shutdownMinStreak = Math.max(1, c.getInt("rewards.shutdown-min-streak", 5));
        healOnKill = c.getBoolean("rewards.heal-on-kill", true);

        rotationEnabled = c.getBoolean("rotation.enabled", true);
        rotationIntervalSeconds = Math.max(30, c.getInt("rotation.interval-minutes", 10) * 60);
        rotationMode = RotationMode.parse(c.getString("rotation.mode"), RotationMode.VOTE);
        voteSeconds = Math.max(5, c.getInt("rotation.vote-seconds", 30));

        eventsEnabled = c.getBoolean("events.enabled", true);
        eventIntervalSeconds = Math.max(30, c.getInt("events.interval-minutes", 7) * 60);
        eventMinPlayers = Math.max(1, c.getInt("events.min-players", 2));

        soundKill = c.getString("sounds.kill", "ORB_PICKUP");
        soundDeath = c.getString("sounds.death", "VILLAGER_HIT");
        soundSuccess = c.getString("sounds.success", "LEVEL_UP");
        soundError = c.getString("sounds.error", "VILLAGER_NO");
        soundClick = c.getString("sounds.click", "CLICK");
    }
}
