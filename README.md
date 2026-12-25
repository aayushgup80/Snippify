# Snippify

A cross-platform desktop utility for keeping developer snippets close at hand and expanding short commands into reusable code.

> **Development status:** Phase 2 — local snippet management.

## Technology

- **Java 27** (JDK 27 required)
- Swing for the desktop UI
- FlatLaf for modern Swing styling
- SQLite for local snippet and preference storage
- Maven for dependency and build management
- IntelliJ IDEA as the recommended IDE

## Requirements

- JDK 27 (not just a JRE)
- Apache Maven 3.9+
- IntelliJ IDEA (recommended)

Confirm your Java installation:

```bash
java -version
javac -version
mvn -version
```

All three commands should report a Java 27 runtime/compiler.

## Run

```bash
mvn clean verify
mvn exec:java
```

In IntelliJ IDEA, open the project by selecting the `pom.xml` file, set the Project SDK to JDK 27, and set the Maven importer and runner JRE to JDK 27.

## Phase 2 features

- Create, edit, and delete snippets.
- Store name, language, command, activation shortcut, category, description, and code.
- Search snippets by name, command, category, and description.
- Filter by language and favorites.
- Mark frequently used snippets as favorites.
- Persist snippets locally in SQLite under the user's home directory (`.snippify/snippify.db`).

## Planned capabilities

- Global command detection and shortcut activation.
- Clipboard and simulated keyboard insertion modes.
- Configurable simulated typing speed.
- Draggable floating launcher.
- Import and export.

## Platform notes

Global keyboard hooks and simulated typing are subject to operating-system permissions and desktop-session restrictions. macOS may require Accessibility permission. Linux Wayland sessions can restrict global keyboard monitoring and synthetic input. Snippify will report unavailable capabilities rather than silently claiming they work.

## Privacy direction

Snippify is designed as a local-first utility. Keyboard handling will be limited to the command/shortcut workflow; it is not intended to record general typing or transmit keystrokes.

## Project layout

```
src/
  main/java/dev/snippify/
    SnippifyApplication.java
    core/
    model/
    storage/
    ui/
  test/java/dev/snippify/
```

## License

License has not yet been selected.
