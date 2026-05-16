package org.example.lab03;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public final class ItemRepository {

    private final Connection connection;
    private final Metrics metrics;

    public ItemRepository(Connection connection, Metrics metrics) {
        this.connection = connection;
        this.metrics = metrics;
    }

    public Optional<String> findByKey(String key) throws SQLException {
        metrics.dbRead();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT item_value FROM items WHERE item_key = ?")) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(rs.getString(1));
            }
        }
    }

    public void upsert(String key, String value) throws SQLException {
        metrics.dbWrite();
        try (PreparedStatement ps = connection.prepareStatement(
                """
                INSERT INTO items (item_key, item_value) VALUES (?, ?)
                ON CONFLICT (item_key) DO UPDATE SET item_value = EXCLUDED.item_value
                """)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.executeUpdate();
        }
    }
}
