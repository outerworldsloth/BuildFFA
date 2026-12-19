package james.cyflixel.buildffa.data;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * SQLite persistence. Spigot 1.8.8 ships the sqlite JDBC driver, so nothing
 * needs to be shaded. A single connection is shared and every method is
 * synchronised, which is plenty for the write volume of one game server.
 */
public final class ProfileRepository implements AutoCloseable {

    private static final String SCHEMA =
            "CREATE TABLE IF NOT EXISTS profiles ("
                    + "uuid TEXT PRIMARY KEY,"
                    + "name TEXT NOT NULL,"
                    + "kills INTEGER NOT NULL DEFAULT 0,"
                    + "deaths INTEGER NOT NULL DEFAULT 0,"
                    + "assists INTEGER NOT NULL DEFAULT 0,"
                    + "best_killstreak INTEGER NOT NULL DEFAULT 0,"
                    + "blocks_placed INTEGER NOT NULL DEFAULT 0,"
                    + "coins INTEGER NOT NULL DEFAULT 0,"
                    + "selected_kit TEXT NOT NULL DEFAULT '',"
                    + "owned_kits TEXT NOT NULL DEFAULT '',"
                    + "owned_cosmetics TEXT NOT NULL DEFAULT '',"
                    + "equipped_cosmetics TEXT NOT NULL DEFAULT '',"
                    + "layouts TEXT NOT NULL DEFAULT '',"
                    + "rating INTEGER NOT NULL DEFAULT 0"
                    + ")";

    private static final String UPSERT =
            "INSERT OR REPLACE INTO profiles (uuid, name, kills, deaths, assists, best_killstreak, blocks_placed,"
                    + " coins, selected_kit, owned_kits, owned_cosmetics, equipped_cosmetics, layouts, rating)"
                    + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

    private final Connection connection;

    public ProfileRepository(File file) throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver is not available on this server", e);
        }
        connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA journal_mode=WAL");
            st.executeUpdate(SCHEMA);
            try { st.executeUpdate("ALTER TABLE profiles ADD COLUMN rating INTEGER NOT NULL DEFAULT 0"); } catch (SQLException alreadyMigrated) { /* column exists */ }
        }
    }

    public synchronized ProfileRow find(UUID uuid) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM profiles WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new ProfileRow(uuid, rs.getString("name"), rs.getInt("kills"), rs.getInt("deaths"),
                        rs.getInt("assists"), rs.getInt("best_killstreak"), rs.getInt("blocks_placed"),
                        rs.getLong("coins"), rs.getString("selected_kit"), rs.getString("owned_kits"),
                        rs.getString("owned_cosmetics"), rs.getString("equipped_cosmetics"),
                        rs.getString("layouts"), rs.getInt("rating"));
            }
        }
    }

    public synchronized void save(ProfileRow row) throws SQLException {
        saveAll(java.util.Collections.singletonList(row));
    }

    public synchronized void saveAll(Collection<ProfileRow> rows) throws SQLException {
        if (rows.isEmpty()) {
            return;
        }
        boolean previous = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try (PreparedStatement ps = connection.prepareStatement(UPSERT)) {
            for (ProfileRow row : rows) {
                ps.setString(1, row.uuid.toString());
                ps.setString(2, row.name);
                ps.setInt(3, row.kills);
                ps.setInt(4, row.deaths);
                ps.setInt(5, row.assists);
                ps.setInt(6, row.bestKillstreak);
                ps.setInt(7, row.blocksPlaced);
                ps.setLong(8, row.coins);
                ps.setString(9, row.selectedKit);
                ps.setString(10, row.ownedKits);
                ps.setString(11, row.ownedCosmetics);
                ps.setString(12, row.equippedCosmetics);
                ps.setString(13, row.layouts);
                ps.setInt(14, row.rating);
                ps.addBatch();
            }
            ps.executeBatch();
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(previous);
        }
    }

    public synchronized List<TopEntry> top(Stat stat, int limit) throws SQLException {
        String sql = "SELECT uuid, name, " + stat.sqlExpression() + " AS value FROM profiles WHERE "
                + stat.sqlFilter() + " ORDER BY value DESC, name ASC LIMIT ?";
        List<TopEntry> out = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new TopEntry(UUID.fromString(rs.getString("uuid")), rs.getString("name"), rs.getDouble("value")));
                }
            }
        }
        return out;
    }

    @Override
    public synchronized void close() {
        try {
            connection.close();
        } catch (SQLException ignored) {
            // Shutting down; nothing useful to do.
        }
    }
}
