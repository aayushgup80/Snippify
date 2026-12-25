package dev.snippify.storage;

import dev.snippify.model.Snippet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SnippetRepositoryTest {
    @TempDir
    Path temporaryDirectory;

    private String previousHome;
    private SnippetRepository repository;

    @BeforeEach
    void setUp() throws SQLException {
        previousHome = System.getProperty("user.home");
        System.setProperty("user.home", temporaryDirectory.toString());
        Database.initialize();
        repository = new SnippetRepository();
    }

    @AfterEach
    void restoreHome() {
        if (previousHome == null) {
            System.clearProperty("user.home");
        } else {
            System.setProperty("user.home", previousHome);
        }
    }

    @Test
    void savesAndReadsSnippet() throws SQLException {
        Snippet snippet = new Snippet(
                java.util.UUID.randomUUID(), "Java main", "Java", "jmain",
                "public static void main(String[] args) {}", "CTRL+ALT+M",
                "Main method template", "Java basics", true, true
        );

        repository.save(snippet);

        List<Snippet> saved = repository.findAll();
        assertEquals(1, saved.size());
        assertEquals(snippet.id(), saved.getFirst().id());
        assertEquals("jmain", saved.getFirst().command());
        assertEquals(snippet.content(), saved.getFirst().content());
        assertTrue(saved.getFirst().favorite());
    }

    @Test
    void updatesExistingSnippetInsteadOfDuplicatingIt() throws SQLException {
        Snippet original = Snippet.create("Example", "Java", "ex", "old");
        repository.save(original);

        Snippet updated = new Snippet(
                original.id(), "Example updated", "Java", "ex",
                "new content", "", "", "General", true, false
        );
        repository.save(updated);

        List<Snippet> saved = repository.findAll();
        assertEquals(1, saved.size());
        assertEquals("Example updated", saved.getFirst().name());
        assertEquals("new content", saved.getFirst().content());
    }

    @Test
    void deletesSnippet() throws SQLException {
        Snippet snippet = Snippet.create("Temporary", "Text", "temp", "sample");
        repository.save(snippet);

        repository.delete(snippet.id());

        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void rejectsDuplicateCommands() throws SQLException {
        repository.save(Snippet.create("First", "Java", "same", "one"));
        assertThrows(SQLException.class,
                () -> repository.save(Snippet.create("Second", "Java", "same", "two")));
    }
}
