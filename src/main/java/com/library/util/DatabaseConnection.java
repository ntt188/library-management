package com.library.util;

import com.library.exception.DataAccessException;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Reads db.properties from the classpath and opens JDBC connections to MySQL. */
public class DatabaseConnection implements ConnectionProvider {
    private static final String CONFIG_FILE = "db.properties";

    private final String url;
    private final String username;
    private final String password;

    public DatabaseConnection() {
        Properties props = new Properties();
        try (InputStream in = DatabaseConnection.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + CONFIG_FILE
                        + " in src/main/resources. Copy db.properties.example and fill in your values.");
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + CONFIG_FILE, e);
        }
        this.url = props.getProperty("db.url");
        this.username = props.getProperty("db.username");
        this.password = props.getProperty("db.password");
    }

    @Override
    public Connection getConnection() {
        try {
            return DriverManager.getConnection(url, username, password);
        } catch (SQLException e) {
            throw new DataAccessException("Cannot connect to database", e);
        }
    }
}
