package james.cyflixel.buildffa.data;

import java.util.UUID;

/**
 * Plain value object mirroring one database row. Profiles are converted to rows
 * on the main thread and only rows cross into the async persistence threads, so
 * no live profile is ever read concurrently.
 */
public final class ProfileRow {

    public final UUID uuid;
    public final String name;
    public final int kills;
    public final int deaths;
    public final int assists;
    public final int bestKillstreak;
    public final int rating;
    public final int blocksPlaced;
    public final long coins;
    public final String selectedKit;
    public final String ownedKits;
    public final String ownedCosmetics;
    public final String equippedCosmetics;
    public final String layouts;

    public ProfileRow(UUID uuid, String name, int kills, int deaths, int assists, int bestKillstreak,
                      int blocksPlaced, long coins, String selectedKit, String ownedKits,
                      String ownedCosmetics, String equippedCosmetics, String layouts) {
        this(uuid, name, kills, deaths, assists, bestKillstreak, blocksPlaced, coins, selectedKit, ownedKits, ownedCosmetics, equippedCosmetics, layouts, 0);
    }

    public ProfileRow(UUID uuid, String name, int kills, int deaths, int assists, int bestKillstreak,
                      int blocksPlaced, long coins, String selectedKit, String ownedKits,
                      String ownedCosmetics, String equippedCosmetics, String layouts, int rating) {
        this.uuid = uuid;
        this.name = name;
        this.kills = kills;
        this.deaths = deaths;
        this.assists = assists;
        this.bestKillstreak = bestKillstreak;
        this.rating = Math.max(0, rating);
        this.blocksPlaced = blocksPlaced;
        this.coins = coins;
        this.selectedKit = selectedKit;
        this.ownedKits = ownedKits;
        this.ownedCosmetics = ownedCosmetics;
        this.equippedCosmetics = equippedCosmetics;
        this.layouts = layouts;
    }
}
