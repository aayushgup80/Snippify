package dev.snippify.storage;

import dev.snippify.model.Snippet;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * SQLite-backed CRUD operations for snippets.
 */
public final class SnippetRepository {

    public List<Snippet> findAll() throws SQLException {
        String sql = """
                SELECT id, name, language, command, content, shortcut, description,
                       category, enabled, favorite
                FROM snippets
                ORDER BY favorite DESC, name COLLATE NOCASE ASC
                """;
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Snippet> snippets = new ArrayList<>();
            while (result.next()) {
                snippets.add(map(result));
            }
            return snippets;
        }
    }

    public void save(Snippet snippet) throws SQLException {
        String now = Instant.now().toString();
        String sql = """
                INSERT INTO snippets (
                    id, name, language, command, content, shortcut, description,
                    category, enabled, favorite, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    name = excluded.name,
                    language = excluded.language,
                    command = excluded.command,
                    content = excluded.content,
                    shortcut = excluded.shortcut,
                    description = excluded.description,
                    category = excluded.category,
                    enabled = excluded.enabled,
                    favorite = excluded.favorite,
                    updated_at = excluded.updated_at
                """;
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, snippet.id().toString());
            statement.setString(2, snippet.name());
            statement.setString(3, snippet.language());
            statement.setString(4, snippet.command());
            statement.setString(5, snippet.content());
            statement.setString(6, snippet.shortcut());
            statement.setString(7, snippet.description());
            statement.setString(8, snippet.category());
            statement.setInt(9, snippet.enabled() ? 1 : 0);
            statement.setInt(10, snippet.favorite() ? 1 : 0);
            statement.setString(11, now);
            statement.setString(12, now);
            statement.executeUpdate();
        }
    }

    public void delete(UUID id) throws SQLException {
        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM snippets WHERE id = ?")) {
            statement.setString(1, id.toString());
            statement.executeUpdate();
        }
    }

    private Snippet map(ResultSet result) throws SQLException {
        return new Snippet(
                UUID.fromString(result.getString("id")),
                result.getString("name"),
                result.getString("language"),
                result.getString("command"),
                result.getString("content"),
                result.getString("shortcut"),
                result.getString("description"),
                result.getString("category"),
                result.getInt("enabled") == 1,
                result.getInt("favorite") == 1
        );
    }
}
