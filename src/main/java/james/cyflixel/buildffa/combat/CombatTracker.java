package james.cyflixel.buildffa.combat;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.config.Settings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Remembers who hurt whom so a death can be credited to a killer and any
 * assisting players, and holds the spawn-protection timers.
 */
public final class CombatTracker {

    private final BuildFFAPlugin plugin;
    private final Map<UUID, Map<UUID, Hit>> hitsByVictim = new HashMap<>();
    private final Map<UUID, Long> protectedUntil = new HashMap<>();

    public CombatTracker(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void recordDamage(UUID victim, UUID attacker, double damage) {
        if (victim.equals(attacker)) {
            return;
        }
        Map<UUID, Hit> hits = hitsByVictim.get(victim);
        if (hits == null) {
            hits = new HashMap<>();
            hitsByVictim.put(victim, hits);
        }
        Hit hit = hits.get(attacker);
        if (hit == null) {
            hit = new Hit();
            hits.put(attacker, hit);
        }
        hit.damage += damage;
        hit.lastAt = System.currentTimeMillis();
    }

    /** Works out the killer and assisting players for a victim that has just died. */
    public Resolution resolve(UUID victim) {
        Settings settings = plugin.settings();
        Map<UUID, Hit> hits = hitsByVictim.get(victim);
        if (hits == null) {
            return new Resolution(null, new ArrayList<UUID>());
        }
        long now = System.currentTimeMillis();
        long tagWindow = settings.lastDamagerSeconds * 1000L;
        long assistWindow = settings.assistWindowSeconds * 1000L;

        UUID killer = null;
        long newest = 0;
        for (Map.Entry<UUID, Hit> e : hits.entrySet()) {
            long age = now - e.getValue().lastAt;
            if (age <= tagWindow && e.getValue().lastAt > newest) {
                newest = e.getValue().lastAt;
                killer = e.getKey();
            }
        }

        List<UUID> assisters = new ArrayList<>();
        for (Map.Entry<UUID, Hit> e : hits.entrySet()) {
            Hit hit = e.getValue();
            if (!e.getKey().equals(killer) && now - hit.lastAt <= assistWindow
                    && hit.damage >= settings.assistMinDamage) {
                assisters.add(e.getKey());
            }
        }
        return new Resolution(killer, assisters);
    }

    public void clear(UUID victim) {
        hitsByVictim.remove(victim);
    }

    /** Drops everything known about a player who left the server. */
    public void forget(UUID player) {
        hitsByVictim.remove(player);
        protectedUntil.remove(player);
        for (Map<UUID, Hit> hits : hitsByVictim.values()) {
            hits.remove(player);
        }
    }

    // ---- spawn protection -----------------------------------------------

    public void protect(UUID player, int seconds) {
        if (seconds > 0) {
            protectedUntil.put(player, System.currentTimeMillis() + seconds * 1000L);
        }
    }

    public boolean isProtected(UUID player) {
        Long until = protectedUntil.get(player);
        if (until == null) {
            return false;
        }
        if (until <= System.currentTimeMillis()) {
            protectedUntil.remove(player);
            return false;
        }
        return true;
    }

    public void unprotect(UUID player) {
        protectedUntil.remove(player);
    }

    private static final class Hit {
        private double damage;
        private long lastAt;
    }

    /** Who gets the kill and who gets assist credit. */
    public static final class Resolution {
        private final UUID killer;
        private final List<UUID> assisters;

        Resolution(UUID killer, List<UUID> assisters) {
            this.killer = killer;
            this.assisters = assisters;
        }

        /** The killer, or {@code null} for environmental deaths. */
        public UUID killer() {
            return killer;
        }

        public List<UUID> assisters() {
            return assisters;
        }
    }
}
