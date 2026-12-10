package com.library.support;

import com.library.exception.DataAccessException;
import com.library.util.ConnectionProvider;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Connection to a DEDICATED test database for the JDBC integration tests.
 *
 * <p>Safety rules: the database name must end with "_test" (so library_db can never be wiped by a mistake), and
 * the tests are SKIPPED, not failed, when no such database is reachable. Credentials come from the same
 * db.properties the application uses; only the database name in db.url is replaced by library_test.
 * Create the database once with database/create_test_db.sql (needs an administrator, not library_user).
 */
public final class TestDatabase {
    private static final String TEST_DB = "library_test";
    private static String url;
    private static String user;
    private static String password;
    private static String skipReason;

    static {
        try (InputStream in = TestDatabase.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                skipReason = "db.properties not found (copy db.properties.example and fill it in)";
            } else {
                Properties p = new Properties();
                p.load(in);
                url = p.getProperty("db.url", "").replaceFirst("/[A-Za-z0-9_]+\\?", "/" + TEST_DB + "?");
                user = p.getProperty("db.username");
                password = p.getProperty("db.password");
                if (!url.contains("/" + TEST_DB + "?") && !url.endsWith("/" + TEST_DB)) {
                    skipReason = "could not derive a *_test database URL from db.url";
                } else {
                    try (Connection ignored = DriverManager.getConnection(url, user, password)) {
                        skipReason = null;
                    } catch (SQLException e) {
                        skipReason = "test database " + TEST_DB + " is not reachable (" + e.getMessage()
                                + "). Create it once with database/create_test_db.sql as an administrator.";
                    }
                }
            }
        } catch (IOException e) {
            skipReason = "cannot read db.properties: " + e.getMessage();
        }
    }

    private TestDatabase() { }

    /** Null when the test database can be used, otherwise the reason the tests are skipped. */
    public static String skipReason() { return skipReason; }

    public static ConnectionProvider provider() {
        return () -> {
            try {
                return DriverManager.getConnection(url, user, password);
            } catch (SQLException e) {
                throw new DataAccessException("Cannot connect to the test database", e);
            }
        };
    }

    /** Drops and re-creates all tables from database/schema.sql (database name statements are skipped). */
    public static void createSchema() throws Exception {
        requireTestDatabase();
        String sql = Files.readString(Path.of("database", "schema.sql"));
        try (Connection c = DriverManager.getConnection(url, user, password); Statement st = c.createStatement()) {
            for (String raw : sql.replaceAll("(?m)--.*$", "").split(";")) {
                String stmt = raw.trim();
                if (stmt.isEmpty() || stmt.toUpperCase().startsWith("CREATE DATABASE") || stmt.toUpperCase().startsWith("USE ")) {
                    continue;
                }
                st.execute(stmt);
            }
        }
    }

    /** Empties every table and inserts one category (id 1) so books can be created. */
    public static void resetData() throws Exception {
        requireTestDatabase();
        try (Connection c = DriverManager.getConnection(url, user, password); Statement st = c.createStatement()) {
            for (String t : new String[] {"loan", "book_author", "book", "author", "category", "member"}) {
                st.execute("DELETE FROM " + t);
            }
            st.execute("INSERT INTO category (id, name) VALUES (1, 'Test category')");
        }
    }

    public static int count(String table) throws Exception {
        try (Connection c = DriverManager.getConnection(url, user, password); Statement st = c.createStatement();
             var rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public static void execute(String sql) throws SQLException {
        try (Connection c = DriverManager.getConnection(url, user, password); Statement st = c.createStatement()) {
            st.execute(sql);
        }
    }

    private static void requireTestDatabase() {
        if (url == null || !url.contains("_test")) {
            throw new IllegalStateException("Refusing to run: the database name must end with _test");
        }
    }
}
