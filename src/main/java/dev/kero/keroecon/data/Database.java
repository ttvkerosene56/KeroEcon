package dev.kero.keroecon.data;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Database implements AutoCloseable {

    private final Connection conn;

    public Database(File dataFolder) {
        try {
            dataFolder.mkdirs();
            File file = new File(dataFolder, "data.db");
            conn = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS players(
                          uuid TEXT PRIMARY KEY,
                          name TEXT NOT NULL,
                          balance REAL NOT NULL DEFAULT 0,
                          kills INTEGER NOT NULL DEFAULT 0,
                          deaths INTEGER NOT NULL DEFAULT 0,
                          streak INTEGER NOT NULL DEFAULT 0,
                          best_streak INTEGER NOT NULL DEFAULT 0,
                          playtime INTEGER NOT NULL DEFAULT 0
                        )""");
                st.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS homes(
                          uuid TEXT NOT NULL,
                          name TEXT NOT NULL,
                          world TEXT NOT NULL,
                          x REAL NOT NULL,
                          y REAL NOT NULL,
                          z REAL NOT NULL,
                          yaw REAL NOT NULL,
                          pitch REAL NOT NULL,
                          PRIMARY KEY(uuid, name)
                        )""");
                st.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS auctions(
                          id INTEGER PRIMARY KEY AUTOINCREMENT,
                          seller TEXT NOT NULL,
                          seller_name TEXT NOT NULL,
                          buyer TEXT,
                          item BLOB NOT NULL,
                          price REAL NOT NULL,
                          created INTEGER NOT NULL,
                          expires INTEGER NOT NULL,
                          status TEXT NOT NULL
                        )""");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to open SQLite database", e);
        }
    }

    public Connection connection() {
        return conn;
    }

    public Map<UUID, PlayerData> loadPlayers() {
        Map<UUID, PlayerData> out = new HashMap<>();
        String sql = "SELECT uuid, name, balance, kills, deaths, streak, best_streak, playtime FROM players";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString(1));
                out.put(uuid, new PlayerData(uuid, rs.getString(2), rs.getDouble(3),
                        rs.getInt(4), rs.getInt(5), rs.getInt(6), rs.getInt(7), rs.getLong(8)));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load players", e);
        }
        return out;
    }

    public void savePlayer(PlayerData d) {
        String sql = """
                INSERT INTO players(uuid, name, balance, kills, deaths, streak, best_streak, playtime)
                VALUES(?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(uuid) DO UPDATE SET
                  name = excluded.name, balance = excluded.balance, kills = excluded.kills,
                  deaths = excluded.deaths, streak = excluded.streak,
                  best_streak = excluded.best_streak, playtime = excluded.playtime
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, d.uuid().toString());
            ps.setString(2, d.name());
            ps.setDouble(3, d.balance());
            ps.setInt(4, d.kills());
            ps.setInt(5, d.deaths());
            ps.setInt(6, d.streak());
            ps.setInt(7, d.bestStreak());
            ps.setLong(8, d.playtimeSeconds());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to save player " + d.uuid(), e);
        }
    }

    public List<PlayerData> topBalances(int limit) {
        List<PlayerData> out = new ArrayList<>();
        String sql = "SELECT uuid, name, balance, kills, deaths, streak, best_streak, playtime "
                + "FROM players ORDER BY balance DESC LIMIT ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UUID uuid = UUID.fromString(rs.getString(1));
                    out.add(new PlayerData(uuid, rs.getString(2), rs.getDouble(3),
                            rs.getInt(4), rs.getInt(5), rs.getInt(6), rs.getInt(7), rs.getLong(8)));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to query top balances", e);
        }
        return out;
    }

    public Map<UUID, Map<String, Home>> loadHomes() {
        Map<UUID, Map<String, Home>> out = new HashMap<>();
        String sql = "SELECT uuid, name, world, x, y, z, yaw, pitch FROM homes";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString(1));
                Home home = Home.fromRow(uuid, rs.getString(2), rs.getString(3),
                        rs.getDouble(4), rs.getDouble(5), rs.getDouble(6),
                        (float) rs.getDouble(7), (float) rs.getDouble(8));
                if (home != null) {
                    out.computeIfAbsent(uuid, u -> new HashMap<>()).put(home.name(), home);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load homes", e);
        }
        return out;
    }

    public void saveHome(Home home) {
        String sql = """
                INSERT INTO homes(uuid, name, world, x, y, z, yaw, pitch)
                VALUES(?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(uuid, name) DO UPDATE SET
                  world = excluded.world, x = excluded.x, y = excluded.y, z = excluded.z,
                  yaw = excluded.yaw, pitch = excluded.pitch
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, home.owner().toString());
            ps.setString(2, home.name());
            ps.setString(3, home.worldName());
            ps.setDouble(4, home.location().getX());
            ps.setDouble(5, home.location().getY());
            ps.setDouble(6, home.location().getZ());
            ps.setDouble(7, home.location().getYaw());
            ps.setDouble(8, home.location().getPitch());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to save home", e);
        }
    }

    public void deleteHome(UUID owner, String name) {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM homes WHERE uuid = ? AND name = ?")) {
            ps.setString(1, owner.toString());
            ps.setString(2, name.toLowerCase());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to delete home", e);
        }
    }

    public int insertAuction(String seller, String sellerName, byte[] item, double price,
                             long created, long expires) {
        String sql = """
                INSERT INTO auctions(seller, seller_name, buyer, item, price, created, expires, status)
                VALUES(?, ?, NULL, ?, ?, ?, ?, 'ACTIVE')
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, seller);
            ps.setString(2, sellerName);
            ps.setBytes(3, item);
            ps.setDouble(4, price);
            ps.setLong(5, created);
            ps.setLong(6, expires);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to insert auction", e);
        }
    }

    public void updateAuctionStatus(int id, String status, UUID buyer) {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE auctions SET status = ?, buyer = ? WHERE id = ?")) {
            ps.setString(1, status);
            ps.setString(2, buyer == null ? null : buyer.toString());
            ps.setInt(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update auction", e);
        }
    }

    public void deleteAuction(int id) {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM auctions WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to delete auction", e);
        }
    }

    @Override
    public void close() {
        try {
            conn.close();
        } catch (SQLException ignored) {
        }
    }
}
