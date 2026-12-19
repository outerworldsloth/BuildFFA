package james.cyflixel.buildffa.cosmetic;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.shop.PurchaseResult;
import james.cyflixel.buildffa.util.ItemParser;
import org.bukkit.Bukkit;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Cosmetic catalogue, ownership rules and the effect playback itself. */
public final class CosmeticManager {

    private static final long TRAIL_PERIOD = 4L;

    private final BuildFFAPlugin plugin;
    private final Map<String, Cosmetic> cosmetics = new LinkedHashMap<>();
    private final Map<UUID, Location> lastTrailPosition = new HashMap<>();
    private BukkitTask trailTask;

    public CosmeticManager(BuildFFAPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        cosmetics.clear();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "cosmetics.yml"));
        ConfigurationSection root = yaml.getConfigurationSection("cosmetics");
        if (root != null) {
            for (String key : root.getKeys(false)) {
                ConfigurationSection s = root.getConfigurationSection(key);
                if (s == null) {
                    continue;
                }
                CosmeticType type = CosmeticType.parse(s.getString("type"));
                if (type == null) {
                    plugin.getLogger().warning("Cosmetic " + key + " has an invalid type, expected KILL_EFFECT or TRAIL");
                    continue;
                }
                Effect effect = null;
                String effectName = s.getString("effect");
                if (effectName != null) {
                    try {
                        effect = Effect.valueOf(effectName.toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("Cosmetic " + key + ": unknown effect '" + effectName + "'");
                    }
                }
                String permission = s.getString("permission");
                String id = key.toLowerCase(Locale.ROOT);
                cosmetics.put(id, new Cosmetic(id, type, s.getString("display", key),
                        ItemParser.parse(s.getConfigurationSection("icon"), plugin.getLogger()),
                        Math.max(0, s.getInt("price", 0)),
                        permission == null || permission.isEmpty() ? null : permission,
                        effect, Math.max(1, s.getInt("count", 8)), s.getDouble("spread", 1.0),
                        s.getBoolean("lightning", false)));
            }
        }
        plugin.getLogger().info("Loaded " + cosmetics.size() + " cosmetic(s)");
    }

    public void startTrails() {
        stopTrails();
        trailTask = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                tickTrails();
            }
        }, TRAIL_PERIOD, TRAIL_PERIOD);
    }

    public void stopTrails() {
        if (trailTask != null) {
            trailTask.cancel();
            trailTask = null;
        }
        lastTrailPosition.clear();
    }

    public void forget(UUID uuid) {
        lastTrailPosition.remove(uuid);
    }

    public Cosmetic get(String id) {
        return id == null ? null : cosmetics.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<Cosmetic> all() {
        return cosmetics.values();
    }

    public Collection<String> ids() {
        return cosmetics.keySet();
    }

    public boolean isUnlocked(Player player, PlayerProfile profile, Cosmetic cosmetic) {
        if (profile.ownsCosmetic(cosmetic.id())) {
            return true;
        }
        if (cosmetic.permission() != null && player.hasPermission(cosmetic.permission())) {
            return true;
        }
        return cosmetic.price() <= 0 && cosmetic.permission() == null;
    }

    public PurchaseResult buy(Player player, PlayerProfile profile, Cosmetic cosmetic) {
        if (isUnlocked(player, profile, cosmetic)) {
            return PurchaseResult.ALREADY_OWNED;
        }
        if (cosmetic.price() <= 0) {
            return PurchaseResult.NOT_PURCHASABLE;
        }
        if (!profile.takeCoins(cosmetic.price())) {
            return PurchaseResult.NOT_ENOUGH_COINS;
        }
        profile.unlockCosmetic(cosmetic.id());
        return PurchaseResult.SUCCESS;
    }

    /** Plays the killer's equipped kill effect at the victim's position. */
    public void playKillEffect(Player killer, Location at) {
        PlayerProfile profile = plugin.profiles().get(killer.getUniqueId());
        if (profile == null) {
            return;
        }
        Cosmetic cosmetic = get(profile.equipped(CosmeticType.KILL_EFFECT));
        if (cosmetic == null || !isUnlocked(killer, profile, cosmetic)) {
            return;
        }
        World world = at.getWorld();
        if (cosmetic.lightning()) {
            world.strikeLightningEffect(at);
        }
        burst(cosmetic, at.clone().add(0, 1, 0));
    }

    private void tickTrails() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerProfile profile = plugin.profiles().get(player.getUniqueId());
            if (profile == null) {
                continue;
            }
            Cosmetic cosmetic = get(profile.equipped(CosmeticType.TRAIL));
            if (cosmetic == null || cosmetic.effect() == null || !isUnlocked(player, profile, cosmetic)) {
                continue;
            }
            Location now = player.getLocation();
            Location before = lastTrailPosition.put(player.getUniqueId(), now);
            if (before == null || !before.getWorld().equals(now.getWorld()) || before.distanceSquared(now) < 0.01) {
                continue;
            }
            // Clone: `now` is also the stored "last position" and must not be shifted.
            burst(cosmetic, now.clone().add(0, 0.1, 0));
        }
    }

    private void burst(Cosmetic cosmetic, Location center) {
        if (cosmetic.effect() == null) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        World world = center.getWorld();
        for (int i = 0; i < cosmetic.count(); i++) {
            Location point = center.clone().add(
                    (random.nextDouble() - 0.5) * cosmetic.spread(),
                    random.nextDouble() * cosmetic.spread(),
                    (random.nextDouble() - 0.5) * cosmetic.spread());
            world.playEffect(point, cosmetic.effect(), 0);
        }
    }

    /** Cosmetics of one type, in file order. */
    public List<Cosmetic> ofType(CosmeticType type) {
        List<Cosmetic> out = new ArrayList<>();
        for (Cosmetic cosmetic : cosmetics.values()) {
            if (cosmetic.type() == type) {
                out.add(cosmetic);
            }
        }
        return out;
    }
}
