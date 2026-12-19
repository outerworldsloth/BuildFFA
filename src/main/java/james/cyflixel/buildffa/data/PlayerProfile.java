package james.cyflixel.buildffa.data;

import james.cyflixel.buildffa.cosmetic.CosmeticType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Mutable per-player state. Only ever touched from the main server thread; the
 * persistence layer works on {@link ProfileRow} snapshots instead.
 */
public final class PlayerProfile {

    private final UUID uuid;
    private String name;

    private int kills;
    private int deaths;
    private int assists;
    private int bestKillstreak;
    private int rating = 0;
    private int blocksPlaced;
    private long coins;

    /** Current streak. Session only, it resets on death and on quit. */
    private int killstreak;

    private String selectedKit;
    private final Set<String> ownedKits = new LinkedHashSet<>();
    private final Set<String> ownedCosmetics = new LinkedHashSet<>();
    private final Map<CosmeticType, String> equipped = new EnumMap<>(CosmeticType.class);
    private final Map<String, Map<Integer, Integer>> layouts = new HashMap<>();

    private PlayerProfile(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public static PlayerProfile create(UUID uuid, String name) {
        return new PlayerProfile(uuid, name);
    }

    public static PlayerProfile fromRow(ProfileRow row) {
        PlayerProfile p = new PlayerProfile(row.uuid, row.name);
        p.kills = row.kills;
        p.deaths = row.deaths;
        p.assists = row.assists;
        p.bestKillstreak = row.bestKillstreak;
        p.rating = row.rating;
        p.blocksPlaced = row.blocksPlaced;
        p.coins = row.coins;
        p.selectedKit = row.selectedKit == null || row.selectedKit.isEmpty() ? null : row.selectedKit;
        p.ownedKits.addAll(splitSet(row.ownedKits));
        p.ownedCosmetics.addAll(splitSet(row.ownedCosmetics));
        decodeEquipped(row.equippedCosmetics, p.equipped);
        decodeLayouts(row.layouts, p.layouts);
        return p;
    }

    public ProfileRow toRow() {
        return new ProfileRow(uuid, name, kills, deaths, assists, bestKillstreak, blocksPlaced, coins,
                selectedKit == null ? "" : selectedKit,
                String.join(",", ownedKits), String.join(",", ownedCosmetics),
                encodeEquipped(), encodeLayouts(), rating);
    }

    // ---- identity -------------------------------------------------------

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    // ---- statistics -----------------------------------------------------

    public int kills() {
        return kills;
    }

    public int deaths() {
        return deaths;
    }

    public int assists() {
        return assists;
    }

    public int bestKillstreak() {
        return bestKillstreak;
    }

    public int rating() { return rating; }

    public void adjustRating(int amount) { rating = Math.max(0, rating + amount); }

    public int killstreak() {
        return killstreak;
    }

    public int blocksPlaced() {
        return blocksPlaced;
    }

    public long coins() {
        return coins;
    }

    public double kdr() {
        return deaths == 0 ? kills : (double) kills / deaths;
    }

    public void recordKill() {
        kills++;
        killstreak++;
        if (killstreak > bestKillstreak) {
            bestKillstreak = killstreak;
        }
    }

    public void recordDeath() {
        deaths++;
        killstreak = 0;
    }

    public void recordAssist() {
        assists++;
    }

    public void recordBlockPlaced() {
        blocksPlaced++;
    }

    public void resetStreak() {
        killstreak = 0;
    }

    public void addCoins(long amount) {
        coins = Math.max(0, coins + amount);
    }

    public void setCoins(long amount) {
        coins = Math.max(0, amount);
    }

    /** @return {@code false} without changing anything when the balance is too low. */
    public boolean takeCoins(long amount) {
        if (amount < 0 || coins < amount) {
            return false;
        }
        coins -= amount;
        return true;
    }

    public long get(Stat stat) {
        switch (stat) {
            case KILLS:
                return kills;
            case DEATHS:
                return deaths;
            case ASSISTS:
                return assists;
            case COINS:
                return coins;
            case KILLSTREAK:
                return bestKillstreak;
            case RATING:
                return rating;
            default:
                throw new IllegalArgumentException(stat + " is derived");
        }
    }

    public void set(Stat stat, long value) {
        int clamped = (int) Math.max(0, Math.min(Integer.MAX_VALUE, value));
        switch (stat) {
            case KILLS:
                kills = clamped;
                break;
            case DEATHS:
                deaths = clamped;
                break;
            case ASSISTS:
                assists = clamped;
                break;
            case COINS:
                setCoins(value);
                break;
            case KILLSTREAK:
                bestKillstreak = clamped;
                break;
            case RATING:
                rating = clamped;
                break;
            default:
                throw new IllegalArgumentException(stat + " is derived");
        }
    }

    public void resetStats() {
        kills = 0;
        deaths = 0;
        assists = 0;
        bestKillstreak = 0;
        rating = 0;
        killstreak = 0;
        blocksPlaced = 0;
    }

    // ---- kits -----------------------------------------------------------

    public String selectedKit() {
        return selectedKit;
    }

    public void selectKit(String kitId) {
        this.selectedKit = kitId;
    }

    public boolean ownsKit(String kitId) {
        return ownedKits.contains(kitId);
    }

    public void unlockKit(String kitId) {
        ownedKits.add(kitId);
    }

    public void lockKit(String kitId) {
        ownedKits.remove(kitId);
        if (kitId.equals(selectedKit)) {
            selectedKit = null;
        }
    }

    /** Saved kit editor layout: original slot to chosen slot. Never null. */
    public Map<Integer, Integer> layout(String kitId) {
        Map<Integer, Integer> layout = layouts.get(kitId);
        return layout == null ? Collections.<Integer, Integer>emptyMap() : Collections.unmodifiableMap(layout);
    }

    public void setLayout(String kitId, Map<Integer, Integer> layout) {
        layouts.put(kitId, new HashMap<>(layout));
    }

    public void clearLayout(String kitId) {
        layouts.remove(kitId);
    }

    // ---- cosmetics ------------------------------------------------------

    public boolean ownsCosmetic(String id) {
        return ownedCosmetics.contains(id);
    }

    public void unlockCosmetic(String id) {
        ownedCosmetics.add(id);
    }

    public void lockCosmetic(String id) {
        ownedCosmetics.remove(id);
        equipped.values().remove(id);
    }

    public String equipped(CosmeticType type) {
        return equipped.get(type);
    }

    public void equip(CosmeticType type, String id) {
        equipped.put(type, id);
    }

    public void unequip(CosmeticType type) {
        equipped.remove(type);
    }

    // ---- (de)serialisation ----------------------------------------------

    private String encodeEquipped() {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<CosmeticType, String> e : equipped.entrySet()) {
            if (out.length() > 0) {
                out.append(';');
            }
            out.append(e.getKey().name()).append('=').append(e.getValue());
        }
        return out.toString();
    }

    private String encodeLayouts() {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Map<Integer, Integer>> kit : layouts.entrySet()) {
            if (kit.getValue().isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(';');
            }
            out.append(kit.getKey()).append(':');
            boolean first = true;
            for (Map.Entry<Integer, Integer> slot : kit.getValue().entrySet()) {
                if (!first) {
                    out.append(',');
                }
                out.append(slot.getKey()).append('>').append(slot.getValue());
                first = false;
            }
        }
        return out.toString();
    }

    private static Set<String> splitSet(String raw) {
        Set<String> out = new LinkedHashSet<>();
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        for (String part : raw.split(",")) {
            if (!part.isEmpty()) {
                out.add(part);
            }
        }
        return out;
    }

    private static void decodeEquipped(String raw, Map<CosmeticType, String> into) {
        if (raw == null || raw.isEmpty()) {
            return;
        }
        for (String part : raw.split(";")) {
            int eq = part.indexOf('=');
            if (eq < 1) {
                continue;
            }
            CosmeticType type = CosmeticType.parse(part.substring(0, eq));
            if (type != null) {
                into.put(type, part.substring(eq + 1));
            }
        }
    }

    private static void decodeLayouts(String raw, Map<String, Map<Integer, Integer>> into) {
        if (raw == null || raw.isEmpty()) {
            return;
        }
        for (String kit : raw.split(";")) {
            int colon = kit.indexOf(':');
            if (colon < 1) {
                continue;
            }
            Map<Integer, Integer> slots = new HashMap<>();
            for (String pair : kit.substring(colon + 1).split(",")) {
                int arrow = pair.indexOf('>');
                if (arrow < 1) {
                    continue;
                }
                try {
                    slots.put(Integer.parseInt(pair.substring(0, arrow)), Integer.parseInt(pair.substring(arrow + 1)));
                } catch (NumberFormatException ignored) {
                    // Skip corrupt pair; the rest of the layout is still usable.
                }
            }
            into.put(kit.substring(0, colon), slots);
        }
    }
}
