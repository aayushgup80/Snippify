package dev.snippify.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SnippetTest {
    @Test
    void createAssignsAnIdAndDefaults() {
        Snippet snippet = Snippet.create("Main method", "Java", "jmain", "class Main {}");

        assertNotNull(snippet.id());
        assertEquals("Main method", snippet.name());
        assertEquals("General", snippet.category());
        assertTrue(snippet.enabled());
        assertFalse(snippet.favorite());
    }

    @Test
    void rejectsBlankCommand() {
        assertThrows(
                IllegalArgumentException.class,
                () -> Snippet.create("Main method", "Java", " ", "class Main {}")
        );
    }

    @Test
    void preservesMultilineSnippetContent() {
        String source = "line one\nline two";
        Snippet snippet = Snippet.create("Example", "Text", "ex", source);

        assertEquals(source, snippet.content());
    }
}
