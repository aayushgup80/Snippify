# Snippify 3.0

A compact, dark-mode Java desktop snippet manager and text expander.

## Run on Windows

1. Install **JDK 17 or newer** (a JDK is required because the launcher compiles the app).
2. Keep the `src`, `Run-Snippify.bat`, and `lib` items together.
3. Double-click **Run-Snippify.bat**.
4. On first launch, the batch file downloads JNativeHook 2.2.2, compiles `src/Main.java`, and starts Snippify.

You do **not** need Maven, Gradle, or an IDE to run it.

## Features

- Global command expansion: type a saved command and press its assigned function key (F6–F12).
- Create, edit, duplicate, save, and delete snippets.
- Per-snippet activation-key dropdown containing only F6–F12.
- Language selection with local heuristic auto-detection.
- Category dropdown with a working **+ Add category** action.
- Enabled, favorite, and case-sensitive options.
- Search snippets by name, command, language, category, or description.
- Multiline code expansion through the Windows clipboard (CRLF line endings).
- Minimise to a draggable, always-on-top 62 × 62 px floating **S** widget.
- Local persistence in `%USERPROFILE%\\.snippify\\snippets.properties`.
- Imports snippets from the earlier command-keyed properties format when it finds them.

## Keyboard workflow

1. Create a snippet and give it a command such as `jmain`.
2. Select its activation key, for example **F8**.
3. Save it.
4. Type `jmain` in the target application and press **F8**. Snippify removes the command and pastes the saved expansion.

The global listener can be paused from the main window. Closing Snippify unregisters the listener.

## Privacy

Snippify uses a global keyboard hook only to recognise the configured command/function-key workflow. It keeps a short in-memory command buffer, does not save general keystrokes, and does not send typed text over the network. Expansion temporarily uses the system clipboard.

## Troubleshooting

- If the launcher says `javac` is missing, install a JDK (not only a JRE) and make sure its `bin` directory is on PATH.
- The first launch needs internet access to download JNativeHook.
- Some security tools may ask permission for global keyboard monitoring. Allow it only if you trust this app.
- Snippify is designed for Windows desktop use. Global hooks and synthetic input may behave differently on other operating systems or restricted desktop sessions.
