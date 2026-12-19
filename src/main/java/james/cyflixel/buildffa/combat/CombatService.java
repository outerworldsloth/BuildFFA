package james.cyflixel.buildffa.combat;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.config.Settings;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.util.Sounds;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Applies the consequences of a death: stats, coins, streaks and the messages that go with them. */
public final class CombatService {

    private final BuildFFAPlugin plugin;

    public CombatService(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    /** Called once per death, before the victim respawns. */
    public void handleDeath(Player victim) {
        Settings settings = plugin.settings();
        CombatTracker tracker = plugin.tracker();
        PlayerProfile victimProfile = plugin.profiles().require(victim);

        CombatTracker.Resolution resolution = tracker.resolve(victim.getUniqueId());
        int lostStreak = victimProfile.killstreak();
        victimProfile.recordDeath();
        Sounds.play(victim, settings.soundDeath);

        Player killer = resolution.killer() == null ? null : Bukkit.getPlayer(resolution.killer());
        boolean validKiller = killer != null && killer.isOnline() && !killer.equals(victim)
                && !plugin.buildMode().isBuilder(killer);

        if (validKiller) {
            rewardKill(killer, victim, lostStreak);
            plugin.messages().send(victim, "combat.killed-by", "killer", killer.getName());
        } else {
            plugin.messages().send(victim, "combat.died");
        }

        for (UUID assistId : resolution.assisters()) {
            Player assister = Bukkit.getPlayer(assistId);
            PlayerProfile profile = assister == null ? null : plugin.profiles().get(assistId);
            if (assister != null && profile != null && !plugin.buildMode().isBuilder(assister)) {
                int coins = scale(settings.assistCoins);
                profile.recordAssist();
                profile.addCoins(coins);
                plugin.messages().send(assister, "combat.assist", "victim", victim.getName(),
                        "coins", String.valueOf(coins));
            }
        }
        tracker.clear(victim.getUniqueId());
    }

    private void rewardKill(Player killer, Player victim, int victimStreak) {
        Settings settings = plugin.settings();
        PlayerProfile profile = plugin.profiles().require(killer);
        profile.recordKill();
        // Elo-style lifetime rating: reward defeating stronger opponents.
        PlayerProfile victimProfile = plugin.profiles().require(victim);
        int delta = Math.max(8, Math.min(32, 24 + (victimProfile.rating() - profile.rating()) / 100));
        profile.adjustRating((int) Math.round(delta * plugin.events().ratingMultiplier()));
        victimProfile.adjustRating(-delta);
        int streak = profile.killstreak();

        int coins = settings.killCoins;
        if (settings.streakBonusEvery > 0 && streak % settings.streakBonusEvery == 0) {
            coins += settings.streakBonusCoins;
        }
        coins = scale(coins);
        profile.addCoins(coins);

        Sounds.play(killer, settings.soundKill);
        plugin.messages().send(killer, "combat.kill", "victim", victim.getName(),
                "coins", String.valueOf(coins), "streak", String.valueOf(streak));

        if (settings.healOnKill) {
            killer.setHealth(killer.getMaxHealth());
        }
        plugin.cosmetics().playKillEffect(killer, victim.getLocation());
        plugin.events().onKill(killer, victim);

        if (settings.streakMilestones.contains(streak)) {
            plugin.messages().broadcast("combat.streak-milestone", "player", killer.getName(),
                    "streak", String.valueOf(streak));
        }
        if (victimStreak >= settings.shutdownMinStreak) {
            plugin.messages().broadcast("combat.streak-shutdown", "player", killer.getName(),
                    "victim", victim.getName(), "streak", String.valueOf(victimStreak));
        }
    }

    /** Applies the active coin multiplier (for example during a double coins event). */
    private int scale(int coins) {
        return (int) Math.round(coins * plugin.events().coinMultiplier());
    }
}
