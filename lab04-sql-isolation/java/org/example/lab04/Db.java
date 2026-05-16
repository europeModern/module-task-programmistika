package org.example.lab04;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class Db {

    private Db() {
    }

    public static Connection connect() throws SQLException {
        String url = env("DATABASE_URL", "jdbc:mysql://localhost:3306/isolation");
        String user = env("DATABASE_USER", "root");
        String password = env("DATABASE_PASSWORD", "root");
        return DriverManager.getConnection(url, user, password);
    }

    public static void waitForDb() throws Exception {
        int attempts = Integer.parseInt(env("DB_CONNECT_RETRIES", "30"));
        long delayMs = Long.parseLong(env("DB_CONNECT_DELAY_MS", "2000"));
        SQLException last = null;
        for (int i = 0; i < attempts; i++) {
            try (Connection connection = connect()) {
                connection.prepareStatement("SELECT 1").execute();
                return;
            } catch (SQLException e) {
                last = e;
                Thread.sleep(delayMs);
            }
        }
        throw last;
    }

    public static void resetData() throws SQLException {
        try (Connection connection = connect()) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE accounts SET balance = 1000.00 WHERE id = 1")) {
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement("DELETE FROM employees WHERE id = 3")) {
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE employees SET salary = 4000.00 WHERE id = 1")) {
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE employees SET salary = 6000.00 WHERE id = 2")) {
                ps.executeUpdate();
            }
        }
    }

    public static BigDecimal readBalance(Connection connection, int id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT balance FROM accounts WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    public static int countHighSalary(Connection connection, BigDecimal threshold) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT COUNT(*) FROM employees WHERE salary > ?")) {
            ps.setBigDecimal(1, threshold);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
