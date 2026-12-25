package dev.snippify.model;

import java.util.Objects;
import java.util.UUID;

/**
 * A reusable code fragment and the command used to identify it.
 */
public record Snippet(
        UUID id,
        String name,
        String language,
        String command,
        String content,
        String shortcut,
        String description,
        String category,
        boolean enabled,
        boolean favorite
) {
    public Snippet {
        Objects.requireNonNull(id, "id");
        name = requireText(name, "name");
        language = requireText(language, "language");
        command = requireText(command, "command");
        content = Objects.requireNonNull(content, "content");
        shortcut = shortcut == null ? "" : shortcut.trim();
        description = description == null ? "" : description;
        category = category == null || category.isBlank() ? "General" : category.trim();
    }

    public static Snippet create(
            String name,
            String language,
            String command,
            String content
    ) {
        return new Snippet(
                UUID.randomUUID(), name, language, command, content,
                "", "", "General", true, false
        );
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return normalized;
    }
}
