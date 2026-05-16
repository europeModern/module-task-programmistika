package org.example.lab01;

import java.net.URI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {

    private Database() {
    }

    public static Connection getConnection() throws SQLException {
        String databaseUrl = System.getenv("DATABASE_URL");
        if (databaseUrl == null || databaseUrl.isBlank()) {
            throw new IllegalStateException("DATABASE_URL is not set");
        }

        URI uri = URI.create(databaseUrl.replace("postgresql://", "http://"));
        String jdbcUrl = "jdbc:postgresql://" + uri.getHost() + ":" + uri.getPort() + uri.getPath();
        String[] userInfo = uri.getUserInfo().split(":", 2);

        return DriverManager.getConnection(jdbcUrl, userInfo[0], userInfo[1]);
    }
}
