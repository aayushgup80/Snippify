package dev.snippify.storage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates Snippify's local application database and initial schema.
 */
public final class Database {
    private static final String DATABASE_DIRECTORY = ".snippify";
    private static final String DATABASE_FILE = "snippify.db";

    private Database() {
    }

    public static Connection open() throws SQLException {
        Path directory = Path.of(System.getProperty("user.home"), DATABASE_DIRECTORY);
        try {
            Files.createDirectories(directory);
        } catch (Exception exception) {
            throw new SQLException("Could not create Snippify data directory: " + directory, exception);
        }

        String url = "jdbc:sqlite:" + directory.resolve(DATABASE_FILE).toAbsolutePath();
        Connection connection = DriverManager.getConnection(url);
        configure(connection);
        return connection;
    }

    public static void initialize() throws SQLException {
        try (Connection connection = open(); Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS snippets (
                        id TEXT PRIMARY KEY,
                        name TEXT NOT NULL,
                        language TEXT NOT NULL,
                        command TEXT NOT NULL UNIQUE,
                        content TEXT NOT NULL,
                        shortcut TEXT,
                        description TEXT NOT NULL DEFAULT '',
                        category TEXT NOT NULL DEFAULT 'General',
                        enabled INTEGER NOT NULL DEFAULT 1,
                        favorite INTEGER NOT NULL DEFAULT 0,
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    )
                    """);

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS categories (
                        name TEXT PRIMARY KEY COLLATE NOCASE
                    )
                    """);

            // Preserve categories already used by snippets from earlier versions.
            statement.execute("""
                    INSERT OR IGNORE INTO categories(name)
                    SELECT DISTINCT category FROM snippets
                    WHERE category IS NOT NULL AND TRIM(category) <> ''
                    """);
            statement.execute("INSERT OR IGNORE INTO categories(name) VALUES ('General')");

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS settings (
                        setting_key TEXT PRIMARY KEY,
                        setting_value TEXT NOT NULL
                    )
                    """);
        }
    }

    private static void configure(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA journal_mode = WAL");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
    }
}
